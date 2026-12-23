package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiAssistAction
import com.example.data.TextShortcut
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.AiAssistUiState

private val CUSTOM_AI_PRESETS = listOf(
    "Ngắn hơn 1 câu",
    "Đổi sang giọng sếp",
    "Viết lại lịch sự hơn",
    "Gạch đầu dòng rõ ràng"
)

/**
 * Zero-BasicTextField AI Writing Tools Drawer.
 * Custom prompt input uses LuminaKey's internal IME input router (`ActiveInputTarget.AI_CUSTOM_PROMPT`)
 * so typing Vietnamese Telex/VNI directly into the AI prompt NEVER loses focus or leaks to the host app!
 */
@Composable
internal fun AiKeyboardDrawer(
    privacyBlocked: Boolean,
    aiState: AiAssistUiState,
    aiPromptText: String = "",
    isAiPromptActive: Boolean = false,
    smartReplies: List<String> = emptyList(),
    onActivateAiPrompt: () -> Unit = {},
    onClearAiPrompt: () -> Unit = {},
    onRunAction: (AiAssistAction) -> Unit,
    onRunCustomEdit: (String) -> Unit = {},
    onRegenerate: (() -> Unit)? = null,
    onInsertSmartReply: ((String) -> Unit)? = null,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAiSettings: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    val cursorBlink = if (isAiPromptActive) {
        val transition = rememberInfiniteTransition(label = "ai_cursor")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "ai_cursor_alpha"
        )
        alpha > 0.45f
    } else {
        false
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("ai_keyboard_drawer")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        text = "Trợ lý AI • Writing Tools",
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

            // Primary Writing Tools chips (including Sửa lỗi & Rambler Chuốt giọng)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiAssistAction.entries.forEach { action ->
                    val isHighlight = action == AiAssistAction.SPELL_GRAMMAR_CHECK || action == AiAssistAction.VOICE_POLISH
                    Surface(
                        onClick = { onRunAction(action) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isHighlight) colors.primaryContainer else glass.keyActionSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isHighlight) colors.primary.copy(alpha = 0.45f) else glass.specularBorderTop
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_action_${action.name.lowercase()}")
                    ) {
                        Text(
                            text = action.badge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isHighlight) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isHighlight) colors.onPrimaryContainer else glass.keyActionContent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Optional 1-tap Smart Replies strip
            if (!privacyBlocked && smartReplies.isNotEmpty() && onInsertSmartReply != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    smartReplies.forEachIndexed { idx, reply ->
                        Surface(
                            onClick = { onInsertSmartReply(reply) },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_smart_reply_$idx")
                        ) {
                            Text(
                                text = "💬 $reply",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Quick Custom Edit Presets + Internal IME Prompt Box (Zero BasicTextField!)
            if (!privacyBlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CUSTOM_AI_PRESETS.forEach { preset ->
                        Surface(
                            onClick = { onRunCustomEdit(preset) },
                            shape = RoundedCornerShape(12.dp),
                            color = glass.keySurface,
                            border = BorderStroke(1.dp, glass.specularBorderTop),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "✦ $preset",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onActivateAiPrompt,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAiPromptActive) colors.primaryContainer.copy(alpha = 0.35f) else glass.keySurface,
                        border = BorderStroke(
                            width = if (isAiPromptActive) 1.5.dp else 1.dp,
                            color = if (isAiPromptActive) colors.primary else glass.specularBorderTop
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("ai_custom_edit_input")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val displayText = when {
                                aiPromptText.isNotEmpty() -> if (cursorBlink) "$aiPromptText│" else aiPromptText
                                isAiPromptActive -> if (cursorBlink) "│ Gõ lệnh AI bằng bàn phím bên dưới..." else "  Gõ lệnh AI bằng bàn phím bên dưới..."
                                else -> "Chạm để nhập lệnh AI (vd: viết trang trọng hơn)..."
                            }
                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (aiPromptText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (aiPromptText.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onClearAiPrompt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Xóa lệnh AI",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (aiPromptText.isNotBlank()) {
                                onRunCustomEdit(aiPromptText.trim())
                            }
                        },
                        enabled = aiPromptText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (aiPromptText.isNotBlank()) colors.primary else glass.keyActionSurface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(42.dp)
                            .testTag("ai_custom_edit_send")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Chạy yêu cầu AI",
                                tint = if (aiPromptText.isNotBlank()) colors.onPrimary else glass.keyActionContent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            when (aiState) {
                AiAssistUiState.Idle -> {
                    Text(
                        text = "Hỗ trợ Hybrid AI (Firebase AI Logic + OpenRouter Free). Mọi thay đổi đều có thể Hoàn tác 1 chạm.",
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
                            text = "Đang xử lý: ${aiState.action.label}...",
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
                            if (onRegenerate != null) {
                                TextButton(
                                    onClick = onRegenerate,
                                    modifier = Modifier.testTag("ai_regenerate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tạo lại")
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismiss) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Đóng lỗi",
                                        tint = colors.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (onOpenAiSettings != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = onOpenAiSettings) {
                                        Text("Mở Cài đặt AI")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickShortcutsDrawer(
    shortcuts: List<TextShortcut>,
    onInsertShortcut: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val activeShortcuts = remember(shortcuts) { shortcuts.filter { it.enabled } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Chèn nhanh Gõ tắt",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = "Quay lại bàn phím chữ",
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (activeShortcuts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có mẫu gõ tắt nào. Thêm trong Cài đặt → Từ điển & Gõ tắt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeShortcuts, key = { it.id.ifEmpty { it.trigger } }) { item ->
                    Surface(
                        onClick = { onInsertShortcut(item.expansion) },
                        shape = RoundedCornerShape(14.dp),
                        color = glass.keySurface,
                        border = BorderStroke(1.dp, glass.specularBorderTop)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.trigger,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                maxLines = 1
                            )
                            Text(
                                text = item.expansion,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
