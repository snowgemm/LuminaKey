package com.example.ui

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ClipboardSmartChip
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.OneHandedMode
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState

internal data class GboardSuggestionSlot(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false,
    val isRaw: Boolean = false
)

internal fun GboardToolId.icon(): ImageVector = when (this) {
    GboardToolId.CLIPBOARD -> Icons.Outlined.ContentPaste
    GboardToolId.TRANSLATE -> Icons.Outlined.Translate
    GboardToolId.AI_ASSIST -> Icons.Outlined.AutoAwesome
    GboardToolId.TEXT_EDIT -> Icons.Outlined.OpenWith
    GboardToolId.OCR_SCAN -> Icons.Outlined.DocumentScanner
    GboardToolId.UNDO -> Icons.AutoMirrored.Outlined.Undo
    GboardToolId.REDO -> Icons.AutoMirrored.Outlined.Redo
    GboardToolId.ONE_HANDED -> Icons.Outlined.StayCurrentPortrait
    GboardToolId.FLOATING -> Icons.Outlined.PictureInPictureAlt
    GboardToolId.SPLIT -> Icons.Outlined.VerticalSplit
    GboardToolId.RESIZE -> Icons.Outlined.Height
    GboardToolId.NUMPAD -> Icons.Outlined.Dialpad
    GboardToolId.HANDWRITING -> Icons.Outlined.Draw
    GboardToolId.QUICK_SHORTCUTS -> Icons.AutoMirrored.Outlined.Shortcut
    GboardToolId.INCOGNITO -> Icons.Outlined.Shield
    GboardToolId.SETTINGS -> Icons.Outlined.Settings
}

/**
 * Thanh trên cao 44 dp: nút công cụ bên trái, gợi ý hoặc công cụ đã ghim ở giữa, mic hoặc hoàn tác bên phải.
 * Ở giữa lần lượt ưu tiên: báo số từ sắp xóa, xác nhận ẩn gợi ý, nội dung vừa sao chép, tự điền, rồi gợi ý.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GboardTopStrip(
    panelMode: KeyboardPanelMode,
    showToolbarTools: Boolean,
    featurePrefs: GboardFeaturePrefs,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    isSensitiveField: Boolean,
    showAiControls: Boolean,
    swipeDeleteCount: Int,
    freshClipboardChip: String?,
    freshClipboardSmartChips: List<ClipboardSmartChip> = emptyList(),
    freshClipboardIsImage: Boolean,
    canUndo: Boolean,
    canRedo: Boolean = false,
    undoHistoryEntries: List<Pair<String, String>> = emptyList(),
    lastDeletedWordUndo: String?,
    smartComposeChip: String? = null,
    inlineSuggestionViews: List<View> = emptyList(),
    suggestions: List<GboardSuggestionSlot>,
    isFetchingAi: Boolean,
    voiceState: VoiceInputState,
    onToggleToolsGrid: () -> Unit,
    onInvokeTool: (GboardToolId) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onBlockSuggestion: (String) -> Unit,
    onPasteFreshClipboard: () -> Unit,
    onPasteSmartClipboardPayload: ((String) -> Unit)? = null,
    onDismissFreshClipboard: (() -> Unit)? = null,
    onUndo: () -> Unit,
    onRedo: () -> Unit = {},
    onRestoreUndoEntry: (String) -> Unit = {},
    onQuickAiFix: () -> Unit = {},
    onVoiceToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    var pendingBlockSuggestion by remember { mutableStateOf<String?>(null) }
    var showUndoHistoryMenu by remember { mutableStateOf(false) }
    var showClipboardDismissMenu by remember { mutableStateOf(false) }

    val isPanelOpen = panelMode != KeyboardPanelMode.NONE
    val pinnedTools = remember(featurePrefs.pinnedToolbarTools, showAiControls) {
        featurePrefs.pinnedToolbarTools
            .mapNotNull { runCatching { GboardToolId.valueOf(it) }.getOrNull() }
            .filter { showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE) }
            .take(4)
            .ifEmpty {
                listOf(
                    GboardToolId.CLIPBOARD,
                    GboardToolId.TEXT_EDIT,
                    GboardToolId.ONE_HANDED,
                    GboardToolId.FLOATING
                )
            }
    }

    val stripModifier = Modifier
        .fillMaxWidth()
        .height(44.dp)
        .padding(horizontal = 1.dp)
        .testTag("gboard_top_strip")

    Row(
        modifier = stripModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Left: [⊞] / [←]
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(onClick = onToggleToolsGrid)
                .testTag("gboard_tools_grid_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPanelOpen) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Widgets,
                contentDescription = if (isPanelOpen) "Quay lại bàn phím" else "Bảng công cụ",
                tint = tokens.ink2,
                modifier = Modifier.size(22.dp)
            )
        }

        // Center area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            when {
                swipeDeleteCount > 0 -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorContainer,
                        modifier = Modifier.height(34.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Thả tay để xóa $swipeDeleteCount từ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onErrorContainer
                            )
                        }
                    }
                }

                pendingBlockSuggestion != null -> {
                    val wordToBlock = pendingBlockSuggestion!!
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("gboard_block_suggestion_confirm")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ẩn \"$wordToBlock\"?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    onBlockSuggestion(wordToBlock)
                                    pendingBlockSuggestion = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.error
                            ) {
                                Text(
                                    text = "Xóa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onError,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { pendingBlockSuggestion = null },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surface.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = "Hủy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }


                (!freshClipboardChip.isNullOrBlank() || freshClipboardSmartChips.isNotEmpty()) &&
                    featurePrefs.clipboardHistoryEnabled -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (freshClipboardSmartChips.size > 1 && !freshClipboardIsImage && onPasteSmartClipboardPayload != null) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                freshClipboardSmartChips.take(4).forEachIndexed { idx, chip ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.key,
                                        modifier = Modifier
                                            .height(32.dp)
                                            .widthIn(max = 176.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .combinedClickable(
                                                onClick = { onPasteSmartClipboardPayload(chip.pastePayload) },
                                                onLongClick = {
                                                    if (onDismissFreshClipboard != null) {
                                                        showClipboardDismissMenu = true
                                                    }
                                                }
                                            )
                                            .testTag("gboard_smart_clip_chip_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = chip.chipLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val label = freshClipboardSmartChips.firstOrNull()?.chipLabel
                                ?: freshClipboardChip.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.key,
                                modifier = Modifier
                                    .widthIn(min = 128.dp, max = 248.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = {
                                            val smartPayload = freshClipboardSmartChips.firstOrNull()?.pastePayload
                                            if (!freshClipboardIsImage && smartPayload != null && onPasteSmartClipboardPayload != null) {
                                                onPasteSmartClipboardPayload(smartPayload)
                                            } else {
                                                onPasteFreshClipboard()
                                            }
                                        },
                                        onLongClick = {
                                            if (onDismissFreshClipboard != null) {
                                                showClipboardDismissMenu = true
                                            }
                                        }
                                    )
                                    .testTag("gboard_fresh_clipboard_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (freshClipboardIsImage) Icons.Outlined.Image else Icons.Outlined.ContentPaste,
                                        contentDescription = "Dán từ bảng nhớ (nhấn giữ để ẩn)",
                                        tint = colors.onSecondaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (onDismissFreshClipboard != null) {
                            DropdownMenu(
                                expanded = showClipboardDismissMenu,
                                onDismissRequest = { showClipboardDismissMenu = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Ẩn gợi ý bảng nhớ",
                                            color = colors.error
                                        )
                                    },
                                    onClick = {
                                        showClipboardDismissMenu = false
                                        onDismissFreshClipboard()
                                    }
                                )
                            }
                        }
                    }
                }

                inlineSuggestionViews.isNotEmpty() && panelMode == KeyboardPanelMode.NONE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .horizontalScroll(rememberScrollState())
                            .testTag("gboard_inline_autofill_strip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        inlineSuggestionViews.forEachIndexed { idx, view ->
                            AndroidView(
                                factory = {
                                    (view.parent as? ViewGroup)?.removeView(view)
                                    view
                                },
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("inline_autofill_chip_$idx")
                            )
                        }
                    }
                }

                showToolbarTools || (suggestions.isEmpty() && smartComposeChip.isNullOrBlank()) -> {
                    // 4 Pinned Gboard Tools evenly distributed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pinnedTools.forEach { tool ->
                            val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) tokens.fnKey else Color.Transparent)
                                    .combinedClickable(onClick = { onInvokeTool(tool) })
                                    .testTag("pinned_tool_${tool.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon(),
                                    contentDescription = tool.label,
                                    tint = if (isActive) tokens.ink else tokens.ink2,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Authentic 3-Column Gboard Suggestion Strip + optional Smart Compose / 1-tap AI Fix
                    val effectiveSlots = remember(suggestions, smartComposeChip) {
                        val base = suggestions.toMutableList()
                        if (!smartComposeChip.isNullOrBlank() && base.none { it.text == smartComposeChip }) {
                            base.add(GboardSuggestionSlot(smartComposeChip, isAi = true))
                        }
                        base
                    }
                    val orderedThree = remember(effectiveSlots) {
                        when (effectiveSlots.size) {
                            0 -> listOf(null, null, null)
                            1 -> listOf(null, effectiveSlots[0], null)
                            2 -> if (effectiveSlots[1].isRaw) {
                                listOf(null, effectiveSlots[0], effectiveSlots[1])
                            } else {
                                listOf(effectiveSlots[1], effectiveSlots[0], null)
                            }
                            else -> listOf(effectiveSlots[1], effectiveSlots[0], effectiveSlots[2])
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick 1-tap AI "Sửa ngay" chip when AI is enabled and user is typing
                        if (showAiControls && !isSensitiveField && !incognitoMode && orderedThree[0] == null && orderedThree[2] == null) {
                            Surface(
                                onClick = onQuickAiFix,
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.key,
                                modifier = Modifier
                                    .height(32.dp)
                                    .padding(end = 4.dp)
                                    .testTag("gboard_quick_ai_fix_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoFixHigh,
                                        contentDescription = "Sửa nhanh AI",
                                        tint = colors.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Sửa ngay",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        orderedThree.forEachIndexed { idx, slot ->
                            val isCenter = idx == 1
                            val isSmartCompose = slot != null && slot.text == smartComposeChip
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (slot != null) {
                                            Modifier.combinedClickable(
                                                onClick = { onSuggestionClick(slot.text) },
                                                onLongClick = { pendingBlockSuggestion = slot.text }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slot != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (slot.isSpellFix) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        } else if (slot.isAi) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.text,
                                            fontSize = keySp(16f),
                                            fontStyle = if (isSmartCompose) FontStyle.Italic else FontStyle.Normal,
                                            fontWeight = if (isCenter || slot.isSpellFix || slot.isShortcut) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = when {
                                                isCenter || slot.isSpellFix || slot.isShortcut -> tokens.ink
                                                else -> tokens.ink2
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else if (idx == 2 && isFetchingAi && !isSensitiveField) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.6.dp,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Undo (+ long-press Edit History Log + companion Redo) OR Voice Mic button
        if (!lastDeletedWordUndo.isNullOrBlank() || (canUndo && !featurePrefs.voiceButtonEnabled) || canRedo) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canUndo || !lastDeletedWordUndo.isNullOrBlank()) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = onUndo,
                                    onLongClick = {
                                        if (undoHistoryEntries.isNotEmpty()) {
                                            showUndoHistoryMenu = true
                                        }
                                    }
                                )
                                .testTag("gboard_undo_quick_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Hoàn tác (nhấn giữ để xem lịch sử)",
                                tint = tokens.ink2,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showUndoHistoryMenu,
                            onDismissRequest = { showUndoHistoryMenu = false }
                        ) {
                            undoHistoryEntries.take(8).forEach { (label, snapshot) ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "$label: \"${snapshot.take(26)}\"",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        showUndoHistoryMenu = false
                                        onRestoreUndoEntry(snapshot)
                                    }
                                )
                            }
                        }
                    }
                }
                if (canRedo) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .combinedClickable(onClick = onRedo)
                            .testTag("gboard_redo_quick_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Redo,
                            contentDescription = "Làm lại",
                            tint = tokens.ink2,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else if (featurePrefs.voiceButtonEnabled) {
            val isListening = voiceState is VoiceInputState.Listening
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isListening) colors.errorContainer else Color.Transparent)
                    .combinedClickable(onClick = onVoiceToggle)
                    .testTag("gboard_voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.MicNone,
                    contentDescription = if (isListening) "Dừng nhập giọng nói" else "Nhập bằng giọng nói",
                    tint = if (isListening) colors.error else tokens.ink2,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Optional Gboard Emoji Fast-Access Bar right above the QWERTY keys (when user enables it).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EmojiFastAccessBar(
    recentEmojis: List<String>,
    onEmojiClick: (String) -> Unit
) {
    val emojis = remember(recentEmojis) { recentEmojis.take(10) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = { onEmojiClick(emoji) }),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
        }
    }
}

/**
 * Authentic Gboard 2025/2026 M3 Expressive 2-Column Pill-Container Tools Drawer:
 * - Header with [✕ Close] and [✎ Chỉnh sửa / ✓ Xong] mode to pin/unpin the 4 top-bar slots.
 * - Full-pill cards with crisp contrast using tokens.ink.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GboardToolsGridDrawer(
    featurePrefs: GboardFeaturePrefs,
    panelMode: KeyboardPanelMode,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    showAiControls: Boolean,
    onInvokeTool: (GboardToolId) -> Unit,
    onTogglePinTool: (GboardToolId) -> Unit,
    onClose: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    var editPinMode by remember { mutableStateOf(false) }

    val availableTools = remember(showAiControls) {
        GboardToolId.entries.filter {
            showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(266.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("gboard_tools_grid_drawer"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (editPinMode) {
                    "Ghim lên thanh trên (${featurePrefs.pinnedToolbarTools.size}/4)"
                } else {
                    "Công cụ nhanh (${featurePrefs.pinnedToolbarTools.size}/4)"
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (editPinMode) colors.primary else colors.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = { editPinMode = !editPinMode },
                shape = RoundedCornerShape(16.dp),
                color = if (editPinMode) colors.primary else colors.primaryContainer.copy(alpha = 0.78f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tools_grid_edit_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (editPinMode) Icons.Outlined.Check else Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = if (editPinMode) colors.onPrimary else colors.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (editPinMode) "Xong" else "Chỉnh sửa",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (editPinMode) colors.onPrimary else colors.onPrimaryContainer
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(availableTools, key = { it.name }) { tool ->
                val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                val isPinned = tool.name in featurePrefs.pinnedToolbarTools

                val containerBg = if (isActive) tokens.ink else tokens.key
                val contentTint = if (isActive) colors.surface else tokens.ink

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerBg,
                    border = if (isPinned && editPinMode) BorderStroke(1.5.dp, tokens.ink) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {
                                if (editPinMode) onTogglePinTool(tool) else onInvokeTool(tool)
                            },
                            onLongClick = { onTogglePinTool(tool) }
                        )
                        .testTag("tool_grid_${tool.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = tool.icon(),
                            contentDescription = tool.label,
                            tint = contentTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 13.sp,
                            color = contentTint,
                            fontWeight = if (isActive || isPinned) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = "Đã ghim lên thanh trên",
                                tint = contentTint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isToolActive(
    tool: GboardToolId,
    panelMode: KeyboardPanelMode,
    featurePrefs: GboardFeaturePrefs,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean
): Boolean = when (tool) {
    GboardToolId.CLIPBOARD -> panelMode == KeyboardPanelMode.CLIPBOARD
    GboardToolId.TRANSLATE -> panelMode == KeyboardPanelMode.TRANSLATE
    GboardToolId.AI_ASSIST -> panelMode == KeyboardPanelMode.AI
    GboardToolId.TEXT_EDIT -> panelMode == KeyboardPanelMode.TEXT_EDIT
    GboardToolId.OCR_SCAN -> panelMode == KeyboardPanelMode.OCR_CAMERA
    GboardToolId.ONE_HANDED -> oneHandedMode != OneHandedMode.NONE
    GboardToolId.FLOATING -> featurePrefs.floatingKeyboardMode
    GboardToolId.SPLIT -> featurePrefs.splitKeyboardMode
    GboardToolId.RESIZE -> panelMode == KeyboardPanelMode.RESIZE
    GboardToolId.NUMPAD -> panelMode == KeyboardPanelMode.NUMPAD
    GboardToolId.HANDWRITING -> panelMode == KeyboardPanelMode.HANDWRITING
    GboardToolId.QUICK_SHORTCUTS -> panelMode == KeyboardPanelMode.QUICK_SHORTCUTS
    GboardToolId.INCOGNITO -> incognitoMode
    else -> false
}
