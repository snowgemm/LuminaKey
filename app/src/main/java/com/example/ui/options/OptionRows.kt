package com.example.ui.options

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.ChoiceRow
import com.example.ui.ConfirmDialog
import com.example.ui.MoreOptions
import com.example.ui.components.LuminaSlider
import com.example.ui.components.RowTitle
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.theme.LocalLumina

/** Đổi lựa chọn. [step] gộp các lần kéo liên tiếp của cùng một thanh thành một bước hoàn tác. */
internal typealias Change = (step: String, change: (Choices) -> Choices) -> Unit

/** Mọi ô của một nhóm: dòng thường ở trên, "Tùy chọn khác" ở dưới, cuối cùng là nút đặt lại. */
@Composable
internal fun OptionTiles(
    options: List<Option>,
    now: Choices,
    onChange: Change,
    /** Tùy chọn vừa tìm thấy trong ô tìm kiếm: mở sẵn và cuộn tới. */
    focus: String? = null,
    moreTag: String = "group_more",
    resetLabel: String = "Đặt lại nhóm này",
    showReset: Boolean = true,
    extraMore: (@Composable () -> Unit)? = null,
    special: @Composable (Special) -> Unit = {}
) {
    val visible = options.filter { it.shown(now) }
    visible.filterNot { it.place.more }.groupBy { it.place.tile }.toSortedMap().values.forEach { tile ->
        SettingsTile { tile.forEach { OptionRow(it, now, onChange, focus, special) } }
    }
    val more = visible.filter { it.place.more }
    if (more.isNotEmpty() || extraMore != null) {
        MoreOptions(moreTag, startOpen = more.any { it.id == focus }) {
            more.forEach { OptionRow(it, now, onChange, focus, special) }
            extraMore?.invoke()
        }
    }
    if (showReset) ResetButton(options, now, onChange, resetLabel)
}

@Composable
internal fun ResetButton(options: List<Option>, now: Choices, onChange: Change, label: String, modifier: Modifier = Modifier) {
    if (!options.anyChanged(now)) return
    var asking by remember { mutableStateOf(false) }
    SecondaryButton(label, { asking = true }, modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().testTag("reset_options"))
    if (asking) {
        ConfirmDialog(
            "$label?", "Các dòng có chấm màu trong phần này trở về như lúc mới cài. Phần khác giữ nguyên.", "Đặt lại",
            { onChange("reset") { options.resetAll(it) } }
        ) { asking = false }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OptionRow(option: Option, now: Choices, onChange: Change, focus: String?, special: @Composable (Special) -> Unit) {
    val into = remember { BringIntoViewRequester() }
    val wanted = option.id == focus
    if (wanted) LaunchedEffect(Unit) { into.bringIntoView() }
    Column(
        Modifier.bringIntoViewRequester(into).testTag("option_${option.id}")
            .then(if (wanted) Modifier.background(LocalLumina.current.fnKey) else Modifier)
    ) {
        val changed = option.changed(now)
        when (option) {
            is Toggle -> SwitchRow(option.title, option.hint, option.get(now), { on -> onChange(option.id) { option.set(it, on) } }, changed = changed)
            is Pick -> {
                val value = option.get(now)
                ChoiceRow(option.title, option.hintFor?.invoke(value) ?: option.hint, option.options, value, changed) { picked ->
                    onChange(option.id) { option.set(it, picked) }
                }
            }
            is Slide -> SlideRow(option, now, changed, onChange)
            is Special -> special(option)
        }
    }
}

/** Thanh kéo: chạm vào số để gõ, giữ dòng tên để về mặc định. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlideRow(option: Slide, now: Choices, changed: Boolean, onChange: Change) {
    val tokens = LocalLumina.current
    val value = option.get(now)
    var typing by remember { mutableStateOf<TextFieldValue?>(null) }
    val set = { v: Float -> onChange(option.id) { option.set(it, v) } }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().combinedClickable(
                interactionSource = null, indication = null,
                onClickLabel = "Gõ số", onLongClickLabel = "Về mặc định",
                onLongClick = { typing = null; onChange(option.id + "_reset") { option.reset(it) } },
                onClick = { option.number(value).let { typing = TextFieldValue(it, TextRange(0, it.length)) } }
            ).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                RowTitle(option.title, changed)
                option.hint?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.ink2) }
            }
            val shown = typing
            if (shown == null) {
                Text(
                    option.format(value), style = MaterialTheme.typography.labelLarge, color = tokens.ink, textAlign = TextAlign.Center,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(tokens.fnKey).widthIn(min = 52.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp).testTag("value_${option.id}")
                )
            } else {
                TypedValue(shown, { typing = it }) {
                    option.parse(shown.text)?.let(set)
                    typing = null
                }
            }
        }
        LuminaSlider(option.title, value, option.range, set)
    }
}

@Composable
private fun TypedValue(value: TextFieldValue, onValue: (TextFieldValue) -> Unit, onDone: () -> Unit) {
    val tokens = LocalLumina.current
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        value, onValue, singleLine = true,
        textStyle = MaterialTheme.typography.labelLarge.copy(color = tokens.ink, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold),
        cursorBrush = SolidColor(tokens.ink),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.focusRequester(focus).testTag("typed_value").onFocusChanged {
            if (focused && !it.isFocused) onDone()
            focused = it.isFocused
        },
        decorationBox = { field ->
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(tokens.bed).widthIn(min = 64.dp, max = 96.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) { field() }
        }
    )
}
