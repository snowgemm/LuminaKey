package com.example.ui

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClipboardItem
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.OneHandedMode
import com.example.ui.components.PanelHeader
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.viewmodel.KeyboardPanelMode

/** Thứ tự hiện ra: việc hay làm ở hai hàng đầu, còn lại cuộn xuống. */
private val TOOL_ORDER = listOf(
    GboardToolId.CLIPBOARD, GboardToolId.TRANSLATE, GboardToolId.AI_ASSIST, GboardToolId.OCR_SCAN,
    GboardToolId.HANDWRITING, GboardToolId.TEXT_EDIT, GboardToolId.ONE_HANDED, GboardToolId.SETTINGS
).let { first -> first + GboardToolId.entries.filter { it !in first } }

/** Bảng công cụ: mục vừa chép, rồi bốn cột nút. Nhấn giữ hoặc bấm "Sắp xếp" để ghim tối đa bốn nút lên thanh trên. */
@Composable
internal fun ToolsPanel(
    featurePrefs: GboardFeaturePrefs,
    panelMode: KeyboardPanelMode,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    showAiControls: Boolean,
    lastCopied: ClipboardItem?,
    onPasteCopied: (ClipboardItem) -> Unit,
    onInvokeTool: (GboardToolId) -> Unit,
    onTogglePinTool: (GboardToolId) -> Unit,
    onClose: () -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val tools = remember(showAiControls) {
        TOOL_ORDER.filter { showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE) }
    }

    Column(Modifier.fillMaxSize().testTag("gboard_tools_grid_drawer")) {
        if (landscape) PanelHeader("Công cụ", onClose)
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (landscape) 8 else 4),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (lastCopied != null && !editing && !landscape) {
                item(span = { GridItemSpan(maxLineSpan) }) { CopiedCard(lastCopied) { onPasteCopied(lastCopied) } }
            }
            if (editing) {
                item(span = { GridItemSpan(maxLineSpan) }) { PinHint(featurePrefs.pinnedToolbarTools.size) { editing = false } }
            }
            items(tools, key = { it.name }) { tool ->
                ToolButton(
                    tool = tool,
                    active = if (editing) tool.name in featurePrefs.pinnedToolbarTools
                    else isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode),
                    pinned = editing && tool.name in featurePrefs.pinnedToolbarTools,
                    onClick = { if (editing) onTogglePinTool(tool) else onInvokeTool(tool) },
                    onLongClick = { onTogglePinTool(tool) }
                )
            }
            if (!editing) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SecondaryButton("Sắp xếp thanh công cụ", { editing = true }, Modifier.testTag("tools_grid_edit_toggle"))
                }
            }
        }
    }
}

@Composable
private fun CopiedCard(item: ClipboardItem, onPaste: () -> Unit) {
    val tokens = LocalLumina.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.key)
            .clickable(onClickLabel = "Dán", role = Role.Button, onClick = onPaste)
            .testTag("tools_last_copied")
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(18.dp))
            Text("Vừa chép", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.ink)
        }
        Text(
            if (item.isImage) item.text.ifBlank { "Ảnh, chạm để dán" } else item.text,
            style = MaterialTheme.typography.bodyMedium, color = tokens.ink, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PinHint(count: Int, onDone: () -> Unit) {
    val tokens = LocalLumina.current
    Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Chạm để ghim lên thanh trên, đang ghim $count/4",
            style = MaterialTheme.typography.bodySmall, color = tokens.ink, modifier = Modifier.weight(1f)
        )
        PrimaryButton("Xong", onDone, Modifier.testTag("tools_grid_edit_toggle"))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolButton(tool: GboardToolId, active: Boolean, pinned: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val tokens = LocalLumina.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val rest = if (active) tokens.ink else tokens.key
    val fill by animateColorAsState(if (pressed && !active) tokens.pressed(rest) else rest, tween(if (pressed) 40 else 140), label = "tool")
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(interaction, indication = null, role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .testTag("tool_grid_${tool.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(58.dp).background(fill, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            Icon(
                if (pinned) Icons.Outlined.PushPin else tool.icon(),
                contentDescription = null,
                tint = if (active) tokens.bed else tokens.ink,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            tool.label, style = MaterialTheme.typography.labelMedium, fontSize = keySp(13f),
            color = tokens.ink, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun isToolActive(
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
    GboardToolId.NUMPAD -> panelMode == KeyboardPanelMode.NUMPAD
    GboardToolId.HANDWRITING -> panelMode == KeyboardPanelMode.HANDWRITING
    GboardToolId.QUICK_SHORTCUTS -> panelMode == KeyboardPanelMode.QUICK_SHORTCUTS
    GboardToolId.ONE_HANDED -> oneHandedMode != OneHandedMode.NONE
    GboardToolId.FLOATING -> featurePrefs.floatingKeyboardMode
    GboardToolId.SPLIT -> featurePrefs.splitKeyboardMode
    GboardToolId.RESIZE -> panelMode == KeyboardPanelMode.RESIZE
    GboardToolId.INCOGNITO -> incognitoMode
    else -> false
}
