package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.R
import com.example.data.DEFAULT_THEME_ID
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.ThemeMode

/** Một ảnh có sẵn. Thêm ảnh mới là thêm một tệp nen_*.webp và một dòng trong [LuminaThemes.all]. */
data class LuminaThemeRow(val id: String, val name: String, val tokens: LuminaTokens)

private fun flat(bed: Long, key: Long, fn: Long, ink: Long, ink2: Long, accent: Long, onAccent: Long) = LuminaTokens(
    bed = Color(bed), key = Color(key), fnKey = Color(fn), ink = Color(ink), ink2 = Color(ink2),
    accent = Color(accent), onAccent = Color(onAccent)
)

/** Phím trong mờ trên ảnh tối, chữ trắng. */
private fun darkKeys(photo: BedPhoto, accent: Color, onAccent: Color) = LuminaTokens(
    bed = Color.Black.copy(alpha = (photo.scrimTop + photo.scrimBottom) / 2f).compositeOver(photo.average),
    key = Color.White.copy(alpha = 0.17f),
    fnKey = Color.Black.copy(alpha = 0.26f),
    ink = Color.White,
    ink2 = Color(0xFFE2E8E5),
    accent = accent,
    onAccent = onAccent,
    round = Color.White.copy(alpha = 0.16f),
    keyLine = Color.White.copy(alpha = 0.14f),
    photo = photo
)

/** Phím trong mờ trên ảnh sáng, chữ nâu đậm. */
private fun lightKeys(photo: BedPhoto, accent: Color, onAccent: Color) = LuminaTokens(
    bed = Color.White.copy(alpha = photo.scrimTop).compositeOver(photo.average),
    key = Color.White.copy(alpha = 0.66f),
    fnKey = Color.White.copy(alpha = 0.38f),
    ink = Color(0xFF2A1710),
    ink2 = Color(0xFF52352A),
    accent = accent,
    onAccent = onAccent,
    round = Color.White.copy(alpha = 0.55f),
    photo = photo
)

/** Màu nhấn đi theo tên màu, không theo từng ảnh. */
private enum class Tone(val label: String, val accent: Long, val onAccent: Long) {
    GREEN("Lục", 0xFFFFC27A, 0xFF2A1A06),
    YELLOW("Vàng", 0xFFF6B81A, 0xFF1B1603),
    BLUE("Xanh", 0xFFA9CBFF, 0xFF0A1B33),
    PINK("Hồng", 0xFFB93A6B, 0xFFFFFFFF),
    BLACK("Đen", 0xFFF2F4F5, 0xFF101215)
}

private fun row(id: String, tone: Tone, res: Int, average: Long, light: Boolean = false, deep: Boolean = false): LuminaThemeRow {
    val photo = BedPhoto(
        res = res, average = Color(average),
        scrimTop = if (light) 0.10f else if (deep) 0.34f else 0.16f,
        scrimBottom = if (light) 0.10f else if (deep) 0.40f else 0.24f
    )
    val accent = Color(tone.accent)
    val onAccent = Color(tone.onAccent)
    return LuminaThemeRow(id, tone.label, if (light) lightKeys(photo, accent, onAccent) else darkKeys(photo, accent, onAccent))
}

object LuminaThemes {
    /** Các ảnh cùng màu đứng cạnh nhau, ảnh đầu là ảnh chính của màu đó. Lục mặc định nằm giữa để hai bên đều có thẻ. */
    val all: List<LuminaThemeRow> = listOf(
        row("c_den", Tone.BLACK, R.drawable.nen_c_den, 0xFF161617),
        row("b_den", Tone.BLACK, R.drawable.nen_b_den, 0xFF171718),
        row("d_den", Tone.BLACK, R.drawable.nen_d_den, 0xFF090B12),
        row(DEFAULT_THEME_ID, Tone.GREEN, R.drawable.nen_a_luc, 0xFF384B45),
        row("b_hong", Tone.PINK, R.drawable.nen_b_hong, 0xFFDBC0B8, light = true),
        row("d_xanh", Tone.BLUE, R.drawable.nen_d_xanh, 0xFF113D62),
        row("a_xanh", Tone.BLUE, R.drawable.nen_a_xanh, 0xFF45617D, deep = true),
        row("a_vang", Tone.YELLOW, R.drawable.nen_a_vang, 0xFF9D734A, deep = true),
        row("e_vang", Tone.YELLOW, R.drawable.nen_e_vang, 0xFF8B6034, deep = true),
        row("d_vang", Tone.YELLOW, R.drawable.nen_d_vang, 0xFFC8A16C, light = true)
    )
    val default: LuminaThemeRow = all.first { it.id == DEFAULT_THEME_ID }

    /** Nền phẳng cho màu tự chọn và cho máy không có màu theo hình nền. */
    val flatLight = flat(0xFFE3E7EA, 0xFFFFFFFF, 0xFFCBD2D7, 0xFF17202A, 0xFF505C67, 0xFFF6B81A, 0xFF1B1603)
    val flatDark = flat(0xFF1A1F24, 0xFF323A42, 0xFF252C32, 0xFFEDF1F4, 0xFFAAB5BE, 0xFFFFC53D, 0xFF1B1603)

    private val appLight = flat(0xFFF3F5F4, 0xFFFFFFFF, 0xFFE4E9E7, 0xFF14201D, 0xFF55655F, 0xFFFFC27A, 0xFF2A1A06)
    private val appDark = flat(0xFF0C1312, 0xFF19211F, 0xFF26302D, 0xFFEEF3F0, 0xFF9FB0AA, 0xFFFFC27A, 0xFF2A1A06)

    /** App theo sáng tối của máy, màu nhấn theo chủ đề bàn phím. Màu nhấn chìm vào nền thì dùng mực. */
    fun app(dark: Boolean, keyboard: LuminaTokens): LuminaTokens {
        val base = if (dark) appDark else appLight
        val visible = minOf(contrast(keyboard.accent, base.key), contrast(keyboard.accent, base.bed)) >= 1.4f
        return if (visible) base.copy(accent = keyboard.accent, onAccent = keyboard.onAccent) else base.copy(accent = base.ink, onAccent = base.bed)
    }

    fun userPhoto(prefs: GboardFeaturePrefs): LuminaTokens = darkKeys(
        BedPhoto(path = prefs.wallpaperImagePath).adjusted(prefs), Color(Tone.GREEN.accent), Color(Tone.GREEN.onAccent)
    )

    /** Mã chủ đề đời trước quy về ảnh gần màu nhất. */
    fun byId(id: String): LuminaThemeRow {
        val current = when (id) {
            "den_vang", "amber_glass" -> "a_vang"
            "men_lam", "arctic_crystal", "aurora_prism" -> "d_xanh"
            "la_chuoi", "jade_mist", "matcha_highland", "gach_nung", "tet_blossom" -> DEFAULT_THEME_ID
            "hoa_sen", "lotus_pink" -> "b_hong"
            "than", "obsidian_liquid" -> "c_den"
            else -> id
        }
        return all.firstOrNull { it.id == current } ?: default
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
    prefs.visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER.name &&
        prefs.wallpaperPresetId.isBlank() &&
        (prefs.wallpaperTintHex.isNotBlank() || settings.themeMode == ThemeMode.CUSTOM.name) -> ThemeChoice.Custom
    prefs.visualStyle == KeyboardVisualStyle.OLED_DARK.name -> ThemeChoice.Row(LuminaThemes.byId("c_den"))
    prefs.visualStyle == KeyboardVisualStyle.HIGH_CONTRAST.name -> ThemeChoice.Row(LuminaThemes.byId("c_den"))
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
        ThemeChoice.Photo -> LuminaThemes.userPhoto(prefs)
        ThemeChoice.System -> dynamic ?: if (systemDark) LuminaThemes.flatDark else LuminaThemes.flatLight
        ThemeChoice.Custom -> customTokens(settings, prefs)
        is ThemeChoice.Row -> choice.row.tokens.let { row ->
            if (prefs.look.photoAdjusted) row.copy(photo = row.photo?.adjusted(prefs)) else row
        }
    }
    return base.withLook(prefs)
}

private fun customTokens(settings: KeyboardSettings, prefs: GboardFeaturePrefs): LuminaTokens {
    val base = if (prefs.customThemeDarkSurface) LuminaThemes.flatDark else LuminaThemes.flatLight
    val bed = parseHexColor(prefs.wallpaperTintHex, base.bed)
    val key = parseHexColor(prefs.customKeyFillHex, base.key)
    val accent = parseHexColor(settings.customAccentHex, base.accent)
    val ink = parseHexColor(prefs.customKeyTextHex, base.ink)
    if (prefs.look.keepReadable) return deriveTokens(bed, key, accent, ink)
    return LuminaTokens(
        bed = bed.copy(alpha = 1f), key = key.copy(alpha = 1f), fnKey = lerp(bed, ink, 0.09f).copy(alpha = 1f), ink = ink, ink2 = lerp(ink, bed, 0.3f),
        accent = accent.copy(alpha = 1f), onAccent = readableOn(accent, Color(0xFF1B1603))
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
