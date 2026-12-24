package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartExtractor
import com.example.ui.theme.LocalLiquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Upgraded Gboard-style Local Clipboard Manager Drawer:
 * - Clean header with Back (←), Multi-Select Edit (✎), Quick Pin / Add, Clear Unpinned, and Switch.
 * - Async IO thumbnail decoding with !bmp.isRecycled guard.
 * - 1-tap smart sub-chips (OTP, URL, Email, Phone) inside text cards.
 * - Accessible 48dp touch targets on all action buttons.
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
    onBulkPin: (Set<String>) -> Unit = {},
    onBulkDelete: (Set<String>) -> Unit = {},
    onAddManualPin: (String) -> Unit,
    onPinCurrentSelection: (() -> Unit)? = null,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var isEditMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pinned = remember(items) { items.filter { it.isPinned } }
    val recent = remember(items) { items.filter { !it.isPinned } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp)
            .padding(horizontal = 6.dp)
            .testTag("clipboard_drawer_root"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isEditMode) {
            // Multi-select Bulk Action Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            isEditMode = false
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("clipboard_exit_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Thoát chế độ chọn nhiều",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Đã chọn ${selectedIds.size}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                onBulkPin(selectedIds)
                                selectedIds = emptySet()
                                isEditMode = false
                            }
                        },
                        enabled = selectedIds.isNotEmpty(),
                        modifier = Modifier.testTag("clipboard_bulk_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Ghim các mục đã chọn",
                            tint = if (selectedIds.isNotEmpty()) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                onBulkDelete(selectedIds)
                                selectedIds = emptySet()
                                isEditMode = false
                            }
                        },
                        enabled = selectedIds.isNotEmpty(),
                        modifier = Modifier.testTag("clipboard_bulk_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Xóa các mục đã chọn",
                            tint = if (selectedIds.isNotEmpty()) colors.error else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else {
            // Standard Header: [←] Title | [✎] [📌/+] [🗑] [Switch]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("clipboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại bàn phím",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clipboard",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Nhấn giữ thẻ để ghim hoặc xóa • Tự xóa sau 1 giờ",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                isEditMode = true
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("clipboard_edit_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Chọn nhiều mục để ghim hoặc xóa",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (onPinCurrentSelection != null || recent.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                if (onPinCurrentSelection != null) {
                                    onPinCurrentSelection()
                                } else {
                                    recent.firstOrNull()?.let { onTogglePin(it.id) }
                                }
                            },
                            modifier = Modifier.testTag("clipboard_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Ghim nhanh chữ đang chọn hoặc mục vừa chép",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
        }

        if (!clipboardEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Clipboard đang tắt. Bật công tắc phía trên để tự lưu văn bản và ảnh vừa sao chép.",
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
                        val isSelected = clip.id in selectedIds
                        ClipboardGridCard(
                            item = clip,
                            isEditMode = isEditMode,
                            isSelected = isSelected,
                            onPaste = {
                                if (isEditMode) {
                                    selectedIds = if (isSelected) selectedIds - clip.id else selectedIds + clip.id
                                } else if (clip.isImage && onPasteImageItem != null) {
                                    onPasteImageItem(clip)
                                } else {
                                    onPasteItem(clip.text)
                                }
                            },
                            onPasteSmartPayload = onPasteItem,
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
                        val isSelected = clip.id in selectedIds
                        ClipboardGridCard(
                            item = clip,
                            isEditMode = isEditMode,
                            isSelected = isSelected,
                            onPaste = {
                                if (isEditMode) {
                                    selectedIds = if (isSelected) selectedIds - clip.id else selectedIds + clip.id
                                } else if (clip.isImage && onPasteImageItem != null) {
                                    onPasteImageItem(clip)
                                } else {
                                    onPasteItem(clip.text)
                                }
                            },
                            onPasteSmartPayload = onPasteItem,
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
internal fun ClipboardGridCard(
    item: ClipboardItem,
    isEditMode: Boolean,
    isSelected: Boolean,
    onPaste: () -> Unit,
    onPasteSmartPayload: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current

    // Off-main-thread thumbnail decoding with recycled-bitmap safety
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.imagePath) {
        val path = item.imagePath
        value = if (!path.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                ClipboardImageStore.decodeThumbnail(path, 260)
            }
        } else {
            null
        }
    }
    val smartChips = remember(item.text, item.isImage) {
        if (item.isImage) emptyList() else ClipboardSmartExtractor.extractSmartChips(item.text)
    }

    var showCardMenu by remember(item.id) { mutableStateOf(false) }

    @OptIn(ExperimentalFoundationApi::class)
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = when {
                isSelected -> colors.primaryContainer.copy(alpha = 0.72f)
                item.isPinned -> colors.primaryContainer.copy(alpha = 0.45f)
                else -> glass.keySurface
            },
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primary else glass.specularBorderTop
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (item.isImage) 114.dp else if (smartChips.isNotEmpty()) 112.dp else 94.dp)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onPaste,
                    onLongClick = { if (!isEditMode) showCardMenu = true }
                )
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (item.isImage && thumb != null && !thumb!!.isRecycled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Image(
                        bitmap = thumb!!.asImageBitmap(),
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
                    if (isEditMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) colors.primary else Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(20.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isEditMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                    if (smartChips.isNotEmpty() && !isEditMode) {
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
            }
            if (!isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (item.isImage) item.text.ifBlank { "Chạm để dán ảnh" } else if (item.isPinned) "Đã ghim" else "Gần đây",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (item.isPinned) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Đã ghim",
                            tint = colors.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        }
        DropdownMenu(
            expanded = showCardMenu,
            onDismissRequest = { showCardMenu = false }
        ) {
            DropdownMenuItem(
                leadingIcon = {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                text = { Text(if (item.isPinned) "Bỏ ghim" else "Ghim mục này") },
                onClick = {
                    showCardMenu = false
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = { Text("Xóa khỏi Clipboard", color = colors.error) },
                onClick = {
                    showCardMenu = false
                    onDelete()
                }
            )
        }
    }
}
