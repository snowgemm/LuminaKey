package com.example.ui.options

import com.example.data.LandscapeLayoutMode
import com.example.data.LandscapeNumberRow
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.SymbolsStart
import com.example.ui.SettingsGroup

private val main = Place(SettingsGroup.LAYOUT)
private val gestures = Place(SettingsGroup.LAYOUT, tile = 1)
private val more = Place(SettingsGroup.LAYOUT, more = true)
private val typing = Place(SettingsGroup.TYPING)
private val typingMore = Place(SettingsGroup.TYPING, more = true)

/** Kiểu gõ. Telex hay VNI và ngôn ngữ có cách hiện riêng ở đầu trang. */
internal val typingOptions: List<Option> = listOf(
    Toggle("modern_tone", "Bỏ dấu kiểu mới", "hoà, thuý thay vì hòa, thúy", typing, "hoà hòa",
        get = { it.p.modernTonePlacement }, set = { p { copy(modernTonePlacement = it) } }),
    Toggle("keep_english", "Giữ nguyên từ tiếng Anh", "Gõ google, windows không bị biến dấu", typing,
        get = { it.p.autoRestoreEnglish }, set = { p { copy(autoRestoreEnglish = it) } }),
    Toggle("recompose", "Sửa dấu từ đã gõ", "Đưa con trỏ về cuối từ rồi gõ thêm dấu", typing,
        get = { it.p.recomposeOnCursorReturn }, set = { p { copy(recomposeOnCursorReturn = it) } }),
    Toggle("slang", "Hiểu từ viết tắt", "Gợi ý ko thành không, dc thành được", typing, "teencode",
        get = { it.p.vietnameseSlangExpandEnabled }, set = { p { copy(vietnameseSlangExpandEnabled = it) } }),
    Toggle("telex_fast", "Telex nhanh", "cc thành ch, nn thành ng, tt thành th", typingMore, "cc ch",
        get = { it.p.telexAdvancedEnabled }, set = { p { copy(telexAdvancedEnabled = it) } }),
    Toggle("consonants", "Gõ tắt phụ âm", "f thành ph, j thành gi, w thành qu", typingMore,
        get = { it.p.consonantShorthandEnabled }, set = { p { copy(consonantShorthandEnabled = it) } }),
    Toggle("accent_bar", "Thanh dấu", "Thêm hàng nút sắc, huyền, hỏi, ngã, nặng trên bàn phím", typingMore,
        get = { it.p.labanAccentBarEnabled }, set = { p { copy(labanAccentBarEnabled = it) } }),
    Toggle("underline", "Gạch chân từ đang gõ", "Từ chưa gõ xong có gạch chân", typingMore,
        get = { it.p.useComposingUnderline }, set = { p { copy(useComposingUnderline = it) } }),
    Pick("latin_layout", "Bố cục chữ cái", "QWERTY là kiểu quen thuộc nhất", typingMore,
        listOf(LatinKeyboardLayout.QWERTY, LatinKeyboardLayout.DVORAK, LatinKeyboardLayout.COLEMAK).map { it.name to it.label }, "qwerty dvorak colemak",
        get = { it.p.latinLayout }, set = { p { copy(latinLayout = it) } })
)

/** Phím và bố cục: cách phím hoạt động. Vẻ ngoài, rung và tiếng nằm ở Chỉnh phím và chữ. */
internal val layoutOptions: List<Option> = listOf(
    Toggle("number_row", "Hàng số", "Hàng 1 đến 0 nằm trên cùng khi cầm dọc", main, "phím số",
        get = { it.s.showNumberRow }, set = { s { copy(showNumberRow = it) } }),
    Pick("number_row_landscape", "Hàng số khi xoay ngang", "Điện thoại cầm ngang thường không đủ chỗ", main,
        LandscapeNumberRow.entries.map { it.name to it.label }, "phím số nằm ngang",
        get = { LandscapeNumberRow.fromRaw(it.p.keys.landscapeNumberRow).name }, set = { keys { copy(landscapeNumberRow = it) } }),
    Toggle("number_row_password", "Hàng số ở ô mật khẩu", "Tự hiện hàng số khi gõ mật khẩu", main, "phím số",
        get = { it.p.dynamicPasswordNumberRow }, set = { p { copy(dynamicPasswordNumberRow = it) } }),
    Toggle("glide", "Gõ lướt", "Lướt qua các chữ mà không nhấc tay", gestures, "vuốt",
        get = { it.p.glideTypingEnabled }, set = { p { copy(glideTypingEnabled = it) } }),
    Pick("one_handed", "Một tay", "Dồn phím sang một bên cho vừa ngón cái", gestures,
        listOf(OneHandedMode.NONE.name to "Tắt", OneHandedMode.LEFT.name to "Trái", OneHandedMode.RIGHT.name to "Phải"),
        get = { OneHandedMode.fromRaw(it.s.oneHandedMode).name }, set = { s { copy(oneHandedMode = it) } }),
    Pick("landscape_layout", "Kiểu bàn phím khi xoay ngang", "Phím xếp thế nào lúc cầm máy ngang", gestures,
        listOf(LandscapeLayoutMode.CENTERED_COMPACT.name to "Giữa", LandscapeLayoutMode.SPLIT_THUMB.name to "Tách đôi", LandscapeLayoutMode.FULL_WIDTH.name to "Đầy màn"),
        "tách đôi giữa đầy màn", get = { LandscapeLayoutMode.fromRaw(it.p.landscapeLayout).name }, set = { p { copy(landscapeLayout = it) } }),
    Special("bottom_row", "Phím ở hàng cuối", "Chọn phím và đổi thứ tự quanh phím cách", more, "ẩn phẩy chấm quả cầu đổi ngôn ngữ emoji micro mũi tên") {
        p { copy(hideCommaPeriod = false, showGlobeKey = false) }.keys { copy(bottomRow = "") }
    },
    Pick("symbols_start", "Phím 123 mở ra", "Trang hiện đầu tiên khi bấm 123", more, SymbolsStart.entries.map { it.name to it.label }, "ký hiệu bàn số",
        get = { SymbolsStart.fromRaw(it.p.keys.symbolsStart).name }, set = { keys { copy(symbolsStart = it) } }),
    Toggle("symbols_return", "Quay về chữ sau ký hiệu", "Bấm phím cách hoặc Enter là về bàn phím chữ", more, "tự về abc",
        get = { it.p.autoReturnFromSymbols }, set = { p { copy(autoReturnFromSymbols = it) } }),
    Toggle("symbols_emoji", "Emoji trên trang ký hiệu", "Hàng emoji hay dùng khi mở 123", more,
        get = { it.p.showEmojisInSymbols }, set = { p { copy(showEmojisInSymbols = it) } }),
    Slide("long_press", "Độ trễ nhấn giữ", "Giữ bao lâu thì hiện bảng dấu của phím", more, 150f..600f, "giữ phím", " ms",
        get = { it.p.longPressDelayMs.toFloat() }, set = { p { copy(longPressDelayMs = it.toInt()) } }),
    Toggle("flick", "Vuốt xuống để gõ ký hiệu", "Vuốt phím a xuống ra @", more, "ký tự phụ",
        get = { it.p.flickKeysEnabled }, set = { p { copy(flickKeysEnabled = it) } }),
    Toggle("chording", "Giữ Shift hoặc 123 rồi trượt", "Trượt sang phím cần gõ rồi thả tay", more,
        get = { it.p.chordingEnabled }, set = { p { copy(chordingEnabled = it) } }),
    Toggle("rollover", "Gõ hai ngón chồng nhau", "Phím trước vào chữ ngay khi ngón kia chạm phím sau", more, "gõ nhanh",
        get = { it.p.keyRolloverEnabled }, set = { p { copy(keyRolloverEnabled = it) } }),
    Slide("delete_speed", "Tốc độ xóa khi giữ", "Giữ phím Xóa thì chữ mất nhanh hay chậm", more, 0.5f..2.5f, "xóa backspace", "%", 100f,
        get = { it.p.keys.deleteSpeed }, set = { keys { copy(deleteSpeed = it) } }),
    Toggle("delete_words", "Giữ Xóa lâu thì xóa cả từ", "Tắt thì luôn xóa từng chữ", more, "backspace",
        get = { it.p.progressiveBackspaceEnabled }, set = { p { copy(progressiveBackspaceEnabled = it) } }),
    Slide("delete_words_start", "Bắt đầu xóa cả từ sau", null, more, 500f..4000f, "xóa backspace", " giây", 0.001f, 1,
        shown = { it.p.progressiveBackspaceEnabled },
        get = { it.p.keys.wordDeleteStartMs.toFloat() }, set = { keys { copy(wordDeleteStartMs = it.toInt()) } }),
    Toggle("delete_swipe", "Vuốt trái phím Xóa", "Vuốt càng xa, xóa càng nhiều từ", more, "vuốt xóa",
        get = { it.p.gestureDeleteEnabled }, set = { p { copy(gestureDeleteEnabled = it) } }),
    Toggle("space_cursor", "Trượt phím cách để dời con trỏ", null, more, "di chuyển con trỏ",
        get = { it.p.spacebarCursorEnabled }, set = { p { copy(spacebarCursorEnabled = it) } }),
    Slide("space_speed", "Độ nhạy khi trượt phím cách", "Cao thì con trỏ chạy xa hơn", more, 0.5f..2f, "con trỏ", "%", 100f,
        shown = { it.p.spacebarCursorEnabled }, get = { it.p.spacebarSensitivity }, set = { p { copy(spacebarSensitivity = it) } }),
    Slide("palm", "Chống chạm nhầm ở mép", "Bỏ qua cú chạm sát hai mép màn hình", more, 0f..24f, "lòng bàn tay viền",
        get = { it.p.keys.palmMarginDp.toFloat() }, set = { keys { copy(palmMarginDp = it.toInt()) } }),
    Slide("floating_width", "Cỡ bàn phím nổi", "So với bề ngang màn hình", more, 0.68f..0.96f, "phím nổi", "%", 100f,
        get = { it.p.floatingWidthFraction }, set = { p { copy(floatingWidthFraction = it) } }),
    Slide("split_gap", "Khoảng cách khi tách đôi", null, more, 24f..96f, "tách đôi",
        get = { it.p.splitGapDp.toFloat() }, set = { p { copy(splitGapDp = it.toInt()) } }),
    Pick("programmer_row", "Hàng phím lập trình", "Tab, Esc, mũi tên và dấu ngoặc", more, listOf("AUTO" to "Tự động", "ON" to "Luôn", "OFF" to "Tắt"), "code terminal",
        hintFor = { if (it == "AUTO") "Hiện khi mở app gõ lệnh hoặc viết mã" else "Tab, Esc, mũi tên và dấu ngoặc" },
        get = { if (it.p.keys.programmerRowAlways) "ON" else if (it.p.perAppProgrammerRowEnabled) "AUTO" else "OFF" },
        set = { v -> p { copy(perAppProgrammerRowEnabled = v != "OFF") }.keys { copy(programmerRowAlways = v == "ON") } }),
    Toggle("emoji_bar", "Hàng emoji hay dùng", "Luôn hiện phía trên hàng phím", more,
        get = { it.p.emojiFastAccessBar }, set = { p { copy(emojiFastAccessBar = it) } }),
    Slide("emoji_size", "Cỡ emoji trong bảng", null, more, 0.8f..1.4f, "", "%", 100f,
        get = { it.p.emojiSizeScale }, set = { p { copy(emojiSizeScale = it) } }),
    Toggle("lite", "Chế độ nhẹ", "Bớt hiệu ứng cho máy yếu", more, "máy yếu giật chậm",
        get = { it.p.litePerformanceMode }, set = { p { copy(litePerformanceMode = it) } })
)
