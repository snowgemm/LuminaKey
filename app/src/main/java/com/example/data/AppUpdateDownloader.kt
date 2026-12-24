package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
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
        /** "12,4 / 36,4 MB", hoặc chỉ phần đã tải khi chưa biết tổng. */
        val sizeLabel: String
            get() = if (totalBytes > 0L) "${megabytes(downloadedBytes)} / ${megabytes(totalBytes)} MB" else "${megabytes(downloadedBytes)} MB"

        private fun megabytes(bytes: Long) = String.format(Locale.forLanguageTag("vi"), "%.1f", bytes / 1_000_000.0)
    }
    data class Completed(
        val downloadId: Long,
        val fileName: String
    ) : ApkDownloadState
    data class Failed(
        val message: String
    ) : ApkDownloadState
}

/**
 * Google Play-compliant APK downloader using Android's system DownloadManager.
 * Requires ZERO broad storage permissions and ZERO REQUEST_INSTALL_PACKAGES.
 * Saves the release APK to the public Downloads directory and lets the user
 * open Downloads / the system Files app to install it directly.
 */
object AppUpdateDownloader {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    private var pollJob: Job? = null

    fun startDownload(
        context: Context,
        apkUrl: String,
        fileName: String,
        versionLabel: String
    ) {
        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (downloadManager == null) {
            _state.value = ApkDownloadState.Failed("Không mở được trình tải xuống của máy. Bạn thử tải qua trình duyệt nhé.")
            return
        }

        val sanitizedFileName = fileName
            .replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
            .ifBlank { "LuminaKey-$versionLabel.apk" }
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        runCatching {
            val request = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("LuminaKey $versionLabel")
                .setDescription("Đang tải bản cập nhật $sanitizedFileName")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, sanitizedFileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = downloadManager.enqueue(request)
            _state.value = ApkDownloadState.Downloading(
                downloadId = downloadId,
                fileName = sanitizedFileName,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = -1L
            )
            startPollingProgress(downloadManager, downloadId, sanitizedFileName)
        }.onFailure { error ->
            _state.value = ApkDownloadState.Failed(
                error.message ?: "Chưa tải được tệp cài đặt. Thử lại hoặc mở trang GitHub nhé."
            )
        }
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
        fileName: String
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

                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED
                        val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx).coerceAtLeast(0L) else 0L
                        val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L

                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                _state.value = ApkDownloadState.Completed(
                                    downloadId = downloadId,
                                    fileName = fileName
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
}
