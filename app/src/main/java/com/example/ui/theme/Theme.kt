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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.example.data.CuratedPresets
import com.example.data.DevicePerformanceInspector
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.PerformanceTier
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
    val keyLabelContent: Color,
    val specularBorderTop: Color,
    val specularBorderBottom: Color,
    val topCausticSheen: Color,
    val pressSpecularGlow: Color,
    val accentGlow: Color,
    val glideTrailColor: Color,
    val glassOpacity: Float,
    val glassBlurDp: Float = 14f,
    val specularRimIntensity: Float = 0.85f,
    val ecoBatteryMode: Boolean = false,
    val litePerformanceMode: Boolean = false,
    val showKeyBorders: Boolean = true,
    val isGboardMaterialStyle: Boolean = false,
    val keyMaterialStyle: KeyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS,
    val keyShapeStyle: KeyShapeStyle = KeyShapeStyle.SQUIRCLE,
    val keyShadowElevationDp: Float = 1.5f,
    val customKeyBorderColor: Color = Color.Unspecified,
    val customToolbarSurface: Color = Color.Unspecified,
    val secondaryHintColor: Color = Color.Unspecified,
    val effectiveTier: PerformanceTier = PerformanceTier.ULTRA
)

val LocalLiquidGlass = staticCompositionLocalOf {
    LiquidGlassTokens(
        isDark = false,
        glassSurface = Color(0xCCF4F8FD),
        glassElevatedSurface = Color(0xE8FFFFFF),
        keySurface = Color(0xD9FFFFFF),
        keyActionSurface = Color(0xCCDCE6F4),
        keyActionContent = Color(0xFF0F1F2C),
        keyLabelContent = Color(0xFF0B1724),
        specularBorderTop = Color(0xE6FFFFFF),
        specularBorderBottom = Color(0x2E0E7490),
        topCausticSheen = Color(0x66FFFFFF),
        pressSpecularGlow = Color(0x4D0E7490),
        accentGlow = ArcticPrimary,
        glideTrailColor = ArcticPrimary,
        glassOpacity = 0.74f,
        glassBlurDp = 14f,
        specularRimIntensity = 0.85f,
        ecoBatteryMode = false,
        litePerformanceMode = false,
        showKeyBorders = true,
        isGboardMaterialStyle = false
    )
}

fun resolveEffectiveDark(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    systemDarkTheme: Boolean
): Boolean {
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)
    val visualStyle = runCatching {
        KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(KeyboardVisualStyle.LIQUID_GLASS)

    return when {
        visualStyle == KeyboardVisualStyle.OLED_DARK -> true
        resolvedMode == ThemeMode.SYSTEM_DYNAMIC -> systemDarkTheme
        resolvedMode == ThemeMode.PRESET -> preset?.darkSurface ?: systemDarkTheme
        resolvedMode == ThemeMode.CUSTOM -> featurePrefs.customThemeDarkSurface
        else -> systemDarkTheme
    }
}

fun resolveIsLiteMode(featurePrefs: GboardFeaturePrefs): Boolean {
    val tier = PerformanceTier.fromRaw(featurePrefs.performanceTier)
    return featurePrefs.litePerformanceMode || tier == PerformanceTier.LITE
}

fun resolveColorSchemeForTheme(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    effectiveDark: Boolean
): ColorScheme {
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)
    val visualStyle = runCatching {
        KeyboardVisualStyle.valueOf(featurePrefs.visualStyle)
    }.getOrDefault(KeyboardVisualStyle.LIQUID_GLASS)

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
            val tint = featurePrefs.wallpaperTintHex.takeIf { it.isNotBlank() }?.let {
                parseHexColor(it, accent)
            }
            buildCustomColorScheme(accent, effectiveDark, tint)
        }
    }
}

private fun buildCustomColorScheme(accent: Color, dark: Boolean, tint: Color? = null): ColorScheme {
    val base = if (dark) DarkFallbackScheme else LightFallbackScheme
    val surfaceTint = tint ?: accent
    return if (dark) {
        base.copy(
            primary = lerp(accent, Color.White, 0.22f),
            onPrimary = Color(0xFF041A24),
            primaryContainer = lerp(accent, Color(0xFF0A141E), 0.62f),
            onPrimaryContainer = Color(0xFFF0F9FF),
            secondary = lerp(accent, Color(0xFF818CF8), 0.35f),
            background = lerp(Color(0xFF060C14), surfaceTint, 0.08f),
            onBackground = Color(0xFFF1F7FD),
            surface = lerp(Color(0xFF0C1522), surfaceTint, 0.10f),
            onSurface = Color(0xFFF1F7FD),
            onSurfaceVariant = Color(0xFFB3C7D6)
        )
    } else {
        base.copy(
            primary = lerp(accent, Color(0xFF082032), 0.10f),
            onPrimary = Color.White,
            primaryContainer = lerp(accent, Color.White, 0.78f),
            onPrimaryContainer = lerp(accent, Color.Black, 0.62f),
            secondary = lerp(accent, Color(0xFF3B82F6), 0.32f),
            background = lerp(Color(0xFFF2F7FC), surfaceTint, 0.09f),
            onBackground = Color(0xFF0B1924),
            surface = lerp(Color(0xFFF8FBFF), surfaceTint, 0.06f),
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
    }.getOrDefault(KeyboardVisualStyle.LIQUID_GLASS)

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

    val opacity = settings.glassOpacity.toFloat().coerceIn(0.20f, 0.96f)
    val effectiveTier = remember(context, featurePrefs.performanceTier, featurePrefs.litePerformanceMode) {
        DevicePerformanceInspector.resolveEffectiveTier(
            context = context,
            requestedTier = PerformanceTier.fromRaw(featurePrefs.performanceTier),
            legacyLiteFlag = featurePrefs.litePerformanceMode
        )
    }
    val isLite = effectiveTier == PerformanceTier.LITE
    val isBalanced = effectiveTier == PerformanceTier.BALANCED
    val blurDp = when {
        isLite -> 0f
        isBalanced -> featurePrefs.glassBlurDp.coerceIn(0f, 10f)
        else -> featurePrefs.glassBlurDp.coerceIn(0f, 24f)
    }
    val rimIntensity = featurePrefs.specularRimIntensity.coerceIn(0f, 1f)
    val keyMaterial = KeyMaterialStyle.fromRaw(featurePrefs.keyMaterialStyle)
    val keyShape = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle)
    val isMaterialStyle = visualStyle == KeyboardVisualStyle.GBOARD_MATERIAL ||
        visualStyle == KeyboardVisualStyle.OLED_DARK ||
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST ||
        isLite

    val customKeyFill = featurePrefs.customKeyFillHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified).takeIf { c -> c != Color.Unspecified }
    }
    val customActionFill = featurePrefs.customActionKeyHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified).takeIf { c -> c != Color.Unspecified }
    }
    val customKeyText = featurePrefs.customKeyTextHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified).takeIf { c -> c != Color.Unspecified }
    }
    val customGlideTrail = featurePrefs.customGlideTrailHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, colorScheme.primary)
    } ?: colorScheme.primary

    val baseTokens = when {
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST && effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF000000),
            glassElevatedSurface = Color(0xFF121212),
            keySurface = Color(0xFF1A1A1A),
            keyActionSurface = Color(0xFF2B2B2B),
            keyActionContent = Color(0xFFFFFFFF),
            keyLabelContent = Color(0xFFFFFFFF),
            specularBorderTop = Color(0xFFFFFFFF),
            specularBorderBottom = Color(0xFFCBD5E1),
            topCausticSheen = Color.Transparent,
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.35f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = 1f,
            glassBlurDp = 0f,
            specularRimIntensity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = true,
            isGboardMaterialStyle = true,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        visualStyle == KeyboardVisualStyle.HIGH_CONTRAST && !effectiveDark -> LiquidGlassTokens(
            isDark = false,
            glassSurface = Color(0xFFF3F4F6),
            glassElevatedSurface = Color(0xFFFFFFFF),
            keySurface = Color(0xFFFFFFFF),
            keyActionSurface = Color(0xFFE2E8F0),
            keyActionContent = Color(0xFF000000),
            keyLabelContent = Color(0xFF000000),
            specularBorderTop = Color(0xFF000000),
            specularBorderBottom = Color(0xFF000000),
            topCausticSheen = Color.Transparent,
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.25f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = 1f,
            glassBlurDp = 0f,
            specularRimIntensity = 1f,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = true,
            isGboardMaterialStyle = true,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        visualStyle == KeyboardVisualStyle.OLED_DARK -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF000000),
            glassElevatedSurface = Color(0xFF0E0E10),
            keySurface = if (featurePrefs.showKeyBorders && keyMaterial != KeyMaterialStyle.BORDERLESS) Color(0xFF17191E) else Color.Transparent,
            keyActionSurface = Color(0xFF232730),
            keyActionContent = Color(0xFFF4F7FA),
            keyLabelContent = Color(0xFFF8FAFC),
            specularBorderTop = Color.White.copy(alpha = 0.16f * rimIntensity),
            specularBorderBottom = colorScheme.primary.copy(alpha = 0.18f * rimIntensity),
            topCausticSheen = Color.White.copy(alpha = 0.08f * rimIntensity),
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.32f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = 1f,
            glassBlurDp = 0f,
            specularRimIntensity = rimIntensity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        isMaterialStyle && effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = Color(0xFF1B1D21),
            glassElevatedSurface = Color(0xFF24272D),
            keySurface = if (featurePrefs.showKeyBorders && keyMaterial != KeyMaterialStyle.BORDERLESS) Color(0xFF31343B) else Color.Transparent,
            keyActionSurface = lerp(colorScheme.primaryContainer, Color(0xFF262A33), 0.55f),
            keyActionContent = Color(0xFFF1F5F9),
            keyLabelContent = Color(0xFFF8FAFC),
            specularBorderTop = Color.White.copy(alpha = 0.12f * rimIntensity),
            specularBorderBottom = Color.Black.copy(alpha = 0.45f),
            topCausticSheen = Color.White.copy(alpha = 0.07f * rimIntensity),
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.28f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = 1f,
            glassBlurDp = 0f,
            specularRimIntensity = rimIntensity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        isMaterialStyle && !effectiveDark -> LiquidGlassTokens(
            isDark = false,
            glassSurface = lerp(colorScheme.surfaceContainerLow, Color(0xFFECEFF4), 0.45f),
            glassElevatedSurface = Color.White,
            keySurface = if (featurePrefs.showKeyBorders && keyMaterial != KeyMaterialStyle.BORDERLESS) Color.White else Color.Transparent,
            keyActionSurface = lerp(colorScheme.primaryContainer, Color(0xFFD5DCE6), 0.45f),
            keyActionContent = Color(0xFF0F1F2C),
            keyLabelContent = Color(0xFF0F1F2C),
            specularBorderTop = Color.Black.copy(alpha = 0.07f),
            specularBorderBottom = Color.Black.copy(alpha = 0.16f),
            topCausticSheen = Color.White.copy(alpha = 0.45f * rimIntensity),
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.22f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = 1f,
            glassBlurDp = 0f,
            specularRimIntensity = rimIntensity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = true,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        effectiveDark -> LiquidGlassTokens(
            isDark = true,
            glassSurface = lerp(colorScheme.surface, Color(0xFF0A1320), 0.30f).copy(alpha = (opacity * 0.72f).coerceIn(0.24f, 0.88f)),
            glassElevatedSurface = lerp(colorScheme.surfaceVariant, Color.White, 0.06f).copy(alpha = (opacity * 0.82f).coerceIn(0.32f, 0.92f)),
            keySurface = when (keyMaterial) {
                KeyMaterialStyle.BORDERLESS -> Color.Transparent
                KeyMaterialStyle.LUMINOUS_OUTLINE -> Color(0xFF0B1220).copy(alpha = (opacity * 0.50f).coerceIn(0.22f, 0.72f))
                KeyMaterialStyle.FROSTED_CRYSTAL -> lerp(colorScheme.surfaceVariant, Color.White, 0.16f).copy(alpha = (opacity * 0.76f).coerceIn(0.28f, 0.88f))
                else -> lerp(colorScheme.surfaceVariant, Color.White, 0.10f).copy(alpha = (opacity * 0.74f).coerceIn(0.26f, 0.88f))
            },
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.80f).coerceIn(0.34f, 0.92f)),
            keyActionContent = colorScheme.onPrimaryContainer,
            keyLabelContent = Color(0xFFF8FAFC),
            specularBorderTop = Color.White.copy(alpha = (0.38f * rimIntensity).coerceIn(0.06f, 0.65f)),
            specularBorderBottom = colorScheme.primary.copy(alpha = (0.24f * rimIntensity).coerceIn(0.05f, 0.55f)),
            topCausticSheen = Color.White.copy(alpha = (0.20f * rimIntensity).coerceIn(0f, 0.34f)),
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.42f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = opacity,
            glassBlurDp = blurDp,
            specularRimIntensity = rimIntensity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = false,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
        else -> LiquidGlassTokens(
            isDark = false,
            glassSurface = Color.White.copy(alpha = (opacity * 0.66f).coerceIn(0.26f, 0.88f)),
            glassElevatedSurface = Color.White.copy(alpha = (opacity * 0.84f).coerceIn(0.42f, 0.95f)),
            keySurface = when (keyMaterial) {
                KeyMaterialStyle.BORDERLESS -> Color.Transparent
                KeyMaterialStyle.LUMINOUS_OUTLINE -> Color.White.copy(alpha = (opacity * 0.45f).coerceIn(0.20f, 0.70f))
                KeyMaterialStyle.FROSTED_CRYSTAL -> Color.White.copy(alpha = (opacity * 0.78f).coerceIn(0.38f, 0.92f))
                else -> Color.White.copy(alpha = (opacity * 0.76f).coerceIn(0.36f, 0.92f))
            },
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.82f).coerceIn(0.38f, 0.94f)),
            keyActionContent = colorScheme.onPrimaryContainer,
            keyLabelContent = Color(0xFF0B1826),
            specularBorderTop = Color.White.copy(alpha = (0.94f * rimIntensity).coerceIn(0.25f, 0.98f)),
            specularBorderBottom = colorScheme.primary.copy(alpha = (0.24f * rimIntensity).coerceIn(0.08f, 0.45f)),
            topCausticSheen = Color.White.copy(alpha = (0.58f * rimIntensity).coerceIn(0f, 0.78f)),
            pressSpecularGlow = colorScheme.primary.copy(alpha = 0.30f),
            accentGlow = colorScheme.primary,
            glideTrailColor = customGlideTrail,
            glassOpacity = opacity,
            glassBlurDp = blurDp,
            specularRimIntensity = rimIntensity,
            ecoBatteryMode = settings.ecoBatteryMode,
            litePerformanceMode = isLite,
            showKeyBorders = featurePrefs.showKeyBorders,
            isGboardMaterialStyle = false,
            keyMaterialStyle = keyMaterial,
            keyShapeStyle = keyShape
        )
    }

    val customBorderColor = featurePrefs.customKeyBorderHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified)
    } ?: Color.Unspecified
    val customToolbarColor = featurePrefs.customToolbarHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified)
    } ?: Color.Unspecified
    val customSecondaryColor = featurePrefs.customSecondaryTextHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Unspecified)
    } ?: Color.Unspecified

    val effectiveShadow = when {
        isLite -> 0f
        isBalanced -> (featurePrefs.keyShadowElevationDp * 0.6f).coerceIn(0f, 2f)
        else -> featurePrefs.keyShadowElevationDp.coerceIn(0f, 6f)
    }

    val glassTokens = baseTokens.copy(
        keySurface = customKeyFill?.copy(
            alpha = if (keyMaterial == KeyMaterialStyle.BORDERLESS) 0f else opacity.coerceIn(0.32f, 0.96f)
        ) ?: baseTokens.keySurface,
        keyActionSurface = customActionFill?.copy(alpha = opacity.coerceIn(0.45f, 0.96f))
            ?: baseTokens.keyActionSurface,
        keyLabelContent = customKeyText ?: baseTokens.keyLabelContent,
        keyShadowElevationDp = effectiveShadow,
        customKeyBorderColor = customBorderColor,
        customToolbarSurface = customToolbarColor,
        secondaryHintColor = customSecondaryColor,
        effectiveTier = effectiveTier
    )

    val activeFontFamily: FontFamily = remember(
        featurePrefs.keyFontStyle,
        featurePrefs.customFontPath,
        featurePrefs.syncFontToCompanionApp
    ) {
        if (featurePrefs.syncFontToCompanionApp) {
            resolveKeyFontFamily(featurePrefs.keyFontStyle, featurePrefs.customFontPath)
        } else {
            BeVietnamProFontFamily
        }
    }
    val dynamicTypography = remember(activeFontFamily) {
        buildLuminaTypography(activeFontFamily)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = dynamicTypography
    ) {
        CompositionLocalProvider(
            LocalLiquidGlass provides glassTokens,
            LocalContentColor provides colorScheme.onBackground
        ) {
            content()
        }
    }
}
