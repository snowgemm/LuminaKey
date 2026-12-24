package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.data.LatinKeyboardLayout
import com.example.engine.KeyboardLanguage
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SettingRow
import com.example.ui.components.SwitchRow
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun TypingStyleScreen(viewModel: LuminaViewModel, onOpenLanguages: () -> Unit) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    var showMore by rememberSaveable { mutableStateOf(false) }
    val methods = InputMethodMode.entries

    ScrollScreen {
        SegmentedControl(
            options = methods.map { it.label },
            selectedIndex = methods.indexOf(InputMethodMode.fromRaw(settings.inputMethod)),
            onSelect = { index -> viewModel.updateSettings { it.copy(inputMethod = methods[index].name) } },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp).testTag("typing_method")
        )
        SwitchRow("Bỏ dấu kiểu mới", "hoà, thuý thay vì hòa, thúy", prefs.modernTonePlacement, { on ->
            viewModel.updateGboardFeaturePrefs { it.copy(modernTonePlacement = on) }
        })
        SwitchRow("Giữ nguyên từ tiếng Anh", "Gõ google, windows không bị biến dấu", prefs.autoRestoreEnglish, { on ->
            viewModel.updateGboardFeaturePrefs { it.copy(autoRestoreEnglish = on) }
        })
        SwitchRow("Sửa dấu từ đã gõ", "Đưa con trỏ về cuối từ rồi gõ thêm dấu", prefs.recomposeOnCursorReturn, { on ->
            viewModel.updateGboardFeaturePrefs { it.copy(recomposeOnCursorReturn = on) }
        })
        SwitchRow("Hiểu từ viết tắt", "Gợi ý ko thành không, dc thành được", prefs.vietnameseSlangExpandEnabled, { on ->
            viewModel.updateGboardFeaturePrefs { it.copy(vietnameseSlangExpandEnabled = on) }
        })
        ValueRow(
            "Ngôn ngữ",
            prefs.enabledLanguages.map { KeyboardLanguage.fromCode(it).shortName() }.distinct().joinToString(", "),
            onOpenLanguages
        )
        ValueRow(
            "Tùy chọn khác", null, { showMore = !showMore },
            trailingIcon = if (showMore) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            quiet = true,
            modifier = Modifier.testTag("typing_more")
        )
        AnimatedVisibility(showMore) {
            Column {
                SwitchRow("Telex nhanh", "cc thành ch, nn thành ng, tt thành th", prefs.telexAdvancedEnabled, { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(telexAdvancedEnabled = on) }
                })
                SwitchRow("Gõ tắt phụ âm", "f thành ph, j thành gi, w thành qu", prefs.consonantShorthandEnabled, { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(consonantShorthandEnabled = on) }
                })
                SwitchRow("Thanh dấu", "Thêm hàng nút sắc, huyền, hỏi, ngã, nặng trên bàn phím", prefs.labanAccentBarEnabled, { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(labanAccentBarEnabled = on) }
                })
                SwitchRow("Gạch chân từ đang gõ", "Từ chưa gõ xong có gạch chân", prefs.useComposingUnderline, { on ->
                    viewModel.updateGboardFeaturePrefs { it.copy(useComposingUnderline = on) }
                })
                val layouts = listOf(LatinKeyboardLayout.QWERTY, LatinKeyboardLayout.DVORAK, LatinKeyboardLayout.COLEMAK)
                SettingRow("Bố cục chữ cái", "QWERTY là kiểu quen thuộc nhất")
                SegmentedControl(
                    options = layouts.map { it.label },
                    selectedIndex = layouts.indexOfFirst { it.name == prefs.latinLayout },
                    onSelect = { index -> viewModel.updateGboardFeaturePrefs { it.copy(latinLayout = layouts[index].name) } },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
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

private fun KeyboardLanguage.shortName(): String = displayName.substringBefore(" (")
