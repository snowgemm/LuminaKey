package com.example.ui

import com.example.ui.options.saver
import com.example.ui.options.OptionTiles
import com.example.ui.options.OptionCatalog
import com.example.ui.options.rememberChoices
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ClipboardImageStore
import com.example.data.RecentScreenshotsScanner
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bảng nhớ tạm: bật, hẹn xóa, mục ghim, ảnh chụp màn hình, sticker riêng, quét chữ từ ảnh. */
@Composable
internal fun ClipboardMediaAndOcrSection(viewModel: LuminaViewModel, focus: String?) {
    val context = LocalContext.current
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val now = rememberChoices(viewModel)
    val items by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val stickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val ocrResult by viewModel.ocrResultText.collectAsStateWithLifecycle()
    val scanning by viewModel.isScanningOcr.collectAsStateWithLifecycle()
    var newPin by rememberSaveable { mutableStateOf("") }
    val image = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val pinPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.pinImageToClipboard(context, uri, "Ảnh ghim")
    }
    val ocrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.scanTextFromImageUri(context, uri)
    }
    val stickerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importCustomSticker(context, uri)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            viewModel.updateGboardFeaturePrefs { it.copy(recentScreenshotsInClipboard = true, screenshotsTreeUri = uri.toString()) }
        }
    }
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    ScrollScreen {
        SettingsTile {
            SettingRow("Mục ghim", "Số tài khoản, mã QR hay câu hay dùng, dán nhanh từ bảng nhớ")
            PlainField(newPin, { newPin = it }, "Nội dung cần ghim", Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
            PrimaryButton("Ghim", {
                viewModel.addManualClipboardItem(newPin.trim(), pinned = true)
                newPin = ""
            }, button, enabled = newPin.isNotBlank())
            SecondaryButton("Ghim ảnh hoặc QR", { pinPicker.launch(image) }, button)
            items.filter { it.isPinned }.forEach { clip ->
                val thumb by produceState<Bitmap?>(null, clip.imagePath) {
                    value = withContext(Dispatchers.IO) { clip.imagePath?.let { ClipboardImageStore.decodeThumbnail(it, 200) } }
                }
                SwipeToDeleteContainer(
                    itemKey = clip.id,
                    onDelete = { viewModel.deleteClipboardItem(clip.id) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().background(LocalLumina.current.key)) {
                        SettingRow(if (clip.isImage) "Ảnh" else clip.text.take(60), null) {
                            thumb?.takeIf { !it.isRecycled }?.let {
                                Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp))
                            }
                            IconButton(onClick = { viewModel.deleteClipboardItem(clip.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa mục ghim", tint = LocalLumina.current.ink2)
                            }
                        }
                    }
                }
            }
            if (items.any { !it.isPinned }) {
                SecondaryButton("Xóa mục chưa ghim", { viewModel.clearUnpinnedClipboardItems() }, button)
            }
        }

        OptionTiles(OptionCatalog.of(SettingsGroup.CLIPBOARD), now, viewModel.saver(), focus, extraMore = {
            SettingRow("Sticker của bạn", "Đã thêm ${stickers.size}")
            SecondaryButton("Thêm sticker", { stickerPicker.launch(image) }, button)
            SettingRow("Quét chữ từ ảnh", "Chữ lấy được sẽ nằm trong bảng nhớ")
            SecondaryButton(if (scanning) "Đang đọc chữ…" else "Chọn ảnh", { ocrPicker.launch(image) }, button, enabled = !scanning)
            if (ocrResult.isNotBlank()) NoteText(ocrResult)
        }) { option ->
            SwitchRow(option.title, option.hint, prefs.recentScreenshotsInClipboard, { on ->
                if (on && prefs.screenshotsTreeUri.isBlank()) {
                    folderPicker.launch(RecentScreenshotsScanner.buildScreenshotsInitialUri())
                } else {
                    viewModel.updateGboardFeaturePrefs { it.copy(recentScreenshotsInClipboard = on) }
                }
            }, changed = option.changed(now))
            if (prefs.screenshotsTreeUri.isNotBlank()) {
                SecondaryButton(
                    "Đổi thư mục ảnh chụp",
                    { folderPicker.launch(RecentScreenshotsScanner.buildScreenshotsInitialUri()) },
                    button
                )
            }
        }
    }
}
