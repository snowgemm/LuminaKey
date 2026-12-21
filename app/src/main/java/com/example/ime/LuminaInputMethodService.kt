package com.example.ime

import android.Manifest
import android.app.ActivityManager
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Rect as AndroidRect
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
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
import com.example.data.configureAppCheck
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.ChinesePinyinEngine
import com.example.engine.Hangul2BeolsikEngine
import com.example.engine.JapaneseRomajiEngine
import com.example.engine.KeyboardLanguage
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

    private var settings by mutableStateOf(KeyboardSettings())
    private var featurePrefs by mutableStateOf(GboardFeaturePrefs())
    private var activeLanguage by mutableStateOf(KeyboardLanguage.VI)
    private var shortcuts by mutableStateOf<List<TextShortcut>>(emptyList())
    private var recentEmojis by mutableStateOf<List<String>>(emptyList())
    private var clipboardItems by mutableStateOf<List<ClipboardItem>>(emptyList())
    private var learnedWords by mutableStateOf<Map<String, Int>>(emptyMap())
    private var blockedSuggestions by mutableStateOf<Set<String>>(emptySet())
    private var customStickers by mutableStateOf<List<String>>(emptyList())
    private var customGifs by mutableStateOf<List<String>>(emptyList())

    private var freshClipboardChip by mutableStateOf<String?>(null)
    private var freshClipboardItem by mutableStateOf<ClipboardItem?>(null)
    private var lastSyncedSystemClipKey: String? = null

    // Composition states across engines
    private var viState = VietnameseCompositionState()
    private var composingWord by mutableStateOf("")

    // Editor & keyboard state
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

    // Suggestions, inline math, emoji prediction, undo/redo, smart punctuation, double-space
    private var localSuggestions by mutableStateOf<List<String>>(emptyList())
    private var spellFix by mutableStateOf<String?>(null)
    private var matchingShortcut by mutableStateOf<String?>(null)
    private var mathResultChip by mutableStateOf<String?>(null)
    private var emojiPrediction by mutableStateOf<String?>(null)
    private var lastDeletedWordUndo by mutableStateOf<String?>(null)
    private var lastSpaceTimestampMs: Long = 0L
    private var lastShiftTapMs: Long = 0L
    private var lastAutoSpaceInserted: Boolean = false
    private var lastAutoCorrectionPair: Pair<String, String>? = null // (rawTyped, correctedOut)
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()
    private var canUndoState by mutableStateOf(false)

    // In-IME AI, Translate & Handwriting OCR state
    private var aiAssistState by mutableStateOf<AiAssistUiState>(AiAssistUiState.Idle)
    private var aiTargetHadSelection: Boolean = false
    private var aiSourceLength: Int = 0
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

    // Real-time system clipboard observer (Gboard instant paste chip behavior)
    private var clipboardManager: ClipboardManager? = null
    private val primaryClipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
        imeScope.launch {
            syncSystemClipboardIfAllowed()
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        runCatching { configureAppCheck(applicationContext, null) }

        mirror = LocalKeyboardMirror(applicationContext)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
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

    override fun onWindowShown() {
        super.onWindowShown()
        applyFloatingWindowLayout(featurePrefs.floatingKeyboardMode)
        syncSystemClipboardIfAllowed()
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
            composingWord = composingWord,
            suggestions = localSuggestions,
            aiSuggestions = emptyList(),
            spellFix = spellFix,
            matchingShortcutExpansion = matchingShortcut,
            mathResultChip = mathResultChip,
            emojiPrediction = emojiPrediction,
            freshClipboardChip = freshClipboardChip,
            freshClipboardIsImage = freshClipboardItem?.isImage == true,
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
            showAiControls = showAi,
            isNearBottomDock = isNearBottomDock,
            onCharKey = ::handleCharKey,
            onPunctuationKey = ::handlePunctuation,
            onGlideWord = ::handleGlideWord,
            onBackspace = { handleBackspace(isRepeat = false) },
            onBackspaceRepeat = { handleBackspace(isRepeat = true) },
            onDeleteWords = ::handleDeleteWords,
            onUndo = ::handleUndo,
            onRedo = ::handleRedo,
            onSpace = ::handleSpace,
            onCursorMove = ::handleCursorMove,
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
            onToggleKatakana = {
                featurePrefs = featurePrefs.copy(katakanaMode = !featurePrefs.katakanaMode)
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onSetOneHanded = { mode ->
                settings = settings.copy(oneHandedMode = mode.name)
                mirror.saveSettings(settings)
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
                freshClipboardItem = null
            },
            onClipboardTogglePin = { id -> clipboardItems = mirror.togglePinClipboardItem(id) },
            onClipboardDelete = { id -> clipboardItems = mirror.deleteClipboardItem(id) },
            onClipboardAddManual = { text -> clipboardItems = mirror.addClipboardItem(text = text, pinned = true) },
            onClipboardPinCurrentSelection = ::handlePinCurrentSelectionOrClipboard,
            onClipboardClearUnpinned = {
                clipboardItems = mirror.clearUnpinnedClipboardItems()
                freshClipboardChip = null
                freshClipboardItem = null
            },
            onClipboardToggleEnabled = { enabled ->
                featurePrefs = featurePrefs.copy(clipboardHistoryEnabled = enabled)
                mirror.saveGboardFeaturePrefs(featurePrefs)
            },
            onPasteFreshClipboard = {
                val fresh = freshClipboardItem
                if (fresh != null && fresh.isImage && fresh.imagePath != null) {
                    sendRichMediaFile(File(fresh.imagePath), fresh.mimeType ?: "image/png", fresh.text)
                } else if (!freshClipboardChip.isNullOrBlank()) {
                    handleClipboardPaste(fresh?.text ?: freshClipboardChip!!)
                }
                freshClipboardChip = null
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
            onApplyAiResult = ::handleApplyAiResult,
            onDismissAi = {
                aiJob?.cancel()
                aiAssistState = AiAssistUiState.Idle
                panelMode = KeyboardPanelMode.NONE
            },
            onPlayKeySound = {
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
            }
        )
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        reloadLocalConfig()
        resetAllComposingStates()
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
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.stopListening()
        translateJob?.cancel()
        aiJob?.cancel()
        commitComposingRaw()
        ClipboardImageStore.trimMemory()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        ClipboardImageStore.trimMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { clipboardManager?.removePrimaryClipChangedListener(primaryClipChangedListener) }
        imeScope.cancel()
        voiceController.release()
        ClipboardImageStore.trimMemory()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    private fun reloadLocalConfig() {
        settings = mirror.loadSettings()
        featurePrefs = mirror.loadGboardFeaturePrefs()
        activeLanguage = KeyboardLanguage.fromCode(featurePrefs.activeLanguageCode)
        floatingXFraction = featurePrefs.floatingXFraction
        floatingYFraction = featurePrefs.floatingYFraction
        floatingWidthFraction = featurePrefs.floatingWidthFraction.coerceIn(0.68f, 0.96f)
        shortcuts = mirror.loadShortcuts()
        recentEmojis = mirror.loadRecentEmojis()
        clipboardItems = mirror.loadClipboardItems()
        learnedWords = mirror.loadLearnedWords()
        blockedSuggestions = mirror.loadBlockedSuggestions()
        customStickers = mirror.loadCustomStickers()
        customGifs = mirror.loadCustomGifs()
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

    // --- System Clipboard (Text + Images) ---

    private fun syncSystemClipboardIfAllowed() {
        if (isSensitiveField || settings.incognitoMode || !featurePrefs.clipboardHistoryEnabled) {
            freshClipboardChip = null
            freshClipboardItem = null
            return
        }
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount == 0) return
            val isSensitiveClip = clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true
            if (isSensitiveClip) return

            val item = clip.getItemAt(0)
            val uri = item?.uri
            val hasImage = uri != null && (
                clip.description.hasMimeType("image/*") ||
                    contentResolver.getType(uri)?.startsWith("image/") == true
                )

            if (hasImage) {
                val key = "uri:$uri"
                if (key != lastSyncedSystemClipKey) {
                    lastSyncedSystemClipKey = key
                    val saved = ClipboardImageStore.saveClipboardImageFromUri(applicationContext, uri)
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
                    }
                }
                return
            }

            val text = item?.coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty() && "txt:$text" != lastSyncedSystemClipKey) {
                lastSyncedSystemClipKey = "txt:$text"
                clipboardItems = mirror.addClipboardItem(text = text, pinned = false)
                val latest = clipboardItems.firstOrNull { !it.isImage && it.text == text }
                freshClipboardItem = latest
                freshClipboardChip = formatSmartClipboardChip(text)
            }
        } catch (_: Exception) {
        }
    }

    private fun formatSmartClipboardChip(text: String): String {
        val clean = text.trim()
        return when {
            Regex("^\\d{4,8}$").matches(clean) -> "Mã OTP: $clean"
            clean.startsWith("http://") || clean.startsWith("https://") -> "Liên kết: ${clean.take(28)}"
            Regex("^[+0][0-9\\s.-]{8,14}$").matches(clean) -> "SĐT: $clean"
            else -> clean.take(36)
        }
    }

    // --- Rich Media Sending via FileProvider + InputConnectionCompat.commitContent ---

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

    // --- Core Character, Multi-Language & Critical Backspace Handling ---

    private fun handleCharKey(rawChar: Char) {
        val ic = currentInputConnection ?: return
        lastDeletedWordUndo = null
        lastAutoCorrectionPair = null
        lastAutoSpaceInserted = false
        freshClipboardChip = null
        freshClipboardItem = null

        // Route into Inline Translate bar when active
        if (panelMode == KeyboardPanelMode.TRANSLATE) {
            handleTranslateChar(rawChar)
            return
        }

        if (isSensitiveField) {
            val ch = if (isShifted || isCapsLock) rawChar.uppercaseChar() else rawChar.lowercaseChar()
            ic.commitText(ch.toString(), 1)
            if (!isCapsLock) isShifted = false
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
                    autoRestoreEnglish = featurePrefs.autoRestoreEnglish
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

        // 1. Check active selection FIRST (both getSelectedText AND tracked selection range for WebView/Chrome/Compose!)
        val selected = runCatching { ic.getSelectedText(0)?.toString() }.getOrNull()
        val hasTrackedSelection = isSelectionActive ||
            (currentSelStart >= 0 && currentSelEnd >= 0 && currentSelStart != currentSelEnd)
        if (!selected.isNullOrEmpty() || hasTrackedSelection) {
            if (!selected.isNullOrEmpty()) {
                pushUndo(selected)
                lastDeletedWordUndo = selected.take(64)
            }
            resetAllComposingStates()
            lastAutoCorrectionPair = null
            lastAutoSpaceInserted = false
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

        // 3. Undo Auto-Correct on single-tap Backspace (Gboard behavior)
        val autoFix = lastAutoCorrectionPair
        if (!isRepeat && autoFix != null && featurePrefs.undoAutoCorrectOnBackspace) {
            val (rawTyped, correctedOut) = autoFix
            val expectedSuffix = "$correctedOut "
            val before = runCatching { ic.getTextBeforeCursor(expectedSuffix.length + 2, 0)?.toString() }.getOrNull().orEmpty()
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
        val before = runCatching { ic.getTextBeforeCursor(16, 0)?.toString() }.getOrNull()
        if (before.isNullOrEmpty()) {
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
            var out = rawWord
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
            ic.commitText("$out ", 1)
            if (!settings.incognitoMode && out.length >= 2) {
                learnedWords = mirror.recordLearnedWord(out)
            }
            resetAllComposingStates()
            lastAutoSpaceInserted = true
            lastSpaceTimestampMs = now
        } else {
            // Double-space -> ". " (Gboard standard)
            val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
            if (featurePrefs.doubleSpacePeriod &&
                !isSensitiveField &&
                (now - lastSpaceTimestampMs) in 40L..420L &&
                before.length >= 2 &&
                before.endsWith(" ") &&
                before[before.length - 2].isLetterOrDigit()
            ) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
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

        if (composingWord.isNotEmpty()) {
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
                    val sc = VietnameseInputEngine.findMatchingShortcut(composingWord, shortcuts)
                    val resolved = sc?.expansion ?: if (settings.autoSpellCheck) {
                        VietnameseInputEngine.suggestAutoCorrection(composingWord, lang) ?: composingWord
                    } else {
                        composingWord
                    }
                    if (!settings.incognitoMode && resolved.length >= 2) {
                        learnedWords = mirror.recordLearnedWord(resolved)
                    }
                    resolved
                }
                else -> composingWord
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
                VietnameseInputEngine.shouldStripPrecedingSpace(symbol)
            ) {
                val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                if (before.endsWith(" ")) {
                    ic.deleteSurroundingText(1, 0)
                }
                ic.commitText("$symbol ", 1)
                lastAutoSpaceInserted = true
            } else {
                ic.commitText(symbol, 1)
                lastAutoSpaceInserted = false
            }
        }

        if (symbol == "=") {
            // Reveal inline math chip immediately in the top strip!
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
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val sep = if (before.isEmpty() || before.endsWith(" ") || before.endsWith("\n")) "" else " "
        ic.commitText("$sep$best ", 1)
        lastAutoSpaceInserted = true
        if (!isCapsLock) isShifted = false
        isToolbarPinned = false
        lastDeletedWordUndo = null
        localSuggestions = candidates
    }

    private fun handleSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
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
        ic.commitText("$word ", 1)
        if (!isSensitiveField && !settings.incognitoMode && word.length >= 2) {
            learnedWords = mirror.recordLearnedWord(word)
        }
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
        freshClipboardItem = null
        lastDeletedWordUndo = null
        refreshSuggestions()
    }

    private fun handleQuickShortcutInsert(expansion: String) {
        val ic = currentInputConnection ?: return
        commitComposingRaw()
        ic.commitText("$expansion ", 1)
        panelMode = KeyboardPanelMode.NONE
        isToolbarPinned = false
        lastAutoSpaceInserted = true
        refreshSuggestions()
    }

    // --- Undo / Redo Stack ---

    private fun pushUndo(text: String) {
        if (text.isEmpty()) return
        undoStack.addLast(text)
        while (undoStack.size > 15) undoStack.removeFirst()
        redoStack.clear()
        canUndoState = undoStack.isNotEmpty()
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
        refreshSuggestions()
    }

    private fun handleRedo() {
        val ic = currentInputConnection ?: return
        if (redoStack.isEmpty()) return
        val text = redoStack.removeLast()
        val before = ic.getTextBeforeCursor(text.length + 2, 0)?.toString().orEmpty()
        if (before.endsWith(text)) {
            ic.deleteSurroundingText(text.length, 0)
            undoStack.addLast(text)
            canUndoState = undoStack.isNotEmpty()
        }
        refreshSuggestions()
    }

    // --- Cursor & 4-Way Text Editing ---

    private fun handleCursorMove(delta: Int) {
        if (delta == 0) return
        commitComposingRaw()
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(abs(delta)) {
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
        }
    }

    // --- Live In-IME Translate, Gemini AI Assist & Handwriting OCR ---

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
                    targetLang = inlineTranslateState.targetLang
                )
                inlineTranslateState = inlineTranslateState.copy(
                    translatedText = result,
                    isTranslating = false,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                inlineTranslateState = inlineTranslateState.copy(
                    isTranslating = false,
                    error = "Không thể dịch lúc này. Kiểm tra kết nối mạng."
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

    private fun handleRunAiAction(action: AiAssistAction) {
        if (isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode) return
        val ic = currentInputConnection ?: return
        commitComposingRaw()

        val selected = ic.getSelectedText(0)?.toString().orEmpty().trim()
        val sourceText = if (selected.isNotEmpty()) {
            aiTargetHadSelection = true
            aiSourceLength = selected.length
            selected
        } else {
            aiTargetHadSelection = false
            val before = ic.getTextBeforeCursor(400, 0)?.toString().orEmpty()
            aiSourceLength = before.length
            before.trim()
        }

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
                    languageMode = LanguageMode.fromRaw(settings.languageMode)
                ).collect { event ->
                    aiAssistState = when (event) {
                        AiStreamEvent.Thinking -> AiAssistUiState.Thinking(action)
                        is AiStreamEvent.Chunk -> AiAssistUiState.Streaming(action, event.accumulatedText)
                        is AiStreamEvent.Completed -> AiAssistUiState.Success(action, event.finalText)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                aiAssistState = AiAssistUiState.Error(action, "Trợ lý AI tạm bận hoặc mất kết nối. Thử lại sau.")
            }
        }
    }

    private fun handleApplyAiResult() {
        val state = aiAssistState as? AiAssistUiState.Success ?: return
        val ic = currentInputConnection ?: return
        if (aiTargetHadSelection) {
            ic.commitText(state.resultText, 1)
        } else if (aiSourceLength > 0) {
            ic.deleteSurroundingText(aiSourceLength, 0)
            ic.commitText(state.resultText, 1)
        } else {
            ic.commitText(state.resultText, 1)
        }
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
                val text = aiService.recognizeHandwritingOrOcr(bitmap, isHandwriting = true)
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
                FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
                bitmap.recycle()
                out
            }
            sendRichMediaFile(file, "image/png", "Hình vẽ viết tay")
        }
    }

    // --- Helpers ---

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
                else -> composingWord
            }
            ic.commitText(finalText, 1)
            resetAllComposingStates()
        }
    }

    private fun updateAutoCapitalization() {
        if (isCapsLock) return
        if (!featurePrefs.autoCapitalization || isSensitiveField) {
            isShifted = false
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(4, 0)?.toString().orEmpty()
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
            return
        }

        val beforeText = currentInputConnection?.getTextBeforeCursor(44, 0)?.toString().orEmpty()
        val evaluatedMath = VietnameseDictionary.evaluateInlineMath(beforeText + composingWord)
        mathResultChip = evaluatedMath?.let { "= $it" }

        if (activeLanguage == KeyboardLanguage.ZH && composingWord.isNotEmpty()) {
            localSuggestions = ChinesePinyinEngine.getCandidates(composingWord)
            spellFix = null
            matchingShortcut = null
            emojiPrediction = null
            return
        }

        val lang = if (activeLanguage == KeyboardLanguage.EN) {
            LanguageMode.EN
        } else {
            LanguageMode.fromRaw(settings.languageMode)
        }
        matchingShortcut = VietnameseInputEngine.findMatchingShortcut(composingWord, shortcuts)?.expansion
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

        localSuggestions = VietnameseDictionary.getSuggestions(
            fullText = beforeText,
            composingWord = composingWord,
            shortcuts = shortcuts,
            languageMode = lang,
            autoSpellCheck = settings.autoSpellCheck,
            learnedWords = learnedWords,
            blockedWords = blockedSuggestions,
            blockOffensive = featurePrefs.blockOffensiveWords,
            includeEmoji = false // Dedicated right slot handles emojiPrediction cleanly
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
