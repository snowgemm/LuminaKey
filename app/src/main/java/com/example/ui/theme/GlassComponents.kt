package com.example.ui.theme

import android.graphics.BitmapFactory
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
import java.io.File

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
 * - Translucent refractive gradient fill
 * - Diagonal 45° specular rim highlight (top-left bright → bottom-right subtle accent)
 * - Top inner caustic light reflection band
 * - Optional Soft 3D elevation shadow or Luminous Neon border
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    tokens: LiquidGlassTokens,
    fillColor: Color = tokens.keySurface,
    isPressed: Boolean = false,
    isActionKey: Boolean = false
): Modifier {
    val material = tokens.keyMaterialStyle
    if (material == KeyMaterialStyle.BORDERLESS && !isActionKey && !isPressed) {
        return this.clip(shape)
    }

    val rimWidth = when {
        material == KeyMaterialStyle.LUMINOUS_OUTLINE -> 1.4.dp
        tokens.isGboardMaterialStyle -> 0.6.dp
        else -> 1.0.dp
    }

    val borderBrush = when {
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

    val topFill = if (tokens.isDark) {
        fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.98f))
    } else {
        fillColor.copy(alpha = (fillColor.alpha + 0.10f).coerceAtMost(0.98f))
    }
    val bottomFill = fillColor

    val softShadow = when {
        tokens.litePerformanceMode -> Modifier
        material == KeyMaterialStyle.SOFT_3D -> Modifier.shadow(
            elevation = if (isPressed) 1.dp else 4.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.55f else 0.25f),
            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.65f else 0.28f)
        )
        !tokens.isGboardMaterialStyle -> Modifier.shadow(
            elevation = if (isPressed) 0.dp else 2.dp,
            shape = shape,
            ambientColor = tokens.accentGlow.copy(alpha = 0.14f),
            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.40f else 0.16f)
        )
        else -> Modifier
    }

    return this
        .then(softShadow)
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(topFill, bottomFill)
            )
        )
        .then(
            if (tokens.showKeyBorders || material == KeyMaterialStyle.LUMINOUS_OUTLINE || !tokens.isGboardMaterialStyle) {
                Modifier.border(BorderStroke(rimWidth, borderBrush), shape)
            } else {
                Modifier
            }
        )
        .drawWithContent {
            drawContent()
            // Layer 3: Top inner caustic light reflection band (authentic refractive glass)
            if (!tokens.litePerformanceMode && !tokens.isGboardMaterialStyle && tokens.topCausticSheen.alpha > 0.01f) {
                val sheenHeight = (size.height * 0.38f).coerceAtLeast(6f)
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

/**
 * Layer 1 Optical Backdrop for Keyboard Surface:
 * Renders user photo OR curated artistic backdrop OR ambient Liquid Glass aurora mesh
 * with REAL Modifier.blur (API 31+, smooth frosted fallback on API 24-30), zoom/focus offset,
 * adaptive contrast scrim, and optional tint overlay.
 */
@Composable
fun KeyboardOpticalBackdrop(
    featurePrefs: GboardFeaturePrefs,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val colors = MaterialTheme.colorScheme
    val photoPath = featurePrefs.wallpaperImagePath.takeIf { it.isNotBlank() && File(it).exists() }
    val builtInPreset = BuiltInWallpapers.findById(featurePrefs.wallpaperPresetId)
        ?.takeIf { it.drawableRes != null }

    val userBitmap = remember(photoPath) {
        if (photoPath == null) null
        else runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(photoPath, opts)?.asImageBitmap()
        }.getOrNull()
    }

    val effectiveBlur = if (photoPath != null || builtInPreset != null) {
        featurePrefs.wallpaperBlurDp.coerceIn(0f, 24f)
    } else {
        glass.glassBlurDp.coerceIn(0f, 24f)
    }
    val zoom = featurePrefs.wallpaperZoom.coerceIn(1.0f, 2.2f)
    val offsetY = featurePrefs.wallpaperOffsetY.coerceIn(-0.45f, 0.45f)
    val tintColor = featurePrefs.wallpaperTintHex.takeIf { it.isNotBlank() }?.let {
        parseHexColor(it, Color.Transparent)
    }

    val blurModifier = if (!glass.litePerformanceMode && effectiveBlur > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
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
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationY = size.height * offsetY
                        }
                        .then(blurModifier)
                )
            }
            !glass.isGboardMaterialStyle && !glass.litePerformanceMode -> {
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
            // Frosted veil fallback on Android 8-11 where RenderEffect blur isn't native
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && effectiveBlur > 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            glass.glassSurface.copy(alpha = (effectiveBlur / 42f).coerceIn(0.10f, 0.46f))
                        )
                )
            }
        } else if (!glass.isGboardMaterialStyle) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glass.glassSurface)
            )
        }

        // Optional user tint overlay
        if (tintColor != null && tintColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintColor.copy(alpha = 0.22f))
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
    CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            if (!glass.litePerformanceMode && !glass.ecoBatteryMode) {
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
                    if (glass.litePerformanceMode) {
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
