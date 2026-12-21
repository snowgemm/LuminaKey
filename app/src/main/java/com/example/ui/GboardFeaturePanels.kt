package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
    onTogglePin: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onAddManualPin: (String) -> Unit,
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
            .height(238.dp)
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
                        text = "Bảng nhớ tạm cục bộ",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Mục thường tự xóa sau 1 giờ • Không gửi lên mạng",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showAddNote = !showAddNote },
                    modifier = Modifier.testTag("clipboard_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Thêm mục ghim mới",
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

        if (showAddNote) {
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
                    text = "Bảng nhớ tạm đang tắt. Bật công tắc phía trên để lưu tự động các đoạn vừa sao chép.",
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
                    text = "Chưa có mục nào. Sao chép văn bản hoặc nhấn + để ghim nội dung dùng thường xuyên.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (pinned.isNotEmpty()) {
                    item {
                        Text(
                            text = "Đã ghim (${pinned.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(pinned, key = { it.id }) { clip ->
                        ClipboardClipRow(
                            item = clip,
                            onPaste = { onPasteItem(clip.text) },
                            onTogglePin = { onTogglePin(clip.id) },
                            onDelete = { onDeleteItem(clip.id) }
                        )
                    }
                }
                if (recent.isNotEmpty()) {
                    item {
                        Text(
                            text = "Gần đây — tự xóa sau 1 giờ (${recent.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    items(recent, key = { it.id }) { clip ->
                        ClipboardClipRow(
                            item = clip,
                            onPaste = { onPasteItem(clip.text) },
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
private fun ClipboardClipRow(
    item: ClipboardItem,
    onPaste: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    Surface(
        onClick = onPaste,
        shape = RoundedCornerShape(14.dp),
        color = if (item.isPinned) colors.primaryContainer.copy(alpha = 0.48f) else glass.keySurface,
        border = BorderStroke(1.dp, glass.specularBorderTop),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (item.isPinned) "Bỏ ghim" else "Ghim mục này",
                    tint = if (item.isPinned) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Xóa mục",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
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
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(TextEditAction.DOWN) }
                    )
                    EditPanelKey(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        label = null,
                        height = rowH,
                        shape = tileShape,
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val bg = when {
        highlighted -> colors.primaryContainer.copy(alpha = 0.92f)
        elevated -> glass.keySurface
        else -> glass.keyActionSurface
    }
    val fg = when {
        highlighted -> colors.onPrimaryContainer
        elevated -> colors.onSurface
        else -> colors.onPrimaryContainer
    }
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

/**
 * Authentic Gboard Calculator-Style Numpad Panel (1–9, 0 + arithmetic/punctuation symbols).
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("gboard_numpad_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: +  1  2  3  %
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("+", keyHeight, shape, isAccent = false, isNumber = false) { onSymbol("+") }
            NumpadKey("1", keyHeight, shape, isNumber = true) { onSymbol("1") }
            NumpadKey("2", keyHeight, shape, isNumber = true) { onSymbol("2") }
            NumpadKey("3", keyHeight, shape, isNumber = true) { onSymbol("3") }
            NumpadKey("%", keyHeight, shape, isNumber = false) { onSymbol("%") }
        }
        // Row 2: -  4  5  6  (
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("-", keyHeight, shape, isNumber = false) { onSymbol("-") }
            NumpadKey("4", keyHeight, shape, isNumber = true) { onSymbol("4") }
            NumpadKey("5", keyHeight, shape, isNumber = true) { onSymbol("5") }
            NumpadKey("6", keyHeight, shape, isNumber = true) { onSymbol("6") }
            NumpadKey("(", keyHeight, shape, isNumber = false) { onSymbol("(") }
        }
        // Row 3: ×  7  8  9  ⌫
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("×", keyHeight, shape, isNumber = false) { onSymbol("×") }
            NumpadKey("7", keyHeight, shape, isNumber = true) { onSymbol("7") }
            NumpadKey("8", keyHeight, shape, isNumber = true) { onSymbol("8") }
            NumpadKey("9", keyHeight, shape, isNumber = true) { onSymbol("9") }
            Surface(
                onClick = onBackspace,
                shape = shape,
                color = glass.keyActionSurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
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
        // Row 4: ABC  ,  0  .  ↵
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            NumpadKey("ABC", keyHeight, RoundedCornerShape(50), isNumber = false) { onClose() }
            NumpadKey(",", keyHeight, shape, isNumber = false) { onSymbol(",") }
            NumpadKey("0", keyHeight, shape, isNumber = true) { onSymbol("0") }
            NumpadKey(".", keyHeight, shape, isNumber = false) { onSymbol(".") }
            Surface(
                onClick = onEnter,
                shape = RoundedCornerShape(50),
                color = colors.primary,
                modifier = Modifier
                    .weight(1f)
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
            .weight(1f)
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
