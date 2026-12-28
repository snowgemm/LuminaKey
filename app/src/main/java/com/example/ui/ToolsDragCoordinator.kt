package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.GboardToolId
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class ToolDragSource {
    TOOLS_GRID,
    TOP_STRIP
}

/**
 * Shared coordinator for fast press-and-hold (220ms) drag-and-drop between
 * ToolsPanel (grid) and TopStrip (pinned bar).
 */
@Stable
internal class ToolsDragCoordinator {
    var draggingTool by mutableStateOf<GboardToolId?>(null)
        private set
    var dragSource by mutableStateOf(ToolDragSource.TOOLS_GRID)
        private set
    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set
    var hoveredStripSlot by mutableStateOf<Int?>(null)
        private set
    var hoveredGridTool by mutableStateOf<GboardToolId?>(null)
        private set
    var isHoveringUnpinZone by mutableStateOf(false)
        private set

    private var stripBoundsInRoot: Rect = Rect.Zero
    private var gridBoundsInRoot: Rect = Rect.Zero
    private val stripSlotBounds = mutableMapOf<Int, Rect>()
    private val gridTileBounds = mutableMapOf<GboardToolId, Rect>()

    val isDragging: Boolean
        get() = draggingTool != null

    fun registerStripBounds(rect: Rect) {
        stripBoundsInRoot = rect
    }

    fun registerStripSlotBounds(index: Int, rect: Rect) {
        stripSlotBounds[index] = rect
    }

    fun clearStripSlotBounds() {
        stripSlotBounds.clear()
    }

    fun registerGridBounds(rect: Rect) {
        gridBoundsInRoot = rect
    }

    fun registerGridTileBounds(tool: GboardToolId, rect: Rect) {
        gridTileBounds[tool] = rect
    }

    fun startDrag(tool: GboardToolId, source: ToolDragSource, rootPoint: Offset) {
        draggingTool = tool
        dragSource = source
        pointerInRoot = rootPoint
        updateHoverTargets(rootPoint)
    }

    fun updateDrag(rootPoint: Offset) {
        if (draggingTool == null) return
        pointerInRoot = rootPoint
        updateHoverTargets(rootPoint)
    }

    fun cancelDrag() {
        draggingTool = null
        hoveredStripSlot = null
        hoveredGridTool = null
        isHoveringUnpinZone = false
    }

    private fun updateHoverTargets(point: Offset) {
        val activeTool = draggingTool ?: return
        val expandedStrip = if (stripBoundsInRoot != Rect.Zero) {
            stripBoundsInRoot.inflate(24f)
        } else {
            Rect.Zero
        }
        if (expandedStrip != Rect.Zero && expandedStrip.contains(point)) {
            hoveredGridTool = null
            isHoveringUnpinZone = false
            hoveredStripSlot = findNearestStripSlot(point.x)
            return
        }

        hoveredStripSlot = null
        if (dragSource == ToolDragSource.TOP_STRIP &&
            gridBoundsInRoot != Rect.Zero &&
            gridBoundsInRoot.contains(point)
        ) {
            isHoveringUnpinZone = true
            hoveredGridTool = null
            return
        }

        isHoveringUnpinZone = false
        hoveredGridTool = gridTileBounds.entries
            .firstOrNull { (tool, rect) -> tool != activeTool && rect.contains(point) }
            ?.key
    }

    private fun findNearestStripSlot(x: Float): Int {
        if (stripSlotBounds.isEmpty()) return 0
        return stripSlotBounds.entries
            .minByOrNull { (_, rect) -> abs(rect.center.x - x) }
            ?.key ?: 0
    }

    /**
     * Resolves the drop action and returns updated (pinnedTools, orderedTools) if changed, or null.
     */
    fun finishDrop(
        currentPinned: List<GboardToolId>,
        currentOrder: List<GboardToolId>
    ): Pair<List<GboardToolId>, List<GboardToolId>>? {
        val tool = draggingTool ?: return null
        val source = dragSource
        val targetSlot = hoveredStripSlot
        val targetGridTool = hoveredGridTool
        val unpin = isHoveringUnpinZone
        cancelDrag()
        return resolveDrop(
            tool = tool,
            source = source,
            targetStripSlot = targetSlot,
            targetGridTool = targetGridTool,
            unpinToGrid = unpin,
            currentPinned = currentPinned,
            currentOrder = currentOrder
        )
    }

    companion object {
        const val HOLD_MS = 220L
        const val MAX_PINNED = 4

        fun resolveDrop(
            tool: GboardToolId,
            source: ToolDragSource,
            targetStripSlot: Int?,
            targetGridTool: GboardToolId?,
            unpinToGrid: Boolean,
            currentPinned: List<GboardToolId>,
            currentOrder: List<GboardToolId>
        ): Pair<List<GboardToolId>, List<GboardToolId>>? {
            val basePinned = currentPinned.distinct().take(MAX_PINNED).toMutableList()
            val baseOrder = (currentOrder + GboardToolId.entries).distinct().toMutableList()

            // 1. Dropped onto TopStrip -> pin/insert or reorder at target slot
            if (targetStripSlot != null) {
                val existingIdx = basePinned.indexOf(tool)
                if (existingIdx >= 0) {
                    basePinned.removeAt(existingIdx)
                    val insertAt = targetStripSlot.coerceIn(0, basePinned.size)
                    basePinned.add(insertAt, tool)
                } else {
                    val insertAt = targetStripSlot.coerceIn(0, basePinned.size)
                    if (basePinned.size >= MAX_PINNED) {
                        val replaceIdx = targetStripSlot.coerceIn(0, MAX_PINNED - 1)
                        basePinned[replaceIdx] = tool
                    } else {
                        basePinned.add(insertAt, tool)
                    }
                }
                return if (basePinned != currentPinned) basePinned to baseOrder else null
            }

            // 2. Dragged from TopStrip down into ToolsPanel -> unpin (keep at least 1 pinned tool)
            if (source == ToolDragSource.TOP_STRIP && unpinToGrid) {
                if (basePinned.size > 1 && basePinned.remove(tool)) {
                    return basePinned to baseOrder
                }
                return null
            }

            // 3. Reordered inside ToolsPanel grid
            if (source == ToolDragSource.TOOLS_GRID && targetGridTool != null && targetGridTool != tool) {
                val fromIdx = baseOrder.indexOf(tool)
                val toIdx = baseOrder.indexOf(targetGridTool)
                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                    baseOrder.removeAt(fromIdx)
                    baseOrder.add(toIdx, tool)
                    return basePinned to baseOrder
                }
            }

            return null
        }
    }
}

/** Floating dragged tool preview chip that tracks finger movement above both TopStrip and ToolsPanel. */
@Composable
internal fun ToolsDragFloatingChip(
    coordinator: ToolsDragCoordinator,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    modifier: Modifier = Modifier
) {
    val tool = coordinator.draggingTool ?: return
    val tokens = LocalLumina.current
    val density = LocalDensity.current
    val chipWidthPx = with(density) { 68.dp.toPx() }
    val chipHeightPx = with(density) { 68.dp.toPx() }
    val liftPx = with(density) { 26.dp.toPx() }
    val xPx = (coordinator.pointerInRoot.x - containerLeftInRoot - chipWidthPx / 2f).roundToInt()
    val yPx = (coordinator.pointerInRoot.y - containerTopInRoot - chipHeightPx / 2f - liftPx).roundToInt()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tokens.accent,
        border = BorderStroke(1.5.dp, tokens.onAccent.copy(alpha = 0.25f)),
        shadowElevation = if (tokens.lite) 0.dp else 10.dp,
        modifier = modifier
            .zIndex(98f)
            .offset { IntOffset(xPx, yPx) }
            .size(68.dp)
            .testTag("tools_drag_floating_chip")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = tool.icon(),
                contentDescription = tool.label,
                tint = tokens.onAccent,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = keySp(10f),
                fontWeight = FontWeight.SemiBold,
                color = tokens.onAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
