package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Thanh kéo tối giản chuẩn Gboard cho bàn phím nổi:
 * chỉ gồm nút [∨] (ghim lại cạnh dưới) và thanh kéo trung tâm (———).
 */
@Composable
internal fun LuminaKeyboardFloatingBar(
    isNearBottomDock: Boolean,
    onToggleFloating: () -> Unit,
    onFloatingDragDelta: (Float, Float) -> Unit,
    onFloatingWidthDelta: (Float) -> Unit,
    onFloatingDragEnd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var dragBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(
                if (isNearBottomDock) colors.primary.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleFloating,
            modifier = Modifier.testTag("floating_dock_back_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Gắn lại bàn phím vào cạnh dưới",
                tint = if (isNearBottomDock) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .onGloballyPositioned { dragBarCoords = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastWindowPos = dragBarCoords?.localToWindow(down.position)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val curWin = dragBarCoords?.localToWindow(change.position)
                                if (curWin != null && lastWindowPos != null) {
                                    val dx = curWin.x - lastWindowPos.x
                                    val dy = curWin.y - lastWindowPos.y
                                    if (abs(dx) > 0.25f || abs(dy) > 0.25f) {
                                        change.consume()
                                        onFloatingDragDelta(dx, dy)
                                        lastWindowPos = curWin
                                    }
                                } else if (curWin != null) {
                                    lastWindowPos = curWin
                                }
                            }
                        } finally {
                            onFloatingDragEnd()
                        }
                    }
                }
                .testTag("floating_drag_bar"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNearBottomDock) colors.primary
                        else colors.onSurfaceVariant.copy(alpha = 0.58f)
                    )
            )
        }

        // Cân đối thị giác cho thanh kéo nằm đúng chính giữa
        Spacer(modifier = Modifier.width(48.dp))
    }
}

/**
 * 4 cung cong phát sáng ở 4 góc bàn phím nổi (╭ ╮ ╰ ╯) cho phép kéo 2 chiều rộng + cao
 * với góc đối diện neo cố định, tự làm mờ khi đang gõ chữ.
 */
@Composable
internal fun BoxScope.FloatingCornerResizeHandles(
    dimmedWhileTyping: Boolean,
    onCornerResize: (dxPx: Float, dyPx: Float, anchorRight: Boolean, anchorBottom: Boolean) -> Unit,
    onResizeEnd: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var activeCorner by remember { mutableStateOf<String?>(null) }
    val restAlpha by animateFloatAsState(
        targetValue = when {
            activeCorner != null -> 1f
            dimmedWhileTyping -> 0.16f
            else -> 0.72f
        },
        animationSpec = tween(180),
        label = "floating_corner_alpha"
    )

    CornerArcHandle(
        tag = "floating_corner_tl",
        alignment = Alignment.TopStart,
        startAngle = 180f,
        color = accent,
        alpha = if (activeCorner == "tl") 1f else restAlpha,
        onDragStart = { activeCorner = "tl" },
        onDrag = { dx, dy -> onCornerResize(dx, dy, true, true) },
        onDragEnd = {
            activeCorner = null
            onResizeEnd()
        }
    )
    CornerArcHandle(
        tag = "floating_corner_tr",
        alignment = Alignment.TopEnd,
        startAngle = 270f,
        color = accent,
        alpha = if (activeCorner == "tr") 1f else restAlpha,
        onDragStart = { activeCorner = "tr" },
        onDrag = { dx, dy -> onCornerResize(dx, dy, false, true) },
        onDragEnd = {
            activeCorner = null
            onResizeEnd()
        }
    )
    CornerArcHandle(
        tag = "floating_corner_bl",
        alignment = Alignment.BottomStart,
        startAngle = 90f,
        color = accent,
        alpha = if (activeCorner == "bl") 1f else restAlpha,
        onDragStart = { activeCorner = "bl" },
        onDrag = { dx, dy -> onCornerResize(dx, dy, true, false) },
        onDragEnd = {
            activeCorner = null
            onResizeEnd()
        }
    )
    CornerArcHandle(
        tag = "floating_corner_br",
        alignment = Alignment.BottomEnd,
        startAngle = 0f,
        color = accent,
        alpha = if (activeCorner == "br") 1f else restAlpha,
        onDragStart = { activeCorner = "br" },
        onDrag = { dx, dy -> onCornerResize(dx, dy, false, false) },
        onDragEnd = {
            activeCorner = null
            onResizeEnd()
        }
    )
}

@Composable
private fun BoxScope.CornerArcHandle(
    tag: String,
    alignment: Alignment,
    startAngle: Float,
    color: Color,
    alpha: Float,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(alignment)
            .size(34.dp)
            .alpha(alpha)
            .pointerInput(tag) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                ) { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
            .testTag(tag)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 3.5.dp.toPx()
            val pad = 4.dp.toPx()
            val arcDiameter = (size.minDimension - pad * 2f).coerceAtLeast(8f)
            val topLeft = when (startAngle) {
                180f -> Offset(pad, pad)
                270f -> Offset(size.width - pad - arcDiameter, pad)
                90f -> Offset(pad, size.height - pad - arcDiameter)
                else -> Offset(size.width - pad - arcDiameter, size.height - pad - arcDiameter)
            }
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}
