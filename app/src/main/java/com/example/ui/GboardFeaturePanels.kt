package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.TextEditAction
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Authentic Gboard 4-Way Text Editing Panel.
 */
@Composable
internal fun TextEditingPanel(
    isSelectionActive: Boolean,
    keyHeight: Dp,
    cornerRadius: Dp,
    onAction: (TextEditAction) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val tileShape = RoundedCornerShape(cornerRadius)
    val rowH = (keyHeight.value * 1.05f).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("gboard_text_edit_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditPanelKey(
                        icon = Icons.Rounded.FirstPage,
                        label = "Đầu",
                        height = rowH,
                        shape = tileShape,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.HOME) }
                    )
                    EditPanelKey(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.UP) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.LastPage,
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
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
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
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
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
                        icon = Icons.Rounded.Keyboard,
                        label = "ABC",
                        height = rowH,
                        shape = tileShape,
                        modifier = Modifier.weight(1f),
                        onClick = onClose
                    )
                    EditPanelKey(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.DOWN) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = onBackspace
                    )
                }
            }

            Column(
                modifier = Modifier.weight(0.75f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditPanelKey(
                    icon = Icons.Rounded.SelectAll,
                    label = "Chọn hết",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.SELECT_ALL) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Sao chép",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.COPY) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentCut,
                    label = "Cắt",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.CUT) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Dán",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.PASTE) }
                )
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
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    val bg = when {
        isPressed -> colors.primary.copy(alpha = 0.24f)
        highlighted -> colors.primaryContainer.copy(alpha = 0.92f)
        elevated -> glass.keySurface
        else -> glass.keyActionSurface
    }
    val fg = when {
        highlighted -> colors.onPrimaryContainer
        elevated -> colors.onSurface
        else -> glass.keyActionContent
    }
    if (holdToRepeat) {
        Surface(
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = modifier
                .height(height)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        currentClick()
                        val repeatJob = scope.launch {
                            delay(310L)
                            var ticks = 0
                            while (true) {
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
            border = BorderStroke(1.dp, glass.specularBorderTop),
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

/**
 * Gboard-style Inline Resize Bar directly above the keyboard (Height Scale + Bottom Lift 0..56dp).
 */
@Composable
internal fun InlineResizeBar(
    currentScale: Float,
    bottomLiftDp: Int = 0,
    onScaleChange: (Float) -> Unit,
    onBottomLiftChange: (Int) -> Unit = {},
    onDone: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LiquidGlassCard(
        shape = RoundedCornerShape(16.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("gboard_inline_resize_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chiều cao (${(currentScale * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Nhỏ" to 0.85f, "Chuẩn" to 1.0f, "Lớn" to 1.2f).forEach { (title, preset) ->
                        val active = kotlin.math.abs(currentScale - preset) < 0.04f
                        Surface(
                            onClick = { onScaleChange(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDone,
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primary
                    ) {
                        Text(
                            text = "Xong",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Slider(
                value = currentScale.coerceIn(0.8f, 1.3f),
                onValueChange = onScaleChange,
                valueRange = 0.8f..1.3f
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Nâng đáy bàn phím: ${bottomLiftDp.coerceIn(0, 56)}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                if (bottomLiftDp > 0) {
                    Surface(
                        onClick = { onBottomLiftChange(0) },
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Mặc định",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Slider(
                value = bottomLiftDp.coerceIn(0, 56).toFloat(),
                onValueChange = { onBottomLiftChange(it.roundToInt()) },
                valueRange = 0f..56f
            )
        }
    }
}
