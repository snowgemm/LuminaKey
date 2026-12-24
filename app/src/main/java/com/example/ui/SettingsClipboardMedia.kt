package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ClipboardImageStore
import com.example.ui.theme.LiquidGlassCard
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Image + Text Clipboard Manager, Custom Photo Stickers/GIFs Importer, and Scan Text OCR (zero storage permission!).
 */
@Composable
internal fun ClipboardMediaAndOcrSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val customStickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val customGifs by viewModel.customGifs.collectAsStateWithLifecycle()
    val ocrResult by viewModel.ocrResultText.collectAsStateWithLifecycle()
    val isScanningOcr by viewModel.isScanningOcr.collectAsStateWithLifecycle()
    var newPinText by rememberSaveable { mutableStateOf("") }

    val pinImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.pinImageToClipboard(context, uri, "Ảnh/QR ghim") }

    val ocrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.scanTextFromImageUri(context, uri) }

    val stickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.importCustomSticker(context, uri) }

    val gifPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.importCustomGif(context, uri) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Pinned Images & Text Clipboard Manager
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Clipboard Hình ảnh & Văn bản (${clipboardItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Ghim sẵn mã QR ngân hàng, số tài khoản hoặc câu mẫu để dán 1 chạm. Nhấn giữ thẻ để xóa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPinText,
                            onValueChange = { newPinText = it },
                            placeholder = { Text("Nhập văn bản cần ghim...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clipboard_manual_pin_input")
                        )
                        Button(
                            onClick = {
                                if (newPinText.isNotBlank()) {
                                    viewModel.addManualClipboardItem(newPinText.trim(), pinned = true)
                                    newPinText = ""
                                }
                            },
                            enabled = newPinText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("clipboard_manual_pin_button")
                        ) {
                            Text("Ghim")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                pinImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_clipboard_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ghim ảnh / QR")
                        }
                        if (clipboardItems.any { !it.isPinned }) {
                            OutlinedButton(
                                onClick = { viewModel.clearUnpinnedClipboardItems() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("clear_unpinned_clipboard_button")
                            ) {
                                Text("Xóa chưa ghim")
                            }
                        }
                    }

                    val imageClips = remember(clipboardItems) { clipboardItems.filter { it.isImage } }
                    if (imageClips.isNotEmpty()) {
                        @OptIn(ExperimentalFoundationApi::class)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            imageClips.take(3).forEach { clip ->
                                var showImgMenu by remember(clip.id) { mutableStateOf(false) }
                                val bmp by produceState<Bitmap?>(initialValue = null, key1 = clip.imagePath) {
                                    value = withContext(Dispatchers.IO) {
                                        clip.imagePath?.let { ClipboardImageStore.decodeThumbnail(it, 200) }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .combinedClickable(
                                            onClick = { viewModel.togglePinClipboardItem(clip.id) },
                                            onLongClick = { showImgMenu = true }
                                        )
                                ) {
                                    val safeBmp = bmp
                                    if (safeBmp != null && !safeBmp.isRecycled) {
                                        Image(
                                            bitmap = safeBmp.asImageBitmap(),
                                            contentDescription = clip.text,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showImgMenu,
                                        onDismissRequest = { showImgMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (clip.isPinned) "Bỏ ghim ảnh" else "Ghim ảnh") },
                                            onClick = {
                                                showImgMenu = false
                                                viewModel.togglePinClipboardItem(clip.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Xóa ảnh", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showImgMenu = false
                                                viewModel.deleteClipboardItem(clip.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val textClips = remember(clipboardItems) { clipboardItems.filter { !it.isImage } }
                    if (textClips.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        @OptIn(ExperimentalFoundationApi::class)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            textClips.take(8).forEach { clip ->
                                var showClipMenu by remember(clip.id) { mutableStateOf(false) }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (clip.isPinned) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { viewModel.togglePinClipboardItem(clip.id) },
                                                onLongClick = { showClipMenu = true }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = clip.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { viewModel.togglePinClipboardItem(clip.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = if (clip.isPinned) "Bỏ ghim" else "Ghim",
                                                    tint = if (clip.isPinned) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showClipMenu,
                                        onDismissRequest = { showClipMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (clip.isPinned) "Bỏ ghim" else "Ghim mục này") },
                                            onClick = {
                                                showClipMenu = false
                                                viewModel.togglePinClipboardItem(clip.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Xóa mục này", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showClipMenu = false
                                                viewModel.deleteClipboardItem(clip.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quét chữ từ ảnh (OCR)
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Quét chữ từ ảnh (OCR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Chọn ảnh chụp tài liệu, hóa đơn hoặc tin nhắn để trích xuất chữ tiếng Việt có dấu và tự lưu vào Clipboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            ocrImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isScanningOcr,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_text_ocr_button")
                    ) {
                        if (isScanningOcr) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang trích xuất chữ...")
                        } else {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Chọn ảnh để quét văn bản")
                        }
                    }
                    if (ocrResult.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = ocrResult,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Custom Stickers & Imported GIFs
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GifBox, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Hình dán & GIF tùy chỉnh (${customStickers.size + customGifs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Ngoài bộ Sticker Việt Nam & GIF động có sẵn, bạn có thể nhập thêm ảnh cá nhân hoặc tệp GIF yêu thích vào ngăn biểu cảm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                stickerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Thêm Hình dán")
                        }
                        OutlinedButton(
                            onClick = {
                                gifPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Nhập tệp GIF")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
