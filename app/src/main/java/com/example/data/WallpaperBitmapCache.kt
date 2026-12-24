package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Bản thu nhỏ của ảnh nền, dùng để đo sáng tối dưới từng hàng chữ. */
class PhotoPixels(val width: Int, val height: Int, val argb: IntArray) {
    companion object {
        fun of(bitmap: Bitmap, width: Int = 48, height: Int = 64): PhotoPixels {
            val small = Bitmap.createScaledBitmap(bitmap, width, height, true)
            val out = IntArray(width * height)
            small.getPixels(out, 0, width, 0, 0, width, height)
            return PhotoPixels(width, height, out)
        }
    }
}

class BedImage(val image: ImageBitmap, val pixels: PhotoPixels, internal val bytes: Int)

/** Ảnh nền đã giải mã, dùng chung cho ảnh có sẵn và ảnh riêng. Các hàm decode chạy ngoài luồng chính. */
object WallpaperBitmapCache {
    private const val PHOTO_WIDTH = 1080
    private const val MAX_KB = 24 * 1024
    private val cache = object : LruCache<String, BedImage>(MAX_KB) {
        override fun sizeOf(key: String, value: BedImage): Int = (value.bytes / 1024).coerceAtLeast(1)
    }

    /** Làm tròn lên vài cỡ cố định để các chỗ gần cỡ nhau dùng chung một ảnh. */
    fun widthFor(viewWidthPx: Int): Int = intArrayOf(160, 540, 720).firstOrNull { it >= viewWidthPx } ?: PHOTO_WIDTH

    private fun resourceKey(res: Int, width: Int) = "res:$res:$width"
    private fun fileKey(path: String, width: Int, blur: Int) = "file:$path:$width:$blur"

    fun cachedResource(@DrawableRes res: Int, width: Int): BedImage? = cache.get(resourceKey(res, width))
    fun cachedFile(path: String, width: Int, blur: Int): BedImage? = cache.get(fileKey(path, width, blur))

    fun decodeResource(context: Context, @DrawableRes res: Int, width: Int): BedImage? {
        cachedResource(res, width)?.let { return it }
        val options = BitmapFactory.Options().apply {
            inDensity = PHOTO_WIDTH
            inTargetDensity = width
            inSampleSize = if (width * 4 <= PHOTO_WIDTH) 2 else 1
        }
        val bitmap = runCatching { BitmapFactory.decodeResource(context.resources, res, options) }.getOrNull() ?: return null
        return store(resourceKey(res, width), bitmap)
    }

    fun decodeFile(path: String, width: Int, blur: Int = 0): BedImage? {
        if (path.isBlank()) return null
        cachedFile(path, width, blur)?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(path, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= width) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull() ?: return null
        val bitmap = if (blur > 0) softened(raw, blur).also { if (it !== raw) raw.recycle() } else raw
        return store(fileKey(path, width, blur), bitmap)
    }

    private fun store(key: String, bitmap: Bitmap): BedImage {
        bitmap.prepareToDraw()
        return BedImage(bitmap.asImageBitmap(), PhotoPixels.of(bitmap), bitmap.byteCount).also { cache.put(key, it) }
    }

    /** Làm mờ bằng thu nhỏ rồi phóng lại, chỉ một lần, cho máy yếu và Android 11 trở xuống. */
    private fun softened(source: Bitmap, radius: Int): Bitmap {
        val factor = when {
            radius >= 16 -> 6
            radius >= 8 -> 4
            else -> 2
        }
        val small = Bitmap.createScaledBitmap(
            source, (source.width / factor).coerceAtLeast(16), (source.height / factor).coerceAtLeast(16), true
        )
        return Bitmap.createScaledBitmap(small, source.width, source.height, true).also { if (small !== it) small.recycle() }
    }

    fun trim() {
        cache.evictAll()
    }

    /** Bỏ mọi ảnh trừ ảnh đang dùng, để lần mở bàn phím sau không phải giải mã lại. */
    fun trimExcept(photo: BedImage?) {
        cache.snapshot().forEach { (key, value) -> if (value !== photo) cache.remove(key) }
    }
}
