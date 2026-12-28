package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.isToolHidden
import com.example.data.orderedTools
import com.example.ui.components.PanelHeader
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.viewmodel.KeyboardPanelMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Symmetrical 4-column Quick Tools panel:
 * - Fast 220ms press-and-hold on any tile to drag UP onto the TopStrip (pin/insert)
 *   or drag across the grid to reorder tools.
 * - Dragging a pinned icon DOWN from TopStrip into this panel unpins it cleanly.
 */
@Composable
internal fun ToolsPanel(
    low: Boolean,
    featurePrefs: GboardFeaturePrefs,
    panelMode: KeyboardPanelMode,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    showAiControls: Boolean,
    lastCopied: ClipboardItem?,
    toolsDrag: ToolsDragCoordinator? = null,
    onPasteCopied: (ClipboardItem) -> Unit,
    onInvokeTool: (GboardToolId) -> Unit,
    onTogglePinTool: (GboardToolId) -> Unit,
    onUpdateToolbarLayout: (List<GboardToolId>, List<GboardToolId>) -> Unit = { _, _ -> },
    onDragHaptic: () -> Unit = {},
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val allOrdered = remember(featurePrefs.keys) { featurePrefs.orderedTools() }
    val pinnedList = remember(featurePrefs.pinnedToolbarTools, featurePrefs.keys.hiddenTools, showAiControls) {
        featurePrefs.pinnedToolbarTools
            .mapNotNull { runCatching { GboardToolId.valueOf(it) }.getOrNull() }
            .filterNot { featurePrefs.isToolHidden(it) }
            .filter { showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE) }
            .take(4)
    }
    val tools = remember(allOrdered, showAiControls, featurePrefs.keys.hiddenTools) {
        allOrdered
            .filterNot { featurePrefs.isToolHidden(it) }
            .filter { showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE) }
    }
    val unpinHighlight = toolsDrag?.isHoveringUnpinZone == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                toolsDrag?.registerGridBounds(coords.boundsInRoot())
            }
            .then(
                if (unpinHighlight) {
                    Modifier.border(1.5.dp, colors.primary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                } else {
                    Modifier
                }
            )
            .testTag("gboard_tools_grid_drawer")
    ) {
        if (low) PanelHeader("Công cụ", onClose)
        if (!low) {
            Text(
                text = when {
                    unpinHighlight -> "Thả tay ở đây để gỡ khỏi thanh trên"
                    toolsDrag?.isDragging == true -> "Kéo lên thanh trên để ghim hoặc thả vào ô để đổi chỗ"
                    else -> "Giữ nhanh rồi kéo lên thanh trên để ghim hoặc đổi chỗ"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (unpinHighlight || toolsDrag?.isDragging == true) colors.primary else tokens.ink2,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (low) 8 else 4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (lastCopied != null && !low) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CopiedCard(lastCopied) { onPasteCopied(lastCopied) }
                }
            }
            items(tools, key = { it.name }) { tool ->
                val isPinned = tool in pinnedList
                val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, incognitoMode)
                ToolGridTile(
                    tool = tool,
                    active = isActive,
                    isPinned = isPinned,
                    toolsDrag = toolsDrag,
                    currentPinned = pinnedList,
                    currentOrder = allOrdered,
                    onInvoke = { onInvokeTool(tool) },
                    onTogglePinFallback = { onTogglePinTool(tool) },
                    onUpdateToolbarLayout = onUpdateToolbarLayout,
                    onDragHaptic = onDragHaptic
                )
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
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.key)
            .clickable(onClickLabel = "Dán", role = Role.Button, onClick = onPaste)
            .testTag("tools_last_copied")
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(16.dp))
            Text("Vừa chép", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.ink)
        }
        Text(
            if (item.isImage) item.text.ifBlank { "Ảnh, chạm để dán" } else item.text,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToolGridTile(
    tool: GboardToolId,
    active: Boolean,
    isPinned: Boolean,
    toolsDrag: ToolsDragCoordinator?,
    currentPinned: List<GboardToolId>,
    currentOrder: List<GboardToolId>,
    onInvoke: () -> Unit,
    onTogglePinFallback: () -> Unit,
    onUpdateToolbarLayout: (List<GboardToolId>, List<GboardToolId>) -> Unit,
    onDragHaptic: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val cancelSlopPx = with(density) { 12.dp.toPx() }
    val touchResetEpoch = LocalTouchResetEpoch.current

    val latestPinned by rememberUpdatedState(currentPinned)
    val latestOrder by rememberUpdatedState(currentOrder)
    val latestInvoke by rememberUpdatedState(onInvoke)
    val latestTogglePin by rememberUpdatedState(onTogglePinFallback)
    val latestUpdateLayout by rememberUpdatedState(onUpdateToolbarLayout)
    val latestHaptic by rememberUpdatedState(onDragHaptic)

    var pressed by remember { mutableStateOf(false) }
    var tileOrigin by remember { mutableStateOf(Offset.Zero) }
    val isBeingDragged = toolsDrag?.draggingTool == tool && toolsDrag.dragSource == ToolDragSource.TOOLS_GRID
    val isDropTarget = toolsDrag?.hoveredGridTool == tool

    val rest = if (active) tokens.ink else tokens.key
    val fill by animateColorAsState(
        targetValue = when {
            isDropTarget -> colors.primaryContainer
            pressed && !active -> tokens.pressed(rest)
            else -> rest
        },
        animationSpec = tween(if (pressed) 30 else 120),
        label = "tool_tile_fill"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                tileOrigin = coords.positionInRoot()
                toolsDrag?.registerGridTileBounds(tool, coords.boundsInRoot())
            }
            .alpha(if (isBeingDragged) 0.30f else 1f)
            .testTag("tool_grid_${tool.name.lowercase()}")
            .pointerInput(tool, toolsDrag, touchResetEpoch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    pressed = true
                    var dragStarted = false
                    var movedBeforeHold = false
                    val holdJob = scope.launch {
                        delay(ToolsDragCoordinator.HOLD_MS)
                        if (!movedBeforeHold) {
                            dragStarted = true
                            latestHaptic()
                            if (toolsDrag != null) {
                                toolsDrag.startDrag(
                                    tool = tool,
                                    source = ToolDragSource.TOOLS_GRID,
                                    rootPoint = tileOrigin + startPos
                                )
                            } else {
                                latestTogglePin()
                            }
                        }
                    }
                    var releasedUp = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                releasedUp = true
                                break
                            }
                            if (!dragStarted) {
                                if ((change.position - startPos).getDistance() > cancelSlopPx) {
                                    movedBeforeHold = true
                                    pressed = false
                                    holdJob.cancel()
                                    // Let LazyVerticalGrid scroll freely
                                    break
                                }
                            } else if (toolsDrag != null) {
                                change.consume()
                                toolsDrag.updateDrag(tileOrigin + change.position)
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        pressed = false
                        if (dragStarted && toolsDrag != null) {
                            val updated = if (releasedUp) {
                                toolsDrag.finishDrop(latestPinned, latestOrder)
                            } else {
                                toolsDrag.cancelDrag()
                                null
                            }
                            if (updated != null) {
                                latestHaptic()
                                latestUpdateLayout(updated.first, updated.second)
                            }
                        } else if (releasedUp && !movedBeforeHold && !dragStarted) {
                            latestInvoke()
                        }
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(fill)
                .then(
                    if (isDropTarget) {
                        Modifier.border(1.5.dp, colors.primary, RoundedCornerShape(20.dp))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tool.icon(),
                contentDescription = tool.label,
                tint = when {
                    isDropTarget -> colors.onPrimaryContainer
                    active -> tokens.bed
                    else -> tokens.ink
                },
                modifier = Modifier.size(23.dp)
            )
            if (isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (active) tokens.bed.copy(alpha = 0.25f) else colors.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Đã ghim lên thanh trên",
                        tint = if (active) tokens.bed else colors.primary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }
        Text(
            text = tool.label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = keySp(12.5f),
            color = tokens.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
