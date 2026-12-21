package com.example.viewmodel

import android.content.Context
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistAction
import com.example.ai.AiStreamEvent
import com.example.ai.LuminaAiService
import com.example.data.CustomThemePreset
import com.example.data.InputMethodMode
import com.example.data.KeyboardRepository
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.data.ShortcutCategory
import com.example.data.TextShortcut
import com.example.data.ThemeMode
import com.example.engine.VietnameseInputEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "LuminaViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiAssistUiState {
    data object Idle : AiAssistUiState
    data class Thinking(val action: AiAssistAction) : AiAssistUiState
    data class Streaming(val action: AiAssistAction, val partialText: String) : AiAssistUiState
    data class Success(val action: AiAssistAction, val resultText: String) : AiAssistUiState
    data class Error(val action: AiAssistAction, val message: String) : AiAssistUiState
}

data class PlaygroundState(
    val committedText: String = "",
    val cursorPosition: Int = 0,
    val composingWord: String = "",
    val isShifted: Boolean = true,
    val isCapsLock: Boolean = false,
    val isSymbolsLayer: Boolean = false,
    val isEmojiDrawerOpen: Boolean = false,
    val isAiPanelOpen: Boolean = false,
    val isQuickShortcutDrawerOpen: Boolean = false,
    val isToolbarPinned: Boolean = true,
    val isSensitivePreviewMode: Boolean = false,
    val localSuggestions: List<String> = listOf("Xin chào", "Cảm ơn", "Hôm nay", "Được nhé"),
    val aiSuggestions: List<String> = emptyList(),
    val spellFixSuggestion: String? = null,
    val matchingShortcutExpansion: String? = null,
    val isFetchingAiSuggestions: Boolean = false
) {
    val safeCursor: Int
        get() = cursorPosition.coerceIn(0, committedText.length)

    val beforeCursorText: String
        get() = committedText.substring(0, safeCursor)

    val afterCursorText: String
        get() = committedText.substring(safeCursor)

    val fullDisplayText: String
        get() = beforeCursorText + composingWord + afterCursorText
}

data class ImeStatus(
    val isEnabledInSystem: Boolean = false,
    val isSelectedDefault: Boolean = false
)

class LuminaViewModel(
    private val repository: KeyboardRepository,
    private val aiService: LuminaAiService = LuminaAiService()
) : ViewModel() {

    private val _localSettings = MutableStateFlow(repository.loadLocalSettingsFallback())

    val settingsState: StateFlow<DataUiState<KeyboardSettings>> = repository.observeSettings()
        .map<KeyboardSettings, DataUiState<KeyboardSettings>> { remote ->
            _localSettings.value = remote
            DataUiState.Success(remote)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(DataUiState.Error(root.message ?: "Không thể đồng bộ cấu hình bàn phím."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Success(_localSettings.value)
        )

    val activeSettings: StateFlow<KeyboardSettings> = _localSettings.asStateFlow()

    val shortcutsState: StateFlow<DataUiState<List<TextShortcut>>> = repository.observeShortcuts()
        .map<List<TextShortcut>, DataUiState<List<TextShortcut>>> { list ->
            DataUiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(DataUiState.Error(root.message ?: "Không thể tải danh sách gõ tắt."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val themesState: StateFlow<DataUiState<List<CustomThemePreset>>> = repository.observeThemes()
        .map<List<CustomThemePreset>, DataUiState<List<CustomThemePreset>>> { list ->
            DataUiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(DataUiState.Error(root.message ?: "Không thể tải danh sách chủ đề cá nhân."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    private val _playground = MutableStateFlow(PlaygroundState())
    val playground: StateFlow<PlaygroundState> = _playground.asStateFlow()

    private val _aiAssistState = MutableStateFlow<AiAssistUiState>(AiAssistUiState.Idle)
    val aiAssistState: StateFlow<AiAssistUiState> = _aiAssistState.asStateFlow()

    private val _recentEmojis = MutableStateFlow(repository.loadRecentEmojis())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var suggestionJob: Job? = null
    private var deepAssistJob: Job? = null
    private var settingsSaveJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedDefaultShortcutsIfEmpty()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun refreshImeStatus(context: Context) {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledList = imm?.enabledInputMethodList.orEmpty()
            val pkg = context.packageName
            val enabled = enabledList.any { it.packageName == pkg }
            val currentDefault = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
            val selected = currentDefault.contains(pkg)
            _imeStatus.value = ImeStatus(
                isEnabledInSystem = enabled,
                isSelectedDefault = selected
            )
        } catch (e: Exception) {
            Log.w(VM_TAG, "Unable to query IME status", e)
        }
    }

    private fun currentShortcuts(): List<TextShortcut> {
        return (shortcutsState.value as? DataUiState.Success)?.data.orEmpty()
    }

    // --- Settings Updates (optimistic local + debounced Firestore sync) ---

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        val updated = transform(_localSettings.value)
        _localSettings.value = updated
        if (updated.incognitoMode || updated.offlinePrivacyMode) {
            suggestionJob?.cancel()
            _playground.update {
                it.copy(aiSuggestions = emptyList(), isFetchingAiSuggestions = false)
            }
        }
        refreshLocalSuggestions()
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            delay(280L)
            val result = repository.saveSettings(updated)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Lỗi đồng bộ cấu hình."
            }
        }
    }

    fun toggleInputMethod() {
        updateSettings {
            val next = if (InputMethodMode.fromRaw(it.inputMethod) == InputMethodMode.TELEX) {
                InputMethodMode.VNI
            } else {
                InputMethodMode.TELEX
            }
            it.copy(inputMethod = next.name)
        }
    }

    fun cycleLanguageMode() {
        updateSettings {
            val next = when (LanguageMode.fromRaw(it.languageMode)) {
                LanguageMode.VI -> LanguageMode.EN
                LanguageMode.EN -> LanguageMode.VI_EN
                LanguageMode.VI_EN -> LanguageMode.VI
            }
            it.copy(languageMode = next.name)
        }
    }

    fun cycleOneHandedMode() {
        updateSettings {
            val next = when (OneHandedMode.fromRaw(it.oneHandedMode)) {
                OneHandedMode.NONE -> OneHandedMode.RIGHT
                OneHandedMode.RIGHT -> OneHandedMode.LEFT
                OneHandedMode.LEFT -> OneHandedMode.NONE
            }
            it.copy(oneHandedMode = next.name)
        }
    }

    fun setOneHandedMode(mode: OneHandedMode) {
        updateSettings { it.copy(oneHandedMode = mode.name) }
    }

    fun toggleIncognitoMode() {
        updateSettings { it.copy(incognitoMode = !it.incognitoMode) }
    }

    // --- Live Studio Keyboard Input Handlers ---

    fun onKeyCharacter(rawChar: Char) {
        val settings = _localSettings.value
        val state = _playground.value
        val ch = if (state.isShifted || state.isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()

        val mode = InputMethodMode.fromRaw(settings.inputMethod)
        val lang = LanguageMode.fromRaw(settings.languageMode)

        val newComposing = if (state.isSensitivePreviewMode) {
            state.composingWord + ch
        } else {
            VietnameseInputEngine.processChar(
                currentWord = state.composingWord,
                typedChar = ch,
                mode = mode,
                languageMode = lang
            )
        }

        val nextShift = if (state.isCapsLock) true else false
        _playground.update {
            it.copy(
                composingWord = newComposing,
                isShifted = nextShift,
                isToolbarPinned = false,
                isQuickShortcutDrawerOpen = false
            )
        }
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun onSpacePressed() {
        val settings = _localSettings.value
        val state = _playground.value
        val lang = LanguageMode.fromRaw(settings.languageMode)
        val shortcuts = currentShortcuts()

        var wordToCommit = state.composingWord
        if (wordToCommit.isNotEmpty() && !state.isSensitivePreviewMode) {
            val shortcut = VietnameseInputEngine.findMatchingShortcut(wordToCommit, shortcuts)
            if (shortcut != null) {
                wordToCommit = shortcut.expansion
            } else if (settings.autoSpellCheck) {
                val fixed = VietnameseInputEngine.suggestAutoCorrection(wordToCommit, lang)
                if (fixed != null) {
                    wordToCommit = fixed
                }
            }
        }

        val insertChunk = "$wordToCommit "
        val before = state.beforeCursorText
        val after = state.afterCursorText
        val newCommitted = before + insertChunk + after
        val newCursor = before.length + insertChunk.length
        val trimmedBefore = (before + insertChunk).trimEnd()
        val shouldAutoCap = trimmedBefore.endsWith(".") ||
            trimmedBefore.endsWith("!") ||
            trimmedBefore.endsWith("?")

        _playground.update {
            it.copy(
                committedText = newCommitted,
                cursorPosition = newCursor,
                composingWord = "",
                isShifted = it.isCapsLock || shouldAutoCap,
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun onEnterPressed() {
        val state = _playground.value
        val insertChunk = "${state.composingWord}\n"
        val before = state.beforeCursorText
        val after = state.afterCursorText
        val newCommitted = before + insertChunk + after
        _playground.update {
            it.copy(
                committedText = newCommitted,
                cursorPosition = before.length + insertChunk.length,
                composingWord = "",
                isShifted = true
            )
        }
        refreshLocalSuggestions()
    }

    fun onBackspacePressed() {
        val state = _playground.value
        if (state.composingWord.isNotEmpty()) {
            _playground.update { it.copy(composingWord = it.composingWord.dropLast(1)) }
        } else if (state.safeCursor > 0) {
            val before = state.beforeCursorText.dropLast(1)
            val after = state.afterCursorText
            val updated = before + after
            _playground.update {
                it.copy(
                    committedText = updated,
                    cursorPosition = before.length,
                    isShifted = before.isEmpty() || it.isCapsLock
                )
            }
        }
        refreshLocalSuggestions()
    }

    fun onPunctuationPressed(symbol: String) {
        val state = _playground.value
        val insertChunk = state.composingWord + symbol
        val before = state.beforeCursorText
        val after = state.afterCursorText
        val newCommitted = before + insertChunk + after
        val autoCap = symbol == "." || symbol == "!" || symbol == "?"
        _playground.update {
            it.copy(
                committedText = newCommitted,
                cursorPosition = before.length + insertChunk.length,
                composingWord = "",
                isShifted = it.isCapsLock || autoCap,
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
    }

    fun moveCursor(delta: Int) {
        if (delta == 0) return
        _playground.update { state ->
            val mergedCommitted = if (state.composingWord.isNotEmpty()) {
                state.beforeCursorText + state.composingWord + state.afterCursorText
            } else {
                state.committedText
            }
            val baseCursor = state.safeCursor + state.composingWord.length
            val nextCursor = (baseCursor + delta).coerceIn(0, mergedCommitted.length)
            state.copy(
                committedText = mergedCommitted,
                cursorPosition = nextCursor,
                composingWord = ""
            )
        }
        refreshLocalSuggestions()
    }

    fun onShiftPressed() {
        _playground.update { state ->
            when {
                state.isCapsLock -> state.copy(isCapsLock = false, isShifted = false)
                state.isShifted -> state.copy(isCapsLock = true, isShifted = true)
                else -> state.copy(isShifted = true)
            }
        }
    }

    fun toggleToolbarPinned() {
        _playground.update { state ->
            if (state.isEmojiDrawerOpen || state.isAiPanelOpen || state.isQuickShortcutDrawerOpen) {
                state.copy(
                    isEmojiDrawerOpen = false,
                    isAiPanelOpen = false,
                    isQuickShortcutDrawerOpen = false,
                    isToolbarPinned = true
                )
            } else {
                state.copy(isToolbarPinned = !state.isToolbarPinned)
            }
        }
    }

    fun toggleSymbolsLayer() {
        _playground.update {
            it.copy(
                isSymbolsLayer = !it.isSymbolsLayer,
                isEmojiDrawerOpen = false,
                isQuickShortcutDrawerOpen = false
            )
        }
    }

    fun toggleEmojiDrawer() {
        _playground.update {
            it.copy(
                isEmojiDrawerOpen = !it.isEmojiDrawerOpen,
                isAiPanelOpen = false,
                isQuickShortcutDrawerOpen = false
            )
        }
    }

    fun toggleAiPanel() {
        _playground.update {
            it.copy(
                isAiPanelOpen = !it.isAiPanelOpen,
                isEmojiDrawerOpen = false,
                isQuickShortcutDrawerOpen = false
            )
        }
    }

    fun toggleQuickShortcutDrawer() {
        _playground.update {
            it.copy(
                isQuickShortcutDrawerOpen = !it.isQuickShortcutDrawerOpen,
                isEmojiDrawerOpen = false,
                isAiPanelOpen = false
            )
        }
    }

    fun onQuickShortcutInsert(expansion: String) {
        val state = _playground.value
        val before = state.beforeCursorText + state.composingWord
        val separator = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        val insertChunk = "$separator$expansion "
        val newCommitted = before + insertChunk + state.afterCursorText
        _playground.update {
            it.copy(
                committedText = newCommitted,
                cursorPosition = before.length + insertChunk.length,
                composingWord = "",
                isQuickShortcutDrawerOpen = false,
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
    }

    fun toggleSensitivePreviewMode() {
        _playground.update { state ->
            val nextSensitive = !state.isSensitivePreviewMode
            if (nextSensitive) {
                suggestionJob?.cancel()
                deepAssistJob?.cancel()
                _aiAssistState.value = AiAssistUiState.Idle
            }
            state.copy(
                isSensitivePreviewMode = nextSensitive,
                isAiPanelOpen = if (nextSensitive) false else state.isAiPanelOpen,
                isQuickShortcutDrawerOpen = if (nextSensitive) false else state.isQuickShortcutDrawerOpen,
                aiSuggestions = if (nextSensitive) emptyList() else state.aiSuggestions,
                isFetchingAiSuggestions = false
            )
        }
        refreshLocalSuggestions()
    }

    fun onEmojiSelected(emoji: String) {
        val state = _playground.value
        val insertChunk = state.composingWord + emoji
        val before = state.beforeCursorText
        val after = state.afterCursorText
        _playground.update {
            it.copy(
                committedText = before + insertChunk + after,
                cursorPosition = before.length + insertChunk.length,
                composingWord = ""
            )
        }
        if (!_localSettings.value.incognitoMode && !state.isSensitivePreviewMode) {
            val updatedRecent = (listOf(emoji) + _recentEmojis.value.filterNot { it == emoji }).take(24)
            _recentEmojis.value = updatedRecent
            repository.saveRecentEmojis(updatedRecent)
        }
    }

    fun onSuggestionPicked(suggestion: String) {
        val state = _playground.value
        val before = state.beforeCursorText
        val after = state.afterCursorText
        val insertChunk = if (state.composingWord.isNotEmpty()) {
            "$suggestion "
        } else {
            val separator = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
            "$separator$suggestion "
        }
        _playground.update {
            it.copy(
                committedText = before + insertChunk + after,
                cursorPosition = before.length + insertChunk.length,
                composingWord = "",
                spellFixSuggestion = null,
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun clearPlaygroundText() {
        _playground.update {
            it.copy(
                committedText = "",
                cursorPosition = 0,
                composingWord = "",
                isShifted = true,
                isToolbarPinned = true,
                aiSuggestions = emptyList(),
                spellFixSuggestion = null,
                matchingShortcutExpansion = null
            )
        }
        _aiAssistState.value = AiAssistUiState.Idle
        refreshLocalSuggestions()
    }

    fun loadSampleVietnameseText() {
        val sample = "Chao ban, hnay minh muon test ban phim tieng Viet LuminaKey ko bi loi chinh ta va viet lai that lich su."
        _playground.update {
            it.copy(
                committedText = sample,
                cursorPosition = sample.length,
                composingWord = "",
                isShifted = false,
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
    }

    private fun refreshLocalSuggestions() {
        val settings = _localSettings.value
        val state = _playground.value
        if (state.isSensitivePreviewMode) {
            _playground.update {
                it.copy(
                    localSuggestions = emptyList(),
                    spellFixSuggestion = null,
                    matchingShortcutExpansion = null
                )
            }
            return
        }
        val shortcuts = currentShortcuts()
        val lang = LanguageMode.fromRaw(settings.languageMode)
        val shortcutMatch = VietnameseInputEngine.findMatchingShortcut(state.composingWord, shortcuts)
        val localList = VietnameseInputEngine.getLocalSuggestions(
            fullText = state.beforeCursorText,
            composingWord = state.composingWord,
            shortcuts = shortcuts,
            languageMode = lang,
            autoSpellCheck = settings.autoSpellCheck
        )
        val localSpellFix = if (settings.autoSpellCheck) {
            VietnameseInputEngine.suggestAutoCorrection(state.composingWord, lang)
        } else {
            null
        }
        _playground.update {
            it.copy(
                localSuggestions = localList,
                matchingShortcutExpansion = shortcutMatch?.expansion,
                spellFixSuggestion = localSpellFix
            )
        }
    }

    private fun scheduleAiSuggestionsIfAllowed() {
        suggestionJob?.cancel()
        val settings = _localSettings.value
        val state = _playground.value
        // Privacy Shield & Eco Battery guard: never send sensitive/incognito/offline text to cloud AI
        if (state.isSensitivePreviewMode || settings.incognitoMode || settings.offlinePrivacyMode) {
            return
        }
        val fullText = state.fullDisplayText.trim()
        if (fullText.length < 4) return

        val debounceMs = if (settings.ecoBatteryMode) 1400L else 650L
        suggestionJob = viewModelScope.launch {
            delay(debounceMs)
            _playground.update { it.copy(isFetchingAiSuggestions = true) }
            try {
                val result = aiService.fetchSmartSuggestions(
                    contextText = state.committedText,
                    currentWord = state.composingWord,
                    languageMode = LanguageMode.fromRaw(settings.languageMode)
                )
                _playground.update { current ->
                    current.copy(
                        aiSuggestions = result.nextWords,
                        spellFixSuggestion = result.spellFix ?: current.spellFixSuggestion,
                        isFetchingAiSuggestions = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(VM_TAG, "Background AI suggestion skipped: ${e.message}")
                _playground.update { it.copy(isFetchingAiSuggestions = false) }
            }
        }
    }

    // --- Deep Thinking AI Assistant (gemini-4-carbon, ThinkingLevel.HIGH) ---

    fun runDeepAiAssist(action: AiAssistAction) {
        val settings = _localSettings.value
        val state = _playground.value
        if (state.isSensitivePreviewMode || settings.incognitoMode || settings.offlinePrivacyMode) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = action,
                message = "Lá chắn Bảo mật đang bật — Trợ lý AI đám mây tạm dừng để bảo vệ dữ liệu của bạn."
            )
            return
        }
        val sourceText = state.fullDisplayText.trim()
        if (sourceText.isEmpty()) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = action,
                message = "Hãy nhập nội dung vào khung gõ thử trước khi dùng Trợ lý AI."
            )
            return
        }

        deepAssistJob?.cancel()
        deepAssistJob = viewModelScope.launch {
            try {
                aiService.streamDeepAssist(
                    inputText = sourceText,
                    action = action,
                    languageMode = LanguageMode.fromRaw(settings.languageMode)
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Thinking -> {
                            _aiAssistState.value = AiAssistUiState.Thinking(action)
                        }
                        is AiStreamEvent.Chunk -> {
                            _aiAssistState.value = AiAssistUiState.Streaming(action, event.accumulatedText)
                        }
                        is AiStreamEvent.Completed -> {
                            _aiAssistState.value = AiAssistUiState.Success(action, event.finalText)
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Deep AI assist timed out", e)
                _aiAssistState.value = AiAssistUiState.Error(
                    action = action,
                    message = "Hết thời gian phản hồi từ AI. Vui lòng thử lại."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Deep AI assist failed", e)
                _aiAssistState.value = AiAssistUiState.Error(
                    action = action,
                    message = e.localizedMessage ?: "Không thể kết nối Trợ lý AI. Vui lòng thử lại."
                )
            }
        }
    }

    fun applyAiAssistResult() {
        val current = _aiAssistState.value
        val textToApply = when (current) {
            is AiAssistUiState.Success -> current.resultText
            is AiAssistUiState.Streaming -> current.partialText
            else -> return
        }
        _playground.update {
            it.copy(
                committedText = textToApply,
                cursorPosition = textToApply.length,
                composingWord = "",
                isShifted = false
            )
        }
        _aiAssistState.value = AiAssistUiState.Idle
        refreshLocalSuggestions()
        _snackbarMessage.value = "Đã áp dụng kết quả từ Trợ lý AI."
    }

    fun dismissAiAssistResult() {
        deepAssistJob?.cancel()
        _aiAssistState.value = AiAssistUiState.Idle
    }

    // --- Shortcuts CRUD ---

    fun addShortcut(trigger: String, expansion: String, category: ShortcutCategory) {
        viewModelScope.launch {
            repository.addShortcut(trigger, expansion, category)
                .onSuccess { _snackbarMessage.value = "Đã lưu phím tắt \"$trigger\" lên đám mây." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể thêm phím tắt." }
        }
    }

    fun updateShortcut(
        id: String,
        trigger: String,
        expansion: String,
        category: ShortcutCategory,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateShortcut(id, trigger, expansion, category, enabled)
                .onSuccess { _snackbarMessage.value = "Đã cập nhật phím tắt \"$trigger\"." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể cập nhật phím tắt." }
        }
    }

    fun toggleShortcut(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleShortcut(id, enabled)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể thay đổi trạng thái." }
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
                .onSuccess { _snackbarMessage.value = "Đã xóa phím tắt." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể xóa phím tắt." }
        }
    }

    // --- Custom Themes CRUD ---

    fun saveCustomTheme(
        name: String,
        accentHex: String,
        tintHex: String,
        glassOpacity: Double,
        darkSurface: Boolean
    ) {
        viewModelScope.launch {
            repository.addCustomTheme(name, accentHex, tintHex, glassOpacity, darkSurface)
                .onSuccess {
                    updateSettings {
                        it.copy(
                            themeMode = ThemeMode.CUSTOM.name,
                            customAccentHex = accentHex,
                            glassOpacity = glassOpacity
                        )
                    }
                    _snackbarMessage.value = "Đã lưu chủ đề kính lỏng \"$name\"."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể lưu chủ đề." }
        }
    }

    fun deleteCustomTheme(id: String) {
        viewModelScope.launch {
            repository.deleteCustomTheme(id)
                .onSuccess { _snackbarMessage.value = "Đã xóa chủ đề." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Không thể xóa chủ đề." }
        }
    }

    fun clearLocalCacheAndHistory() {
        repository.clearLocalCache()
        _recentEmojis.value = repository.loadRecentEmojis()
        clearPlaygroundText()
        _snackbarMessage.value = "Đã xóa sạch bộ nhớ đệm cục bộ."
    }
}
