package com.example.ime

import com.example.data.GboardToolId
import java.util.Locale

/**
 * Bộ bảo vệ Chế độ thi an toàn (OLM / Azota):
 * - Chỉ đọc [android.view.inputmethod.EditorInfo.packageName] chuẩn của Android IME (0 quyền nhạy cảm).
 * - Tự bật khi mở ứng dụng OLM/Azota và hỗ trợ nút bật tắt nhanh khi thi trên trình duyệt.
 * - Chặn tuyệt đối các luồng mở Activity hoặc hộp thoại hệ thống dễ làm mất tiêu điểm màn hình (onPause / window.blur).
 */
object ExamSafeGuard {

    private val KNOWN_EXAM_PACKAGE_PREFIXES = listOf(
        "vn.olm",
        "com.olm",
        "org.olm",
        "vn.azota",
        "com.azota"
    )

    private val KNOWN_EXAM_SEGMENTS = setOf(
        "olm",
        "azota"
    )

    fun isExamHostPackage(packageName: String?): Boolean {
        val pkg = packageName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (pkg.isEmpty()) return false
        if (KNOWN_EXAM_PACKAGE_PREFIXES.any { pkg == it || pkg.startsWith("$it.") }) {
            return true
        }
        val segments = pkg.split('.')
        return segments.any { it in KNOWN_EXAM_SEGMENTS }
    }

    /**
     * Các công cụ có thể làm mất tiêu điểm màn hình (mở Activity Cài đặt/Camera) hoặc gây sự kiện dán/cửa sổ nổi
     * bị khóa an toàn khi Chế độ thi đang bật.
     */
    fun isToolBlockedInExam(tool: GboardToolId): Boolean = when (tool) {
        GboardToolId.AI_ASSIST,
        GboardToolId.TRANSLATE,
        GboardToolId.OCR_SCAN,
        GboardToolId.CLIPBOARD,
        GboardToolId.FLOATING,
        GboardToolId.QUICK_SHORTCUTS,
        GboardToolId.SETTINGS -> true
        else -> false
    }

    const val NOTICE_BLOCKED_ACTION = "Đang bật Chế độ thi — giữ nguyên màn hình làm bài"
    const val NOTICE_AUTO_ENABLED = "Đã bật Chế độ thi an toàn"
}
