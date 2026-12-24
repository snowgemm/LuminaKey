package com.example.ime

import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.WallpaperBitmapCache
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.bottomStripIsLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Thanh điều hướng trong suốt để ảnh nền chạy tới mép dưới màn hình. */
@Suppress("DEPRECATION")
internal fun Window.makeNavigationBarTransparent() {
    navigationBarColor = Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) isNavigationBarContrastEnforced = false
}

/** Chọn biểu tượng điều hướng đậm hay trắng theo phần ảnh nằm ngay dưới nó. */
@Composable
internal fun NavigationBarIcons(window: Window?) {
    val tokens = LocalLumina.current
    val view: View = LocalView.current
    val context = LocalContext.current.applicationContext
    LaunchedEffect(tokens, window, view.width) {
        if (window == null) return@LaunchedEffect
        val screenWidth = context.resources.displayMetrics.widthPixels
        val width = WallpaperBitmapCache.widthFor(if (tokens.lite) screenWidth.coerceAtMost(540) else screenWidth)
        val light = withContext(Dispatchers.IO) {
            val image = tokens.photo?.let { it.cached(width, 0) ?: it.decode(context, width) }
            bottomStripIsLight(tokens, image, view.width.coerceAtLeast(1).toFloat(), view.height.coerceAtLeast(1).toFloat())
        }
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = light
    }
}
