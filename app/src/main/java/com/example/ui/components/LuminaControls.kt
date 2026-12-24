package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.ui.theme.readableOn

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
    val track by animateColorAsState(if (checked) tokens.accent else QuietTrack.copy(alpha = 0.4f), tween(120), label = "track")
    val thumbX by animateDpAsState(if (checked) 22.dp else 4.dp, tween(120), label = "thumb")
    val touch = if (onCheckedChange != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    Box(modifier.then(touch), contentAlignment = Alignment.Center) {
        Box(Modifier.size(46.dp, 28.dp).clip(CircleShape).background(track), contentAlignment = Alignment.CenterStart) {
            Box(
                Modifier
                    .offset(x = thumbX)
                    .size(20.dp)
                    .background(if (checked) tokens.onAccent else Color.White, CircleShape)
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
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(QuietTrack.copy(alpha = 0.18f))
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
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
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (!selected) Color.Transparent else if (tokens.isDark) tokens.pressed(tokens.key) else tokens.key)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = keySp(14.5f),
                    color = if (selected) tokens.ink else tokens.ink2,
                    textAlign = TextAlign.Center,
                    maxLines = 1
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
        fill = if (enabled) tokens.accent else tokens.fnKey,
        color = if (enabled) tokens.onAccent else tokens.ink2,
        weight = FontWeight.SemiBold
    )
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val tokens = LocalLumina.current
    ButtonBody(
        text, onClick, modifier, enabled,
        fill = tokens.fnKey,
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shown by animateColorAsState(if (pressed) tokens.pressed(fill) else fill, tween(if (pressed) 40 else 120), label = "button")
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(shown)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), fontWeight = weight, color = color, textAlign = TextAlign.Center)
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
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) tokens.ink else tokens.fnKey)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = fontFamily ?: MaterialTheme.typography.labelLarge.fontFamily,
            color = if (selected) tokens.bed else tokens.ink,
            maxLines = 1
        )
    }
}

/** Ô màu tròn trong tờ "Chỉnh phím và chữ". */
@Composable
fun ColorDot(color: Color, name: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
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
                .background(tokens.ink.copy(alpha = if (selected) 1f else 0.22f), CircleShape)
                .padding(if (selected) 2.dp else 1.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.Check, contentDescription = name,
                    tint = readableOn(color, tokens.ink), modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** Thanh kéo có tên và số đo hiện tại. */
@OptIn(ExperimentalMaterial3Api::class)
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
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            Text(valueLabel, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            // Nửa núm trượt thò ra mỗi bên để thanh thẳng mép với chữ ở trên.
            modifier = Modifier.layout { measurable, constraints ->
                val overhang = 10.dp.roundToPx()
                val width = constraints.maxWidth + overhang * 2
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-overhang, 0) }
            },
            thumb = { Box(Modifier.size(20.dp).background(tokens.ink, CircleShape)) },
            track = { state ->
                SliderDefaults.Track(
                    state,
                    Modifier.height(4.dp),
                    colors = SliderDefaults.colors(activeTrackColor = tokens.ink, inactiveTrackColor = tokens.fnKey),
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp
                )
            }
        )
    }
}
