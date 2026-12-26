package com.example.ui.theme

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.PhotoPixels
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.BedImage
import com.example.data.WallpaperBitmapCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Ảnh nằm sau phím: ảnh có sẵn ([res]) hoặc ảnh riêng ([path]). */
@Immutable
data class BedPhoto(
    @DrawableRes val res: Int = 0,
    val path: String = "",
    /** Màu trung bình, hiện trong lúc ảnh chưa giải mã xong. */
    val average: Color = Color(0xFF14181C),
    val scrimTop: Float = 0.16f,
    val scrimBottom: Float = 0.24f,
    val zoom: Float = 1f,
    val blurDp: Float = 0f,
    /** Vị trí dọc của phần ảnh nhìn thấy: 0 là mép trên, 1 là mép dưới. */
    val vertical: Float = if (res != 0) 0.34f else 0.5f,
    /** Phần ảnh người dùng đã kéo, tính theo phần thừa của ảnh. */
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val saturation: Float = 1f,
    /** Màu pha lên ảnh, độ đậm nằm trong alpha. */
    val tint: Color = Color.Transparent,
    /** Tự phủ đậm thêm sau những hàng chữ chưa đủ rõ. */
    val protect: Boolean = true
) {
    fun crop(image: ImageBitmap, view: Size): PhotoCrop =
        photoCrop(image.width, image.height, view.width, view.height, vertical + offsetY, zoom, 0.5f + offsetX)

    /** Màu người dùng thấy sau khi chỉnh độ rực và pha màu. */
    fun shown(pixels: PhotoPixels): PhotoPixels {
        if (saturation == 1f && tint.alpha == 0f) return pixels
        return PhotoPixels(pixels.width, pixels.height, IntArray(pixels.argb.size) { shownColor(pixels.argb[it]) })
    }

    private fun shownColor(argb: Int): Int {
        val r = argb shr 16 and 255
        val g = argb shr 8 and 255
        val b = argb and 255
        val gray = 0.213f * r + 0.715f * g + 0.072f * b
        fun mix(c: Int, over: Float): Int {
            val vivid = (gray + (c - gray) * saturation).coerceIn(0f, 255f)
            return (vivid * (1f - tint.alpha) + over * 255f * tint.alpha).roundToInt().coerceIn(0, 255)
        }
        return (255 shl 24) or (mix(r, tint.red) shl 16) or (mix(g, tint.green) shl 8) or mix(b, tint.blue)
    }

    fun cached(width: Int, blur: Int): BedImage? =
        if (res != 0) WallpaperBitmapCache.cachedResource(res, width) else WallpaperBitmapCache.cachedFile(path, width, blur)

    /** Giải mã nếu chưa có. Gọi ngoài luồng chính. */
    fun decode(context: Context, width: Int, blur: Int = 0): BedImage? =
        if (res != 0) WallpaperBitmapCache.decodeResource(context, res, width) else WallpaperBitmapCache.decodeFile(path, width, blur)
}

/**
 * Ảnh phủ kín khung và lớp phủ giữ chữ dễ đọc. [bands] cho biết chữ nằm ở đâu trong khung cao [Size].
 * Tự nó là một lớp vẽ riêng, không đọc trạng thái nào của phím.
 */
@Composable
fun PhotoLayer(photo: BedPhoto, tokens: LuminaTokens, widthPx: Int, modifier: Modifier = Modifier, bands: (Size) -> List<TextBand>) {
    val context = LocalContext.current.applicationContext
    val bakeBlur = tokens.lite || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
    val baked = if (bakeBlur) photo.blurDp.toInt() else 0
    val safeWidthPx = widthPx.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels.coerceAtLeast(360)
    val width = WallpaperBitmapCache.widthFor(if (tokens.lite) safeWidthPx.coerceAtMost(540) else safeWidthPx)
    val loaded by produceState(photo.cached(width, baked), photo.res, photo.path, width, baked) {
        value = photo.cached(width, baked) ?: withContext(Dispatchers.IO) {
            runCatching { photo.decode(context, width, baked) }.getOrNull()
        }
    }
    val current = loaded ?: return
    val image = current.image
    val pixels = remember(current, photo.saturation, photo.tint) { photo.shown(current.pixels) }
    val vivid = remember(photo.saturation) {
        if (photo.saturation == 1f) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(photo.saturation) })
    }
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (!bakeBlur && photo.blurDp > 0.5f) Modifier.blur(photo.blurDp.dp, BlurredEdgeTreatment.Rectangle) else Modifier)
                .drawBehind {
                    if (size.width < 1f || size.height < 1f || image.width <= 0 || image.height <= 0) return@drawBehind
                    val dstW = size.width.roundToInt().coerceAtLeast(1)
                    val dstH = size.height.roundToInt().coerceAtLeast(1)
                    val crop = photo.crop(image, size)
                    val srcX = (crop.left * image.width).roundToInt().coerceIn(0, (image.width - 1).coerceAtLeast(0))
                    val srcY = (crop.top * image.height).roundToInt().coerceIn(0, (image.height - 1).coerceAtLeast(0))
                    val srcW = (crop.width * image.width).roundToInt().coerceIn(1, (image.width - srcX).coerceAtLeast(1))
                    val srcH = (crop.height * image.height).roundToInt().coerceIn(1, (image.height - srcY).coerceAtLeast(1))
                    drawImage(
                        image,
                        srcOffset = IntOffset(srcX, srcY),
                        srcSize = IntSize(srcW, srcH),
                        dstSize = IntSize(dstW, dstH),
                        colorFilter = vivid,
                        filterQuality = FilterQuality.Medium
                    )
                    if (photo.tint.alpha > 0f) drawRect(photo.tint)
                }
        )
        Box(
            Modifier.fillMaxSize().drawWithCache {
                if (size.width < 1f || size.height < 1f || image.width <= 0 || image.height <= 0) {
                    return@drawWithCache onDrawBehind {}
                }
                val crop = photo.crop(image, size)
                val shade = shadeColor(tokens)
                val stops = photoShade(pixels, crop, tokens, photo.scrimTop, photo.scrimBottom, if (photo.protect) bands(size) else emptyList())
                    .map { (at, alpha) -> at to shade.copy(alpha = alpha) }
                val brush = if (stops.size >= 2) Brush.verticalGradient(*stops.toTypedArray()) else null
                onDrawBehind { if (brush != null) drawRect(brush) }
            }
        )
    }
}
