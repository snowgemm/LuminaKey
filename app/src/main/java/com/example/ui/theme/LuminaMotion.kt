package com.example.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Khi bật (Chế độ nhẹ hoặc Tiết kiệm pin), mọi chuyển động chuyển về cắt nhanh không tốn khung hình.
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Bộ thông số chuyển động thống nhất cho cả ứng dụng cài đặt và bàn phím IME:
 * - Gọn mắt, tắt dần êm (no-overshoot), cắt chuyển tức thì khi người dùng bấm liên tiếp.
 * - Không bao giờ thêm độ trễ cho việc nhập ký tự.
 */
object LuminaMotion {
    // Material 3 Emphasized Decelerate & Standard Decelerate curves
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1.0f)

    const val TAB_MS = 170
    const val SUBSCREEN_MS = 190
    const val EDITOR_TAB_MS = 160
    const val CONTROL_MS = 140
    const val IME_PANEL_MS = 130
    const val IME_STRIP_MS = 110
    const val IME_OVERLAY_MS = 120

    fun <T> controlSpec(reduce: Boolean, durationMs: Int = CONTROL_MS): FiniteAnimationSpec<T> =
        if (reduce) tween(0) else tween(durationMs, easing = StandardEasing)

    fun colorSpec(reduce: Boolean, durationMs: Int = CONTROL_MS): FiniteAnimationSpec<Color> =
        if (reduce) tween(0) else tween(durationMs, easing = StandardEasing)

    fun dpSpec(reduce: Boolean, durationMs: Int = CONTROL_MS): FiniteAnimationSpec<Dp> =
        if (reduce) tween(0) else tween(durationMs, easing = EmphasizedDecelerate)

    fun calmSpring(reduce: Boolean): FiniteAnimationSpec<Float> =
        if (reduce) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 620f
        )

    /** Fade-Through cho chuyển tab chính nằm ngang. */
    fun tabFadeThrough(reduce: Boolean): ContentTransform =
        if (reduce) {
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        } else {
            val enter = fadeIn(tween(TAB_MS, delayMillis = 30, easing = EmphasizedDecelerate)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(TAB_MS, easing = EmphasizedDecelerate))
            val exit = fadeOut(tween(110, easing = FastOutLinearInEasing))
            ContentTransform(
                targetContentEnter = enter,
                initialContentExit = exit,
                sizeTransform = SizeTransform(clip = false)
            )
        }

    /** Shared Axis X 2 chiều cho trang con (Home, Giao diện) và 5 thẻ Editor. */
    fun sharedAxisX(
        forward: Boolean,
        reduce: Boolean,
        durationMs: Int = SUBSCREEN_MS,
        slideFraction: Float = 0.14f,
        zIndex: Float = if (forward) 1f else 0f
    ): ContentTransform =
        if (reduce) {
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        } else {
            val dir = if (forward) 1 else -1
            val slideSpec = tween<IntOffset>(durationMs, easing = EmphasizedDecelerate)
            val enter = slideInHorizontally(slideSpec) { (it * slideFraction * dir).toInt() } +
                fadeIn(tween(durationMs, easing = EmphasizedDecelerate))
            val exit = slideOutHorizontally(tween(durationMs - 20, easing = StandardEasing)) { (-it * (slideFraction * 0.6f) * dir).toInt() } +
                fadeOut(tween((durationMs * 0.65f).toInt(), easing = FastOutLinearInEasing))
            ContentTransform(
                targetContentEnter = enter,
                initialContentExit = exit,
                targetContentZIndex = zIndex,
                sizeTransform = SizeTransform(clip = false)
            )
        }

    /** Chuyển bảng toàn khung IME (Emoji, Bảng nhớ, Công cụ, Bàn số...) mượt gọn, khóa chiều cao. */
    fun imePanelTransform(openingPanel: Boolean, reduce: Boolean): ContentTransform =
        if (reduce) {
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        } else {
            val slideSpec = tween<IntOffset>(IME_PANEL_MS, easing = EmphasizedDecelerate)
            val enter = fadeIn(tween(IME_PANEL_MS, easing = EmphasizedDecelerate)) +
                slideInVertically(slideSpec) { if (openingPanel) it / 16 else -it / 24 }
            val exit = fadeOut(tween(90, easing = FastOutLinearInEasing))
            ContentTransform(
                targetContentEnter = enter,
                initialContentExit = exit,
                targetContentZIndex = if (openingPanel) 1f else 0f,
                sizeTransform = SizeTransform(clip = false)
            )
        }

    /** Chuyển nội dung thanh trên IME (4 công cụ ghim <-> gợi ý từ). */
    fun imeStripTransform(reduce: Boolean): ContentTransform =
        if (reduce) {
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = ExitTransition.None,
                sizeTransform = SizeTransform(clip = false)
            )
        } else {
            ContentTransform(
                targetContentEnter = fadeIn(tween(IME_STRIP_MS, easing = EmphasizedDecelerate)),
                initialContentExit = fadeOut(tween(80, easing = FastOutLinearInEasing)),
                sizeTransform = SizeTransform(clip = false)
            )
        }

    /** Menu nổi trong IME (ImeOverlayMenu) không tạo Dialog/Popup hệ thống. */
    fun imeOverlayEnter(reduce: Boolean): EnterTransition =
        if (reduce) EnterTransition.None else {
            fadeIn(tween(IME_OVERLAY_MS, easing = EmphasizedDecelerate)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(IME_OVERLAY_MS, easing = EmphasizedDecelerate))
        }

    fun imeOverlayExit(reduce: Boolean): ExitTransition =
        if (reduce) ExitTransition.None else {
            fadeOut(tween(90, easing = FastOutLinearInEasing)) +
                scaleOut(targetScale = 0.96f, animationSpec = tween(90, easing = FastOutLinearInEasing))
        }
}
