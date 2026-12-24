package com.example.data.community

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.example.data.PlainFailure
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/** Mã hóa lại ảnh nền trước khi đăng: WebP, cạnh dài tối đa 1440, không quá 600 KB, không còn dữ liệu chụp. */
object PhotoPack {
    const val MAX_SIDE = 1440

    fun encode(file: File, maxBytes: Int = CommunityLimits.PHOTO_BYTES): ByteArray {
        val broken = PlainFailure("Không đọc được ảnh nền này. Thử chọn ảnh khác nhé.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw broken
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        // Vẽ lại từ điểm ảnh nên vị trí và thông tin máy ảnh trong tệp gốc không đi theo.
        var bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: throw broken
        bitmap = scaled(bitmap, MAX_SIDE)
        @Suppress("DEPRECATION")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
        var quality = 86
        while (true) {
            val out = ByteArrayOutputStream()
            bitmap.compress(format, quality, out)
            if (out.size() <= maxBytes) return out.toByteArray()
            if (quality > 46) quality -= 10 else bitmap = scaled(bitmap, (max(bitmap.width, bitmap.height) * 0.8f).roundToInt())
        }
    }

    private fun scaled(bitmap: Bitmap, side: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= side) return bitmap
        val ratio = side.toFloat() / longest
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).roundToInt().coerceAtLeast(1), (bitmap.height * ratio).roundToInt().coerceAtLeast(1), true)
    }
}
