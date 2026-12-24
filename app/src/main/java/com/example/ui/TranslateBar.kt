package com.example.ui

import com.example.ui.components.SecondaryButton
import com.example.ui.components.ChoiceChip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.ui.components.LuminaCard
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.InlineTranslateState

/**
 * Inline Live Translate Strip directly above the QWERTY keys.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InlineTranslateBar(
    state: InlineTranslateState,
    privacyBlocked: Boolean,
    onSelectSource: (TranslateLanguage) -> Unit,
    onSelectTarget: (TranslateLanguage) -> Unit,
    onSelectTone: (TranslateTone) -> Unit = {},
    onSwapLanguages: () -> Unit,
    onInsertResult: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    compact: Boolean = false
) {
    val menu = LocalImeOverlayMenuController.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current

    if (compact) {
        CompactTranslateRow(state, privacyBlocked, onSelectSource, onSelectTarget, onSwapLanguages, onInsertResult, onClose)
        return
    }

    LuminaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("gboard_inline_translate_bar")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Language selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { menu?.show(
    ImeOverlayMenuRequest(
        "Dịch từ",
        TranslateLanguage.entries.map { lang -> ImeOverlayMenuItem(lang.displayLabel, selected = lang == state.sourceLang) { onSelectSource(lang) } }
    )
) },
                            shape = RoundedCornerShape(20.dp),
                            color = tokens.fnKey
                        ) {
                            Text(
                                text = state.sourceLang.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSwapLanguages,
                        modifier = Modifier.testTag("translate_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Đổi chiều dịch",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        Surface(
                            onClick = { menu?.show(
    ImeOverlayMenuRequest(
        "Dịch sang",
        TranslateLanguage.targetLanguages.map { lang -> ImeOverlayMenuItem(lang.displayLabel, selected = lang == state.targetLang) { onSelectTarget(lang) } }
    )
) },
                            shape = RoundedCornerShape(20.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = state.targetLang.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

            }

            // Compact translation tone row (Tự nhiên / Chuyên nghiệp / Thân mật)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TranslateTone.entries.forEach { tone ->
                    val selected = state.tone == tone
                    Surface(
                        onClick = { onSelectTone(tone) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) colors.primaryContainer else tokens.key,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.primary.copy(alpha = 0.55f) else tokens.hairline
                        ),
                        modifier = Modifier.testTag("translate_tone_${tone.name.lowercase()}")
                    ) {
                        Text(
                            text = tone.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (privacyBlocked) {
                Text(
                    text = "Đang bật Ẩn danh hoặc Không dùng mạng nên chưa dịch được",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
            } else {
                val cursorTransition = rememberInfiniteTransition(label = "translate_cursor")
                val cursorAlpha by cursorTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                    label = "translate_cursor_alpha"
                )
                val showCaret = cursorAlpha > 0.45f
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.4.dp, colors.primary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    if (state.fullSourceText.isNotEmpty()) {
                                        menu?.show(
    ImeOverlayMenuRequest(
        "Câu cần dịch",
        listOf(ImeOverlayMenuItem("Xóa câu cần dịch", icon = Icons.Outlined.DeleteOutline, isDestructive = true) { onClear() })
    )
)
                                    }
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.fullSourceText.isEmpty()) {
                                    "${if (showCaret) "│ " else "  "}Gõ câu cần dịch"
                                } else {
                                    "${state.fullSourceText}${if (showCaret) "│" else ""}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.fullSourceText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            state.isTranslating -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = "Đang dịch…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary
                                    )
                                }
                            }
                            !state.error.isNullOrBlank() -> {
                                Text(
                                    text = state.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error
                                )
                            }
                            state.translatedText.isNotEmpty() -> {
                                Text(
                                    text = state.translatedText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            else -> {
                                Text(
                                    text = "Bản dịch sẽ hiện ở đây",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onInsertResult,
                        enabled = state.translatedText.isNotBlank(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalLumina.current.accent,
                            contentColor = LocalLumina.current.onAccent,
                            disabledContainerColor = LocalLumina.current.round,
                            disabledContentColor = colors.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("translate_insert_button")
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chèn", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** Một hàng cho lúc xoay ngang: chọn tiếng, câu đang gõ hoặc bản dịch, nút Chèn. */
@Composable
private fun CompactTranslateRow(
    state: InlineTranslateState,
    privacyBlocked: Boolean,
    onSelectSource: (TranslateLanguage) -> Unit,
    onSelectTarget: (TranslateLanguage) -> Unit,
    onSwapLanguages: () -> Unit,
    onInsertResult: () -> Unit,
    onClose: () -> Unit
) {
    val menu = LocalImeOverlayMenuController.current
    val tokens = LocalLumina.current
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp).testTag("gboard_inline_translate_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại", tint = tokens.ink)
        }
        ChoiceChip(state.sourceLang.displayLabel, false, {
            menu?.show(
                ImeOverlayMenuRequest(
                    "Dịch từ",
                    TranslateLanguage.entries.map { lang ->
                        ImeOverlayMenuItem(lang.displayLabel, selected = lang == state.sourceLang) { onSelectSource(lang) }
                    }
                )
            )
        })
        IconButton(onClick = onSwapLanguages, modifier = Modifier.testTag("translate_swap_button")) {
            Icon(Icons.Outlined.SwapHoriz, contentDescription = "Đổi chiều dịch", tint = tokens.ink)
        }
        ChoiceChip(state.targetLang.displayLabel, false, {
            menu?.show(
                ImeOverlayMenuRequest(
                    "Dịch sang",
                    TranslateLanguage.targetLanguages.map { lang ->
                        ImeOverlayMenuItem(lang.displayLabel, selected = lang == state.targetLang) { onSelectTarget(lang) }
                    }
                )
            )
        })
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    privacyBlocked -> "Đang bật Ẩn danh hoặc Không dùng mạng nên chưa dịch được"
                    state.fullSourceText.isEmpty() -> "Gõ câu cần dịch"
                    else -> state.fullSourceText
                },
                style = MaterialTheme.typography.bodySmall, color = tokens.ink2,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            val result = when {
                state.isTranslating -> "Đang dịch…"
                !state.error.isNullOrBlank() -> state.error
                else -> state.translatedText
            }
            if (result.isNotEmpty()) {
                Text(result, style = MaterialTheme.typography.bodyMedium, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        SecondaryButton(
            "Chèn", onInsertResult, Modifier.testTag("translate_insert_button"),
            enabled = state.translatedText.isNotBlank()
        )
    }
}
