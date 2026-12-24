package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.ChoiceChip
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina

/** "Tùy chọn khác" của một nhóm cài đặt. */
@Composable
internal fun MoreOptions(tag: String = "group_more", startOpen: Boolean = false, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    SettingsTile {
        ValueRow(
            "Tùy chọn khác", null, { open = !open },
            trailingIcon = if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            quiet = true,
            modifier = Modifier.testTag(tag)
        )
        AnimatedVisibility(open) { Column { content() } }
    }
}

/** Tên một lựa chọn, câu giải thích và các nút chọn xuống dòng được. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceRow(
    title: String, subtitle: String?, options: List<Pair<T, String>>, selected: T, changed: Boolean = false, onSelect: (T) -> Unit
) {
    SettingRow(title, subtitle, changed = changed)
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) -> ChoiceChip(label, value == selected, { onSelect(value) }) }
    }
}

@Composable
internal fun NoteText(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = LocalLumina.current.ink2,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
    )
}

/** Hỏi lại trước khi xóa. Chỉ dùng trong app. */
@Composable
internal fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy", color = LocalLumina.current.ink) } }
    )
}
