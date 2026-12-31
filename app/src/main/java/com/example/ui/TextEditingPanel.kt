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
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ime.TextEditCapabilities
import com.example.ui.components.PanelHeader
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.TextEditAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Bảng Con trỏ 4 chiều + Trackpad trượt theo vận tốc + đổi kiểu chữ tiếng Việt (Aa) + bọc ngoặc ("…").
 * Chỉ hiện sáng và cho phép chạm các nút thật sự khả dụng theo ngữ cảnh ô nhập liệu hiện tại.
 */
@Composable
internal fun TextEditingPanel(
    isSelectionActive: Boolean,
    capabilities: TextEditCapabilities = TextEditCapabilities(
        hasText = true,
        hasSelection = isSelectionActive,
        canMoveLeft = true,
        canMoveRight = true,
        canMoveUp = true,
        canMoveDown = true,
        canHome = true,
        canEnd = true,
        canCycleCase = true,
        canWrap = isSelectionActive,
        canBackspace = true,
        canPaste = true,
        canToggleSelect = true
    ),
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
    val currentCapabilities by rememberUpdatedState(capabilities)
    val stepPx = with(density) { 18.dp.toPx() }
    val fastWordPx = with(density) { 42.dp.toPx() }

    Column(Modifier.fillMaxSize().testTag("gboard_text_edit_panel")) {
        PanelHeader("Con trỏ", onClose) {
            IconButton(
                onClick = { onAction(TextEditAction.CYCLE_CASE) },
                enabled = capabilities.canCycleCase,
                modifier = Modifier.testTag("text_edit_case_button")
            ) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (capabilities.canCycleCase) tokens.ink else tokens.ink2.copy(alpha = 0.34f)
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
                enabled = capabilities.canWrap,
                modifier = Modifier.testTag("text_edit_wrap_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatQuote,
                    contentDescription = "Bọc ngoặc nhanh",
                    tint = if (capabilities.canWrap) tokens.ink else tokens.ink2.copy(alpha = 0.34f),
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
                    tint = if (canUndo) tokens.ink else tokens.ink2.copy(alpha = 0.34f),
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
                    tint = if (canRedo) tokens.ink else tokens.ink2.copy(alpha = 0.34f),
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
                // Vùng Trackpad + D-pad 4 chiều: có chữ thì hiện đều cả 8 nút điều hướng, rỗng thì ẩn hết chỉ giữ nút ABC
                val showLeftNav = capabilities.showLeftNavigationControls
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
                                    val caps = currentCapabilities
                                    if (!caps.hasText) return@detectDragGestures
                                    change.consume()
                                    accX += dragAmount.x
                                    accY += dragAmount.y
                                    if (abs(dragAmount.x) >= fastWordPx) {
                                        if (dragAmount.x > 0f) {
                                            currentAction(TextEditAction.WORD_RIGHT)
                                        } else if (dragAmount.x < 0f) {
                                            currentAction(TextEditAction.WORD_LEFT)
                                        }
                                        accX = 0f
                                    } else {
                                        while (abs(accX) >= stepPx) {
                                            if (accX > 0f) {
                                                currentAction(TextEditAction.RIGHT)
                                                accX -= stepPx
                                            } else {
                                                currentAction(TextEditAction.LEFT)
                                                accX += stepPx
                                            }
                                        }
                                    }
                                    while (abs(accY) >= stepPx * 1.4f) {
                                        if (accY > 0f) {
                                            currentAction(TextEditAction.DOWN)
                                            accY -= stepPx * 1.4f
                                        } else {
                                            currentAction(TextEditAction.UP)
                                            accY += stepPx * 1.4f
                                        }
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
                            if (showLeftNav) {
                                EditPanelKey(
                                    icon = Icons.Outlined.FirstPage,
                                    label = "Đầu",
                                    height = rowH,
                                    shape = tileShape,
                                    enabled = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_home"),
                                    onClick = { onAction(TextEditAction.HOME) }
                                )
                                EditPanelKey(
                                    icon = Icons.Outlined.KeyboardArrowUp,
                                    label = null,
                                    height = rowH,
                                    shape = tileShape,
                                    elevated = true,
                                    enabled = true,
                                    holdToRepeat = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_up"),
                                    onClick = { onAction(TextEditAction.UP) }
                                )
                                EditPanelKey(
                                    icon = Icons.AutoMirrored.Outlined.LastPage,
                                    label = "Cuối",
                                    height = rowH,
                                    shape = tileShape,
                                    enabled = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_end"),
                                    onClick = { onAction(TextEditAction.END) }
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showLeftNav) {
                                EditPanelKey(
                                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    label = null,
                                    height = rowH,
                                    shape = tileShape,
                                    elevated = true,
                                    enabled = true,
                                    holdToRepeat = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_left"),
                                    onClick = { onAction(TextEditAction.LEFT) }
                                )
                                EditPanelKey(
                                    icon = null,
                                    label = if (isSelectionActive) "Đang chọn" else "Chọn",
                                    height = rowH,
                                    shape = tileShape,
                                    highlighted = isSelectionActive,
                                    enabled = true,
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
                                    enabled = true,
                                    holdToRepeat = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_right"),
                                    onClick = { onAction(TextEditAction.RIGHT) }
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                            }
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
                                enabled = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("text_edit_abc"),
                                onClick = onClose
                            )
                            if (showLeftNav) {
                                EditPanelKey(
                                    icon = Icons.Outlined.KeyboardArrowDown,
                                    label = null,
                                    height = rowH,
                                    shape = tileShape,
                                    elevated = true,
                                    enabled = true,
                                    holdToRepeat = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_down"),
                                    onClick = { onAction(TextEditAction.DOWN) }
                                )
                                EditPanelKey(
                                    icon = Icons.AutoMirrored.Outlined.Backspace,
                                    label = null,
                                    height = rowH,
                                    shape = tileShape,
                                    enabled = true,
                                    holdToRepeat = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("text_edit_backspace"),
                                    onClick = onBackspace
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                                Spacer(modifier = Modifier.weight(1f).height(rowH))
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(0.75f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (capabilities.isAllSelected) {
                        EditPanelKey(
                            icon = Icons.Outlined.Close,
                            label = "Bỏ hết",
                            height = sideH,
                            shape = tileShape,
                            highlighted = true,
                            enabled = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("text_edit_clear_selection"),
                            onClick = { onAction(TextEditAction.CLEAR_SELECTION) }
                        )
                    } else {
                        EditPanelKey(
                            icon = Icons.Outlined.SelectAll,
                            label = "Chọn hết",
                            height = sideH,
                            shape = tileShape,
                            enabled = capabilities.canSelectAll,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("text_edit_select_all"),
                            onClick = { onAction(TextEditAction.SELECT_ALL) }
                        )
                    }
                    EditPanelKey(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Sao chép",
                        height = sideH,
                        shape = tileShape,
                        enabled = capabilities.canCopy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_edit_copy"),
                        onClick = { onAction(TextEditAction.COPY) }
                    )
                    EditPanelKey(
                        icon = Icons.Outlined.ContentCut,
                        label = "Cắt",
                        height = sideH,
                        shape = tileShape,
                        enabled = capabilities.canCut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_edit_cut"),
                        onClick = { onAction(TextEditAction.CUT) }
                    )
                    EditPanelKey(
                        icon = Icons.Outlined.ContentPaste,
                        label = "Dán",
                        height = sideH,
                        shape = tileShape,
                        enabled = capabilities.canPaste,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_edit_paste"),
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
    enabled: Boolean = true,
    holdToRepeat: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    val currentEnabled by rememberUpdatedState(enabled)
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(enabled) {
        if (!enabled) isPressed = false
    }

    val baseBg = when {
        highlighted -> tokens.ink
        elevated -> tokens.key
        else -> tokens.fnKey
    }
    // Scaling theo tỉ lệ alpha gốc của baseBg để trên ảnh nền kính trong mờ, phím tắt luôn mờ hơn phím bật
    val disabledBg = if (baseBg.alpha > 0.05f) {
        baseBg.copy(alpha = (baseBg.alpha * 0.36f).coerceIn(0.05f, 0.24f))
    } else {
        tokens.bed.copy(alpha = 0.10f)
    }
    val bg = when {
        !enabled -> disabledBg
        isPressed -> tokens.pressed(baseBg)
        else -> baseBg
    }
    val fg = when {
        !enabled -> tokens.ink2.copy(alpha = (tokens.ink2.alpha * 0.38f).coerceIn(0.20f, 0.34f))
        highlighted -> tokens.bed
        elevated -> colors.onSurface
        else -> tokens.ink
    }

    val content: @Composable () -> Unit = {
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

    if (!enabled) {
        Surface(
            shape = shape,
            color = bg,
            modifier = modifier
                .height(height)
                .semantics { disabled() }
        ) {
            content()
        }
    } else if (holdToRepeat) {
        Surface(
            shape = shape,
            color = bg,
            modifier = modifier
                .height(height)
                .pointerInput(touchResetEpoch, enabled) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (!currentEnabled) return@awaitEachGesture
                        isPressed = true
                        currentClick()
                        val repeatJob = scope.launch {
                            delay(310L)
                            var ticks = 0
                            while (isActive && isPressed && currentEnabled) {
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
            content()
        }
    } else {
        Surface(
            onClick = onClick,
            enabled = true,
            shape = shape,
            color = bg,
            modifier = modifier.height(height)
        ) {
            content()
        }
    }
}
