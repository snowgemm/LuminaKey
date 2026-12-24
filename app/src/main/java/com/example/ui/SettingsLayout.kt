package com.example.ui

import androidx.compose.runtime.Composable
import com.example.ui.components.SettingsTile
import com.example.ui.components.ValueRow
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.rememberChoices
import com.example.ui.options.saver
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun PreferencesDetailSection(viewModel: LuminaViewModel, focus: String?, onOpenEditor: (EditorTab) -> Unit) {
    val now = rememberChoices(viewModel)
    val save = viewModel.saver()
    ScrollScreen {
        SettingsTile {
            ValueRow("Chiều cao, hình phím và chữ", "Mở Chỉnh phím và chữ", { onOpenEditor(EditorTab.KEYS) })
            ValueRow("Rung, âm phím và hiệu ứng chạm", "Mở Chỉnh phím và chữ", { onOpenEditor(EditorTab.TOUCH) })
        }
        OptionTiles(OptionCatalog.of(SettingsGroup.LAYOUT), now, save, focus) { option -> BottomRowEditor(option, now, save) }
    }
}
