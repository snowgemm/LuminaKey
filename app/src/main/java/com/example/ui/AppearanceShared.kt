package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebaseAuthOrNull
import com.example.ui.components.LuminaSheet
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyboardTokens
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel

internal fun KeyboardLook.tokens(dark: Boolean, dynamic: LuminaTokens? = null): LuminaTokens =
    resolveKeyboardTokens(s, p, dark, dynamic)

/** Các màu đã lưu theo tài khoản từ trước. Chỉ hiện khi có. */
@Composable
internal fun AccountThemes(viewModel: LuminaViewModel, look: KeyboardLook, signedIn: Boolean, dark: Boolean, onChange: (KeyboardLook) -> Unit) {
    val state by viewModel.themesState.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMoreThemes.collectAsStateWithLifecycle()
    val presets = (state as? DataUiState.Success)?.data.orEmpty()
    if (!signedIn || presets.isEmpty()) return
    val selected = presets.firstOrNull { look == look.withPreset(it) }
    PageNote("Theo tài khoản", "Màu bạn đã lưu lên tài khoản Google.")
    ThemeTileGrid(presets.map { preset ->
        ThemeTileData(preset.id, preset.name, look.withPreset(preset).tokens(dark), preset == selected) { onChange(look.withPreset(preset)) }
    })
    ButtonLine {
        if (selected != null) SecondaryButton("Xóa ${selected.name}", { viewModel.deleteCustomTheme(selected.id) })
        if (hasMore) SecondaryButton("Xem thêm", viewModel::loadMoreThemes)
    }
}

@Composable
internal fun SaveThemeSheet(onDismiss: () -> Unit, title: String = "Lưu thành giao diện mới", start: String = "", onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(start) }
    LuminaSheet(title, onDismiss) {
        SheetBody {
            PlainField(name, { name = it.take(40) }, "Tên, ví dụ: Xanh đi học", singleLine = true)
            PrimaryButton("Lưu", { onSave(name.trim()) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
    }
}

@Composable
private fun SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content
    )
}
