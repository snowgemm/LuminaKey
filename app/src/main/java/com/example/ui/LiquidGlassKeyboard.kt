package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiAssistAction
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.engine.EmojiCatalog
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.AiAssistUiState

private val ROW_NUMBERS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
private val ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val SYM_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val SYM_ROW_2 = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
private val SYM_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

@Composable
fun LiquidGlassKeyboard(
    settings: KeyboardSettings,
    isShifted: Boolean,
    isCapsLock: Boolean,
    isSymbolsLayer: Boolean,
    isEmojiDrawerOpen: Boolean,
    isAiPanelOpen: Boolean,
    isSensitiveField: Boolean,
    suggestions: List<String>,
    aiSuggestions: List<String>,
    spellFix: String?,
    matchingShortcutExpansion: String?,
    isFetchingAiSuggestions: Boolean,
    aiAssistState: AiAssistUiState,
    recentEmojis: List<String>,
    showAiControls: Boolean = true,
    onCharKey: (Char) -> Unit,
    onPunctuationKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onShift: () -> Unit,
    onToggleSymbols: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleAiPanel: () -> Unit,
    onToggleInputMethod: () -> Unit,
    onCycleLanguage: () -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onToggleIncognito: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onEmojiClick: (String) -> Unit,
    onRunAiAction: (AiAssistAction) -> Unit = {},
    onApplyAiResult: () -> Unit = {},
    onDismissAiResult: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)
    val privacyActive = isSensitiveField || settings.incognitoMode || settings.offlinePrivacyMode

    val heightScale = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val keyHeight = (46f * heightScale).dp
    val cornerRadius = settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 24f).dp

    fun triggerHaptic() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("liquid_glass_keyboard"),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
        elevated = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Smart Liquid Glass Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showAiControls) {
                    ToolbarChip(
                        icon = Icons.Rounded.AutoAwesome,
                        label = if (privacyActive) "AI Tạm dừng" else "AI Viết",
                        selected = isAiPanelOpen && !privacyActive,
                        tint = if (privacyActive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        testTag = "kb_ai_toggle",
                        onClick = {
                            triggerHaptic()
                            onToggleAiPanel()
                        }
                    )
                }

                ToolbarChip(
                    icon = Icons.Rounded.Keyboard,
                    label = inputMode.label,
                    selected = true,
                    testTag = "kb_input_method_toggle",
                    onClick = {
                        triggerHaptic()
                        onToggleInputMethod()
                    }
                )

                ToolbarChip(
                    icon = Icons.Rounded.Language,
                    label = langMode.shortLabel,
                    selected = false,
                    testTag = "kb_language_toggle",
                    onClick = {
                        triggerHaptic()
                        onCycleLanguage()
                    }
                )

                ToolbarChip(
                    icon = Icons.Rounded.EmojiEmotions,
                    label = "Emoji",
                    selected = isEmojiDrawerOpen,
                    testTag = "kb_emoji_toggle",
                    onClick = {
                        triggerHaptic()
                        onToggleEmoji()
                    }
                )

                ToolbarChip(
                    icon = Icons.Rounded.StayCurrentPortrait,
                    label = when (oneHanded) {
                        OneHandedMode.NONE -> "1 Tay"
                        OneHandedMode.LEFT -> "Trái"
                        OneHandedMode.RIGHT -> "Phải"
                    },
                    selected = oneHanded != OneHandedMode.NONE,
                    testTag = "kb_one_handed_toggle",
                    onClick = {
                        triggerHaptic()
                        val next = when (oneHanded) {
                            OneHandedMode.NONE -> OneHandedMode.RIGHT
                            OneHandedMode.RIGHT -> OneHandedMode.LEFT
                            OneHandedMode.LEFT -> OneHandedMode.NONE
                        }
                        onSetOneHanded(next)
                    }
                )

                ToolbarChip(
                    icon = Icons.Rounded.Shield,
                    label = if (isSensitiveField) "Bảo mật ô nhập" else if (settings.incognitoMode) "Ẩn danh" else "Riêng tư",
                    selected = privacyActive,
                    tint = if (privacyActive) ShieldEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    testTag = "kb_privacy_toggle",
                    onClick = {
                        triggerHaptic()
                        if (!isSensitiveField) onToggleIncognito()
                    }
                )
            }

            // 2. Smart Suggestion & Privacy Shield Strip
            if (isSensitiveField) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Lá chắn bảo mật",
                        tint = ShieldEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lá chắn Bảo mật đang kích hoạt — Không lưu hay gửi ký tự nhạy cảm",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShieldEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val mergedSuggestions = remember(
                    matchingShortcutExpansion,
                    spellFix,
                    aiSuggestions,
                    suggestions
                ) {
                    buildList {
                        matchingShortcutExpansion?.let { add(SuggestionChipModel(it, isShortcut = true)) }
                        spellFix?.let { fix ->
                            if (none { it.text.equals(fix, ignoreCase = false) }) {
                                add(SuggestionChipModel(fix, isSpellFix = true))
                            }
                        }
                        aiSuggestions.forEach { aiWord ->
                            if (none { it.text.equals(aiWord, ignoreCase = true) }) {
                                add(SuggestionChipModel(aiWord, isAi = true))
                            }
                        }
                        suggestions.forEach { localWord ->
                            if (none { it.text.equals(localWord, ignoreCase = true) }) {
                                add(SuggestionChipModel(localWord))
                            }
                        }
                    }.take(6)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isFetchingAiSuggestions && !settings.incognitoMode && !settings.offlinePrivacyMode) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (mergedSuggestions.isEmpty()) {
                        Text(
                            text = if (settings.incognitoMode) "Chế độ Ẩn danh • Gõ cục bộ không lưu vết" else "Bắt đầu gõ tiếng Việt (${inputMode.label})...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    } else {
                        mergedSuggestions.forEach { chip ->
                            SuggestionPill(
                                model = chip,
                                onClick = {
                                    triggerHaptic()
                                    onSuggestionClick(chip.text)
                                }
                            )
                        }
                    }
                }
            }

            // 3. Expandable Deep-Thinking AI Studio Panel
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

            // 4. Expandable Rich Emoji Drawer OR Tactile Liquid Glass Key Grid
            if (isEmojiDrawerOpen) {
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
            } else {
                // One-Handed Wrapper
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Optional Number Row
                        if (settings.showNumberRow && !isSymbolsLayer) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ROW_NUMBERS.forEach { num ->
                                    GlassKeyCap(
                                        label = num,
                                        height = (keyHeight.value * 0.78f).dp,
                                        cornerRadius = cornerRadius,
                                        ecoMode = glass.ecoBatteryMode,
                                        isSecondary = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            triggerHaptic()
                                            if (inputMode == InputMethodMode.VNI && langMode != LanguageMode.EN) {
                                                onCharKey(num.first())
                                            } else {
                                                onPunctuationKey(num)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        val row1 = if (isSymbolsLayer) SYM_ROW_1 else ROW_1
                        val row2 = if (isSymbolsLayer) SYM_ROW_2 else ROW_2
                        val row3 = if (isSymbolsLayer) SYM_ROW_3 else ROW_3

                        // Row 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            row1.forEach { raw ->
                                val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                GlassKeyCap(
                                    label = display,
                                    height = keyHeight,
                                    cornerRadius = cornerRadius,
                                    ecoMode = glass.ecoBatteryMode,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        triggerHaptic()
                                        if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                    }
                                )
                            }
                        }

                        // Row 2 (centered slight inset)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            row2.forEach { raw ->
                                val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                GlassKeyCap(
                                    label = display,
                                    height = keyHeight,
                                    cornerRadius = cornerRadius,
                                    ecoMode = glass.ecoBatteryMode,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        triggerHaptic()
                                        if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                    }
                                )
                            }
                        }

                        // Row 3 (Shift + Letters + Backspace)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GlassActionKeyCap(
                                icon = if (isCapsLock) Icons.Rounded.KeyboardCapslock else Icons.Rounded.Upgrade,
                                contentDescription = "Viết hoa",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                highlighted = isShifted || isCapsLock,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("kb_shift_key"),
                                onClick = {
                                    triggerHaptic()
                                    onShift()
                                }
                            )

                            row3.forEach { raw ->
                                val display = if (!isSymbolsLayer && (isShifted || isCapsLock)) raw.uppercase() else raw
                                GlassKeyCap(
                                    label = display,
                                    height = keyHeight,
                                    cornerRadius = cornerRadius,
                                    ecoMode = glass.ecoBatteryMode,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        triggerHaptic()
                                        if (isSymbolsLayer) onPunctuationKey(raw) else onCharKey(raw.first())
                                    }
                                )
                            }

                            GlassActionKeyCap(
                                icon = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Xóa ký tự",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("kb_backspace_key"),
                                onClick = {
                                    triggerHaptic()
                                    onBackspace()
                                }
                            )
                        }

                        // Row 4 (Symbols + Comma + Spacebar + Period + Enter)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GlassKeyCap(
                                label = if (isSymbolsLayer) "ABC" else "?123",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                isSecondary = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("kb_symbols_key"),
                                onClick = {
                                    triggerHaptic()
                                    onToggleSymbols()
                                }
                            )

                            GlassKeyCap(
                                label = ",",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                isSecondary = true,
                                modifier = Modifier.weight(0.85f),
                                onClick = {
                                    triggerHaptic()
                                    onPunctuationKey(",")
                                }
                            )

                            // Luminous Liquid Glass Spacebar
                            GlassSpaceKeyCap(
                                badge = "${langMode.shortLabel} · ${inputMode.label}",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                modifier = Modifier
                                    .weight(4.2f)
                                    .testTag("kb_space_key"),
                                onClick = {
                                    triggerHaptic()
                                    onSpace()
                                }
                            )

                            GlassKeyCap(
                                label = ".",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                isSecondary = true,
                                modifier = Modifier.weight(0.85f),
                                onClick = {
                                    triggerHaptic()
                                    onPunctuationKey(".")
                                }
                            )

                            GlassActionKeyCap(
                                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                                contentDescription = "Xuống dòng",
                                height = keyHeight,
                                cornerRadius = cornerRadius,
                                ecoMode = glass.ecoBatteryMode,
                                primaryAccent = true,
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("kb_enter_key"),
                                onClick = {
                                    triggerHaptic()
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

private data class SuggestionChipModel(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false
)

@Composable
private fun SuggestionPill(
    model: SuggestionChipModel,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val bg = when {
        model.isShortcut -> colors.primaryContainer.copy(alpha = 0.95f)
        model.isSpellFix -> colors.tertiaryContainer.copy(alpha = 0.92f)
        model.isAi -> colors.secondaryContainer.copy(alpha = 0.88f)
        else -> glass.keySurface
    }
    val fg = when {
        model.isShortcut -> colors.onPrimaryContainer
        model.isSpellFix -> colors.onTertiaryContainer
        model.isAi -> colors.onSecondaryContainer
        else -> colors.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier.heightIn(min = 34.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (model.isAi || model.isSpellFix) {
                Icon(
                    imageVector = if (model.isSpellFix) Icons.Rounded.AutoFixHigh else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = model.text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToolbarChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val bg = if (selected) colors.primaryContainer.copy(alpha = 0.90f) else glass.keySurface.copy(alpha = 0.72f)
    val contentTint = if (selected) colors.onPrimaryContainer else tint

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary.copy(alpha = 0.45f) else glass.specularBorderTop
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentTint,
                maxLines = 1
            )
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
            .width(52.dp)
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onFlipSide,
            shape = RoundedCornerShape(14.dp),
            color = glass.keyActionSurface,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = Modifier.size(48.dp)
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
            shape = RoundedCornerShape(14.dp),
            color = glass.keySurface,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = Modifier.size(48.dp)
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
private fun RowScope.GlassKeyCap(
    label: String,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    isSecondary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "keyScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (isSecondary) glass.keyActionSurface else glass.keySurface
    val fillColor = if (isPressed) colors.primaryContainer.copy(alpha = 0.96f) else baseFill

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.99f)),
                        fillColor
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(glass.specularBorderTop, glass.specularBorderBottom)
                    )
                ),
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.primary),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 13.sp else 18.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSecondary) colors.onPrimaryContainer else colors.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.GlassActionKeyCap(
    icon: ImageVector,
    contentDescription: String,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    highlighted: Boolean = false,
    primaryAccent: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "actionScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor = when {
        primaryAccent -> colors.primary.copy(alpha = 0.92f)
        highlighted -> colors.primaryContainer.copy(alpha = 0.95f)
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
            .border(BorderStroke(1.dp, glass.specularBorderTop), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fgColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RowScope.GlassSpaceKeyCap(
    badge: String,
    height: Dp,
    cornerRadius: Dp,
    ecoMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !ecoMode) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "spaceScale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(
                if (isPressed) colors.primaryContainer.copy(alpha = 0.95f) else glass.keySurface
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(listOf(glass.specularBorderTop, glass.specularBorderBottom))
                ),
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.primary),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SpaceBar,
                contentDescription = "Phím cách",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AiKeyboardDrawer(
    privacyBlocked: Boolean,
    aiState: AiAssistUiState,
    onRunAction: (AiAssistAction) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Trợ lý AI Tư duy sâu",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                }
                if (privacyBlocked) {
                    Text(
                        text = "Đang bật Bảo mật",
                        style = MaterialTheme.typography.labelSmall,
                        color = ShieldEmerald
                    )
                }
            }

            // Action chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiAssistAction.entries.forEach { action ->
                    Surface(
                        onClick = { onRunAction(action) },
                        shape = RoundedCornerShape(14.dp),
                        color = glass.keyActionSurface,
                        border = BorderStroke(1.dp, glass.specularBorderTop),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_action_${action.name.lowercase()}")
                    ) {
                        Text(
                            text = action.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            when (aiState) {
                AiAssistUiState.Idle -> {
                    Text(
                        text = "Chọn tác vụ để AI soát lỗi chính tả, viết lại theo sắc thái hoặc dịch tự nhiên Việt ↔ Anh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                is AiAssistUiState.Thinking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                        Text(
                            text = "Đang tư duy sâu: ${aiState.action.label}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primary
                        )
                    }
                }

                is AiAssistUiState.Streaming -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = aiState.partialText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text("Dừng")
                            }
                        }
                    }
                }

                is AiAssistUiState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiState.resultText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text("Đóng")
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = onApply,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                modifier = Modifier.testTag("ai_apply_result_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Áp dụng")
                            }
                        }
                    }
                }

                is AiAssistUiState.Error -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Đóng lỗi",
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiKeyboardDrawer(
    recentEmojis: List<String>,
    onEmojiSelected: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var searchQuery by remember { mutableStateOf("") }

    val displayedEmojis = remember(selectedCategoryId, searchQuery, recentEmojis) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery)
        } else if (selectedCategoryId == "recent") {
            recentEmojis
        } else {
            EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }
                ?.items?.map { it.symbol }
                .orEmpty()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(235.dp)
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Search & Close Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glass.keySurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Tìm biểu tượng cảm xúc",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Tìm emoji (ví dụ: vui, tim, phở, sen)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = "Quay lại bàn phím chữ",
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Category Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EmojiCategoryPill(
                label = "🕒 Gần đây",
                selected = selectedCategoryId == "recent" && searchQuery.isBlank(),
                onClick = {
                    searchQuery = ""
                    selectedCategoryId = "recent"
                }
            )
            EmojiCatalog.categories.forEach { cat ->
                EmojiCategoryPill(
                    label = "${cat.icon} ${cat.title}",
                    selected = selectedCategoryId == cat.id && searchQuery.isBlank(),
                    onClick = {
                        searchQuery = ""
                        selectedCategoryId = cat.id
                    }
                )
            }
        }

        // Emoji Grid
        if (displayedEmojis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Không tìm thấy biểu tượng phù hợp",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayedEmojis) { symbol ->
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onEmojiSelected(symbol) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = symbol, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiCategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primaryContainer else glass.keySurface,
        border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.5f) else glass.specularBorderTop)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
