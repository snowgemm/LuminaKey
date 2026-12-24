package com.example.ui.editor

import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.data.KeyFill
import com.example.data.KeyOutline
import com.example.data.KeySoundProfile
import com.example.ui.ScrollScreen
import com.example.ui.components.ChoiceChip
import com.example.ui.components.RowTitle
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.Pick
import com.example.ui.options.Special
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keyPath

/** Phím: ba hàng chọn nhanh có hình, rồi các thanh chỉnh kỹ. */
@Composable
internal fun KeysTab(scope: EditorScope) {
    val quick = listOf("key_shape", "key_fill", "key_gap")
    ScrollScreen {
        SettingsTile {
            quick.forEach { id -> PictureChips(OptionCatalog.byId(id) as Pick, scope) }
        }
        OptionTiles(OptionCatalog.of(EditorTab.KEYS).filter { it.id !in quick }, scope.now, scope.change, scope.focus, showReset = false)
    }
}

/** Một hàng nút trượt ngang, mỗi nút vẽ đúng hình phím mà nó tạo ra. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PictureChips(option: Pick, scope: EditorScope) {
    val tokens = LocalLumina.current
    val value = option.get(scope.now)
    RowTitle(option.title, option.changed(scope.now), modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp).testTag("option_${option.id}"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        option.options.forEach { (id, label) ->
            val on = id == value
            val into = remember { BringIntoViewRequester() }
            if (on) LaunchedEffect(Unit) { into.bringIntoView() }
            val ink = if (on) tokens.bed else tokens.ink
            Column(
                Modifier.bringIntoViewRequester(into).clip(RoundedCornerShape(16.dp)).background(if (on) tokens.ink else tokens.fnKey)
                    .selectable(on, role = Role.RadioButton) { scope.change(option.id + id) { state -> option.set(state, id) } }
                    .testTag("${option.id}_$id").heightIn(min = 60.dp).padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Spacer(Modifier.size(40.dp, 25.dp).drawBehind {
                    when (option.id) {
                        "key_shape" -> KeyOutline.fromRaw(id)?.let { drawKey(it, KeyFill.SOLID, ink) }
                        "key_fill" -> KeyFill.fromRaw(id)?.let { drawKey(KeyOutline.SOFT, it, ink) }
                        else -> drawGap(id, ink)
                    }
                })
                Text(label, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
            }
        }
    }
}

private fun DrawScope.drawKey(outline: KeyOutline, fill: KeyFill, ink: Color) {
    val path = keyPath(outline, size, (outline.corner * 0.62f).dp.toPx())
    when (fill) {
        KeyFill.SOLID -> drawPath(path, ink.copy(alpha = 0.55f))
        KeyFill.CLEAR -> drawPath(path, ink.copy(alpha = 0.22f))
        KeyFill.OUTLINE -> drawPath(path, ink, style = Stroke(1.5.dp.toPx()))
        KeyFill.GLOSS -> drawPath(path, Brush.verticalGradient(listOf(ink.copy(alpha = 0.75f), ink.copy(alpha = 0.25f))))
        KeyFill.TEXT_ONLY, KeyFill.ENTER_ONLY -> {
            val enter = Size(size.width * 0.42f, size.height * 0.62f)
            repeat(2) { drawCircle(ink, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * (0.12f + 0.24f * it), size.height / 2)) }
            if (fill == KeyFill.TEXT_ONLY) drawCircle(ink, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.79f, size.height / 2))
            else translate(size.width - enter.width, (size.height - enter.height) / 2) { drawPath(keyPath(KeyOutline.PILL, enter, enter.height), ink.copy(alpha = 0.55f)) }
        }
    }
}

private fun DrawScope.drawGap(id: String, ink: Color) {
    val gap = when (id) { "S" -> 1.5f; "M" -> 4f; else -> 8f }.dp.toPx()
    val key = Size((size.width - gap) / 2, (size.height - gap) / 2)
    repeat(4) { i ->
        translate((i % 2) * (key.width + gap), (i / 2) * (key.height + gap)) { drawPath(keyPath(KeyOutline.SOFT, key, 3.dp.toPx()), ink.copy(alpha = 0.55f)) }
    }
}

/** Chạm: hiệu ứng, tiếng và rung. Bàn phím ở dưới phát đúng tiếng và rung đang chọn. */
@Composable
internal fun TouchTab(scope: EditorScope) {
    ScrollScreen {
        OptionTiles(OptionCatalog.of(EditorTab.TOUCH), scope.now, scope.change, scope.focus, showReset = false) { option -> SoundKinds(option, scope) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundKinds(option: Special, scope: EditorScope) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(scope)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.viewModel.savedLooks.importSound(context, it) { entry ->
                latest.change("sound_file") { now ->
                    now.p { copy(keySoundProfile = KeySoundProfile.CUSTOM.name) }.keys { copy(soundPath = entry.path, soundName = entry.name) }
                }
            }
        }
    }
    val prefs = scope.now.p
    SettingRow(option.title, option.hint, changed = option.changed(scope.now))
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KeySoundProfile.entries.filter { it != KeySoundProfile.CUSTOM || prefs.keys.soundPath.isNotBlank() }.forEach { kind ->
            ChoiceChip(if (kind == KeySoundProfile.CUSTOM) prefs.keys.soundName.ifBlank { kind.label } else kind.label, prefs.keySoundProfile == kind.name, {
                scope.change(option.id) { it.p { copy(keySoundProfile = kind.name) } }
            })
        }
        ChoiceChip("Chọn tệp tiếng", false, { picker.launch(arrayOf("audio/*")) })
    }
}
