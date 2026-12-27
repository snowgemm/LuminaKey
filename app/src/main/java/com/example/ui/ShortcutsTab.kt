package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ShortcutCategory
import com.example.data.TextShortcut
import com.example.ui.components.ChoiceChip
import com.example.ui.components.LuminaSheet
import com.example.ui.components.LuminaSwitch
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RoundButton
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel

/** Mẫu có sẵn khi chưa có từ nào: tên nút, từ viết tắt gợi ý, gợi ý trong ô nội dung. */
private data class Starter(val label: String, val trigger: String, val hint: String)

private val STARTERS = listOf(
    Starter("Thêm số tài khoản", "stk", "Số tài khoản, ngân hàng, tên chủ tài khoản"),
    Starter("Thêm địa chỉ", "diachi", "Số nhà, đường, phường, tỉnh"),
    Starter("Thêm số điện thoại", "sdt", "Số điện thoại của bạn")
)

@Composable
fun ShortcutsTab(viewModel: LuminaViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.shortcutsState.collectAsStateWithLifecycle()
    val category by viewModel.selectedShortcutCategory.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMoreShortcuts.collectAsStateWithLifecycle()
    val loadingMore by viewModel.isLoadingMoreShortcuts.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    // Lưu qua lúc xoay máy để không mất chữ đang gõ.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var starterTrigger by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val starter = STARTERS.firstOrNull { it.trigger == starterTrigger }
    val tokens = LocalLumina.current
    val button = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth()

    val currentSuccess = state as? DataUiState.Success
    val shown = remember(currentSuccess?.data, category, query) {
        val list = currentSuccess?.data ?: return@remember emptyList()
        val wanted = query.trim().lowercase()
        list.filter {
            (category == null || ShortcutCategory.fromRaw(it.category) == category) &&
                (wanted.isEmpty() || it.trigger.lowercase().contains(wanted) || it.expansion.lowercase().contains(wanted))
        }
    }

    Box(modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item(key = "shortcuts_header") {
                ScreenTitle("Gõ tắt") {
                    RoundButton(Icons.Outlined.Add, "Thêm gõ tắt", { adding = true }, Modifier.testTag("shortcut_add"))
                }
                NoteText("Gõ từ viết tắt rồi bấm cách, cả câu hiện ra")
            }

            when (val current = state) {
                DataUiState.Loading -> {
                    item(key = "shortcuts_loading") {
                        CircularProgressIndicator(Modifier.padding(20.dp), color = tokens.ink)
                    }
                }
                is DataUiState.Error -> {
                    item(key = "shortcuts_error") {
                        NoteText(current.message)
                    }
                }
                is DataUiState.Success -> if (current.data.isEmpty() && category == null) {
                    item(key = "shortcuts_starters") {
                        STARTERS.forEach { item ->
                            SecondaryButton(item.label, { starterTrigger = item.trigger; adding = true }, button)
                        }
                    }
                } else {
                    item(key = "shortcuts_search_filters") {
                        PlainField(
                            query, { query = it }, "Tìm từ viết tắt hoặc nội dung",
                            Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("shortcut_search_input"), singleLine = true
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChoiceChip("Tất cả", category == null, { viewModel.setShortcutCategoryFilter(null) }, Modifier.testTag("shortcut_filter_all"))
                            ShortcutCategory.entries.forEach { item ->
                                ChoiceChip(
                                    item.displayLabel, category == item,
                                    { viewModel.setShortcutCategoryFilter(if (category == item) null else item) },
                                    Modifier.testTag("shortcut_filter_${item.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (shown.isEmpty()) {
                        item(key = "shortcuts_empty_filter") {
                            NoteText("Không tìm thấy từ nào")
                        }
                    } else {
                        itemsIndexed(shown, key = { _, item -> item.id }) { idx, item ->
                            val isFirst = idx == 0
                            val isLast = idx == shown.lastIndex
                            val shape = RoundedCornerShape(
                                topStart = if (isFirst) 24.dp else 0.dp,
                                topEnd = if (isFirst) 24.dp else 0.dp,
                                bottomStart = if (isLast) 24.dp else 0.dp,
                                bottomEnd = if (isLast) 24.dp else 0.dp
                            )
                            Surface(
                                shape = shape,
                                color = tokens.key,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = if (isFirst) 11.dp else 0.dp,
                                        bottom = if (isLast) 5.dp else 0.dp
                                    )
                            ) {
                                SettingRow(
                                    item.trigger,
                                    item.expansion.take(90),
                                    Modifier
                                        .clickable { editingId = item.id }
                                        .padding(
                                            top = if (isFirst) 6.dp else 0.dp,
                                            bottom = if (isLast) 6.dp else 0.dp
                                        )
                                ) {
                                    LuminaSwitch(item.enabled, { viewModel.toggleShortcut(item.id, it) })
                                }
                            }
                        }
                    }

                    if (hasMore) {
                        item(key = "shortcuts_load_more") {
                            SecondaryButton(
                                if (loadingMore) "Đang tải…" else "Xem thêm",
                                { viewModel.loadMoreShortcuts() },
                                button,
                                enabled = !loadingMore
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        ShortcutEditor(null, starter, onDismiss = { adding = false; starterTrigger = null }) { trigger, expansion, kind ->
            viewModel.addShortcut(trigger, expansion, kind)
            adding = false
            starterTrigger = null
        }
    }
    (state as? DataUiState.Success)?.data?.firstOrNull { it.id == editingId }?.let { existing ->
        ShortcutEditor(
            existing, null,
            onDismiss = { editingId = null },
            onDelete = { viewModel.deleteShortcut(existing.id); editingId = null }
        ) { trigger, expansion, kind ->
            viewModel.updateShortcut(existing.id, trigger, expansion, kind, existing.enabled)
            editingId = null
        }
    }
}

@Composable
private fun ShortcutEditor(
    initial: TextShortcut?,
    starter: Starter?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, String, ShortcutCategory) -> Unit
) {
    var trigger by rememberSaveable { mutableStateOf(initial?.trigger ?: starter?.trigger.orEmpty()) }
    var expansion by rememberSaveable { mutableStateOf(initial?.expansion.orEmpty()) }
    var category by rememberSaveable {
        mutableStateOf(initial?.let { ShortcutCategory.fromRaw(it.category) } ?: if (starter != null) ShortcutCategory.PERSONAL else ShortcutCategory.GENERAL)
    }
    var confirming by remember { mutableStateOf(false) }
    val field = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    val valid = trigger.trim().length in 1..24 && expansion.trim().length in 1..300

    LuminaSheet(if (initial == null) "Thêm gõ tắt" else "Sửa gõ tắt", onDismiss) {
        Text("Từ viết tắt", style = MaterialTheme.typography.titleSmall, modifier = field)
        PlainField(trigger, { if (it.length <= 24) trigger = it }, "Ví dụ: stk", field.testTag("shortcut_trigger"), singleLine = true)
        Text("Nội dung đầy đủ", style = MaterialTheme.typography.titleSmall, modifier = field)
        PlainField(expansion, { if (it.length <= 300) expansion = it }, starter?.hint ?: "Câu sẽ hiện ra", field.testTag("shortcut_expansion"))
        ChoiceRow("Nhóm", null, ShortcutCategory.entries.map { it to it.displayLabel }, category) { category = it }
        PrimaryButton("Lưu", { onSave(trigger.trim(), expansion.trim(), category) }, field.fillMaxWidth(), enabled = valid)
        if (onDelete != null) {
            SecondaryButton("Xóa", { confirming = true }, field.fillMaxWidth())
        }
    }
    if (confirming && onDelete != null) {
        ConfirmDialog("Xóa \"${initial?.trigger}\"?", "Từ gõ tắt này sẽ mất.", "Xóa", onDelete) { confirming = false }
    }
}
