package com.example.ui

import com.example.ui.theme.onBed
import com.example.ui.theme.readableOn
import com.example.ui.theme.resolveKeyCorners
import com.example.data.SymbolsStart
import com.example.data.LandscapeNumberRow
import com.example.data.KeyKind
import com.example.data.BottomKey
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.data.LandscapeLayoutMode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.KeyboardCapslock
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.dp
import com.example.ai.AiAssistAction
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartChip
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.GlideTypingEngine
import com.example.engine.KeyBounceFilter
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLanguageLayouts
import com.example.ui.theme.KeyboardBed
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.ui.theme.resolveKeyCorner
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputState
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

internal val ROW_NUMBERS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val ROW_1_SUB = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val ROW_2_SUB = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
internal val ROW_3_SUB = listOf("*", "\"", "'", ":", ";", "!", "?")

// Symbols 1 & 2 (complete with '/' and '\' and '%')
internal val SYM1_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val SYM1_ROW_2 = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")", "/")
internal val SYM1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

internal val SYM2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
internal val SYM2_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
internal val SYM2_ROW_3 = listOf("%", "©", "®", "™", "✓", "[", "]")

internal val LABAN_ACCENT_BAR_KEYS: List<Pair<String, Char>> = listOf(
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
fun LuminaKeyboard(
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
    rawKeysChoice: String? = null,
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
    showKeysWithPhysicalKeyboard: Boolean = false,
    onToggleKeysWithPhysicalKeyboard: () -> Unit = {},
    showProgrammerRow: Boolean = false,
    safeBottomInsetDp: Dp = 0.dp,
    onCharKey: (Char) -> Unit,
    onPunctuationKey: (String) -> Unit,
    onDirectAccent: (Char) -> Unit = {},
    onGlideWord: (List<String>) -> Unit = {},
    onBackspace: () -> Unit,
    onBackspaceRepeat: () -> Unit = onBackspace,
    onSwipeDeletePreview: (Int) -> Unit = {},
    onDeleteWords: (Int) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onRestoreUndoEntry: (String) -> Unit = {},
    onSpace: () -> Unit,
    onCursorMove: (Int) -> Unit = {},
    onCursorMove2D: (Int, Int) -> Unit = { dx, _ -> onCursorMove(dx) },
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onCancelShift: () -> Unit = {},
    onInvokeTool: (GboardToolId) -> Unit = {},
    onTogglePinTool: (GboardToolId) -> Unit = {},
    onSelectPanel: (KeyboardPanelMode) -> Unit = {},
    onToggleSymbols: () -> Unit,
    onExitSymbols: () -> Unit = { if (isSymbolsLayer) onToggleSymbols() },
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
    onTriggerHaptic: ((Boolean, KeyKind) -> Unit)? = null,
    /** Chỗ cửa sổ thật sự có. Null thì lấy theo cửa sổ đang chứa bàn phím. */
    availableSpace: DpSize? = null,
    /** Khung cửa sổ nổi hiện tại để chặn vuốt cạnh hệ thống đúng vùng bàn phím nổi. */
    floatingWindowRect: AndroidRect? = null,
    /** Nền thay thế, dùng khi bàn phím nằm trên tấm ảnh lớn ở tab Giao diện. */
    bed: (@Composable (Modifier) -> Unit)? = null,
    /** Bộ đếm phiên chạm từ IME Service để hủy tức thì mọi phím đang giữ khi ẩn hoặc đổi bảng. */
    touchResetEpoch: Int = 0,
    modifier: Modifier = Modifier
) {
    val menu = LocalImeOverlayMenuController.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hostView = LocalView.current

    val isFloating = featurePrefs.floatingKeyboardMode
    val keys = featurePrefs.keys
    val landscapeNumbers = LandscapeNumberRow.fromRaw(keys.landscapeNumberRow)
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)
    val scale = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val space = availableSpace ?: with(density) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    // Xoay ngang: ô Dịch và ô yêu cầu viết thu thành một hàng, đứng thay thanh gợi ý.
    val compactBar = panelMode == KeyboardPanelMode.TRANSLATE || (panelMode == KeyboardPanelMode.AI && isAiPromptActive)
    val landscape = if (!isFloating && usesLowLayout(space)) {
        AdaptiveKeyboardMetricsCalculator.compute(
            widthDp = space.width.value,
            viewportHeightDp = space.height.value,
            wantNumberRow = lowLayoutWantsNumberRow(space, settings.showNumberRow, landscapeNumbers),
            heightScale = keys.landscapeHeight.takeIf { it >= 0f } ?: scale,
            rowGapDp = featurePrefs.keyVerticalGapDp,
            sideMarginDp = featurePrefs.sideMarginDp.toFloat(),
            cutoutStartDp = cutout.calculateLeftPadding(LayoutDirection.Ltr).value,
            cutoutEndDp = cutout.calculateRightPadding(LayoutDirection.Ltr).value,
            bottomPadDp = safeBottomInsetDp.value + 4f,
            mode = LandscapeLayoutMode.fromRaw(featurePrefs.landscapeLayout),
            splitGapDp = featurePrefs.splitGapDp.toFloat(),
            topBarDp = if (compactBar) 56f else 36f,
            forceNumberRow = landscapeNumbers == LandscapeNumberRow.ON
        )
    } else {
        null
    }
    val keyHeight = landscape?.keyHeightDp?.dp ?: (47f * scale).dp

    val keyFontFamily: FontFamily = remember(featurePrefs.keyFontStyle, featurePrefs.customFontPath) {
        resolveKeyFontFamily(featurePrefs.keyFontStyle, featurePrefs.customFontPath)
    }
    val keyFontWeight: FontWeight = remember(featurePrefs.keyFontWeightLevel) {
        resolveKeyFontWeight(featurePrefs.keyFontWeightLevel)
    }
    val keyFontScale = (featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f) * (landscape?.keyFontScaleFactor ?: 1f))
        .coerceIn(0.72f, 1.30f)
    val keyLetterSpacingSp = featurePrefs.keyLetterSpacingSp.coerceIn(-0.5f, 2.0f)
    val hintScale = featurePrefs.secondaryHintScale.coerceIn(0.75f, 1.30f)
    val showHintLabels = featurePrefs.showSecondaryHints

    val rawCorners = resolveKeyCorners(settings, featurePrefs)
    val corners = if (landscape != null) {
        val cap = landscape.maxKeyCornerDp.dp
        rawCorners.copy(
            letter = minOf(rawCorners.letter, cap),
            function = minOf(rawCorners.function, cap),
            space = minOf(rawCorners.space, cap),
            enter = minOf(rawCorners.enter, cap)
        )
    } else {
        rawCorners
    }
    val keyCorner = corners.letter
    // Khe nằm trong vùng chạm của phím: 5.5 dp ngang và 7 dp dọc ở mức mặc định.
    val keyHorizPad = (featurePrefs.keyGapDp.coerceIn(1.5f, 8f) * 11f / 18f).dp
    val keyVertPad = landscape?.let { (it.rowGapDp / 2f).dp }
        ?: (featurePrefs.keyVerticalGapDp.coerceIn(2f, 10f) * 7f / 11f).dp
    val effectiveShowPopup = featurePrefs.showKeyPopupPreview && !isSensitiveField
    val glideTrailColor = tokens.trail
    val latinLayout = runCatching { LatinKeyboardLayout.valueOf(featurePrefs.latinLayout) }
        .getOrDefault(LatinKeyboardLayout.QWERTY)

    val symbolsStart = SymbolsStart.fromRaw(keys.symbolsStart)
    var symbolSubPage by remember(isSymbolsLayer, symbolsStart) { mutableIntStateOf(if (symbolsStart == SymbolsStart.MORE) 1 else 0) }
    // Keep popup inside State holder so reading it ONLY in KeyPopupOverlayHost avoids recomposing the 35-key grid!
    val activePopupState = remember { mutableStateOf<KeyPopupOverlayState?>(null) }
    var swipeDeleteWords by remember { mutableIntStateOf(0) }

    // Container coordinates for popup, chording & glide positioning
    var containerLeftInRoot by remember { mutableFloatStateOf(0f) }
    var containerTopInRoot by remember { mutableFloatStateOf(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }
    var containerHeightPx by remember { mutableFloatStateOf(640f) }

    // Non-observable HashMap for zero-recomposition layout bounds + 2-thumb <16ms Rollover Controller
    val keyBoundsMap = remember { KeyBoundsMap() }
    val rollover = remember { KeyRolloverController() }
    val rolloverController = rollover.takeIf { featurePrefs.keyRolloverEnabled }
    val glidePoints = remember { mutableStateListOf<Offset>() }
    val glideLetters = remember { mutableStateListOf<Char>() }
    var isGliding by remember { mutableStateOf(false) }

    // Android 10+ Full-Keyboard System Back-Gesture Shield (IME windows are exempt from the 200dp app cap!)
    DisposableEffect(hostView, containerWidthPx, containerHeightPx, isFloating, floatingWindowRect, bed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && bed == null) {
            val rects = KeyboardGesturesAndShield.exclusionRectsFor(
                widthPx = containerWidthPx.roundToInt(),
                heightPx = containerHeightPx.roundToInt(),
                isFloating = isFloating,
                floatingRect = floatingWindowRect
            )
            if (rects.isNotEmpty()) {
                runCatching { hostView.systemGestureExclusionRects = rects }
            }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && bed == null) {
                runCatching { hostView.systemGestureExclusionRects = emptyList() }
            }
        }
    }

    fun fireKeyFeedback(isLight: Boolean = false, kind: KeyKind = KeyKind.LETTER) {
        if (settings.hapticFeedback) {
            if (onTriggerHaptic != null) {
                onTriggerHaptic(isLight, kind)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        if (featurePrefs.keypressSoundEnabled && !isLight) {
            onPlayKeySound()
        }
    }

    // Build authentic 3-slot suggestion model
    val mergedSuggestions = remember(
        composingWord, suggestions, aiSuggestions, spellFix, matchingShortcutExpansion, mathResultChip, emojiPrediction, rawKeysChoice, keys.suggestionCount
    ) {
        val list = mutableListOf<SuggestionSlot>()
        if (!mathResultChip.isNullOrBlank()) {
            list.add(SuggestionSlot(mathResultChip, isShortcut = true))
        }
        if (!matchingShortcutExpansion.isNullOrBlank() && list.none { it.text == matchingShortcutExpansion }) {
            list.add(SuggestionSlot(matchingShortcutExpansion, isShortcut = true))
        }
        if (!spellFix.isNullOrBlank() && list.none { it.text == spellFix }) {
            list.add(SuggestionSlot(spellFix, isSpellFix = true))
        }
        suggestions.forEach { s ->
            if (list.none { it.text.equals(s, ignoreCase = false) }) {
                list.add(SuggestionSlot(s))
            }
        }
        if (composingWord.length >= 2 && list.isNotEmpty() && list[0].text != composingWord) {
            list.removeAll { it.text == composingWord }
            list.add(1, SuggestionSlot(composingWord))
        }
        aiSuggestions.forEach { s ->
            if (list.none { it.text == s }) list.add(SuggestionSlot(s, isAi = true))
        }
        val slots = keys.suggestionCount.coerceIn(3, 5)
        val top = list.take(slots).toMutableList()
        if (!emojiPrediction.isNullOrBlank() && top.none { it.text == emojiPrediction }) {
            if (top.size >= slots) {
                top[slots - 1] = SuggestionSlot(emojiPrediction)
            } else {
                top.add(SuggestionSlot(emojiPrediction))
            }
        }
        // Phím gốc luôn là gợi ý cuối
        if (!rawKeysChoice.isNullOrBlank()) {
            top.removeAll { it.text == rawKeysChoice }
            while (top.size > slots - 1) top.removeAt(top.lastIndex)
            top.add(SuggestionSlot(rawKeysChoice, isRaw = true))
        }
        top
    }

    val containerShape = if (isFloating) RoundedCornerShape(26.dp) else RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val bottomLift = if (isFloating) 4.dp else safeBottomInsetDp + (4 + if (landscape != null) 0 else featurePrefs.bottomLiftDp.coerceIn(0, 56)).dp

    // Bảng và thanh gợi ý nằm thẳng trên nền, chữ của chúng không dùng màu chữ trên phím.
    val bedTokens = remember(tokens) { tokens.onBed() }
    val stripTokens = remember(tokens) { if (tokens.strip.alpha == 0f) bedTokens else tokens.onBed(tokens.stripInk) }

    val slimBar = isPhysicalKeyboardAttached && panelMode == KeyboardPanelMode.NONE
    val keysHidden = slimBar && !showKeysWithPhysicalKeyboard

    // Bảng thay chỗ cả thanh gợi ý và hàng phím. Viết lại chỉ thu về thanh nhỏ khi đang gõ yêu cầu.
    val toolPrefs = if (landscape == null) featurePrefs else featurePrefs.copy(
        splitKeyboardMode = LandscapeLayoutMode.fromRaw(featurePrefs.landscapeLayout) == LandscapeLayoutMode.SPLIT_THUMB
    )
    val fullPanel = when (panelMode) {
        KeyboardPanelMode.NONE, KeyboardPanelMode.TRANSLATE -> false
        KeyboardPanelMode.RESIZE -> landscape != null
        KeyboardPanelMode.AI -> !isAiPromptActive
        else -> true
    }
    // Bảng công cụ giữ lại thanh gợi ý ở trên.
    val keepStrip = panelMode == KeyboardPanelMode.TOOLS_GRID && landscape == null
    var gridHeightPx by remember(landscape != null, isFloating) { mutableIntStateOf(0) }
    val stripHeight = landscape?.topStripHeightDp ?: keys.stripHeightDp.toFloat()
    val aiPanel: @Composable () -> Unit = {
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
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) },
                            onOpenAiSettings = { onInvokeTool(GboardToolId.SETTINGS) }
                        )
    }

    var menuRequest by remember { mutableStateOf<ImeOverlayMenuRequest?>(null) }
    val menuController = remember {
        ImeOverlayMenuController(show = { menuRequest = it }, dismiss = { menuRequest = null })
    }

    val bounceFilter = remember { KeyBounceFilter() }
    val dismissOwnedPopup: (Any) -> Unit = remember {
        { owner -> activePopupState.value = dismissPopupIfOwner(activePopupState.value, owner) }
    }
    androidx.compose.runtime.LaunchedEffect(touchResetEpoch, panelMode, activeLanguage) {
        activePopupState.value = null
        rollover.cancelPending()
        bounceFilter.reset()
        isGliding = false
        glidePoints.clear()
        glideLetters.clear()
        if (swipeDeleteWords != 0) {
            swipeDeleteWords = 0
            onSwipeDeletePreview(0)
        }
        menuRequest = null
    }
    CompositionLocalProvider(
        LocalImeOverlayMenuController provides menuController,
        LocalKeyBounceFilter provides bounceFilter,
        LocalTouchResetEpoch provides touchResetEpoch
    ) {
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
        Box(
            modifier = Modifier
                .then(
                    if (!isFloating && landscape != null && landscape.hugBedToContent) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .width(landscape.bedWidthDp.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .clip(containerShape)
                .then(
                    if (isFloating) {
                        Modifier.border(
                            width = if (isNearBottomDock) 2.dp else 1.dp,
                            color = if (isNearBottomDock) tokens.ink else tokens.hairline,
                            shape = containerShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            // Bốn hàng phím nằm dưới cùng; mọi thứ phía trên là chữ nằm thẳng trên ảnh.
            val keysHeight = (keyHeight + keyVertPad * 2) * 4 + bottomLift + if (isFloating) 40.dp else 0.dp
            val keysHeightPx = if (fullPanel || keepStrip || keysHidden) 0f else with(density) { keysHeight.toPx() }
            if (bed != null) {
                bed(Modifier.matchParentSize())
            } else {
                KeyboardBed(Modifier.matchParentSize(), keysHeightPx, panel = panelMode != KeyboardPanelMode.NONE)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomLift),
            ) {
                if ((!fullPanel || keepStrip) && !(compactBar && landscape != null)) {
                    CompositionLocalProvider(LocalLumina provides stripTokens) { TopStrip(
                        panelMode = panelMode,
                        showToolbarTools = mathResultChip == null && (isToolbarPinned || (panelMode != KeyboardPanelMode.NONE && !keepStrip)),
                        featurePrefs = toolPrefs,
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
                        onVoiceToggle = onVoiceToggle,
                        heightDp = stripHeight,
                        slotCount = keys.suggestionCount.coerceIn(3, 5),
                        modifier = landscape?.let { Modifier.align(Alignment.CenterHorizontally).width(it.contentWidthDp.dp) } ?: Modifier
                    ) }
                }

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
                                    "Đang nghe ${activeLanguage.spaceLabel}. Nói “dấu chấm”, “xuống dòng”, “gửi” hoặc “xóa”"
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
                val reduceImeMotion = featurePrefs.litePerformanceMode || settings.ecoBatteryMode
                val inlineMode = when {
                    panelMode == KeyboardPanelMode.TRANSLATE -> KeyboardPanelMode.TRANSLATE
                    panelMode == KeyboardPanelMode.AI && !fullPanel -> KeyboardPanelMode.AI
                    panelMode == KeyboardPanelMode.RESIZE && !fullPanel -> KeyboardPanelMode.RESIZE
                    else -> KeyboardPanelMode.NONE
                }
                CompositionLocalProvider(LocalLumina provides bedTokens) {
                    AnimatedContent(
                        targetState = inlineMode,
                        transitionSpec = {
                            if (reduceImeMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                            }
                        },
                        label = "ime_inline_panel_transition"
                    ) { activeInline ->
                        when (activeInline) {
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
                                    onClose = { onSelectPanel(KeyboardPanelMode.NONE) },
                                    compact = landscape != null
                                )
                            }
                            KeyboardPanelMode.AI -> aiPanel()
                            KeyboardPanelMode.RESIZE -> InlineResizeBar(
                                currentScale = scale,
                                bottomLiftDp = featurePrefs.bottomLiftDp,
                                onScaleChange = onHeightScaleChange,
                                onBottomLiftChange = onBottomLiftChange,
                                onDone = { onSelectPanel(KeyboardPanelMode.NONE) }
                            )
                            else -> {}
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { if (panelMode == KeyboardPanelMode.NONE && !keysHidden) gridHeightPx = it.height }
                ) {
                // Per-App Programmer Quick Bar (Termux / IDE / Code Editors)
                if (landscape == null && (keys.programmerRowAlways || (showProgrammerRow && featurePrefs.perAppProgrammerRowEnabled)) && panelMode == KeyboardPanelMode.NONE) {
                    ProgrammerUtilityBar(
                        onKey = { key ->
                            fireKeyFeedback(isLight = true)
                            onProgrammerKey(key)
                        }
                    )
                }

                // Optional Emoji Fast-Access Bar (or Quick Emoji Row in Symbols Layer)
                if (landscape == null && ((featurePrefs.emojiFastAccessBar && panelMode == KeyboardPanelMode.NONE) ||
                    (isSymbolsLayer && featurePrefs.showEmojisInSymbols && panelMode == KeyboardPanelMode.NONE))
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
                if (landscape == null && featurePrefs.labanAccentBarEnabled &&
                    activeLanguage == KeyboardLanguage.VI &&
                    !isSymbolsLayer &&
                    !isSensitiveField &&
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
                if (fullPanel) {
                    val measured = if (gridHeightPx > 0) with(density) { gridHeightPx.toDp() } else {
                        val rows = if (settings.showNumberRow && landscape?.showNumberRow != false) 4f + AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO else 4f
                        keyHeight * rows + keyVertPad * (if (rows > 4f) 10 else 8)
                    }
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .then(landscape?.let { Modifier.width(it.contentWidthDp.dp) } ?: Modifier.fillMaxWidth())
                            .height(if (keepStrip) measured else stripHeight.dp + measured)
                    ) {
                        CompositionLocalProvider(LocalLumina provides bedTokens) { when (panelMode) {
                            KeyboardPanelMode.AI -> aiPanel()
                            // Xoay ngang không đủ chỗ cho cả thanh chỉnh lẫn hàng phím.
                            KeyboardPanelMode.RESIZE -> Box(Modifier.verticalScroll(rememberScrollState())) {
                                InlineResizeBar(
                                    currentScale = scale,
                                    bottomLiftDp = featurePrefs.bottomLiftDp,
                                    onScaleChange = onHeightScaleChange,
                                    onBottomLiftChange = onBottomLiftChange,
                                    onDone = { onSelectPanel(KeyboardPanelMode.NONE) },
                                    // Nâng đáy chỉ có tác dụng khi cầm dọc.
                                    showBottomLift = false
                                )
                            }

                    KeyboardPanelMode.TOOLS_GRID -> {
                        ToolsPanel(
                            low = landscape != null,
                                    featurePrefs = toolPrefs,
                            panelMode = panelMode,
                            oneHandedMode = oneHanded,
                            incognitoMode = settings.incognitoMode,
                            showAiControls = showAiControls,
                            lastCopied = clipboardItems.maxByOrNull { it.createdAtMillis }?.takeIf { featurePrefs.clipboardHistoryEnabled && !isSensitiveField },
                            onPasteCopied = { item -> if (item.isImage) onClipboardPasteImage?.invoke(item) else onClipboardPaste(item.text) },
                            onInvokeTool = onInvokeTool,
                            onTogglePinTool = onTogglePinTool,
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.EMOJI -> {
                        ExpressionDrawer(
                            recentEmojis = recentEmojis,
                            customStickers = customStickers,
                            customGifs = customGifs,
                            litePerformanceMode = tokens.lite,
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
                            cornerRadius = keyCorner,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            onUndo = {
                                fireKeyFeedback()
                                onUndo()
                            },
                            onRedo = {
                                fireKeyFeedback()
                                onRedo()
                            },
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
                            cornerRadius = keyCorner,
                            fontFamily = keyFontFamily,
                            fontWeight = keyFontWeight,
                            fontScale = keyFontScale,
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

                            else -> {}
                        } }
                    }
                } else {
                    run {
                        if (slimBar) {
                            PhysicalKeyboardBar(
                                typing = if (activeLanguage == KeyboardLanguage.VI) "Gõ ${InputMethodMode.fromRaw(settings.inputMethod).label}" else activeLanguage.spaceLabel,
                                keysShown = showKeysWithPhysicalKeyboard,
                                onToggleInputMethod = onToggleInputMethod,
                                onToggleKeys = onToggleKeysWithPhysicalKeyboard
                            )
                        }
                        if (!keysHidden) {
                            // Main Keyboard Keys (Zero Dead-Zone Edges + optional user sideMarginDp)
                            val sidePad = (featurePrefs.sideMarginDp.coerceIn(0, 20) - 1).coerceAtLeast(0).dp
                            Row(
                                modifier = Modifier
                                    .then(
                                        if (landscape != null) {
                                            Modifier.align(Alignment.CenterHorizontally)
                                                .width((landscape.contentWidthDp).dp)
                                        } else {
                                            Modifier.fillMaxWidth().padding(horizontal = sidePad)
                                        }
                                    ),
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

                                // Chỗ lưới phím nằm trong cửa sổ, để đổi vị trí ngón tay sang cùng hệ với vị trí phím.
                                val gridOrigin = remember { mutableStateOf(Offset.Zero) }
                                Box(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { gridOrigin.value = it.positionInRoot() }
                                            .then(
                                                if (allowGlide) {
                                                    Modifier.pointerInput(activeLanguage, touchResetEpoch) {
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(
                                                                requireUnconsumed = false,
                                                                pass = PointerEventPass.Initial
                                                            )
                                                            val startPos = down.position
                                                            val startRoot = startPos + gridOrigin.value
                                                            val startKey = keyBoundsMap.keyAt(startRoot)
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
                                                                    val rootPt = pos + gridOrigin.value
                                                                    keyBoundsMap.keyAt(rootPt)?.let { ch ->
                                                                        if (glideLetters.lastOrNull() != ch) {
                                                                            glideLetters.add(ch)
                                                                        }
                                                                    }

                                                                    if (!localGliding &&
                                                                        glideLetters.size >= 2 &&
                                                                        (pos - startPos).getDistance() > glideThresholdPx &&
                                                                        activePopupState.value?.isTrayExpanded != true
                                                                    ) {
                                                                        localGliding = true
                                                                        isGliding = true
                                                                        rollover.cancelPending()
                                                                        activePopupState.value = null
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
                                        val slotHeight = keyHeight + keyVertPad * 2
                                        val isSplit = if (landscape != null) {
                                            landscape.splitGapDp > 0f && oneHanded == OneHandedMode.NONE
                                        } else {
                                            featurePrefs.splitKeyboardMode && !isFloating && oneHanded == OneHandedMode.NONE
                                        }
                                        val splitGap = landscape?.splitGapDp?.dp ?: featurePrefs.splitGapDp.coerceIn(20, 96).dp
                                        val showNumRow = !isSymbolsLayer && (
                                            (settings.showNumberRow && (landscape == null || landscape.showNumberRow)) ||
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
                                            ) { _, num ->
                                                KeyButton(
                                                    label = num,
                                                    bare = true,
                                                    secondaryHint = null,
                                                    slotHeight = keyHeight * AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO + keyVertPad * 2,
                                                    corner = keyCorner,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    showHint = showHintLabels,
                                                    rolloverController = rolloverController,
                                                    flickEnabled = false,
                                                    showPopup = effectiveShowPopup,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = PopupTrays.optionsFor(num, null, false, fieldType),
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopupState.value = it },
                                                    onPopupDismiss = dismissOwnedPopup,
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

                                        val boundsLayout = listOf(activeLanguage, latinLayout, isSymbolsLayer, symbolSubPage, space, containerWidthPx, isSplit)
                                        val showHints = !isSymbolsLayer &&
                                            (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)

                                        val allowSlideToNeighbor = !allowGlide && !isSymbolsLayer &&
                                            (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)
                                        val onSlideNeighborChar: (Char) -> Unit = { ch ->
                                            onCharKey(if (isShifted || isCapsLock) ch.uppercaseChar() else ch)
                                        }

                                        // Row 1
                                        KeyRowWithOptionalSplit(
                                            splitMode = isSplit,
                                            splitGap = splitGap,
                                            keys = rows.row1,
                                            splitIndex = rows.row1.size / 2,
                                            onMergeSplit = onMergeSplitKeyboard,
                                            showMergeIcon = !showNumRow
                                        ) { idx, raw ->
                                            val sub = if (showHints && !showNumRow) ROW_1_SUB.getOrNull(idx) else null
                                            val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                            KeyButton(
                                                label = display,
                                                secondaryHint = sub,
                                                slotHeight = slotHeight,
                                                corner = keyCorner,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                fontFamily = keyFontFamily,
                                                fontWeight = keyFontWeight,
                                                fontScale = keyFontScale,
                                                letterSpacingSp = keyLetterSpacingSp,
                                                hintScale = hintScale,
                                                showHint = showHintLabels,
                                                rolloverController = rolloverController,
                                                slideToNeighborEnabled = allowSlideToNeighbor,
                                                keyBoundsMap = if (allowSlideToNeighbor) keyBoundsMap else null,
                                                onSlideCommitChar = if (allowSlideToNeighbor) onSlideNeighborChar else null,
                                                flickEnabled = featurePrefs.flickKeysEnabled,
                                                showPopup = effectiveShowPopup,
                                                longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                containerLeftInRoot = containerLeftInRoot,
                                                containerWidthPx = containerWidthPx,
                                                trayOptions = PopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                onBoundsChanged = { rect ->
                                                    if (raw.length == 1) {
                                                        keyBoundsMap.put(boundsLayout, raw[0].lowercaseChar(), rect)
                                                    }
                                                },
                                                onPressFeedback = { fireKeyFeedback() },
                                                onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                onPopupChange = { activePopupState.value = it },
                                                onPopupDismiss = dismissOwnedPopup,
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
                                            if (needsIndent) Spacer(modifier = Modifier.weight(0.5f))
                                            val splitAt = rows.row2.size / 2
                                            rows.row2.forEachIndexed { idx, raw ->
                                                if (isSplit && idx == splitAt) {
                                                    Spacer(modifier = Modifier.width(splitGap))
                                                }
                                                val sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null
                                                val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                                KeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    corner = keyCorner,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    showHint = showHintLabels,
                                                    rolloverController = rolloverController,
                                                    slideToNeighborEnabled = allowSlideToNeighbor,
                                                    keyBoundsMap = if (allowSlideToNeighbor) keyBoundsMap else null,
                                                    onSlideCommitChar = if (allowSlideToNeighbor) onSlideNeighborChar else null,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = effectiveShowPopup,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = PopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (raw.length == 1) {
                                                            keyBoundsMap.put(boundsLayout, raw[0].lowercaseChar(), rect)
                                                        }
                                                    },
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopupState.value = it },
                                                    onPopupDismiss = dismissOwnedPopup,
                                                    onClick = {
                                                        if (isSymbolsLayer) onPunctuationKey(raw)
                                                        else onCharKey(display.first())
                                                    },
                                                    onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (needsIndent) Spacer(modifier = Modifier.weight(0.5f))
                                        }

                                        // Row 3: [Shift / =\< (Chording)] + letters + [Backspace (Progressive)]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            var shiftChordActivated by remember { mutableStateOf(false) }
                                            FastActionKey(
                                                slotHeight = slotHeight,
                                                corner = corners.function,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                background = when {
                                                    !isSymbolsLayer && isCapsLock -> tokens.bareInk
                                                    !isSymbolsLayer && isShifted -> tokens.key
                                                    else -> tokens.fnKey
                                                },
                                                alwaysFilled = !isSymbolsLayer && isCapsLock,
                                                rolloverController = rolloverController,
                                                chordingEnabled = featurePrefs.chordingEnabled && !isSymbolsLayer,
                                                onChordStart = {
                                                    if (!isShifted && !isCapsLock) {
                                                        shiftChordActivated = true
                                                        onShift()
                                                    } else {
                                                        shiftChordActivated = false
                                                    }
                                                },
                                                onChordReleaseAtRoot = { rootPt ->
                                                    val target = keyBoundsMap.keyAt(rootPt)
                                                    if (target != null) {
                                                        val shouldReset = shiftChordActivated
                                                        shiftChordActivated = false
                                                        fireKeyFeedback()
                                                        onCharKey(target.uppercaseChar())
                                                        if (shouldReset) onCancelShift()
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                },
                                                onChordCancel = {
                                                    if (shiftChordActivated && !isCapsLock) {
                                                        onCancelShift()
                                                    }
                                                    shiftChordActivated = false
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
                                                    .weight(EDGE_KEY_WEIGHT)
                                                    .testTag("key_shift")
                                            ) {
                                                if (isSymbolsLayer) {
                                                    Text(
                                                        text = if (symbolSubPage == 0) "=\\<" else "123",
                                                        fontFamily = keyFontFamily,
                                                        fontSize = keySp(15f),
                                                        fontWeight = FontWeight.Medium,
                                                        color = tokens.fnInk
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.KeyboardCapslock,
                                                        contentDescription = when {
                                                            isCapsLock -> "Khóa chữ hoa"
                                                            isShifted -> "Chữ hoa"
                                                            else -> "Chữ thường"
                                                        },
                                                        tint = when {
                                                            isCapsLock -> readableOn(tokens.bareInk.copy(alpha = 1f), if (tokens.photo == null || !tokens.isDark) tokens.bed else Color.Black)
                                                            isShifted -> tokens.ink
                                                            else -> tokens.fnInk
                                                        },
                                                        modifier = Modifier.size(22.dp)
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
                                                KeyButton(
                                                    label = display,
                                                    secondaryHint = sub,
                                                    slotHeight = slotHeight,
                                                    corner = keyCorner,
                                                    horizPad = keyHorizPad,
                                                    vertPad = keyVertPad,
                                                    fontFamily = keyFontFamily,
                                                    fontWeight = keyFontWeight,
                                                    fontScale = keyFontScale,
                                                    letterSpacingSp = keyLetterSpacingSp,
                                                    hintScale = hintScale,
                                                    showHint = showHintLabels,
                                                    rolloverController = rolloverController,
                                                    slideToNeighborEnabled = allowSlideToNeighbor,
                                                    keyBoundsMap = if (allowSlideToNeighbor) keyBoundsMap else null,
                                                    onSlideCommitChar = if (allowSlideToNeighbor) onSlideNeighborChar else null,
                                                    flickEnabled = featurePrefs.flickKeysEnabled,
                                                    showPopup = effectiveShowPopup,
                                                    longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                    containerLeftInRoot = containerLeftInRoot,
                                                    containerWidthPx = containerWidthPx,
                                                    trayOptions = PopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                                    onBoundsChanged = { rect ->
                                                        if (raw.length == 1) {
                                                            keyBoundsMap.put(boundsLayout, raw[0].lowercaseChar(), rect)
                                                        }
                                                    },
                                                    onPressFeedback = { fireKeyFeedback() },
                                                    onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                    onPopupChange = { activePopupState.value = it },
                                                    onPopupDismiss = dismissOwnedPopup,
                                                    onClick = {
                                                        if (isSymbolsLayer) onPunctuationKey(raw)
                                                        else onCharKey(display.first())
                                                    },
                                                    onTrayCommit = { picked -> onPunctuationKey(picked) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }

                                            BackspaceKey(
                                                slotHeight = slotHeight,
                                                corner = corners.function,
                                                horizPad = keyHorizPad,
                                                vertPad = keyVertPad,
                                                gestureDeleteEnabled = featurePrefs.gestureDeleteEnabled,
                                                progressiveEnabled = featurePrefs.progressiveBackspaceEnabled,
                                                speed = keys.deleteSpeed,
                                                wordStartMs = keys.wordDeleteStartMs,
                                                rolloverController = rolloverController,
                                                onPressFeedback = { fireKeyFeedback(kind = KeyKind.DELETE) },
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
                                                    if (count != swipeDeleteWords) {
                                                        if (count > 0) fireKeyFeedback(isLight = true)
                                                        swipeDeleteWords = count
                                                        onSwipeDeletePreview(count)
                                                    }
                                                },
                                                onCommitSwipeDelete = { count ->
                                                    swipeDeleteWords = 0
                                                    if (count > 0) {
                                                        fireKeyFeedback()
                                                        onDeleteWords(count)
                                                    } else {
                                                        onSwipeDeletePreview(0)
                                                    }
                                                },
                                                modifier = Modifier.weight(EDGE_KEY_WEIGHT)
                                            )
                                        }

                                        val bottomRow = remember(featurePrefs, fieldType, isSymbolsLayer) {
                                            bottomRowFor(
                                                featurePrefs,
                                                needsPunctuation = isSymbolsLayer || fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI
                                            )
                                        }

                                        // Row 4: Adaptive Bottom Row (Symmetric Capsule Anchors)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            bottomRow.forEach { bottomKey ->
                                                when (bottomKey) {
                                                    BottomKey.SYMBOLS -> {
                                                        // ?123 / ABC pill (Supports Chording: hold ?123, slide to symbol, release → auto-return ABC!)
                                                        var symbolsChordActivated by remember { mutableStateOf(false) }
                                                        FastActionKey(
                                                            slotHeight = slotHeight,
                                                            corner = corners.function,
                                                            horizPad = keyHorizPad,
                                                            vertPad = keyVertPad,
                                                            background = tokens.fnKey,
                                                            rolloverController = rolloverController,
                                                            chordingEnabled = featurePrefs.chordingEnabled && !isSymbolsLayer && symbolsStart != SymbolsStart.NUMPAD,
                                                            onChordStart = {
                                                                if (!isSymbolsLayer) {
                                                                    symbolsChordActivated = true
                                                                    onToggleSymbols()
                                                                } else {
                                                                    symbolsChordActivated = false
                                                                }
                                                            },
                                                            onChordReleaseAtRoot = { rootPt ->
                                                                val target = keyBoundsMap.keyAt(rootPt)
                                                                if (target != null && isSymbolsLayer) {
                                                                    symbolsChordActivated = false
                                                                    fireKeyFeedback()
                                                                    onPunctuationKey(target.toString())
                                                                    onExitSymbols()
                                                                    true
                                                                } else {
                                                                    false
                                                                }
                                                            },
                                                            onChordCancel = {
                                                                if (symbolsChordActivated) {
                                                                    onExitSymbols()
                                                                }
                                                                symbolsChordActivated = false
                                                            },
                                                            onPressFeedback = { fireKeyFeedback() },
                                                            onClick = { onToggleSymbols() },
                                                            modifier = Modifier
                                                                .weight(EDGE_KEY_WEIGHT)
                                                                .testTag("key_symbols_toggle")
                                                        ) {
                                                            Text(
                                                                text = if (isSymbolsLayer) "ABC" else "123",
                                                                fontFamily = keyFontFamily,
                                                                fontSize = keySp(15f),
                                                                fontWeight = FontWeight.Medium,
                                                                color = tokens.fnInk
                                                            )
                                                        }
                                                    }
                                                    BottomKey.EMOJI -> {
                                                        // Left-middle key: Numpad in symbols layer, Emoji in ABC layer
                                                        FastActionKey(
                                                            slotHeight = slotHeight,
                                                            corner = corners.function,
                                                            horizPad = keyHorizPad,
                                                            vertPad = keyVertPad,
                                                            background = tokens.fnKey,
                                                            rolloverController = rolloverController,
                                                            onPressFeedback = { fireKeyFeedback() },
                                                            onClick = {
                                                                if (isSymbolsLayer) {
                                                                    onSelectPanel(KeyboardPanelMode.NUMPAD)
                                                                } else {
                                                                    onSelectPanel(KeyboardPanelMode.EMOJI)
                                                                }
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("key_emoji_or_numpad")
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isSymbolsLayer) Icons.Outlined.Dialpad else Icons.Outlined.SentimentSatisfiedAlt,
                                                                contentDescription = if (isSymbolsLayer) "Bàn phím số" else "Biểu tượng cảm xúc",
                                                                tint = tokens.fnInk,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    }
                                                    BottomKey.GLOBE -> {
                                                        // Optional Dedicated Globe Language Key (Tap = cycle lang, Long-press = Android IME picker)
                                                            FastActionKey(
                                                                slotHeight = slotHeight,
                                                                corner = corners.function,
                                                                horizPad = keyHorizPad,
                                                                vertPad = keyVertPad,
                                                                background = tokens.fnKey,
                                                                rolloverController = rolloverController,
                                                                onPressFeedback = { fireKeyFeedback() },
                                                                onClick = { onCycleLanguage() },
                                                                onLongClick = { onSwitchInputMethodPicker() },
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("key_globe_language")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Language,
                                                                    contentDescription = "Đổi ngôn ngữ hoặc bàn phím",
                                                                    tint = tokens.fnInk,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                    }
                                                    BottomKey.COMMA -> {
                                                        val leftPunct = when {
                                                                isSymbolsLayer -> ","
                                                                fieldType == KeyboardFieldType.EMAIL -> "@"
                                                                fieldType == KeyboardFieldType.URI -> "/"
                                                                else -> ","
                                                            }
                                                            KeyButton(
                                                                label = leftPunct,
                                                                secondaryHint = null,
                                                                slotHeight = slotHeight,
                                                                corner = corners.function,
                                                                horizPad = keyHorizPad,
                                                                vertPad = keyVertPad,
                                                                fontFamily = keyFontFamily,
                                                                fontWeight = keyFontWeight,
                                                                fontScale = keyFontScale,
                                                                isActionTint = true,
                                                                rolloverController = rolloverController,
                                                                flickEnabled = false,
                                                                showPopup = effectiveShowPopup,
                                                                longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                                containerLeftInRoot = containerLeftInRoot,
                                                                containerWidthPx = containerWidthPx,
                                                                trayOptions = listOf(",", "@", "/", "-", "_"),
                                                                onPressFeedback = { fireKeyFeedback() },
                                                                onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                                onPopupChange = { activePopupState.value = it },
                                                                onPopupDismiss = dismissOwnedPopup,
                                                                onClick = { onPunctuationKey(leftPunct) },
                                                                onTrayCommit = { onPunctuationKey(it) },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                    }
                                                    BottomKey.SPACE -> {
                                                        // Spacebar: Deadzone + Axis-Locked Cursor Trackpad + Long-press Language Switcher!
                                                        val spaceLabel = remember(activeLanguage, featurePrefs.katakanaMode) {
                                                            when (activeLanguage) {
                                                                KeyboardLanguage.VI -> "Tiếng Việt"
                                                                KeyboardLanguage.JA -> {
                                                                    if (featurePrefs.katakanaMode) "カタカナ" else "ひらがな"
                                                                }
                                                                else -> activeLanguage.spaceLabel
                                                            }
                                                        }

                                                        val spaceWeight = spaceBarWeight(bottomRow)

                                                        Box(modifier = Modifier.weight(spaceWeight)) {
                                                            SpacebarKey(
                                                                label = spaceLabel,
                                                                slotHeight = slotHeight,
                                                                corner = corners.space,
                                                                horizPad = keyHorizPad,
                                                                vertPad = keyVertPad,
                                                                fontFamily = keyFontFamily,
                                                                cursorTrackpadEnabled = featurePrefs.spacebarCursorEnabled,
                                                                sensitivity = featurePrefs.spacebarSensitivity,
                                                                rolloverController = rolloverController,
                                                                onPressFeedback = { fireKeyFeedback(kind = KeyKind.SPACE) },
                                                                onTapSpace = { onSpace() },
                                                                onCursorStep2D = { dx, dy ->
                                                                    fireKeyFeedback(isLight = true)
                                                                    onCursorMove2D(dx, dy)
                                                                },
                                                                onLongPressLanguageMenu = {
                                                                    fireKeyFeedback()
                                                                    menu?.show(
                                                                        ImeOverlayMenuRequest(
                                                                            "Ngôn ngữ và kiểu gõ",
                                                                            buildList {
                                                                                featurePrefs.enabledLanguages
                                                                                    .map { KeyboardLanguage.fromCode(it) }
                                                                                    .distinct()
                                                                                    .ifEmpty { listOf(KeyboardLanguage.VI, KeyboardLanguage.EN) }
                                                                                    .forEach { lang ->
                                                                                        add(ImeOverlayMenuItem(lang.displayName, selected = lang == activeLanguage) { onSelectLanguage(lang) })
                                                                                    }
                                                                                if (activeLanguage == KeyboardLanguage.VI) {
                                                                                    val next = if (InputMethodMode.fromRaw(settings.inputMethod) == InputMethodMode.TELEX) "VNI" else "Telex"
                                                                                    add(ImeOverlayMenuItem("Đổi kiểu gõ sang $next") { onToggleInputMethod() })
                                                                                } else if (activeLanguage == KeyboardLanguage.JA) {
                                                                                    add(ImeOverlayMenuItem(if (featurePrefs.katakanaMode) "Chuyển sang Hiragana" else "Chuyển sang Katakana") { onToggleKatakana() })
                                                                                }
                                                                                add(ImeOverlayMenuItem("Chọn bàn phím khác") { onSwitchInputMethodPicker() })
                                                                            }
                                                                        )
                                                                    )
                                                                }
                                                            )

                                                        }
                                                    }
                                                    BottomKey.PERIOD -> {
                                                        // Period key with 1:1 left-tracked slide-to-select punctuation / domain tray
                                                            KeyButton(
                                                                label = ".",
                                                                secondaryHint = if (fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) ".com" else "!",
                                                                slotHeight = slotHeight,
                                                                corner = corners.function,
                                                                horizPad = keyHorizPad,
                                                                vertPad = keyVertPad,
                                                                fontFamily = keyFontFamily,
                                                                fontWeight = keyFontWeight,
                                                                fontScale = keyFontScale,
                                                                isActionTint = true,
                                                                rolloverController = rolloverController,
                                                                flickEnabled = featurePrefs.flickKeysEnabled,
                                                                showPopup = effectiveShowPopup,
                                                                longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                                                containerLeftInRoot = containerLeftInRoot,
                                                                containerWidthPx = containerWidthPx,
                                                                trayOptions = PopupTrays.optionsFor(".", null, false, fieldType),
                                                                onPressFeedback = { fireKeyFeedback() },
                                                                onTrayTickFeedback = { fireKeyFeedback(isLight = true) },
                                                                onPopupChange = { activePopupState.value = it },
                                                                onPopupDismiss = dismissOwnedPopup,
                                                                onClick = { onPunctuationKey(".") },
                                                                onTrayCommit = { onPunctuationKey(it) },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                    }
                                                    BottomKey.ENTER -> {
                                                        // Adaptive Enter Pill + Long-Press quick menu (One-Handed / Emoji / Newline)
                                                        val enterIcon = when (imeAction) {
                                                            KeyboardImeAction.SEARCH -> Icons.Outlined.Search
                                                            KeyboardImeAction.SEND -> Icons.Outlined.ArrowUpward
                                                            KeyboardImeAction.GO, KeyboardImeAction.NEXT -> Icons.AutoMirrored.Outlined.ArrowForward
                                                            KeyboardImeAction.DONE -> Icons.Outlined.Check
                                                            KeyboardImeAction.NEWLINE -> Icons.AutoMirrored.Outlined.KeyboardReturn
                                                        }
                                                        Box(modifier = Modifier.weight(EDGE_KEY_WEIGHT)) {
                                                            FastActionKey(
                                                                slotHeight = slotHeight,
                                                                corner = corners.enter,
                                                                horizPad = keyHorizPad,
                                                                vertPad = keyVertPad,
                                                                background = tokens.accent,
                                                                alwaysFilled = tokens.style.enterBackground,
                                                                rolloverController = rolloverController,
                                                                onPressFeedback = { fireKeyFeedback() },
                                                                onClick = { onEnter() },
                                                                onLongClick = {
                                                                    fireKeyFeedback()
                                                                    menu?.show(
                                                                        ImeOverlayMenuRequest(
                                                                            "Phím Enter",
                                                                            listOf(
                                                                                ImeOverlayMenuItem("Xuống dòng", icon = Icons.AutoMirrored.Outlined.KeyboardReturn) { onPunctuationKey("\n") },
                                                                                ImeOverlayMenuItem(
                                                                                    if (oneHanded == OneHandedMode.NONE) "Chế độ một tay" else "Tắt chế độ một tay",
                                                                                    icon = Icons.Outlined.StayCurrentPortrait
                                                                                ) { onSetOneHanded(if (oneHanded == OneHandedMode.NONE) OneHandedMode.RIGHT else OneHandedMode.NONE) },
                                                                                ImeOverlayMenuItem("Mở bảng emoji", icon = Icons.Outlined.EmojiEmotions) { onSelectPanel(KeyboardPanelMode.EMOJI) }
                                                                            )
                                                                        )
                                                                    )
                                                                },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .testTag("key_enter")
                                                            ) {
                                                                Icon(
                                                                    imageVector = enterIcon,
                                                                    contentDescription = "Xác nhận",
                                                                    tint = if (tokens.style.enterBackground) tokens.onAccent else tokens.bareInk,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    else -> ExtraBottomKey(
                                                            key = bottomKey, slotHeight = slotHeight, corner = corners.function,
                                                            horizPad = keyHorizPad, vertPad = keyVertPad, listening = voiceState is VoiceInputState.Listening,
                                                            rolloverController = rolloverController,
                                                            onPressFeedback = { fireKeyFeedback() },
                                                            onClick = {
                                                                when (bottomKey) {
                                                                    BottomKey.MIC -> onVoiceToggle()
                                                                    BottomKey.CLIPBOARD -> onSelectPanel(KeyboardPanelMode.CLIPBOARD)
                                                                    BottomKey.LEFT -> onCursorMove(-1)
                                                                    else -> onCursorMove(1)
                                                                }
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                }
                                            }
                                        }
                                    }

                                    // Isolated Glide Trail Overlay (avoids recomposing keys on trail updates)
                                    GlideTrailOverlay(
                                        visible = isGliding && featurePrefs.showGlideTrail && !tokens.lite,
                                        pointsProvider = { glidePoints },
                                        trailColor = glideTrailColor.copy(alpha = 0.80f),
                                        strokeWidthDp = featurePrefs.glideTrailThicknessDp.coerceIn(2f, 10f),
                                        modifier = Modifier.matchParentSize()
                                    )
                                    PalmGuard(keys.palmMarginDp, Modifier.matchParentSize())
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
                }

                // 5. Zero-Jitter Floating Drag Handle (`localToWindow`) + Dual Corner Width Resize + Dock Button
                if (isFloating) {
                    var dragBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(
                                if (isNearBottomDock) colors.primaryContainer.copy(alpha = 0.72f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left resize handle (48dp touch target)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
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
                                imageVector = Icons.Outlined.UnfoldMore,
                                contentDescription = "Kéo góc trái để đổi chiều rộng",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(90f)
                            )
                        }

                        Surface(
                            onClick = onToggleFloating,
                            shape = RoundedCornerShape(12.dp),
                            color = colors.primaryContainer.copy(alpha = 0.78f),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("floating_dock_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Dock,
                                    contentDescription = "Ghim lại đáy màn hình",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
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
                                .height(48.dp)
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

                        // Right resize handle (48dp touch target)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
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
                                imageVector = Icons.Outlined.UnfoldMore,
                                contentDescription = "Kéo để đổi độ rộng phím nổi",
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

        menuRequest?.let { request ->
            ActiveImeOverlayMenu(request, onDismiss = { menuRequest = null }, modifier = Modifier.matchParentSize())
        }

        // 6. Isolated Unclipped Floating Key Preview / Slide-to-Select Popup Overlay
        KeyPopupOverlayHost(
            popupProvider = { activePopupState.value },
            containerLeftInRoot = containerLeftInRoot,
            containerTopInRoot = containerTopInRoot,
            containerWidthPx = containerWidthPx,
            scale = featurePrefs.look.popupScale.coerceIn(0.8f, 1.5f)
        )
    }
}
    }

@Composable
internal fun KeyRowWithOptionalSplit(
    splitMode: Boolean,
    splitGap: Dp = 36.dp,
    keys: List<String>,
    splitIndex: Int,
    onMergeSplit: () -> Unit = {},
    showMergeIcon: Boolean = false,
    content: @Composable RowScope.(Int, String) -> Unit
) {
    val tokens = LocalLumina.current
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
                            imageVector = Icons.Outlined.CloseFullscreen,
                            contentDescription = "Gộp lại bàn phím thường",
                            tint = tokens.ink.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(splitGap))
                }
            }
            content(idx, key)
        }
    }
}

internal fun formatKeyLabel(
    raw: String,
    isSymbolsLayer: Boolean,
    upper: Boolean,
    language: KeyboardLanguage
): String {
    if (isSymbolsLayer) return raw
    if (language == KeyboardLanguage.KO || language == KeyboardLanguage.TH) return raw
    return if (upper) raw.uppercase() else raw
}
