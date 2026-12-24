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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import com.example.ai.AiAssistAction
import com.example.data.TextShortcut
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.AiAssistUiState

private val FREEFORM_AND_EDIT_PRESETS: List<Pair<String, String>> = listOf(
    "Soạn tin nhắn" to "Viết một tin nhắn ngắn gọn, tự nhiên và lịch sự",
    "Từ chối khéo" to "Viết một câu từ chối khéo léo, lịch sự và giữ thiện cảm",
    "Viết lời chúc" to "Viết một lời chúc ngắn gọn, ấm áp và tự nhiên",
    "Ngắn hơn 1 câu" to "Ngắn hơn 1 câu",
    "Đổi giọng lịch sự" to "Viết lại lịch sự và chuyên nghiệp hơn"
)

/**
 * Zero-BasicTextField AI Assistant Drawer (Freeform Chat/Compose + Writing Tools).
 * Users can chat freely with AI or ask AI to draft messages even when the host input box is empty!
 * Custom prompt input uses LuminaKey's internal IME input router (`ActiveInputTarget.AI_CUSTOM_PROMPT`)
 * so typing Vietnamese Telex/VNI directly into the AI prompt NEVER loses focus or leaks to the host app.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    onCopyResult: (String) -> Unit = {},
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAiSettings: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var showPromptClearMenu by remember { mutableStateOf(false) }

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
                        text = "Trợ lý AI",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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

            // Quick Freeform & Rewrite Starter Chips + Internal IME Prompt Box (Zero BasicTextField, Zero X clutter!)
            if (!privacyBlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FREEFORM_AND_EDIT_PRESETS.forEach { (label, prompt) ->
                        Surface(
                            onClick = { onRunCustomEdit(prompt) },
                            shape = RoundedCornerShape(12.dp),
                            color = glass.keySurface,
                            border = BorderStroke(1.dp, glass.specularBorderTop),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "✦ $label",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isAiPromptActive) colors.primaryContainer.copy(alpha = 0.35f) else glass.keySurface,
                            border = BorderStroke(
                                width = if (isAiPromptActive) 1.5.dp else 1.dp,
                                color = if (isAiPromptActive) colors.primary else glass.specularBorderTop
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = onActivateAiPrompt,
                                    onLongClick = {
                                        if (aiPromptText.isNotEmpty()) {
                                            showPromptClearMenu = true
                                        }
                                    }
                                )
                                .testTag("ai_custom_edit_input")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displayText = when {
                                    aiPromptText.isNotEmpty() -> if (cursorBlink) "$aiPromptText│" else aiPromptText
                                    isAiPromptActive -> if (cursorBlink) "│ Hỏi AI hoặc nhờ soạn tin ngay..." else "  Hỏi AI hoặc nhờ soạn tin ngay..."
                                    else -> "Chạm để hỏi AI hoặc nhờ soạn tin tự do..."
                                }
                                Text(
                                    text = displayText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (aiPromptText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showPromptClearMenu,
                            onDismissRequest = { showPromptClearMenu = false }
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
                                text = { Text("Xóa nội dung đã nhập", color = colors.error) },
                                onClick = {
                                    showPromptClearMenu = false
                                    onClearAiPrompt()
                                }
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (aiPromptText.isNotBlank()) {
                                onRunCustomEdit(aiPromptText.trim())
                            }
                        },
                        enabled = aiPromptText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (aiPromptText.isNotBlank()) colors.primary else glass.keyActionSurface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(42.dp)
                            .testTag("ai_custom_edit_send")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Gửi yêu cầu AI",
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
                        text = "Nhắn hỏi hoặc nhờ AI soạn tin ngay kể cả khi ô nhập trống. Nhấn giữ ô lệnh để xóa nhanh.",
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp)
                        ) {
                            Text(
                                text = aiState.resultText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onCopyResult(aiState.resultText) },
                                modifier = Modifier.testTag("ai_copy_result_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sao chép")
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
                            Button(
                                onClick = onApply,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Chèn ngay")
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
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onErrorContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onDismiss) {
                                    Text("Đóng")
                                }
                                if (onOpenAiSettings != null) {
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
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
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
