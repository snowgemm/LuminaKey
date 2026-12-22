package com.example.ui

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAssistAction
import com.example.ai.TranslateLanguage
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyFontStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.GlideTypingEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLanguageLayouts
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputState
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ROW_NUMBERS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val ROW_1_SUB = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val ROW_2_SUB = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
private val ROW_3_SUB = listOf("*", "\"", "'", ":", ";", "!", "?")

// Authentic Gboard Symbols 1 & 2 (complete with '/' and '\' and '%')
private val SYM1_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val SYM1_ROW_2 = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")", "/")
private val SYM1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SYM2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
private val SYM2_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
private val SYM2_ROW_3 = listOf("%", "©", "®", "™", "✓", "[", "]")

private val LABAN_ACCENT_BAR_KEYS: List<Pair<String, Char>> = listOf(
    "´ sắc" to 's',
    "` huyền" to 'f',
    "ˀ hỏi" to 'r',
    "~ ngã" to 'x',
    ". nặng" to 'j',
    "✕ xóa" to 'z',
    "^ mũ" to '^',
    "ơ/ư" to 'w',
    "đ" to 'd'
)

@Composable
fun LiquidGlassKeyboard(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    activeLanguage: KeyboardLanguage = KeyboardLanguage.VI,
    fieldType: KeyboardFieldType = KeyboardFieldType.NORMAL,
    imeAction: KeyboardImeAction = KeyboardImeAction.NEWLINE,
    isShifted: Boolean,
    isCapsLock: Boolean,
    isSymbolsLayer: Boolean,
    panelMode: KeyboardPanelMode = KeyboardPanelMode.NONE,
    isToolbarPinned: Boolean = true,
    isSensitiveField: Boolean,
    isSelectionActive: Boolean = false,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    undoHistoryEntries: List<Pair<String, String>> = emptyList(),
    morseBuffer: String = "",
    smartComposeChip: String? = null,
    inlineSuggestionViews: List<View> = emptyList(),
    learnedWords: Map<String, Int> = emptyMap(),
    personalBigrams: Map<String, Map<String, Int>> = emptyMap(),
    lastCommittedWord: String = "",
    composingWord: String = "",
    suggestions: List<String>,
    aiSuggestions: List<String>,
    spellFix: String?,
    matchingShortcutExpansion: String?,
    mathResultChip: String? = null,
    emojiPrediction: String? = null,
    freshClipboardChip: String? = null,
    freshClipboardIsImage: Boolean = false,
    lastDeletedWordUndo: String? = null,
    isFetchingAiSuggestions: Boolean,
    isRecognizingHandwriting: Boolean = false,
    handwritingStatus: String? = null,
    aiAssistState: AiAssistUiState,
    inlineTranslateState: InlineTranslateState = InlineTranslateState(),
    voiceState: VoiceInputState = VoiceInputState.Idle,
    recentEmojis: List<String>,
    shortcuts: List<TextShortcut> = emptyList(),
    clipboardItems: List<ClipboardItem> = emptyList(),
    customStickers: List<String> = emptyList(),
    customGifs: List<String> = emptyList(),
    showAiControls: Boolean = true,
    isNearBottomDock: Boolean = false,
    onCharKey: (Char) -> Unit,
    onPunctuationKey: (String) -> Unit,
    onDirectAccent: (Char) -> Unit = {},
    onMorseSymbol: (Char) -> Unit = {},
    onGlideWord: (List<String>) -> Unit = {},
    onBackspace: () -> Unit,
    onBackspaceRepeat: () -> Unit = onBackspace,
    onDeleteWords: (Int) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onRestoreUndoEntry: (String) -> Unit = {},
    onSpace: () -> Unit,
    onCursorMove: (Int) -> Unit = {},
    onCursorMove2D: (Int, Int) -> Unit = { dx, _ -> onCursorMove(dx) },
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onInvokeTool: (GboardToolId) -> Unit = {},
    onTogglePinTool: (GboardToolId) -> Unit = {},
    onSelectPanel: (KeyboardPanelMode) -> Unit = {},
    onToggleSymbols: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onCycleLanguage: () -> Unit,
    onSwitchInputMethodPicker: () -> Unit = {},
    onSelectLanguage: (KeyboardLanguage) -> Unit = {},
    onToggleKatakana: () -> Unit = {},
    onSetOneHanded: (OneHandedMode) -> Unit,
    onMergeSplitKeyboard: () -> Unit = {},
    onToggleFloating: () -> Unit = {},
    onFloatingDragDelta: (Float, Float) -> Unit = { _, _ -> },
    onFloatingWidthDelta: (Float) -> Unit = {},
    onFloatingDragEnd: () -> Unit = {},
    onHeightScaleChange: (Float) -> Unit = {},
    onBottomLiftChange: (Int) -> Unit = {},
    onSetGlobalSkinTone: (String) -> Unit = {},
    onVoiceToggle: () -> Unit = {},
    onSuggestionClick: (String) -> Unit,
    onBlockSuggestion: (String) -> Unit = {},
    onEmojiClick: (String) -> Unit,
    onSendMedia: ((File, String, String) -> Unit)? = null,
    onQuickShortcutInsert: (String) -> Unit = {},
    onClipboardPaste: (String) -> Unit = {},
    onClipboardPasteImage: ((ClipboardItem) -> Unit)? = null,
    onClipboardTogglePin: (String) -> Unit = {},
    onClipboardDelete: (String) -> Unit = {},
    onClipboardBulkPin: (Set<String>) -> Unit = {},
    onClipboardBulkDelete: (Set<String>) -> Unit = {},
    onClipboardAddManual: (String) -> Unit = {},
    onClipboardPinCurrentSelection: (() -> Unit)? = null,
    onClipboardClearUnpinned: () -> Unit = {},
    onClipboardToggleEnabled: (Boolean) -> Unit = {},
    onPasteFreshClipboard: () -> Unit = {},
    onTextEditAction: (TextEditAction) -> Unit = {},
    onTranslateSelectSource: (TranslateLanguage) -> Unit = {},
    onTranslateSelectTarget: (TranslateLanguage) -> Unit = {},
    onTranslateSwap: () -> Unit = {},
    onTranslateInsert: () -> Unit = {},
    onTranslateClear: () -> Unit = {},
    onRecognizeHandwriting: (Bitmap) -> Unit = {},
    onSendHandwritingBitmap: ((Bitmap) -> Unit)? = null,
    onRunAiAction: (AiAssistAction) -> Unit,
    onRunCustomAiEdit: (String) -> Unit = {},
    onQuickAiFix: () -> Unit = {},
    onApplyAiResult: () -> Unit,
    onDismissAi: () -> Unit,
    onPlayKeySound: () -> Unit = {},
    onTriggerHaptic: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val isFloating = featurePrefs.floatingKeyboardMode
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)
    val scale = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val keyHeight = (46f * scale).dp

    val shapeStyle = runCatching { KeyShapeStyle.valueOf(featurePrefs.keyShapeStyle) }
        .getOrDefault(KeyShapeStyle.ROUNDED)
    val fontStyle = runCatching { KeyFontStyle.valueOf(featurePrefs.keyFontStyle) }
        .getOrDefault(KeyFontStyle.SANS)
    val keyFontFamily: FontFamily = when (fontStyle) {
        KeyFontStyle.SANS -> FontFamily.SansSerif
        KeyFontStyle.ROUNDED -> FontFamily.Default
        KeyFontStyle.MONO -> JetBrainsMonoFontFamily
        KeyFontStyle.SERIF -> FontFamily.Serif
    }
    val keyFontScale = featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f)

    val cornerRadius = when (shapeStyle) {
        KeyShapeStyle.PILL -> 22.dp
        KeyShapeStyle.FLAT -> 3.dp
        KeyShapeStyle.ROUNDED -> if (glass.isGboardMaterialStyle) {
            settings.keyCornerRadiusDp.toFloat().coerceIn(6f, 12f).dp
        } else {
            settings.keyCornerRadiusDp.toFloat().coerceIn(8f, 20f).dp
        }
    }
    val visualStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)
    val latinLayout = runCatching { LatinKeyboardLayout.valueOf(featurePrefs.latinLayout) }
        .getOrDefault(LatinKeyboardLayout.QWERTY)

    var symbolSubPage by remember(isSymbolsLayer) { mutableIntStateOf(0) }
    var activePopup by remember { mutableStateOf<KeyPopupOverlayState?>(null) }
    var swipeDeleteWords by remember { mutableIntStateOf(0) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showEnterMenu by remember { mutableStateOf(false) }

    // Container coordinates for popup & glide positioning
    var containerLeftInRoot by remember { mutableFloatStateOf(0f) }
    var containerTopInRoot by remember { mutableFloatStateOf(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }

    // Glide typing tracking
    val keyBoundsMap = remember { mutableStateMapOf<Char, Rect>() }
    val glidePoints = remember { mutableStateListOf<Offset>() }
    val glideLetters = remember { mutableStateListOf<Char>() }
    var isGliding by remember { mutableStateOf(false) }

    fun fireKeyFeedback(isLight: Boolean = false) {
        if (settings.hapticFeedback) {
            if (onTriggerHaptic != null) {
                onTriggerHaptic(isLight)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        if (featurePrefs.keypressSoundEnabled && !isLight) {
            onPlayKeySound()
        }
    }

    // Build authentic 3-slot Gboard suggestion model
    val mergedSuggestions = remember(
        composingWord, suggestions, aiSuggestions, spellFix, matchingShortcutExpansion, mathResultChip, emojiPrediction
    ) {
        val list = mutableListOf<GboardSuggestionSlot>()
        if (!mathResultChip.isNullOrBlank()) {
            list.add(GboardSuggestionSlot(mathResultChip, isShortcut = true))
        }
        if (!matchingShortcutExpansion.isNullOrBlank() && list.none { it.text == matchingShortcutExpansion }) {
            list.add(GboardSuggestionSlot(matchingShortcutExpansion, isShortcut = true))
        }
        if (!spellFix.isNullOrBlank() && list.none { it.text == spellFix }) {
            list.add(GboardSuggestionSlot(spellFix, isSpellFix = true))
        }
        suggestions.forEach { s ->
            if (list.none { it.text.equals(s, ignoreCase = false) }) {
                list.add(GboardSuggestionSlot(s))
            }
        }
        if (composingWord.length >= 2 && list.isNotEmpty() && list[0].text != composingWord) {
            list.removeAll { it.text == composingWord }
            list.add(1, GboardSuggestionSlot(composingWord))
        }
        aiSuggestions.forEach { s ->
            if (list.none { it.text == s }) list.add(GboardSuggestionSlot(s, isAi = true))
        }
        val topThree = list.take(3).toMutableList()
        if (!emojiPrediction.isNullOrBlank() && topThree.none { it.text == emojiPrediction }) {
            if (topThree.size >= 3) {
                topThree[2] = GboardSuggestionSlot(emojiPrediction)
            } else {
                topThree.add(GboardSuggestionSlot(emojiPrediction))
            }
        }
        topThree
    }

    // Async IO Wallpaper bitmap decoding (skipped in Lite Performance Mode!)
    val wallpaperBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = featurePrefs.wallpaperImagePath,
        key2 = visualStyle,
        key3 = glass.litePerformanceMode
    ) {
        value = if (!glass.litePerformanceMode &&
            visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER &&
            featurePrefs.wallpaperImagePath.isNotBlank()
        ) {
            withContext(Dispatchers.IO) {
                ClipboardImageStore.decodeThumbnail(featurePrefs.wallpaperImagePath, 960)
            }
        } else {
            null
        }
    }

    val containerShape = if (isFloating) RoundedCornerShape(22.dp) else RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    val bottomLift = if (isFloating) 4.dp else (4 + featurePrefs.bottomLiftDp.coerceIn(0, 56)).dp

    // Outer Box is UNCLIPPED so Row 1 / Number Row KeyPopupOverlay floats cleanly ABOVE the keyboard!
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                containerLeftInRoot = pos.x
                containerTopInRoot = pos.y
                containerWidthPx = coords.size.width.toFloat().coerceAtLeast(320f)
            }
            .testTag("lumina_keyboard_root")
    ) {
        // Inner clipped keyboard surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(glass.glassSurface)
                .then(
                    if (isFloating) {
                        Modifier.border(
                            width = if (isNearBottomDock) 2.dp else 1.dp,
                            color = if (isNearBottomDock) colors.primary else colors.outlineVariant.copy(alpha = 0.55f),
                            shape = containerShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            // Optional Custom Wallpaper Layer
            if (wallpaperBitmap != null && !wallpaperBitmap!!.isRecycled) {
                Image(
                    bitmap = wallpaperBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = featurePrefs.wallpaperDimAlpha.coerceIn(0.1f, 0.85f)))
                )
            } else if (!glass.isGboardMaterialStyle && !glass.litePerformanceMode) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colors.primary.copy(alpha = if (glass.isDark) 0.10f else 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomLift),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Authentic 44dp Gboard M3 Expressive Top Strip
                GboardTopStrip(
                    panelMode = panelMode,
                    showToolbarTools = mathResultChip == null && (isToolbarPinned || panelMode != KeyboardPanelMode.NONE),
                    featurePrefs = featurePrefs,
                    oneHandedMode = oneHanded,
                    incognitoMode = settings.incognitoMode,
                    isSensitiveField = isSensitiveField,
                    showAiControls = showAiControls,
                    swipeDeleteCount = swipeDeleteWords,
                    freshClipboardChip = freshClipboardChip,
                    freshClipboardIsImage = freshClipboardIsImage,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    undoHistoryEntries = undoHistoryEntries,
                    lastDeletedWordUndo = lastDeletedWordUndo,
                    morseBuffer = morseBuffer,
                    smartComposeChip = smartComposeChip,
                    inlineSuggestionViews = inlineSuggestionViews,
                    suggestions = mergedSuggestions,
                    isFetchingAi = isFetchingAiSuggestions,
                    voiceState = voiceState,
                    onToggleToolsGrid = {
                        if (panelMode != KeyboardPanelMode.NONE) {
                            onSelectPanel(KeyboardPanelMode.NONE)
                        } else {
                            onSelectPanel(KeyboardPanelMode.TOOLS_GRID)
                        }
                    },
                    onInvokeTool = onInvokeTool,
                    onSuggestionClick = onSuggestionClick,
                    onBlockSuggestion = onBlockSuggestion,
                    onPasteFreshClipboard = onPasteFreshClipboard,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onRestoreUndoEntry = onRestoreUndoEntry,
                    onQuickAiFix = onQuickAiFix,
                    onVoiceToggle = onVoiceToggle
                )

                // 2. Voice Listening Status Strip (if active)
                if (voiceState is VoiceInputState.Listening || voiceState is VoiceInputState.Error) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (voiceState is VoiceInputState.Error) colors.errorContainer else colors.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (voiceState) {
                                is VoiceInputState.Listening -> voiceState.partialText.ifBlank {
                                    "Đang nghe (${activeLanguage.spaceLabel})... Nói 'dấu chấm', 'xuống dòng', 'gửi', 'xóa'"
                                }
                                is VoiceInputState.Error -> voiceState.message
                                VoiceInputState.Idle -> ""
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (voiceState is VoiceInputState.Error) colors.onErrorContainer else colors.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // 3. Inline Overlay Bars (Translate, AI Assist, Resize) shown ABOVE the QWERTY keys
                when (panelMode) {
                    KeyboardPanelMode.TRANSLATE -> {
                        InlineTranslateBar(
                            state = inlineTranslateState,
                            privacyBlocked = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode,
                            onSelectSource = onTranslateSelectSource,
                            onSelectTarget = onTranslateSelectTarget,
                            onSwapLanguages = onTranslateSwap,
                            onInsertResult = onTranslateInsert,
                            onClear = onTranslateClear,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }
                    KeyboardPanelMode.AI -> {
                        AiKeyboardDrawer(
                            privacyBlocked = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode,
                            aiState = aiAssistState,
                            onRunAction = onRunAiAction,
                            onRunCustomEdit = onRunCustomAiEdit,
                            onApply = onApplyAiResult,
                            onDismiss = onDismissAi
                        )
                    }
                    KeyboardPanelMode.RESIZE -> {
                        InlineResizeBar(
                            currentScale = scale,
                            bottomLiftDp = featurePrefs.bottomLiftDp,
                            onScaleChange = onHeightScaleChange,
                            onBottomLiftChange = onBottomLiftChange,
                            onDone = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }
                    else -> {}
                }

                // Optional Gboard Emoji Fast-Access Bar (or Quick Emoji Row in Symbols Layer)
                if ((featurePrefs.emojiFastAccessBar && panelMode == KeyboardPanelMode.NONE) ||
                    (isSymbolsLayer && featurePrefs.showEmojisInSymbols && panelMode == KeyboardPanelMode.NONE)
                ) {
                    EmojiFastAccessBar(
                        recentEmojis = recentEmojis,
                        onEmojiClick = {
                            fireKeyFeedback()
                            onEmojiClick(it)
                        }
                    )
                }

                // Laban Key Quick Accent Bar (1-tap Vietnamese tones & modifiers above QWERTY)
                if (featurePrefs.labanAccentBarEnabled &&
                    activeLanguage == KeyboardLanguage.VI &&
                    !isSymbolsLayer &&
                    !isSensitiveField &&
                    latinLayout != LatinKeyboardLayout.MORSE &&
                    panelMode == KeyboardPanelMode.NONE
                ) {
                    LabanQuickAccentBar(
                        onDirectAccent = { code ->
                            fireKeyFeedback()
                            onDirectAccent(code)
                        }
                    )
                }

                // 4. Full-Height Panel Replacements OR Main Keyboard Grid
                when (panelMode) {
                    KeyboardPanelMode.TOOLS_GRID -> {
                        GboardToolsGridDrawer(
                            featurePrefs = featurePrefs,
                            panelMode = panelMode,
                            oneHandedMode = oneHanded,
                            incognitoMode = settings.incognitoMode,
                            showAiControls = showAiControls,
                            onInvokeTool = onInvokeTool,
                            onTogglePinTool = onTogglePinTool,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.EMOJI -> {
                        GboardExpressionDrawer(
                            recentEmojis = recentEmojis,
                            customStickers = customStickers,
                            customGifs = customGifs,
                            litePerformanceMode = glass.litePerformanceMode,
                            globalEmojiSkinTone = featurePrefs.globalEmojiSkinTone,
                            onSetGlobalSkinTone = onSetGlobalSkinTone,
                            onEmojiSelected = {
                                fireKeyFeedback()
                                onEmojiClick(it)
                            },
                            onSendMedia = onSendMedia,
                            onBackspace = {
                                fireKeyFeedback()
                                onBackspace()
                            },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.CLIPBOARD -> {
                        ClipboardKeyboardDrawer(
                            items = clipboardItems,
                            clipboardEnabled = featurePrefs.clipboardHistoryEnabled,
                            onToggleEnabled = onClipboardToggleEnabled,
                            onPasteItem = onClipboardPaste,
                            onPasteImageItem = onClipboardPasteImage,
                            onTogglePin = onClipboardTogglePin,
                            onDeleteItem = onClipboardDelete,
                            onBulkPin = onClipboardBulkPin,
                            onBulkDelete = onClipboardBulkDelete,
                            onAddManualPin = onClipboardAddManual,
                            onPinCurrentSelection = onClipboardPinCurrentSelection,
                            onClearUnpinned = onClipboardClearUnpinned,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.TEXT_EDIT -> {
                        TextEditingPanel(
                            isSelectionActive = isSelectionActive,
                            keyHeight = keyHeight,
                            cornerRadius = cornerRadius,
                            onAction = {
                                fireKeyFeedback()
                                onTextEditAction(it)
                            },
                            onBackspace = {
                                fireKeyFeedback()
                                onBackspace()
                            },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.NUMPAD -> {
                        NumpadKeyboardPanel(
                            keyHeight = keyHeight,
                            cornerRadius = cornerRadius,
                            onSymbol = {
                                fireKeyFeedback()
                                onPunctuationKey(it)
                            },
                            onSpace = {
                                fireKeyFeedback()
                                onSpace()
                            },
                            onBackspace = {
                                fireKeyFeedback()
                                onBackspace()
                            },
                            onEnter = {
                                fireKeyFeedback()
                                onEnter()
                            },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.HANDWRITING -> {
                        HandwritingCanvasPanel(
                            isRecognizing = isRecognizingHandwriting,
                            statusMessage = handwritingStatus,
                            showAiControls = showAiControls && !isSensitiveField && !settings.incognitoMode && !settings.offlinePrivacyMode,
                            onRecognizeBitmap = onRecognizeHandwriting,
                            onSendSketchBitmap = onSendHandwritingBitmap,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.QUICK_SHORTCUTS -> {
                        QuickShortcutsDrawer(
                            shortcuts = shortcuts,
                            onInsertShortcut = {
                                fireKeyFeedback()
                                onQuickShortcutInsert(it)
                            },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    else -> {
                        if (latinLayout == LatinKeyboardLayout.MORSE && !isSymbolsLayer) {
                            MorseAccessibilityKeyboard(
                                keyHeight = keyHeight,
                                cornerRadius = cornerRadius,
                                onDot = {
                                    fireKeyFeedback()
                                    onMorseSymbol('.')
                                },
                                onDash = {
                                    fireKeyFeedback()
                                    onMorseSymbol('-')
                                },
                                onSpace = {
                                    fireKeyFeedback()
                                    onSpace()
                                },
                                onBackspace = {
                                    fireKeyFeedback()
                                    onBackspace()
                                },
                                onEnter = {
                                    fireKeyFeedback()
                                    onEnter()
                                },
                                onToggleSymbols = {
                                    fireKeyFeedback()
                                    onToggleSymbols()
                                }
                            )
                        } else {
                            // Main Keyboard Keys (wrapped with One-Handed gutter if active & not floating)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isFloating && oneHanded == OneHandedMode.RIGHT) {
                                    OneHandedSideGutter(
                                        alignRight = true,
                                        onExpand = { onSetOneHanded(OneHandedMode.NONE) },
                                        onFlip = { onSetOneHanded(OneHandedMode.LEFT) }
                                    )
                                }

                                val allowGlide = featurePrefs.glideTypingEnabled &&
                                    !isSymbolsLayer &&
                                    (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN) &&
                                    latinLayout == LatinKeyboardLayout.QWERTY
                                val glideThresholdPx = with(density) { 42.dp.toPx() }
                                val currentOnGlideWord by rememberUpdatedState(onGlideWord)
                                val currentLangMode by rememberUpdatedState(settings.languageMode)
                                val currentShifted by rememberUpdatedState(isShifted || isCapsLock)
                                val currentPrevWord by rememberUpdatedState(lastCommittedWord)
                                val currentLearned by rememberUpdatedState(learnedWords)
                                val currentBigrams by rememberUpdatedState(personalBigrams)

                                Box(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (allowGlide) {
                                                    Modifier.pointerInput(activeLanguage) {
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(
                                                                requireUnconsumed = false,
                                                                pass = PointerEventPass.Initial
                                                            )
                                                            val startPos = down.position
                                                            val startRoot = Offset(
                                                                startPos.x + containerLeftInRoot,
                                                                startPos.y + containerTopInRoot
                                                            )
                                                            val startKey = findKeyAt(keyBoundsMap, startRoot)
                                                            if (startKey == null) return@awaitEachGesture

                                                            glidePoints.clear()
                                                            glideLetters.clear()
                                                            glidePoints.add(startPos)
                                                            glideLetters.add(startKey)
                                                            var localGliding = false

                                                            try {
                                                                while (true) {
                                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                                    if (event.changes.count { it.pressed } > 1) {
                                                                        localGliding = false
                                                                        return@awaitEachGesture
                                                                    }
                                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                                    if (!change.pressed) break

                                                                    val pos = change.position
                                                                    val rootPt = Offset(
                                                                        pos.x + containerLeftInRoot,
                                                                        pos.y + containerTopInRoot
                                                                    )
                                                                    findKeyAt(keyBoundsMap, rootPt)?.let { ch ->
                                                                        if (glideLetters.lastOrNull() != ch) {
                                                                            glideLetters.add(ch)
                                                                        }
                                                                    }

                                                                    if (!localGliding &&
                                                                        glideLetters.size >= 2 &&
                                                                        (pos - startPos).getDistance() > glideThresholdPx &&
                                                                        activePopup?.isTrayExpanded != true
                                                                    ) {
                                                                        localGliding = true
                                                                        isGliding = true
                                                                        activePopup = null
                                                                    }

                                                                    if (localGliding) {
                                                                        change.consume()
                                                                        glidePoints.add(pos)
                                                                    }
                                                                }

                                                                if (localGliding && glideLetters.size >= 2) {
                                                                    val langMode = if (activeLanguage == KeyboardLanguage.EN) {
                                                                        LanguageMode.EN
                                                                    } else {
                                                                        LanguageMode.fromRaw(currentLangMode)
                                                                    }
                                                                    val decoded = GlideTypingEngine.decode(
                                                                        traversedKeys = glideLetters.toList(),
                                                                        languageMode = langMode,
                                                                        capitalizeFirst = currentShifted,
                                                                        previousWord = currentPrevWord,
                                                                        learnedWords = currentLearned,
                                                                        personalBigrams = currentBigrams
                                                                    )
                                                                    if (decoded.isNotEmpty()) {
                                                                        fireKeyFeedback()
                                                                        currentOnGlideWord(decoded)
                                                                    }
                                                                }
                                                            } finally {
                                                                isGliding = false
                                                                glidePoints.clear()
                                                                glideLetters.clear()
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        val slotHeight = keyHeight + 6.dp
                                        val isSplit = featurePrefs.splitKeyboardMode && !isFloating && oneHanded == OneHandedMode.NONE
                                        val showNumRow = !isSymbolsLayer && (
                                            settings.showNumberRow ||
                                                (isSensitiveField && featurePrefs.dynamicPasswordNumberRow) ||
                                                latinLayout == LatinKeyboardLayout.PC
                                            )

                                        // Dedicated / Dynamic Password Number Row
                                        if (showNumRow) {
                                            KeyRowWithOptionalSplit(
                                                splitMode = isSplit,
                                                keys = ROW_NUMBERS,
                                                splitIndex = 5,
                                                onMergeSplit = onMergeSplitKeyboard,
                                                showMergeIcon = true
                                            ) { num ->
                                                GboardKeyButton(
                                                    label = num,
                                                    secondaryHint = null,
                                                    slotHeight = (keyHeight.value * 0.84f + 5f).dp,
                                                    cornerRadius = cornerRadius,
                                                    fontFamily = keyFontFamily,
                                                    fontScale = keyFontScale,
                                                    flickEnabled = false,
                                                    showPopup = featurePrefs.showKeyPopupPreview,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(num, null, false, fieldType),
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopup = it },
                                                    onClick = { onPunctuationKey(num) },
                                                    onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        val rows = remember(isSymbolsLayer, symbolSubPage, activeLanguage, isShifted, isCapsLock, latinLayout) {
                                            if (isSymbolsLayer) {
                                                if (symbolSubPage == 0) {
                                                    com.example.engine.LanguageKeyRows(SYM1_ROW_1, SYM1_ROW_2, SYM1_ROW_3)
                                                } else {
                                                    com.example.engine.LanguageKeyRows(SYM2_ROW_1, SYM2_ROW_2, SYM2_ROW_3)
                                                }
                                            } else {
                                                MultiLanguageLayouts.rowsFor(activeLanguage, isShifted || isCapsLock, latinLayout)
                                            }
                                        }

                                        val showHints = featurePrefs.showSecondaryHints && !isSymbolsLayer &&
                                            (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)

                                        // Row 1
                                        KeyRowWithOptionalSplit(
                                            splitMode = isSplit,
                                            keys = rows.row1,
                                            splitIndex = rows.row1.size / 2,
                                            onMergeSplit = onMergeSplitKeyboard,
                                            showMergeIcon = !showNumRow
                                        ) { raw ->
                                            val idx = rows.row1.indexOf(raw)
                                            val sub = if (showHints && !showNumRow) ROW_1_SUB.getOrNull(idx) else null
                                            val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                            GboardKeyButton(
                                                label = display,
                                                secondaryHint = sub,
                                                slotHeight = slotHeight,
                                                cornerRadius = cornerRadius,
                                                fontFamily = keyFontFamily,
                                                fontScale = keyFontScale,
                                                flickEnabled = featurePrefs.flickKeysEnabled,
                                                showPopup = featurePrefs.showKeyPopupPreview,
                                                longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                containerLeftInRoot = containerLeftInRoot,
                                                containerWidthPx = containerWidthPx,
                                                trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                onBoundsChanged = { rect ->
                                                    if (!isSymbolsLayer && raw.length == 1) {
                                                        keyBoundsMap[raw[0].lowercaseChar()] = rect
                                                    }
                                                },
                                                onPressFeedback = { fireKeyFeedback() },
                                                onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                onPopupChange = { activePopup = it },
                                                onClick = {
                                                    if (isSymbolsLayer) onPunctuationKey(raw)
                                                    else onCharKey(display.first())
                                                },
                                                onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        // Row 2
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val needsIndent = rows.row2.size == 9
                                            if (needsIndent) Spacer(modifier = Modifier.weight(0.45f))
                                            val splitAt = rows.row2.size / 2
                                            rows.row2.forEachIndexed { idx, raw ->
                                                if (isSplit && idx == splitAt) {
                                                    Spacer(modifier = Modifier.width(34.dp))
                                                }
                                                val sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null
                                                val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                                GboardKeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    fontFamily = keyFontFamily,
                                                    fontScale = keyFontScale,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = featurePrefs.showKeyPopupPreview,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (!isSymbolsLayer && raw.length == 1) {
                                                            keyBoundsMap[raw[0].lowercaseChar()] = rect
                                                        }
                                                    },
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopup = it },
                                                    onClick = {
                                                        if (isSymbolsLayer) onPunctuationKey(raw)
                                                        else onCharKey(display.first())
                                                    },
                                                    onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (needsIndent) Spacer(modifier = Modifier.weight(0.45f))
                                        }

                                        // Row 3: [Shift / =\<] + letters + [Backspace]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                cornerRadius = cornerRadius,
                                                background = when {
                                                    !isSymbolsLayer && isCapsLock -> colors.primary
                                                    !isSymbolsLayer && isShifted -> colors.primaryContainer
                                                    else -> glass.keyActionSurface
                                                },
                                                onPressFeedback = { fireKeyFeedback() },
                                                onClick = {
                                                    if (isSymbolsLayer) {
                                                        symbolSubPage = if (symbolSubPage == 0) 1 else 0
                                                    } else {
                                                        onShift()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1.42f)
                                                    .testTag("key_shift")
                                            ) {
                                                if (isSymbolsLayer) {
                                                    Text(
                                                        text = if (symbolSubPage == 0) "=\\<" else "?123",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = glass.keyActionContent
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = if (isCapsLock) Icons.Rounded.KeyboardCapslock else Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = when {
                                                            isCapsLock -> "Khóa chữ hoa"
                                                            isShifted -> "Chữ hoa"
                                                            else -> "Chữ thường"
                                                        },
                                                        tint = when {
                                                            isCapsLock -> colors.onPrimary
                                                            isShifted -> colors.onPrimaryContainer
                                                            else -> glass.keyActionContent
                                                        },
                                                        modifier = Modifier.size(if (isCapsLock) 22.dp else 26.dp)
                                                    )
                                                }
                                            }

                                            val splitAt = rows.row3.size / 2
                                            rows.row3.forEachIndexed { idx, raw ->
                                                if (isSplit && idx == splitAt) {
                                                    Spacer(modifier = Modifier.width(34.dp))
                                                }
                                                val sub = if (showHints) ROW_3_SUB.getOrNull(idx) else null
                                                val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                                GboardKeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    fontFamily = keyFontFamily,
                                                    fontScale = keyFontScale,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = featurePrefs.showKeyPopupPreview,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (!isSymbolsLayer && raw.length == 1) {
                                                            keyBoundsMap[raw[0].lowercaseChar()] = rect
                                                        }
                                                    },
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopup = it },
                                                    onClick = {
                                                        if (isSymbolsLayer) onPunctuationKey(raw)
                                                        else onCharKey(display.first())
                                                    },
                                                    onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            GboardBackspaceKey(
                                                slotHeight = slotHeight,
                                                cornerRadius = cornerRadius,
                                                gestureDeleteEnabled = featurePrefs.gestureDeleteEnabled,
                                                onPressFeedback = { fireKeyFeedback() },
                                                onTapDelete = { onBackspace() },
                                                onRepeatDelete = {
                                                    fireKeyFeedback(isLight = true)
                                                    onBackspaceRepeat()
                                                },
                                                onSwipeCountChanged = { count ->
                                                    if (count > 0 && count != swipeDeleteWords) {
                                                        fireKeyFeedback(isLight = true)
                                                    }
                                                    swipeDeleteWords = count
                                                },
                                                onCommitSwipeDelete = { count ->
                                                    swipeDeleteWords = 0
                                                    if (count > 0) {
                                                        fireKeyFeedback()
                                                        onDeleteWords(count)
                                                    }
                                                },
                                                modifier = Modifier.weight(1.42f)
                                            )
                                        }

                                        // Row 4: Adaptive Gboard Bottom Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // ?123 / ABC pill
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                cornerRadius = 50.dp,
                                                background = glass.keyActionSurface,
                                                onPressFeedback = { fireKeyFeedback() },
                                                onClick = { onToggleSymbols() },
                                                modifier = Modifier
                                                    .weight(1.42f)
                                                    .testTag("key_symbols_toggle")
                                            ) {
                                                Text(
                                                    text = if (isSymbolsLayer) "ABC" else "?123",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = glass.keyActionContent
                                                )
                                            }

                                            // Left-middle key: Numpad in symbols layer, Emoji in ABC layer
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                cornerRadius = cornerRadius,
                                                background = glass.keyActionSurface,
                                                onPressFeedback = { fireKeyFeedback() },
                                                onClick = {
                                                    if (isSymbolsLayer) {
                                                        onSelectPanel(KeyboardPanelMode.NUMPAD)
                                                    } else {
                                                        onSelectPanel(KeyboardPanelMode.EMOJI)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(0.95f)
                                                    .testTag("key_emoji_or_numpad")
                                            ) {
                                                Icon(
                                                    imageVector = if (isSymbolsLayer) Icons.Rounded.Dialpad else Icons.Rounded.EmojiEmotions,
                                                    contentDescription = if (isSymbolsLayer) "Bàn phím số" else "Biểu tượng cảm xúc",
                                                    tint = glass.keyActionContent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            // Optional Dedicated Globe Language Key (Tap = cycle lang, Long-press = Android IME picker)
                                            if (featurePrefs.showGlobeKey) {
                                                GboardFastActionKey(
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    background = glass.keyActionSurface,
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onClick = { onCycleLanguage() },
                                                    onLongClick = { onSwitchInputMethodPicker() },
                                                    modifier = Modifier
                                                        .weight(0.92f)
                                                        .testTag("key_globe_language")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Language,
                                                        contentDescription = "Đổi ngôn ngữ / Đổi bàn phím",
                                                        tint = glass.keyActionContent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            // Adaptive Comma / @ / / key (hidden if hideCommaPeriod && normal field)
                                            val showCommaPeriod = !featurePrefs.hideCommaPeriod ||
                                                fieldType == KeyboardFieldType.EMAIL ||
                                                fieldType == KeyboardFieldType.URI ||
                                                isSymbolsLayer

                                            if (showCommaPeriod) {
                                                val leftPunct = when {
                                                    isSymbolsLayer -> ","
                                                    fieldType == KeyboardFieldType.EMAIL -> "@"
                                                    fieldType == KeyboardFieldType.URI -> "/"
                                                    else -> ","
                                                }
                                                GboardKeyButton(
                                                    label = leftPunct,
                                                    secondaryHint = null,
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    fontFamily = keyFontFamily,
                                                    fontScale = keyFontScale,
                                                    isActionTint = true,
                                                    flickEnabled = false,
                                                    showPopup = featurePrefs.showKeyPopupPreview,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = listOf(",", "@", "/", "-", "_"),
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopup = it },
                                                    onClick = { onPunctuationKey(leftPunct) },
                                                    onTrayCommit = { onPunctuationKey(it) },
                                                    modifier = Modifier.weight(0.92f)
                                                )
                                            }

                                            // Spacebar: 2D Cursor Trackpad + Long-press Language Switcher!
                                            val spaceLabel = remember(activeLanguage, settings.inputMethod, featurePrefs.katakanaMode) {
                                                when (activeLanguage) {
                                                    KeyboardLanguage.VI -> {
                                                        val method = InputMethodMode.fromRaw(settings.inputMethod).label
                                                        "Tiếng Việt • $method"
                                                    }
                                                    KeyboardLanguage.JA -> {
                                                        if (featurePrefs.katakanaMode) "日本語 • カタカナ" else "日本語 • ひらがな"
                                                    }
                                                    else -> activeLanguage.spaceLabel
                                                }
                                            }

                                            val spaceWeight = when {
                                                !showCommaPeriod && !featurePrefs.showGlobeKey -> 5.65f
                                                !showCommaPeriod -> 4.75f
                                                featurePrefs.showGlobeKey -> 3.05f
                                                else -> 3.85f
                                            }

                                            Box(modifier = Modifier.weight(spaceWeight)) {
                                                GboardSpacebarKey(
                                                    label = spaceLabel,
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    cursorTrackpadEnabled = featurePrefs.spacebarCursorEnabled,
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTapSpace = { onSpace() },
                                                    onCursorStep2D = { dx, dy ->
                                                        fireKeyFeedback(isLight = true)
                                                        onCursorMove2D(dx, dy)
                                                    },
                                                    onLongPressLanguageMenu = {
                                                        fireKeyFeedback()
                                                        showLanguageMenu = true
                                                    }
                                                )

                                                DropdownMenu(
                                                    expanded = showLanguageMenu,
                                                    onDismissRequest = { showLanguageMenu = false }
                                                ) {
                                                    val enabledLangs = featurePrefs.enabledLanguages
                                                        .map { KeyboardLanguage.fromCode(it) }
                                                        .distinct()
                                                        .ifEmpty { listOf(KeyboardLanguage.VI, KeyboardLanguage.EN) }
                                                    enabledLangs.forEach { lang ->
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                                            },
                                                            text = {
                                                                Text(
                                                                    text = if (lang == activeLanguage) "✓ ${lang.displayName}" else lang.displayName,
                                                                    fontWeight = if (lang == activeLanguage) FontWeight.Bold else FontWeight.Normal
                                                                )
                                                            },
                                                            onClick = {
                                                                showLanguageMenu = false
                                                                onSelectLanguage(lang)
                                                            }
                                                        )
                                                    }
                                                    if (activeLanguage == KeyboardLanguage.VI) {
                                                        DropdownMenuItem(
                                                            text = {
                                                                val nextMode = if (InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.TELEX) "VNI" else "Telex"
                                                                Text("Đổi kiểu gõ sang $nextMode")
                                                            },
                                                            onClick = {
                                                                showLanguageMenu = false
                                                                onToggleInputMethod()
                                                            }
                                                        )
                                                    } else if (activeLanguage == KeyboardLanguage.JA) {
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(if (featurePrefs.katakanaMode) "Chuyển sang Hiragana (あ)" else "Chuyển sang Katakana (ア)")
                                                            },
                                                            onClick = {
                                                                showLanguageMenu = false
                                                                onToggleKatakana()
                                                            }
                                                        )
                                                    }
                                                    DropdownMenuItem(
                                                        text = { Text("Chọn bàn phím hệ thống khác...") },
                                                        onClick = {
                                                            showLanguageMenu = false
                                                            onSwitchInputMethodPicker()
                                                        }
                                                    )
                                                }
                                            }

                                            // Period key with 1:1 left-tracked slide-to-select punctuation / domain tray
                                            if (showCommaPeriod) {
                                                GboardKeyButton(
                                                    label = ".",
                                                    secondaryHint = if (fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) ".com" else "!",
                                                    slotHeight = slotHeight,
                                                    cornerRadius = cornerRadius,
                                                    fontFamily = keyFontFamily,
                                                    fontScale = keyFontScale,
                                                    isActionTint = true,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = featurePrefs.showKeyPopupPreview,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(".", null, false, fieldType),
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopup = it },
                                                    onClick = { onPunctuationKey(".") },
                                                    onTrayCommit = { onPunctuationKey(it) },
                                                    modifier = Modifier.weight(0.92f)
                                                )
                                            }

                                            // Adaptive Gboard Enter Pill + Long-Press quick menu (One-Handed / Emoji / Newline)
                                            val enterIcon = when (imeAction) {
                                                KeyboardImeAction.SEARCH -> Icons.Rounded.Search
                                                KeyboardImeAction.SEND -> Icons.AutoMirrored.Rounded.Send
                                                KeyboardImeAction.GO, KeyboardImeAction.NEXT -> Icons.AutoMirrored.Rounded.ArrowForward
                                                KeyboardImeAction.DONE -> Icons.Rounded.Check
                                                KeyboardImeAction.NEWLINE -> Icons.AutoMirrored.Rounded.KeyboardReturn
                                            }
                                            Box(modifier = Modifier.weight(1.42f)) {
                                                GboardFastActionKey(
                                                    slotHeight = slotHeight,
                                                    cornerRadius = 50.dp,
                                                    background = colors.primary,
                                                    showBorder = false,
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onClick = { onEnter() },
                                                    onLongClick = {
                                                        fireKeyFeedback()
                                                        showEnterMenu = true
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("key_enter")
                                                ) {
                                                    Icon(
                                                        imageVector = enterIcon,
                                                        contentDescription = "Xác nhận",
                                                        tint = colors.onPrimary,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = showEnterMenu,
                                                    onDismissRequest = { showEnterMenu = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        leadingIcon = {
                                                            Icon(Icons.AutoMirrored.Rounded.KeyboardReturn, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        },
                                                        text = { Text("Xuống dòng") },
                                                        onClick = {
                                                            showEnterMenu = false
                                                            onPunctuationKey("\n")
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        leadingIcon = {
                                                            Icon(Icons.Rounded.StayCurrentPortrait, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        },
                                                        text = { Text(if (oneHanded == OneHandedMode.NONE) "Chế độ Một tay" else "Tắt chế độ Một tay") },
                                                        onClick = {
                                                            showEnterMenu = false
                                                            onSetOneHanded(if (oneHanded == OneHandedMode.NONE) OneHandedMode.RIGHT else OneHandedMode.NONE)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        leadingIcon = {
                                                            Icon(Icons.Rounded.EmojiEmotions, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        },
                                                        text = { Text("Mở ngăn Emoji") },
                                                        onClick = {
                                                            showEnterMenu = false
                                                            onSelectPanel(KeyboardPanelMode.EMOJI)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Isolated Glide Trail Overlay (avoids recomposing keys on trail updates)
                                    GlideTrailOverlay(
                                        visible = isGliding && featurePrefs.showGlideTrail && !glass.litePerformanceMode,
                                        pointsProvider = { glidePoints },
                                        trailColor = colors.primary.copy(alpha = 0.72f),
                                        modifier = Modifier.matchParentSize()
                                    )
                                }

                                if (!isFloating && oneHanded == OneHandedMode.LEFT) {
                                    OneHandedSideGutter(
                                        alignRight = false,
                                        onExpand = { onSetOneHanded(OneHandedMode.NONE) },
                                        onFlip = { onSetOneHanded(OneHandedMode.RIGHT) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Authentic Gboard Bottom Floating Drag Handle + Corner Width Resize + Dock Button
                if (isFloating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(
                                if (isNearBottomDock) colors.primaryContainer.copy(alpha = 0.72f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = onToggleFloating,
                            shape = RoundedCornerShape(12.dp),
                            color = colors.primaryContainer.copy(alpha = 0.75f),
                            modifier = Modifier.testTag("floating_dock_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dock,
                                    contentDescription = "Ghim lại đáy màn hình",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isNearBottomDock) "Thả để ghim" else "Ghim đáy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragEnd = { onFloatingDragEnd() },
                                        onDragCancel = { onFloatingDragEnd() }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        onFloatingDragDelta(dragAmount.x, dragAmount.y)
                                    }
                                }
                                .testTag("floating_drag_bar"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNearBottomDock) colors.primary
                                        else colors.onSurfaceVariant.copy(alpha = 0.48f)
                                    )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragEnd = { onFloatingDragEnd() },
                                        onDragCancel = { onFloatingDragEnd() }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        onFloatingWidthDelta(dragAmount.x)
                                    }
                                }
                                .testTag("floating_resize_grip"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UnfoldMore,
                                contentDescription = "Kéo để đổi chiều rộng bàn phím nổi",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(90f)
                            )
                        }
                    }
                }
            }
        }

        // 6. Isolated Unclipped Floating Key Preview / Slide-to-Select Popup Overlay
        KeyPopupOverlayHost(
            popupProvider = { activePopup },
            containerLeftInRoot = containerLeftInRoot,
            containerTopInRoot = containerTopInRoot,
            containerWidthPx = containerWidthPx
        )
    }
}

@Composable
private fun KeyPopupOverlayHost(
    popupProvider: () -> KeyPopupOverlayState?,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    containerWidthPx: Float
) {
    val popup = popupProvider() ?: return
    KeyPopupOverlay(
        state = popup,
        containerLeftInRoot = containerLeftInRoot,
        containerTopInRoot = containerTopInRoot,
        containerWidthPx = containerWidthPx
    )
}

@Composable
private fun GlideTrailOverlay(
    visible: Boolean,
    pointsProvider: () -> List<Offset>,
    trailColor: Color,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val points = pointsProvider()
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        drawPath(
            path = path,
            color = trailColor,
            style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Laban Key 1-Tap Quick Vietnamese Accent & Modifier Bar above QWERTY.
 */
@Composable
private fun LabanQuickAccentBar(
    onDirectAccent: (Char) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("laban_quick_accent_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LABAN_ACCENT_BAR_KEYS.forEach { (label, code) ->
            Surface(
                onClick = { onDirectAccent(code) },
                shape = RoundedCornerShape(10.dp),
                color = glass.keyActionSurface,
                border = BorderStroke(0.75.dp, glass.specularBorderTop),
                modifier = Modifier.height(28.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.keyActionContent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Gboard-style Morse Code 2-Button Accessibility Keyboard (Dot • / Dash —).
 */
@Composable
private fun MorseAccessibilityKeyboard(
    keyHeight: Dp,
    cornerRadius: Dp,
    onDot: () -> Unit,
    onDash: () -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onToggleSymbols: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val padHeight = (keyHeight.value * 2.5f).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("morse_accessibility_keyboard"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onDot,
                shape = shape,
                color = glass.keySurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
                    .testTag("morse_dot_button")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("•", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("Chấm (Dot)", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
            Surface(
                onClick = onDash,
                shape = shape,
                color = glass.keySurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(padHeight)
                    .testTag("morse_dash_button")
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("—", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    Text("Gạch (Dash)", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onToggleSymbols,
                shape = RoundedCornerShape(50),
                color = glass.keyActionSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("?123", style = MaterialTheme.typography.labelLarge, color = glass.keyActionContent)
                }
            }
            Surface(
                onClick = onSpace,
                shape = shape,
                color = colors.primaryContainer,
                modifier = Modifier
                    .weight(2.2f)
                    .height(keyHeight)
                    .testTag("morse_space_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Xác nhận ký tự / Cách", style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer)
                }
            }
            Surface(
                onClick = onBackspace,
                shape = shape,
                color = glass.keyActionSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Xóa",
                        tint = glass.keyActionContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                onClick = onEnter,
                shape = RoundedCornerShape(50),
                color = colors.primary,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Xuống dòng",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyRowWithOptionalSplit(
    splitMode: Boolean,
    keys: List<String>,
    splitIndex: Int,
    onMergeSplit: () -> Unit = {},
    showMergeIcon: Boolean = false,
    content: @Composable RowScope.(String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEachIndexed { idx, key ->
            if (splitMode && idx == splitIndex) {
                if (showMergeIcon) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onMergeSplit)
                            .testTag("split_merge_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = "Gộp lại bàn phím chuẩn",
                            tint = glass.keyActionContent.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(34.dp))
                }
            }
            content(key)
        }
    }
}

private fun formatKeyLabel(
    raw: String,
    isSymbolsLayer: Boolean,
    upper: Boolean,
    language: KeyboardLanguage
): String {
    if (isSymbolsLayer) return raw
    if (language == KeyboardLanguage.KO || language == KeyboardLanguage.TH) return raw
    return if (upper) raw.uppercase() else raw
}

private fun findKeyAt(bounds: Map<Char, Rect>, point: Offset): Char? {
    for ((ch, rect) in bounds) {
        if (rect.contains(point)) return ch
    }
    return null
}

/**
 * Zero-dead-zone fast-touch action key (Shift, ?123, Emoji, Globe, Enter) with optional long-press & try/finally safety.
 */
@Composable
private fun GboardFastActionKey(
    slotHeight: Dp,
    cornerRadius: Dp,
    background: Color,
    showBorder: Boolean = true,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    val currentLongClick by rememberUpdatedState(onLongClick)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    var isPressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(slotHeight)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback()
                    var cancelled = false
                    var firedLong = false
                    val longJob = if (currentLongClick != null) {
                        scope.launch {
                            delay(420L)
                            if (isPressed && !cancelled) {
                                firedLong = true
                                currentLongClick?.invoke()
                            }
                        }
                    } else {
                        null
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (change.isConsumed) {
                                cancelled = true
                                break
                            }
                        }
                    } finally {
                        longJob?.cancel()
                        isPressed = false
                    }
                    if (!cancelled && !firedLong) {
                        currentClick()
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .clip(shape)
            .background(if (isPressed) background.copy(alpha = 0.72f) else background)
            .then(
                if (showBorder && glass.showKeyBorders && background != Color.Transparent) {
                    Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GboardKeyButton(
    label: String,
    secondaryHint: String?,
    slotHeight: Dp,
    cornerRadius: Dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontScale: Float = 1.0f,
    isActionTint: Boolean = false,
    flickEnabled: Boolean = true,
    showPopup: Boolean = true,
    longPressDelayMs: Long = 280L,
    containerLeftInRoot: Float = 0f,
    containerWidthPx: Float = 1080f,
    trayOptions: List<String> = emptyList(),
    onBoundsChanged: ((Rect) -> Unit)? = null,
    onPressFeedback: () -> Unit = {},
    onTrayTickFeedback: () -> Unit = {},
    onPopupChange: (KeyPopupOverlayState?) -> Unit,
    onClick: () -> Unit,
    onTrayCommit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentClick by rememberUpdatedState(onClick)
    val currentTrayCommit by rememberUpdatedState(onTrayCommit)
    val currentTrayOptions by rememberUpdatedState(trayOptions)
    val currentLabel by rememberUpdatedState(label)
    val currentHint by rememberUpdatedState(secondaryHint)
    val currentFlickEnabled by rememberUpdatedState(flickEnabled)
    val currentShowPopup by rememberUpdatedState(showPopup)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTrayTick by rememberUpdatedState(onTrayTickFeedback)
    val currentContainerLeft by rememberUpdatedState(containerLeftInRoot)
    val currentContainerWidth by rememberUpdatedState(containerWidthPx)

    var isPressed by remember { mutableStateOf(false) }
    var keyRect by remember { mutableStateOf(Rect.Zero) }

    val bgColor = when {
        isPressed -> colors.primaryContainer.copy(alpha = 0.85f)
        isActionTint -> glass.keyActionSurface
        else -> glass.keySurface
    }
    val shape = RoundedCornerShape(cornerRadius)
    val flickThresholdPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                val r = coords.boundsInRoot()
                keyRect = r
                onBoundsChanged?.invoke(r)
            }
            .pointerInput(longPressDelayMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    isPressed = true
                    currentFeedback()
                    var trayOpen = false
                    var selectedIdx = 0
                    var trayMetrics: PopupTrayMetrics? = null
                    var flickCommitted = false

                    if (currentShowPopup) {
                        onPopupChange(
                            KeyPopupOverlayState(
                                primaryLabel = currentLabel,
                                options = currentTrayOptions,
                                isTrayExpanded = false,
                                centerXInRoot = keyRect.center.x,
                                topYInRoot = keyRect.top
                            )
                        )
                    }

                    val longPressJob = scope.launch {
                        delay(longPressDelayMs)
                        if (isPressed && !flickCommitted && currentTrayOptions.isNotEmpty()) {
                            val metrics = computePopupTrayMetrics(
                                options = currentTrayOptions,
                                centerXInRoot = keyRect.center.x,
                                containerLeftInRoot = currentContainerLeft,
                                containerWidthPx = currentContainerWidth,
                                density = density
                            )
                            trayMetrics = metrics
                            trayOpen = true
                            selectedIdx = metrics.defaultIndex
                            currentTrayTick()
                            onPopupChange(
                                KeyPopupOverlayState(
                                    primaryLabel = currentLabel,
                                    options = currentTrayOptions,
                                    selectedOptionIndex = selectedIdx,
                                    isTrayExpanded = true,
                                    centerXInRoot = keyRect.center.x,
                                    topYInRoot = keyRect.top
                                )
                            )
                        }
                    }

                    var cancelled = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                break
                            }
                            if (trayOpen && currentTrayOptions.isNotEmpty()) {
                                change.consume()
                                val metrics = trayMetrics ?: computePopupTrayMetrics(
                                    options = currentTrayOptions,
                                    centerXInRoot = keyRect.center.x,
                                    containerLeftInRoot = currentContainerLeft,
                                    containerWidthPx = currentContainerWidth,
                                    density = density
                                )
                                val fingerXInRoot = keyRect.left + change.position.x
                                val nextIdx = resolveTrayOptionIndex(
                                    metrics = metrics,
                                    optionCount = currentTrayOptions.size,
                                    fingerXInRoot = fingerXInRoot,
                                    containerLeftInRoot = currentContainerLeft
                                )
                                if (nextIdx != selectedIdx) {
                                    selectedIdx = nextIdx
                                    currentTrayTick()
                                    onPopupChange(
                                        KeyPopupOverlayState(
                                            primaryLabel = currentLabel,
                                            options = currentTrayOptions,
                                            selectedOptionIndex = selectedIdx,
                                            isTrayExpanded = true,
                                            centerXInRoot = keyRect.center.x,
                                            topYInRoot = keyRect.top
                                        )
                                    )
                                }
                            } else if (change.isConsumed) {
                                cancelled = true
                                break
                            } else if (currentFlickEnabled && !currentHint.isNullOrBlank()) {
                                // Gboard Flick-Down Quick Symbol: rapid downward drag commits secondaryHint!
                                val dy = change.position.y - startPos.y
                                val dx = abs(change.position.x - startPos.x)
                                if (dy > flickThresholdPx && dy > dx * 1.4f) {
                                    change.consume()
                                    flickCommitted = true
                                    break
                                }
                            }
                        }
                    } finally {
                        longPressJob.cancel()
                        isPressed = false
                        onPopupChange(null)
                    }

                    if (!cancelled) {
                        when {
                            flickCommitted && !currentHint.isNullOrBlank() -> {
                                currentTrayTick()
                                currentTrayCommit(currentHint!!)
                            }
                            trayOpen && currentTrayOptions.isNotEmpty() -> {
                                currentTrayCommit(currentTrayOptions[selectedIdx.coerceIn(0, currentTrayOptions.lastIndex)])
                            }
                            else -> {
                                currentClick()
                            }
                        }
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (glass.showKeyBorders && bgColor != Color.Transparent) {
                    Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                } else {
                    Modifier
                }
            )
    ) {
        if (!secondaryHint.isNullOrBlank()) {
            Text(
                text = secondaryHint,
                fontSize = (9f * fontScale.coerceAtMost(1.15f)).sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 4.dp)
            )
        }
        val baseSp = if (label.length > 2) 13f else 20f
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = (baseSp * fontScale).sp,
            fontWeight = FontWeight.Normal,
            color = if (isActionTint) glass.keyActionContent else colors.onSurface,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun GboardBackspaceKey(
    slotHeight: Dp,
    cornerRadius: Dp,
    gestureDeleteEnabled: Boolean,
    onPressFeedback: () -> Unit,
    onTapDelete: () -> Unit,
    onRepeatDelete: () -> Unit,
    onSwipeCountChanged: (Int) -> Unit,
    onCommitSwipeDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapDelete)
    val currentRepeat by rememberUpdatedState(onRepeatDelete)
    val currentSwipeChanged by rememberUpdatedState(onSwipeCountChanged)
    val currentCommitSwipe by rememberUpdatedState(onCommitSwipeDelete)

    var isPressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(slotHeight)
            .testTag("key_backspace")
            .pointerInput(gestureDeleteEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback()

                    var enteredSwipeMode = false
                    var swipingWords = 0
                    var didRepeat = false
                    val wordStepPx = with(density) { 46.dp.toPx() }
                    val swipeEngagePx = with(density) { 38.dp.toPx() }
                    val startX = down.position.x

                    val firedImmediateDown = !gestureDeleteEnabled
                    if (firedImmediateDown) {
                        currentTap()
                    }

                    val repeatJob = scope.launch {
                        delay(300L)
                        if (isPressed && !enteredSwipeMode) {
                            didRepeat = true
                            if (!firedImmediateDown) {
                                currentTap()
                            } else {
                                currentRepeat()
                            }
                            var interval = 72L
                            while (isPressed && !enteredSwipeMode) {
                                delay(interval)
                                if (!isPressed || enteredSwipeMode) break
                                currentRepeat()
                                interval = (interval - 7L).coerceAtLeast(32L)
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            if (gestureDeleteEnabled && !didRepeat) {
                                val leftDrag = startX - change.position.x
                                if (!enteredSwipeMode && leftDrag > swipeEngagePx) {
                                    enteredSwipeMode = true
                                    repeatJob.cancel()
                                }
                                if (enteredSwipeMode) {
                                    change.consume()
                                    val count = if (leftDrag < swipeEngagePx * 0.45f) {
                                        0
                                    } else {
                                        ((leftDrag - swipeEngagePx * 0.35f) / wordStepPx).toInt().coerceIn(1, 14)
                                    }
                                    if (count != swipingWords) {
                                        swipingWords = count
                                        currentSwipeChanged(count)
                                    }
                                }
                            }
                        }
                    } finally {
                        repeatJob.cancel()
                        isPressed = false
                        if (swipingWords > 0) {
                            currentSwipeChanged(0)
                        }
                    }

                    when {
                        enteredSwipeMode -> {
                            if (swipingWords > 0) {
                                currentCommitSwipe(swipingWords)
                            }
                        }
                        !didRepeat && !firedImmediateDown -> {
                            currentTap()
                        }
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .clip(shape)
            .background(if (isPressed) colors.errorContainer.copy(alpha = 0.72f) else glass.keyActionSurface)
            .then(
                if (glass.showKeyBorders) Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Xóa",
            tint = glass.keyActionContent,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun GboardSpacebarKey(
    label: String,
    slotHeight: Dp,
    cornerRadius: Dp,
    cursorTrackpadEnabled: Boolean,
    onPressFeedback: () -> Unit,
    onTapSpace: () -> Unit,
    onCursorStep2D: (Int, Int) -> Unit,
    onLongPressLanguageMenu: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapSpace)
    val currentStep2D by rememberUpdatedState(onCursorStep2D)
    val currentLongPress by rememberUpdatedState(onLongPressLanguageMenu)

    var isPressed by remember { mutableStateOf(false) }
    var isTrackingCursor by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeight)
            .pointerInput(cursorTrackpadEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback()
                    var didMoveCursor = false
                    var didOpenMenu = false
                    var accumDx = 0f
                    var accumDy = 0f
                    val stepXPx = with(density) { 16.dp.toPx() }
                    val stepYPx = with(density) { 26.dp.toPx() }
                    var lastX = down.position.x
                    var lastY = down.position.y

                    val menuJob = scope.launch {
                        delay(450L)
                        if (isPressed && !didMoveCursor) {
                            didOpenMenu = true
                            currentLongPress()
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (cursorTrackpadEnabled && !didOpenMenu) {
                                val dx = change.position.x - lastX
                                val dy = change.position.y - lastY
                                lastX = change.position.x
                                lastY = change.position.y
                                accumDx += dx
                                accumDy += dy

                                var stepsX = 0
                                var stepsY = 0
                                if (abs(accumDx) >= stepXPx) {
                                    stepsX = (accumDx / stepXPx).toInt()
                                    accumDx -= stepsX * stepXPx
                                }
                                if (abs(accumDy) >= stepYPx) {
                                    stepsY = (accumDy / stepYPx).toInt()
                                    accumDy -= stepsY * stepYPx
                                }
                                if (stepsX != 0 || stepsY != 0) {
                                    change.consume()
                                    menuJob.cancel()
                                    didMoveCursor = true
                                    isTrackingCursor = true
                                    currentStep2D(stepsX, stepsY)
                                }
                            }
                        }
                    } finally {
                        menuJob.cancel()
                        isPressed = false
                        isTrackingCursor = false
                    }
                    if (!didMoveCursor && !didOpenMenu) {
                        currentTap()
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .clip(shape)
            .background(if (isPressed) colors.primaryContainer.copy(alpha = 0.72f) else glass.keySurface)
            .then(
                if (glass.showKeyBorders && glass.keySurface != Color.Transparent) {
                    Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                } else {
                    Modifier
                }
            )
            .testTag("key_space"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isTrackingCursor) "◀ ▲ Con trỏ ▼ ▶" else label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isTrackingCursor) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (isTrackingCursor) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OneHandedSideGutter(
    alignRight: Boolean,
    onExpand: () -> Unit,
    onFlip: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(52.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(onClick = onExpand) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "Mở rộng toàn màn hình",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onFlip) {
            Icon(
                imageVector = if (alignRight) Icons.Rounded.KeyboardDoubleArrowLeft else Icons.Rounded.KeyboardDoubleArrowRight,
                contentDescription = "Chuyển bên bàn phím một tay",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
