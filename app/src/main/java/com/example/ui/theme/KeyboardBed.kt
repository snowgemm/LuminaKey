package com.example.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.WallpaperBitmapCache

/** Nền bàn phím: một màu phẳng, hoặc ảnh riêng phủ tối cho đến khi chữ đọc được. */
@Composable
fun KeyboardBed(prefs: GboardFeaturePrefs, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    Box(modifier.clipToBounds().background(tokens.bed)) {
        if (tokens.isPhoto) PhotoBed(prefs, tokens)
    }
}

@Composable
private fun PhotoBed(prefs: GboardFeaturePrefs, tokens: LuminaTokens) {
    val path = prefs.wallpaperImagePath
    val blur = prefs.wallpaperBlurDp.coerceIn(0f, 24f)
    val bakeBlur = tokens.lite || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
    val baked = if (bakeBlur) blur.toInt() else 0
    val photo = remember(path, baked, tokens.lite) {
        WallpaperBitmapCache.getOrDecodeFile(path, if (tokens.lite) 480 else 720, baked)
    } ?: return
    val brightest = remember(photo) { brightestColor(photo) }
    val scrim = photoScrimAlpha(brightest, tokens.ink2, prefs.wallpaperDimAlpha)
    val zoom = prefs.wallpaperZoom.coerceIn(1f, 2.2f)
    Image(
        bitmap = photo,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = zoom
                scaleY = zoom
            }
            .then(if (!bakeBlur && blur > 0.5f) Modifier.blur(blur.dp, BlurredEdgeTreatment.Rectangle) else Modifier)
    )
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim)))
}

private fun brightestColor(photo: ImageBitmap): Color {
    val small = Bitmap.createScaledBitmap(photo.asAndroidBitmap(), 24, 24, true)
    val pixels = IntArray(24 * 24)
    small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
    return pixels.map { Color(it) }.maxBy { it.luminance() }
}
