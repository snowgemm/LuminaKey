package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KeySoundProfile
import com.example.data.LandscapeLayoutMode
import com.example.data.OneHandedMode
import com.example.ui.components.SettingsTile
import com.example.ui.components.SliderRow
import com.example.ui.components.SwitchRow
import com.example.viewmodel.LuminaViewModel
import kotlin.math.roundToInt

@Composable
internal fun PreferencesDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

    ScrollScreen {
        SettingsTile {
            SwitchRow("Hàng số", "Hàng 1 đến 0 nằm trên cùng, tự ẩn khi xoay ngang", settings.showNumberRow, { on ->
                viewModel.updateSettings { it.copy(showNumberRow = on) }
            })
            val height = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
            SliderRow("Chiều cao phím", height, 0.8f..1.3f, "${(height * 100).roundToInt()}%", { v ->
                viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) }
            })
            val font = prefs.keyFontScale.coerceIn(0.85f, 1.3f)
            SliderRow("Cỡ chữ trên phím", font, 0.85f..1.3f, "${(font * 100).roundToInt()}%", { v ->
                viewModel.updateGboardFeaturePrefs { it.copy(keyFontScale = v) }
            })
        }
        SettingsTile {
            SwitchRow("Rung khi gõ", "Rung nhẹ mỗi lần chạm phím", settings.hapticFeedback, { on ->
                viewModel.updateSettings { it.copy(hapticFeedback = on) }
            })
            if (settings.hapticFeedback) {
                val strength = prefs.vibrationStrength.coerceIn(0.1f, 1f)
                SliderRow("Độ mạnh rung", strength, 0.1f..1f, "${(strength * 100).roundToInt()}%", { v ->
                    viewModel.updateGboardFeaturePrefs { it.copy(vibrationStrength = v) }
                })
            }
            SwitchRow("Âm phím", "Tiếng tách nhẹ, im khi máy để im lặng", prefs.keypressSoundEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(keypressSoundEnabled = on) }
            })
            if (prefs.keypressSoundEnabled) {
                val volume = prefs.keypressVolume.coerceIn(0.1f, 1f)
                SliderRow("Âm lượng phím", volume, 0.1f..1f, "${(volume * 100).roundToInt()}%", { v ->
                    viewModel.updateGboardFeaturePrefs { it.copy(keypressVolume = v) }
                })
                ChoiceRow("Loại tiếng", null, KeySoundProfile.entries.map { it.name to it.label }, prefs.keySoundProfile) { name ->
                    viewModel.updateGboardFeaturePrefs { it.copy(keySoundProfile = name) }
                }
            }
        }
        SettingsTile {
            SwitchRow("Gõ lướt", "Lướt qua các chữ để gõ, vuốt trái phím Xóa để xóa nhiều từ", prefs.glideTypingEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.withGlide(on) }
            })
            ChoiceRow(
                "Một tay", "Dồn phím sang một bên cho vừa ngón cái",
                listOf(OneHandedMode.NONE to "Tắt", OneHandedMode.LEFT to "Trái", OneHandedMode.RIGHT to "Phải"),
                OneHandedMode.fromRaw(settings.oneHandedMode)
            ) { viewModel.setOneHandedMode(it) }
            ChoiceRow(
                "Khi xoay ngang", "Phím xếp thế nào lúc cầm máy ngang",
                listOf(
                    LandscapeLayoutMode.CENTERED_COMPACT to "Giữa",
                    LandscapeLayoutMode.SPLIT_THUMB to "Tách đôi",
                    LandscapeLayoutMode.FULL_WIDTH to "Đầy màn"
                ),
                LandscapeLayoutMode.fromRaw(prefs.landscapeLayout)
            ) { mode -> viewModel.updateGboardFeaturePrefs { it.copy(landscapeLayout = mode.name) } }
        }
        MoreOptions {
            SwitchRow("Phóng to phím khi chạm", "Hiện chữ to phía trên ngón tay, tự tắt ở ô mật khẩu", prefs.showKeyPopupPreview, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(showKeyPopupPreview = on) }
            })
            SwitchRow("Ký tự phụ", "Ký hiệu nhỏ ở góc phím, vuốt xuống để gõ", prefs.showSecondaryHints, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(showSecondaryHints = on, flickKeysEnabled = on) }
            })
            val delay = prefs.longPressDelayMs.toFloat().coerceIn(180f, 600f)
            SliderRow("Độ trễ nhấn giữ", delay, 180f..600f, "${delay.roundToInt()} ms", { v ->
                viewModel.updateGboardFeaturePrefs { it.copy(longPressDelayMs = v.roundToInt()) }
            })
            val lift = prefs.bottomLiftDp.coerceIn(0, 56)
            SliderRow("Nâng đáy", lift.toFloat(), 0f..56f, "$lift", { v ->
                viewModel.updateGboardFeaturePrefs { it.copy(bottomLiftDp = v.roundToInt()) }
            })
            SwitchRow("Ẩn phẩy và chấm", "Phím cách dài hơn, đỡ bấm nhầm", prefs.hideCommaPeriod, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(hideCommaPeriod = on) }
            })
            SwitchRow("Phím quả cầu", "Một chạm đổi ngôn ngữ ngay cạnh phím cách", prefs.showGlobeKey, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(showGlobeKey = on) }
            })
        }
    }
}
