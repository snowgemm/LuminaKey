package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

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
                            R.drawable.img_glass_dark_backdrop_1797846484574
                        } else {
                            R.drawable.img_glass_hero_backdrop_1797846486248
                        }
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (glass.isDark) 0.34f else 0.40f,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = if (glass.isDark) 0.16f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.12f),
                            radius = size.minDimension * 0.72f
                        ),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.18f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.tertiary.copy(alpha = if (glass.isDark) 0.14f else 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.65f),
                            radius = size.minDimension * 0.68f
                        ),
                        radius = size.minDimension * 0.68f,
                        center = Offset(size.width * 0.88f, size.height * 0.65f)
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
                        Modifier.background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.98f)),
                                    fillColor
                                )
                            )
                        )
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
        BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f))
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
