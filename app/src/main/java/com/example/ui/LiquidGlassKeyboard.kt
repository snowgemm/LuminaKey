package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ai.AiAssistAction
import com.example.ai.TranslateLanguage
import com.example.data.ClipboardItem
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.engine.GlideTypingEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ROW_NUMBERS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val ROW_1_SUB = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val ROW_2_SUB = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
private val ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")
private val ROW_3_SUB = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SYM1_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val SYM1_ROW_2 = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
private val SYM1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

private val SYM2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
private val SYM2_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}")
private val SYM2_ROW_3 = listOf("\\", "©", "®", "™", "✓", "[", "]")

private val QUICK_PUNCTUATION = listOf("!", "?", ",", "'", "\"", ":", ";")

private data class KeyPopupState(
    val label: String,
    val isSecondary: Boolean,
    val centerXInRoot: Float,
    val topYInRoot: Float
)

private data class SuggestionSlotModel(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false
)

@Composable
fun LiquidGlassKeyboard(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    isShifted: Boolean,
    isCapsLock: Boolean,
    isSymbolsLayer: Boolean,
    panelMode: KeyboardPanelMode = KeyboardPanelMode.NONE,
    isToolbarPinned: Boolean = true,
    isSensitiveField: Boolean,
    isSelectionActive: Boolean = false,
    suggestions: List<String>,
    aiSuggestions: List<String>,
    spellFix: String?,
    matchingShortcutExpansion: String?,
    freshClipboardChip: String? = null,
    lastDeletedWordUndo: String? = null,
    isFetchingAiSuggestions: Boolean,
    aiAssistState: AiAssistUiState,
    inlineTranslateState: InlineTranslateState = InlineTranslateState(),
    voiceState: VoiceInputState = VoiceInputState.Idle,
    recentEmojis: List<String>,
    shortcuts: List<TextShortcut> = emptyList(),
    clipboardItems: List<ClipboardItem> = emptyList(),
    showAiControls: Boolean = true,
    onCharKey: (Char) -> Unit,
    onPunctuationKey: (String) -> Unit,
    onGlideWord: (List<String>) -> Unit = {},
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit = {},
    onUndoDeletedWord: () -> Unit = {},
    onSpace: () -> Unit,
    onCursorMove: (Int) -> Unit = {},
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onToggleToolbar: () -> Unit = {},
    onSelectPanel: (KeyboardPanelMode) -> Unit = {},
    onToggleSymbols: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onCycleLanguage: () -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleFloating: () -> Unit = {},
    onHeightScaleChange: (Float) -> Unit = {},
    onVoiceToggle: () -> Unit = {},
    onSuggestionClick: (String) -> Unit,
    onEmojiClick: (String) -> Unit,
    onQuickShortcutInsert: (String) -> Unit = {},
    onClipboardPaste: (String) -> Unit = {},
    onClipboardTogglePin: (String) -> Unit = {},
    onClipboardDelete: (String) -> Unit = {},
    onClipboardAddManual: (String) -> Unit = {},
    onClipboardClearUnpinned: () -> Unit = {},
    onClipboardToggleEnabled: (Boolean) -> Unit = {},
    onTextEditAction: (TextEditAction) -> Unit = {},
    onTranslateSourceSelect: (TranslateLanguage) -> Unit = {},
    onTranslateTargetSelect: (TranslateLanguage) -> Unit = {},
    onTranslateSwap: () -> Unit = {},
    onTranslateInsert: () -> Unit = {},
    onTranslateClear: () -> Unit = {},
    onRunAiAction: (AiAssistAction) -> Unit = {},
    onApplyAiResult: () -> Unit = {},
    onDismissAiResult: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)
    val privacyActive = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode

    val heightScale = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val keyHeight = (46f * heightScale).dp
    val keyCornerRadius = settings.keyCornerRadiusDp.toFloat().coerceIn(6f, 20f).dp

    var isSymbolsPage2 by remember(isSymbolsLayer) { mutableStateOf(false) }
    var showQuickPunctuationBar by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf<KeyPopupState?>(null) }
    var keyboardRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var keyboardWidthPx by remember { mutableFloatStateOf(0f) }

    // Floating keyboard drag offsets (in-layout, zero overlay permission needed)
    var floatOffsetX by remember(featurePrefs.floatingKeyboardMode) { mutableFloatStateOf(0f) }
    var floatOffsetY by remember(featurePrefs.floatingKeyboardMode) { mutableFloatStateOf(0f) }

    // Glide Typing state (letter key bounds relative to letter grid + glowing trail points)
    var letterGridOrigin by remember { mutableStateOf(Offset.Zero) }
    val letterBoundsInGrid = remember { mutableStateMapOf<Char, Rect>() }
    val glideTrail = remember { mutableStateListOf<Offset>() }
    var activeGlideKey by remember { mutableStateOf<Char?>(null) }
    var longPressedLetter by remember { mutableStateOf<Char?>(null) }

    val currentOnChar by rememberUpdatedState(onCharKey)
    val currentOnPunct by rememberUpdatedState(onPunctuationKey)
    val currentOnGlide by rememberUpdatedState(onGlideWord)
    val currentShifted by rememberUpdatedState(isShifted || isCapsLock)
    val currentLang by rememberUpdatedState(langMode)
    val currentShowNumberRow by rememberUpdatedState(settings.showNumberRow)
    val currentGlideEnabled by rememberUpdatedState(
        featurePrefs.glideTypingEnabled && !isSymbolsLayer && !isSensitiveField
    )

    fun triggerHaptic(strong: Boolean = false) {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }

    fun subHintForLetter(raw: Char): String? {
        val r1 = ROW_1.indexOf(raw.toString())
        if (r1 >= 0) return if (!currentShowNumberRow) ROW_1_SUB[r1] else null
        val r2 = ROW_2.indexOf(raw.toString())
        if (r2 >= 0) return ROW_2_SUB[r2]
        val r3 = ROW_3.indexOf(raw.toString())
        if (r3 >= 0) return ROW_3_SUB[r3]
        return null
    }

    val mergedSuggestions = remember(
        matchingShortcutExpansion,
        spellFix,
        aiSuggestions,
        suggestions
    ) {
        buildList {
            matchingShortcutExpansion?.let { add(SuggestionSlotModel(it, isShortcut = true)) }
            spellFix?.let { fix ->
                if (none { it.text.equals(fix, ignoreCase = false) }) {
                    add(SuggestionSlotModel(fix, isSpellFix = true))
                }
            }
            aiSuggestions.forEach { aiWord ->
                if (none { it.text.equals(aiWord, ignoreCase = true) }) {
                    add(SuggestionSlotModel(aiWord, isAi = true))
                }
            }
            suggestions.forEach { localWord ->
                if (none { it.text.equals(localWord, ignoreCase = true) }) {
                    add(SuggestionSlotModel(localWord))
                }
            }
        }.take(3)
    }

    val anyFullPanelOpen = panelMode == KeyboardPanelMode.EMOJI ||
        panelMode == KeyboardPanelMode.CLIPBOARD ||
        panelMode == KeyboardPanelMode.TEXT_EDIT ||
        panelMode == KeyboardPanelMode.NUMPAD ||
        panelMode == KeyboardPanelMode.QUICK_SHORTCUTS
    val anyDrawerOpen = panelMode != KeyboardPanelMode.NONE
    val showToolbarMode = (isToolbarPinned || anyDrawerOpen || mergedSuggestions.isEmpty()) &&
        lastDeletedWordUndo == null &&
        freshClipboardChip == null

    val floatingModifier = if (featurePrefs.floatingKeyboardMode) {
        Modifier
            .fillMaxWidth(0.90f)
            .offset { IntOffset(floatOffsetX.roundToInt(), floatOffsetY.roundToInt()) }
            .shadow(16.dp, RoundedCornerShape(24.dp))
    } else {
        Modifier.fillMaxWidth()
    }

    Box(
        modifier = modifier
            .then(floatingModifier)
            .onGloballyPositioned { coords ->
                keyboardRootOrigin = coords.positionInRoot()
                keyboardWidthPx = coords.size.width.toFloat()
            }
            .testTag("liquid_glass_keyboard")
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp,
                bottomStart = if (featurePrefs.floatingKeyboardMode) 24.dp else 18.dp,
                bottomEnd = if (featurePrefs.floatingKeyboardMode) 24.dp else 18.dp
            ),
            elevated = featurePrefs.floatingKeyboardMode
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Unified 44dp Gboard Top Strip + Voice Mic Button
                GboardUnifiedHeaderStrip(
                    isSensitiveField = isSensitiveField,
                    privacyActive = privacyActive,
                    showToolbarMode = showToolbarMode,
                    anyDrawerOpen = anyDrawerOpen,
                    showAiControls = showAiControls,
                    showVoiceButton = featurePrefs.voiceButtonEnabled && !isSensitiveField,
                    panelMode = panelMode,
                    oneHanded = oneHanded,
                    isFloatingMode = featurePrefs.floatingKeyboardMode,
                    inputMode = inputMode,
                    incognitoActive = settings.incognitoMode,
                    suggestions = mergedSuggestions,
                    freshClipboardChip = if (isSensitiveField || settings.incognitoMode) null else freshClipboardChip,
                    lastDeletedWordUndo = lastDeletedWordUndo,
                    isFetchingAiSuggestions = isFetchingAiSuggestions && !privacyActive,
                    voiceState = voiceState,
                    onToggleToolbar = {
                        triggerHaptic()
                        showQuickPunctuationBar = false
                        onToggleToolbar()
                    },
                    onSelectPanel = { mode ->
                        triggerHaptic()
                        showQuickPunctuationBar = false
                        onSelectPanel(mode)
                    },
                    onCycleOneHanded = {
                        triggerHaptic()
                        val next = when (oneHanded) {
                            OneHandedMode.NONE -> OneHandedMode.RIGHT
                            OneHandedMode.RIGHT -> OneHandedMode.LEFT
                            OneHandedMode.LEFT -> OneHandedMode.NONE
                        }
                        onSetOneHanded(next)
                    },
                    onToggleFloating = {
                        triggerHaptic()
                        onToggleFloating()
                    },
                    onToggleIncognito = {
                        triggerHaptic()
                        if (!isSensitiveField) onToggleIncognito()
                    },
                    onToggleInputMethod = {
                        triggerHaptic()
                        onToggleInputMethod()
                    },
                    onVoiceToggle = {
                        triggerHaptic(strong = true)
                        onVoiceToggle()
                    },
                    onSuggestionClick = { word ->
                        triggerHaptic()
                        onSuggestionClick(word)
                    },
                    onClipboardQuickPaste = { clip ->
                        triggerHaptic()
                        onClipboardPaste(clip)
                    },
                    onUndoDeleteWord = {
                        triggerHaptic()
                        onUndoDeletedWord()
                    }
                )

                // 2. Contextual Above-Key Strips (Translate | Deep AI | Inline Resize | Quick Punctuation)
                AnimatedVisibility(
                    visible = showAiControls && panelMode == KeyboardPanelMode.TRANSLATE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    InlineTranslateBar(
                        state = inlineTranslateState,
                        privacyBlocked = privacyActive,
                        onSelectSource = onTranslateSourceSelect,
                        onSelectTarget = onTranslateTargetSelect,
                        onSwapLanguages = {
                            triggerHaptic()
                            onTranslateSwap()
                        },
                        onInsertResult = {
                            triggerHaptic()
                            onTranslateInsert()
                        },
                        onClear = onTranslateClear,
                        onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                    )
                }

                AnimatedVisibility(
                    visible = showAiControls && panelMode == KeyboardPanelMode.AI,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    AiKeyboardDrawer(
                        privacyBlocked = privacyActive,
                        aiState = aiAssistState,
                        onRunAction = {
                            triggerHaptic()
                            onRunAiAction(it)
                        },
                        onApply = {
                            triggerHaptic()
                            onApplyAiResult()
                        },
                        onDismiss = onDismissAiResult
                    )
                }

                AnimatedVisibility(
                    visible = panelMode == KeyboardPanelMode.RESIZE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    InlineResizeBar(
                        currentScale = heightScale,
                        onScaleChange = onHeightScaleChange,
                        onDone = { onSelectPanel(KeyboardPanelMode.NONE) }
                    )
                }

                AnimatedVisibility(
                    visible = showQuickPunctuationBar && !anyFullPanelOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    QuickPunctuationBar(
                        onPick = { punct ->
                            triggerHaptic()
                            onPunctuationKey(punct)
                            showQuickPunctuationBar = false
                        },
                        onDismiss = { showQuickPunctuationBar = false }
                    )
                }

                // 3. Main Interactive Keyboard Surface
                when (panelMode) {
                    KeyboardPanelMode.EMOJI -> {
                        EmojiKeyboardDrawer(
                            recentEmojis = recentEmojis,
                            onEmojiSelected = {
                                triggerHaptic()
                                onEmojiClick(it)
                            },
                            onClose = {
                                triggerHaptic()
                                onSelectPanel(KeyboardPanelMode.NONE)
                            }
                        )
                    }

                    KeyboardPanelMode.CLIPBOARD -> {
                        ClipboardKeyboardDrawer(
                            items = clipboardItems,
                            clipboardEnabled = featurePrefs.clipboardHistoryEnabled,
                            onToggleEnabled = onClipboardToggleEnabled,
                            onPasteItem = { clip ->
                                triggerHaptic()
                                onClipboardPaste(clip)
                            },
                            onTogglePin = { id ->
                                triggerHaptic()
                                onClipboardTogglePin(id)
                            },
                            onDeleteItem = { id ->
                                triggerHaptic()
                                onClipboardDelete(id)
                            },
                            onAddManualPin = { note ->
                                triggerHaptic()
                                onClipboardAddManual(note)
                            },
                            onClearUnpinned = {
                                triggerHaptic()
                                onClipboardClearUnpinned()
                            },
                            onClose = { onSelectPanel(KeyboardPanelMode.NONE) }
                        )
                    }

                    KeyboardPanelMode.TEXT_EDIT -> {
                        TextEditingPanel(
                            isSelectionActive = isSelectionActive,
                            keyHeight = keyHeight,
                            cornerRadius = keyCornerRadius,
                            onAction = { action ->
                                triggerHaptic()
                                onTextEditAction(action)
                            },
                            onBackspace = {
                                triggerHaptic()
                                onBackspace()
                            },
                            onClose = {
                                triggerHaptic()
                                onSelectPanel(KeyboardPanelMode.NONE)
                            }
                        )
                    }

                    KeyboardPanelMode.NUMPAD -> {
                        NumpadKeyboardPanel(
                            keyHeight = keyHeight,
                            cornerRadius = keyCornerRadius,
                            onSymbol = { sym ->
                                triggerHaptic()
                                onPunctuationKey(sym)
                            },
                            onSpace = {
                                triggerHaptic()
                                onSpace()
                            },
                            onBackspace = {
                                triggerHaptic()
                                onBackspace()
                            },
                            onEnter = {
                                triggerHaptic()
                                onEnter()
                            },
                            onClose = {
                                triggerHaptic()
                                onSelectPanel(KeyboardPanelMode.NONE)
                            }
                        )
                    }

                    KeyboardPanelMode.QUICK_SHORTCUTS -> {
                        QuickShortcutsDrawer(
                            shortcuts = shortcuts,
                            onInsertShortcut = { expansion ->
                                triggerHaptic()
                                onQuickShortcutInsert(expansion)
                            },
                            onClose = {
                                triggerHaptic()
                                onSelectPanel(KeyboardPanelMode.NONE)
                            }
                        )
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (oneHanded == OneHandedMode.RIGHT) {
                                OneHandedSideDock(
                                    isDockedRight = true,
                                    onFlipSide = {
                                        triggerHaptic()
                                        onSetOneHanded(OneHandedMode.LEFT)
                                    },
                                    onExpandFull = {
                                        triggerHaptic()
                                        onSetOneHanded(OneHandedMode.NONE)
                                    }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // Optional dedicated Number Row
                                if (settings.showNumberRow && !isSymbolsLayer) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ROW_NUMBERS.forEach { num ->
                                            GboardStandaloneKeyCap(
                                                label = num,
                                                subHint = null,
                                                height = (keyHeight.value * 0.78f).dp,
                                                cornerRadius = keyCornerRadius,
                                                ecoMode = glass.ecoBatteryMode,
                                                isSecondary = true,
                                                modifier = Modifier.weight(1f),
                                                onPopupChange = { activePopup = it },
                                                onPrimaryClick = {
                                                    triggerHaptic()
                                                    if (inputMode == InputMethodMode.VNI && langMode != LanguageMode.EN) {
                                                        onCharKey(num.first())
                                                    } else {
                                                        onPunctuationKey(num)
                                                    }
                                                },
                                                onSecondaryClick = {}
                                            )
                                        }
                                    }
                                }

                                val row1 = when {
                                    !isSymbolsLayer -> ROW_1
                                    isSymbolsPage2 -> SYM2_ROW_1
                                    else -> SYM1_ROW_1
                                }
                                val row2 = when {
                                    !isSymbolsLayer -> ROW_2
                                    isSymbolsPage2 -> SYM2_ROW_2
                                    else -> SYM1_ROW_2
                                }
                                val row3 = when {
                                    !isSymbolsLayer -> ROW_3
                                    isSymbolsPage2 -> SYM2_ROW_3
                                    else -> SYM1_ROW_3
                                }

                                // Unified 3-Row Letter Box supporting Tap + 320ms Long-Press Sub-Hint + Glide Typing Trail!
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            letterGridOrigin = coords.positionInRoot()
                                        }
                                        .pointerInput(isSymbolsLayer) {
                                            if (isSymbolsLayer) return@pointerInput
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val startKey = letterBoundsInGrid.entries
                                                    .firstOrNull { it.value.contains(down.position) }
                                                    ?.key ?: return@awaitEachGesture

                                                val startBounds = letterBoundsInGrid[startKey]
                                                activeGlideKey = startKey
                                                longPressedLetter = null
                                                val subHint = subHintForLetter(startKey)
                                                val dispStart = if (currentShifted) startKey.uppercaseChar().toString() else startKey.toString()

                                                if (startBounds != null) {
                                                    activePopup = KeyPopupState(
                                                        label = dispStart,
                                                        isSecondary = false,
                                                        centerXInRoot = letterGridOrigin.x + startBounds.center.x,
                                                        topYInRoot = letterGridOrigin.y + startBounds.top
                                                    )
                                                }

                                                val traversed = mutableListOf(startKey)
                                                var isGliding = false
                                                val longPressJob = if (subHint != null) {
                                                    scope.launch {
                                                        delay(320L)
                                                        if (!isGliding) {
                                                            longPressedLetter = startKey
                                                            if (startBounds != null) {
                                                                activePopup = KeyPopupState(
                                                                    label = subHint,
                                                                    isSecondary = true,
                                                                    centerXInRoot = letterGridOrigin.x + startBounds.center.x,
                                                                    topYInRoot = letterGridOrigin.y + startBounds.top
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    null
                                                }

                                                var cancelled = false
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                        ?: event.changes.firstOrNull()
                                                    if (change == null) {
                                                        cancelled = true
                                                        break
                                                    }
                                                    if (!change.pressed) {
                                                        break
                                                    }
                                                    val pos = change.position
                                                    val hitKey = letterBoundsInGrid.entries
                                                        .firstOrNull { it.value.contains(pos) }
                                                        ?.key

                                                    if (currentGlideEnabled && hitKey != null && hitKey != traversed.last()) {
                                                        if (!isGliding) {
                                                            isGliding = true
                                                            longPressJob?.cancel()
                                                            longPressedLetter = null
                                                            activePopup = null
                                                            glideTrail.clear()
                                                            glideTrail.add(down.position)
                                                        }
                                                        traversed.add(hitKey)
                                                        activeGlideKey = hitKey
                                                    }
                                                    if (isGliding) {
                                                        change.consume()
                                                        glideTrail.add(pos)
                                                        if (glideTrail.size > 48) {
                                                            glideTrail.removeAt(0)
                                                        }
                                                    }
                                                }

                                                longPressJob?.cancel()
                                                val secondaryChar = if (longPressedLetter == startKey) subHint else null
                                                activeGlideKey = null
                                                longPressedLetter = null
                                                activePopup = null
                                                glideTrail.clear()

                                                if (!cancelled) {
                                                    if (isGliding && traversed.distinct().size >= 2) {
                                                        val decoded = GlideTypingEngine.decode(
                                                            traversedKeys = traversed,
                                                            languageMode = currentLang,
                                                            capitalizeFirst = currentShifted
                                                        )
                                                        if (decoded.isNotEmpty()) {
                                                            triggerHaptic()
                                                            showQuickPunctuationBar = false
                                                            currentOnGlide(decoded)
                                                        }
                                                    } else if (secondaryChar != null) {
                                                        triggerHaptic(strong = true)
                                                        showQuickPunctuationBar = false
                                                        currentOnPunct(secondaryChar)
                                                    } else {
                                                        triggerHaptic()
                                                        showQuickPunctuationBar = false
                                                        currentOnChar(startKey)
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        // Row 1
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            row1.forEachIndexed { idx, raw ->
                                                if (isSymbolsLayer) {
                                                    GboardStandaloneKeyCap(
                                                        label = raw,
                                                        subHint = null,
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        modifier = Modifier.weight(1f),
                                                        onPopupChange = { activePopup = it },
                                                        onPrimaryClick = {
                                                            triggerHaptic()
                                                            onPunctuationKey(raw)
                                                        },
                                                        onSecondaryClick = {}
                                                    )
                                                } else {
                                                    val ch = raw.first()
                                                    val display = if (isShifted || isCapsLock) raw.uppercase() else raw
                                                    val subHint = if (!settings.showNumberRow) ROW_1_SUB[idx] else null
                                                    GboardLetterKeyVisual(
                                                        label = display,
                                                        subHint = subHint,
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        isPressed = activeGlideKey == ch,
                                                        isLongPressed = longPressedLetter == ch,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .onGloballyPositioned { coords ->
                                                                val b = coords.boundsInRoot()
                                                                letterBoundsInGrid[ch] = Rect(
                                                                    left = b.left - letterGridOrigin.x,
                                                                    top = b.top - letterGridOrigin.y,
                                                                    right = b.right - letterGridOrigin.x,
                                                                    bottom = b.bottom - letterGridOrigin.y
                                                                )
                                                            }
                                                    )
                                                }
                                            }
                                        }

                                        // Row 2
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            row2.forEachIndexed { idx, raw ->
                                                if (isSymbolsLayer) {
                                                    GboardStandaloneKeyCap(
                                                        label = raw,
                                                        subHint = null,
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        modifier = Modifier.weight(1f),
                                                        onPopupChange = { activePopup = it },
                                                        onPrimaryClick = {
                                                            triggerHaptic()
                                                            onPunctuationKey(raw)
                                                        },
                                                        onSecondaryClick = {}
                                                    )
                                                } else {
                                                    val ch = raw.first()
                                                    val display = if (isShifted || isCapsLock) raw.uppercase() else raw
                                                    GboardLetterKeyVisual(
                                                        label = display,
                                                        subHint = ROW_2_SUB[idx],
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        isPressed = activeGlideKey == ch,
                                                        isLongPressed = longPressedLetter == ch,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .onGloballyPositioned { coords ->
                                                                val b = coords.boundsInRoot()
                                                                letterBoundsInGrid[ch] = Rect(
                                                                    left = b.left - letterGridOrigin.x,
                                                                    top = b.top - letterGridOrigin.y,
                                                                    right = b.right - letterGridOrigin.x,
                                                                    bottom = b.bottom - letterGridOrigin.y
                                                                )
                                                            }
                                                    )
                                                }
                                            }
                                        }

                                        // Row 3 (Shift / =\< + Z–M + Swipe-to-Delete Backspace)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isSymbolsLayer) {
                                                GboardPillTextKey(
                                                    label = if (isSymbolsPage2) "?123" else "=\\<",
                                                    height = keyHeight,
                                                    shape = RoundedCornerShape(keyCornerRadius),
                                                    ecoMode = glass.ecoBatteryMode,
                                                    modifier = Modifier
                                                        .weight(1.48f)
                                                        .testTag("kb_symbols_page2_key"),
                                                    onClick = {
                                                        triggerHaptic()
                                                        isSymbolsPage2 = !isSymbolsPage2
                                                    }
                                                )
                                            } else {
                                                GboardActionKeyCap(
                                                    icon = if (isCapsLock) Icons.Rounded.KeyboardCapslock else Icons.Rounded.Upgrade,
                                                    contentDescription = "Viết hoa",
                                                    height = keyHeight,
                                                    shape = RoundedCornerShape(keyCornerRadius),
                                                    ecoMode = glass.ecoBatteryMode,
                                                    highlighted = isShifted || isCapsLock,
                                                    modifier = Modifier
                                                        .weight(1.48f)
                                                        .testTag("kb_shift_key"),
                                                    onClick = {
                                                        triggerHaptic()
                                                        onShift()
                                                    }
                                                )
                                            }

                                            row3.forEachIndexed { idx, raw ->
                                                if (isSymbolsLayer) {
                                                    GboardStandaloneKeyCap(
                                                        label = raw,
                                                        subHint = null,
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        modifier = Modifier.weight(1f),
                                                        onPopupChange = { activePopup = it },
                                                        onPrimaryClick = {
                                                            triggerHaptic()
                                                            onPunctuationKey(raw)
                                                        },
                                                        onSecondaryClick = {}
                                                    )
                                                } else {
                                                    val ch = raw.first()
                                                    val display = if (isShifted || isCapsLock) raw.uppercase() else raw
                                                    GboardLetterKeyVisual(
                                                        label = display,
                                                        subHint = ROW_3_SUB[idx],
                                                        height = keyHeight,
                                                        cornerRadius = keyCornerRadius,
                                                        ecoMode = glass.ecoBatteryMode,
                                                        isPressed = activeGlideKey == ch,
                                                        isLongPressed = longPressedLetter == ch,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .onGloballyPositioned { coords ->
                                                                val b = coords.boundsInRoot()
                                                                letterBoundsInGrid[ch] = Rect(
                                                                    left = b.left - letterGridOrigin.x,
                                                                    top = b.top - letterGridOrigin.y,
                                                                    right = b.right - letterGridOrigin.x,
                                                                    bottom = b.bottom - letterGridOrigin.y
                                                                )
                                                            }
                                                    )
                                                }
                                            }

                                            GboardRepeatBackspaceKey(
                                                height = keyHeight,
                                                shape = RoundedCornerShape(keyCornerRadius),
                                                ecoMode = glass.ecoBatteryMode,
                                                modifier = Modifier
                                                    .weight(1.48f)
                                                    .testTag("kb_backspace_key"),
                                                onBackspaceTick = {
                                                    triggerHaptic()
                                                    onBackspace()
                                                },
                                                onSwipeDeleteWord = {
                                                    triggerHaptic(strong = true)
                                                    onDeleteWord()
                                                }
                                            )
                                        }
                                    }

                                    // Luminous Liquid Glass Glide Typing Trail Overlay
                                    if (glideTrail.size >= 2 && !glass.ecoBatteryMode) {
                                        val primaryTrail = colors.primary
                                        val secondaryTrail = colors.tertiary
                                        Canvas(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .zIndex(12f)
                                        ) {
                                            val path = Path().apply {
                                                moveTo(glideTrail.first().x, glideTrail.first().y)
                                                for (i in 1 until glideTrail.size) {
                                                    lineTo(glideTrail[i].x, glideTrail[i].y)
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        secondaryTrail.copy(alpha = 0.25f),
                                                        primaryTrail.copy(alpha = 0.55f)
                                                    )
                                                ),
                                                style = Stroke(
                                                    width = 16.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                            drawPath(
                                                path = path,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        secondaryTrail.copy(alpha = 0.65f),
                                                        primaryTrail
                                                    )
                                                ),
                                                style = Stroke(
                                                    width = 6.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                }

                                // Row 4 — Authentic Gboard Bottom Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    GboardPillTextKey(
                                        label = if (isSymbolsLayer) "ABC" else "?123",
                                        height = keyHeight,
                                        shape = RoundedCornerShape(50),
                                        ecoMode = glass.ecoBatteryMode,
                                        modifier = Modifier
                                            .weight(1.42f)
                                            .testTag("kb_symbols_key"),
                                        onClick = {
                                            triggerHaptic()
                                            showQuickPunctuationBar = false
                                            onToggleSymbols()
                                        }
                                    )

                                    GboardStandaloneKeyCap(
                                        label = ",",
                                        subHint = null,
                                        height = keyHeight,
                                        cornerRadius = keyCornerRadius,
                                        ecoMode = glass.ecoBatteryMode,
                                        isSecondary = true,
                                        modifier = Modifier.weight(0.82f),
                                        onPopupChange = { activePopup = it },
                                        onPrimaryClick = {
                                            triggerHaptic()
                                            onPunctuationKey(",")
                                        },
                                        onSecondaryClick = {}
                                    )

                                    GboardEmojiGlobeKey(
                                        height = keyHeight,
                                        ecoMode = glass.ecoBatteryMode,
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .testTag("kb_bottom_emoji_key"),
                                        onTapEmoji = {
                                            triggerHaptic()
                                            onSelectPanel(KeyboardPanelMode.EMOJI)
                                        },
                                        onLongPressLanguage = {
                                            triggerHaptic(strong = true)
                                            onCycleLanguage()
                                        }
                                    )

                                    val spaceLabel = when (langMode) {
                                        LanguageMode.VI -> "Tiếng Việt · ${inputMode.label}"
                                        LanguageMode.EN -> "English"
                                        LanguageMode.VI_EN -> "VI · EN · ${inputMode.label}"
                                    }
                                    GboardSpacebarKey(
                                        label = spaceLabel,
                                        height = keyHeight,
                                        cornerRadius = keyCornerRadius,
                                        ecoMode = glass.ecoBatteryMode,
                                        modifier = Modifier
                                            .weight(3.85f)
                                            .testTag("kb_space_key"),
                                        onSpaceTap = {
                                            triggerHaptic()
                                            showQuickPunctuationBar = false
                                            onSpace()
                                        },
                                        onCursorStep = { delta ->
                                            triggerHaptic()
                                            onCursorMove(delta)
                                        }
                                    )

                                    GboardStandaloneKeyCap(
                                        label = ".",
                                        subHint = "…",
                                        height = keyHeight,
                                        cornerRadius = keyCornerRadius,
                                        ecoMode = glass.ecoBatteryMode,
                                        isSecondary = true,
                                        modifier = Modifier
                                            .weight(0.82f)
                                            .testTag("kb_period_key"),
                                        onPopupChange = { activePopup = it },
                                        onPrimaryClick = {
                                            triggerHaptic()
                                            showQuickPunctuationBar = false
                                            onPunctuationKey(".")
                                        },
                                        onSecondaryClick = {
                                            triggerHaptic(strong = true)
                                            showQuickPunctuationBar = !showQuickPunctuationBar
                                        }
                                    )

                                    GboardActionKeyCap(
                                        icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                                        contentDescription = "Xuống dòng",
                                        height = keyHeight,
                                        shape = RoundedCornerShape(50),
                                        ecoMode = glass.ecoBatteryMode,
                                        primaryAccent = true,
                                        modifier = Modifier
                                            .weight(1.42f)
                                            .testTag("kb_enter_key"),
                                        onClick = {
                                            triggerHaptic()
                                            showQuickPunctuationBar = false
                                            onEnter()
                                        }
                                    )
                                }
                            }

                            if (oneHanded == OneHandedMode.LEFT) {
                                OneHandedSideDock(
                                    isDockedRight = false,
                                    onFlipSide = {
                                        triggerHaptic()
                                        onSetOneHanded(OneHandedMode.RIGHT)
                                    },
                                    onExpandFull = {
                                        triggerHaptic()
                                        onSetOneHanded(OneHandedMode.NONE)
                                    }
                                )
                            }
                        }
                    }
                }

                // 4. Floating Keyboard Drag Handle Bar (when Floating mode is enabled)
                if (featurePrefs.floatingKeyboardMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(glass.keyActionSurface.copy(alpha = 0.65f))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    floatOffsetX = (floatOffsetX + dragAmount.x).coerceIn(-120f, 120f)
                                    floatOffsetY = (floatOffsetY + dragAmount.y).coerceIn(-260f, 40f)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Kéo để di chuyển",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Tay cầm kéo bàn phím nổi",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Ghim đáy",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier
                                .clickable {
                                    floatOffsetX = 0f
                                    floatOffsetY = 0f
                                    onToggleFloating()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 5. Floating Gboard Key Preview Pop-up Overlay
        val popup = activePopup
        if (popup != null && !glass.ecoBatteryMode) {
            val bubbleWidthDp = 50.dp
            val bubbleHeightDp = 58.dp
            val bubbleWidthPx = with(density) { bubbleWidthDp.toPx() }
            val bubbleHeightPx = with(density) { bubbleHeightDp.toPx() }
            val gapPx = with(density) { 6.dp.toPx() }

            val rawX = popup.centerXInRoot - keyboardRootOrigin.x - (bubbleWidthPx / 2f)
            val clampedX = rawX.coerceIn(
                4f,
                (keyboardWidthPx - bubbleWidthPx - 4f).coerceAtLeast(4f)
            )
            val rawY = popup.topYInRoot - keyboardRootOrigin.y - bubbleHeightPx - gapPx
            val clampedY = rawY.coerceAtLeast(0f)

            val bubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                    .size(width = bubbleWidthDp, height = bubbleHeightDp)
                    .shadow(10.dp, bubbleShape)
                    .clip(bubbleShape)
                    .background(
                        if (popup.isSecondary) colors.primary
                        else glass.glassElevatedSurface.copy(alpha = 0.96f)
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (popup.isSecondary) colors.onPrimary.copy(alpha = 0.35f) else glass.specularBorderTop,
                        shape = bubbleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = popup.label,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (popup.isSecondary) colors.onPrimary else colors.onSurface
                )
            }
        }
    }
}

@Composable
private fun GboardUnifiedHeaderStrip(
    isSensitiveField: Boolean,
    privacyActive: Boolean,
    showToolbarMode: Boolean,
    anyDrawerOpen: Boolean,
    showAiControls: Boolean,
    showVoiceButton: Boolean,
    panelMode: KeyboardPanelMode,
    oneHanded: OneHandedMode,
    isFloatingMode: Boolean,
    inputMode: InputMethodMode,
    incognitoActive: Boolean,
    suggestions: List<SuggestionSlotModel>,
    freshClipboardChip: String?,
    lastDeletedWordUndo: String?,
    isFetchingAiSuggestions: Boolean,
    voiceState: VoiceInputState,
    onToggleToolbar: () -> Unit,
    onSelectPanel: (KeyboardPanelMode) -> Unit,
    onCycleOneHanded: () -> Unit,
    onToggleFloating: () -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onVoiceToggle: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onClipboardQuickPaste: (String) -> Unit,
    onUndoDeleteWord: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Left Gboard Grid / Back toggle button
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (showToolbarMode && !isSensitiveField) colors.primaryContainer.copy(alpha = 0.72f)
                    else glass.keySurface.copy(alpha = 0.55f)
                )
                .border(1.dp, glass.specularBorderTop, CircleShape)
                .clickable(onClick = onToggleToolbar)
                .testTag("kb_toolbar_grid_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (anyDrawerOpen) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.GridView,
                contentDescription = if (anyDrawerOpen) "Quay lại bàn phím" else "Chuyển thanh công cụ và gợi ý",
                tint = if (showToolbarMode && !isSensitiveField) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        // Center Dynamic Area
        when {
            voiceState is VoiceInputState.Listening -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pulse = (1f + (voiceState.rmsDb / 24f)).coerceIn(0.95f, 1.35f)
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                    Text(
                        text = voiceState.partialText.ifBlank { "Đang nghe giọng nói..." },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            isSensitiveField -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Lá chắn bảo mật",
                        tint = ShieldEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lá chắn Bảo mật — Không lưu ký tự nhạy cảm",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShieldEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            lastDeletedWordUndo != null -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        onClick = onUndoDeleteWord,
                        shape = RoundedCornerShape(16.dp),
                        color = colors.tertiaryContainer.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, glass.specularBorderTop),
                        modifier = Modifier.testTag("kb_undo_delete_word")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Hoàn tác xóa từ",
                                tint = colors.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Hoàn tác \"$lastDeletedWordUndo\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            freshClipboardChip != null -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        onClick = { onClipboardQuickPaste(freshClipboardChip) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primaryContainer.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, glass.specularBorderTop),
                        modifier = Modifier.testTag("kb_quick_paste_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Dán nhanh từ bộ nhớ tạm",
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = freshClipboardChip,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            else -> {
                AnimatedContent(
                    targetState = showToolbarMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f),
                    label = "gboardHeaderStrip"
                ) { toolbarVisible ->
                    if (toolbarVisible) {
                        // Full Gboard Scrollable Icon Toolbar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GboardToolbarIcon(
                                icon = Icons.Rounded.ContentPaste,
                                contentDescription = "Bảng nhớ tạm Clipboard",
                                selected = panelMode == KeyboardPanelMode.CLIPBOARD,
                                testTag = "kb_clipboard_toggle",
                                onClick = { onSelectPanel(KeyboardPanelMode.CLIPBOARD) }
                            )
                            if (showAiControls) {
                                GboardToolbarIcon(
                                    icon = Icons.Rounded.Translate,
                                    contentDescription = "Dịch trực tiếp",
                                    selected = panelMode == KeyboardPanelMode.TRANSLATE && !privacyActive,
                                    tint = if (privacyActive) colors.onSurfaceVariant else colors.primary,
                                    testTag = "kb_translate_toggle",
                                    onClick = { onSelectPanel(KeyboardPanelMode.TRANSLATE) }
                                )
                                GboardToolbarIcon(
                                    icon = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Trợ lý AI",
                                    selected = panelMode == KeyboardPanelMode.AI && !privacyActive,
                                    tint = if (privacyActive) colors.onSurfaceVariant else colors.primary,
                                    testTag = "kb_ai_toggle",
                                    onClick = { onSelectPanel(KeyboardPanelMode.AI) }
                                )
                            }
                            GboardToolbarIcon(
                                icon = Icons.Rounded.OpenWith,
                                contentDescription = "Chỉnh sửa văn bản 4 chiều",
                                selected = panelMode == KeyboardPanelMode.TEXT_EDIT,
                                testTag = "kb_text_edit_toggle",
                                onClick = { onSelectPanel(KeyboardPanelMode.TEXT_EDIT) }
                            )
                            GboardToolbarIcon(
                                icon = Icons.Rounded.Dialpad,
                                contentDescription = "Bàn phím số Numpad",
                                selected = panelMode == KeyboardPanelMode.NUMPAD,
                                testTag = "kb_numpad_toggle",
                                onClick = { onSelectPanel(KeyboardPanelMode.NUMPAD) }
                            )
                            GboardToolbarIcon(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Bàn phím nổi",
                                selected = isFloatingMode,
                                testTag = "kb_floating_toggle",
                                onClick = onToggleFloating
                            )
                            GboardToolbarIcon(
                                icon = Icons.Rounded.Height,
                                contentDescription = "Chỉnh cỡ trực tiếp",
                                selected = panelMode == KeyboardPanelMode.RESIZE,
                                testTag = "kb_resize_toggle",
                                onClick = { onSelectPanel(KeyboardPanelMode.RESIZE) }
                            )
                            GboardToolbarIcon(
                                icon = Icons.Rounded.StayCurrentPortrait,
                                contentDescription = "Chế độ một tay",
                                selected = oneHanded != OneHandedMode.NONE,
                                testTag = "kb_one_handed_toggle",
                                onClick = onCycleOneHanded
                            )
                            GboardToolbarIcon(
                                icon = Icons.AutoMirrored.Rounded.Shortcut,
                                contentDescription = "Chèn nhanh Gõ tắt",
                                selected = panelMode == KeyboardPanelMode.QUICK_SHORTCUTS,
                                testTag = "kb_quick_shortcuts_toggle",
                                onClick = { onSelectPanel(KeyboardPanelMode.QUICK_SHORTCUTS) }
                            )
                            GboardToolbarIcon(
                                icon = Icons.Rounded.Shield,
                                contentDescription = "Chế độ Ẩn danh",
                                selected = incognitoActive,
                                tint = if (incognitoActive) ShieldEmerald else colors.onSurfaceVariant,
                                testTag = "kb_privacy_toggle",
                                onClick = onToggleIncognito
                            )
                            Surface(
                                onClick = onToggleInputMethod,
                                shape = RoundedCornerShape(12.dp),
                                color = colors.primaryContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, glass.specularBorderTop),
                                modifier = Modifier.testTag("kb_input_method_toggle")
                            ) {
                                Text(
                                    text = inputMode.label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    } else {
                        // Authentic Gboard 3-Column Suggestion Strip
                        val primarySlot = suggestions.getOrNull(0)
                        val leftSlot = suggestions.getOrNull(1)
                        val rightSlot = suggestions.getOrNull(2)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GboardSuggestionCell(
                                model = leftSlot,
                                isCenterPrimary = false,
                                modifier = Modifier.weight(1f),
                                onClick = { leftSlot?.let { onSuggestionClick(it.text) } }
                            )

                            HeaderVerticalDivider()

                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                GboardSuggestionCell(
                                    model = primarySlot,
                                    isCenterPrimary = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { primarySlot?.let { onSuggestionClick(it.text) } }
                                )
                                if (isFetchingAiSuggestions) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 6.dp)
                                            .size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = colors.primary
                                    )
                                }
                            }

                            HeaderVerticalDivider()

                            GboardSuggestionCell(
                                model = rightSlot,
                                isCenterPrimary = false,
                                modifier = Modifier.weight(1f),
                                onClick = { rightSlot?.let { onSuggestionClick(it.text) } }
                            )
                        }
                    }
                }
            }
        }

        // Right-Anchored Gboard Voice Typing Mic Button
        if (showVoiceButton) {
            val isListening = voiceState is VoiceInputState.Listening
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) colors.primary
                        else glass.keySurface.copy(alpha = 0.55f)
                    )
                    .border(1.dp, glass.specularBorderTop, CircleShape)
                    .clickable(onClick = onVoiceToggle)
                    .testTag("kb_voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Dừng nhập giọng nói" else "Nhập liệu bằng giọng nói",
                    tint = if (isListening) colors.onPrimary else colors.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun HeaderVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

@Composable
private fun GboardSuggestionCell(
    model: SuggestionSlotModel?,
    isCenterPrimary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (model == null) {
        Spacer(modifier = modifier.height(36.dp))
        return
    }
    val highlightBg = when {
        model.isShortcut -> colors.primaryContainer.copy(alpha = 0.85f)
        model.isSpellFix -> colors.tertiaryContainer.copy(alpha = 0.82f)
        isCenterPrimary -> colors.primaryContainer.copy(alpha = 0.48f)
        else -> Color.Transparent
    }
    val textColor = when {
        model.isShortcut -> colors.onPrimaryContainer
        model.isSpellFix -> colors.onTertiaryContainer
        isCenterPrimary -> colors.onSurface
        else -> colors.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(highlightBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (model.isSpellFix || model.isAi) {
                Icon(
                    imageVector = if (model.isSpellFix) Icons.Rounded.AutoFixHigh else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (model.isSpellFix) colors.onTertiaryContainer else colors.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = model.text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isCenterPrimary || model.isShortcut) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GboardToolbarIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.88f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) colors.onPrimaryContainer else tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun QuickPunctuationBar(
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glass.glassElevatedSurface,
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QUICK_PUNCTUATION.forEach { symbol ->
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(glass.keySurface)
                        .clickable { onPick(symbol) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = symbol,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text("✕", fontSize = 14.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OneHandedSideDock(
    isDockedRight: Boolean,
    onFlipSide: () -> Unit,
    onExpandFull: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Column(
        modifier = Modifier
            .width(50.dp)
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onFlipSide,
            shape = CircleShape,
            color = glass.keyActionSurface,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isDockedRight) {
                        Icons.Rounded.KeyboardDoubleArrowLeft
                    } else {
                        Icons.Rounded.KeyboardDoubleArrowRight
                    },
                    contentDescription = "Đổi bên một tay",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Surface(
            onClick = onExpandFull,
            shape = CircleShape,
            color = glass.keySurface,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Mở rộng bàn phím đầy đủ",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Pure visual letter keycap used inside the unified Tap + Long-Press + Glide Typing 3-row Box.
 */
@Composable
private fun GboardLetterKeyVisual(
    label: String,
    subHint: String?,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    isPressed: Boolean,
    isLongPressed: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "letterVisualScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val fillColor = when {
        isLongPressed -> colors.primary.copy(alpha = 0.28f)
        isPressed -> colors.primaryContainer.copy(alpha = 0.92f)
        else -> glass.keySurface
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fillColor.copy(alpha = (fillColor.alpha + 0.06f).coerceAtMost(0.99f)),
                        fillColor
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(listOf(glass.specularBorderTop, glass.specularBorderBottom))
                ),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (subHint != null) {
            Text(
                text = subHint,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
            color = colors.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.GboardStandaloneKeyCap(
    label: String,
    subHint: String?,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    isSecondary: Boolean = false,
    modifier: Modifier = Modifier,
    onPopupChange: (KeyPopupState?) -> Unit,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val currentPrimary by rememberUpdatedState(onPrimaryClick)
    val currentSecondary by rememberUpdatedState(onSecondaryClick)
    val currentPopupChange by rememberUpdatedState(onPopupChange)

    var isPressed by remember { mutableStateOf(false) }
    var isLongPressed by remember { mutableStateOf(false) }
    var keyBounds by remember { mutableStateOf<Rect?>(null) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "standaloneKeyScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (isSecondary) glass.keyActionSurface else glass.keySurface
    val fillColor = when {
        isLongPressed -> colors.primary.copy(alpha = 0.25f)
        isPressed -> colors.primaryContainer.copy(alpha = 0.92f)
        else -> baseFill
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .onGloballyPositioned { coords -> keyBounds = coords.boundsInRoot() }
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fillColor.copy(alpha = (fillColor.alpha + 0.06f).coerceAtMost(0.99f)),
                        fillColor
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(listOf(glass.specularBorderTop, glass.specularBorderBottom))
                ),
                shape
            )
            .pointerInput(label, subHint) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    isLongPressed = false
                    keyBounds?.let { b ->
                        currentPopupChange(
                            KeyPopupState(
                                label = label,
                                isSecondary = false,
                                centerXInRoot = b.center.x,
                                topYInRoot = b.top
                            )
                        )
                    }
                    val longPressJob = if (subHint != null) {
                        scope.launch {
                            delay(320L)
                            isLongPressed = true
                            keyBounds?.let { b ->
                                currentPopupChange(
                                    KeyPopupState(
                                        label = subHint,
                                        isSecondary = true,
                                        centerXInRoot = b.center.x,
                                        topYInRoot = b.top
                                    )
                                )
                            }
                        }
                    } else null

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    val secondaryChar = if (isLongPressed) subHint else null
                    isPressed = false
                    isLongPressed = false
                    currentPopupChange(null)

                    if (up != null) {
                        if (secondaryChar != null) currentSecondary(secondaryChar)
                        else currentPrimary()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (subHint != null) {
            Text(
                text = subHint,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                color = colors.onSurfaceVariant.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            fontSize = if (label.length > 2) 13.sp else 20.sp,
            fontWeight = FontWeight.Normal,
            color = if (isSecondary) colors.onPrimaryContainer else colors.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.GboardPillTextKey(
    label: String,
    height: Dp,
    shape: Shape,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val currentClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "pillTextScale"
    )

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(if (isPressed) colors.primaryContainer else glass.keyActionSurface)
            .border(BorderStroke(0.9.dp, glass.specularBorderTop), shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) currentClick()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onPrimaryContainer,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.GboardActionKeyCap(
    icon: ImageVector,
    contentDescription: String,
    height: Dp,
    shape: Shape,
    ecoMode: Boolean,
    highlighted: Boolean = false,
    primaryAccent: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val currentClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "actionScale"
    )

    val bgColor = when {
        primaryAccent -> colors.primary.copy(alpha = if (isPressed) 1f else 0.94f)
        highlighted -> colors.primaryContainer.copy(alpha = 0.95f)
        isPressed -> colors.primaryContainer.copy(alpha = 0.85f)
        else -> glass.keyActionSurface
    }
    val fgColor = when {
        primaryAccent -> colors.onPrimary
        highlighted -> colors.primary
        else -> colors.onPrimaryContainer
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(0.9.dp, glass.specularBorderTop), shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) currentClick()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fgColor,
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * Gboard Backspace Key supporting:
 * - Tap: delete 1 char
 * - Press & Hold: rapid char delete
 * - Swipe Left: delete whole word per 34dp drag step (Swipe-to-Delete!)
 */
@Composable
private fun RowScope.GboardRepeatBackspaceKey(
    height: Dp,
    shape: Shape,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onBackspaceTick: () -> Unit,
    onSwipeDeleteWord: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentTick by rememberUpdatedState(onBackspaceTick)
    val currentWordDelete by rememberUpdatedState(onSwipeDeleteWord)

    var isPressed by remember { mutableStateOf(false) }
    var isWordSwiping by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "backspaceScale"
    )
    val swipeThresholdPx = with(density) { 20.dp.toPx() }
    val wordStepPx = with(density) { 36.dp.toPx() }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(
                when {
                    isWordSwiping -> colors.errorContainer.copy(alpha = 0.92f)
                    isPressed -> colors.primaryContainer.copy(alpha = 0.92f)
                    else -> glass.keyActionSurface
                }
            )
            .border(BorderStroke(0.9.dp, glass.specularBorderTop), shape)
            .pointerInput(swipeThresholdPx, wordStepPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    isWordSwiping = false
                    var lastX = down.position.x
                    var accumLeft = 0f
                    var didSwipeDelete = false
                    var didRepeat = false

                    val repeatJob = scope.launch {
                        delay(360L)
                        while (!isWordSwiping) {
                            didRepeat = true
                            currentTick()
                            delay(55L)
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) break
                        val dx = change.position.x - lastX
                        lastX = change.position.x
                        if (dx < 0f) {
                            accumLeft += -dx
                            if (!isWordSwiping && accumLeft >= swipeThresholdPx) {
                                isWordSwiping = true
                                didSwipeDelete = true
                                repeatJob.cancel()
                                currentWordDelete()
                                accumLeft = 0f
                            } else if (isWordSwiping && accumLeft >= wordStepPx) {
                                currentWordDelete()
                                accumLeft -= wordStepPx
                            }
                            if (isWordSwiping) change.consume()
                        }
                    }

                    repeatJob.cancel()
                    isPressed = false
                    isWordSwiping = false
                    if (!didSwipeDelete && !didRepeat) {
                        currentTick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Xóa ký tự hoặc kéo trái xóa cả từ",
            tint = if (isWordSwiping) colors.onErrorContainer else colors.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RowScope.GboardEmojiGlobeKey(
    height: Dp,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onTapEmoji: () -> Unit,
    onLongPressLanguage: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val currentTap by rememberUpdatedState(onTapEmoji)
    val currentLongPress by rememberUpdatedState(onLongPressLanguage)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "emojiGlobeScale"
    )

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .background(if (isPressed) colors.primaryContainer else glass.keyActionSurface)
            .border(BorderStroke(0.9.dp, glass.specularBorderTop), RoundedCornerShape(50))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var triggeredLongPress = false
                    val job = scope.launch {
                        delay(380L)
                        triggeredLongPress = true
                        currentLongPress()
                    }
                    val up = waitForUpOrCancellation()
                    job.cancel()
                    isPressed = false
                    if (up != null && !triggeredLongPress) {
                        currentTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEmotions,
            contentDescription = "Emoji, Kaomoji hoặc nhấn giữ đổi ngôn ngữ",
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RowScope.GboardSpacebarKey(
    label: String,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onSpaceTap: () -> Unit,
    onCursorStep: (Int) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val currentSpace by rememberUpdatedState(onSpaceTap)
    val currentCursorStep by rememberUpdatedState(onCursorStep)

    var isPressed by remember { mutableStateOf(false) }
    var isCursorGliding by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isCursorGliding && !ecoMode) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "spaceScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val slopPx = with(density) { 12.dp.toPx() }
    val stepPx = with(density) { 14.dp.toPx() }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(
                when {
                    isCursorGliding -> colors.primaryContainer.copy(alpha = 0.92f)
                    isPressed -> colors.primaryContainer.copy(alpha = 0.72f)
                    else -> glass.keySurface
                }
            )
            .border(
                BorderStroke(
                    width = if (isCursorGliding) 1.3.dp else 0.9.dp,
                    brush = Brush.verticalGradient(
                        if (isCursorGliding) listOf(colors.primary, colors.primary.copy(alpha = 0.5f))
                        else listOf(glass.specularBorderTop, glass.specularBorderBottom)
                    )
                ),
                shape
            )
            .pointerInput(slopPx, stepPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    isCursorGliding = false
                    var lastX = down.position.x
                    var accumDrag = 0f
                    var totalTravel = 0f
                    var cancelled = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null) {
                            cancelled = true
                            break
                        }
                        if (!change.pressed) break
                        val dx = change.position.x - lastX
                        lastX = change.position.x
                        totalTravel += abs(dx)
                        if (!isCursorGliding && totalTravel >= slopPx) {
                            isCursorGliding = true
                        }
                        if (isCursorGliding) {
                            change.consume()
                            accumDrag += dx
                            while (accumDrag >= stepPx) {
                                currentCursorStep(1)
                                accumDrag -= stepPx
                            }
                            while (accumDrag <= -stepPx) {
                                currentCursorStep(-1)
                                accumDrag += stepPx
                            }
                        }
                    }

                    val wasGliding = isCursorGliding
                    isPressed = false
                    isCursorGliding = false
                    if (!wasGliding && !cancelled) {
                        currentSpace()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isCursorGliding) "◄  Di chuyển con trỏ  ►" else label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isCursorGliding) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
