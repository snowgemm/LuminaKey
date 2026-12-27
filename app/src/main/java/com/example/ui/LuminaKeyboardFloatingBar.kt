package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.UnfoldMore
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs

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
            .heightIn(min = 48.dp)
            .background(
                if (isNearBottomDock) colors.primaryContainer.copy(alpha = 0.72f)
                else Color.Transparent
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onFloatingDragEnd() },
                        onDragCancel = { onFloatingDragEnd() }
                    ) { change, dragAmount ->
                        change.consume()
                        onFloatingWidthDelta(-dragAmount.x)
                    }
                }
                .testTag("floating_resize_left"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.UnfoldMore,
                contentDescription = "Kéo góc trái để đổi chiều rộng",
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(90f)
            )
        }

        Surface(
            onClick = onToggleFloating,
            shape = RoundedCornerShape(12.dp),
            color = colors.primaryContainer.copy(alpha = 0.78f),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("floating_dock_back_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dock,
                    contentDescription = "Ghim lại đáy màn hình",
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isNearBottomDock) "Thả để ghim" else "Ghim đáy",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer
                )
            }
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
                    .width(56.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isNearBottomDock) colors.primary
                        else colors.onSurfaceVariant.copy(alpha = 0.55f)
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onFloatingDragEnd() },
                        onDragCancel = { onFloatingDragEnd() }
                    ) { change, dragAmount ->
                        change.consume()
                        onFloatingWidthDelta(dragAmount.x)
                    }
                }
                .testTag("floating_resize_grip"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.UnfoldMore,
                contentDescription = "Kéo để đổi độ rộng phím nổi",
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(90f)
            )
        }
    }
}
