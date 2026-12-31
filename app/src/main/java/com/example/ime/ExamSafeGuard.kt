package com.example.ime

import com.example.data.GboardToolId
import java.util.Locale

/**
 * Bộ bảo vệ Chế độ thi an toàn (OLM, Azota, Shub, VioEdu, K12Online, Classroom, Teams, Moodle...):
 * - Chỉ đọc [android.view.inputmethod.EditorInfo.packageName] chuẩn của Android IME (0 quyền nhạy cảm).
 * - Tự bật khi mở ứng dụng thi đã biết hoặc mã gói người dùng tự thêm; hỗ trợ bật tắt nhanh khi thi trên trình duyệt.
 * - Chặn các luồng mở Activity hoặc hộp thoại hệ thống dễ làm mất tiêu điểm màn hình (onPause / window.blur).
 */
object ExamSafeGuard {

    private val KNOWN_EXAM_PACKAGE_PREFIXES = listOf(
        // Nền tảng thi và học trực tuyến Việt Nam
        "vn.olm",
        "com.olm",
        "org.olm",
        "vn.azota",
        "com.azota",
        "vn.shub",
        "com.shub",
        "vn.edu.shub",
        "vn.vio",
        "vn.edu.vio",
        "com.vioedu",
        "vn.k12online",
        "com.k12online",
        "vn.viettel.k12online",
        "vn.viettelstudy",
        "com.viettelstudy",
        "vn.onluyen",
        "com.onluyen",
        "vn.hocmai",
        "com.hocmai",
        "vn.vnpt.vnedu",
        "vn.eduquiz",
        "com.eduquiz",
        // Nền tảng LMS và kiểm tra quốc tế
        "com.google.android.apps.classroom",
        "com.microsoft.teams",
        "com.instructure.candroid",
        "com.moodle.moodlemobile",
        "no.mobitroll.kahoot.android",
        "com.quizizz_mobile",
        "org.safeexambrowser",
        "net.exam"
    )

    private val KNOWN_EXAM_SEGMENTS = setOf(
        "olm",
        "azota",
        "vioedu",
        "k12online",
        "viettelstudy",
        "onluyen",
        "safeexambrowser"
    )

    private val PACKAGE_ID_REGEX = Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$")

    val supportedPlatformsSummary: String =
        "OLM, Azota, Shub Classroom, VioEdu, K12Online, ViettelStudy, Onluyen, Hocmai, VnEdu, Google Classroom, Microsoft Teams, Canvas, Moodle, Kahoot, Quizizz, Safe Exam Browser"

    fun parseCustomExamPackages(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(',', ';', '\n', ' ')
            .asSequence()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length in 5..120 && PACKAGE_ID_REGEX.matches(it) }
            .distinct()
            .take(20)
            .toList()
    }

    fun isExamHostPackage(packageName: String?, customPackagesRaw: String = ""): Boolean {
        val pkg = packageName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (pkg.isEmpty()) return false
        if (KNOWN_EXAM_PACKAGE_PREFIXES.any { pkg == it || pkg.startsWith("$it.") }) {
            return true
        }
        val segments = pkg.split('.')
        if (segments.any { it in KNOWN_EXAM_SEGMENTS }) {
            return true
        }
        if (customPackagesRaw.isNotBlank()) {
            val custom = parseCustomExamPackages(customPackagesRaw)
            if (custom.any { pkg == it || pkg.startsWith("$it.") }) {
                return true
            }
        }
        return false
    }

    fun formatElapsedExamTimer(elapsedMs: Long): String {
        val totalSec = (elapsedMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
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
        GboardToolId.WEB_SEARCH,
        GboardToolId.SETTINGS -> true
        else -> false
    }

    const val NOTICE_BLOCKED_ACTION = "Đang bật Chế độ thi, giữ nguyên màn hình làm bài"
    const val NOTICE_VOICE_BLOCKED = "Đã khóa nhập giọng nói trong Chế độ thi"
    const val NOTICE_AUTO_ENABLED = "Đã bật Chế độ thi an toàn"
}
