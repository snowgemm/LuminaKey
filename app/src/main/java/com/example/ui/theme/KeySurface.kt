package com.example.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.PressEffect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
 * Mặt phím: trong mờ trên ảnh, phẳng và có bóng 1 dp trên nền màu. [bare] là chữ nằm thẳng trên nền.
 * Màu nhấn và độ nảy chỉ đọc trong graphicsLayer/draw nên mỗi lần gõ không dựng lại lưới phím.
 */
@Composable
fun Modifier.keySurface(fill: Color, corner: Dp, isPressed: Boolean, alwaysFilled: Boolean = false, bare: Boolean = false): Modifier {
    val tokens = LocalLumina.current
    val reduceMotion = LocalReduceMotion.current
    val style = tokens.style
    val effect = style.press
    val animatePress = effect != PressEffect.NONE && !tokens.lite && !reduceMotion
    val safeSpeed = if (style.pressSpeed.isFinite()) style.pressSpeed.coerceIn(0.25f, 4f) else 1f
    val downMs = (36f / safeSpeed).toInt().coerceAtLeast(1)
    val upMs = (135f / safeSpeed).toInt().coerceAtLeast(1)

    // Hiệu ứng thường (TINT / SINK / GROW / BOUNCE): giữ đỉnh tối thiểu ~42ms để bấm siêu nhanh vẫn thấy mượt.
    val pressAnim = if (animatePress && effect != PressEffect.RIPPLE) remember { Animatable(0f) } else null
    var pressedAtMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPressed, animatePress, effect, safeSpeed) {
        val anim = pressAnim ?: return@LaunchedEffect
        if (isPressed) {
            pressedAtMs = SystemClock.uptimeMillis()
            anim.animateTo(1f, tween(downMs, easing = LuminaMotion.StandardEasing))
        } else if (anim.value > 0f || pressedAtMs > 0L) {
            val minPeakMs = (42f / safeSpeed).toLong().coerceIn(16L, 80L)
            val elapsed = SystemClock.uptimeMillis() - pressedAtMs
            if (pressedAtMs > 0L && elapsed < minPeakMs) {
                val remain = (minPeakMs - elapsed).coerceAtLeast(1L)
                if (anim.value < 0.85f) {
                    anim.animateTo(1f, tween(remain.toInt(), easing = LuminaMotion.StandardEasing))
                } else {
                    delay(remain)
                }
            }
            pressedAtMs = 0L
            val releaseSpec = if (effect == PressEffect.BOUNCE) {
                spring<Float>(dampingRatio = 0.55f, stiffness = 750f * safeSpeed * safeSpeed)
            } else {
                tween<Float>(upMs, easing = LuminaMotion.StandardEasing)
            }
            anim.animateTo(0f, releaseSpec)
        }
    }

    // Hiệu ứng RIPPLE: loang 1 chiều từ tâm ra viền rồi mờ dần, không co ngược khi thả tay.
    val rippleRadius = if (animatePress && effect == PressEffect.RIPPLE) remember { Animatable(0f) } else null
    val rippleAlpha = if (animatePress && effect == PressEffect.RIPPLE) remember { Animatable(0f) } else null
    LaunchedEffect(isPressed, animatePress, effect, safeSpeed) {
        val rad = rippleRadius ?: return@LaunchedEffect
        val alpha = rippleAlpha ?: return@LaunchedEffect
        if (isPressed) {
            alpha.snapTo(1f)
            rad.snapTo(0.14f)
            rad.animateTo(1f, tween((175f / safeSpeed).toInt().coerceAtLeast(1), easing = LuminaMotion.EmphasizedDecelerate))
        } else if (alpha.value > 0f) {
            val finishExpandMs = (115f / safeSpeed).toInt().coerceAtLeast(1)
            val fadeMs = (150f / safeSpeed).toInt().coerceAtLeast(1)
            coroutineScope {
                if (rad.value < 1f) {
                    launch {
                        rad.animateTo(1f, tween(finishExpandMs, easing = LuminaMotion.EmphasizedDecelerate))
                    }
                }
                alpha.animateTo(0f, tween(fadeMs, easing = FastOutLinearInEasing))
            }
            rad.snapTo(0f)
        }
    }

    val staticPress = if (effect == PressEffect.NONE || !isPressed) 0f else 1f
    val filled = !bare && (tokens.keyBackground || alwaysFilled)
    val rest = if (filled) fill else tokens.bareInk.copy(alpha = 0f)
    val pressed = remember(fill, tokens, filled, effect) {
        when {
            effect == PressEffect.NONE -> rest
            filled -> tokens.pressed(fill)
            else -> tokens.bareInk.copy(alpha = 0.14f)
        }
    }
    val shadowDp = when {
        !filled || fill.alpha == 0f -> 0f
        style.shadowDp >= 0f -> style.shadowDp
        else -> if (tokens.photo == null && fill.alpha == 1f) 1f else 0f
    }
    val line = if (filled && fill.alpha < 1f && style.borderDp <= 0f) tokens.keyLine else Color.Transparent
    val border = if (bare || (!tokens.keyBackground && !alwaysFilled)) Color.Transparent else style.border
    // Chỉ hiệu ứng làm phím nhúc nhích mới cần một lớp riêng cho từng phím.
    val move = if (animatePress && (effect == PressEffect.SINK || effect == PressEffect.GROW || effect == PressEffect.BOUNCE)) {
        graphicsLayer {
            val at = pressAnim?.value ?: staticPress
            val scale = when (effect) {
                PressEffect.SINK -> 1f - 0.05f * at
                PressEffect.GROW -> 1f + 0.08f * at
                else -> 1f - 0.11f * at
            }
            scaleX = scale
            scaleY = scale
            if (effect == PressEffect.SINK) translationY = 2.dp.toPx() * at.coerceAtLeast(0f)
        }
    } else {
        this
    }
    return move.drawWithCache {
        if (size.width < 1f || size.height < 1f) {
            return@drawWithCache onDrawBehind {}
        }
        val r = corner.toPx().coerceIn(0f, (size.minDimension / 2f).coerceAtLeast(0f))
        val radius = CornerRadius(r)
        val plain = style.outline.isPlainRound
        val path = if (plain && effect != PressEffect.RIPPLE) null else keyPath(style.outline, size, r)
        val edge = Brush.verticalGradient(listOf(line, Color.Transparent), endY = r.coerceAtLeast(1f))
        val inset = 0.5.dp.toPx()
        val strokeW = size.width - inset * 2
        val strokeH = size.height - inset * 2
        val borderPx = style.borderDp.dp.toPx()
        val borderPath = if (borderPx > 0f && border.alpha > 0f && size.width > borderPx && size.height > borderPx) {
            keyPath(style.outline, size, r, borderPx / 2f)
        } else {
            null
        }
        val shadowPx = shadowDp.dp.toPx()
        // Vệt bóng luôn ngả về phía làm chữ rõ hơn.
        val shine = if (style.gloss && filled) {
            if (tokens.ink.luminance() > 0.5f) Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)))
            else Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f), 0.55f to Color.Transparent)
        } else {
            null
        }
        fun DrawScope.shape(color: Color) {
            if (plain || path == null) drawRoundRect(color, cornerRadius = radius) else drawPath(path, color)
        }
        fun DrawScope.shape(brush: Brush) {
            if (plain || path == null) drawRoundRect(brush, cornerRadius = radius) else drawPath(path, brush)
        }
        onDrawBehind {
            val at = (pressAnim?.value ?: staticPress).coerceIn(0f, 1f)
            if (shadowPx > 0f) translate(top = shadowPx * if (effect == PressEffect.SINK) 1f - at else 1f) { shape(KeyShadow) }
            val color = if (effect == PressEffect.RIPPLE && animatePress) rest else lerp(rest, pressed, at)
            if (color.alpha > 0f) shape(color)
            shine?.let { shape(it) }
            if (effect == PressEffect.RIPPLE && animatePress && path != null) {
                val radVal = rippleRadius?.value ?: 0f
                val alphaVal = rippleAlpha?.value ?: 0f
                if (radVal > 0f && alphaVal > 0.01f) {
                    clipPath(path) {
                        drawCircle(pressed, size.maxDimension * 0.78f * radVal, alpha = alphaVal)
                    }
                }
            }
            if (line.alpha > 0f && plain && strokeW > 0f && strokeH > 0f) {
                drawRoundRect(
                    edge, Offset(inset, inset), Size(strokeW, strokeH), radius, style = Stroke(inset * 2)
                )
            }
            borderPath?.let { drawPath(it, border, style = Stroke(borderPx)) }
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
