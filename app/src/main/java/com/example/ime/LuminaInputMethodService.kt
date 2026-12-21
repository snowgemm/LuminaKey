package com.example.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.data.ClipboardItem
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.data.TextShortcut
import com.example.engine.VietnameseInputEngine
import com.example.ui.LiquidGlassKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputController
import com.example.voice.VoiceInputState

/**
 * Native Android System InputMethodService for LuminaKey.
 * Full Gboard feature suite offline-first: Telex/VNI, Glide Typing, Swipe-to-Delete + Undo,
 * Local Clipboard Manager (pin + 1h auto-expiry), 4-Way Text Editing Panel, Numpad,
 * 3-Tab Expression Drawer (Emoji/Kaomoji/Symbols), Native Voice Typing, Floating Mode, & Inline Resize.
 */
class LuminaInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var mirror: LocalKeyboardMirror
    private lateinit var voiceController: VoiceInputController

    private var settings by mutableStateOf(KeyboardSettings())
    private var featurePrefs by mutableStateOf(GboardFeaturePrefs())
    private var shortcuts by mutableStateOf<List<TextShortcut>>(emptyList())
    private var recentEmojis by mutableStateOf<List<String>>(emptyList())
    private var clipboardItems by mutableStateOf<List<ClipboardItem>>(emptyList())
    private var freshClipboardChip by mutableStateOf<String?>(null)
    private var lastSyncedSystemClip: String? = null

    private var composingWord by mutableStateOf("")
    private var isShifted by mutableStateOf(true)
    private var isCapsLock by mutableStateOf(false)
    private var isSymbolsLayer by mutableStateOf(false)
    private var panelMode by mutableStateOf(KeyboardPanelMode.NONE)
    private var isToolbarPinned by mutableStateOf(true)
    private var isSensitiveField by mutableStateOf(false)
    private var isSelectionActive by mutableStateOf(false)
    private var localSuggestions by mutableStateOf<List<String>>(emptyList())
    private var spellFix by mutableStateOf<String?>(null)
    private var matchingShortcut by mutableStateOf<String?>(null)
    private var lastDeletedWordUndo by mutableStateOf<String?>(null)

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        mirror = LocalKeyboardMirror(applicationContext)
        voiceController = VoiceInputController(
            context = applicationContext,
            onFinalText = ::handleVoiceFinalText
        )
        reloadLocalConfig()
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val voiceState by voiceController.state.collectAsStateWithLifecycle()
                LuminaKeyTheme(settings = settings) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        LiquidGlassKeyboard(
                            settings = settings,
                            featurePrefs = featurePrefs,
                            isShifted = isShifted,
                            isCapsLock = isCapsLock,
                            isSymbolsLayer = isSymbolsLayer,
                            panelMode = panelMode,
                            isToolbarPinned = isToolbarPinned,
                            isSensitiveField = isSensitiveField,
                            isSelectionActive = isSelectionActive,
                            suggestions = localSuggestions,
                            aiSuggestions = emptyList(),
                            spellFix = spellFix,
                            matchingShortcutExpansion = matchingShortcut,
                            freshClipboardChip = freshClipboardChip,
                            lastDeletedWordUndo = lastDeletedWordUndo,
                            isFetchingAiSuggestions = false,
                            aiAssistState = AiAssistUiState.Idle,
                            inlineTranslateState = InlineTranslateState(),
                            voiceState = voiceState,
                            recentEmojis = recentEmojis,
                            shortcuts = shortcuts,
                            clipboardItems = clipboardItems,
                            showAiControls = false,
                            onCharKey = ::handleCharKey,
                            onPunctuationKey = ::handlePunctuation,
                            onGlideWord = ::handleGlideWord,
                            onBackspace = ::handleBackspace,
                            onDeleteWord = ::handleDeleteWord,
                            onUndoDeletedWord = ::handleUndoDeletedWord,
                            onSpace = ::handleSpace,
                            onCursorMove = ::handleCursorMove,
                            onEnter = ::handleEnter,
                            onShift = ::handleShift,
                            onToggleToolbar = {
                                if (panelMode != KeyboardPanelMode.NONE) {
                                    panelMode = KeyboardPanelMode.NONE
                                    isToolbarPinned = true
                                } else {
                                    isToolbarPinned = !isToolbarPinned
                                }
                            },
                            onSelectPanel = { target ->
                                val next = if (panelMode == target) KeyboardPanelMode.NONE else target
                                if (next == KeyboardPanelMode.CLIPBOARD) {
                                    clipboardItems = mirror.loadClipboardItems()
                                }
                                panelMode = next
                                if (next != KeyboardPanelMode.NONE) {
                                    isSymbolsLayer = false
                                }
                            },
                            onToggleSymbols = {
                                isSymbolsLayer = !isSymbolsLayer
                                panelMode = KeyboardPanelMode.NONE
                            },
                            onToggleInputMethod = {
                                val next = if (InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.TELEX) {
                                    InputMethodMode.VNI
                                } else {
                                    InputMethodMode.TELEX
                                }
                                settings = settings.copy(inputMethod = next.name)
                                mirror.saveSettings(settings)
                            },
                            onCycleLanguage = {
                                val next = when (LanguageMode.fromRaw(settings.languageMode)) {
                                    LanguageMode.VI -> LanguageMode.EN
                                    LanguageMode.EN -> LanguageMode.VI_EN
                                    LanguageMode.VI_EN -> LanguageMode.VI
                                }
                                settings = settings.copy(languageMode = next.name)
                                mirror.saveSettings(settings)
                                refreshSuggestions()
                            },
                            onSetOneHanded = { mode ->
                                settings = settings.copy(oneHandedMode = mode.name)
                                mirror.saveSettings(settings)
                            },
                            onToggleIncognito = {
                                settings = settings.copy(incognitoMode = !settings.incognitoMode)
                                mirror.saveSettings(settings)
                                refreshSuggestions()
                            },
                            onToggleFloating = {
                                featurePrefs = featurePrefs.copy(floatingKeyboardMode = !featurePrefs.floatingKeyboardMode)
                                mirror.saveGboardFeaturePrefs(featurePrefs)
                            },
                            onHeightScaleChange = { scale ->
                                settings = settings.copy(keyboardHeightScale = scale.toDouble().coerceIn(0.8, 1.3))
                                mirror.saveSettings(settings)
                            },
                            onVoiceToggle = ::handleVoiceToggle,
                            onSuggestionClick = ::handleSuggestionPicked,
                            onEmojiClick = ::handleEmojiSelected,
                            onQuickShortcutInsert = ::handleQuickShortcutInsert,
                            onClipboardPaste = ::handleClipboardPaste,
                            onClipboardTogglePin = { id ->
                                clipboardItems = mirror.togglePinClipboardItem(id)
                            },
                            onClipboardDelete = { id ->
                                clipboardItems = mirror.deleteClipboardItem(id)
                            },
                            onClipboardAddManual = { text ->
                                clipboardItems = mirror.addClipboardItem(text = text, pinned = true)
                            },
                            onClipboardClearUnpinned = {
                                clipboardItems = mirror.clearUnpinnedClipboardItems()
                                freshClipboardChip = null
                            },
                            onClipboardToggleEnabled = { enabled ->
                                featurePrefs = featurePrefs.copy(clipboardHistoryEnabled = enabled)
                                mirror.saveGboardFeaturePrefs(featurePrefs)
                            },
                            onTextEditAction = ::handleTextEditAction
                        )
                    }
                }
            }
        }

        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
        return composeView
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        reloadLocalConfig()
        composingWord = ""
        panelMode = KeyboardPanelMode.NONE
        isToolbarPinned = true
        isSymbolsLayer = false
        isSelectionActive = false
        lastDeletedWordUndo = null
        isSensitiveField = detectSensitiveInput(editorInfo)
        isShifted = !isSensitiveField
        syncSystemClipboardIfAllowed()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.stopListening()
        commitComposingRaw()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceController.release()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    private fun reloadLocalConfig() {
        settings = mirror.loadSettings()
        featurePrefs = mirror.loadGboardFeaturePrefs()
        shortcuts = mirror.loadShortcuts()
        recentEmojis = mirror.loadRecentEmojis()
        clipboardItems = mirror.loadClipboardItems()
    }

    private fun syncSystemClipboardIfAllowed() {
        if (isSensitiveField || settings.incognitoMode || !featurePrefs.clipboardHistoryEnabled) {
            freshClipboardChip = null
            return
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val isSensitiveClip = clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true
            if (isSensitiveClip) return
            val text = clip.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty() && text != lastSyncedSystemClip) {
                lastSyncedSystemClip = text
                clipboardItems = mirror.addClipboardItem(text = text, pinned = false)
                freshClipboardChip = text
            }
        } catch (_: Exception) {
        }
    }

    private fun detectSensitiveInput(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputClass = info.inputType and InputType.TYPE_MASK_CLASS
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        val isTextPassword = inputClass == InputType.TYPE_CLASS_TEXT && (
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            )
        val isNumPassword = inputClass == InputType.TYPE_CLASS_NUMBER &&
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val noPersonalized = (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        return isTextPassword || isNumPassword || noPersonalized
    }

    private fun handleVoiceToggle() {
        if (voiceController.state.value is VoiceInputState.Listening) {
            voiceController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceController.startListening(LanguageMode.fromRaw(settings.languageMode))
        } else {
            Toast.makeText(
                this,
                "Mở LuminaKey và nhấn nút Micro để cấp quyền giọng nói.",
                Toast.LENGTH_SHORT
            ).show()
            try {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun handleVoiceFinalText(spoken: String) {
        val ic = currentInputConnection ?: return
        val clean = spoken.trim()
        if (clean.isEmpty()) return
        commitComposingRaw()
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        ic.commitText("$sep$clean ", 1)
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleCharKey(rawChar: Char) {
        val ic = currentInputConnection ?: return
        val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
        lastDeletedWordUndo = null
        if (isSensitiveField) {
            ic.commitText(ch.toString(), 1)
            if (!isCapsLock) isShifted = false
            return
        }

        val mode = InputMethodMode.fromRaw(settings.inputMethod)
        val lang = LanguageMode.fromRaw(settings.languageMode)
        composingWord = VietnameseInputEngine.processChar(
            currentWord = composingWord,
            typedChar = ch,
            mode = mode,
            languageMode = lang
        )
        ic.setComposingText(composingWord, 1)
        if (!isCapsLock) isShifted = false
        isToolbarPinned = false
        refreshSuggestions()
    }

    private fun handleGlideWord(candidates: List<String>) {
        if (candidates.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val best = candidates.first()
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        ic.commitText("$sep$best ", 1)
        if (!isCapsLock) isShifted = false
        isToolbarPinned = false
        lastDeletedWordUndo = null
        localSuggestions = candidates
    }

    private fun handleDeleteWord() {
        val ic = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            lastDeletedWordUndo = composingWord
            composingWord = ""
            ic.commitText("", 1)
            refreshSuggestions()
            return
        }
        val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = before.length - idx
        if (deleteCount > 0) {
            lastDeletedWordUndo = before.substring(idx)
            ic.deleteSurroundingText(deleteCount, 0)
        }
        refreshSuggestions()
    }

    private fun handleUndoDeletedWord() {
        val undoText = lastDeletedWordUndo ?: return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(undoText, 1)
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleCursorMove(delta: Int) {
        if (delta == 0) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(delta)) {
            sendDpadKey(keyCode, withShift = false)
        }
        refreshSuggestions()
    }

    private fun handleTextEditAction(action: TextEditAction) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        when (action) {
            TextEditAction.LEFT -> sendDpadKey(KeyEvent.KEYCODE_DPAD_LEFT, withShift = isSelectionActive)
            TextEditAction.RIGHT -> sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = isSelectionActive)
            TextEditAction.UP -> sendDpadKey(KeyEvent.KEYCODE_DPAD_UP, withShift = isSelectionActive)
            TextEditAction.DOWN -> sendDpadKey(KeyEvent.KEYCODE_DPAD_DOWN, withShift = isSelectionActive)
            TextEditAction.HOME -> sendDpadKey(KeyEvent.KEYCODE_MOVE_HOME, withShift = isSelectionActive)
            TextEditAction.END -> sendDpadKey(KeyEvent.KEYCODE_MOVE_END, withShift = isSelectionActive)
            TextEditAction.TOGGLE_SELECT -> isSelectionActive = !isSelectionActive
            TextEditAction.SELECT_ALL -> {
                ic.performContextMenuAction(android.R.id.selectAll)
                isSelectionActive = true
            }
            TextEditAction.COPY -> {
                ic.performContextMenuAction(android.R.id.copy)
                isSelectionActive = false
                syncSystemClipboardIfAllowed()
            }
            TextEditAction.CUT -> {
                ic.performContextMenuAction(android.R.id.cut)
                isSelectionActive = false
                syncSystemClipboardIfAllowed()
            }
            TextEditAction.PASTE -> {
                ic.performContextMenuAction(android.R.id.paste)
                isSelectionActive = false
            }
        }
        refreshSuggestions()
    }

    private fun sendDpadKey(keyCode: Int, withShift: Boolean) {
        val ic = currentInputConnection ?: return
        val meta = if (withShift) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        val now = android.os.SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    private fun handleClipboardPaste(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
        freshClipboardChip = null
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleQuickShortcutInsert(expansion: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText("$expansion ", 1)
        panelMode = KeyboardPanelMode.NONE
        isToolbarPinned = false
        refreshSuggestions()
    }

    private fun handleSpace() {
        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        if (composingWord.isNotEmpty() && !isSensitiveField) {
            val lang = LanguageMode.fromRaw(settings.languageMode)
            var out = composingWord
            val sc = VietnameseInputEngine.findMatchingShortcut(out, shortcuts)
            if (sc != null) {
                out = sc.expansion
            } else if (settings.autoSpellCheck) {
                VietnameseInputEngine.suggestAutoCorrection(out, lang)?.let { out = it }
            }
            ic.commitText("$out ", 1)
            composingWord = ""
        } else {
            ic.commitText(" ", 1)
        }
        refreshSuggestions()
    }

    private fun handlePunctuation(symbol: String) {
        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        if (composingWord.isNotEmpty()) {
            ic.commitText(composingWord + symbol, 1)
            composingWord = ""
        } else {
            ic.commitText(symbol, 1)
        }
        if (symbol == "." || symbol == "!" || symbol == "?") {
            isShifted = true
        }
        refreshSuggestions()
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            composingWord = composingWord.dropLast(1)
            if (composingWord.isEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.setComposingText(composingWord, 1)
            }
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        refreshSuggestions()
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        isShifted = true
        refreshSuggestions()
    }

    private fun handleShift() {
        when {
            isCapsLock -> {
                isCapsLock = false
                isShifted = false
            }
            isShifted -> {
                isCapsLock = true
                isShifted = true
            }
            else -> isShifted = true
        }
    }

    private fun handleSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        ic.commitText("$word ", 1)
        composingWord = ""
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(emoji, 1)
        if (!isSensitiveField && !settings.incognitoMode) {
            val updated = (listOf(emoji) + recentEmojis.filterNot { it == emoji }).take(24)
            recentEmojis = updated
            mirror.saveRecentEmojis(updated)
        }
    }

    private fun commitComposingRaw() {
        val ic = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            ic.commitText(composingWord, 1)
            composingWord = ""
        }
    }

    private fun refreshSuggestions() {
        if (isSensitiveField) {
            localSuggestions = emptyList()
            spellFix = null
            matchingShortcut = null
            return
        }
        val lang = LanguageMode.fromRaw(settings.languageMode)
        matchingShortcut = VietnameseInputEngine.findMatchingShortcut(composingWord, shortcuts)?.expansion
        spellFix = if (settings.autoSpellCheck) {
            VietnameseInputEngine.suggestAutoCorrection(composingWord, lang)
        } else {
            null
        }
        val beforeText = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        localSuggestions = VietnameseInputEngine.getLocalSuggestions(
            fullText = beforeText,
            composingWord = composingWord,
            shortcuts = shortcuts,
            languageMode = lang,
            autoSpellCheck = settings.autoSpellCheck
        )
    }
}
