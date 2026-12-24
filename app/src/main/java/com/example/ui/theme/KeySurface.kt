package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings

private val KeyShadow = Color.Black.copy(alpha = 0.18f)

/** Góc phím: 12 dp nếu chưa chỉnh. Kéo thanh "Góc phím" sẽ lưu ROUNDED kèm số đo riêng. */
fun resolveKeyCorner(settings: KeyboardSettings, prefs: GboardFeaturePrefs): Dp =
    when (KeyShapeStyle.fromRaw(prefs.keyShapeStyle)) {
        KeyShapeStyle.SQUIRCLE -> 12.dp
        KeyShapeStyle.FLAT -> 4.dp
        KeyShapeStyle.ROUNDED -> settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 24f).dp
        KeyShapeStyle.PILL, KeyShapeStyle.CIRCLE -> 24.dp
    }

/**
 * Mặt phím: trong mờ trên ảnh, phẳng và có bóng 1 dp trên nền màu. [bare] là chữ nằm thẳng trên nền. Màu nhấn chuyển trong lúc vẽ nên mỗi lần gõ không dựng lại lưới phím.
 */
@Composable
fun Modifier.keySurface(fill: Color, corner: Dp, isPressed: Boolean, alwaysFilled: Boolean = false, bare: Boolean = false): Modifier {
    val tokens = LocalLumina.current
    val press by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(if (isPressed) 40 else 140),
        label = "keyPress"
    )
    val filled = !bare && (tokens.keyBackground || alwaysFilled)
    val rest = if (filled) fill else tokens.ink.copy(alpha = 0f)
    val pressed = remember(fill, tokens, filled) {
        if (filled) tokens.pressed(fill) else tokens.ink.copy(alpha = 0.14f)
    }
    val shadow = filled && tokens.photo == null
    val line = if (filled && fill.alpha < 1f) tokens.keyLine else Color.Transparent
    return drawWithCache {
        val radius = CornerRadius(corner.toPx().coerceAtMost(size.minDimension / 2f))
        val edge = Brush.verticalGradient(listOf(line, Color.Transparent), endY = radius.y.coerceAtLeast(1f))
        val inset = 0.5.dp.toPx()
        onDrawBehind {
        if (shadow) drawRoundRect(KeyShadow, topLeft = Offset(0f, 1.dp.toPx()), size = size, cornerRadius = radius)
        val color = lerp(rest, pressed, press)
        if (color.alpha > 0f) drawRoundRect(color, cornerRadius = radius)
        if (line.alpha > 0f) {
            drawRoundRect(
                edge, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), radius, style = Stroke(inset * 2)
            )
        }
        }
    }
}

/** Cỡ chữ trên phím: theo cỡ chữ của máy nhưng dừng ở 1,15 lần để chữ không tràn khỏi phím. */
@Composable
fun keySp(size: Float): TextUnit {
    val density = LocalDensity.current
    return with(density) { (size * fontScale.coerceAtMost(1.15f)).dp.toSp() }
}

/** Chữ nằm thẳng trên ảnh tối có bóng mềm, để nét mảnh vẫn rõ khi đè lên một điểm sáng của ảnh. */
@Composable
fun photoTextStyle(): TextStyle {
    val tokens = LocalLumina.current
    val base = LocalTextStyle.current
    if (tokens.photo == null || !tokens.isDark || tokens.lite) return base
    return base.copy(shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1f), 6f))
}
