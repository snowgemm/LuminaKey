package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.ui.components.ChoiceChip
import com.example.ui.components.LuminaCard
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.InlineTranslateState

internal val TRANSLATE_BAR_FIXED_HEIGHT_DP = 112.dp
internal val COMPACT_TRANSLATE_BAR_HEIGHT_DP = 52.dp

/**
 * Thanh Dịch trực tiếp khóa cứng chiều cao cố định (cuộn ngang 1 dòng mượt),
 * thay thế trực tiếp vị trí Thanh trên để bàn phím tuyệt đối không nhảy "to nhỏ".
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
        CompactTranslateRow(
            state = state,
            privacyBlocked = privacyBlocked,
            onSelectSource = onSelectSource,
            onSelectTarget = onSelectTarget,
            onSwapLanguages = onSwapLanguages,
            onInsertResult = onInsertResult,
            onClose = onClose
        )
        return
    }

    val inputScroll = rememberScrollState()
    val outputScroll = rememberScrollState()
    LaunchedEffect(state.fullSourceText) {
        inputScroll.scrollTo(inputScroll.maxValue)
    }
    LaunchedEffect(state.translatedText) {
        outputScroll.scrollTo(0)
    }

    LuminaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(TRANSLATE_BAR_FIXED_HEIGHT_DP)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("gboard_inline_translate_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Hàng 1 cố định 48dp: [←] [Nguồn ⇄ Đích] [Giọng ▾] [✕]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("translate_close_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = tokens.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChoiceChip(state.sourceLang.displayLabel, false, {
                        menu?.show(
                            ImeOverlayMenuRequest(
                                "Dịch từ",
                                TranslateLanguage.entries.map { lang ->
                                    ImeOverlayMenuItem(
                                        lang.displayLabel,
                                        selected = lang == state.sourceLang
                                    ) { onSelectSource(lang) }
                                }
                            )
                        )
                    })
                    IconButton(
                        onClick = onSwapLanguages,
                        modifier = Modifier.testTag("translate_swap_button")
                    ) {
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            contentDescription = "Đổi chiều dịch",
                            tint = tokens.ink,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    ChoiceChip(state.targetLang.displayLabel, false, {
                        menu?.show(
                            ImeOverlayMenuRequest(
                                "Dịch sang",
                                TranslateLanguage.targetLanguages.map { lang ->
                                    ImeOverlayMenuItem(
                                        lang.displayLabel,
                                        selected = lang == state.targetLang
                                    ) { onSelectTarget(lang) }
                                }
                            )
                        )
                    })
                    ChoiceChip(
                        text = state.tone.label,
                        selected = true,
                        onClick = {
                            menu?.show(
                                ImeOverlayMenuRequest(
                                    "Giọng văn",
                                    TranslateTone.entries.map { tone ->
                                        ImeOverlayMenuItem(
                                            tone.label,
                                            selected = tone == state.tone
                                        ) { onSelectTone(tone) }
                                    }
                                )
                            )
                        },
                        modifier = Modifier.testTag("translate_tone_picker")
                    )
                }
                if (state.fullSourceText.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("translate_clear_button")
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Xóa câu cần dịch",
                            tint = tokens.ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Hàng 2 cố định 48dp: Ô nhập & bản dịch 1 dòng cuộn ngang + nút ✓ Chèn
            if (privacyBlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Đang bật Ẩn danh hoặc Không dùng mạng nên chưa dịch được",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val cursorTransition = rememberInfiniteTransition(label = "translate_cursor")
                val cursorAlpha by cursorTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                    label = "translate_cursor_alpha"
                )
                val showCaret = cursorAlpha > 0.45f

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.fnKey,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    if (state.fullSourceText.isNotEmpty()) {
                                        menu?.show(
                                            ImeOverlayMenuRequest(
                                                "Câu cần dịch",
                                                listOf(
                                                    ImeOverlayMenuItem(
                                                        "Xóa câu cần dịch",
                                                        icon = Icons.Outlined.DeleteOutline,
                                                        isDestructive = true
                                                    ) { onClear() }
                                                )
                                            )
                                        )
                                    }
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (state.fullSourceText.isEmpty()) {
                                    "${if (showCaret) "│ " else "  "}Gõ câu cần dịch"
                                } else {
                                    "${state.fullSourceText}${if (showCaret) "│" else ""}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.fullSourceText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(inputScroll)
                            )
                            when {
                                state.isTranslating -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.6.dp,
                                            color = colors.primary
                                        )
                                        Text(
                                            text = "Đang dịch…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                !state.error.isNullOrBlank() -> {
                                    Text(
                                        text = state.error,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                state.translatedText.isNotEmpty() -> {
                                    Text(
                                        text = state.translatedText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(outputScroll)
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "Bản dịch sẽ hiện ở đây",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onInsertResult,
                        enabled = state.translatedText.isNotBlank(),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.onAccent,
                            disabledContainerColor = tokens.round,
                            disabledContentColor = colors.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("translate_insert_button")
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

/** Một hàng cố định cho lúc xoay ngang: chọn tiếng, câu đang gõ hoặc bản dịch, nút Chèn. */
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
        Modifier
            .fillMaxWidth()
            .height(COMPACT_TRANSLATE_BAR_HEIGHT_DP)
            .padding(horizontal = 8.dp)
            .testTag("gboard_inline_translate_bar"),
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
                style = MaterialTheme.typography.bodySmall,
                color = tokens.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val result = when {
                state.isTranslating -> "Đang dịch…"
                !state.error.isNullOrBlank() -> state.error
                else -> state.translatedText
            }
            if (result.isNotEmpty()) {
                Text(
                    result,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        SecondaryButton(
            "Chèn",
            onInsertResult,
            Modifier.testTag("translate_insert_button"),
            enabled = state.translatedText.isNotBlank()
        )
    }
}
