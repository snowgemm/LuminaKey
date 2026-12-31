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
import com.example.data.Palette
import com.example.data.SavedLook
import com.example.data.ThemeMode
import com.example.data.withLookOf
import com.example.ui.options.Choices
import com.example.ui.theme.LuminaThemeRow
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.themeChoice
import com.example.ui.theme.toHex

/** Rung, tiếng, chiều cao: chỉnh ở cùng màn hình nhưng không thuộc về một giao diện đã lưu. */
private fun GboardFeaturePrefs.withTouchOf(o: GboardFeaturePrefs) = copy(
    keypressSoundEnabled = o.keypressSoundEnabled, keypressVolume = o.keypressVolume, keySoundProfile = o.keySoundProfile,
    vibrationStrength = o.vibrationStrength, vibrationDurationMs = o.vibrationDurationMs, bottomLiftDp = o.bottomLiftDp, sideMarginDp = o.sideMarginDp,
    keys = keys.copy(
        landscapeHeight = o.keys.landscapeHeight, soundPath = o.keys.soundPath, soundName = o.keys.soundName,
        spaceVibration = o.keys.spaceVibration, spaceVibrationMs = o.keys.spaceVibrationMs,
        deleteVibration = o.keys.deleteVibration, deleteVibrationMs = o.keys.deleteVibrationMs
    )
)

private fun KeyboardSettings.withTouchOf(o: KeyboardSettings) = copy(keyboardHeightScale = o.keyboardHeightScale, hapticFeedback = o.hapticFeedback)

/**
 * Phần cài đặt mà tab Giao diện chỉnh. Xem thử trên bản này rồi mới lưu.
 * Mọi trường khác giữ mặc định, nên hai bản bằng nhau nghĩa là trông và chạm giống hệt nhau.
 */
@ConsistentCopyVisibility
internal data class KeyboardLook private constructor(val p: GboardFeaturePrefs, val s: KeyboardSettings) {
    fun applyTo(settings: KeyboardSettings) = settings.withLookOf(s).withTouchOf(s)
    fun applyTo(prefs: GboardFeaturePrefs) = prefs.withLookOf(p).withTouchOf(p)

    val choice: ThemeChoice get() = themeChoice(s, p)

    /** Màu tự chọn vẫn được giữ khi đổi sang chủ đề có sẵn, để quay lại được. */
    val hasOwnColors: Boolean get() = p.wallpaperTintHex.isNotBlank()

    private fun with(settings: KeyboardSettings = s, prefs: GboardFeaturePrefs = p) = KeyboardLook(settings, prefs)

    /** Đổi nền thì bỏ màu riêng từng phần: chúng được chọn cho nền cũ. */
    private fun plain(mode: ThemeMode) = with(
        s.copy(themeMode = mode.name),
        p.copy(visualStyle = KeyboardVisualStyle.LIQUID_GLASS.name, activeCommunityThemeId = "", look = p.look.withoutColors().copy(photoAdjusted = false))
    )

    fun withRow(row: LuminaThemeRow) = plain(ThemeMode.PRESET).let { it.with(settings = it.s.copy(selectedPresetId = row.id)) }
    fun withSystem() = plain(ThemeMode.SYSTEM_DYNAMIC)
    fun withOwnColors() = plain(ThemeMode.CUSTOM)
    fun withPhoto(path: String = p.wallpaperImagePath) = with(
        prefs = p.copy(
            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, wallpaperImagePath = path, activeCommunityThemeId = "", look = p.look.withoutColors()
        )
    )

    private fun custom(accent: String, bed: String, key: String, ink: String, dark: Boolean) = withOwnColors().let {
        it.with(
            it.s.copy(customAccentHex = accent),
            it.p.copy(wallpaperTintHex = bed, customKeyFillHex = key, customKeyTextHex = ink, customThemeDarkSurface = dark)
        )
    }

    /** Nền thành một màu phẳng. Các màu còn lại lấy từ những gì đang thấy để bàn phím không đổi hẳn sang bộ khác. */
    fun withBed(from: LuminaTokens, bed: Color): KeyboardLook {
        val flatBed = from.bed.copy(alpha = 1f)
        // Phím trên ảnh trong mờ, nên lấy màu thật sự nhìn thấy.
        val keyColor = from.key.compositeOver(flatBed)
        val kept = p.look
        return custom(from.accent.toHex(), bed.toHex(), keyColor.toHex(), "", keyColor.luminance() < 0.18f).let {
            it.with(prefs = it.p.copy(look = it.p.look.copy(stripHex = kept.stripHex, trailHex = kept.trailHex, borderHex = kept.borderHex)))
        }
    }

    fun withPalette(c: Palette) = custom(c.accent, c.bed, c.key, c.ink, c.dark).let {
        it.with(prefs = it.p.copy(look = it.p.look.copy(fnHex = c.fn, hintHex = c.ink2, onEnterHex = c.onAccent)))
    }

    fun wears(c: Palette): Boolean = withPalette(c) == this

    fun withPreset(preset: CustomThemePreset) = custom(preset.accentHex, preset.tintHex, "", "", preset.darkSurface)

    fun withCommunity(theme: CommunityTheme) = custom(theme.accentHex, theme.tintHex, theme.keyFillHex, theme.keyTextHex, theme.darkSurface).let {
        it.with(
            prefs = it.p.copy(
                keyShapeStyle = KeyShapeStyle.fromRaw(theme.keyShapeStyle).name, keyMaterialStyle = KeyMaterialStyle.fromRaw(theme.keyMaterialStyle).name,
                keyFontStyle = KeyFontStyle.fromRaw(theme.keyFontStyle).name, customFontPath = "", activeCommunityThemeId = theme.id,
                look = it.p.look.copy(keyOutline = "", keyFill = "")
            )
        )
    }

    /** "Chỉ lấy màu và phím": giữ ảnh nền, font và hiệu ứng đang dùng. */
    fun withColorsAndKeys(o: KeyboardLook) = with(
        s.copy(themeMode = o.s.themeMode, selectedPresetId = o.s.selectedPresetId, customAccentHex = o.s.customAccentHex, keyCornerRadiusDp = o.s.keyCornerRadiusDp),
        p.copy(
            wallpaperTintHex = o.p.wallpaperTintHex, customKeyFillHex = o.p.customKeyFillHex, customKeyTextHex = o.p.customKeyTextHex,
            customThemeDarkSurface = o.p.customThemeDarkSurface, showKeyBorders = o.p.showKeyBorders, keyMaterialStyle = o.p.keyMaterialStyle,
            keyShapeStyle = o.p.keyShapeStyle, keyGapDp = o.p.keyGapDp, keyVerticalGapDp = o.p.keyVerticalGapDp, activeCommunityThemeId = "",
            look = o.p.look.copy(
                photoAdjusted = p.look.photoAdjusted, photoTintHex = p.look.photoTintHex, labelCase = p.look.labelCase,
                labelOffsetDp = p.look.labelOffsetDp, hintStrength = p.look.hintStrength, pressEffect = p.look.pressEffect,
                pressSpeed = p.look.pressSpeed, popupScale = p.look.popupScale
            )
        )
    )

    fun withSaved(saved: SavedLook) = with(s.withLookOf(saved.settings), p.withLookOf(saved.prefs))

    fun wears(saved: SavedLook): Boolean = withSaved(saved) == this

    fun withFont(style: String, path: String = "", name: String = "") =
        with(prefs = p.copy(keyFontStyle = style, customFontPath = path, customFontDisplayName = name))

    fun withLook(change: com.example.data.LookPrefs.() -> com.example.data.LookPrefs) = with(prefs = p.copy(look = p.look.change()))

    fun withLegacyColors(accent: String? = null, key: String? = null, ink: String? = null) = with(
        s.copy(customAccentHex = accent ?: s.customAccentHex),
        p.copy(customKeyFillHex = key ?: p.customKeyFillHex, customKeyTextHex = ink ?: p.customKeyTextHex)
    )

    /** Về mặc định, nhưng giữ ảnh riêng, màu tự chọn, rung và tiếng để còn quay lại được. */
    fun reset() = with(
        s.withLookOf(KeyboardSettings()).copy(customAccentHex = s.customAccentHex),
        p.withLookOf(GboardFeaturePrefs()).copy(
            wallpaperImagePath = p.wallpaperImagePath, wallpaperTintHex = p.wallpaperTintHex, customKeyFillHex = p.customKeyFillHex,
            customKeyTextHex = p.customKeyTextHex, customThemeDarkSurface = p.customThemeDarkSurface
        )
    )

    /** Xóa hẳn ảnh nền riêng và quay về giao diện mặc định. */
    fun withDeletedPhoto(): KeyboardLook {
        val fallbackRow = com.example.ui.theme.LuminaThemes.all.first()
        return withRow(fallbackRow).let {
            it.with(
                prefs = it.p.copy(
                    wallpaperImagePath = "",
                    look = it.p.look.copy(photoAdjusted = false, photoTintHex = "")
                )
            )
        }
    }

    /** Xóa hẳn bộ màu tự chọn ("Của bạn") và quay về giao diện mặc định. */
    fun withDeletedOwnColors(): KeyboardLook {
        val fallbackRow = com.example.ui.theme.LuminaThemes.all.first()
        return withRow(fallbackRow).let {
            it.with(
                settings = it.s.copy(customAccentHex = KeyboardSettings().customAccentHex),
                prefs = it.p.copy(
                    wallpaperTintHex = "",
                    customKeyFillHex = "",
                    customKeyTextHex = "",
                    customThemeDarkSurface = false,
                    look = it.p.look.withoutColors()
                )
            )
        }
    }

    /** Chuẩn hóa màu thực tế khi đăng lên cộng đồng để thẻ xem trước khớp đúng bàn phím đang chọn. */
    fun withResolvedColorsForPublish(tokens: LuminaTokens): KeyboardLook {
        val flatBed = tokens.bed.copy(alpha = 1f)
        val flatKey = tokens.key.compositeOver(flatBed).copy(alpha = 1f)
        val flatInk = tokens.ink.copy(alpha = 1f)
        val flatAccent = tokens.accent.copy(alpha = 1f)
        val isPhoto = choice == ThemeChoice.Photo
        val nextSettings = s.copy(
            themeMode = if (isPhoto) ThemeMode.CUSTOM.name else s.themeMode,
            selectedPresetId = if (isPhoto) "" else s.selectedPresetId,
            customAccentHex = if (isPhoto || s.themeMode != ThemeMode.CUSTOM.name || s.customAccentHex.isBlank()) {
                flatAccent.toHex()
            } else {
                s.customAccentHex
            }
        )
        val nextPrefs = p.copy(
            wallpaperTintHex = if (isPhoto || p.wallpaperTintHex.isBlank()) flatBed.toHex() else p.wallpaperTintHex,
            customKeyFillHex = if (isPhoto || p.customKeyFillHex.isBlank()) flatKey.toHex() else p.customKeyFillHex,
            customKeyTextHex = if (isPhoto || p.customKeyTextHex.isBlank()) flatInk.toHex() else p.customKeyTextHex,
            customThemeDarkSurface = tokens.isDark
        )
        return with(nextSettings, nextPrefs)
    }

    companion object {
        operator fun invoke(settings: KeyboardSettings, prefs: GboardFeaturePrefs) = KeyboardLook(
            GboardFeaturePrefs().withLookOf(prefs).withTouchOf(prefs), KeyboardSettings().withLookOf(settings).withTouchOf(settings)
        )

        operator fun invoke(choices: Choices) = invoke(choices.s, choices.p)
    }
}

/** Các bước đã làm trong màn hình chỉnh, tối đa [LIMIT] bước. */
internal data class LookHistory(
    val now: KeyboardLook,
    val past: List<KeyboardLook> = emptyList(),
    val next: List<KeyboardLook> = emptyList(),
    private val step: String = "",
    private val at: Long = 0L
) {
    /** Kéo một thanh tạo ra rất nhiều thay đổi nhỏ: cùng [name] và liền nhau thì gộp thành một bước. */
    fun push(name: String, look: KeyboardLook, time: Long): LookHistory = when {
        look == now -> this
        name == step && time - at < MERGE_MS -> copy(now = look, next = emptyList(), at = time)
        else -> LookHistory(look, (past + now).takeLast(LIMIT), emptyList(), name, time)
    }

    fun undo(): LookHistory = if (past.isEmpty()) this else LookHistory(past.last(), past.dropLast(1), next + now)
    fun redo(): LookHistory = if (next.isEmpty()) this else LookHistory(next.last(), past + now, next.dropLast(1))

    companion object {
        const val LIMIT = 30
        const val MERGE_MS = 900L
    }
}

/** Bản xem thử nằm đúng chỗ bàn phím thật nên bỏ các kiểu đặt khác. */
internal fun GboardFeaturePrefs.docked() = copy(floatingKeyboardMode = false, splitKeyboardMode = false, bottomLiftDp = 0)
internal fun KeyboardSettings.docked() = copy(oneHandedMode = OneHandedMode.NONE.name, hapticFeedback = false)
