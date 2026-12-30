package com.example.data

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
 * Direct HTTPS streaming APK updater & installer:
 * - Downloads directly to app-internal `filesDir/updates/app.apk.part` (no flaky DownloadManager /
 *   FUSE external-storage URI mismatches on ColorOS / Android 13-16).
 * - Validates every HTTPS redirect hop against GitHub's release host allowlist, verifies APK
 *   magic bytes (`PK\x03\x04`), atomically renames `.part` -> `.apk`, and hands a ClipData-backed
 *   FileProvider URI directly to Android's PackageInstaller.
 * - Remembers pending install across the `ACTION_MANAGE_UNKNOWN_APP_SOURCES` round-trip so
 *   returning to the app auto-launches installation immediately, and cleans stale APKs on launch.
 */
object AppUpdateDownloader {

    private const val UPDATES_SUBDIR = "updates"
    private const val MAX_APK_BYTES = 180L * 1024L * 1024L
    private const val MAX_REDIRECTS = 5
    private val ALLOWED_UPDATE_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nextDownloadId = AtomicLong(1L)
    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    @Volatile
    private var downloadJob: Job? = null

    @Volatile
    private var pendingInstallAfterPermissionPath: String? = null

    @Volatile
    private var lastAutoInstalledDownloadId: Long = -1L

    internal fun isAllowedUpdateUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val parsed = URI(trimmed)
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

    internal fun internalUpdatesDir(context: Context): File =
        File(context.applicationContext.filesDir, UPDATES_SUBDIR).apply { mkdirs() }

    /** Removes stale downloaded APK / `.part` files on app launch when no download/install is active. */
    fun cleanupOldApks(context: Context) {
        if (_state.value is ApkDownloadState.Downloading || pendingInstallAfterPermissionPath != null) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                listOfNotNull(
                    File(appContext.filesDir, UPDATES_SUBDIR),
                    appContext.getExternalFilesDir(UPDATES_SUBDIR)
                ).forEach { dir ->
                    if (dir.isDirectory) {
                        dir.listFiles()?.forEach { f ->
                            if (f.isFile && (f.name.endsWith(".apk", ignoreCase = true) || f.name.endsWith(".part", ignoreCase = true))) {
                                runCatching { f.delete() }
                            }
                        }
                    }
                }
            }
        }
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
        downloadJob?.cancel()
        downloadJob = null
        pendingInstallAfterPermissionPath = null

        val sanitizedFileName = fileName
            .replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
            .trimStart('.')
            .ifBlank { "LuminaKey-$versionLabel.apk" }
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        val downloadId = nextDownloadId.getAndIncrement()
        _state.value = ApkDownloadState.Downloading(
            downloadId = downloadId,
            fileName = sanitizedFileName,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = -1L
        )

        downloadJob = scope.launch {
            val updatesDir = internalUpdatesDir(appContext)
            updatesDir.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith(".apk", ignoreCase = true) || f.name.endsWith(".part", ignoreCase = true))) {
                    runCatching { f.delete() }
                }
            }
            val partFile = File(updatesDir, "$sanitizedFileName.part")
            val finalFile = File(updatesDir, sanitizedFileName)

            var conn: HttpURLConnection? = null
            try {
                conn = openValidatedConnection(apkUrl)
                val code = conn.responseCode
                if (code !in 200..299) {
                    _state.value = ApkDownloadState.Failed("Máy chủ trả về mã $code. Bạn thử lại hoặc tải từ GitHub nhé.")
                    return@launch
                }
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                if (totalBytes > MAX_APK_BYTES) {
                    _state.value = ApkDownloadState.Failed("Tệp cập nhật vượt quá dung lượng cho phép.")
                    return@launch
                }

                var downloaded = 0L
                var lastEmitMs = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                throw IllegalStateException("Tệp cập nhật vượt quá dung lượng cho phép.")
                            }
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 160L) {
                                lastEmitMs = now
                                val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99) else 0
                                _state.value = ApkDownloadState.Downloading(
                                    downloadId = downloadId,
                                    fileName = sanitizedFileName,
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes
                                )
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (!isActive) {
                    runCatching { partFile.delete() }
                    return@launch
                }
                if (downloaded <= 0L || (totalBytes > 0L && downloaded < totalBytes) || !hasValidApkMagic(partFile)) {
                    runCatching { partFile.delete() }
                    _state.value = ApkDownloadState.Failed("Tệp tải về chưa nguyên vẹn. Bạn thử tải lại nhé.")
                    return@launch
                }
                if (finalFile.exists()) runCatching { finalFile.delete() }
                val moved = partFile.renameTo(finalFile) || run {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                    true
                }
                if (!moved || !finalFile.isFile) {
                    _state.value = ApkDownloadState.Failed("Không lưu được tệp cài đặt vào bộ nhớ ứng dụng.")
                    return@launch
                }

                _state.value = ApkDownloadState.Completed(
                    downloadId = downloadId,
                    fileName = sanitizedFileName,
                    localFilePath = finalFile.absolutePath
                )
            } catch (ce: CancellationException) {
                runCatching { partFile.delete() }
                throw ce
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                _state.value = ApkDownloadState.Failed(
                    e.message?.take(120) ?: "Chưa tải được tệp cài đặt. Kiểm tra mạng rồi thử lại nhé."
                )
            } finally {
                conn?.disconnect()
            }
        }
    }

    private fun openValidatedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            require(isAllowedUpdateUrl(currentUrl)) { "Địa chỉ chuyển hướng không hợp lệ." }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 12_000
                readTimeout = 25_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LuminaKey-Android-Updater")
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location").orEmpty().trim()
                conn.disconnect()
                require(loc.isNotEmpty()) { "Liên kết chuyển hướng trống." }
                currentUrl = URI(currentUrl).resolve(loc).toString()
                continue
            }
            return conn
        }
        throw IllegalStateException("Quá nhiều lần chuyển hướng khi tải bản cập nhật.")
    }

    /** Returns true if this completed download hasn't been auto-launched yet and marks it launched. */
    fun markAutoInstallTriggered(downloadId: Long): Boolean {
        if (downloadId <= 0L || downloadId == lastAutoInstalledDownloadId) return false
        lastAutoInstalledDownloadId = downloadId
        return true
    }

    /**
     * Automatically resumes installation once when the user returns to the app after toggling
     * "Install unknown apps" permission.
     */
    fun tryAutoResumePendingInstall(context: Context): InstallApkResult? {
        val pending = pendingInstallAfterPermissionPath ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canInstall = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            if (!canInstall) return null
        }
        pendingInstallAfterPermissionPath = null
        return installDownloadedApk(context, pending)
    }

    fun installDownloadedApk(context: Context, localFilePath: String): InstallApkResult {
        if (localFilePath.isBlank()) return InstallApkResult.FILE_MISSING
        val appContext = context.applicationContext
        val file = File(localFilePath)
        val allowedRoots = listOfNotNull(
            File(appContext.filesDir, UPDATES_SUBDIR),
            appContext.getExternalFilesDir(UPDATES_SUBDIR)
        )
        val confined = runCatching {
            val fileCanonical = file.canonicalPath
            allowedRoots.any { root ->
                val rootCanonical = root.canonicalPath
                fileCanonical.startsWith("$rootCanonical${File.separator}")
            }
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
                pendingInstallAfterPermissionPath = file.absolutePath
                runCatching {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(permIntent)
                }
                return InstallApkResult.NEED_UNKNOWN_SOURCES_PERMISSION
            }
        }
        pendingInstallAfterPermissionPath = null
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return InstallApkResult.ERROR

        val primaryOk = runCatching {
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("apk", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
        if (primaryOk) return InstallApkResult.LAUNCHED

        @Suppress("DEPRECATION")
        val fallbackOk = runCatching {
            val fallbackIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = uri
                clipData = ClipData.newRawUri("apk", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, false)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
        return if (fallbackOk) InstallApkResult.LAUNCHED else InstallApkResult.ERROR
    }

    fun cancelDownload(@Suppress("UNUSED_PARAMETER") context: Context) {
        downloadJob?.cancel()
        downloadJob = null
        pendingInstallAfterPermissionPath = null
        _state.value = ApkDownloadState.Idle
    }

    fun resetState() {
        downloadJob?.cancel()
        downloadJob = null
        pendingInstallAfterPermissionPath = null
        _state.value = ApkDownloadState.Idle
    }

    fun openDownloadsFolder(context: Context): Boolean {
        return runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
