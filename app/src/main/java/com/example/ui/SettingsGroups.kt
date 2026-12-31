package com.example.ui

import com.example.ui.options.OptionCatalog
import com.example.ui.options.EditorTab
import androidx.compose.material.icons.outlined.Apps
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
import com.example.data.KeyboardSettings
import com.example.data.UpdateCheckResult
import java.text.Normalizer

/** Các màn hình con của tab Bàn phím, theo đúng thứ tự hiện ra. */
internal enum class SettingsGroup(val title: String, val icon: ImageVector, val beginnerSummary: String) {
    TYPING("Kiểu gõ", Icons.Outlined.Translate, "Telex, VNI và các ngôn ngữ"),
    LAYOUT("Phím và bố cục", Icons.Outlined.Keyboard, "Chiều cao, hàng số, rung và tiếng phím"),
    CORRECTION("Gợi ý và sửa lỗi", Icons.Outlined.Spellcheck, "Gợi ý từ và tự sửa lỗi chính tả"),
    TOOLBAR("Thanh công cụ", Icons.Outlined.Apps, "Sắp xếp các nút trên thanh công cụ"),
    CLIPBOARD("Bảng nhớ tạm", Icons.Outlined.ContentPaste, "Mục đã chép, ghim và quét chữ"),
    WRITING("Dịch và trợ lý viết", Icons.Outlined.AutoFixHigh, "Dịch nhanh và hỗ trợ viết lại câu"),
    PRIVACY("Riêng tư và dữ liệu", Icons.Outlined.Lock, "Ẩn danh, đồng bộ và sao lưu"),
    VERSION("Phiên bản ${BuildConfig.VERSION_NAME}", Icons.Outlined.Info, "Kiểm tra bản mới và nhật ký lỗi"),
    LANGUAGES("Ngôn ngữ", Icons.Outlined.Translate, "Tiếng Việt, tiếng Anh và nhiều ngôn ngữ"),
    LEGAL("Chính sách và điều khoản", Icons.Outlined.Info, "Chính sách bảo mật và điều khoản sử dụng");

    companion object {
        val main = listOf(TYPING, LAYOUT, CORRECTION, TOOLBAR, CLIPBOARD, WRITING, PRIVACY)
        /** Nhóm cài đặt người mới dùng hằng ngày. */
        val basic = listOf(TYPING, LAYOUT, CORRECTION, CLIPBOARD)
        /** Nhóm mở rộng, công cụ và hệ thống. */
        val advanced = listOf(TOOLBAR, WRITING, PRIVACY, VERSION)
    }
}

/** Giá trị ngắn ở bên phải dòng trên trang chủ. */
internal fun SettingsGroup.shortStatus(settings: KeyboardSettings, prefs: GboardFeaturePrefs, update: UpdateCheckResult): String? = when (this) {
    SettingsGroup.LAYOUT, SettingsGroup.TYPING, SettingsGroup.LANGUAGES, SettingsGroup.TOOLBAR, SettingsGroup.LEGAL -> null
    SettingsGroup.CORRECTION -> when {
        !settings.autoSpellCheck -> "Tắt"
        prefs.autocorrectLevel >= 3 -> "Thêm dấu"
        prefs.autocorrectLevel == 2 -> "Sửa lỗi rõ"
        prefs.autocorrectLevel == 1 -> "Chỉ gợi ý"
        else -> "Không tự sửa"
    }
    SettingsGroup.CLIPBOARD -> when {
        !prefs.clipboardHistoryEnabled -> "Tắt"
        prefs.clipboardTtlMinutes <= 0 -> "Không tự xóa"
        prefs.clipboardTtlMinutes % 1440 == 0 -> "${prefs.clipboardTtlMinutes / 1440} ngày"
        prefs.clipboardTtlMinutes % 60 == 0 -> "${prefs.clipboardTtlMinutes / 60} giờ"
        else -> "${prefs.clipboardTtlMinutes} phút"
    }
    SettingsGroup.WRITING -> if (prefs.writingAssistEnabled && !settings.offlinePrivacyMode && !settings.incognitoMode) "Bật" else "Tắt"
    SettingsGroup.PRIVACY -> if (settings.incognitoMode) "Đang ẩn danh" else null
    SettingsGroup.VERSION -> (update as? UpdateCheckResult.UpdateAvailable)?.let { "Có bản mới" }
}

/** Dòng mô tả gọn cho người mới, ưu tiên trạng thái hiện tại nếu có. */
internal fun SettingsGroup.homeSummary(settings: KeyboardSettings, prefs: GboardFeaturePrefs, update: UpdateCheckResult): String =
    shortStatus(settings, prefs, update) ?: beginnerSummary

/** Một dòng tìm được. Nằm trong một nhóm cài đặt, một thẻ của Chỉnh phím và chữ, hoặc ngay tab Giao diện nếu cả hai đều trống. */
internal data class SearchEntry(
    val title: String, val group: SettingsGroup?, val alias: String = "", val tab: EditorTab? = null, val option: String? = null
) {
    /** Nơi bấm vào sẽ mở ra. */
    val where: String get() = group?.title ?: tab?.let { "Chỉnh phím và chữ, thẻ ${it.title}" } ?: "Giao diện"
}

internal object SettingsIndex {
    private fun rows(group: SettingsGroup?, vararg titles: String) = titles.map {
        SearchEntry(it.substringBefore('|'), group, it.substringAfter('|', ""))
    }

    /** Tùy chọn lấy thẳng từ danh mục nên không dòng nào bị sót; chỉ các việc khác mới kê ở đây. */
    val entries: List<SearchEntry> =
        SettingsGroup.main.map { SearchEntry(it.title, it) } +
            OptionCatalog.all.map { SearchEntry(it.title, it.place.group, it.alias, it.place.tab, it.id) } +
            rows(SettingsGroup.TYPING, "Telex hoặc VNI|cách gõ") +
            rows(SettingsGroup.LANGUAGES, "Ngôn ngữ|tiếng anh hàn nhật trung nga thái pháp đức") +
            rows(SettingsGroup.CORRECTION, "Từ đã học|thêm từ riêng") +
            rows(SettingsGroup.CLIPBOARD, "Mục ghim|qr", "Sticker của bạn", "Quét chữ từ ảnh|ocr") +
            rows(SettingsGroup.WRITING, "Bật dịch và trợ lý viết", "Mô hình AI|openrouter", "Khóa OpenRouter|api key") +
            rows(
                SettingsGroup.PRIVACY, "Đăng nhập Google|tài khoản đồng bộ",
                "Sao lưu và khôi phục", "Xóa dữ liệu đã học", "Quyền micro và máy ảnh"
            ) +
            rows(SettingsGroup.LEGAL, "Chính sách bảo mật và điều khoản|pháp lý quy định miễn trừ") +
            rows(SettingsGroup.VERSION, "Cập nhật|phiên bản") +
            rows(null, "Chủ đề bàn phím|giao diện màu", "Giao diện đã lưu|của bạn xuất nhập tệp", "Giao diện ngày và đêm|tự đổi sáng tối theo giờ") +
            SearchEntry("Ảnh nền bàn phím", null, "hình ảnh riêng", EditorTab.PHOTO)

    fun find(query: String): List<SearchEntry> {
        val wanted = plain(query).split(' ').filter { it.isNotBlank() }
        if (wanted.isEmpty()) return emptyList()
        return entries.filter { entry ->
            val text = plain("${entry.title} ${entry.alias} ${entry.where}")
            wanted.all { it in text }
        }.sortedByDescending { entry -> wanted.all { it in plain(entry.title) } }
    }

    /** Chữ thường không dấu, để gõ "rung" hay "dau" đều tìm ra. */
    internal fun plain(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
}
