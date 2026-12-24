package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import com.example.data.DevicePerformanceInspector
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.PerformanceTier

/**
 * Bộ màu Material cho các thành phần có sẵn. primary là mực chứ không phải màu nhấn,
 * nên chữ và biểu tượng dùng primary luôn đọc được; màu nhấn lấy từ LocalLumina.
 */
internal fun LuminaTokens.toColorScheme(): ColorScheme {
    val surface = key.compositeOver(bed)
    val quiet = if (photo != null) key.compositeOver(surface) else fnKey.compositeOver(bed)
    val line = hairline.compositeOver(surface)
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = ink, onPrimary = bed, primaryContainer = quiet, onPrimaryContainer = ink,
        secondary = ink2, onSecondary = bed, secondaryContainer = quiet, onSecondaryContainer = ink,
        tertiary = ink2, onTertiary = bed, tertiaryContainer = quiet, onTertiaryContainer = ink,
        background = bed, onBackground = ink,
        surface = surface, onSurface = ink, surfaceVariant = quiet, onSurfaceVariant = ink2,
        surfaceTint = Color.Transparent,
        surfaceBright = surface, surfaceDim = bed,
        surfaceContainerLowest = surface, surfaceContainerLow = surface, surfaceContainer = surface,
        surfaceContainerHigh = surface, surfaceContainerHighest = quiet,
        inverseSurface = ink, inverseOnSurface = bed, inversePrimary = bed,
        outline = ink2, outlineVariant = line,
        error = if (isDark) Color(0xFFF2A8A0) else Color(0xFFB3261E),
        onError = if (isDark) Color(0xFF3B0A06) else Color.White,
        errorContainer = if (isDark) Color(0xFF5A1C17) else Color(0xFFF9DEDC),
        onErrorContainer = if (isDark) Color(0xFFF9DEDC) else Color(0xFF6B1410)
    )
}

@RequiresApi(Build.VERSION_CODES.S)
private fun materialYouTokens(context: Context, dark: Boolean): LuminaTokens {
    val c = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val ink = c.onSurface
    return LuminaTokens(
        bed = if (dark) c.surfaceContainerLow else c.surfaceContainerHigh,
        key = if (dark) c.surfaceContainerHighest else c.surfaceContainerLowest,
        fnKey = if (dark) c.surfaceContainer else c.secondaryContainer,
        ink = ink,
        ink2 = c.onSurfaceVariant,
        accent = c.primary,
        onAccent = c.onPrimary
    )
}

/** Màu Material You của máy, null trên Android 11 trở xuống. */
fun systemTokens(context: Context, dark: Boolean): LuminaTokens? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) materialYouTokens(context, dark) else null

fun resolveIsLiteMode(featurePrefs: GboardFeaturePrefs): Boolean =
    featurePrefs.litePerformanceMode || PerformanceTier.fromRaw(featurePrefs.performanceTier) == PerformanceTier.LITE

/** Màu bàn phím theo lựa chọn của người dùng. */
@Composable
fun LuminaKeyTheme(
    settings: KeyboardSettings = KeyboardSettings(),
    featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val powerSave = rememberPowerSave(context)
    val tokens = remember(settings, featurePrefs, systemDarkTheme, context, powerSave) {
        val dynamic = systemTokens(context, systemDarkTheme)
        val tier = DevicePerformanceInspector.resolveEffectiveTier(
            context, PerformanceTier.AUTO, featurePrefs.litePerformanceMode
        )
        resolveKeyboardTokens(settings, featurePrefs, systemDarkTheme, dynamic).copy(lite = powerSave || tier == PerformanceTier.LITE)
    }
    val fontFamily = remember(featurePrefs.keyFontStyle, featurePrefs.customFontPath) {
        resolveKeyFontFamily(featurePrefs.keyFontStyle, featurePrefs.customFontPath)
    }
    val typography = remember(fontFamily) { buildLuminaTypography(fontFamily) }
    ProvideLumina(tokens, typography, content)
}

private val AppTypography by lazy { buildLuminaTypography() }

/** Bộ màu bàn phím đang dùng, để app lấy ảnh làm đầu trang. */
val LocalKeyboardTokens = staticCompositionLocalOf { LuminaThemes.default.tokens }

/** App mặc áo của chủ đề đang chọn: ảnh làm đầu trang, màu nhấn của chủ đề; sáng tối theo máy. */
@Composable
fun LuminaAppTheme(
    settings: KeyboardSettings = KeyboardSettings(),
    featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val keyboard = remember(settings, featurePrefs, dark, context) {
        resolveKeyboardTokens(settings, featurePrefs, dark, systemTokens(context, dark))
    }
    val app = remember(keyboard, dark) { LuminaThemes.app(dark, keyboard) }
    CompositionLocalProvider(LocalKeyboardTokens provides keyboard) { ProvideLumina(app, AppTypography, content) }
}

@Composable
private fun ProvideLumina(tokens: LuminaTokens, typography: Typography, content: @Composable () -> Unit) {
    val scheme = remember(tokens) { tokens.toColorScheme() }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        CompositionLocalProvider(
            LocalLumina provides tokens,
            LocalContentColor provides tokens.ink,
            content = content
        )
    }
}

/** Theo dõi Tiết kiệm pin của máy để bàn phím nhẹ theo. */
@Composable
private fun rememberPowerSave(context: Context): Boolean {
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager }
    var saving by remember { mutableStateOf(power?.isPowerSaveMode == true) }
    DisposableEffect(context) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: android.content.Intent?) {
                saving = power?.isPowerSaveMode == true
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return saving
}
