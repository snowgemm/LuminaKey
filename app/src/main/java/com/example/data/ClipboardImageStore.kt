package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-permission local image & rich media store for:
 * - Image Clipboard (copied screenshots/images & pinned QR codes)
 * - Custom Keyboard Wallpaper (via Android Photo Picker)
 * - Custom Photo Stickers & Imported GIFs
 *
 * Uses a bounded downsampled [LruCache] with Lite Mode RAM cap and memory trimming.
 */
object ClipboardImageStore {

    private const val DEFAULT_CACHE_SIZE = 24
    private const val LITE_CACHE_SIZE = 8

    private val thumbnailCache = object : LruCache<String, Bitmap>(DEFAULT_CACHE_SIZE) {}

    fun fileProviderAuthority(context: Context): String = "${context.packageName}.fileprovider"

    fun getContentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, fileProviderAuthority(context), file)

    fun hasValidImageFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun setLiteModeCap(liteMode: Boolean) {
        val targetSize = if (liteMode) LITE_CACHE_SIZE else DEFAULT_CACHE_SIZE
        runCatching {
            thumbnailCache.resize(targetSize)
        }
    }

    fun saveClipboardImageFromUri(context: Context, uri: Uri): Pair<String, String>? {
        val dir = File(context.filesDir, "clipboard_images").apply { mkdirs() }
        val directMime = context.contentResolver.getType(uri)
        val streamMime = runCatching {
            context.contentResolver.getStreamTypes(uri, "image/*")?.firstOrNull()
        }.getOrNull()
        val mime = when {
            directMime != null && directMime.startsWith("image/", ignoreCase = true) -> directMime
            streamMime != null && streamMime.startsWith("image/", ignoreCase = true) -> streamMime
            else -> "image/png"
        }

        return if (mime.contains("gif", ignoreCase = true)) {
            val outFile = File(dir, "clip_${System.currentTimeMillis()}.gif")
            if (copyRawBytes(context, uri, outFile)) outFile.absolutePath to "image/gif" else null
        } else {
            val outFile = File(dir, "clip_${System.currentTimeMillis()}.png")
            if (saveDownsampledBitmap(context, uri, outFile, maxDimension = 1024)) {
                outFile.absolutePath to "image/png"
            } else {
                null
            }
        }
    }

    fun saveWallpaperFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.filesDir, "wallpaper").apply { mkdirs() }
        val outFile = File(dir, "keyboard_wallpaper.jpg")
        val ok = saveDownsampledBitmap(
            context = context,
            uri = uri,
            outFile = outFile,
            maxDimension = 1080,
            format = Bitmap.CompressFormat.JPEG,
            quality = 86
        )
        if (ok) {
            evictByPathPrefix(outFile.absolutePath)
            return outFile.absolutePath
        }
        return null
    }

    fun saveCustomStickerFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.filesDir, "custom_stickers").apply { mkdirs() }
        val outFile = File(dir, "sticker_${System.currentTimeMillis()}.png")
        return if (saveDownsampledBitmap(context, uri, outFile, maxDimension = 512)) {
            outFile.absolutePath
        } else {
            null
        }
    }

    fun saveCustomGifFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.filesDir, "custom_gifs").apply { mkdirs() }
        val outFile = File(dir, "gif_${System.currentTimeMillis()}.gif")
        return if (copyRawBytes(context, uri, outFile)) outFile.absolutePath else null
    }

    fun decodeThumbnail(path: String, maxDimension: Int = 256): Bitmap? {
        if (path.isBlank()) return null
        val cacheKey = "${path}_$maxDimension"
        thumbnailCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
            thumbnailCache.remove(cacheKey)
        }
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeFile(path, opts)
            if (bmp != null) {
                thumbnailCache.put(cacheKey, bmp)
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeForOcr(context: Context, uri: Uri, maxDimension: Int = 1280): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun evictByPathPrefix(pathPrefix: String) {
        if (pathPrefix.isBlank()) return
        val keys = thumbnailCache.snapshot().keys.filter { key ->
            key == pathPrefix || key.startsWith("${pathPrefix}_")
        }
        keys.forEach { thumbnailCache.remove(it) }
    }

    fun trimMemory() {
        thumbnailCache.evictAll()
    }

    private fun copyRawBytes(context: Context, uri: Uri, outFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        // Guard low-RAM devices from huge >12MB files
                        if (total > 12L * 1024L * 1024L) {
                            outFile.delete()
                            return false
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return false
            outFile.exists() && outFile.length() > 0L
        } catch (_: Throwable) {
            outFile.delete()
            false
        }
    }

    private fun saveDownsampledBitmap(
        context: Context,
        uri: Uri,
        outFile: File,
        maxDimension: Int,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
        quality: Int = 92
    ): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            } ?: return false

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, opts)
            } ?: return false

            try {
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(format, quality, out)
                }
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
            outFile.exists() && outFile.length() > 0L
        } catch (_: Throwable) {
            outFile.delete()
            false
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            val halfW = width / 2
            val halfH = height / 2
            while (halfW / inSampleSize >= maxDim || halfH / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
