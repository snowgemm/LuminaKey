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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignLanguage
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerticalSplit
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
import com.example.data.TopStripStyle
import com.example.engine.MorseCodeEngine
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState

internal data class GboardSuggestionSlot(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false
)

internal fun GboardToolId.icon(): ImageVector = when (this) {
    GboardToolId.CLIPBOARD -> Icons.Rounded.ContentPaste
    GboardToolId.TRANSLATE -> Icons.Rounded.Translate
    GboardToolId.AI_ASSIST -> Icons.Rounded.AutoAwesome
    GboardToolId.TEXT_EDIT -> Icons.Rounded.OpenWith
    GboardToolId.OCR_SCAN -> Icons.Rounded.DocumentScanner
    GboardToolId.ASL_SIGN -> Icons.Rounded.SignLanguage
    GboardToolId.UNDO -> Icons.AutoMirrored.Rounded.Undo
    GboardToolId.REDO -> Icons.AutoMirrored.Rounded.Redo
    GboardToolId.ONE_HANDED -> Icons.Rounded.StayCurrentPortrait
    GboardToolId.FLOATING -> Icons.Rounded.PictureInPictureAlt
    GboardToolId.SPLIT -> Icons.Rounded.VerticalSplit
    GboardToolId.RESIZE -> Icons.Rounded.Height
    GboardToolId.NUMPAD -> Icons.Rounded.Dialpad
    GboardToolId.HANDWRITING -> Icons.Rounded.Draw
    GboardToolId.QUICK_SHORTCUTS -> Icons.AutoMirrored.Rounded.Shortcut
    GboardToolId.INCOGNITO -> Icons.Rounded.Shield
    GboardToolId.SETTINGS -> Icons.Rounded.Settings
}

/**
 * Authentic 44dp Gboard M3 Expressive Top Strip:
 * - Left: [⊞ Tools Grid] (or [← Back] when a drawer/grid is open)
 * - Center:
 *   • Multi-word swipe-delete warning banner (red pill)
 *   • OR Visual trash confirmation banner when long-pressing a suggestion
 *   • OR Live Morse buffer preview chip
 *   • OR Android 11+ Inline Autofill suggestion chips (OTP / Passwords / Passkeys)
 *   • OR Smart OTP/Link/Image clipboard chip
 *   • OR 3-column hairline suggestion strip (+ Smart Compose continuation & 1-tap AI "Sửa ngay" pill)
 *   • OR 4 pinned Gboard toolbar tools
 * - Right: [Undo (long-press → Edit History)] + companion [Redo] OR [Mic / Stop]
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
    morseBuffer: String = "",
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
    val glass = LocalLiquidGlass.current
    var pendingBlockSuggestion by remember { mutableStateOf<String?>(null) }
    var showUndoHistoryMenu by remember { mutableStateOf(false) }
    var showClipboardDismissMenu by remember { mutableStateOf(false) }

    val topStripStyle = remember(featurePrefs.topStripStyle) {
        TopStripStyle.fromRaw(featurePrefs.topStripStyle)
    }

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

    val stripShape = RoundedCornerShape(22.dp)
    val stripModifier = Modifier
        .fillMaxWidth()
        .height(44.dp)
        .padding(horizontal = 4.dp)
        .then(
            when (topStripStyle) {
                TopStripStyle.PILL -> Modifier
                    .clip(stripShape)
                    .background(glass.keySurface.copy(alpha = 0.62f))
                TopStripStyle.GLASS -> Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.glassSurface.copy(alpha = 0.45f))
                TopStripStyle.CLEAN -> Modifier
            }
        )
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
                .background(if (isPanelOpen) colors.primaryContainer.copy(alpha = 0.7f) else Color.Transparent)
                .combinedClickable(onClick = onToggleToolsGrid)
                .testTag("gboard_tools_grid_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPanelOpen) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.GridView,
                contentDescription = if (isPanelOpen) "Quay lại bàn phím" else "Bảng công cụ Gboard",
                tint = if (isPanelOpen) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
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
                        shape = RoundedCornerShape(18.dp),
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
                        shape = RoundedCornerShape(18.dp),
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
                                imageVector = Icons.Rounded.DeleteOutline,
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

                morseBuffer.isNotEmpty() -> {
                    val decoded = MorseCodeEngine.decode(morseBuffer)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = MorseCodeEngine.formatVisual(morseBuffer),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer
                            )
                            if (decoded != null) {
                                Text(
                                    text = "→ $decoded",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.primary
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
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.secondaryContainer.copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .widthIn(max = 176.dp)
                                            .clip(RoundedCornerShape(18.dp))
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
                                shape = RoundedCornerShape(18.dp),
                                color = colors.secondaryContainer.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .widthIn(min = 128.dp, max = 248.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(18.dp))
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
                                        imageVector = if (freshClipboardIsImage) Icons.Rounded.Image else Icons.Rounded.ContentPaste,
                                        contentDescription = "Dán từ Clipboard (nhấn giữ để ẩn)",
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
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "Ẩn gợi ý Clipboard",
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
                                    .background(if (isActive) colors.primaryContainer else Color.Transparent)
                                    .combinedClickable(onClick = { onInvokeTool(tool) })
                                    .testTag("pinned_tool_${tool.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon(),
                                    contentDescription = tool.label,
                                    tint = when {
                                        tool == GboardToolId.INCOGNITO && isActive -> ShieldEmerald
                                        isActive -> colors.primary
                                        else -> colors.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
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
                            2 -> listOf(effectiveSlots[1], effectiveSlots[0], null)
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
                                shape = RoundedCornerShape(14.dp),
                                color = colors.primaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .height(30.dp)
                                    .padding(end = 4.dp)
                                    .testTag("gboard_quick_ai_fix_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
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
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(colors.outlineVariant.copy(alpha = 0.45f))
                                )
                            }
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
                                                imageVector = Icons.Rounded.AutoFixHigh,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        } else if (slot.isAi) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = if (isSmartCompose) FontStyle.Italic else FontStyle.Normal,
                                            fontWeight = if (isCenter || slot.isSpellFix || slot.isShortcut) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = when {
                                                slot.isSpellFix || slot.isShortcut || isSmartCompose -> colors.primary
                                                isCenter -> colors.onSurface
                                                else -> colors.onSurfaceVariant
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
                                .background(colors.primaryContainer.copy(alpha = 0.65f))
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
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Hoàn tác (nhấn giữ để xem lịch sử)",
                                tint = colors.primary,
                                modifier = Modifier.size(19.dp)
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
                                            imageVector = Icons.Rounded.History,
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
                            .background(colors.secondaryContainer.copy(alpha = 0.65f))
                            .combinedClickable(onClick = onRedo)
                            .testTag("gboard_redo_quick_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Làm lại",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(19.dp)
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
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Dừng nhập giọng nói" else "Nhập bằng giọng nói",
                    tint = if (isListening) colors.error else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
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
 * - Full-pill cards with crisp contrast using glass.keyActionContent.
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
    val glass = LocalLiquidGlass.current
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
                        imageVector = if (editPinMode) Icons.Rounded.Check else Icons.Rounded.Edit,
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

                val containerBg = when {
                    tool == GboardToolId.INCOGNITO && isActive -> ShieldEmerald.copy(alpha = 0.22f)
                    isActive -> colors.primaryContainer
                    editPinMode && isPinned -> colors.secondaryContainer
                    else -> glass.keyActionSurface
                }
                val contentTint = when {
                    tool == GboardToolId.INCOGNITO && isActive -> ShieldEmerald
                    isActive -> colors.onPrimaryContainer
                    editPinMode && isPinned -> colors.onSecondaryContainer
                    else -> glass.keyActionContent
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = containerBg,
                    border = if (isPinned && editPinMode) {
                        BorderStroke(1.2.dp, colors.primary)
                    } else {
                        BorderStroke(0.8.dp, glass.specularBorderTop)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(24.dp))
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
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Đã ghim lên thanh trên",
                                tint = colors.primary,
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
    GboardToolId.ASL_SIGN -> panelMode == KeyboardPanelMode.ASL_CAMERA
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
