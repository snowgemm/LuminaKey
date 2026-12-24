package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Mọi màu của bàn phím và app. Trong app: bed là nền màn hình, key là bề mặt, fnKey là nền phụ.
 * accent chỉ dùng để tô nền (Enter, nút chính, tab đang chọn, công tắc bật), không dùng làm màu chữ.
 */
@Immutable
data class LuminaTokens(
    val bed: Color,
    val key: Color,
    val fnKey: Color,
    val ink: Color,
    val ink2: Color,
    val accent: Color,
    val onAccent: Color,
    /** false: phím không có nền, chữ nằm thẳng trên bed. */
    val keyBackground: Boolean = true,
    val isPhoto: Boolean = false,
    /** Máy yếu, tự nhận ra: bỏ vệt gõ lướt và bóng của ô phóng to. */
    val lite: Boolean = false
) {
    val isDark: Boolean = ink.luminance() > 0.5f
    val hairline: Color = ink.copy(alpha = 0.10f)

    fun pressed(fill: Color): Color = lerp(fill, ink, if (fill == accent) 0.16f else 0.18f)
}

val LocalLumina = staticCompositionLocalOf { LuminaThemes.denVang.light }

fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

const val MIN_TEXT_CONTRAST = 4.5f

/** Giữ màu chữ mong muốn nếu đọc được trên nền, không thì chọn đen hoặc trắng. */
fun readableOn(background: Color, wanted: Color): Color =
    listOf(wanted, Color(0xFF17202A), Color.White, Color.Black)
        .firstOrNull { contrast(it, background) >= MIN_TEXT_CONTRAST } ?: Color.Black

/** Kéo nền về phía [toward] cho đến khi chữ [ink] đọc được. */
internal fun settle(background: Color, toward: Color, ink: Color): Color {
    for (step in 0..10) {
        val candidate = lerp(background, toward, step / 10f)
        if (contrast(ink, candidate) >= MIN_TEXT_CONTRAST) return candidate
    }
    return toward
}
