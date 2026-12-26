package com.example.data.community

import com.example.data.PlainFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream

/** Tiến độ tải ảnh của một giao diện. */
data class DownloadProgress(val done: Int, val total: Int, val waiting: Boolean = false) {
    val percent: Int get() = if (total <= 0) 0 else (done * 100L / total).toInt().coerceIn(0, 100)
}

/**
 * Tải ảnh theo từng phần để có phần trăm, hủy được, mất mạng thì chờ. Chỉ trả về khi đã đủ,
 * nên hủy giữa chừng không áp dụng nửa vời.
 */
suspend fun downloadPhoto(
    store: CommunityStore,
    item: SharedLook,
    online: () -> Boolean,
    retryMs: Long = 1_500,
    onProgress: (DownloadProgress) -> Unit
): ByteArray? {
    if (item.photoParts == 0) return null
    val out = ByteArrayOutputStream()
    var index = 0
    var failures = 0
    var backoffMs = retryMs.coerceAtLeast(1L)
    val maxBackoffMs = maxOf(backoffMs, 15_000L)
    onProgress(DownloadProgress(0, item.photoBytes, !online()))
    while (index < item.photoParts) {
        if (!online()) {
            onProgress(DownloadProgress(out.size(), item.photoBytes, waiting = true))
            delay(backoffMs)
            backoffMs = (backoffMs * 2L).coerceAtMost(maxBackoffMs)
            continue
        }
        try {
            out.write(store.photoPart(item.id, index))
            index++
            failures = 0
            backoffMs = retryMs.coerceAtLeast(1L)
            onProgress(DownloadProgress(out.size(), item.photoBytes))
        } catch (e: CancellationException) {
            throw e
        } catch (e: PlainFailure) {
            throw e
        } catch (e: Exception) {
            if (online() && ++failures >= 3) throw PlainFailure("Chưa tải được ảnh. Thử lại sau nhé.")
            delay(backoffMs)
            backoffMs = (backoffMs * 2L).coerceAtMost(maxBackoffMs)
        }
        if (out.size() > CommunityLimits.PHOTO_BYTES) throw PlainFailure("Ảnh này không đúng định dạng nên đã bỏ.")
    }
    return out.toByteArray()
}
