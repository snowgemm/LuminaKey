package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.ui.components.LuminaCard
import com.example.ui.components.SegmentedControl
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.viewmodel.LuminaViewModel

private val HEIGHT_RANGE = 0.8f..1.3f

/** Ô gõ thử nằm ở chân ảnh đầu trang. */
@Composable
internal fun TrialPill(
    modifier: Modifier = Modifier,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalLumina.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by rememberSaveable { mutableStateOf("") }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(tokens.key.copy(alpha = 0.86f)).padding(end = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.ink),
            cursorBrush = SolidColor(tokens.ink),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .testTag("home_trial_field"),
            decorationBox = { field ->
                Box(Modifier.heightIn(min = 56.dp).padding(start = 22.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text("Chạm để gõ thử", style = MaterialTheme.typography.bodyLarge, color = tokens.ink)
                    field()
                }
            }
        )
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) {
                focus.requestFocus()
                keyboard?.show()
            },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(40.dp).background(tokens.accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Keyboard, contentDescription = "Mở bàn phím", tint = tokens.onAccent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Các điều khiển dùng ngay ở trang chủ: kiểu gõ, chiều cao và bốn ô bật tắt. */
@Composable
internal fun HomeControls(viewModel: LuminaViewModel, settings: KeyboardSettings, prefs: GboardFeaturePrefs, onOpenTyping: () -> Unit) {
    val methods = InputMethodMode.entries
    val tokens = LocalLumina.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LuminaCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(end = 10.dp).heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpenTyping).padding(start = 18.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Kiểu gõ", style = MaterialTheme.typography.titleLarge, color = tokens.ink)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        if (prefs.modernTonePlacement) "hoà, thuý" else "hòa, thúy",
                        style = MaterialTheme.typography.bodySmall, color = tokens.ink2
                    )
                }
                SegmentedControl(
                    options = methods.map { it.label },
                    selectedIndex = methods.indexOf(InputMethodMode.fromRaw(settings.inputMethod)),
                    onSelect = { index -> viewModel.updateSettings { it.copy(inputMethod = methods[index].name) } },
                    modifier = Modifier.width(158.dp).testTag("home_typing_method")
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeightTile(settings.keyboardHeightScale.toFloat(), Modifier.weight(1f).fillMaxHeight()) { value ->
                viewModel.updateSettings { it.copy(keyboardHeightScale = value.toDouble()) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleTile("Rung", Icons.Outlined.Vibration, settings.hapticFeedback) { on ->
                    viewModel.updateSettings { it.copy(hapticFeedback = on) }
                }
                ToggleTile("Âm phím", Icons.AutoMirrored.Outlined.VolumeUp, prefs.keypressSoundEnabled) { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(keypressSoundEnabled = on) }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleTile("Hàng số", Icons.Outlined.LooksOne, settings.showNumberRow) { on ->
                    viewModel.updateSettings { it.copy(showNumberRow = on) }
                }
                ToggleTile("Gõ lướt", Icons.Outlined.Gesture, prefs.glideTypingEnabled) { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(glideTypingEnabled = on) }
                }
            }
        }
    }
}

internal fun heightName(scale: Float): String = when {
    scale < 0.95f -> "Thấp"
    scale > 1.05f -> "Cao"
    else -> "Vừa"
}

@Composable
private fun ToggleTile(label: String, icon: ImageVector, on: Boolean, onChange: (Boolean) -> Unit) {
    val tokens = LocalLumina.current
    val fill by animateColorAsState(if (on) tokens.accent else tokens.key, tween(160), label = "tile")
    val ink by animateColorAsState(if (on) tokens.onAccent else tokens.ink2, tween(160), label = "tileInk")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .drawBehind { drawRect(fill) }
            .toggleable(on, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 94.dp)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        Text(
            label, style = MaterialTheme.typography.titleSmall, fontSize = keySp(15f), fontWeight = FontWeight.SemiBold, color = ink,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.dp)
        )
    }
}

/** Thanh cao kéo lên xuống. Chỉ lưu khi thả tay để không ghi máy liên tục. */
@Composable
private fun HeightTile(scale: Float, modifier: Modifier = Modifier, onChange: (Float) -> Unit) {
    val tokens = LocalLumina.current
    var dragged by remember { mutableFloatStateOf(Float.NaN) }
    val shown = if (dragged.isNaN()) scale.coerceIn(HEIGHT_RANGE) else dragged
    val commit by rememberUpdatedState(onChange)
    LuminaCard(modifier) {
        Column(Modifier.fillMaxHeight().padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Chiều cao", style = MaterialTheme.typography.titleSmall, fontSize = keySp(15f), fontWeight = FontWeight.SemiBold,
                color = tokens.ink, maxLines = 2
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 80.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.bed)
                    .drawBehind {
                        val part = 0.16f + 0.84f * (shown - HEIGHT_RANGE.start) / (HEIGHT_RANGE.endInclusive - HEIGHT_RANGE.start)
                        val filled = size.height * part
                        drawRoundRect(tokens.ink2, Offset(0f, size.height - filled), Size(size.width, filled), CornerRadius(18.dp.toPx()))
                    }
                    .semantics {
                        contentDescription = "Chiều cao phím"
                        stateDescription = heightName(shown)
                        progressBarRangeInfo = ProgressBarRangeInfo(shown, HEIGHT_RANGE)
                        setProgress { value ->
                            commit(value.coerceIn(HEIGHT_RANGE))
                            true
                        }
                    }
                    .testTag("home_height")
                    .pointerInput(Unit) {
                        fun at(y: Float): Float {
                            val part = ((1f - y / size.height) - 0.16f) / 0.84f
                            val raw = HEIGHT_RANGE.start + part * (HEIGHT_RANGE.endInclusive - HEIGHT_RANGE.start)
                            return (Math.round(raw * 20f) / 20f).coerceIn(HEIGHT_RANGE)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                            if (start == null) {
                                // Chạm một cái cũng chọn được mức; bị trang cuộn giành mất thì thôi.
                                if (currentEvent.changes.all { !it.pressed && !it.isConsumed }) commit(at(down.position.y))
                                return@awaitEachGesture
                            }
                            dragged = at(start.position.y)
                            val finished = verticalDrag(start.id) { change ->
                                dragged = at(change.position.y)
                                change.consume()
                            }
                            if (finished) commit(dragged)
                            dragged = Float.NaN
                        }
                    }
            )
            Text(heightName(shown), style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        }
    }
}
