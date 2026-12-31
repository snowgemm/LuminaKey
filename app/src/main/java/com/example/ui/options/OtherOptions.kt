package com.example.ui.options

import com.example.data.LocalKeyboardMirror
import com.example.ui.SettingsGroup

private val suggest = Place(SettingsGroup.CORRECTION)
private val writing = Place(SettingsGroup.CORRECTION, tile = 1)
private val more = Place(SettingsGroup.CORRECTION, more = true)
private val clip = Place(SettingsGroup.CLIPBOARD)
private val clipMore = Place(SettingsGroup.CLIPBOARD, more = true)
private val tools = Place(SettingsGroup.TOOLBAR)
private val privacy = Place(SettingsGroup.PRIVACY)

internal val correctionOptions: List<Option> = listOf(
    Toggle("suggestions", "Hiện gợi ý", "Từ gợi ý và tính nhanh, ví dụ 125*4= ra 500", suggest, "tính nhanh",
        get = { it.s.autoSpellCheck }, set = { s { copy(autoSpellCheck = it) } }),
    Pick("autocorrect", "Mức tự sửa", "Khi bấm phím cách", suggest,
        listOf("0" to "Không tự sửa, gõ gì ra nấy", "1" to "Chỉ gợi ý, bạn chạm để chọn", "2" to "Sửa lỗi rõ, khpng thành không", "3" to "Thêm dấu và sửa lỗi"), "autocorrect",
        get = { it.p.autocorrectLevel.toString() }, set = { p { copy(autocorrectLevel = it.toInt()) } }),
    Toggle("auto_caps", "Viết hoa đầu câu", "Tự bật chữ hoa sau dấu chấm và khi xuống dòng", writing,
        get = { it.p.autoCapitalization }, set = { p { copy(autoCapitalization = it) } }),
    Toggle("double_space", "Hai lần cách thành dấu chấm", "Chạm đúp phím cách để chấm câu", writing,
        get = { it.p.doubleSpacePeriod }, set = { p { copy(doubleSpacePeriod = it) } }),
    Toggle("emoji_suggest", "Gợi ý emoji", "Gõ cà phê thì gợi ý ☕", writing,
        get = { it.p.emojiSuggestionsEnabled }, set = { p { copy(emojiSuggestionsEnabled = it) } }),
    Pick("suggestion_count", "Số gợi ý", "Năm gợi ý thì chữ nhỏ hơn một chút", more, listOf("3" to "3", "5" to "5"),
        get = { if (it.p.keys.suggestionCount > 3) "5" else "3" }, set = { keys { copy(suggestionCount = it.toInt()) } }),
    Slide("strip_height", "Chiều cao thanh gợi ý", null, more, 44f..66f, "dòng gợi ý",
        get = { it.p.keys.stripHeightDp.toFloat() }, set = { keys { copy(stripHeightDp = it.toInt()) } }),
    Toggle("next_word", "Đoán từ tiếp theo", "Gõ xong một từ thì gợi ý từ sau nó", more,
        get = { it.p.nextWordPredictionEnabled }, set = { p { copy(nextWordPredictionEnabled = it) } }),
    Toggle("undo_correct", "Bấm Xóa để bỏ sửa", "Vừa bị tự sửa, bấm Xóa là về chữ bạn gõ", more, "hoàn tác tự sửa",
        get = { it.p.undoAutoCorrectOnBackspace }, set = { p { copy(undoAutoCorrectOnBackspace = it) } }),
    Toggle("post_correct", "Sửa lại từ trước đó", "Dựa vào từ vừa gõ, cần Mức tự sửa từ Sửa lỗi rõ", more,
        get = { it.p.postCorrectionEnabled }, set = { p { copy(postCorrectionEnabled = it) } }),
    Toggle("split_words", "Tách từ dính", "Gõ camonban thì gợi ý cảm ơn bạn", more,
        get = { it.p.splitMissingSpaceEnabled }, set = { p { copy(splitMissingSpaceEnabled = it) } }),
    Toggle("punctuation", "Tự chỉnh dấu cách quanh dấu câu", "Thêm cách sau dấu phẩy, bỏ cách trước nó", more,
        get = { it.p.smartPunctuationSpacing }, set = { p { copy(smartPunctuationSpacing = it) } }),
    Toggle("offensive", "Ẩn từ tục", "Không gợi ý từ thô tục", more, "nhạy cảm",
        get = { it.p.blockOffensiveWords }, set = { p { copy(blockOffensiveWords = it) } }),
)

internal val clipboardOptions: List<Option> = listOf(
    Toggle("clipboard", "Lưu bảng nhớ", "Chữ và ảnh bạn chép được giữ trên máy này", clip, "clipboard",
        get = { it.p.clipboardHistoryEnabled }, set = { p { copy(clipboardHistoryEnabled = it) } }),
    Pick("clipboard_ttl", "Tự xóa sau", "Mục đã ghim thì giữ lại", clip,
        listOf("15" to "15 phút", "30" to "30 phút", "60" to "1 giờ", "180" to "3 giờ", "1440" to "1 ngày", "0" to "Không tự xóa"), "thời hạn giữ mãi",
        get = { it.p.clipboardTtlMinutes.coerceAtLeast(0).toString() }, set = { p { copy(clipboardTtlMinutes = it.toInt()) } }),
    Slide("clipboard_max", "Số mục gần đây giữ lại", "Mục đã ghim giữ riêng tối đa 100 mục, không bị đẩy mất khi đầy", clipMore, 20f..200f, "bảng nhớ",
        get = { it.p.keys.clipboardMaxItems.toFloat() }, set = { keys { copy(clipboardMaxItems = it.toInt()) } }),
    Special("screenshots", "Ảnh chụp màn hình gần đây", "Ảnh vừa chụp tự hiện trong bảng nhớ", clipMore) {
        p { copy(recentScreenshotsInClipboard = false) }
    }
)

internal val toolbarOptions: List<Option> = listOf(
    Toggle("mic", "Nút giọng nói", "Micro ở đầu phải thanh gợi ý, đọc được cả dấu câu", tools, "giọng nói micro",
        get = { it.p.voiceButtonEnabled }, set = { p { copy(voiceButtonEnabled = it) } }),
    Special("tools", "Công cụ", "Ghim lên thanh trên, ẩn bớt hoặc đổi thứ tự", tools, "sắp xếp thanh công cụ ghim") {
        p { copy(pinnedToolbarTools = LocalKeyboardMirror.DEFAULT_PINNED_TOOLS) }.keys { copy(toolOrder = "", hiddenTools = "") }
    }
)

internal val privacyOptions: List<Option> = listOf(
    Toggle("incognito", "Ẩn danh", "Không học từ mới, không lưu bảng nhớ, không dịch hay viết lại", privacy,
        get = { it.s.incognitoMode }, set = { s { copy(incognitoMode = it) } }),
    Toggle("offline", "Không dùng mạng", "Chỉ dùng bộ gõ và từ điển trên máy", privacy, "offline",
        get = { it.s.offlinePrivacyMode }, set = { s { copy(offlinePrivacyMode = it) } }),
    Toggle("private_tab", "Tự ẩn danh ở tab riêng tư", "Khi trình duyệt báo đang mở tab ẩn danh", privacy, "trình duyệt",
        get = { it.p.autoIncognitoPrivateBrowser }, set = { p { copy(autoIncognitoPrivateBrowser = it) } }),
    Toggle("sync_learned", "Đồng bộ từ đã học", "Giữ từ đã học theo tài khoản Google khi đổi máy", privacy, "từ điển cá nhân đồng bộ",
        get = { it.p.syncLearnedWordsEnabled }, set = { p { copy(syncLearnedWordsEnabled = it) } })
)
