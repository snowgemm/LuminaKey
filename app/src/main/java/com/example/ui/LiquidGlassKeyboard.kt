package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Upgrade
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
    suggestions: List<String>,
    aiSuggestions: List<String>,
    spellFix: String?,
    matchingShortcutExpansion: String?,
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

    // Build 3-slot suggestion model
    val mergedSuggestions = remember(
        suggestions, aiSuggestions, spellFix, matchingShortcutExpansion
    ) {
        val list = mutableListOf<GboardSuggestionSlot>()
        if (!matchingShortcutExpansion.isNullOrBlank()) {
            list.add(GboardSuggestionSlot(matchingShortcutExpansion, isShortcut = true))
        }
        if (!spellFix.isNullOrBlank() && list.none { it.text == spellFix }) {
            list.add(GboardSuggestionSlot(spellFix, isSpellFix = true))
        }
        suggestions.forEach { s ->
            if (list.none { it.text == s }) list.add(GboardSuggestionSlot(s))
        }
        aiSuggestions.forEach { s ->
            if (list.none { it.text == s }) list.add(GboardSuggestionSlot(s, isAi = true))
        }
        list.take(3)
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                containerLeftInRoot = pos.x
                containerTopInRoot = pos.y
                containerWidthPx = coords.size.width.toFloat().coerceAtLeast(320f)
            }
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
            .testTag("lumina_keyboard_root")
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
                .padding(bottom = if (isFloating) 6.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // 0. True Floating Drag Handle Bar (only when floating)
            if (isFloating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(
                            if (isNearBottomDock) colors.primaryContainer.copy(alpha = 0.7f)
                            else Color.Transparent
                        )
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = { onFloatingDragEnd() },
                                onDragCancel = { onFloatingDragEnd() }
                            ) { change, dragAmount ->
                                change.consume()
                                onFloatingDragDelta(dragAmount.x, dragAmount.y)
                            }
                        }
                        .padding(horizontal = 10.dp)
                        .testTag("floating_drag_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Kéo di chuyển bàn phím nổi",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isNearBottomDock) "Thả tay để ghim đáy" else "Kéo di chuyển tự do",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNearBottomDock) colors.primary else colors.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onToggleFloating,
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("floating_dock_back_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dock,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Ghim đáy",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 1. Authentic 44dp Gboard Top Strip (Tools Grid ↔ 4 Pinned Tools ↔ 3-Column Suggestions + Mic/Undo)
            GboardTopStrip(
                panelMode = panelMode,
                showToolbarTools = isToolbarPinned || panelMode != KeyboardPanelMode.NONE,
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

                        // Key Grid Container (with Glide Typing overlay when enabled on QWERTY)
                        val allowGlide = featurePrefs.glideTypingEnabled &&
                            !isSymbolsLayer &&
                            (activeLanguage == KeyboardLanguage.VI || activeLanguage == KeyboardLanguage.EN)

                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (allowGlide) {
                                            Modifier.pointerInput(activeLanguage, settings.languageMode, isShifted) {
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        glidePoints.clear()
                                                        glideLetters.clear()
                                                        isGliding = false
                                                        val rootPt = Offset(
                                                            start.x + containerLeftInRoot,
                                                            start.y + containerTopInRoot
                                                        )
                                                        glidePoints.add(start)
                                                        findKeyAt(keyBoundsMap, rootPt)?.let { glideLetters.add(it) }
                                                    },
                                                    onDrag = { change, _ ->
                                                        val pos = change.position
                                                        if (glidePoints.isNotEmpty() &&
                                                            (pos - glidePoints.first()).getDistance() > 36f
                                                        ) {
                                                            isGliding = true
                                                            activePopup = null
                                                        }
                                                        if (isGliding) {
                                                            change.consume()
                                                            glidePoints.add(pos)
                                                            val rootPt = Offset(
                                                                pos.x + containerLeftInRoot,
                                                                pos.y + containerTopInRoot
                                                            )
                                                            findKeyAt(keyBoundsMap, rootPt)?.let { ch ->
                                                                if (glideLetters.lastOrNull() != ch) {
                                                                    glideLetters.add(ch)
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        if (isGliding && glideLetters.size >= 2) {
                                                            val langMode = if (activeLanguage == KeyboardLanguage.EN) {
                                                                LanguageMode.EN
                                                            } else {
                                                                LanguageMode.fromRaw(settings.languageMode)
                                                            }
                                                            val decoded = GlideTypingEngine.decode(
                                                                traversedKeys = glideLetters.toList(),
                                                                languageMode = langMode,
                                                                capitalizeFirst = isShifted || isCapsLock
                                                            )
                                                            if (decoded.isNotEmpty()) {
                                                                fireKeyFeedback()
                                                                onGlideWord(decoded)
                                                            }
                                                        }
                                                        isGliding = false
                                                        glidePoints.clear()
                                                        glideLetters.clear()
                                                    },
                                                    onDragCancel = {
                                                        isGliding = false
                                                        glidePoints.clear()
                                                        glideLetters.clear()
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                                            height = (keyHeight.value * 0.82f).dp,
                                            cornerRadius = cornerRadius,
                                            showPopup = featurePrefs.showKeyPopupPreview,
                                            longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                            trayOptions = GboardPopupTrays.optionsFor(num, null, false, fieldType),
                                            onPopupChange = { activePopup = it },
                                            onClick = {
                                                fireKeyFeedback()
                                                onPunctuationKey(num)
                                            },
                                            onTrayCommit = { picked ->
                                                fireKeyFeedback()
                                                onPunctuationKey(picked)
                                            },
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

                                // Row 1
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
                                        height = keyHeight,
                                        cornerRadius = cornerRadius,
                                        showPopup = featurePrefs.showKeyPopupPreview,
                                        longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                        trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                        onBoundsChanged = { rect ->
                                            if (!isSymbolsLayer && raw.length == 1) {
                                                keyBoundsMap[raw[0].lowercaseChar()] = rect
                                            }
                                        },
                                        onPopupChange = { activePopup = it },
                                        onClick = {
                                            fireKeyFeedback()
                                            if (isSymbolsLayer) onPunctuationKey(raw)
                                            else onCharKey(display.first())
                                        },
                                        onTrayCommit = { picked ->
                                            fireKeyFeedback()
                                            onPunctuationKey(picked)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Row 2 (Gboard subtle 0.4f side indent when 9 keys!)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                                            height = keyHeight,
                                            cornerRadius = cornerRadius,
                                            showPopup = featurePrefs.showKeyPopupPreview,
                                            longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                            trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                            onBoundsChanged = { rect ->
                                                if (!isSymbolsLayer && raw.length == 1) {
                                                    keyBoundsMap[raw[0].lowercaseChar()] = rect
                                                }
                                            },
                                            onPopupChange = { activePopup = it },
                                            onClick = {
                                                fireKeyFeedback()
                                                if (isSymbolsLayer) onPunctuationKey(raw)
                                                else onCharKey(display.first())
                                            },
                                            onTrayCommit = { picked ->
                                                fireKeyFeedback()
                                                onPunctuationKey(picked)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (needsIndent) Spacer(modifier = Modifier.weight(0.45f))
                                }

                                // Row 3: [Shift / =\<] + letters + [Backspace]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left action key: Shift OR Symbols sub-page toggle
                                    Surface(
                                        onClick = {
                                            fireKeyFeedback()
                                            if (isSymbolsLayer) {
                                                symbolSubPage = if (symbolSubPage == 0) 1 else 0
                                            } else {
                                                onShift()
                                            }
                                        },
                                        shape = RoundedCornerShape(cornerRadius),
                                        color = if (!isSymbolsLayer && (isShifted || isCapsLock)) {
                                            colors.primaryContainer
                                        } else {
                                            glass.keyActionSurface
                                        },
                                        border = if (glass.showKeyBorders) BorderStroke(0.75.dp, glass.specularBorderTop) else null,
                                        modifier = Modifier
                                            .weight(1.42f)
                                            .height(keyHeight)
                                            .testTag("key_shift")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isSymbolsLayer) {
                                                Text(
                                                    text = if (symbolSubPage == 0) "=\\<" else "?123",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onPrimaryContainer
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isCapsLock) Icons.Rounded.KeyboardCapslock else Icons.Rounded.Upgrade,
                                                    contentDescription = "Chữ hoa",
                                                    tint = if (isShifted || isCapsLock) colors.primary else colors.onPrimaryContainer,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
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
                                            height = keyHeight,
                                            cornerRadius = cornerRadius,
                                            showPopup = featurePrefs.showKeyPopupPreview,
                                            longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                            trayOptions = GboardPopupTrays.optionsFor(raw, sub, isShifted || isCapsLock, fieldType),
                                            onBoundsChanged = { rect ->
                                                if (!isSymbolsLayer && raw.length == 1) {
                                                    keyBoundsMap[raw[0].lowercaseChar()] = rect
                                                }
                                            },
                                            onPopupChange = { activePopup = it },
                                            onClick = {
                                                fireKeyFeedback()
                                                if (isSymbolsLayer) onPunctuationKey(raw)
                                                else onCharKey(display.first())
                                            },
                                            onTrayCommit = { picked ->
                                                fireKeyFeedback()
                                                onPunctuationKey(picked)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    // Right action key: Backspace with accelerating auto-repeat + multi-word swipe delete!
                                    GboardBackspaceKey(
                                        height = keyHeight,
                                        cornerRadius = cornerRadius,
                                        gestureDeleteEnabled = featurePrefs.gestureDeleteEnabled,
                                        onTapDelete = {
                                            fireKeyFeedback()
                                            onBackspace()
                                        },
                                        onSwipeCountChanged = { swipeDeleteWords = it },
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
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // ?123 / ABC pill
                                    Surface(
                                        onClick = {
                                            fireKeyFeedback()
                                            onToggleSymbols()
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = glass.keyActionSurface,
                                        border = if (glass.showKeyBorders) BorderStroke(0.75.dp, glass.specularBorderTop) else null,
                                        modifier = Modifier
                                            .weight(1.45f)
                                            .height(keyHeight)
                                            .testTag("key_symbols_toggle")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isSymbolsLayer) "ABC" else "?123",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onPrimaryContainer
                                            )
                                        }
                                    }

                                    // Left-middle key: Numpad in symbols layer, Emoji/Globe in ABC layer
                                    Surface(
                                        onClick = {
                                            fireKeyFeedback()
                                            if (isSymbolsLayer) {
                                                onSelectPanel(KeyboardPanelMode.NUMPAD)
                                            } else {
                                                onSelectPanel(KeyboardPanelMode.EMOJI)
                                            }
                                        },
                                        shape = RoundedCornerShape(cornerRadius),
                                        color = glass.keyActionSurface,
                                        border = if (glass.showKeyBorders) BorderStroke(0.75.dp, glass.specularBorderTop) else null,
                                        modifier = Modifier
                                            .weight(1.0f)
                                            .height(keyHeight)
                                            .testTag("key_emoji_or_numpad")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isSymbolsLayer) Icons.Rounded.Dialpad else Icons.Rounded.EmojiEmotions,
                                                contentDescription = if (isSymbolsLayer) "Bàn phím số" else "Biểu tượng cảm xúc",
                                                tint = colors.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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
                                        height = keyHeight,
                                        cornerRadius = cornerRadius,
                                        isActionTint = true,
                                        showPopup = featurePrefs.showKeyPopupPreview,
                                        longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                        trayOptions = listOf(",", "@", "/", "-", "_"),
                                        onPopupChange = { activePopup = it },
                                        onClick = {
                                            fireKeyFeedback()
                                            onPunctuationKey(leftPunct)
                                        },
                                        onTrayCommit = {
                                            fireKeyFeedback()
                                            onPunctuationKey(it)
                                        },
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
                                            height = keyHeight,
                                            cornerRadius = cornerRadius,
                                            cursorTrackpadEnabled = featurePrefs.spacebarCursorEnabled,
                                            onTapSpace = {
                                                fireKeyFeedback()
                                                onSpace()
                                            },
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

                                    // Period key with slide-to-select punctuation / domain tray
                                    GboardKeyButton(
                                        label = ".",
                                        secondaryHint = if (fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) ".com" else "!",
                                        height = keyHeight,
                                        cornerRadius = cornerRadius,
                                        isActionTint = true,
                                        showPopup = featurePrefs.showKeyPopupPreview,
                                        longPressDelayMs = featurePrefs.longPressDelayMs.toLong(),
                                        trayOptions = GboardPopupTrays.optionsFor(".", null, false, fieldType),
                                        onPopupChange = { activePopup = it },
                                        onClick = {
                                            fireKeyFeedback()
                                            onPunctuationKey(".")
                                        },
                                        onTrayCommit = {
                                            fireKeyFeedback()
                                            onPunctuationKey(it)
                                        },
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
                                    Surface(
                                        onClick = {
                                            fireKeyFeedback()
                                            onEnter()
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = colors.primary,
                                        modifier = Modifier
                                            .weight(1.45f)
                                            .height(keyHeight)
                                            .testTag("key_enter")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = enterIcon,
                                                contentDescription = "Xác nhận",
                                                tint = colors.onPrimary,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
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
        }

        // 5. Floating Key Preview / Slide-to-Select Popup Overlay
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
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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

@Composable
private fun GboardKeyButton(
    label: String,
    secondaryHint: String?,
    height: Dp,
    cornerRadius: Dp,
    isActionTint: Boolean = false,
    showPopup: Boolean = true,
    longPressDelayMs: Long = 280L,
    trayOptions: List<String> = emptyList(),
    onBoundsChanged: ((Rect) -> Unit)? = null,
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

    var isPressed by remember { mutableStateOf(false) }
    var keyRect by remember { mutableStateOf(Rect.Zero) }

    val bgColor = when {
        isPressed -> colors.primaryContainer.copy(alpha = 0.85f)
        isActionTint -> glass.keyActionSurface
        else -> glass.keySurface
    }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { coords ->
                val r = coords.boundsInRoot()
                keyRect = r
                onBoundsChanged?.invoke(r)
            }
            .clip(shape)
            .background(bgColor)
            .then(
                if (glass.showKeyBorders && bgColor != Color.Transparent) {
                    Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(longPressDelayMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var trayOpen = false
                    var selectedIdx = 0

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
                            trayOpen = true
                            selectedIdx = 0
                            onPopupChange(
                                KeyPopupOverlayState(
                                    primaryLabel = currentLabel,
                                    options = currentTrayOptions,
                                    selectedOptionIndex = 0,
                                    isTrayExpanded = true,
                                    centerXInRoot = keyRect.center.x,
                                    topYInRoot = keyRect.top
                                )
                            )
                        }
                    }

                    val stepPx = with(density) { 36.dp.toPx() }
                    val startX = down.position.x
                    var cancelled = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }
                        if (trayOpen && currentTrayOptions.isNotEmpty()) {
                            change.consume()
                            val dx = change.position.x - startX
                            val rawIdx = (dx / stepPx).roundToInt()
                                .coerceIn(0, currentTrayOptions.lastIndex)
                            if (rawIdx != selectedIdx) {
                                selectedIdx = rawIdx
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
    ) {
        if (!secondaryHint.isNullOrBlank()) {
            Text(
                text = secondaryHint,
                fontSize = 9.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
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
    height: Dp,
    cornerRadius: Dp,
    gestureDeleteEnabled: Boolean,
    onTapDelete: () -> Unit,
    onSwipeCountChanged: (Int) -> Unit,
    onCommitSwipeDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentTap by rememberUpdatedState(onTapDelete)
    val currentSwipeChanged by rememberUpdatedState(onSwipeCountChanged)
    val currentCommitSwipe by rememberUpdatedState(onCommitSwipeDelete)

    var isPressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (isPressed) colors.errorContainer.copy(alpha = 0.7f) else glass.keyActionSurface)
            .then(
                if (glass.showKeyBorders) Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                else Modifier
            )
            .pointerInput(gestureDeleteEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var swipingWords = 0
                    var didRepeat = false
                    val wordStepPx = with(density) { 46.dp.toPx() }
                    val startX = down.position.x

                    val repeatJob = scope.launch {
                        delay(360L)
                        var interval = 88L
                        while (isPressed && swipingWords == 0) {
                            didRepeat = true
                            currentTap()
                            delay(interval)
                            interval = (interval - 8L).coerceAtLeast(38L)
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (gestureDeleteEnabled) {
                            val leftDrag = startX - change.position.x
                            if (leftDrag > wordStepPx * 0.65f) {
                                change.consume()
                                repeatJob.cancel()
                                val count = (leftDrag / wordStepPx).roundToInt().coerceIn(1, 12)
                                if (count != swipingWords) {
                                    swipingWords = count
                                    currentSwipeChanged(count)
                                }
                            } else if (swipingWords > 0) {
                                swipingWords = 0
                                currentSwipeChanged(0)
                            }
                        }
                    }

                    repeatJob.cancel()
                    isPressed = false
                    if (swipingWords > 0) {
                        currentCommitSwipe(swipingWords)
                    } else if (!didRepeat) {
                        currentTap()
                    }
                }
            }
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
    height: Dp,
    cornerRadius: Dp,
    cursorTrackpadEnabled: Boolean,
    onTapSpace: () -> Unit,
    onCursorStep: (Int) -> Unit,
    onLongPressLanguageMenu: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentTap by rememberUpdatedState(onTapSpace)
    val currentStep by rememberUpdatedState(onCursorStep)
    val currentLongPress by rememberUpdatedState(onLongPressLanguageMenu)

    var isPressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(if (isPressed) colors.primaryContainer.copy(alpha = 0.7f) else glass.keySurface)
            .then(
                if (glass.showKeyBorders && glass.keySurface != Color.Transparent) {
                    Modifier.border(0.75.dp, glass.specularBorderTop, shape)
                } else {
                    Modifier
                }
            )
            .pointerInput(cursorTrackpadEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var didMoveCursor = false
                    var didOpenMenu = false
                    var accumDx = 0f
                    val stepPx = with(density) { 18.dp.toPx() }
                    var lastX = down.position.x

                    val menuJob = scope.launch {
                        delay(460L)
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
