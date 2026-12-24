package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlass

enum class StylusInkGesture(val label: String) {
    NEWLINE("Xuống dòng ↵"),
    SPLIT_OR_JOIN("Tách / Nối khoảng trắng |"),
    INSERT_CARET("Chèn ký tự ^"),
    STRIKE_DELETE("Xóa từ vừa nhập")
}

internal fun detectStylusInkGesture(points: List<Offset>): StylusInkGesture? {
    if (points.size < 6) return null
    val first = points.first()
    val last = points.last()
    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    val width = (maxX - minX).coerceAtLeast(1f)
    val height = (maxY - minY).coerceAtLeast(1f)

    // 1. Vertical bar `|`: tall narrow stroke top->bottom
    if (height >= 72f && width <= height * 0.24f && last.y - first.y >= height * 0.78f) {
        return StylusInkGesture.SPLIT_OR_JOIN
    }
    // 2. Down-then-left `↵` newline gesture
    val corner = points.maxByOrNull { it.y } ?: last
    val downLeg = corner.y - first.y
    val leftLeg = corner.x - last.x
    if (downLeg >= 44f && leftLeg >= 56f && kotlin.math.abs(corner.x - first.x) <= downLeg * 0.65f &&
        kotlin.math.abs(last.y - corner.y) <= leftLeg * 0.5f
    ) {
        return StylusInkGesture.NEWLINE
    }
    // 3. Caret `^`: goes up-right to a sharp peak, then down-right
    val peak = points.minByOrNull { it.y } ?: first
    val peakIdx = points.indexOf(peak)
    if (peakIdx in 2 until (points.size - 2) &&
        first.y - peak.y >= 36f &&
        last.y - peak.y >= 36f &&
        peak.x > first.x + 14f &&
        last.x > peak.x + 14f &&
        kotlin.math.abs(last.y - first.y) <= height * 0.45f
    ) {
        return StylusInkGesture.INSERT_CARET
    }
    // 4. Long horizontal strike-through (right->left or left->right with tiny vertical variance)
    if (width >= 150f && height <= 26f && kotlin.math.abs(last.x - first.x) >= width * 0.85f) {
        return StylusInkGesture.STRIKE_DELETE
    }
    return null
}

/**
 * Gboard-style Handwriting & Stylus Gesture Canvas Panel.
 * Supports Stylus ink gestures (`^` insert, `|` split/join space, `↵` down-left newline, strike delete)
 * alongside full AI handwriting recognition.
 */
@Composable
internal fun HandwritingCanvasPanel(
    isRecognizing: Boolean,
    statusMessage: String?,
    showAiControls: Boolean,
    stylusGesturesEnabled: Boolean = true,
    onRecognizeBitmap: (Bitmap) -> Unit,
    onStylusGesture: ((StylusInkGesture) -> Unit)? = null,
    onSendSketchBitmap: ((Bitmap) -> Unit)?,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastGestureBanner by remember { mutableStateOf<String?>(null) }

    fun renderStrokesToBitmap(): Bitmap? {
        val allStrokes = strokes.toList()
        if (allStrokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(AndroidColor.WHITE)

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        allStrokes.forEach { s ->
            s.forEach { pt ->
                if (pt.x < minX) minX = pt.x
                if (pt.y < minY) minY = pt.y
                if (pt.x > maxX) maxX = pt.x
                if (pt.y > maxY) maxY = pt.y
            }
        }
        val spanX = (maxX - minX).coerceAtLeast(40f)
        val spanY = (maxY - minY).coerceAtLeast(40f)
        val scale = minOf(560f / spanX, 240f / spanY).coerceIn(0.35f, 3.0f)
        val padX = (640f - spanX * scale) / 2f
        val padY = (320f - spanY * scale) / 2f

        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.BLACK
            style = AndroidPaint.Style.STROKE
            strokeWidth = 9f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        allStrokes.forEach { pts ->
            if (pts.size >= 2) {
                val p = AndroidPath()
                p.moveTo((pts[0].x - minX) * scale + padX, (pts[0].y - minY) * scale + padY)
                for (i in 1 until pts.size) {
                    p.lineTo((pts[i].x - minX) * scale + padX, (pts[i].y - minY) * scale + padY)
                }
                c.drawPath(p, paint)
            } else if (pts.size == 1) {
                c.drawCircle(
                    (pts[0].x - minX) * scale + padX,
                    (pts[0].y - minY) * scale + padY,
                    5f,
                    paint
                )
            }
        }
        return bmp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(266.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("gboard_handwriting_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Stylus Gesture Quick Bar
        if (stylusGesturesEnabled && onStylusGesture != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "|" to StylusInkGesture.SPLIT_OR_JOIN,
                    "↵" to StylusInkGesture.NEWLINE,
                    "^" to StylusInkGesture.INSERT_CARET,
                    "⌫ Xóa" to StylusInkGesture.STRIKE_DELETE
                ).forEach { (chipLabel, gesture) ->
                    Surface(
                        onClick = {
                            onStylusGesture(gesture)
                            lastGestureBanner = gesture.label
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = glass.keyActionSurface,
                        border = BorderStroke(1.dp, glass.specularBorderTop)
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.keyActionContent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = glass.keySurface,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(stylusGesturesEnabled, onStylusGesture) {
                            detectDragGestures(
                                onDragStart = { start -> activeStroke = listOf(start) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.isNotEmpty()) {
                                        val gesture = if (stylusGesturesEnabled && strokes.isEmpty() && onStylusGesture != null) {
                                            detectStylusInkGesture(activeStroke)
                                        } else {
                                            null
                                        }
                                        if (gesture != null && onStylusGesture != null) {
                                            onStylusGesture(gesture)
                                            lastGestureBanner = "Cử chỉ bút: ${gesture.label}"
                                        } else {
                                            strokes.add(activeStroke)
                                            lastGestureBanner = null
                                        }
                                        activeStroke = emptyList()
                                    }
                                },
                                onDragCancel = { activeStroke = emptyList() }
                            )
                        }
                ) {
                    val strokeColor = colors.onSurface
                    val guideColor = colors.outlineVariant.copy(alpha = 0.35f)
                    drawLine(
                        color = guideColor,
                        start = Offset(16f, size.height * 0.68f),
                        end = Offset(size.width - 16f, size.height * 0.68f),
                        strokeWidth = 2f
                    )
                    (strokes + listOf(activeStroke)).forEach { pts ->
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                            }
                            drawPath(
                                path = path,
                                color = strokeColor,
                                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                if (strokes.isEmpty() && activeStroke.isEmpty()) {
                    Text(
                        text = if (stylusGesturesEnabled) {
                            "Viết tay tiếng Việt • Vẽ | tách từ, ↵ xuống dòng, ^ chèn"
                        } else {
                            "Viết tay tiếng Việt / ký hiệu vào đây..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                val bannerText = statusMessage?.takeIf { it.isNotBlank() } ?: lastGestureBanner
                if (!bannerText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(14.dp),
                color = glass.keyActionSurface,
                modifier = Modifier.height(40.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text("ABC", style = MaterialTheme.typography.labelLarge, color = glass.keyActionContent)
                }
            }
            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                enabled = strokes.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hoàn tác nét",
                    tint = colors.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = { strokes.clear() },
                enabled = strokes.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Xóa bảng vẽ",
                    tint = colors.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (onSendSketchBitmap != null) {
                Surface(
                    onClick = {
                        renderStrokesToBitmap()?.let { bmp ->
                            onSendSketchBitmap(bmp)
                            strokes.clear()
                        }
                    },
                    enabled = strokes.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    color = glass.keyActionSurface,
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = glass.keyActionContent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Gửi ảnh", style = MaterialTheme.typography.labelMedium, color = glass.keyActionContent)
                    }
                }
            }
            if (showAiControls) {
                Button(
                    onClick = {
                        renderStrokesToBitmap()?.let { bmp ->
                            onRecognizeBitmap(bmp)
                            strokes.clear()
                        }
                    },
                    enabled = strokes.isNotEmpty() && !isRecognizing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    if (isRecognizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đọc chữ AI", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
