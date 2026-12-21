package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.rotate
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
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.GlideTypingEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLanguageLayouts
import com.example.ui.theme.LocalLiquidGlass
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
    onGlideWord: (List<String>) -> Unit = {},
    onBackspace: () -> Unit,
    onBackspaceRepeat: () -> Unit = onBackspace,
    onDeleteWords: (Int) -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onSpace: () -> Unit,
    onCursorMove: (Int) -> Unit = {},
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onInvokeTool: (GboardToolId) -> Unit = {},
    onTogglePinTool: (GboardToolId) -> Unit = {},
    onSelectPanel: (KeyboardPanelMode) -> Unit = {},
    onToggleSymbols: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onCycleLanguage: () -> Unit,
    onSelectLanguage: (KeyboardLanguage) -> Unit = {},
    onToggleKatakana: () -> Unit = {},
    onSetOneHanded: (OneHandedMode) -> Unit,
    onToggleFloating: () -> Unit = {},
    onFloatingDragDelta: (Float, Float) -> Unit = { _, _ -> },
    onFloatingWidthDelta: (Float) -> Unit = {},
    onFloatingDragEnd: () -> Unit = {},
    onHeightScaleChange: (Float) -> Unit = {},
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
    onApplyAiResult: () -> Unit,
    onDismissAi: () -> Unit,
    onPlayKeySound: () -> Unit = {},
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
    val cornerRadius = if (glass.isGboardMaterialStyle) {
        settings.keyCornerRadiusDp.toFloat().coerceIn(6f, 12f).dp
    } else {
        settings.keyCornerRadiusDp.toFloat().coerceIn(8f, 20f).dp
    }
    val visualStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)

    var symbolSubPage by remember(isSymbolsLayer) { mutableIntStateOf(0) }
    var activePopup by remember { mutableStateOf<KeyPopupOverlayState?>(null) }
    var swipeDeleteWords by remember { mutableIntStateOf(0) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    // Container coordinates for popup & glide positioning
    var containerLeftInRoot by remember { mutableFloatStateOf(0f) }
    var containerTopInRoot by remember { mutableFloatStateOf(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1080f) }

    // Glide typing tracking
    val keyBoundsMap = remember { mutableStateMapOf<Char, Rect>() }
    val glidePoints = remember { mutableStateListOf<Offset>() }
    val glideLetters = remember { mutableStateListOf<Char>() }
    var isGliding by remember { mutableStateOf(false) }

    fun fireKeyFeedback() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        if (featurePrefs.keypressSoundEnabled) {
            onPlayKeySound()
        }
    }

    // Build authentic 3-slot Gboard suggestion model:
    // Slot 0 (rendered CENTER bold) = Inline Math / Shortcut / Auto-Correct / Top Suggestion
    // Slot 1 (rendered LEFT) = Verbatim typed word (when composing & not already primary) OR 2nd suggestion
    // Slot 2 (rendered RIGHT) = Predicted Emoji (when available) OR 3rd suggestion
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
        // Keep user's exact verbatim composing word in slot 1 (left) just like Gboard!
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

    // Wallpaper bitmap if custom wallpaper mode is selected
    val wallpaperBitmap = remember(featurePrefs.wallpaperImagePath, visualStyle) {
        if (visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER && featurePrefs.wallpaperImagePath.isNotBlank()) {
            ClipboardImageStore.decodeThumbnail(featurePrefs.wallpaperImagePath, 960)
        } else {
            null
        }
    }

    val containerShape = if (isFloating) RoundedCornerShape(22.dp) else RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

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
            if (wallpaperBitmap != null) {
                Image(
                    bitmap = wallpaperBitmap.asImageBitmap(),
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
                // Subtle Liquid Glass sheen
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
                    .padding(bottom = if (isFloating) 4.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Authentic 44dp Gboard Top Strip (Tools Grid ↔ 4 Pinned Tools ↔ 3-Column Suggestions + Mic/Undo)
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
                lastDeletedWordUndo = lastDeletedWordUndo,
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
                                "Đang nghe (${activeLanguage.spaceLabel})... Nói 'dấu chấm', 'xuống dòng', 'xóa'"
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
                        onApply = onApplyAiResult,
                        onDismiss = onDismissAi
                    )
                }
                KeyboardPanelMode.RESIZE -> {
                    InlineResizeBar(
                        currentScale = scale,
                        onScaleChange = onHeightScaleChange,
                        onDone = { onSelectPanel(KeyboardPanelMode.NONE) }
                    )
                }
                else -> {}
            }

            // Optional Gboard Emoji Fast-Access Bar
            if (featurePrefs.emojiFastAccessBar && panelMode == KeyboardPanelMode.NONE) {
                EmojiFastAccessBar(
                    recentEmojis = recentEmojis,
                    onEmojiClick = {
                        fireKeyFeedback()
                        onEmojiClick(it)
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
                        onTogglePinTool = onTogglePinTool
                    )
                }

                KeyboardPanelMode.EMOJI -> {
                    GboardExpressionDrawer(
                        recentEmojis = recentEmojis,
                        customStickers = customStickers,
                        customGifs = customGifs,
                        litePerformanceMode = glass.litePerformanceMode,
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

                        // Key Grid Container (zero dead-zones + non-blocking multi-thumb rollover + Glide Typing)
                        val allowGlide = featurePrefs.glideTypingEnabled &&
                            !isSymbolsLayer &&
                            (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)
                        val glideThresholdPx = with(density) { 42.dp.toPx() }
                        val currentOnGlideWord by rememberUpdatedState(onGlideWord)
                        val currentLangMode by rememberUpdatedState(settings.languageMode)
                        val currentShifted by rememberUpdatedState(isShifted || isCapsLock)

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

                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        // Never steal multi-thumb fast rollover typing!
                                                        if (event.changes.count { it.pressed } > 1) {
                                                            if (localGliding) {
                                                                localGliding = false
                                                                isGliding = false
                                                            }
                                                            glidePoints.clear()
                                                            glideLetters.clear()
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

                                                        // Only engage Glide when single finger genuinely drags across >= 2 keys!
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
                                                            capitalizeFirst = currentShifted
                                                        )
                                                        if (decoded.isNotEmpty()) {
                                                            fireKeyFeedback()
                                                            currentOnGlideWord(decoded)
                                                        }
                                                    }
                                                    isGliding = false
                                                    glidePoints.clear()
                                                    glideLetters.clear()
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                val slotHeight = keyHeight + 6.dp

                                // Dedicated Number Row (if enabled & not in Symbols layer)
                                if (settings.showNumberRow && !isSymbolsLayer) {
                                    KeyRowWithOptionalSplit(
                                        splitMode = featurePrefs.splitKeyboardMode && !isFloating && oneHanded == OneHandedMode.NONE,
                                        keys = ROW_NUMBERS,
                                        splitIndex = 5
                                    ) { num ->
                                        GboardKeyButton(
                                            label = num,
                                            secondaryHint = null,
                                            slotHeight = (keyHeight.value * 0.84f + 5f).dp,
                                            cornerRadius = cornerRadius,
                                            showPopup = featurePrefs.showKeyPopupPreview,
                                            longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                            containerLeftInRoot = containerLeftInRoot,
                                            containerWidthPx = containerWidthPx,
                                            trayOptions = GboardPopupTrays.optionsFor(num, null, false, fieldType),
                                            onPressFeedback = { fireKeyFeedback() },
                                            onTrayTickFeedback = {
                                                if (settings.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
                                            onPopupChange = { activePopup = it },
                                            onClick = { onPunctuationKey(num) },
                                            onTrayCommit = { picked -> onPunctuationKey(picked) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                val rows = remember(isSymbolsLayer, symbolSubPage, activeLanguage, isShifted, isCapsLock) {
                                    if (isSymbolsLayer) {
                                        if (symbolSubPage == 0) {
                                            com.example.engine.LanguageKeyRows(SYM1_ROW_1, SYM1_ROW_2, SYM1_ROW_3)
                                        } else {
                                            com.example.engine.LanguageKeyRows(SYM2_ROW_1, SYM2_ROW_2, SYM2_ROW_3)
                                        }
                                    } else {
                                        MultiLanguageLayouts.rowsFor(activeLanguage, isShifted || isCapsLock)
                                    }
                                }

                                val isSplit = featurePrefs.splitKeyboardMode && !isFloating && oneHanded == OneHandedMode.NONE
                                val showHints = featurePrefs.showSecondaryHints && !isSymbolsLayer &&
                                    (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)

                                // Row 1 (Zero dead zones!)
                                KeyRowWithOptionalSplit(
                                    splitMode = isSplit,
                                    keys = rows.row1,
                                    splitIndex = rows.row1.size / 2
                                ) { raw ->
                                    val idx = rows.row1.indexOf(raw)
                                    val sub = if (showHints && !settings.showNumberRow) ROW_1_SUB.getOrNull(idx) else null
                                    val display = formatKeyLabel(raw, isSymbolsLayer, isShifted || isCapsLock, activeLanguage)
                                    GboardKeyButton(
                                        label = display,
                                        secondaryHint = sub,
                                        slotHeight = slotHeight,
                                        cornerRadius = cornerRadius,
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
                                        onTrayTickFeedback = {
                                            if (settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onPopupChange = { activePopup = it },
                                        onClick = {
                                            if (isSymbolsLayer) onPunctuationKey(raw)
                                            else onCharKey(display.first())
                                        },
                                        onTrayCommit = { picked -> onPunctuationKey(picked) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Row 2 (Gboard subtle 0.45f side indent when 9 keys + zero dead zones!)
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
                                            onTrayTickFeedback = {
                                                if (settings.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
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

                                // Row 3: [Shift / =\<] + letters + [Backspace] (Zero dead zones!)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Authentic Gboard Shift key (instant touch response + clear 3-state visuals)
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
                                                color = colors.onPrimaryContainer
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
                                                    isShifted -> colors.primary
                                                    else -> colors.onPrimaryContainer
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
                                            onTrayTickFeedback = {
                                                if (settings.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
                                            onPopupChange = { activePopup = it },
                                            onClick = {
                                                if (isSymbolsLayer) onPunctuationKey(raw)
                                                else onCharKey(display.first())
                                            },
                                            onTrayCommit = { picked -> onPunctuationKey(picked) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Right action key: Backspace with accelerating auto-repeat + multi-word swipe delete!
                                    GboardBackspaceKey(
                                        slotHeight = slotHeight,
                                        cornerRadius = cornerRadius,
                                        gestureDeleteEnabled = featurePrefs.gestureDeleteEnabled,
                                        onPressFeedback = { fireKeyFeedback() },
                                        onTapDelete = { onBackspace() },
                                        onRepeatDelete = {
                                            if (settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onBackspaceRepeat()
                                        },
                                        onSwipeCountChanged = { count ->
                                            if (count > 0 && count != swipeDeleteWords && settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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

                                // Row 4: Adaptive Gboard Bottom Row (Zero dead zones!)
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
                                            .weight(1.45f)
                                            .testTag("key_symbols_toggle")
                                    ) {
                                        Text(
                                            text = if (isSymbolsLayer) "ABC" else "?123",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onPrimaryContainer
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
                                            .weight(1.0f)
                                            .testTag("key_emoji_or_numpad")
                                    ) {
                                        Icon(
                                            imageVector = if (isSymbolsLayer) Icons.Rounded.Dialpad else Icons.Rounded.EmojiEmotions,
                                            contentDescription = if (isSymbolsLayer) "Bàn phím số" else "Biểu tượng cảm xúc",
                                            tint = colors.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // Adaptive Comma / @ / / key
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
                                        isActionTint = true,
                                        showPopup = featurePrefs.showKeyPopupPreview,
                                        longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                        containerLeftInRoot = containerLeftInRoot,
                                        containerWidthPx = containerWidthPx,
                                        trayOptions = listOf(",", "@", "/", "-", "_"),
                                        onPressFeedback = { fireKeyFeedback() },
                                        onTrayTickFeedback = {
                                            if (settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onPopupChange = { activePopup = it },
                                        onClick = { onPunctuationKey(leftPunct) },
                                        onTrayCommit = { onPunctuationKey(it) },
                                        modifier = Modifier.weight(0.95f)
                                    )

                                    // Spacebar: Cursor Trackpad + Long-press Language Switcher!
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

                                    Box(modifier = Modifier.weight(3.85f)) {
                                        GboardSpacebarKey(
                                            label = spaceLabel,
                                            slotHeight = slotHeight,
                                            cornerRadius = cornerRadius,
                                            cursorTrackpadEnabled = featurePrefs.spacebarCursorEnabled,
                                            onPressFeedback = { fireKeyFeedback() },
                                            onTapSpace = { onSpace() },
                                            onCursorStep = { delta ->
                                                if (settings.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                onCursorMove(delta)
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
                                        }
                                    }

                                    // Period key with 1:1 left-tracked slide-to-select punctuation / domain tray
                                    GboardKeyButton(
                                        label = ".",
                                        secondaryHint = if (fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) ".com" else "!",
                                        slotHeight = slotHeight,
                                        cornerRadius = cornerRadius,
                                        isActionTint = true,
                                        showPopup = featurePrefs.showKeyPopupPreview,
                                        longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                        containerLeftInRoot = containerLeftInRoot,
                                        containerWidthPx = containerWidthPx,
                                        trayOptions = GboardPopupTrays.optionsFor(".", null, false, fieldType),
                                        onPressFeedback = { fireKeyFeedback() },
                                        onTrayTickFeedback = {
                                            if (settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onPopupChange = { activePopup = it },
                                        onClick = { onPunctuationKey(".") },
                                        onTrayCommit = { onPunctuationKey(it) },
                                        modifier = Modifier.weight(0.95f)
                                    )

                                    // Adaptive Gboard Enter / Search / Send / Go / Next / Done Pill
                                    val enterIcon = when (imeAction) {
                                        KeyboardImeAction.SEARCH -> Icons.Rounded.Search
                                        KeyboardImeAction.SEND -> Icons.AutoMirrored.Rounded.Send
                                        KeyboardImeAction.GO, KeyboardImeAction.NEXT -> Icons.AutoMirrored.Rounded.ArrowForward
                                        KeyboardImeAction.DONE -> Icons.Rounded.Check
                                        KeyboardImeAction.NEWLINE -> Icons.AutoMirrored.Rounded.KeyboardReturn
                                    }
                                    GboardFastActionKey(
                                        slotHeight = slotHeight,
                                        cornerRadius = 50.dp,
                                        background = colors.primary,
                                        showBorder = false,
                                        onPressFeedback = { fireKeyFeedback() },
                                        onClick = { onEnter() },
                                        modifier = Modifier
                                            .weight(1.45f)
                                            .testTag("key_enter")
                                    ) {
                                        Icon(
                                            imageVector = enterIcon,
                                            contentDescription = "Xác nhận",
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }

                            // Glide Trail Overlay
                            if (isGliding && featurePrefs.showGlideTrail && !glass.litePerformanceMode && glidePoints.size >= 2) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val path = Path().apply {
                                        moveTo(glidePoints[0].x, glidePoints[0].y)
                                        for (i in 1 until glidePoints.size) {
                                            lineTo(glidePoints[i].x, glidePoints[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = colors.primary.copy(alpha = 0.72f),
                                        style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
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
                        // Left: Dock-to-bottom quick button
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

                        // Center: Authentic Gboard Floating Drag Pill (free 2D movement!)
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

                        // Right: Corner horizontal width resize grip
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

        // 6. Unclipped Floating Key Preview / Slide-to-Select Popup Overlay
        activePopup?.let { popup ->
            KeyPopupOverlay(
                state = popup,
                containerLeftInRoot = containerLeftInRoot,
                containerTopInRoot = containerTopInRoot,
                containerWidthPx = containerWidthPx
            )
        }
    }
}

@Composable
private fun KeyRowWithOptionalSplit(
    splitMode: Boolean,
    keys: List<String>,
    splitIndex: Int,
    content: @Composable RowScope.(String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEachIndexed { idx, key ->
            if (splitMode && idx == splitIndex) {
                Spacer(modifier = Modifier.width(34.dp))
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
 * Zero-dead-zone fast-touch action key (Shift, ?123, Emoji, Enter) with instant press response.
 */
@Composable
private fun GboardFastActionKey(
    slotHeight: Dp,
    cornerRadius: Dp,
    background: Color,
    showBorder: Boolean = true,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val currentClick by rememberUpdatedState(onClick)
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
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }
                    }
                    isPressed = false
                    if (!cancelled) {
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
    isActionTint: Boolean = false,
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

    // Outer Box owns the FULL edge-to-edge hitbox (zero dead zones!); visual keycap sits inside padding!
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
                    isPressed = true
                    currentFeedback()
                    var trayOpen = false
                    var selectedIdx = 0
                    var trayMetrics: PopupTrayMetrics? = null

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
                        if (isPressed && currentTrayOptions.isNotEmpty()) {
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
                        }
                    }

                    longPressJob.cancel()
                    isPressed = false
                    onPopupChange(null)

                    if (!cancelled) {
                        if (trayOpen && currentTrayOptions.isNotEmpty()) {
                            currentTrayCommit(currentTrayOptions[selectedIdx.coerceIn(0, currentTrayOptions.lastIndex)])
                        } else {
                            currentClick()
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
                fontSize = 9.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            fontSize = if (label.length > 2) 13.sp else 20.sp,
            fontWeight = FontWeight.Normal,
            color = if (isActionTint) colors.onPrimaryContainer else colors.onSurface,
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

                    // When gesture-delete is disabled, fire tap immediately on DOWN for 0ms latency!
                    val firedImmediateDown = !gestureDeleteEnabled
                    if (firedImmediateDown) {
                        currentTap()
                    }

                    val repeatJob = scope.launch {
                        delay(300L)
                        if (isPressed && !enteredSwipeMode) {
                            didRepeat = true
                            // First hold-delete tick uses currentTap() when not yet fired on DOWN
                            // so holding Backspace on a selection still deletes the selection cleanly!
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

                            // Only enter swipe-to-delete-words if gestureDeleteEnabled AND hold-repeat hasn't started!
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
                            // If user slid back right to cancel swipe (swipingWords == 0), do NOT delete!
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
            )
            .testTag("key_backspace"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Xóa",
            tint = colors.onPrimaryContainer,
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
    onCursorStep: (Int) -> Unit,
    onLongPressLanguageMenu: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapSpace)
    val currentStep by rememberUpdatedState(onCursorStep)
    val currentLongPress by rememberUpdatedState(onLongPressLanguageMenu)

    var isPressed by remember { mutableStateOf(false) }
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
                    val stepPx = with(density) { 16.dp.toPx() }
                    var lastX = down.position.x

                    val menuJob = scope.launch {
                        delay(450L)
                        if (isPressed && !didMoveCursor) {
                            didOpenMenu = true
                            currentLongPress()
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (cursorTrackpadEnabled && !didOpenMenu) {
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            accumDx += dx
                            if (abs(accumDx) >= stepPx) {
                                change.consume()
                                menuJob.cancel()
                                didMoveCursor = true
                                val steps = (accumDx / stepPx).toInt()
                                accumDx -= steps * stepPx
                                currentStep(steps)
                            }
                        }
                    }

                    menuJob.cancel()
                    isPressed = false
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
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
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
