package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun TextCorrectionDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

    ScrollScreen {
        SettingsTile {
            SwitchRow("Hiện gợi ý", "Từ gợi ý và tính nhanh, ví dụ 125*4= ra 500", settings.autoSpellCheck, { on ->
                viewModel.updateSettings { it.copy(autoSpellCheck = on) }
            })
            ChoiceRow(
                "Mức tự sửa",
                when (prefs.autocorrectLevel) {
                    0 -> "Gõ gì ra nấy"
                    1 -> "Chỉ gợi ý, bạn chạm để chọn"
                    2 -> "Tự sửa lỗi rõ ràng, ví dụ khpng thành không"
                    else -> "Tự thêm dấu và sửa lỗi khi bấm cách"
                },
                listOf(0 to "Không tự sửa", 1 to "Chỉ gợi ý", 2 to "Sửa lỗi rõ", 3 to "Thêm dấu"),
                prefs.autocorrectLevel
            ) { level -> viewModel.updateGboardFeaturePrefs { it.copy(autocorrectLevel = level) } }
        }
        SettingsTile {
            SwitchRow("Viết hoa đầu câu", "Tự bật chữ hoa sau dấu chấm và khi xuống dòng", prefs.autoCapitalization, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(autoCapitalization = on) }
            })
            SwitchRow("Hai lần cách thành dấu chấm", "Chạm đúp phím cách để chấm câu", prefs.doubleSpacePeriod, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(doubleSpacePeriod = on) }
            })
            SwitchRow("Gợi ý emoji", "Gõ cà phê thì gợi ý ☕", prefs.emojiSuggestionsEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(emojiSuggestionsEnabled = on) }
            })
        }
        MoreOptions {
            SwitchRow("Ẩn từ tục", "Không gợi ý từ thô tục", prefs.blockOffensiveWords, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(blockOffensiveWords = on) }
            })
            SwitchRow("Tách từ dính", "Gõ camonban thì gợi ý cảm ơn bạn", prefs.splitMissingSpaceEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(splitMissingSpaceEnabled = on) }
            })
            PersonalLearnedWords(viewModel)
        }
    }
}
