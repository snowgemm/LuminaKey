package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.data.CommunityTheme
import com.example.data.CustomThemePreset
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.OneHandedMode
import com.example.data.ThemeMode
import com.example.ui.theme.LuminaThemeRow
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.themeChoice
import com.example.ui.theme.toHex

/** Phần cài đặt thuộc về vẻ ngoài. Màn hình Giao diện xem thử trên bản này rồi mới lưu. */
internal data class KeyboardLook(
    val themeMode: String,
    val presetId: String,
    val accentHex: String,
    val keyCornerDp: Double,
    val visualStyle: String,
    val photoPath: String,
    val photoDim: Float,
    val photoBlur: Float,
    val photoZoom: Float,
    val bedHex: String,
    val keyHex: String,
    val inkHex: String,
    val darkSurface: Boolean,
    val keyBackground: Boolean,
    val material: String,
    val shape: String,
    val gapDp: Float,
    val font: String,
    val fontPath: String,
    val fontName: String,
    val communityId: String
) {
    constructor(s: KeyboardSettings, p: GboardFeaturePrefs) : this(
        themeMode = s.themeMode, presetId = s.selectedPresetId, accentHex = s.customAccentHex, keyCornerDp = s.keyCornerRadiusDp,
        visualStyle = p.visualStyle, photoPath = p.wallpaperImagePath, photoDim = p.wallpaperDimAlpha, photoBlur = p.wallpaperBlurDp,
        photoZoom = p.wallpaperZoom, bedHex = p.wallpaperTintHex, keyHex = p.customKeyFillHex, inkHex = p.customKeyTextHex,
        darkSurface = p.customThemeDarkSurface, keyBackground = p.showKeyBorders, material = p.keyMaterialStyle, shape = p.keyShapeStyle,
        gapDp = p.keyGapDp, font = p.keyFontStyle, fontPath = p.customFontPath, fontName = p.customFontDisplayName,
        communityId = p.activeCommunityThemeId
    )

    fun applyTo(s: KeyboardSettings) = s.copy(
        themeMode = themeMode, selectedPresetId = presetId, customAccentHex = accentHex, keyCornerRadiusDp = keyCornerDp
    )

    fun applyTo(p: GboardFeaturePrefs) = p.copy(
        visualStyle = visualStyle, wallpaperImagePath = photoPath, wallpaperDimAlpha = photoDim, wallpaperBlurDp = photoBlur,
        wallpaperZoom = photoZoom, wallpaperTintHex = bedHex, customKeyFillHex = keyHex, customKeyTextHex = inkHex,
        customThemeDarkSurface = darkSurface, showKeyBorders = keyBackground, keyMaterialStyle = material, keyShapeStyle = shape,
        keyGapDp = gapDp, keyFontStyle = font, customFontPath = fontPath, customFontDisplayName = fontName,
        activeCommunityThemeId = communityId
    )

    val choice: ThemeChoice get() = themeChoice(applyTo(KeyboardSettings()), applyTo(GboardFeaturePrefs()))

    /** Màu tự chọn vẫn được giữ khi đổi sang chủ đề có sẵn, để quay lại được. */
    val hasOwnColors: Boolean get() = bedHex.isNotBlank()

    private fun plain(mode: ThemeMode) =
        copy(themeMode = mode.name, visualStyle = KeyboardVisualStyle.LIQUID_GLASS.name, communityId = "")

    fun withRow(row: LuminaThemeRow) = plain(ThemeMode.PRESET).copy(presetId = row.id)
    fun withSystem() = plain(ThemeMode.SYSTEM_DYNAMIC)
    fun withOwnColors() = plain(ThemeMode.CUSTOM)
    fun withPhoto() = copy(visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, communityId = "")

    /** Đổi một màu. Hai màu còn lại lấy từ chủ đề đang xem để bàn phím không đổi hẳn sang bộ khác. */
    fun withColors(from: LuminaTokens, bed: Color? = null, key: Color? = null, accent: Color? = null): KeyboardLook {
        val flatBed = from.bed.copy(alpha = 1f)
        // Phím trên ảnh trong mờ, nên lấy màu thật sự nhìn thấy.
        val keyColor = (key ?: from.key).compositeOver(flatBed)
        return withOwnColors().copy(
            bedHex = (bed ?: flatBed).toHex(),
            keyHex = keyColor.toHex(),
            accentHex = (accent ?: from.accent).toHex(),
            inkHex = "",
            darkSurface = keyColor.luminance() < 0.18f
        )
    }

    fun withPreset(preset: CustomThemePreset) = withOwnColors().copy(
        accentHex = preset.accentHex, bedHex = preset.tintHex, keyHex = "", inkHex = "", darkSurface = preset.darkSurface
    )

    fun withCommunity(theme: CommunityTheme) = withOwnColors().copy(
        accentHex = theme.accentHex, bedHex = theme.tintHex, keyHex = theme.keyFillHex, inkHex = theme.keyTextHex,
        darkSurface = theme.darkSurface, shape = KeyShapeStyle.fromRaw(theme.keyShapeStyle).name,
        material = KeyMaterialStyle.fromRaw(theme.keyMaterialStyle).name,
        font = KeyFontStyle.fromRaw(theme.keyFontStyle).name, fontPath = "", communityId = theme.id
    )

    /** Về mặc định, nhưng giữ ảnh riêng và màu tự chọn để còn quay lại được. */
    fun reset() = Default.copy(
        photoPath = photoPath, bedHex = bedHex, keyHex = keyHex, accentHex = accentHex, inkHex = inkHex, darkSurface = darkSurface
    )

    fun withFontOf(other: KeyboardLook) = copy(font = other.font, fontPath = other.fontPath, fontName = other.fontName)

    fun withKeyBackground(on: Boolean) = copy(keyBackground = on, material = KeyMaterialStyle.LIQUID_GLASS.name)

    companion object {
        val Default = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs())
    }
}

/** Bản xem thử nằm đúng chỗ bàn phím thật nên bỏ các kiểu đặt khác. */
internal fun GboardFeaturePrefs.docked() = copy(floatingKeyboardMode = false, splitKeyboardMode = false, bottomLiftDp = 0)
internal fun KeyboardSettings.docked() = copy(oneHandedMode = OneHandedMode.NONE.name, hapticFeedback = false)
