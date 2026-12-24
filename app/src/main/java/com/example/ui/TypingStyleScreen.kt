package com.example.ui

import com.example.ui.options.saver
import com.example.ui.options.OptionTiles
import com.example.ui.options.OptionCatalog
import com.example.ui.options.Choices
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.engine.KeyboardLanguage
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.ui.components.LuminaCard
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun TypingStyleScreen(viewModel: LuminaViewModel, focus: String?, onOpenLanguages: () -> Unit) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val methods = InputMethodMode.entries

    ScrollScreen {
        LuminaCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
            SegmentedControl(
                options = methods.map { it.label },
                selectedIndex = methods.indexOf(InputMethodMode.fromRaw(settings.inputMethod)),
                onSelect = { index -> viewModel.updateSettings { it.copy(inputMethod = methods[index].name) } },
                modifier = Modifier.padding(10.dp).testTag("typing_method")
            )
        }
        OptionTiles(OptionCatalog.of(SettingsGroup.TYPING), Choices(settings, prefs), viewModel.saver(), focus, moreTag = "typing_more")
        SettingsTile {
            ValueRow(
                "Ngôn ngữ",
                prefs.enabledLanguages.map { KeyboardLanguage.fromCode(it).shortName() }.distinct().joinToString(", "),
                onOpenLanguages
            )
        }
    }
}

@Composable
internal fun LanguagesScreen(viewModel: LuminaViewModel) {
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    ScrollScreen {
        Text(
            "Giữ phím cách trên bàn phím để đổi qua lại giữa các ngôn ngữ đang bật.",
            style = MaterialTheme.typography.bodyMedium, color = LocalLumina.current.ink2,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        SettingsTile {
            KeyboardLanguage.entries.forEach { language ->
                SwitchRow(
                    language.displayName,
                    if (language.code == prefs.activeLanguageCode) "Đang dùng" else null,
                    language.code in prefs.enabledLanguages,
                    { viewModel.toggleEnabledLanguage(language.code) }
                )
            }
        }
    }
}

private fun KeyboardLanguage.shortName(): String = displayName.substringBefore(" (")
