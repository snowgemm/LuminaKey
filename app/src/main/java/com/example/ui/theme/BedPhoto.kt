package com.example.ui.theme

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
    val vertical: Float = if (res != 0) 0.34f else 0.5f
) {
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
    val width = WallpaperBitmapCache.widthFor(if (tokens.lite) widthPx.coerceAtMost(540) else widthPx)
    val loaded by produceState(photo.cached(width, baked), photo, width, baked) {
        value = photo.cached(width, baked) ?: withContext(Dispatchers.IO) { photo.decode(context, width, baked) }
    }
    val current = loaded ?: return
    val image = current.image
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (!bakeBlur && photo.blurDp > 0.5f) Modifier.blur(photo.blurDp.dp, BlurredEdgeTreatment.Rectangle) else Modifier)
                .drawBehind {
                    val crop = photoCrop(image.width, image.height, size.width, size.height, photo.vertical, photo.zoom)
                    drawImage(
                        image,
                        srcOffset = IntOffset((crop.left * image.width).roundToInt(), (crop.top * image.height).roundToInt()),
                        srcSize = IntSize((crop.width * image.width).roundToInt().coerceAtLeast(1), (crop.height * image.height).roundToInt().coerceAtLeast(1)),
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Medium
                    )
                }
        )
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val crop = photoCrop(image.width, image.height, size.width, size.height, photo.vertical, photo.zoom)
                val shade = shadeColor(tokens)
                val stops = photoShade(current.pixels, crop, tokens, photo.scrimTop, photo.scrimBottom, bands(size))
                    .map { (at, alpha) -> at to shade.copy(alpha = alpha) }
                val brush = Brush.verticalGradient(*stops.toTypedArray())
                onDrawBehind { drawRect(brush) }
            }
        )
    }
}
