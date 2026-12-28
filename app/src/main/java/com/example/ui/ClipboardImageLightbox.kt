package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.ui.theme.LocalReduceMotion
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * In-IME zoomable image preview overlay (zero Dialog/Popup so IME focus is preserved).
 * Supports pinch-to-zoom (1x..4x), pan clamping, double-tap zoom (1x <-> 2.5x),
 * and quick Paste / Pin / Delete actions.
 */
@Composable
internal fun ClipboardImageLightbox(
    item: ClipboardItem?,
    onPaste: (ClipboardItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduce = LocalReduceMotion.current
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = item != null,
        enter = if (reduce) fadeIn(tween(1)) else fadeIn(tween(110)),
        exit = if (reduce) fadeOut(tween(1)) else fadeOut(tween(90)),
        modifier = modifier.zIndex(96f)
    ) {
        val current = item ?: return@AnimatedVisibility
        val fullBitmap by produceState<Bitmap?>(initialValue = null, key1 = current.imagePath) {
            val path = current.imagePath
            value = if (!path.isNullOrBlank()) {
                withContext(Dispatchers.IO) {
                    ClipboardImageStore.decodeFullForViewer(path, maxDimension = 1600)
                }
            } else {
                null
            }
        }

        val scaleAnim = remember(current.id) { Animatable(1f) }
        var offsetX by remember(current.id) { mutableFloatStateOf(0f) }
        var offsetY by remember(current.id) { mutableFloatStateOf(0f) }
        var viewportSize by remember { mutableStateOf(IntSize.Zero) }

        LaunchedEffect(current.id) {
            scaleAnim.snapTo(1f)
            offsetX = 0f
            offsetY = 0f
        }

        fun clampOffset(rawX: Float, rawY: Float, scale: Float): Offset {
            if (scale <= 1.01f || viewportSize.width <= 0 || viewportSize.height <= 0) {
                return Offset.Zero
            }
            val maxX = ((viewportSize.width * (scale - 1f)) / 2f).coerceAtLeast(0f)
            val maxY = ((viewportSize.height * (scale - 1f)) / 2f).coerceAtLeast(0f)
            return Offset(rawX.coerceIn(-maxX, maxX), rawY.coerceIn(-maxY, maxY))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF2121418))
                .testTag("clipboard_image_lightbox")
        ) {
            // Top bar: Close + Zoom level pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("lightbox_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Đóng xem ảnh",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", scaleAnim.value),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                // Symmetric 48dp balancer so zoom badge stays mathematically dead-center
                Box(modifier = Modifier.size(48.dp))
            }

            // Zoomable image canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .onSizeChanged { viewportSize = it }
                    .pointerInput(current.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                scope.launch {
                                    val target = if (scaleAnim.value > 1.35f) 1f else 2.5f
                                    if (target <= 1.01f) {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                    scaleAnim.animateTo(target, tween(if (reduce) 1 else 180))
                                    val clamped = clampOffset(offsetX, offsetY, scaleAnim.value)
                                    offsetX = clamped.x
                                    offsetY = clamped.y
                                }
                            }
                        )
                    }
                    .pointerInput(current.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scaleAnim.value * zoom).coerceIn(1f, 4f)
                            scope.launch { scaleAnim.snapTo(nextScale) }
                            val clamped = clampOffset(offsetX + pan.x, offsetY + pan.y, nextScale)
                            offsetX = clamped.x
                            offsetY = clamped.y
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val picture = fullBitmap
                if (picture != null && !picture.isRecycled) {
                    Image(
                        bitmap = picture.asImageBitmap(),
                        contentDescription = current.text.ifBlank { "Xem phóng to ảnh đã chép" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scaleAnim.value
                                scaleY = scaleAnim.value
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                } else {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Bottom action bar: symmetric 3 equal actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LightboxActionButton(
                    icon = Icons.Outlined.ContentPaste,
                    label = "Dán ảnh",
                    tint = Color.White,
                    bg = Color.White.copy(alpha = 0.16f),
                    onClick = {
                        onPaste(current)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lightbox_paste_button")
                )
                LightboxActionButton(
                    icon = Icons.Outlined.PushPin,
                    label = if (current.isPinned) "Bỏ ghim" else "Ghim",
                    tint = Color.White,
                    bg = if (current.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                    else Color.White.copy(alpha = 0.12f),
                    onClick = { onTogglePin(current.id) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lightbox_pin_button")
                )
                LightboxActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Xóa",
                    tint = Color(0xFFFFB4AB),
                    bg = Color.White.copy(alpha = 0.12f),
                    onClick = {
                        onDelete(current.id)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lightbox_delete_button")
                )
            }
        }
    }
}

@Composable
private fun LightboxActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = tint,
                maxLines = 1
            )
        }
    }
}
