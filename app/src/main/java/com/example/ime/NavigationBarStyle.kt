package com.example.ime

import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import com.example.data.LuminaCrashGuard
import com.example.data.WallpaperBitmapCache
import com.example.ui.KeyboardGesturesAndShield
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.bottomStripIsLight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Thanh điều hướng trong suốt để ảnh nền chạy tới mép dưới màn hình. */
@Suppress("DEPRECATION")
internal fun Window.makeNavigationBarTransparent() {
    runCatching {
        navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) isNavigationBarContrastEnforced = false
    }
}

/** Chọn biểu tượng điều hướng đậm hay trắng theo phần ảnh nằm ngay dưới nó (có fallback cho Android 7.0–7.1). */
@Suppress("DEPRECATION")
@Composable
internal fun NavigationBarIcons(window: Window?) {
    val tokens = LocalLumina.current
    val view: View = LocalView.current
    val context = LocalContext.current.applicationContext
    var viewSize by remember(view) { mutableStateOf(IntSize(view.width, view.height)) }
    DisposableEffect(view) {
        val listener = View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val next = IntSize((right - left).coerceAtLeast(0), (bottom - top).coerceAtLeast(0))
            if (next != viewSize) viewSize = next
        }
        view.addOnLayoutChangeListener(listener)
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    var lastAppliedLight by remember(window) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(tokens.photo?.res, tokens.photo?.path, tokens.bed, tokens.lite, window, viewSize) {
        if (window == null || viewSize.width <= 0 || viewSize.height <= 0) return@LaunchedEffect
        val light = try {
            val screenWidth = context.resources.displayMetrics.widthPixels.coerceAtLeast(360)
            val width = WallpaperBitmapCache.widthFor(if (tokens.lite) screenWidth.coerceAtMost(540) else screenWidth)
            val w = viewSize.width.toFloat()
            val h = viewSize.height.toFloat()
            withContext(Dispatchers.IO) {
                val image = tokens.photo?.let { runCatching { it.cached(width, 0) ?: it.decode(context, width) }.getOrNull() }
                bottomStripIsLight(tokens, image, w, h)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            LuminaCrashGuard.recordHandled(context, "NavigationBarStyle.measure", t)
            !tokens.isDark
        }
        if (lastAppliedLight == light) return@LaunchedEffect
        try {
            if (KeyboardGesturesAndShield.needsLegacyLightNavScrim(Build.VERSION.SDK_INT, light)) {
                window.navigationBarColor = 0x66000000
            } else {
                window.navigationBarColor = Color.TRANSPARENT
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = light
            }
            lastAppliedLight = light
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            LuminaCrashGuard.recordHandled(context, "NavigationBarStyle.apply", t)
        }
    }
}
