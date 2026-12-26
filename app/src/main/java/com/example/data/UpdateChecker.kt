package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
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
        val releasePageUrl: String,
        val isPreRelease: Boolean = false,
        val apkDownloadUrl: String? = null,
        val apkFileName: String? = null,
        val apkSizeBytes: Long = 0L
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Play-Policy-compliant In-App Update checker for GitHub Releases (`snowgemm/LuminaKey`).
 * Supports `/releases?per_page=10` (including optional pre-releases), `/tags` fallback,
 * SemVer comparison with pre-release qualifiers, and `.apk` asset extraction for DownloadManager.
 */
object UpdateChecker {

    private data class ParsedSemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: String
    )

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseSemVer(remoteTag)
        val current = parseSemVer(currentVersion)

        if (remote.major != current.major) return remote.major > current.major
        if (remote.minor != current.minor) return remote.minor > current.minor
        if (remote.patch != current.patch) return remote.patch > current.patch

        // Same numeric X.Y.Z: stable (empty preRelease) > pre-release (e.g. 1.1.0 > 1.1.0-beta.1)
        if (remote.preRelease.isEmpty() && current.preRelease.isNotEmpty()) return true
        if (remote.preRelease.isNotEmpty() && current.preRelease.isEmpty()) return false
        if (remote.preRelease == current.preRelease) return false

        return comparePreRelease(remote.preRelease, current.preRelease) > 0
    }

    private fun parseSemVer(raw: String): ParsedSemVer {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("+")
        val corePart = cleaned.substringBefore("-")
        val prePart = if ('-' in cleaned) cleaned.substringAfter("-").lowercase() else ""
        val parts = corePart.split(".").map { segment ->
            segment.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
        return ParsedSemVer(
            major = parts.getOrElse(0) { 0 },
            minor = parts.getOrElse(1) { 0 },
            patch = parts.getOrElse(2) { 0 },
            preRelease = prePart
        )
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val aTokens = a.split('.', '-', '_')
        val bTokens = b.split('.', '-', '_')
        val maxLen = maxOf(aTokens.size, bTokens.size)
        for (i in 0 until maxLen) {
            val ta = aTokens.getOrElse(i) { "" }
            val tb = bTokens.getOrElse(i) { "" }
            if (ta == tb) continue
            val na = ta.toIntOrNull()
            val nb = tb.toIntOrNull()
            return if (na != null && nb != null) {
                na.compareTo(nb)
            } else {
                ta.compareTo(tb)
            }
        }
        return 0
    }

    internal fun parseReleasesJson(
        body: String,
        repoSlug: String,
        currentVersion: String,
        includePreReleases: Boolean
    ): UpdateCheckResult? {
        val array = JSONArray(body)
        if (array.length() == 0) return null

        var bestCandidate: JSONObject? = null
        var bestTag = ""

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (item.optBoolean("draft", false)) continue
            val isPre = item.optBoolean("prerelease", false)
            if (isPre && !includePreReleases) continue

            val tagName = item.optString("tag_name", "").trim()
            if (tagName.isEmpty()) continue

            if (bestCandidate == null || isNewerVersion(tagName, bestTag)) {
                bestCandidate = item
                bestTag = tagName
            }
        }

        val chosen = bestCandidate ?: return null
        val tagName = chosen.optString("tag_name", "").trim()
        val isPre = chosen.optBoolean("prerelease", false)
        val title = chosen.optString("name", tagName).ifBlank { "Bản $tagName" }
        val notes = chosen.optString("body", "").trim()
            .ifBlank { "Sửa lỗi bộ gõ, tăng độ ổn định và cải thiện AI, bảng nhớ." }
        val publishedAt = chosen.optString("published_at", "").take(10)
        val htmlUrl = chosen.optString("html_url", "https://github.com/$repoSlug/releases")
            .ifBlank { "https://github.com/$repoSlug/releases" }

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        val assets = chosen.optJSONArray("assets")
        if (assets != null) {
            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                val name = asset.optString("name", "").trim()
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
                    // Prefer release-signed universal APK if multiple exist
                    val isBetter = apkUrl == null ||
                        (name.contains("release", ignoreCase = true) && !(apkName?.contains("release", ignoreCase = true) ?: false))
                    if (isBetter) {
                        apkUrl = downloadUrl
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                    }
                }
            }
        }

        return if (isNewerVersion(tagName, currentVersion)) {
            UpdateCheckResult.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = tagName.removePrefix("v").removePrefix("V"),
                releaseTitle = title,
                releaseNotes = notes,
                publishedDate = publishedAt,
                releasePageUrl = htmlUrl,
                isPreRelease = isPre,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize
            )
        } else {
            UpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                checkedAtLabel = if (publishedAt.isNotEmpty()) {
                    "Bạn đang dùng bản mới nhất ($tagName, $publishedAt)"
                } else {
                    "Bạn đang dùng phiên bản mới nhất ($currentVersion)"
                }
            )
        }
    }

    internal fun parseTagsFallbackJson(
        body: String,
        repoSlug: String,
        currentVersion: String
    ): UpdateCheckResult? {
        val array = JSONArray(body)
        if (array.length() == 0) return null
        var bestTag = ""
        for (i in 0 until array.length()) {
            val tagName = array.optJSONObject(i)?.optString("name", "")?.trim().orEmpty()
            if (tagName.isEmpty()) continue
            if (bestTag.isEmpty() || isNewerVersion(tagName, bestTag)) {
                bestTag = tagName
            }
        }
        if (bestTag.isEmpty()) return null
        return if (isNewerVersion(bestTag, currentVersion)) {
            UpdateCheckResult.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = bestTag.removePrefix("v").removePrefix("V"),
                releaseTitle = "Phiên bản $bestTag",
                releaseNotes = "Có bản mới $bestTag trên $repoSlug.",
                publishedDate = "",
                releasePageUrl = "https://github.com/$repoSlug/releases/tag/$bestTag",
                isPreRelease = bestTag.contains("-")
            )
        } else {
            UpdateCheckResult.UpToDate(
                currentVersion = currentVersion,
                checkedAtLabel = "Bạn đang dùng bản mới nhất ($currentVersion, $bestTag)"
            )
        }
    }

    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")
    private const val MAX_GITHUB_RESPONSE_BYTES = 1024 * 1024

    fun isValidRepoSlug(repoSlug: String): Boolean {
        val clean = repoSlug.trim().trim('/')
        return clean.length <= 120 && REPO_SLUG_REGEX.matches(clean) && !clean.contains("..")
    }

    enum class ReleaseNoteCategory(val titleVi: String) {
        ADDED("Thêm mới"),
        UPDATED("Cập nhật"),
        REMOVED("Loại bỏ"),
        OTHER("Thay đổi khác"),
        GENERAL("Ghi chú phát hành")
    }

    data class ReleaseNoteSection(
        val category: ReleaseNoteCategory,
        val items: List<String>
    )

    fun parseReleaseNotes(rawNotes: String): List<ReleaseNoteSection> {
        val lines = rawNotes.replace("\r\n", "\n").lines()
        val sections = linkedMapOf<ReleaseNoteCategory, MutableList<String>>()
        var current: ReleaseNoteCategory = ReleaseNoteCategory.GENERAL

        fun detectCategory(heading: String): ReleaseNoteCategory? {
            val norm = heading.trim().trimStart('#').trim().lowercase()
            return when {
                norm.startsWith("added") || norm.startsWith("thêm mới") || norm.startsWith("new") -> ReleaseNoteCategory.ADDED
                norm.startsWith("updated") || norm.startsWith("fixed") || norm.startsWith("changed") ||
                    norm.startsWith("cập nhật") || norm.startsWith("sửa lỗi") -> ReleaseNoteCategory.UPDATED
                norm.startsWith("removed") || norm.startsWith("deleted") || norm.startsWith("loại bỏ") -> ReleaseNoteCategory.REMOVED
                norm.startsWith("other") || norm.startsWith("thay đổi khác") -> ReleaseNoteCategory.OTHER
                else -> null
            }
        }

        for (raw in lines) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("---") || trimmed.startsWith("<!--")) continue
            if (trimmed.startsWith("#")) {
                val detected = detectCategory(trimmed)
                if (detected != null) {
                    current = detected
                }
                continue
            }
            if (trimmed.startsWith("**Full Changelog**") || trimmed.startsWith("Full Changelog:")) continue
            val bullet = trimmed
                .removePrefix("- ")
                .removePrefix("* ")
                .removePrefix("\u2022 ")
                .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
                .replace(Regex("""`([^`]+)`"""), "$1")
                .trim()
            if (bullet.isNotEmpty()) {
                sections.getOrPut(current) { mutableListOf() }.add(bullet)
            }
        }
        return sections.entries
            .filter { it.value.isNotEmpty() }
            .map { ReleaseNoteSection(it.key, it.value) }
    }

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersion: String,
        includePreReleases: Boolean = true
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!isValidRepoSlug(cleanSlug)) {
            return@withContext UpdateCheckResult.Error(
                "Địa chỉ kho GitHub chưa đúng, ví dụ: snowgemm/LuminaKey."
            )
        }

        // 1. Primary: GET /releases?per_page=10 (supports both Stable & Pre-release + APK assets)
        val releasesUrl = "https://api.github.com/repos/$cleanSlug/releases?per_page=10"
        val releasesResponse = fetchJson(releasesUrl, currentVersion)
        when (releasesResponse.code) {
            HttpURLConnection.HTTP_OK -> {
                val parsed = runCatching {
                    parseReleasesJson(releasesResponse.body, cleanSlug, currentVersion, includePreReleases)
                }.getOrNull()
                if (parsed != null) return@withContext parsed
            }
            HttpURLConnection.HTTP_FORBIDDEN -> {
                return@withContext UpdateCheckResult.Error(
                    "Kiểm tra quá nhiều lần nên GitHub tạm chặn. Chờ vài phút rồi thử lại nhé."
                )
            }
            HttpURLConnection.HTTP_NOT_FOUND -> {
                return@withContext UpdateCheckResult.Error(
                    "Không tìm thấy kho $cleanSlug trên GitHub. Kiểm tra lại tên kho nhé."
                )
            }
            -1 -> {
                return@withContext UpdateCheckResult.Error(
                    "Mất mạng nên chưa kiểm tra được cập nhật. Thử lại sau nhé."
                )
            }
        }

        // 2. Fallback: GET /tags?per_page=10 (in case repo only pushes git tags without full Releases)
        val tagsUrl = "https://api.github.com/repos/$cleanSlug/tags?per_page=10"
        val tagsResponse = fetchJson(tagsUrl, currentVersion)
        if (tagsResponse.code == HttpURLConnection.HTTP_OK) {
            val parsedTag = runCatching {
                parseTagsFallbackJson(tagsResponse.body, cleanSlug, currentVersion)
            }.getOrNull()
            if (parsedTag != null) return@withContext parsedTag
        }

        UpdateCheckResult.UpToDate(
            currentVersion = currentVersion,
            checkedAtLabel = "Bạn đang dùng bản mới nhất ($currentVersion), chưa có bản mới trên $cleanSlug."
        )
    }

    private data class HttpFetchResult(val code: Int, val body: String)

    private fun readBoundedBody(input: java.io.InputStream): String {
        input.use { stream ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var remaining = MAX_GITHUB_RESPONSE_BYTES
            while (remaining > 0) {
                val n = stream.read(buf, 0, minOf(buf.size, remaining))
                if (n <= 0) break
                out.write(buf, 0, n)
                remaining -= n
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private fun fetchJson(apiUrl: String, currentVersion: String): HttpFetchResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9_000
                readTimeout = 9_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LuminaKey-Android/$currentVersion")
            }
            val code = conn.responseCode
            val body = if (code == HttpURLConnection.HTTP_OK) {
                readBoundedBody(conn.inputStream)
            } else {
                ""
            }
            HttpFetchResult(code, body)
        } catch (_: Exception) {
            HttpFetchResult(-1, "")
        } finally {
            conn?.disconnect()
        }
    }
}
