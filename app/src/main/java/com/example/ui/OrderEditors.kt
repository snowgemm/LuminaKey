package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.data.BottomKey
import com.example.data.GboardToolId
import com.example.data.bottomKeys
import com.example.data.isToolHidden
import com.example.data.orderedTools
import com.example.ui.components.LuminaSwitch
import com.example.ui.components.SettingRow
import com.example.ui.options.Change
import com.example.ui.options.Choices
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.Special
import com.example.ui.options.rememberChoices
import com.example.ui.options.saver
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

/** Đổi chỗ phần tử [at] với phần tử cách nó [by]. */
internal fun <T> List<T>.moved(at: Int, by: Int): List<T> {
    val to = at + by
    if (at !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(at)) }
}

/** Phím ở hàng cuối: phím đang dùng ở trên theo thứ tự trái sang phải, phím chưa dùng ở dưới. */
@Composable
internal fun BottomRowEditor(option: Special, now: Choices, onChange: Change) {
    val keys = now.p.bottomKeys()
    val full = keys.count { !it.fixed } >= BottomKey.MAX_OPTIONAL
    fun save(next: List<BottomKey>) = onChange(option.id) { it.keys { copy(bottomRow = next.joinToString(",") { key -> key.name }) } }
    SettingRow(option.title, option.hint, changed = option.changed(now))
    keys.forEachIndexed { at, key ->
        OrderRow(key.label, "Thứ ${at + 1} từ trái sang", at > 0, at < keys.lastIndex, { save(keys.moved(at, it)) }) {
            if (!key.fixed) LuminaSwitch(true, { save(keys - key) })
        }
    }
    BottomKey.entries.filter { it !in keys }.forEach { key ->
        OrderRow(key.label, if (full) "Hàng đã đầy, tắt bớt một phím trước" else "Chưa dùng", up = false, down = false, onMove = {}) {
            // Phím mới nằm ngay trước Enter, rồi người dùng tự dời.
            LuminaSwitch(false, { save(keys.toMutableList().apply { add(indexOf(BottomKey.ENTER).coerceAtLeast(0), key) }) }, enabled = !full)
        }
    }
}

@Composable
internal fun ToolbarSection(viewModel: LuminaViewModel, focus: String?) {
    val now = rememberChoices(viewModel)
    val save = viewModel.saver()
    ScrollScreen {
        OptionTiles(OptionCatalog.of(SettingsGroup.TOOLBAR), now, save, focus) { option -> ToolsEditor(option, now, save) }
    }
}

private const val MAX_PINS = 4

/** Thứ tự, ghim và ẩn từng công cụ. */
@Composable
private fun ToolsEditor(option: Special, now: Choices, onChange: Change) {
    val tools = now.p.orderedTools().filterNot { it.isExcludedFromQuickTools() }
    val pinned = now.p.pinnedToolbarTools.filter { raw ->
        runCatching { GboardToolId.valueOf(raw) }.getOrNull()?.isExcludedFromQuickTools() != true
    }
    SettingRow(option.title, "${option.hint}. Ghim tối đa $MAX_PINS công cụ", changed = option.changed(now))
    tools.forEachIndexed { at, tool ->
        val hidden = now.p.isToolHidden(tool)
        val pin = tool.name in pinned && !hidden
        OrderRow(tool.label, if (hidden) "Đang ẩn" else if (pin) "Trên thanh gợi ý" else null, at > 0, at < tools.lastIndex, { by ->
            onChange(option.id) { state -> state.withTools(tools.moved(at, by), pinned) }
        }, tool.icon()) {
            IconToggle(Icons.Outlined.PushPin, "Ghim ${tool.label}", pin, enabled = !hidden && (pin && pinned.size > 1 || !pin && pinned.size < MAX_PINS)) { on ->
                onChange(option.id) { it.withTools(tools, if (on) pinned + tool.name else pinned - tool.name) }
            }
            if (tool != GboardToolId.SETTINGS) {
                IconToggle(if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Hiện ${tool.label}", !hidden) { on ->
                    onChange(option.id) { state ->
                        val others = tools.filter { it != tool && state.p.isToolHidden(it) }
                        state.keys { copy(hiddenTools = (if (on) others else others + tool).joinToString(",") { it.name }) }
                    }
                }
            } else {
                Box(Modifier.size(48.dp))
            }
        }
    }
}

/** Công cụ ghim đi theo thứ tự chung, để thanh trên và bảng công cụ khớp nhau. */
private fun Choices.withTools(order: List<GboardToolId>, pinned: List<String>): Choices {
    val names = order.map { it.name }
    return p { copy(pinnedToolbarTools = pinned.distinct().sortedBy { names.indexOf(it) }) }.keys { copy(toolOrder = names.joinToString(",")) }
}

@Composable
private fun OrderRow(
    title: String, hint: String?, up: Boolean, down: Boolean, onMove: (Int) -> Unit, icon: ImageVector? = null, actions: @Composable () -> Unit
) {
    val tokens = LocalLumina.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tokens.ink, modifier = Modifier.padding(end = 12.dp).size(22.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        }
        actions()
        MoveButton(Icons.Outlined.KeyboardArrowUp, "Đưa $title lên trước", up) { onMove(-1) }
        MoveButton(Icons.Outlined.KeyboardArrowDown, "Đưa $title ra sau", down) { onMove(1) }
    }
}

@Composable
private fun MoveButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val tokens = LocalLumina.current
    Box(Modifier.size(40.dp, 48.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick), Alignment.Center) {
        Icon(icon, label, tint = tokens.ink.copy(alpha = if (enabled) 1f else 0.25f), modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun IconToggle(icon: ImageVector, label: String, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val tokens = LocalLumina.current
    Box(Modifier.size(44.dp, 48.dp).toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange), Alignment.Center) {
        Box(Modifier.size(36.dp).background(if (on) tokens.ink else Color.Transparent, CircleShape), Alignment.Center) {
            Icon(icon, label, tint = if (on) tokens.bed else tokens.ink2.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(20.dp))
        }
    }
}
