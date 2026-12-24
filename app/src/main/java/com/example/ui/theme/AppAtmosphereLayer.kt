package com.example.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppBackgroundMode
import com.example.data.DecorationPackSpec
import com.example.data.DecorationParticleKind
import com.example.data.GboardFeaturePrefs
import com.example.data.LunarEventEngine
import com.example.data.ProceduralBackgroundSpec
import com.example.data.SeasonalEvent
import com.example.data.StudioCatalogs
import com.example.data.StudioPatternType
import com.example.data.SystemRespectHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ResolvedAppAtmosphere(
    val activeEvent: SeasonalEvent?,
    val backgroundSpec: ProceduralBackgroundSpec?,
    val decorationSpec: DecorationPackSpec?,
    val customPhotoPath: String,
    val dimAlpha: Float,
    val isDarkAtmosphere: Boolean
)

fun resolveAppAtmosphere(
    featurePrefs: GboardFeaturePrefs,
    isSystemDark: Boolean
): ResolvedAppAtmosphere {
    val activeEvent = LunarEventEngine.resolveActiveEvent(
        autoEnabled = featurePrefs.seasonalAutoEventsEnabled,
        overrideEventId = featurePrefs.seasonalEventOverrideId
    )
    val mode = AppBackgroundMode.fromRaw(featurePrefs.appBackgroundMode)
    val bgSpec: ProceduralBackgroundSpec? = when (mode) {
        AppBackgroundMode.SYSTEM_PLAIN -> null
        AppBackgroundMode.CUSTOM_PHOTO -> null
        AppBackgroundMode.CUSTOM_CATALOG -> StudioCatalogs.findBackgroundById(featurePrefs.appBackgroundId)
            ?: StudioCatalogs.backgrounds.first()
        AppBackgroundMode.AUTO_SEASONAL -> {
            val eventBgId = activeEvent?.defaultBackgroundId
            if (!eventBgId.isNullOrBlank()) {
                StudioCatalogs.findBackgroundById(eventBgId)
            } else {
                StudioCatalogs.findBackgroundById(featurePrefs.appBackgroundId)
            }
        }
    }
    val decoId = when {
        featurePrefs.appDecorationId.isNotBlank() && featurePrefs.appDecorationId != "dec_none" ->
            featurePrefs.appDecorationId
        mode == AppBackgroundMode.AUTO_SEASONAL && activeEvent != null ->
            activeEvent.defaultDecorationId
        else -> "dec_none"
    }
    val decoSpec = StudioCatalogs.findDecorationById(decoId)
        ?.takeIf { it.kind != DecorationParticleKind.NONE }

    val customPhoto = if (mode == AppBackgroundMode.CUSTOM_PHOTO) featurePrefs.appCustomWallpaperPath else ""
    val isDark = bgSpec?.darkSurface ?: isSystemDark
    return ResolvedAppAtmosphere(
        activeEvent = activeEvent,
        backgroundSpec = bgSpec,
        decorationSpec = decoSpec,
        customPhotoPath = customPhoto,
        dimAlpha = featurePrefs.appBackgroundDimAlpha.coerceIn(0f, 0.85f),
        isDarkAtmosphere = isDark
    )
}

/**
 * Reusable zero-bloat procedural background canvas usable in BOTH the Companion App
 * and the Keyboard surface (120+ backgrounds with zero PNG APK bloat).
 */
@Composable
fun ProceduralBackgroundCanvas(
    spec: ProceduralBackgroundSpec,
    modifier: Modifier = Modifier
) {
    val startColor = remember(spec.startHex) { parseStudioColor(spec.startHex, Color(0xFF0F172A)) }
    val midColor = remember(spec.midHex) { parseStudioColor(spec.midHex, Color(0xFF1E293B)) }
    val endColor = remember(spec.endHex) { parseStudioColor(spec.endHex, Color(0xFF0B1120)) }
    val accentColor = remember(spec.accentHex) { parseStudioColor(spec.accentHex, Color(0xFF38BDF8)) }

    Canvas(modifier = modifier) {
        val rad = (spec.angleDeg * PI / 180.0).toFloat()
        val dx = cos(rad) * size.width
        val dy = sin(rad) * size.height
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(startColor, midColor, endColor),
                start = Offset(cx - dx * 0.5f, cy - dy * 0.5f),
                end = Offset(cx + dx * 0.5f, cy + dy * 0.5f)
            )
        )

        when (spec.pattern) {
            StudioPatternType.AURORA, StudioPatternType.NEBULA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.24f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.22f, size.height * 0.24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(midColor.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.72f),
                        radius = size.maxDimension * 0.50f
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.82f, size.height * 0.72f)
                )
            }
            StudioPatternType.FESTIVE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.85f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.86f),
                        radius = size.maxDimension * 0.42f
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.14f, size.height * 0.86f)
                )
            }
            StudioPatternType.CRYSTAL -> {
                val p1 = Path().apply {
                    moveTo(0f, size.height * 0.15f)
                    lineTo(size.width * 0.65f, 0f)
                    lineTo(size.width * 0.35f, size.height * 0.60f)
                    close()
                }
                drawPath(p1, color = Color.White.copy(alpha = if (spec.darkSurface) 0.06f else 0.16f))
            }
            StudioPatternType.CARBON -> {
                val step = 28f
                val stripeColor = Color.White.copy(alpha = 0.035f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 2f
                    )
                    x += step
                }
            }
            StudioPatternType.OCEAN, StudioPatternType.SILK -> {
                val wave = Path().apply {
                    moveTo(0f, size.height * 0.68f)
                    cubicTo(
                        size.width * 0.30f, size.height * 0.56f,
                        size.width * 0.68f, size.height * 0.80f,
                        size.width, size.height * 0.64f
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(wave, color = accentColor.copy(alpha = 0.14f))
            }
            else -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.3f),
                        radius = size.maxDimension * 0.6f
                    ),
                    radius = size.maxDimension * 0.6f,
                    center = Offset(size.width * 0.5f, size.height * 0.3f)
                )
            }
        }
    }
}

private data class AtmosphereParticle(
    val xSeed: Float,
    val ySeed: Float,
    val sizeDp: Float,
    val speedFactor: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val useSecondary: Boolean
)

/**
 * Full-screen Companion App background + seasonal/custom particle decoration layer.
 * - Loads custom photos asynchronously on Dispatchers.IO (never blocks UI thread).
 * - Auto-pauses particle animation on ON_PAUSE, ecoBatteryMode, Battery Saver, or Reduced Motion.
 */
@Composable
fun AppAtmosphereLayer(
    featurePrefs: GboardFeaturePrefs,
    ecoBatteryMode: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) / 3f < 0.5f }
    val atmosphere = remember(
        featurePrefs.appBackgroundMode,
        featurePrefs.appBackgroundId,
        featurePrefs.appCustomWallpaperPath,
        featurePrefs.appBackgroundDimAlpha,
        featurePrefs.appDecorationId,
        featurePrefs.seasonalAutoEventsEnabled,
        featurePrefs.seasonalEventOverrideId,
        isDark
    ) {
        resolveAppAtmosphere(featurePrefs, isDark)
    }

    val envSnapshot = remember(
        featurePrefs.respectBatterySaver,
        featurePrefs.respectReducedMotion
    ) {
        SystemRespectHelper.readSnapshot(context)
    }

    val animationsAllowed = remember(
        ecoBatteryMode,
        envSnapshot.isPowerSaveMode,
        envSnapshot.isReducedMotionEnabled,
        featurePrefs.respectBatterySaver,
        featurePrefs.respectReducedMotion
    ) {
        SystemRespectHelper.shouldAnimateDecorations(
            appEcoBatteryMode = ecoBatteryMode,
            respectBatterySaver = featurePrefs.respectBatterySaver,
            respectReducedMotion = featurePrefs.respectReducedMotion,
            snapshot = envSnapshot
        )
    }

    // Async IO decoding for custom app background photo
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, atmosphere.customPhotoPath) {
        value = withContext(Dispatchers.IO) {
            val path = atmosphere.customPhotoPath
            if (path.isBlank()) return@withContext null
            val file = File(path)
            if (!file.exists() || !file.isFile) return@withContext null
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, opts)
                val maxSide = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (maxSide / sample > 1280) sample *= 2
                val dec = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(path, dec)?.asImageBitmap()
            }.getOrNull()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isResumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) isResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: App Background (Custom Photo, Procedural 120+ Catalog, or System Plain)
        val photo = customBitmap
        val bgSpec = atmosphere.backgroundSpec
        when {
            photo != null -> {
                Image(
                    bitmap = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            (if (isDark) Color.Black else Color.White)
                                .copy(alpha = (0.35f + atmosphere.dimAlpha * 0.55f).coerceIn(0.25f, 0.88f))
                        )
                )
            }
            bgSpec != null -> {
                ProceduralBackgroundCanvas(
                    spec = bgSpec,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft readability veil so M3 cards/text stay crisp on top
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.background.copy(
                                alpha = (0.48f + atmosphere.dimAlpha * 0.40f).coerceIn(0.42f, 0.86f)
                            )
                        )
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
        }

        // Layer 2: Atmospheric Seasonal/Studio Decorations (zero-allocation particle canvas)
        val deco = atmosphere.decorationSpec
        if (deco != null && featurePrefs.appDecorationDensity > 0.04f) {
            AtmosphereParticleCanvas(
                spec = deco,
                density = featurePrefs.appDecorationDensity,
                speed = featurePrefs.appDecorationSpeed,
                animate = animationsAllowed && isResumed,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 3: App Content
        content()
    }
}

@Composable
fun AtmosphereParticleCanvas(
    spec: DecorationPackSpec,
    density: Float,
    speed: Float,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val count = (8 + (density.coerceIn(0f, 1f) * 22f)).toInt().coerceIn(6, 30)
    val particles = remember(spec.id, count) {
        List(count) { i ->
            val seed = (i + 1) * 7919
            AtmosphereParticle(
                xSeed = ((seed * 37) % 1000) / 1000f,
                ySeed = ((seed * 73) % 1000) / 1000f,
                sizeDp = 5f + ((seed * 19) % 11),
                speedFactor = 0.55f + ((seed * 29) % 100) / 100f,
                driftAmplitude = 10f + ((seed * 41) % 24),
                phase = ((seed * 53) % 628) / 100f,
                useSecondary = (i % 3 == 0)
            )
        }
    }
    val primaryColor = remember(spec.primaryHex) { parseStudioColor(spec.primaryHex, Color(0xFFF43F5E)) }
    val secondaryColor = remember(spec.secondaryHex) { parseStudioColor(spec.secondaryHex, Color(0xFFFBBF24)) }

    var timeSec by remember(spec.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(animate, speed, spec.id) {
        if (!animate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec += dt * speed.coerceIn(0.15f, 1.5f)
                }
                lastNanos = now
            }
        }
    }

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        particles.forEach { p ->
            val color = (if (p.useSecondary) secondaryColor else primaryColor)
            val progressY = (p.ySeed + timeSec * 0.065f * p.speedFactor) % 1.15f
            val y = (progressY - 0.08f) * size.height
            val x = (p.xSeed * size.width + sin(timeSec * 1.4f + p.phase) * p.driftAmplitude)
                .coerceIn(-20f, size.width + 20f)
            val radius = p.sizeDp * density.coerceIn(0.6f, 1.2f)
            drawDecorationGlyph(
                kind = spec.kind,
                center = Offset(x, y),
                radius = radius,
                color = color,
                angleDeg = (timeSec * 28f * p.speedFactor + p.phase * 57f) % 360f
            )
        }
    }
}

private fun DrawScope.drawDecorationGlyph(
    kind: DecorationParticleKind,
    center: Offset,
    radius: Float,
    color: Color,
    angleDeg: Float
) {
    when (kind) {
        DecorationParticleKind.BLOSSOM_PETAL,
        DecorationParticleKind.APRICOT_PETAL,
        DecorationParticleKind.LEAF -> {
            rotate(degrees = angleDeg, pivot = center) {
                drawOval(
                    color = color.copy(alpha = 0.52f),
                    topLeft = Offset(center.x - radius, center.y - radius * 0.58f),
                    size = Size(radius * 2f, radius * 1.16f)
                )
            }
        }
        DecorationParticleKind.LANTERN -> {
            drawRoundRect(
                color = color.copy(alpha = 0.42f),
                topLeft = Offset(center.x - radius * 0.65f, center.y - radius * 0.9f),
                size = Size(radius * 1.3f, radius * 1.8f),
                cornerRadius = CornerRadius(radius * 0.45f, radius * 0.45f)
            )
            drawCircle(
                color = color.copy(alpha = 0.20f),
                radius = radius * 1.6f,
                center = center
            )
        }
        DecorationParticleKind.SNOWFLAKE,
        DecorationParticleKind.SPARKLE,
        DecorationParticleKind.STAR -> {
            val alpha = 0.55f
            drawLine(color.copy(alpha = alpha), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 2f)
            drawLine(color.copy(alpha = alpha), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 2f)
            drawCircle(color.copy(alpha = alpha * 0.6f), radius = radius * 0.35f, center = center)
        }
        DecorationParticleKind.HEART -> {
            val r = radius * 0.55f
            drawCircle(color.copy(alpha = 0.48f), radius = r, center = Offset(center.x - r * 0.5f, center.y - r * 0.25f))
            drawCircle(color.copy(alpha = 0.48f), radius = r, center = Offset(center.x + r * 0.5f, center.y - r * 0.25f))
        }
        DecorationParticleKind.FIREWORK -> {
            val spokes = 6
            for (i in 0 until spokes) {
                val a = (i * 60f + angleDeg) * (PI / 180.0)
                val end = Offset(
                    center.x + (cos(a) * radius * 1.4f).toFloat(),
                    center.y + (sin(a) * radius * 1.4f).toFloat()
                )
                drawLine(color.copy(alpha = 0.46f), center, end, strokeWidth = 2f)
            }
        }
        DecorationParticleKind.BUBBLE -> {
            drawCircle(
                color = color.copy(alpha = 0.35f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.6f)
            )
        }
        DecorationParticleKind.BOKEH,
        DecorationParticleKind.FIREFLY,
        DecorationParticleKind.MOON -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.46f), Color.Transparent),
                    center = center,
                    radius = radius * 1.9f
                ),
                radius = radius * 1.9f,
                center = center
            )
        }
        DecorationParticleKind.MATRIX,
        DecorationParticleKind.WAVE -> {
            drawRoundRect(
                color = color.copy(alpha = 0.34f),
                topLeft = Offset(center.x - 1.5f, center.y - radius),
                size = Size(3f, radius * 2.2f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        DecorationParticleKind.NONE -> Unit
    }
}

private fun parseStudioColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
