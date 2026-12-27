package com.example.ui

import com.example.data.isToolHidden
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BackHand
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.keySp
import com.example.ui.theme.photoTextStyle
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState

private enum class TopStripCenterMode {
    SWIPE_DELETE,
    BLOCK_CONFIRM,
    FRESH_CLIPBOARD,
    INLINE_AUTOFILL,
    PINNED_TOOLS,
    SUGGESTIONS
}

@androidx.compose.runtime.Immutable
internal data class SuggestionSlot(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false,
    val isRaw: Boolean = false
)

internal fun GboardToolId.icon(): ImageVector = when (this) {
    GboardToolId.CLIPBOARD -> Icons.Outlined.ContentPaste
    GboardToolId.TRANSLATE -> Icons.Outlined.Translate
    GboardToolId.AI_ASSIST -> Icons.Outlined.EditNote
    GboardToolId.TEXT_EDIT -> Icons.Outlined.OpenWith
    GboardToolId.OCR_SCAN -> Icons.Outlined.DocumentScanner
    GboardToolId.UNDO -> Icons.AutoMirrored.Outlined.Undo
    GboardToolId.REDO -> Icons.AutoMirrored.Outlined.Redo
    GboardToolId.ONE_HANDED -> Icons.Outlined.BackHand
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
 * Thanh trên cao 54 dp: nút công cụ bên trái, gợi ý hoặc công cụ đã ghim ở giữa, mic hoặc hoàn tác bên phải.
 * Ở giữa lần lượt ưu tiên: báo số từ sắp xóa, xác nhận ẩn gợi ý, nội dung vừa sao chép, tự điền, rồi gợi ý.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TopStrip(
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
    suggestions: List<SuggestionSlot>,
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
    onVoiceToggle: () -> Unit,
    heightDp: Float = 54f,
    slotCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val menu = LocalImeOverlayMenuController.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    var pendingBlockSuggestion by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(panelMode, suggestions) {
        val pending = pendingBlockSuggestion
        if (pending != null && (panelMode != KeyboardPanelMode.NONE || suggestions.none { it.text == pending })) {
            pendingBlockSuggestion = null
        }
    }

    val isPanelOpen = panelMode != KeyboardPanelMode.NONE
    val pinnedTools = remember(featurePrefs.pinnedToolbarTools, featurePrefs.keys.hiddenTools, showAiControls) {
        featurePrefs.pinnedToolbarTools
            .mapNotNull { runCatching { GboardToolId.valueOf(it) }.getOrNull() }
            .filterNot { featurePrefs.isToolHidden(it) }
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

    val stripModifier = modifier
        .fillMaxWidth()
        .height(heightDp.dp)
        .background(tokens.strip)
        .padding(horizontal = 5.dp)
        .testTag("gboard_top_strip")

    Row(
        modifier = stripModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Left: [⊞] / [←]
        Box(
            modifier = Modifier
                .width(48.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .combinedClickable(onClick = onToggleToolsGrid)
                .testTag("gboard_tools_grid_button"),
            contentAlignment = Alignment.Center
        ) {
            StripDisc(
                icon = if (isPanelOpen) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Apps,
                contentDescription = if (isPanelOpen) "Quay lại bàn phím" else "Bảng công cụ",
                size = heightDp
            )
        }

        // Center area — chỉ crossfade khi đổi chế độ (4 công cụ <-> gợi ý <-> bảng nhớ), không nhấp nháy khi đổi từ.
        val centerMode = when {
            swipeDeleteCount > 0 -> TopStripCenterMode.SWIPE_DELETE
            pendingBlockSuggestion != null -> TopStripCenterMode.BLOCK_CONFIRM
            (!freshClipboardChip.isNullOrBlank() || freshClipboardSmartChips.isNotEmpty()) &&
                featurePrefs.clipboardHistoryEnabled -> TopStripCenterMode.FRESH_CLIPBOARD
            inlineSuggestionViews.isNotEmpty() && panelMode == KeyboardPanelMode.NONE -> TopStripCenterMode.INLINE_AUTOFILL
            showToolbarTools || (suggestions.isEmpty() && smartComposeChip.isNullOrBlank()) -> TopStripCenterMode.PINNED_TOOLS
            else -> TopStripCenterMode.SUGGESTIONS
        }
        AnimatedContent(
            targetState = centerMode,
            transitionSpec = { LuminaMotion.imeStripTransform(reduce) },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "top_strip_center_mode"
        ) { mode ->
            when (mode) {
                TopStripCenterMode.SWIPE_DELETE -> {
                    Surface(
                        shape = CircleShape,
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

                TopStripCenterMode.BLOCK_CONFIRM -> {
                    val wordToBlock = pendingBlockSuggestion.orEmpty()
                    Box(Modifier.fillMaxSize().testTag("gboard_block_suggestion_confirm"), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(36.dp).background(colors.errorContainer, CircleShape))
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                modifier = Modifier.padding(start = 4.dp).weight(1f)
                            )
                            TouchTarget(
                                onClick = {
                                    onBlockSuggestion(wordToBlock)
                                    pendingBlockSuggestion = null
                                },
                                visual = Modifier.background(colors.error)
                            ) {
                                Text(
                                    text = "Xóa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onError,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            TouchTarget(
                                onClick = { pendingBlockSuggestion = null },
                                visual = Modifier.background(colors.surface.copy(alpha = 0.72f))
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


                TopStripCenterMode.FRESH_CLIPBOARD -> {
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
                                    TouchTarget(
                                        onClick = { onPasteSmartClipboardPayload(chip.pastePayload) },
                                        onLongClick = {
                                                    val dismiss = onDismissFreshClipboard
                                                    if (dismiss != null) {
                                                        menu?.show(
                                                            ImeOverlayMenuRequest(
                                                                "Bảng nhớ",
                                                                listOf(
                                                                    ImeOverlayMenuItem("Ẩn gợi ý bảng nhớ", icon = Icons.Outlined.DeleteOutline, isDestructive = true) { dismiss() }
                                                                )
                                                            )
                                                        )
                                                    }
                                                },
                                        modifier = Modifier.testTag("gboard_smart_clip_chip_$idx"),
                                        visual = Modifier.height(32.dp).widthIn(max = 176.dp).background(tokens.key)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = chip.chipLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.ink,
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
                            TouchTarget(
                                    onClick = {
                                            val smartPayload = freshClipboardSmartChips.firstOrNull()?.pastePayload
                                            if (!freshClipboardIsImage && smartPayload != null && onPasteSmartClipboardPayload != null) {
                                                onPasteSmartClipboardPayload(smartPayload)
                                            } else {
                                                onPasteFreshClipboard()
                                            }
                                        },
                                    onLongClick = {
                                            val dismiss = onDismissFreshClipboard
                                            if (dismiss != null) {
                                                menu?.show(
                                                    ImeOverlayMenuRequest(
                                                        "Bảng nhớ",
                                                        listOf(
                                                            ImeOverlayMenuItem("Ẩn gợi ý bảng nhớ", icon = Icons.Outlined.DeleteOutline, isDestructive = true) { dismiss() }
                                                        )
                                                    )
                                                )
                                            }
                                        },
                                    modifier = Modifier.testTag("gboard_fresh_clipboard_chip"),
                                    visual = Modifier.widthIn(max = 220.dp).height(34.dp).background(tokens.key)
                                ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (freshClipboardIsImage) Icons.Outlined.Image else Icons.Outlined.ContentPaste,
                                        contentDescription = "Dán từ bảng nhớ (nhấn giữ để ẩn)",
                                        tint = tokens.ink,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = tokens.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                TopStripCenterMode.INLINE_AUTOFILL -> {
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

                TopStripCenterMode.PINNED_TOOLS -> {
                    // 4 Pinned Tools evenly distributed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pinnedTools.forEach { tool ->
                            val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                            val toolBg by animateColorAsState(
                                targetValue = if (isActive) tokens.round else Color.Transparent,
                                animationSpec = LuminaMotion.colorSpec(reduce, 110),
                                label = "pinned_tool_bg"
                            )
                            TouchTarget(
                                onClick = { onInvokeTool(tool) },
                                modifier = Modifier.testTag("pinned_tool_${tool.name.lowercase()}"),
                                visual = Modifier.size(44.dp).background(toolBg)
                            ) {
                                Icon(
                                    imageVector = tool.icon(),
                                    contentDescription = tool.label,
                                    tint = tokens.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                TopStripCenterMode.SUGGESTIONS -> {
                    // Authentic 3-Column Suggestion Strip + optional Smart Compose / 1-tap AI Fix
                    val effectiveSlots = remember(suggestions, smartComposeChip) {
                        val base = suggestions.toMutableList()
                        if (!smartComposeChip.isNullOrBlank() && base.none { it.text == smartComposeChip }) {
                            base.add(SuggestionSlot(smartComposeChip, isAi = true))
                        }
                        base
                    }
                    val orderedThree = remember(effectiveSlots, slotCount) {
                        if (slotCount > 3 && effectiveSlots.size > 3) spreadFromCenter(effectiveSlots.take(slotCount)) else when (effectiveSlots.size) {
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
                            TouchTarget(
                                onClick = onQuickAiFix,
                                modifier = Modifier.padding(end = 4.dp).testTag("gboard_quick_ai_fix_chip"),
                                visual = Modifier.height(32.dp).background(tokens.key)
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
                                        color = tokens.ink
                                    )
                                }
                            }
                        }
                        orderedThree.forEachIndexed { idx, slot ->
                            if (idx > 0 && slot != null && orderedThree[idx - 1] != null) {
                                Box(Modifier.width(1.dp).height(20.dp).background(tokens.ink.copy(alpha = 0.25f)))
                            }
                            val isCenter = if (orderedThree.size > 3) slot === effectiveSlots.first() else idx == 1
                            val isSmartCompose = slot != null && slot.text == smartComposeChip
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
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
                                    .padding(horizontal = if (orderedThree.size > 3) 3.dp else 6.dp),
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
                                            style = photoTextStyle(),
                                            fontSize = keySp(if (orderedThree.size > 3) 14.5f else 16f),
                                            fontStyle = if (isSmartCompose) FontStyle.Italic else FontStyle.Normal,
                                            fontWeight = if (isCenter || slot.isSpellFix || slot.isShortcut) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Medium
                                            },
                                            color = tokens.ink,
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
                    TouchTarget(
                            onClick = onUndo,
                            onLongClick = {
                                        if (undoHistoryEntries.isNotEmpty()) {
                                            menu?.show(
                                                ImeOverlayMenuRequest(
                                                    "Hoàn tác về",
                                                    undoHistoryEntries.take(8).map { (label, snapshot) ->
                                                        ImeOverlayMenuItem(label, subtitle = snapshot.take(40), icon = Icons.Outlined.History) { onRestoreUndoEntry(snapshot) }
                                                    }
                                                )
                                            )
                                        }
                                    },
                            modifier = Modifier.testTag("gboard_undo_quick_button"),
                            visual = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Hoàn tác (nhấn giữ để xem lịch sử)",
                                tint = tokens.ink,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                }
                if (canRedo) {
                    TouchTarget(
                            onClick = onRedo,
                            modifier = Modifier.testTag("gboard_redo_quick_button"),
                            visual = Modifier.size(38.dp)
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
                    .width(48.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .combinedClickable(onClick = onVoiceToggle)
                    .testTag("gboard_voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                StripDisc(
                    icon = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = if (isListening) "Dừng nhập giọng nói" else "Nhập bằng giọng nói",
                    size = heightDp,
                    fill = if (isListening) colors.errorContainer else tokens.round,
                    tint = if (isListening) colors.onErrorContainer else tokens.ink
                )
            }
        }
    }
}

/** Gợi ý tốt nhất nằm giữa, các gợi ý sau lần lượt sang trái rồi phải; phím gốc luôn ngoài cùng bên phải. */
internal fun spreadFromCenter(slots: List<SuggestionSlot>): List<SuggestionSlot> {
    val raw = slots.lastOrNull()?.takeIf { it.isRaw }
    val rest = if (raw != null) slots.dropLast(1) else slots
    val left = rest.filterIndexed { i, _ -> i % 2 == 1 }.reversed()
    val right = rest.filterIndexed { i, _ -> i % 2 == 0 }
    return left + right + listOfNotNull(raw)
}

/** Nút tròn 38 dp ở hai đầu thanh gợi ý. */
@Composable
private fun StripDisc(
    icon: ImageVector,
    contentDescription: String,
    size: Float,
    fill: Color = LocalLumina.current.round,
    tint: Color = LocalLumina.current.ink
) {
    val reduce = LocalReduceMotion.current
    val animatedFill by animateColorAsState(
        targetValue = fill,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "strip_disc_fill"
    )
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "strip_disc_tint"
    )
    Box(
        Modifier.size(if (size < 48f) 32.dp else 38.dp).background(animatedFill, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = animatedTint, modifier = Modifier.size(if (size < 48f) 18.dp else 20.dp))
    }
}

/**
 * Optional Emoji Fast-Access Bar right above the QWERTY keys (when user enables it).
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
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = { onEmojiClick(emoji) }),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
        }
    }
}
