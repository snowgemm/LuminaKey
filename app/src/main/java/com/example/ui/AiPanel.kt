package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiAssistAction
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PanelHeader
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.AiAssistUiState

private val PROMPT_PRESETS: List<Pair<String, String>> = listOf(
    "Soạn tin nhắn" to "Viết một tin nhắn ngắn gọn, tự nhiên và lịch sự",
    "Từ chối khéo" to "Viết một câu từ chối khéo léo, lịch sự và giữ thiện cảm",
    "Viết lời chúc" to "Viết một lời chúc ngắn gọn, ấm áp và tự nhiên"
)

/**
 * Bảng Viết lại. Bình thường cao bằng bàn phím; khi đang gõ yêu cầu riêng ([isAiPromptActive])
 * chỉ còn ô nhập nằm trên hàng phím. Ô nhập không dùng TextField để không giành tiêu điểm của ứng dụng.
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
    onCopyResult: (String) -> Unit = {},
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
    onOpenAiSettings: (() -> Unit)? = null
) {
    val tokens = LocalLumina.current
    if (isAiPromptActive && !privacyBlocked) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).testTag("ai_keyboard_drawer")) {
            PromptBox(aiPromptText, true, onActivateAiPrompt, onClearAiPrompt, onRunCustomEdit)
        }
        return
    }
    Column(Modifier.fillMaxSize().testTag("ai_keyboard_drawer")) {
        PanelHeader("Viết lại", onClose)
        if (privacyBlocked) {
            Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Viết lại đang tắt ở ô này để không gửi chữ riêng tư đi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.ink2
                )
            }
            return@Column
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiAssistAction.entries.filter { it != AiAssistAction.CUSTOM_EDIT }.forEach { action ->
                ChoiceChip(
                    action.badge,
                    selected = (aiState as? AiAssistUiState.Thinking)?.action == action,
                    onClick = { onRunAction(action) },
                    modifier = Modifier.testTag("ai_action_${action.name.lowercase()}")
                )
            }
            PROMPT_PRESETS.forEach { (label, prompt) ->
                ChoiceChip(label, selected = false, onClick = { onRunCustomEdit(prompt) })
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (smartReplies.isNotEmpty() && onInsertSmartReply != null) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    smartReplies.forEachIndexed { index, reply ->
                        ChoiceChip(reply, false, { onInsertSmartReply(reply) }, Modifier.testTag("ai_smart_reply_$index"))
                    }
                }
            }
            when (aiState) {
                AiAssistUiState.Idle -> PromptBox(aiPromptText, false, onActivateAiPrompt, onClearAiPrompt, onRunCustomEdit)
                is AiAssistUiState.Thinking -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = tokens.ink)
                    Text("Đang viết…", style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
                }
                is AiAssistUiState.Streaming -> ResultCard(aiState.partialText)
                is AiAssistUiState.Success -> ResultCard(aiState.resultText, onCopy = { onCopyResult(aiState.resultText) })
                is AiAssistUiState.Error -> ResultCard(aiState.message)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (aiState) {
                is AiAssistUiState.Success -> {
                    if (onRegenerate != null) {
                        SecondaryButton("Viết lại lần nữa", onRegenerate, Modifier.weight(1f).testTag("ai_regenerate_button"))
                    }
                    PrimaryButton("Thay vào tin nhắn", onApply, Modifier.weight(1f).testTag("ai_apply_result_button"))
                }
                is AiAssistUiState.Streaming -> SecondaryButton("Dừng", onDismiss, Modifier.weight(1f))
                is AiAssistUiState.Error -> {
                    if (onRegenerate != null) {
                        SecondaryButton("Thử lại", onRegenerate, Modifier.weight(1f).testTag("ai_retry_button"))
                    } else {
                        SecondaryButton("Đóng", onDismiss, Modifier.weight(1f))
                    }
                    if (onOpenAiSettings != null) {
                        PrimaryButton("Mở cài đặt AI", onOpenAiSettings, Modifier.weight(1f).testTag("ai_open_settings_button"))
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun ResultCard(text: String, onCopy: (() -> Unit)? = null) {
    val tokens = LocalLumina.current
    Surface(shape = RoundedCornerShape(20.dp), color = tokens.key, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.Top) {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.ink,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
            )
            if (onCopy != null) {
                IconButton(onClick = onCopy, modifier = Modifier.testTag("ai_copy_result_button")) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Sao chép", tint = tokens.ink2)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PromptBox(
    text: String,
    active: Boolean,
    onActivate: () -> Unit,
    onClear: () -> Unit,
    onSend: (String) -> Unit
) {
    val tokens = LocalLumina.current
    val menu = LocalImeOverlayMenuController.current
    val shape = RoundedCornerShape(28.dp)
    Surface(shape = shape, color = tokens.key, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .combinedClickable(
                        onClick = onActivate,
                        onLongClick = {
                            if (text.isNotEmpty()) {
                                menu?.show(
                                    ImeOverlayMenuRequest(
                                        "Yêu cầu",
                                        listOf(ImeOverlayMenuItem("Xóa nội dung đã nhập", icon = Icons.Outlined.DeleteOutline, isDestructive = true) { onClear() })
                                    )
                                )
                            }
                        }
                    )
                    .testTag("ai_custom_edit_input")
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = when {
                        text.isNotEmpty() -> if (active) "$text│" else text
                        active -> "│ Bạn muốn viết gì?"
                        else -> "Hoặc nhờ viết theo ý bạn"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (text.isEmpty()) tokens.ink2 else tokens.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onSend(text.trim()) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("ai_custom_edit_send")
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "Gửi",
                    tint = if (text.isNotBlank()) tokens.ink else tokens.ink2
                )
            }
        }
    }
}
