package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.data.ClipboardImageStore
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartExtractor
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.TextEditAction
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
private fun ClipboardGridCard(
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

/**
 * Gboard-style Inline Live Translate Strip directly above the QWERTY keys.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InlineTranslateBar(
    state: InlineTranslateState,
    privacyBlocked: Boolean,
    onSelectSource: (TranslateLanguage) -> Unit,
    onSelectTarget: (TranslateLanguage) -> Unit,
    onSelectTone: (TranslateTone) -> Unit = {},
    onSwapLanguages: () -> Unit,
    onInsertResult: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }
    var showClearMenu by remember { mutableStateOf(false) }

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
                    modifier = Modifier.weight(1f),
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
                                color = glass.keyActionContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showTargetMenu,
                            onDismissRequest = { showTargetMenu = false }
                        ) {
                            TranslateLanguage.targetLanguages.forEach { lang ->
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

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("translate_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại bàn phím",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Compact translation tone row (Tự nhiên / Chuyên nghiệp / Thân mật)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Giọng dịch:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                TranslateTone.entries.forEach { tone ->
                    val selected = state.tone == tone
                    Surface(
                        onClick = { onSelectTone(tone) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.primaryContainer else glass.keySurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.primary.copy(alpha = 0.55f) else glass.specularBorderTop
                        ),
                        modifier = Modifier.testTag("translate_tone_${tone.name.lowercase()}")
                    ) {
                        Text(
                            text = tone.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (privacyBlocked) {
                Text(
                    text = "Lá chắn Bảo mật / Ngoại tuyến đang bật — Dịch trực tuyến tạm dừng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ShieldEmerald
                )
            } else {
                val cursorTransition = rememberInfiniteTransition(label = "translate_cursor")
                val cursorAlpha by cursorTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                    label = "translate_cursor_alpha"
                )
                val showCaret = cursorAlpha > 0.45f
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.4.dp, colors.primary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    if (state.fullSourceText.isNotEmpty()) {
                                        showClearMenu = true
                                    }
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.fullSourceText.isEmpty()) {
                                    "${if (showCaret) "│ " else "  "}Gõ bên dưới để dịch sang ${state.targetLang.displayLabel} (nhấn giữ để xóa)..."
                                } else {
                                    "${state.fullSourceText}${if (showCaret) "│" else ""}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.fullSourceText.isEmpty()) colors.onSurfaceVariant else colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showClearMenu,
                        onDismissRequest = { showClearMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("Xóa câu cần dịch", color = colors.error) },
                            onClick = {
                                showClearMenu = false
                                onClear()
                            }
                        )
                    }
                }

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
 * Authentic Gboard 4-Way Text Editing Panel.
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
        else -> glass.keyActionContent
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
 * Symmetric 4-Column Gboard Numpad Panel (OCD Column-Aligned 1f : 1f : 1f : 1f):
 * Row 1: [ 1 ] [ 2 ] [ 3 ] [ - (+) ]
 * Row 2: [ 4 ] [ 5 ] [ 6 ] [  ␣   ]
 * Row 3: [ 7 ] [ 8 ] [ 9 ] [  ⌫   ]
 * Row 4: [ABC] [ 0 ] [.(,)] [  ↵   ]
 * Zero (`0`) sits dead-center under `2 - 5 - 8`; font matches active keyboard typography.
 */
@Composable
internal fun NumpadKeyboardPanel(
    keyHeight: Dp,
    cornerRadius: Dp,
    actionCornerRadius: Dp = 24.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Medium,
    fontScale: Float = 1.0f,
    customTextColor: Color? = null,
    onSymbol: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val numShape = RoundedCornerShape(cornerRadius)
    val actionShape = if (actionCornerRadius >= 24.dp) RoundedCornerShape(50) else RoundedCornerShape(actionCornerRadius)
    val rowHeight = (keyHeight.value * 1.08f).dp
    val scope = rememberCoroutineScope()
    val currentBackspace by rememberUpdatedState(onBackspace)
    var isBackspacePressed by remember { mutableStateOf(false) }
    var showMathMenu by remember { mutableStateOf(false) }
    var showPunctMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("gboard_numpad_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: [ 1 ] [ 2 ] [ 3 ] [ - / + ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("1", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("1") }
            NumpadKey("2", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("2") }
            NumpadKey("3", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("3") }
            Box(modifier = Modifier.weight(1f)) {
                NumpadDualActionKey(
                    primary = "-",
                    secondaryHint = "+",
                    height = rowHeight,
                    shape = numShape,
                    fontFamily = fontFamily,
                    onClick = { onSymbol("-") },
                    onLongClick = { showMathMenu = true }
                )
                DropdownMenu(expanded = showMathMenu, onDismissRequest = { showMathMenu = false }) {
                    listOf("+" to "Cộng (+)", "-" to "Trừ (-)", "×" to "Nhân (×)", "÷" to "Chia (÷)", "=" to "Bằng (=)", "%" to "Phần trăm (%)").forEach { (sym, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showMathMenu = false
                                onSymbol(sym)
                            }
                        )
                    }
                }
            }
        }
        // Row 2: [ 4 ] [ 5 ] [ 6 ] [ ␣ ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("4", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("4") }
            NumpadKey("5", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("5") }
            NumpadKey("6", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("6") }
            NumpadKey("␣", rowHeight, numShape, isNumber = false, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSpace() }
        }
        // Row 3: [ 7 ] [ 8 ] [ 9 ] [ ⌫ ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("7", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("7") }
            NumpadKey("8", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("8") }
            NumpadKey("9", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("9") }
            Surface(
                shape = numShape,
                color = if (isBackspacePressed) colors.primary.copy(alpha = 0.24f) else glass.keyActionSurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight)
                    .testTag("numpad_backspace")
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
                        tint = glass.keyActionContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Row 4: [ ABC ] [ 0 ] [ . (,) ] [ ↵ ] — 0 dead-center under 8!
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("ABC", rowHeight, actionShape, isNumber = false, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontScale = fontScale) { onClose() }
            NumpadKey("0", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("0") }
            Box(modifier = Modifier.weight(1f)) {
                NumpadDualActionKey(
                    primary = ".",
                    secondaryHint = ",",
                    height = rowHeight,
                    shape = numShape,
                    fontFamily = fontFamily,
                    onClick = { onSymbol(".") },
                    onLongClick = { showPunctMenu = true }
                )
                DropdownMenu(expanded = showPunctMenu, onDismissRequest = { showPunctMenu = false }) {
                    listOf("," to "Phẩy (,)", "." to "Chấm (.)", ":" to "Hai chấm (:)", "/" to "Gạch chéo (/)", "*" to "Sao (*)", "#" to "Thăng (#)").forEach { (sym, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showPunctMenu = false
                                onSymbol(sym)
                            }
                        )
                    }
                }
            }
            Surface(
                onClick = onEnter,
                shape = actionShape,
                color = colors.primary,
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight)
                    .testTag("numpad_enter")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Xác nhận",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumpadDualActionKey(
    primary: String,
    secondaryHint: String,
    height: Dp,
    shape: RoundedCornerShape,
    fontFamily: FontFamily,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Surface(
        shape = shape,
        color = glass.keyActionSurface,
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = secondaryHint,
                fontFamily = fontFamily,
                fontSize = 10.sp,
                color = glass.keyActionContent.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 8.dp)
            )
            Text(
                text = primary,
                fontFamily = fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = glass.keyActionContent,
                modifier = Modifier.align(Alignment.Center)
            )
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
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Medium,
    fontScale: Float = 1.0f,
    customTextColor: Color? = null,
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
                fontFamily = fontFamily,
                fontSize = if (isNumber) (22f * fontScale).sp else if (label.length > 2) (13f * fontScale).sp else (18f * fontScale).sp,
                fontWeight = if (isNumber) fontWeight else FontWeight.SemiBold,
                color = when {
                    isAccent -> colors.onPrimary
                    isNumber -> customTextColor ?: colors.onSurface
                    else -> glass.keyActionContent
                }
            )
        }
    }
}

/**
 * Gboard-style Inline Resize Bar directly above the keyboard (Height Scale + Bottom Lift 0..56dp).
 */
@Composable
internal fun InlineResizeBar(
    currentScale: Float,
    bottomLiftDp: Int = 0,
    onScaleChange: (Float) -> Unit,
    onBottomLiftChange: (Int) -> Unit = {},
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
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chiều cao (${(currentScale * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Nhỏ" to 0.85f, "Chuẩn" to 1.0f, "Lớn" to 1.2f).forEach { (title, preset) ->
                        val active = kotlin.math.abs(currentScale - preset) < 0.04f
                        Surface(
                            onClick = { onScaleChange(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.onPrimaryContainer else colors.onSurface,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Nâng đáy bàn phím: ${bottomLiftDp.coerceIn(0, 56)}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                if (bottomLiftDp > 0) {
                    Surface(
                        onClick = { onBottomLiftChange(0) },
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "Mặc định",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Slider(
                value = bottomLiftDp.coerceIn(0, 56).toFloat(),
                onValueChange = { onBottomLiftChange(it.roundToInt()) },
                valueRange = 0f..56f
            )
        }
    }
}

enum class StylusInkGesture(val label: String) {
    NEWLINE("Xuống dòng ↵"),
    SPLIT_OR_JOIN("Tách / Nối khoảng trắng |"),
    INSERT_CARET("Chèn ký tự ^"),
    STRIKE_DELETE("Xóa từ vừa nhập")
}

private fun detectStylusInkGesture(points: List<Offset>): StylusInkGesture? {
    if (points.size < 6) return null
    val first = points.first()
    val last = points.last()
    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }
    val width = (maxX - minX).coerceAtLeast(1f)
    val height = (maxY - minY).coerceAtLeast(1f)

    // 1. Vertical bar `|`: tall narrow stroke top->bottom
    if (height >= 72f && width <= height * 0.24f && last.y - first.y >= height * 0.78f) {
        return StylusInkGesture.SPLIT_OR_JOIN
    }
    // 2. Down-then-left `↵` newline gesture
    val corner = points.maxByOrNull { it.y } ?: last
    val downLeg = corner.y - first.y
    val leftLeg = corner.x - last.x
    if (downLeg >= 44f && leftLeg >= 56f && kotlin.math.abs(corner.x - first.x) <= downLeg * 0.65f &&
        kotlin.math.abs(last.y - corner.y) <= leftLeg * 0.5f
    ) {
        return StylusInkGesture.NEWLINE
    }
    // 3. Caret `^`: goes up-right to a sharp peak, then down-right
    val peak = points.minByOrNull { it.y } ?: first
    val peakIdx = points.indexOf(peak)
    if (peakIdx in 2 until (points.size - 2) &&
        first.y - peak.y >= 36f &&
        last.y - peak.y >= 36f &&
        peak.x > first.x + 14f &&
        last.x > peak.x + 14f &&
        kotlin.math.abs(last.y - first.y) <= height * 0.45f
    ) {
        return StylusInkGesture.INSERT_CARET
    }
    // 4. Long horizontal strike-through (right->left or left->right with tiny vertical variance)
    if (width >= 150f && height <= 26f && kotlin.math.abs(last.x - first.x) >= width * 0.85f) {
        return StylusInkGesture.STRIKE_DELETE
    }
    return null
}

/**
 * Gboard-style Handwriting & Stylus Gesture Canvas Panel.
 * Supports Stylus ink gestures (`^` insert, `|` split/join space, `↵` down-left newline, strike delete)
 * alongside full AI handwriting recognition.
 */
@Composable
internal fun HandwritingCanvasPanel(
    isRecognizing: Boolean,
    statusMessage: String?,
    showAiControls: Boolean,
    stylusGesturesEnabled: Boolean = true,
    onRecognizeBitmap: (Bitmap) -> Unit,
    onStylusGesture: ((StylusInkGesture) -> Unit)? = null,
    onSendSketchBitmap: ((Bitmap) -> Unit)?,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var lastGestureBanner by remember { mutableStateOf<String?>(null) }

    fun renderStrokesToBitmap(): Bitmap? {
        val allStrokes = strokes.toList()
        if (allStrokes.isEmpty()) return null
        val bmp = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(AndroidColor.WHITE)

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
            .height(266.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("gboard_handwriting_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Compact Stylus Gesture Quick Bar
        if (stylusGesturesEnabled && onStylusGesture != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "|" to StylusInkGesture.SPLIT_OR_JOIN,
                    "↵" to StylusInkGesture.NEWLINE,
                    "^" to StylusInkGesture.INSERT_CARET,
                    "⌫ Xóa" to StylusInkGesture.STRIKE_DELETE
                ).forEach { (chipLabel, gesture) ->
                    Surface(
                        onClick = {
                            onStylusGesture(gesture)
                            lastGestureBanner = gesture.label
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = glass.keyActionSurface,
                        border = BorderStroke(1.dp, glass.specularBorderTop)
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.keyActionContent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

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
                        .pointerInput(stylusGesturesEnabled, onStylusGesture) {
                            detectDragGestures(
                                onDragStart = { start -> activeStroke = listOf(start) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.isNotEmpty()) {
                                        val gesture = if (stylusGesturesEnabled && strokes.isEmpty() && onStylusGesture != null) {
                                            detectStylusInkGesture(activeStroke)
                                        } else {
                                            null
                                        }
                                        if (gesture != null && onStylusGesture != null) {
                                            onStylusGesture(gesture)
                                            lastGestureBanner = "Cử chỉ bút: ${gesture.label}"
                                        } else {
                                            strokes.add(activeStroke)
                                            lastGestureBanner = null
                                        }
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
                        text = if (stylusGesturesEnabled) {
                            "Viết tay tiếng Việt • Vẽ | tách từ, ↵ xuống dòng, ^ chèn"
                        } else {
                            "Viết tay tiếng Việt / ký hiệu vào đây..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                val bannerText = statusMessage?.takeIf { it.isNotBlank() } ?: lastGestureBanner
                if (!bannerText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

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
                    Text("ABC", style = MaterialTheme.typography.labelLarge, color = glass.keyActionContent)
                }
            }
            IconButton(
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                enabled = strokes.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hoàn tác nét",
                    tint = colors.onSurface,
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
                    tint = colors.onSurface,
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
                            tint = glass.keyActionContent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Gửi ảnh", style = MaterialTheme.typography.labelMedium, color = glass.keyActionContent)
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
