package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings

private val KeyShadow = Color.Black.copy(alpha = 0.18f)

/** Góc phím: 8 dp nếu chưa chỉnh. Kéo thanh "Góc phím" sẽ lưu ROUNDED kèm số đo riêng. */
fun resolveKeyCorner(settings: KeyboardSettings, prefs: GboardFeaturePrefs): Dp =
    when (KeyShapeStyle.fromRaw(prefs.keyShapeStyle)) {
        KeyShapeStyle.SQUIRCLE -> 8.dp
        KeyShapeStyle.FLAT -> 4.dp
        KeyShapeStyle.ROUNDED -> settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 24f).dp
        KeyShapeStyle.PILL, KeyShapeStyle.CIRCLE -> 24.dp
    }

/**
 * Mặt phím phẳng, bóng 1 dp. Màu nhấn chuyển trong lúc vẽ nên mỗi lần gõ không dựng lại lưới phím.
 */
@Composable
fun Modifier.keySurface(fill: Color, corner: Dp, isPressed: Boolean, alwaysFilled: Boolean = false): Modifier {
    val tokens = LocalLumina.current
    val press by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(if (isPressed) 40 else 120),
        label = "keyPress"
    )
    val filled = tokens.keyBackground || alwaysFilled
    val rest = if (filled) fill else tokens.ink.copy(alpha = 0f)
    val pressed = remember(fill, tokens, filled) {
        if (filled) tokens.pressed(fill) else tokens.ink.copy(alpha = 0.14f)
    }
    val shadow = filled && !tokens.isPhoto
    return drawBehind {
        val radius = CornerRadius(corner.toPx().coerceAtMost(size.minDimension / 2f))
        if (shadow) drawRoundRect(KeyShadow, topLeft = Offset(0f, 1.dp.toPx()), size = size, cornerRadius = radius)
        val color = lerp(rest, pressed, press)
        if (color.alpha > 0f) drawRoundRect(color, cornerRadius = radius)
    }
}

/** Cỡ chữ trên phím: theo cỡ chữ của máy nhưng dừng ở 1,15 lần để chữ không tràn khỏi phím. */
@Composable
fun keySp(size: Float): TextUnit {
    val density = LocalDensity.current
    return with(density) { (size * fontScale.coerceAtMost(1.15f)).dp.toSp() }
}
