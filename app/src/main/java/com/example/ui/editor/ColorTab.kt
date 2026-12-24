package com.example.ui.editor

import com.example.ui.components.ColorDot
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Favourites
import com.example.data.Palette
import com.example.data.Palettes
import com.example.ui.PlainField
import com.example.ui.ScrollScreen
import com.example.ui.SettingsIndex
import com.example.ui.ThemeTile
import com.example.ui.ThemeTileData
import com.example.ui.components.ChoiceChip
import com.example.ui.components.RoundButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SettingsTile
import com.example.ui.options.ColorPart
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionRow
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.parseHexColor
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ALL = "Tất cả"
private const val LIKED = "Yêu thích"

/** Màu: chọn cả bảng, hoặc tô riêng từng phần. */
@Composable
internal fun ColorTab(scope: EditorScope) {
    var byPart by rememberSaveable { mutableStateOf(scope.focus == "keep_readable") }
    Column(Modifier.fillMaxSize()) {
        SegmentedControl(
            listOf("Cả bảng màu", "Từng phần"), if (byPart) 1 else 0, { byPart = it == 1 },
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag("color_mode")
        )
        if (byPart) PartColors(scope) else PaletteGrid(scope)
    }
}

internal fun Palette.tokens(): LuminaTokens {
    fun c(hex: String) = parseHexColor(hex, Color.Gray)
    return LuminaTokens(c(bed), c(key), c(fn), c(ink), c(ink2), c(accent), c(onAccent))
}

@Composable
private fun PaletteGrid(scope: EditorScope) {
    val context = LocalContext.current
    val all by produceState(Palettes.cached.orEmpty()) { value = withContext(Dispatchers.IO) { Palettes.load(context) } }
    val favourites = remember { Favourites(context) }
    var liked by remember { mutableStateOf(favourites.load(Favourites.PALETTES)) }
    var group by rememberSaveable { mutableStateOf(ALL) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(all, group, query, if (group == LIKED) liked else null) {
        val wanted = SettingsIndex.plain(query.trim())
        // Xem tất cả thì mỗi màu góp một bảng trước, để mười hai màu đều hiện ngay đầu trang.
        val ordered = if (group == ALL) all.groupBy { it.group }.values.flatMap { it.withIndex() }.sortedBy { it.index }.map { it.value } else all
        ordered.filter { palette ->
            (group == ALL || (group == LIKED && palette.id in liked) || palette.group == group) &&
                (wanted.isEmpty() || wanted in SettingsIndex.plain(palette.name + if (palette.dark) " tối" else " sáng"))
        }
    }
    val current = remember(all, scope.look) { all.firstOrNull { scope.look.wears(it) } }
    val grid = rememberLazyGridState()
    LaunchedEffect(group, query) { grid.scrollToItem(0) }

    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Outlined.Search, "Tìm bảng màu", { searching = !searching; query = "" })
        RoundButton(Icons.Outlined.Casino, "Chọn ngẫu nhiên", {
            (shown.ifEmpty { all } - listOfNotNull(current).toSet()).randomOrNull()?.let { scope.onLook("palette_${it.id}", scope.look.withPalette(it)) }
        }, Modifier.testTag("palette_random"))
        if (current != null) {
            val on = current.id in liked
            RoundButton(
                if (on) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, if (on) "Bỏ khỏi yêu thích" else "Thêm vào yêu thích",
                { liked = favourites.toggle(Favourites.PALETTES, current.id) }, Modifier.testTag("palette_like")
            )
        }
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(ALL, LIKED).forEach { name -> ChoiceChip(name, group == name, { group = name }) }
            all.groupBy { it.group }.forEach { (name, palettes) ->
                ColorDot(parseHexColor((palettes.firstOrNull { !it.dark } ?: palettes[0]).accent, Color.Gray), name, group == name, { group = name }, Modifier.semantics { contentDescription = name })
            }
        }
    }
    if (searching) {
        PlainField(query, { query = it.take(24) }, "Ví dụ: đỏ, xanh tối", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), singleLine = true)
    }
    if (all.isNotEmpty() && shown.isEmpty()) {
        EditorNote(if (group == LIKED) "Chưa có bảng màu nào. Chọn một bảng rồi bấm hình trái tim." else "Không có bảng màu nào tên như vậy. Thử tên một màu nhé.")
    }
    LazyVerticalGrid(
        GridCells.Adaptive(76.dp), Modifier.fillMaxSize().testTag("palette_grid"), grid, PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(shown, key = { it.id }) { palette ->
            ThemeTile(ThemeTileData(palette.id, palette.name, palette.tokens(), palette == current) {
                scope.onLook("palette_${palette.id}", scope.look.withPalette(palette))
            })
        }
    }
}

@Composable
private fun PartColors(scope: EditorScope) {
    var open by rememberSaveable { mutableStateOf<ColorPart?>(null) }
    val photo = scope.tokens.photo?.let { rememberPhoto(it) }
    ScrollScreen {
        if (scope.tokens.photo != null) EditorNote("Đổi màu Nền thì ảnh nền được thay bằng một màu phẳng.")
        SettingsTile {
            ColorPart.entries.forEach { part ->
                val seen = part.seen(scope.tokens)
                ColorRow(part.label, seen, part.isOwn(scope.look), open == part, { open = if (open == part) null else part }) {
                    ColorPicker(
                        seen, photo, { hex -> scope.onLook("part_${part.name}", part.paint(scope.look, scope.tokens, parseHexColor(hex, seen))) },
                        onClear = if (part != ColorPart.BED && part.isOwn(scope.look)) ({ scope.onLook("clear_${part.name}", part.clear(scope.look)) }) else null
                    )
                }
            }
        }
        SettingsTile { OptionRow(OptionCatalog.byId("keep_readable"), scope.now, scope.change, scope.focus) {} }
    }
}
