package com.example.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignLanguage
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val CAM_TAG = "InImeCameraPanel"

enum class InImeCameraMode {
    OCR_SCAN,
    ASL_SIGN
}

/**
 * In-Keyboard RAM-Only CameraX Panel (bottom half of screen, keyboard footprint):
 * - OCR_SCAN (Rear Camera): Captures a live frame strictly in RAM (zero disk writes),
 *   extracts text lines/blocks, and lets the user tap chips or "Chèn tất cả" directly into the host field.
 * - ASL_SIGN (Front Camera): Live Sign-to-Text translation (manual snap or periodic live stream)
 *   directly into the host field without saving any video or photo to storage.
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
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraBindError by remember { mutableStateOf<String?>(null) }
    var isLiveAslStreaming by remember { mutableStateOf(false) }

    // Holds the most recent in-RAM JPEG byte snapshot — never touches MediaStore or files!
    val latestFrameRef = remember { AtomicReference<Pair<ByteArray, Int>?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            isLiveAslStreaming = false
            latestFrameRef.set(null)
            analysisExecutor.shutdownNow()
        }
    }

    fun captureCurrentRamBitmap(): Bitmap? {
        val snapshot = latestFrameRef.get() ?: return null
        val raw = BitmapFactory.decodeByteArray(snapshot.first, 0, snapshot.first.size) ?: return null
        val rot = snapshot.second
        val isFront = mode == InImeCameraMode.ASL_SIGN
        if (rot == 0 && !isFront) return raw
        return try {
            val matrix = Matrix().apply {
                if (rot != 0) postRotate(rot.toFloat())
                if (isFront) postScale(-1f, 1f)
            }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        } catch (_: Exception) {
            raw
        }
    }

    // Periodic live Sign-to-Text loop when user enables Live ASL mode
    LaunchedEffect(mode, isLiveAslStreaming, hasCameraPermission, privacyBlocked) {
        if (mode == InImeCameraMode.ASL_SIGN && isLiveAslStreaming && hasCameraPermission && !privacyBlocked) {
            while (isActive) {
                if (!isProcessing) {
                    captureCurrentRamBitmap()?.let { bmp ->
                        onProcessFrameBitmap(bmp)
                    }
                }
                delay(2200L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(if (mode == InImeCameraMode.OCR_SCAN) "in_ime_ocr_panel" else "in_ime_asl_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("camera_panel_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại bàn phím",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = if (mode == InImeCameraMode.OCR_SCAN) {
                        Icons.Rounded.DocumentScanner
                    } else {
                        Icons.Rounded.SignLanguage
                    },
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = if (mode == InImeCameraMode.OCR_SCAN) {
                            "Quét chữ trực tiếp (OCR)"
                        } else {
                            "Ngôn ngữ ký hiệu (ASL)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Xử lý trên RAM • Không lưu ảnh vào máy",
                        style = MaterialTheme.typography.labelSmall,
                        color = ShieldEmerald,
                        maxLines = 1
                    )
                }
            }
            if (extractedBlocks.isNotEmpty()) {
                IconButton(
                    onClick = onClearResult,
                    modifier = Modifier.testTag("camera_panel_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Quét lại",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (privacyBlocked) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = glass.keySurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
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
                        text = "Lá chắn Bảo mật / Ngoại tuyến đang bật. Tạm tắt chế độ Ẩn danh hoặc Ngoại tuyến để quét bằng Camera AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShieldEmerald
                    )
                }
            }
        } else if (!hasCameraPermission) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = glass.keySurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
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
                        text = "Cần cấp quyền Máy ảnh để quét chữ / dịch ngôn ngữ ký hiệu ngay trên bàn phím.",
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("camera_grant_permission_button")
                        ) {
                            Text("Cấp quyền Máy ảnh")
                        }
                        Surface(
                            onClick = {
                                hasCameraPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = glass.keyActionSurface,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Kiểm tra lại",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.keyActionContent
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
                    .clip(RoundedCornerShape(16.dp))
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
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            val jpeg = imageProxyToSmallJpeg(imageProxy)
                                            if (jpeg != null) {
                                                latestFrameRef.set(jpeg to imageProxy.imageInfo.rotationDegrees)
                                            }
                                        } catch (e: Exception) {
                                            Log.w(CAM_TAG, "Frame analysis skip", e)
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                    val selector = if (mode == InImeCameraMode.ASL_SIGN) {
                                        CameraSelector.DEFAULT_FRONT_CAMERA
                                    } else {
                                        CameraSelector.DEFAULT_BACK_CAMERA
                                    }
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                                    cameraBindError = null
                                } catch (e: Exception) {
                                    Log.w(CAM_TAG, "Unable to bind CameraX in IME", e)
                                    cameraBindError = "Không mở được camera trên thiết bị này."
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
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorContainer.copy(alpha = 0.9f),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = cameraBindError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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
                            shape = RoundedCornerShape(14.dp),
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
                if (mode == InImeCameraMode.ASL_SIGN) {
                    Surface(
                        onClick = { isLiveAslStreaming = !isLiveAslStreaming },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLiveAslStreaming) colors.errorContainer else glass.keyActionSurface,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("asl_live_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiveAslStreaming) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isLiveAslStreaming) colors.error else glass.keyActionContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isLiveAslStreaming) "Dừng dịch" else "Dịch liên tục",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isLiveAslStreaming) colors.onErrorContainer else glass.keyActionContent
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            captureCurrentRamBitmap()?.let { bmp ->
                                onProcessFrameBitmap(bmp)
                            }
                        }
                    },
                    enabled = !isProcessing && cameraBindError == null,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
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
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (mode == InImeCameraMode.OCR_SCAN) "Quét chữ ngay" else "Đọc ký hiệu tay"
                        )
                    }
                }

                if (extractedBlocks.isNotEmpty()) {
                    Surface(
                        onClick = { onInsertText(extractedBlocks.joinToString(" ")) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryContainer,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("camera_insert_all_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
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
    val yBuffer = imageProxy.planes[0].buffer
    val uBuffer = imageProxy.planes[1].buffer
    val vBuffer = imageProxy.planes[2].buffer
    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    val nv21 = ByteArray(ySize + uSize + vSize)
    yBuffer.get(nv21, 0, ySize)
    vBuffer.get(nv21, ySize, vSize)
    uBuffer.get(nv21, ySize + vSize, uSize)

    val yuvImage = YuvImage(nv21, ImageFormat.NV21, imageProxy.width, imageProxy.height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, imageProxy.width, imageProxy.height), 72, out)
    return out.toByteArray()
}
