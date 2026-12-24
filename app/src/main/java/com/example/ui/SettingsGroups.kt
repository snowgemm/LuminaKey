package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.BuildConfig
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.UpdateCheckResult
import java.text.Normalizer

/** Các màn hình con của tab Bàn phím, theo đúng thứ tự hiện ra. */
internal enum class SettingsGroup(val title: String, val icon: ImageVector) {
    TYPING("Kiểu gõ", Icons.Outlined.Translate),
    LAYOUT("Phím và bố cục", Icons.Outlined.Keyboard),
    CORRECTION("Gợi ý và sửa lỗi", Icons.Outlined.Spellcheck),
    CLIPBOARD("Bảng nhớ tạm", Icons.Outlined.ContentPaste),
    WRITING("Dịch và trợ lý viết", Icons.Outlined.AutoFixHigh),
    PRIVACY("Riêng tư và dữ liệu", Icons.Outlined.Lock),
    VERSION("Phiên bản ${BuildConfig.VERSION_NAME}", Icons.Outlined.Info),
    LANGUAGES("Ngôn ngữ", Icons.Outlined.Translate);

    companion object {
        val main = listOf(TYPING, LAYOUT, CORRECTION, CLIPBOARD, WRITING, PRIVACY)
    }
}

/** Dòng nhỏ dưới tên nhóm: tình trạng hiện tại, để khỏi phải mở ra xem. */
internal fun SettingsGroup.status(
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    update: UpdateCheckResult
): String = when (this) {
    SettingsGroup.TYPING -> InputMethodMode.fromRaw(settings.inputMethod).label +
        if (prefs.modernTonePlacement) ", dấu kiểu mới" else ", dấu kiểu cũ"
    SettingsGroup.LAYOUT -> {
        val height = when {
            settings.keyboardHeightScale < 0.95 -> "thấp"
            settings.keyboardHeightScale > 1.05 -> "cao"
            else -> "vừa"
        }
        (if (settings.showNumberRow) "Có hàng số" else "Không hàng số") + ", chiều cao $height"
    }
    SettingsGroup.CORRECTION -> when {
        !settings.autoSpellCheck -> "Đang tắt gợi ý"
        prefs.autocorrectLevel >= 3 -> "Tự thêm dấu và sửa lỗi"
        prefs.autocorrectLevel == 2 -> "Tự sửa lỗi rõ ràng"
        else -> "Chỉ gợi ý, không tự sửa"
    }
    SettingsGroup.CLIPBOARD -> when {
        !prefs.clipboardHistoryEnabled -> "Đang tắt"
        prefs.clipboardTtlMinutes <= 0 -> "Không tự xóa"
        prefs.clipboardTtlMinutes % 1440 == 0 -> "Tự xóa sau ${prefs.clipboardTtlMinutes / 1440} ngày"
        prefs.clipboardTtlMinutes % 60 == 0 -> "Tự xóa sau ${prefs.clipboardTtlMinutes / 60} giờ"
        else -> "Tự xóa sau ${prefs.clipboardTtlMinutes} phút"
    }
    SettingsGroup.WRITING -> when {
        settings.offlinePrivacyMode -> "Đang tắt vì không dùng mạng"
        settings.incognitoMode -> "Đang tắt vì đang ẩn danh"
        else -> "Đang bật"
    }
    SettingsGroup.PRIVACY -> if (settings.incognitoMode) "Ẩn danh đang bật" else "Ẩn danh đang tắt"
    SettingsGroup.VERSION -> when (update) {
        is UpdateCheckResult.UpToDate -> "Đang dùng bản mới nhất"
        is UpdateCheckResult.UpdateAvailable -> "Có bản mới ${update.latestVersion}"
        UpdateCheckResult.Checking -> "Đang kiểm tra bản mới"
        else -> "Kiểm tra bản mới"
    }
    SettingsGroup.LANGUAGES -> ""
}

/** Một dòng tìm được. [group] null là nằm ở tab Giao diện. */
internal data class SearchEntry(val title: String, val group: SettingsGroup?, val alias: String = "")

internal object SettingsIndex {
    private fun rows(group: SettingsGroup?, vararg titles: String) = titles.map {
        SearchEntry(it.substringBefore('|'), group, it.substringAfter('|', ""))
    }

    val entries: List<SearchEntry> =
        SettingsGroup.main.map { SearchEntry(it.title, it) } +
            rows(
                SettingsGroup.TYPING, "Telex hoặc VNI|cách gõ", "Bỏ dấu kiểu mới|hoà hòa", "Giữ nguyên từ tiếng Anh", "Sửa dấu từ đã gõ",
                "Hiểu từ viết tắt|teencode", "Telex nhanh|cc ch", "Gõ tắt phụ âm", "Thanh dấu", "Gạch chân từ đang gõ",
                "Bố cục chữ cái|qwerty dvorak colemak"
            ) +
            rows(SettingsGroup.LANGUAGES, "Ngôn ngữ|tiếng anh hàn nhật trung nga thái pháp đức") +
            rows(
                SettingsGroup.LAYOUT, "Hàng phím số riêng", "Ký tự phụ và phóng to phím", "Rung khi gõ|haptic", "Âm thanh khi gõ|tiếng phím",
                "Nút micro trên thanh công cụ|giọng nói", "Phím nổi", "Tách đôi bàn phím", "Gõ lướt và vuốt xóa", "Tự hiện hàng số ở ô mật khẩu",
                "Vuốt xuống để gõ ký hiệu", "Ẩn dấu phẩy, chấm cạnh phím Cách", "Hiện phím quả cầu đổi ngôn ngữ",
                "Hàng emoji trong bảng ký hiệu", "Chế độ gõ một tay"
            ) +
            rows(
                SettingsGroup.CORRECTION, "Thanh gợi ý và tính nhanh", "Nhấn Xóa để trả lại từ gốc", "Tự viết hoa đầu câu",
                "Chạm 2 lần phím Cách để thêm dấu chấm", "Tự căn khoảng trắng dấu câu", "Ẩn từ nhạy cảm|tục", "Tự tách từ bị dính",
                "Mức độ tự sửa lỗi|autocorrect", "Gợi ý emoji khi gõ", "Hàng emoji dùng gần đây", "Từ đã học"
            ) +
            rows(SettingsGroup.CLIPBOARD, "Mục ghim|clipboard", "Sticker và GIF của bạn", "Quét chữ trong ảnh|ocr") +
            rows(SettingsGroup.WRITING, "Cách chọn dịch vụ AI", "Mô hình AI|openrouter") +
            rows(
                SettingsGroup.PRIVACY, "Lưu lịch sử bảng nhớ|clipboard", "Hiện ảnh chụp màn hình trong bảng nhớ", "Chế độ ẩn danh",
                "Không dùng mạng|offline", "Đăng nhập Google|tài khoản đồng bộ", "Sao lưu và khôi phục", "Xóa dữ liệu đã học",
                "Quyền micro và máy ảnh"
            ) +
            rows(SettingsGroup.VERSION, "Cập nhật|phiên bản") +
            rows(null, "Chủ đề bàn phím|giao diện màu", "Ảnh nền bàn phím|hình", "Kiểu chữ|font", "Góc phím", "Khe giữa phím", "Màu nhấn")

    fun find(query: String): List<SearchEntry> {
        val wanted = plain(query).split(' ').filter { it.isNotBlank() }
        if (wanted.isEmpty()) return emptyList()
        return entries.filter { entry ->
            val text = plain("${entry.title} ${entry.alias} ${entry.group?.title.orEmpty()}")
            wanted.all { it in text }
        }.sortedByDescending { entry -> wanted.all { it in plain(entry.title) } }
    }

    /** Chữ thường không dấu, để gõ "rung" hay "dau" đều tìm ra. */
    internal fun plain(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
}
