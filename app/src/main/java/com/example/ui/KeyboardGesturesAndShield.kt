package com.example.ui

import android.graphics.Rect as AndroidRect
import android.os.Build
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * Pure Kotlin helpers for IME system gesture exclusion, stable viewport sizing,
 * Android 7–16 nav bar compatibility, live swipe-delete preview spans, and line jumps.
 */
internal object KeyboardGesturesAndShield {

    /**
     * Android 10+ (API 29+) exempts InputMethodService from the 200dp vertical cap on
     * systemGestureExclusionRects, so excluding the full keyboard rect protects Row 1,
     * Number Row, TopStrip, Clipboard, and Backspace edge swipes from accidental system Back.
     */
    fun exclusionRectsFor(
        widthPx: Int,
        heightPx: Int,
        isFloating: Boolean,
        floatingRect: AndroidRect? = null
    ): List<AndroidRect> {
        if (isFloating) {
            val rect = floatingRect
            return if (rect != null && !rect.isEmpty) listOf(AndroidRect(rect)) else emptyList()
        }
        if (widthPx <= 0 || heightPx <= 0) return emptyList()
        return listOf(AndroidRect(0, 0, widthPx, heightPx))
    }

    /**
     * Resolves the true viewport space for docked IME layout without ever reading
     * the IME window's own WRAP_CONTENT height (~280–340dp) as screen height.
     */
    fun resolveImeViewportSpace(
        maxWidthDp: Dp,
        displayHeightPx: Int,
        density: Float
    ): DpSize {
        val safeDensity = density.coerceAtLeast(1f)
        val screenHeightDp = (displayHeightPx / safeDensity).coerceAtLeast(320f).dp
        return DpSize(maxWidthDp, screenHeightDp)
    }

    /**
     * Android 7.0–7.1 (API 24–25) does not support dark navigation bar icons
     * (SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR was added in API 26), so light themes need
     * a subtle dark scrim under the navigation bar to keep 3-button icons legible.
     */
    fun needsLegacyLightNavScrim(sdkInt: Int, bottomStripIsLight: Boolean): Boolean =
        sdkInt < Build.VERSION_CODES.O && bottomStripIsLight

    /**
     * Computes the exact [start, end) range of [wordCount] words before [cursorPos]
     * for live Backspace left-swipe highlighting. Returns null if no characters to select.
     */
    fun swipeDeletePreviewRange(beforeText: String, wordCount: Int, cursorPos: Int): IntRange? {
        if (wordCount <= 0 || beforeText.isEmpty() || cursorPos <= 0) return null
        var idx = beforeText.length
        var remaining = wordCount
        while (remaining > 0 && idx > 0) {
            while (idx > 0 && beforeText[idx - 1].isWhitespace()) idx--
            while (idx > 0 && !beforeText[idx - 1].isWhitespace()) idx--
            remaining--
        }
        val deleteLen = beforeText.length - idx
        if (deleteLen <= 0) return null
        val start = (cursorPos - deleteLen).coerceAtLeast(0)
        return if (start < cursorPos) start until cursorPos else null
    }

    /**
     * Computes exact cursor offset for start-of-line (HOME) or end-of-line (END)
     * based on surrounding text, so line navigation works reliably even in apps that
     * ignore KEYCODE_MOVE_HOME / KEYCODE_MOVE_END.
     * Returns null if no newline was found and the surrounding text hit [windowSize],
     * allowing the caller to fall back to system KEYCODE_MOVE_HOME / KEYCODE_MOVE_END.
     */
    fun lineBoundaryOffset(
        beforeText: String,
        afterText: String,
        cursorPos: Int,
        toEnd: Boolean,
        windowSize: Int = Int.MAX_VALUE
    ): Int? {
        if (cursorPos < 0) return null
        return if (!toEnd) {
            val nl = beforeText.lastIndexOf('\n')
            if (nl < 0 && beforeText.length >= windowSize && cursorPos > beforeText.length) {
                return null
            }
            val charsToLineStart = if (nl >= 0) beforeText.length - nl - 1 else beforeText.length
            (cursorPos - charsToLineStart).coerceAtLeast(0)
        } else {
            val nl = afterText.indexOf('\n')
            if (nl < 0 && afterText.length >= windowSize) {
                return null
            }
            val charsToLineEnd = if (nl >= 0) nl else afterText.length
            cursorPos + charsToLineEnd
        }
    }

    /**
     * Computes a grapheme-cluster-safe target UTF-16 offset when stepping the cursor
     * by [steps] visible characters from [pos], never splitting surrogate pairs,
     * regional-indicator flags, skin-tone modifiers, or ZWJ emoji sequences.
     */
    fun graphemeTarget(before: String, after: String, pos: Int, steps: Int): Int {
        if (steps == 0) return pos
        val full = before + after
        val chars = java.text.BreakIterator.getCharacterInstance().apply { setText(full) }
        var at = before.length
        for (n in 1..kotlin.math.abs(steps)) {
            val next = if (steps > 0) chars.following(at) else chars.preceding(at)
            if (next == java.text.BreakIterator.DONE) break
            at = next
        }
        return (pos + at - before.length).coerceAtLeast(0)
    }

    /**
     * True when [inputType] represents a multi-line text editor that can safely accept
     * vertical cursor steps from 2D spacebar trackpad drags.
     */
    fun isMultiLineEditor(inputType: Int): Boolean {
        val multiMask = android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            android.text.InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE
        return (inputType and multiMask) != 0
    }

    /**
     * True when the current non-whitespace token immediately before the cursor is a
     * technical token (URL, www., email/handle, file path, or snake_case identifier)
     * so Vietnamese diacritics are temporarily bypassed until the next whitespace.
     */
    fun shouldBypassVietnameseForTechnicalContext(beforeCursor: String): Boolean {
        if (beforeCursor.isEmpty()) return false
        var start = beforeCursor.length
        while (start > 0 && !beforeCursor[start - 1].isWhitespace()) start--
        val token = beforeCursor.substring(start)
        if (token.isEmpty()) return false
        if ("://" in token || '@' in token || '/' in token || '_' in token) return true
        return token.lowercase(java.util.Locale.ROOT).startsWith("www.")
    }

    /**
     * True when inserting a suggestion/autocorrect should omit a trailing space because
     * the character immediately after the cursor is already whitespace.
     */
    fun shouldAppendTrailingSpace(afterCursor: String): Boolean {
        val next = afterCursor.firstOrNull() ?: return true
        return !next.isWhitespace()
    }
}
