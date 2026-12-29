package com.example.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.LastPage
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.FirstPage
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.PanelHeader
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.TextEditAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Bảng Con trỏ 4 chiều + Trackpad trượt theo vận tốc + đổi kiểu chữ tiếng Việt (Aa) + bọc ngoặc ("…").
 */
@Composable
internal fun TextEditingPanel(
    isSelectionActive: Boolean,
    keyHeight: Dp,
    cornerRadius: Dp,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onAction: (TextEditAction) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val tileShape = RoundedCornerShape(cornerRadius)
    val tokens = LocalLumina.current
    val overlayMenu = LocalImeOverlayMenuController.current
    val density = LocalDensity.current
    val currentAction by rememberUpdatedState(onAction)
    val stepPx = with(density) { 18.dp.toPx() }
    val fastWordPx = with(density) { 42.dp.toPx() }

    Column(Modifier.fillMaxSize().testTag("gboard_text_edit_panel")) {
        PanelHeader("Con trỏ", onClose) {
            IconButton(
                onClick = { onAction(TextEditAction.CYCLE_CASE) },
                modifier = Modifier.testTag("text_edit_case_button")
            ) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.ink
                )
            }
            IconButton(
                onClick = {
                    overlayMenu?.show(
                        ImeOverlayMenuRequest(
                            title = "Bọc nhanh ký tự",
                            items = listOf(
                                ImeOverlayMenuItem(
                                    label = "Bọc ngoặc kép  \"…\"",
                                    onClick = { onAction(TextEditAction.WRAP_QUOTES) }
                                ),
                                ImeOverlayMenuItem(
                                    label = "Bọc ngoặc tròn  (…)",
                                    onClick = { onAction(TextEditAction.WRAP_PARENS) }
                                ),
                                ImeOverlayMenuItem(
                                    label = "Bọc ngoặc vuông  […]",
                                    onClick = { onAction(TextEditAction.WRAP_BRACKETS) }
                                ),
                                ImeOverlayMenuItem(
                                    label = "Bọc mã nguồn  `…`",
                                    onClick = { onAction(TextEditAction.WRAP_BACKTICKS) }
                                )
                            )
                        )
                    ) ?: onAction(TextEditAction.WRAP_QUOTES)
                },
                modifier = Modifier.testTag("text_edit_wrap_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatQuote,
                    contentDescription = "Bọc ngoặc nhanh",
                    tint = tokens.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("text_edit_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = "Hoàn tác",
                    tint = if (canUndo) tokens.ink else tokens.ink2.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier.testTag("text_edit_redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Redo,
                    contentDescription = "Làm lại",
                    tint = if (canRedo) tokens.ink else tokens.ink2.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
        ) {
            val rowH = (maxHeight - 12.dp) / 3
            val sideH = (maxHeight - 18.dp) / 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Vùng Trackpad + D-pad 4 chiều: chạm bấm từng bước hoặc kéo trượt mượt (kéo nhanh nhảy theo từ!)
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .pointerInput(stepPx, fastWordPx) {
                            var accX = 0f
                            var accY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accX = 0f
                                    accY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accX += dragAmount.x
                                    accY += dragAmount.y
                                    if (abs(dragAmount.x) >= fastWordPx) {
                                        currentAction(
                                            if (dragAmount.x > 0f) TextEditAction.WORD_RIGHT else TextEditAction.WORD_LEFT
                                        )
                                        accX = 0f
                                    } else {
                                        while (abs(accX) >= stepPx) {
                                            currentAction(
                                                if (accX > 0f) TextEditAction.RIGHT else TextEditAction.LEFT
                                            )
                                            accX += if (accX > 0f) -stepPx else stepPx
                                        }
                                    }
                                    while (abs(accY) >= stepPx * 1.4f) {
                                        currentAction(
                                            if (accY > 0f) TextEditAction.DOWN else TextEditAction.UP
                                        )
                                        accY += if (accY > 0f) -(stepPx * 1.4f) else (stepPx * 1.4f)
                                    }
                                }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditPanelKey(
                                icon = Icons.Outlined.FirstPage,
                                label = "Đầu",
                                height = rowH,
                                shape = tileShape,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.HOME) }
                            )
                            EditPanelKey(
                                icon = Icons.Outlined.KeyboardArrowUp,
                                label = null,
                                height = rowH,
                                shape = tileShape,
                                elevated = true,
                                holdToRepeat = true,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.UP) }
                            )
                            EditPanelKey(
                                icon = Icons.AutoMirrored.Outlined.LastPage,
                                label = "Cuối",
                                height = rowH,
                                shape = tileShape,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.END) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditPanelKey(
                                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                label = null,
                                height = rowH,
                                shape = tileShape,
                                elevated = true,
                                holdToRepeat = true,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.LEFT) }
                            )
                            EditPanelKey(
                                icon = null,
                                label = if (isSelectionActive) "Đang chọn" else "Chọn",
                                height = rowH,
                                shape = tileShape,
                                highlighted = isSelectionActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("text_edit_select_toggle"),
                                onClick = { onAction(TextEditAction.TOGGLE_SELECT) }
                            )
                            EditPanelKey(
                                icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                label = null,
                                height = rowH,
                                shape = tileShape,
                                elevated = true,
                                holdToRepeat = true,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.RIGHT) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditPanelKey(
                                icon = Icons.Outlined.Keyboard,
                                label = "ABC",
                                height = rowH,
                                shape = tileShape,
                                modifier = Modifier.weight(1f),
                                onClick = onClose
                            )
                            EditPanelKey(
                                icon = Icons.Outlined.KeyboardArrowDown,
                                label = null,
                                height = rowH,
                                shape = tileShape,
                                elevated = true,
                                holdToRepeat = true,
                                modifier = Modifier.weight(1f),
                                onClick = { onAction(TextEditAction.DOWN) }
                            )
                            EditPanelKey(
                                icon = Icons.AutoMirrored.Outlined.Backspace,
                                label = null,
                                height = rowH,
                                shape = tileShape,
                                holdToRepeat = true,
                                modifier = Modifier.weight(1f),
                                onClick = onBackspace
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(0.75f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditPanelKey(
                        icon = Icons.Outlined.SelectAll,
                        label = "Chọn hết",
                        height = sideH,
                        shape = tileShape,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onAction(TextEditAction.SELECT_ALL) }
                    )
                    EditPanelKey(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Sao chép",
                        height = sideH,
                        shape = tileShape,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onAction(TextEditAction.COPY) }
                    )
                    EditPanelKey(
                        icon = Icons.Outlined.ContentCut,
                        label = "Cắt",
                        height = sideH,
                        shape = tileShape,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onAction(TextEditAction.CUT) }
                    )
                    EditPanelKey(
                        icon = Icons.Outlined.ContentPaste,
                        label = "Dán",
                        height = sideH,
                        shape = tileShape,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onAction(TextEditAction.PASTE) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun EditPanelKey(
    icon: ImageVector?,
    label: String?,
    height: Dp,
    shape: RoundedCornerShape,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    holdToRepeat: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    val bg = when {
        isPressed -> tokens.pressed(tokens.fnKey)
        highlighted -> tokens.ink
        elevated -> tokens.key
        else -> tokens.fnKey
    }
    val fg = when {
        highlighted -> tokens.bed
        elevated -> colors.onSurface
        else -> tokens.ink
    }
    if (holdToRepeat) {
        Surface(
            shape = shape,
            color = bg,
            modifier = modifier
                .height(height)
                .pointerInput(touchResetEpoch) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        currentClick()
                        val repeatJob = scope.launch {
                            delay(310L)
                            var ticks = 0
                            while (isActive && isPressed) {
                                currentClick()
                                ticks++
                                delay(if (ticks > 8) 36L else 68L)
                            }
                        }
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            repeatJob.cancel()
                            isPressed = false
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label ?: "Điều hướng",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (icon != null && label != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = shape,
            color = bg,
            modifier = modifier.height(height)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label ?: "Điều hướng",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (icon != null && label != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
