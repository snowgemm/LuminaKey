package com.example.ui

import com.example.ui.components.PanelHeader
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalLumina
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CAM_TAG = "InImeCameraPanel"

enum class InImeCameraMode {
    OCR_SCAN
}

/**
 * In-Keyboard RAM-Only CameraX Panel (bottom half of screen, keyboard footprint):
 * - OCR_SCAN (Rear Camera): Captures a live frame strictly in RAM (zero disk writes),
 *   extracts text lines/blocks, and lets the user tap chips or "Chèn tất cả" directly into the host field.
 */
@Composable
internal fun InImeCameraPanel(
    mode: InImeCameraMode,
    isProcessing: Boolean,
    extractedBlocks: List<String>,
    statusMessage: String?,
    privacyBlocked: Boolean,
    onProcessFrameBitmap: (Bitmap) -> Unit,
    onInsertText: (String) -> Unit,
    onClearResult: () -> Unit,
    onRequestPermissionInApp: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val scope = rememberCoroutineScope()

    val windowFocused = LocalWindowInfo.current.isWindowFocused
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    LaunchedEffect(windowFocused) {
        if (windowFocused) {
            hasCameraPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
    var cameraBindError by remember { mutableStateOf<String?>(null) }

    // Holds the most recent in-RAM JPEG byte snapshot — never touches MediaStore or files!
    val latestFrameRef = remember { AtomicReference<Pair<ByteArray, Int>?>(null) }
    val boundProviderRef = remember { AtomicReference<ProcessCameraProvider?>(null) }
    val disposedRef = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            disposedRef.set(true)
            runCatching { boundProviderRef.getAndSet(null)?.unbindAll() }
            latestFrameRef.set(null)
            analysisExecutor.shutdownNow()
        }
    }

    fun captureCurrentRamBitmap(): Bitmap? {
        val snapshot = latestFrameRef.get() ?: return null
        val raw = BitmapFactory.decodeByteArray(snapshot.first, 0, snapshot.first.size) ?: return null
        val rot = snapshot.second
        if (rot == 0) return raw
        return try {
            val matrix = Matrix().apply {
                postRotate(rot.toFloat())
            }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        } catch (_: Exception) {
            raw
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 6.dp, end = 6.dp, bottom = 4.dp)
            .testTag("in_ime_ocr_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PanelHeader("Quét chữ", onClose) {
            if (extractedBlocks.isNotEmpty()) {
                IconButton(
                    onClick = onClearResult,
                    modifier = Modifier.testTag("camera_panel_clear")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Quét lại",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (privacyBlocked) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tokens.key,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Đang bật Ẩn danh hoặc Không dùng mạng. Tắt đi để quét chữ nhé.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface
                    )
                }
            }
        } else if (!hasCameraPermission) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tokens.key,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Cần quyền máy ảnh để quét chữ. Ảnh chỉ xử lý tạm, không lưu vào máy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (onRequestPermissionInApp != null) {
                                    onRequestPermissionInApp()
                                } else {
                                    openAppCameraSettings(context)
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("camera_grant_permission_button")
                        ) {
                            Text("Cấp quyền máy ảnh")
                        }
                        Surface(
                            onClick = {
                                hasCameraPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = tokens.fnKey,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Kiểm tra lại",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.ink
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Live CameraX Preview + Selectable Text Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener(
                            {
                                try {
                                    if (disposedRef.get() || analysisExecutor.isShutdown) return@addListener
                                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                        return@addListener
                                    }
                                    val cameraProvider = cameraProviderFuture.get()
                                    if (disposedRef.get() || analysisExecutor.isShutdown ||
                                        !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                                    ) {
                                        runCatching { cameraProvider.unbindAll() }
                                        return@addListener
                                    }
                                    boundProviderRef.set(cameraProvider)
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            if (!disposedRef.get()) {
                                                val jpeg = imageProxyToSmallJpeg(imageProxy)
                                                if (jpeg != null) {
                                                    latestFrameRef.set(jpeg to imageProxy.imageInfo.rotationDegrees)
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Log.w(CAM_TAG, "Frame analysis skip", e)
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                                    cameraBindError = null
                                } catch (e: Exception) {
                                    Log.w(CAM_TAG, "Unable to bind CameraX in IME", e)
                                    cameraBindError = "Không mở được máy ảnh. Thử đóng rồi mở lại nhé."
                                }
                            },
                            ContextCompat.getMainExecutor(ctx)
                        )
                        previewView
                    }
                )

                // Viewfinder guide frame
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    if (!cameraBindError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.errorContainer.copy(alpha = 0.9f),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = cameraBindError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Selectable extracted text chips (tap any chip to insert directly!)
            if (extractedBlocks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    extractedBlocks.forEachIndexed { idx, block ->
                        Surface(
                            onClick = { onInsertText(block) },
                            shape = RoundedCornerShape(20.dp),
                            color = colors.primaryContainer,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("camera_extracted_chip_$idx")
                        ) {
                            Text(
                                text = block,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Bottom action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Button(
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) { captureCurrentRamBitmap() }
                            if (bmp != null) {
                                onProcessFrameBitmap(bmp)
                            }
                        }
                    },
                    enabled = !isProcessing && cameraBindError == null,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .testTag("camera_capture_ram_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đang nhận diện...")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Quét chữ ngay"
                        )
                    }
                }

                if (extractedBlocks.isNotEmpty()) {
                    Surface(
                        onClick = { onInsertText(extractedBlocks.joinToString(" ")) },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.secondaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(42.dp)
                            .testTag("camera_insert_all_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Chèn hết",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openAppCameraSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun imageProxyToSmallJpeg(imageProxy: ImageProxy): ByteArray? {
    if (imageProxy.format != ImageFormat.YUV_420_888) return null
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0 || imageProxy.planes.size < 3) return null

    val nv21 = yuv420888ToNv21(imageProxy) ?: return null
    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, width, height), 72, out)
    return out.toByteArray()
}

/**
 * Stride-aware YUV_420_888 -> NV21 conversion that handles OEM padding (`rowStride > width`)
 * and interleaved/planar chroma (`pixelStride == 1` or `2`) safely on Samsung, Xiaomi, OPPO, Pixel.
 */
private fun yuv420888ToNv21(image: ImageProxy): ByteArray? {
    val width = image.width
    val height = image.height
    val ySize = width * height
    val uvSize = ySize / 2
    val nv21 = ByteArray(ySize + uvSize)

    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val yBuf = yPlane.buffer.duplicate().apply { rewind() }
    val uBuf = uPlane.buffer.duplicate().apply { rewind() }
    val vBuf = vPlane.buffer.duplicate().apply { rewind() }

    val yRowStride = yPlane.rowStride
    val yPixelStride = yPlane.pixelStride
    var dstPos = 0
    if (yPixelStride == 1 && yRowStride == width) {
        if (yBuf.remaining() < ySize) return null
        yBuf.get(nv21, 0, ySize)
        dstPos = ySize
    } else {
        for (row in 0 until height) {
            val rowOffset = row * yRowStride
            if (yPixelStride == 1) {
                if (rowOffset + width > yBuf.limit()) return null
                yBuf.position(rowOffset)
                yBuf.get(nv21, dstPos, width)
                dstPos += width
            } else {
                for (col in 0 until width) {
                    val idx = rowOffset + col * yPixelStride
                    if (idx >= yBuf.limit()) return null
                    nv21[dstPos++] = yBuf.get(idx)
                }
            }
        }
    }

    val chromaHeight = height / 2
    val chromaWidth = width / 2
    val uRowStride = uPlane.rowStride
    val uPixelStride = uPlane.pixelStride
    val vRowStride = vPlane.rowStride
    val vPixelStride = vPlane.pixelStride

    for (row in 0 until chromaHeight) {
        val uRowOff = row * uRowStride
        val vRowOff = row * vRowStride
        for (col in 0 until chromaWidth) {
            val vIdx = vRowOff + col * vPixelStride
            val uIdx = uRowOff + col * uPixelStride
            if (vIdx >= vBuf.limit() || uIdx >= uBuf.limit() || dstPos + 1 >= nv21.size) {
                return null
            }
            nv21[dstPos++] = vBuf.get(vIdx)
            nv21[dstPos++] = uBuf.get(uIdx)
        }
    }
    return nv21
}
