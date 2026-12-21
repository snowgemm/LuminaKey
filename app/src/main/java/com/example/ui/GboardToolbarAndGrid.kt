package com.example.ui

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
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.OneHandedMode
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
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
 * Authentic 44dp Gboard Top Strip:
 * - Left: [⊞ Tools Grid] (or [← Back] when a drawer/grid is open)
 * - Center:
 *   • Multi-word swipe-delete warning banner (red pill)
 *   • OR Smart OTP/Link/Image clipboard chip
 *   • OR 3-column hairline suggestion strip (centered bold primary/autocorrect, long-press to remove)
 *   • OR 4 pinned Gboard toolbar tools (customizable!)
 * - Right: [Mic / Stop] or [Undo]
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
    freshClipboardIsImage: Boolean,
    canUndo: Boolean,
    lastDeletedWordUndo: String?,
    suggestions: List<GboardSuggestionSlot>,
    isFetchingAi: Boolean,
    voiceState: VoiceInputState,
    onToggleToolsGrid: () -> Unit,
    onInvokeTool: (GboardToolId) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onBlockSuggestion: (String) -> Unit,
    onPasteFreshClipboard: () -> Unit,
    onUndo: () -> Unit,
    onVoiceToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 4.dp)
            .testTag("gboard_top_strip"),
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

                !freshClipboardChip.isNullOrBlank() && featurePrefs.clipboardHistoryEnabled -> {
                    Surface(
                        onClick = onPasteFreshClipboard,
                        shape = RoundedCornerShape(18.dp),
                        color = colors.secondaryContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("gboard_fresh_clipboard_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (freshClipboardIsImage) Icons.Rounded.Image else Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = freshClipboardChip,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                showToolbarTools || suggestions.isEmpty() -> {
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
                    // Authentic 3-Column Gboard Suggestion Strip with subtle vertical hairlines
                    // Slot 0 (primary/autocorrect) is placed in the CENTER slot just like Gboard!
                    val orderedThree = remember(suggestions) {
                        when (suggestions.size) {
                            1 -> listOf(null, suggestions[0], null)
                            2 -> listOf(suggestions[1], suggestions[0], null)
                            else -> listOf(suggestions[1], suggestions[0], suggestions[2])
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .then(
                                        if (slot != null) {
                                            Modifier.combinedClickable(
                                                onClick = { onSuggestionClick(slot.text) },
                                                onLongClick = { onBlockSuggestion(slot.text) }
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
                                            fontWeight = if (isCenter || slot.isSpellFix || slot.isShortcut) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = when {
                                                slot.isSpellFix || slot.isShortcut -> colors.primary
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

        // Right: Undo pill (if recent delete/undo available) OR Voice Mic button
        if (!lastDeletedWordUndo.isNullOrBlank() || (canUndo && !featurePrefs.voiceButtonEnabled)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer.copy(alpha = 0.65f))
                    .combinedClickable(onClick = onUndo)
                    .testTag("gboard_undo_quick_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hoàn tác",
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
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
 * Authentic Gboard 2×4 (scrollable) Tools Grid Drawer with circular tonal icon badges
 * and 1-tap or long-press Pin/Unpin to customize the 4 top-bar slots.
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
    onTogglePinTool: (GboardToolId) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    val availableTools = remember(showAiControls) {
        GboardToolId.entries.filter {
            showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("gboard_tools_grid_drawer"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Nhấn để mở • Nhấn giữ biểu tượng để ghim lên thanh trên (${featurePrefs.pinnedToolbarTools.size}/4)",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(availableTools, key = { it.name }) { tool ->
                val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                val isPinned = tool.name in featurePrefs.pinnedToolbarTools

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onInvokeTool(tool) },
                            onLongClick = { onTogglePinTool(tool) }
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("tool_grid_${tool.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        tool == GboardToolId.INCOGNITO && isActive -> ShieldEmerald.copy(alpha = 0.22f)
                                        isActive -> colors.primaryContainer
                                        else -> glass.keyActionSurface
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tool.icon(),
                                contentDescription = tool.label,
                                tint = when {
                                    tool == GboardToolId.INCOGNITO && isActive -> ShieldEmerald
                                    isActive -> colors.primary
                                    else -> colors.onPrimaryContainer
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (isPinned) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(colors.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Đã ghim",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = tool.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = if (isActive) colors.primary else colors.onSurface,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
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
