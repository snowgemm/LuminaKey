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
    val ecoBatteryMode: Boolean
)

val LocalLiquidGlass = staticCompositionLocalOf {
    LiquidGlassTokens(
        isDark = false,
        glassSurface = Color(0xB8FFFFFF),
        glassElevatedSurface = Color(0xD9FFFFFF),
        keySurface = Color(0xCCFFFFFF),
        keyActionSurface = Color(0xB8E0F2FE),
        specularBorderTop = Color(0xE6FFFFFF),
        specularBorderBottom = Color(0x4D94A3B8),
        accentGlow = ArcticPrimary,
        glassOpacity = 0.72f,
        ecoBatteryMode = false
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
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val resolvedMode = ThemeMode.fromRaw(settings.themeMode)
    val preset = CuratedPresets.findById(settings.selectedPresetId)

    val effectiveDark = when (resolvedMode) {
        ThemeMode.SYSTEM_DYNAMIC -> systemDarkTheme
        ThemeMode.PRESET -> preset?.darkSurface ?: systemDarkTheme
        ThemeMode.CUSTOM -> systemDarkTheme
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

    val opacity = settings.glassOpacity.toFloat().coerceIn(0.25f, 0.95f)
    val glassTokens = if (effectiveDark) {
        LiquidGlassTokens(
            isDark = true,
            glassSurface = colorScheme.surface.copy(alpha = (opacity * 0.78f).coerceIn(0.32f, 0.88f)),
            glassElevatedSurface = colorScheme.surfaceVariant.copy(alpha = (opacity * 0.88f).coerceIn(0.45f, 0.94f)),
            keySurface = lerp(colorScheme.surfaceVariant, Color.White, 0.08f).copy(alpha = (opacity * 0.85f).coerceIn(0.40f, 0.94f)),
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.82f).coerceIn(0.45f, 0.92f)),
            specularBorderTop = Color.White.copy(alpha = 0.28f),
            specularBorderBottom = colorScheme.primary.copy(alpha = 0.16f),
            accentGlow = colorScheme.primary,
            glassOpacity = opacity,
            ecoBatteryMode = settings.ecoBatteryMode
        )
    } else {
        LiquidGlassTokens(
            isDark = false,
            glassSurface = Color.White.copy(alpha = (opacity * 0.82f).coerceIn(0.42f, 0.92f)),
            glassElevatedSurface = Color.White.copy(alpha = (opacity * 0.94f).coerceIn(0.58f, 0.96f)),
            keySurface = Color.White.copy(alpha = (opacity * 0.92f).coerceIn(0.55f, 0.96f)),
            keyActionSurface = colorScheme.primaryContainer.copy(alpha = (opacity * 0.88f).coerceIn(0.50f, 0.95f)),
            specularBorderTop = Color.White.copy(alpha = 0.92f),
            specularBorderBottom = colorScheme.outlineVariant.copy(alpha = 0.45f),
            accentGlow = colorScheme.primary,
            glassOpacity = opacity,
            ecoBatteryMode = settings.ecoBatteryMode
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
