package com.example.ui

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Hiển thị ảnh động GIF/WebP bằng ImageDecoder gốc Android (API 28+, 0 KB thư viện phụ).
 * Trên máy cũ hơn tự hạ về khung tĩnh đầu tiên an toàn.
 */
@Composable
internal fun AnimatedMediaFileView(
    file: File?,
    fallbackEmoji: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (file == null || !file.exists()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(text = fallbackEmoji, fontSize = 30.sp)
        }
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val drawable by produceState<Drawable?>(initialValue = null, key1 = file.absolutePath, key2 = file.lastModified()) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val src = ImageDecoder.createSource(file)
                    ImageDecoder.decodeDrawable(src)
                }.getOrNull()
            }
        }
        DisposableEffect(drawable) {
            val anim = drawable as? AnimatedImageDrawable
            anim?.start()
            onDispose {
                runCatching { anim?.stop() }
            }
        }
        val current = drawable
        if (current != null) {
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        this.contentDescription = contentDescription
                        setImageDrawable(current)
                    }
                },
                update = { view ->
                    view.contentDescription = contentDescription
                    view.setImageDrawable(current)
                    (current as? AnimatedImageDrawable)?.let { if (!it.isRunning) it.start() }
                }
            )
        } else {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text(text = fallbackEmoji, fontSize = 30.sp)
            }
        }
    } else {
        val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = file.absolutePath) {
            value = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            }
        }
        val b = bmp
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier.fillMaxSize()
            )
        } else {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text(text = fallbackEmoji, fontSize = 30.sp)
            }
        }
    }
}

