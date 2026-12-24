package com.example.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistAction
import com.example.ai.AiStreamEvent
import com.example.ai.LuminaAiService
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.data.AiProviderMode
import com.example.data.ApkDownloadState
import com.example.data.AppUpdateDownloader
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.CommunityTheme
import com.example.data.CommunityThemeCategory
import com.example.data.CuratedCommunityThemes
import com.example.data.CustomFontEntry
import com.example.data.CustomFontStore
import com.example.data.CustomThemePreset
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.LocalKeyboardMirror
import com.example.data.OneHandedMode
import com.example.data.PerformanceTier
import com.example.data.ShortcutCategory
import com.example.data.TextShortcut
import com.example.data.ThemeMode
import com.example.data.UpdateCheckResult
import com.example.data.UpdateChecker
import com.example.data.UserAiConfig
import com.example.ui.ThemeJsonCodec
import com.example.engine.OnDeviceDecoderEngine
import com.example.engine.VietnameseInputEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "LuminaViewModel"

enum class KeyboardPanelMode {
    NONE,
    TOOLS_GRID,
    AI,
    EMOJI,
    CLIPBOARD,
    TRANSLATE,
    TEXT_EDIT,
    NUMPAD,
    HANDWRITING,
    QUICK_SHORTCUTS,
    RESIZE,
    OCR_CAMERA,
    ASL_CAMERA
}

enum class QuickSettingsProfile(val label: String, val subtitle: String) {
    BALANCED("Cân bằng", "Gõ nhẹ, đỡ hao pin"),
    SPEED_PRO("Gõ nhanh 2 ngón", "Rollover nhanh, chording, phản hồi tức thì"),
    MINIMAL_BATTERY("Gọn nhẹ và tiết kiệm pin", "Bớt hiệu ứng và rung, nhẹ máy, đỡ hao pin")
}

enum class SettingsSectionId {
    TYPING_VI,
    HAPTIC_GESTURE,
    LAYOUT_ERGONOMICS,
    CORRECTION_DICT,
    CLIPBOARD_PRIVACY,
    AI_SYNC,
    ACCESSIBILITY_BACKUP
}

enum class TextEditAction {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    HOME,
    END,
    TOGGLE_SELECT,
    SELECT_ALL,
    CUT,
    COPY,
    PASTE
}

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

data class InlineTranslateState(
    val sourceLang: TranslateLanguage = TranslateLanguage.AUTO,
    val targetLang: TranslateLanguage = TranslateLanguage.EN,
    val tone: TranslateTone = TranslateTone.NATURAL,
    val inputText: String = "",
    val composingWord: String = "",
    val translatedText: String = "",
    val isTranslating: Boolean = false,
    val error: String? = null
) {
    val fullSourceText: String get() = inputText + composingWord
}

data class PlaygroundState(
    val committedText: String = "",
    val cursorPosition: Int = 0,
    val selectionAnchor: Int? = null,
    val composingWord: String = "",
    val isShifted: Boolean = true,
    val isCapsLock: Boolean = false,
    val isSymbolsLayer: Boolean = false,
    val panelMode: KeyboardPanelMode = KeyboardPanelMode.NONE,
    val isToolbarPinned: Boolean = true,
    val isSensitivePreviewMode: Boolean = false,
    val localSuggestions: List<String> = listOf("Xin chào", "Cảm ơn", "Hôm nay", "Được nhé"),
    val aiSuggestions: List<String> = emptyList(),
    val spellFixSuggestion: String? = null,
    val matchingShortcutExpansion: String? = null,
    val lastDeletedWordUndo: String? = null,
    val isFetchingAiSuggestions: Boolean = false
) {
    val safeCursor: Int
        get() = cursorPosition.coerceIn(0, committedText.length)

    val selectionRange: IntRange?
        get() {
            val anchor = selectionAnchor?.coerceIn(0, committedText.length) ?: return null
            val cursor = safeCursor
            return if (anchor == cursor) null else minOf(anchor, cursor) until maxOf(anchor, cursor)
        }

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

@OptIn(ExperimentalCoroutinesApi::class)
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
            emit(DataUiState.Error(root.message ?: "Chưa đồng bộ được cài đặt. Kiểm tra mạng rồi thử lại nhé."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Success(_localSettings.value)
        )

    val activeSettings: StateFlow<KeyboardSettings> = _localSettings.asStateFlow()

    // Bounded active-only shortcuts stream for the typing engine, Studio quick drawer, and IME mirror.
    val activeShortcutsState: StateFlow<DataUiState<List<TextShortcut>>> = repository.observeActiveShortcuts()
        .map<List<TextShortcut>, DataUiState<List<TextShortcut>>> { list ->
            DataUiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(DataUiState.Error(root.message ?: "Chưa tải được mẫu gõ tắt. Thử lại sau nhé."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    // --- Paginated & server-filtered Shortcuts for ShortcutsTab ---

    private val _selectedShortcutCategory = MutableStateFlow<ShortcutCategory?>(null)
    val selectedShortcutCategory: StateFlow<ShortcutCategory?> = _selectedShortcutCategory.asStateFlow()

    private val _extraShortcutPages = MutableStateFlow<List<TextShortcut>>(emptyList())
    private val _shortcutsFirstPageCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _shortcutsFirstPageHasMore = MutableStateFlow(false)
    private val _shortcutsExtraCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _shortcutsExtraHasMore = MutableStateFlow<Boolean?>(null)

    private val _isLoadingMoreShortcuts = MutableStateFlow(false)
    val isLoadingMoreShortcuts: StateFlow<Boolean> = _isLoadingMoreShortcuts.asStateFlow()

    val hasMoreShortcuts: StateFlow<Boolean> = combine(
        _shortcutsFirstPageHasMore,
        _shortcutsExtraHasMore
    ) { firstHasMore, extraHasMore ->
        extraHasMore ?: firstHasMore
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val shortcutsState: StateFlow<DataUiState<List<TextShortcut>>> = combine(
        _selectedShortcutCategory.flatMapLatest { category ->
            repository.observeShortcutsFirstPage(category = category)
                .onEach { page ->
                    _shortcutsFirstPageCursor.value = page.lastDocument
                    _shortcutsFirstPageHasMore.value = page.hasMore
                }
                .map<com.example.data.FirestorePage<TextShortcut>, DataUiState<List<TextShortcut>>> { page ->
                    DataUiState.Success(page.items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(DataUiState.Error(root.message ?: "Chưa tải được danh sách gõ tắt. Thử lại sau nhé."))
                }
        },
        _extraShortcutPages
    ) { firstPageState, extraItems ->
        when (firstPageState) {
            is DataUiState.Success -> {
                if (extraItems.isEmpty()) {
                    firstPageState
                } else {
                    val seenIds = firstPageState.data.mapTo(HashSet()) { it.id }
                    val merged = firstPageState.data + extraItems.filter { it.id !in seenIds }
                    DataUiState.Success(merged)
                }
            }
            else -> firstPageState
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DataUiState.Loading
    )

    // --- Paginated Custom Themes for ThemesTab ---

    private val _extraThemePages = MutableStateFlow<List<CustomThemePreset>>(emptyList())
    private val _themesFirstPageCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _themesFirstPageHasMore = MutableStateFlow(false)
    private val _themesExtraCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _themesExtraHasMore = MutableStateFlow<Boolean?>(null)

    private val _isLoadingMoreThemes = MutableStateFlow(false)
    val isLoadingMoreThemes: StateFlow<Boolean> = _isLoadingMoreThemes.asStateFlow()

    val hasMoreThemes: StateFlow<Boolean> = combine(
        _themesFirstPageHasMore,
        _themesExtraHasMore
    ) { firstHasMore, extraHasMore ->
        extraHasMore ?: firstHasMore
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val themesState: StateFlow<DataUiState<List<CustomThemePreset>>> = combine(
        repository.observeThemesFirstPage()
            .onEach { page ->
                _themesFirstPageCursor.value = page.lastDocument
                _themesFirstPageHasMore.value = page.hasMore
            }
            .map<com.example.data.FirestorePage<CustomThemePreset>, DataUiState<List<CustomThemePreset>>> { page ->
                DataUiState.Success(page.items)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: "Chưa tải được chủ đề của bạn. Thử lại sau nhé."))
            },
        _extraThemePages
    ) { firstPageState, extraItems ->
        when (firstPageState) {
            is DataUiState.Success -> {
                if (extraItems.isEmpty()) {
                    firstPageState
                } else {
                    val seenIds = firstPageState.data.mapTo(HashSet()) { it.id }
                    val merged = firstPageState.data + extraItems.filter { it.id !in seenIds }
                    DataUiState.Success(merged)
                }
            }
            else -> firstPageState
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DataUiState.Loading
    )

    private val _playground = MutableStateFlow(PlaygroundState())
    val playground: StateFlow<PlaygroundState> = _playground.asStateFlow()

    private val _aiAssistState = MutableStateFlow<AiAssistUiState>(AiAssistUiState.Idle)
    val aiAssistState: StateFlow<AiAssistUiState> = _aiAssistState.asStateFlow()

    private val _inlineTranslateState = MutableStateFlow(InlineTranslateState())
    val inlineTranslateState: StateFlow<InlineTranslateState> = _inlineTranslateState.asStateFlow()

    private val _recentEmojis = MutableStateFlow(repository.loadRecentEmojis())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private val _clipboardItems = MutableStateFlow(repository.loadClipboardItems())
    val clipboardItems: StateFlow<List<ClipboardItem>> = _clipboardItems.asStateFlow()

    private val _freshClipboardChip = MutableStateFlow<String?>(null)
    val freshClipboardChip: StateFlow<String?> = _freshClipboardChip.asStateFlow()

    private val _gboardFeaturePrefs = MutableStateFlow(repository.loadGboardFeaturePrefs())
    val gboardFeaturePrefs: StateFlow<GboardFeaturePrefs> = _gboardFeaturePrefs.asStateFlow()

    private val _emojiKitchenFavorites = MutableStateFlow(repository.loadEmojiKitchenFavorites())
    val emojiKitchenFavorites: StateFlow<List<String>> = _emojiKitchenFavorites.asStateFlow()

    private val _customFonts = MutableStateFlow<List<CustomFontEntry>>(emptyList())
    val customFonts: StateFlow<List<CustomFontEntry>> = _customFonts.asStateFlow()

    private val _likedCommunityThemeIds = MutableStateFlow<Set<String>>(emptySet())
    val likedCommunityThemeIds: StateFlow<Set<String>> = _likedCommunityThemeIds.asStateFlow()

    val communityThemes: StateFlow<List<CommunityTheme>> = repository.observeCommunityThemes()
        .map { remote ->
            val seenIds = remote.mapTo(HashSet()) { it.id }
            remote + CuratedCommunityThemes.featured.filter { it.id !in seenIds }
        }
        .catch {
            emit(CuratedCommunityThemes.featured)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CuratedCommunityThemes.featured
        )

    private val _cloudAiConfigStatus = MutableStateFlow("Chưa đồng bộ khóa OpenRouter")
    val cloudAiConfigStatus: StateFlow<String> = _cloudAiConfigStatus.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var suggestionJob: Job? = null
    private var deepAssistJob: Job? = null
    private var inlineTranslateJob: Job? = null
    private var settingsSaveJob: Job? = null
    private var lastSyncedSystemClip: String? = null
    private var lastAiAction: AiAssistAction = AiAssistAction.SPELL_GRAMMAR_CHECK
    private var lastAiCustomInstruction: String? = null

    private val localPrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val latestSettings = repository.loadLocalSettingsFallback()
        if (_localSettings.value != latestSettings) {
            _localSettings.value = latestSettings
        }
        val latestFeaturePrefs = repository.loadGboardFeaturePrefs()
        if (_gboardFeaturePrefs.value != latestFeaturePrefs) {
            _gboardFeaturePrefs.value = latestFeaturePrefs
        }
        _clipboardItems.value = repository.loadClipboardItems()
        _learnedWords.value = repository.loadLearnedWords()
        _recentEmojis.value = repository.loadRecentEmojis()
        _emojiKitchenFavorites.value = repository.loadEmojiKitchenFavorites()
    }

    init {
        repository.registerLocalChangeListener(localPrefsListener)
        viewModelScope.launch {
            repository.seedDefaultShortcutsIfEmpty()
        }
        // Automatically sync shared app-wide OpenRouter Free config from Firebase (/appConfig/openrouter)
        viewModelScope.launch {
            repository.observeSharedOpenRouterConfig()
                .catch { e -> Log.w(VM_TAG, "Shared OpenRouter config observer skipped: ${e.message}") }
                .collect { remoteCfg ->
                    if (remoteCfg != null) {
                        val effectiveKey = if (remoteCfg.enabled) remoteCfg.openRouterApiKey.trim() else ""
                        val current = _gboardFeaturePrefs.value
                        val updated = current.copy(
                            openRouterApiKey = effectiveKey,
                            openRouterModel = current.openRouterModel.ifBlank {
                                remoteCfg.defaultModel.ifBlank { LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL }
                            }
                        )
                        if (updated != current) {
                            _gboardFeaturePrefs.value = updated
                            repository.saveGboardFeaturePrefs(updated)
                        }
                        _cloudAiConfigStatus.value = if (effectiveKey.isNotBlank()) {
                            "Đã đồng bộ khóa OpenRouter từ Firebase"
                        } else {
                            "Firebase đã kết nối (chưa có khóa OpenRouter)"
                        }
                    } else {
                        _cloudAiConfigStatus.value = "Chưa có khóa OpenRouter trên Firebase"
                    }
                }
        }
    }

    override fun onCleared() {
        repository.unregisterLocalChangeListener(localPrefsListener)
        super.onCleared()
    }

    private fun currentAiProviderMode(): AiProviderMode {
        return runCatching { AiProviderMode.valueOf(_gboardFeaturePrefs.value.aiProviderMode) }
            .getOrDefault(AiProviderMode.AUTO_HYBRID)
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
        return (activeShortcutsState.value as? DataUiState.Success)?.data.orEmpty()
    }

    fun setShortcutCategoryFilter(category: ShortcutCategory?) {
        if (_selectedShortcutCategory.value == category) return
        _selectedShortcutCategory.value = category
        _extraShortcutPages.value = emptyList()
        _shortcutsExtraCursor.value = null
        _shortcutsExtraHasMore.value = null
    }

    fun loadMoreShortcuts() {
        if (_isLoadingMoreShortcuts.value || !hasMoreShortcuts.value) return
        val cursor = _shortcutsExtraCursor.value ?: _shortcutsFirstPageCursor.value ?: return
        val activeCategory = _selectedShortcutCategory.value
        _isLoadingMoreShortcuts.value = true
        viewModelScope.launch {
            try {
                repository.fetchNextShortcutsPage(
                    category = activeCategory,
                    startAfterDocument = cursor
                ).onSuccess { page ->
                    if (_selectedShortcutCategory.value == activeCategory) {
                        _extraShortcutPages.update { existing ->
                            val existingIds = existing.mapTo(HashSet()) { it.id }
                            existing + page.items.filter { it.id !in existingIds }
                        }
                        if (page.lastDocument != null) {
                            _shortcutsExtraCursor.value = page.lastDocument
                        }
                        _shortcutsExtraHasMore.value = page.hasMore
                    }
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Chưa tải thêm được gõ tắt. Thử lại nhé."
                }
            } finally {
                _isLoadingMoreShortcuts.value = false
            }
        }
    }

    fun loadMoreThemes() {
        if (_isLoadingMoreThemes.value || !hasMoreThemes.value) return
        val cursor = _themesExtraCursor.value ?: _themesFirstPageCursor.value ?: return
        _isLoadingMoreThemes.value = true
        viewModelScope.launch {
            try {
                repository.fetchNextThemesPage(
                    startAfterDocument = cursor
                ).onSuccess { page ->
                    _extraThemePages.update { existing ->
                        val existingIds = existing.mapTo(HashSet()) { it.id }
                        existing + page.items.filter { it.id !in existingIds }
                    }
                    if (page.lastDocument != null) {
                        _themesExtraCursor.value = page.lastDocument
                    }
                    _themesExtraHasMore.value = page.hasMore
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Chưa tải thêm được chủ đề. Thử lại nhé."
                }
            } finally {
                _isLoadingMoreThemes.value = false
            }
        }
    }

    // --- Gboard Feature Preferences (Local Only) ---

    fun updateGboardFeaturePrefs(transform: (GboardFeaturePrefs) -> GboardFeaturePrefs) {
        val updated = transform(_gboardFeaturePrefs.value)
        _gboardFeaturePrefs.value = updated
        repository.saveGboardFeaturePrefs(updated)
    }

    fun toggleFloatingMode() {
        updateGboardFeaturePrefs { it.copy(floatingKeyboardMode = !it.floatingKeyboardMode) }
    }

    fun setKeyboardHeightDirect(scale: Float) {
        updateSettings { it.copy(keyboardHeightScale = scale.toDouble().coerceIn(0.8, 1.3)) }
    }

    // --- Settings Updates (optimistic local + debounced Firestore sync) ---

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        val updated = transform(_localSettings.value)
        _localSettings.value = updated
        if (updated.incognitoMode || updated.offlinePrivacyMode) {
            suggestionJob?.cancel()
            inlineTranslateJob?.cancel()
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
                _snackbarMessage.value = err.localizedMessage ?: "Chưa đồng bộ được cài đặt. Thử lại sau nhé."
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

    fun setOneHandedMode(mode: OneHandedMode) {
        updateSettings { it.copy(oneHandedMode = mode.name) }
    }

    fun toggleIncognitoMode() {
        updateSettings { it.copy(incognitoMode = !it.incognitoMode) }
    }

    // --- Panel Switching ---

    fun setPanelMode(mode: KeyboardPanelMode) {
        _playground.update { state ->
            val nextMode = if (state.panelMode == mode) KeyboardPanelMode.NONE else mode
            if (nextMode == KeyboardPanelMode.CLIPBOARD) {
                _clipboardItems.value = repository.loadClipboardItems()
            }
            state.copy(
                panelMode = nextMode,
                isSymbolsLayer = if (nextMode != KeyboardPanelMode.NONE && nextMode != KeyboardPanelMode.TRANSLATE) {
                    false
                } else {
                    state.isSymbolsLayer
                }
            )
        }
    }

    fun toggleToolbarPinned() {
        _playground.update { state ->
            if (state.panelMode != KeyboardPanelMode.NONE) {
                state.copy(panelMode = KeyboardPanelMode.NONE, isToolbarPinned = true)
            } else {
                state.copy(isToolbarPinned = !state.isToolbarPinned)
            }
        }
    }

    fun toggleSymbolsLayer() {
        _playground.update {
            it.copy(
                isSymbolsLayer = !it.isSymbolsLayer,
                panelMode = if (it.panelMode == KeyboardPanelMode.TRANSLATE) KeyboardPanelMode.TRANSLATE else KeyboardPanelMode.NONE
            )
        }
    }

    // --- Local Clipboard Manager (1h auto-expiry for unpinned, never synced to cloud) ---

    fun syncSystemClipboard(context: Context) {
        val settings = _localSettings.value
        val state = _playground.value
        if (!_gboardFeaturePrefs.value.clipboardHistoryEnabled ||
            settings.incognitoMode ||
            state.isSensitivePreviewMode
        ) {
            return
        }
        _clipboardItems.value = repository.loadClipboardItems()
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val isSensitiveClip = clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true
            if (isSensitiveClip) return
            val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty() && text != lastSyncedSystemClip) {
                lastSyncedSystemClip = text
                _clipboardItems.value = repository.addClipboardItem(text = text, pinned = false)
                _freshClipboardChip.value = text
            }
        } catch (e: Exception) {
            Log.w(VM_TAG, "Unable to read system clipboard", e)
        }
    }

    fun dismissFreshClipboardChip() {
        _freshClipboardChip.value = null
    }

    fun addManualClipboardItem(text: String, pinned: Boolean = true) {
        if (text.isBlank()) return
        _clipboardItems.value = repository.addClipboardItem(text = text, pinned = pinned)
    }

    fun togglePinClipboardItem(id: String) {
        _clipboardItems.value = repository.togglePinClipboardItem(id)
    }

    fun deleteClipboardItem(id: String) {
        _clipboardItems.value = repository.deleteClipboardItem(id)
    }

    fun clearUnpinnedClipboardItems() {
        _clipboardItems.value = repository.clearUnpinnedClipboardItems()
        _freshClipboardChip.value = null
        _snackbarMessage.value = "Đã xóa các mục chưa ghim trong bảng nhớ."
    }

    fun pasteClipboardText(text: String) {
        _freshClipboardChip.value = null
        insertDirectText(text)
    }

    // --- Live Studio Keyboard Input Handlers (routes to Inline Translate when open) ---

    private fun deleteSelectionIfAny(state: PlaygroundState): PlaygroundState {
        val range = state.selectionRange ?: return state
        val newText = state.committedText.removeRange(range.first, range.last + 1)
        return state.copy(
            committedText = newText,
            cursorPosition = range.first,
            selectionAnchor = null
        )
    }

    fun onKeyCharacter(rawChar: Char) {
        val settings = _localSettings.value
        val state = _playground.value
        val ch = if (state.isShifted || state.isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
        val mode = InputMethodMode.fromRaw(settings.inputMethod)
        val lang = LanguageMode.fromRaw(settings.languageMode)

        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            val tState = _inlineTranslateState.value
            val nextComp = VietnameseInputEngine.processChar(
                currentWord = tState.composingWord,
                typedChar = ch,
                mode = mode,
                languageMode = lang
            )
            _inlineTranslateState.update { it.copy(composingWord = nextComp, error = null) }
            _playground.update { it.copy(isShifted = if (it.isCapsLock) true else false) }
            scheduleInlineTranslate()
            return
        }

        val cleanedState = deleteSelectionIfAny(state)
        val newComposing = if (cleanedState.isSensitivePreviewMode) {
            cleanedState.composingWord + ch
        } else {
            VietnameseInputEngine.processChar(
                currentWord = cleanedState.composingWord,
                typedChar = ch,
                mode = mode,
                languageMode = lang
            )
        }

        _playground.value = cleanedState.copy(
            composingWord = newComposing,
            isShifted = if (cleanedState.isCapsLock) true else false,
            isToolbarPinned = false,
            lastDeletedWordUndo = null
        )
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun onSpacePressed() {
        val settings = _localSettings.value
        val state = _playground.value
        val lang = LanguageMode.fromRaw(settings.languageMode)

        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update {
                it.copy(
                    inputText = it.inputText + it.composingWord + " ",
                    composingWord = ""
                )
            }
            scheduleInlineTranslate()
            return
        }

        val cleanedState = deleteSelectionIfAny(state)
        val shortcuts = currentShortcuts()
        var wordToCommit = cleanedState.composingWord
        if (wordToCommit.isNotEmpty() && !cleanedState.isSensitivePreviewMode) {
            val shortcut = VietnameseInputEngine.findMatchingShortcut(wordToCommit, shortcuts)
            val acLevel = _gboardFeaturePrefs.value.autocorrectLevel
            if (shortcut != null) {
                wordToCommit = shortcut.expansion
            } else if (settings.autoSpellCheck && acLevel >= 2) {
                val decoded = OnDeviceDecoderEngine.decode(
                    typedWord = wordToCommit,
                    previousWord = null,
                    languageMode = lang,
                    autocorrectLevel = acLevel,
                    splitMissingSpace = _gboardFeaturePrefs.value.splitMissingSpaceEnabled,
                    isStartOfSentence = cleanedState.isShifted,
                    learnedWords = _learnedWords.value
                )
                val autoCandidate = decoded.firstOrNull { it.isAutocorrect }?.word
                    ?: if (acLevel >= 3) VietnameseInputEngine.suggestAutoCorrection(wordToCommit, lang) else null
                if (autoCandidate != null) {
                    wordToCommit = autoCandidate
                }
            }
        }

        val insertChunk = "$wordToCommit "
        val before = cleanedState.beforeCursorText
        val after = cleanedState.afterCursorText
        val newCommitted = before + insertChunk + after
        val newCursor = before.length + insertChunk.length
        val trimmedBefore = (before + insertChunk).trimEnd()
        val shouldAutoCap = trimmedBefore.endsWith(".") ||
            trimmedBefore.endsWith("!") ||
            trimmedBefore.endsWith("?")

        _playground.value = cleanedState.copy(
            committedText = newCommitted,
            cursorPosition = newCursor,
            selectionAnchor = null,
            composingWord = "",
            isShifted = cleanedState.isCapsLock || shouldAutoCap,
            isToolbarPinned = false,
            lastDeletedWordUndo = null
        )
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun onEnterPressed() {
        val state = _playground.value
        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            insertTranslatedText()
            return
        }
        val cleanedState = deleteSelectionIfAny(state)
        val insertChunk = "${cleanedState.composingWord}\n"
        val before = cleanedState.beforeCursorText
        val after = cleanedState.afterCursorText
        _playground.value = cleanedState.copy(
            committedText = before + insertChunk + after,
            cursorPosition = before.length + insertChunk.length,
            selectionAnchor = null,
            composingWord = "",
            isShifted = true
        )
        refreshLocalSuggestions()
    }

    fun onBackspacePressed() {
        val state = _playground.value
        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update { t ->
                when {
                    t.composingWord.isNotEmpty() -> t.copy(composingWord = t.composingWord.dropLast(1))
                    t.inputText.isNotEmpty() -> t.copy(inputText = t.inputText.dropLast(1))
                    else -> t
                }
            }
            scheduleInlineTranslate()
            return
        }

        if (state.selectionRange != null) {
            _playground.value = deleteSelectionIfAny(state)
            refreshLocalSuggestions()
            return
        }
        if (state.composingWord.isNotEmpty()) {
            _playground.update { it.copy(composingWord = it.composingWord.dropLast(1)) }
        } else if (state.safeCursor > 0) {
            val before = state.beforeCursorText.dropLast(1)
            val after = state.afterCursorText
            _playground.update {
                it.copy(
                    committedText = before + after,
                    cursorPosition = before.length,
                    isShifted = before.isEmpty() || it.isCapsLock
                )
            }
        }
        refreshLocalSuggestions()
    }

    /**
     * Gboard Swipe-to-Delete word: removes the last whole word before cursor and stores it for 1-tap Undo.
     */
    fun onDeleteWord() {
        val state = _playground.value
        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update { t ->
                val full = t.fullSourceText.trimEnd()
                val lastSpace = full.lastIndexOf(' ')
                val remaining = if (lastSpace >= 0) full.substring(0, lastSpace + 1) else ""
                t.copy(inputText = remaining, composingWord = "")
            }
            scheduleInlineTranslate()
            return
        }

        if (state.composingWord.isNotEmpty()) {
            val deleted = state.composingWord
            _playground.update {
                it.copy(
                    composingWord = "",
                    lastDeletedWordUndo = deleted,
                    isToolbarPinned = false
                )
            }
            refreshLocalSuggestions()
            return
        }

        val before = state.beforeCursorText
        if (before.isEmpty()) return
        val after = state.afterCursorText
        var cutIdx = before.length
        while (cutIdx > 0 && before[cutIdx - 1].isWhitespace()) cutIdx--
        while (cutIdx > 0 && !before[cutIdx - 1].isWhitespace()) cutIdx--
        val deletedWord = before.substring(cutIdx)
        val newBefore = before.substring(0, cutIdx)

        _playground.update {
            it.copy(
                committedText = newBefore + after,
                cursorPosition = newBefore.length,
                selectionAnchor = null,
                isShifted = newBefore.isEmpty() || it.isCapsLock,
                lastDeletedWordUndo = deletedWord.trim().ifEmpty { null },
                isToolbarPinned = false
            )
        }
        refreshLocalSuggestions()
    }

    fun onUndoDeletedWord() {
        val word = _playground.value.lastDeletedWordUndo ?: return
        insertDirectText("$word ")
        _playground.update { it.copy(lastDeletedWordUndo = null) }
    }

    fun onGlideWordDecoded(candidates: List<String>) {
        if (candidates.isEmpty()) return
        val best = candidates.first()
        val state = _playground.value

        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update { t ->
                val base = t.fullSourceText
                val sep = if (base.isEmpty() || base.endsWith(" ")) "" else " "
                t.copy(inputText = "$base$sep$best ", composingWord = "")
            }
            scheduleInlineTranslate()
            return
        }

        val cleanedState = deleteSelectionIfAny(state)
        val before = cleanedState.beforeCursorText + cleanedState.composingWord
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        val chunk = "$sep$best "
        val newCommitted = before + chunk + cleanedState.afterCursorText
        _playground.value = cleanedState.copy(
            committedText = newCommitted,
            cursorPosition = before.length + chunk.length,
            composingWord = "",
            isShifted = cleanedState.isCapsLock,
            isToolbarPinned = false,
            localSuggestions = candidates,
            lastDeletedWordUndo = null
        )
        scheduleAiSuggestionsIfAllowed()
    }

    fun onPunctuationPressed(symbol: String) {
        val state = _playground.value
        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update { t ->
                t.copy(inputText = t.fullSourceText + symbol, composingWord = "")
            }
            scheduleInlineTranslate()
            return
        }
        val cleanedState = deleteSelectionIfAny(state)
        val insertChunk = cleanedState.composingWord + symbol
        val before = cleanedState.beforeCursorText
        val after = cleanedState.afterCursorText
        val autoCap = symbol == "." || symbol == "!" || symbol == "?"
        _playground.value = cleanedState.copy(
            committedText = before + insertChunk + after,
            cursorPosition = before.length + insertChunk.length,
            selectionAnchor = null,
            composingWord = "",
            isShifted = cleanedState.isCapsLock || autoCap,
            isToolbarPinned = false,
            lastDeletedWordUndo = null
        )
        refreshLocalSuggestions()
    }

    fun insertDirectText(text: String) {
        if (text.isEmpty()) return
        val state = _playground.value
        if (state.panelMode == KeyboardPanelMode.TRANSLATE) {
            _inlineTranslateState.update { t ->
                t.copy(inputText = t.fullSourceText + text, composingWord = "")
            }
            scheduleInlineTranslate()
            return
        }
        val cleanedState = deleteSelectionIfAny(state)
        val before = cleanedState.beforeCursorText + cleanedState.composingWord
        val newCommitted = before + text + cleanedState.afterCursorText
        _playground.value = cleanedState.copy(
            committedText = newCommitted,
            cursorPosition = before.length + text.length,
            selectionAnchor = null,
            composingWord = "",
            isShifted = cleanedState.isCapsLock,
            isToolbarPinned = false
        )
        refreshLocalSuggestions()
    }

    fun onVoiceFinalResult(spokenText: String) {
        val clean = spokenText.trim()
        if (clean.isEmpty()) return
        val state = _playground.value
        val before = state.beforeCursorText + state.composingWord
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        insertDirectText("$sep$clean ")
    }

    fun moveCursor(delta: Int, extendSelection: Boolean = false) {
        if (delta == 0) return
        _playground.update { state ->
            val merged = if (state.composingWord.isNotEmpty()) {
                state.beforeCursorText + state.composingWord + state.afterCursorText
            } else {
                state.committedText
            }
            val baseCursor = state.safeCursor + state.composingWord.length
            val nextCursor = (baseCursor + delta).coerceIn(0, merged.length)
            val nextAnchor = if (extendSelection) {
                state.selectionAnchor ?: baseCursor
            } else {
                null
            }
            state.copy(
                committedText = merged,
                cursorPosition = nextCursor,
                selectionAnchor = nextAnchor,
                composingWord = ""
            )
        }
        refreshLocalSuggestions()
    }

    // --- Gboard 4-Way Text Editing Panel Handler ---

    fun onTextEditAction(action: TextEditAction, context: Context) {
        val state = _playground.value
        val selecting = state.selectionAnchor != null
        when (action) {
            TextEditAction.LEFT -> moveCursor(-1, extendSelection = selecting)
            TextEditAction.RIGHT -> moveCursor(1, extendSelection = selecting)
            TextEditAction.UP -> moveCursorVertical(-1, extendSelection = selecting)
            TextEditAction.DOWN -> moveCursorVertical(1, extendSelection = selecting)
            TextEditAction.HOME -> {
                val before = state.beforeCursorText
                val lineStart = before.lastIndexOf('\n').let { if (it < 0) 0 else it + 1 }
                moveCursor(lineStart - state.safeCursor, extendSelection = selecting)
            }
            TextEditAction.END -> {
                val afterIdx = state.committedText.indexOf('\n', state.safeCursor)
                val lineEnd = if (afterIdx < 0) state.committedText.length else afterIdx
                moveCursor(lineEnd - state.safeCursor, extendSelection = selecting)
            }
            TextEditAction.TOGGLE_SELECT -> {
                _playground.update { s ->
                    if (s.selectionAnchor != null) s.copy(selectionAnchor = null)
                    else s.copy(selectionAnchor = s.safeCursor)
                }
            }
            TextEditAction.SELECT_ALL -> {
                val merged = state.fullDisplayText
                _playground.update {
                    it.copy(
                        committedText = merged,
                        composingWord = "",
                        selectionAnchor = 0,
                        cursorPosition = merged.length
                    )
                }
            }
            TextEditAction.COPY -> {
                val copied = extractSelectedOrFullText(state)
                if (copied.isNotEmpty()) {
                    writeToSystemClipboard(context, copied)
                    _snackbarMessage.value = "Đã chép vào bảng nhớ."
                }
            }
            TextEditAction.CUT -> {
                val range = state.selectionRange
                if (range != null) {
                    val cut = state.committedText.substring(range.first, range.last + 1)
                    writeToSystemClipboard(context, cut)
                    _playground.value = deleteSelectionIfAny(state)
                    _snackbarMessage.value = "Đã cắt chữ."
                } else if (state.fullDisplayText.isNotEmpty()) {
                    writeToSystemClipboard(context, state.fullDisplayText)
                    clearPlaygroundText()
                    _snackbarMessage.value = "Đã cắt hết chữ."
                }
            }
            TextEditAction.PASTE -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clipText = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                val textToPaste = clipText.ifEmpty { _clipboardItems.value.firstOrNull()?.text.orEmpty() }
                if (textToPaste.isNotEmpty()) {
                    insertDirectText(textToPaste)
                }
            }
        }
    }

    private fun moveCursorVertical(lineDelta: Int, extendSelection: Boolean) {
        val state = _playground.value
        val text = state.committedText
        val pos = state.safeCursor
        val currentLineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let {
            if (pos == 0 || it < 0) 0 else it + 1
        }
        val col = pos - currentLineStart
        val targetPos = if (lineDelta < 0) {
            if (currentLineStart == 0) 0
            else {
                val prevLineEnd = currentLineStart - 1
                val prevLineStart = text.lastIndexOf('\n', (prevLineEnd - 1).coerceAtLeast(0)).let {
                    if (prevLineEnd == 0 || it < 0) 0 else it + 1
                }
                (prevLineStart + col).coerceAtMost(prevLineEnd)
            }
        } else {
            val nextBreak = text.indexOf('\n', pos)
            if (nextBreak < 0) text.length
            else {
                val nextLineStart = nextBreak + 1
                val nextLineEnd = text.indexOf('\n', nextLineStart).let { if (it < 0) text.length else it }
                (nextLineStart + col).coerceAtMost(nextLineEnd)
            }
        }
        moveCursor(targetPos - pos, extendSelection = extendSelection)
    }

    private fun extractSelectedOrFullText(state: PlaygroundState): String {
        val range = state.selectionRange
        return if (range != null) {
            state.committedText.substring(range.first, range.last + 1)
        } else {
            state.fullDisplayText
        }
    }

    private fun writeToSystemClipboard(context: Context, text: String) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("LuminaKey", text))
            lastSyncedSystemClip = text
            if (_gboardFeaturePrefs.value.clipboardHistoryEnabled &&
                !_localSettings.value.incognitoMode &&
                !_playground.value.isSensitivePreviewMode
            ) {
                _clipboardItems.value = repository.addClipboardItem(text = text, pinned = false)
            }
        } catch (e: Exception) {
            Log.w(VM_TAG, "Unable to write clipboard", e)
        }
    }

    // --- Inline Gboard Translate Handlers ---

    fun setTranslateSourceLang(lang: TranslateLanguage) {
        _inlineTranslateState.update { it.copy(sourceLang = lang) }
        scheduleInlineTranslate(immediate = true)
    }

    fun setTranslateTargetLang(lang: TranslateLanguage) {
        val safeTarget = if (lang == TranslateLanguage.AUTO) TranslateLanguage.VI else lang
        _inlineTranslateState.update { it.copy(targetLang = safeTarget) }
        scheduleInlineTranslate(immediate = true)
    }

    fun setTranslateTone(tone: TranslateTone) {
        _inlineTranslateState.update { it.copy(tone = tone) }
        scheduleInlineTranslate(immediate = true)
    }

    fun swapTranslateLanguages() {
        _inlineTranslateState.update { t ->
            val nextTarget = if (t.sourceLang == TranslateLanguage.AUTO) {
                if (t.targetLang == TranslateLanguage.VI) TranslateLanguage.EN else TranslateLanguage.VI
            } else {
                t.sourceLang
            }
            t.copy(
                sourceLang = t.targetLang,
                targetLang = nextTarget,
                inputText = t.translatedText,
                composingWord = "",
                translatedText = t.fullSourceText
            )
        }
        scheduleInlineTranslate(immediate = true)
    }

    fun clearInlineTranslate() {
        inlineTranslateJob?.cancel()
        _inlineTranslateState.update {
            it.copy(inputText = "", composingWord = "", translatedText = "", isTranslating = false, error = null)
        }
    }

    fun insertTranslatedText() {
        val translated = _inlineTranslateState.value.translatedText.trim()
        if (translated.isEmpty()) return
        _playground.update { it.copy(panelMode = KeyboardPanelMode.NONE) }
        val state = _playground.value
        val before = state.beforeCursorText + state.composingWord
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        insertDirectText("$sep$translated ")
        clearInlineTranslate()
    }

    private fun scheduleInlineTranslate(immediate: Boolean = false) {
        inlineTranslateJob?.cancel()
        val settings = _localSettings.value
        if (_playground.value.isSensitivePreviewMode || settings.incognitoMode || settings.offlinePrivacyMode) {
            _inlineTranslateState.update {
                it.copy(
                    isTranslating = false,
                    error = "Đang ẩn danh nên không dịch được"
                )
            }
            return
        }
        val sourceText = _inlineTranslateState.value.fullSourceText.trim()
        if (sourceText.isEmpty()) {
            _inlineTranslateState.update { it.copy(translatedText = "", isTranslating = false, error = null) }
            return
        }
        inlineTranslateJob = viewModelScope.launch {
            if (!immediate) delay(480L)
            _inlineTranslateState.update { it.copy(isTranslating = true, error = null) }
            try {
                val tState = _inlineTranslateState.value
                val fPrefs = _gboardFeaturePrefs.value
                val result = aiService.translateInlineText(
                    sourceText = sourceText,
                    sourceLang = tState.sourceLang,
                    targetLang = tState.targetLang,
                    tone = tState.tone,
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = fPrefs.openRouterApiKey,
                    openRouterModel = fPrefs.openRouterModel
                )
                _inlineTranslateState.update {
                    it.copy(translatedText = result, isTranslating = false, error = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _inlineTranslateState.update {
                    it.copy(isTranslating = false, error = "Chưa dịch được lúc này. Kiểm tra mạng rồi thử lại nhé.")
                }
            }
        }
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

    fun onQuickShortcutInsert(expansion: String) {
        _playground.update { it.copy(panelMode = KeyboardPanelMode.NONE) }
        val state = _playground.value
        val before = state.beforeCursorText + state.composingWord
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        insertDirectText("$sep$expansion ")
    }

    fun toggleSensitivePreviewMode() {
        _playground.update { state ->
            val nextSensitive = !state.isSensitivePreviewMode
            if (nextSensitive) {
                suggestionJob?.cancel()
                deepAssistJob?.cancel()
                inlineTranslateJob?.cancel()
                _aiAssistState.value = AiAssistUiState.Idle
                _freshClipboardChip.value = null
            }
            state.copy(
                isSensitivePreviewMode = nextSensitive,
                panelMode = if (nextSensitive && (state.panelMode == KeyboardPanelMode.AI || state.panelMode == KeyboardPanelMode.TRANSLATE)) {
                    KeyboardPanelMode.NONE
                } else {
                    state.panelMode
                },
                aiSuggestions = if (nextSensitive) emptyList() else state.aiSuggestions,
                isFetchingAiSuggestions = false
            )
        }
        refreshLocalSuggestions()
    }

    fun onEmojiSelected(emoji: String) {
        insertDirectText(emoji)
        if (!_localSettings.value.incognitoMode && !_playground.value.isSensitivePreviewMode) {
            val updatedRecent = (listOf(emoji) + _recentEmojis.value.filterNot { it == emoji }).take(24)
            _recentEmojis.value = updatedRecent
            repository.saveRecentEmojis(updatedRecent)
        }
    }

    fun onSuggestionPicked(suggestion: String) {
        val state = _playground.value
        val cleanedState = deleteSelectionIfAny(state)
        val before = cleanedState.beforeCursorText
        val after = cleanedState.afterCursorText
        val insertChunk = if (cleanedState.composingWord.isNotEmpty()) {
            "$suggestion "
        } else {
            val separator = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
            "$separator$suggestion "
        }
        _playground.value = cleanedState.copy(
            committedText = before + insertChunk + after,
            cursorPosition = before.length + insertChunk.length,
            composingWord = "",
            spellFixSuggestion = null,
            isToolbarPinned = false,
            lastDeletedWordUndo = null
        )
        refreshLocalSuggestions()
        scheduleAiSuggestionsIfAllowed()
    }

    fun clearPlaygroundText() {
        _playground.update {
            it.copy(
                committedText = "",
                cursorPosition = 0,
                selectionAnchor = null,
                composingWord = "",
                isShifted = true,
                isToolbarPinned = true,
                aiSuggestions = emptyList(),
                spellFixSuggestion = null,
                matchingShortcutExpansion = null,
                lastDeletedWordUndo = null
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
                selectionAnchor = null,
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
                val fPrefs = _gboardFeaturePrefs.value
                val result = aiService.fetchSmartSuggestions(
                    contextText = state.beforeCursorText,
                    currentWord = state.composingWord,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = fPrefs.openRouterApiKey,
                    openRouterModel = fPrefs.openRouterModel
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
        lastAiAction = action
        lastAiCustomInstruction = null
        val settings = _localSettings.value
        val state = _playground.value
        if (state.isSensitivePreviewMode || settings.incognitoMode || settings.offlinePrivacyMode) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = action,
                message = "Đang bật bảo mật nên tạm tắt tính năng Viết lại."
            )
            return
        }
        val sourceText = state.fullDisplayText.trim()
        if (sourceText.isEmpty()) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = action,
                message = "Gõ vài chữ vào khung thử trước khi dùng Viết lại nhé."
            )
            return
        }

        deepAssistJob?.cancel()
        deepAssistJob = viewModelScope.launch {
            try {
                val fPrefs = _gboardFeaturePrefs.value
                aiService.streamDeepAssist(
                    inputText = sourceText,
                    action = action,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = fPrefs.openRouterApiKey,
                    openRouterModel = fPrefs.openRouterModel
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Thinking -> _aiAssistState.value = AiAssistUiState.Thinking(action)
                        is AiStreamEvent.Chunk -> _aiAssistState.value = AiAssistUiState.Streaming(action, event.accumulatedText)
                        is AiStreamEvent.Completed -> _aiAssistState.value = AiAssistUiState.Success(action, event.finalText)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Deep AI assist timed out", e)
                _aiAssistState.value = AiAssistUiState.Error(action, "Dịch vụ AI phản hồi chậm quá. Bạn thử lại nhé.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Deep AI assist failed", e)
                _aiAssistState.value = AiAssistUiState.Error(
                    action = action,
                    message = e.localizedMessage ?: "Không kết nối được dịch vụ AI. Kiểm tra mạng rồi thử lại nhé."
                )
            }
        }
    }

    fun runCustomAiEdit(instruction: String) {
        val cleanInst = instruction.trim()
        if (cleanInst.isEmpty()) return
        lastAiAction = AiAssistAction.CUSTOM_EDIT
        lastAiCustomInstruction = cleanInst
        val settings = _localSettings.value
        val state = _playground.value
        if (state.isSensitivePreviewMode || settings.incognitoMode || settings.offlinePrivacyMode) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = AiAssistAction.CUSTOM_EDIT,
                message = "Đang bật bảo mật nên tạm tắt Viết lại."
            )
            return
        }
        val sourceText = state.fullDisplayText.trim()
        if (sourceText.isEmpty()) {
            _aiAssistState.value = AiAssistUiState.Error(
                action = AiAssistAction.CUSTOM_EDIT,
                message = "Bạn gõ nội dung trước rồi mới nhờ AI nhé."
            )
            return
        }
        deepAssistJob?.cancel()
        deepAssistJob = viewModelScope.launch {
            try {
                val fPrefs = _gboardFeaturePrefs.value
                aiService.streamCustomEdit(
                    inputText = sourceText,
                    customInstruction = cleanInst,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = fPrefs.openRouterApiKey,
                    openRouterModel = fPrefs.openRouterModel
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Thinking -> _aiAssistState.value = AiAssistUiState.Thinking(AiAssistAction.CUSTOM_EDIT)
                        is AiStreamEvent.Chunk -> _aiAssistState.value = AiAssistUiState.Streaming(AiAssistAction.CUSTOM_EDIT, event.accumulatedText)
                        is AiStreamEvent.Completed -> _aiAssistState.value = AiAssistUiState.Success(AiAssistAction.CUSTOM_EDIT, event.finalText)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiAssistState.value = AiAssistUiState.Error(
                    action = AiAssistAction.CUSTOM_EDIT,
                    message = e.localizedMessage ?: "Dịch vụ AI đang bận hoặc mất mạng. Thử lại sau nhé."
                )
            }
        }
    }

    fun regenerateLastAiAssist() {
        val custom = lastAiCustomInstruction
        if (!custom.isNullOrBlank()) {
            runCustomAiEdit(custom)
        } else {
            runDeepAiAssist(lastAiAction)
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
                selectionAnchor = null,
                composingWord = "",
                isShifted = false
            )
        }
        _aiAssistState.value = AiAssistUiState.Idle
        refreshLocalSuggestions()
        _snackbarMessage.value = "Đã chèn nội dung từ Viết lại."
    }

    fun dismissAiAssistResult() {
        deepAssistJob?.cancel()
        _aiAssistState.value = AiAssistUiState.Idle
    }

    // --- Shortcuts CRUD ---

    fun addShortcut(trigger: String, expansion: String, category: ShortcutCategory) {
        viewModelScope.launch {
            repository.addShortcut(trigger, expansion, category)
                .onSuccess { _snackbarMessage.value = "Đã lưu mẫu gõ tắt \"$trigger\"." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa thêm được mẫu gõ tắt. Bạn thử lại nhé." }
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
                .onSuccess {
                    _extraShortcutPages.update { list ->
                        list.map { item ->
                            if (item.id == id) {
                                item.copy(
                                    trigger = trigger.trim(),
                                    expansion = expansion.trim(),
                                    category = category.name,
                                    enabled = enabled
                                )
                            } else {
                                item
                            }
                        }
                    }
                    _snackbarMessage.value = "Đã cập nhật mẫu gõ tắt \"$trigger\"."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa cập nhật được mẫu gõ tắt. Thử lại nhé." }
        }
    }

    fun toggleShortcut(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleShortcut(id, enabled)
                .onSuccess {
                    _extraShortcutPages.update { list ->
                        list.map { item ->
                            if (item.id == id) item.copy(enabled = enabled) else item
                        }
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa đổi được trạng thái. Bạn thử lại nhé." }
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
                .onSuccess {
                    _extraShortcutPages.update { list -> list.filterNot { it.id == id } }
                    _snackbarMessage.value = "Đã xóa mẫu gõ tắt."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa xóa được mẫu gõ tắt. Thử lại nhé." }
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
        settingsSaveJob?.cancel()
        val optimisticSettings = _localSettings.value.copy(
            themeMode = ThemeMode.CUSTOM.name,
            customAccentHex = accentHex,
            glassOpacity = glassOpacity.coerceIn(0.15, 0.95)
        )
        _localSettings.value = optimisticSettings
        viewModelScope.launch {
            repository.saveCustomThemeAndActivate(
                name = name,
                accentHex = accentHex,
                tintHex = tintHex,
                glassOpacity = glassOpacity,
                darkSurface = darkSurface,
                currentSettings = optimisticSettings
            )
                .onSuccess { savedSettings ->
                    _localSettings.value = savedSettings
                    _snackbarMessage.value = "Đã lưu và áp dụng chủ đề \"$name\"."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa lưu được chủ đề. Bạn thử lại nhé." }
        }
    }

    fun deleteCustomTheme(id: String) {
        viewModelScope.launch {
            repository.deleteCustomTheme(id)
                .onSuccess {
                    _extraThemePages.update { list -> list.filterNot { it.id == id } }
                    _snackbarMessage.value = "Đã xóa chủ đề."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Chưa xóa được chủ đề. Bạn thử lại nhé." }
        }
    }

    fun clearLocalCacheAndHistory() {
        repository.clearLocalCache()
        _recentEmojis.value = repository.loadRecentEmojis()
        _clipboardItems.value = emptyList()
        _learnedWords.value = emptyMap()
        _freshClipboardChip.value = null
        clearPlaygroundText()
        _snackbarMessage.value = "Đã xóa ảnh tạm và bảng nhớ."
    }

    // --- In-App Update Center, Image Clipboard, Wallpaper, Stickers/GIFs, Personal Dict & OCR ---

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateCheckResult: StateFlow<UpdateCheckResult> = _updateCheckResult.asStateFlow()

    private val _learnedWords = MutableStateFlow(repository.loadLearnedWords())
    val learnedWords: StateFlow<Map<String, Int>> = _learnedWords.asStateFlow()

    private val _customStickers = MutableStateFlow(repository.loadCustomStickers())
    val customStickers: StateFlow<List<String>> = _customStickers.asStateFlow()

    private val _customGifs = MutableStateFlow(repository.loadCustomGifs())
    val customGifs: StateFlow<List<String>> = _customGifs.asStateFlow()

    private val _ocrResultText = MutableStateFlow("")
    val ocrResultText: StateFlow<String> = _ocrResultText.asStateFlow()

    private val _isScanningOcr = MutableStateFlow(false)
    val isScanningOcr: StateFlow<Boolean> = _isScanningOcr.asStateFlow()

    val apkDownloadState: StateFlow<ApkDownloadState> = AppUpdateDownloader.state

    private val _openRouterTestState = MutableStateFlow<String?>(null)
    val openRouterTestState: StateFlow<String?> = _openRouterTestState.asStateFlow()

    private val _isTestingOpenRouter = MutableStateFlow(false)
    val isTestingOpenRouter: StateFlow<Boolean> = _isTestingOpenRouter.asStateFlow()

    fun testOpenRouterConnection() {
        val prefs = _gboardFeaturePrefs.value
        viewModelScope.launch {
            _isTestingOpenRouter.value = true
            _openRouterTestState.value = null
            val result = aiService.testOpenRouterConnection(
                openRouterApiKey = prefs.openRouterApiKey,
                openRouterModel = prefs.openRouterModel
            )
            result.onSuccess { message ->
                _openRouterTestState.value = message
                _snackbarMessage.value = "Đã kết nối được OpenRouter."
            }.onFailure { err ->
                val detail = err.localizedMessage ?: "Không kết nối được OpenRouter. Kiểm tra lại khóa và mạng nhé."
                _openRouterTestState.value = "Lỗi: $detail"
                _snackbarMessage.value = "Không kiểm tra được OpenRouter. Bạn thử lại nhé."
            }
            _isTestingOpenRouter.value = false
        }
    }

    fun startApkDownload(context: Context) {
        val available = _updateCheckResult.value as? UpdateCheckResult.UpdateAvailable ?: return
        val url = available.apkDownloadUrl ?: return
        val fileName = available.apkFileName ?: "LuminaKey-${available.latestVersion}.apk"
        AppUpdateDownloader.startDownload(
            context = context,
            apkUrl = url,
            fileName = fileName,
            versionLabel = "v${available.latestVersion}"
        )
        _snackbarMessage.value = "Đang tải $fileName vào thư mục Tải xuống..."
    }

    fun cancelApkDownload(context: Context) {
        AppUpdateDownloader.cancelDownload(context)
        _snackbarMessage.value = "Đã hủy tải bản cập nhật."
    }

    fun openDownloadsFolder(context: Context) {
        if (!AppUpdateDownloader.openDownloadsFolder(context)) {
            _snackbarMessage.value = "Mở ứng dụng Tệp → Tải xuống để cài đặt."
        }
    }

    fun checkForAppUpdates(currentVersion: String, silentIfUpToDate: Boolean = false) {
        val prefs = _gboardFeaturePrefs.value
        val repoSlug = prefs.updateRepoSlug
        val includePreReleases = prefs.includePreReleases
        viewModelScope.launch {
            if (!silentIfUpToDate) {
                _updateCheckResult.value = UpdateCheckResult.Checking
            }
            val result = UpdateChecker.checkLatestRelease(
                repoSlug = repoSlug,
                currentVersion = currentVersion,
                includePreReleases = includePreReleases
            )
            _updateCheckResult.value = result
            if (!silentIfUpToDate) {
                when (result) {
                    is UpdateCheckResult.UpdateAvailable ->
                        _snackbarMessage.value = "Đã có bản mới ${result.latestVersion}."
                    is UpdateCheckResult.UpToDate ->
                        _snackbarMessage.value = "Bạn đang dùng bản mới nhất ($currentVersion)."
                    is UpdateCheckResult.Error ->
                        _snackbarMessage.value = result.message
                    else -> {}
                }
            }
        }
    }

    fun toggleEnabledLanguage(langCode: String) {
        updateGboardFeaturePrefs { prefs ->
            val current = prefs.enabledLanguages.toMutableList()
            if (langCode in current) {
                if (current.size > 1) current.remove(langCode)
            } else {
                current.add(langCode)
            }
            val active = if (prefs.activeLanguageCode in current) prefs.activeLanguageCode else current.first()
            prefs.copy(enabledLanguages = current, activeLanguageCode = active)
        }
    }

    fun setActiveLanguage(langCode: String) {
        updateGboardFeaturePrefs { prefs ->
            val list = if (langCode in prefs.enabledLanguages) prefs.enabledLanguages else prefs.enabledLanguages + langCode
            prefs.copy(enabledLanguages = list, activeLanguageCode = langCode)
        }
    }

    fun removeLearnedWord(word: String) {
        _learnedWords.value = repository.removeLearnedWord(word)
        _snackbarMessage.value = "Đã xóa từ \"$word\" khỏi từ đã học."
    }

    fun pinImageToClipboard(context: Context, uri: Uri, label: String = "Ảnh đã ghim") {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                ClipboardImageStore.saveClipboardImageFromUri(context, uri)
            }
            if (saved != null) {
                _clipboardItems.value = repository.addClipboardImageItem(
                    imagePath = saved.first,
                    mimeType = saved.second,
                    label = label,
                    pinned = true
                )
                _snackbarMessage.value = "Đã ghim ảnh vào bảng nhớ."
            } else {
                _snackbarMessage.value = "Không lưu được ảnh này. Bạn thử chọn ảnh khác nhé."
            }
        }
    }

    fun setCustomWallpaper(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                ClipboardImageStore.saveWallpaperFromUri(context, uri)
            }
            if (savedPath != null) {
                updateGboardFeaturePrefs {
                    it.copy(
                        visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                        wallpaperImagePath = savedPath
                    )
                }
                _snackbarMessage.value = "Đã đổi ảnh nền bàn phím."
            } else {
                _snackbarMessage.value = "Không mở được ảnh này. Bạn thử ảnh khác nhé."
            }
        }
    }

    fun clearCustomWallpaper() {
        updateGboardFeaturePrefs {
            it.copy(
                visualStyle = KeyboardVisualStyle.GBOARD_MATERIAL.name,
                wallpaperImagePath = ""
            )
        }
        _snackbarMessage.value = "Đã về lại giao diện Material You mặc định."
    }

    fun importCustomSticker(context: Context, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                ClipboardImageStore.saveCustomStickerFromUri(context, uri)
            }
            if (path != null) {
                _customStickers.value = repository.addCustomSticker(path)
                _snackbarMessage.value = "Đã thêm sticker vào bảng sticker."
            } else {
                _snackbarMessage.value = "Không tạo được sticker từ ảnh này. Bạn thử ảnh khác nhé."
            }
        }
    }

    fun removeCustomSticker(path: String) {
        _customStickers.value = repository.removeCustomSticker(path)
    }

    fun importCustomGif(context: Context, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                ClipboardImageStore.saveCustomGifFromUri(context, uri)
            }
            if (path != null) {
                _customGifs.value = repository.addCustomGif(path)
                _snackbarMessage.value = "Đã thêm GIF vào bảng GIF."
            } else {
                _snackbarMessage.value = "Không thêm được GIF (tối đa 12 MB). Bạn chọn tệp nhẹ hơn nhé."
            }
        }
    }

    fun removeCustomGif(path: String) {
        _customGifs.value = repository.removeCustomGif(path)
    }

    fun scanTextFromImageUri(context: Context, uri: Uri) {
        val settings = _localSettings.value
        if (settings.offlinePrivacyMode || settings.incognitoMode) {
            _snackbarMessage.value = "Tắt Ẩn danh hoặc Không dùng mạng để dùng Quét chữ nhé."
            return
        }
        viewModelScope.launch {
            _isScanningOcr.value = true
            try {
                val bmp = withContext(Dispatchers.IO) {
                    ClipboardImageStore.decodeForOcr(context, uri)
                }
                if (bmp == null) {
                    _snackbarMessage.value = "Không đọc được ảnh này. Bạn thử chọn ảnh khác nhé."
                    return@launch
                }
                val fPrefs = _gboardFeaturePrefs.value
                val text = try {
                    aiService.recognizeHandwritingOrOcr(
                        bitmap = bmp,
                        isHandwriting = false,
                        providerMode = currentAiProviderMode(),
                        openRouterApiKey = fPrefs.openRouterApiKey,
                        openRouterModel = fPrefs.openRouterModel
                    )
                } finally {
                    bmp.recycle()
                }
                if (text.isNotBlank()) {
                    _ocrResultText.value = text
                    _clipboardItems.value = repository.addClipboardItem(text = text, pinned = false)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Quét chữ LuminaKey", text))
                    _snackbarMessage.value = "Đã quét chữ và chép vào bảng nhớ."
                } else {
                    _snackbarMessage.value = "Không thấy chữ rõ trong ảnh. Bạn thử chụp nét hơn nhé."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.message?.take(200) ?: "Mất mạng nên chưa quét chữ được. Thử lại nhé."
            } finally {
                _isScanningOcr.value = false
            }
        }
    }

    // --- Firebase OpenRouter Key Sync (Owner-only Firestore) ---

    fun saveOpenRouterConfig(
        apiKey: String,
        model: String,
        syncToCloud: Boolean = _gboardFeaturePrefs.value.openRouterCloudSyncEnabled
    ) {
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim()
        updateGboardFeaturePrefs {
            it.copy(
                openRouterApiKey = cleanKey,
                openRouterModel = cleanModel,
                openRouterCloudSyncEnabled = syncToCloud
            )
        }
        if (syncToCloud) {
            viewModelScope.launch {
                repository.saveUserAiConfig(
                    openRouterApiKey = cleanKey,
                    openRouterModel = cleanModel,
                    aiProviderMode = _gboardFeaturePrefs.value.aiProviderMode
                ).onSuccess {
                    _cloudAiConfigStatus.value = if (cleanKey.isNotBlank()) {
                        "Đã lưu và đồng bộ khóa OpenRouter lên Firebase"
                    } else {
                        "Đã xóa khóa OpenRouter trên Firebase"
                    }
                    _snackbarMessage.value = "Đã đồng bộ khóa OpenRouter lên Firebase."
                }.onFailure { err ->
                    _cloudAiConfigStatus.value = "Đã lưu trên máy (chưa đồng bộ Firebase)"
                    _snackbarMessage.value = err.localizedMessage ?: "Đã lưu trên máy. Đăng nhập Google để đồng bộ lên Firebase."
                }
            }
        } else {
            _cloudAiConfigStatus.value = "Chỉ lưu trên máy"
            _snackbarMessage.value = "Đã lưu khóa OpenRouter trên máy."
        }
    }

    fun saveSharedOpenRouterConfigToFirebase(
        apiKey: String,
        model: String
    ) {
        val cleanKey = apiKey.trim()
        val cleanModel = model.trim().ifBlank { LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL }
        viewModelScope.launch {
            repository.saveSharedOpenRouterConfig(
                openRouterApiKey = cleanKey,
                defaultModel = cleanModel,
                enabled = cleanKey.isNotEmpty()
            ).onSuccess {
                _gboardFeaturePrefs.value = repository.loadGboardFeaturePrefs()
                _cloudAiConfigStatus.value = if (cleanKey.isNotEmpty()) {
                    "Đã lưu khóa OpenRouter dùng chung lên Firebase"
                } else {
                    "Đã xóa khóa OpenRouter trên Firebase"
                }
                _snackbarMessage.value = if (cleanKey.isNotEmpty()) {
                    "Đã lưu khóa OpenRouter lên Firebase, máy khác đăng nhập sẽ tự nhận."
                } else {
                    "Đã xóa khóa OpenRouter khỏi Firebase."
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage
                    ?: "Không lưu được lên Firebase vì chỉ chủ app mới có quyền."
            }
        }
    }

    // --- Custom Uploaded Fonts (.ttf / .otf via zero-permission SAF) ---

    fun refreshCustomFonts(context: Context) {
        _customFonts.value = CustomFontStore.listFonts(context)
    }

    fun importCustomFont(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CustomFontStore.importFont(context, uri)
            }
            result.onSuccess { entry ->
                _customFonts.value = CustomFontStore.listFonts(context)
                updateGboardFeaturePrefs {
                    it.copy(
                        keyFontStyle = KeyFontStyle.CUSTOM_UPLOADED.name,
                        customFontPath = entry.filePath,
                        customFontDisplayName = entry.displayName
                    )
                }
                _snackbarMessage.value = "Đã thêm và dùng font \"${entry.displayName}\"."
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Không dùng được tệp font này. Bạn thử tệp khác nhé."
            }
        }
    }

    fun renameCustomFont(context: Context, fontId: String, newName: String) {
        val updatedList = CustomFontStore.renameFont(context, fontId, newName)
        _customFonts.value = updatedList
        val active = updatedList.firstOrNull { it.filePath == _gboardFeaturePrefs.value.customFontPath }
        if (active != null) {
            updateGboardFeaturePrefs { it.copy(customFontDisplayName = active.displayName) }
        }
        _snackbarMessage.value = "Đã đổi tên font thành \"${newName.trim()}\"."
    }

    fun deleteCustomFont(context: Context, fontId: String) {
        val removed = _customFonts.value.firstOrNull { it.id == fontId }
        val updatedList = CustomFontStore.deleteFont(context, fontId)
        _customFonts.value = updatedList
        if (removed != null && _gboardFeaturePrefs.value.customFontPath == removed.filePath) {
            updateGboardFeaturePrefs {
                it.copy(
                    keyFontStyle = KeyFontStyle.BE_VIETNAM.name,
                    customFontPath = "",
                    customFontDisplayName = ""
                )
            }
        }
        _snackbarMessage.value = "Đã xóa font."
    }

    // --- Pro Theme Studio JSON Export / Import ---

    fun exportStudioThemeJson(context: Context): String {
        val json = ThemeJsonCodec.encode(_localSettings.value, _gboardFeaturePrefs.value)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Giao diện LuminaKey", json))
        _snackbarMessage.value = "Đã chép mã giao diện vào bảng nhớ."
        return json
    }

    fun importStudioThemeJson(rawJson: String): Boolean {
        val decoded = ThemeJsonCodec.decode(rawJson, _localSettings.value, _gboardFeaturePrefs.value)
            ?: return false
        updateSettings { decoded.first }
        updateGboardFeaturePrefs { decoded.second }
        _snackbarMessage.value = "Đã áp dụng giao diện từ mã sao lưu."
        return true
    }

    // --- Community Theme Gallery Actions ---

    fun applyCommunityTheme(theme: CommunityTheme, openForRemix: Boolean = false) {
        updateSettings {
            it.copy(
                themeMode = ThemeMode.CUSTOM.name,
                customAccentHex = theme.accentHex,
                glassOpacity = theme.glassOpacity.coerceIn(0.15, 0.95)
            )
        }
        updateGboardFeaturePrefs {
            it.copy(
                visualStyle = if (theme.wallpaperPresetId.isNotBlank()) {
                    KeyboardVisualStyle.CUSTOM_WALLPAPER.name
                } else {
                    KeyboardVisualStyle.LIQUID_GLASS.name
                },
                customThemeDarkSurface = theme.darkSurface,
                wallpaperPresetId = theme.wallpaperPresetId,
                wallpaperImagePath = if (theme.wallpaperPresetId.isNotBlank()) "" else it.wallpaperImagePath,
                wallpaperTintHex = theme.tintHex,
                glassBlurDp = theme.glassBlurDp.toFloat().coerceIn(0f, 28f),
                keyShapeStyle = KeyShapeStyle.fromRaw(theme.keyShapeStyle).name,
                keyMaterialStyle = KeyMaterialStyle.fromRaw(theme.keyMaterialStyle).name,
                keyFontStyle = KeyFontStyle.fromRaw(theme.keyFontStyle).name,
                customFontPath = "",
                customKeyFillHex = theme.keyFillHex,
                customKeyTextHex = theme.keyTextHex,
                gradientEnabled = false,
                activeCommunityThemeId = theme.id
            )
        }
        if (!theme.id.startsWith("featured_")) {
            viewModelScope.launch {
                repository.updateCommunityThemeCounter(
                    themeId = theme.id,
                    nextLikesCount = theme.likesCount,
                    nextDownloadsCount = theme.downloadsCount + 1L
                )
            }
        }
        _snackbarMessage.value = if (openForRemix) {
            "Đã mở \"${theme.name}\" trong Giao diện để bạn sửa tiếp."
        } else {
            "Đã áp dụng chủ đề \"${theme.name}\"."
        }
    }

    fun publishCurrentThemeToCommunity(
        title: String,
        description: String,
        category: CommunityThemeCategory
    ) {
        val settings = _localSettings.value
        val prefs = _gboardFeaturePrefs.value
        viewModelScope.launch {
            repository.publishCommunityTheme(
                name = title.trim(),
                description = description.trim(),
                category = category,
                settings = settings,
                featurePrefs = prefs
            )
                .onSuccess {
                    _snackbarMessage.value = "Đã đăng chủ đề \"$title\" lên cộng đồng."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Chưa đăng được chủ đề. Bạn đăng nhập Google trước nhé."
                }
        }
    }

    fun toggleLikeCommunityTheme(theme: CommunityTheme) {
        val alreadyLiked = theme.id in _likedCommunityThemeIds.value
        _likedCommunityThemeIds.update { set ->
            if (alreadyLiked) set - theme.id else set + theme.id
        }
        if (!theme.id.startsWith("featured_")) {
            viewModelScope.launch {
                repository.updateCommunityThemeCounter(
                    themeId = theme.id,
                    nextLikesCount = (theme.likesCount + if (alreadyLiked) -1L else 1L).coerceAtLeast(0L),
                    nextDownloadsCount = theme.downloadsCount
                )
            }
        }
    }

    fun deleteCommunityTheme(themeId: String) {
        viewModelScope.launch {
            repository.deleteCommunityTheme(themeId)
                .onSuccess {
                    if (_gboardFeaturePrefs.value.activeCommunityThemeId == themeId) {
                        updateGboardFeaturePrefs { it.copy(activeCommunityThemeId = "") }
                    }
                    _snackbarMessage.value = "Đã xóa chủ đề khỏi cộng đồng."
                }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Chưa xóa được chủ đề. Bạn thử lại nhé." }
        }
    }

    // --- Emoji Kitchen Favorites ---

    fun toggleEmojiKitchenFavorite(pairKey: String) {
        _emojiKitchenFavorites.value = repository.toggleEmojiKitchenFavorite(pairKey)
    }

    // --- UX-First Settings Profiles, Per-Section Reset, Backup/Restore & Clear Learned Data ---

    fun applyQuickSettingsProfile(profile: QuickSettingsProfile) {
        when (profile) {
            QuickSettingsProfile.BALANCED -> {
                updateSettings {
                    it.copy(
                        hapticFeedback = true,
                        autoSpellCheck = true,
                        ecoBatteryMode = false
                    )
                }
                updateGboardFeaturePrefs {
                    it.copy(
                        performanceTier = PerformanceTier.BALANCED.name,
                        litePerformanceMode = false,
                        glassBlurDp = 14f,
                        specularRimIntensity = 0.85f,
                        keyRolloverEnabled = true,
                        chordingEnabled = true,
                        progressiveBackspaceEnabled = true,
                        showKeyPopupPreview = true,
                        keypressSoundEnabled = false,
                        longPressDelayMs = 260,
                        vibrationStrength = 0.65f,
                        vibrationDurationMs = 16
                    )
                }
            }
            QuickSettingsProfile.SPEED_PRO -> {
                updateSettings {
                    it.copy(
                        hapticFeedback = true,
                        autoSpellCheck = true,
                        ecoBatteryMode = false
                    )
                }
                updateGboardFeaturePrefs {
                    it.copy(
                        performanceTier = PerformanceTier.AUTO.name,
                        litePerformanceMode = false,
                        glideTypingEnabled = true,
                        keyRolloverEnabled = true,
                        chordingEnabled = true,
                        progressiveBackspaceEnabled = true,
                        smartPunctuationSpacing = true,
                        doubleSpacePeriod = true,
                        showKeyPopupPreview = false,
                        keypressSoundEnabled = false,
                        longPressDelayMs = 190,
                        vibrationStrength = 0.50f,
                        vibrationDurationMs = 10,
                        spacebarSensitivity = 1.35f,
                        edgePalmRejectionDp = 10
                    )
                }
            }
            QuickSettingsProfile.MINIMAL_BATTERY -> {
                updateSettings {
                    it.copy(
                        hapticFeedback = false,
                        ecoBatteryMode = true
                    )
                }
                updateGboardFeaturePrefs {
                    it.copy(
                        performanceTier = PerformanceTier.LITE.name,
                        litePerformanceMode = true,
                        glassBlurDp = 0f,
                        specularRimIntensity = 0.35f,
                        showGlideTrail = false,
                        showKeyPopupPreview = false,
                        keypressSoundEnabled = false,
                        voiceButtonEnabled = false
                    )
                }
            }
        }
        _snackbarMessage.value = "Đã áp dụng cấu hình \"${profile.label}\"."
    }

    fun resetSettingsSection(section: SettingsSectionId) {
        val defaults = GboardFeaturePrefs()
        when (section) {
            SettingsSectionId.TYPING_VI -> {
                updateSettings {
                    it.copy(
                        inputMethod = InputMethodMode.TELEX.name,
                        languageMode = LanguageMode.VI_EN.name,
                        autoSpellCheck = true
                    )
                }
                updateGboardFeaturePrefs {
                    it.copy(
                        glideTypingEnabled = defaults.glideTypingEnabled,
                        modernTonePlacement = defaults.modernTonePlacement,
                        recomposeOnCursorReturn = defaults.recomposeOnCursorReturn,
                        autoRestoreEnglish = defaults.autoRestoreEnglish,
                        autoCapitalization = defaults.autoCapitalization,
                        doubleSpacePeriod = defaults.doubleSpacePeriod,
                        smartPunctuationSpacing = defaults.smartPunctuationSpacing
                    )
                }
            }
            SettingsSectionId.HAPTIC_GESTURE -> {
                updateSettings { it.copy(hapticFeedback = true) }
                updateGboardFeaturePrefs {
                    it.copy(
                        keypressSoundEnabled = defaults.keypressSoundEnabled,
                        vibrationStrength = defaults.vibrationStrength,
                        vibrationDurationMs = defaults.vibrationDurationMs,
                        keySoundProfile = defaults.keySoundProfile,
                        longPressDelayMs = defaults.longPressDelayMs,
                        showKeyPopupPreview = defaults.showKeyPopupPreview,
                        chordingEnabled = defaults.chordingEnabled,
                        progressiveBackspaceEnabled = defaults.progressiveBackspaceEnabled,
                        spacebarCursorEnabled = defaults.spacebarCursorEnabled,
                        spacebarSensitivity = defaults.spacebarSensitivity,
                        gestureDeleteEnabled = defaults.gestureDeleteEnabled,
                        flickKeysEnabled = defaults.flickKeysEnabled,
                        edgePalmRejectionDp = defaults.edgePalmRejectionDp,
                        keyRolloverEnabled = defaults.keyRolloverEnabled
                    )
                }
            }
            SettingsSectionId.LAYOUT_ERGONOMICS -> {
                updateSettings {
                    it.copy(
                        keyboardHeightScale = 1.0,
                        oneHandedMode = OneHandedMode.NONE.name,
                        showNumberRow = true
                    )
                }
                updateGboardFeaturePrefs {
                    it.copy(
                        latinLayout = defaults.latinLayout,
                        showSecondaryHints = defaults.showSecondaryHints,
                        bottomLiftDp = defaults.bottomLiftDp,
                        sideMarginDp = defaults.sideMarginDp,
                        floatingKeyboardMode = false,
                        autoFloatOnLandscape = defaults.autoFloatOnLandscape,
                        splitKeyboardMode = false,
                        splitGapDp = defaults.splitGapDp,
                        perAppProgrammerRowEnabled = defaults.perAppProgrammerRowEnabled
                    )
                }
            }
            SettingsSectionId.CORRECTION_DICT -> {
                updateGboardFeaturePrefs {
                    it.copy(
                        autocorrectLevel = defaults.autocorrectLevel,
                        postCorrectionEnabled = defaults.postCorrectionEnabled,
                        splitMissingSpaceEnabled = defaults.splitMissingSpaceEnabled,
                        undoAutoCorrectOnBackspace = defaults.undoAutoCorrectOnBackspace,
                        blockOffensiveWords = defaults.blockOffensiveWords,
                        nextWordPredictionEnabled = defaults.nextWordPredictionEnabled
                    )
                }
            }
            SettingsSectionId.CLIPBOARD_PRIVACY -> {
                updateSettings { it.copy(incognitoMode = false, offlinePrivacyMode = false) }
                updateGboardFeaturePrefs {
                    it.copy(
                        clipboardHistoryEnabled = defaults.clipboardHistoryEnabled,
                        clipboardTtlMinutes = defaults.clipboardTtlMinutes,
                        recentScreenshotsInClipboard = defaults.recentScreenshotsInClipboard,
                        autoIncognitoPrivateBrowser = defaults.autoIncognitoPrivateBrowser
                    )
                }
            }
            SettingsSectionId.AI_SYNC -> {
                updateGboardFeaturePrefs {
                    it.copy(
                        aiProviderMode = defaults.aiProviderMode,
                        openRouterCloudSyncEnabled = defaults.openRouterCloudSyncEnabled,
                        smartVoiceRamblerEnabled = defaults.smartVoiceRamblerEnabled
                    )
                }
            }
            SettingsSectionId.ACCESSIBILITY_BACKUP -> {
                updateGboardFeaturePrefs {
                    it.copy(
                        latinLayout = if (it.latinLayout == LatinKeyboardLayout.MORSE.name) {
                            LatinKeyboardLayout.QWERTY.name
                        } else {
                            it.latinLayout
                        },
                        morseCharTimeoutMs = defaults.morseCharTimeoutMs,
                        morseWordTimeoutMs = defaults.morseWordTimeoutMs,
                        morseRepeatRateMs = defaults.morseRepeatRateMs,
                        stylusGestureEnabled = defaults.stylusGestureEnabled
                    )
                }
            }
        }
        _snackbarMessage.value = "Đã đặt lại về mặc định."
    }

    fun clearAllLearnedData() {
        repository.clearAllLearnedData()
        _learnedWords.value = emptyMap()
        _snackbarMessage.value = "Đã xóa hết từ riêng và thói quen gõ đã học."
    }

    fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String): Boolean {
        val ok = repository.importBackupJson(rawJson)
        if (ok) {
            _localSettings.value = repository.loadLocalSettingsFallback()
            _gboardFeaturePrefs.value = repository.loadGboardFeaturePrefs()
            _learnedWords.value = repository.loadLearnedWords()
            _snackbarMessage.value = "Đã khôi phục cài đặt."
        } else {
            _snackbarMessage.value = "Mã sao lưu không hợp lệ. Kiểm tra xem bạn đã chép đủ chưa nhé."
        }
        return ok
    }
}
