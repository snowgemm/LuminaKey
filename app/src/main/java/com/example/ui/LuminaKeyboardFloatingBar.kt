package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Thanh kéo tối giản cho bàn phím nổi:
 * - Trái: [∨] gắn lại cạnh dưới
 * - Giữa: thanh kéo di chuyển mượt theo tọa độ cửa sổ thực (localToWindow)
 * - Phải: nút [⤢] bật/tắt khung chỉnh cỡ 4 góc (tận dụng ô 48dp sẵn có) + nút đặt lại cỡ chuẩn khi đang chỉnh
 */
@Composable
internal fun LuminaKeyboardFloatingBar(
    isNearBottomDock: Boolean,
    resizeModeActive: Boolean = false,
    onToggleFloating: () -> Unit,
    onToggleResizeMode: () -> Unit = {},
    onResetFloatingSize: () -> Unit = {},
    onFloatingDragDelta: (Float, Float) -> Unit,
    @Suppress("UNUSED_PARAMETER") onFloatingWidthDelta: (Float) -> Unit,
    onFloatingDragEnd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var dragBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val curDragDelta by rememberUpdatedState(onFloatingDragDelta)
    val curDragEnd by rememberUpdatedState(onFloatingDragEnd)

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
                        var lastWindowPos = dragBarCoords?.takeIf { it.isAttached }?.localToWindow(down.position)
                        var dragged = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val curWin = dragBarCoords?.takeIf { it.isAttached }?.localToWindow(change.position)
                                if (curWin != null && lastWindowPos != null) {
                                    val dx = curWin.x - lastWindowPos.x
                                    val dy = curWin.y - lastWindowPos.y
                                    if (abs(dx) > 0.25f || abs(dy) > 0.25f) {
                                        dragged = true
                                        change.consume()
                                        curDragDelta(dx, dy)
                                        lastWindowPos = curWin
                                    }
                                } else if (curWin != null) {
                                    lastWindowPos = curWin
                                }
                            }
                        } finally {
                            if (dragged) curDragEnd()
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

        AnimatedVisibility(
            visible = resizeModeActive,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(140))
        ) {
            IconButton(
                onClick = onResetFloatingSize,
                modifier = Modifier.testTag("floating_reset_size_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = "Đặt lại kích thước mặc định",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        IconButton(
            onClick = onToggleResizeMode,
            modifier = Modifier.testTag("floating_resize_toggle_button")
        ) {
            Icon(
                imageVector = if (resizeModeActive) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                contentDescription = if (resizeModeActive) "Ẩn khung chỉnh cỡ" else "Chỉnh cỡ bàn phím nổi",
                tint = if (resizeModeActive) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * 4 cung cong phát sáng ở 4 góc bàn phím nổi (╭ ╮ ╰ ╯):
 * - Ẩn hoàn toàn khi đang nghỉ hoặc đang gõ (`alpha = 0f`), không làm rối khung bàn phím.
 * - Chỉ hiện mượt khi chạm/kéo trực tiếp vào vùng góc ẩn hoặc khi người dùng bật nút chỉnh cỡ [⤢].
 * - Dùng tọa độ cửa sổ thực (`localToWindow`) để kéo góc trái/trên mượt tuyệt đối, neo chặt góc đối diện.
 * - Tự ẩn sau ~1.5 giây thả tay hoặc ngay khi gõ phím.
 */
@Composable
internal fun BoxScope.FloatingCornerResizeHandles(
    resizeModeActive: Boolean,
    dimmedWhileTyping: Boolean,
    onDismissResizeMode: () -> Unit = {},
    onCornerResize: (dxPx: Float, dyPx: Float, anchorRight: Boolean, anchorBottom: Boolean) -> Unit,
    onResizeEnd: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var activeCorner by remember { mutableStateOf<String?>(null) }

    // Immediately hide resize chrome when user starts typing
    LaunchedEffect(dimmedWhileTyping) {
        if (dimmedWhileTyping && activeCorner == null && resizeModeActive) {
            onDismissResizeMode()
        }
    }

    // Auto-fade resize handles back to 0f ~1.6s after releasing drag if resize mode was left on
    LaunchedEffect(resizeModeActive, activeCorner) {
        if (resizeModeActive && activeCorner == null) {
            delay(2800L)
            onDismissResizeMode()
        }
    }

    val handlesVisible = activeCorner != null || (resizeModeActive && !dimmedWhileTyping)
    val restAlpha by animateFloatAsState(
        targetValue = if (handlesVisible) 0.95f else 0f,
        animationSpec = tween(160),
        label = "floating_corner_alpha"
    )

    if (restAlpha > 0.01f) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .alpha(restAlpha)
                .border(
                    width = 1.5.dp,
                    color = accent.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(24.dp)
                )
        )
    }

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
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val curDragStart by rememberUpdatedState(onDragStart)
    val curDrag by rememberUpdatedState(onDrag)
    val curDragEnd by rememberUpdatedState(onDragEnd)

    Box(
        modifier = Modifier
            .align(alignment)
            .size(36.dp)
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(tag) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var lastWin = handleCoords?.takeIf { it.isAttached }?.localToWindow(down.position)
                    var started = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val curWin = handleCoords?.takeIf { it.isAttached }?.localToWindow(change.position)
                            if (curWin != null && lastWin != null) {
                                val dx = curWin.x - lastWin.x
                                val dy = curWin.y - lastWin.y
                                if (!started && (abs(dx) > 2f || abs(dy) > 2f)) {
                                    started = true
                                    curDragStart()
                                }
                                if (started && (abs(dx) > 0.25f || abs(dy) > 0.25f)) {
                                    change.consume()
                                    curDrag(dx, dy)
                                    lastWin = curWin
                                }
                            } else if (curWin != null) {
                                lastWin = curWin
                            }
                        }
                    } finally {
                        if (started) curDragEnd()
                    }
                }
            }
            .testTag(tag)
    ) {
        if (alpha > 0.01f) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(alpha)
            ) {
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
}
