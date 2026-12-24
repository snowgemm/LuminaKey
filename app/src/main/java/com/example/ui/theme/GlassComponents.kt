package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BuiltInWallpapers
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.PerformanceTier
import com.example.data.WallpaperBitmapCache
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves the user's chosen KeyShapeStyle into a Compose Shape.
 */
fun resolveKeycapShape(shapeStyle: KeyShapeStyle, cornerRadiusDp: Float): Shape = when (shapeStyle) {
    KeyShapeStyle.ROUNDED -> RoundedCornerShape(cornerRadiusDp.coerceIn(6f, 20f).dp)
    KeyShapeStyle.SQUIRCLE -> RoundedCornerShape((cornerRadiusDp * 1.15f).coerceIn(10f, 22f).dp)
    KeyShapeStyle.PILL -> RoundedCornerShape(50)
    KeyShapeStyle.FLAT -> RoundedCornerShape(4.dp)
    KeyShapeStyle.CIRCLE -> CircleShape
}

/**
 * True 5-Layer Liquid Glass optical modifier for cards, toolbars, and keycaps:
 * - Translucent refractive gradient fill (or flat solid fill on LITE devices for 0 GPU overhead)
 * - Diagonal 45° specular rim highlight (or custom Pro Studio border color)
 * - Top inner caustic light reflection band (skipped on LITE devices)
 * - Configurable subtle occlusion shadow (skipped on LITE devices)
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tokens: LiquidGlassTokens,
    fillColor: Color = tokens.keySurface,
    isPressed: Boolean = false,
    isActionKey: Boolean = false
): Modifier {
    val material = tokens.keyMaterialStyle
    val isLite = tokens.litePerformanceMode || tokens.effectiveTier == PerformanceTier.LITE
    if (material == KeyMaterialStyle.BORDERLESS && !isActionKey && !isPressed) {
        return this.clip(shape)
    }

    val rimWidth = when {
        material == KeyMaterialStyle.LUMINOUS_OUTLINE -> 1.4.dp
        tokens.isGboardMaterialStyle -> 0.6.dp
        else -> 1.0.dp
    }

    val customBorder = tokens.customKeyBorderColor
    val borderBrush = when {
        customBorder != null -> Brush.linearGradient(
            colors = listOf(
                customBorder.copy(alpha = if (isPressed) 0.98f else 0.80f),
                customBorder.copy(alpha = if (isPressed) 0.85f else 0.45f)
            )
        )
        material == KeyMaterialStyle.LUMINOUS_OUTLINE -> Brush.linearGradient(
            colors = listOf(
                tokens.accentGlow.copy(alpha = if (isPressed) 0.95f else 0.72f),
                tokens.specularBorderTop.copy(alpha = 0.65f),
                tokens.accentGlow.copy(alpha = 0.45f)
            )
        )
        isPressed -> Brush.linearGradient(
            colors = listOf(
                tokens.accentGlow.copy(alpha = 0.90f),
                tokens.specularBorderTop
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                tokens.specularBorderTop,
                tokens.specularBorderTop.copy(alpha = tokens.specularBorderTop.alpha * 0.35f),
                tokens.specularBorderBottom
            )
        )
    }

    val topFill = fillColor.copy(alpha = (fillColor.alpha + if (tokens.isDark) 0.08f else 0.10f).coerceAtMost(0.98f))
    val bottomFill = fillColor

    val baseShadowDp = tokens.keyShadowElevationDp.coerceIn(0f, 6f)
    val softShadow = when {
        isLite -> Modifier
        material == KeyMaterialStyle.SOFT_3D -> Modifier.shadow(
            elevation = if (isPressed) 1.dp else (baseShadowDp + 2.5f).coerceAtLeast(3.5f).dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.50f else 0.22f),
            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.60f else 0.25f)
        )
        baseShadowDp > 0.2f -> Modifier.shadow(
            elevation = if (isPressed) 0.dp else baseShadowDp.dp,
            shape = shape,
            ambientColor = tokens.accentGlow.copy(alpha = 0.12f),
            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.36f else 0.14f)
        )
        else -> Modifier
    }

    val backgroundMod = if (isLite) {
        Modifier.background(if (isPressed) topFill else fillColor)
    } else {
        Modifier.background(
            brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill))
        )
    }

    val borderMod = if (tokens.showKeyBorders || customBorder != null || material == KeyMaterialStyle.LUMINOUS_OUTLINE || !tokens.isGboardMaterialStyle) {
        if (isLite) {
            Modifier.border(
                BorderStroke(rimWidth, customBorder ?: tokens.specularBorderTop.copy(alpha = 0.55f)),
                shape
            )
        } else {
            Modifier.border(BorderStroke(rimWidth, borderBrush), shape)
        }
    } else {
        Modifier
    }

    val sheenMod = if (isLite) {
        Modifier
    } else {
        Modifier.drawWithContent {
            drawContent()
            // Layer 3: Top inner caustic light reflection band (authentic refractive glass)
            if (!tokens.isGboardMaterialStyle && tokens.topCausticSheen.alpha > 0.01f) {
                val sheenHeight = (size.height * 0.36f).coerceAtLeast(6f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tokens.topCausticSheen,
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = sheenHeight
                    ),
                    topLeft = Offset(2f, 1f),
                    size = Size((size.width - 4f).coerceAtLeast(0f), sheenHeight),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
            // Layer 4: Reactive specular press glow
            if (isPressed) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.pressSpecularGlow,
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
        }
    }

    return this
        .then(softShadow)
        .clip(shape)
        .then(backgroundMod)
        .then(borderMod)
        .then(sheenMod)
}

/**
 * Layer 1 Optical Backdrop for Keyboard Surface:
 * - Zero live GPU Modifier.blur on LITE devices (uses pre-baked RGB_565 downsampled bitmap + frosted veil)
 * - Supports user photo, built-in art, or Pro Studio custom multi-stop gradient
 * - Supports X/Y focus offset, zoom, saturation, adaptive dim scrim, tint color + alpha, and smooth top fade
 */
@Composable
fun KeyboardOpticalBackdrop(
    featurePrefs: GboardFeaturePrefs,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val isLite = glass.litePerformanceMode || glass.effectiveTier == PerformanceTier.LITE

    val photoPath = featurePrefs.wallpaperImagePath.takeIf { it.isNotBlank() && File(it).exists() }
    val builtInPreset = BuiltInWallpapers.findById(featurePrefs.wallpaperPresetId)
        ?.takeIf { it.drawableRes != null }

    val effectiveBlur = if (photoPath != null || builtInPreset != null) {
        featurePrefs.wallpaperBlurDp.coerceIn(0f, 24f)
    } else {
        glass.glassBlurDp.coerceIn(0f, 24f)
    }

    // On LITE devices: pre-bake CPU downscale blur & cap to 480px RGB_565 (cuts RAM ~75% & GPU 0ms)
    val userBitmap = remember(photoPath, isLite, if (isLite) effectiveBlur.toInt() else 0) {
        if (photoPath == null) null
        else WallpaperBitmapCache.getOrDecodeFile(
            path = photoPath,
            maxDimensionPx = if (isLite) 480 else 720,
            preBlurRadius = if (isLite) effectiveBlur.toInt() else 0
        )
    }

    val zoom = featurePrefs.wallpaperZoom.coerceIn(1.0f, 2.2f)
    val offsetX = featurePrefs.wallpaperOffsetX.coerceIn(-0.45f, 0.45f)
    val offsetY = featurePrefs.wallpaperOffsetY.coerceIn(-0.45f, 0.45f)
    val saturation = featurePrefs.wallpaperSaturation.coerceIn(0f, 1.8f)
    val saturationFilter = remember(saturation) {
        if (kotlin.math.abs(saturation - 1.0f) < 0.03f) {
            null
        } else {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
        }
    }

    val tintColor = featurePrefs.wallpaperTintHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Transparent)
    }
    val tintAlpha = featurePrefs.wallpaperTintAlpha.coerceIn(0f, 0.65f)

    // Only use live RenderEffect GPU blur on BALANCED/ULTRA Android 12+ devices
    val blurModifier = if (!isLite && effectiveBlur > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(effectiveBlur.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            userBitmap != null -> {
                Image(
                    bitmap = userBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = saturationFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = size.width * offsetX
                            translationY = size.height * offsetY
                        }
                        .then(blurModifier)
                )
            }
            builtInPreset?.drawableRes != null -> {
                Image(
                    painter = painterResource(id = builtInPreset.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = saturationFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = size.width * offsetX
                            translationY = size.height * offsetY
                        }
                        .then(blurModifier)
                )
            }
            featurePrefs.gradientEnabled -> {
                val startColor = parseHexColor(featurePrefs.gradientStartHex, colors.primaryContainer)
                val endColor = parseHexColor(featurePrefs.gradientEndHex, colors.tertiaryContainer)
                val angleRad = (featurePrefs.gradientAngleDeg.coerceIn(0f, 360f) * PI / 180.0).toFloat()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val dx = cos(angleRad) * size.maxDimension * 0.6f
                    val dy = sin(angleRad) * size.maxDimension * 0.6f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(startColor, endColor),
                            start = Offset(cx - dx, cy - dy),
                            end = Offset(cx + dx, cy + dy)
                        )
                    )
                }
            }
            !glass.isGboardMaterialStyle && !isLite -> {
                // Authentic ambient liquid mesh underneath frosted glass when no wallpaper is chosen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = if (glass.isDark) {
                                    listOf(
                                        Color(0xFF07111F),
                                        colors.primaryContainer.copy(alpha = 0.55f),
                                        Color(0xFF0A1424)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFEAF3FC),
                                        colors.primaryContainer.copy(alpha = 0.60f),
                                        Color(0xFFF3ECFF)
                                    )
                                }
                            )
                        )
                        .then(blurModifier)
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = if (glass.isDark) 0.28f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.22f),
                            radius = size.maxDimension * 0.52f
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.22f),
                        radius = size.maxDimension * 0.52f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.tertiary.copy(alpha = if (glass.isDark) 0.22f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.84f, size.height * 0.78f),
                            radius = size.maxDimension * 0.48f
                        ),
                        center = Offset(size.width * 0.84f, size.height * 0.78f),
                        radius = size.maxDimension * 0.48f
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(glass.glassSurface)
                )
            }
        }

        // Layer 1b: Adaptive contrast scrim so key labels are always crisp over any photo
        val hasPhoto = userBitmap != null || builtInPreset?.drawableRes != null
        if (hasPhoto) {
            val dimAlpha = featurePrefs.wallpaperDimAlpha.coerceIn(0.05f, 0.85f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (glass.isDark) {
                            Color.Black.copy(alpha = dimAlpha)
                        } else {
                            Color.White.copy(alpha = (dimAlpha * 0.72f).coerceIn(0.08f, 0.76f))
                        }
                    )
            )
            // Frosted veil fallback on Android 8-11 or LITE mode
            if ((Build.VERSION.SDK_INT < Build.VERSION_CODES.S || isLite) && effectiveBlur > 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            glass.glassSurface.copy(alpha = (effectiveBlur / 42f).coerceIn(0.10f, 0.46f))
                        )
                )
            }
        } else if (!glass.isGboardMaterialStyle && !featurePrefs.gradientEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glass.glassSurface)
            )
        }

        // Optional user tint overlay
        if (tintColor != null && tintColor != Color.Transparent && tintAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintColor.copy(alpha = tintAlpha))
            )
        }

        // Optional smooth top fade so keyboard blends gracefully into host app
        val topFade = if (featurePrefs.wallpaperTopFade) 0.28f else 0f
        if (topFade > 0.02f) {
            val fadeColor = if (glass.isDark) Color(0xFF0B111C) else Color(0xFFF5F8FD)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to fadeColor.copy(alpha = topFade),
                            0.28f to Color.Transparent
                        )
                    )
            )
        }
    }
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val isLite = glass.litePerformanceMode || glass.effectiveTier == PerformanceTier.LITE
    CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            if (!isLite && !glass.ecoBatteryMode) {
                Image(
                    painter = painterResource(
                        id = if (glass.isDark) {
                            R.drawable.img_bg_aurora_glass_1797939628900
                        } else {
                            R.drawable.img_bg_sakura_mist_1797939627259
                        }
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (glass.isDark) 0.28f else 0.36f,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(18.dp, BlurredEdgeTreatment.Rectangle)
                            } else {
                                Modifier
                            }
                        )
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = if (glass.isDark) 0.18f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.10f),
                            radius = size.minDimension * 0.72f
                        ),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.16f, size.height * 0.10f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.tertiary.copy(alpha = if (glass.isDark) 0.15f else 0.11f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.68f),
                            radius = size.minDimension * 0.68f
                        ),
                        radius = size.minDimension * 0.68f,
                        center = Offset(size.width * 0.88f, size.height * 0.68f)
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    tintOverride: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val isLite = glass.litePerformanceMode || glass.effectiveTier == PerformanceTier.LITE
    val fillColor = tintOverride ?: if (elevated) glass.glassElevatedSurface else glass.glassSurface
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            glass.specularBorderTop,
            glass.specularBorderTop.copy(alpha = glass.specularBorderTop.alpha * 0.35f),
            glass.specularBorderBottom
        )
    )
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (isLite) {
                        Modifier.background(fillColor)
                    } else {
                        Modifier
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.98f)),
                                        fillColor
                                    )
                                )
                            )
                            .drawWithContent {
                                drawContent()
                                if (glass.topCausticSheen.alpha > 0.01f) {
                                    val h = (size.height * 0.24f).coerceIn(8f, 36f)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                glass.topCausticSheen.copy(alpha = glass.topCausticSheen.alpha * 0.55f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = h
                                        ),
                                        size = Size(size.width, h)
                                    )
                                }
                            }
                    }
                )
                .border(BorderStroke(1.dp, borderBrush), shape),
            content = content
        )
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    cornerRadius: Dp = 999.dp,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (selected) colors.primaryContainer.copy(alpha = 0.92f) else glass.glassSurface
    val fg = if (selected) colors.onPrimaryContainer else colors.onSurface
    val border = if (selected) {
        BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.60f))
    } else {
        BorderStroke(1.dp, glass.specularBorderTop)
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = bg,
        contentColor = fg,
        border = border,
        content = content
    )
}
