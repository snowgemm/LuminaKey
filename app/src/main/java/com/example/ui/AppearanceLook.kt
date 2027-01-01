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

    /**
     * Xóa ảnh nền riêng:
     * - Nếu đang dùng ảnh nền này làm giao diện chính thì quay về giao diện mặc định ([LuminaThemes.default] = a_luc).
     * - Nếu đang dùng giao diện khác (không phải ảnh) thì giữ nguyên giao diện đó, chỉ dọn đường dẫn ảnh cũ.
     */
    fun withDeletedPhoto(): KeyboardLook {
        val base = if (choice == ThemeChoice.Photo) withRow(com.example.ui.theme.LuminaThemes.default) else this
        return base.with(
            prefs = base.p.copy(
                wallpaperImagePath = "",
                look = base.p.look.copy(photoAdjusted = false, photoTintHex = "")
            )
        )
    }

    /**
     * Xóa bộ màu tự chọn ("Của bạn"):
     * - Nếu đang dùng bộ màu tự chọn thì quay về giao diện mặc định ([LuminaThemes.default] = a_luc).
     * - Nếu đang dùng giao diện khác (ví dụ ảnh riêng hoặc preset) thì giữ nguyên giao diện đó, chỉ dọn màu tùy chỉnh cũ.
     */
    fun withDeletedOwnColors(): KeyboardLook {
        val base = if (choice == ThemeChoice.Custom) withRow(com.example.ui.theme.LuminaThemes.default) else this
        return base.with(
            settings = base.s.copy(customAccentHex = KeyboardSettings().customAccentHex),
            prefs = base.p.copy(
                wallpaperTintHex = "",
                customKeyFillHex = "",
                customKeyTextHex = "",
                customThemeDarkSurface = false,
                look = base.p.look.withoutColors()
            )
        )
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

private fun KeyboardLook.sameVisualPhotoAs(other: KeyboardLook): Boolean =
    choice == ThemeChoice.Photo &&
        other.choice == ThemeChoice.Photo &&
        p.wallpaperImagePath.isNotBlank() &&
        p.wallpaperImagePath == other.p.wallpaperImagePath &&
        p.wallpaperDimAlpha == other.p.wallpaperDimAlpha &&
        p.keyShapeStyle == other.p.keyShapeStyle &&
        p.keyMaterialStyle == other.p.keyMaterialStyle &&
        p.keyFontStyle == other.p.keyFontStyle &&
        p.customFontPath == other.p.customFontPath &&
        p.showKeyBorders == other.p.showKeyBorders &&
        p.look == other.p.look &&
        s.keyCornerRadiusDp == other.s.keyCornerRadiusDp

private fun KeyboardLook.sameVisualCustomAs(other: KeyboardLook): Boolean =
    choice == ThemeChoice.Custom &&
        other.choice == ThemeChoice.Custom &&
        p.wallpaperTintHex.equals(other.p.wallpaperTintHex, ignoreCase = true) &&
        s.customAccentHex.equals(other.s.customAccentHex, ignoreCase = true) &&
        p.customKeyFillHex.equals(other.p.customKeyFillHex, ignoreCase = true) &&
        p.customKeyTextHex.equals(other.p.customKeyTextHex, ignoreCase = true) &&
        p.customThemeDarkSurface == other.p.customThemeDarkSurface &&
        p.keyShapeStyle == other.p.keyShapeStyle &&
        p.keyMaterialStyle == other.p.keyMaterialStyle &&
        p.keyFontStyle == other.p.keyFontStyle &&
        p.customFontPath == other.p.customFontPath &&
        p.showKeyBorders == other.p.showKeyBorders &&
        p.look == other.p.look &&
        s.keyCornerRadiusDp == other.s.keyCornerRadiusDp

/**
 * Tạo danh sách thẻ cho carousel Giao diện, loại bỏ hoàn toàn tình trạng nhân đôi
 * giữa thẻ tạm ("Ảnh riêng" / "Của bạn") và thẻ đã lưu ("saved:<id>").
 */
internal fun buildLookCards(
    look: KeyboardLook,
    savedLooks: List<SavedLook>,
    dark: Boolean,
    dynamic: LuminaTokens?
): List<LookCard> = buildList {
    fun put(key: String, name: String, next: KeyboardLook, spoken: String = name) =
        add(LookCard(key, name, spoken, next, next.tokens(dark, dynamic)))

    val choice = look.choice
    com.example.ui.theme.LuminaThemes.all.forEach { row ->
        val same = com.example.ui.theme.LuminaThemes.all.filter { it.name == row.name }
        val at = same.indexOf(row)
        val next = if (choice == ThemeChoice.Row(row)) look else look.withRow(row)
        put(row.id, row.name, next, if (at == 0) row.name else "${row.name} ${at + 1}")
    }
    if (dynamic != null) put("system", "Theo máy", if (choice == ThemeChoice.System) look else look.withSystem())

    val uniqueSaved = savedLooks.distinctBy { it.id }
    val savedEntries = uniqueSaved.map { saved -> saved to look.withSaved(saved) }

    val photoPath = look.p.wallpaperImagePath
    if (photoPath.isNotBlank()) {
        val photoCandidate = if (choice == ThemeChoice.Photo) look else look.withPhoto()
        val photoAlreadySaved = savedEntries.any { (saved, savedLook) ->
            savedLook == photoCandidate ||
                savedLook.sameVisualPhotoAs(photoCandidate) ||
                (choice != ThemeChoice.Photo &&
                    saved.prefs.visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER.name &&
                    saved.prefs.wallpaperImagePath == photoPath)
        }
        if (!photoAlreadySaved) {
            put("photo", "Ảnh riêng", photoCandidate)
        }
    }

    if (choice == ThemeChoice.Custom || look.hasOwnColors) {
        val ownCandidate = if (choice == ThemeChoice.Custom) look else look.withOwnColors()
        val ownAlreadySaved = savedEntries.any { (saved, savedLook) ->
            savedLook == ownCandidate ||
                savedLook.sameVisualCustomAs(ownCandidate) ||
                (choice != ThemeChoice.Custom &&
                    themeChoice(saved.settings, saved.prefs) == ThemeChoice.Custom &&
                    saved.prefs.wallpaperTintHex.equals(look.p.wallpaperTintHex, ignoreCase = true) &&
                    saved.settings.customAccentHex.equals(look.s.customAccentHex, ignoreCase = true))
        }
        if (!ownAlreadySaved) {
            put("own", "Của bạn", ownCandidate)
        }
    }

    savedEntries.forEach { (saved, savedLook) ->
        put("saved:${saved.id}", saved.name, savedLook)
    }
}

/** Tìm vị trí thẻ khớp với [look] (ưu tiên khớp chính xác, rồi khớp trực quan theo ảnh/màu tùy chỉnh). */
internal fun findSelectedLookCardIndex(cards: List<LookCard>, look: KeyboardLook): Int {
    if (cards.isEmpty()) return 0
    val exact = cards.indexOfFirst { it.look == look }
    if (exact in cards.indices) return exact
    val visual = when (look.choice) {
        ThemeChoice.Photo -> cards.indexOfFirst { it.look.sameVisualPhotoAs(look) }
            .takeIf { it in cards.indices }
            ?: cards.indexOfFirst {
                it.look.choice == ThemeChoice.Photo && it.look.p.wallpaperImagePath == look.p.wallpaperImagePath
            }
        ThemeChoice.Custom -> cards.indexOfFirst { it.look.sameVisualCustomAs(look) }
            .takeIf { it in cards.indices }
            ?: cards.indexOfFirst {
                it.look.choice == ThemeChoice.Custom &&
                    it.look.p.wallpaperTintHex.equals(look.p.wallpaperTintHex, ignoreCase = true) &&
                    it.look.s.customAccentHex.equals(look.s.customAccentHex, ignoreCase = true)
            }
        else -> -1
    }
    return if (visual in cards.indices) visual else 0
}

internal data class LookDeleteOutcome(
    val nextPreview: KeyboardLook,
    val nextActive: KeyboardLook?,
    val filePathToDelete: String?
)

/**
 * Xử lý xóa một thẻ giao diện an toàn:
 * - Xóa thẻ KHÔNG đang dùng -> giữ nguyên giao diện đang hoạt động, chỉ dọn dữ liệu thừa của thẻ bị xóa.
 * - Xóa thẻ ĐANG dùng -> chuyển về [LuminaThemes.default] (a_luc), không rơi về c_den và không tự sinh lại thẻ ảo.
 * - Chỉ xóa tệp ảnh trên đĩa khi không còn giao diện nào khác tham chiếu tới tệp đó.
 */
internal fun resolveDeleteLookCard(
    cardKey: String,
    cardLook: KeyboardLook,
    preview: KeyboardLook,
    active: KeyboardLook,
    savedLooks: List<SavedLook>
): LookDeleteOutcome = when {
    cardKey == "photo" -> {
        val oldPath = cardLook.p.wallpaperImagePath
            .ifBlank { preview.p.wallpaperImagePath }
            .ifBlank { active.p.wallpaperImagePath }
        val nextActive = active.withDeletedPhoto()
        val nextPreview = if (preview == cardLook || preview.choice == ThemeChoice.Photo) {
            nextActive
        } else {
            preview.withDeletedPhoto()
        }
        val canDeleteFile = oldPath.isNotBlank() &&
            savedLooks.none { it.prefs.wallpaperImagePath == oldPath } &&
            nextActive.p.wallpaperImagePath != oldPath
        LookDeleteOutcome(
            nextPreview = nextPreview,
            nextActive = nextActive.takeIf { it != active },
            filePathToDelete = oldPath.takeIf { canDeleteFile }
        )
    }
    cardKey == "own" -> {
        val nextActive = active.withDeletedOwnColors()
        val nextPreview = if (preview == cardLook || preview.choice == ThemeChoice.Custom) {
            nextActive
        } else {
            preview.withDeletedOwnColors()
        }
        LookDeleteOutcome(
            nextPreview = nextPreview,
            nextActive = nextActive.takeIf { it != active },
            filePathToDelete = null
        )
    }
    cardKey.startsWith("saved:") -> {
        val savedId = cardKey.removePrefix("saved:")
        val deleted = savedLooks.firstOrNull { it.id == savedId }
        val remaining = savedLooks.filterNot { it.id == savedId }
        val deletedPath = deleted?.prefs?.wallpaperImagePath.orEmpty()
        val wasActive = active == cardLook ||
            (deleted != null && active.wears(deleted)) ||
            active.sameVisualPhotoAs(cardLook) ||
            active.sameVisualCustomAs(cardLook)
        if (wasActive) {
            var fallback = active.withRow(com.example.ui.theme.LuminaThemes.default)
            if (deletedPath.isNotBlank() &&
                fallback.p.wallpaperImagePath == deletedPath &&
                remaining.none { it.prefs.wallpaperImagePath == deletedPath }
            ) {
                fallback = fallback.withDeletedPhoto()
            }
            if (deleted != null &&
                themeChoice(deleted.settings, deleted.prefs) == ThemeChoice.Custom &&
                fallback.p.wallpaperTintHex.equals(deleted.prefs.wallpaperTintHex, ignoreCase = true) &&
                remaining.none { it.prefs.wallpaperTintHex.equals(deleted.prefs.wallpaperTintHex, ignoreCase = true) }
            ) {
                fallback = fallback.withDeletedOwnColors()
            }
            val canDeleteFile = deletedPath.isNotBlank() &&
                remaining.none { it.prefs.wallpaperImagePath == deletedPath } &&
                fallback.p.wallpaperImagePath != deletedPath
            LookDeleteOutcome(
                nextPreview = fallback,
                nextActive = fallback,
                filePathToDelete = deletedPath.takeIf { canDeleteFile }
            )
        } else {
            var cleanedActive = active
            if (cleanedActive.choice != ThemeChoice.Photo &&
                deletedPath.isNotBlank() &&
                cleanedActive.p.wallpaperImagePath == deletedPath &&
                remaining.none { it.prefs.wallpaperImagePath == deletedPath }
            ) {
                cleanedActive = cleanedActive.withDeletedPhoto()
            }
            val canDeleteFile = deletedPath.isNotBlank() &&
                remaining.none { it.prefs.wallpaperImagePath == deletedPath } &&
                cleanedActive.p.wallpaperImagePath != deletedPath
            LookDeleteOutcome(
                nextPreview = cleanedActive,
                nextActive = cleanedActive.takeIf { it != active },
                filePathToDelete = deletedPath.takeIf { canDeleteFile }
            )
        }
    }
    else -> LookDeleteOutcome(nextPreview = preview, nextActive = null, filePathToDelete = null)
}
