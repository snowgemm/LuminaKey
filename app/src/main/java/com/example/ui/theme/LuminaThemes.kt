package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyMaterialStyle
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.ThemeMode

data class LuminaThemeRow(
    val id: String,
    val name: String,
    val light: LuminaTokens,
    /** Chỉ Đèn vàng có bản tối riêng, các chủ đề khác giữ một màu cả ngày. */
    val dark: LuminaTokens = light
)

private fun row(bed: Long, key: Long, fn: Long, ink: Long, ink2: Long, accent: Long, onAccent: Long) = LuminaTokens(
    bed = Color(bed), key = Color(key), fnKey = Color(fn), ink = Color(ink), ink2 = Color(ink2),
    accent = Color(accent), onAccent = Color(onAccent)
)

object LuminaThemes {
    val denVang = LuminaThemeRow(
        id = "den_vang",
        name = "Đèn vàng",
        light = row(0xFFE3E7EA, 0xFFFFFFFF, 0xFFCBD2D7, 0xFF17202A, 0xFF5A6671, 0xFFF6B81A, 0xFF1B1603),
        dark = row(0xFF1A1F24, 0xFF323A42, 0xFF252C32, 0xFFEDF1F4, 0xFF9AA6B0, 0xFFFFC53D, 0xFF1B1603)
    )
    val all: List<LuminaThemeRow> = listOf(
        denVang,
        LuminaThemeRow("men_lam", "Men lam", row(0xFFDDE5F1, 0xFFFFFFFF, 0xFFC2CFE4, 0xFF12234A, 0xFF4F6188, 0xFF2450B2, 0xFFFFFFFF)),
        LuminaThemeRow("la_chuoi", "Lá chuối", row(0xFFDEE8DD, 0xFFFFFFFF, 0xFFC3D3C1, 0xFF15291A, 0xFF516A56, 0xFF2F7A3F, 0xFFFFFFFF)),
        LuminaThemeRow("gach_nung", "Gạch nung", row(0xFFEDE1DC, 0xFFFFFFFF, 0xFFDCC7BF, 0xFF33170F, 0xFF7B574C, 0xFFB3422A, 0xFFFFFFFF)),
        LuminaThemeRow("hoa_sen", "Hoa sen", row(0xFFF2E1E8, 0xFFFFFFFF, 0xFFE2C6D2, 0xFF3A1526, 0xFF80586A, 0xFFB93A6B, 0xFFFFFFFF)),
        LuminaThemeRow("than", "Than", row(0xFF000000, 0xFF1D1F22, 0xFF121416, 0xFFF2F4F5, 0xFFA0A7AD, 0xFFF2F4F5, 0xFF000000))
    )

    /** Màu của app cài đặt, luôn là Đèn vàng và theo chế độ sáng tối của máy. */
    val appLight = row(0xFFF4F6F7, 0xFFFFFFFF, 0xFFDEE1E4, 0xFF17202A, 0xFF55616D, 0xFFF6B81A, 0xFF1B1603)
    val appDark = row(0xFF111518, 0xFF1C2227, 0xFF24292D, 0xFFEDF1F4, 0xFF9AA6B0, 0xFFFFC53D, 0xFF1B1603)

    /** Nền phím mờ chỉ có ở chủ đề ảnh. bed là màu nền của các bảng khi không vẽ ảnh. */
    val photo = LuminaTokens(
        bed = Color(0xFF14181C),
        key = Color.Black.copy(alpha = 0.34f),
        fnKey = Color.Black.copy(alpha = 0.56f),
        ink = Color.White,
        ink2 = Color(0xFFDCE2E7),
        accent = Color(0xFFFFC53D),
        onAccent = Color(0xFF1B1603),
        isPhoto = true
    )

    /** Mã chủ đề đời trước quy về chủ đề gần màu nhất. */
    fun byId(id: String): LuminaThemeRow {
        val current = when (id) {
            "arctic_crystal", "aurora_prism" -> "men_lam"
            "jade_mist", "matcha_highland" -> "la_chuoi"
            "tet_blossom" -> "gach_nung"
            "lotus_pink" -> "hoa_sen"
            "obsidian_liquid" -> "than"
            else -> id
        }
        return all.firstOrNull { it.id == current } ?: denVang
    }
}

/** Lựa chọn giao diện đang lưu, đọc cả giá trị của các bản cũ. */
sealed interface ThemeChoice {
    data class Row(val row: LuminaThemeRow) : ThemeChoice
    data object System : ThemeChoice
    data object Photo : ThemeChoice
    data object Custom : ThemeChoice
}

fun themeChoice(settings: KeyboardSettings, prefs: GboardFeaturePrefs): ThemeChoice = when {
    prefs.visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER.name && prefs.wallpaperImagePath.isNotBlank() -> ThemeChoice.Photo
    prefs.visualStyle == KeyboardVisualStyle.OLED_DARK.name -> ThemeChoice.Row(LuminaThemes.byId("than"))
    prefs.visualStyle == KeyboardVisualStyle.HIGH_CONTRAST.name -> ThemeChoice.Row(LuminaThemes.denVang)
    else -> when (ThemeMode.fromRaw(settings.themeMode)) {
        ThemeMode.SYSTEM_DYNAMIC -> ThemeChoice.System
        ThemeMode.PRESET -> ThemeChoice.Row(LuminaThemes.byId(settings.selectedPresetId))
        ThemeMode.CUSTOM -> ThemeChoice.Custom
    }
}

/** [dynamic] là màu Material You của máy, null trên Android 11 trở xuống. */
fun resolveKeyboardTokens(
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    systemDark: Boolean,
    dynamic: LuminaTokens? = null
): LuminaTokens {
    val base = when (val choice = themeChoice(settings, prefs)) {
        ThemeChoice.Photo -> LuminaThemes.photo
        ThemeChoice.System -> dynamic ?: LuminaThemes.denVang.pick(systemDark)
        ThemeChoice.Custom -> customTokens(settings, prefs)
        is ThemeChoice.Row -> choice.row.pick(systemDark)
    }
    val hasKeyBackground = prefs.showKeyBorders &&
        KeyMaterialStyle.fromRaw(prefs.keyMaterialStyle) != KeyMaterialStyle.BORDERLESS
    return base.copy(keyBackground = hasKeyBackground)
}

fun LuminaThemeRow.pick(systemDark: Boolean): LuminaTokens = if (systemDark) dark else light

private fun customTokens(settings: KeyboardSettings, prefs: GboardFeaturePrefs): LuminaTokens {
    val base = LuminaThemes.denVang.pick(prefs.customThemeDarkSurface)
    return deriveTokens(
        bed = parseHexColor(prefs.wallpaperTintHex, base.bed),
        key = parseHexColor(prefs.customKeyFillHex, base.key),
        accent = parseHexColor(settings.customAccentHex, base.accent),
        wantedInk = parseHexColor(prefs.customKeyTextHex, base.ink)
    )
}

/** Dựng đủ bộ màu từ ba màu tự chọn, luôn giữ chữ đọc được. */
fun deriveTokens(bed: Color, key: Color, accent: Color, wantedInk: Color): LuminaTokens {
    val solidKey = key.copy(alpha = 1f)
    val solidAccent = accent.copy(alpha = 1f)
    val ink = readableOn(solidKey, wantedInk.copy(alpha = 1f))
    val safeBed = settle(bed.copy(alpha = 1f), solidKey, ink)
    val dark = ink.luminance() > 0.5f
    val fn = settle(lerp(safeBed, ink, if (dark) 0.06f else 0.12f), solidKey, ink)
    return LuminaTokens(
        bed = safeBed,
        key = solidKey,
        fnKey = fn,
        ink = ink,
        ink2 = settle(settle(lerp(ink, safeBed, 0.35f), ink, safeBed), ink, solidKey),
        accent = solidAccent,
        onAccent = readableOn(solidAccent, Color(0xFF1B1603))
    )
}

/** Độ phủ đen nhỏ nhất để chữ đọc được trên điểm sáng nhất của ảnh. [wanted] là mức người dùng kéo. */
fun photoScrimAlpha(brightest: Color, ink: Color, wanted: Float): Float {
    var alpha = wanted.coerceIn(0f, 0.85f)
    while (alpha < 0.95f && contrast(ink, lerpSrgb(brightest, alpha)) < MIN_TEXT_CONTRAST) alpha += 0.02f
    return alpha
}

/** Màu còn lại sau khi phủ đen với độ đậm [scrim], trộn như Canvas trộn. */
fun lerpSrgb(color: Color, scrim: Float): Color {
    val keep = 1f - scrim
    return Color(color.red * keep, color.green * keep, color.blue * keep)
}
