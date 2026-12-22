package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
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

private val OledDarkColorScheme = darkColorScheme(
    primary = Color(0xFF56CCF2),
    onPrimary = Color(0xFF001E2B),
    primaryContainer = Color(0xFF0C3B54),
    onPrimaryContainer = Color(0xFFE6F6FF),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF14184E),
    secondaryContainer = Color(0xFF232859),
    onSecondaryContainer = Color(0xFFE8EBFF),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF0F4C47),
    onTertiaryContainer = Color(0xFFD6FFF9),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F7FA),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFF4F7FA),
    surfaceVariant = Color(0xFF1A1C20),
    onSurfaceVariant = Color(0xFFB8C4D0),
    outline = Color(0xFF5A6572),
    outlineVariant = Color(0xFF2A2E35)
)

private val HighContrastDarkScheme = darkColorScheme(
    primary = Color(0xFFFFEA00),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF2B2B00),
    onPrimaryContainer = Color(0xFFFFF59D),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF00363D),
    onSecondaryContainer = Color(0xFFE0F7FA),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFFFFFFFF),
    outlineVariant = Color(0xFF94A3B8)
)

private val HighContrastLightScheme = lightColorScheme(
    primary = Color(0xFF003E8C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0E4FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF005B4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8F7EE),
    onSecondaryContainer = Color(0xFF00201C),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5EAF0),
    onSurfaceVariant = Color(0xFF1E293B),
    outline = Color(0xFF000000),
    outlineVariant = Color(0xFF334155)
)

@Immutable
data class LiquidGlassTokens(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassElevatedSurface: Color,
    val keySurface: Color,
    val keyActionSurface: Color,
    val keyActionContent: Color,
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
        keyActionContent = Color(0xFF0F1F2C),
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

/**
 * Pure helper to determine dark/light mode consistently across both ColorScheme and LiquidGlassTokens.
 * Ensures OLED_DARK always forces dark text-contrast polarity regardless of selected preset.
 */
fun resolveEffectiveDark(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    systemDarkTheme: Boolean
): Boolean {
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)
    val visualStyle = runCatching {
        KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)

    return when {
        visualStyle == KeyboardVisualStyle.OLED_DARK -> true
        resolvedMode == ThemeMode.SYSTEM_DYNAMIC -> systemDarkTheme
        resolvedMode == ThemeMode.PRESET -> preset?.darkSurface ?: systemDarkTheme
        resolvedMode == ThemeMode.CUSTOM -> featurePrefs.customThemeDarkSurface
        else -> systemDarkTheme
    }
}

/**
 * Pure helper strictly separating Lite Performance Mode from Eco Battery Mode
 * so disabling Lite Mode ALWAYS restores the user's chosen visualStyle (Liquid Glass, Wallpaper, etc.).
 */
fun resolveIsLiteMode(featurePrefs: GboardFeaturePrefs): Boolean = featurePrefs.litePerformanceMode

fun resolveColorSchemeForTheme(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    effectiveDark: Boolean
): ColorScheme {
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)
    val visualStyle = runCatching {
        KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)

    if (visualStyle == KeyboardVisualStyle.OLED_DARK) {
        return OledDarkColorScheme
    }
    if (visualStyle == KeyboardVisualStyle.HIGH_CONTRAST) {
        return if (effectiveDark) HighContrastDarkScheme else HighContrastLightScheme
    }

    return when (resolvedMode) {
        ThemeMode.SYSTEM_DYNAMIC -> {
            if (effectiveDark) DarkFallbackScheme else LightFallbackScheme
        }
        ThemeMode.PRESET -> {
            if (preset != null) {
                val accent = parseHexColor(preset.accentHex, ArcticPrimary)
                val tint = parseHexColor(preset.tintHex, ArcticBackground)
                buildCustomColorScheme(accent, effectiveDark, tint)
            } else {
                if (effectiveDark) DarkFallbackScheme else LightFallbackScheme
            }
        }
        ThemeMode.CUSTOM -> {
            val accent = parseHexColor(settings.customAccentHex, ArcticPrimary)
            buildCustomColorScheme(accent, effectiveDark)
        }
    }
}

private fun buildCustomColorScheme(accent: Color, dark: Boolean, tint: Color? = null): ColorScheme {
    val base = if (dark) DarkFallbackScheme else LightFallbackScheme
    val surfaceTint = tint ?: accent
    return if (dark) {
        base.copy(
            primary = lerp(accent, Color.White, 0.25f),
            onPrimary = Color(0xFF041A24),
            primaryContainer = lerp(accent, Color(0xFF0A141E), 0.65f),
            onPrimaryContainer = Color(0xFFF0F9FF),
            secondary = lerp(accent, Color(0xFF818CF8), 0.35f),
            background = lerp(Color(0xFF070F18), surfaceTint, 0.08f),
            onBackground = Color(0xFFEFF6FC),
            surface = lerp(Color(0xFF0C1724), surfaceTint, 0.10f),
            onSurface = Color(0xFFEFF6FC),
            onSurfaceVariant = Color(0xFFB3C7D6)
        )
    } else {
        base.copy(
            primary = lerp(accent, Color(0xFF082032), 0.12f),
            onPrimary = Color.White,
            primaryContainer = lerp(accent, Color.White, 0.80f),
            onPrimaryContainer = lerp(accent, Color.Black, 0.65f),
            secondary = lerp(accent, Color(0xFF3B82F6), 0.35f),
            background = lerp(Color(0xFFF2F7FB), surfaceTint, 0.08f),
            onBackground = Color(0xFF0B1924),
            surface = lerp(Color(0xFFF8FBFE), surfaceTint, 0.06f),
            onSurface = Color(0xFF0F1F2C),
            onSurfaceVariant = Color(0xFF3E5566)
        )
    }
}

@Composable
fun LuminaKeyTheme(
    settings: KeyboardSettings = KeyboardSettings(),
    featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val visualStyle = runCatching {
        KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)

    val effectiveDark = resolveEffectiveDark(settings, featurePrefs, systemDarkTheme)

    val colorScheme = when {
        visualStyle == KeyboardVisualStyle.OLED_DARK -> OledDarkColorScheme
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST ->
            if (effectiveDark) HighContrastDarkScheme else HighContrastLightScheme
        resolvedMode == ThemeMode.SYSTEM_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> resolveColorSchemeForTheme(settings, featurePrefs, effectiveDark)
    }

    val opacity = settings.glassOpacity.toFloat().coerceIn(0.25f, 0.96f)
    // CRITICAL FIX: Strictly decouple Lite Performance Mode from Eco Battery Mode so turning OFF Lite Mode always restores visualStyle!
    val isLite = resolveIsLiteMode(featurePrefs)
    val isMaterialStyle = visualStyle == KeyboardVisualStyle.GBOARD_MATERIAL ||
        visualStyle == KeyboardVisualStyle.OLED_DARK ||
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST ||
        isLite

    val glassTokens = when {
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST && effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF000000),
            glassElevatedSurface = Color(0xFF121212),
            keySurface = Color(0xFF1A1A1A),
            keyActionSurface = Color(0xFF2B2B2B),
            keyActionContent = Color(0xFFFFFFFF),
            specularBorderTop = Color(0xFFFFFFFF),
            specularBorderBottom = Color(0xFFCBD5E1),
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = true,
            isGboardMaterialStyle = true
        )
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST && !effectiveDark -> LiquidGlassTokens(
            isDark = false,
            glassSurface = Color(0xFFF3F4F6),
            glassElevatedSurface = Color(0xFFFFFFFF),
            keySurface = Color(0xFFFFFFFF),
            keyActionSurface = Color(0xFFE2E8F0),
            keyActionContent = Color(0xFF000000),
            specularBorderTop = Color(0xFF000000),
            specularBorderBottom = Color(0xFF000000),
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = true,
            isGboardMaterialStyle = true
        )
        visualStyle == KeyboardVisualStyle.OLED_DARK -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF000000),
            glassElevatedSurface = Color(0xFF0E0E10),
            keySurface = if (featurePrefs.showKeyBorders) Color(0xFF1A1B1E) else Color.Transparent,
            keyActionSurface = Color(0xFF23262D),
            keyActionContent = Color(0xFFF4F7FA),
            specularBorderTop = Color.White.copy(alpha = 0.12f),
            specularBorderBottom = Color.Black,
            accentGlow = colorScheme.primary,
            glassOpacity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true
        )
        isMaterialStyle && effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF1B1D21),
            glassElevatedSurface = Color(0xFF24272D),
            keySurface = if (featurePrefs.showKeyBorders) Color(0xFF31343B) else Color.Transparent,
            keyActionSurface = lerp(colorScheme.primaryContainer, Color(0xFF262A33), 0.55f),
            keyActionContent = Color(0xFFF1F5F9),
            specularBorderTop = Color.White.copy(alpha = 0.08f),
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
            keyActionContent = Color(0xFF0F1F2C),
            specularBorderTop = Color.Black.copy(alpha = 0.07f),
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
            keyActionContent = colorScheme.onPrimaryContainer,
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
            keyActionContent = colorScheme.onPrimaryContainer,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LuminaTypography
    ) {
        // CRITICAL FIX: Always provide LocalContentColor from resolved colorScheme so Text/Icon never default to Color.Black on dark themes!
        CompositionLocalProvider(
            LocalLiquidGlass provides glassTokens,
            LocalContentColor provides colorScheme.onBackground
        ) {
            content()
        }
    }
}
