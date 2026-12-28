package com.example.ui

import com.example.ui.components.ValueRow
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DayNightMode
import com.example.data.LookFile
import com.example.data.SavedLook
import com.example.ui.components.ChoiceChip
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SliderRow
import com.example.ui.options.Choices
import com.example.ui.options.saver
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.viewmodel.LuminaViewModel
import kotlin.math.roundToInt

/** Của bạn: giao diện đã lưu trên máy, tệp xuất nhập, và cặp giao diện ngày đêm. */
@Composable
internal fun SavedLooksPage(
    viewModel: LuminaViewModel,
    look: KeyboardLook,
    now: Choices,
    tokensOf: (KeyboardLook) -> LuminaTokens,
    onChange: (KeyboardLook) -> Unit,
    onShare: ((SavedLook) -> Unit)? = null
) {
    val context = LocalContext.current
    val looks by viewModel.savedLooks.looks.collectAsStateWithLifecycle()
    var exporting by remember { mutableStateOf<List<SavedLook>>(emptyList()) }
    var renaming by remember { mutableStateOf<SavedLook?>(null) }
    var deleting by remember { mutableStateOf<SavedLook?>(null) }
    val writer = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LookFile.MIME)) { uri ->
        uri?.let { viewModel.savedLooks.export(context, it, exporting) }
    }
    val reader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.savedLooks.import(context, it) { viewModel.refreshCustomFonts(context) } }
    }
    val export = { list: List<SavedLook> ->
        exporting = list
        writer.launch(LookFile.FILE_NAME)
    }
    val current = looks.firstOrNull { look.wears(it) }

    if (looks.isEmpty()) {
        PageNote("Chưa có giao diện nào", "Vào Chỉnh phím và chữ, chỉnh theo ý bạn rồi bấm Lưu thành giao diện mới.")
    } else {
        ThemeTileGrid(remember(looks, look) {
            looks.map { saved -> ThemeTileData(saved.id, saved.name, tokensOf(look.withSaved(saved)), saved == current) { onChange(look.withSaved(saved)) } }
        })
    }
    if (current != null) {
        PageNote(current.name, "Các nút này chỉ áp dụng cho giao diện đang chọn.")
        ButtonFlow {
            if (onShare != null) {
                SecondaryButton("Chia sẻ lên cộng đồng", { onShare(current) }, Modifier.testTag("saved_look_share"))
            }
            SecondaryButton("Đổi tên", { renaming = current })
            SecondaryButton("Nhân đôi", { viewModel.savedLooks.duplicate(current.id) })
            SecondaryButton("Xuất ra tệp", { export(listOf(current)) })
            SecondaryButton("Xóa", { deleting = current })
        }
    } else if (looks.isNotEmpty()) {
        PageNote(null, "Chạm một giao diện để xem thử, chia sẻ, đổi tên, nhân đôi, xuất hoặc xóa.")
    }
    DayNightTile(viewModel, looks, now)
    SettingsTile {
        ValueRow("Nhập từ tệp", "Thêm giao diện từ tệp bạn đã xuất", { reader.launch(arrayOf(LookFile.MIME, "application/octet-stream", "application/x-zip-compressed")) }, Modifier.testTag("looks_import"))
        if (looks.size > 1) ValueRow("Xuất tất cả", "Mọi giao diện vào một tệp", { export(looks) })
    }

    renaming?.let { saved ->
        SaveThemeSheet({ renaming = null }, "Đổi tên giao diện", saved.name) { name ->
            viewModel.savedLooks.rename(saved.id, name)
            renaming = null
        }
    }
    deleting?.let { saved ->
        ConfirmDialog("Xóa \"${saved.name}\"?", "Bàn phím đang dùng gì thì vẫn giữ nguyên, chỉ bản lưu này mất đi.", "Xóa", { viewModel.savedLooks.delete(saved.id) }) {
            deleting = null
        }
    }
}

@Composable
private fun DayNightTile(viewModel: LuminaViewModel, looks: List<SavedLook>, now: Choices) {
    val save = viewModel.saver()
    val keys = now.p.keys
    val mode = DayNightMode.fromRaw(keys.dayNightMode)
    SettingsTile {
        if (looks.size < 2) {
            SettingRow("Tự đổi ngày và đêm", "Lưu ít nhất hai giao diện để dùng một cái ban ngày, một cái ban đêm")
            return@SettingsTile
        }
        ChoiceRow("Tự đổi ngày và đêm", "Dùng hai giao diện đã lưu", DayNightMode.entries.map { it to it.label }, mode, mode != DayNightMode.OFF) { picked ->
            save("day_night") {
                it.keys {
                    val known = looks.map { look -> look.id }
                    copy(
                        dayNightMode = picked.name,
                        dayLookId = dayLookId.takeIf { id -> id in known } ?: known[0],
                        nightLookId = nightLookId.takeIf { id -> id in known } ?: known[1]
                    )
                }
            }
        }
        if (mode == DayNightMode.OFF) return@SettingsTile
        LookChoice("Ban ngày", looks, keys.dayLookId) { id -> save("day") { it.keys { copy(dayLookId = id) } } }
        LookChoice("Ban đêm", looks, keys.nightLookId) { id -> save("night") { it.keys { copy(nightLookId = id) } } }
        if (mode == DayNightMode.HOURS) {
            ClockRow("Đêm bắt đầu", keys.nightStartMinute) { at -> save("night_start") { it.keys { copy(nightStartMinute = at) } } }
            ClockRow("Đêm kết thúc", keys.nightEndMinute) { at -> save("night_end") { it.keys { copy(nightEndMinute = at) } } }
        }
    }
}

@Composable
private fun LookChoice(title: String, looks: List<SavedLook>, selected: String, onSelect: (String) -> Unit) {
    SettingRow(title, looks.firstOrNull { it.id == selected }?.name ?: "Chưa chọn")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        looks.forEach { ChoiceChip(it.name, it.id == selected, { onSelect(it.id) }) }
    }
}

@Composable
private fun ClockRow(title: String, minute: Int, onChange: (Int) -> Unit) {
    SliderRow(title, minute.toFloat(), 0f..1425f, "%02d:%02d".format(minute / 60, minute % 60), { onChange((it / 15f).roundToInt() * 15) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonFlow(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
internal fun ButtonLine(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
internal fun PageNote(title: String?, body: String) {
    val tokens = LocalLumina.current
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(4.dp)) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
    }
}
