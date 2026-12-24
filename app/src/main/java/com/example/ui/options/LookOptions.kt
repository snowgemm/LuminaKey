package com.example.ui.options

import com.example.data.KeyFill
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyOutline
import com.example.data.KeyShapeStyle
import com.example.data.KeySoundProfile
import com.example.data.KeysPrefs
import com.example.data.LabelCase
import com.example.data.LookPrefs
import com.example.data.PressEffect
import com.example.data.ThemeMode
import com.example.data.vibrationFor
import com.example.data.vibrationMsFor
import com.example.data.KeyKind
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyCorners
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.themeChoice

private const val AUTO = LookPrefs.AUTO
private val photo = Place(tab = EditorTab.PHOTO)
private val color = Place(tab = EditorTab.COLOR)
private val shape = Place(tab = EditorTab.KEYS)
private val corner = Place(tab = EditorTab.KEYS, tile = 1)
private val surface = Place(tab = EditorTab.KEYS, tile = 2)
private val room = Place(tab = EditorTab.KEYS, tile = 3)
private val text = Place(tab = EditorTab.TEXT, tile = 1)
private val hints = Place(tab = EditorTab.TEXT, tile = 2)
private val press = Place(tab = EditorTab.TOUCH)
private val sound = Place(tab = EditorTab.TOUCH, tile = 1)
private val buzz = Place(tab = EditorTab.TOUCH, tile = 2)

private fun Choices.tokens(): LuminaTokens = resolveKeyboardTokens(s, p, systemDark = false)

/** Lần đầu kéo một thanh khi đang dùng ảnh có sẵn: bắt đầu từ đúng những gì đang thấy. */
internal fun Choices.adjustPhoto(change: com.example.data.GboardFeaturePrefs.() -> com.example.data.GboardFeaturePrefs): Choices {
    val row = themeChoice(s, p) as? ThemeChoice.Row
    val start = if (row == null || p.look.photoAdjusted) p else p.copy(
        look = p.look.copy(photoAdjusted = true, photoTintHex = ""),
        wallpaperDimAlpha = row.row.tokens.photo?.let { (it.scrimTop + it.scrimBottom) / 2f } ?: 0.2f,
        wallpaperBlurDp = 0f, wallpaperZoom = 1f, wallpaperOffsetX = 0f, wallpaperOffsetY = 0f, wallpaperSaturation = 1f
    )
    return copy(p = start.change())
}

/** Ảnh có sẵn chưa chỉnh thì các số đã lưu chưa có hiệu lực. */
private fun Choices.live(untouched: Float, value: Float): Float =
    if (themeChoice(s, p) is ThemeChoice.Row && !p.look.photoAdjusted) untouched else value

private fun Choices.clearPhoto(change: com.example.data.GboardFeaturePrefs.() -> com.example.data.GboardFeaturePrefs) =
    if (themeChoice(s, p) is ThemeChoice.Row && !p.look.photoAdjusted) this else copy(p = p.change())

private val hasPhoto: (Choices) -> Boolean = { it.tokens().photo != null }

/** Độ phủ mặc định: ảnh có sẵn trở về mức của chính ảnh đó. */
private fun Choices.usualDim(): Float =
    (themeChoice(s, p) as? ThemeChoice.Row)?.row?.tokens?.photo?.let { (it.scrimTop + it.scrimBottom) / 2f } ?: Choices.Default.p.wallpaperDimAlpha

private fun Choices.usualBlur(): Float = if (themeChoice(s, p) is ThemeChoice.Row) 0f else Choices.Default.p.wallpaperBlurDp

internal val photoOptions: List<Option> = listOf(
    Special("photo_position", "Vị trí ảnh", "Kéo ảnh để đổi phần nhìn thấy", photo, "di chuyển ảnh", hasPhoto) { clearPhoto { copy(wallpaperOffsetX = 0f, wallpaperOffsetY = 0f) } },
    Slide("photo_zoom", "Phóng to ảnh", null, photo, 1f..2.2f, "", "%", 100f, shown = hasPhoto,
        get = { it.live(1f, it.p.wallpaperZoom) }, set = { adjustPhoto { copy(wallpaperZoom = it) } }, clear = { clearPhoto { copy(wallpaperZoom = 1f) } }),
    Slide("photo_dim", "Độ phủ lên ảnh", "Ảnh dịu đi để chữ nổi hơn", photo, 0.05f..0.85f, "làm tối ảnh nền", "%", 100f, shown = hasPhoto,
        get = { it.live(it.usualDim(), it.p.wallpaperDimAlpha) }, set = { adjustPhoto { copy(wallpaperDimAlpha = it) } },
        clear = { usualDim().let { dim -> clearPhoto { copy(wallpaperDimAlpha = dim) } } }),
    Slide("photo_blur", "Làm mờ ảnh", null, photo, 0f..24f, "nhòe", shown = hasPhoto,
        get = { it.live(0f, it.p.wallpaperBlurDp) }, set = { adjustPhoto { copy(wallpaperBlurDp = it) } },
        clear = { usualBlur().let { blur -> clearPhoto { copy(wallpaperBlurDp = blur) } } }),
    Slide("photo_vivid", "Độ rực màu", "0 là ảnh đen trắng", photo, 0f..1.8f, "bão hòa đen trắng", "%", 100f, shown = hasPhoto,
        get = { it.live(1f, it.p.wallpaperSaturation) }, set = { adjustPhoto { copy(wallpaperSaturation = it) } }, clear = { clearPhoto { copy(wallpaperSaturation = 1f) } }),
    Special("photo_tint", "Pha màu lên ảnh", "Phủ một lớp màu mỏng", photo, "nhuộm", hasPhoto) { look { copy(photoTintHex = "") } },
    Slide("photo_tint_strength", "Độ đậm màu pha", null, photo, 0f..0.85f, "nhuộm", "%", 100f, shown = { hasPhoto(it) && it.p.look.photoTintHex.isNotBlank() },
        get = { it.p.wallpaperTintAlpha }, set = { p { copy(wallpaperTintAlpha = it) } })
)

internal val colorOptions: List<Option> = listOf(
    Special("colors", "Bảng màu và màu từng phần", "120 bảng màu, hoặc tự chọn từng màu", color, "chủ đề màu nhấn nền phím chữ enter viền vệt lướt") {
        val usual = if (ThemeMode.fromRaw(s.themeMode) == ThemeMode.CUSTOM) s { copy(themeMode = ThemeMode.PRESET.name) } else this
        usual.look { withoutColors() }
    },
    Toggle("keep_readable", "Tự giữ chữ dễ đọc", "Màu chữ tự đổi khi chìm vào nền. Tắt thì giữ đúng màu bạn chọn", color, "tương phản",
        get = { it.p.look.keepReadable }, set = { look { copy(keepReadable = it) } })
)

private fun Choices.outline(): KeyOutline = KeyOutline.fromRaw(p.look.keyOutline) ?: when (KeyShapeStyle.fromRaw(p.keyShapeStyle)) {
    KeyShapeStyle.FLAT -> KeyOutline.SQUARE
    KeyShapeStyle.PILL, KeyShapeStyle.CIRCLE -> KeyOutline.PILL
    else -> KeyOutline.SOFT
}

private fun Choices.fill(): KeyFill = KeyFill.fromRaw(p.look.keyFill) ?: when {
    !tokens().keyBackground -> KeyFill.ENTER_ONLY
    tokens().photo != null -> KeyFill.CLEAR
    else -> KeyFill.SOLID
}

/** Ba cỡ khe: khe ngang và khe dọc. */
internal val GAP_SIZES = listOf(Triple("S", "Khít", 2.6f to 3f), Triple("M", "Vừa", 4.5f to 5.5f), Triple("L", "Rộng", 7f to 8.5f))

private val hasFill: (Choices) -> Boolean = { it.fill().let { f -> f != KeyFill.TEXT_ONLY && f != KeyFill.ENTER_ONLY } }

private fun cornerSlide(id: String, title: String, get: (Choices) -> Float, set: LookPrefs.(Float) -> LookPrefs) = Slide(
    id, title, null, corner, 0f..28f, "bo tròn góc", get = { get(it).coerceAtMost(28f) }, set = { look { set(it) } }, clear = { look { set(AUTO) } }
)

internal val keyOptions: List<Option> = listOf(
    Pick("key_shape", "Hình phím", null, shape, KeyOutline.entries.map { it.name to it.label }, "bo góc tròn vuông",
        get = { it.outline().name },
        set = { look { copy(keyOutline = it, letterCornerDp = AUTO, fnCornerDp = AUTO, spaceCornerDp = AUTO) } }, clear = { look { copy(keyOutline = "") } }),
    Pick("key_fill", "Nền phím", null, shape, KeyFill.entries.map { it.name to it.label }, "không nền trong suốt viền bóng",
        get = { it.fill().name },
        set = { look { copy(keyFill = it, keyOpacity = AUTO, keyBorderDp = AUTO, keyShadowDp = AUTO) } },
        clear = { look { copy(keyFill = "") }.p { copy(showKeyBorders = true, keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name) } }),
    Pick("key_gap", "Khe giữa phím", null, shape, GAP_SIZES.map { it.first to it.second }, "khoảng cách phím",
        get = { now -> GAP_SIZES.firstOrNull { it.third == now.p.keyGapDp to now.p.keyVerticalGapDp }?.first.orEmpty() },
        set = { name -> GAP_SIZES.first { it.first == name }.third.let { (x, y) -> p { copy(keyGapDp = x, keyVerticalGapDp = y) } } },
        clear = { p { copy(keyGapDp = Choices.Default.p.keyGapDp, keyVerticalGapDp = Choices.Default.p.keyVerticalGapDp) } }),
    cornerSlide("corner_letter", "Góc phím chữ", { resolveKeyCorners(it.s, it.p).letter.value }) { copy(letterCornerDp = it) },
    cornerSlide("corner_fn", "Góc phím chức năng", { resolveKeyCorners(it.s, it.p).function.value }) { copy(fnCornerDp = it) },
    cornerSlide("corner_space", "Góc phím cách", { resolveKeyCorners(it.s, it.p).space.value }) { copy(spaceCornerDp = it) },
    Slide("key_opacity", "Độ đặc của phím", null, surface, 0f..1f, "trong suốt mờ", "%", 100f, shown = { hasFill(it) && it.fill() != KeyFill.OUTLINE },
        get = { it.p.look.keyOpacity.takeIf { v -> v >= 0f } ?: it.tokens().key.alpha }, set = { look { copy(keyOpacity = it) } }, clear = { look { copy(keyOpacity = AUTO) } }),
    Slide("key_border", "Độ dày viền", null, surface, 0f..3f, "", decimals = 1, shown = hasFill,
        get = { it.tokens().style.borderDp }, set = { look { copy(keyBorderDp = it) } }, clear = { look { copy(keyBorderDp = AUTO) } }),
    Slide("key_shadow", "Bóng dưới phím", null, surface, 0f..5f, "đổ bóng", decimals = 1, shown = { hasFill(it) && it.fill() != KeyFill.OUTLINE },
        get = { it.tokens().let { t -> if (t.style.shadowDp >= 0f) t.style.shadowDp else if (t.photo == null && t.key.alpha == 1f) 1f else 0f } },
        set = { look { copy(keyShadowDp = it) } }, clear = { look { copy(keyShadowDp = AUTO) } }),
    Slide("gap_x", "Khe ngang", null, room, 2f..8f, "khoảng cách phím", factor = 11f / 9f, decimals = 1,
        get = { it.p.keyGapDp }, set = { p { copy(keyGapDp = it) } }),
    Slide("gap_y", "Khe dọc", null, room, 2f..10f, "khoảng cách phím hàng", factor = 14f / 11f, decimals = 1,
        get = { it.p.keyVerticalGapDp }, set = { p { copy(keyVerticalGapDp = it) } }),
    Slide("side_margin", "Lề hai bên", null, room, 2f..20f, "mép",
        get = { it.p.sideMarginDp.toFloat() }, set = { p { copy(sideMarginDp = it.toInt()) } }),
    Slide("height", "Chiều cao phím", "Khi cầm dọc", room, 0.8f..1.3f, "cao thấp", "%", 100f,
        get = { it.s.keyboardHeightScale.toFloat() }, set = { s { copy(keyboardHeightScale = it.toDouble()) } }, clear = { s { copy(keyboardHeightScale = 1.0) } }),
    Slide("height_landscape", "Chiều cao khi xoay ngang", null, room, 0.7f..1f, "cao thấp nằm ngang", "%", 100f,
        get = { it.p.keys.landscapeHeight.takeIf { v -> v >= 0f } ?: it.s.keyboardHeightScale.toFloat().coerceIn(0.7f, 1f) },
        set = { keys { copy(landscapeHeight = it) } }, clear = { keys { copy(landscapeHeight = AUTO) } }),
    Slide("lift", "Nâng đáy", "Đẩy bàn phím lên khỏi mép dưới", room, 0f..56f, "cao đáy",
        get = { it.p.bottomLiftDp.toFloat() }, set = { p { copy(bottomLiftDp = it.toInt()) } })
)

internal val textOptions: List<Option> = listOf(
    Special("font", "Kiểu chữ", "Font có sẵn hoặc tệp của bạn", Place(tab = EditorTab.TEXT), "font phông") {
        p { copy(keyFontStyle = KeyFontStyle.BE_VIETNAM.name, customFontPath = "", customFontDisplayName = "") }
    },
    Slide("font_size", "Cỡ chữ trên phím", null, text, 0.85f..1.3f, "to nhỏ", "%", 100f, get = { it.p.keyFontScale }, set = { p { copy(keyFontScale = it) } }),
    Pick("font_weight", "Độ đậm", "Có font chỉ có hai mức", text, listOf("0" to "Thường", "1" to "Vừa", "2" to "Đậm vừa", "3" to "Đậm"), "nét chữ",
        get = { it.p.keyFontWeightLevel.toString() }, set = { p { copy(keyFontWeightLevel = it.toInt()) } }),
    Pick("label_case", "Chữ hoa hay thường", "Chỉ đổi cách hiện, chữ gõ ra vẫn như cũ", text, LabelCase.entries.map { it.name to it.label }, "chữ hoa chữ thường",
        get = { LabelCase.fromRaw(it.p.look.labelCase).name }, set = { look { copy(labelCase = it) } }),
    Slide("letter_spacing", "Khoảng cách chữ", "Thấy rõ ở phím có nhiều chữ", text, -0.5f..1.5f, "giãn chữ", decimals = 1,
        get = { it.p.keyLetterSpacingSp }, set = { p { copy(keyLetterSpacingSp = it) } }),
    Slide("label_offset", "Dời chữ lên xuống", "Số âm là lên trên", text, -6f..6f, "vị trí chữ", decimals = 1,
        get = { it.p.look.labelOffsetDp }, set = { look { copy(labelOffsetDp = it) } }),
    Toggle("hints", "Ký hiệu nhỏ ở góc phím", "Cho biết vuốt xuống hoặc giữ phím sẽ ra gì", hints, "ký tự phụ",
        get = { it.p.showSecondaryHints }, set = { p { copy(showSecondaryHints = it) } }),
    Slide("hint_size", "Cỡ ký hiệu nhỏ", null, hints, 0.75f..1.3f, "ký tự phụ", "%", 100f, shown = { it.p.showSecondaryHints },
        get = { it.p.secondaryHintScale }, set = { p { copy(secondaryHintScale = it) } }),
    Slide("hint_strength", "Độ rõ ký hiệu nhỏ", null, hints, 0.3f..1f, "ký tự phụ mờ", "%", 100f, shown = { it.p.showSecondaryHints },
        get = { it.p.look.hintStrength }, set = { look { copy(hintStrength = it) } })
)

private fun buzzSlides(id: String, name: String, kind: KeyKind, strength: KeysPrefs.(Float) -> KeysPrefs, length: KeysPrefs.(Int) -> KeysPrefs) = listOf(
    Slide("buzz_$id", "Độ mạnh ở $name", null, buzz, 0.1f..1f, "rung", "%", 100f, shown = { it.s.hapticFeedback },
        get = { it.p.vibrationFor(kind) }, set = { keys { strength(it) } }, clear = { keys { strength(AUTO) } }),
    Slide("buzz_${id}_ms", "Độ dài ở $name", null, buzz, 5f..60f, "rung", " ms", shown = { it.s.hapticFeedback },
        get = { it.p.vibrationMsFor(kind).toFloat() }, set = { keys { length(it.toInt()) } }, clear = { keys { length(KeysPrefs.SAME) } })
)

internal val touchOptions: List<Option> = listOf(
    Pick("press_effect", "Hiệu ứng khi chạm", null, press, PressEffect.entries.map { it.name to it.label }, "nhấn phím chuyển động",
        get = { PressEffect.fromRaw(it.p.look.pressEffect).name }, set = { look { copy(pressEffect = it) } }),
    Slide("press_speed", "Tốc độ hiệu ứng", null, press, 0.5f..2f, "nhanh chậm", "%", 100f, shown = { PressEffect.fromRaw(it.p.look.pressEffect) != PressEffect.NONE },
        get = { it.p.look.pressSpeed }, set = { look { copy(pressSpeed = it) } }),
    Toggle("popup", "Phóng to phím khi chạm", "Hiện chữ to phía trên ngón tay, tự tắt ở ô mật khẩu", press, "popup",
        get = { it.p.showKeyPopupPreview }, set = { p { copy(showKeyPopupPreview = it) } }),
    Slide("popup_size", "Cỡ ô phóng to", null, press, 0.8f..1.5f, "popup", "%", 100f, shown = { it.p.showKeyPopupPreview },
        get = { it.p.look.popupScale }, set = { look { copy(popupScale = it) } }),
    Toggle("trail", "Vệt khi gõ lướt", "Đường vẽ theo ngón tay", press, "đường lướt", shown = { it.p.glideTypingEnabled },
        get = { it.p.showGlideTrail }, set = { p { copy(showGlideTrail = it) } }),
    Slide("trail_width", "Độ dày vệt lướt", null, press, 2f..10f, "đường lướt", decimals = 1, shown = { it.p.glideTypingEnabled && it.p.showGlideTrail },
        get = { it.p.glideTrailThicknessDp }, set = { p { copy(glideTrailThicknessDp = it) } }),
    Toggle("sound", "Âm phím", "Tiếng tách nhẹ, im khi máy để im lặng", sound, "âm thanh tiếng",
        get = { it.p.keypressSoundEnabled }, set = { p { copy(keypressSoundEnabled = it) } }),
    Special("sound_kind", "Loại tiếng", "Có sẵn, hoặc một tệp ngắn của bạn", sound, "âm thanh phím cơ", { it.p.keypressSoundEnabled }) {
        p { copy(keySoundProfile = KeySoundProfile.SYSTEM.name) }.keys { copy(soundPath = "", soundName = "") }
    },
    Slide("sound_volume", "Âm lượng phím", null, sound, 0.1f..1f, "to nhỏ", "%", 100f, shown = { it.p.keypressSoundEnabled },
        get = { it.p.keypressVolume }, set = { p { copy(keypressVolume = it) } }),
    Toggle("buzz", "Rung khi gõ", "Rung nhẹ mỗi lần chạm phím", buzz, "haptic",
        get = { it.s.hapticFeedback }, set = { s { copy(hapticFeedback = it) } }),
    Slide("buzz_strength", "Độ mạnh rung", null, buzz, 0.1f..1f, "", "%", 100f, shown = { it.s.hapticFeedback },
        get = { it.p.vibrationStrength }, set = { p { copy(vibrationStrength = it) } }),
    Slide("buzz_ms", "Độ dài rung", null, buzz, 8f..60f, "", " ms", shown = { it.s.hapticFeedback },
        get = { it.p.vibrationDurationMs.toFloat() }, set = { p { copy(vibrationDurationMs = it.toInt()) } })
) + buzzSlides("space", "phím cách", KeyKind.SPACE, { copy(spaceVibration = it) }, { copy(spaceVibrationMs = it) }) +
    buzzSlides("delete", "phím Xóa", KeyKind.DELETE, { copy(deleteVibration = it) }, { copy(deleteVibrationMs = it) })
