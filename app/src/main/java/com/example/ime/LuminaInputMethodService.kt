package com.example.ime

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.VietnameseInputEngine
import com.example.ui.LiquidGlassKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState

/**
 * Native Android System InputMethodService for LuminaKey.
 * Reads local mirrored settings & shortcuts for zero-latency offline operation,
 * enforces Privacy Shield on sensitive password/OTP input types, and never logs keystrokes.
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

    private var settings by mutableStateOf(KeyboardSettings())
    private var shortcuts by mutableStateOf<List<TextShortcut>>(emptyList())
    private var recentEmojis by mutableStateOf<List<String>>(emptyList())

    private var composingWord by mutableStateOf("")
    private var isShifted by mutableStateOf(true)
    private var isCapsLock by mutableStateOf(false)
    private var isSymbolsLayer by mutableStateOf(false)
    private var isEmojiDrawerOpen by mutableStateOf(false)
    private var isQuickShortcutDrawerOpen by mutableStateOf(false)
    private var isToolbarPinned by mutableStateOf(true)
    private var isSensitiveField by mutableStateOf(false)
    private var localSuggestions by mutableStateOf<List<String>>(emptyList())
    private var spellFix by mutableStateOf<String?>(null)
    private var matchingShortcut by mutableStateOf<String?>(null)

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        mirror = LocalKeyboardMirror(applicationContext)
        reloadLocalConfig()
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                LuminaKeyTheme(settings = settings) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        LiquidGlassKeyboard(
                            settings = settings,
                            isShifted = isShifted,
                            isCapsLock = isCapsLock,
                            isSymbolsLayer = isSymbolsLayer,
                            isEmojiDrawerOpen = isEmojiDrawerOpen,
                            isAiPanelOpen = false,
                            isQuickShortcutDrawerOpen = isQuickShortcutDrawerOpen,
                            isToolbarPinned = isToolbarPinned,
                            isSensitiveField = isSensitiveField,
                            suggestions = localSuggestions,
                            aiSuggestions = emptyList(),
                            spellFix = spellFix,
                            matchingShortcutExpansion = matchingShortcut,
                            isFetchingAiSuggestions = false,
                            aiAssistState = AiAssistUiState.Idle,
                            recentEmojis = recentEmojis,
                            shortcuts = shortcuts,
                            showAiControls = false,
                            onCharKey = ::handleCharKey,
                            onPunctuationKey = ::handlePunctuation,
                            onBackspace = ::handleBackspace,
                            onSpace = ::handleSpace,
                            onCursorMove = ::handleCursorMove,
                            onEnter = ::handleEnter,
                            onShift = ::handleShift,
                            onToggleToolbar = {
                                if (isEmojiDrawerOpen || isQuickShortcutDrawerOpen) {
                                    isEmojiDrawerOpen = false
                                    isQuickShortcutDrawerOpen = false
                                    isToolbarPinned = true
                                } else {
                                    isToolbarPinned = !isToolbarPinned
                                }
                            },
                            onToggleSymbols = {
                                isSymbolsLayer = !isSymbolsLayer
                                isEmojiDrawerOpen = false
                                isQuickShortcutDrawerOpen = false
                            },
                            onToggleEmoji = {
                                isEmojiDrawerOpen = !isEmojiDrawerOpen
                                isQuickShortcutDrawerOpen = false
                            },
                            onToggleAiPanel = {},
                            onToggleQuickShortcuts = {
                                isQuickShortcutDrawerOpen = !isQuickShortcutDrawerOpen
                                isEmojiDrawerOpen = false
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
                            onSuggestionClick = ::handleSuggestionPicked,
                            onEmojiClick = ::handleEmojiSelected,
                            onQuickShortcutInsert = ::handleQuickShortcutInsert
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
        isEmojiDrawerOpen = false
        isQuickShortcutDrawerOpen = false
        isToolbarPinned = true
        isSymbolsLayer = false
        isSensitiveField = detectSensitiveInput(editorInfo)
        isShifted = !isSensitiveField
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        commitComposingRaw()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    private fun reloadLocalConfig() {
        settings = mirror.loadSettings()
        shortcuts = mirror.loadShortcuts()
        recentEmojis = mirror.loadRecentEmojis()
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

    private fun handleCharKey(rawChar: Char) {
        val ic = currentInputConnection ?: return
        val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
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

    private fun handleCursorMove(delta: Int) {
        if (delta == 0) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(delta)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        refreshSuggestions()
    }

    private fun handleQuickShortcutInsert(expansion: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText("$expansion ", 1)
        isQuickShortcutDrawerOpen = false
        isToolbarPinned = false
        refreshSuggestions()
    }

    private fun handleSpace() {
        val ic = currentInputConnection ?: return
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
