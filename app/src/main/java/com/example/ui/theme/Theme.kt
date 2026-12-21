package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.example.data.CuratedPresets
import com.example.data.KeyboardSettings
import com.example.data.ThemeMode

private val DarkFallbackScheme = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = ObsidianOnPrimary,
    primaryContainer = ObsidianPrimaryContainer,
    onPrimaryContainer = ObsidianOnPrimaryContainer,
    secondary = ObsidianSecondary,
    onSecondary = ObsidianOnSecondary,
    secondaryContainer = ObsidianSecondaryContainer,
    onSecondaryContainer = ObsidianOnSecondaryContainer,
    tertiary = ObsidianTertiary,
    onTertiary = ObsidianOnTertiary,
    tertiaryContainer = ObsidianTertiaryContainer,
    onTertiaryContainer = ObsidianOnTertiaryContainer,
    background = ObsidianBackground,
    onBackground = ObsidianOnBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val LightFallbackScheme = lightColorScheme(
    primary = ArcticPrimary,
    onPrimary = ArcticOnPrimary,
    primaryContainer = ArcticPrimaryContainer,
    onPrimaryContainer = ArcticOnPrimaryContainer,
    secondary = ArcticSecondary,
    onSecondary = ArcticOnSecondary,
    secondaryContainer = ArcticSecondaryContainer,
    onSecondaryContainer = ArcticOnSecondaryContainer,
    tertiary = ArcticTertiary,
    onTertiary = ArcticOnTertiary,
    tertiaryContainer = ArcticTertiaryContainer,
    onTertiaryContainer = ArcticOnTertiaryContainer,
    background = ArcticBackground,
    onBackground = ArcticOnBackground,
    surface = ArcticSurface,
    onSurface = ArcticOnSurface,
    surfaceVariant = ArcticSurfaceVariant,
    onSurfaceVariant = ArcticOnSurfaceVariant,
    outline = ArcticOutline,
    outlineVariant = ArcticOutlineVariant
)

@Immutable
data class LiquidGlassTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassElevatedSurface: Color,
    val keySurface: Color,
    val keyActionSurface: Color,
    val specularBorderTop: Color,
    val specularBorderBottom: Color,
    val accentGlow: Color,
    val glassOpacity: Float,
    val ecoBatteryMode: Boolean,
    val litePerformanceMode: Boolean = false,
    val showKeyBorders: Boolean = true,
    val isGboardMaterialStyle: Boolean = true
)

val LocalLiquidGlass = staticCompositionLocalOf {
    LiquidGlassTokens(
        isDark = false,
        glassSurface = Color(0xFFF0F4F9),
        glassElevatedSurface = Color(0xFFFFFFFF),
        keySurface = Color(0xFFFFFFFF),
        keyActionSurface = Color(0xFFDCE6F4),
        specularBorderTop = Color(0x22000000),
        specularBorderBottom = Color(0x33000000),
        accentGlow = ArcticPrimary,
        glassOpacity = 0.92f,
        ecoBatteryMode = false,
        litePerformanceMode = false,
        showKeyBorders = true,
        isGboardMaterialStyle = true
    )
}

private fun buildCustomColorScheme(accent: Color, dark: Boolean, tint: Color? = null): ColorScheme {
    val base = if (dark) DarkFallbackScheme else LightFallbackScheme
    val surfaceTint = tint ?: accent
    return if (dark) {
        base.copy(
            primary = lerp(accent, Color.White, 0.25f),
            primaryContainer = lerp(accent, Color(0xFF0A141E), 0.65f),
            onPrimaryContainer = Color(0xFFF0F9FF),
            secondary = lerp(accent, Color(0xFF818CF8), 0.35f),
            background = lerp(Color(0xFF070F18), surfaceTint, 0.08f),
            surface = lerp(Color(0xFF0C1724), surfaceTint, 0.10f)
        )
    } else {
        base.copy(
            primary = lerp(accent, Color(0xFF082032), 0.12f),
            primaryContainer = lerp(accent, Color.White, 0.80f),
            onPrimaryContainer = lerp(accent, Color.Black, 0.60f),
            secondary = lerp(accent, Color(0xFF3B82F6), 0.35f),
            background = lerp(Color(0xFFF2F7FB), surfaceTint, 0.08f),
            surface = lerp(Color(0xFFF8FBFE), surfaceTint, 0.06f)
        )
    }
}

@Composable
fun LuminaKeyTheme(
    settings: KeyboardSettings = KeyboardSettings(),
    featurePrefs: com.example.data.GboardFeaturePrefs = com.example.data.GboardFeaturePrefs(),
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)
    val visualStyle = runCatching {
        com.example.data.KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(com.example.data.KeyboardVisualStyle.GBOARD_MATERIAL)

    val effectiveDark = when {
        visualStyle == com.example.data.KeyboardVisualStyle.OLED_DARK -> true
        resolvedMode == ThemeMode.SYSTEM_DYNAMIC -> systemDarkTheme
        resolvedMode == ThemeMode.PRESET -> preset?.darkSurface ?: systemDarkTheme
        else -> systemDarkTheme
    }

    val colorScheme = when (resolvedMode) {
        ThemeMode.SYSTEM_DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (effectiveDark) DarkFallbackScheme else LightFallbackScheme
            }
        }
        ThemeMode.PRESET -> {
            if (preset != null) {
                val accent = parseHexColor(preset.accentHex, ArcticPrimary)
                val tint = parseHexColor(preset.tintHex, ArcticBackground)
                buildCustomColorScheme(accent, preset.darkSurface, tint)
            } else {
                if (effectiveDark) DarkFallbackScheme else LightFallbackScheme
            }
        }
        ThemeMode.CUSTOM -> {
            val accent = parseHexColor(settings.customAccentHex, ArcticPrimary)
            buildCustomColorScheme(accent, effectiveDark)
        }
    }

    val opacity = settings.glassOpacity.toFloat().coerceIn(0.25f, 0.96f)
    val isLite = featurePrefs.litePerformanceMode || settings.ecoBatteryMode
    val isMaterialStyle = visualStyle == com.example.data.KeyboardVisualStyle.GBOARD_MATERIAL ||
        visualStyle == com.example.data.KeyboardVisualStyle.OLED_DARK ||
        isLite

    val glassTokens = when {
        visualStyle == com.example.data.KeyboardVisualStyle.OLED_DARK -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF000000),
            glassElevatedSurface = Color(0xFF0E0E10),
            keySurface = if (featurePrefs.showKeyBorders) Color(0xFF1A1B1E) else Color.Transparent,
            keyActionSurface = Color(0xFF23262D),
            specularBorderTop = Color.White.copy(alpha = 0.08f),
            specularBorderBottom = Color.Black,
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = true,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true
        )
        isMaterialStyle && effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF1B1D21),
            glassElevatedSurface = Color(0xFF24272D),
            keySurface = if (featurePrefs.showKeyBorders) Color(0xFF31343B) else Color.Transparent,
            keyActionSurface = Color(0xFF262A33),
            specularBorderTop = Color.White.copy(alpha = 0.07f),
            specularBorderBottom = Color.Black.copy(alpha = 0.45f),
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true
        )
        isMaterialStyle && !effectiveDark -> LiquidGlassTokens(
            isDark = false,
            glassSurface = lerp(colorScheme.surfaceContainerLow, Color(0xFFECEFF4), 0.45f),
            glassElevatedSurface = Color.White,
            keySurface = if (featurePrefs.showKeyBorders) Color.White else Color.Transparent,
            keyActionSurface = lerp(colorScheme.primaryContainer, Color(0xFFD5DCE6), 0.45f),
            specularBorderTop = Color.Black.copy(alpha = 0.06f),
            specularBorderBottom = Color.Black.copy(alpha = 0.16f),
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true
        )
        effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = colorScheme.surface.copy(alpha = (opacity * 0.80f).coerceIn(0.36f, 0.90f)),
            glassElevatedSurface = colorScheme.surfaceVariant.copy(alpha = (opacity * 0.90f).coerceIn(0.48f, 0.95f)),
            keySurface = lerp(colorScheme.surfaceVariant, Color.White, 0.08f).copy(alpha = (opacity * 0.86f).coerceIn(0.42f, 0.94f)),
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.84f).coerceIn(0.45f, 0.92f)),
            specularBorderTop = Color.White.copy(alpha = 0.24f),
            specularBorderBottom = colorScheme.primary.copy(alpha = 0.16f),
            accentGlow = colorScheme.primary,
            glassOpacity = opacity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = false
        )
        else -> LiquidGlassTokens(
            isDark = false,
            glassSurface = Color.White.copy(alpha = (opacity * 0.84f).coerceIn(0.45f, 0.93f)),
            glassElevatedSurface = Color.White.copy(alpha = (opacity * 0.94f).coerceIn(0.60f, 0.97f)),
            keySurface = Color.White.copy(alpha = (opacity * 0.92f).coerceIn(0.55f, 0.96f)),
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.88f).coerceIn(0.50f, 0.95f)),
            specularBorderTop = Color.White.copy(alpha = 0.90f),
            specularBorderBottom = colorScheme.outlineVariant.copy(alpha = 0.42f),
            accentGlow = colorScheme.primary,
            glassOpacity = opacity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = false
        )
    }

    CompositionLocalProvider(LocalLiquidGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuminaTypography,
            content = content
        )
    }
}
