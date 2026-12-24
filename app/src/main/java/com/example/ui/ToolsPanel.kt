package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.OneHandedMode
import com.example.ui.components.PanelHeader
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.KeyboardPanelMode

/** Bảng công cụ: bốn cột. Nhấn giữ hoặc bấm "Sắp xếp" để ghim tối đa bốn nút lên thanh trên. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ToolsPanel(
    featurePrefs: GboardFeaturePrefs,
    panelMode: KeyboardPanelMode,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    showAiControls: Boolean,
    onInvokeTool: (GboardToolId) -> Unit,
    onTogglePinTool: (GboardToolId) -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalLumina.current
    var editing by remember { mutableStateOf(false) }
    val tools = remember(showAiControls) {
        GboardToolId.entries.filter {
            showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE)
        }
    }

    Column(Modifier.fillMaxSize().testTag("gboard_tools_grid_drawer")) {
        PanelHeader(
            if (editing) "Ghim ${featurePrefs.pinnedToolbarTools.size}/4" else "Công cụ",
            onClose
        ) {
            TextButton(onClick = { editing = !editing }, modifier = Modifier.testTag("tools_grid_edit_toggle")) {
                Text(if (editing) "Xong" else "Sắp xếp", color = tokens.ink2)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tools, key = { it.name }) { tool ->
                val active = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                val pinned = tool.name in featurePrefs.pinnedToolbarTools
                val content = if (active) tokens.bed else tokens.ink
                val shape = RoundedCornerShape(12.dp)
                Surface(
                    shape = shape,
                    color = if (active) tokens.ink else tokens.key,
                    border = if (pinned && editing) BorderStroke(2.dp, tokens.ink) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(shape)
                        .combinedClickable(
                            onClick = { if (editing) onTogglePinTool(tool) else onInvokeTool(tool) },
                            onLongClick = { onTogglePinTool(tool) }
                        )
                        .testTag("tool_grid_${tool.name.lowercase()}")
                ) {
                    Column(
                        Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            if (editing && pinned) Icons.Outlined.PushPin else tool.icon(),
                            contentDescription = null,
                            tint = content,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            tool.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = content,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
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
