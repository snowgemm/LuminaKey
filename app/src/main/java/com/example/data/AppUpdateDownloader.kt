package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val downloadId: Long,
        val fileName: String,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val waitingForNetwork: Boolean = false
    ) : ApkDownloadState {
        val sizeLabel: String
            get() = if (totalBytes > 0L) "${megabytes(downloadedBytes)} / ${megabytes(totalBytes)} MB" else "${megabytes(downloadedBytes)} MB"

        private fun megabytes(bytes: Long) = String.format(Locale.forLanguageTag("vi"), "%.1f", bytes / 1_000_000.0)
    }
    data class Completed(
        val downloadId: Long,
        val fileName: String,
        val localFilePath: String = ""
    ) : ApkDownloadState
    data class Failed(
        val message: String
    ) : ApkDownloadState
}

enum class InstallApkResult {
    LAUNCHED,
    NEED_UNKNOWN_SOURCES_PERMISSION,
    FILE_MISSING,
    ERROR
}

/**
 * Trình tải và cài đặt trực tiếp bản cập nhật APK ngay trong ứng dụng:
 * - Lưu APK vào thư mục riêng `externalFilesDir/updates/` (tự dọn bản cũ trước khi tải).
 * - Khi tải xong, kiểm tra quyền `canRequestPackageInstalls()` và mở trực tiếp trình cài đặt gói qua FileProvider.
 */
object AppUpdateDownloader {

    private const val UPDATES_SUBDIR = "updates"
    private val ALLOWED_UPDATE_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    private var pollJob: Job? = null

    internal fun isAllowedUpdateUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val parsed = java.net.URI(trimmed)
            val host = parsed.host?.lowercase(Locale.ROOT).orEmpty()
            parsed.scheme.equals("https", ignoreCase = true) && host in ALLOWED_UPDATE_HOSTS
        }.getOrDefault(false)
    }

    internal fun hasValidApkMagic(file: File): Boolean {
        if (!file.isFile || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun startDownload(
        context: Context,
        apkUrl: String,
        fileName: String,
        versionLabel: String
    ) {
        if (!isAllowedUpdateUrl(apkUrl)) {
            _state.value = ApkDownloadState.Failed("Địa chỉ tải bản cập nhật không hợp lệ.")
            return
        }
        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (downloadManager == null) {
            _state.value = ApkDownloadState.Failed("Không mở được trình tải xuống của máy. Bạn thử tải qua trình duyệt nhé.")
            return
        }

        // Cancel any previous in-flight download to avoid duplicate APK files on disk
        val prev = _state.value
        pollJob?.cancel()
        pollJob = null
        if (prev is ApkDownloadState.Downloading) {
            runCatching { downloadManager.remove(prev.downloadId) }
        }

        val sanitizedFileName = fileName
            .replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
            .trimStart('.')
            .ifBlank { "LuminaKey-$versionLabel.apk" }
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        runCatching {
            val updatesDir = appContext.getExternalFilesDir(UPDATES_SUBDIR)
            if (updatesDir == null) {
                _state.value = ApkDownloadState.Failed("Bộ nhớ máy đang bận, chưa lưu được tệp cài đặt.")
                return
            }
            updatesDir.mkdirs()
            updatesDir.listFiles()?.filter { it.extension.equals("apk", ignoreCase = true) }?.forEach {
                runCatching { it.delete() }
            }
            val targetFile = File(updatesDir, sanitizedFileName)

            val request = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("LuminaKey $versionLabel")
                .setDescription("Đang tải bản cập nhật $sanitizedFileName")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(appContext, UPDATES_SUBDIR, sanitizedFileName)

            val downloadId = downloadManager.enqueue(request)
            _state.value = ApkDownloadState.Downloading(
                downloadId = downloadId,
                fileName = sanitizedFileName,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = -1L
            )
            startPollingProgress(downloadManager, downloadId, sanitizedFileName, targetFile.absolutePath)
        }.onFailure { error ->
            _state.value = ApkDownloadState.Failed(
                error.message ?: "Chưa tải được tệp cài đặt. Thử lại hoặc mở trang GitHub nhé."
            )
        }
    }

    fun installDownloadedApk(context: Context, localFilePath: String): InstallApkResult {
        if (localFilePath.isBlank()) return InstallApkResult.FILE_MISSING
        val appContext = context.applicationContext
        val updatesDir = appContext.getExternalFilesDir(UPDATES_SUBDIR) ?: return InstallApkResult.FILE_MISSING
        val file = File(localFilePath)
        val confined = runCatching {
            val rootCanonical = updatesDir.canonicalPath
            val fileCanonical = file.canonicalPath
            fileCanonical.startsWith("$rootCanonical${File.separator}")
        }.getOrDefault(false)
        if (!confined || !file.isFile || file.length() <= 0L) {
            return InstallApkResult.FILE_MISSING
        }
        if (!hasValidApkMagic(file)) {
            runCatching { file.delete() }
            return InstallApkResult.ERROR
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canInstall = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            if (!canInstall) {
                runCatching {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(permIntent)
                }
                return InstallApkResult.NEED_UNKNOWN_SOURCES_PERMISSION
            }
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallApkResult.LAUNCHED
        }.getOrElse { InstallApkResult.ERROR }
    }

    fun cancelDownload(context: Context) {
        val current = _state.value
        pollJob?.cancel()
        pollJob = null
        if (current is ApkDownloadState.Downloading) {
            runCatching {
                val dm = context.applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                dm?.remove(current.downloadId)
            }
        }
        _state.value = ApkDownloadState.Idle
    }

    fun resetState() {
        pollJob?.cancel()
        pollJob = null
        _state.value = ApkDownloadState.Idle
    }

    fun openDownloadsFolder(context: Context): Boolean {
        return runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun startPollingProgress(
        downloadManager: DownloadManager,
        downloadId: Long,
        fileName: String,
        expectedFilePath: String
    ) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                val finished = runCatching {
                    downloadManager.query(query)?.use { cursor ->
                        if (!cursor.moveToFirst()) {
                            _state.value = ApkDownloadState.Idle
                            return@use true
                        }
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                        val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED
                        val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx).coerceAtLeast(0L) else 0L
                        val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L

                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                val resolvedPath = resolveDownloadedPath(
                                    localUri = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null,
                                    expectedPath = expectedFilePath
                                )
                                _state.value = ApkDownloadState.Completed(
                                    downloadId = downloadId,
                                    fileName = fileName,
                                    localFilePath = resolvedPath
                                )
                                true
                            }
                            DownloadManager.STATUS_FAILED -> {
                                val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else -1
                                _state.value = ApkDownloadState.Failed(
                                    "Tải thất bại (mã $reason). Bạn thử mở trang GitHub để tải thủ công nhé."
                                )
                                true
                            }
                            else -> {
                                val percent = if (total > 0L) {
                                    ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                _state.value = ApkDownloadState.Downloading(
                                    downloadId = downloadId,
                                    fileName = fileName,
                                    progressPercent = percent,
                                    downloadedBytes = downloaded,
                                    totalBytes = total,
                                    waitingForNetwork = status == DownloadManager.STATUS_PAUSED
                                )
                                false
                            }
                        }
                    } ?: true
                }.getOrDefault(true)

                if (finished) break
                delay(450L)
            }
        }
    }

    private fun resolveDownloadedPath(localUri: String?, expectedPath: String): String {
        if (!localUri.isNullOrBlank()) {
            val parsed = runCatching { Uri.parse(localUri) }.getOrNull()
            if (parsed != null && parsed.scheme.equals("file", ignoreCase = true)) {
                val path = parsed.path
                if (!path.isNullOrBlank() && File(path).isFile) {
                    return path
                }
            }
        }
        return expectedPath
    }
}
