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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Shape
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
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.data.TextShortcut
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.AiAssistUiState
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
    val topYInRoot: Float,
    val keyWidthPx: Float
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
    isShifted: Boolean,
    isCapsLock: Boolean,
    isSymbolsLayer: Boolean,
    isEmojiDrawerOpen: Boolean,
    isAiPanelOpen: Boolean,
    isQuickShortcutDrawerOpen: Boolean = false,
    isToolbarPinned: Boolean = true,
    isSensitiveField: Boolean,
    suggestions: List<String>,
    aiSuggestions: List<String>,
    spellFix: String?,
    matchingShortcutExpansion: String?,
    isFetchingAiSuggestions: Boolean,
    aiAssistState: AiAssistUiState,
    recentEmojis: List<String>,
    shortcuts: List<TextShortcut> = emptyList(),
    showAiControls: Boolean = true,
    onCharKey: (Char) -> Unit,
    onPunctuationKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onCursorMove: (Int) -> Unit = {},
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onToggleToolbar: () -> Unit = {},
    onToggleSymbols: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleAiPanel: () -> Unit,
    onToggleQuickShortcuts: () -> Unit = {},
    onToggleInputMethod: () -> Unit,
    onCycleLanguage: () -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onToggleIncognito: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onEmojiClick: (String) -> Unit,
    onQuickShortcutInsert: (String) -> Unit = {},
    onRunAiAction: (AiAssistAction) -> Unit = {},
    onApplyAiResult: () -> Unit = {},
    onDismissAiResult: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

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
    var keyboardWidthPx by remember { mutableStateOf(0f) }

    fun triggerHaptic(strong: Boolean = false) {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(
                if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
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

    val anyDrawerOpen = isEmojiDrawerOpen || isAiPanelOpen || isQuickShortcutDrawerOpen
    val showToolbarMode = isToolbarPinned || anyDrawerOpen || mergedSuggestions.isEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                keyboardRootOrigin = coords.positionInRoot()
                keyboardWidthPx = coords.size.width.toFloat()
            }
            .testTag("liquid_glass_keyboard")
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Unified 44dp Gboard Top Strip (Toolbar <-> 3-Column Suggestions <-> Privacy Shield)
                GboardUnifiedHeaderStrip(
                    isSensitiveField = isSensitiveField,
                    privacyActive = privacyActive,
                    showToolbarMode = showToolbarMode,
                    anyDrawerOpen = anyDrawerOpen,
                    showAiControls = showAiControls,
                    isAiPanelOpen = isAiPanelOpen,
                    isEmojiDrawerOpen = isEmojiDrawerOpen,
                    isQuickShortcutDrawerOpen = isQuickShortcutDrawerOpen,
                    oneHanded = oneHanded,
                    inputMode = inputMode,
                    incognitoActive = settings.incognitoMode,
                    suggestions = mergedSuggestions,
                    isFetchingAiSuggestions = isFetchingAiSuggestions && !privacyActive,
                    onToggleToolbar = {
                        triggerHaptic()
                        showQuickPunctuationBar = false
                        onToggleToolbar()
                    },
                    onToggleAiPanel = {
                        triggerHaptic()
                        onToggleAiPanel()
                    },
                    onToggleEmoji = {
                        triggerHaptic()
                        onToggleEmoji()
                    },
                    onToggleQuickShortcuts = {
                        triggerHaptic()
                        onToggleQuickShortcuts()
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
                    onToggleIncognito = {
                        triggerHaptic()
                        if (!isSensitiveField) onToggleIncognito()
                    },
                    onToggleInputMethod = {
                        triggerHaptic()
                        onToggleInputMethod()
                    },
                    onSuggestionClick = { word ->
                        triggerHaptic()
                        onSuggestionClick(word)
                    }
                )

                // 2. Expandable Deep-Thinking AI Studio Panel
                AnimatedVisibility(
                    visible = showAiControls && isAiPanelOpen,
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

                // 3. Quick Punctuation Strip (opened via long-press on '.')
                AnimatedVisibility(
                    visible = showQuickPunctuationBar && !isEmojiDrawerOpen && !isQuickShortcutDrawerOpen,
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

                // 4. Active Content Surface: Emoji Drawer | Quick Shortcuts Drawer | Gboard Key Matrix
                when {
                    isEmojiDrawerOpen -> {
                        EmojiKeyboardDrawer(
                            recentEmojis = recentEmojis,
                            onEmojiSelected = {
                                triggerHaptic()
                                onEmojiClick(it)
                            },
                            onClose = {
                                triggerHaptic()
                                onToggleEmoji()
                            }
                        )
                    }

                    isQuickShortcutDrawerOpen -> {
                        QuickShortcutsDrawer(
                            shortcuts = shortcuts,
                            onInsertShortcut = { expansion ->
                                triggerHaptic()
                                onQuickShortcutInsert(expansion)
                            },
                            onClose = {
                                triggerHaptic()
                                onToggleQuickShortcuts()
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
                                // Optional dedicated Number Row (for VNI or power users)
                                if (settings.showNumberRow && !isSymbolsLayer) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ROW_NUMBERS.forEach { num ->
                                            GboardKeyCap(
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

                                // Row 1 (Q–P with 1–0 long-press sub-hints when number row hidden)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    row1.forEachIndexed { idx, raw ->
                                        val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                        val subHint = if (!isSymbolsLayer && !settings.showNumberRow) ROW_1_SUB[idx] else null
                                        GboardKeyCap(
                                            label = display,
                                            subHint = subHint,
                                            height = keyHeight,
                                            cornerRadius = keyCornerRadius,
                                            ecoMode = glass.ecoBatteryMode,
                                            modifier = Modifier.weight(1f),
                                            onPopupChange = { activePopup = it },
                                            onPrimaryClick = {
                                                triggerHaptic()
                                                showQuickPunctuationBar = false
                                                if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                            },
                                            onSecondaryClick = { sec ->
                                                triggerHaptic(strong = true)
                                                showQuickPunctuationBar = false
                                                onPunctuationKey(sec)
                                            }
                                        )
                                    }
                                }

                                // Row 2 (A–L with classic Gboard subtle side inset & symbol sub-hints)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    row2.forEachIndexed { idx, raw ->
                                        val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                        val subHint = if (!isSymbolsLayer) ROW_2_SUB[idx] else null
                                        GboardKeyCap(
                                            label = display,
                                            subHint = subHint,
                                            height = keyHeight,
                                            cornerRadius = keyCornerRadius,
                                            ecoMode = glass.ecoBatteryMode,
                                            modifier = Modifier.weight(1f),
                                            onPopupChange = { activePopup = it },
                                            onPrimaryClick = {
                                                triggerHaptic()
                                                showQuickPunctuationBar = false
                                                if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                            },
                                            onSecondaryClick = { sec ->
                                                triggerHaptic(strong = true)
                                                showQuickPunctuationBar = false
                                                onPunctuationKey(sec)
                                            }
                                        )
                                    }
                                }

                                // Row 3 (Shift / =\< + Z–M + Hold-to-Repeat Backspace)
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
                                        val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                        val subHint = if (!isSymbolsLayer) ROW_3_SUB[idx] else null
                                        GboardKeyCap(
                                            label = display,
                                            subHint = subHint,
                                            height = keyHeight,
                                            cornerRadius = keyCornerRadius,
                                            ecoMode = glass.ecoBatteryMode,
                                            modifier = Modifier.weight(1f),
                                            onPopupChange = { activePopup = it },
                                            onPrimaryClick = {
                                                triggerHaptic()
                                                showQuickPunctuationBar = false
                                                if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                            },
                                            onSecondaryClick = { sec ->
                                                triggerHaptic(strong = true)
                                                showQuickPunctuationBar = false
                                                onPunctuationKey(sec)
                                            }
                                        )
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
                                        }
                                    )
                                }

                                // Row 4 — Authentic Gboard Bottom Row:
                                // [?123 pill] [,] [Emoji/Globe circle] [Spacebar cursor-glide] [.] [Enter pill]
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

                                    GboardKeyCap(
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
                                            onToggleEmoji()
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

                                    GboardKeyCap(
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
            }
        }

        // 5. Floating Gboard Key Preview Pop-up Overlay (safe in both Activity & InputMethodService)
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

            val colors = MaterialTheme.colorScheme
            val bubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                    .size(width = bubbleWidthDp, height = bubbleHeightDp)
                    .shadow(10.dp, bubbleShape)
                    .clip(bubbleShape)
                    .background(
                        if (popup.isSecondary) {
                            colors.primary
                        } else {
                            glass.glassElevatedSurface.copy(alpha = 0.96f)
                        }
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
    isAiPanelOpen: Boolean,
    isEmojiDrawerOpen: Boolean,
    isQuickShortcutDrawerOpen: Boolean,
    oneHanded: OneHandedMode,
    inputMode: InputMethodMode,
    incognitoActive: Boolean,
    suggestions: List<SuggestionSlotModel>,
    isFetchingAiSuggestions: Boolean,
    onToggleToolbar: () -> Unit,
    onToggleAiPanel: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleQuickShortcuts: () -> Unit,
    onCycleOneHanded: () -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onSuggestionClick: (String) -> Unit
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
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (showToolbarMode && !isSensitiveField) {
                        colors.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        glass.keySurface.copy(alpha = 0.55f)
                    }
                )
                .border(1.dp, glass.specularBorderTop, CircleShape)
                .clickable(onClick = onToggleToolbar)
                .testTag("kb_toolbar_grid_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (anyDrawerOpen) {
                    Icons.AutoMirrored.Rounded.ArrowBack
                } else {
                    Icons.Rounded.GridView
                },
                contentDescription = if (anyDrawerOpen) "Quay lại bàn phím" else "Chuyển thanh công cụ và gợi ý",
                tint = if (showToolbarMode && !isSensitiveField) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }

        if (isSensitiveField) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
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
        } else {
            AnimatedContent(
                targetState = showToolbarMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "gboardHeaderStrip"
            ) { toolbarVisible ->
                if (toolbarVisible) {
                    // Compact Gboard Icon-Only Toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (showAiControls) {
                            GboardToolbarIcon(
                                icon = Icons.Rounded.AutoAwesome,
                                contentDescription = "Trợ lý AI",
                                selected = isAiPanelOpen && !privacyActive,
                                tint = if (privacyActive) colors.onSurfaceVariant else colors.primary,
                                testTag = "kb_ai_toggle",
                                onClick = onToggleAiPanel
                            )
                        }
                        GboardToolbarIcon(
                            icon = Icons.Rounded.EmojiEmotions,
                            contentDescription = "Biểu tượng cảm xúc",
                            selected = isEmojiDrawerOpen,
                            testTag = "kb_emoji_toggle",
                            onClick = onToggleEmoji
                        )
                        GboardToolbarIcon(
                            icon = Icons.Rounded.Shortcut,
                            contentDescription = "Chèn nhanh Gõ tắt",
                            selected = isQuickShortcutDrawerOpen,
                            testTag = "kb_quick_shortcuts_toggle",
                            onClick = onToggleQuickShortcuts
                        )
                        GboardToolbarIcon(
                            icon = Icons.Rounded.StayCurrentPortrait,
                            contentDescription = "Chế độ một tay",
                            selected = oneHanded != OneHandedMode.NONE,
                            testTag = "kb_one_handed_toggle",
                            onClick = onCycleOneHanded
                        )
                        GboardToolbarIcon(
                            icon = Icons.Rounded.Shield,
                            contentDescription = "Chế độ Ẩn danh",
                            selected = incognitoActive,
                            tint = if (incognitoActive) ShieldEmerald else colors.onSurfaceVariant,
                            testTag = "kb_privacy_toggle",
                            onClick = onToggleIncognito
                        )
                        // Compact Telex / VNI pill badge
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
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    // Authentic Gboard 3-Column Suggestion Strip (center = highest priority)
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
            modifier = Modifier.padding(horizontal = 6.dp),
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
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (selected) colors.primaryContainer.copy(alpha = 0.88f) else Color.Transparent
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) colors.onPrimaryContainer else tint,
            modifier = Modifier.size(19.dp)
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

@Composable
private fun RowScope.GboardKeyCap(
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
        label = "gboardKeyScale"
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
                    brush = Brush.verticalGradient(
                        listOf(glass.specularBorderTop, glass.specularBorderBottom)
                    )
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
                                topYInRoot = b.top,
                                keyWidthPx = b.width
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
                                        topYInRoot = b.top,
                                        keyWidthPx = b.width
                                    )
                                )
                            }
                        }
                    } else {
                        null
                    }

                    val up = waitForUpOrCancellation()
                    longPressJob?.cancel()
                    val fireSecondary = isLongPressed && subHint != null
                    isPressed = false
                    isLongPressed = false
                    currentPopupChange(null)

                    if (up != null) {
                        if (fireSecondary && subHint != null) {
                            currentSecondary(subHint)
                        } else {
                            currentPrimary()
                        }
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
                fontWeight = FontWeight.Medium,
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

@Composable
private fun RowScope.GboardRepeatBackspaceKey(
    height: Dp,
    shape: Shape,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onBackspaceTick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val currentTick by rememberUpdatedState(onBackspaceTick)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "backspaceScale"
    )

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(if (isPressed) colors.primaryContainer.copy(alpha = 0.92f) else glass.keyActionSurface)
            .border(BorderStroke(0.9.dp, glass.specularBorderTop), shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentTick()
                    val repeatJob = scope.launch {
                        delay(360L)
                        while (true) {
                            currentTick()
                            delay(55L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                    isPressed = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Xóa ký tự",
            tint = colors.onPrimaryContainer,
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
            contentDescription = "Emoji hoặc nhấn giữ đổi ngôn ngữ",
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
                        if (isCursorGliding) {
                            listOf(colors.primary, colors.primary.copy(alpha = 0.5f))
                        } else {
                            listOf(glass.specularBorderTop, glass.specularBorderBottom)
                        }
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
                        if (!change.pressed) {
                            break
                        }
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
