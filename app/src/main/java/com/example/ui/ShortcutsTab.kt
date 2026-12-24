package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.clip
import com.example.data.ShortcutCategory
import com.example.data.TextShortcut
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel

@Composable
fun ShortcutsTab(
    viewModel: LuminaViewModel,
    modifier: Modifier = Modifier
) {
    val shortcutsState by viewModel.shortcutsState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedShortcutCategory.collectAsStateWithLifecycle()
    val hasMoreShortcuts by viewModel.hasMoreShortcuts.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMoreShortcuts.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var editingShortcut by remember { mutableStateOf<TextShortcut?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Gõ tắt",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Gõ từ viết tắt rồi nhấn Cách để điền câu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (com.example.data.currentFirebaseUser() != null) {
                    LiquidGlassPill(selected = true) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Đã đồng bộ",
                                tint = ShieldEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Đám mây",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Search Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Tìm từ viết tắt hoặc nội dung...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcut_search_input")
            )

            // Category Filter Chips (server-side Firestore query filter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { viewModel.setShortcutCategoryFilter(null) },
                    label = { Text("Tất cả") },
                    modifier = Modifier.testTag("shortcut_filter_all")
                )
                ShortcutCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            viewModel.setShortcutCategoryFilter(if (selectedCategory == cat) null else cat)
                        },
                        label = { Text(cat.displayLabel) },
                        modifier = Modifier.testTag("shortcut_filter_${cat.name.lowercase()}")
                    )
                }
            }

            // Shortcuts List
            when (val state = shortcutsState) {
                DataUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is DataUiState.Error -> {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is DataUiState.Success -> {
                    val filtered = remember(state.data, searchQuery, selectedCategory) {
                        state.data.filter { item ->
                            val matchesCat = selectedCategory == null ||
                                ShortcutCategory.fromRaw(item.category) == selectedCategory
                            val q = searchQuery.trim().lowercase()
                            val matchesQuery = q.isEmpty() ||
                                item.trigger.lowercase().contains(q) ||
                                item.expansion.lowercase().contains(q)
                            matchesCat && matchesQuery
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassCard(
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Không tìm thấy mẫu gõ tắt nào",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Bấm nút + bên dưới để thêm mẫu gõ tắt mới.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(filtered, key = { it.id.ifEmpty { it.trigger } }) { item ->
                                ShortcutCard(
                                    shortcut = item,
                                    onToggle = { enabled -> viewModel.toggleShortcut(item.id, enabled) },
                                    onEdit = { editingShortcut = item },
                                    onDelete = { viewModel.deleteShortcut(item.id) }
                                )
                            }
                            if (hasMoreShortcuts) {
                                item(key = "load_more_shortcuts") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.loadMoreShortcuts() },
                                            enabled = !isLoadingMore,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("load_more_shortcuts_button")
                                        ) {
                                            if (isLoadingMore) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Đang tải thêm...")
                                            } else {
                                                Text("Tải thêm gõ tắt")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_shortcut_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Thêm gõ tắt")
        }
    }

    if (showAddDialog) {
        ShortcutEditorDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { trigger, expansion, category ->
                viewModel.addShortcut(trigger, expansion, category)
                showAddDialog = false
            }
        )
    }

    editingShortcut?.let { existing ->
        ShortcutEditorDialog(
            initial = existing,
            onDismiss = { editingShortcut = null },
            onSave = { trigger, expansion, category ->
                viewModel.updateShortcut(
                    id = existing.id,
                    trigger = trigger,
                    expansion = expansion,
                    category = category,
                    enabled = existing.enabled
                )
                editingShortcut = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutCard(
    shortcut: TextShortcut,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = ShortcutCategory.fromRaw(shortcut.category)
    var showMenu by remember(shortcut.id) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    onClick = onEdit,
                    onLongClick = { showMenu = true }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = shortcut.trigger,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = shortcut.expansion,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Switch(
                        checked = shortcut.enabled,
                        onCheckedChange = onToggle
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = category.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Chạm để sửa, nhấn giữ để xóa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                text = { Text("Sửa gõ tắt") },
                onClick = {
                    showMenu = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                text = { Text("Xóa gõ tắt", color = MaterialTheme.colorScheme.error) },
                onClick = {
                    showMenu = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun ShortcutEditorDialog(
    initial: TextShortcut?,
    onDismiss: () -> Unit,
    onSave: (String, String, ShortcutCategory) -> Unit
) {
    var trigger by remember(initial) { mutableStateOf(initial?.trigger.orEmpty()) }
    var expansion by remember(initial) { mutableStateOf(initial?.expansion.orEmpty()) }
    var category by remember(initial) {
        mutableStateOf(ShortcutCategory.fromRaw(initial?.category))
    }

    val cleanTrigger = trigger.trim()
    val cleanExpansion = expansion.trim()
    val isValid = cleanTrigger.length in 1..24 && cleanExpansion.length in 1..300

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (initial == null) "Thêm gõ tắt" else "Sửa gõ tắt")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { if (it.length <= 24) trigger = it },
                    label = { Text("Từ viết tắt (1–24 ký tự)") },
                    placeholder = { Text("Ví dụ: dc, ko, email") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_shortcut_trigger")
                )
                OutlinedTextField(
                    value = expansion,
                    onValueChange = { if (it.length <= 300) expansion = it },
                    label = { Text("Nội dung đầy đủ") },
                    placeholder = { Text("Ví dụ: được, không, Trân trọng,") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_shortcut_expansion")
                )
                Text(
                    text = "Danh mục",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShortcutCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cleanTrigger, cleanExpansion, category) },
                enabled = isValid,
                modifier = Modifier.testTag("dialog_shortcut_save")
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
