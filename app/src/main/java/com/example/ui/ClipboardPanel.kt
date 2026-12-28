package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartExtractor
import com.example.ui.components.LuminaSwitch
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class ClipboardFilter(val label: String) {
    ALL("Tất cả"),
    PINNED("Đã ghim"),
    IMAGES("Ảnh")
}

/**
 * Redesigned symmetrical Clipboard Drawer:
 * - Uniform 10.dp horizontal alignment across header, filter pills, image strip, and text rows.
 * - Images sit in a horizontal 88x72dp strip: tap to paste, press-and-hold to zoom in lightbox.
 * - Text items sit in crisp full-width rows: copied text on the left, [Edit] [Pin] [Delete] aligned
 *   into 3 straight vertical columns on the right (all 48dp touch targets).
 */
@Composable
internal fun ClipboardKeyboardDrawer(
    items: List<ClipboardItem>,
    clipboardEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onPasteItem: (String) -> Unit,
    onPasteImageItem: ((ClipboardItem) -> Unit)? = null,
    onOpenImageLightbox: (ClipboardItem) -> Unit = {},
    onStartEditItem: (ClipboardItem?) -> Unit = {},
    onTogglePin: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onAddManualPin: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    var activeFilter by remember { mutableStateOf(ClipboardFilter.ALL) }
    var confirmClearUnpinned by remember { mutableStateOf(false) }
    var undoDeletedText by remember { mutableStateOf<String?>(null) }

    val imageItems = remember(items) { items.filter { it.isImage } }
    val textItems = remember(items) { items.filter { !it.isImage } }
    val unpinnedCount = remember(items) { items.count { !it.isPinned } }

    LaunchedEffect(activeFilter, imageItems.size) {
        if (activeFilter == ClipboardFilter.IMAGES && imageItems.isEmpty()) {
            activeFilter = ClipboardFilter.ALL
        }
    }
    LaunchedEffect(undoDeletedText) {
        if (undoDeletedText != null) {
            delay(4500L)
            undoDeletedText = null
        }
    }

    val visibleImages = remember(imageItems, activeFilter) {
        when (activeFilter) {
            ClipboardFilter.ALL -> imageItems
            ClipboardFilter.PINNED -> imageItems.filter { it.isPinned }
            ClipboardFilter.IMAGES -> imageItems
        }
    }
    val visibleTextPinned = remember(textItems, activeFilter) {
        if (activeFilter == ClipboardFilter.IMAGES) emptyList()
        else textItems.filter { it.isPinned }
    }
    val visibleTextRecent = remember(textItems, activeFilter) {
        if (activeFilter == ClipboardFilter.ALL) textItems.filter { !it.isPinned }
        else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("clipboard_drawer_root"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Compact Header (48dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("clipboard_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Quay lại bàn phím",
                    tint = tokens.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = if (items.isNotEmpty()) "Bảng nhớ (${items.size})" else "Bảng nhớ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (clipboardEnabled) {
                IconButton(
                    onClick = { onStartEditItem(null) },
                    modifier = Modifier.testTag("clipboard_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Thêm mục ghim mới",
                        tint = tokens.ink2,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (unpinnedCount > 0) {
                    IconButton(
                        onClick = { confirmClearUnpinned = !confirmClearUnpinned },
                        modifier = Modifier.testTag("clipboard_clear_unpinned_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Xóa mục chưa ghim",
                            tint = if (confirmClearUnpinned) colors.error else tokens.ink2,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(modifier = Modifier.padding(end = 6.dp)) {
                LuminaSwitch(
                    checked = clipboardEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }
        }

        // Inline confirm bar for clearing unpinned items (zero Dialog!)
        if (confirmClearUnpinned && unpinnedCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Xóa $unpinnedCount mục chưa ghim?",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            confirmClearUnpinned = false
                            onClearUnpinned()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.error,
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Xóa",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onError
                            )
                        }
                    }
                    Surface(
                        onClick = { confirmClearUnpinned = false },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface.copy(alpha = 0.72f),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hủy",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Inline Undo banner after deleting a text item
        undoDeletedText?.let { deleted ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã xóa khỏi bảng nhớ",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            onAddManualPin(deleted)
                            undoDeletedText = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primary,
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hoàn tác",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimary
                            )
                        }
                    }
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
                    text = "Bảng nhớ đang tắt. Bật công tắc ở trên để lưu lại chữ và ảnh vừa chép.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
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
                    text = "Chưa có gì. Chữ và ảnh bạn chép sẽ hiện ở đây.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.ink2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }
        } else {
            // 2. Slim Filter Pills aligned at 10.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filters = buildList {
                    add(ClipboardFilter.ALL)
                    add(ClipboardFilter.PINNED)
                    if (imageItems.isNotEmpty()) add(ClipboardFilter.IMAGES)
                }
                filters.forEach { filter ->
                    val selected = activeFilter == filter
                    Surface(
                        onClick = { activeFilter = filter },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.primaryContainer else tokens.key,
                        border = BorderStroke(1.dp, if (selected) colors.primary.copy(alpha = 0.35f) else tokens.hairline),
                        modifier = Modifier.testTag("clipboard_filter_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onPrimaryContainer else tokens.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 3. Main Content: Horizontal Image Strip + Full-Width Symmetrical Text Rows
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("clipboard_list"),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (visibleImages.isNotEmpty()) {
                    item(key = "image_strip_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Ảnh (${visibleImages.size}) - giữ để phóng to",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.ink2,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clipboard_image_strip")
                            ) {
                                items(visibleImages, key = { it.id }) { imgClip ->
                                    ClipboardImageTile(
                                        item = imgClip,
                                        onTap = { onPasteImageItem?.invoke(imgClip) },
                                        onHoldZoom = { onOpenImageLightbox(imgClip) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (visibleTextPinned.isNotEmpty()) {
                    item(key = "header_text_pinned") {
                        Text(
                            text = "Đã ghim (${visibleTextPinned.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                    }
                    items(visibleTextPinned, key = { it.id }) { clip ->
                        ClipboardTextRow(
                            item = clip,
                            onPaste = { onPasteItem(clip.text) },
                            onPasteSmartPayload = onPasteItem,
                            onEdit = { onStartEditItem(clip) },
                            onTogglePin = { onTogglePin(clip.id) },
                            onDelete = {
                                undoDeletedText = clip.text
                                onDeleteItem(clip.id)
                            }
                        )
                    }
                }

                if (visibleTextRecent.isNotEmpty()) {
                    item(key = "header_text_recent") {
                        Text(
                            text = "Gần đây (${visibleTextRecent.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.ink2,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                    }
                    items(visibleTextRecent, key = { it.id }) { clip ->
                        ClipboardTextRow(
                            item = clip,
                            onPaste = { onPasteItem(clip.text) },
                            onPasteSmartPayload = onPasteItem,
                            onEdit = { onStartEditItem(clip) },
                            onTogglePin = { onTogglePin(clip.id) },
                            onDelete = {
                                undoDeletedText = clip.text
                                onDeleteItem(clip.id)
                            }
                        )
                    }
                }

                if (visibleImages.isEmpty() && visibleTextPinned.isEmpty() && visibleTextRecent.isEmpty()) {
                    item(key = "empty_filter") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Không có mục nào trong nhóm này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.ink2
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipboardImageTile(
    item: ClipboardItem,
    onTap: () -> Unit,
    onHoldZoom: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.imagePath) {
        val path = item.imagePath
        value = if (!path.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                ClipboardImageStore.decodeThumbnail(path, 240)
            }
        } else {
            null
        }
    }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = tokens.key,
        border = BorderStroke(1.dp, if (item.isPinned) colors.primary.copy(alpha = 0.55f) else tokens.hairline),
        modifier = Modifier
            .size(width = 88.dp, height = 72.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onHoldZoom
            )
            .testTag("clipboard_image_tile_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val picture = thumb
            if (picture != null && !picture.isRecycled) {
                Image(
                    bitmap = picture.asImageBitmap(),
                    contentDescription = item.text.ifBlank { "Ảnh đã chép (nhấn giữ để phóng to)" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (item.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Ảnh đã ghim",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipboardTextRow(
    item: ClipboardItem,
    onPaste: () -> Unit,
    onPasteSmartPayload: (String) -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val smartChips = remember(item.text) { ClipboardSmartExtractor.extractSmartChips(item.text) }
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = if (item.isPinned) colors.primaryContainer.copy(alpha = 0.36f) else tokens.key,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isPinned) colors.primary.copy(alpha = 0.32f) else tokens.hairline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clipboard_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: copied text (tap to paste full text) + optional smart sub-chips
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onPaste)
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink,
                    maxLines = if (smartChips.isEmpty()) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (smartChips.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        smartChips.take(2).forEach { chip ->
                            Surface(
                                onClick = { onPasteSmartPayload(chip.pastePayload) },
                                shape = RoundedCornerShape(8.dp),
                                color = colors.secondaryContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = chip.chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = colors.onSecondaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right: 3 vertically aligned 48dp touch-target action columns [Edit] [Pin] [Delete]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("clipboard_edit_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Chỉnh sửa mục này",
                        tint = tokens.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("clipboard_pin_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = if (item.isPinned) "Bỏ ghim" else "Ghim mục này",
                        tint = if (item.isPinned) colors.primary else tokens.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("clipboard_delete_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Xóa khỏi bảng nhớ",
                        tint = tokens.ink2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact inline editor bar placed directly above the QWERTY keys when editing or creating a clipboard item.
 * Keeps full Vietnamese Telex/VNI typing inside the IME without opening any focus-stealing Dialog!
 */
@Composable
internal fun ClipboardInlineEditBar(
    isCreatingNew: Boolean,
    text: String,
    onClear: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onSaveAndPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    var showCaret by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(520L)
            showCaret = !showCaret
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("clipboard_inline_edit_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tokens.key,
            border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (text.isEmpty()) {
                        if (isCreatingNew) "Nhập nội dung mới..." else "Nhập lại nội dung..."
                    } else {
                        text + if (showCaret) "▏" else ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (text.isEmpty()) tokens.ink2 else tokens.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                )
                if (text.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("clipboard_edit_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Xóa hết chữ đang sửa",
                            tint = tokens.ink2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                color = tokens.fnKey,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("clipboard_edit_cancel")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Hủy",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.fnInk
                    )
                }
            }
            Surface(
                onClick = onSave,
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                color = if (text.isNotBlank()) colors.secondaryContainer else tokens.fnKey.copy(alpha = 0.5f),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("clipboard_edit_save")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Lưu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (text.isNotBlank()) colors.onSecondaryContainer else tokens.ink2
                    )
                }
            }
            Surface(
                onClick = onSaveAndPaste,
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                color = if (text.isNotBlank()) tokens.accent else tokens.fnKey.copy(alpha = 0.5f),
                modifier = Modifier
                    .weight(1.3f)
                    .height(40.dp)
                    .testTag("clipboard_edit_save_paste")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Lưu và dán",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (text.isNotBlank()) tokens.onAccent else tokens.ink2
                    )
                }
            }
        }
    }
}

internal fun clipboardColumnCountForWidth(widthDp: Float): Int =
    if (widthDp >= 540f) 3 else 2
