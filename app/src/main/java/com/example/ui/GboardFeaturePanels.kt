package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import com.example.data.ClipboardImageStore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.TranslateLanguage
import com.example.data.ClipboardItem
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.TextEditAction
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Gboard-style Local Clipboard Manager Drawer:
 * Keeps pinned clips permanently on device and automatically expires unpinned clips after 1 hour.
 */
@Composable
internal fun ClipboardKeyboardDrawer(
    items: List<ClipboardItem>,
    clipboardEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onPasteItem: (String) -> Unit,
    onPasteImageItem: ((ClipboardItem) -> Unit)? = null,
    onTogglePin: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onAddManualPin: (String) -> Unit,
    onPinCurrentSelection: (() -> Unit)? = null,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var showAddNote by remember { mutableStateOf(false) }
    var draftNote by remember { mutableStateOf("") }

    val pinned = remember(items) { items.filter { it.isPinned } }
    val recent = remember(items) { items.filter { !it.isPinned } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(266.dp)
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Bảng nhớ tạm (Văn bản & Hình ảnh)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Mục thường tự xóa sau 1 giờ • Mục ghim lưu lâu dài",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (onPinCurrentSelection != null) {
                            onPinCurrentSelection()
                        } else {
                            showAddNote = !showAddNote
                        }
                    },
                    modifier = Modifier.testTag("clipboard_add_button")
                ) {
                    Icon(
                        imageVector = if (onPinCurrentSelection != null) Icons.Rounded.PushPin else Icons.Rounded.Add,
                        contentDescription = if (onPinCurrentSelection != null) {
                            "Ghim nhanh chữ đang chọn hoặc mục vừa chép"
                        } else {
                            "Thêm mục ghim mới"
                        },
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (recent.isNotEmpty()) {
                    IconButton(
                        onClick = onClearUnpinned,
                        modifier = Modifier.testTag("clipboard_clear_unpinned_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Xóa mục chưa ghim",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Switch(
                    checked = clipboardEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }
        }

        if (showAddNote && onPinCurrentSelection == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glass.keySurface,
                    border = BorderStroke(1.dp, glass.specularBorderTop),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = draftNote,
                            onValueChange = { draftNote = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (draftNote.isEmpty()) {
                                    Text(
                                        text = "Nhập đoạn văn bản muốn ghim sẵn...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
                Surface(
                    onClick = {
                        if (draftNote.isNotBlank()) {
                            onAddManualPin(draftNote)
                            draftNote = ""
                            showAddNote = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primary
                ) {
                    Text(
                        text = "Ghim",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (!clipboardEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Bảng nhớ tạm đang tắt. Bật công tắc phía trên để tự lưu văn bản và ảnh vừa sao chép.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có mục nào. Sao chép văn bản/ảnh chụp màn hình hoặc ghim ảnh QR trong Cài đặt LuminaKey.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (pinned.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Đã ghim (${pinned.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(pinned, key = { it.id }) { clip ->
                        ClipboardGridCard(
                            item = clip,
                            onPaste = {
                                if (clip.isImage && onPasteImageItem != null) {
                                    onPasteImageItem(clip)
                                } else {
                                    onPasteItem(clip.text)
                                }
                            },
                            onTogglePin = { onTogglePin(clip.id) },
                            onDelete = { onDeleteItem(clip.id) }
                        )
                    }
                }
                if (recent.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Gần đây — tự xóa sau 1 giờ (${recent.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    items(recent, key = { it.id }) { clip ->
                        ClipboardGridCard(
                            item = clip,
                            onPaste = {
                                if (clip.isImage && onPasteImageItem != null) {
                                    onPasteImageItem(clip)
                                } else {
                                    onPasteItem(clip.text)
                                }
                            },
                            onTogglePin = { onTogglePin(clip.id) },
                            onDelete = { onDeleteItem(clip.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardGridCard(
    item: ClipboardItem,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val thumb = remember(item.imagePath) {
        item.imagePath?.let { ClipboardImageStore.decodeThumbnail(it, 260) }
    }

    Surface(
        onClick = onPaste,
        shape = RoundedCornerShape(14.dp),
        color = if (item.isPinned) colors.primaryContainer.copy(alpha = 0.45f) else glass.keySurface,
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (item.isImage) 108.dp else 88.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (item.isImage && thumb != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = item.text.ifBlank { "Ảnh đã lưu" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "ẢNH",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (item.isImage) item.text.ifBlank { "Nhấn để dán ảnh" } else if (item.isPinned) "Đã ghim" else "Gần đây",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePin),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (item.isPinned) "Bỏ ghim" else "Ghim",
                            tint = if (item.isPinned) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Xóa",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gboard-style Inline Live Translate Strip directly above the QWERTY keys.
 */
@Composable
internal fun InlineTranslateBar(
    state: InlineTranslateState,
    privacyBlocked: Boolean,
    onSelectSource: (TranslateLanguage) -> Unit,
    onSelectTarget: (TranslateLanguage) -> Unit,
    onSwapLanguages: () -> Unit,
    onInsertResult: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    LiquidGlassCard(
        shape = RoundedCornerShape(16.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("gboard_inline_translate_bar")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Language selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box {
                        Surface(
                            onClick = { showSourceMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = glass.keyActionSurface
                        ) {
                            Text(
                                text = state.sourceLang.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSourceMenu,
                            onDismissRequest = { showSourceMenu = false }
                        ) {
                            TranslateLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.displayLabel) },
                                    onClick = {
                                        showSourceMenu = false
                                        onSelectSource(lang)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSwapLanguages,
                        modifier = Modifier.testTag("translate_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Đảo chiều ngôn ngữ",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        Surface(
                            onClick = { showTargetMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = state.targetLang.displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showTargetMenu,
                            onDismissRequest = { showTargetMenu = false }
                        ) {
                            TranslateLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.displayLabel) },
                                    onClick = {
                                        showTargetMenu = false
                                        onSelectTarget(lang)
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng dịch trực tiếp",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (privacyBlocked) {
                Text(
                    text = "Lá chắn Bảo mật / Ngoại tuyến đang bật — Dịch trực tuyến tạm dừng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ShieldEmerald
                )
            } else {
                // Live Source Input Preview (typed directly using the keyboard below)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glass.keySurface,
                    border = BorderStroke(1.dp, glass.specularBorderTop),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.fullSourceText.isEmpty()) {
                                "Gõ bên dưới để dịch trực tiếp sang ${state.targetLang.displayLabel}..."
                            } else {
                                "${state.fullSourceText}│"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.fullSourceText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.fullSourceText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClear),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Xóa câu cần dịch",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Live Translation Output + 1-Tap Insert
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            state.isTranslating -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = "Đang dịch...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary
                                    )
                                }
                            }
                            !state.error.isNullOrBlank() -> {
                                Text(
                                    text = state.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error
                                )
                            }
                            state.translatedText.isNotEmpty() -> {
                                Text(
                                    text = state.translatedText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.primary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            else -> {
                                Text(
                                    text = "Bản dịch sẽ hiển thị tức thì tại đây",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onInsertResult,
                        enabled = state.translatedText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        modifier = Modifier.testTag("translate_insert_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chèn", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * Authentic Gboard 4-Way Text Editing Panel:
 * Left: ↑ ↓ ← → D-pad + Home/End; Right: Select, Select All, Cut, Copy, Paste, Backspace.
 */
@Composable
internal fun TextEditingPanel(
    isSelectionActive: Boolean,
    keyHeight: Dp,
    cornerRadius: Dp,
    onAction: (TextEditAction) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val tileShape = RoundedCornerShape(cornerRadius)
    val rowH = (keyHeight.value * 1.05f).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("gboard_text_edit_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left 3x3 D-pad cluster
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditPanelKey(
                        icon = Icons.Rounded.FirstPage,
                        label = "Đầu",
                        height = rowH,
                        shape = tileShape,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.HOME) }
                    )
                    EditPanelKey(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.UP) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.LastPage,
                        label = "Cuối",
                        height = rowH,
                        shape = tileShape,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.END) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.LEFT) }
                    )
                    EditPanelKey(
                        icon = null,
                        label = if (isSelectionActive) "Đang chọn" else "Chọn",
                        height = rowH,
                        shape = tileShape,
                        highlighted = isSelectionActive,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("text_edit_select_toggle"),
                        onClick = { onAction(TextEditAction.TOGGLE_SELECT) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.RIGHT) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditPanelKey(
                        icon = Icons.Rounded.Keyboard,
                        label = "ABC",
                        height = rowH,
                        shape = tileShape,
                        modifier = Modifier.weight(1f),
                        onClick = onClose
                    )
                    EditPanelKey(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        elevated = true,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.DOWN) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        label = null,
                        height = rowH,
                        shape = tileShape,
                        holdToRepeat = true,
                        modifier = Modifier.weight(1f),
                        onClick = onBackspace
                    )
                }
            }

            // Right utility column: Select All, Copy, Cut, Paste
            Column(
                modifier = Modifier.weight(0.75f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditPanelKey(
                    icon = Icons.Rounded.SelectAll,
                    label = "Chọn hết",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.SELECT_ALL) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Sao chép",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.COPY) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentCut,
                    label = "Cắt",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.CUT) }
                )
                EditPanelKey(
                    icon = Icons.Rounded.ContentPaste,
                    label = "Dán",
                    height = (rowH.value * 0.72f).dp,
                    shape = tileShape,
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onAction(TextEditAction.PASTE) }
                )
            }
        }
    }
}

@Composable
private fun EditPanelKey(
    icon: ImageVector?,
    label: String?,
    height: Dp,
    shape: RoundedCornerShape,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    holdToRepeat: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }

    val bg = when {
        isPressed -> colors.primary.copy(alpha = 0.24f)
        highlighted -> colors.primaryContainer.copy(alpha = 0.92f)
        elevated -> glass.keySurface
        else -> glass.keyActionSurface
    }
    val fg = when {
        highlighted -> colors.onPrimaryContainer
        elevated -> colors.onSurface
        else -> colors.onPrimaryContainer
    }
    if (holdToRepeat) {
        Surface(
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = modifier
                .height(height)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        currentClick()
                        val repeatJob = scope.launch {
                            delay(310L)
                            var ticks = 0
                            while (true) {
                                currentClick()
                                ticks++
                                delay(if (ticks > 8) 36L else 68L)
                            }
                        }
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            repeatJob.cancel()
                            isPressed = false
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label ?: "Điều hướng",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (icon != null && label != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, glass.specularBorderTop),
            modifier = modifier.height(height)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label ?: "Điều hướng",
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (icon != null && label != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (label != null) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Authentic Gboard Calculator-Style Numpad Panel:
 * Full arithmetic operators (+, -, ×, ÷, =), decimal/comma, space, hold-to-repeat Backspace,
 * and instant inline calculation when '=' is pressed!
 */
@Composable
internal fun NumpadKeyboardPanel(
    keyHeight: Dp,
    cornerRadius: Dp,
    onSymbol: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val scope = rememberCoroutineScope()
    val currentBackspace by rememberUpdatedState(onBackspace)
    var isBackspacePressed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("gboard_numpad_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: -  1  2  3  +
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("-", keyHeight, shape, isNumber = false) { onSymbol("-") }
            NumpadKey("1", keyHeight, shape, isNumber = true) { onSymbol("1") }
            NumpadKey("2", keyHeight, shape, isNumber = true) { onSymbol("2") }
            NumpadKey("3", keyHeight, shape, isNumber = true) { onSymbol("3") }
            NumpadKey("+", keyHeight, shape, isNumber = false) { onSymbol("+") }
        }
        // Row 2: ×  4  5  6  ÷
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("×", keyHeight, shape, isNumber = false) { onSymbol("×") }
            NumpadKey("4", keyHeight, shape, isNumber = true) { onSymbol("4") }
            NumpadKey("5", keyHeight, shape, isNumber = true) { onSymbol("5") }
            NumpadKey("6", keyHeight, shape, isNumber = true) { onSymbol("6") }
            NumpadKey("÷", keyHeight, shape, isNumber = false) { onSymbol("÷") }
        }
        // Row 3: =  7  8  9  ⌫ (hold-to-repeat)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("=", keyHeight, shape, isNumber = false) { onSymbol("=") }
            NumpadKey("7", keyHeight, shape, isNumber = true) { onSymbol("7") }
            NumpadKey("8", keyHeight, shape, isNumber = true) { onSymbol("8") }
            NumpadKey("9", keyHeight, shape, isNumber = true) { onSymbol("9") }
            Surface(
                shape = shape,
                color = if (isBackspacePressed) colors.primary.copy(alpha = 0.24f) else glass.keyActionSurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isBackspacePressed = true
                            currentBackspace()
                            val repeatJob = scope.launch {
                                delay(310L)
                                var ticks = 0
                                while (true) {
                                    currentBackspace()
                                    ticks++
                                    delay(if (ticks > 8) 34L else 68L)
                                }
                            }
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                repeatJob.cancel()
                                isBackspacePressed = false
                            }
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Xóa",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Row 4: ABC  ,  0  .  ␣  ↵
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("ABC", keyHeight, RoundedCornerShape(50), isNumber = false, weight = 1.0f) { onClose() }
            NumpadKey(",", keyHeight, shape, isNumber = false, weight = 0.72f) { onSymbol(",") }
            NumpadKey("0", keyHeight, shape, isNumber = true, weight = 1.1f) { onSymbol("0") }
            NumpadKey(".", keyHeight, shape, isNumber = false, weight = 0.72f) { onSymbol(".") }
            NumpadKey("␣", keyHeight, shape, isNumber = false, weight = 0.76f) { onSpace() }
            Surface(
                onClick = onEnter,
                shape = RoundedCornerShape(50),
                color = colors.primary,
                modifier = Modifier
                    .weight(1.0f)
                    .height(keyHeight)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Xuống dòng",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.NumpadKey(
    label: String,
    height: Dp,
    shape: RoundedCornerShape,
    isNumber: Boolean,
    isAccent: Boolean = false,
    weight: Float = 1f,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    Surface(
        onClick = onClick,
        shape = shape,
        color = when {
            isAccent -> colors.primary
            isNumber -> glass.keySurface
            else -> glass.keyActionSurface
        },
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier
            .weight(weight)
            .height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = if (isNumber) 22.sp else if (label.length > 2) 13.sp else 18.sp,
                fontWeight = if (isNumber) FontWeight.Medium else FontWeight.SemiBold,
                color = if (isNumber) colors.onSurface else colors.onPrimaryContainer
            )
        }
    }
}

/**
 * Gboard-style Inline Resize Bar directly above the keyboard.
 */
@Composable
internal fun InlineResizeBar(
    currentScale: Float,
    onScaleChange: (Float) -> Unit,
    onDone: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LiquidGlassCard(
        shape = RoundedCornerShape(16.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("gboard_inline_resize_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chỉnh cỡ bàn phím (${(currentScale * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Nhỏ" to 0.85f, "Chuẩn" to 1.0f, "Lớn" to 1.2f).forEach { (title, preset) ->
                        Surface(
                            onClick = { onScaleChange(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (kotlin.math.abs(currentScale - preset) < 0.04f) {
                                colors.primaryContainer
                            } else {
                                colors.surfaceVariant.copy(alpha = 0.6f)
                            }
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDone,
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primary
                    ) {
                        Text(
                            text = "Xong",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Slider(
                value = currentScale.coerceIn(0.8f, 1.3f),
                onValueChange = onScaleChange,
                valueRange = 0.8f..1.3f
            )
        }
    }
}

/**
 * Gboard-style Handwriting Canvas Panel:
 * Draw Vietnamese/English/CJK/symbols naturally with finger, then either:
 * - "Nhận diện chữ (AI)" via Gemini Vision OCR -> commits recognized text directly!
 * - "Gửi hình vẽ" -> renders crisp PNG sketch & sends via InputConnectionCompat.commitContent!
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
    val glass = LocalLiquidGlass.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    fun renderStrokesToBitmap(): Bitmap? {
        val allStrokes = strokes.toList()
        if (allStrokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(AndroidColor.WHITE)

        // Compute bounding box & scale smoothly onto 640x320 bitmap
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
            .height(256.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("gboard_handwriting_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Drawing Surface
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
                        text = "Viết tay tiếng Việt / ký hiệu vào đây...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Bottom Controls: [ABC] [Hoàn nét] [Xóa]   [Gửi hình] [Nhận diện AI]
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
                    Text("ABC", style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer)
                }
            }
            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                enabled = strokes.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hoàn tác nét",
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
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Gửi ảnh", style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer)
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
