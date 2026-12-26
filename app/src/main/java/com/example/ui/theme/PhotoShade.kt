package com.example.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.BedImage
import com.example.data.PhotoPixels
import kotlin.math.pow

/** Phần ảnh nhìn thấy, tính theo tỉ lệ 0..1 của cả ảnh. */
data class PhotoCrop(val left: Float, val top: Float, val width: Float, val height: Float)

/** Ảnh phủ kín khung. [vertical] 0.34 để chủ thể nằm sau thanh gợi ý. */
fun photoCrop(imageWidth: Int, imageHeight: Int, viewWidth: Float, viewHeight: Float, vertical: Float, zoom: Float, horizontal: Float = 0.5f): PhotoCrop {
    if (imageWidth <= 0 || imageHeight <= 0 || !viewWidth.isFinite() || !viewHeight.isFinite() || viewWidth <= 0f || viewHeight <= 0f) {
        return PhotoCrop(0f, 0f, 1f, 1f)
    }
    val safeZoom = if (zoom.isFinite()) zoom.coerceAtLeast(1f) else 1f
    val scale = maxOf(viewWidth / imageWidth, viewHeight / imageHeight) * safeZoom
    if (!scale.isFinite() || scale <= 0f) return PhotoCrop(0f, 0f, 1f, 1f)
    val w = (viewWidth / (scale * imageWidth)).coerceIn(0f, 1f)
    val h = (viewHeight / (scale * imageHeight)).coerceIn(0f, 1f)
    val safeH = if (horizontal.isFinite()) horizontal.coerceIn(0f, 1f) else 0.5f
    val safeV = if (vertical.isFinite()) vertical.coerceIn(0f, 1f) else 0.5f
    return PhotoCrop((1f - w) * safeH, (1f - h) * safeV, w, h)
}

/** Một dải ngang của khung: chữ màu [ink] nằm trên một trong các [surfaces]; Transparent là nằm thẳng trên ảnh. */
data class TextBand(val top: Float, val bottom: Float, val ink: Color, val surfaces: List<Color>)

private const val BINS = 14
/** Nhỉnh hơn 4.5 vì đo trên bản thu nhỏ của ảnh. */
private const val TARGET = 4.75f

private val Linear = FloatArray(256) {
    val c = it / 255f
    if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
}

private fun luminance(r: Float, g: Float, b: Float): Float {
    fun lin(v: Float) = Linear[(v * 255f + 0.5f).toInt().coerceIn(0, 255)]
    return 0.2126f * lin(r) + 0.7152f * lin(g) + 0.0722f * lin(b)
}

private fun luminance(argb: Int) =
    0.2126f * Linear[argb shr 16 and 255] + 0.7152f * Linear[argb shr 8 and 255] + 0.0722f * Linear[argb and 255]

private fun ratio(a: Float, b: Float) = if (a > b) (a + 0.05f) / (b + 0.05f) else (b + 0.05f) / (a + 0.05f)

/** Màu phủ lên ảnh: đen dưới chữ trắng, trắng dưới chữ đậm. */
fun shadeColor(tokens: LuminaTokens): Color = if (tokens.isDark) Color.Black else Color.White

/**
 * Độ phủ theo chiều dọc: bắt đầu từ mức của chủ đề, chỉ đậm thêm ở dải nào chữ chưa đạt 4.5:1.
 * Lấy điểm ở mức 95% chứ không phải điểm gắt nhất, để một vầng trăng mảnh không làm tối cả ảnh.
 */
fun photoShade(pixels: PhotoPixels, crop: PhotoCrop, tokens: LuminaTokens, scrimTop: Float, scrimBottom: Float, bands: List<TextBand>): List<Pair<Float, Float>> {
    val veil = if (tokens.isDark) 0f else 1f
    val need = FloatArray(BINS) { bin ->
        val y0 = bin / BINS.toFloat()
        val y1 = (bin + 1) / BINS.toFloat()
        val row = pixelsBetween(pixels, crop, y0, y1).sortedBy { luminance(it) }
        val base = scrimTop + (scrimBottom - scrimTop) * (y0 + y1) / 2f
        if (row.isEmpty()) return@FloatArray base
        val worst = row[((row.size - 1) * if (tokens.isDark) 0.95f else 0.05f).toInt().coerceIn(0, row.lastIndex)]
        bands.filter { it.bottom > y0 && it.top < y1 }
            .maxOfOrNull { band -> band.surfaces.maxOfOrNull { alphaFor(worst, band.ink, it, veil, base) } ?: base } ?: base
    }
    // Mỗi mốc lấy mức cao nhất của hai dải kề, nên chỗ chuyển tiếp mềm vẫn không dải nào bị thiếu.
    return List(BINS) { i ->
        (i + 0.5f) / BINS to maxOf(need[(i - 1).coerceAtLeast(0)], need[i], need[(i + 1).coerceAtMost(BINS - 1)])
    }
}

private fun pixelsBetween(p: PhotoPixels, crop: PhotoCrop, y0: Float, y1: Float): List<Int> {
    if (p.width <= 0 || p.height <= 0 || p.argb.isEmpty()) return emptyList()
    fun index(fraction: Float, size: Int): Int {
        val safe = if (fraction.isFinite()) fraction else 0f
        return (safe * size).toInt().coerceIn(0, size - 1)
    }
    val top = index(crop.top + crop.height * y0, p.height)
    val bottom = index(crop.top + crop.height * y1, p.height).coerceAtLeast(top)
    val left = index(crop.left, p.width)
    val right = index(crop.left + crop.width, p.width).coerceAtLeast(left)
    return buildList(((bottom - top + 1) * (right - left + 1)).coerceAtLeast(1)) {
        for (y in top..bottom) {
            val rowBase = y * p.width
            for (x in left..right) {
                val idx = rowBase + x
                if (idx in p.argb.indices) add(p.argb[idx])
            }
        }
    }
}

private fun alphaFor(pixel: Int, ink: Color, surface: Color, veil: Float, base: Float): Float {
    val inkLuminance = luminance(ink.toArgb())
    // Chữ cùng phía sáng tối với lớp phủ thì phủ thêm chỉ làm khó đọc hơn; màu phím đã lo cho chữ này.
    if (ratio(inkLuminance, veil) < TARGET) return base
    val r = (pixel shr 16 and 255) / 255f
    val g = (pixel shr 8 and 255) / 255f
    val b = (pixel and 255) / 255f
    fun under(c: Float, over: Float, alpha: Float) = (c * (1f - alpha) + veil * alpha) * (1f - surface.alpha) + over * surface.alpha
    var alpha = base
    while (alpha < 0.94f) {
        val back = luminance(under(r, surface.red, alpha), under(g, surface.green, alpha), under(b, surface.blue, alpha))
        if (ratio(inkLuminance, back) >= TARGET) return alpha
        alpha += 0.02f
    }
    return alpha
}

/** Phần dưới cùng của bàn phím, nơi nằm thanh điều hướng, có đủ sáng để dùng biểu tượng đậm không. */
fun bottomStripIsLight(tokens: LuminaTokens, image: BedImage?, viewWidth: Float, viewHeight: Float): Boolean {
    val photo = tokens.photo
    val bed = tokens.bed.toArgb()
    val average = if (photo == null || image == null || viewWidth <= 0f || viewHeight <= 0f) {
        luminance(photo?.average?.toArgb() ?: bed)
    } else {
        val crop = photo.crop(image.image, Size(viewWidth, viewHeight))
        val samples = pixelsBetween(photo.shown(image.pixels), crop, 0.9f, 1f)
        if (samples.isEmpty()) luminance(photo.average.toArgb())
        else samples.map { luminance(it) }.average().toFloat()
    }
    val veil = if (tokens.isDark) 0f else 1f
    val shade = photo?.scrimBottom ?: 0f
    val shown = average * (1f - shade) + veil * shade
    return ratio(shown, 0f) >= ratio(shown, 1f)
}
