package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val checkedAtLabel: String) : UpdateCheckResult
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseTitle: String,
        val releaseNotes: String,
        val publishedDate: String,
        val releasePageUrl: String
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Play-Policy-compliant In-App Update checker.
 * Queries GitHub Releases HTTPS API, compares semantic versions against BuildConfig.VERSION_NAME,
 * displays changelog, and opens the official release page via ACTION_VIEW (zero install permissions).
 */
object UpdateChecker {

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseSemVer(remoteTag)
        val currentParts = parseSemVer(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseSemVer(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }
    }

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersion: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (cleanSlug.isEmpty() || !cleanSlug.contains("/")) {
            return@withContext UpdateCheckResult.Error(
                "Định dạng kho GitHub chưa hợp lệ (ví dụ: owner/LuminaKey)."
            )
        }
        val apiUrl = "https://api.github.com/repos/$cleanSlug/releases/latest"
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9_000
                readTimeout = 9_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LuminaKey-Android/$currentVersion")
            }
            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val tagName = json.optString("tag_name", "").trim()
                    val title = json.optString("name", tagName).ifBlank { "Bản phát hành $tagName" }
                    val notes = json.optString("body", "").trim()
                        .ifBlank { "Cải thiện hiệu năng bàn phím, sửa lỗi bộ gõ và tối ưu trải nghiệm." }
                    val publishedAt = json.optString("published_at", "").take(10)
                    val htmlUrl = json.optString("html_url", "https://github.com/$cleanSlug/releases")
                        .ifBlank { "https://github.com/$cleanSlug/releases" }

                    if (tagName.isNotEmpty() && isNewerVersion(tagName, currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(
                            currentVersion = currentVersion,
                            latestVersion = tagName.removePrefix("v").removePrefix("V"),
                            releaseTitle = title,
                            releaseNotes = notes,
                            publishedDate = publishedAt,
                            releasePageUrl = htmlUrl
                        )
                    } else {
                        UpdateCheckResult.UpToDate(
                            currentVersion = currentVersion,
                            checkedAtLabel = if (publishedAt.isNotEmpty()) {
                                "Bản mới nhất phát hành ngày $publishedAt"
                            } else {
                                "Đang dùng phiên bản mới nhất"
                            }
                        )
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    UpdateCheckResult.UpToDate(
                        currentVersion = currentVersion,
                        checkedAtLabel = "Bạn đang ở phiên bản hiện hành ($currentVersion). Chưa có bản phát hành mới trên $cleanSlug."
                    )
                }
                HttpURLConnection.HTTP_FORBIDDEN -> {
                    UpdateCheckResult.Error("GitHub đang giới hạn tần suất kiểm tra. Thử lại sau vài phút.")
                }
                else -> {
                    UpdateCheckResult.Error("Không thể kiểm tra cập nhật (mã HTTP $code).")
                }
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Không có kết nối mạng hoặc không thể kết nối máy chủ cập nhật.")
        } finally {
            conn?.disconnect()
        }
    }
}
