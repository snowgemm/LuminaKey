package com.example.data.community

import com.example.data.PlainFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** Tiến độ tải ảnh của một giao diện. */
data class DownloadProgress(val done: Int, val total: Int, val waiting: Boolean = false) {
    val percent: Int get() = if (total <= 0) 0 else (done * 100L / total).toInt().coerceIn(0, 100)
}

private const val MAX_PARALLEL_PARTS = 3

private fun cachedPhotoFile(cacheDir: File, item: SharedLook): File {
    val safeId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    val dir = File(cacheDir, "community_photos").apply { mkdirs() }
    return File(dir, "${safeId}_${item.photoBytes}.webp")
}

/**
 * Tải ảnh theo từng phần song song (tối đa 3 phần cùng lúc) và lưu cache đĩa theo mã giao diện.
 * Hủy giữa chừng không áp dụng nửa vời; mất mạng sẽ chờ với backoff tăng dần.
 */
suspend fun downloadPhoto(
    store: CommunityStore,
    item: SharedLook,
    online: () -> Boolean,
    retryMs: Long = 1_500,
    cacheDir: File? = null,
    onProgress: (DownloadProgress) -> Unit
): ByteArray? {
    if (item.photoParts == 0) return null

    if (cacheDir != null && item.id.isNotBlank()) {
        val cached = cachedPhotoFile(cacheDir, item)
        if (cached.isFile && cached.length() in 1L..CommunityLimits.PHOTO_BYTES.toLong()) {
            val bytes = runCatching { cached.readBytes() }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                onProgress(DownloadProgress(bytes.size, maxOf(item.photoBytes, bytes.size)))
                return bytes
            }
        }
    }

    val downloadedBytes = AtomicInteger(0)
    val totalExpected = item.photoBytes
    onProgress(DownloadProgress(0, totalExpected, !online()))

    suspend fun fetchPartWithRetry(index: Int): ByteArray {
        var failures = 0
        var backoffMs = retryMs.coerceAtLeast(1L)
        val maxBackoffMs = maxOf(backoffMs, 15_000L)
        while (true) {
            if (!online()) {
                onProgress(DownloadProgress(downloadedBytes.get(), totalExpected, waiting = true))
                delay(backoffMs)
                backoffMs = (backoffMs * 2L).coerceAtMost(maxBackoffMs)
                continue
            }
            try {
                val part = store.photoPart(item.id, index)
                val done = downloadedBytes.addAndGet(part.size)
                if (done > CommunityLimits.PHOTO_BYTES) {
                    throw PlainFailure("Ảnh này không đúng định dạng nên đã bỏ.")
                }
                onProgress(DownloadProgress(done, totalExpected))
                return part
            } catch (e: CancellationException) {
                throw e
            } catch (e: PlainFailure) {
                throw e
            } catch (_: Exception) {
                if (online() && ++failures >= 3) throw PlainFailure("Chưa tải được ảnh. Thử lại sau nhé.")
                delay(backoffMs)
                backoffMs = (backoffMs * 2L).coerceAtMost(maxBackoffMs)
            }
        }
    }

    val out = ByteArrayOutputStream(totalExpected.coerceIn(0, CommunityLimits.PHOTO_BYTES))
    val batches = (0 until item.photoParts).chunked(MAX_PARALLEL_PARTS)
    for (batch in batches) {
        val parts = coroutineScope {
            batch.map { idx -> async { fetchPartWithRetry(idx) } }.awaitAll()
        }
        for (part in parts) {
            out.write(part)
            if (out.size() > CommunityLimits.PHOTO_BYTES) {
                throw PlainFailure("Ảnh này không đúng định dạng nên đã bỏ.")
            }
        }
    }

    val result = out.toByteArray()
    if (cacheDir != null && item.id.isNotBlank() && result.isNotEmpty()) {
        runCatching {
            val target = cachedPhotoFile(cacheDir, item)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(result)
            if (!tmp.renameTo(target)) {
                target.writeBytes(result)
                tmp.delete()
            }
        }
    }
    return result
}
