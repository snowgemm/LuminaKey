package com.example.ui.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.data.BedImage
import com.example.ui.LookCard
import com.example.ui.LookThumbs
import com.example.ui.ScrollScreen
import com.example.ui.components.ColorDot
import com.example.ui.components.SettingRow
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.Special
import com.example.ui.options.adjustPhoto
import com.example.ui.theme.BedPhoto
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.PhotoLayer
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyboardTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val PlainColors = listOf(
    "Xám sáng" to Color(0xFFE3E7EA), "Trắng" to Color(0xFFF7F8F9), "Lam nhạt" to Color(0xFFDDE5F1), "Lục nhạt" to Color(0xFFDEE8DD),
    "Hồng nhạt" to Color(0xFFF2E1E8), "Kem" to Color(0xFFF1EADB), "Xám đậm" to Color(0xFF1A1F24), "Xanh đêm" to Color(0xFF14203A), "Đen" to Color(0xFF000000)
)

/** Nền: ảnh có sẵn, ảnh riêng hoặc một màu, rồi các thanh chỉnh ảnh. */
@Composable
internal fun PhotoTab(scope: EditorScope) {
    val context = LocalContext.current
    val look = scope.look
    val latest by rememberUpdatedState(scope)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let { scope.viewModel.savedLooks.importPhoto(context, it) { path -> latest.onLook("photo_$path", latest.look.withPhoto(path)) } }
    }
    val cards = remember(look) {
        val rows = LuminaThemes.all.map { row ->
            val same = LuminaThemes.all.filter { it.name == row.name }
            LookCard(row.id, row.name, "Ảnh ${row.name} ${same.indexOf(row) + 1}", if (look.choice == ThemeChoice.Row(row)) look else look.withRow(row), row.tokens)
        }
        if (look.p.wallpaperImagePath.isBlank()) rows
        else rows + (if (look.choice == ThemeChoice.Photo) look else look.withPhoto()).let {
            LookCard("photo", "Ảnh riêng", "Ảnh riêng", it, resolveKeyboardTokens(it.s, it.p, false))
        }
    }
    ScrollScreen {
        EditorLabel("Ảnh")
        LookThumbs(cards, cards.indexOfFirst { it.look == look }, { scope.onLook("photo", cards[it].look) }, {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        if (look.choice == ThemeChoice.Photo && !File(look.p.wallpaperImagePath).exists()) {
            EditorNote("Ảnh này không còn trong máy nên nền chỉ có một màu. Chọn ảnh khác nhé.")
        }
        EditorLabel("Hoặc một màu")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            PlainColors.forEach { (name, color) ->
                ColorDot(color, name, scope.tokens.photo == null && scope.tokens.bed == color, { scope.onLook("bed", look.withBed(scope.tokens, color)) })
            }
        }
        OptionTiles(OptionCatalog.of(EditorTab.PHOTO), scope.now, scope.change, scope.focus, showReset = false) { option -> PhotoSpecial(option, scope) }
    }
}

@Composable
private fun PhotoSpecial(option: Special, scope: EditorScope) {
    val photo = scope.tokens.photo ?: return
    if (option.id == "photo_position") {
        SettingRow(option.title, option.hint, changed = option.changed(scope.now))
        DragPad(photo, scope)
    } else {
        var open by remember { mutableStateOf(false) }
        val hex = scope.look.p.look.photoTintHex
        ColorRow(option.title, com.example.ui.theme.parseHexColor(hex, Color.Transparent), option.changed(scope.now), open, { open = !open }) {
            ColorPicker(
                com.example.ui.theme.parseHexColor(hex, Color(0xFF2E5B8A)), null,
                { color -> scope.change(option.id) { it.adjustPhoto { copy(look = this.look.copy(photoTintHex = color)) } } },
                onClear = if (hex.isBlank()) null else ({ scope.change(option.id + "_off") { option.reset(it) } })
            )
        }
    }
}

/** Ảnh thu nhỏ đúng tỉ lệ bàn phím: kéo tới đâu, bàn phím bên dưới đổi theo tới đó. */
@Composable
private fun DragPad(photo: BedPhoto, scope: EditorScope) {
    val image = rememberPhoto(photo)
    val latest by rememberUpdatedState(scope)
    var size by remember { mutableStateOf(Size.Zero) }
    Box(
        Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().height(108.dp).clip(RoundedCornerShape(18.dp))
            .background(photo.average).onSizeChanged { size = it.toSize() }.testTag("photo_drag")
            .semantics { contentDescription = "Kéo để đổi phần ảnh nhìn thấy" }
            .pointerInput(image) {
                val bitmap = image?.image ?: return@pointerInput
                detectDragGestures { change, by ->
                    change.consume()
                    val current = latest.tokens.photo ?: return@detectDragGestures
                    val crop = current.crop(bitmap, size)
                    fun shift(delta: Float, view: Float, part: Float) = if (part >= 0.999f) 0f else delta / view * part / (1f - part)
                    latest.change("photo_position") { now ->
                        now.adjustPhoto {
                            copy(
                                wallpaperOffsetX = (wallpaperOffsetX - shift(by.x, size.width, crop.width)).coerceIn(-0.45f, 0.45f),
                                wallpaperOffsetY = (wallpaperOffsetY - shift(by.y, size.height, crop.height)).coerceIn(maxOf(-0.45f, -current.vertical), minOf(0.45f, 1f - current.vertical))
                            )
                        }
                    }
                }
            }
    ) { PhotoLayer(photo.copy(scrimTop = 0f, scrimBottom = 0f), scope.tokens, 540, Modifier.fillMaxSize()) { emptyList() } }
}

@Composable
internal fun rememberPhoto(photo: BedPhoto): BedImage? {
    val context = LocalContext.current.applicationContext
    val image by produceState(photo.cached(540, 0), photo.res, photo.path) {
        value = photo.cached(540, 0) ?: withContext(Dispatchers.IO) { photo.decode(context, 540) }
    }
    return image
}

@Composable
internal fun EditorLabel(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleMedium, color = LocalLumina.current.ink,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
internal fun EditorNote(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodySmall, color = LocalLumina.current.ink2,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}
