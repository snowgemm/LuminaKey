package com.example.engine

import android.content.ClipDescription
import android.media.AudioManager
import android.os.Build
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.SuggestionSpan
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs

/**
 * Unified input destination inside the IME window.
 * Eliminates BasicTextField inside TYPE_INPUT_METHOD so Translate, AI Custom Edit,
 * and In-IME Search receive 100% full Telex/VNI, suggestions, paste, and backspace natively.
 */
enum class ActiveInputTarget {
    HOST_APP,
    TRANSLATE_BAR,
    AI_CUSTOM_PROMPT,
    EMOJI_SEARCH,
    CLIPBOARD_EDITOR,
    WEB_SEARCH
}

/**
 * Authentic 4-state Gboard Shift State Machine.
 */
enum class ShiftState {
    OFF,
    AUTO_SHIFT,
    MANUAL_SHIFT,
    CAPS_LOCK;

    val isUppercaseActive: Boolean
        get() = this != OFF
}

object ShiftStateMachine {
    fun onShiftTap(current: ShiftState, elapsedSinceLastTapMs: Long): ShiftState {
        return when (current) {
            ShiftState.OFF -> ShiftState.MANUAL_SHIFT
            ShiftState.AUTO_SHIFT -> ShiftState.OFF
            ShiftState.MANUAL_SHIFT -> if (elapsedSinceLastTapMs in 1L..420L) {
                ShiftState.CAPS_LOCK
            } else {
                ShiftState.OFF
            }
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
    }

    fun onCharTyped(current: ShiftState): ShiftState = when (current) {
        ShiftState.CAPS_LOCK -> ShiftState.CAPS_LOCK
        else -> ShiftState.OFF
    }

    fun preserveCase(typed: String, replacement: String): String {
        if (typed.isEmpty() || replacement.isEmpty()) return replacement
        val letters = typed.filter { it.isLetter() }
        if (letters.isEmpty()) return replacement
        return when {
            letters.length > 1 && letters.all { it.isUpperCase() } -> replacement.uppercase(Locale.getDefault())
            letters.first().isUpperCase() -> replacement.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
            else -> replacement
        }
    }

    /**
     * Selection Case Toggle (Gboard feature): pressing Shift while text is selected cycles
     * lowercase -> Title Case -> UPPERCASE without deleting the selection.
     */
    fun cycleSelectionCase(selected: String): String {
        if (selected.isEmpty()) return selected
        val letters = selected.filter { it.isLetter() }
        if (letters.isEmpty()) return selected
        val allLower = letters.all { it.isLowerCase() }
        val allUpper = letters.all { it.isUpperCase() }
        return when {
            allLower -> selected.split(" ").joinToString(" ") { token ->
                token.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
            !allUpper -> selected.uppercase(Locale.getDefault())
            else -> selected.lowercase(Locale.getDefault())
        }
    }
}

/**
 * Tracks a "Phantom Space" inserted after suggestion pick or glide commit.
 * If the user immediately types closing punctuation (, . ! ? : ;), the phantom space
 * is retracted so punctuation hugs the preceding word cleanly.
 */
class PhantomSpaceController {
    var active: Boolean = false
        private set

    fun markPhantomSpaceInserted() {
        active = true
    }

    fun clear() {
        active = false
    }

    fun shouldRetractBeforePunctuation(punct: Char): Boolean {
        if (!active) return false
        return when (punct) {
            '.', ',', '!', '?', ':', ';', ')', ']' -> true
            else -> false
        }
    }
}

/**
 * Minimal-Delta Atomic Commit helper (Laban Key / UniKey Android standard).
 * Computes the minimal suffix difference between the previous word and next transformed word
 * so Vietnamese diacritic typing uses atomic delete+commit inside beginBatchEdit/endBatchEdit
 * without leaving fragile Android ComposingSpan underlines stuck across Zalo/Messenger/WebView.
 */
data class DeltaEdit(
    val deleteBeforeCursor: Int,
    val insertText: String
)

object MinimalDeltaCommit {
    fun computeDelta(previousWord: String, nextWord: String): DeltaEdit {
        var common = 0
        val minLen = minOf(previousWord.length, nextWord.length)
        while (common < minLen && previousWord[common] == nextWord[common]) {
            common++
        }
        return DeltaEdit(
            deleteBeforeCursor = previousWord.length - common,
            insertText = nextWord.substring(common)
        )
    }

    /**
     * Applies minimal delta atomically. If [verifyTail] is true and [previousWord] is non-empty,
     * verifies the actual characters before the cursor still end with [previousWord]; if the host
     * app silently cleared the input or jumped the cursor (e.g. Zalo Send), returns false so the
     * caller resets composing state cleanly instead of duplicating text.
     */
    fun applyAtomicDelta(
        ic: InputConnection,
        previousWord: String,
        nextWord: String,
        verifyTail: Boolean = false
    ): Boolean {
        val delta = computeDelta(previousWord, nextWord)
        if (verifyTail && previousWord.isNotEmpty() && delta.deleteBeforeCursor > 0) {
            val before = runCatching {
                ic.getTextBeforeCursor(previousWord.length, 0)?.toString()
            }.getOrNull()
            if (before != null && !before.endsWith(previousWord)) {
                return false
            }
        }
        if (delta.deleteBeforeCursor == 0 && delta.insertText.isEmpty()) return true
        return InputConnectionQuirks.runBatchEdit(ic) {
            if (delta.deleteBeforeCursor > 0) {
                val delCodePoints = previousWord
                    .takeLast(delta.deleteBeforeCursor)
                    .codePointCount(0, delta.deleteBeforeCursor)
                ic.deleteSurroundingTextInCodePoints(delCodePoints, 0)
            }
            if (delta.insertText.isNotEmpty()) {
                ic.commitText(delta.insertText, 1)
            }
        }
    }
}

/** Tin con trỏ của chính bàn phím có thể về trễ tới mức này. */
const val STALE_ECHO_MS = 240L

/**
 * Position-aware guard that protects live composing state from stale asynchronous Android
 * onUpdateSelection() echoes fired right after IME edits, while NEVER swallowing real cursor
 * jumps, text selections, or chat-app Send resets back to position 0.
 */
class CursorSyncGuard {
    private var pendingTransactions: Int = 0
    private var lastEditTimestampMs: Long = 0L
    private var expectedComposing: String = ""
    private var expectedCursorEnd: Int = -1

    fun onBeforeImeEdit(
        nextComposing: String,
        expectedCursorEnd: Int = -1,
        nowMs: Long = System.currentTimeMillis()
    ) {
        pendingTransactions = (pendingTransactions + 1).coerceAtMost(8)
        lastEditTimestampMs = nowMs
        expectedComposing = nextComposing
        if (expectedCursorEnd >= 0) {
            this.expectedCursorEnd = expectedCursorEnd
        }
    }

    fun onAfterImeEdit(nowMs: Long = System.currentTimeMillis()) {
        lastEditTimestampMs = nowMs
    }

    fun syncKnownCursor(cursorPos: Int) {
        if (cursorPos >= 0) {
            expectedCursorEnd = cursorPos
        }
    }

    fun reset() {
        pendingTransactions = 0
        expectedComposing = ""
        expectedCursorEnd = -1
    }

    /**
     * Returns true ONLY if this onUpdateSelection event is a genuine delayed echo of our own
     * recent edit. Returns false immediately for text selections, Send clears to 0, or cursor
     * jumps away from expectedCursorEnd so the IME resets composing state and calls
     * finishComposingText() promptly.
     */
    fun shouldIgnoreStaleSelectionUpdate(
        composingWord: String,
        candidatesStart: Int,
        candidatesEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (composingWord.isEmpty()) return false
        // Never swallow active text selections
        if (newSelStart != newSelEnd) return false
        // Never swallow chat-app Send clearing the input box back to 0 while a word was buffered
        if (newSelStart == 0 && composingWord.isNotEmpty()) return false

        val isRecentEdit = (nowMs - lastEditTimestampMs) < STALE_ECHO_MS
        if (!isRecentEdit) {
            pendingTransactions = 0
            return false
        }

        // If we know where the cursor should be after our edit, any real jump (> 2 chars away)
        // means the user tapped another position — do NOT ignore it!
        if (expectedCursorEnd >= 0 && abs(newSelStart - expectedCursorEnd) > 2) {
            pendingTransactions = 0
            return false
        }

        if (pendingTransactions > 0) {
            pendingTransactions = (pendingTransactions - 1).coerceAtLeast(0)
            return true
        }
        // Some OEM/WebView editors emit candidatesStart=-1 for 1 frame right after edit
        if (candidatesStart == -1 &&
            candidatesEnd == -1 &&
            composingWord == expectedComposing &&
            (expectedCursorEnd < 0 || abs(newSelStart - expectedCursorEnd) <= 1)
        ) {
            return true
        }
        return false
    }
}

/**
 * Word-boundary extraction for Composing Buffer Recovery (Re-Compose on Cursor Return).
 * When the user taps back into a previously committed Vietnamese/English word or backspaces
 * a trailing space, recovers the word span so Telex/VNI tone edits and spell suggestions resume naturally.
 */
data class RecoveredWordSpan(
    val word: String,
    val charsBeforeCursor: Int,
    val charsAfterCursor: Int
)

object ComposingBufferRecovery {
    private fun isWordChar(ch: Char): Boolean {
        return ch.isLetter() || ch == '\'' || ch == '’'
    }

    fun extractWordAtCursor(beforeCursor: String, afterCursor: String): RecoveredWordSpan? {
        if (beforeCursor.isEmpty() && afterCursor.isEmpty()) return null

        // Skip URLs, emails, paths, code tokens
        val beforeTail = beforeCursor.takeLast(32)
        val afterHead = afterCursor.take(32)
        val combinedWindow = beforeTail + afterHead
        if (combinedWindow.contains("://") || combinedWindow.contains('@')) {
            val tokenBefore = beforeTail.takeLastWhile { !it.isWhitespace() }
            val tokenAfter = afterHead.takeWhile { !it.isWhitespace() }
            val fullToken = tokenBefore + tokenAfter
            if (fullToken.contains('@') || fullToken.contains("://") || fullToken.contains('/')) {
                return null
            }
        }

        var leftLen = 0
        for (i in beforeCursor.length - 1 downTo 0) {
            if (isWordChar(beforeCursor[i])) leftLen++ else break
        }
        var rightLen = 0
        for (i in afterCursor.indices) {
            if (isWordChar(afterCursor[i])) rightLen++ else break
        }

        val totalLen = leftLen + rightLen
        if (totalLen !in 1..28) return null
        val leftPart = beforeCursor.takeLast(leftLen)
        val rightPart = afterCursor.take(rightLen)
        val word = leftPart + rightPart
        if (word.any { it.isDigit() } || word.all { !it.isLetter() }) return null

        return RecoveredWordSpan(
            word = word,
            charsBeforeCursor = leftLen,
            charsAfterCursor = rightLen
        )
    }
}

/**
 * App-specific InputConnection compatibility layer ("Quirks") + Safe Atomic IPC helpers.
 */
data class EditorQuirksProfile(
    val isTypeNullRawKeyMode: Boolean = false,
    val isChromeOrWebView: Boolean = false,
    val isTerminalOrIde: Boolean = false,
    val isPrivateIncognitoFlag: Boolean = false,
    val isPasswordField: Boolean = false,
    val supportsComposingSpan: Boolean = true
)

data class SurroundingSnapshot(
    val before: String,
    val after: String,
    val selected: String
)

object InputConnectionQuirks {

    fun runBatchEdit(ic: InputConnection, block: () -> Unit): Boolean {
        return runCatching {
            ic.beginBatchEdit()
            try {
                block()
            } finally {
                ic.endBatchEdit()
            }
            true
        }.getOrDefault(false)
    }

    private val terminalAndIdePackages = setOf(
        "com.termux",
        "com.sonelli.juicessh",
        "org.connectbot",
        "com.server.auditor.ssh.client",
        "com.foxdebug.acode",
        "com.foxdebug.acodefree",
        "com.itsaky.androidide",
        "ru.iiec.pydroid3"
    )

    private val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "org.mozilla.firefox",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.sec.android.app.sbrowser",
        "com.opera.browser",
        "com.kiwibrowser.browser"
    )

    fun analyze(editorInfo: EditorInfo?): EditorQuirksProfile {
        if (editorInfo == null) return EditorQuirksProfile()
        val pkg = editorInfo.packageName.orEmpty().lowercase(Locale.ROOT)
        val inputType = editorInfo.inputType
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isTypeNull = inputType == InputType.TYPE_NULL || cls == 0
        val isTerminal = terminalAndIdePackages.any { pkg.startsWith(it) } ||
            pkg.contains("terminal") || pkg.contains("termux") || pkg.contains("ssh")
        val isWebViewOrBrowser = browserPackages.any { pkg.startsWith(it) } ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD

        val isPassword = (cls == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            )) || (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)

        val isPrivateIncognito = isPrivateIncognitoEditor(
            imeOptions = editorInfo.imeOptions,
            privateImeOptions = editorInfo.privateImeOptions,
            sdkInt = Build.VERSION.SDK_INT
        )

        return EditorQuirksProfile(
            isTypeNullRawKeyMode = isTypeNull || isTerminal,
            isChromeOrWebView = isWebViewOrBrowser,
            isTerminalOrIde = isTerminal,
            isPrivateIncognitoFlag = isPrivateIncognito,
            isPasswordField = isPassword,
            supportsComposingSpan = !isTypeNull && !isTerminal && !isPassword
        )
    }

    fun isPrivateIncognitoEditor(
        imeOptions: Int,
        privateImeOptions: String?,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        val noPersonalizedFlag = if (sdkInt >= Build.VERSION_CODES.O) {
            (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        } else {
            false
        }
        if (noPersonalizedFlag) return true
        val priv = privateImeOptions.orEmpty().lowercase(Locale.ROOT)
        if (priv.isEmpty()) return false
        return priv.contains("incognito") ||
            priv.contains("nolearning") ||
            priv.contains("no_learning") ||
            priv.contains("nopersonalizedlearning") ||
            priv.contains("private_browsing") ||
            priv.contains("privatebrowsing") ||
            priv.contains("private_mode")
    }

    /**
     * Single-IPC surrounding text fetch on Android 12+ (API 31+) with safe fallback on API 24-30.
     */
    fun getSurroundingTextCompat(
        ic: InputConnection,
        beforeLen: Int = 64,
        afterLen: Int = 32
    ): SurroundingSnapshot {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val st = runCatching { ic.getSurroundingText(beforeLen, afterLen, 0) }.getOrNull()
            if (st != null) {
                val full = st.text.toString()
                val start = st.selectionStart.coerceIn(0, full.length)
                val end = st.selectionEnd.coerceIn(0, full.length)
                val minIdx = minOf(start, end)
                val maxIdx = maxOf(start, end)
                return SurroundingSnapshot(
                    before = full.substring(0, minIdx),
                    after = full.substring(maxIdx),
                    selected = if (minIdx != maxIdx) full.substring(minIdx, maxIdx) else ""
                )
            }
        }
        val before = runCatching { ic.getTextBeforeCursor(beforeLen, 0)?.toString().orEmpty() }.getOrDefault("")
        val after = runCatching { ic.getTextAfterCursor(afterLen, 0)?.toString().orEmpty() }.getOrDefault("")
        val selected = runCatching { ic.getSelectedText(0)?.toString().orEmpty() }.getOrDefault("")
        return SurroundingSnapshot(before = before, after = after, selected = selected)
    }

    /**
     * Computes exact Unicode Grapheme Cluster length at the end of [text] using BreakIterator
     * so ZWJ Emoji, flags, and skin-tone sequences are NEVER split mid-surrogate pair.
     */
    fun lastGraphemeLength(text: String): Int {
        val len = text.length
        if (len == 0) return 0
        val last = text[len - 1]
        val code = last.code
        // Fast path: plain ASCII or standard precomposed Latin/Vietnamese char (not surrogate/combining/ZWJ/emoji)
        if (code in 0x0020..0x024F || code in 0x1E00..0x1EFF) {
            if (len == 1 || text[len - 2].code != 0x200D) return 1
        }
        val it = BreakIterator.getCharacterInstance(Locale.getDefault())
        it.setText(text)
        val end = it.last()
        val prev = it.previous()
        return if (prev == BreakIterator.DONE) 1 else (end - prev).coerceAtLeast(1)
    }

    /**
     * Safe Unicode-aware backward deletion preferring deleteSurroundingTextInCodePoints
     * so surrogate pairs / Emoji clusters are never cut in half.
     */
    fun deletePreviousGraphemeSafe(ic: InputConnection, textBefore: String): Boolean {
        if (textBefore.isEmpty()) return false
        val graphemeUtf16Len = lastGraphemeLength(textBefore)
        val graphemeSlice = textBefore.takeLast(graphemeUtf16Len)
        val codePoints = Character.codePointCount(graphemeSlice, 0, graphemeSlice.length)
        return runCatching {
            ic.beginBatchEdit()
            try {
                ic.deleteSurroundingTextInCodePoints(codePoints, 0)
            } finally {
                ic.endBatchEdit()
            }
        }.getOrDefault(false)
    }

    /**
     * Commits text with an optional Android SuggestionSpan so tapping the word later
     * offers alternative candidates / original raw text cleanly.
     */
    fun commitTextWithSuggestions(
        ic: InputConnection,
        text: String,
        alternatives: List<String>,
        allowSpan: Boolean
    ) {
        if (!allowSpan || alternatives.isEmpty()) {
            ic.commitText(text, 1)
            return
        }
        val cleanAlts = alternatives
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != text }
            .distinct()
            .take(4)
            .toTypedArray()
        if (cleanAlts.isEmpty()) {
            ic.commitText(text, 1)
            return
        }
        val spannable = SpannableString(text).apply {
            setSpan(
                SuggestionSpan(Locale.getDefault(), cleanAlts, SuggestionSpan.FLAG_EASY_CORRECT),
                0,
                text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        ic.commitText(spannable, 1)
    }

    /**
     * Checks Android 13+ EXTRA_IS_SENSITIVE flag on ClipDescription so password manager
     * copies are NEVER persisted into clipboard history.
     */
    fun isSensitiveClipDescription(description: ClipDescription?): Boolean {
        if (description == null) return false
        val extras = description.extras ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) return true
        }
        return extras.getBoolean("android.content.extra.IS_SENSITIVE", false)
    }

    /**
     * Raw KeyEvent fallback for TYPE_NULL editors (Termux, SSH, Games, legacy WebView).
     */
    fun sendRawCharFallback(ic: InputConnection, ch: Char): Boolean {
        return when (ch) {
            '\n' -> sendRawKey(ic, KeyEvent.KEYCODE_ENTER)
            '\t' -> sendRawKey(ic, KeyEvent.KEYCODE_TAB)
            ' ' -> sendRawKey(ic, KeyEvent.KEYCODE_SPACE)
            else -> ic.commitText(ch.toString(), 1)
        }
    }

    fun sendRawKey(ic: InputConnection, keyCode: Int): Boolean {
        val down = ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        val up = ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return down && up
    }
}

/**
 * Full-featured internal text buffer for in-IME editors (Inline Translate, AI Custom Prompt,
 * Emoji/Clipboard Search). Uses the EXACT same VietnameseCompositionState engine as host typing!
 */
data class InternalBufferState(
    val committedText: String = "",
    val viState: VietnameseCompositionState = VietnameseCompositionState()
) {
    val composingWord: String get() = viState.displayText
    val fullText: String get() = committedText + composingWord
}

object InternalBufferEditor {

    fun typeChar(
        state: InternalBufferState,
        rawChar: Char,
        uppercase: Boolean,
        isVietnamese: Boolean,
        inputMethod: InputMethodMode,
        languageMode: LanguageMode,
        modernTone: Boolean,
        autoRestoreEnglish: Boolean,
        telexAdvanced: Boolean
    ): InternalBufferState {
        val ch = if (uppercase) rawChar.uppercaseChar() else rawChar.lowercaseChar()
        val nextVi = if (isVietnamese) {
            VietnameseInputEngine.processKey(
                state = state.viState,
                typedChar = ch,
                mode = inputMethod,
                languageMode = languageMode,
                modernTonePlacement = modernTone,
                autoRestoreEnglish = autoRestoreEnglish,
                telexAdvancedEnabled = telexAdvanced,
                consonantShorthandEnabled = false
            )
        } else {
            state.viState.copy(
                rawKeys = state.viState.rawKeys + ch,
                displayText = state.viState.displayText + ch
            )
        }
        return state.copy(viState = nextVi)
    }

    fun typeSpace(state: InternalBufferState): InternalBufferState {
        return InternalBufferState(
            committedText = state.fullText + " ",
            viState = VietnameseCompositionState()
        )
    }

    fun typePunctuation(state: InternalBufferState, punct: String): InternalBufferState {
        return InternalBufferState(
            committedText = state.fullText + punct,
            viState = VietnameseCompositionState()
        )
    }

    fun insertText(state: InternalBufferState, text: String): InternalBufferState {
        if (text.isEmpty()) return state
        return InternalBufferState(
            committedText = state.fullText + text,
            viState = VietnameseCompositionState()
        )
    }

    fun applySuggestion(state: InternalBufferState, suggestion: String, addTrailingSpace: Boolean = true): InternalBufferState {
        val suffix = if (addTrailingSpace) " " else ""
        return InternalBufferState(
            committedText = state.committedText + suggestion + suffix,
            viState = VietnameseCompositionState()
        )
    }

    fun backspace(state: InternalBufferState, isVietnamese: Boolean): InternalBufferState {
        if (state.viState.displayText.isNotEmpty()) {
            val nextVi = if (isVietnamese) {
                VietnameseInputEngine.processBackspace(state.viState)
            } else {
                val dropped = state.viState.displayText.dropLast(1)
                VietnameseCompositionState(rawKeys = dropped, displayText = dropped)
            }
            return state.copy(viState = nextVi)
        }
        if (state.committedText.isEmpty()) return state
        val trimmed = state.committedText.dropLast(InputConnectionQuirks.lastGraphemeLength(state.committedText))
        // Re-attach trailing word into composing buffer so user can smoothly edit accents on previous word!
        val recovered = ComposingBufferRecovery.extractWordAtCursor(trimmed, "")
        return if (recovered != null && recovered.charsBeforeCursor > 0) {
            val prefix = trimmed.dropLast(recovered.charsBeforeCursor)
            InternalBufferState(
                committedText = prefix,
                viState = VietnameseCompositionState(
                    rawKeys = recovered.word,
                    displayText = recovered.word
                )
            )
        } else {
            InternalBufferState(committedText = trimmed)
        }
    }

    fun clear(): InternalBufferState = InternalBufferState()
}

/**
 * Multi-Touch 2-Thumb Key Rollover & Curved-Edge Palm Rejection tracker.
 * Commits finger 1 immediately when finger 2 touches down so rapid 2-thumb typing
 * NEVER drops characters or reverses key order!
 */
class KeyRolloverTracker {
    private val activePointers = LinkedHashMap<Long, String>()

    /**
     * Registers a new pointer down on [keyId]. Returns the list of earlier active keyIds
     * that must be immediately committed (rollover flush) in exact chronological order.
     */
    fun onPointerDown(pointerId: Long, keyId: String): List<String> {
        val toCommitNow = if (activePointers.isNotEmpty()) {
            val pending = activePointers.values.toList()
            activePointers.clear()
            pending
        } else {
            emptyList()
        }
        activePointers[pointerId] = keyId
        return toCommitNow
    }

    /**
     * Completes a pointer on ACTION_UP. Returns keyId if it hasn't already been committed by rollover.
     */
    fun onPointerUp(pointerId: Long): String? = activePointers.remove(pointerId)

    fun onPointerCancel(pointerId: Long) {
        activePointers.remove(pointerId)
    }

    fun reset() {
        activePointers.clear()
    }

    companion object {
        /**
         * Curved-edge palm rejection: ignores accidental large-area palm touches strictly
         * within [edgeWidthPx] of the left/right screen edge while letting normal finger taps pass.
         */
        fun isAccidentalEdgePalm(
            touchX: Float,
            surfaceWidth: Float,
            edgeWidthPx: Float,
            touchAreaRatio: Float
        ): Boolean {
            if (edgeWidthPx <= 0f || surfaceWidth <= 0f) return false
            val nearEdge = touchX < edgeWidthPx || touchX > (surfaceWidth - edgeWidthPx)
            return nearEdge && touchAreaRatio > 0.65f
        }
    }
}

/**
 * Prevents vibration motor buzzing when typing faster than 16ms/key
 * and respects Android system silent mode.
 */
class HapticThrottleGuard(private val minIntervalMs: Long = 18L) {
    private var lastVibrateMs: Long = 0L

    @Synchronized
    fun shouldVibrate(
        hapticEnabled: Boolean,
        ringerMode: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!hapticEnabled) return false
        if (ringerMode == AudioManager.RINGER_MODE_SILENT) return false
        if (nowMs - lastVibrateMs < minIntervalMs) return false
        lastVibrateMs = nowMs
        return true
    }
}

/**
 * Progressive Backspace Acceleration controller:
 * Starts at ~55ms/char, then transitions to word-delete acceleration after ~1.15 seconds.
 */
object ProgressiveBackspacePolicy {
    data class Step(val deleteWholeWord: Boolean, val nextDelayMs: Long)

    /** [speed] 2 là xóa nhanh gấp đôi. Giữ tới [wordStartMs] thì chuyển sang xóa cả từ. */
    fun nextStep(heldDurationMs: Long, progressiveEnabled: Boolean, speed: Float = 1f, wordStartMs: Long = 1150L): Step {
        fun every(ms: Long) = (ms / speed.coerceIn(0.5f, 2.5f)).toLong().coerceAtLeast(16L)
        if (!progressiveEnabled) return Step(deleteWholeWord = false, nextDelayMs = every(55L))
        return when {
            heldDurationMs < wordStartMs -> Step(deleteWholeWord = false, nextDelayMs = every(55L))
            heldDurationMs < wordStartMs + 1250L -> Step(deleteWholeWord = true, nextDelayMs = every(110L))
            else -> Step(deleteWholeWord = true, nextDelayMs = every(65L))
        }
    }
}

/**
 * Spacebar Cursor Deadzone, Momentum & 2D Axis-Assisted Trackpad controller.
 * Preserves post-deadzone momentum, adds gentle velocity acceleration on fast drags,
 * and supports decisive vertical movement on multiline editors while staying crisp in 1D.
 */
class SpacebarCursorController(
    private val deadzonePx: Float = 18f,
    private val baseStepPx: Float = 22f,
    private val verticalStepPx: Float = 44f
) {
    private var lockedHorizontal: Boolean = false
    private var accumX: Float = 0f
    private var accumY: Float = 0f

    fun reset() {
        lockedHorizontal = false
        accumX = 0f
        accumY = 0f
    }

    /**
     * Consumes drag delta (dx, dy) and returns how many horizontal cursor character steps to move (-N..+N).
     */
    fun onDrag(dx: Float, dy: Float, sensitivity: Float = 1.0f): Int =
        onDrag2D(dx, dy, sensitivity).first

    /**
     * Consumes drag delta (dx, dy) and returns (stepsX, stepsY) for 2D cursor navigation.
     */
    fun onDrag2D(dx: Float, dy: Float, sensitivity: Float = 1.0f): Pair<Int, Int> {
        accumX += dx
        accumY += dy
        if (!lockedHorizontal) {
            if (abs(accumX) < deadzonePx) return 0 to 0
            if (abs(accumY) > abs(accumX) * 1.15f) return 0 to 0
            lockedHorizontal = true
            // Preserve leftover momentum past deadzone instead of discarding the drag
            accumX = if (accumX > 0f) accumX - deadzonePx else accumX + deadzonePx
            accumY = 0f
        }
        val baseStep = (baseStepPx / sensitivity.coerceIn(0.5f, 2.0f)).coerceAtLeast(10f)
        // Mild velocity acceleration only on genuinely brisk swipes (> 2.5x step in a single event)
        val accelFactor = if (abs(dx) > baseStep * 2.5f) 0.72f else 1.0f
        val stepPx = (baseStep * accelFactor).coerceAtLeast(8f)
        val stepsX = (accumX / stepPx).toInt()
        if (stepsX != 0) {
            accumX -= stepsX * stepPx
            accumY = 0f
        }
        // Only emit vertical steps when vertical intent clearly outweighs minor horizontal wobble
        val vStep = (verticalStepPx / sensitivity.coerceIn(0.6f, 1.8f)).coerceAtLeast(26f)
        val stepsY = if (abs(accumY) >= vStep && abs(accumY) > abs(dx) * 1.25f) {
            val sy = (accumY / vStep).toInt()
            accumY -= sy * vStep
            sy
        } else {
            0
        }
        return stepsX to stepsY
    }

    val isActive: Boolean get() = lockedHorizontal
}
