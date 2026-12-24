package com.example.ui

import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAssistAction
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartChip
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyPressFxStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.GlideTypingEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLanguageLayouts
import com.example.engine.ProgressiveBackspacePolicy
import com.example.engine.SpacebarCursorController
import com.example.ui.theme.KeyboardOpticalBackdrop
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.liquidGlassSurface
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight
import com.example.ui.theme.resolveKeycapShape
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputState
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    freshClipboardSmartChips: List<ClipboardSmartChip> = emptyList(),
    freshClipboardIsImage: Boolean = false,
    lastDeletedWordUndo: String? = null,
    isFetchingAiSuggestions: Boolean,
    isRecognizingHandwriting: Boolean = false,
    handwritingStatus: String? = null,
    isProcessingCamera: Boolean = false,
    cameraExtractedBlocks: List<String> = emptyList(),
    cameraStatusMessage: String? = null,
    aiAssistState: AiAssistUiState,
    aiPromptText: String = "",
    isAiPromptActive: Boolean = false,
    smartReplies: List<String> = emptyList(),
    inlineTranslateState: InlineTranslateState = InlineTranslateState(),
    voiceState: VoiceInputState = VoiceInputState.Idle,
    recentEmojis: List<String>,
    emojiKitchenFavorites: List<String> = emptyList(),
    shortcuts: List<TextShortcut> = emptyList(),
    clipboardItems: List<ClipboardItem> = emptyList(),
    customStickers: List<String> = emptyList(),
    customGifs: List<String> = emptyList(),
    showAiControls: Boolean = true,
    isNearBottomDock: Boolean = false,
    isPhysicalKeyboardAttached: Boolean = false,
    showProgrammerRow: Boolean = false,
    safeBottomInsetDp: Dp = 0.dp,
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
    onToggleEmojiKitchenFavorite: (String) -> Unit = {},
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
    onPasteSmartClipboardPayload: ((String) -> Unit)? = null,
    onDismissFreshClipboard: (() -> Unit)? = null,
    onTextEditAction: (TextEditAction) -> Unit = {},
    onTranslateSelectSource: (TranslateLanguage) -> Unit = {},
    onTranslateSelectTarget: (TranslateLanguage) -> Unit = {},
    onTranslateSelectTone: (TranslateTone) -> Unit = {},
    onTranslateSwap: () -> Unit = {},
    onTranslateInsert: () -> Unit = {},
    onTranslateClear: () -> Unit = {},
    onRecognizeHandwriting: (Bitmap) -> Unit = {},
    onStylusGesture: ((StylusInkGesture) -> Unit)? = null,
    onSendHandwritingBitmap: ((Bitmap) -> Unit)? = null,
    onProcessCameraFrame: (InImeCameraMode, Bitmap) -> Unit = { _, _ -> },
    onClearCameraResult: () -> Unit = {},
    onActivateAiPrompt: () -> Unit = {},
    onClearAiPrompt: () -> Unit = {},
    onRunAiAction: (AiAssistAction) -> Unit,
    onRunCustomAiEdit: (String) -> Unit = {},
    onRegenerateAi: (() -> Unit)? = null,
    onInsertSmartReply: ((String) -> Unit)? = null,
    onQuickAiFix: () -> Unit = {},
    onApplyAiResult: () -> Unit,
    onCopyAiResult: (String) -> Unit = {},
    onDismissAi: () -> Unit,
    onProgrammerKey: (String) -> Unit = { onPunctuationKey(it) },
    onPlayKeySound: () -> Unit = {},
    onTriggerHaptic: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hostView = LocalView.current

    val isFloating = featurePrefs.floatingKeyboardMode
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)
    val scale = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val keyHeight = (46f * scale).dp

    val shapeStyle = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle)
    val keyFontFamily: FontFamily = remember(featurePrefs.keyFontStyle, featurePrefs.customFontPath) {
        resolveKeyFontFamily(featurePrefs.keyFontStyle, featurePrefs.customFontPath)
    }
    val keyFontWeight: FontWeight = remember(featurePrefs.keyFontWeightLevel) {
        resolveKeyFontWeight(featurePrefs.keyFontWeightLevel)
    }
    val keyFontScale = featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f)
    val keyLetterSpacingSp = featurePrefs.keyLetterSpacingSp.coerceIn(-0.5f, 2.0f)
    val hintScale = featurePrefs.secondaryHintScale.coerceIn(0.75f, 1.30f)
    val hintAlpha = featurePrefs.secondaryHintAlpha.coerceIn(0.25f, 0.85f)
    val pressFxStyle = KeyPressFxStyle.fromRaw(featurePrefs.keyPressFxStyle)

    val cornerRadius = when (shapeStyle) {
        KeyShapeStyle.PILL -> 22.dp
        KeyShapeStyle.FLAT -> 4.dp
        KeyShapeStyle.CIRCLE -> 24.dp
        KeyShapeStyle.SQUIRCLE -> (settings.keyCornerRadiusDp.toFloat() * 1.15f).coerceIn(10f, 22f).dp
        KeyShapeStyle.ROUNDED -> settings.keyCornerRadiusDp.toFloat().coerceIn(6f, 20f).dp
    }
    val keycapShape: Shape = remember(shapeStyle, settings.keyCornerRadiusDp) {
        resolveKeycapShape(shapeStyle, settings.keyCornerRadiusDp.toFloat())
    }
    val actionKeyShape: Shape = remember(featurePrefs.actionKeyCornerRadiusDp) {
        val r = featurePrefs.actionKeyCornerRadiusDp.coerceIn(6f, 28f)
        if (r >= 24f) RoundedCornerShape(50) else RoundedCornerShape(r.dp)
    }
    val keyHorizPad = (featurePrefs.keyGapDp.coerceIn(1.5f, 8f) * 0.45f).dp
    val keyVertPad = (featurePrefs.keyVerticalGapDp.coerceIn(2f, 10f) * 0.48f).dp
    val effectiveShowPopup = featurePrefs.showKeyPopupPreview && !isSensitiveField && !glass.litePerformanceMode
    val customTextColor = remember(featurePrefs.customKeyTextHex) {
        featurePrefs.customKeyTextHex.takeIf { it.isNotBlank() }?.let { parseHexColor(it, Color.Unspecified) }
            ?.takeIf { it != Color.Unspecified }
    }
    val glideTrailColor = remember(featurePrefs.customGlideTrailHex, colors.primary) {
        featurePrefs.customGlideTrailHex.takeIf { it.isNotBlank() }?.let { parseHexColor(it, colors.primary) }
            ?: colors.primary
    }
    val latinLayout = runCatching { LatinKeyboardLayout.valueOf(featurePrefs.latinLayout) }
        .getOrDefault(LatinKeyboardLayout.QWERTY)

    var symbolSubPage by remember(isSymbolsLayer) { mutableIntStateOf(0) }
    var activePopup by remember { mutableStateOf<KeyPopupOverlayState?>(null) }
    var swipeDeleteWords by remember { mutableIntStateOf(0) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showEnterMenu by remember { mutableStateOf(false) }

    // Container coordinates for popup, chording & glide positioning
    var containerLeftInRoot by remember { mutableFloatStateOf(0f) }
    var containerTopInRoot by remember { mutableFloatStateOf(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }
    var containerHeightPx by remember { mutableFloatStateOf(640f) }

    // Non-observable HashMap for zero-recomposition layout bounds + 2-thumb <16ms Rollover Controller
    val keyBoundsMap = remember { HashMap<Char, Rect>(40) }
    val rolloverController = remember { KeyRolloverController() }
    val glidePoints = remember { mutableStateListOf<Offset>() }
    val glideLetters = remember { mutableStateListOf<Char>() }
    var isGliding by remember { mutableStateOf(false) }

    // Android 10+ System Back-Gesture Exclusion on left & right keyboard edges (≤200dp vertical limit)
    DisposableEffect(hostView, containerWidthPx, containerHeightPx, isFloating) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !isFloating && containerWidthPx > 200f && containerHeightPx > 120f) {
            val edgeW = with(density) { 26.dp.toPx() }.roundToInt()
            val maxH = with(density) { 196.dp.toPx() }.roundToInt().coerceAtMost(containerHeightPx.roundToInt())
            val topY = (containerHeightPx.roundToInt() - maxH).coerceAtLeast(0)
            val w = containerWidthPx.roundToInt()
            runCatching {
                hostView.systemGestureExclusionRects = listOf(
                    AndroidRect(0, topY, edgeW, topY + maxH),
                    AndroidRect((w - edgeW).coerceAtLeast(0), topY, w, topY + maxH)
                )
            }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { hostView.systemGestureExclusionRects = emptyList() }
            }
        }
    }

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

    val containerCornerDp = featurePrefs.keyboardCornerRadiusDp.coerceIn(8f, 28f).dp
    val containerShape = if (isFloating) {
        RoundedCornerShape(containerCornerDp)
    } else {
        RoundedCornerShape(topStart = containerCornerDp, topEnd = containerCornerDp)
    }
    val bottomLift = if (isFloating) 4.dp else safeBottomInsetDp + (4 + featurePrefs.bottomLiftDp.coerceIn(0, 56)).dp

    // Outer Box is UNCLIPPED so Row 1 / Number Row KeyPopupOverlay floats cleanly ABOVE the keyboard!
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                containerLeftInRoot = pos.x
                containerTopInRoot = pos.y
                containerWidthPx = coords.size.width.toFloat().coerceAtLeast(320f)
                containerHeightPx = coords.size.height.toFloat().coerceAtLeast(160f)
            }
            .testTag("lumina_keyboard_root")
    ) {
        // Inner clipped keyboard surface with authentic 5-Layer Liquid Glass Optical Backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .then(
                    if (isFloating) {
                        Modifier.border(
                            width = if (isNearBottomDock) 2.dp else 1.1.dp,
                            color = if (isNearBottomDock) colors.primary else glass.specularBorderTop,
                            shape = containerShape
                        )
                    } else if (!glass.isGboardMaterialStyle) {
                        Modifier.border(
                            width = 0.85.dp,
                            color = glass.specularBorderTop,
                            shape = containerShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            // Layer 1 Optical Backdrop: User Photo / Curated Wallpaper / Liquid Aurora Mesh + Real Blur
            KeyboardOpticalBackdrop(
                featurePrefs = featurePrefs,
                modifier = Modifier.matchParentSize()
            )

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
                    freshClipboardSmartChips = freshClipboardSmartChips,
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
                    onPasteSmartClipboardPayload = onPasteSmartClipboardPayload,
                    onDismissFreshClipboard = onDismissFreshClipboard,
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
                            onSelectTone = onTranslateSelectTone,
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
                            aiPromptText = aiPromptText,
                            isAiPromptActive = isAiPromptActive,
                            smartReplies = smartReplies,
                            onActivateAiPrompt = onActivateAiPrompt,
                            onClearAiPrompt = onClearAiPrompt,
                            onRunAction = onRunAiAction,
                            onRunCustomEdit = onRunCustomAiEdit,
                            onRegenerate = onRegenerateAi,
                            onInsertSmartReply = onInsertSmartReply,
                            onApply = onApplyAiResult,
                            onCopyResult = onCopyAiResult,
                            onDismiss = onDismissAi,
                            onOpenAiSettings = { onInvokeTool(GboardToolId.SETTINGS) }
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

                // Per-App Programmer Quick Bar (Termux / IDE / Code Editors)
                if (showProgrammerRow && featurePrefs.perAppProgrammerRowEnabled && panelMode == KeyboardPanelMode.NONE) {
                    ProgrammerUtilityBar(
                        onKey = { key ->
                            fireKeyFeedback(isLight = true)
                            onProgrammerKey(key)
                        }
                    )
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
                            emojiSizeScale = featurePrefs.emojiSizeScale,
                            emojiKitchenFavorites = emojiKitchenFavorites,
                            onToggleKitchenFavorite = onToggleEmojiKitchenFavorite,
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
                            actionCornerRadius = featurePrefs.actionKeyCornerRadiusDp.coerceIn(6f, 28f).dp,
                            fontFamily = keyFontFamily,
                            fontWeight = keyFontWeight,
                            fontScale = keyFontScale,
                            customTextColor = customTextColor,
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
                            stylusGesturesEnabled = featurePrefs.stylusGestureEnabled,
                            onRecognizeBitmap = onRecognizeHandwriting,
                            onStylusGesture = onStylusGesture,
                            onSendSketchBitmap = onSendHandwritingBitmap,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.OCR_CAMERA -> {
                        InImeCameraPanel(
                            mode = InImeCameraMode.OCR_SCAN,
                            isProcessing = isProcessingCamera,
                            extractedBlocks = cameraExtractedBlocks,
                            statusMessage = cameraStatusMessage,
                            privacyBlocked = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode,
                            onProcessFrameBitmap = { bmp -> onProcessCameraFrame(InImeCameraMode.OCR_SCAN, bmp) },
                            onInsertText = { txt -> onQuickShortcutInsert(txt) },
                            onClearResult = onClearCameraResult,
                            onRequestPermissionInApp = { onInvokeTool(GboardToolId.SETTINGS) },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.ASL_CAMERA -> {
                        InImeCameraPanel(
                            mode = InImeCameraMode.ASL_SIGN,
                            isProcessing = isProcessingCamera,
                            extractedBlocks = cameraExtractedBlocks,
                            statusMessage = cameraStatusMessage,
                            privacyBlocked = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode,
                            onProcessFrameBitmap = { bmp -> onProcessCameraFrame(InImeCameraMode.ASL_SIGN, bmp) },
                            onInsertText = { txt -> onQuickShortcutInsert(txt) },
                            onClearResult = onClearCameraResult,
                            onRequestPermissionInApp = { onInvokeTool(GboardToolId.SETTINGS) },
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
                        if (isPhysicalKeyboardAttached && panelMode == KeyboardPanelMode.NONE) {
                            // Physical Keyboard Ultra-Slim Companion Bar (zero wasted screen space!)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Bàn phím vật lý • ${activeLanguage.spaceLabel} (${InputMethodMode.fromRaw(settings.inputMethod).label})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    onClick = onToggleInputMethod,
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.primaryContainer.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = "Đổi Telex/VNI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        } else if (latinLayout == LatinKeyboardLayout.MORSE && !isSymbolsLayer) {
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
                            // Main Keyboard Keys (Zero Dead-Zone Edges + optional user sideMarginDp)
                            val sidePad = featurePrefs.sideMarginDp.coerceIn(0, 16).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = sidePad),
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
                                    !isSensitiveField &&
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
                                        val splitGap = featurePrefs.splitGapDp.coerceIn(20, 96).dp
                                        val showNumRow = !isSymbolsLayer && (
                                            settings.showNumberRow ||
                                                (isSensitiveField && featurePrefs.dynamicPasswordNumberRow) ||
                                                latinLayout == LatinKeyboardLayout.PC
                                            )

                                        // Dedicated / Dynamic Password Number Row
                                        if (showNumRow) {
                                            KeyRowWithOptionalSplit(
                                                splitMode = isSplit,
                                                splitGap = splitGap,
                                                keys = ROW_NUMBERS,
                                                splitIndex = 5,
                                                onMergeSplit = onMergeSplitKeyboard,
                                                showMergeIcon = true
                                            ) { num ->
                                                GboardKeyButton(
                                                    label = num,
                                                    secondaryHint = null,
                                                    slotHeight = (keyHeight.value * 0.84f + 5f).dp,
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    hintAlpha = hintAlpha,
                                                    pressFxStyle = pressFxStyle,
                                                    rolloverController = rolloverController,
                                                    customTextColor = customTextColor,
                                                    flickEnabled = false,
                                                    showPopup = effectiveShowPopup,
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
                                            splitGap = splitGap,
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
                                                keyShape = keycapShape,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                fontFamily = keyFontFamily,
                                                fontWeight = keyFontWeight,
                                                fontScale = keyFontScale,
                                                letterSpacingSp = keyLetterSpacingSp,
                                                hintScale = hintScale,
                                                hintAlpha = hintAlpha,
                                                pressFxStyle = pressFxStyle,
                                                rolloverController = rolloverController,
                                                customTextColor = customTextColor,
                                                flickEnabled = featurePrefs.flickKeysEnabled,
                                                showPopup = effectiveShowPopup,
                                                longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                containerLeftInRoot = containerLeftInRoot,
                                                containerWidthPx = containerWidthPx,
                                                trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                onBoundsChanged = { rect ->
                                                    if (raw.length == 1) {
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
                                                    Spacer(modifier = Modifier.width(splitGap))
                                                }
                                                val sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null
                                                val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                                GboardKeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    hintAlpha = hintAlpha,
                                                    pressFxStyle = pressFxStyle,
                                                    rolloverController = rolloverController,
                                                    customTextColor = customTextColor,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = effectiveShowPopup,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (raw.length == 1) {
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

                                        // Row 3: [Shift / =\< (Chording)] + letters + [Backspace (Progressive)]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                keyShape = keycapShape,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                background = when {
                                                    !isSymbolsLayer && isCapsLock -> colors.primary
                                                    !isSymbolsLayer && isShifted -> colors.primaryContainer
                                                    else -> glass.keyActionSurface
                                                },
                                                chordingEnabled = featurePrefs.chordingEnabled && !isSymbolsLayer,
                                                onChordStart = {
                                                    if (!isShifted && !isCapsLock) onShift()
                                                },
                                                onChordReleaseAtRoot = { rootPt ->
                                                    val target = findKeyAt(keyBoundsMap, rootPt)
                                                    if (target != null) {
                                                        fireKeyFeedback()
                                                        onCharKey(target.uppercaseChar())
                                                        if (isShifted && !isCapsLock) onShift()
                                                        true
                                                    } else {
                                                        false
                                                    }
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
                                                    .weight(1.45f)
                                                    .testTag("key_shift")
                                            ) {
                                                if (isSymbolsLayer) {
                                                    Text(
                                                        text = if (symbolSubPage == 0) "=\\<" else "?123",
                                                        fontFamily = keyFontFamily,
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
                                                    Spacer(modifier = Modifier.width(splitGap))
                                                }
                                                val sub = if (showHints) ROW_3_SUB.getOrNull(idx) else null
                                                val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                                GboardKeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    hintAlpha = hintAlpha,
                                                    pressFxStyle = pressFxStyle,
                                                    rolloverController = rolloverController,
                                                    customTextColor = customTextColor,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = effectiveShowPopup,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (raw.length == 1) {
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
                                                keyShape = keycapShape,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                gestureDeleteEnabled = featurePrefs.gestureDeleteEnabled,
                                                progressiveEnabled = featurePrefs.progressiveBackspaceEnabled,
                                                onPressFeedback = { fireKeyFeedback() },
                                                onTapDelete = { onBackspace() },
                                                onRepeatDelete = {
                                                    fireKeyFeedback(isLight = true)
                                                    onBackspaceRepeat()
                                                },
                                                onRepeatDeleteWord = {
                                                    fireKeyFeedback(isLight = true)
                                                    onDeleteWords(1)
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
                                                modifier = Modifier.weight(1.45f)
                                            )
                                        }

                                        // Row 4: Adaptive Gboard Bottom Row (Symmetric Capsule Anchors)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // ?123 / ABC pill (Supports Chording: hold ?123, slide to symbol, release → auto-return ABC!)
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                keyShape = actionKeyShape,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                background = glass.keyActionSurface,
                                                chordingEnabled = featurePrefs.chordingEnabled && !isSymbolsLayer,
                                                onChordStart = {
                                                    if (!isSymbolsLayer) onToggleSymbols()
                                                },
                                                onChordReleaseAtRoot = { rootPt ->
                                                    val target = findKeyAt(keyBoundsMap, rootPt)
                                                    if (target != null && isSymbolsLayer) {
                                                        fireKeyFeedback()
                                                        onPunctuationKey(target.toString())
                                                        onToggleSymbols()
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                },
                                                onPressFeedback = { fireKeyFeedback() },
                                                onClick = { onToggleSymbols() },
                                                modifier = Modifier
                                                    .weight(1.45f)
                                                    .testTag("key_symbols_toggle")
                                            ) {
                                                Text(
                                                    text = if (isSymbolsLayer) "ABC" else "?123",
                                                    fontFamily = keyFontFamily,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = glass.keyActionContent
                                                )
                                            }

                                            // Left-middle key: Numpad in symbols layer, Emoji in ABC layer
                                            GboardFastActionKey(
                                                slotHeight = slotHeight,
                                                keyShape = keycapShape,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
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
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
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
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    customTextColor = customTextColor,
                                                    isActionTint = true,
                                                    flickEnabled = false,
                                                    showPopup = effectiveShowPopup,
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

                                            // Spacebar: Deadzone + Axis-Locked Cursor Trackpad + Long-press Language Switcher!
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
                                                    keyShape = actionKeyShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    cursorTrackpadEnabled = featurePrefs.spacebarCursorEnabled,
                                                    sensitivity = featurePrefs.spacebarSensitivity,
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
                                                    keyShape = keycapShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    customTextColor = customTextColor,
                                                    isActionTint = true,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = effectiveShowPopup,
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
                                            Box(modifier = Modifier.weight(1.45f)) {
                                                GboardFastActionKey(
                                                    slotHeight = slotHeight,
                                                    keyShape = actionKeyShape,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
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
                                        trailColor = glideTrailColor.copy(alpha = 0.80f),
                                        strokeWidthDp = featurePrefs.glideTrailThicknessDp.coerceIn(2f, 10f),
                                        rainbow = featurePrefs.glideTrailRainbow,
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

                // 5. Zero-Jitter Floating Drag Handle (`localToWindow`) + Dual Corner Width Resize + Dock Button
                if (isFloating) {
                    var dragBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(
                                if (isNearBottomDock) colors.primaryContainer.copy(alpha = 0.72f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left resize handle
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragEnd = { onFloatingDragEnd() },
                                        onDragCancel = { onFloatingDragEnd() }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        onFloatingWidthDelta(-dragAmount.x)
                                    }
                                }
                                .testTag("floating_resize_left"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UnfoldMore,
                                contentDescription = "Kéo góc trái để đổi chiều rộng",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(90f)
                            )
                        }

                        Surface(
                            onClick = onToggleFloating,
                            shape = RoundedCornerShape(12.dp),
                            color = colors.primaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier.testTag("floating_dock_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dock,
                                    contentDescription = "Ghim lại đáy màn hình",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isNearBottomDock) "Thả để ghim" else "Ghim đáy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer
                                )
                            }
                        }

                        // Window-space drag bar so floating offset updates NEVER cause feedback jitter!
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .onGloballyPositioned { dragBarCoords = it }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var lastWindowPos = dragBarCoords?.localToWindow(down.position)
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                val curWin = dragBarCoords?.localToWindow(change.position)
                                                if (curWin != null && lastWindowPos != null) {
                                                    val dx = curWin.x - lastWindowPos.x
                                                    val dy = curWin.y - lastWindowPos.y
                                                    if (abs(dx) > 0.25f || abs(dy) > 0.25f) {
                                                        change.consume()
                                                        onFloatingDragDelta(dx, dy)
                                                        lastWindowPos = curWin
                                                    }
                                                } else if (curWin != null) {
                                                    lastWindowPos = curWin
                                                }
                                            }
                                        } finally {
                                            onFloatingDragEnd()
                                        }
                                    }
                                }
                                .testTag("floating_drag_bar"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNearBottomDock) colors.primary
                                        else colors.onSurfaceVariant.copy(alpha = 0.55f)
                                    )
                            )
                        }

                        // Right resize handle
                        Box(
                            modifier = Modifier
                                .size(38.dp)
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
                                    .size(16.dp)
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
    strokeWidthDp: Float = 5.0f,
    rainbow: Boolean = false,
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
        val strokePx = strokeWidthDp.dp.toPx()
        if (rainbow) {
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF38BDF8),
                        Color(0xFFA855F7),
                        Color(0xFFEC4899),
                        Color(0xFFF59E0B)
                    )
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        } else {
            drawPath(
                path = path,
                color = trailColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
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
    splitGap: Dp = 36.dp,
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
                            .width(splitGap)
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
                    Spacer(modifier = Modifier.width(splitGap))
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
 * Per-App Programmer Utility Row (Termux, SSH, Code Editors, IDEs).
 */
@Composable
private fun ProgrammerUtilityBar(
    onKey: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val keys = remember {
        listOf("TAB", "ESC", "←", "↓", "↑", "→", "{", "}", "[", "]", "|", "~", "/", "\\")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("programmer_utility_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEach { k ->
            Surface(
                onClick = { onKey(k) },
                shape = RoundedCornerShape(9.dp),
                color = glass.keyActionSurface,
                border = BorderStroke(0.75.dp, glass.specularBorderTop),
                modifier = Modifier.height(28.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = k,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.keyActionContent
                    )
                }
            }
        }
    }
}

/**
 * Zero-dead-zone fast-touch action key (Shift, ?123, Emoji, Globe, Enter)
 * with 5-layer Liquid Glass optics, optional long-press, and Chording (hold-slide-release).
 */
@Composable
private fun GboardFastActionKey(
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    background: Color,
    showBorder: Boolean = true,
    chordingEnabled: Boolean = false,
    onChordStart: (() -> Unit)? = null,
    onChordReleaseAtRoot: ((Offset) -> Boolean)? = null,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentClick by rememberUpdatedState(onClick)
    val currentLongClick by rememberUpdatedState(onLongClick)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentChordEnabled by rememberUpdatedState(chordingEnabled)
    val currentChordStart by rememberUpdatedState(onChordStart)
    val currentChordRelease by rememberUpdatedState(onChordReleaseAtRoot)
    var isPressed by remember { mutableStateOf(false) }
    var keyOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val chordThresholdPx = with(density) { 28.dp.toPx() }

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                keyOriginInRoot = coords.positionInRoot()
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    isPressed = true
                    currentFeedback()
                    var cancelled = false
                    var firedLong = false
                    var enteredChording = false
                    var lastPos = startPos

                    val longJob = if (currentLongClick != null) {
                        scope.launch {
                            delay(420L)
                            if (isPressed && !cancelled && !enteredChording) {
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
                            lastPos = change.position
                            if (!change.pressed) break
                            if (change.isConsumed && !enteredChording) {
                                cancelled = true
                                break
                            }
                            if (currentChordEnabled && !enteredChording && !firedLong &&
                                (change.position - startPos).getDistance() > chordThresholdPx
                            ) {
                                enteredChording = true
                                longJob?.cancel()
                                currentChordStart?.invoke()
                            }
                            if (enteredChording) {
                                change.consume()
                            }
                        }
                    } finally {
                        longJob?.cancel()
                        isPressed = false
                    }
                    if (!cancelled && !firedLong) {
                        if (enteredChording) {
                            val rootRelease = Offset(
                                keyOriginInRoot.x + lastPos.x,
                                keyOriginInRoot.y + lastPos.y
                            )
                            currentChordRelease?.invoke(rootRelease)
                        } else {
                            currentClick()
                        }
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .then(
                if (showBorder) {
                    Modifier.liquidGlassSurface(
                        shape = keyShape,
                        tokens = glass,
                        fillColor = background,
                        isPressed = isPressed,
                        isActionKey = true
                    )
                } else {
                    Modifier
                        .clip(keyShape)
                        .background(if (isPressed) background.copy(alpha = 0.80f) else background)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Ultra-fast 2-thumb N-Key Rollover tracker:
 * When Finger 2 presses a new key while Finger 1 is still held down (and not in long-press tray),
 * immediately commits Finger 1 on Finger 2's ACTION_DOWN for <16ms typing cadence!
 */
private class KeyRolloverController {
    private var activeToken: Long = 0L
    private var pendingCommit: (() -> Unit)? = null
    var lastKeyDownMs: Long = 0L
        private set

    fun onKeyDown(commitPreviousCandidate: () -> Unit): Pair<Long, Boolean> {
        val now = android.os.SystemClock.uptimeMillis()
        val isRapidBurst = (now - lastKeyDownMs) in 1L..165L
        lastKeyDownMs = now
        val prevCommit = pendingCommit
        pendingCommit = null
        prevCommit?.invoke()
        val token = activeToken + 1L
        activeToken = token
        pendingCommit = commitPreviousCandidate
        return token to isRapidBurst
    }

    fun clearPending(token: Long) {
        if (activeToken == token) {
            pendingCommit = null
        }
    }
}

@Composable
private fun GboardKeyButton(
    label: String,
    secondaryHint: String?,
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Normal,
    fontScale: Float = 1.0f,
    letterSpacingSp: Float = 0f,
    hintScale: Float = 1.0f,
    hintAlpha: Float = 0.48f,
    pressFxStyle: KeyPressFxStyle = KeyPressFxStyle.GLASS_GLOW,
    rolloverController: KeyRolloverController? = null,
    customTextColor: Color? = null,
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
        isPressed && (pressFxStyle == KeyPressFxStyle.GLASS_GLOW || pressFxStyle == KeyPressFxStyle.NEON_RIM) -> colors.primary.copy(alpha = 0.34f)
        isPressed && pressFxStyle != KeyPressFxStyle.MINIMAL -> colors.primaryContainer.copy(alpha = 0.86f)
        isActionTint -> glass.keyActionSurface
        else -> glass.keySurface
    }
    val flickThresholdPx = with(density) { 26.dp.toPx() }
    val scaleFactor = if (isPressed && (pressFxStyle == KeyPressFxStyle.SCALE || pressFxStyle == KeyPressFxStyle.GLASS_GLOW) && !glass.litePerformanceMode) 0.94f else 1f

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
                    var committedByRollover = false

                    val rolloverPair = rolloverController?.onKeyDown {
                        if (!committedByRollover && !trayOpen && !flickCommitted) {
                            committedByRollover = true
                            onPopupChange(null)
                            currentClick()
                        }
                    }
                    val rolloverToken = rolloverPair?.first ?: 0L
                    val isRapidBurst = rolloverPair?.second == true

                    // Suppress floating popup bubble during ultra-fast bursts (>6 keys/sec) for zero UI jank
                    if (currentShowPopup && !isRapidBurst) {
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
                        if (isPressed && !flickCommitted && !committedByRollover && currentTrayOptions.isNotEmpty()) {
                            rolloverController?.clearPending(rolloverToken)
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
                                rolloverController?.clearPending(rolloverToken)
                                break
                            } else if (currentFlickEnabled && !currentHint.isNullOrBlank() && !committedByRollover) {
                                // Gboard Flick-Down Quick Symbol: rapid downward drag commits secondaryHint!
                                val dy = change.position.y - startPos.y
                                val dx = abs(change.position.x - startPos.x)
                                if (dy > flickThresholdPx && dy > dx * 1.4f) {
                                    change.consume()
                                    rolloverController?.clearPending(rolloverToken)
                                    flickCommitted = true
                                    break
                                }
                            }
                        }
                    } finally {
                        longPressJob.cancel()
                        rolloverController?.clearPending(rolloverToken)
                        isPressed = false
                        onPopupChange(null)
                    }

                    if (!cancelled && !committedByRollover) {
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
            .padding(horizontal = horizPad, vertical = vertPad)
            .graphicsLayer {
                scaleX = scaleFactor
                scaleY = scaleFactor
            }
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = bgColor,
                isPressed = isPressed,
                isActionKey = isActionTint
            )
    ) {
        if (!secondaryHint.isNullOrBlank()) {
            val hintTint = glass.secondaryHintColor ?: customTextColor ?: colors.onSurfaceVariant
            Text(
                text = secondaryHint,
                fontFamily = fontFamily,
                fontSize = (8.5f * hintScale * fontScale.coerceAtMost(1.12f)).sp,
                color = hintTint.copy(alpha = hintAlpha),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 6.dp)
            )
        }
        val baseSp = if (label.length > 2) 13f else 20f
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = (baseSp * fontScale).sp,
            letterSpacing = letterSpacingSp.sp,
            fontWeight = fontWeight,
            color = customTextColor ?: if (isActionTint) glass.keyActionContent else colors.onSurface,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun GboardBackspaceKey(
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    gestureDeleteEnabled: Boolean,
    progressiveEnabled: Boolean = true,
    onPressFeedback: () -> Unit,
    onTapDelete: () -> Unit,
    onRepeatDelete: () -> Unit,
    onRepeatDeleteWord: () -> Unit = onRepeatDelete,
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
    val currentRepeatWord by rememberUpdatedState(onRepeatDeleteWord)
    val currentProgressive by rememberUpdatedState(progressiveEnabled)
    val currentSwipeChanged by rememberUpdatedState(onSwipeCountChanged)
    val currentCommitSwipe by rememberUpdatedState(onCommitSwipeDelete)

    var isPressed by remember { mutableStateOf(false) }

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
                            val holdStartMs = System.currentTimeMillis()
                            if (!firedImmediateDown) {
                                currentTap()
                            } else {
                                currentRepeat()
                            }
                            while (isPressed && !enteredSwipeMode) {
                                val elapsed = System.currentTimeMillis() - holdStartMs
                                val step = ProgressiveBackspacePolicy.nextStep(elapsed, currentProgressive)
                                delay(step.nextDelayMs)
                                if (!isPressed || enteredSwipeMode) break
                                if (step.deleteWholeWord) {
                                    currentRepeatWord()
                                } else {
                                    currentRepeat()
                                }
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
            .padding(horizontal = horizPad, vertical = vertPad)
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = if (isPressed) colors.errorContainer.copy(alpha = 0.78f) else glass.keyActionSurface,
                isPressed = isPressed,
                isActionKey = true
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
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    cursorTrackpadEnabled: Boolean,
    sensitivity: Float = 1.0f,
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
    val currentSensitivity by rememberUpdatedState(sensitivity)

    var isPressed by remember { mutableStateOf(false) }
    var isTrackingCursor by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeight)
            .pointerInput(cursorTrackpadEnabled) {
                val controller = SpacebarCursorController(
                    deadzonePx = with(density) { 10.dp.toPx() },
                    baseStepPx = with(density) { 16.dp.toPx() }
                )
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    controller.reset()
                    isPressed = true
                    currentFeedback()
                    var didMoveCursor = false
                    var didOpenMenu = false
                    var lastX = down.position.x
                    var lastY = down.position.y

                    val menuJob = scope.launch {
                        delay(460L)
                        if (isPressed && !didMoveCursor && !controller.isActive) {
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
                                val stepsX = controller.onDrag(dx, dy, currentSensitivity)
                                if (controller.isActive) {
                                    menuJob.cancel()
                                    isTrackingCursor = true
                                }
                                if (stepsX != 0) {
                                    change.consume()
                                    didMoveCursor = true
                                    currentStep2D(stepsX, 0)
                                }
                            }
                        }
                    } finally {
                        menuJob.cancel()
                        controller.reset()
                        isPressed = false
                        isTrackingCursor = false
                    }
                    if (!didMoveCursor && !didOpenMenu) {
                        currentTap()
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = if (isPressed) colors.primaryContainer.copy(alpha = 0.78f) else glass.keySurface,
                isPressed = isPressed,
                isActionKey = false
            )
            .testTag("key_space"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isTrackingCursor) "◀  Con trỏ  ▶" else label,
            fontFamily = fontFamily,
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
