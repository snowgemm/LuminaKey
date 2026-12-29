package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.UserManager
import android.util.Log
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val IMG_STORE_TAG = "ClipboardImageStore"

/**
 * Zero-permission local image & rich media store for:
 * - Image Clipboard (copied screenshots/images & pinned QR codes)
 * - Custom Keyboard Wallpaper (via Android Photo Picker)
 * - Custom Photo Stickers & Imported GIFs
 *
 * Uses a single-read resilient decode pipeline (Android 9+ ImageDecoder with EXIF + HEIF/AVIF/WebP
 * support and software allocation, plus single-stream cache-file fallback for all OEM providers)
 * and a bounded downsampled [LruCache] with Lite Mode RAM cap.
 */
object ClipboardImageStore {

    private const val DEFAULT_CACHE_SIZE = 24
    private const val LITE_CACHE_SIZE = 8
    private const val MAX_SPOOL_BYTES = 32L * 1024L * 1024L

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
        val dir = File(context.applicationContext.filesDir, "clipboard_images").apply { mkdirs() }
        val directMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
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
        val dir = File(context.applicationContext.filesDir, "wallpaper").apply { mkdirs() }
        // Use a unique versioned filename so Compose produceState & IME observers always reload immediately
        val outFile = File(dir, "keyboard_wallpaper_${System.currentTimeMillis()}.jpg")
        val ok = saveDownsampledBitmap(
            context = context,
            uri = uri,
            outFile = outFile,
            maxDimension = 1280,
            format = Bitmap.CompressFormat.JPEG,
            quality = 88
        )
        if (ok) {
            evictByPathPrefix(outFile.absolutePath)
            return outFile.absolutePath
        }
        return null
    }

    /** Nhận ảnh nền đi kèm tệp giao diện. */
    internal fun adoptWallpaper(context: Context, file: File): String {
        val dir = File(context.applicationContext.filesDir, "wallpaper").apply { mkdirs() }
        val target = File(dir, "keyboard_wallpaper_${java.util.UUID.randomUUID()}.jpg")
        file.copyTo(target, overwrite = true)
        return target.absolutePath
    }

    fun keepOnlyWallpapers(context: Context, keep: Set<String>) {
        File(context.applicationContext.filesDir, "wallpaper").listFiles()?.forEach { old ->
            if (old.isFile && old.name.startsWith("keyboard_wallpaper") && old.absolutePath !in keep) {
                evictByPathPrefix(old.absolutePath)
                old.delete()
            }
        }
    }

    fun saveCustomStickerFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.applicationContext.filesDir, "custom_stickers").apply { mkdirs() }
        val outFile = File(dir, "sticker_${System.currentTimeMillis()}.png")
        return if (saveDownsampledBitmap(context, uri, outFile, maxDimension = 512)) {
            outFile.absolutePath
        } else {
            null
        }
    }

    fun saveCustomGifFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.applicationContext.filesDir, "custom_gifs").apply { mkdirs() }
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
            val bmp = decodeLocalFileOriented(file, maxDimension, preferredConfig = Bitmap.Config.RGB_565)
            if (bmp != null) {
                thumbnailCache.put(cacheKey, bmp)
            }
            bmp
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "decodeThumbnail failed for $path", t)
            null
        }
    }

    /** Giải mã ảnh độ phân giải cao hơn (tối đa 1600px, chuẩn EXIF) cho trình phóng to/thu nhỏ bảng nhớ. */
    fun decodeFullForViewer(path: String, maxDimension: Int = 1600): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            decodeLocalFileOriented(file, maxDimension, preferredConfig = Bitmap.Config.ARGB_8888)
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "decodeFullForViewer failed for $path", t)
            null
        }
    }

    fun deleteImageFile(path: String?) {
        if (path.isNullOrBlank()) return
        evictByPathPrefix(path)
        runCatching {
            val f = File(path)
            if (f.exists() && f.isFile) f.delete()
        }
    }

    /** Dọn các ảnh bảng nhớ không còn mục nào tham chiếu để tránh phình bộ nhớ máy. */
    fun pruneOrphanClipboardImages(context: Context, keepPaths: Set<String>) {
        runCatching {
            val dir = File(context.applicationContext.filesDir, "clipboard_images")
            if (!dir.exists()) return
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.absolutePath !in keepPaths) {
                    evictByPathPrefix(file.absolutePath)
                    file.delete()
                }
            }
        }
    }

    private fun decodeLocalFileOriented(
        file: File,
        maxDimension: Int,
        preferredConfig: Bitmap.Config
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                decodeWithImageDecoder(ImageDecoder.createSource(file), maxDimension)
            }.getOrNull()
            if (decoded != null) return decoded
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = preferredConfig
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        return applyExifOrientation(file.absolutePath, raw)
    }

    private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap && !bitmap.isRecycled) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    fun decodeForOcr(context: Context, uri: Uri, maxDimension: Int = 1280): Bitmap? {
        return decodeUriToSoftwareBitmap(context, uri, maxDimension)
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
            outFile.parentFile?.mkdirs()
            openUriStreamWithFallback(context, uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        // Guard low-RAM devices from huge >12MB GIF files
                        if (total > 12L * 1024L * 1024L) {
                            outFile.delete()
                            return false
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return false
            outFile.exists() && outFile.length() > 0L
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "copyRawBytes failed for $uri", t)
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
        val rawBitmap = decodeUriToSoftwareBitmap(context, uri, maxDimension) ?: return false
        var softwareBitmap: Bitmap = rawBitmap
        return try {
            outFile.parentFile?.mkdirs()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                rawBitmap.config == Bitmap.Config.HARDWARE
            ) {
                softwareBitmap = rawBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return false
            }

            val compressed = FileOutputStream(outFile).use { out ->
                val ok = softwareBitmap.compress(format, quality, out)
                out.flush()
                ok
            }
            if (!compressed || !outFile.exists() || outFile.length() <= 0L) {
                outFile.delete()
                false
            } else {
                true
            }
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "saveDownsampledBitmap failed for $uri", t)
            outFile.delete()
            false
        } finally {
            if (softwareBitmap !== rawBitmap && !softwareBitmap.isRecycled) {
                softwareBitmap.recycle()
            }
            if (!rawBitmap.isRecycled) {
                rawBitmap.recycle()
            }
        }
    }

    /**
     * Resilient single-read bitmap decoder for any Photo Picker / Gallery / Cloud content URI:
     * 1. Android 9+ ImageDecoder directly on ContentResolver (supports HEIC/AVIF/WebP/EXIF/UltraHDR).
     * 2. Single-pass spool to a local temp file (never opens a content URI twice!), then
     *    ImageDecoder(File) on API 28+ or BitmapFactory.decodeFile with safe downsampling.
     */
    private fun decodeUriToSoftwareBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): Bitmap? {
        // Tier 1: Direct ImageDecoder on Android 9+ (handles EXIF orientation, HEIF/HEIC, AVIF, WebP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val direct = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                decodeWithImageDecoder(source, maxDimension)
            }.onFailure { err ->
                Log.w(IMG_STORE_TAG, "Direct ImageDecoder failed for $uri, falling back to spool: ${err.message}")
            }.getOrNull()
            if (direct != null) return direct
        }

        // Tier 2: Spool the URI ONCE to a local cache file so we never open a Photo Picker URI twice
        val tempFile = spoolUriToTempFile(context, uri) ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val fromTempDecoder = runCatching {
                    val source = ImageDecoder.createSource(tempFile)
                    decodeWithImageDecoder(source, maxDimension)
                }.onFailure { err ->
                    Log.w(IMG_STORE_TAG, "Temp ImageDecoder failed, trying BitmapFactory: ${err.message}")
                }.getOrNull()
                if (fromTempDecoder != null) return fromTempDecoder
            }
            decodeFileWithBitmapFactory(tempFile, maxDimension)
        } finally {
            tempFile.delete()
        }
    }

    private fun decodeWithImageDecoder(source: ImageDecoder.Source, maxDimension: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val srcW = info.size.width
            val srcH = info.size.height
            val longest = max(srcW, srcH)
            if (longest > maxDimension && longest > 0) {
                val scale = maxDimension.toFloat() / longest.toFloat()
                val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
                val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun decodeFileWithBitmapFactory(file: File, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                // Some providers don't populate bounds cleanly; attempt a direct downsampled decode
                val fallbackOpts = BitmapFactory.Options().apply {
                    inSampleSize = 2
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawFallback = BitmapFactory.decodeFile(file.absolutePath, fallbackOpts) ?: return null
                return applyExifOrientation(file.absolutePath, rawFallback)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = try {
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (_: OutOfMemoryError) {
                opts.inSampleSize = sampleSize * 2
                opts.inPreferredConfig = Bitmap.Config.RGB_565
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } ?: return null
            applyExifOrientation(file.absolutePath, raw)
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "decodeFileWithBitmapFactory failed", t)
            null
        }
    }

    private fun safeCacheDir(context: Context): File {
        val app = context.applicationContext
        val unlocked = runCatching {
            app.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true
        }.getOrDefault(true)
        return if (unlocked) {
            runCatching { app.cacheDir }.getOrElse { app.createDeviceProtectedStorageContext().cacheDir }
        } else {
            app.createDeviceProtectedStorageContext().cacheDir
        }
    }

    private fun spoolUriToTempFile(context: Context, uri: Uri): File? {
        val tempFile = File(safeCacheDir(context), "tmp_img_${System.nanoTime()}")
        return try {
            openUriStreamWithFallback(context, uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16_384)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_SPOOL_BYTES) {
                            tempFile.delete()
                            return null
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return null
            if (tempFile.exists() && tempFile.length() > 0L) tempFile else {
                tempFile.delete()
                null
            }
        } catch (t: Throwable) {
            Log.w(IMG_STORE_TAG, "spoolUriToTempFile failed for $uri", t)
            tempFile.delete()
            null
        }
    }

    private fun openUriStreamWithFallback(context: Context, uri: Uri): InputStream? {
        // Handle file:// URIs directly if provided by OEM pickers
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val file = uri.path?.let { File(it) }
            if (file != null && file.exists() && file.canRead()) {
                return runCatching { file.inputStream() }.getOrNull()
            }
        }
        val resolver = context.contentResolver
        runCatching { resolver.openInputStream(uri) }.getOrNull()?.let { return it }
        runCatching {
            val afd = resolver.openAssetFileDescriptor(uri, "r") ?: return@runCatching null
            try {
                afd.createInputStream()
            } catch (t: Throwable) {
                runCatching { afd.close() }
                throw t
            }
        }.getOrNull()?.let { return it }
        runCatching {
            val pfd = resolver.openFileDescriptor(uri, "r") ?: return@runCatching null
            try {
                ParcelFileDescriptor.AutoCloseInputStream(pfd)
            } catch (t: Throwable) {
                runCatching { pfd.close() }
                throw t
            }
        }.getOrNull()?.let { return it }
        return null
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        val safeMax = maxDim.coerceAtLeast(32)
        var inSampleSize = 1
        if (width > safeMax || height > safeMax) {
            val halfW = width / 2
            val halfH = height / 2
            while ((halfW / inSampleSize >= safeMax || halfH / inSampleSize >= safeMax) && inSampleSize < 64) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
