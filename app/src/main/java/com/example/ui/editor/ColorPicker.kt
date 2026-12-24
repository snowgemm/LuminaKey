package com.example.ui.editor

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.BedImage
import com.example.ui.PlainField
import com.example.ui.components.RowTitle
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.toHex

/** Dòng một màu: chấm màu hiện tại, chạm để mở bộ chọn ngay bên dưới. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ColorRow(title: String, color: Color, changed: Boolean, open: Boolean, onToggle: () -> Unit, picker: @Composable () -> Unit) {
    val tokens = LocalLumina.current
    val into = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    // Mở ra thì kéo cả dòng lẫn bộ chọn lên khỏi mép bàn phím.
    if (open) LaunchedEffect(Unit) { into.bringIntoView(with(density) { Rect(0f, 0f, 1f, 270.dp.toPx()) }) }
    Row(
        Modifier.bringIntoViewRequester(into).fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).heightIn(min = 52.dp).padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(30.dp).background(color, CircleShape).border(1.dp, tokens.ink.copy(alpha = 0.3f), CircleShape))
        RowTitle(title, changed, modifier = Modifier.weight(1f))
        Icon(
            if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, contentDescription = null,
            tint = tokens.ink2, modifier = Modifier.size(22.dp)
        )
    }
    if (open) picker()
}

/** Dải màu, ô đậm nhạt, mã màu và lấy màu từ ảnh nền. */
@Composable
internal fun ColorPicker(color: Color, photo: BedImage?, onPick: (String) -> Unit, onClear: (() -> Unit)?) {
    // Giữ riêng sắc màu: kéo về đen hoặc trắng thì dải màu không nhảy về đỏ.
    var hsv by remember { mutableStateOf(color.hsv()) }
    var text by remember { mutableStateOf(color.toHex()) }
    var fromPhoto by remember { mutableStateOf(false) }
    val shown = hsv.color()
    LaunchedEffect(color) {
        if (color.toHex() != hsv.color().toHex()) hsv = color.hsv()
        if (parseHexColor(text, Color.Unspecified) != color) text = color.toHex()
    }
    fun pick(next: Hsv) {
        hsv = next
        next.color().toHex().let { text = it; onPick(it) }
    }
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(shape).testTag("picker_shade").semantics { contentDescription = "Độ đậm nhạt" }
                .drawBehind {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, Hsv(hsv.hue, 1f, 1f).color())))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    ring(Offset(hsv.saturation * size.width, (1f - hsv.value) * size.height), shown)
                }
                .follow { x, y -> pick(Hsv(hsv.hue, x, 1f - y)) }
        )
        Box(
            Modifier.fillMaxWidth().height(36.dp).clip(CircleShape).testTag("picker_hue").semantics { contentDescription = "Sắc màu" }
                .drawBehind {
                    drawRect(Brush.horizontalGradient((0..6).map { Hsv(it * 60f % 360f, 1f, 1f).color() }))
                    ring(Offset(hsv.hue / 360f * size.width, size.height / 2f), Hsv(hsv.hue, 1f, 1f).color())
                }
                .follow { x, _ -> pick(hsv.copy(hue = (x * 360f).coerceAtMost(359.9f))) }
        )
        PlainField(text, { typed ->
            text = typed.take(7)
            val clean = text.trim().removePrefix("#")
            if (clean.length == 6 && clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                hsv = parseHexColor(clean, shown).hsv()
                onPick("#" + clean.uppercase())
            }
        }, "Mã màu, ví dụ #2E5B8A", singleLine = true, modifier = Modifier.testTag("picker_hex"))
        if (photo != null) {
            SecondaryButton(if (fromPhoto) "Chạm vào ảnh để lấy màu" else "Lấy màu từ ảnh nền", { fromPhoto = !fromPhoto }, Modifier.fillMaxWidth())
            if (fromPhoto) {
                Image(
                    photo.image, contentDescription = "Ảnh nền, chạm để lấy màu", contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(shape).follow { x, y ->
                        val p = photo.pixels
                        val at = p.argb[(y * (p.height - 1)).toInt() * p.width + (x * (p.width - 1)).toInt()]
                        pick(Color(at).hsv())
                    }
                )
            }
        }
        if (onClear != null) SecondaryButton("Bỏ màu này", onClear, Modifier.fillMaxWidth())
    }
}

internal data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun color(): Color = Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
}

internal fun Color.hsv(): Hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(toArgb(), it) }.let { Hsv(it[0], it[1], it[2]) }

private fun androidx.compose.ui.graphics.drawscope.DrawScope.ring(at: Offset, fill: Color) {
    val r = 11.dp.toPx()
    val center = Offset(at.x.coerceIn(r, (size.width - r).coerceAtLeast(r)), at.y.coerceIn(r, (size.height - r).coerceAtLeast(r)))
    drawCircle(fill, r, center)
    drawCircle(Color.Black.copy(alpha = 0.45f), r, center, style = Stroke(4.dp.toPx()))
    drawCircle(Color.White, r, center, style = Stroke(2.dp.toPx()))
}

/** Theo ngón tay từ lúc chạm, trả về vị trí 0..1 theo hai chiều. Trang không cuộn trong lúc kéo. */
@Composable
private fun Modifier.follow(onAt: (Float, Float) -> Unit): Modifier {
    val current by rememberUpdatedState(onAt)
    return pointerInput(Unit) {
        awaitEachGesture {
            var change = awaitFirstDown()
            while (true) {
                change.consume()
                current((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                change = awaitPointerEvent().changes.firstOrNull { it.id == change.id && it.pressed } ?: break
            }
        }
    }
}
