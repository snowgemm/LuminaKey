package com.example.ui.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.keySp
import com.example.ui.theme.readableOn
import kotlin.math.roundToInt

private val QuietTrack = Color(0xFF78848F)

/** Công tắc. [onCheckedChange] null khi cả dòng chứa nó đã nhận chạm. */
@Composable
fun LuminaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val track by animateColorAsState(
        targetValue = if (checked) tokens.accent else QuietTrack.copy(alpha = 0.4f),
        animationSpec = LuminaMotion.colorSpec(reduce),
        label = "track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) tokens.onAccent else Color.White,
        animationSpec = LuminaMotion.colorSpec(reduce),
        label = "thumb_color"
    )
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = LuminaMotion.calmSpring(reduce),
        label = "thumb"
    )
    val touch = if (onCheckedChange != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    Box(modifier.then(touch), contentAlignment = Alignment.Center) {
        Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(track), contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier
                    .offset { IntOffset((4.dp.toPx() + 20.dp.toPx() * progress).roundToInt(), 0) }
                    .size(22.dp)
                    .background(thumbColor, CircleShape)
            )
        }
    }
}

/** Chọn một trong vài mục ngắn, ví dụ Telex hay VNI. */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val currentIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val flickThresholdPx = with(density) { 24.dp.toPx() }
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (tokens.photo == null) tokens.bed else tokens.fnKey)
            .pointerInput(options.size, flickThresholdPx) {
                if (options.size <= 1) return@pointerInput
                var startIndex = 0
                var lastIndex = 0
                var accumDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        startIndex = currentIndex.coerceIn(0, options.lastIndex)
                        lastIndex = startIndex
                        accumDrag = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumDrag += dragAmount
                        val width = size.width.toFloat()
                        if (width > 0f) {
                            val x = change.position.x.coerceIn(0f, width - 1f)
                            val hit = ((x / width) * options.size).toInt().coerceIn(0, options.lastIndex)
                            if (hit != lastIndex) {
                                lastIndex = hit
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(hit)
                            }
                        }
                    },
                    onDragEnd = {
                        if (lastIndex == startIndex && abs(accumDrag) >= flickThresholdPx) {
                            val step = if (accumDrag > 0f) 1 else -1
                            val next = (startIndex + step).coerceIn(0, options.lastIndex)
                            if (next != startIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(next)
                            }
                        }
                    }
                )
            }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val fill by animateColorAsState(
                targetValue = tokens.ink.copy(alpha = if (selected) 1f else 0f),
                animationSpec = LuminaMotion.colorSpec(reduce),
                label = "segment_fill"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) tokens.bed else tokens.ink2,
                animationSpec = LuminaMotion.colorSpec(reduce),
                label = "segment_text"
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = selected,
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = keySp(14.5f),
                    color = textColor,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Nút của việc chính. Mỗi màn hình chỉ có một nút này sáng. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val tokens = LocalLumina.current
    ButtonBody(
        text, onClick, modifier, enabled,
        fill = if (enabled) tokens.accent else tokens.round,
        color = if (enabled) tokens.onAccent else tokens.ink2,
        weight = FontWeight.SemiBold
    )
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val tokens = LocalLumina.current
    ButtonBody(
        text, onClick, modifier, enabled,
        fill = tokens.round,
        color = if (enabled) tokens.ink else tokens.ink2,
        weight = FontWeight.Medium
    )
}

@Composable
private fun ButtonBody(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    fill: Color,
    color: Color,
    weight: FontWeight
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shown by animateColorAsState(
        targetValue = if (pressed) tokens.pressed(fill) else fill,
        animationSpec = LuminaMotion.colorSpec(reduce, if (pressed) 40 else 130),
        label = "button"
    )
    Box(
        modifier
            .clip(CircleShape)
            .background(shown)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp), fontWeight = weight, color = color, textAlign = TextAlign.Center)
    }
}

/** Nhãn nhỏ để chọn nhanh: font, nhóm chủ đề. Mục đang chọn tô mực đậm, không dùng màu nhấn. */
@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val chipBg by animateColorAsState(
        targetValue = if (selected) tokens.ink else tokens.round,
        animationSpec = LuminaMotion.colorSpec(reduce),
        label = "chip_bg"
    )
    val chipText by animateColorAsState(
        targetValue = if (selected) tokens.bed else tokens.ink,
        animationSpec = LuminaMotion.colorSpec(reduce),
        label = "chip_text"
    )
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(chipBg)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = fontFamily ?: MaterialTheme.typography.labelLarge.fontFamily,
            color = chipText,
            maxLines = 1
        )
    }
}

/** Ô màu tròn trong tờ "Chỉnh phím và chữ". */
@Composable
fun ColorDot(color: Color, name: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val ringColor by animateColorAsState(
        targetValue = tokens.ink.copy(alpha = if (selected) 1f else 0.22f),
        animationSpec = LuminaMotion.colorSpec(reduce),
        label = "color_dot_ring"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = LuminaMotion.controlSpec(reduce),
        label = "color_dot_check"
    )
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(ringColor, CircleShape)
                .padding(if (selected) 2.dp else 1.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checkScale > 0.01f) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = if (selected) name else null,
                    tint = readableOn(color, tokens.ink),
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                            alpha = checkScale
                        }
                )
            }
        }
    }
}

/** Thanh kéo có tên và số đo hiện tại. */
@Composable
fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    Column(modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            Text(valueLabel, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        }
        LuminaSlider(title, value, range, onValueChange)
    }
}

/** Riêng phần thanh. [onRelease] gọi khi thả tay. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuminaSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onRelease: () -> Unit = {}
) {
    val tokens = LocalLumina.current
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onValueChange,
        onValueChangeFinished = onRelease,
        valueRange = range,
        // Nửa núm trượt thò ra mỗi bên để thanh thẳng mép với chữ ở trên.
        modifier = Modifier.semantics { contentDescription = title }.layout { measurable, constraints ->
            val overhang = 10.dp.roundToPx()
            val width = constraints.maxWidth + overhang * 2
            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
            layout(constraints.maxWidth, placeable.height) { placeable.place(-overhang, 0) }
        },
        thumb = { Box(Modifier.size(22.dp).background(tokens.ink, CircleShape)) },
        track = { state ->
            SliderDefaults.Track(
                state,
                Modifier.height(6.dp),
                colors = SliderDefaults.colors(activeTrackColor = tokens.ink, inactiveTrackColor = tokens.fnKey),
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp
            )
        }
    )
}

/** Nút tròn chỉ có biểu tượng. Vùng chạm 48, hình tròn 40. */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = LocalLumina.current.round,
    tint: Color = LocalLumina.current.ink
) {
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(40.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}
