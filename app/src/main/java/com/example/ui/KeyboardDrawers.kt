package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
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

@Composable
internal fun AiKeyboardDrawer(
    privacyBlocked: Boolean,
    aiState: AiAssistUiState,
    onRunAction: (AiAssistAction) -> Unit,
    onRunCustomEdit: (String) -> Unit = {},
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var customInstruction by remember { mutableStateOf("") }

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
                        text = "Trợ lý AI • Gboard Writing Tools",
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

            // Quick Custom Edit Presets + Free-form instruction bar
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
                            border = BorderStroke(1.dp, glass.specularBorderTop)
                        ) {
                            Text(
                                text = "✦ $preset",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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
                        shape = RoundedCornerShape(12.dp),
                        color = glass.keySurface,
                        border = BorderStroke(1.dp, glass.specularBorderTop),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = customInstruction,
                                onValueChange = { customInstruction = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_custom_edit_input"),
                                decorationBox = { inner ->
                                    if (customInstruction.isEmpty()) {
                                        Text(
                                            text = "Yêu cầu sửa tự do (vd: thêm emoji, trang trọng hơn)...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            if (customInstruction.isNotBlank()) {
                                onRunCustomEdit(customInstruction.trim())
                                customInstruction = ""
                            }
                        },
                        enabled = customInstruction.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (customInstruction.isNotBlank()) colors.primary else glass.keyActionSurface,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("ai_custom_edit_send")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Chạy yêu cầu AI",
                                tint = if (customInstruction.isNotBlank()) colors.onPrimary else glass.keyActionContent,
                                modifier = Modifier.size(16.dp)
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
