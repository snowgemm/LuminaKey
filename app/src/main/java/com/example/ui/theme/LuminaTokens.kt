package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Mọi màu của bàn phím và app. Trong app: bed là nền màn hình, key là bề mặt, fnKey là nền phụ.
 * accent chỉ dùng để tô nền (Enter, nút chính, ô và công tắc đang bật), không dùng làm màu chữ.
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
    /** Nút tròn và nút vuông nằm thẳng trên nền. */
    val round: Color = fnKey,
    /** Vệt sáng 1 px ở mép trên phím, chỉ có trên nền ảnh tối. */
    val keyLine: Color = Color.Transparent,
    /** Có ảnh thì key, fnKey, round trong mờ và bed là màu trung bình của ảnh. */
    val photo: BedPhoto? = null,
    /** Máy yếu, tự nhận ra: bỏ vệt gõ lướt và bóng của ô phóng to. */
    val lite: Boolean = false,
    /** Chữ trên phím chức năng, chữ nằm thẳng trên nền (hàng số, gợi ý) và ký hiệu nhỏ ở góc phím. */
    val fnInk: Color = ink,
    val bareInk: Color = ink,
    val hint: Color = ink2,
    /** Nền riêng của thanh gợi ý, trong suốt nếu chưa chọn. */
    val strip: Color = Color.Transparent,
    val stripInk: Color = bareInk,
    val trail: Color = accent,
    val style: KeyStyle = KeyStyle()
) {
    /** Nền tối hay sáng xét theo chữ nằm trên nền, vì phím có thể được tô màu ngược hẳn với nền. */
    val isDark: Boolean = bareInk.luminance() > 0.5f
    val hairline: Color = ink.copy(alpha = 0.10f)

    fun pressed(fill: Color): Color = when {
        fill.alpha == 1f -> lerp(fill, if (fill == accent) onAccent else ink, 0.16f)
        isDark -> Color.White.copy(alpha = 0.18f).compositeOver(fill)
        else -> ink.copy(alpha = 0.12f).compositeOver(fill)
    }
}

val LocalLumina = staticCompositionLocalOf { LuminaThemes.default.tokens }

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
