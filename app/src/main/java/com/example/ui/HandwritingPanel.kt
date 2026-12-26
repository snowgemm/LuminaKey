package com.example.ui

import com.example.ui.components.PanelHeader
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina

/**
 * Handwriting canvas panel with AI recognition.
 */
@Composable
internal fun HandwritingCanvasPanel(
    isRecognizing: Boolean,
    statusMessage: String?,
    showAiControls: Boolean,
    onRecognizeBitmap: (Bitmap) -> Unit,
    onSendSketchBitmap: ((Bitmap) -> Unit)?,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastGestureBanner by remember { mutableStateOf<String?>(null) }

    fun renderStrokesToBitmap(): Bitmap? {
        val allStrokes = strokes.toList()
        val bounds = computeStrokeBounds(allStrokes) ?: return null
        val minX = bounds.minX
        val minY = bounds.minY
        val bmp = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(AndroidColor.WHITE)

        val spanX = (bounds.maxX - minX).coerceAtLeast(40f)
        val spanY = (bounds.maxY - minY).coerceAtLeast(40f)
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
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, bottom = 4.dp)
            .testTag("gboard_handwriting_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PanelHeader("Viết tay", onClose)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tokens.key,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start -> activeStroke = listOf(start) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.isNotEmpty()) {
                                        strokes.add(activeStroke)
                                        lastGestureBanner = null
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
                        text = "Viết chữ vào đây",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                val bannerText = statusMessage?.takeIf { it.isNotBlank() } ?: lastGestureBanner
                if (!bannerText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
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
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(20.dp),
                color = tokens.fnKey,
                modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text("ABC", style = MaterialTheme.typography.labelLarge, color = tokens.ink)
                }
            }
            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                enabled = strokes.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Undo,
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
                    imageVector = Icons.Outlined.DeleteOutline,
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
                    shape = RoundedCornerShape(20.dp),
                    color = tokens.fnKey,
                    modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = null,
                            tint = tokens.ink,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Gửi ảnh", style = MaterialTheme.typography.labelMedium, color = tokens.ink)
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
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                ) {
                    if (isRecognizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đọc chữ", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

internal data class StrokeBounds(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float
)

internal fun computeStrokeBounds(strokes: List<List<Offset>>): StrokeBounds? {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var hasPoint = false
    for (stroke in strokes) {
        for (pt in stroke) {
            hasPoint = true
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
    }
    if (!hasPoint) return null
    return StrokeBounds(minX = minX, minY = minY, maxX = maxX, maxY = maxY)
}
