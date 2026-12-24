package com.example.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CustomFontEntry
import com.example.data.Favourites
import com.example.data.FontCategory
import com.example.data.KeyFontStyle
import com.example.ui.ConfirmDialog
import com.example.ui.PlainField
import com.example.ui.ScrollScreen
import com.example.ui.SettingsIndex
import com.example.ui.components.ChoiceChip
import com.example.ui.components.RoundButton
import com.example.ui.components.SegmentedControl
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.warmKeyFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ALL = "Tất cả"
private const val LIKED = "Yêu thích"

/** Chữ: chọn font, hoặc chỉnh cỡ, độ đậm và vị trí. */
@Composable
internal fun TextTab(scope: EditorScope) {
    var sizes by rememberSaveable { mutableStateOf(scope.focus != null && scope.focus != "font") }
    Column(Modifier.fillMaxSize()) {
        SegmentedControl(
            listOf("Kiểu chữ", "Cỡ và vị trí"), if (sizes) 1 else 0, { sizes = it == 1 },
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("text_mode")
        )
        if (sizes) {
            ScrollScreen {
                OptionTiles(OptionCatalog.of(EditorTab.TEXT).filter { it.id != "font" }, scope.now, scope.change, scope.focus, showReset = false)
            }
        } else {
            FontList(scope)
        }
    }
}

/** Một dòng font: có sẵn trong app, hoặc tệp người dùng đưa vào. */
private data class FontChoice(val id: String, val name: String, val note: String, val category: FontCategory, val style: String, val path: String, val own: CustomFontEntry?)

@Composable
private fun FontList(scope: EditorScope) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(scope)
    val own by scope.viewModel.customFonts.collectAsStateWithLifecycle()
    val favourites = remember { Favourites(context) }
    var liked by remember { mutableStateOf(favourites.load(Favourites.FONTS)) }
    var group by rememberSaveable { mutableStateOf(ALL) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<CustomFontEntry?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.viewModel.savedLooks.importFont(context, it) { entry ->
                scope.viewModel.refreshCustomFonts(context)
                latest.onLook("font_${entry.id}", latest.look.withFont(KeyFontStyle.CUSTOM_UPLOADED.name, entry.filePath, entry.displayName))
            }
        }
    }
    val fonts = remember(own) {
        own.map { FontChoice(it.id, it.displayName, "Tệp của bạn", FontCategory.CUSTOM, KeyFontStyle.CUSTOM_UPLOADED.name, it.filePath, it) } +
            KeyFontStyle.entries.filter { it != KeyFontStyle.CUSTOM_UPLOADED }.map { FontChoice(it.name, it.label, it.previewSample, it.category, it.name, "", null) }
    }
    val wanted = SettingsIndex.plain(query.trim())
    val shown = fonts.filter {
        (group == ALL || (group == LIKED && it.id in liked) || it.category.label == group) && (wanted.isEmpty() || wanted in SettingsIndex.plain(it.name + " " + it.note))
    }

    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Outlined.Search, "Tìm font", { searching = !searching; query = "" })
        RoundButton(Icons.Outlined.Add, "Thêm tệp font", { picker.launch(arrayOf("font/*", "application/octet-stream", "application/x-font-ttf")) })
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(ALL, LIKED) + fonts.map { it.category.label }.distinct()).forEach { name -> ChoiceChip(name, group == name, { group = name }) }
        }
    }
    if (searching) PlainField(query, { query = it.take(24) }, "Tên font", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), singleLine = true)
    if (shown.isEmpty()) EditorNote(if (group == LIKED) "Chưa có font nào. Bấm hình trái tim cạnh một font để giữ ở đây." else "Không có font nào tên như vậy.")
    LazyColumn(Modifier.fillMaxSize().testTag("font_list"), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(shown, key = { it.id }) { font ->
            val selected = scope.look.p.customFontPath == font.path && (font.path.isNotBlank() || KeyFontStyle.fromRaw(scope.look.p.keyFontStyle).name == font.style)
            FontRow(font, selected, font.id in liked, { liked = favourites.toggle(Favourites.FONTS, font.id) }, { deleting = font.own }) {
                scope.onLook("font_${font.id}", scope.look.withFont(font.style, font.path, if (font.own != null) font.name else ""))
            }
        }
    }
    deleting?.let { font ->
        ConfirmDialog("Xóa font \"${font.displayName}\"?", "Giao diện đang dùng font này sẽ về font ban đầu.", "Xóa", {
            if (scope.look.p.customFontPath == font.filePath) scope.onLook("font_off", scope.look.withFont(KeyFontStyle.BE_VIETNAM.name))
            scope.viewModel.deleteCustomFont(context, font.id)
        }) { deleting = null }
    }
}

@Composable
private fun FontRow(font: FontChoice, selected: Boolean, liked: Boolean, onLike: () -> Unit, onDelete: () -> Unit, onPick: () -> Unit) {
    val tokens = LocalLumina.current
    val context = LocalContext.current.applicationContext
    // Tệp font đọc ngoài luồng chính; chưa xong thì tạm hiện bằng chữ của app.
    val ready by produceState(false, font.id) {
        withContext(Dispatchers.IO) { warmKeyFont(context, font.style, font.path) }
        value = true
    }
    val ink = if (selected) tokens.bed else tokens.ink
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (selected) tokens.ink else tokens.key)
            .selectable(selected, role = Role.RadioButton, onClick = onPick).heightIn(min = 60.dp).padding(start = 16.dp, end = 4.dp).testTag("font_${font.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(
                font.name, fontFamily = if (ready) resolveKeyFontFamily(font.style, font.path) else null, fontSize = 19.sp, lineHeight = 28.sp,
                color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(font.note, style = MaterialTheme.typography.bodySmall, color = if (selected) tokens.bed else tokens.ink2)
        }
        if (font.own != null) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDelete), Alignment.Center) {
                Icon(Icons.Outlined.DeleteOutline, "Xóa font ${font.name}", tint = ink, modifier = Modifier.size(22.dp))
            }
        }
        Box(Modifier.size(48.dp).clip(CircleShape).toggleable(liked, role = Role.Checkbox) { onLike() }, Alignment.Center) {
            Icon(if (liked) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, "Yêu thích ${font.name}", tint = ink, modifier = Modifier.size(22.dp))
        }
    }
}
