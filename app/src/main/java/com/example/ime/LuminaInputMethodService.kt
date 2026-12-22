package com.example.ime

import android.Manifest
import android.app.ActivityManager
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.util.Size
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.data.ensureAppCheckConfigured
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartExtractor
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeySoundProfile
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.LocalKeyboardMirror
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.ChinesePinyinEngine
import com.example.engine.Hangul2BeolsikEngine
import com.example.engine.JapaneseRomajiEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MorseCodeEngine
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseDictionary
import com.example.engine.VietnameseInputEngine
import com.example.ui.LiquidGlassKeyboard
import com.example.ui.theme.LuminaKeyTheme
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
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null
    private var toneGenerator: ToneGenerator? = null

    private var settings by mutableStateOf(KeyboardSettings())
    private var featurePrefs by mutableStateOf(GboardFeaturePrefs())
    private var activeLanguage by mutableStateOf(KeyboardLanguage.VI)
    private var shortcuts by mutableStateOf<List<TextShortcut>>(emptyList())
    private var recentEmojis by mutableStateOf<List<String>>(emptyList())
    private var clipboardItems by mutableStateOf<List<ClipboardItem>>(emptyList())
    private var learnedWords by mutableStateOf<Map<String, Int>>(emptyMap())
    private var personalBigrams by mutableStateOf<Map<String, Map<String, Int>>>(emptyMap())
    private var blockedSuggestions by mutableStateOf<Set<String>>(emptySet())
    private var customStickers by mutableStateOf<List<String>>(emptyList())
    private var customGifs by mutableStateOf<List<String>>(emptyList())

    private var freshClipboardChip by mutableStateOf<String?>(null)
    private var freshClipboardPastePayload by mutableStateOf<String?>(null)
    private var freshClipboardItem by mutableStateOf<ClipboardItem?>(null)
    private var lastSyncedSystemClipKey: String? = null
    private var clipboardSyncJob: Job? = null

    // Composition states across engines + Morse buffer
    private var viState = VietnameseCompositionState()
    private var composingWord by mutableStateOf("")
    private var morseBuffer by mutableStateOf("")

    // Editor & keyboard state
    private var lastEditorKey: String? = null
    private var fieldType by mutableStateOf(KeyboardFieldType.NORMAL)
    private var imeAction by mutableStateOf(KeyboardImeAction.NEWLINE)
    private var rawImeActionId: Int = EditorInfo.IME_ACTION_NONE
    private var isShifted by mutableStateOf(true)
    private var isCapsLock by mutableStateOf(false)
    private var isSymbolsLayer by mutableStateOf(false)
    private var panelMode by mutableStateOf(KeyboardPanelMode.NONE)
    private var isToolbarPinned by mutableStateOf(true)
    private var isSensitiveField by mutableStateOf(false)
    private var isSelectionActive by mutableStateOf(false)
    private var currentSelStart: Int = -1
    private var currentSelEnd: Int = -1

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
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var undoHistoryEntries by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var canUndoState by mutableStateOf(false)
    private var canRedoState by mutableStateOf(false)

    // API 30+ Inline Autofill / Passkey / OTP suggestions
    private var inlineSuggestionViews by mutableStateOf<List<View>>(emptyList())

    // In-IME AI, Translate & Handwriting OCR state
    private var aiAssistState by mutableStateOf<AiAssistUiState>(AiAssistUiState.Idle)
    private var aiTargetHadSelection: Boolean = false
    private var aiSourceLength: Int = 0
    private var aiOriginalSourceText: String = ""
    private var inlineTranslateState by mutableStateOf(InlineTranslateState())
    private var translateJob: Job? = null
    private var aiJob: Job? = null
    private var isRecognizingHandwriting by mutableStateOf(false)
    private var handwritingStatus by mutableStateOf<String?>(null)

    // True Floating Window state & bounds for TOUCHABLE_INSETS_REGION
    private var rootComposeView: ComposeView? = null
    private var floatingXFraction by mutableFloatStateOf(0.08f)
    private var floatingYFraction by mutableFloatStateOf(0.52f)
    private var floatingWidthFraction by mutableFloatStateOf(0.84f)
    private var isNearBottomDock by mutableStateOf(false)
    private var floatingWindowRect: AndroidRect = AndroidRect()
    private var lastWindowWidthPx: Float = 1080f
    private var lastWindowHeightPx: Float = 2200f

    // Real-time system clipboard observer & SharedPreferences live sync listener
    private var clipboardManager: ClipboardManager? = null
    private val primaryClipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        imeScope.launch {
            syncSystemClipboardIfAllowed()
        }
    }
    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        imeScope.launch {
            reloadLocalConfig()
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        runCatching { ensureAppCheckConfigured(applicationContext) }

        mirror = LocalKeyboardMirror(applicationContext)
        mirror.registerChangeListener(prefsChangeListener)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        clipboardManager = (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.also { cm ->
            runCatching { cm.addPrimaryClipChangedListener(primaryClipChangedListener) }
        }

        // Auto-detect weak / low-RAM phones on first run
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
            mirror.ensureLiteModeAutoDetected(am.isLowRamDevice)
        }

        voiceController = VoiceInputController(
            context = applicationContext,
            onFinalText = ::handleVoiceFinalText,
            onVoiceCommand = ::handleVoiceCommand
        )
        reloadLocalConfig()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest {
        val density = resources.displayMetrics.density
        val minSize = Size((68 * density).roundToInt(), (32 * density).roundToInt())
        val maxSize = Size((260 * density).roundToInt(), (42 * density).roundToInt())
        val styleBundle = Bundle().apply {
            putStringArrayList(
                "androidx.autofill.inline.ui.version:key",
                arrayListOf("androidx.autofill.inline.ui.version:v1")
            )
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
                    if (contentView != null) {
                        collected.add(contentView)
                        inlineSuggestionViews = collected.toList()
                    }
                }
            }
        }
        return true
    }

    override fun onWindowShown() {
        super.onWindowShown()
        applyFloatingWindowLayout(featurePrefs.floatingKeyboardMode)
        syncSystemClipboardIfAllowed()
        // Android 10-15 clipboard focus gate retry after IME window gains focus
        imeScope.launch {
            delay(180L)
            syncSystemClipboardIfAllowed()
        }
    }

    private fun applyFloatingWindowLayout(floating: Boolean) {
        val heightMode = if (floating) {
            ViewGroup.LayoutParams.MATCH_PARENT
        } else {
            ViewGroup.LayoutParams.WRAP_CONTENT
        }
        window?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, heightMode)
        rootComposeView?.let { cv ->
            val lp = cv.layoutParams
            if (lp == null || lp.height != heightMode || lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                cv.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightMode)
            }
        }
        window?.window?.decorView?.requestLayout()
    }

    override fun onComputeInsets(outInsets: Insets) {
        if (featurePrefs.floatingKeyboardMode) {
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
                val wPx = (decorW * floatingWidthFraction.coerceIn(0.68f, 0.96f)).roundToInt()
                val left = (floatingXFraction * decorW).roundToInt().coerceIn(0, (decorW - wPx).coerceAtLeast(0))
                val estH = (decorH * 0.38f).roundToInt().coerceIn(320, decorH)
                val top = (floatingYFraction * decorH).roundToInt().coerceIn(0, (decorH - estH).coerceAtLeast(0))
                outInsets.touchableRegion.set(AndroidRect(left, top, left + wPx, top + estH))
            }
        } else {
            super.onComputeInsets(outInsets)
        }
    }

    override fun onCreateInputView(): View {
        window?.window?.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                if (featurePrefs.floatingKeyboardMode) {
                    ViewGroup.LayoutParams.MATCH_PARENT
                } else {
                    ViewGroup.LayoutParams.WRAP_CONTENT
                }
            )
            setContent {
                val voiceState by voiceController.state.collectAsStateWithLifecycle()
                val showAi = !isSensitiveField && !settings.incognitoMode && !settings.offlinePrivacyMode

                LuminaKeyTheme(settings = settings, featurePrefs = featurePrefs) {
                    if (featurePrefs.floatingKeyboardMode) {
                        // True full-screen transparent overlay for floating keyboard
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val density = LocalDensity.current
                            val maxWpx = with(density) { maxWidth.toPx() }.coerceAtLeast(360f)
                            val maxHpx = with(density) { maxHeight.toPx() }.coerceAtLeast(640f)
                            lastWindowWidthPx = maxWpx
                            lastWindowHeightPx = maxHpx

                            val widthFrac = floatingWidthFraction.coerceIn(0.68f, 0.96f)
                            val floatWidthDp = maxWidth * widthFrac
                            val floatWidthPx = maxWpx * widthFrac
                            val offsetX = (floatingXFraction * maxWpx)
                                .coerceIn(0f, (maxWpx - floatWidthPx).coerceAtLeast(0f))
                            val offsetY = (floatingYFraction * maxHpx)
                                .coerceIn(
                                    with(density) { 24.dp.toPx() },
                                    (maxHpx - with(density) { 240.dp.toPx() }).coerceAtLeast(24f)
                                )

                            // Magnetic bottom dock target pill shown when dragging near bottom edge (authentic Gboard)
                            if (isNearBottomDock) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Dock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "  Thả để gắn lại bàn phím vào cạnh dưới",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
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
                                        if (nextRect != floatingWindowRect) {
                                            floatingWindowRect = nextRect
                                            window?.window?.decorView?.requestLayout()
                                        }
                                    }
                            ) {
                                KeyboardContent(voiceState = voiceState, showAi = showAi)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            KeyboardContent(voiceState = voiceState, showAi = showAi)
                        }
                    }
                }
            }
        }
        rootComposeView = composeView
        applyFloatingWindowLayout(featurePrefs.floatingKeyboardMode)

        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
        return composeView
    }

    @androidx.compose.runtime.Composable
    private fun KeyboardContent(
        voiceState: VoiceInputState,
        showAi: Boolean
    ) {
        LiquidGlassKeyboard(
            settings = settings,
            featurePrefs = featurePrefs,
            activeLanguage = activeLanguage,
            fieldType = fieldType,
            imeAction = imeAction,
            isShifted = isShifted,
            isCapsLock = isCapsLock,
            isSymbolsLayer = isSymbolsLayer,
            panelMode = panelMode,
            isToolbarPinned = isToolbarPinned,
            isSensitiveField = isSensitiveField,
            isSelectionActive = isSelectionActive,
            canUndo = canUndoState,
            canRedo = canRedoState,
            undoHistoryEntries = undoHistoryEntries,
            composingWord = composingWord,
            morseBuffer = morseBuffer,
            suggestions = localSuggestions,
            aiSuggestions = emptyList(),
            spellFix = spellFix,
            matchingShortcutExpansion = matchingShortcut,
            mathResultChip = mathResultChip,
            emojiPrediction = emojiPrediction,
            smartComposeChip = smartComposeChip,
            freshClipboardChip = freshClipboardChip,
            freshClipboardIsImage = freshClipboardItem?.isImage == true,
            inlineSuggestionViews = inlineSuggestionViews,
            lastDeletedWordUndo = lastDeletedWordUndo,
            isFetchingAiSuggestions = false,
            isRecognizingHandwriting = isRecognizingHandwriting,
            handwritingStatus = handwritingStatus,
            aiAssistState = aiAssistState,
            inlineTranslateState = inlineTranslateState,
            voiceState = voiceState,
            recentEmojis = recentEmojis,
            shortcuts = shortcuts,
            clipboardItems = clipboardItems,
            customStickers = customStickers,
            customGifs = customGifs,
            learnedWords = learnedWords,
            personalBigrams = personalBigrams,
            lastCommittedWord = lastCommittedWordForBigram,
            showAiControls = showAi,
            isNearBottomDock = isNearBottomDock,
            onCharKey = ::handleCharKey,
            onDirectAccent = ::handleDirectAccent,
            onMorseSymbol = ::handleMorseSymbol,
            onPunctuationKey = ::handlePunctuation,
            onGlideWord = ::handleGlideWord,
            onBackspace = { handleBackspace(isRepeat = false) },
            onBackspaceRepeat = { handleBackspace(isRepeat = true) },
            onDeleteWords = ::handleDeleteWords,
            onUndo = ::handleUndo,
            onRedo = ::handleRedo,
            onRestoreUndoEntry = ::handleRestoreHistoryEntry,
            onSpace = ::handleSpace,
            onCursorMove = ::handleCursorMove,
            onCursorMove2D = ::handleCursorMove2D,
            onEnter = ::handleEnter,
            onShift = ::handleShift,
            onInvokeTool = ::handleInvokeTool,
            onTogglePinTool = ::handleTogglePinTool,
            onSelectPanel = ::handleSelectPanel,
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
            onCycleLanguage = ::handleCycleLanguage,
            onSelectLanguage = ::handleSelectLanguage,
            onSwitchInputMethodPicker = {
                runCatching {
                    (getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker()
                }
            },
            onToggleKatakana = {
                featurePrefs = featurePrefs.copy(katakanaMode = !featurePrefs.katakanaMode)
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onSetOneHanded = { mode ->
                settings = settings.copy(oneHandedMode = mode.name)
                mirror.saveSettings(settings)
            },
            onMergeSplitKeyboard = {
                featurePrefs = featurePrefs.copy(splitKeyboardMode = false)
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onToggleFloating = ::toggleFloatingMode,
            onFloatingDragDelta = { dx, dy ->
                val maxW = lastWindowWidthPx.coerceAtLeast(360f)
                val maxH = lastWindowHeightPx.coerceAtLeast(640f)
                floatingXFraction = (floatingXFraction + dx / maxW)
                    .coerceIn(0f, (1f - floatingWidthFraction).coerceAtLeast(0f))
                floatingYFraction = (floatingYFraction + dy / maxH).coerceIn(0.04f, 0.84f)
                isNearBottomDock = floatingYFraction > 0.72f
            },
            onFloatingWidthDelta = { dx ->
                val maxW = lastWindowWidthPx.coerceAtLeast(360f)
                floatingWidthFraction = (floatingWidthFraction + dx / maxW).coerceIn(0.68f, 0.96f)
                floatingXFraction = floatingXFraction.coerceIn(0f, (1f - floatingWidthFraction).coerceAtLeast(0f))
            },
            onFloatingDragEnd = {
                if (isNearBottomDock) {
                    isNearBottomDock = false
                    toggleFloatingMode()
                } else {
                    featurePrefs = featurePrefs.copy(
                        floatingXFraction = floatingXFraction,
                        floatingYFraction = floatingYFraction,
                        floatingWidthFraction = floatingWidthFraction
                    )
                    mirror.saveGboardFeaturePrefs(featurePrefs)
                }
            },
            onHeightScaleChange = { scale ->
                settings = settings.copy(keyboardHeightScale = scale.toDouble().coerceIn(0.8, 1.3))
                mirror.saveSettings(settings)
            },
            onBottomLiftChange = { liftDp ->
                featurePrefs = featurePrefs.copy(bottomLiftDp = liftDp.coerceIn(0, 56))
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onSetGlobalSkinTone = { tone ->
                featurePrefs = featurePrefs.copy(globalEmojiSkinTone = tone)
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onVoiceToggle = ::handleVoiceToggle,
            onSuggestionClick = ::handleSuggestionPicked,
            onBlockSuggestion = { word ->
                blockedSuggestions = mirror.blockSuggestion(word)
                refreshSuggestions()
            },
            onEmojiClick = ::handleEmojiSelected,
            onSendMedia = ::sendRichMediaFile,
            onQuickShortcutInsert = ::handleQuickShortcutInsert,
            onClipboardPaste = ::handleClipboardPaste,
            onClipboardPasteImage = { item ->
                item.imagePath?.let { path ->
                    sendRichMediaFile(File(path), item.mimeType ?: "image/png", item.text.ifBlank { "Hình ảnh" })
                }
                freshClipboardChip = null
                freshClipboardPastePayload = null
                freshClipboardItem = null
            },
            onClipboardTogglePin = { id -> clipboardItems = mirror.togglePinClipboardItem(id) },
            onClipboardDelete = { id -> clipboardItems = mirror.deleteClipboardItem(id) },
            onClipboardBulkPin = { ids -> clipboardItems = mirror.pinClipboardItems(ids, pinned = true) },
            onClipboardBulkDelete = { ids -> clipboardItems = mirror.deleteClipboardItems(ids) },
            onClipboardAddManual = { text -> clipboardItems = mirror.addClipboardItem(text = text, pinned = true) },
            onClipboardPinCurrentSelection = ::handlePinCurrentSelectionOrClipboard,
            onClipboardClearUnpinned = {
                clipboardItems = mirror.clearUnpinnedClipboardItems()
                freshClipboardChip = null
                freshClipboardPastePayload = null
                freshClipboardItem = null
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
                    handleClipboardPaste(fresh?.text ?: freshClipboardChip!!)
                }
                freshClipboardChip = null
                freshClipboardPastePayload = null
                freshClipboardItem = null
            },
            onTextEditAction = ::handleTextEditAction,
            onTranslateSelectSource = { lang ->
                inlineTranslateState = inlineTranslateState.copy(sourceLang = lang)
                triggerInlineTranslateDebounced()
            },
            onTranslateSelectTarget = { lang ->
                inlineTranslateState = inlineTranslateState.copy(targetLang = lang)
                triggerInlineTranslateDebounced()
            },
            onTranslateSwap = {
                inlineTranslateState = inlineTranslateState.copy(
                    sourceLang = inlineTranslateState.targetLang,
                    targetLang = inlineTranslateState.sourceLang
                )
                triggerInlineTranslateDebounced()
            },
            onTranslateInsert = ::handleInsertInlineTranslation,
            onTranslateClear = {
                translateJob?.cancel()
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
            onRunAiAction = ::handleRunAiAction,
            onRunCustomAiEdit = ::handleRunCustomAiEdit,
            onQuickAiFix = ::handleQuickAiFix,
            onApplyAiResult = ::handleApplyAiResult,
            onDismissAi = {
                aiJob?.cancel()
                aiAssistState = AiAssistUiState.Idle
                panelMode = KeyboardPanelMode.NONE
            },
            onPlayKeySound = ::playCustomKeySound,
            onTriggerHaptic = ::triggerCustomHaptic
        )
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        reloadLocalConfig()
        resetAllComposingStates()
        morseBuffer = ""

        val editorKey = "${editorInfo?.packageName.orEmpty()}:${editorInfo?.fieldId ?: 0}"
        if (editorKey != lastEditorKey) {
            lastEditorKey = editorKey
            undoStack.clear()
            redoStack.clear()
            undoHistoryEntries = emptyList()
            canUndoState = false
            canRedoState = false
            lastGlidedWordLength = 0
            lastGlidedWordText = null
            lastGlidedCandidates = emptyList()
            lastCommittedWordForBigram = ""
            inlineSuggestionViews = emptyList()
        }

        isToolbarPinned = true
        isSymbolsLayer = false
        isSelectionActive = false
        currentSelStart = editorInfo?.initialSelStart ?: -1
        currentSelEnd = editorInfo?.initialSelEnd ?: -1
        if (currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd) {
            isSelectionActive = true
        }
        lastDeletedWordUndo = null
        lastAutoCorrectionPair = null
        lastAutoSpaceInserted = false
        aiAssistState = AiAssistUiState.Idle

        isSensitiveField = detectSensitiveInput(editorInfo)
        fieldType = detectFieldType(editorInfo)
        val (actionKind, rawAction) = detectImeAction(editorInfo)
        imeAction = actionKind
        rawImeActionId = rawAction

        panelMode = if (fieldType == KeyboardFieldType.NUMBER_PHONE) {
            KeyboardPanelMode.NUMPAD
        } else {
            KeyboardPanelMode.NONE
        }

        updateAutoCapitalization()
        syncSystemClipboardIfAllowed()
        refreshSuggestions()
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
        currentSelStart = newSelStart
        currentSelEnd = newSelEnd
        isSelectionActive = newSelStart != newSelEnd

        // If user selected text or moved cursor outside our composing span, reset composing cleanly so Backspace never desyncs!
        if (composingWord.isNotEmpty()) {
            val cursorLeftSpan = candidatesStart >= 0 && (newSelStart < candidatesStart || newSelEnd > candidatesEnd)
            val noActiveSpan = candidatesStart == -1 && candidatesEnd == -1
            if (isSelectionActive || cursorLeftSpan) {
                resetAllComposingStates()
            } else if (noActiveSpan) {
                val tail = runCatching {
                    currentInputConnection?.getTextBeforeCursor(composingWord.length, 0)?.toString()
                }.getOrNull()
                if (tail != composingWord) {
                    resetAllComposingStates()
                }
            }
        }
        if (composingWord.isEmpty() && !isSelectionActive) {
            updateAutoCapitalization()
            // Word Re-Edit: refresh contextual suggestions when cursor jumps into an existing word
            if (oldSelStart != newSelStart) {
                refreshSuggestions()
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.stopListening()
        translateJob?.cancel()
        aiJob?.cancel()
        clipboardSyncJob?.cancel()
        commitComposingRaw()
        inlineSuggestionViews = emptyList()
        ClipboardImageStore.trimMemory()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        ClipboardImageStore.trimMemory()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        ClipboardImageStore.trimMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { mirror.unregisterChangeListener(prefsChangeListener) }
        runCatching { clipboardManager?.removePrimaryClipChangedListener(primaryClipChangedListener) }
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        imeScope.cancel()
        voiceController.release()
        ClipboardImageStore.trimMemory()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    private fun reloadLocalConfig() {
        settings = mirror.loadSettings()
        featurePrefs = mirror.loadGboardFeaturePrefs()
        ClipboardImageStore.setLiteModeCap(featurePrefs.litePerformanceMode)
        activeLanguage = KeyboardLanguage.fromCode(featurePrefs.activeLanguageCode)
        floatingXFraction = featurePrefs.floatingXFraction
        floatingYFraction = featurePrefs.floatingYFraction
        floatingWidthFraction = featurePrefs.floatingWidthFraction.coerceIn(0.68f, 0.96f)
        shortcuts = mirror.loadShortcuts()
        recentEmojis = mirror.loadRecentEmojis()
        clipboardItems = mirror.loadClipboardItems()
        learnedWords = mirror.loadLearnedWords()
        personalBigrams = mirror.loadPersonalBigrams().toWeightedBigrams()
        blockedSuggestions = mirror.loadBlockedSuggestions()
        customStickers = mirror.loadCustomStickers()
        customGifs = mirror.loadCustomGifs()
    }

    private fun triggerCustomHaptic(isLightTick: Boolean) {
        if (!settings.hapticFeedback) return
        val strength = featurePrefs.vibrationStrength.coerceIn(0.05f, 1.0f)
        val vib = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val durationMs = if (isLightTick) 8L else (10L + (strength * 14f).roundToInt().toLong())
                val amplitude = (strength * if (isLightTick) 130f else 235f).roundToInt().coerceIn(1, 255)
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(if (isLightTick) 8L else (10L + (strength * 14f).roundToInt().toLong()))
            }
        }
    }

    private fun playCustomKeySound() {
        if (!featurePrefs.keypressSoundEnabled) return
        val am = audioManager ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val volume = featurePrefs.keypressVolume.coerceIn(0.05f, 1.0f)
        val profile = runCatching { KeySoundProfile.valueOf(featurePrefs.keySoundProfile) }
            .getOrDefault(KeySoundProfile.SYSTEM)
        runCatching {
            when (profile) {
                KeySoundProfile.SYSTEM -> am.playSoundEffect(AudioManager.FX_KEY_CLICK, volume)
                KeySoundProfile.MECHANICAL -> {
                    am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
                }
                KeySoundProfile.WOOD -> {
                    am.playSoundEffect(AudioManager.FX_KEYPRESS_SPACEBAR, volume)
                }
                KeySoundProfile.BUBBLE -> {
                    val tg = toneGenerator ?: ToneGenerator(
                        AudioManager.STREAM_SYSTEM,
                        (volume * 45f).roundToInt().coerceIn(5, 50)
                    ).also { toneGenerator = it }
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP, 18)
                }
            }
        }
    }

    private fun toggleFloatingMode() {
        val nextFloating = !featurePrefs.floatingKeyboardMode
        featurePrefs = featurePrefs.copy(
            floatingKeyboardMode = nextFloating,
            floatingXFraction = floatingXFraction,
            floatingYFraction = floatingYFraction,
            floatingWidthFraction = floatingWidthFraction
        )
        mirror.saveGboardFeaturePrefs(featurePrefs)
        if (!nextFloating) {
            floatingWindowRect.setEmpty()
            isNearBottomDock = false
        }
        applyFloatingWindowLayout(nextFloating)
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
                featurePrefs = featurePrefs.copy(splitKeyboardMode = !featurePrefs.splitKeyboardMode)
                mirror.saveGboardFeaturePrefs(featurePrefs)
                panelMode = KeyboardPanelMode.NONE
            }
            GboardToolId.RESIZE -> handleSelectPanel(KeyboardPanelMode.RESIZE)
            GboardToolId.NUMPAD -> handleSelectPanel(KeyboardPanelMode.NUMPAD)
            GboardToolId.HANDWRITING -> handleSelectPanel(KeyboardPanelMode.HANDWRITING)
            GboardToolId.QUICK_SHORTCUTS -> handleSelectPanel(KeyboardPanelMode.QUICK_SHORTCUTS)
            GboardToolId.INCOGNITO -> {
                settings = settings.copy(incognitoMode = !settings.incognitoMode)
                mirror.saveSettings(settings)
                panelMode = KeyboardPanelMode.NONE
                refreshSuggestions()
            }
            GboardToolId.SETTINGS -> {
                panelMode = KeyboardPanelMode.NONE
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

    private fun handleSelectPanel(target: KeyboardPanelMode) {
        val next = if (panelMode == target) KeyboardPanelMode.NONE else target
        if (next == KeyboardPanelMode.CLIPBOARD) {
            syncSystemClipboardIfAllowed()
            clipboardItems = mirror.loadClipboardItems()
        }
        if (next == KeyboardPanelMode.HANDWRITING) {
            handwritingStatus = null
        }
        panelMode = next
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

    private fun syncSystemClipboardIfAllowed() {
        if (isSensitiveField || settings.incognitoMode || !featurePrefs.clipboardHistoryEnabled) {
            freshClipboardChip = null
            freshClipboardPastePayload = null
            freshClipboardItem = null
            return
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val isSensitiveClip = clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true
            if (isSensitiveClip) return

            val clipTimestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                clip.description.timestamp
            } else {
                0L
            }
            val item = clip.getItemAt(0)
            val uri = item?.uri
            val hasImage = uri != null && (
                clip.description.hasMimeType("image/*") ||
                    contentResolver.getType(uri)?.startsWith("image/") == true ||
                    runCatching { contentResolver.getStreamTypes(uri, "image/*")?.isNotEmpty() == true }.getOrDefault(false)
                )

            if (hasImage && uri != null) {
                val key = "uri:$uri:$clipTimestamp"
                if (key != lastSyncedSystemClipKey) {
                    lastSyncedSystemClipKey = key
                    clipboardSyncJob?.cancel()
                    clipboardSyncJob = imeScope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            ClipboardImageStore.saveClipboardImageFromUri(applicationContext, uri)
                        }
                        if (saved != null) {
                            clipboardItems = mirror.addClipboardImageItem(
                                imagePath = saved.first,
                                mimeType = saved.second,
                                label = "Ảnh vừa chép",
                                pinned = false
                            )
                            val latest = clipboardItems.firstOrNull { it.imagePath == saved.first }
                            freshClipboardItem = latest
                            freshClipboardChip = "Dán ảnh vừa sao chép"
                            freshClipboardPastePayload = null
                        }
                    }
                }
                return
            }

            val text = item?.coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isEmpty() || ClipboardSmartExtractor.isRawContentUriPollution(text)) return
            val txtKey = "txt:${text.hashCode()}:${text.length}:$clipTimestamp"
            if (txtKey != lastSyncedSystemClipKey) {
                lastSyncedSystemClipKey = txtKey
                clipboardItems = mirror.addClipboardItem(text = text, pinned = false)
                val latest = clipboardItems.firstOrNull { !it.isImage && it.text == text.take(2000) }
                freshClipboardItem = latest
                val (chipLabel, pastePayload) = ClipboardSmartExtractor.buildFreshBarChip(text)
                freshClipboardChip = chipLabel
                freshClipboardPastePayload = pastePayload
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
                "Ô nhập này chưa hỗ trợ dán hình ảnh/GIF trực tiếp.",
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
                Toast.makeText(this, "Ứng dụng này từ chối tệp media.", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Không thể gửi hình ảnh vào ứng dụng này.", Toast.LENGTH_SHORT).show()
        }
    }

    // --- Core Character, Multi-Language, Laban Key & Morse Handling ---

    private fun handleCharKey(rawChar: Char) {
        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        lastAutoCorrectionPair = null
        lastAutoSpaceInserted = false
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()
        freshClipboardChip = null
        freshClipboardPastePayload = null
        freshClipboardItem = null
        inlineSuggestionViews = emptyList()

        // Route into Inline Translate bar when active
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            handleTranslateChar(rawChar)
            return
        }

        // Bypass Telex/VNI in sensitive, Email, or URL fields so addresses never get Vietnamese accents!
        if (isSensitiveField || fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) {
            val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
            ic.commitText(ch.toString(), 1)
            if (!isCapsLock) isShifted = false
            isToolbarPinned = false
            refreshSuggestions()
            return
        }

        when (activeLanguage) {
            KeyboardLanguage.VI -> {
                val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
                val mode = InputMethodMode.fromRaw(settings.inputMethod)
                val langMode = LanguageMode.fromRaw(settings.languageMode)
                viState = VietnameseInputEngine.processKey(
                    state = viState,
                    typedChar = ch,
                    mode = mode,
                    languageMode = langMode,
                    modernTonePlacement = featurePrefs.modernTonePlacement,
                    autoRestoreEnglish = featurePrefs.autoRestoreEnglish,
                    telexAdvancedEnabled = featurePrefs.telexAdvancedEnabled,
                    consonantShorthandEnabled = featurePrefs.consonantShorthandEnabled
                )
                composingWord = viState.displayText
                ic.setComposingText(composingWord, 1)
            }

            KeyboardLanguage.KO -> {
                composingWord = Hangul2BeolsikEngine.processJamo(composingWord, rawChar)
                ic.setComposingText(composingWord, 1)
            }

            KeyboardLanguage.JA -> {
                composingWord = JapaneseRomajiEngine.processChar(
                    currentWord = composingWord,
                    typedChar = rawChar,
                    katakanaMode = featurePrefs.katakanaMode
                )
                ic.setComposingText(composingWord, 1)
            }

            KeyboardLanguage.ZH -> {
                composingWord += rawChar.lowercaseChar()
                ic.setComposingText(composingWord, 1)
            }

            else -> {
                val ch = if (activeLanguage == KeyboardLanguage.TH) {
                    rawChar
                } else if (isShifted || isCapsLock) {
                    rawChar.uppercaseChar()
                } else {
                    rawChar.lowercaseChar()
                }
                composingWord += ch
                ic.setComposingText(composingWord, 1)
            }
        }

        if (!isCapsLock) isShifted = false
        isToolbarPinned = false
        refreshSuggestions()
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
            viState = viState.copy(displayText = updated)
            composingWord = updated
            ic.setComposingText(composingWord, 1)
            refreshSuggestions()
        }
    }

    /**
     * Gboard Accessibility Morse Code input ('.' dot, '-' dash, or ' ' commit symbol).
     */
    private fun handleMorseSymbol(symbol: Char) {
        val ic = currentInputConnection ?: return
        when (symbol) {
            '.', '-' -> {
                if (morseBuffer.length < 7) {
                    morseBuffer += symbol
                    isToolbarPinned = false
                    refreshSuggestions()
                }
            }
            else -> {
                if (morseBuffer.isNotEmpty()) {
                    val decoded = MorseCodeEngine.decode(morseBuffer)
                    if (decoded != null) {
                        val out = if (isShifted || isCapsLock) decoded.uppercase() else decoded
                        ic.commitText(out, 1)
                        if (!isCapsLock) isShifted = false
                    }
                    morseBuffer = ""
                    refreshSuggestions()
                } else {
                    handleSpace()
                }
            }
        }
    }

    private fun handleTranslateChar(rawChar: Char) {
        val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
        val updatedComp = if (activeLanguage == KeyboardLanguage.VI) {
            VietnameseInputEngine.processChar(
                currentWord = inlineTranslateState.composingWord,
                typedChar = ch,
                mode = InputMethodMode.fromRaw(settings.inputMethod),
                languageMode = LanguageMode.fromRaw(settings.languageMode),
                modernTonePlacement = featurePrefs.modernTonePlacement
            )
        } else {
            inlineTranslateState.composingWord + ch
        }
        inlineTranslateState = inlineTranslateState.copy(composingWord = updatedComp)
        if (!isCapsLock) isShifted = false
        triggerInlineTranslateDebounced()
    }

    /**
     * ROCK-SOLID GBOARD BACKSPACE PIPELINE:
     * 1. Active selection (via getSelectedText OR onUpdateSelection span) -> finishComposingText + KEYCODE_DEL
     *    deletes the ENTIRE selection in 1 tap across EVERY Android EditText, WebView, Chrome, Zalo, Compose field!
     * 2. Active composing word -> atomic batch edit with engine-accurate backspace (Vietnamese/Hangul/JA/ZH),
     *    explicitly clearing composing span when empty (zero phantom underline / zero duplication!).
     * 3. Just auto-corrected (single tap) -> 1-tap Undo Auto-Correct back to raw typed word.
     * 4. Multi-code-unit grapheme cluster (😂, 👍🏻, 🇻🇳, 👨‍👩‍👧‍👦) -> atomic deleteSurroundingText(graphemeLen, 0).
     * 5. Single character OR editors where getTextBeforeCursor returns null/empty -> universal KEYCODE_DEL!
     */
    private fun handleBackspace(isRepeat: Boolean = false) {
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            val st = inlineTranslateState
            inlineTranslateState = when {
                st.composingWord.isNotEmpty() -> st.copy(composingWord = st.composingWord.dropLast(1))
                st.inputText.isNotEmpty() -> st.copy(inputText = st.inputText.dropLast(1))
                else -> st
            }
            triggerInlineTranslateDebounced()
            return
        }

        val ic = currentInputConnection ?: return

        // 0. Active Morse buffer backspace
        if (morseBuffer.isNotEmpty()) {
            morseBuffer = morseBuffer.dropLast(1)
            refreshSuggestions()
            return
        }

        // 1. Check active selection FIRST (both getSelectedText AND tracked selection range for WebView/Chrome/Compose!)
        val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull()
        val hasTrackedSelection = isSelectionActive ||
            (currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd)
        if (!selected.isNullOrEmpty() || hasTrackedSelection) {
            if (!selected.isNullOrEmpty()) {
                pushUndo(selected, label = "Xóa chọn")
                lastDeletedWordUndo = selected.take(64)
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

        // 2. Active composing word backspace (batched, zero desync!)
        if (composingWord.isNotEmpty()) {
            when (activeLanguage) {
                KeyboardLanguage.VI -> {
                    viState = VietnameseInputEngine.processBackspace(viState)
                    composingWord = viState.displayText
                }
                KeyboardLanguage.KO -> {
                    composingWord = Hangul2BeolsikEngine.processBackspace(composingWord)
                }
                KeyboardLanguage.JA -> {
                    composingWord = composingWord.dropLast(1)
                }
                KeyboardLanguage.ZH -> {
                    composingWord = composingWord.dropLast(1)
                }
                else -> {
                    composingWord = composingWord.dropLast(1)
                }
            }
            ic.beginBatchEdit()
            if (composingWord.isEmpty()) {
                ic.setComposingText("", 1)
                ic.finishComposingText()
            } else {
                ic.setComposingText(composingWord, 1)
            }
            ic.endBatchEdit()
            if (!isRepeat) refreshSuggestions()
            return
        }

        // 2b. Gboard Smart Glide Word-Delete: 1-tap Backspace immediately after Glide deletes the whole glided word!
        if (!isRepeat && lastGlidedWordLength > 0 && lastGlidedWordText != null) {
            val expectedLen = lastGlidedWordLength
            val glidedCopy = lastGlidedWordText!!
            val beforeGlided = getTextBeforeCursorCompat(ic, expectedLen + 2)
            lastGlidedWordLength = 0
            lastGlidedWordText = null
            lastGlidedCandidates = emptyList()
            if (beforeGlided.endsWith(glidedCopy)) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(glidedCopy.length, 0)
                ic.endBatchEdit()
                pushUndo(glidedCopy, label = "Lướt chữ")
                lastDeletedWordUndo = glidedCopy.trim().take(64)
                updateAutoCapitalization()
                refreshSuggestions()
                return
            }
        }

        // 3. Undo Auto-Correct on single-tap Backspace (Gboard behavior)
        val autoFix = lastAutoCorrectionPair
        if (!isRepeat && autoFix != null && featurePrefs.undoAutoCorrectOnBackspace) {
            val (rawTyped, correctedOut) = autoFix
            val expectedSuffix = "$correctedOut "
            val before = getTextBeforeCursorCompat(ic, expectedSuffix.length + 2)
            if (before.endsWith(expectedSuffix)) {
                lastAutoCorrectionPair = null
                ic.beginBatchEdit()
                ic.deleteSurroundingText(expectedSuffix.length, 0)
                ic.commitText("$rawTyped ", 1)
                ic.endBatchEdit()
                refreshSuggestions()
                return
            }
            lastAutoCorrectionPair = null
        }

        // 4. Synchronous grapheme-cluster-safe deletion with official sendDownUpKeyEvents(KEYCODE_DEL) fallback!
        // Works across standard EditText, Compose TextField, Chrome, WebView, password fields, and Emoji clusters.
        lastAutoSpaceInserted = false
        val before = getTextBeforeCursorCompat(ic, 16)
        if (before.isEmpty()) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        } else {
            val graphemeLen = lastGraphemeClusterLength(before)
            val deleted = ic.deleteSurroundingText(graphemeLen, 0)
            if (!deleted) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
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

    private fun handleDeleteWords(wordCount: Int) {
        val ic = currentInputConnection ?: return
        if (wordCount <= 0) return

        val removed = StringBuilder()
        var remaining = wordCount

        ic.beginBatchEdit()
        try {
            if (composingWord.isNotEmpty()) {
                removed.append(composingWord)
                resetAllComposingStates()
                ic.setComposingText("", 1)
                ic.finishComposingText()
                remaining--
            }

            if (remaining > 0) {
                val before = runCatching { ic.getTextBeforeCursor(160, 0)?.toString() }.getOrNull().orEmpty()
                if (before.isNotEmpty()) {
                    var idx = before.length
                    while (remaining > 0 && idx > 0) {
                        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
                        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
                        remaining--
                    }
                    val deleteLen = before.length - idx
                    if (deleteLen > 0) {
                        val deletedText = before.substring(idx)
                        ic.deleteSurroundingText(deleteLen, 0)
                        removed.insert(0, deletedText)
                    }
                }
            }
        } finally {
            ic.endBatchEdit()
        }

        val totalDeleted = removed.toString()
        if (totalDeleted.isNotEmpty()) {
            pushUndo(totalDeleted)
            lastDeletedWordUndo = totalDeleted.take(64)
        }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleSpace() {
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            val st = inlineTranslateState
            inlineTranslateState = st.copy(
                inputText = st.inputText + st.composingWord + " ",
                composingWord = ""
            )
            triggerInlineTranslateDebounced()
            return
        }

        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()
        val now = SystemClock.uptimeMillis()

        // Morse Code commit
        if (morseBuffer.isNotEmpty()) {
            handleMorseSymbol(' ')
            return
        }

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
            val dynamicMacro = resolveDynamicDateMacro(out)
            if (dynamicMacro != null) {
                out = dynamicMacro
                lastAutoCorrectionPair = rawWord to out
            } else {
                val sc = VietnameseInputEngine.findMatchingShortcut(out, shortcuts)
                if (sc != null) {
                    out = sc.expansion
                    lastAutoCorrectionPair = rawWord to out
                } else if (settings.autoSpellCheck) {
                    val fixed = VietnameseInputEngine.suggestAutoCorrection(out, lang)
                    if (fixed != null && fixed != out) {
                        out = fixed
                        lastAutoCorrectionPair = rawWord to out
                    }
                }
            }
            ic.commitText("$out ", 1)
            recordLearnedAndBigram(out)
            resetAllComposingStates()
            lastAutoSpaceInserted = true
            lastSpaceTimestampMs = now
        } else {
            // Double-space -> ". " (Gboard standard, skipped in Email/URI/Number/Password & after decimal digits!)
            val before = getTextBeforeCursorCompat(ic, 4)
            val prevChar = if (before.length >= 2) before[before.length - 2] else ' '
            if (featurePrefs.doubleSpacePeriod &&
                !isSensitiveField &&
                fieldType == KeyboardFieldType.NORMAL &&
                (now - lastSpaceTimestampMs) in 40L..420L &&
                before.length >= 2 &&
                before.endsWith(" ") &&
                prevChar.isLetter()
            ) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                ic.endBatchEdit()
                lastSpaceTimestampMs = 0L
                lastAutoSpaceInserted = true
                if (featurePrefs.autoCapitalization) isShifted = true
            } else {
                ic.commitText(" ", 1)
                lastSpaceTimestampMs = now
                lastAutoSpaceInserted = false
            }
        }

        if (isSymbolsLayer && featurePrefs.autoReturnFromSymbols) {
            isSymbolsLayer = false
        }
        refreshSuggestions()
    }

    private fun handlePunctuation(symbol: String) {
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            val st = inlineTranslateState
            inlineTranslateState = st.copy(
                inputText = st.inputText + st.composingWord + symbol,
                composingWord = ""
            )
            triggerInlineTranslateDebounced()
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
                    val resolved = dyn ?: sc?.expansion ?: if (settings.autoSpellCheck) {
                        VietnameseInputEngine.suggestAutoCorrection(expandedBase, lang) ?: expandedBase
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
            ic.commitText(if (addTrailingSpace) "$finalWord$symbol " else "$finalWord$symbol", 1)
            resetAllComposingStates()
            lastAutoSpaceInserted = addTrailingSpace
        } else {
            // Smart Punctuation Spacing: strip auto-inserted trailing space before , . ! ? ; :
            if (featurePrefs.smartPunctuationSpacing &&
                lastAutoSpaceInserted &&
                fieldType == KeyboardFieldType.NORMAL &&
                VietnameseInputEngine.shouldStripPrecedingSpace(symbol)
            ) {
                val before = getTextBeforeCursorCompat(ic, 2)
                ic.beginBatchEdit()
                if (before.endsWith(" ")) {
                    ic.deleteSurroundingText(1, 0)
                }
                ic.commitText("$symbol ", 1)
                ic.endBatchEdit()
                lastAutoSpaceInserted = true
            } else {
                ic.commitText(symbol, 1)
                lastAutoSpaceInserted = false
            }
        }

        if (symbol == "=") {
            isToolbarPinned = false
        }
        if (featurePrefs.autoCapitalization && (symbol == "." || symbol == "!" || symbol == "?")) {
            isShifted = true
        }
        refreshSuggestions()
    }

    private fun handleEnter() {
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            handleInsertInlineTranslation()
            return
        }
        val ic = currentInputConnection ?: return
        if (morseBuffer.isNotEmpty()) {
            handleMorseSymbol(' ')
        }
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
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        if (isSymbolsLayer && featurePrefs.autoReturnFromSymbols) {
            isSymbolsLayer = false
        }
        if (featurePrefs.autoCapitalization) isShifted = true
        lastCommittedWordForBigram = ""
        refreshSuggestions()
    }

    /**
     * Gboard Shift:
     * - If text is selected -> cycles case (lower -> Title -> UPPER -> lower)!
     * - Double-tap within 380ms -> locks CapsLock!
     */
    private fun handleShift() {
        val ic = currentInputConnection
        val selected = ic?.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty()) {
            val cycled = VietnameseInputEngine.cycleTextCase(selected)
            pushUndo(selected, label = "Đổi kiểu chữ")
            ic.commitText(cycled, 1)
            isSelectionActive = false
            return
        }

        val now = SystemClock.uptimeMillis()
        when {
            isCapsLock -> {
                isCapsLock = false
                isShifted = false
            }
            isShifted && (now - lastShiftTapMs) < 380L -> {
                isCapsLock = true
                isShifted = true
            }
            isShifted -> {
                isShifted = false
            }
            else -> {
                isShifted = true
            }
        }
        lastShiftTapMs = now
    }

    private fun handleGlideWord(candidates: List<String>) {
        if (candidates.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val best = candidates.first()
        val before = getTextBeforeCursorCompat(ic, 2)
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        val chunk = "$sep$best "
        ic.commitText(chunk, 1)
        recordLearnedAndBigram(best)
        lastGlidedWordLength = chunk.length
        lastGlidedWordText = chunk
        lastGlidedCandidates = candidates
        lastAutoSpaceInserted = true
        if (!isCapsLock) isShifted = false
        isToolbarPinned = false
        lastDeletedWordUndo = null
        localSuggestions = candidates
    }

    private fun handleSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        // 0. 1-tap Glide Candidate Swap right after glide
        if (composingWord.isEmpty() && lastGlidedWordText != null && word in lastGlidedCandidates) {
            val prevChunk = lastGlidedWordText!!
            val before = getTextBeforeCursorCompat(ic, prevChunk.length + 2)
            if (before.endsWith(prevChunk)) {
                val leadingSpace = if (prevChunk.startsWith(" ")) " " else ""
                val replacement = "$leadingSpace$word "
                ic.beginBatchEdit()
                ic.deleteSurroundingText(prevChunk.length, 0)
                ic.commitText(replacement, 1)
                ic.endBatchEdit()
                lastGlidedWordText = replacement
                lastGlidedWordLength = replacement.length
                recordLearnedAndBigram(word)
                return
            }
        }
        lastGlidedWordLength = 0
        lastGlidedWordText = null
        lastGlidedCandidates = emptyList()

        // 0b. Morse code candidate chip
        if (morseBuffer.isNotEmpty()) {
            val out = if (isShifted || isCapsLock) word.uppercase() else word
            ic.commitText(out, 1)
            morseBuffer = ""
            if (!isCapsLock) isShifted = false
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
        // 2. Chinese Pinyin Hanzi candidate -> commit without trailing space
        if (activeLanguage == KeyboardLanguage.ZH && composingWord.isNotEmpty()) {
            ic.commitText(word, 1)
            resetAllComposingStates()
            refreshSuggestions()
            return
        }
        // 3. Emoji prediction chip -> commit emoji + space (do not pollute word dictionary)
        val isEmojiChip = word == emojiPrediction
        if (isEmojiChip) {
            commitComposingRaw()
            ic.commitText("$word ", 1)
            if (!isSensitiveField && !settings.incognitoMode) {
                val updated = (listOf(word) + recentEmojis.filterNot { it == word }).take(36)
                recentEmojis = updated
                mirror.saveRecentEmojis(updated)
            }
            lastAutoSpaceInserted = true
            lastDeletedWordUndo = null
            refreshSuggestions()
            return
        }
        val finalWord = resolveDynamicDateMacro(word) ?: word
        ic.commitText("$finalWord ", 1)
        recordLearnedAndBigram(finalWord)
        resetAllComposingStates()
        lastAutoSpaceInserted = true
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleEmojiSelected(emoji: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(emoji, 1)
        if (!isSensitiveField && !settings.incognitoMode) {
            val updated = (listOf(emoji) + recentEmojis.filterNot { it == emoji }).take(36)
            recentEmojis = updated
            mirror.saveRecentEmojis(updated)
        }
    }

    private fun handleClipboardPaste(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
        freshClipboardChip = null
        freshClipboardPastePayload = null
        freshClipboardItem = null
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleQuickShortcutInsert(expansion: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        val resolved = resolveDynamicDateMacro(expansion) ?: expansion
        ic.commitText("$resolved ", 1)
        panelMode = KeyboardPanelMode.NONE
        isToolbarPinned = false
        lastAutoSpaceInserted = true
        refreshSuggestions()
    }

    // --- Undo / Redo Stack + Edit History Log ---

    private fun pushUndo(text: String, label: String = "Đã xóa") {
        if (text.isEmpty()) return
        undoStack.addLast(text)
        while (undoStack.size > 15) undoStack.removeFirst()
        redoStack.clear()
        val preview = text.trim().replace('\n', ' ').take(32)
        if (preview.isNotEmpty()) {
            undoHistoryEntries = (listOf("$label: $preview" to text) +
                undoHistoryEntries.filterNot { it.second == text }).take(8)
        }
        canUndoState = undoStack.isNotEmpty()
        canRedoState = redoStack.isNotEmpty()
    }

    private fun handleUndo() {
        val ic = currentInputConnection ?: return
        val text = if (undoStack.isNotEmpty()) {
            undoStack.removeLast()
        } else {
            lastDeletedWordUndo ?: return
        }
        commitComposingRaw()
        ic.commitText(text, 1)
        redoStack.addLast(text)
        lastDeletedWordUndo = null
        canUndoState = undoStack.isNotEmpty()
        canRedoState = redoStack.isNotEmpty()
        refreshSuggestions()
    }

    private fun handleRedo() {
        val ic = currentInputConnection ?: return
        if (redoStack.isEmpty()) return
        val text = redoStack.removeLast()
        val before = getTextBeforeCursorCompat(ic, text.length + 2)
        if (before.endsWith(text)) {
            ic.deleteSurroundingText(text.length, 0)
            undoStack.addLast(text)
        }
        canUndoState = undoStack.isNotEmpty()
        canRedoState = redoStack.isNotEmpty()
        refreshSuggestions()
    }

    private fun handleRestoreHistoryEntry(text: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText(text, 1)
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    // --- Cursor & 2D Spacebar Trackpad + 4-Way Text Editing ---

    private fun handleCursorMove(delta: Int) {
        handleCursorMove2D(delta, 0)
    }

    private fun handleCursorMove2D(dxSteps: Int, dySteps: Int) {
        if (dxSteps == 0 && dySteps == 0) return
        commitComposingRaw()
        if (dxSteps != 0) {
            val keyCode = if (dxSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            repeat(abs(dxSteps).coerceAtMost(12)) {
                sendDpadKey(keyCode, withShift = false)
            }
        }
        if (dySteps != 0) {
            val keyCode = if (dySteps > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
            repeat(abs(dySteps).coerceAtMost(8)) {
                sendDpadKey(keyCode, withShift = false)
            }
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
                imeScope.launch {
                    delay(150L)
                    syncSystemClipboardIfAllowed()
                }
            }
            TextEditAction.CUT -> {
                ic.performContextMenuAction(android.R.id.cut)
                isSelectionActive = false
                imeScope.launch {
                    delay(150L)
                    syncSystemClipboardIfAllowed()
                }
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
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
    }

    // --- Voice Typing & Commands ---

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
            voiceController.startListening(
                languageMode = LanguageMode.fromRaw(settings.languageMode),
                localeTagOverride = activeLanguage.voiceLocale
            )
        } else {
            Toast.makeText(
                this,
                "Mở Cài đặt LuminaKey để cấp quyền Micro cho nhập giọng nói.",
                Toast.LENGTH_SHORT
            ).show()
            runCatching {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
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

    private fun triggerInlineTranslateDebounced() {
        translateJob?.cancel()
        val sourceText = inlineTranslateState.fullSourceText.trim()
        if (sourceText.isEmpty()) {
            inlineTranslateState = inlineTranslateState.copy(translatedText = "", isTranslating = false, error = null)
            return
        }
        if (isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode) return
        translateJob = imeScope.launch {
            delay(450L)
            inlineTranslateState = inlineTranslateState.copy(isTranslating = true, error = null)
            try {
                val result = aiService.translateInlineText(
                    sourceText = sourceText,
                    sourceLang = inlineTranslateState.sourceLang,
                    targetLang = inlineTranslateState.targetLang,
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.openRouterApiKey,
                    openRouterModel = featurePrefs.openRouterModel
                )
                inlineTranslateState = inlineTranslateState.copy(
                    translatedText = result,
                    isTranslating = false,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                inlineTranslateState = inlineTranslateState.copy(
                    isTranslating = false,
                    error = e.message?.take(110) ?: "Không thể dịch lúc này. Kiểm tra kết nối mạng."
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
        return if (selected.isNotEmpty()) {
            aiTargetHadSelection = true
            aiSourceLength = selected.length
            aiOriginalSourceText = selected
            selected
        } else {
            aiTargetHadSelection = false
            val before = getTextBeforeCursorCompat(ic, 420)
            aiSourceLength = before.length
            aiOriginalSourceText = before
            before.trim()
        }
    }

    private fun handleRunAiAction(action: AiAssistAction) {
        if (isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val sourceText = extractAiSourceText(ic)
        if (sourceText.isEmpty()) {
            aiAssistState = AiAssistUiState.Error(action, "Hãy gõ hoặc bôi đen đoạn văn trước khi dùng Trợ lý AI.")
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
                    openRouterApiKey = featurePrefs.openRouterApiKey,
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
                    e.message?.take(160) ?: "Trợ lý AI tạm bận hoặc mất kết nối. Thử lại sau."
                )
            }
        }
    }

    private fun handleRunCustomAiEdit(instruction: String) {
        if (isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode) return
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val sourceText = extractAiSourceText(ic)
        if (sourceText.isEmpty()) {
            aiAssistState = AiAssistUiState.Error(
                AiAssistAction.CUSTOM_EDIT,
                "Hãy gõ hoặc bôi đen đoạn văn trước khi gửi lệnh AI."
            )
            return
        }

        aiJob?.cancel()
        aiJob = imeScope.launch {
            try {
                aiService.streamCustomEdit(
                    inputText = sourceText,
                    customInstruction = cleanInstruction,
                    languageMode = LanguageMode.fromRaw(settings.languageMode),
                    providerMode = currentAiProviderMode(),
                    openRouterApiKey = featurePrefs.openRouterApiKey,
                    openRouterModel = featurePrefs.openRouterModel
                ).collect { event ->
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
                    e.message?.take(160) ?: "Không thể chạy lệnh AI lúc này."
                )
            }
        }
    }

    private fun handleApplyAiResult() {
        val state = aiAssistState as? AiAssistUiState.Success ?: return
        val ic = currentInputConnection ?: return
        if (aiOriginalSourceText.isNotEmpty()) {
            pushUndo(aiOriginalSourceText, label = "Trước AI")
        }
        ic.beginBatchEdit()
        if (aiTargetHadSelection) {
            ic.commitText(state.resultText, 1)
        } else if (aiSourceLength > 0) {
            ic.deleteSurroundingText(aiSourceLength, 0)
            ic.commitText(state.resultText, 1)
        } else {
            ic.commitText(state.resultText, 1)
        }
        ic.endBatchEdit()
        aiAssistState = AiAssistUiState.Idle
        panelMode = KeyboardPanelMode.NONE
        refreshSuggestions()
    }

    private fun handleRecognizeHandwriting(bitmap: Bitmap) {
        if (isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode) {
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
                    openRouterApiKey = featurePrefs.openRouterApiKey,
                    openRouterModel = featurePrefs.openRouterModel
                )
                if (text.isNotBlank()) {
                    val ic = currentInputConnection
                    commitComposingRaw()
                    ic?.commitText("$text ", 1)
                    handwritingStatus = "Đã chèn: $text"
                } else {
                    handwritingStatus = "Chưa nhận ra chữ, thử viết rõ hơn."
                }
            } catch (_: Exception) {
                handwritingStatus = "Cần kết nối mạng để đọc chữ viết tay AI."
            } finally {
                bitmap.recycle()
                isRecognizingHandwriting = false
            }
        }
    }

    private fun handleSendHandwritingSketch(bitmap: Bitmap) {
        imeScope.launch {
            val file = withContext(Dispatchers.IO) {
                val dir = File(filesDir, "generated_media/sketches").apply { mkdirs() }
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

    // --- Helpers ---

    private fun getTextBeforeCursorCompat(ic: InputConnection?, length: Int): String {
        if (ic == null || length <= 0) return ""
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val surrounding = ic.getSurroundingText(length, 0, 0)
                if (surrounding != null) {
                    val end = surrounding.selectionStart.coerceIn(0, surrounding.text.length)
                    surrounding.text.subSequence(0, end).toString()
                } else {
                    ic.getTextBeforeCursor(length, 0)?.toString().orEmpty()
                }
            } else {
                ic.getTextBeforeCursor(length, 0)?.toString().orEmpty()
            }
        }.getOrDefault("")
    }

    private fun resolveDynamicDateMacro(token: String): String? {
        return when (token.trim().lowercase(Locale.ROOT)) {
            "@ngay", "@date" -> SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date())
            "@gio", "@time" -> SimpleDateFormat("HH:mm", Locale("vi", "VN")).format(Date())
            "@ngaygio", "@now" -> SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")).format(Date())
            else -> null
        }
    }

    private fun recordLearnedAndBigram(word: String) {
        val clean = word.trim()
        if (isSensitiveField || settings.incognitoMode || clean.length < 2) return
        learnedWords = mirror.recordLearnedWord(clean)
        if (lastCommittedWordForBigram.isNotEmpty() && !clean.contains(' ')) {
            personalBigrams = mirror.recordPersonalBigram(lastCommittedWordForBigram, clean).toWeightedBigrams()
        }
        lastCommittedWordForBigram = clean.substringAfterLast(' ')
    }

    private fun Map<String, List<String>>.toWeightedBigrams(): Map<String, Map<String, Int>> {
        return mapValues { (_, list) ->
            list.mapIndexed { idx, word -> word to (list.size - idx) }.toMap()
        }
    }

    private fun resetAllComposingStates() {
        viState = VietnameseCompositionState()
        composingWord = ""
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
            ic.commitText(finalText, 1)
            resetAllComposingStates()
        }
    }

    private fun updateAutoCapitalization() {
        if (isCapsLock) return
        if (!featurePrefs.autoCapitalization || isSensitiveField ||
            fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI
        ) {
            isShifted = false
            return
        }
        val before = getTextBeforeCursorCompat(currentInputConnection, 4)
        isShifted = before.isEmpty() ||
            before.endsWith("\n") ||
            before.endsWith(". ") ||
            before.endsWith("! ") ||
            before.endsWith("? ")
    }

    private fun refreshSuggestions() {
        if (isSensitiveField) {
            localSuggestions = emptyList()
            spellFix = null
            matchingShortcut = null
            mathResultChip = null
            emojiPrediction = null
            smartComposeChip = null
            return
        }

        // Morse preview candidates
        if (morseBuffer.isNotEmpty()) {
            localSuggestions = MorseCodeEngine.previewCandidates(morseBuffer)
            spellFix = null
            matchingShortcut = null
            mathResultChip = null
            emojiPrediction = null
            smartComposeChip = null
            return
        }

        // Context-aware Email / URL chips
        if (fieldType == KeyboardFieldType.EMAIL) {
            localSuggestions = listOf("@gmail.com", "@yahoo.com", "@outlook.com", ".vn")
            spellFix = null
            matchingShortcut = null
            mathResultChip = null
            emojiPrediction = null
            smartComposeChip = null
            return
        }
        if (fieldType == KeyboardFieldType.URI) {
            localSuggestions = listOf("https://", ".com", ".vn", ".org")
            spellFix = null
            matchingShortcut = null
            mathResultChip = null
            emojiPrediction = null
            smartComposeChip = null
            return
        }

        val beforeText = getTextBeforeCursorCompat(currentInputConnection, 48)
        val evaluatedMath = VietnameseDictionary.evaluateInlineMath(beforeText + composingWord)
        mathResultChip = evaluatedMath?.let { "= $it" }

        if (activeLanguage == KeyboardLanguage.ZH && composingWord.isNotEmpty()) {
            localSuggestions = ChinesePinyinEngine.getCandidates(composingWord)
            spellFix = null
            matchingShortcut = null
            emojiPrediction = null
            smartComposeChip = null
            return
        }

        val lang = if (activeLanguage == KeyboardLanguage.EN) {
            LanguageMode.EN
        } else {
            LanguageMode.fromRaw(settings.languageMode)
        }
        matchingShortcut = resolveDynamicDateMacro(composingWord)
            ?: VietnameseInputEngine.findMatchingShortcut(composingWord, shortcuts)?.expansion
        spellFix = if (settings.autoSpellCheck && (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)) {
            VietnameseInputEngine.suggestAutoCorrection(composingWord, lang)
        } else {
            null
        }

        val lastCommittedWord = beforeText.trimEnd()
            .split(Regex("\\s+"))
            .lastOrNull()
            ?.trim('.', ',', '!', '?', ';', ':')
            .orEmpty()
        emojiPrediction = if (featurePrefs.emojiSuggestionsEnabled) {
            VietnameseDictionary.predictEmoji(composingWord, lastCommittedWord)
        } else {
            null
        }
        smartComposeChip = if (composingWord.isEmpty()) {
            VietnameseDictionary.suggestPhraseCompletion(beforeText, lang)
        } else {
            null
        }

        localSuggestions = VietnameseDictionary.getSuggestions(
            fullText = beforeText,
            composingWord = composingWord,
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
