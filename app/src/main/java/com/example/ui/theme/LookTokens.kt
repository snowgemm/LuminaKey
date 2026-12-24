package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFill
import com.example.data.KeyMaterialStyle
import com.example.data.KeyOutline
import com.example.data.LabelCase
import com.example.data.LookPrefs
import com.example.data.PressEffect

/** Nhỉnh hơn 4.5 vì ảnh nền chỉ được đo trên bản thu nhỏ. */
private const val OVER_PHOTO = 4.75f

private fun String.colorOrNull(): Color? = if (isBlank()) null else parseHexColor(this, Color.Unspecified).takeIf { it != Color.Unspecified }

/** Ảnh nền theo các thanh chỉnh ảnh. */
internal fun BedPhoto.adjusted(prefs: GboardFeaturePrefs): BedPhoto {
    val dim = prefs.wallpaperDimAlpha.coerceIn(0f, 0.85f)
    return copy(
        scrimTop = dim, scrimBottom = dim, zoom = prefs.wallpaperZoom.coerceIn(1f, 2.2f), blurDp = prefs.wallpaperBlurDp.coerceIn(0f, 24f),
        offsetX = prefs.wallpaperOffsetX, offsetY = prefs.wallpaperOffsetY, saturation = prefs.wallpaperSaturation.coerceIn(0f, 1.8f),
        tint = prefs.look.photoTintHex.colorOrNull()?.copy(alpha = prefs.wallpaperTintAlpha.coerceIn(0f, 0.85f)) ?: Color.Transparent
    )
}

/** Đặt các lựa chọn riêng của người dùng lên bộ màu của giao diện. Chưa chỉnh gì thì giữ nguyên từng màu. */
internal fun LuminaTokens.withLook(prefs: GboardFeaturePrefs): LuminaTokens {
    val oldBackground = prefs.showKeyBorders && KeyMaterialStyle.fromRaw(prefs.keyMaterialStyle) != KeyMaterialStyle.BORDERLESS
    val look = prefs.look
    if (look == DEFAULT) return copy(keyBackground = oldBackground)

    val fill = KeyFill.fromRaw(look.keyFill)
    val keep = look.keepReadable
    val background = if (fill == null) oldBackground else fill != KeyFill.TEXT_ONLY && fill != KeyFill.ENTER_ONLY
    val wantedInk = look.inkHex.colorOrNull() ?: ink
    val text = Readable(bed, photo != null, if (isDark) Color.Black else Color.White, ink, keep)
    val bare = text.onBed(wantedInk)
    val (keyFill, keyInk) = text.onKey(shaped(look.keyHex.colorOrNull() ?: key, bed, fill, look.keyOpacity), background, wantedInk, bare)
    val (fnFill, fnInk) = text.onKey(shaped(look.fnHex.colorOrNull() ?: fnKey, bed, fill, look.keyOpacity), background, wantedInk, bare)
    val enter = (look.enterHex.colorOrNull() ?: accent).copy(alpha = 1f)
    val wantedOnEnter = look.onEnterHex.colorOrNull() ?: onAccent
    val keySeen = if (background) keyFill.compositeOver(bed) else bed
    val quiet = listOf(ink2, bare, keyInk).firstOrNull { contrast(it, bed) >= MIN_TEXT_CONTRAST && contrast(it, keySeen) >= MIN_TEXT_CONTRAST } ?: bare
    val wantedHint = look.hintHex.colorOrNull() ?: quiet
    val hint = if (!keep || contrast(wantedHint, keySeen) >= MIN_TEXT_CONTRAST) wantedHint else keyInk
    val strip = look.stripHex.colorOrNull()?.copy(alpha = 1f) ?: Color.Transparent
    val borderColor = look.borderHex.colorOrNull()
    return copy(
        key = keyFill, fnKey = fnFill, ink = keyInk, ink2 = quiet, accent = enter,
        onAccent = if (keep) readableOn(enter, wantedOnEnter) else wantedOnEnter,
        keyBackground = background,
        round = if (photo != null) round else fnFill.takeIf { it.alpha > 0f && contrast(bare, it.compositeOver(bed)) >= MIN_TEXT_CONTRAST } ?: bare.copy(alpha = 0.10f),
        photo = photo?.copy(protect = keep),
        fnInk = fnInk, bareInk = bare, hint = hint.copy(alpha = look.hintStrength.coerceIn(0.3f, 1f)),
        strip = strip,
        stripInk = if (strip.alpha == 0f) bare else if (keep) readableOn(strip, wantedInk) else wantedInk,
        trail = look.trailHex.colorOrNull() ?: enter,
        style = KeyStyle(
            outline = KeyOutline.fromRaw(look.keyOutline) ?: KeyOutline.SOFT,
            gloss = fill == KeyFill.GLOSS,
            border = borderColor ?: bare.copy(alpha = 0.5f),
            borderDp = when {
                look.keyBorderDp >= 0f -> look.keyBorderDp
                fill == KeyFill.OUTLINE -> 1.2f
                borderColor != null -> 1f
                else -> 0f
            },
            shadowDp = if (look.keyShadowDp >= 0f) look.keyShadowDp else if (fill == KeyFill.GLOSS) 2f else -1f,
            enterBackground = fill != KeyFill.TEXT_ONLY,
            press = PressEffect.fromRaw(look.pressEffect),
            pressSpeed = look.pressSpeed.coerceIn(0.5f, 2f),
            labelCase = LabelCase.fromRaw(look.labelCase),
            labelOffsetDp = look.labelOffsetDp
        )
    )
}

private val DEFAULT = LookPrefs()

private fun shaped(color: Color, bed: Color, fill: KeyFill?, opacity: Float): Color {
    val base = when (fill) {
        KeyFill.SOLID, KeyFill.GLOSS -> color.compositeOver(bed)
        KeyFill.CLEAR -> if (color.alpha < 1f) color else color.copy(alpha = 0.45f)
        KeyFill.OUTLINE -> return color.copy(alpha = 0f)
        else -> color
    }
    return if (opacity >= 0f) base.copy(alpha = opacity.coerceIn(0f, 1f)) else base
}

/**
 * Chọn màu chữ đọc được. Trên ảnh, lớp phủ [veil] (đen hoặc trắng) sẽ đậm dần tới khi chữ rõ,
 * nên chữ trên phím trong phải cùng phía sáng tối với [themeInk].
 */
private class Readable(val bed: Color, val overPhoto: Boolean, val veil: Color, val themeInk: Color, val keep: Boolean) {
    /** Lớp phủ đậm nhất có thể, trên điểm ảnh khó nhất. */
    private val deepest = veil.copy(alpha = 0.92f).compositeOver(if (veil == Color.Black) Color.White else Color.Black)

    fun onBed(wanted: Color): Color = when {
        !keep -> wanted
        !overPhoto -> readableOn(bed, wanted)
        contrast(wanted, veil) >= 7f -> wanted
        else -> themeInk
    }

    fun onKey(fill: Color, hasBackground: Boolean, wanted: Color, bare: Color): Pair<Color, Color> {
        if (!keep) return fill to wanted
        if (!hasBackground || fill.alpha == 0f) return fill to bare
        if (!overPhoto || fill.alpha == 1f) return fill to readableOn(fill.compositeOver(bed), wanted)
        if (contrast(bare, fill.compositeOver(deepest)) >= OVER_PHOTO) return fill to bare
        // Lớp phủ không cứu được: chọn chữ theo màu phím rồi cho phím đặc dần tới khi rõ trên mọi ảnh.
        val solid = fill.copy(alpha = 1f)
        val ink = readableOn(solid, wanted)
        var alpha = fill.alpha
        while (alpha < 1f && minOf(contrast(ink, solid.copy(alpha = alpha).compositeOver(Color.Black)), contrast(ink, solid.copy(alpha = alpha).compositeOver(Color.White))) < MIN_TEXT_CONTRAST) {
            alpha += 0.05f
        }
        return solid.copy(alpha = alpha.coerceAtMost(1f)) to ink
    }
}

/**
 * Bộ màu cho bảng và thanh nằm thẳng trên nền: chữ là [text]. Người dùng có thể tô phím trắng trên nền đen,
 * khi đó chữ trên phím không dùng lại được cho phần này.
 */
fun LuminaTokens.onBed(text: Color = bareInk): LuminaTokens {
    if (text == ink && text == fnInk && key.alpha > 0f) return this
    // Ô nổi lên bằng chính màu chữ; chữ vừa đủ rõ thì ô ngả về phía ngược lại để không làm chữ chìm.
    val tint = if (contrast(text, text.copy(alpha = 0.10f).compositeOver(bed)) >= MIN_TEXT_CONTRAST) text else if (text.luminance() > 0.5f) Color.Black else Color.White
    return copy(
        ink = text, fnInk = text, bareInk = text, stripInk = text,
        ink2 = if (text == bareInk && contrast(ink2, bed) >= MIN_TEXT_CONTRAST) ink2 else text,
        key = tint.copy(alpha = 0.08f), fnKey = tint.copy(alpha = 0.06f), round = tint.copy(alpha = 0.10f), keyLine = Color.Transparent
    )
}
