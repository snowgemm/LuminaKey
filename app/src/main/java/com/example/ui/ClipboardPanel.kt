package com.example.ui

import com.example.ui.components.LuminaSwitch
import com.example.ui.components.PanelHeader
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartExtractor
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Upgraded Local Clipboard Manager Drawer:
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
    val tokens = LocalLumina.current
    var isEditMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(items) {
        val validIds = items.mapTo(mutableSetOf()) { it.id }
        val pruned = selectedIds.intersect(validIds)
        if (pruned.size != selectedIds.size) selectedIds = pruned
        if (items.isEmpty() && isEditMode) isEditMode = false
    }

    val pinned = remember(items) { items.filter { it.isPinned } }
    val recent = remember(items) { items.filter { !it.isPinned } }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Thoát chọn nhiều",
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
                            imageVector = Icons.Outlined.PushPin,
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
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Xóa các mục đã chọn",
                            tint = if (selectedIds.isNotEmpty()) colors.error else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else {
            PanelHeader("Bảng nhớ", onClose, Modifier.testTag("clipboard_back_button")) {
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                isEditMode = true
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("clipboard_edit_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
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
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = "Ghim nhanh chữ đang chọn hoặc mục vừa chép",
                                tint = colors.onSurfaceVariant,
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
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Xóa mục chưa ghim",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    LuminaSwitch(
                        checked = clipboardEnabled,
                        onCheckedChange = onToggleEnabled
                    )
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
                    text = "Chưa có gì. Chữ bạn chép sẽ hiện ở đây, mục chưa ghim tự xóa sau một thời gian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val columnCount = clipboardColumnCountForWidth(maxWidth.value)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columnCount),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("clipboard_staggered_grid"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalItemSpacing = 6.dp
                ) {
                    if (pinned.isNotEmpty()) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                text = "Đã ghim (${pinned.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                        items(
                            items = pinned,
                            key = { it.id },
                            span = { clip ->
                                if (pinned.size == 1 && (clip.isImage || clip.text.length > 40)) {
                                    StaggeredGridItemSpan.FullLine
                                } else {
                                    StaggeredGridItemSpan.SingleLane
                                }
                            }
                        ) { clip ->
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
                        item(key = "header_recent", span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                text = "Gần đây (${recent.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        items(
                            items = recent,
                            key = { it.id },
                            span = { clip ->
                                if (recent.size == 1 && (clip.isImage || clip.text.length > 40)) {
                                    StaggeredGridItemSpan.FullLine
                                } else {
                                    StaggeredGridItemSpan.SingleLane
                                }
                            }
                        ) { clip ->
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
    val menu = LocalImeOverlayMenuController.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current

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


    @OptIn(ExperimentalFoundationApi::class)
    val cardShape = RoundedCornerShape(if (item.isImage) 18.dp else 16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (item.isImage) Modifier.height(114.dp)
                else Modifier.heightIn(min = 48.dp)
            )
            .clip(cardShape)
            .combinedClickable(
                onClick = onPaste,
                onLongClick = {
                    if (!isEditMode) {
                        menu?.show(
                            ImeOverlayMenuRequest(
                                "Mục đã chép",
                                listOf(
                                    ImeOverlayMenuItem(if (item.isPinned) "Bỏ ghim" else "Ghim mục này", icon = Icons.Outlined.PushPin) { onTogglePin() },
                                    ImeOverlayMenuItem("Xóa khỏi bảng nhớ", icon = Icons.Outlined.DeleteOutline, isDestructive = true) { onDelete() }
                                )
                            )
                        )
                    }
                }
            )
            .testTag("clipboard_card_${item.id}"),
        contentAlignment = if (item.isImage) Alignment.Center else Alignment.CenterStart
    ) {
        Surface(
            shape = cardShape,
            color = when {
                isSelected -> colors.primaryContainer.copy(alpha = 0.72f)
                item.isPinned -> colors.primaryContainer.copy(alpha = 0.45f)
                else -> tokens.key
            },
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primary else tokens.hairline
            ),
            modifier = if (item.isImage) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
        Column(modifier = if (item.isImage) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            val picture = thumb
            if (item.isImage && picture != null && !picture.isRecycled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Image(
                        bitmap = picture.asImageBitmap(),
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
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Ảnh",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    if (isEditMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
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
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                            maxLines = if (smartChips.isEmpty()) 4 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isEditMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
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
            // Tên mục đã nói đã ghim hay gần đây, chỉ ảnh mới cần dòng chú thích.
            if (!isEditMode && item.isImage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.text.ifBlank { "Chạm để dán ảnh" },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (item.isPinned) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.isPinned) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "Đã ghim",
                            tint = colors.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

internal fun clipboardColumnCountForWidth(widthDp: Float): Int =
    if (widthDp >= 540f) 3 else 2
