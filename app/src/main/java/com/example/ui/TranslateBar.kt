package com.example.ui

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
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
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.InlineTranslateState

/**
 * Gboard-style Inline Live Translate Strip directly above the QWERTY keys.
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
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }
    var showClearMenu by remember { mutableStateOf(false) }

    LiquidGlassCard(
        shape = RoundedCornerShape(16.dp),
        elevated = true,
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
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box {
                        Surface(
                            onClick = { showSourceMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = glass.keyActionSurface
                        ) {
                            Text(
                                text = state.sourceLang.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.keyActionContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSourceMenu,
                            onDismissRequest = { showSourceMenu = false }
                        ) {
                            TranslateLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.displayLabel) },
                                    onClick = {
                                        showSourceMenu = false
                                        onSelectSource(lang)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSwapLanguages,
                        modifier = Modifier.testTag("translate_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Đảo chiều ngôn ngữ",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        Surface(
                            onClick = { showTargetMenu = true },
                            shape = RoundedCornerShape(10.dp),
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
                        DropdownMenu(
                            expanded = showTargetMenu,
                            onDismissRequest = { showTargetMenu = false }
                        ) {
                            TranslateLanguage.targetLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.displayLabel) },
                                    onClick = {
                                        showTargetMenu = false
                                        onSelectTarget(lang)
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("translate_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại bàn phím",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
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
                Text(
                    text = "Giọng dịch:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                TranslateTone.entries.forEach { tone ->
                    val selected = state.tone == tone
                    Surface(
                        onClick = { onSelectTone(tone) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.primaryContainer else glass.keySurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.primary.copy(alpha = 0.55f) else glass.specularBorderTop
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
                    text = "Lá chắn Bảo mật / Ngoại tuyến đang bật — Dịch trực tuyến tạm dừng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ShieldEmerald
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
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.4.dp, colors.primary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    if (state.fullSourceText.isNotEmpty()) {
                                        showClearMenu = true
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
                                    "${if (showCaret) "│ " else "  "}Gõ bên dưới để dịch sang ${state.targetLang.displayLabel} (nhấn giữ để xóa)..."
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
                    DropdownMenu(
                        expanded = showClearMenu,
                        onDismissRequest = { showClearMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("Xóa câu cần dịch", color = colors.error) },
                            onClick = {
                                showClearMenu = false
                                onClear()
                            }
                        )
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
                                        text = "Đang dịch...",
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
                                    text = "Bản dịch sẽ hiển thị tức thì tại đây",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onInsertResult,
                        enabled = state.translatedText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        modifier = Modifier.testTag("translate_insert_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chèn", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
