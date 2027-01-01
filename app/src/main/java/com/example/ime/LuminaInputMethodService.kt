package com.example.ime

import com.example.ui.KeyboardCallbacks
import com.example.ui.KeyboardClipboardCallbacks
import com.example.ui.KeyboardCoreState
import com.example.ui.KeyboardPanelCallbacks
import com.example.ui.KeyboardPanelState
import com.example.ui.KeyboardSuggestionState
import com.example.ui.KeyboardToolCallbacks
import com.example.ui.KeyboardTypingCallbacks
import com.example.ui.KeyboardUiState
import com.example.ui.ShownLook
import com.example.ui.rememberShownLook
import com.example.ui.shownLook
import com.example.ui.theme.warmKeyFont
import com.example.data.minuteOfDay
import com.example.data.SymbolsStart
import com.example.data.SavedLook
import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.UserManager
import android.text.InputType
import android.util.Size
import android.view.Gravity
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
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
import com.example.ai.AiAssistAction
import com.example.ai.AiStreamEvent
import com.example.ai.LuminaAiService
import com.example.ai.TranslateLanguage
import com.example.data.AiProviderMode
import com.example.data.BedImage
import com.example.data.ClipboardConsumeGuard
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartChip
import com.example.data.ClipboardSmartExtractor
import com.example.data.CustomFontStore
import com.example.data.DevicePerformanceInspector
import com.example.data.activeOpenRouterKey
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.KeyboardStore
import com.example.data.LandscapeLayoutMode
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.data.LuminaCrashGuard
import com.example.data.OneHandedMode
import com.example.data.PerformanceTier
import com.example.data.RecentScreenshotsScanner
import com.example.data.TextShortcut
import com.example.data.WallpaperBitmapCache
import com.example.data.ensureAppCheckConfigured
import com.example.engine.ActiveInputTarget
import com.example.engine.AdaptiveTouchEngine
import com.example.engine.AmountChip
import com.example.engine.ChinesePinyinEngine
import com.example.engine.ComposingBufferRecovery
import com.example.engine.CursorSyncGuard
import com.example.engine.EditorQuirksProfile
import com.example.engine.EditorShadow
import com.example.engine.FastTextTables
import com.example.engine.Hangul2BeolsikEngine
import com.example.engine.HardwareKey
import com.example.engine.HostLagCircuitBreaker
import com.example.engine.ImeIpcActor
import com.example.engine.InputConnectionQuirks
import com.example.engine.InternalBufferEditor
import com.example.engine.InternalBufferState
import com.example.engine.JapaneseRomajiEngine
import com.example.engine.KeyBounceFilter
import com.example.engine.KeyboardLanguage
import com.example.engine.MinimalDeltaCommit
import com.example.engine.OfflineLexiconStore
import com.example.engine.OnDeviceDecoderEngine
import com.example.engine.PersonalizedSpatialModel
import com.example.engine.PhantomSpaceController
import com.example.engine.SelectionEcho
import com.example.engine.ShiftState
import com.example.engine.ShiftStateMachine
import com.example.engine.SpeculativeDecodeCache
import com.example.engine.TextTransformTools
import com.example.engine.TrackedConnection
import com.example.engine.TypingAssists
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseDictionary
import com.example.engine.VietnameseInputEngine
import com.example.ui.FloatingKeyboardGeometry
import com.example.ui.InImeCameraMode
import com.example.ui.KeyboardGesturesAndShield
import com.example.ui.LuminaKeyboard
import com.example.ui.usesLowLayout
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.resolveKeyboardTokens
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceCommand
import com.example.voice.VoiceInputController
import com.example.voice.VoiceInputState
import java.io.File
import java.io.FileOutputStream
import java.text.BreakIterator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Native Android System InputMethodService for LuminaKey.
 * Full Gboard-grade keyboard with:
 * - OpenKey/UniKey-accurate Vietnamese Telex/VNI + 10 languages (EN, KO, JA, ZH, RU, TH, FR, DE, ES)
 * - True Transparent Floating Window with TOUCHABLE_INSETS_REGION pass-through
 * - 1-Tap Backspace on Selected Text (Select All) + Grapheme-safe Emoji Backspace + Undo/Redo stack
 * - Live In-IME Translate, Gemini AI Assist, and Handwriting Vision OCR
 * - Image + Text Clipboard, Animated GIF89a, Vietnamese Stickers & Emoji Kitchen via commitContent
 * - Low-RAM Lite auto-detection and aggressive memory trimming
 */
class LuminaInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val imeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var mirror: LocalKeyboardMirror
    private lateinit var voiceController: VoiceInputController
    private val aiService = LuminaAiService()
    private lateinit var keyFeedback: KeyFeedback
    private val bounceFilter = KeyBounceFilter()
    /** Học từ chạy lần lượt ở luồng riêng, không chen vào lúc gõ. */
    private val historyDispatcher = Dispatchers.IO.limitedParallelism(1)

    private var settings by mutableStateOf(KeyboardSettings())
    private var featurePrefs by mutableStateOf(GboardFeaturePrefs())
    private var savedLooks by mutableStateOf<List<SavedLook>>(emptyList())
    private var activeLanguage by mutableStateOf(KeyboardLanguage.VI)
    private var shortcuts by mutableStateOf<List<TextShortcut>>(emptyList())
    private var recentEmojis by mutableStateOf<List<String>>(emptyList())
    private var clipboardItems by mutableStateOf<List<ClipboardItem>>(emptyList())
    @Volatile private var learnedWords: Map<String, Int> = emptyMap()
    @Volatile private var personalBigrams: Map<String, Map<String, Int>> = emptyMap()
    private val personalLearning = com.example.engine.PersonalLearningEngine()
    @Volatile private var activeEmojiMatch: VietnameseDictionary.EmojiPredictionMatch? = null
    private val learningBatchLock = Any()
    private val pendingLearnedWords = ArrayList<String>(16)
    private val pendingLearnedBigrams = ArrayList<Pair<String, String>>(16)
    private var pendingRecentEmojisToSave: List<String>? = null
    private var learningFlushJob: Job? = null
    private var blockedSuggestions by mutableStateOf<Set<String>>(emptySet())
    private var customStickers by mutableStateOf<List<String>>(emptyList())
    private var customGifs by mutableStateOf<List<String>>(emptyList())

    private lateinit var clipboardConsumeGuard: ClipboardConsumeGuard
    private var freshClipboardChip by mutableStateOf<String?>(null)
    private var freshClipboardSmartChips by mutableStateOf<List<ClipboardSmartChip>>(emptyList())
    private var freshClipboardPastePayload by mutableStateOf<String?>(null)
    private var freshClipboardItem by mutableStateOf<ClipboardItem?>(null)
    private var lastSyncedSystemClipKey: String? = null
    private var activeFreshClipKey: String? = null
    private var activeFreshScreenshotKey: String? = null
    private var clipboardSyncJob: Job? = null
    private var screenshotScanJob: Job? = null
    private var screenshotsObserver: ContentObserver? = null
    private var observedScreenshotsTreeUri: String = ""
    private var emojiKitchenFavorites by mutableStateOf<List<String>>(emptyList())

    // Core IME Input Primitives (14 Gboard-grade protections + Rust-grade lag-free pipeline)
    private var editorQuirks by mutableStateOf(EditorQuirksProfile())
    private var activeInputTarget by mutableStateOf(ActiveInputTarget.HOST_APP)
    private var shiftState by mutableStateOf(ShiftState.AUTO_SHIFT)
    private val cursorSyncGuard = CursorSyncGuard()
    private val hostLagBreaker = HostLagCircuitBreaker(SystemClock::uptimeMillis)
    private val editorShadow = EditorShadow(SystemClock::uptimeMillis, hostLagBreaker)
    private val ipcActor = ImeIpcActor(hostLagBreaker)
    private val speculativeDecodeCache = SpeculativeDecodeCache()
    private var trackedConnection: TrackedConnection? = null
    private val phantomSpace = PhantomSpaceController()
    private val spatialModel = PersonalizedSpatialModel()
    private val touchHabitTracker = AdaptiveTouchEngine.TouchHabitTracker()
    private var activeUnicodeStyle by mutableStateOf<TextTransformTools.UnicodeStyle?>(null)
    private var translateBuffer = InternalBufferState()
    private var aiPromptBuffer by mutableStateOf(InternalBufferState())
    private var clipboardEditBuffer by mutableStateOf(InternalBufferState())
    private var clipboardEditItemId by mutableStateOf<String?>(null)
    private var emojiSearchBuffer by mutableStateOf(InternalBufferState())
    private var activeExpressionTab by mutableStateOf(com.example.ui.ExpressionTab.EMOJI)
    private val recentlySuppressedWords = LinkedHashSet<String>()

    // Composition states across engines + Minimal-Delta tracking
    private var viState = VietnameseCompositionState()
    private var keepRawWords: Set<String> = emptySet()
    private var rawKeysChip by mutableStateOf<String?>(null)
    private var amountChip: AmountChip? = null
    private val consumedHardwareKeys = mutableSetOf<Int>()
    private var composingWord by mutableStateOf("")
    private var isMinimalDeltaWordActive: Boolean = false
    private var suggestionRefreshJob: Job? = null
    private var suggestionComputeJob: Job? = null
    private var recomposeRecoveryJob: Job? = null
    private var suggestionGeneration: Long = 0L
    private var localTypedTail: String = ""
    private var editorTailTrusted: Boolean = false
    private var lastEditorCommitUptimeMs: Long = 0L

    private fun isEditorTailFresh(): Boolean =
        editorTailTrusted && (android.os.SystemClock.uptimeMillis() - lastEditorCommitUptimeMs) < 220L
    private var safeBottomInsetDp by mutableStateOf(0.dp)
    private var safeTopInsetDp by mutableStateOf(0.dp)

    // Editor & keyboard state
    private var lastEditorKey: String? = null
    private var fieldType by mutableStateOf(KeyboardFieldType.NORMAL)
    private var imeAction by mutableStateOf(KeyboardImeAction.NEWLINE)
    private var rawImeActionId: Int = EditorInfo.IME_ACTION_NONE
    private var isShifted by mutableStateOf(true)
    private var isCapsLock by mutableStateOf(false)
    private var isSymbolsLayer by mutableStateOf(false)
    private var panelMode by mutableStateOf(KeyboardPanelMode.NONE)
    private var touchResetEpoch by mutableIntStateOf(0)
    private var isToolbarPinned by mutableStateOf(true)
    private var isSensitiveField by mutableStateOf(false)
    private var isAutoIncognito by mutableStateOf(false)
    private var isSelectionActive by mutableStateOf(false)
    private var manualSelectMode by mutableStateOf(false)
    private var hasEditorSelection: Boolean = false
    private var textEditCapabilities by mutableStateOf(TextEditCapabilities())
    private var autoExamPackage by mutableStateOf<String?>(null)
    private var autoExamDismissedForPackage by mutableStateOf<String?>(null)
    private var manualExamMode by mutableStateOf(false)
    private var examStartedAtMs by mutableLongStateOf(0L)
    private var examNoticeMessage by mutableStateOf<String?>(null)
    private var examNoticeJob: Job? = null
    private var isPhysicalKeyboardAttached by mutableStateOf(false)
    /** Người dùng bấm hiện phím ảo dù đang cắm bàn phím rời; nhớ tới khi rút ra. */
    private var showKeysWithPhysical by mutableStateOf(false)
    private var currentSelStart: Int = -1
    private var currentSelEnd: Int = -1
    private var swipeDeleteAnchorPos: Int = -1
    private var swipeDeletePreviewActive: Boolean = false

    // Suggestions, inline math, emoji prediction, Smart Compose, Glide swap, undo/redo, double-space
    private var localSuggestions by mutableStateOf<List<String>>(emptyList())
    private var spellFix by mutableStateOf<String?>(null)
    private var matchingShortcut by mutableStateOf<String?>(null)
    private var mathResultChip by mutableStateOf<String?>(null)
    private var emojiPrediction by mutableStateOf<String?>(null)
    private var smartComposeChip by mutableStateOf<String?>(null)
    private var lastDeletedWordUndo by mutableStateOf<String?>(null)
    private var lastSpaceTimestampMs: Long = 0L
    private var lastShiftTapMs: Long = 0L
    private var lastAutoSpaceInserted: Boolean = false
    private var lastAutoCorrectionPair: Pair<String, String>? = null // (rawTyped, correctedOut)
    private var lastGlidedWordLength: Int = 0
    private var lastGlidedWordText: String? = null
    private var lastGlidedCandidates: List<String> = emptyList()
    private var lastCommittedWordForBigram: String = ""
    private val editHistory = com.example.engine.EditHistoryStack()
    private var backspaceHoldStartMs: Long = 0L
    private var undoHistoryEntries by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var canUndoState by mutableStateOf(false)
    private var canRedoState by mutableStateOf(false)
    private var showQuickUndoRedoState by mutableStateOf(false)
    private var quickUndoBannerState by mutableStateOf(com.example.engine.QuickUndoBanner.HIDDEN)

    // API 30+ Inline Autofill / Passkey / OTP suggestions (generation-guarded against cross-field leaks)
    private var inlineSuggestionViews by mutableStateOf<List<View>>(emptyList())
    private var inlineSuggestionGeneration: Long = 0L
    private var ephemeralOtpJob: Job? = null

    // In-IME AI, Translate, Camera OCR & Handwriting state
    private var aiAssistState by mutableStateOf<AiAssistUiState>(AiAssistUiState.Idle)
    private var lastAiAction: AiAssistAction? = null
    private var lastCustomAiInstruction: String = ""
    private var smartReplies by mutableStateOf<List<String>>(emptyList())
    private var aiTargetHadSelection: Boolean = false
    private var aiSourceLength: Int = 0
    private var aiTargetAfterLength: Int = 0
    private var aiOriginalSourceText: String = ""
    private var inlineTranslateState by mutableStateOf(InlineTranslateState())
    private var translateJob: Job? = null
    private var aiJob: Job? = null
    private var smartReplyJob: Job? = null
    private var isRecognizingHandwriting by mutableStateOf(false)
    private var handwritingStatus by mutableStateOf<String?>(null)
    private var isProcessingCamera by mutableStateOf(false)
    private var cameraExtractedBlocks by mutableStateOf<List<String>>(emptyList())
    private var cameraStatusMessage by mutableStateOf<String?>(null)

    // True Floating Window state & bounds for TOUCHABLE_INSETS_REGION
    private var rootComposeView: ComposeView? = null
    private var isImeWindowVisible by mutableStateOf(false)
    private var floatingXFraction by mutableFloatStateOf(FloatingKeyboardGeometry.DEFAULT_X_FRACTION)
    private var floatingYFraction by mutableFloatStateOf(FloatingKeyboardGeometry.DEFAULT_Y_FRACTION)
    private var floatingWidthFraction by mutableFloatStateOf(0.84f)
    private var floatingHeightScale by mutableFloatStateOf(1.0f)
    private var isDraggingFloating by mutableStateOf(false)
    private var floatingPreDragYFraction: Float? = null
    private var isNearBottomDock by mutableStateOf(false)
    private var floatingWindowRect: AndroidRect = AndroidRect()
    private var displayBoundsPx by mutableStateOf(1080 to 2200)
    private var lastAppliedFloatingLayout: Boolean? = null
    private var keyboardSpace = DpSize(360.dp, 780.dp)
    private var lastWindowWidthPx: Float = 1080f
    private var lastWindowHeightPx: Float = 2200f
    private var lastFloatingLayoutRequestMs: Long = 0L

    // Direct Boot CE storage readiness & unlock receiver
    private var isCeStorageInitialized: Boolean = false
    private var userUnlockedReceiver: BroadcastReceiver? = null

    // Real-time system clipboard observer & SharedPreferences live sync listener
    private var clipboardManager: ClipboardManager? = null
    private val primaryClipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!ImeWindowGuards.shouldHandleClipboardCallback(
                isInputViewShown = isInputViewShown,
                isWindowVisible = isImeWindowVisible,
                clipboardHistoryEnabled = featurePrefs.clipboardHistoryEnabled || isSensitiveField,
                isPrivacyActive = isEffectiveIncognito()
            )
        ) return@OnPrimaryClipChangedListener
        imeScope.launch {
            syncSystemClipboardIfAllowed()
        }
    }
    private val pendingStores = mutableSetOf<KeyboardStore>()
    private var storeReloadJob: Job? = null
    private var clipboardRetryJob: Job? = null
    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        val stores = mirror.storesToReload(key)
        if (stores.isNotEmpty()) {
            pendingStores += stores
            scheduleStoreReload()
        }
    }

    override fun getCurrentInputConnection(): InputConnection? {
        val raw = super.getCurrentInputConnection() ?: return null
        trackedConnection?.let { if (it.raw === raw) return it }
        return TrackedConnection(raw, editorShadow, ipcActor).also { trackedConnection = it }
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        runCatching {
            val current = lifecycleRegistry.currentState
            if (current == Lifecycle.State.DESTROYED || current == target) return
            lifecycleRegistry.currentState = target
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.lifecycle", it)
        }
    }

    private fun isAutoExamSafeActive(): Boolean =
        featurePrefs.examAutoDetectEnabled &&
            autoExamPackage != null &&
            autoExamDismissedForPackage != autoExamPackage

    private fun isExamSafeActive(): Boolean =
        manualExamMode || isAutoExamSafeActive()

    private fun isExamSuggestionsHidden(): Boolean =
        isExamSafeActive() && featurePrefs.examHideSuggestionsEnabled

    private fun ensureExamTimerStarted() {
        if (examStartedAtMs == 0L) {
            examStartedAtMs = SystemClock.elapsedRealtime()
        }
    }

    private fun showExamNotice(message: String = ExamSafeGuard.NOTICE_BLOCKED_ACTION) {
        examNoticeMessage = message
        examNoticeJob?.cancel()
        examNoticeJob = imeScope.launch {
            delay(2600L)
            examNoticeMessage = null
        }
    }

    private fun handleToggleExamSafeMode() {
        if (isExamSafeActive()) {
            manualExamMode = false
            examStartedAtMs = 0L
            if (autoExamPackage != null) {
                autoExamDismissedForPackage = autoExamPackage
            }
            examNoticeJob?.cancel()
            examNoticeMessage = null
            if (rootComposeView != null && featurePrefs.floatingKeyboardMode && !LuminaCrashGuard.isSafeModeActive(applicationContext)) {
                applyFloatingWindowLayout(true)
            }
        } else {
            manualExamMode = true
            ensureExamTimerStarted()
            if (panelMode == KeyboardPanelMode.AI ||
                panelMode == KeyboardPanelMode.TRANSLATE ||
                panelMode == KeyboardPanelMode.OCR_CAMERA ||
                panelMode == KeyboardPanelMode.CLIPBOARD ||
                panelMode == KeyboardPanelMode.QUICK_SHORTCUTS
            ) {
                panelMode = KeyboardPanelMode.NONE
                activeInputTarget = ActiveInputTarget.HOST_APP
            }
            clearFreshClipboardBar(persistConsumed = false)
            if (featurePrefs.examBlockVoiceEnabled) {
                voiceController.stopListening()
            }
            if (rootComposeView != null && lastAppliedFloatingLayout == true) {
                applyFloatingWindowLayout(false)
            }
            showExamNotice(ExamSafeGuard.NOTICE_AUTO_ENABLED)
        }
        if (panelMode == KeyboardPanelMode.TEXT_EDIT) {
            refreshTextEditCapabilities()
        }
        refreshSuggestions()
    }

    private fun effectiveFloatingMode(): Boolean =
        featurePrefs.floatingKeyboardMode && !isExamSafeActive() && !LuminaCrashGuard.isSafeModeActive(applicationContext)

    private fun isDeviceUserUnlocked(): Boolean {
        val um = runCatching { getSystemService(UserManager::class.java) }.getOrNull()
        return um?.isUserUnlocked ?: true
    }

    private fun initializeCeProtectedFeaturesIfUnlocked() {
        if (isCeStorageInitialized || !isDeviceUserUnlocked()) return
        isCeStorageInitialized = true
        runCatching { ensureAppCheckConfigured(applicationContext) }
        if (clipboardManager == null) {
            clipboardManager = runCatching { getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }.getOrNull()?.also { cm ->
                runCatching { cm.addPrimaryClipChangedListener(primaryClipChangedListener) }
            }
        }
        runCatching { warmBedPhoto() }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.warmBedPhoto", it)
        }
    }

    override fun onCreate() {
        super.onCreate()
        LuminaCrashGuard.install(applicationContext)
        runCatching { savedStateRegistryController.performRestore(null) }
        moveLifecycleTo(Lifecycle.State.CREATED)

        mirror = LocalKeyboardMirror(applicationContext)
        clipboardConsumeGuard = ClipboardConsumeGuard(applicationContext)
        runCatching { mirror.registerChangeListener(prefsChangeListener) }
        keyFeedback = KeyFeedback(applicationContext).also { fb ->
            runCatching { fb.start() }.onFailure {
                LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.keyFeedback", it)
            }
        }

        // Auto-detect weak / low-RAM phones on first run (3-tier hardware classifier)
        runCatching {
            val detectedTier = DevicePerformanceInspector.detectHardwareTier(applicationContext)
            mirror.ensureLiteModeAutoDetected(detectedTier == PerformanceTier.LITE)
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.hardwareTier", it)
        }

        voiceController = VoiceInputController(
            context = applicationContext,
            onFinalText = ::handleVoiceFinalText,
            onVoiceCommand = ::handleVoiceCommand
        )
        runCatching { WallpaperBitmapCache.configureMemoryLimit(applicationContext) }
        displayBoundsPx = runCatching { resolveDisplayBoundsPx() }.getOrDefault(1080 to 2200)
        // Load core visual & typing settings immediately; hydrate heavy secondary stores asynchronously to keep cold-start snappy
        val coreStores = setOf(KeyboardStore.SETTINGS, KeyboardStore.FEATURES, KeyboardStore.LOOKS)
        runCatching {
            readStores(coreStores).forEach { it() }
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.reloadCoreConfig", it)
        }
        imeScope.launch {
            runCatching {
                val secondaryApply = withContext(Dispatchers.IO) {
                    readStores(KeyboardStore.entries.toSet() - coreStores)
                }
                secondaryApply.forEach { it() }
            }.onFailure {
                LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.reloadSecondaryConfig", it)
            }
            withContext(Dispatchers.IO) {
                runCatching { OfflineLexiconStore.ensureLoaded(applicationContext) }
                runCatching { com.example.engine.ExpressionAssetStore.ensureLoaded(applicationContext) }
                runCatching { spatialModel.loadOffsets(mirror.loadSpatialOffsets()) }
                runCatching { com.example.data.DictionaryPackManager.refreshInstalledAndLoad(applicationContext) }
            }
        }

        if (isDeviceUserUnlocked()) {
            initializeCeProtectedFeaturesIfUnlocked()
        } else {
            // Direct Boot (lock screen PIN before first unlock): defer CE storage until ACTION_USER_UNLOCKED
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (Intent.ACTION_USER_UNLOCKED == intent?.action) {
                        initializeCeProtectedFeaturesIfUnlocked()
                        runCatching { unregisterReceiver(this) }
                        userUnlockedReceiver = null
                    }
                }
            }
            userUnlockedReceiver = receiver
            runCatching {
                val filter = IntentFilter(Intent.ACTION_USER_UNLOCKED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    registerReceiver(receiver, filter)
                }
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest {
        val density = resources.displayMetrics.density
        val minSize = Size((64 * density).roundToInt(), (32 * density).roundToInt())
        val maxSize = Size((280 * density).roundToInt(), (40 * density).roundToInt())
        val isDarkSurface = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val titleColor = if (isDarkSurface) 0xFFE6E1E5.toInt() else 0xFF1C1B1F.toInt()
        val subtitleColor = if (isDarkSurface) 0xFFCAC4D0.toInt() else 0xFF49454F.toInt()
        val v1Style = Bundle().apply {
            putInt("androidx.autofill.inline.ui.v1:title_style:text_color", titleColor)
            putFloat("androidx.autofill.inline.ui.v1:title_style:text_size", 13f)
            putInt("androidx.autofill.inline.ui.v1:subtitle_style:text_color", subtitleColor)
            putFloat("androidx.autofill.inline.ui.v1:subtitle_style:text_size", 11f)
            putBoolean("androidx.autofill.inline.ui.v1:single_icon_chip_style", true)
        }
        val styleBundle = Bundle().apply {
            putStringArrayList(
                "androidx.autofill.inline.ui.version:key",
                arrayListOf("androidx.autofill.inline.ui.version:v1")
            )
            putBundle("androidx.autofill.inline.ui.version:v1", v1Style)
        }
        val spec = InlinePresentationSpec.Builder(minSize, maxSize)
            .setStyle(styleBundle)
            .build()
        return InlineSuggestionsRequest.Builder(listOf(spec))
            .setMaxSuggestionCount(InlineSuggestionsRequest.SUGGESTION_COUNT_UNLIMITED)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onInlineSuggestionsResponse(response: InlineSuggestionsResponse): Boolean {
        val requestGen = ++inlineSuggestionGeneration
        val suggestions = response.inlineSuggestions.take(4)
        if (suggestions.isEmpty()) {
            inlineSuggestionViews = emptyList()
            return false
        }
        val density = resources.displayMetrics.density
        val targetSize = Size((200 * density).roundToInt(), (38 * density).roundToInt())
        val collected = mutableListOf<View>()
        suggestions.forEach { item ->
            runCatching {
                item.inflate(this, targetSize, mainExecutor) { contentView ->
                    if (contentView != null &&
                        ImeWindowGuards.shouldApplyInlineAutofill(requestGen, inlineSuggestionGeneration)
                    ) {
                        collected.add(contentView)
                        inlineSuggestionViews = collected.toList()
                    }
                }
            }
        }
        return true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        floatingWindowRect = AndroidRect()
        displayBoundsPx = resolveDisplayBoundsPx()
        lastWindowWidthPx = displayBoundsPx.first.toFloat()
        lastWindowHeightPx = displayBoundsPx.second.toFloat()
        safeBottomInsetDp = runCatching { computeSafeBottomInsetDp(0) }.getOrDefault(safeBottomInsetDp)
        safeTopInsetDp = runCatching { computeSafeTopInsetDp(0) }.getOrDefault(safeTopInsetDp)
        updatePhysicalKeyboard(newConfig)
        if (!isInputViewShown || !isImeWindowVisible) {
            // Collapse any lingering floating layout so screen rotation & fullscreen video are never obstructed
            applyFloatingWindowLayout(floating = false, forceCollapse = true)
        } else {
            applyFloatingWindowLayout(effectiveFloatingMode())
        }
    }

    private fun updatePhysicalKeyboard(config: Configuration) {
        isPhysicalKeyboardAttached = config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        if (!isPhysicalKeyboardAttached) showKeysWithPhysical = false
    }

    override fun onWindowShown() {
        super.onWindowShown()
        isImeWindowVisible = true
        moveLifecycleTo(Lifecycle.State.RESUMED)
        initializeCeProtectedFeaturesIfUnlocked()
        runCatching {
            displayBoundsPx = resolveDisplayBoundsPx()
            lastWindowWidthPx = displayBoundsPx.first.toFloat()
            lastWindowHeightPx = displayBoundsPx.second.toFloat()
            updatePhysicalKeyboard(resources.configuration)
            val floatingNow = effectiveFloatingMode()
            applyFloatingWindowLayout(floatingNow)
            if (floatingNow && !isDraggingFloating) {
                liftFloatingYIfNearBottom(forceOpenGap = false)
            }
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.onWindowShown", it)
        }
        syncScreenshotsObserver(active = true)
        // Auto-start voice typing immediately when returning from translucent VoicePermissionActivity
        if (com.example.voice.VoicePermissionActivity.consumePendingVoiceAutoStart() &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            voiceController.startListening(
                languageMode = LanguageMode.fromRaw(settings.languageMode),
                localeTagOverride = activeLanguage.voiceLocale
            )
        }
        // Auto-open inline Camera OCR immediately after returning from translucent VoicePermissionActivity
        if (com.example.voice.VoicePermissionActivity.consumePendingCameraAutoOpen() &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            panelMode != KeyboardPanelMode.OCR_CAMERA
        ) {
            handleSelectPanel(KeyboardPanelMode.OCR_CAMERA)
        }
        // Android 10-15 clipboard focus gate retry off critical frame-1 render path
        clipboardRetryJob?.cancel()
        clipboardRetryJob = imeScope.launch {
            runCatching { syncSystemClipboardIfAllowed() }
            delay(180L)
            if (isImeWindowVisible) {
                runCatching { syncSystemClipboardIfAllowed() }
            }
        }
        // Deferred single-flight O(1) recent screenshot check so frame-1 never janks
        scanRecentScreenshotsIfEnabled(force = false)
    }

    override fun onWindowHidden() {
        isImeWindowVisible = false
        isNearBottomDock = false
        syncScreenshotsObserver(active = false)
        clipboardRetryJob?.cancel()
        screenshotScanJob?.cancel()
        clearFreshClipboardBar(persistConsumed = true)
        flushPendingLearningToDisk()
        speculativeDecodeCache.invalidate()
        editorShadow.wipeSensitive()
        if (spatialModel.isDirty && !isPrivacyActive()) {
            val offsetsSnapshot = spatialModel.exportOffsets()
            spatialModel.markSaved()
            imeScope.launch(historyDispatcher + NonCancellable) {
                runCatching { mirror.saveSpatialOffsets(offsetsSnapshot) }
            }
        }
        consumedHardwareKeys.clear()
        bounceFilter.reset()
        swipeDeleteAnchorPos = -1
        swipeDeletePreviewActive = false
        floatingWindowRect = AndroidRect()
        isDraggingFloating = false
        floatingPreDragYFraction = null
        isNearBottomDock = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { rootComposeView?.systemGestureExclusionRects = emptyList() }
            runCatching { window?.window?.decorView?.systemGestureExclusionRects = emptyList() }
        }
        // Only collapse SoftInputWindow layout when it was actually in MATCH_PARENT floating mode;
        // mutating layout when docked causes Android/OEM IME open-then-close glitches on fast focus return!
        if (lastAppliedFloatingLayout == true) {
            applyFloatingWindowLayout(floating = false, forceCollapse = true)
        }
        touchResetEpoch++
        moveLifecycleTo(Lifecycle.State.CREATED)
        super.onWindowHidden()
    }

    private fun isEffectiveIncognito(): Boolean = settings.incognitoMode || isAutoIncognito

    private fun isPrivacyActive(): Boolean = isSensitiveField || isEffectiveIncognito()

    private fun appendLocalTail(text: String) {
        if (text.isEmpty()) return
        val next = localTypedTail + text
        localTypedTail = if (next.length > 64) next.takeLast(64) else next
    }

    private fun replaceLocalTail(prevWord: String, newWord: String) {
        val base = if (prevWord.isNotEmpty() && localTypedTail.endsWith(prevWord)) {
            localTypedTail.dropLast(prevWord.length)
        } else {
            localTypedTail
        }
        val next = base + newWord
        localTypedTail = if (next.length > 64) next.takeLast(64) else next
    }

    private fun seedShadowFromEditorInfo(info: EditorInfo?) {
        val selStart = info?.initialSelStart ?: -1
        val selEnd = info?.initialSelEnd ?: -1
        val sensitive = detectSensitiveInput(info)
        if (sensitive) {
            editorShadow.wipeSensitive()
            editorShadow.startAt(selStart, selEnd)
            localTypedTail = ""
            return
        }
        val initialBefore = if (info != null) {
            runCatching { EditorInfoCompat.getInitialTextBeforeCursor(info, 128, 0) }.getOrNull()
        } else {
            null
        }
        editorShadow.seedFromInitialText(initialBefore, selStart, selEnd)
        localTypedTail = editorShadow.peekBeforeCursor(64).orEmpty()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        ipcActor.advanceEpoch()
        speculativeDecodeCache.invalidate()
        seedShadowFromEditorInfo(attribute)
        // Gõ bằng bàn phím rời thì khung phím không mở, nên phải nhận diện ô nhập ngay ở đây.
        if (!restarting) {
            resetAllComposingStates()
            consumedHardwareKeys.clear()
            lastAutoCorrectionPair = null
            lastCommittedWordForBigram = ""
            editorTailTrusted = false
            isSensitiveField = detectSensitiveInput(attribute)
            editorQuirks = InputConnectionQuirks.analyze(attribute)
            isAutoIncognito = editorQuirks.isPrivateIncognitoFlag && featurePrefs.autoIncognitoPrivateBrowser
            fieldType = detectFieldType(attribute)
        }
    }

    override fun onFinishInput() {
        resetAllComposingStates()
        suggestionRefreshJob?.cancel()
        suggestionComputeJob?.cancel()
        recomposeRecoveryJob?.cancel()
        if (voiceController.state.value !is VoiceInputState.Idle) {
            runCatching { voiceController.stopListening() }
        }
        ipcActor.advanceEpoch()
        speculativeDecodeCache.invalidate()
        flushPendingLearningToDisk()
        editorShadow.wipeSensitive()
        trackedConnection = null
        consumedHardwareKeys.clear()
        bounceFilter.reset()
        localTypedTail = ""
        editorTailTrusted = false
        touchResetEpoch++
        super.onFinishInput()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK &&
            ImeWindowGuards.shouldConsumeBackKey(isInputViewShown, isImeWindowVisible, panelMode)
        ) {
            commitComposingRaw()
            translateJob?.cancel()
            if (panelMode == KeyboardPanelMode.EMOJI && activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
                emojiSearchBuffer = InternalBufferEditor.clear()
                activeInputTarget = ActiveInputTarget.HOST_APP
                touchResetEpoch++
                return true
            }
            aiJob?.cancel()
            smartReplyJob?.cancel()
            clipboardEditItemId = null
            clipboardEditBuffer = InternalBufferEditor.clear()
            emojiSearchBuffer = InternalBufferEditor.clear()
            panelMode = KeyboardPanelMode.NONE
            activeInputTarget = ActiveInputTarget.HOST_APP
            manualSelectMode = false
            isSelectionActive = hasEditorSelection
            touchResetEpoch++
            return true
        }
        if (event != null && handleHardwareKey(keyCode, event)) {
            consumedHardwareKeys.add(keyCode)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean =
        consumedHardwareKeys.remove(keyCode) || super.onKeyUp(keyCode, event)

    /** Đang gõ vào ô của chính bàn phím (Dịch, yêu cầu viết, tìm biểu cảm, sửa bảng nhớ), không phải ô của ứng dụng. */
    private fun isTypingInOwnField(): Boolean =
        panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR ||
            (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) ||
            activeInputTarget == ActiveInputTarget.EMOJI_SEARCH ||
            activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR

    /** Telex/VNI cho bàn phím rời, đi chung đường với chạm. Tổ hợp Ctrl, Alt, Meta trả nguyên cho ứng dụng. */
    private fun handleHardwareKey(keyCode: Int, event: KeyEvent): Boolean {
        if (event.device?.isVirtual != false || KeyEvent.isModifierKey(keyCode)) return false
        return routeHardwareKey(keyCode, event)
    }

    internal fun routeHardwareKey(keyCode: Int, event: KeyEvent): Boolean {
        val command = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed
        if (!command && event.repeatCount == 0 && !bounceFilter.accept(keyCode, event.eventTime)) return true
        val unicode = event.unicodeChar.coerceAtLeast(0)
        val isBackspace = keyCode == KeyEvent.KEYCODE_DEL
        val ownField = isTypingInOwnField()
        if (ownField && !command && (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            handleEnter()
            return true
        }
        if (!ownField) {
            // Bảng khác đang che phím: gõ chữ là đóng bảng rồi gõ luôn.
            if (panelMode != KeyboardPanelMode.NONE && fieldType != KeyboardFieldType.NUMBER_PHONE &&
                !command && unicode > 0 && unicode.toChar().isLetter()
            ) {
                panelMode = KeyboardPanelMode.NONE
                activeInputTarget = ActiveInputTarget.HOST_APP
            }
            if (currentInputConnection == null || editorQuirks.isTypeNullRawKeyMode) return false
            if (isSensitiveField || fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) return false
            if (activeLanguage != KeyboardLanguage.VI) return false
        }
        val route = TypingAssists.routeHardware(
            unicodeChar = unicode,
            isBackspace = isBackspace,
            command = command,
            composing = ownField || composingWord.isNotEmpty() || (isBackspace && lastAutoCorrectionPair != null),
            vni = InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.VNI
        )
        when (route) {
            HardwareKey.LETTER -> handleCharKey(unicode.toChar(), keepCase = true)
            HardwareKey.SYMBOL -> handlePunctuation(unicode.toChar().toString())
            HardwareKey.SPACE -> handleSpace()
            HardwareKey.BACKSPACE -> handleBackspace()
            HardwareKey.PASS -> {
                commitComposingRaw()
                lastAutoCorrectionPair = null
                return false
            }
        }
        return true
    }

    private fun resolveDisplayBoundsPx(): Pair<Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.currentWindowMetrics.bounds
            if (b.width() > 0 && b.height() > 0) {
                return b.width() to b.height()
            }
        }
        if (wm != null) {
            val metrics = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            runCatching { wm.defaultDisplay?.getRealMetrics(metrics) }
            if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
                return metrics.widthPixels to metrics.heightPixels
            }
        }
        val dm = resources.displayMetrics
        return dm.widthPixels.coerceAtLeast(360) to dm.heightPixels.coerceAtLeast(640)
    }

    private fun currentFloatingHeightPx(): Float {
        val measured = floatingWindowRect.height()
        if (measured > 160) return measured.toFloat()
        return FloatingKeyboardGeometry.estimateHeightPx(
            density = resources.displayMetrics.density,
            showNumberRow = settings.showNumberRow,
            heightScale = floatingHeightScale
        )
    }

    private fun isFloatingWindowExpanded(): Boolean =
        lastAppliedFloatingLayout == true &&
            rootComposeView?.layoutParams?.height == ViewGroup.LayoutParams.MATCH_PARENT

    private fun resolveFloatingViewportHeightPx(measuredHeightPx: Float? = null): Float {
        val dispH = resolveDisplayBoundsPx().second.toFloat()
        val candidateH = measuredHeightPx ?: window?.window?.decorView?.height?.toFloat()
        return FloatingKeyboardGeometry.resolveViewportHeightPx(
            displayHeightPx = dispH,
            measuredHeightPx = candidateH,
            isWindowExpandedToMatchParent = isFloatingWindowExpanded()
        )
    }

    private fun liftFloatingYIfNearBottom(forceOpenGap: Boolean) {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val (dispW, dispH) = resolveDisplayBoundsPx()
        displayBoundsPx = dispW to dispH
        val maxH = resolveFloatingViewportHeightPx()
        val kbH = currentFloatingHeightPx()
        val safeBottomPx = safeBottomInsetDp.value * density
        val safeTopPx = safeTopInsetDp.value * density
        if (!FloatingKeyboardGeometry.hasVerticalRoomToLift(
                windowHeightPx = maxH,
                keyboardHeightPx = kbH,
                safeBottomInsetPx = safeBottomPx,
                safeTopInsetPx = safeTopPx,
                density = density
            )
        ) {
            return
        }
        if (forceOpenGap || FloatingKeyboardGeometry.isNearBottomDock(
                yFraction = floatingYFraction,
                windowHeightPx = maxH,
                keyboardHeightPx = kbH,
                safeBottomInsetPx = safeBottomPx,
                density = density,
                safeTopInsetPx = safeTopPx
            )
        ) {
            floatingYFraction = FloatingKeyboardGeometry.ensureOpenClearanceFraction(
                currentYFraction = floatingYFraction,
                windowHeightPx = maxH,
                keyboardHeightPx = kbH,
                safeBottomInsetPx = safeBottomPx,
                density = density,
                safeTopInsetPx = safeTopPx,
                rescueTopStuck = forceOpenGap
            )
        }
    }

    private fun applyFloatingWindowLayout(floating: Boolean, forceCollapse: Boolean = false) {
        runCatching {
            val effectiveFloating = !forceCollapse &&
                isImeWindowVisible &&
                floating &&
                !LuminaCrashGuard.isSafeModeActive(applicationContext)
            val heightMode = if (effectiveFloating) {
                ViewGroup.LayoutParams.MATCH_PARENT
            } else {
                ViewGroup.LayoutParams.WRAP_CONTENT
            }
            val (dispW, dispH) = resolveDisplayBoundsPx()
            displayBoundsPx = dispW to dispH
            lastWindowWidthPx = dispW.toFloat()
            lastWindowHeightPx = dispH.toFloat()

            val imeWindow = window?.window
            val decor = imeWindow?.decorView
            val modeChanged = lastAppliedFloatingLayout != effectiveFloating
            if (!forceCollapse && !modeChanged && !effectiveFloating && rootComposeView?.layoutParams?.height == heightMode) {
                return
            }
            lastAppliedFloatingLayout = effectiveFloating

            imeWindow?.let { win ->
                win.attributes = win.attributes?.apply {
                    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        fitInsetsTypes = 0
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, heightMode)
                win.setGravity(if (effectiveFloating) Gravity.FILL else Gravity.BOTTOM)
            }

            var needsRelayout = modeChanged || forceCollapse
            var current: View? = rootComposeView
            while (current != null && current !== decor) {
                val lp = current.layoutParams
                if (lp == null) {
                    current.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightMode)
                    needsRelayout = true
                } else if (lp.height != heightMode || lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                    lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                    lp.height = heightMode
                    current.layoutParams = lp
                    needsRelayout = true
                }
                current = current.parent as? View
            }
            if (needsRelayout) decor?.requestLayout()
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.applyFloatingLayout", it)
        }
    }

    override fun onComputeInsets(outInsets: Insets) {
        if (!isInputViewShown || !isImeWindowVisible) {
            if (effectiveFloatingMode()) {
                val decorH = (window?.window?.decorView?.height ?: lastWindowHeightPx.roundToInt()).coerceAtLeast(640)
                outInsets.contentTopInsets = decorH
                outInsets.visibleTopInsets = decorH
                outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
                outInsets.touchableRegion.setEmpty()
            } else {
                super.onComputeInsets(outInsets)
            }
            return
        }
        if (effectiveFloatingMode()) {
            val handled = runCatching {
                val decor = window?.window?.decorView
                val decorW = (decor?.width ?: lastWindowWidthPx.roundToInt()).coerceAtLeast(360)
                val decorH = (decor?.height ?: lastWindowHeightPx.roundToInt()).coerceAtLeast(640)
                // Underlying app keeps full screen height and receives all touches outside floatingWindowRect!
                outInsets.contentTopInsets = decorH
                outInsets.visibleTopInsets = decorH
                outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
                if (!floatingWindowRect.isEmpty) {
                    outInsets.touchableRegion.set(floatingWindowRect)
                } else {
                    // Frame-1 fallback rect so the floating keyboard is immediately touchable before first layout pass
                    val density = resources.displayMetrics.density.coerceAtLeast(1f)
                    val minWidthPx = (248f * density).coerceAtMost(decorW * 0.92f)
                    val wPx = (decorW * floatingWidthFraction.coerceIn(0.52f, 0.96f)).coerceAtLeast(minWidthPx).roundToInt()
                    val left = (floatingXFraction * decorW).roundToInt().coerceIn(0, (decorW - wPx).coerceAtLeast(0))
                    val estH = FloatingKeyboardGeometry.estimateHeightPx(
                        density = density,
                        showNumberRow = settings.showNumberRow,
                        heightScale = floatingHeightScale
                    ).roundToInt().coerceIn(280, decorH)
                    val viewportH = resolveFloatingViewportHeightPx()
                    val top = FloatingKeyboardGeometry.resolveOffsetYPx(
                        yFraction = floatingYFraction,
                        windowHeightPx = viewportH,
                        keyboardHeightPx = estH.toFloat(),
                        safeBottomInsetPx = safeBottomInsetDp.value * density,
                        density = density,
                        isDragging = isDraggingFloating,
                        safeTopInsetPx = safeTopInsetDp.value * density
                    ).roundToInt()
                    outInsets.touchableRegion.set(AndroidRect(left, top, left + wPx, top + estH))
                }
                true
            }.onFailure {
                LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.onComputeInsets", it)
            }.getOrDefault(false)
            if (!handled) super.onComputeInsets(outInsets)
        } else {
            super.onComputeInsets(outInsets)
        }
    }

    /** Chỗ cửa sổ bàn phím thật sự có, không bao giờ đọc nhầm chiều cao WRAP_CONTENT của chính bàn phím. */
    private fun measuredSpace(maxWidth: Dp): DpSize =
        KeyboardGesturesAndShield.resolveImeViewportSpace(
            maxWidthDp = maxWidth,
            displayHeightPx = displayBoundsPx.second,
            density = resources.displayMetrics.density
        )

    private fun computeSafeBottomInsetDp(reportedInsetPx: Int): Dp {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (reportedInsetPx > 0) {
            val dpVal = reportedInsetPx / density
            // Ensure minimum visual breathing room even on ultra-thin gesture pill bars
            return if (isLandscape) dpVal.coerceAtLeast(4f).dp else dpVal.coerceAtLeast(10f).dp
        }
        // Layer 3 OEM fallback (ColorOS/Realme, MIUI/HyperOS, OneUI, Vivo) when IME WindowInsets reports 0px
        val navHeightId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        val navHeightPx = if (navHeightId > 0) runCatching { resources.getDimensionPixelSize(navHeightId) }.getOrDefault(0) else 0
        val navHeightDp = navHeightPx / density
        val navModeId = resources.getIdentifier("config_navBarInteractionMode", "integer", "android")
        val navMode = if (navModeId > 0) runCatching { resources.getInteger(navModeId) }.getOrDefault(-1) else -1
        val showNavId = resources.getIdentifier("config_showNavigationBar", "bool", "android")
        val showNav = if (showNavId > 0) runCatching { resources.getBoolean(showNavId) }.getOrDefault(true) else true

        return when {
            isLandscape -> 6.dp
            navMode == 2 -> navHeightDp.coerceIn(16f, 28f).dp // Fullscreen gesture pill
            navMode == 0 || navMode == 1 -> if (showNav) navHeightDp.coerceIn(36f, 52f).dp else 14.dp
            showNav && navHeightDp > 0f -> navHeightDp.coerceIn(16f, 48f).dp
            else -> 16.dp
        }
    }

    private fun computeSafeTopInsetDp(reportedInsetPx: Int): Dp {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (reportedInsetPx > 0) {
            return (reportedInsetPx / density).coerceIn(0f, 72f).dp
        }
        if (isLandscape) return 0.dp
        val statusId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusPx = if (statusId > 0) runCatching { resources.getDimensionPixelSize(statusId) }.getOrDefault(0) else 0
        return if (statusPx > 0) (statusPx / density).coerceIn(20f, 64f).dp else 28.dp
    }

    private fun attachViewTreeOwners(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
    }

    override fun onCreateInputView(): View {
        LuminaCrashGuard.install(applicationContext)
        return runCatching {
            createPrimaryInputView()
        }.onFailure { err ->
            LuminaCrashGuard.recordHandled(
                context = applicationContext,
                source = "LuminaInputMethodService.onCreateInputView",
                throwable = err,
                autoEnableSafeMode = true
            )
        }.getOrElse {
            createSafeFallbackInputView()
        }
    }

    private fun createPrimaryInputView(): View {
        // Detach stale listener & reset floating cache when Android recreates the input view (density/theme/fold change)
        runCatching { rootComposeView?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) } }
        lastAppliedFloatingLayout = null
        floatingWindowRect = AndroidRect()

        runCatching {
            window?.window?.let { imeWindow ->
                imeWindow.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
                WindowCompat.setDecorFitsSystemWindows(imeWindow, false)
                imeWindow.makeNavigationBarTransparent()
                imeWindow.attributes = imeWindow.attributes.apply {
                    screenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                        fitInsetsTypes = 0
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }
        }.onFailure {
            LuminaCrashGuard.recordHandled(applicationContext, "LuminaInputMethodService.windowSetup", it)
        }
        safeBottomInsetDp = runCatching { computeSafeBottomInsetDp(0) }.getOrDefault(16.dp)
        safeTopInsetDp = runCatching { computeSafeTopInsetDp(0) }.getOrDefault(28.dp)

        // Attach ViewTree owners to decorView BEFORE ComposeView.setContent so composition never misses Lifecycle/SavedState owners.
        window?.window?.decorView?.let { decorView ->
            attachViewTreeOwners(decorView)
            ViewCompat.setOnApplyWindowInsetsListener(decorView) { v, insets ->
                val bottomPx = insets.getInsets(
                    WindowInsetsCompat.Type.navigationBars() or
                        WindowInsetsCompat.Type.mandatorySystemGestures() or
                        WindowInsetsCompat.Type.tappableElement()
                ).bottom
                val topPx = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars() or
                        WindowInsetsCompat.Type.displayCutout()
                ).top
                val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                if (bottomPx > 0 || isLandscape) {
                    safeBottomInsetDp = computeSafeBottomInsetDp(bottomPx)
                }
                if (topPx > 0 || isLandscape) {
                    safeTopInsetDp = computeSafeTopInsetDp(topPx)
                }
                ViewCompat.onApplyWindowInsets(v, insets)
            }
        }

        val initialFloating = effectiveFloatingMode()
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            attachViewTreeOwners(this)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                if (initialFloating) {
                    ViewGroup.LayoutParams.MATCH_PARENT
                } else {
                    ViewGroup.LayoutParams.WRAP_CONTENT
                }
            )
            setContent {
                val crashState by LuminaCrashGuard.state.collectAsStateWithLifecycle()
                val examSafeNow = isExamSafeActive()
                val floatingActive = featurePrefs.floatingKeyboardMode && !examSafeNow && !crashState.safeModeEnabled
                val voiceState by voiceController.state.collectAsStateWithLifecycle()
                val showAi = featurePrefs.writingAssistEnabled && !isPrivacyActive() && !settings.offlinePrivacyMode && !examSafeNow

                val shown = rememberShownLook(settings, featurePrefs, savedLooks)
                LuminaKeyTheme(settings = shown.settings, featurePrefs = shown.prefs) {
                    if (floatingActive) {
                        // True full-screen transparent overlay for floating keyboard
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val (fallbackW, fallbackH) = resolveDisplayBoundsPx()
                            val measuredW = with(density) { maxWidth.toPx() }
                            val measuredH = with(density) { maxHeight.toPx() }
                            val maxWpx = (if (measuredW > 200f) measuredW else fallbackW.toFloat()).coerceAtLeast(360f)
                            val maxHpx = FloatingKeyboardGeometry.resolveViewportHeightPx(
                                displayHeightPx = fallbackH.toFloat(),
                                measuredHeightPx = measuredH,
                                isWindowExpandedToMatchParent = isFloatingWindowExpanded()
                            )
                            lastWindowWidthPx = maxWpx
                            lastWindowHeightPx = maxHpx

                            val minWidthPx = with(density) { 248.dp.toPx() }.coerceAtMost(maxWpx * 0.92f)
                            val widthFrac = floatingWidthFraction.coerceIn(0.52f, 0.96f)
                            val floatWidthPx = (maxWpx * widthFrac).coerceAtLeast(minWidthPx)
                            val floatWidthDp = with(density) { floatWidthPx.toDp() }
                            val offsetX = (floatingXFraction * maxWpx)
                                .coerceIn(0f, (maxWpx - floatWidthPx).coerceAtLeast(0f))
                            val knownH = floatingWindowRect.height().takeIf { it > 160 }?.toFloat()
                                ?: FloatingKeyboardGeometry.estimateHeightPx(
                                    density = density.density,
                                    showNumberRow = settings.showNumberRow,
                                    heightScale = floatingHeightScale
                                )
                            val offsetY = FloatingKeyboardGeometry.resolveOffsetYPx(
                                yFraction = floatingYFraction,
                                windowHeightPx = maxHpx,
                                keyboardHeightPx = knownH,
                                safeBottomInsetPx = with(density) { safeBottomInsetDp.toPx() },
                                density = density.density,
                                isDragging = isDraggingFloating,
                                safeTopInsetPx = with(density) { safeTopInsetDp.toPx() }
                            )

                            // Sleek solid accent magnetic dock bar when dragging near bottom edge
                            if (isNearBottomDock) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = 14.dp)
                                        .width(168.dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                                    .width(floatWidthDp)
                                    .onGloballyPositioned { coords ->
                                        val b = coords.boundsInWindow()
                                        val nextRect = AndroidRect(
                                            b.left.roundToInt(),
                                            b.top.roundToInt(),
                                            b.right.roundToInt(),
                                            b.bottom.roundToInt()
                                        )
                                        if (nextRect != floatingWindowRect && !nextRect.isEmpty) {
                                            val prevRect = floatingWindowRect
                                            val wasEmpty = prevRect.isEmpty
                                            val jumped = kotlin.math.abs(nextRect.top - prevRect.top) > 16 ||
                                                kotlin.math.abs(nextRect.bottom - prevRect.bottom) > 16
                                            floatingWindowRect = nextRect
                                            val nowMs = SystemClock.uptimeMillis()
                                            if (wasEmpty || !isDraggingFloating || jumped || (nowMs - lastFloatingLayoutRequestMs) >= 120L) {
                                                lastFloatingLayoutRequestMs = nowMs
                                                window?.window?.decorView?.requestLayout()
                                            }
                                        }
                                    }
                            ) {
                                KeyboardContent(shown, voiceState = voiceState, showAi = showAi)
                            }
                        }
                    } else {
                        // Layer 2: Paint Liquid Glass edge-to-edge; apply safeBottomInsetDp inside LuminaKeyboard
                        NavigationBarIcons(window?.window)
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val space = measuredSpace(maxWidth)
                            keyboardSpace = space
                            KeyboardContent(shown, voiceState = voiceState, showAi = showAi, space = space)
                        }
                    }
                }
            }
        }
        rootComposeView = composeView
        applyFloatingWindowLayout(initialFloating)
        window?.window?.decorView?.let { runCatching { ViewCompat.requestApplyInsets(it) } }
        return composeView
    }

    private fun createSafeFallbackInputView(): View {
        window?.window?.decorView?.let { attachViewTreeOwners(it) }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            attachViewTreeOwners(this)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setContent {
                val safePrefs = featurePrefs.copy(floatingKeyboardMode = false, litePerformanceMode = true)
                val safeShown = ShownLook(settings, safePrefs)
                LuminaKeyTheme(settings = settings, featurePrefs = safePrefs) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val space = measuredSpace(maxWidth)
                        keyboardSpace = space
                        KeyboardContent(safeShown, voiceState = VoiceInputState.Idle, showAi = false, space = space)
                    }
                }
            }
        }.also { rootComposeView = it }
    }

    @androidx.compose.runtime.Composable
    private fun KeyboardContent(
        shown: ShownLook,
        voiceState: VoiceInputState,
        showAi: Boolean,
        space: DpSize? = null
    ) {
        val effectiveSettings = if (isEffectiveIncognito() && !shown.settings.incognitoMode) {
            shown.settings.copy(incognitoMode = true)
        } else {
            shown.settings
        }
        val uiState = KeyboardUiState(
            core = KeyboardCoreState(
                settings = effectiveSettings,
                featurePrefs = if (shown.prefs.floatingHeightScale == floatingHeightScale) {
                    shown.prefs
                } else {
                    shown.prefs.copy(floatingHeightScale = floatingHeightScale)
                },
                activeLanguage = activeLanguage,
                fieldType = fieldType,
                imeAction = if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) KeyboardImeAction.SEARCH else imeAction,
                isShifted = isShifted,
                isCapsLock = isCapsLock,
                isSymbolsLayer = isSymbolsLayer,
                panelMode = panelMode,
                isToolbarPinned = isToolbarPinned,
                isSensitiveField = isSensitiveField,
                isSelectionActive = isSelectionActive,
                textEditCapabilities = textEditCapabilities,
                canUndo = canUndoState,
                canRedo = canRedoState,
                showQuickUndoRedo = showQuickUndoRedoState,
                quickUndoBanner = quickUndoBannerState,
                undoHistoryEntries = undoHistoryEntries,
                showAiControls = showAi,
                isNearBottomDock = isNearBottomDock,
                isPhysicalKeyboardAttached = isPhysicalKeyboardAttached,
                showKeysWithPhysicalKeyboard = showKeysWithPhysical,
                showProgrammerRow = editorQuirks.isTerminalOrIde && featurePrefs.perAppProgrammerRowEnabled,
                safeBottomInsetDp = if (effectiveFloatingMode()) 0.dp else safeBottomInsetDp,
                isAutoIncognito = isAutoIncognito,
                isExamSafeMode = isExamSafeActive(),
                isAutoExamSafeMode = isAutoExamSafeActive(),
                examNoticeMessage = examNoticeMessage,
                examStartedAtMs = examStartedAtMs,
                activeUnicodeStyle = effectiveUnicodeStyle()
            ),
            suggestion = KeyboardSuggestionState(
                composingWord = composingWord,
                suggestions = localSuggestions,
                aiSuggestions = emptyList(),
                spellFix = spellFix,
                matchingShortcutExpansion = matchingShortcut,
                mathResultChip = mathResultChip,
                rawKeysChoice = rawKeysChip,
                emojiPrediction = emojiPrediction,
                smartComposeChip = smartComposeChip,
                inlineSuggestionViews = inlineSuggestionViews,
                freshClipboardChip = freshClipboardChip,
                freshClipboardSmartChips = freshClipboardSmartChips,
                freshClipboardIsImage = freshClipboardItem?.isImage == true,
                lastDeletedWordUndo = lastDeletedWordUndo,
                isFetchingAiSuggestions = false,
                learnedWordsProvider = remember { { learnedWords } },
                personalBigramsProvider = remember { { personalBigrams } },
                lastCommittedWord = lastCommittedWordForBigram
            ),
            panel = KeyboardPanelState(
                aiAssistState = aiAssistState,
                aiPromptText = aiPromptBuffer.fullText,
                isAiPromptActive = activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT,
                smartReplies = smartReplies,
                inlineTranslateState = inlineTranslateState,
                voiceState = voiceState,
                recentEmojis = recentEmojis,
                emojiKitchenFavorites = emojiKitchenFavorites,
                shortcuts = shortcuts,
                clipboardItems = clipboardItems,
                customStickers = customStickers,
                customGifs = customGifs,
                isRecognizingHandwriting = isRecognizingHandwriting,
                handwritingStatus = handwritingStatus,
                isProcessingCamera = isProcessingCamera,
                cameraExtractedBlocks = cameraExtractedBlocks,
                cameraStatusMessage = cameraStatusMessage,
                clipboardEditItemId = clipboardEditItemId,
                clipboardEditText = clipboardEditBuffer.fullText,
                isClipboardEditActive = activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR,
                emojiSearchQuery = emojiSearchBuffer.fullText,
                isEmojiSearchActive = activeInputTarget == ActiveInputTarget.EMOJI_SEARCH,
                activeExpressionTab = activeExpressionTab
            )
        )
        val callbacks = remember {
            KeyboardCallbacks(
            typing = KeyboardTypingCallbacks(
                onCharKey = ::handleCharKey,
                onCharKeyWithOffset = ::handleCharKeyWithOffset,
                onDirectAccent = ::handleDirectAccent,
                onPunctuationKey = ::handlePunctuation,
                onGlideWord = ::handleGlideWord,
                onBackspace = { handleBackspace(isRepeat = false) },
                onBackspaceRepeat = { handleBackspace(isRepeat = true) },
                onSwipeDeletePreview = ::handleSwipeDeletePreview,
                onDeleteWords = ::handleDeleteWords,
                onUndo = ::handleUndo,
                onRedo = ::handleRedo,
                onRestoreUndoEntry = ::handleRestoreHistoryEntry,
                onSpace = ::handleSpace,
                onCursorMove = ::handleCursorMove,
                onCursorMove2D = ::handleCursorMove2D,
                onEnter = ::handleEnter,
                onShift = ::handleShift,
                onCancelShift = ::handleCancelShift,
                onToggleSymbols = {
                    val toNumpad = !isSymbolsLayer && SymbolsStart.fromRaw(featurePrefs.keys.symbolsStart) == SymbolsStart.NUMPAD
                    if (toNumpad) {
                        handleSelectPanel(KeyboardPanelMode.NUMPAD)
                    } else {
                        isSymbolsLayer = !isSymbolsLayer
                        if (panelMode != KeyboardPanelMode.NONE &&
                            panelMode != KeyboardPanelMode.TRANSLATE &&
                            panelMode != KeyboardPanelMode.AI &&
                            panelMode != KeyboardPanelMode.RESIZE
                        ) {
                            panelMode = KeyboardPanelMode.NONE
                            activeInputTarget = ActiveInputTarget.HOST_APP
                        }
                    }
                },
                onExitSymbols = { isSymbolsLayer = false },
                onToggleInputMethod = {
                    val next = if (InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.TELEX) {
                        InputMethodMode.VNI
                    } else {
                        InputMethodMode.TELEX
                    }
                    settings = settings.copy(inputMethod = next.name)
                    mirror.saveSettings(settings)
                },
                onCycleLanguage = ::handleCycleLanguage,
                onSelectLanguage = ::handleSelectLanguage,
                onSwitchInputMethodPicker = {
                    if (isExamSafeActive()) {
                        showExamNotice()
                    } else {
                        runCatching {
                            (getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker()
                        }
                    }
                },
                onToggleKatakana = {
                    featurePrefs = featurePrefs.copy(katakanaMode = !featurePrefs.katakanaMode)
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                },
                onProgrammerKey = ::handleProgrammerKey,
                onPlayKeySound = { keyFeedback.playSound(featurePrefs) },
                onTriggerHaptic = { light, key -> keyFeedback.vibrate(settings.hapticFeedback, featurePrefs, light, key) }
            ),
            panel = KeyboardPanelCallbacks(
                onInvokeTool = ::handleInvokeTool,
                onTogglePinTool = ::handleTogglePinTool,
                onUpdateToolbarLayout = ::handleUpdateToolbarLayout,
                onSelectPanel = ::handleSelectPanel,
                onSetOneHanded = { mode ->
                    settings = settings.copy(oneHandedMode = mode.name)
                    mirror.saveSettings(settings)
                },
                onMergeSplitKeyboard = {
                    val landscapeNow = usesLowLayout(keyboardSpace)
                    featurePrefs = if (landscapeNow) {
                        featurePrefs.copy(
                            splitKeyboardMode = false,
                            landscapeLayout = LandscapeLayoutMode.FULL_WIDTH.name
                        )
                    } else {
                        featurePrefs.copy(splitKeyboardMode = false)
                    }
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                },
                onToggleFloating = ::toggleFloatingMode,
                onFloatingDragDelta = { dx, dy ->
                    val maxW = lastWindowWidthPx.coerceAtLeast(360f)
                    val maxH = resolveFloatingViewportHeightPx(lastWindowHeightPx)
                    val density = resources.displayMetrics.density.coerceAtLeast(1f)
                    val kbH = currentFloatingHeightPx()
                    val safeBottomPx = safeBottomInsetDp.value * density
                    val safeTopPx = safeTopInsetDp.value * density
                    if (!isDraggingFloating) {
                        val syncedY = FloatingKeyboardGeometry.resolveOffsetYPx(
                            yFraction = floatingYFraction,
                            windowHeightPx = maxH,
                            keyboardHeightPx = kbH,
                            safeBottomInsetPx = safeBottomPx,
                            density = density,
                            isDragging = false,
                            safeTopInsetPx = safeTopPx
                        ) / maxH
                        floatingYFraction = syncedY
                        floatingPreDragYFraction = syncedY
                        isDraggingFloating = true
                    }
                    floatingXFraction = (floatingXFraction + dx / maxW)
                        .coerceIn(0f, (1f - floatingWidthFraction).coerceAtLeast(0f))
                    floatingYFraction = FloatingKeyboardGeometry.clampDragYFraction(
                        candidateYFraction = floatingYFraction + dy / maxH,
                        windowHeightPx = maxH,
                        keyboardHeightPx = kbH,
                        safeBottomInsetPx = safeBottomPx,
                        density = density,
                        safeTopInsetPx = safeTopPx
                    )
                    isNearBottomDock = FloatingKeyboardGeometry.isNearBottomDock(
                        yFraction = floatingYFraction,
                        windowHeightPx = maxH,
                        keyboardHeightPx = kbH,
                        safeBottomInsetPx = safeBottomPx,
                        density = density,
                        safeTopInsetPx = safeTopPx
                    )
                },
                onFloatingWidthDelta = { dx ->
                    val maxW = lastWindowWidthPx.coerceAtLeast(360f)
                    val minFrac = (248f * resources.displayMetrics.density / maxW).coerceIn(0.52f, 0.84f)
                    floatingWidthFraction = (floatingWidthFraction + dx / maxW).coerceIn(minFrac, 0.96f)
                    floatingXFraction = floatingXFraction.coerceIn(0f, (1f - floatingWidthFraction).coerceAtLeast(0f))
                },
                onFloatingCornerResize = { dx, dy, anchorRight, anchorBottom ->
                    val maxW = lastWindowWidthPx.coerceAtLeast(360f)
                    val maxH = resolveFloatingViewportHeightPx(lastWindowHeightPx)
                    val density = resources.displayMetrics.density.coerceAtLeast(1f)
                    val safeBottomPx = safeBottomInsetDp.value * density
                    val safeTopPx = safeTopInsetDp.value * density
                    val minFrac = (248f * density / maxW).coerceIn(0.52f, 0.84f)
                    val oldWidth = floatingWidthFraction.coerceIn(minFrac, 0.96f)
                    val signedDx = if (anchorRight) -dx else dx
                    val nextWidth = (oldWidth + signedDx / maxW).coerceIn(minFrac, 0.96f)
                    val appliedWidthDelta = nextWidth - oldWidth
                    floatingWidthFraction = nextWidth
                    if (anchorRight) {
                        val rightEdgeFrac = (floatingXFraction + oldWidth).coerceIn(nextWidth, 1f)
                        floatingXFraction = (rightEdgeFrac - nextWidth).coerceIn(0f, (1f - nextWidth).coerceAtLeast(0f))
                    } else {
                        floatingXFraction = floatingXFraction.coerceIn(0f, (1f - nextWidth).coerceAtLeast(0f))
                    }
                    // Dedicated floatingHeightScale (NEVER mutates docked settings.keyboardHeightScale!)
                    val signedDy = if (anchorBottom) -dy else dy
                    val baseHeightPx = currentFloatingHeightPx().coerceAtLeast(180f)
                    val oldScale = floatingHeightScale.coerceIn(0.72f, 1.28f)
                    val unitHeightPx = (baseHeightPx / oldScale).coerceAtLeast(160f)
                    val nextScale = (oldScale + signedDy / unitHeightPx).coerceIn(0.72f, 1.28f)
                    val actualScaleDelta = nextScale - oldScale
                    if (kotlin.math.abs(actualScaleDelta) > 0.001f) {
                        floatingHeightScale = nextScale
                        val nextHeightPx = (nextScale * unitHeightPx).coerceAtLeast(160f)
                        if (anchorBottom) {
                            // Keep bottom edge strictly anchored in screen pixels while dragging top corners!
                            val pixelHeightDelta = actualScaleDelta * unitHeightPx
                            floatingYFraction = FloatingKeyboardGeometry.resolveOffsetYPx(
                                yFraction = floatingYFraction - pixelHeightDelta / maxH,
                                windowHeightPx = maxH,
                                keyboardHeightPx = nextHeightPx,
                                safeBottomInsetPx = safeBottomPx,
                                density = density,
                                isDragging = false,
                                safeTopInsetPx = safeTopPx
                            ) / maxH
                        } else {
                            floatingYFraction = FloatingKeyboardGeometry.resolveOffsetYPx(
                                yFraction = floatingYFraction,
                                windowHeightPx = maxH,
                                keyboardHeightPx = nextHeightPx,
                                safeBottomInsetPx = safeBottomPx,
                                density = density,
                                isDragging = false,
                                safeTopInsetPx = safeTopPx
                            ) / maxH
                        }
                    } else if (appliedWidthDelta != 0f) {
                        // Width updated cleanly; no vertical drift.
                    }
                },
                onFloatingDragEnd = {
                    val shouldDock = isNearBottomDock
                    val preDragY = floatingPreDragYFraction
                    isDraggingFloating = false
                    floatingPreDragYFraction = null
                    if (shouldDock) {
                        isNearBottomDock = false
                        if (preDragY != null) {
                            floatingYFraction = preDragY
                        }
                        toggleFloatingMode()
                    } else {
                        val maxH = resolveFloatingViewportHeightPx(lastWindowHeightPx)
                        val density = resources.displayMetrics.density.coerceAtLeast(1f)
                        floatingYFraction = FloatingKeyboardGeometry.resolveOffsetYPx(
                            yFraction = floatingYFraction,
                            windowHeightPx = maxH,
                            keyboardHeightPx = currentFloatingHeightPx(),
                            safeBottomInsetPx = safeBottomInsetDp.value * density,
                            density = density,
                            isDragging = false,
                            safeTopInsetPx = safeTopInsetDp.value * density
                        ) / maxH
                        featurePrefs = featurePrefs.copy(
                            floatingXFraction = floatingXFraction,
                            floatingYFraction = floatingYFraction,
                            floatingWidthFraction = floatingWidthFraction,
                            floatingHeightScale = floatingHeightScale
                        )
                        mirror.saveGboardFeaturePrefs(featurePrefs)
                        window?.window?.decorView?.requestLayout()
                    }
                },
                onResetFloatingSize = {
                    floatingWidthFraction = 0.84f
                    floatingHeightScale = 1.0f
                    floatingXFraction = FloatingKeyboardGeometry.DEFAULT_X_FRACTION
                    floatingYFraction = FloatingKeyboardGeometry.DEFAULT_Y_FRACTION
                    liftFloatingYIfNearBottom(forceOpenGap = true)
                    featurePrefs = featurePrefs.copy(
                        floatingXFraction = floatingXFraction,
                        floatingYFraction = floatingYFraction,
                        floatingWidthFraction = floatingWidthFraction,
                        floatingHeightScale = floatingHeightScale
                    )
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                    window?.window?.decorView?.requestLayout()
                },
                onHeightScaleChange = { scale ->
                    settings = settings.copy(keyboardHeightScale = scale.toDouble().coerceIn(0.8, 1.3))
                    mirror.saveSettings(settings)
                },
                onBottomLiftChange = { liftDp ->
                    featurePrefs = featurePrefs.copy(bottomLiftDp = liftDp.coerceIn(0, 56))
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                },
                onToggleKeysWithPhysicalKeyboard = { showKeysWithPhysical = !showKeysWithPhysical },
                onSetGlobalSkinTone = { tone ->
                    featurePrefs = featurePrefs.copy(globalEmojiSkinTone = tone)
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                },
                onToggleEmojiKitchenFavorite = { pairKey ->
                    emojiKitchenFavorites = mirror.toggleEmojiKitchenFavorite(pairKey)
                },
                onSelectUnicodeStyle = ::handleSelectUnicodeStyle,
                onVoiceToggle = ::handleVoiceToggle,
                onSuggestionClick = ::handleSuggestionPicked,
                onEmojiPredictionLongPress = ::handleEmojiPredictionLongPress,
                onBlockSuggestion = { word ->
                    blockedSuggestions = blockedSuggestions + word.trim()
                    personalLearning.demoteSuggestion(word, lastCommittedWordForBigram)
                    refreshSuggestions()
                    imeScope.launch {
                        val blocked = withContext(historyDispatcher + NonCancellable) { mirror.blockSuggestion(word) to mirror.loadLearnedWords() }
                        blockedSuggestions = blocked.first
                        learnedWords = blocked.second
                    }
                },
                onEmojiClick = ::handleEmojiSelected,
                onTextSymbolClick = ::handleTextSymbolSelected,
                onToggleExamSafeMode = ::handleToggleExamSafeMode,
                onSendMedia = ::sendRichMediaFile,
                onQuickShortcutInsert = ::handleQuickShortcutInsert,
                onStartEmojiSearch = { tab ->
                    commitComposingRaw()
                    activeExpressionTab = tab
                    emojiSearchBuffer = InternalBufferEditor.clear()
                    panelMode = KeyboardPanelMode.EMOJI
                    activeInputTarget = ActiveInputTarget.EMOJI_SEARCH
                    shiftState = ShiftState.OFF
                    syncShiftBooleansFromState()
                },
                onCloseEmojiSearch = {
                    emojiSearchBuffer = InternalBufferEditor.clear()
                    activeInputTarget = ActiveInputTarget.HOST_APP
                    panelMode = KeyboardPanelMode.EMOJI
                },
                onClearEmojiSearch = {
                    emojiSearchBuffer = InternalBufferEditor.clear()
                },
                onSelectExpressionTab = { tab ->
                    activeExpressionTab = tab
                }
            ),
            clipboard = KeyboardClipboardCallbacks(
                onClipboardPaste = ::handleClipboardPaste,
                onClipboardPasteImage = { item ->
                    item.imagePath?.let { path ->
                        sendRichMediaFile(File(path), item.mimeType ?: "image/png", item.text.ifBlank { "Hình ảnh" })
                    }
                    clearFreshClipboardBar()
                },
                onClipboardTogglePin = { id -> clipboardItems = mirror.togglePinClipboardItem(id) },
                onClipboardDelete = { id -> clipboardItems = mirror.deleteClipboardItem(id) },
                onClipboardBulkPin = { ids -> clipboardItems = mirror.pinClipboardItems(ids, pinned = true) },
                onClipboardBulkDelete = { ids -> clipboardItems = mirror.deleteClipboardItems(ids) },
                onClipboardAddManual = { text -> clipboardItems = mirror.addClipboardItem(text = text, pinned = true) },
                onClipboardPinCurrentSelection = ::handlePinCurrentSelectionOrClipboard,
                onClipboardClearUnpinned = {
                    clipboardItems = mirror.clearUnpinnedClipboardItems()
                    clearFreshClipboardBar()
                },
                onClipboardToggleEnabled = { enabled ->
                    featurePrefs = featurePrefs.copy(clipboardHistoryEnabled = enabled)
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                },
                onPasteFreshClipboard = {
                    val fresh = freshClipboardItem
                    val payload = freshClipboardPastePayload
                    if (fresh != null && fresh.isImage && fresh.imagePath != null) {
                        sendRichMediaFile(File(fresh.imagePath), fresh.mimeType ?: "image/png", fresh.text)
                    } else if (!payload.isNullOrBlank()) {
                        handleClipboardPaste(payload)
                    } else if (!freshClipboardChip.isNullOrBlank()) {
                        handleClipboardPaste(fresh?.text ?: freshClipboardChip.orEmpty())
                    }
                    clearFreshClipboardBar()
                },
                onPasteSmartClipboardPayload = { payload ->
                    handleClipboardPaste(payload)
                    clearFreshClipboardBar()
                },
                onDismissFreshClipboard = ::clearFreshClipboardBar,
                onClipboardStartEdit = { item ->
                    commitComposingRaw()
                    clipboardEditItemId = item?.id
                    clipboardEditBuffer = InternalBufferState(committedText = item?.text.orEmpty())
                    activeInputTarget = ActiveInputTarget.CLIPBOARD_EDITOR
                },
                onClipboardCancelEdit = {
                    clipboardEditItemId = null
                    clipboardEditBuffer = InternalBufferEditor.clear()
                    activeInputTarget = ActiveInputTarget.HOST_APP
                },
                onClipboardSaveEdit = ::handleSaveClipboardEdit,
                onClipboardClearEdit = {
                    clipboardEditBuffer = InternalBufferEditor.clear()
                }
            ),
            tools = KeyboardToolCallbacks(
                onTextEditAction = ::handleTextEditAction,
                onTranslateSelectSource = { lang ->
                    inlineTranslateState = inlineTranslateState.copy(sourceLang = lang)
                    triggerInlineTranslateDebounced()
                },
                onTranslateSelectTarget = { lang ->
                    val safeTarget = if (lang == TranslateLanguage.AUTO) TranslateLanguage.VI else lang
                    inlineTranslateState = inlineTranslateState.copy(targetLang = safeTarget)
                    triggerInlineTranslateDebounced()
                },
                onTranslateSelectTone = { tone ->
                    inlineTranslateState = inlineTranslateState.copy(tone = tone)
                    triggerInlineTranslateDebounced()
                },
                onTranslateSwap = {
                    val nextTarget = if (inlineTranslateState.sourceLang == TranslateLanguage.AUTO) {
                        if (inlineTranslateState.targetLang == TranslateLanguage.VI) TranslateLanguage.EN else TranslateLanguage.VI
                    } else {
                        inlineTranslateState.sourceLang
                    }
                    inlineTranslateState = inlineTranslateState.copy(
                        sourceLang = inlineTranslateState.targetLang,
                        targetLang = nextTarget
                    )
                    triggerInlineTranslateDebounced()
                },
                onTranslateInsert = ::handleInsertInlineTranslation,
                onTranslateClear = {
                    translateJob?.cancel()
                    translateBuffer = InternalBufferEditor.clear()
                    inlineTranslateState = inlineTranslateState.copy(
                        inputText = "",
                        composingWord = "",
                        translatedText = "",
                        isTranslating = false,
                        error = null
                    )
                },
                onRecognizeHandwriting = ::handleRecognizeHandwriting,
                onSendHandwritingBitmap = ::handleSendHandwritingSketch,
                onProcessCameraFrame = ::handleProcessCameraFrame,
                onClearCameraResult = {
                    cameraExtractedBlocks = emptyList()
                    cameraStatusMessage = null
                },
                onActivateAiPrompt = {
                    activeInputTarget = ActiveInputTarget.AI_CUSTOM_PROMPT
                },
                onClearAiPrompt = {
                    aiPromptBuffer = InternalBufferEditor.clear()
                },
                onRunAiAction = ::handleRunAiAction,
                onRunCustomAiEdit = { instruction ->
                    val effective = instruction.trim().ifEmpty { aiPromptBuffer.fullText.trim() }
                    if (effective.isNotEmpty()) {
                        aiPromptBuffer = InternalBufferEditor.clear()
                        activeInputTarget = ActiveInputTarget.HOST_APP
                        handleRunCustomAiEdit(effective)
                    }
                },
                onRegenerateAi = ::handleRegenerateAi,
                onInsertSmartReply = { reply ->
                    val ic = currentInputConnection ?: return@KeyboardToolCallbacks
                    commitComposingRaw()
                    ic.commitText("$reply ", 1)
                    panelMode = KeyboardPanelMode.NONE
                    activeInputTarget = ActiveInputTarget.HOST_APP
                    refreshSuggestions()
                },
                onQuickAiFix = ::handleQuickAiFix,
                onApplyAiResult = ::handleApplyAiResult,
                onCopyAiResult = ::handleCopyAiResult,
                onDismissAi = {
                    aiJob?.cancel()
                    aiAssistState = AiAssistUiState.Idle
                    panelMode = KeyboardPanelMode.NONE
                    activeInputTarget = ActiveInputTarget.HOST_APP
                }
            )
            )
        }
        LuminaKeyboard(
            state = uiState,
            callbacks = callbacks,
            availableSpace = space,
            floatingWindowRect = if (effectiveFloatingMode() && !floatingWindowRect.isEmpty) floatingWindowRect else null,
            touchResetEpoch = touchResetEpoch,
            isWindowVisible = isImeWindowVisible
        )
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        isImeWindowVisible = true
        moveLifecycleTo(Lifecycle.State.RESUMED)

        resetAllComposingStates(finishNativeComposing = !restarting)

        val editorKey = "${editorInfo?.packageName.orEmpty()}:${editorInfo?.fieldId ?: 0}"
        if (editorKey != lastEditorKey) {
            lastEditorKey = editorKey
            editHistory.clearAll()
            backspaceHoldStartMs = 0L
            syncEditHistoryUiState()
            lastGlidedWordLength = 0
            lastGlidedWordText = null
            lastGlidedCandidates = emptyList()
            lastCommittedWordForBigram = ""
            inlineSuggestionViews = emptyList()
        }

        isToolbarPinned = true
        isSymbolsLayer = false
        manualSelectMode = false
        consumedHardwareKeys.clear()
        bounceFilter.reset()
        swipeDeleteAnchorPos = -1
        swipeDeletePreviewActive = false
        touchResetEpoch++
        currentSelStart = editorInfo?.initialSelStart ?: -1
        currentSelEnd = editorInfo?.initialSelEnd ?: -1
        hasEditorSelection = currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd
        isSelectionActive = hasEditorSelection
        lastDeletedWordUndo = null
        editHistory.dismissQuickBanner()
        backspaceHoldStartMs = 0L
        syncEditHistoryUiState()
        lastAutoCorrectionPair = null
        lastAutoSpaceInserted = false
        aiJob?.cancel()
        translateJob?.cancel()
        smartReplyJob?.cancel()
        aiAssistState = AiAssistUiState.Idle

        isSensitiveField = detectSensitiveInput(editorInfo)
        editorQuirks = InputConnectionQuirks.analyze(editorInfo)
        // Auto-incognito in private browser tabs stops learning/clipboard/AI WITHOUT turning off Vietnamese Telex/VNI!
        isAutoIncognito = editorQuirks.isPrivateIncognitoFlag && featurePrefs.autoIncognitoPrivateBrowser

        // Tự động bật Chế độ thi an toàn khi phát hiện ứng dụng thi VN/quốc tế hoặc gói người dùng thêm (chỉ dùng EditorInfo.packageName chuẩn, 0 quyền nhạy cảm).
        val hostPkg = editorInfo?.packageName?.trim()?.lowercase(Locale.ROOT)
        if (featurePrefs.examAutoDetectEnabled &&
            ExamSafeGuard.isExamHostPackage(hostPkg, featurePrefs.examCustomPackages)
        ) {
            val enteredNewExamApp = autoExamPackage != hostPkg
            if (enteredNewExamApp) {
                autoExamDismissedForPackage = null
            }
            autoExamPackage = hostPkg
            if (isExamSafeActive()) {
                ensureExamTimerStarted()
                clearFreshClipboardBar(persistConsumed = false)
                if (featurePrefs.examBlockVoiceEnabled) {
                    voiceController.stopListening()
                }
                if (rootComposeView != null && lastAppliedFloatingLayout == true) {
                    applyFloatingWindowLayout(false)
                }
                if (enteredNewExamApp && !restarting) {
                    showExamNotice(ExamSafeGuard.NOTICE_AUTO_ENABLED)
                }
            }
        } else {
            autoExamPackage = null
            autoExamDismissedForPackage = null
            if (!isExamSafeActive()) {
                examStartedAtMs = 0L
            }
            if (!manualExamMode && rootComposeView != null && featurePrefs.floatingKeyboardMode && lastAppliedFloatingLayout == false) {
                applyFloatingWindowLayout(true)
            }
        }

        seedShadowFromEditorInfo(editorInfo)
        editorTailTrusted = false
        clipboardEditItemId = null
        clipboardEditBuffer = InternalBufferEditor.clear()
        warmMultiLangLexiconAsync(activeLanguage)
        emojiSearchBuffer = InternalBufferEditor.clear()
        updatePhysicalKeyboard(resources.configuration)
        activeInputTarget = ActiveInputTarget.HOST_APP
        cursorSyncGuard.reset()
        phantomSpace.clear()

        fieldType = detectFieldType(editorInfo)
        val (actionKind, rawAction) = detectImeAction(editorInfo)
        imeAction = actionKind
        rawImeActionId = rawAction

        panelMode = if (fieldType == KeyboardFieldType.NUMBER_PHONE) {
            KeyboardPanelMode.NUMPAD
        } else {
            KeyboardPanelMode.NONE
        }

        inlineSuggestionGeneration++
        updateAutoCapitalization()
        scheduleSuggestionsRefresh()
        if (panelMode == KeyboardPanelMode.TEXT_EDIT) {
            refreshTextEditCapabilities()
        }
        imeScope.launch {
            runCatching { syncSystemClipboardIfAllowed() }
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!ImeWindowGuards.isSelectionValid(newSelStart, newSelEnd)) {
            currentSelStart = -1
            currentSelEnd = -1
            hasEditorSelection = false
            isSelectionActive = manualSelectMode
            return
        }
        // 1. Tin trễ của chính các phím vừa gõ không được làm mất từ đang gõ dở.
        val echo = editorShadow.onSelection(newSelStart, newSelEnd)
        if (echo == SelectionEcho.STALE) return
        currentSelStart = newSelStart
        currentSelEnd = newSelEnd
        hasEditorSelection = newSelStart != newSelEnd
        isSelectionActive = hasEditorSelection || manualSelectMode
        if (echo == SelectionEcho.FOREIGN && quickUndoBannerState != com.example.engine.QuickUndoBanner.HIDDEN) {
            editHistory.dismissQuickBanner()
            syncEditHistoryUiState()
        }
        if (echo == SelectionEcho.LATEST && composingWord.isNotEmpty()) return
        if (echo == SelectionEcho.UNKNOWN && cursorSyncGuard.shouldIgnoreStaleSelectionUpdate(
                composingWord = composingWord,
                candidatesStart = candidatesStart,
                candidatesEnd = candidatesEnd,
                newSelStart = newSelStart,
                newSelEnd = newSelEnd
            )
        ) {
            return
        }

        // 2. If user selected text or moved cursor outside our composing span / active word, reset cleanly!
        // Never block Main Thread on synchronous Binder reads while async writes are draining or host is lagging.
        val hostBusy = hostLagBreaker.isHostLagging || ipcActor.hasPendingWrites()
        editorTailTrusted = false
        if (composingWord.isNotEmpty()) {
            val expectedRendered = renderForEditor(composingWord)
            if (isMinimalDeltaWordActive) {
                val clearedBySend = newSelStart == 0 && newSelEnd == 0
                if (isSelectionActive || clearedBySend) {
                    if (clearedBySend) {
                        ipcActor.advanceEpoch()
                        speculativeDecodeCache.invalidate()
                    }
                    resetAllComposingStates()
                    localTypedTail = ""
                } else if (echo == SelectionEcho.FOREIGN) {
                    val tail = editorShadow.peekBeforeCursor(expectedRendered.length)
                    if (tail == null || tail != expectedRendered) {
                        resetAllComposingStates()
                        localTypedTail = ""
                    }
                } else if (!hostBusy) {
                    val tail = editorShadow.peekBeforeCursor(expectedRendered.length)
                    if (tail != null && tail != expectedRendered) {
                        resetAllComposingStates()
                        localTypedTail = ""
                    }
                }
            } else {
                val cursorLeftSpan = candidatesStart >= 0 && (newSelStart < candidatesStart || newSelEnd > candidatesEnd)
                val noActiveSpan = candidatesStart == -1 && candidatesEnd == -1
                if (isSelectionActive || cursorLeftSpan) {
                    resetAllComposingStates()
                    localTypedTail = ""
                } else if (noActiveSpan && echo == SelectionEcho.FOREIGN) {
                    val tail = editorShadow.peekBeforeCursor(expectedRendered.length)
                    if (tail == null || tail != expectedRendered) {
                        resetAllComposingStates()
                        localTypedTail = ""
                    }
                } else if (noActiveSpan && !hostBusy) {
                    val tail = editorShadow.peekBeforeCursor(expectedRendered.length)
                    if (tail != null && tail != expectedRendered) {
                        resetAllComposingStates()
                        localTypedTail = ""
                    }
                }
            }
        }

        // 3. Composing Buffer Recovery (Re-Compose on Cursor Return):
        // Uses fast measured read on responsive hosts so an immediate keystroke after tapping a word
        // composes accurately; falls back off the Main Thread when host is lagging or draining.
        if (composingWord.isEmpty() && !isSelectionActive && oldSelStart != newSelStart) {
            if (featurePrefs.recomposeOnCursorReturn &&
                !isSensitiveField &&
                fieldType == KeyboardFieldType.NORMAL &&
                activeInputTarget == ActiveInputTarget.HOST_APP &&
                (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN) &&
                (isMinimalDeltaEnabledForCurrentLang() || editorQuirks.supportsComposingSpan)
            ) {
                if (!hostLagBreaker.isHostLagging && (!ipcActor.hasPendingWrites() || echo == SelectionEcho.FOREIGN)) {
                    tryRecoverComposingWordAtCursorSync(newSelStart)
                } else if (!hostBusy) {
                    tryRecoverComposingWordAtCursorAsync(newSelStart)
                }
            }
            // Vừa bấm Shift ngay sau dấu cách thì tin trễ không được tắt chữ hoa.
            if (echo != SelectionEcho.LATEST || shiftState != ShiftState.MANUAL_SHIFT) updateAutoCapitalization()
            scheduleSuggestionsRefresh()
        }
        if (panelMode == KeyboardPanelMode.TEXT_EDIT) {
            refreshTextEditCapabilities()
        }
    }

    private fun applyRecoveredComposingWord(cursorPos: Int, before: String, after: String, selected: String) {
        if (selected.isNotEmpty()) return
        if (before.isNotEmpty() && !editorShadow.isRecentlyEdited()) {
            editorShadow.resolve(before, 32)
        }
        val recovered = ComposingBufferRecovery.extractWordAtCursor(before, after) ?: return
        if (recovered.charsAfterCursor != 0 || recovered.charsBeforeCursor <= 0) return
        if (isMinimalDeltaEnabledForCurrentLang()) {
            viState = VietnameseCompositionState(rawKeys = recovered.word, displayText = recovered.word)
            composingWord = recovered.word
            isMinimalDeltaWordActive = true
            scheduleSuggestionsRefresh()
            return
        }
        val spanStart = (cursorPos - recovered.charsBeforeCursor).coerceAtLeast(0)
        if (spanStart < cursorPos) {
            runCatching { currentInputConnection?.setComposingRegion(spanStart, cursorPos) }
            viState = VietnameseCompositionState(rawKeys = recovered.word, displayText = recovered.word)
            composingWord = recovered.word
            isMinimalDeltaWordActive = false
            scheduleSuggestionsRefresh()
        }
    }

    private fun tryRecoverComposingWordAtCursorSync(cursorPos: Int) {
        val ic = currentInputConnection ?: return
        if (cursorPos <= 0) return
        val snap = runCatching {
            InputConnectionQuirks.getSurroundingTextCompat(ic, beforeLen = 32, afterLen = 24)
        }.getOrNull() ?: return
        applyRecoveredComposingWord(cursorPos, snap.before, snap.after, snap.selected)
    }

    private fun tryRecoverComposingWordAtCursorAsync(cursorPos: Int) {
        val rawIc = (currentInputConnection as? TrackedConnection)?.raw ?: currentInputConnection ?: return
        if (cursorPos <= 0) return
        val expectedEpoch = ipcActor.currentEpoch
        recomposeRecoveryJob?.cancel()
        recomposeRecoveryJob = imeScope.launch {
            val snap = withContext(Dispatchers.IO) {
                runCatching { InputConnectionQuirks.getSurroundingTextCompat(rawIc, beforeLen = 32, afterLen = 24) }
                    .getOrNull()
            } ?: return@launch
            if (ipcActor.currentEpoch != expectedEpoch ||
                currentSelStart != cursorPos ||
                currentSelEnd != cursorPos ||
                composingWord.isNotEmpty() ||
                isSelectionActive ||
                editorShadow.isRecentlyEdited() ||
                snap.selected.isNotEmpty()
            ) {
                return@launch
            }
            applyRecoveredComposingWord(cursorPos, snap.before, snap.after, snap.selected)
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.stopListening()
        translateJob?.cancel()
        aiJob?.cancel()
        smartReplyJob?.cancel()
        clipboardSyncJob?.cancel()
        clipboardRetryJob?.cancel()
        screenshotScanJob?.cancel()
        suggestionRefreshJob?.cancel()
        storeReloadJob?.cancel()
        ephemeralOtpJob?.cancel()
        if (freshClipboardSmartChips.any { it.isEphemeralSensitive }) {
            clearFreshClipboardBar(persistConsumed = false)
        }
        inlineSuggestionGeneration++
        clipboardEditItemId = null
        clipboardEditBuffer = InternalBufferEditor.clear()
        emojiSearchBuffer = InternalBufferEditor.clear()
        if (ImeWindowGuards.shouldResetPanelOnFinishInputView(panelMode)) {
            panelMode = KeyboardPanelMode.NONE
        }
        activeInputTarget = ActiveInputTarget.HOST_APP
        manualSelectMode = false
        isSelectionActive = false
        isNearBottomDock = false
        commitComposingRaw()
        speculativeDecodeCache.invalidate()
        flushPendingLearningToDisk()
        if (isSensitiveField) {
            editorShadow.wipeSensitive()
        }
        consumedHardwareKeys.clear()
        bounceFilter.reset()
        swipeDeleteAnchorPos = -1
        swipeDeletePreviewActive = false
        localTypedTail = ""
        editorTailTrusted = false
        touchResetEpoch++
        inlineSuggestionViews = emptyList()
        // Periodic Dynamic User History LM time decay while keyboard goes idle
        imeScope.launch {
            withContext(historyDispatcher) { runCatching { mirror.applyHistoryTimeDecay() }.getOrNull() }?.let { learnedWords = it }
        }
        // NOTE: Do NOT downgrade Lifecycle to CREATED here! Android calls onFinishInputView(finishingInput=false)
        // during mid-typing focus interruptions/restarts; downgrading Lifecycle only happens in onWindowHidden().
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level == TRIM_MEMORY_UI_HIDDEN) {
            // Bàn phím vừa ẩn: giữ ảnh và chữ đang dùng để lần mở sau hiện ngay.
            ClipboardImageStore.trimMemory()
            WallpaperBitmapCache.trimExcept(currentBedImage())
            CustomFontStore.trimCache(keepPath = shownNow().prefs.customFontPath)
            com.example.engine.ExpressionMediaCache.trimMemory()
        } else {
            releaseImageCaches()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        releaseImageCaches()
    }

    override fun onDestroy() {
        super.onDestroy()
        isImeWindowVisible = false
        syncScreenshotsObserver(active = false)
        screenshotScanJob?.cancel()
        ephemeralOtpJob?.cancel()
        flushPendingLearningToDisk()
        editorShadow.wipeSensitive()
        ipcActor.shutdown()
        trackedConnection = null
        runCatching { userUnlockedReceiver?.let { unregisterReceiver(it) } }
        userUnlockedReceiver = null
        runCatching { rootComposeView?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) } }
        runCatching { window?.window?.decorView?.let { ViewCompat.setOnApplyWindowInsetsListener(it, null) } }
        rootComposeView = null
        runCatching { mirror.unregisterChangeListener(prefsChangeListener) }
        runCatching { clipboardManager?.removePrimaryClipChangedListener(primaryClipChangedListener) }
        runCatching { keyFeedback.stop() }
        runCatching { imeScope.cancel() }
        runCatching { voiceController.release() }
        runCatching { releaseImageCaches() }
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        runCatching { store.clear() }
    }

    /** Giải mã sẵn ảnh nền để lần mở bàn phím đầu tiên đã có ảnh. */
    private fun warmBedPhoto() {
        if (LuminaCrashGuard.isSafeModeActive(applicationContext)) return
        val shown = shownNow()
        val photo = resolveKeyboardTokens(shown.settings, shown.prefs, systemDark = systemDark()).photo
        val width = WallpaperBitmapCache.widthFor(resources.displayMetrics.widthPixels.coerceAtLeast(360))
        imeScope.launch(Dispatchers.IO) {
            runCatching { photo?.decode(applicationContext, width) }
            runCatching { warmKeyFont(applicationContext, shown.prefs.keyFontStyle, shown.prefs.customFontPath) }
        }
    }

    private fun systemDark(): Boolean = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    private fun shownNow(): ShownLook = shownLook(settings, featurePrefs, savedLooks, systemDark(), minuteOfDay())

    private fun releaseImageCaches() {
        ClipboardImageStore.trimMemory()
        WallpaperBitmapCache.trim()
        CustomFontStore.trimCache()
        com.example.engine.MultiLangLexiconStore.trimMemory()
        com.example.engine.ExpressionAssetStore.trimMemory()
        com.example.engine.ExpressionMediaCache.trimMemory()
    }

    private fun warmMultiLangLexiconAsync(lang: KeyboardLanguage) {
        if (lang == KeyboardLanguage.VI || lang == KeyboardLanguage.EN) return
        if (com.example.engine.MultiLangLexiconStore.loadedEntryCount(lang) > 0) return
        imeScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                com.example.engine.MultiLangLexiconStore.ensureLanguageLoaded(applicationContext, lang)
            }
            if (loaded && activeLanguage == lang) {
                refreshSuggestions()
            }
        }
    }

    private fun currentBedImage(): BedImage? {
        val shown = shownNow()
        val tokens = resolveKeyboardTokens(shown.settings, shown.prefs, systemDark = systemDark())
        val photo = tokens.photo ?: return null
        val screen = resources.displayMetrics.widthPixels
        val width = WallpaperBitmapCache.widthFor(if (tokens.lite) screen.coerceAtMost(540) else screen)
        val baked = tokens.lite || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        return photo.cached(width, if (baked) photo.blurDp.toInt() else 0)
    }

    /** Đọc hết một lần lúc khởi tạo; sau đó chỉ đọc lại kho có thay đổi. */
    private fun reloadLocalConfig() = readStores(KeyboardStore.entries.toSet()).forEach { it() }

    private fun scheduleStoreReload() {
        storeReloadJob?.cancel()
        storeReloadJob = imeScope.launch {
            delay(40L)
            while (pendingStores.isNotEmpty()) {
                val stores = pendingStores.toSet()
                val writesBefore = mirror.writeCount
                val apply = withContext(Dispatchers.IO) { readStores(stores) }
                // Bàn phím vừa tự ghi trong lúc đọc thì bản đọc được đã cũ, đọc lại.
                if (mirror.writeCount != writesBefore) continue
                pendingStores -= stores
                apply.forEach { it() }
                refreshSuggestions()
            }
        }
    }

    /** Đọc kho (chạy được ngoài luồng chính), trả về các bước gán để chạy trên luồng chính. */
    private fun readStores(stores: Set<KeyboardStore>): List<() -> Unit> = stores.map { store ->
        when (store) {
            KeyboardStore.SETTINGS -> mirror.loadSettings().let { { settings = it } }
            KeyboardStore.FEATURES -> mirror.loadGboardFeaturePrefs().let { { applyFeaturePrefs(it) } }
            KeyboardStore.SHORTCUTS -> mirror.loadShortcuts().let { { shortcuts = it } }
            KeyboardStore.RECENT_EMOJIS -> mirror.loadRecentEmojis().let { { recentEmojis = it } }
            KeyboardStore.KITCHEN_FAVORITES -> mirror.loadEmojiKitchenFavorites().let { { emojiKitchenFavorites = it } }
            KeyboardStore.CLIPBOARD -> mirror.loadClipboardItems().let { { clipboardItems = it } }
            KeyboardStore.LEARNED_WORDS -> mirror.loadLearnedWords().let { loaded ->
                {
                    learnedWords = loaded
                    personalLearning.seedFromLegacy(loaded, emptyMap())
                }
            }
            KeyboardStore.KEEP_RAW_WORDS -> mirror.loadKeepRawWords().let { { keepRawWords = it } }
            KeyboardStore.BIGRAMS -> mirror.loadPersonalBigrams().toWeightedBigrams().let { loaded ->
                {
                    personalBigrams = loaded
                    personalLearning.seedFromLegacy(emptyMap(), loaded)
                }
            }
            KeyboardStore.BLOCKED -> mirror.loadBlockedSuggestions().let { { blockedSuggestions = it } }
            KeyboardStore.STICKERS -> mirror.loadCustomStickers().let { { customStickers = it } }
            KeyboardStore.GIFS -> mirror.loadCustomGifs().let { { customGifs = it } }
            KeyboardStore.LOOKS -> mirror.loadSavedLooks().let { { savedLooks = it } }
        }
    }

    private fun applyFeaturePrefs(prefs: GboardFeaturePrefs) {
        val language = KeyboardLanguage.fromCode(prefs.activeLanguageCode)
        if (language != activeLanguage) commitComposingRaw()
        val floatingChanged = prefs.floatingKeyboardMode != featurePrefs.floatingKeyboardMode
        val screenshotsTreeChanged = prefs.screenshotsTreeUri != featurePrefs.screenshotsTreeUri ||
            prefs.recentScreenshotsInClipboard != featurePrefs.recentScreenshotsInClipboard
        featurePrefs = prefs
        activeLanguage = language
        warmMultiLangLexiconAsync(language)
        ClipboardImageStore.setLiteModeCap(prefs.litePerformanceMode)
        floatingXFraction = prefs.floatingXFraction
        floatingYFraction = prefs.floatingYFraction
        floatingWidthFraction = prefs.floatingWidthFraction.coerceIn(0.52f, 0.96f)
        floatingHeightScale = prefs.floatingHeightScale.coerceIn(0.72f, 1.28f)
        if (floatingChanged && rootComposeView != null) applyFloatingWindowLayout(prefs.floatingKeyboardMode)
        if (floatingChanged && prefs.floatingKeyboardMode) {
            liftFloatingYIfNearBottom(forceOpenGap = true)
        }
        if (screenshotsTreeChanged && ::clipboardConsumeGuard.isInitialized) {
            clipboardConsumeGuard.resetFolderTimestamp()
            syncScreenshotsObserver(active = isImeWindowVisible)
        }
    }

    private fun toggleFloatingMode() {
        val nextFloating = !featurePrefs.floatingKeyboardMode
        if (!nextFloating) {
            floatingWindowRect.setEmpty()
            isDraggingFloating = false
            floatingPreDragYFraction = null
            isNearBottomDock = false
        }
        applyFloatingWindowLayout(nextFloating)
        if (nextFloating) {
            liftFloatingYIfNearBottom(forceOpenGap = true)
        }
        featurePrefs = featurePrefs.copy(
            floatingKeyboardMode = nextFloating,
            floatingXFraction = floatingXFraction,
            floatingYFraction = floatingYFraction,
            floatingWidthFraction = floatingWidthFraction,
            floatingHeightScale = floatingHeightScale
        )
        mirror.saveGboardFeaturePrefs(featurePrefs)
    }

    private fun handlePinCurrentSelectionOrClipboard() {
        val selected = currentInputConnection?.getSelectedText(0)?.toString()?.trim().orEmpty()
        if (selected.isNotEmpty()) {
            clipboardItems = mirror.addClipboardItem(text = selected, pinned = true)
            Toast.makeText(this, "Đã ghim đoạn chữ đang chọn", Toast.LENGTH_SHORT).show()
            return
        }
        syncSystemClipboardIfAllowed()
        val latest = clipboardItems.firstOrNull()
        if (latest != null) {
            if (!latest.isPinned) {
                clipboardItems = mirror.togglePinClipboardItem(latest.id)
            }
            Toast.makeText(this, "Đã ghim mục mới nhất trong bảng nhớ", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Bôi đen chữ hoặc sao chép nội dung để ghim nhanh", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleInvokeTool(tool: GboardToolId) {
        if (tool == GboardToolId.EXAM_MODE) {
            handleToggleExamSafeMode()
            if (panelMode == KeyboardPanelMode.TOOLS_GRID) {
                panelMode = KeyboardPanelMode.NONE
            }
            return
        }
        if (isExamSafeActive() && ExamSafeGuard.isToolBlockedInExam(tool)) {
            showExamNotice()
            return
        }
        when (tool) {
            GboardToolId.CLIPBOARD -> handleSelectPanel(KeyboardPanelMode.CLIPBOARD)
            GboardToolId.TRANSLATE -> handleSelectPanel(KeyboardPanelMode.TRANSLATE)
            GboardToolId.AI_ASSIST -> handleSelectPanel(KeyboardPanelMode.AI)
            GboardToolId.TEXT_EDIT -> handleSelectPanel(KeyboardPanelMode.TEXT_EDIT)
            GboardToolId.UNDO -> handleUndo()
            GboardToolId.REDO -> handleRedo()
            GboardToolId.ONE_HANDED -> {
                val next = if (OneHandedMode.fromRaw(settings.oneHandedMode) == OneHandedMode.NONE) {
                    OneHandedMode.RIGHT
                } else {
                    OneHandedMode.NONE
                }
                settings = settings.copy(oneHandedMode = next.name)
                mirror.saveSettings(settings)
                panelMode = KeyboardPanelMode.NONE
            }
            GboardToolId.FLOATING -> {
                toggleFloatingMode()
                panelMode = KeyboardPanelMode.NONE
            }
            GboardToolId.SPLIT -> {
                // Xoay ngang có kiểu bố cục riêng ("Khi xoay ngang").
                val landscapeNow = usesLowLayout(keyboardSpace)
                featurePrefs = if (landscapeNow) {
                    val split = LandscapeLayoutMode.fromRaw(featurePrefs.landscapeLayout) == LandscapeLayoutMode.SPLIT_THUMB
                    val next = if (split) LandscapeLayoutMode.FULL_WIDTH else LandscapeLayoutMode.SPLIT_THUMB
                    featurePrefs.copy(landscapeLayout = next.name)
                } else {
                    featurePrefs.copy(splitKeyboardMode = !featurePrefs.splitKeyboardMode)
                }
                mirror.saveGboardFeaturePrefs(featurePrefs)
                panelMode = KeyboardPanelMode.NONE
            }
            GboardToolId.RESIZE -> handleSelectPanel(KeyboardPanelMode.RESIZE)
            GboardToolId.NUMPAD -> handleSelectPanel(KeyboardPanelMode.NUMPAD)
            GboardToolId.HANDWRITING -> handleSelectPanel(KeyboardPanelMode.HANDWRITING)
            GboardToolId.OCR_SCAN -> handleSelectPanel(KeyboardPanelMode.OCR_CAMERA)
            GboardToolId.QUICK_SHORTCUTS -> handleSelectPanel(KeyboardPanelMode.QUICK_SHORTCUTS)
            GboardToolId.INCOGNITO -> {
                settings = settings.copy(incognitoMode = !settings.incognitoMode)
                mirror.saveSettings(settings)
                panelMode = KeyboardPanelMode.NONE
                refreshSuggestions()
            }
            GboardToolId.EXAM_MODE -> Unit
            GboardToolId.SETTINGS -> {
                panelMode = KeyboardPanelMode.NONE
                activeInputTarget = ActiveInputTarget.HOST_APP
                runCatching {
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            }
        }
    }

    private fun handleTogglePinTool(tool: GboardToolId) {
        val current = featurePrefs.pinnedToolbarTools.toMutableList()
        if (tool.name in current) {
            if (current.size > 1) current.remove(tool.name)
        } else {
            if (current.size >= 4) current.removeAt(current.lastIndex)
            current.add(0, tool.name)
        }
        featurePrefs = featurePrefs.copy(pinnedToolbarTools = current)
        mirror.saveGboardFeaturePrefs(featurePrefs)
    }

    private fun handleUpdateToolbarLayout(pinned: List<GboardToolId>, order: List<GboardToolId>) {
        val safePinned = pinned.distinct().take(4).ifEmpty { listOf(GboardToolId.CLIPBOARD) }.map { it.name }
        val safeOrder = order.distinct().map { it.name }
        val nextKeys = if (safeOrder.isNotEmpty()) featurePrefs.keys.copy(toolOrder = safeOrder.joinToString(",")) else featurePrefs.keys
        featurePrefs = featurePrefs.copy(
            pinnedToolbarTools = safePinned,
            keys = nextKeys
        )
        mirror.saveGboardFeaturePrefs(featurePrefs)
    }

    private fun handleSaveClipboardEdit(andPaste: Boolean) {
        val text = clipboardEditBuffer.fullText.trim()
        val editId = clipboardEditItemId
        if (text.isNotEmpty()) {
            clipboardItems = if (editId != null) {
                mirror.updateClipboardItem(editId, text)
            } else {
                mirror.addClipboardItem(text = text, pinned = true)
            }
            if (andPaste) {
                clipboardEditItemId = null
                clipboardEditBuffer = InternalBufferEditor.clear()
                activeInputTarget = ActiveInputTarget.HOST_APP
                handleClipboardPaste(text)
                return
            }
        }
        clipboardEditItemId = null
        clipboardEditBuffer = InternalBufferEditor.clear()
        activeInputTarget = ActiveInputTarget.HOST_APP
    }

    private fun handleSelectPanel(target: KeyboardPanelMode) {
        if (isExamSafeActive() && (
                target == KeyboardPanelMode.AI ||
                    target == KeyboardPanelMode.TRANSLATE ||
                    target == KeyboardPanelMode.OCR_CAMERA ||
                    target == KeyboardPanelMode.CLIPBOARD ||
                    target == KeyboardPanelMode.QUICK_SHORTCUTS
                )
        ) {
            showExamNotice()
            return
        }
        val previous = panelMode
        val next = if (previous == target) KeyboardPanelMode.NONE else target
        if (previous != next) {
            commitComposingRaw()
            if (previous == KeyboardPanelMode.TRANSLATE) {
                translateJob?.cancel()
            }
            if (previous == KeyboardPanelMode.AI) {
                aiJob?.cancel()
                smartReplyJob?.cancel()
            }
            if (next != KeyboardPanelMode.NONE) {
                voiceController.stopListening()
            }
            touchResetEpoch++
        }
        if (next == KeyboardPanelMode.CLIPBOARD) {
            syncSystemClipboardIfAllowed()
            scanRecentScreenshotsIfEnabled(force = true)
            clipboardItems = mirror.loadClipboardItems()
        }
        if (next == KeyboardPanelMode.HANDWRITING) {
            handwritingStatus = null
        }
        if (next == KeyboardPanelMode.OCR_CAMERA) {
            cameraExtractedBlocks = emptyList()
            cameraStatusMessage = null
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                if (com.example.voice.VoicePermissionActivity.requestCamera(this)) {
                    return
                }
            }
        }
        if (next == KeyboardPanelMode.AI) {
            if (aiAssistState is AiAssistUiState.Error) {
                aiAssistState = AiAssistUiState.Idle
            }
            fetchContextualSmartReplies()
        }
        panelMode = next
        if (next == KeyboardPanelMode.TEXT_EDIT) {
            refreshTextEditCapabilities()
        } else {
            manualSelectMode = false
            isSelectionActive = hasEditorSelection
        }
        if (next != KeyboardPanelMode.CLIPBOARD) {
            clipboardEditItemId = null
            clipboardEditBuffer = InternalBufferEditor.clear()
        }
        if (next != KeyboardPanelMode.EMOJI) {
            emojiSearchBuffer = InternalBufferEditor.clear()
        }
        activeInputTarget = when (next) {
            KeyboardPanelMode.TRANSLATE -> ActiveInputTarget.TRANSLATE_BAR
            KeyboardPanelMode.AI -> {
                val hasHostText = currentInputConnection?.let { extractAiSourceText(it).isNotEmpty() } == true
                if (hasHostText) ActiveInputTarget.HOST_APP else ActiveInputTarget.AI_CUSTOM_PROMPT
            }
            else -> ActiveInputTarget.HOST_APP
        }
        if (next != KeyboardPanelMode.NONE && next != KeyboardPanelMode.TRANSLATE &&
            next != KeyboardPanelMode.AI && next != KeyboardPanelMode.RESIZE
        ) {
            isSymbolsLayer = false
        }
    }

    private fun handleCycleLanguage() {
        commitComposingRaw()
        val enabled = featurePrefs.enabledLanguages
            .map { KeyboardLanguage.fromCode(it) }
            .distinct()
            .ifEmpty { listOf(KeyboardLanguage.VI, KeyboardLanguage.EN) }
        val idx = enabled.indexOf(activeLanguage)
        val next = enabled[(idx + 1) % enabled.size]
        handleSelectLanguage(next)
    }

    private fun handleSelectLanguage(lang: KeyboardLanguage) {
        commitComposingRaw()
        activeLanguage = lang
        warmMultiLangLexiconAsync(lang)
        featurePrefs = featurePrefs.copy(activeLanguageCode = lang.code)
        mirror.saveGboardFeaturePrefs(featurePrefs)
        if (lang == KeyboardLanguage.EN) {
            settings = settings.copy(languageMode = LanguageMode.EN.name)
            mirror.saveSettings(settings)
        } else if (lang == KeyboardLanguage.VI) {
            settings = settings.copy(languageMode = LanguageMode.VI_EN.name)
            mirror.saveSettings(settings)
        }
        refreshSuggestions()
    }

    // --- System Clipboard (Text + Images — Async IO, Timestamp Dedup, Smart OTP/URL Split) ---

    private fun clearFreshClipboardBar() = clearFreshClipboardBar(persistConsumed = true)

    private fun clearFreshClipboardBar(persistConsumed: Boolean) {
        if (persistConsumed && ::clipboardConsumeGuard.isInitialized) {
            activeFreshClipKey?.let { clipboardConsumeGuard.markClipConsumed(it) }
            activeFreshScreenshotKey?.let { clipboardConsumeGuard.markScreenshotConsumed(it) }
        }
        activeFreshClipKey = null
        activeFreshScreenshotKey = null
        freshClipboardChip = null
        freshClipboardSmartChips = emptyList()
        freshClipboardPastePayload = null
        freshClipboardItem = null
    }

    private fun syncScreenshotsObserver(active: Boolean) {
        val treeUri = featurePrefs.screenshotsTreeUri
        val shouldObserve = active &&
            featurePrefs.recentScreenshotsInClipboard &&
            featurePrefs.clipboardHistoryEnabled &&
            !isPrivacyActive() &&
            treeUri.isNotBlank()
        if (!shouldObserve) {
            screenshotsObserver?.let { obs ->
                runCatching { contentResolver.unregisterContentObserver(obs) }
            }
            screenshotsObserver = null
            observedScreenshotsTreeUri = ""
            return
        }
        if (screenshotsObserver != null && observedScreenshotsTreeUri == treeUri) return
        screenshotsObserver?.let { obs ->
            runCatching { contentResolver.unregisterContentObserver(obs) }
        }
        screenshotsObserver = null
        observedScreenshotsTreeUri = ""
        val childrenUri = RecentScreenshotsScanner.buildChildrenUri(treeUri) ?: return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                onChange(selfChange, null)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                if (isImeWindowVisible) {
                    scanRecentScreenshotsIfEnabled(force = true)
                }
            }
        }
        val registered = runCatching {
            contentResolver.registerContentObserver(childrenUri, true, observer)
            true
        }.getOrDefault(false)
        if (registered) {
            screenshotsObserver = observer
            observedScreenshotsTreeUri = treeUri
        }
    }

    private fun scanRecentScreenshotsIfEnabled(force: Boolean = false) {
        if (!featurePrefs.recentScreenshotsInClipboard || !featurePrefs.clipboardHistoryEnabled) return
        if (isPrivacyActive() || isExamSafeActive()) return
        val treeUri = featurePrefs.screenshotsTreeUri
        if (treeUri.isBlank()) return
        if (!::clipboardConsumeGuard.isInitialized) return
        screenshotScanJob?.cancel()
        screenshotScanJob = imeScope.launch {
            if (!force) delay(150L)
            if (!isImeWindowVisible && panelMode != KeyboardPanelMode.CLIPBOARD) return@launch
            val folderMod = withContext(Dispatchers.IO) {
                RecentScreenshotsScanner.readFolderLastModified(applicationContext, treeUri)
            }
            if (!force && folderMod > 0L && folderMod == clipboardConsumeGuard.getLastFolderModifiedMillis()) {
                return@launch
            }
            val newest = withContext(Dispatchers.IO) {
                RecentScreenshotsScanner.findNewestRecentScreenshot(applicationContext, treeUri)
            }
            if (newest == null) {
                if (folderMod > 0L) clipboardConsumeGuard.saveLastFolderModifiedMillis(folderMod)
                return@launch
            }
            if (clipboardConsumeGuard.isScreenshotHandled(newest.fingerprint)) {
                if (folderMod > 0L) clipboardConsumeGuard.saveLastFolderModifiedMillis(folderMod)
                return@launch
            }
            val saved = withContext(Dispatchers.IO) {
                ClipboardImageStore.saveClipboardImageFromUri(applicationContext, newest.uri)
            } ?: return@launch
            clipboardConsumeGuard.markScreenshotSynced(newest.fingerprint, folderMod)
            clipboardItems = mirror.addClipboardImageItem(
                imagePath = saved.first,
                mimeType = saved.second,
                label = "Ảnh chụp màn hình",
                pinned = false
            )
            val latest = clipboardItems.firstOrNull { it.imagePath == saved.first }
            activeFreshScreenshotKey = newest.fingerprint
            freshClipboardItem = latest
            freshClipboardChip = "Ảnh chụp màn hình"
            freshClipboardSmartChips = emptyList()
            freshClipboardPastePayload = null
        }
    }

    private fun showEphemeralSensitiveOtpChip(clipKey: String, otpCode: String) {
        ephemeralOtpJob?.cancel()
        activeFreshClipKey = clipKey
        freshClipboardItem = null
        freshClipboardChip = null
        freshClipboardPastePayload = null
        freshClipboardSmartChips = listOf(
            com.example.data.ClipboardSmartChip(
                type = com.example.data.ClipboardSmartChipType.OTP,
                chipLabel = "OTP: $otpCode",
                pastePayload = otpCode,
                isEphemeralSensitive = true
            )
        )
        ephemeralOtpJob = imeScope.launch {
            delay(120_000L)
            if (activeFreshClipKey == clipKey && freshClipboardSmartChips.any { it.isEphemeralSensitive }) {
                clearFreshClipboardBar(persistConsumed = false)
            }
        }
    }

    private fun syncSystemClipboardIfAllowed() {
        if (isEffectiveIncognito() || isExamSafeActive()) {
            clearFreshClipboardBar(persistConsumed = false)
            return
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return

            val clipTimestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                clip.description.timestamp
            } else {
                0L
            }
            val isFreshForStrip = clipTimestamp <= 0L ||
                (System.currentTimeMillis() - clipTimestamp) <= RecentScreenshotsScanner.DEFAULT_TOP_STRIP_FRESH_MS
            val isSensitiveClip = InputConnectionQuirks.isSensitiveClipDescription(clip.description)
            val item = clip.getItemAt(0)

            // Android 13+ EXTRA_IS_SENSITIVE or sensitive OTP input box: NEVER persist to disk/history;
            // ONLY expose a RAM-only ephemeral OTP chip (auto-wiped after 120s) if a valid OTP is detected.
            if (isSensitiveClip || isSensitiveField) {
                if (!isFreshForStrip) return
                val rawText = item?.coerceToText(this)?.toString()?.trim().orEmpty()
                val otpCode = if (rawText.isNotEmpty() && !ClipboardSmartExtractor.isRawContentUriPollution(rawText)) {
                    ClipboardSmartExtractor.extractOtp(rawText)
                } else {
                    null
                }
                if (otpCode != null) {
                    val otpKey = "otp:${otpCode.hashCode()}:$clipTimestamp"
                    val alreadyHandled = otpKey == lastSyncedSystemClipKey ||
                        (::clipboardConsumeGuard.isInitialized && clipboardConsumeGuard.isClipHandled(otpKey))
                    if (!alreadyHandled) {
                        lastSyncedSystemClipKey = otpKey
                        showEphemeralSensitiveOtpChip(otpKey, otpCode)
                    }
                } else if (isSensitiveField) {
                    clearFreshClipboardBar(persistConsumed = false)
                }
                return
            }

            if (!featurePrefs.clipboardHistoryEnabled) {
                clearFreshClipboardBar(persistConsumed = false)
                return
            }

            val uri = item?.uri
            val imageUri = uri?.takeIf {
                clip.description.hasMimeType("image/*") ||
                    contentResolver.getType(it)?.startsWith("image/") == true ||
                    runCatching { contentResolver.getStreamTypes(it, "image/*")?.isNotEmpty() == true }.getOrDefault(false)
            }

            if (imageUri != null) {
                val key = "uri:$imageUri:$clipTimestamp"
                val alreadyHandled = key == lastSyncedSystemClipKey ||
                    (::clipboardConsumeGuard.isInitialized && clipboardConsumeGuard.isClipHandled(key))
                if (!alreadyHandled) {
                    lastSyncedSystemClipKey = key
                    if (::clipboardConsumeGuard.isInitialized) clipboardConsumeGuard.markClipSynced(key)
                    clipboardSyncJob?.cancel()
                    clipboardSyncJob = imeScope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            ClipboardImageStore.saveClipboardImageFromUri(applicationContext, imageUri)
                        }
                        if (saved != null) {
                            clipboardItems = mirror.addClipboardImageItem(
                                imagePath = saved.first,
                                mimeType = saved.second,
                                label = "Ảnh vừa chép",
                                pinned = false
                            )
                            if (isFreshForStrip) {
                                val latest = clipboardItems.firstOrNull { it.imagePath == saved.first }
                                activeFreshClipKey = key
                                freshClipboardItem = latest
                                freshClipboardChip = "Dán ảnh vừa chép"
                                freshClipboardSmartChips = emptyList()
                                freshClipboardPastePayload = null
                            }
                        }
                    }
                }
                return
            }

            val text = item?.coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isEmpty() || ClipboardSmartExtractor.isRawContentUriPollution(text)) return
            val txtKey = "txt:${text.hashCode()}:${text.length}:$clipTimestamp"
            val alreadyHandled = txtKey == lastSyncedSystemClipKey ||
                (::clipboardConsumeGuard.isInitialized && clipboardConsumeGuard.isClipHandled(txtKey))
            if (!alreadyHandled) {
                lastSyncedSystemClipKey = txtKey
                if (::clipboardConsumeGuard.isInitialized) clipboardConsumeGuard.markClipSynced(txtKey)
                clipboardItems = mirror.addClipboardItem(text = text, pinned = false)
                if (isFreshForStrip) {
                    val latest = clipboardItems.firstOrNull { !it.isImage && it.text.startsWith(text.take(200)) }
                    activeFreshClipKey = txtKey
                    freshClipboardItem = latest
                    val smartChips = ClipboardSmartExtractor.extractSmartChips(text, fieldType)
                    freshClipboardSmartChips = smartChips
                    val (chipLabel, pastePayload) = ClipboardSmartExtractor.buildFreshBarChip(text)
                    freshClipboardChip = chipLabel
                    freshClipboardPastePayload = pastePayload
                }
            }
        } catch (_: Exception) {
        }
    }

    // --- Rich Media Sending via FileProvider + grantUriPermission + InputConnectionCompat.commitContent ---

    private fun sendRichMediaFile(file: File, mimeType: String, label: String) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return
        if (!file.exists()) return

        val supportedMimes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val accepted = supportedMimes.any { pattern ->
            ClipDescription.compareMimeTypes(mimeType, pattern)
        }
        if (!accepted) {
            Toast.makeText(
                this,
                "Ứng dụng này không cho dán ảnh hoặc GIF ở đây.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            val contentUri = ClipboardImageStore.getContentUri(applicationContext, file)
            if (!editorInfo.packageName.isNullOrBlank()) {
                runCatching {
                    grantUriPermission(
                        editorInfo.packageName,
                        contentUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val info = InputContentInfoCompat(
                contentUri,
                ClipDescription(label, arrayOf(mimeType)),
                null
            )
            var flags = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            }
            val ok = InputConnectionCompat.commitContent(ic, editorInfo, info, flags, null)
            if (!ok) {
                Toast.makeText(this, "Ứng dụng này không nhận loại tệp này.", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Ứng dụng này không hỗ trợ gửi ảnh từ bàn phím.", Toast.LENGTH_SHORT).show()
        }
    }

    // --- Core Character, Multi-Language & Laban Key Handling ---

    private fun processVietnameseKey(state: VietnameseCompositionState, ch: Char): VietnameseCompositionState =
        VietnameseInputEngine.processKey(
            state = state,
            typedChar = ch,
            mode = InputMethodMode.fromRaw(settings.inputMethod),
            languageMode = LanguageMode.fromRaw(settings.languageMode),
            modernTonePlacement = featurePrefs.modernTonePlacement,
            autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
            telexAdvancedEnabled = featurePrefs.telexAdvancedEnabled,
            consonantShorthandEnabled = featurePrefs.consonantShorthandEnabled
        )

    /** Lấy vị trí con trỏ theo những gì vừa gõ, vì tin của ứng dụng về trễ. */
    private fun followCursor() {
        if (editorShadow.cursor < 0 || editorShadow.hasSelection) return
        currentSelStart = editorShadow.cursor
        currentSelEnd = editorShadow.cursor
        isSelectionActive = false
    }

    private fun syncShiftBooleansFromState() {
        isCapsLock = shiftState == ShiftState.CAPS_LOCK
        isShifted = shiftState.isUppercaseActive
    }

    private fun effectiveUnicodeStyle(): TextTransformTools.UnicodeStyle? {
        val style = activeUnicodeStyle ?: return null
        if (isSensitiveField || fieldType != KeyboardFieldType.NORMAL) return null
        if (activeInputTarget != ActiveInputTarget.HOST_APP) return null
        if (activeLanguage != KeyboardLanguage.VI && activeLanguage != KeyboardLanguage.EN) return null
        return style
    }

    private fun renderForEditor(text: String): String {
        if (text.isEmpty()) return text
        val style = effectiveUnicodeStyle() ?: return text
        return TextTransformTools.styleUnicode(text, style)
    }

    private fun handleSelectUnicodeStyle(style: TextTransformTools.UnicodeStyle?) {
        val ic = currentInputConnection
        if (composingWord.isNotEmpty()) {
            commitComposingRaw()
        }
        activeUnicodeStyle = style
        if (style != null) {
            if (ic != null && !isSensitiveField && fieldType == KeyboardFieldType.NORMAL) {
                val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
                if (selected.isNotEmpty()) {
                    val transformed = TextTransformTools.styleUnicode(selected, style)
                    pushUndo(selected, label = "Kiểu chữ")
                    ic.commitText(transformed, 1)
                    isSelectionActive = false
                }
            }
            if (panelMode == KeyboardPanelMode.EMOJI) {
                panelMode = KeyboardPanelMode.NONE
                activeInputTarget = ActiveInputTarget.HOST_APP
            }
        }
    }

    internal fun handleCharKeyWithOffset(rawChar: Char, normDx: Float, normDy: Float) {
        val isPrivacyOrTech = isPrivacyActive() ||
            fieldType != KeyboardFieldType.NORMAL ||
            activeInputTarget != ActiveInputTarget.HOST_APP ||
            editorQuirks.isTypeNullRawKeyMode
        val lang = if (activeLanguage == KeyboardLanguage.EN) {
            LanguageMode.EN
        } else {
            LanguageMode.fromRaw(settings.languageMode)
        }
        if ((activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN) &&
            AdaptiveTouchEngine.shouldTreatAsAccidentalSpaceEdge(
                tappedChar = rawChar,
                normDy = normDy,
                composingWord = composingWord,
                languageMode = lang,
                learnedWords = learnedWords,
                isPrivacyOrTechnical = isPrivacyOrTech
            )
        ) {
            handleSpace()
            return
        }
        val resolvedChar = if (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN) {
            AdaptiveTouchEngine.resolveEdgeTap(
                tappedChar = rawChar,
                normDx = normDx,
                normDy = normDy,
                composingWord = composingWord,
                languageMode = lang,
                spatialModel = spatialModel,
                learnedWords = learnedWords,
                isPrivacyOrTechnical = isPrivacyOrTech,
                telexActive = activeLanguage == KeyboardLanguage.VI &&
                    InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.TELEX
            )
        } else {
            rawChar
        }
        touchHabitTracker.onCharTapped(
            ch = resolvedChar,
            normDx = normDx,
            normDy = normDy,
            nowMs = SystemClock.uptimeMillis(),
            spatialModel = spatialModel,
            allowLearn = !isPrivacyOrTech
        )
        handleCharKey(resolvedChar)
    }

    internal fun handleCharKey(rawChar: Char, keepCase: Boolean = false) {
        followCursor()
        lastDeletedWordUndo = null
        resetLongDeleteQuickUndo()
        lastAutoCorrectionPair = null
        lastAutoSpaceInserted = false
        phantomSpace.clear()
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()
        clearFreshClipboardBar()
        inlineSuggestionViews = emptyList()

        // Route cleanly into unified InternalBufferEditor for Translate & AI Custom Prompt
        // (ZERO broken BasicTextField inside IME window!)
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            handleTranslateChar(rawChar, keepCase)
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            handleAiPromptChar(rawChar, keepCase)
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            handleClipboardEditChar(rawChar, keepCase)
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            handleEmojiSearchChar(rawChar, keepCase)
            return
        }

        val ic = currentInputConnection ?: return

        // TYPE_NULL / Terminal / Game raw KeyEvent fallback
        if (editorQuirks.isTypeNullRawKeyMode) {
            val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
            InputConnectionQuirks.sendRawCharFallback(ic, ch)
            shiftState = ShiftStateMachine.onCharTyped(shiftState)
            syncShiftBooleansFromState()
            isToolbarPinned = false
            return
        }

        // Bypass Telex/VNI in sensitive, Email, or URL fields so addresses never get Vietnamese accents!
        if (isSensitiveField || fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) {
            val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
            ic.commitText(ch.toString(), 1)
            appendLocalTail(ch.toString())
            shiftState = ShiftStateMachine.onCharTyped(shiftState)
            syncShiftBooleansFromState()
            isToolbarPinned = false
            scheduleSuggestionsRefresh()
            return
        }

        when (activeLanguage) {
            KeyboardLanguage.VI -> {
                val ch = when {
                    keepCase -> rawChar
                    isShifted || isCapsLock -> rawChar.uppercaseChar()
                    else -> rawChar.lowercaseChar()
                }
                if (composingWord.isEmpty()) {
                    val contextTail = if (localTypedTail.isNotEmpty() || currentSelStart <= 0) {
                        localTypedTail
                    } else {
                        peekLocalBeforeCursor(ic, 32).also { if (it.isNotEmpty()) localTypedTail = it }
                    }
                    if (KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext(contextTail)) {
                        ic.commitText(ch.toString(), 1)
                        appendLocalTail(ch.toString())
                        shiftState = ShiftStateMachine.onCharTyped(shiftState)
                        syncShiftBooleansFromState()
                        isToolbarPinned = false
                        scheduleSuggestionsRefresh()
                        return
                    }
                }
                val prevWord = composingWord
                viState = processVietnameseKey(viState, ch)
                composingWord = TypingAssists.shownWord(viState.displayText, viState.rawKeys, keepRawWords)
                updateActiveWordInEditor(ic, prevWord, composingWord, typed = ch.toString())
                replaceLocalTail(prevWord, composingWord)
            }

            KeyboardLanguage.KO -> {
                val prevWord = composingWord
                composingWord = Hangul2BeolsikEngine.processJamo(composingWord, rawChar)
                isMinimalDeltaWordActive = false
                val expectedEnd = if (currentSelEnd >= 0) (currentSelEnd - prevWord.length + composingWord.length).coerceAtLeast(0) else -1
                cursorSyncGuard.onBeforeImeEdit(composingWord, expectedEnd)
                ic.setComposingText(composingWord, 1)
                cursorSyncGuard.onAfterImeEdit()
            }

            KeyboardLanguage.JA -> {
                val prevWord = composingWord
                composingWord = JapaneseRomajiEngine.processChar(
                    currentWord = composingWord,
                    typedChar = rawChar,
                    katakanaMode = featurePrefs.katakanaMode
                )
                isMinimalDeltaWordActive = false
                val expectedEnd = if (currentSelEnd >= 0) (currentSelEnd - prevWord.length + composingWord.length).coerceAtLeast(0) else -1
                cursorSyncGuard.onBeforeImeEdit(composingWord, expectedEnd)
                ic.setComposingText(composingWord, 1)
                cursorSyncGuard.onAfterImeEdit()
            }

            KeyboardLanguage.ZH -> {
                val prevWord = composingWord
                composingWord += rawChar.lowercaseChar()
                isMinimalDeltaWordActive = false
                val expectedEnd = if (currentSelEnd >= 0) (currentSelEnd - prevWord.length + composingWord.length).coerceAtLeast(0) else -1
                cursorSyncGuard.onBeforeImeEdit(composingWord, expectedEnd)
                ic.setComposingText(composingWord, 1)
                cursorSyncGuard.onAfterImeEdit()
            }

            KeyboardLanguage.TH -> {
                val prevWord = composingWord
                composingWord = com.example.engine.ThaiInputEngine.processChar(composingWord, rawChar)
                if (composingWord != prevWord) {
                    updateActiveWordInEditor(ic, prevWord, composingWord, typed = rawChar.toString())
                }
            }

            else -> {
                val ch = if (isShifted || isCapsLock) {
                    rawChar.uppercaseChar()
                } else {
                    rawChar.lowercaseChar()
                }
                val prevWord = composingWord
                composingWord += ch
                updateActiveWordInEditor(ic, prevWord, composingWord, typed = ch.toString())
            }
        }

        shiftState = ShiftStateMachine.onCharTyped(shiftState)
        syncShiftBooleansFromState()
        isToolbarPinned = false
        scheduleSuggestionsRefresh()
    }

    /**
     * Laban Key Quick Accent Bar: 1-tap diacritic/tone application directly onto the active word.
     */
    private fun handleDirectAccent(accentCode: Char) {
        val ic = currentInputConnection ?: return
        if (composingWord.isEmpty() || activeLanguage != KeyboardLanguage.VI || isSensitiveField) return
        val updated = VietnameseInputEngine.applyDirectAccent(
            word = composingWord,
            accentKey = accentCode,
            modernTonePlacement = featurePrefs.modernTonePlacement
        )
        if (updated != composingWord) {
            val prevWord = composingWord
            viState = viState.copy(displayText = updated)
            composingWord = updated
            updateActiveWordInEditor(ic, prevWord, composingWord)
            scheduleSuggestionsRefresh()
        }
    }


    private fun handleTranslateChar(rawChar: Char, keepCase: Boolean) {
        translateBuffer = InternalBufferEditor.typeChar(
            state = translateBuffer,
            rawChar = rawChar,
            uppercase = if (keepCase) rawChar.isUpperCase() else isShifted || isCapsLock,
            isVietnamese = activeLanguage == KeyboardLanguage.VI,
            inputMethod = InputMethodMode.fromRaw(settings.inputMethod),
            languageMode = LanguageMode.fromRaw(settings.languageMode),
            modernTone = featurePrefs.modernTonePlacement,
            autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
            telexAdvanced = featurePrefs.telexAdvancedEnabled
        )
        inlineTranslateState = inlineTranslateState.copy(
            inputText = translateBuffer.committedText,
            composingWord = translateBuffer.composingWord
        )
        shiftState = ShiftStateMachine.onCharTyped(shiftState)
        syncShiftBooleansFromState()
        triggerInlineTranslateDebounced()
    }

    private fun handleAiPromptChar(rawChar: Char, keepCase: Boolean) {
        aiPromptBuffer = InternalBufferEditor.typeChar(
            state = aiPromptBuffer,
            rawChar = rawChar,
            uppercase = if (keepCase) rawChar.isUpperCase() else isShifted || isCapsLock,
            isVietnamese = activeLanguage == KeyboardLanguage.VI,
            inputMethod = InputMethodMode.fromRaw(settings.inputMethod),
            languageMode = LanguageMode.fromRaw(settings.languageMode),
            modernTone = featurePrefs.modernTonePlacement,
            autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
            telexAdvanced = featurePrefs.telexAdvancedEnabled
        )
        shiftState = ShiftStateMachine.onCharTyped(shiftState)
        syncShiftBooleansFromState()
    }

    private fun handleClipboardEditChar(rawChar: Char, keepCase: Boolean) {
        clipboardEditBuffer = InternalBufferEditor.typeChar(
            state = clipboardEditBuffer,
            rawChar = rawChar,
            uppercase = if (keepCase) rawChar.isUpperCase() else isShifted || isCapsLock,
            isVietnamese = activeLanguage == KeyboardLanguage.VI,
            inputMethod = InputMethodMode.fromRaw(settings.inputMethod),
            languageMode = LanguageMode.fromRaw(settings.languageMode),
            modernTone = featurePrefs.modernTonePlacement,
            autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
            telexAdvanced = featurePrefs.telexAdvancedEnabled
        )
        shiftState = ShiftStateMachine.onCharTyped(shiftState)
        syncShiftBooleansFromState()
    }

    private fun handleEmojiSearchChar(rawChar: Char, keepCase: Boolean) {
        emojiSearchBuffer = InternalBufferEditor.typeChar(
            state = emojiSearchBuffer,
            rawChar = rawChar,
            uppercase = if (keepCase) rawChar.isUpperCase() else isShifted || isCapsLock,
            isVietnamese = activeLanguage == KeyboardLanguage.VI,
            inputMethod = InputMethodMode.fromRaw(settings.inputMethod),
            languageMode = LanguageMode.fromRaw(settings.languageMode),
            modernTone = featurePrefs.modernTonePlacement,
            autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
            telexAdvanced = featurePrefs.telexAdvancedEnabled
        )
        shiftState = ShiftStateMachine.onCharTyped(shiftState)
        syncShiftBooleansFromState()
    }

    /**
     * ROCK-SOLID GBOARD BACKSPACE PIPELINE:
     * 1. Unified InternalBufferEditor routing for Translate & AI Prompt.
     * 2. Active selection -> deletes entire selection in 1 tap.
     * 3. Active composing word -> atomic batch edit with CursorSyncGuard.
     * 4. 1-Tap Undo Auto-Correct (records Never-Fight suppression) & Glide Word-Delete.
     * 5. Unicode Grapheme-safe deleteSurroundingTextInCodePoints + Composing Buffer Recovery when
     *    backspacing trailing space back into a Vietnamese word!
     */
    internal fun handleBackspace(isRepeat: Boolean = false) {
        followCursor()
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            translateBuffer = InternalBufferEditor.backspace(
                state = translateBuffer,
                isVietnamese = activeLanguage == KeyboardLanguage.VI
            )
            inlineTranslateState = inlineTranslateState.copy(
                inputText = translateBuffer.committedText,
                composingWord = translateBuffer.composingWord
            )
            triggerInlineTranslateDebounced()
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            aiPromptBuffer = InternalBufferEditor.backspace(
                state = aiPromptBuffer,
                isVietnamese = activeLanguage == KeyboardLanguage.VI
            )
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            clipboardEditBuffer = InternalBufferEditor.backspace(
                state = clipboardEditBuffer,
                isVietnamese = activeLanguage == KeyboardLanguage.VI
            )
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            emojiSearchBuffer = InternalBufferEditor.backspace(
                state = emojiSearchBuffer,
                isVietnamese = activeLanguage == KeyboardLanguage.VI
            )
            return
        }

        val ic = currentInputConnection ?: return
        if (!isRepeat) {
            touchHabitTracker.onBackspace(SystemClock.uptimeMillis())
        }


        // 1. Check active selection FIRST — skip blocking Binder getSelectedText() when no selection is tracked!
        val hasTrackedSelection = isSelectionActive ||
            hasEditorSelection ||
            editorShadow.hasSelection ||
            (currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd)
        val selected = if (hasTrackedSelection) {
            runCatching { ic.getSelectedText(0)?.toString() }.getOrNull()
        } else {
            null
        }
        if (!selected.isNullOrEmpty() || hasTrackedSelection) {
            if (!selected.isNullOrEmpty()) {
                pushUndo(selected, label = "Xóa chọn")
                lastDeletedWordUndo = selected.takeUnless { isSensitiveField }
                recordLongDeleteText(selected)
            }
            resetAllComposingStates()
            lastAutoCorrectionPair = null
            lastAutoSpaceInserted = false
            lastGlidedWordLength = 0
            lastGlidedWordText = null
            lastGlidedCandidates = emptyList()
            ic.finishComposingText()
            if (!selected.isNullOrEmpty()) {
                val replaced = ic.commitText("", 1)
                if (!replaced) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
            } else {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            }
            isSelectionActive = false
            if (currentSelStart >= 0 && currentSelEnd >= 0) {
                val collapsed = minOf(currentSelStart, currentSelEnd)
                currentSelStart = collapsed
                currentSelEnd = collapsed
            }
            updateAutoCapitalization()
            if (!isRepeat) refreshSuggestions()
            return
        }

        // 2. Active composing word backspace (batched, Minimal-Delta or Composing Span, zero desync!)
        if (composingWord.isNotEmpty()) {
            val prevWord = composingWord
            when (activeLanguage) {
                KeyboardLanguage.VI -> {
                    viState = TypingAssists.backspace(viState.rawKeys, composingWord) { raw ->
                        raw.fold(VietnameseCompositionState()) { state, ch -> processVietnameseKey(state, ch) }
                    }
                    composingWord = TypingAssists.shownWord(viState.displayText, viState.rawKeys, keepRawWords)
                }
                KeyboardLanguage.KO -> {
                    composingWord = Hangul2BeolsikEngine.processBackspace(composingWord)
                }
                KeyboardLanguage.JA -> {
                    composingWord = dropLastCodePoint(composingWord)
                }
                KeyboardLanguage.ZH -> {
                    composingWord = dropLastCodePoint(composingWord)
                }
                else -> {
                    composingWord = dropLastCodePoint(composingWord)
                }
            }
            if (!updateActiveWordInEditor(ic, prevWord, composingWord)) {
                // Chữ trước con trỏ đã khác: xóa đúng một ký tự đang có ở đó.
                val before = getTextBeforeCursorCompat(ic, 24)
                if (before.isEmpty() || !InputConnectionQuirks.deletePreviousGraphemeSafe(ic, before)) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
                rebuildComposingFromEditor(ic)
            }
            if (composingWord.isEmpty()) {
                isMinimalDeltaWordActive = false
            }
            if (!isRepeat) scheduleSuggestionsRefresh()
            return
        }

        // 2b. Gboard Smart Glide Word-Delete: 1-tap Backspace immediately after Glide deletes the whole glided word!
        if (!isRepeat && lastGlidedWordLength > 0 && lastGlidedWordText != null) {
            val expectedLen = lastGlidedWordLength
            val glidedCopy = lastGlidedWordText.orEmpty()
            val beforeGlided = getTextBeforeCursorCompat(ic, expectedLen + 2)
            lastGlidedWordLength = 0
            lastGlidedWordText = null
            lastGlidedCandidates = emptyList()
            if (beforeGlided.endsWith(glidedCopy)) {
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(glidedCopy.length, 0)
                }
                pushUndo(glidedCopy, label = "Lướt chữ")
                lastDeletedWordUndo = glidedCopy.trim().takeUnless { isSensitiveField }
                recordLongDeleteText(glidedCopy)
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        // 3. Undo Auto-Correct on single-tap Backspace (Gboard "Never Fight the User" behavior)
        val autoFix = lastAutoCorrectionPair
        if (!isRepeat && autoFix != null &&
            (featurePrefs.undoAutoCorrectOnBackspace || shortcuts.any { it.expansion == autoFix.second })
        ) {
            val (rawTyped, correctedOut) = autoFix
            val expectedSuffix = "$correctedOut "
            val before = getTextBeforeCursorCompat(ic, expectedSuffix.length + 2)
            if (before.endsWith(expectedSuffix)) {
                lastAutoCorrectionPair = null
                recentlySuppressedWords.add(rawTyped.lowercase(Locale.ROOT))
                if (recentlySuppressedWords.size > 40) {
                    recentlySuppressedWords.remove(recentlySuppressedWords.first())
                }
                personalLearning.demoteSuggestion(correctedOut)
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(expectedSuffix.length, 0)
                    ic.commitText("$rawTyped ", 1)
                }
                refreshSuggestions()
                return
            }
            lastAutoCorrectionPair = null
        }

        // 4. 4-Stage Grapheme-Safe Deletion + Hold-to-Word Escalation (>650ms)
        // All contiguous deletions (hold OR rapid manual taps) coalesce into ONE EditCommand.Delete!
        val nowMs = SystemClock.uptimeMillis()
        if (!isRepeat) {
            backspaceHoldStartMs = 0L
        } else if (backspaceHoldStartMs == 0L) {
            backspaceHoldStartMs = nowMs
        }
        val escalatedToWordDelete = isRepeat &&
            backspaceHoldStartMs > 0L &&
            (nowMs - backspaceHoldStartMs) >= 650L &&
            !editorQuirks.isTypeNullRawKeyMode

        lastAutoSpaceInserted = false
        phantomSpace.clear()

        if (escalatedToWordDelete) {
            val beforeLong = getTextBeforeCursorCompat(ic, 96)
            if (beforeLong.isEmpty()) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            } else {
                var idx = beforeLong.length
                while (idx > 0 && beforeLong[idx - 1].isWhitespace()) idx--
                while (idx > 0 && !beforeLong[idx - 1].isWhitespace()) idx--
                if (idx == 0 && Character.isLowSurrogate(beforeLong[0])) idx = 1
                val delLen = (beforeLong.length - idx).coerceAtLeast(1)
                val removedChunk = beforeLong.substring(beforeLong.length - delLen)
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(delLen, 0)
                }
                if (!isPrivacyActive()) {
                    editHistory.recordDeletedPiece(
                        piece = removedChunk,
                        label = "Giữ xóa",
                        nowMs = nowMs,
                        isContinuousGesture = true,
                        forceShowBanner = true
                    )
                    syncEditHistoryUiState()
                }
            }
            return
        }

        val before = peekLocalBeforeCursor(ic, 24)
        if (before.isEmpty() || editorQuirks.isTypeNullRawKeyMode) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } else {
            val deleted = InputConnectionQuirks.deletePreviousGraphemeSafe(ic, before)
            if (!deleted) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            } else {
                val removedLen = lastGraphemeClusterLength(before).coerceAtMost(before.length)
                if (removedLen > 0 && !isPrivacyActive()) {
                    val removedPiece = before.substring(before.length - removedLen)
                    editHistory.recordDeletedPiece(
                        piece = removedPiece,
                        label = if (isRepeat) "Giữ xóa" else "Đã xóa",
                        nowMs = nowMs,
                        isContinuousGesture = isRepeat,
                        forceShowBanner = false
                    )
                    syncEditHistoryUiState()
                }
                if (!isRepeat &&
                    before.endsWith(" ") &&
                    featurePrefs.recomposeOnCursorReturn &&
                    !isSensitiveField &&
                    (isMinimalDeltaEnabledForCurrentLang() || editorQuirks.supportsComposingSpan) &&
                    (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN) &&
                    currentSelStart > 1
                ) {
                    // Re-attach the word we just backspaced into so user can edit Vietnamese accents immediately!
                    tryRecoverComposingWordAtCursorAsync(currentSelStart - 1)
                }
            }
        }

        if (!isRepeat) {
            updateAutoCapitalization()
            refreshSuggestions()
        }
    }

    private fun lastGraphemeClusterLength(text: String): Int {
        if (text.isEmpty()) return 0
        return try {
            val bi = BreakIterator.getCharacterInstance()
            bi.setText(text)
            val end = bi.last()
            val prev = bi.previous()
            if (prev != BreakIterator.DONE && end > prev) (end - prev) else 1
        } catch (_: Exception) {
            val last = text.last()
            if (Character.isLowSurrogate(last) && text.length >= 2) 2 else 1
        }
    }

    private fun handleSwipeDeletePreview(wordCount: Int) {
        val ic = currentInputConnection ?: return
        if (editorQuirks.isTypeNullRawKeyMode) return
        if (wordCount <= 0) {
            if (swipeDeletePreviewActive && swipeDeleteAnchorPos >= 0) {
                runCatching { ic.setSelection(swipeDeleteAnchorPos, swipeDeleteAnchorPos) }
            }
            swipeDeletePreviewActive = false
            swipeDeleteAnchorPos = -1
            return
        }
        if (!swipeDeletePreviewActive) {
            commitComposingRaw()
            swipeDeleteAnchorPos = if (currentSelEnd >= 0) currentSelEnd else -1
        }
        val anchor = swipeDeleteAnchorPos
        if (anchor <= 0) return
        val before = getTextBeforeCursorCompat(ic, 240)
        // If a preview selection is already active, reconstruct full text up to anchor
        val selected = if (swipeDeletePreviewActive) runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty() else ""
        val textBeforeAnchor = before + selected
        val range = KeyboardGesturesAndShield.swipeDeletePreviewRange(textBeforeAnchor, wordCount, anchor)
        if (range != null && !range.isEmpty()) {
            val selEnd = (range.last + 1).coerceAtMost(anchor)
            if (range.first < selEnd) {
                swipeDeletePreviewActive = true
                runCatching { ic.setSelection(range.first, selEnd) }
            }
        }
    }

    private fun handleDeleteWords(wordCount: Int) {
        val ic = currentInputConnection ?: return
        if (wordCount <= 0) return

        // If live swipe-delete selection is active, commit-delete the exact highlighted words cleanly!
        if (swipeDeletePreviewActive) {
            val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
            swipeDeletePreviewActive = false
            swipeDeleteAnchorPos = -1
            if (selected.isNotEmpty()) {
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.commitText("", 1)
                }
                pushUndo(selected)
                lastDeletedWordUndo = selected.takeUnless { isSensitiveField }
                recordLongDeleteText(selected)
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        val removed = StringBuilder()
        var remaining = wordCount

        InputConnectionQuirks.runBatchEdit(ic) {
            if (composingWord.isNotEmpty()) {
                val activeLen = composingWord.length
                val wasDelta = isMinimalDeltaWordActive
                removed.append(composingWord)
                resetAllComposingStates()
                if (wasDelta) {
                    ic.deleteSurroundingText(activeLen, 0)
                } else {
                    ic.setComposingText("", 1)
                    ic.finishComposingText()
                }
                remaining--
            }

            if (remaining > 0) {
                val before = getTextBeforeCursorCompat(ic, 160)
                if (before.isNotEmpty()) {
                    var idx = before.length
                    while (remaining > 0 && idx > 0) {
                        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
                        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
                        remaining--
                    }
                    // Never split a UTF-16 surrogate pair at the 160-char read boundary
                    if (idx == 0 && before.isNotEmpty() && Character.isLowSurrogate(before[0])) {
                        idx = 1
                    }
                    val deleteLen = before.length - idx
                    if (deleteLen > 0) {
                        val deletedText = before.substring(idx)
                        ic.deleteSurroundingText(deleteLen, 0)
                        removed.insert(0, deletedText)
                    }
                }
            }
        }

        val totalDeleted = removed.toString()
        if (totalDeleted.isNotEmpty() && !isPrivacyActive()) {
            editHistory.recordAtomicDelete(
                deletedText = totalDeleted,
                label = "Vuốt xóa",
                nowMs = SystemClock.uptimeMillis()
            )
            syncEditHistoryUiState()
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    internal fun handleSpace() {
        followCursor()
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            translateBuffer = InternalBufferEditor.typeSpace(translateBuffer)
            inlineTranslateState = inlineTranslateState.copy(
                inputText = translateBuffer.committedText,
                composingWord = translateBuffer.composingWord
            )
            triggerInlineTranslateDebounced()
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            aiPromptBuffer = InternalBufferEditor.typeSpace(aiPromptBuffer)
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            clipboardEditBuffer = InternalBufferEditor.typeSpace(clipboardEditBuffer)
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            emojiSearchBuffer = InternalBufferEditor.typeSpace(emojiSearchBuffer)
            return
        }

        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        resetLongDeleteQuickUndo()
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()
        val now = SystemClock.uptimeMillis()


        // Chinese Pinyin: Space commits the top Hanzi candidate!
        if (activeLanguage == KeyboardLanguage.ZH && composingWord.isNotEmpty()) {
            val top = ChinesePinyinEngine.getCandidates(composingWord).firstOrNull() ?: composingWord
            ic.commitText(top, 1)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }

        // Japanese Romaji: Space commits Kana
        if (activeLanguage == KeyboardLanguage.JA && composingWord.isNotEmpty()) {
            val out = JapaneseRomajiEngine.flushTrailingN(composingWord, featurePrefs.katakanaMode)
            ic.commitText(out, 1)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }

        // Korean Hangul: finalize composing syllable + space
        if (activeLanguage == KeyboardLanguage.KO && composingWord.isNotEmpty()) {
            ic.commitText("$composingWord ", 1)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }

        if (composingWord.isNotEmpty() && !isSensitiveField) {
            val rawWord = composingWord
            val lang = LanguageMode.fromRaw(settings.languageMode)
            var out = if (activeLanguage == KeyboardLanguage.VI && featurePrefs.consonantShorthandEnabled) {
                VietnameseInputEngine.expandFinalConsonantShorthand(rawWord)
            } else {
                rawWord
            }
            var suggestionAlts = emptyList<String>()
            val keptRaw = rawWord.lowercase(Locale.ROOT) in keepRawWords
            if (keptRaw) out = rawWord
            val prevWord = lastCommittedWordForBigram
            val isStart = shiftState == ShiftState.AUTO_SHIFT
            val cachedDecode = speculativeDecodeCache.get(
                typedWord = out,
                previousWord = prevWord.ifEmpty { null },
                languageMode = lang,
                autocorrectLevel = featurePrefs.autocorrectLevel,
                splitMissingSpace = featurePrefs.splitMissingSpaceEnabled,
                isStartOfSentence = isStart
            )
            val dynamicMacro = resolveDynamicDateMacro(out)
            if (dynamicMacro != null) {
                out = dynamicMacro
                lastAutoCorrectionPair = rawWord to out
            } else {
                val sc = VietnameseInputEngine.findMatchingShortcut(out, shortcuts)
                if (sc != null) {
                    out = sc.expansion
                    lastAutoCorrectionPair = rawWord to out
                } else if (!keptRaw && !isExamSuggestionsHidden() && settings.autoSpellCheck && featurePrefs.autocorrectLevel >= 2) {
                    val decoded = cachedDecode?.decoded ?: OnDeviceDecoderEngine.decode(
                        typedWord = out,
                        previousWord = prevWord.ifEmpty { null },
                        languageMode = lang,
                        autocorrectLevel = featurePrefs.autocorrectLevel,
                        splitMissingSpace = featurePrefs.splitMissingSpaceEnabled,
                        isStartOfSentence = isStart,
                        learnedWords = learnedWords,
                        blockedSuggestions = blockedSuggestions,
                        recentlySuppressedWords = recentlySuppressedWords,
                        spatialModel = spatialModel
                    )
                    val topAuto = decoded.firstOrNull { it.isAutocorrect }
                    val fixed = topAuto?.word ?: if (featurePrefs.autocorrectLevel >= 3) {
                        if (cachedDecode != null) cachedDecode.fallbackAutoFix else VietnameseInputEngine.suggestAutoCorrection(out, lang)
                    } else {
                        null
                    }
                    if (fixed != null && fixed != out &&
                        !OnDeviceDecoderEngine.shouldSuppressAutocorrect(
                            out,
                            isStart,
                            recentlySuppressedWords
                        )
                    ) {
                        out = fixed
                        lastAutoCorrectionPair = rawWord to out
                        suggestionAlts = listOf(rawWord) + decoded.map { it.word }
                    }
                }
            }

            // Retroactive Post-Correction on the previous word using newly typed context!
            val postFix = if (!isExamSuggestionsHidden() && featurePrefs.postCorrectionEnabled && featurePrefs.autocorrectLevel >= 2 && prevWord.isNotEmpty()) {
                if (cachedDecode != null && out == cachedDecode.key.typedWord) {
                    cachedDecode.postFixForPrevWord
                } else {
                    OnDeviceDecoderEngine.checkPostCorrection(prevWord, out)
                }
            } else {
                null
            }

            val renderedRaw = renderForEditor(rawWord)
            val renderedOut = renderForEditor(out)
            val renderedPrev = renderForEditor(prevWord)
            val renderedPostFix = postFix?.let { renderForEditor(it) }
            val verifyTailOnCommit = !hostLagBreaker.isHostLagging && !isEditorTailFresh()
            val expectedSpaceEnd = if (currentSelEnd >= 0) {
                (currentSelEnd - renderedRaw.length + renderedOut.length + 1).coerceAtLeast(0)
            } else {
                -1
            }
            cursorSyncGuard.onBeforeImeEdit("", expectedCursorEnd = expectedSpaceEnd)
            InputConnectionQuirks.runBatchEdit(ic) {
                if (renderedPostFix != null) {
                    val beforeCtx = peekLocalBeforeCursor(ic, renderedPrev.length + renderedRaw.length + 4)
                    val targetSeq = "$renderedPrev $renderedRaw"
                    if (beforeCtx.endsWith(targetSeq)) {
                        if (!isMinimalDeltaWordActive) ic.finishComposingText()
                        ic.deleteSurroundingText(targetSeq.length, 0)
                        ic.commitText("$renderedPostFix $renderedOut ", 1)
                    } else if (isMinimalDeltaWordActive) {
                        if (renderedOut != renderedRaw) {
                            if (!MinimalDeltaCommit.applyAtomicDelta(ic, renderedRaw, renderedOut, verifyTail = verifyTailOnCommit)) lastAutoCorrectionPair = null
                        }
                        ic.commitText(" ", 1)
                    } else {
                        InputConnectionQuirks.commitTextWithSuggestions(
                            ic = ic,
                            text = renderedOut,
                            alternatives = suggestionAlts.map { renderForEditor(it) },
                            allowSpan = editorQuirks.supportsComposingSpan && suggestionAlts.isNotEmpty()
                        )
                        ic.commitText(" ", 1)
                    }
                } else if (isMinimalDeltaWordActive) {
                    if (renderedOut != renderedRaw) {
                        // Không khớp thì giữ nguyên chữ đang có, dấu cách vẫn được gõ.
                        if (!MinimalDeltaCommit.applyAtomicDelta(ic, renderedRaw, renderedOut, verifyTail = verifyTailOnCommit)) lastAutoCorrectionPair = null
                    }
                    ic.commitText(" ", 1)
                } else {
                    InputConnectionQuirks.commitTextWithSuggestions(
                        ic = ic,
                        text = renderedOut,
                        alternatives = suggestionAlts.map { renderForEditor(it) },
                        allowSpan = editorQuirks.supportsComposingSpan && suggestionAlts.isNotEmpty()
                    )
                    ic.commitText(" ", 1)
                }
            }
            cursorSyncGuard.onAfterImeEdit()

            speculativeDecodeCache.invalidate()
            recordLearnedAndBigram(out)
            resetAllComposingStates()
            lastAutoSpaceInserted = true
            phantomSpace.markPhantomSpaceInserted()
            lastSpaceTimestampMs = now
        } else {
            // Double-space -> ". " (Gboard standard, skipped in Email/URI/Number/Password & after decimal digits!)
            val before = peekLocalBeforeCursor(ic, 4)
            val prevChar = if (before.length >= 2) before[before.length - 2] else ' '
            if (featurePrefs.doubleSpacePeriod &&
                !isSensitiveField &&
                fieldType == KeyboardFieldType.NORMAL &&
                (now - lastSpaceTimestampMs) in 40L..420L &&
                before.length >= 2 &&
                before.endsWith(" ") &&
                prevChar.isLetter()
            ) {
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                }
                lastSpaceTimestampMs = 0L
                lastAutoSpaceInserted = true
                phantomSpace.markPhantomSpaceInserted()
                if (featurePrefs.autoCapitalization) {
                    shiftState = ShiftState.AUTO_SHIFT
                    syncShiftBooleansFromState()
                }
            } else {
                ic.commitText(" ", 1)
                lastSpaceTimestampMs = now
                lastAutoSpaceInserted = false
                phantomSpace.clear()
            }
        }

        if (isSymbolsLayer && featurePrefs.autoReturnFromSymbols) {
            isSymbolsLayer = false
        }
        refreshSuggestions()
    }

    internal fun handlePunctuation(symbol: String) {
        followCursor()
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            translateBuffer = InternalBufferEditor.typePunctuation(translateBuffer, symbol)
            inlineTranslateState = inlineTranslateState.copy(
                inputText = translateBuffer.committedText,
                composingWord = translateBuffer.composingWord
            )
            triggerInlineTranslateDebounced()
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            aiPromptBuffer = InternalBufferEditor.typePunctuation(aiPromptBuffer, symbol)
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            clipboardEditBuffer = InternalBufferEditor.typePunctuation(clipboardEditBuffer, symbol)
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            emojiSearchBuffer = InternalBufferEditor.typePunctuation(emojiSearchBuffer, symbol)
            return
        }

        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        lastAutoCorrectionPair = null
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()

        // Gboard Auto-Brackets Wrap: when text is selected and user taps (, [, {, ", ', « -> wrap selection!
        if (isSelectionActive && symbol.length == 1) {
            val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
            if (selected.isNotEmpty()) {
                val wrapped = VietnameseInputEngine.wrapWithBrackets(selected, symbol[0])
                if (wrapped != null) {
                    pushUndo(selected, label = "Bọc ngoặc")
                    ic.commitText(wrapped, 1)
                    isSelectionActive = false
                    refreshSuggestions()
                    return
                }
            }
        }

        // Keep apostrophe inside active composing word for ZH syllable separator (xi'an),
        // JA n' -> ん, FR elisions (c'est, j'ai), and EN contractions (don't, I'm).
        if (symbol == "'" && composingWord.isNotEmpty() && !isSensitiveField &&
            (activeLanguage == KeyboardLanguage.ZH ||
                activeLanguage == KeyboardLanguage.JA ||
                activeLanguage == KeyboardLanguage.FR ||
                activeLanguage == KeyboardLanguage.EN)
        ) {
            handleCharKey('\'', keepCase = true)
            return
        }

        if (composingWord.isNotEmpty()) {
            val expandedBase = if (activeLanguage == KeyboardLanguage.VI && featurePrefs.consonantShorthandEnabled) {
                VietnameseInputEngine.expandFinalConsonantShorthand(composingWord)
            } else {
                composingWord
            }
            val finalWord = when {
                activeLanguage == KeyboardLanguage.ZH ->
                    ChinesePinyinEngine.getCandidates(composingWord).firstOrNull() ?: composingWord
                activeLanguage == KeyboardLanguage.JA ->
                    JapaneseRomajiEngine.flushTrailingN(composingWord, featurePrefs.katakanaMode)
                !isSensitiveField && VietnameseInputEngine.shouldStripPrecedingSpace(symbol) -> {
                    val lang = if (activeLanguage == KeyboardLanguage.EN) {
                        LanguageMode.EN
                    } else {
                        LanguageMode.fromRaw(settings.languageMode)
                    }
                    val dyn = resolveDynamicDateMacro(expandedBase)
                    val sc = if (dyn == null) VietnameseInputEngine.findMatchingShortcut(expandedBase, shortcuts) else null
                    val resolved = dyn ?: sc?.expansion ?: if (!isExamSuggestionsHidden() && settings.autoSpellCheck && featurePrefs.autocorrectLevel >= 2) {
                        val isStart = shiftState == ShiftState.AUTO_SHIFT
                        val cachedDecode = speculativeDecodeCache.get(
                            typedWord = expandedBase,
                            previousWord = lastCommittedWordForBigram.ifEmpty { null },
                            languageMode = lang,
                            autocorrectLevel = featurePrefs.autocorrectLevel,
                            splitMissingSpace = featurePrefs.splitMissingSpaceEnabled,
                            isStartOfSentence = isStart
                        )
                        val decoded = cachedDecode?.decoded ?: OnDeviceDecoderEngine.decode(
                            typedWord = expandedBase,
                            previousWord = lastCommittedWordForBigram.ifEmpty { null },
                            languageMode = lang,
                            autocorrectLevel = featurePrefs.autocorrectLevel,
                            splitMissingSpace = featurePrefs.splitMissingSpaceEnabled,
                            isStartOfSentence = isStart,
                            learnedWords = learnedWords,
                            blockedSuggestions = blockedSuggestions,
                            recentlySuppressedWords = recentlySuppressedWords,
                            spatialModel = spatialModel
                        )
                        val autoCandidate = decoded.firstOrNull { it.isAutocorrect }?.word
                            ?: if (featurePrefs.autocorrectLevel >= 3) {
                                if (cachedDecode != null) cachedDecode.fallbackAutoFix else VietnameseInputEngine.suggestAutoCorrection(expandedBase, lang)
                            } else {
                                null
                            }
                        autoCandidate ?: expandedBase
                    } else {
                        expandedBase
                    }
                    recordLearnedAndBigram(resolved)
                    resolved
                }
                else -> expandedBase
            }
            val addTrailingSpace = featurePrefs.smartPunctuationSpacing &&
                VietnameseInputEngine.shouldStripPrecedingSpace(symbol) &&
                fieldType == KeyboardFieldType.NORMAL
            val renderedComposing = renderForEditor(composingWord)
            val renderedFinal = renderForEditor(finalWord)
            val verifyTailOnPunct = !hostLagBreaker.isHostLagging && !isEditorTailFresh()
            if (isMinimalDeltaWordActive) {
                InputConnectionQuirks.runBatchEdit(ic) {
                    if (renderedFinal != renderedComposing) {
                        MinimalDeltaCommit.applyAtomicDelta(ic, renderedComposing, renderedFinal, verifyTail = verifyTailOnPunct)
                    }
                    ic.commitText(if (addTrailingSpace) "$symbol " else symbol, 1)
                }
            } else {
                ic.commitText(if (addTrailingSpace) "$renderedFinal$symbol " else "$renderedFinal$symbol", 1)
            }
            speculativeDecodeCache.invalidate()
            resetAllComposingStates()
            lastAutoSpaceInserted = addTrailingSpace
            if (addTrailingSpace) phantomSpace.markPhantomSpaceInserted() else phantomSpace.clear()
        } else {
            // Phantom Space + Smart Punctuation Spacing: strip auto-inserted trailing space before , . ! ? ; :
            val shouldRetract = featurePrefs.smartPunctuationSpacing &&
                fieldType == KeyboardFieldType.NORMAL &&
                (lastAutoSpaceInserted || (symbol.length == 1 && phantomSpace.shouldRetractBeforePunctuation(symbol[0]))) &&
                VietnameseInputEngine.shouldStripPrecedingSpace(symbol)
            if (shouldRetract) {
                val before = peekLocalBeforeCursor(ic, 2)
                InputConnectionQuirks.runBatchEdit(ic) {
                    if (before.endsWith(" ")) {
                        ic.deleteSurroundingText(1, 0)
                    }
                    ic.commitText("$symbol ", 1)
                }
                lastAutoSpaceInserted = true
                phantomSpace.markPhantomSpaceInserted()
            } else {
                ic.commitText(symbol, 1)
                lastAutoSpaceInserted = false
                phantomSpace.clear()
            }
        }

        if (symbol == "=") {
            isToolbarPinned = false
        }
        if (featurePrefs.autoCapitalization && (symbol == "." || symbol == "!" || symbol == "?")) {
            shiftState = ShiftState.AUTO_SHIFT
            syncShiftBooleansFromState()
        }
        refreshSuggestions()
    }

    private fun handleEnter() {
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            handleInsertInlineTranslation()
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            val prompt = aiPromptBuffer.fullText.trim()
            if (prompt.isNotEmpty()) {
                aiPromptBuffer = InternalBufferEditor.clear()
                activeInputTarget = ActiveInputTarget.HOST_APP
                handleRunCustomAiEdit(prompt)
            }
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            handleSaveClipboardEdit(andPaste = false)
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            val query = emojiSearchBuffer.fullText.trim()
            if (query.isNotEmpty()) {
                when (activeExpressionTab) {
                    com.example.ui.ExpressionTab.EMOJI -> com.example.engine.EmojiCatalog.search(query).firstOrNull()?.let { handleEmojiSelected(it) }
                    com.example.ui.ExpressionTab.KAOMOJI -> com.example.engine.RichKaomojiCatalog.search(query).firstOrNull()?.let { handleTextSymbolSelected(it) }
                    com.example.ui.ExpressionTab.SYMBOLS -> com.example.engine.RichSymbolsCatalog.search(query).firstOrNull()?.let { handleTextSymbolSelected(it) }
                    else -> Unit
                }
            } else {
                activeInputTarget = ActiveInputTarget.HOST_APP
                panelMode = KeyboardPanelMode.EMOJI
            }
            return
        }
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val shouldPerformAction = rawImeActionId != EditorInfo.IME_ACTION_NONE &&
            rawImeActionId != EditorInfo.IME_ACTION_UNSPECIFIED &&
            imeAction != KeyboardImeAction.NEWLINE

        if (shouldPerformAction) {
            val handled = ic.performEditorAction(rawImeActionId)
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else if (ic is TrackedConnection) {
            ic.sendNewlineKey()
        } else {
            InputConnectionQuirks.sendRawKey(ic, KeyEvent.KEYCODE_ENTER)
        }

        if (isSymbolsLayer && featurePrefs.autoReturnFromSymbols) {
            isSymbolsLayer = false
        }
        if (featurePrefs.autoCapitalization) {
            shiftState = ShiftState.AUTO_SHIFT
            syncShiftBooleansFromState()
        }
        lastCommittedWordForBigram = ""
        refreshSuggestions()
    }

    /**
     * 4-State Gboard Shift State Machine + Selection Case Toggle:
     * - If text is selected -> cycles case (lower -> Title -> UPPER -> lower) without clearing selection!
     * - Otherwise advances OFF -> MANUAL_SHIFT -> CAPS_LOCK (double tap <= 420ms) -> OFF.
     */
    private fun handleShift() {
        val ic = currentInputConnection
        val mayHaveSelection = isSelectionActive ||
            hasEditorSelection ||
            editorShadow.hasSelection ||
            (currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd)
        val selected = if (mayHaveSelection) {
            runCatching { ic?.getSelectedText(0)?.toString() }.getOrNull()
        } else {
            null
        }
        if (ic != null && !selected.isNullOrEmpty()) {
            val cycled = ShiftStateMachine.cycleSelectionCase(selected)
            pushUndo(selected, label = "Đổi kiểu chữ")
            InputConnectionQuirks.runBatchEdit(ic) {
                ic.commitText(cycled, 1)
                if (currentSelStart >= 0 && currentSelEnd >= 0) {
                    val start = minOf(currentSelStart, currentSelEnd)
                    ic.setSelection(start, start + cycled.length)
                }
            }
            return
        }

        val now = SystemClock.uptimeMillis()
        shiftState = ShiftStateMachine.onShiftTap(shiftState, now - lastShiftTapMs)
        syncShiftBooleansFromState()
        lastShiftTapMs = now
    }

    /** Hủy Shift tạm thời (dùng khi hủy hoặc hoàn tất thao tác giữ-kéo Shift mà không kích hoạt CapsLock). */
    private fun handleCancelShift() {
        if (shiftState != ShiftState.CAPS_LOCK) {
            shiftState = ShiftState.OFF
            syncShiftBooleansFromState()
        }
    }

    private fun handleGlideWord(candidates: List<String>) {
        if (candidates.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val best = candidates.first()
        val renderedBest = renderForEditor(best)
        val before = getTextBeforeCursorCompat(ic, 2)
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        val chunk = "$sep$renderedBest "
        ic.commitText(chunk, 1)
        recordLearnedAndBigram(best)
        lastGlidedWordLength = chunk.length
        lastGlidedWordText = chunk
        lastGlidedCandidates = candidates
        lastAutoSpaceInserted = true
        if (!isCapsLock) {
            shiftState = ShiftState.OFF
            syncShiftBooleansFromState()
        }
        isToolbarPinned = false
        lastDeletedWordUndo = null
        localSuggestions = candidates
    }

    private fun handleSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        // 0. 1-tap Glide Candidate Swap right after glide
        if (composingWord.isEmpty() && lastGlidedWordText != null && word in lastGlidedCandidates) {
            val prevChunk = lastGlidedWordText.orEmpty()
            val before = getTextBeforeCursorCompat(ic, prevChunk.length + 2)
            if (before.endsWith(prevChunk)) {
                val leadingSpace = if (prevChunk.startsWith(" ")) " " else ""
                val replacement = "$leadingSpace$word "
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(prevChunk.length, 0)
                    ic.commitText(replacement, 1)
                }
                lastGlidedWordText = replacement
                lastGlidedWordLength = replacement.length
                recordLearnedAndBigram(word)
                return
            }
        }
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()


        // Gợi ý giữ nguyên phím đã gõ: trả chữ gốc và nhớ từ này trên máy
        if (word == rawKeysChip && composingWord.isNotEmpty()) {
            keepRawWords = mirror.addKeepRawWord(word)
            val prevWord = composingWord
            composingWord = word
            updateActiveWordInEditor(ic, prevWord, word, typed = word)
            commitComposingRaw()
            ic.commitText(" ", 1)
            rawKeysChip = null
            lastAutoSpaceInserted = true
            lastDeletedWordUndo = null
            refreshSuggestions()
            return
        }
        // Số tiền viết đầy đủ: thay đúng cụm vừa gõ, không thêm dấu cách
        val amount = amountChip
        if (amount != null && word == amount.formatted) {
            commitComposingRaw()
            if (getTextBeforeCursorCompat(ic, amount.typed.length).endsWith(amount.typed)) {
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.deleteSurroundingText(amount.typed.length, 0)
                    ic.commitText(amount.formatted, 1)
                }
            }
            refreshSuggestions()
            return
        }

        // 1. Inline Math Result Chip (e.g., "= 500") -> commit clean numeric result after '='
        if (word.startsWith("= ")) {
            val numericResult = word.removePrefix("= ").trim()
            commitComposingRaw()
            ic.commitText("$numericResult ", 1)
            mathResultChip = null
            lastAutoSpaceInserted = true
            lastDeletedWordUndo = null
            refreshSuggestions()
            return
        }
        // 1b. Context Email/URL chip (no trailing space!)
        if ((fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) &&
            (word.startsWith("@") || word.startsWith(".") || word.startsWith("http"))
        ) {
            commitComposingRaw()
            ic.commitText(word, 1)
            lastAutoSpaceInserted = false
            refreshSuggestions()
            return
        }
        // 2. Chinese Pinyin Hanzi candidate -> commit without trailing space + learn
        if (activeLanguage == KeyboardLanguage.ZH && composingWord.isNotEmpty()) {
            ic.commitText(word, 1)
            recordLearnedAndBigram(word)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }
        // 2b. Thai unspaced suffix suggestion -> replace only matched trailing suffix (no trailing space) + learn
        if (activeLanguage == KeyboardLanguage.TH && composingWord.isNotEmpty()) {
            val (suffixLen, _) = com.example.engine.MultiLangLexiconStore.predictThaiWithSuffix(composingWord, limit = 5)
            val updated = if (suffixLen in 1 until composingWord.length) {
                composingWord.dropLast(suffixLen) + word
            } else {
                word
            }
            ic.commitText(updated, 1)
            recordLearnedAndBigram(word)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }
        // 3. Emoji prediction chip -> TAP replaces matched 1-3 word phrase (+ Phantom Space + Undo)
        val isEmojiChip = word == emojiPrediction
        if (isEmojiChip) {
            val match = activeEmojiMatch?.takeIf { it.emoji == word }
            if (match != null && match.replaceChars > 0 && !isSensitiveField && fieldType == KeyboardFieldType.NORMAL) {
                val composingLen = composingWord.length
                val committedBeforeComposing = (match.replaceChars - composingLen).coerceAtLeast(0)
                val replacedBackup = match.matchedPhrase
                InputConnectionQuirks.runBatchEdit(ic) {
                    if (composingLen > 0) {
                        if (isMinimalDeltaWordActive) {
                            ic.deleteSurroundingText(composingLen, 0)
                        } else {
                            ic.setComposingText("", 1)
                        }
                    }
                    if (committedBeforeComposing > 0) {
                        ic.deleteSurroundingText(committedBeforeComposing, 0)
                    }
                    ic.commitText("$word ", 1)
                }
                if (!isPrivacyActive()) {
                    editHistory.recordReplace(
                        oldText = replacedBackup,
                        newText = "$word ",
                        label = "Đổi thành $word"
                    )
                    syncEditHistoryUiState()
                }
                phantomSpace.markPhantomSpaceInserted()
                resetAllComposingStates(finishNativeComposing = false)
            } else {
                commitComposingRaw()
                ic.commitText("$word ", 1)
                phantomSpace.markPhantomSpaceInserted()
            }
            if (!isPrivacyActive() && !isExamSafeActive() && com.example.engine.EmojiCatalog.isStrictEmoji(word)) {
                val updated = com.example.engine.EmojiCatalog.sanitizeRecentEmojis(
                    listOf(word) + recentEmojis.filterNot { it == word },
                    com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS
                )
                recentEmojis = updated
                queueRecentEmojisDiskFlush(updated)
            }
            activeEmojiMatch = null
            lastAutoSpaceInserted = true
            lastDeletedWordUndo = null
            refreshSuggestions()
            return
        }
        val finalWord = resolveDynamicDateMacro(word) ?: word
        val prevWord = composingWord
        val renderedPrev = renderForEditor(prevWord)
        val renderedFinal = renderForEditor(finalWord)
        val afterCursor = if (hostLagBreaker.isHostLagging) "" else getTextAfterCursorCompat(ic, 2)
        val appendSpace = KeyboardGesturesAndShield.shouldAppendTrailingSpace(afterCursor)
        val suffix = if (appendSpace) " " else ""
        if (isMinimalDeltaWordActive && prevWord.isNotEmpty()) {
            InputConnectionQuirks.runBatchEdit(ic) {
                if (renderedFinal != renderedPrev &&
                    !MinimalDeltaCommit.applyAtomicDelta(
                        ic,
                        renderedPrev,
                        renderedFinal,
                        verifyTail = !hostLagBreaker.isHostLagging && !isEditorTailFresh()
                    )
                ) {
                    ic.commitText(renderedFinal, 1)
                }
                if (suffix.isNotEmpty()) ic.commitText(suffix, 1)
            }
        } else {
            ic.commitText("$renderedFinal$suffix", 1)
        }
        replaceLocalTail(prevWord, "$finalWord$suffix")
        recordLearnedAndBigram(finalWord)
        resetAllComposingStates()
        lastAutoSpaceInserted = appendSpace
        lastDeletedWordUndo = null
        // Immediate in-memory next-word prediction so the suggestion strip stays fluid
        // without flickering back to toolbar icons after tapping a suggestion.
        if (featurePrefs.nextWordPredictionEnabled && !isSensitiveField && fieldType == KeyboardFieldType.NORMAL) {
            val lang = if (activeLanguage == KeyboardLanguage.EN) LanguageMode.EN else LanguageMode.fromRaw(settings.languageMode)
            val instantContext = localTypedTail.ifBlank { "$finalWord " }
            val instantNext = VietnameseDictionary.getSuggestions(
                fullText = instantContext,
                composingWord = "",
                shortcuts = shortcuts,
                languageMode = lang,
                autoSpellCheck = settings.autoSpellCheck,
                learnedWords = learnedWords,
                blockedWords = blockedSuggestions,
                blockOffensive = featurePrefs.blockOffensiveWords,
                includeEmoji = false,
                personalBigrams = personalBigrams,
                vietnameseSlangExpandEnabled = featurePrefs.vietnameseSlangExpandEnabled
            )
            if (instantNext.isNotEmpty()) {
                localSuggestions = instantNext
                spellFix = null
                matchingShortcut = null
                rawKeysChip = null
                smartComposeChip = VietnameseDictionary.suggestPhraseCompletion(instantContext, lang)
                emojiPrediction = if (featurePrefs.emojiSuggestionsEnabled) {
                    VietnameseDictionary.predictEmoji("", finalWord.substringAfterLast(' '))
                } else {
                    null
                }
            }
        }
        scheduleSuggestionsRefresh()
    }

    /** Long-press on emoji prediction chip: keep typed words and append emoji + space. */
    private fun handleEmojiPredictionLongPress(emoji: String) {
        val ic = currentInputConnection ?: return
        val hadComposing = composingWord.isNotEmpty()
        commitComposingRaw()
        val prefix = if (hadComposing) " " else ""
        ic.commitText("$prefix$emoji ", 1)
        phantomSpace.markPhantomSpaceInserted()
        if (!isPrivacyActive() && !isExamSafeActive() && com.example.engine.EmojiCatalog.isStrictEmoji(emoji)) {
            val updated = com.example.engine.EmojiCatalog.sanitizeRecentEmojis(
                listOf(emoji) + recentEmojis.filterNot { it == emoji },
                com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS
            )
            recentEmojis = updated
            queueRecentEmojisDiskFlush(updated)
        }
        activeEmojiMatch = null
        lastAutoSpaceInserted = true
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(emoji, 1)
        if (!isPrivacyActive() && !isExamSafeActive() && com.example.engine.EmojiCatalog.isStrictEmoji(emoji)) {
            val updated = com.example.engine.EmojiCatalog.sanitizeRecentEmojis(
                listOf(emoji) + recentEmojis.filterNot { it == emoji },
                com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS
            )
            recentEmojis = updated
            queueRecentEmojisDiskFlush(updated)
        }
    }

    private fun handleTextSymbolSelected(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
    }

    private fun handleClipboardPaste(text: String) {
        if (panelMode == KeyboardPanelMode.TRANSLATE || activeInputTarget == ActiveInputTarget.TRANSLATE_BAR) {
            translateBuffer = InternalBufferEditor.insertText(translateBuffer, text)
            inlineTranslateState = inlineTranslateState.copy(
                inputText = translateBuffer.committedText,
                composingWord = translateBuffer.composingWord
            )
            triggerInlineTranslateDebounced()
            clearFreshClipboardBar()
            return
        }
        if (panelMode == KeyboardPanelMode.AI && activeInputTarget == ActiveInputTarget.AI_CUSTOM_PROMPT) {
            aiPromptBuffer = InternalBufferEditor.insertText(aiPromptBuffer, text)
            clearFreshClipboardBar()
            return
        }
        if (activeInputTarget == ActiveInputTarget.CLIPBOARD_EDITOR) {
            clipboardEditBuffer = InternalBufferEditor.insertText(clipboardEditBuffer, text)
            clearFreshClipboardBar()
            return
        }
        if (activeInputTarget == ActiveInputTarget.EMOJI_SEARCH) {
            emojiSearchBuffer = InternalBufferEditor.insertText(emojiSearchBuffer, text)
            clearFreshClipboardBar()
            return
        }
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
        appendLocalTail(text)
        clearFreshClipboardBar()
        lastDeletedWordUndo = null
        scheduleSuggestionsRefresh()
    }

    private fun handleQuickShortcutInsert(expansion: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val resolved = resolveDynamicDateMacro(expansion) ?: expansion
        ic.commitText("$resolved ", 1)
        appendLocalTail("$resolved ")
        panelMode = KeyboardPanelMode.NONE
        isToolbarPinned = false
        lastAutoSpaceInserted = true
        scheduleSuggestionsRefresh()
    }

    // --- Undo / Redo Stack + Gboard-Style Centered Single-Pill State Machine ---

    private fun syncEditHistoryUiState() {
        val privacy = isPrivacyActive()
        canUndoState = !privacy && editHistory.canUndo
        canRedoState = !privacy && editHistory.canRedo
        quickUndoBannerState = if (privacy) com.example.engine.QuickUndoBanner.HIDDEN else editHistory.quickBanner
        showQuickUndoRedoState = quickUndoBannerState != com.example.engine.QuickUndoBanner.HIDDEN
        undoHistoryEntries = if (privacy) emptyList() else editHistory.historyEntries(limit = 8)
    }

    private fun recordLongDeleteText(deletedText: String) {
        if (deletedText.isEmpty() || isPrivacyActive()) return
        editHistory.recordAtomicDelete(deletedText, label = "Đã xóa", nowMs = SystemClock.uptimeMillis())
        syncEditHistoryUiState()
    }

    private fun resetLongDeleteQuickUndo() {
        backspaceHoldStartMs = 0L
        editHistory.dismissQuickBanner()
        syncEditHistoryUiState()
    }

    private fun pushUndo(text: String, label: String = "Đã xóa") {
        if (text.isEmpty() || isPrivacyActive()) return
        editHistory.recordAtomicDelete(text, label = label, nowMs = SystemClock.uptimeMillis())
        syncEditHistoryUiState()
    }

    private fun handleUndo() {
        val ic = currentInputConnection ?: return
        val cmd = editHistory.popUndo() ?: return
        commitComposingRaw()
        when (cmd) {
            is com.example.engine.EditCommand.Delete -> {
                InputConnectionQuirks.runBatchEdit(ic) {
                    ic.commitText(cmd.deletedText, 1)
                }
                appendLocalTail(cmd.deletedText)
            }
            is com.example.engine.EditCommand.Replace -> {
                val before = getTextBeforeCursorCompat(ic, cmd.newText.length + 4)
                InputConnectionQuirks.runBatchEdit(ic) {
                    if (before.endsWith(cmd.newText)) {
                        ic.deleteSurroundingText(cmd.newText.length, 0)
                    }
                    ic.commitText(cmd.oldText, 1)
                }
            }
        }
        lastDeletedWordUndo = null
        syncEditHistoryUiState()
        refreshSuggestions()
    }

    private fun handleRedo() {
        val ic = currentInputConnection ?: return
        val cmd = editHistory.popRedo() ?: return
        commitComposingRaw()
        when (cmd) {
            is com.example.engine.EditCommand.Delete -> {
                val before = getTextBeforeCursorCompat(ic, cmd.deletedText.length + 4)
                if (before.endsWith(cmd.deletedText)) {
                    InputConnectionQuirks.runBatchEdit(ic) {
                        ic.deleteSurroundingText(cmd.deletedText.length, 0)
                    }
                }
            }
            is com.example.engine.EditCommand.Replace -> {
                val before = getTextBeforeCursorCompat(ic, cmd.oldText.length + 4)
                InputConnectionQuirks.runBatchEdit(ic) {
                    if (before.endsWith(cmd.oldText)) {
                        ic.deleteSurroundingText(cmd.oldText.length, 0)
                    }
                    ic.commitText(cmd.newText, 1)
                }
            }
        }
        lastDeletedWordUndo = null
        syncEditHistoryUiState()
        refreshSuggestions()
    }

    private fun handleRestoreHistoryEntry(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
        lastDeletedWordUndo = null
        resetLongDeleteQuickUndo()
        refreshSuggestions()
    }

    // --- Cursor & 2D Spacebar Trackpad + 4-Way Text Editing ---

    private fun handleCursorMove(delta: Int) {
        handleCursorMove2D(delta, 0)
    }

    private fun handleCursorMove2D(dxSteps: Int, dySteps: Int) {
        val allowVertical = KeyboardGesturesAndShield.isMultiLineEditor(currentInputEditorInfo?.inputType ?: 0)
        val effectiveDy = if (allowVertical) dySteps else 0
        if (dxSteps == 0 && effectiveDy == 0) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        if (dxSteps != 0) {
            val steps = dxSteps.coerceIn(-12, 12)
            var movedBySelection = false
            if (effectiveDy == 0 && !editorQuirks.isTypeNullRawKeyMode &&
                currentSelStart >= 0 && currentSelStart == currentSelEnd
            ) {
                val snap = InputConnectionQuirks.getSurroundingTextCompat(ic, beforeLen = 160, afterLen = 160)
                val target = KeyboardGesturesAndShield.graphemeTarget(
                    before = snap.before,
                    after = snap.after,
                    pos = currentSelStart,
                    steps = steps
                )
                if (target != currentSelStart) {
                    movedBySelection = runCatching { ic.setSelection(target, target) }.getOrDefault(false)
                    if (movedBySelection) {
                        currentSelStart = target
                        currentSelEnd = target
                    }
                } else {
                    movedBySelection = true
                }
            }
            if (!movedBySelection) {
                val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                repeat(abs(steps)) {
                    sendDpadKey(keyCode, withShift = false)
                }
            }
        }
        if (effectiveDy != 0) {
            val keyCode = if (effectiveDy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
            repeat(abs(effectiveDy).coerceAtMost(8)) {
                sendDpadKey(keyCode, withShift = false)
            }
        }
        refreshSuggestions()
    }

    private fun hasSystemClipboardText(): Boolean {
        if (isExamSafeActive()) return false
        return runCatching {
            val cm = clipboardManager ?: (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
            val clip = cm?.primaryClip ?: return@runCatching false
            if (clip.itemCount == 0) return@runCatching false
            clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty().isNotEmpty()
        }.getOrDefault(false)
    }

    private fun refreshTextEditCapabilities(
        optimisticSelection: Boolean? = null,
        optimisticAllSelected: Boolean? = null
    ) {
        val ic = currentInputConnection
        if (ic == null) {
            textEditCapabilities = TextEditCapabilities()
            return
        }
        val caps = runCatching {
            val snap = InputConnectionQuirks.getSurroundingTextCompat(ic, beforeLen = 1024, afterLen = 1024)
            val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
            val effSel = optimisticSelection ?: (hasEditorSelection || selected.isNotEmpty())
            val computed = TextEditCapabilities.compute(
                beforeCursor = snap.before,
                afterCursor = snap.after,
                selectedText = if (effSel) selected.ifEmpty { if (optimisticSelection == true) " " else "" } else "",
                hasEditorSelection = effSel,
                manualSelectMode = manualSelectMode,
                hasClipboardText = hasSystemClipboardText(),
                examSafeMode = isExamSafeActive(),
                isIndeterminateRawEditor = editorQuirks.isTypeNullRawKeyMode
            )
            if (optimisticAllSelected == true) {
                computed.copy(hasText = true, hasSelection = true, isAllSelected = true)
            } else {
                computed
            }
        }.getOrElse { TextEditCapabilities() }
        textEditCapabilities = caps
    }

    private fun collapseEditorSelectionAfterAction(
        ic: InputConnection,
        trackedStart: Int,
        trackedEnd: Int
    ) {
        manualSelectMode = false
        hasEditorSelection = false
        isSelectionActive = false
        if (trackedStart >= 0 && trackedEnd >= 0 && trackedStart != trackedEnd) {
            val endPos = maxOf(trackedStart, trackedEnd)
            runCatching { ic.setSelection(endPos, endPos) }
        } else {
            sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = false)
        }
    }

    private fun moveCursorHorizontalGraphemeSafe(
        ic: android.view.inputmethod.InputConnection,
        moveLeft: Boolean,
        extendingSelection: Boolean
    ): Boolean {
        if (editorQuirks.isTypeNullRawKeyMode || currentSelStart < 0 || currentSelEnd < 0) return false
        val start = currentSelStart
        val end = currentSelEnd
        // Collapse active selection natively when not extending
        if (!extendingSelection && start != end) {
            val target = if (moveLeft) minOf(start, end) else maxOf(start, end)
            val ok = runCatching { ic.setSelection(target, target) }.getOrDefault(false)
            if (ok) {
                currentSelStart = target
                currentSelEnd = target
                hasEditorSelection = false
                isSelectionActive = manualSelectMode
            }
            return ok
        }
        val anchor = if (extendingSelection) start else end
        if (moveLeft) {
            if (end <= 0) return true
            val before = getTextBeforeCursorCompat(ic, 24)
            if (before.isEmpty()) return false
            val step = lastGraphemeClusterLength(before).coerceIn(1, end)
            val nextPos = (end - step).coerceAtLeast(0)
            val newStart = if (extendingSelection) anchor else nextPos
            val ok = runCatching { ic.setSelection(newStart, nextPos) }.getOrDefault(false)
            if (ok) {
                currentSelStart = newStart
                currentSelEnd = nextPos
                hasEditorSelection = newStart != nextPos
                isSelectionActive = hasEditorSelection || manualSelectMode
                refreshTextEditCapabilities()
            }
            return ok
        } else {
            val after = getTextAfterCursorCompat(ic, 24)
            if (after.isEmpty()) return false
            val step = firstGraphemeClusterLength(after).coerceAtLeast(1)
            val nextPos = end + step
            val newStart = if (extendingSelection) anchor else nextPos
            val ok = runCatching { ic.setSelection(newStart, nextPos) }.getOrDefault(false)
            if (ok) {
                currentSelStart = newStart
                currentSelEnd = nextPos
                hasEditorSelection = newStart != nextPos
                isSelectionActive = hasEditorSelection || manualSelectMode
                refreshTextEditCapabilities()
            }
            return ok
        }
    }

    private fun firstGraphemeClusterLength(text: String): Int {
        if (text.isEmpty()) return 0
        return try {
            val bi = BreakIterator.getCharacterInstance()
            bi.setText(text)
            val start = bi.first()
            val next = bi.next()
            if (next != BreakIterator.DONE && next > start) (next - start) else 1
        } catch (_: Exception) {
            if (Character.isHighSurrogate(text[0]) && text.length >= 2) 2 else 1
        }
    }

    private fun handleTextEditAction(action: TextEditAction) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val caps = textEditCapabilities
        val extendingSelection = isSelectionActive
        when (action) {
            TextEditAction.LEFT -> {
                if (!caps.canMoveLeft) return
                if (!moveCursorHorizontalGraphemeSafe(ic, moveLeft = true, extendingSelection = extendingSelection)) {
                    sendDpadKey(KeyEvent.KEYCODE_DPAD_LEFT, withShift = extendingSelection)
                }
            }
            TextEditAction.RIGHT -> {
                if (!caps.canMoveRight) return
                if (!moveCursorHorizontalGraphemeSafe(ic, moveLeft = false, extendingSelection = extendingSelection)) {
                    sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = extendingSelection)
                }
            }
            TextEditAction.WORD_LEFT -> {
                if (!caps.canMoveLeft) return
                sendDpadKey(KeyEvent.KEYCODE_DPAD_LEFT, withShift = extendingSelection, withCtrl = true)
            }
            TextEditAction.WORD_RIGHT -> {
                if (!caps.canMoveRight) return
                sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = extendingSelection, withCtrl = true)
            }
            TextEditAction.UP -> {
                if (!caps.canMoveUp) return
                sendDpadKey(KeyEvent.KEYCODE_DPAD_UP, withShift = extendingSelection)
            }
            TextEditAction.DOWN -> {
                if (!caps.canMoveDown) return
                sendDpadKey(KeyEvent.KEYCODE_DPAD_DOWN, withShift = extendingSelection)
            }
            TextEditAction.CYCLE_CASE -> {
                if (!caps.canCycleCase) return
                val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
                if (selected.isNotEmpty()) {
                    val transformed = com.example.engine.TextTransformTools.cycleVietnameseCase(selected)
                    InputConnectionQuirks.runBatchEdit(ic) {
                        ic.commitText(transformed, 1)
                    }
                    manualSelectMode = false
                    hasEditorSelection = false
                    isSelectionActive = false
                } else {
                    val before = runCatching { ic.getTextBeforeCursor(48, 0)?.toString() }.getOrNull().orEmpty()
                    val word = before.takeLastWhile { !it.isWhitespace() }
                    if (word.isNotEmpty()) {
                        val transformed = com.example.engine.TextTransformTools.cycleVietnameseCase(word)
                        InputConnectionQuirks.runBatchEdit(ic) {
                            ic.deleteSurroundingText(word.length, 0)
                            ic.commitText(transformed, 1)
                        }
                        manualSelectMode = false
                        hasEditorSelection = false
                        isSelectionActive = false
                    }
                }
            }
            TextEditAction.WRAP_QUOTES,
            TextEditAction.WRAP_PARENS,
            TextEditAction.WRAP_BRACKETS,
            TextEditAction.WRAP_BACKTICKS -> {
                if (!caps.canWrap) return
                val pair = when (action) {
                    TextEditAction.WRAP_QUOTES -> com.example.engine.TextTransformTools.WrapPair.QUOTES
                    TextEditAction.WRAP_PARENS -> com.example.engine.TextTransformTools.WrapPair.PARENS
                    TextEditAction.WRAP_BRACKETS -> com.example.engine.TextTransformTools.WrapPair.BRACKETS
                    else -> com.example.engine.TextTransformTools.WrapPair.BACKTICKS
                }
                val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
                if (selected.isNotEmpty()) {
                    val wrapped = com.example.engine.TextTransformTools.wrapText(selected, pair)
                    InputConnectionQuirks.runBatchEdit(ic) {
                        ic.commitText(wrapped, 1)
                    }
                    manualSelectMode = false
                    hasEditorSelection = false
                    isSelectionActive = false
                }
            }
            TextEditAction.HOME, TextEditAction.END -> {
                val toEnd = action == TextEditAction.END
                if (toEnd && !caps.canEnd) return
                if (!toEnd && !caps.canHome) return
                val handled = if (!editorQuirks.isTypeNullRawKeyMode && currentSelEnd >= 0) {
                    val window = 4096
                    val snap = InputConnectionQuirks.getSurroundingTextCompat(ic, beforeLen = window, afterLen = window)
                    val target = KeyboardGesturesAndShield.lineBoundaryOffset(
                        beforeText = snap.before,
                        afterText = snap.after,
                        cursorPos = currentSelEnd,
                        toEnd = toEnd,
                        windowSize = window
                    )
                    if (target != null) {
                        val selStart = if (extendingSelection && currentSelStart >= 0) currentSelStart else target
                        runCatching { ic.setSelection(selStart, target) }.getOrDefault(false)
                    } else {
                        false
                    }
                } else {
                    false
                }
                if (!handled) {
                    sendDpadKey(
                        if (toEnd) KeyEvent.KEYCODE_MOVE_END else KeyEvent.KEYCODE_MOVE_HOME,
                        withShift = extendingSelection
                    )
                }
            }
            TextEditAction.TOGGLE_SELECT -> {
                if (!caps.canToggleSelect) return
                val next = !isSelectionActive
                manualSelectMode = next
                isSelectionActive = next
                if (!next && hasEditorSelection) {
                    collapseEditorSelectionAfterAction(ic, currentSelStart, currentSelEnd)
                }
            }
            TextEditAction.SELECT_ALL -> {
                if (!caps.canSelectAll) return
                ic.performContextMenuAction(android.R.id.selectAll)
                manualSelectMode = false
                hasEditorSelection = true
                isSelectionActive = true
                refreshTextEditCapabilities(optimisticSelection = true, optimisticAllSelected = true)
            }
            TextEditAction.CLEAR_SELECTION -> {
                val targetPos = when {
                    currentSelEnd >= 0 -> currentSelEnd
                    currentSelStart >= 0 -> currentSelStart
                    else -> -1
                }
                if (targetPos >= 0) {
                    runCatching { ic.setSelection(targetPos, targetPos) }
                    currentSelStart = targetPos
                    currentSelEnd = targetPos
                } else {
                    sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = false)
                }
                manualSelectMode = false
                hasEditorSelection = false
                isSelectionActive = false
                refreshTextEditCapabilities(optimisticSelection = false, optimisticAllSelected = false)
            }
            TextEditAction.COPY -> {
                if (!caps.canCopy) return
                val trackedStart = currentSelStart
                val trackedEnd = currentSelEnd
                ic.performContextMenuAction(android.R.id.copy)
                collapseEditorSelectionAfterAction(ic, trackedStart, trackedEnd)
                refreshTextEditCapabilities(optimisticSelection = false)
                imeScope.launch {
                    delay(80L)
                    if (hasEditorSelection) {
                        currentInputConnection?.let { liveIc ->
                            collapseEditorSelectionAfterAction(liveIc, currentSelStart, currentSelEnd)
                        }
                    }
                    syncSystemClipboardIfAllowed()
                    refreshTextEditCapabilities(optimisticSelection = false)
                }
            }
            TextEditAction.CUT -> {
                if (!caps.canCut) return
                val cutPreview = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull().orEmpty()
                ic.performContextMenuAction(android.R.id.cut)
                if (cutPreview.isNotEmpty()) {
                    pushUndo(cutPreview, label = "Đã cắt")
                    lastDeletedWordUndo = cutPreview.takeUnless { isSensitiveField }
                    recordLongDeleteText(cutPreview)
                }
                manualSelectMode = false
                hasEditorSelection = false
                isSelectionActive = false
                refreshTextEditCapabilities(optimisticSelection = false)
                imeScope.launch {
                    delay(120L)
                    syncSystemClipboardIfAllowed()
                    refreshTextEditCapabilities(optimisticSelection = false)
                }
            }
            TextEditAction.PASTE -> {
                if (isExamSafeActive()) {
                    showExamNotice()
                    return
                }
                if (!caps.canPaste) return
                ic.performContextMenuAction(android.R.id.paste)
                resetLongDeleteQuickUndo()
                manualSelectMode = false
                hasEditorSelection = false
                isSelectionActive = false
                refreshTextEditCapabilities(optimisticSelection = false)
            }
        }
        refreshSuggestions()
        if (action != TextEditAction.SELECT_ALL &&
            action != TextEditAction.CLEAR_SELECTION &&
            action != TextEditAction.COPY &&
            action != TextEditAction.CUT
        ) {
            refreshTextEditCapabilities()
            imeScope.launch {
                delay(70L)
                if (panelMode == KeyboardPanelMode.TEXT_EDIT) {
                    refreshTextEditCapabilities()
                }
            }
        }
    }

    private fun sendDpadKey(keyCode: Int, withShift: Boolean, withCtrl: Boolean = false) {
        val ic = currentInputConnection ?: return
        var meta = 0
        if (withShift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (withCtrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
    }

    // --- Voice Typing & Commands ---

    private fun handleVoiceToggle() {
        if (isExamSafeActive() && featurePrefs.examBlockVoiceEnabled) {
            showExamNotice(ExamSafeGuard.NOTICE_VOICE_BLOCKED)
            return
        }
        if (voiceController.state.value is VoiceInputState.Listening) {
            voiceController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceController.startListening(
                languageMode = LanguageMode.fromRaw(settings.languageMode),
                localeTagOverride = activeLanguage.voiceLocale,
                preferOnDevice = settings.offlinePrivacyMode
            )
        } else {
            val launched = com.example.voice.VoicePermissionActivity.requestMic(this)
            if (!launched) {
                Toast.makeText(
                    this,
                    "Cấp quyền micro trong Cài đặt để nhập bằng giọng nói nhé.",
                    Toast.LENGTH_SHORT
                ).show()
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
        lastAutoSpaceInserted = true
        refreshSuggestions()
    }

    private fun handleVoiceCommand(cmd: VoiceCommand) {
        when (cmd) {
            VoiceCommand.DELETE_WORD -> handleDeleteWords(1)
            VoiceCommand.CLEAR_ALL -> {
                val ic = currentInputConnection ?: return
                ic.performContextMenuAction(android.R.id.selectAll)
                handleBackspace()
            }
            VoiceCommand.NEW_LINE -> handleEnter()
            VoiceCommand.SEND -> {
                val ic = currentInputConnection ?: return
                commitComposingRaw()
                val handled = ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
                if (!handled) handleEnter()
            }
            VoiceCommand.NEXT_FIELD -> {
                val ic = currentInputConnection ?: return
                commitComposingRaw()
                ic.performEditorAction(EditorInfo.IME_ACTION_NEXT)
            }
            VoiceCommand.STOP -> voiceController.stopListening()
        }
    }

    // --- Live In-IME Translate, Dual-Engine AI Assist (Firebase + OpenRouter Free) & Handwriting OCR ---

    private fun currentAiProviderMode(): AiProviderMode =
        runCatching { AiProviderMode.valueOf(featurePrefs.aiProviderMode) }
            .getOrDefault(AiProviderMode.AUTO_HYBRID)

    private fun privacyBlockReason(): String? {
        return when {
            isSensitiveField -> "Ô mật khẩu hoặc OTP nên tự tắt AI để giữ an toàn."
            !featurePrefs.writingAssistEnabled -> "Dịch và trợ lý viết đang tắt. Bật trong Cài đặt nhé."
            settings.offlinePrivacyMode -> "Đang bật Không dùng mạng. Tắt trong Cài đặt để dùng AI nhé."
            settings.incognitoMode -> "Đang ẩn danh. Tắt trên thanh công cụ để dùng AI nhé."
            else -> null
        }
    }

    private fun triggerInlineTranslateDebounced() {
        translateJob?.cancel()
        val sourceText = inlineTranslateState.fullSourceText.trim()
        if (sourceText.isEmpty()) {
            inlineTranslateState = inlineTranslateState.copy(translatedText = "", isTranslating = false, error = null)
            return
        }
        val blockReason = privacyBlockReason()
        if (blockReason != null) {
            inlineTranslateState = inlineTranslateState.copy(isTranslating = false, error = blockReason)
            return
        }
        translateJob = imeScope.launch {
            delay(220L)
            inlineTranslateState = inlineTranslateState.copy(isTranslating = true, error = null)
            try {
                aiService.streamTranslateInlineText(
                    sourceText = sourceText,
                    sourceLang = inlineTranslateState.sourceLang,
                    targetLang = inlineTranslateState.targetLang,
                    tone = inlineTranslateState.tone,
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.activeOpenRouterKey,
                    openRouterModel = featurePrefs.openRouterModel
                ).collect { ev ->
                    when (ev) {
                        AiStreamEvent.Thinking -> {
                            inlineTranslateState = inlineTranslateState.copy(isTranslating = true, error = null)
                        }
                        is AiStreamEvent.Chunk -> {
                            inlineTranslateState = inlineTranslateState.copy(
                                translatedText = ev.accumulatedText,
                                isTranslating = true,
                                error = null
                            )
                        }
                        is AiStreamEvent.Completed -> {
                            inlineTranslateState = inlineTranslateState.copy(
                                translatedText = ev.finalText,
                                isTranslating = false,
                                error = null
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                inlineTranslateState = inlineTranslateState.copy(
                    isTranslating = false,
                    error = e.message?.take(220) ?: "Mất mạng nên chưa dịch được. Thử lại nhé."
                )
            }
        }
    }

    private fun handleInsertInlineTranslation() {
        val out = inlineTranslateState.translatedText.trim()
        if (out.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText("$out ", 1)
        inlineTranslateState = inlineTranslateState.copy(
            inputText = "",
            composingWord = "",
            translatedText = "",
            isTranslating = false,
            error = null
        )
        panelMode = KeyboardPanelMode.NONE
        refreshSuggestions()
    }

    private fun handleQuickAiFix() {
        panelMode = KeyboardPanelMode.AI
        handleRunAiAction(AiAssistAction.SPELL_GRAMMAR_CHECK)
    }

    private fun extractAiSourceText(ic: InputConnection): String {
        val selected = ic.getSelectedText(0)?.toString().orEmpty().trim()
        if (selected.isNotEmpty()) {
            aiTargetHadSelection = true
            aiSourceLength = selected.length
            aiTargetAfterLength = 0
            aiOriginalSourceText = selected
            return selected
        }
        aiTargetHadSelection = false
        val before = getTextBeforeCursorCompat(ic, 420)
        if (before.trim().isNotEmpty()) {
            aiSourceLength = before.length
            aiTargetAfterLength = 0
            aiOriginalSourceText = before
            return before.trim()
        }
        val after = getTextAfterCursorCompat(ic, 420)
        if (after.trim().isNotEmpty()) {
            aiSourceLength = 0
            aiTargetAfterLength = after.length
            aiOriginalSourceText = after
            return after.trim()
        }
        aiSourceLength = 0
        aiTargetAfterLength = 0
        aiOriginalSourceText = ""
        return ""
    }

    private fun handleRunAiAction(action: AiAssistAction) {
        lastAiAction = action
        val blockReason = privacyBlockReason()
        if (blockReason != null) {
            aiAssistState = AiAssistUiState.Error(action, blockReason)
            return
        }
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val sourceText = extractAiSourceText(ic)
        if (sourceText.isEmpty()) {
            val pendingPrompt = aiPromptBuffer.fullText.trim()
            if (pendingPrompt.isNotEmpty()) {
                aiPromptBuffer = InternalBufferEditor.clear()
                activeInputTarget = ActiveInputTarget.HOST_APP
                handleRunCustomAiEdit(pendingPrompt)
            } else {
                // Switch seamlessly into Freeform Chat & Compose mode instead of blocking error!
                activeInputTarget = ActiveInputTarget.AI_CUSTOM_PROMPT
                aiAssistState = AiAssistUiState.Idle
            }
            return
        }

        aiJob?.cancel()
        aiJob = imeScope.launch {
            try {
                aiService.streamDeepAssist(
                    inputText = sourceText,
                    action = action,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.activeOpenRouterKey,
                    openRouterModel = featurePrefs.openRouterModel
                ).collect { event ->
                    aiAssistState = when (event) {
                        AiStreamEvent.Thinking -> AiAssistUiState.Thinking(action)
                        is AiStreamEvent.Chunk -> AiAssistUiState.Streaming(action, event.accumulatedText)
                        is AiStreamEvent.Completed -> AiAssistUiState.Success(action, event.finalText)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiAssistState = AiAssistUiState.Error(
                    action,
                    e.message?.take(260) ?: "Dịch vụ AI đang bận hoặc mất mạng. Thử lại sau nhé."
                )
            }
        }
    }

    private fun handleRunCustomAiEdit(instruction: String) {
        lastAiAction = AiAssistAction.CUSTOM_EDIT
        lastCustomAiInstruction = instruction.trim()
        val blockReason = privacyBlockReason()
        if (blockReason != null) {
            aiAssistState = AiAssistUiState.Error(AiAssistAction.CUSTOM_EDIT, blockReason)
            return
        }
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val sourceText = extractAiSourceText(ic)
        aiJob?.cancel()
        aiJob = imeScope.launch {
            try {
                val flow = if (sourceText.isEmpty()) {
                    // Freeform AI Chat & Compose when host input box is empty!
                    aiTargetHadSelection = false
                    aiSourceLength = 0
                    aiTargetAfterLength = 0
                    aiOriginalSourceText = ""
                    aiService.streamFreeformCompose(
                        userPrompt = cleanInstruction,
                        languageMode = LanguageMode.fromRaw(settings.languageMode),
                        providerMode = currentAiProviderMode(),
                        openRouterApiKey = featurePrefs.activeOpenRouterKey,
                        openRouterModel = featurePrefs.openRouterModel
                    )
                } else {
                    aiService.streamCustomEdit(
                        inputText = sourceText,
                        customInstruction = cleanInstruction,
                        languageMode = LanguageMode.fromRaw(settings.languageMode),
                        providerMode = currentAiProviderMode(),
                        openRouterApiKey = featurePrefs.activeOpenRouterKey,
                        openRouterModel = featurePrefs.openRouterModel
                    )
                }
                flow.collect { event ->
                    aiAssistState = when (event) {
                        AiStreamEvent.Thinking -> AiAssistUiState.Thinking(AiAssistAction.CUSTOM_EDIT)
                        is AiStreamEvent.Chunk -> AiAssistUiState.Streaming(AiAssistAction.CUSTOM_EDIT, event.accumulatedText)
                        is AiStreamEvent.Completed -> AiAssistUiState.Success(AiAssistAction.CUSTOM_EDIT, event.finalText)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                aiAssistState = AiAssistUiState.Error(
                    AiAssistAction.CUSTOM_EDIT,
                    e.message?.take(260) ?: "Dịch vụ AI đang bận hoặc mất mạng. Thử lại sau nhé."
                )
            }
        }
    }

    private fun handleCopyAiResult(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("LuminaKey AI", clean))
        }
        clipboardItems = mirror.addClipboardItem(text = clean, pinned = false)
        Toast.makeText(this, "Đã chép kết quả vào bảng nhớ", Toast.LENGTH_SHORT).show()
    }

    private fun handleRegenerateAi() {
        val action = lastAiAction ?: return
        if (action == AiAssistAction.CUSTOM_EDIT && lastCustomAiInstruction.isNotEmpty()) {
            handleRunCustomAiEdit(lastCustomAiInstruction)
        } else {
            handleRunAiAction(action)
        }
    }

    private fun fetchContextualSmartReplies() {
        if (privacyBlockReason() != null) {
            smartReplies = emptyList()
            return
        }
        val ic = currentInputConnection ?: return
        val ctx = getTextBeforeCursorCompat(ic, 240).trim()
        if (ctx.length < 3) {
            smartReplies = emptyList()
            return
        }
        smartReplyJob?.cancel()
        smartReplyJob = imeScope.launch {
            runCatching {
                aiService.fetchSmartReplies(
                    contextText = ctx,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.activeOpenRouterKey,
                    openRouterModel = featurePrefs.openRouterModel
                )
            }.onSuccess { replies ->
                smartReplies = replies
            }
        }
    }

    private fun handleApplyAiResult() {
        val state = aiAssistState as? AiAssistUiState.Success ?: return
        val ic = currentInputConnection ?: return
        if (aiOriginalSourceText.isNotEmpty()) {
            pushUndo(aiOriginalSourceText, label = "Trước AI")
        }
        InputConnectionQuirks.runBatchEdit(ic) {
            if (aiTargetHadSelection) {
                ic.commitText(state.resultText, 1)
            } else if (aiSourceLength > 0 || aiTargetAfterLength > 0) {
                ic.deleteSurroundingText(aiSourceLength, aiTargetAfterLength)
                ic.commitText(state.resultText, 1)
            } else {
                ic.commitText(state.resultText, 1)
            }
        }
        aiAssistState = AiAssistUiState.Idle
        panelMode = KeyboardPanelMode.NONE
        refreshSuggestions()
    }

    private fun handleRecognizeHandwriting(bitmap: Bitmap) {
        val blockReason = privacyBlockReason()
        if (blockReason != null) {
            handwritingStatus = blockReason
            bitmap.recycle()
            return
        }
        isRecognizingHandwriting = true
        handwritingStatus = "Đang đọc chữ viết tay..."
        imeScope.launch {
            try {
                val text = aiService.recognizeHandwritingOrOcr(
                    bitmap = bitmap,
                    isHandwriting = true,
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.activeOpenRouterKey,
                    openRouterModel = featurePrefs.openRouterModel
                )
                if (text.isNotBlank()) {
                    val ic = currentInputConnection
                    commitComposingRaw()
                    ic?.commitText("$text ", 1)
                    handwritingStatus = "Đã chèn: $text"
                } else {
                    handwritingStatus = "Chưa đọc ra chữ. Bạn thử viết rõ hơn nhé."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handwritingStatus = e.message?.take(180) ?: "Cần có mạng mới đọc được chữ viết tay. Kiểm tra kết nối nhé."
            } finally {
                bitmap.recycle()
                isRecognizingHandwriting = false
            }
        }
    }

    private fun handleSendHandwritingSketch(bitmap: Bitmap) {
        imeScope.launch {
            val file = withContext(Dispatchers.IO) {
                val baseDir = if (isDeviceUserUnlocked()) filesDir else createDeviceProtectedStorageContext().filesDir
                val dir = File(baseDir, "generated_media/sketches").apply { mkdirs() }
                val out = File(dir, "sketch_${System.currentTimeMillis()}.png")
                try {
                    FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
                } finally {
                    bitmap.recycle()
                }
                out
            }
            sendRichMediaFile(file, "image/png", "Hình vẽ viết tay")
        }
    }


    private fun handleProcessCameraFrame(mode: InImeCameraMode, bitmap: Bitmap) {
        val blockReason = privacyBlockReason()
        if (blockReason != null) {
            cameraStatusMessage = blockReason
            bitmap.recycle()
            return
        }
        isProcessingCamera = true
        cameraStatusMessage = "Đang quét chữ, ảnh không lưu vào máy"
        imeScope.launch {
            try {
                val raw = aiService.recognizeHandwritingOrOcr(
                    bitmap = bitmap,
                    isHandwriting = false,
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.activeOpenRouterKey,
                    openRouterModel = featurePrefs.openRouterModel
                )
                val lines = raw
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (lines.isNotEmpty()) {
                    cameraExtractedBlocks = lines.take(8)
                    cameraStatusMessage = "Chạm vào dòng chữ để chèn"
                } else {
                    cameraExtractedBlocks = emptyList()
                    cameraStatusMessage = "Chưa thấy chữ. Bạn giữ chắc máy rồi thử lại nhé."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cameraStatusMessage = e.message?.take(180) ?: "Chưa quét được lúc này. Bạn thử lại nhé."
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
                isProcessingCamera = false
            }
        }
    }

    private fun handleProgrammerKey(key: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        when (key) {
            "TAB" -> InputConnectionQuirks.sendRawKey(ic, KeyEvent.KEYCODE_TAB)
            "ESC" -> InputConnectionQuirks.sendRawKey(ic, KeyEvent.KEYCODE_ESCAPE)
            "LEFT" -> sendDpadKey(KeyEvent.KEYCODE_DPAD_LEFT, withShift = false)
            "RIGHT" -> sendDpadKey(KeyEvent.KEYCODE_DPAD_RIGHT, withShift = false)
            "UP" -> sendDpadKey(KeyEvent.KEYCODE_DPAD_UP, withShift = false)
            "DOWN" -> sendDpadKey(KeyEvent.KEYCODE_DPAD_DOWN, withShift = false)
            else -> ic.commitText(key, 1)
        }
    }

    // --- Helpers ---

    private fun getTextBeforeCursorCompat(ic: InputConnection?, length: Int): String =
        textBeforeCursorOrNull(ic, length).orEmpty()

    /** null: ứng dụng không trả lời và bàn phím cũng không biết, khác với ô đang trống. */
    private fun textBeforeCursorOrNull(ic: InputConnection?, length: Int): String? {
        if (ic == null || length <= 0) return null
        return runCatching {
            val surrounding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ic.getSurroundingText(length, 0, 0) else null
            if (surrounding != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val end = surrounding.selectionStart.coerceIn(0, surrounding.text.length)
                surrounding.text.subSequence(0, end).toString()
            } else {
                ic.getTextBeforeCursor(length, 0)?.toString()
            }
        }.getOrNull()
    }

    private fun getTextAfterCursorCompat(ic: InputConnection?, length: Int): String {
        if (ic == null || length <= 0) return ""
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val surrounding = ic.getSurroundingText(0, length, 0)
                if (surrounding != null) {
                    val start = surrounding.selectionEnd.coerceIn(0, surrounding.text.length)
                    surrounding.text.subSequence(start, surrounding.text.length).toString()
                } else {
                    ic.getTextAfterCursor(length, 0)?.toString().orEmpty()
                }
            } else {
                ic.getTextAfterCursor(length, 0)?.toString().orEmpty()
            }
        }.getOrDefault("")
    }

    private fun resolveDynamicDateMacro(token: String): String? {
        val viLocale = Locale.forLanguageTag("vi-VN")
        return when (token.trim().lowercase(Locale.ROOT)) {
            "@ngay", "@date" -> SimpleDateFormat("dd/MM/yyyy", viLocale).format(Date())
            "@gio", "@time" -> SimpleDateFormat("HH:mm", viLocale).format(Date())
            "@ngaygio", "@now" -> SimpleDateFormat("dd/MM/yyyy HH:mm", viLocale).format(Date())
            else -> null
        }
    }

    /**
     * Zero-IPC fast read from [editorShadow] when typing fast or when the host app is lagging.
     * Falls back to Binder IPC only after an idle pause on a responsive host.
     */
    private fun peekLocalBeforeCursor(ic: InputConnection?, length: Int): String {
        if (length <= 0) return ""
        val preferShadow = hostLagBreaker.isHostLagging ||
            ipcActor.hasPendingWrites() ||
            editorShadow.isRecentlyEdited() ||
            isEditorTailFresh()
        if (preferShadow) {
            editorShadow.peekBeforeCursor(length)?.let { return it }
            if (hostLagBreaker.isHostLagging) return localTypedTail.takeLast(length)
        }
        return getTextBeforeCursorCompat(ic, length)
    }

    private fun recordLearnedAndBigram(word: String) {
        val clean = word.trim()
        val allowLearn = !isPrivacyActive() && fieldType == KeyboardFieldType.NORMAL
        touchHabitTracker.onWordCommitted(spatialModel, allowLearn = allowLearn)
        if (!allowLearn || !com.example.engine.PersonalLearningEngine.isSafeToLearn(clean)) return

        // Extract real 2-word context before cursor (zero-regex, supports all 10 languages + Viet-Eng code-switching)
        val recentWords = com.example.engine.PersonalLearningEngine.extractLastWordsBeforeCursor(localTypedTail, maxWords = 3)
        val prevWord = when {
            recentWords.size >= 2 && recentWords.last().equals(clean, ignoreCase = true) -> recentWords[recentWords.size - 2]
            lastCommittedWordForBigram.isNotEmpty() && !clean.contains(' ') -> lastCommittedWordForBigram
            recentWords.isNotEmpty() && !recentWords.last().equals(clean, ignoreCase = true) -> recentWords.last()
            else -> null
        }
        val prevPrevWord = when {
            recentWords.size >= 3 && recentWords.last().equals(clean, ignoreCase = true) -> recentWords[recentWords.size - 3]
            recentWords.size >= 2 && prevWord != null && recentWords.last().equals(prevWord, ignoreCase = true) -> recentWords[recentWords.size - 2]
            else -> null
        }

        // O(1) lock-free update in PersonalLearningEngine — ZERO UI-thread HashMap cloning!
        personalLearning.recordCommitted(clean, prevWord = prevWord, prevPrevWord = prevPrevWord)

        synchronized(learningBatchLock) {
            pendingLearnedWords.add(clean)
            if (prevWord != null && !clean.contains(' ')) pendingLearnedBigrams.add(prevWord to clean)
        }
        scheduleLearningDiskFlush()
        lastCommittedWordForBigram = clean.substringAfterLast(' ')
    }

    private fun queueRecentEmojisDiskFlush(updated: List<String>) {
        synchronized(learningBatchLock) {
            pendingRecentEmojisToSave = updated
        }
        scheduleLearningDiskFlush()
    }

    private fun scheduleLearningDiskFlush() {
        learningFlushJob?.cancel()
        learningFlushJob = imeScope.launch {
            delay(2500L)
            flushPendingLearningToDisk()
        }
    }

    private fun flushPendingLearningToDisk() {
        learningFlushJob?.cancel()
        learningFlushJob = null
        val wordsBatch: List<String>
        val bigramsBatch: List<Pair<String, String>>
        val emojisToSave: List<String>?
        synchronized(learningBatchLock) {
            if (pendingLearnedWords.isEmpty() && pendingLearnedBigrams.isEmpty() && pendingRecentEmojisToSave == null) return
            wordsBatch = pendingLearnedWords.toList()
            bigramsBatch = pendingLearnedBigrams.toList()
            emojisToSave = pendingRecentEmojisToSave
            pendingLearnedWords.clear()
            pendingLearnedBigrams.clear()
            pendingRecentEmojisToSave = null
        }
        imeScope.launch(historyDispatcher + NonCancellable) {
            if (wordsBatch.isNotEmpty() || bigramsBatch.isNotEmpty()) {
                runCatching {
                    val (savedWords, savedBigrams) = mirror.recordLearnedBatch(wordsBatch, bigramsBatch)
                    learnedWords = savedWords
                    if (savedBigrams != null) personalBigrams = savedBigrams.toWeightedBigrams()
                }
            }
            if (emojisToSave != null) {
                runCatching { mirror.saveRecentEmojis(emojisToSave) }
            }
        }
    }

    private fun Map<String, List<String>>.toWeightedBigrams(): Map<String, Map<String, Int>> {
        return mapValues { (_, list) ->
            list.mapIndexed { idx, word -> word to (list.size - idx) }.toMap()
        }
    }

    private fun isMinimalDeltaEnabledForCurrentLang(): Boolean {
        if (featurePrefs.useComposingUnderline) return false
        return activeLanguage != KeyboardLanguage.KO &&
            activeLanguage != KeyboardLanguage.JA &&
            activeLanguage != KeyboardLanguage.ZH
    }

    /** Dựng lại từ đang gõ theo đúng chữ đang nằm trước con trỏ. */
    private fun rebuildComposingFromEditor(ic: InputConnection) {
        val word = ComposingBufferRecovery.extractWordAtCursor(getTextBeforeCursorCompat(ic, 32), "")?.word.orEmpty()
        viState = VietnameseCompositionState(rawKeys = word, displayText = word)
        composingWord = word
        isMinimalDeltaWordActive = word.isNotEmpty()
    }

    /**
     * Thay từ đang gõ trong ứng dụng. Trả về false khi chữ trước con trỏ không còn khớp:
     * lúc đó [typed] được chèn nguyên để không mất phím, và từ đang gõ được dựng lại.
     */
    private fun updateActiveWordInEditor(ic: InputConnection, prevWord: String, newWord: String, typed: String = ""): Boolean {
        var applied = true
        val renderedPrev = renderForEditor(prevWord)
        val renderedNew = renderForEditor(newWord)
        val renderedTyped = renderForEditor(typed)
        val expectedEnd = if (currentSelEnd >= 0) {
            (currentSelEnd - renderedPrev.length + renderedNew.length).coerceAtLeast(0)
        } else {
            -1
        }
        if (isMinimalDeltaEnabledForCurrentLang()) {
            isMinimalDeltaWordActive = newWord.isNotEmpty()
            cursorSyncGuard.onBeforeImeEdit(renderedNew, expectedCursorEnd = expectedEnd)
            val shouldVerify = !hostLagBreaker.isHostLagging && !isEditorTailFresh() && renderedPrev.isNotEmpty()
            applied = if (ic is TrackedConnection) {
                ic.applyComposingDelta(renderedPrev, renderedNew, verifyTail = shouldVerify)
            } else {
                MinimalDeltaCommit.applyAtomicDelta(ic, renderedPrev, renderedNew, verifyTail = shouldVerify)
            }
            if (applied) {
                editorTailTrusted = true
                lastEditorCommitUptimeMs = android.os.SystemClock.uptimeMillis()
            } else {
                editorTailTrusted = false
                if (renderedTyped.isNotEmpty()) ic.commitText(renderedTyped, 1)
                rebuildComposingFromEditor(ic)
            }
            cursorSyncGuard.onAfterImeEdit()
        } else {
            isMinimalDeltaWordActive = false
            cursorSyncGuard.onBeforeImeEdit(renderedNew, expectedCursorEnd = expectedEnd)
            InputConnectionQuirks.runBatchEdit(ic) {
                if (renderedNew.isEmpty()) {
                    ic.setComposingText("", 1)
                    ic.finishComposingText()
                } else {
                    ic.setComposingText(renderedNew, 1)
                }
            }
            cursorSyncGuard.onAfterImeEdit()
        }
        return applied
    }

    private fun scheduleSuggestionsRefresh() {
        suggestionRefreshJob?.cancel()
        suggestionRefreshJob = imeScope.launch {
            delay(16L)
            refreshSuggestions()
        }
    }

    private fun resetAllComposingStates(finishNativeComposing: Boolean = true) {
        val hadNativeSpan = !isMinimalDeltaWordActive && composingWord.isNotEmpty()
        viState = VietnameseCompositionState()
        composingWord = ""
        isMinimalDeltaWordActive = false
        touchHabitTracker.reset()
        if (finishNativeComposing && (hadNativeSpan || featurePrefs.useComposingUnderline)) {
            runCatching { currentInputConnection?.finishComposingText() }
        }
    }

    private fun commitComposingRaw() {
        val ic = currentInputConnection ?: return
        if (composingWord.isNotEmpty()) {
            val finalText = when (activeLanguage) {
                KeyboardLanguage.JA -> JapaneseRomajiEngine.flushTrailingN(composingWord, featurePrefs.katakanaMode)
                KeyboardLanguage.ZH -> ChinesePinyinEngine.getCandidates(composingWord).firstOrNull() ?: composingWord
                KeyboardLanguage.VI -> if (featurePrefs.consonantShorthandEnabled) {
                    VietnameseInputEngine.expandFinalConsonantShorthand(composingWord)
                } else {
                    composingWord
                }
                else -> composingWord
            }
            val renderedComposing = renderForEditor(composingWord)
            val renderedFinal = renderForEditor(finalText)
            if (isMinimalDeltaWordActive) {
                if (renderedFinal != renderedComposing) {
                    MinimalDeltaCommit.applyAtomicDelta(ic, renderedComposing, renderedFinal, verifyTail = !isEditorTailFresh())
                }
            } else {
                ic.commitText(renderedFinal, 1)
            }
            resetAllComposingStates()
        }
    }

    private fun updateAutoCapitalization() {
        if (shiftState == ShiftState.CAPS_LOCK) return
        if (!featurePrefs.autoCapitalization || isSensitiveField ||
            fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI
        ) {
            shiftState = ShiftState.OFF
            syncShiftBooleansFromState()
            return
        }
        val shadowTail = if (hostLagBreaker.isHostLagging || ipcActor.hasPendingWrites() || editorShadow.isRecentlyEdited() || isEditorTailFresh()) {
            editorShadow.peekBeforeCursor(4)
        } else {
            null
        }
        val before = shadowTail
            ?: if (isEditorTailFresh() && localTypedTail.isNotEmpty()) {
                localTypedTail.takeLast(4)
            } else if (hostLagBreaker.isHostLagging) {
                localTypedTail.takeLast(4)
            } else {
                textBeforeCursorOrNull(currentInputConnection, 4)
            }
        val shouldCap = before != null && (before.isEmpty() ||
            before.endsWith("\n") ||
            before.endsWith(". ") ||
            before.endsWith("! ") ||
            before.endsWith("? "))
        shiftState = if (shouldCap) ShiftState.AUTO_SHIFT else ShiftState.OFF
        syncShiftBooleansFromState()
    }

    private data class ComputedSuggestions(
        val rawKeys: String?,
        val amount: AmountChip?,
        val mathChip: String?,
        val matchingShortcut: String?,
        val spellFix: String?,
        val emoji: String?,
        val smartCompose: String?,
        val suggestions: List<String>
    )

    private fun applySuggestionsAtomic(computed: ComputedSuggestions) {
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            rawKeysChip = computed.rawKeys
            amountChip = computed.amount
            mathResultChip = computed.mathChip
            matchingShortcut = computed.matchingShortcut
            spellFix = computed.spellFix
            emojiPrediction = computed.emoji
            smartComposeChip = computed.smartCompose
            localSuggestions = computed.suggestions
        }
    }

    private fun refreshSuggestions() {
        val gen = ++suggestionGeneration
        suggestionComputeJob?.cancel()
        if (isSensitiveField || isExamSuggestionsHidden()) {
            applySuggestionsAtomic(ComputedSuggestions(null, null, null, null, null, null, null, emptyList()))
            return
        }

        // Context-aware Email / URL chips
        if (fieldType == KeyboardFieldType.EMAIL) {
            applySuggestionsAtomic(
                ComputedSuggestions(null, null, null, null, null, null, null, listOf("@gmail.com", "@yahoo.com", "@outlook.com", ".vn"))
            )
            return
        }
        if (fieldType == KeyboardFieldType.URI) {
            applySuggestionsAtomic(
                ComputedSuggestions(null, null, null, null, null, null, null, listOf("https://", ".com", ".vn", ".org"))
            )
            return
        }

        val snapComposing = composingWord
        val snapRawKeys = viState.rawKeys
        val snapAutoRestored = viState.autoRestored
        val snapActiveLang = activeLanguage
        if (snapActiveLang != KeyboardLanguage.VI && snapActiveLang != KeyboardLanguage.EN) {
            warmMultiLangLexiconAsync(snapActiveLang)
        }
        if (snapActiveLang == KeyboardLanguage.ZH && snapComposing.isNotEmpty()) {
            applySuggestionsAtomic(
                ComputedSuggestions(null, null, null, null, null, null, null, ChinesePinyinEngine.getCandidates(snapComposing))
            )
            return
        }
        if (snapActiveLang == KeyboardLanguage.JA && snapComposing.isNotEmpty()) {
            applySuggestionsAtomic(
                ComputedSuggestions(
                    null, null, null, null, null, null, null,
                    JapaneseRomajiEngine.getKanjiCandidates(snapComposing, featurePrefs.katakanaMode)
                )
            )
            return
        }

        // Zero-blocking context read: read local shadow first; NEVER stall Main Thread on host Binder IPC!
        val shadowBefore = editorShadow.peekBeforeCursor(48)
        val initialBeforeText = when {
            shadowBefore != null && (hostLagBreaker.isHostLagging || ipcActor.hasPendingWrites() || editorShadow.isRecentlyEdited() || isEditorTailFresh()) ->
                shadowBefore
            isEditorTailFresh() && snapComposing.isNotEmpty() && localTypedTail.isNotEmpty() ->
                localTypedTail
            shadowBefore != null ->
                shadowBefore
            localTypedTail.isNotEmpty() ->
                localTypedTail
            else ->
                null
        }
        val rawIcForBgRead = if (initialBeforeText == null && !hostLagBreaker.isHostLagging) {
            (currentInputConnection as? TrackedConnection)?.raw ?: currentInputConnection
        } else {
            null
        }
        val snapFieldType = fieldType
        val snapSettings = settings
        val snapPrefs = featurePrefs
        val snapShortcuts = shortcuts
        val snapLearned = learnedWords
        val snapBlocked = blockedSuggestions
        val snapSuppressed = recentlySuppressedWords.toSet()
        val snapBigrams = personalBigrams
        val snapIsStart = shiftState == ShiftState.AUTO_SHIFT
        val snapPrevCommitted = lastCommittedWordForBigram
        val lang = if (snapActiveLang == KeyboardLanguage.EN) {
            LanguageMode.EN
        } else {
            LanguageMode.fromRaw(snapSettings.languageMode)
        }

        suggestionComputeJob = imeScope.launch {
            if (snapComposing.isNotEmpty()) {
                delay(22L)
            }
            if (gen != suggestionGeneration) return@launch
            val computed = withContext(Dispatchers.Default) {
                val beforeText = initialBeforeText
                    ?: getTextBeforeCursorCompat(rawIcForBgRead, 48)
                val evaluatedMath = if (FastTextTables.combinedEndsWithEquals(beforeText, snapComposing)) {
                    val combined = beforeText + snapComposing
                    com.example.engine.InlineMicroTools.evaluateVndExpression(combined)
                        ?: VietnameseDictionary.evaluateInlineMath(combined)
                } else {
                    null
                }
                var mathOut = evaluatedMath?.let { "= $it" }
                var amountOut: AmountChip? = null
                if (snapFieldType == KeyboardFieldType.NORMAL) {
                    val typed = if (snapComposing.isNotEmpty() && !beforeText.endsWith(snapComposing)) {
                        beforeText + snapComposing
                    } else {
                        beforeText
                    }
                    amountOut = TypingAssists.amount(typed)
                    if (mathOut == null) mathOut = amountOut?.formatted
                }
                val rawKeysOut = if (snapActiveLang == KeyboardLanguage.VI) {
                    TypingAssists.rawKeysChoice(snapComposing, snapRawKeys)
                } else {
                    null
                }
                val shortcutOut = com.example.engine.InlineMicroTools.resolveDateTimeToken(snapComposing)
                    ?: resolveDynamicDateMacro(snapComposing)
                    ?: VietnameseInputEngine.findMatchingShortcut(snapComposing, snapShortcuts)?.expansion
                val spellOut = if (snapSettings.autoSpellCheck &&
                    (snapActiveLang == KeyboardLanguage.VI || snapActiveLang == KeyboardLanguage.EN)
                ) {
                    VietnameseInputEngine.suggestAutoCorrection(snapComposing, lang)
                } else {
                    null
                }
                val lastWordsBefore = com.example.engine.PersonalLearningEngine.extractLastWordsBeforeCursor(beforeText, maxWords = 3)
                val lastCommitted = lastWordsBefore.lastOrNull() ?: FastTextTables.lastWordTrimmed(beforeText)
                val prevPrevCommitted = if (lastWordsBefore.size >= 2) lastWordsBefore[lastWordsBefore.size - 2] else null
                val emojiMatch = if (snapPrefs.emojiSuggestionsEnabled && snapFieldType == KeyboardFieldType.NORMAL) {
                    VietnameseDictionary.predictEmojiMatch(beforeText, snapComposing)
                } else {
                    null
                }
                activeEmojiMatch = emojiMatch
                val emojiOut = emojiMatch?.emoji
                val smartOut = if (snapComposing.isEmpty() && snapPrefs.nextWordPredictionEnabled) {
                    VietnameseDictionary.suggestPhraseCompletion(beforeText, lang)
                } else {
                    null
                }
                val freeFormViAlt = if (snapActiveLang == KeyboardLanguage.VI && snapAutoRestored && snapComposing.isNotEmpty()) {
                    VietnameseInputEngine.freeFormVietnameseAlternative(
                        rawKeys = snapRawKeys,
                        mode = InputMethodMode.fromRaw(snapSettings.inputMethod),
                        modernTonePlacement = snapPrefs.modernTonePlacement
                    )
                } else {
                    null
                }
                val personalCandidates = if (snapComposing.isNotEmpty()) {
                    personalLearning.topCompletions(snapComposing, limit = 2)
                } else if (snapPrefs.nextWordPredictionEnabled && lastCommitted.isNotEmpty()) {
                    personalLearning.topNextWords(lastCommitted, prevPrevCommitted, limit = 3)
                } else {
                    emptyList()
                }
                val abbrevCandidates = if (snapComposing.isNotEmpty() &&
                    (snapActiveLang != KeyboardLanguage.VI || snapPrefs.vietnameseSlangExpandEnabled)
                ) {
                    com.example.engine.AbbreviationEngine.expandCandidates(
                        typedWord = snapComposing,
                        previousWord = lastCommitted.ifEmpty { null },
                        language = snapActiveLang,
                        extraOverrides = com.example.data.DictionaryPackManager.getExtraAbbreviations(snapActiveLang)
                    )
                } else {
                    emptyList()
                }
                val packWordMatches = if (snapComposing.isNotEmpty()) {
                    com.example.data.DictionaryPackManager.predictFromInstalledPack(snapActiveLang, snapComposing, limit = 4)
                } else if (lastCommitted.isNotEmpty()) {
                    com.example.data.DictionaryPackManager.getExtraBigrams(snapActiveLang)[lastCommitted.lowercase(Locale.ROOT)].orEmpty()
                } else {
                    emptyList()
                }
                val multiLangMatches: List<String> = if (snapActiveLang != KeyboardLanguage.VI && snapActiveLang != KeyboardLanguage.EN) {
                    if (snapComposing.isNotEmpty()) {
                        if (snapActiveLang == KeyboardLanguage.TH) {
                            com.example.engine.MultiLangLexiconStore.predictThaiWithSuffix(snapComposing, limit = 5).second
                        } else {
                            com.example.engine.MultiLangLexiconStore.predictWord(snapActiveLang, snapComposing, limit = 5)
                        }
                    } else if (lastCommitted.isNotEmpty() && snapPrefs.nextWordPredictionEnabled) {
                        com.example.engine.MultiLangLexiconStore.lookupBigram(snapActiveLang, lastCommitted).take(5)
                    } else {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
                val listOut = if (snapComposing.isEmpty() && (beforeText.isBlank() || !snapPrefs.nextWordPredictionEnabled)) {
                    emptyList()
                } else if (snapActiveLang != KeyboardLanguage.VI && snapActiveLang != KeyboardLanguage.EN) {
                    (personalCandidates + abbrevCandidates + multiLangMatches + packWordMatches)
                        .distinctBy { it.lowercase(Locale.ROOT) }
                        .take(5)
                } else {
                    val decodePrev = snapPrevCommitted.ifEmpty { lastCommitted }.ifEmpty { null }
                    val decodedEntries = if (snapComposing.isNotEmpty() &&
                        (snapActiveLang == KeyboardLanguage.VI || snapActiveLang == KeyboardLanguage.EN)
                    ) {
                        OnDeviceDecoderEngine.decode(
                            typedWord = snapComposing,
                            previousWord = decodePrev,
                            languageMode = lang,
                            autocorrectLevel = snapPrefs.autocorrectLevel,
                            splitMissingSpace = snapPrefs.splitMissingSpaceEnabled,
                            isStartOfSentence = snapIsStart,
                            learnedWords = snapLearned,
                            blockedSuggestions = snapBlocked,
                            recentlySuppressedWords = snapSuppressed,
                            spatialModel = spatialModel
                        )
                    } else {
                        emptyList()
                    }
                    if (snapComposing.isNotEmpty() &&
                        (snapActiveLang == KeyboardLanguage.VI || snapActiveLang == KeyboardLanguage.EN)
                    ) {
                        val prePostFix = if (snapPrefs.postCorrectionEnabled &&
                            snapPrefs.autocorrectLevel >= 2 &&
                            snapPrevCommitted.isNotEmpty()
                        ) {
                            OnDeviceDecoderEngine.checkPostCorrection(snapPrevCommitted, snapComposing)
                        } else {
                            null
                        }
                        speculativeDecodeCache.put(
                            typedWord = snapComposing,
                            previousWord = decodePrev,
                            languageMode = lang,
                            autocorrectLevel = snapPrefs.autocorrectLevel,
                            splitMissingSpace = snapPrefs.splitMissingSpaceEnabled,
                            isStartOfSentence = snapIsStart,
                            decoded = decodedEntries,
                            fallbackAutoFix = spellOut,
                            postFixForPrevWord = prePostFix
                        )
                    }
                    val decodedCandidates = decodedEntries.map { it.word }
                    val dictSuggestions = VietnameseDictionary.getSuggestions(
                        fullText = beforeText,
                        composingWord = snapComposing,
                        shortcuts = snapShortcuts,
                        languageMode = lang,
                        autoSpellCheck = snapSettings.autoSpellCheck,
                        learnedWords = snapLearned,
                        blockedWords = snapBlocked,
                        blockOffensive = snapPrefs.blockOffensiveWords,
                        includeEmoji = false,
                        personalBigrams = snapBigrams,
                        vietnameseSlangExpandEnabled = snapPrefs.vietnameseSlangExpandEnabled
                    )
                    val combined = ArrayList<String>(10)
                    if (freeFormViAlt != null) combined.add(freeFormViAlt)
                    combined.addAll(personalCandidates)
                    combined.addAll(abbrevCandidates)
                    combined.addAll(decodedCandidates)
                    combined.addAll(packWordMatches)
                    combined.addAll(dictSuggestions)
                    combined
                        .distinctBy { it.lowercase(Locale.ROOT) }
                        .take(5)
                }
                ComputedSuggestions(
                    rawKeys = rawKeysOut,
                    amount = amountOut,
                    mathChip = mathOut,
                    matchingShortcut = shortcutOut,
                    spellFix = spellOut,
                    emoji = emojiOut,
                    smartCompose = smartOut,
                    suggestions = listOut
                )
            }
            if (gen == suggestionGeneration) {
                applySuggestionsAtomic(computed)
            }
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
        val noPersonalized = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        } else {
            false
        }
        return isTextPassword || isNumPassword || noPersonalized
    }

    private fun detectFieldType(info: EditorInfo?): KeyboardFieldType {
        if (info == null) return KeyboardFieldType.NORMAL
        val inputClass = info.inputType and InputType.TYPE_MASK_CLASS
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        return when (inputClass) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> KeyboardFieldType.NUMBER_PHONE
            InputType.TYPE_CLASS_TEXT -> when (variation) {
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> KeyboardFieldType.EMAIL
                InputType.TYPE_TEXT_VARIATION_URI -> KeyboardFieldType.URI
                else -> KeyboardFieldType.NORMAL
            }
            else -> KeyboardFieldType.NORMAL
        }
    }

    private fun detectImeAction(info: EditorInfo?): Pair<KeyboardImeAction, Int> {
        if (info == null) return KeyboardImeAction.NEWLINE to EditorInfo.IME_ACTION_NONE
        val isMultiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (isMultiLine && (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return KeyboardImeAction.NEWLINE to EditorInfo.IME_ACTION_NONE
        }
        val actionId = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val kind = when (actionId) {
            EditorInfo.IME_ACTION_SEARCH -> KeyboardImeAction.SEARCH
            EditorInfo.IME_ACTION_SEND -> KeyboardImeAction.SEND
            EditorInfo.IME_ACTION_GO -> KeyboardImeAction.GO
            EditorInfo.IME_ACTION_NEXT -> KeyboardImeAction.NEXT
            EditorInfo.IME_ACTION_DONE -> KeyboardImeAction.DONE
            else -> KeyboardImeAction.NEWLINE
        }
        return kind to actionId
    }
}

internal fun dropLastCodePoint(text: String): String {
    if (text.isEmpty()) return text
    val lastIdx = text.length - 1
    return if (lastIdx > 0 && Character.isLowSurrogate(text[lastIdx]) && Character.isHighSurrogate(text[lastIdx - 1])) {
        text.substring(0, lastIdx - 1)
    } else {
        text.substring(0, lastIdx)
    }
}
