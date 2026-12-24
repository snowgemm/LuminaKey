package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.data.LatinKeyboardLayout
import com.example.engine.KeyboardLanguage
import com.example.ui.theme.LiquidGlassCard
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.SettingsSectionId
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LanguagesDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Bộ gõ Tiếng Việt (Chuẩn OpenKey/UniKey)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InputMethodMode.entries.forEach { mode ->
                            FilterChip(
                                selected = inputMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(inputMethod = mode.name) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("settings_input_${mode.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Bỏ dấu kiểu mới (hoà, uý, thuỷ)",
                        subtitle = "Khi tắt sẽ đặt dấu kiểu cũ (hòa, úy, thủy). Khắc phục triệt để lỗi chưa, lưu, được, thuở.",
                        checked = featurePrefs.modernTonePlacement,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(modernTonePlacement = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Language,
                        title = "Tự giữ từ tiếng Anh khi gõ Telex",
                        subtitle = "Tự khôi phục water, word, window, google, firefox, pass, good, text, fix… ngay khi gõ",
                        checked = featurePrefs.autoRestoreEnglish,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoRestoreEnglish = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Cho phép sửa lại dấu khi quay lại từ đã gõ",
                        subtitle = "Khi chạm hoặc bấm Xóa quay lại cuối từ Tiếng Việt vừa gõ, tự nối lại để thêm/đổi dấu mượt mà",
                        checked = featurePrefs.recomposeOnCursorReturn,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(recomposeOnCursorReturn = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hiện gạch chân từ đang gõ (Composing Underline)",
                        subtitle = "Tắt mặc định để không bao giờ bị dính gạch trắng hay lặp chữ khi nhắn Zalo / Messenger",
                        checked = featurePrefs.useComposingUnderline,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(useComposingUnderline = checked) }
                        }
                    )

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.TYPING_VI) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại nhóm Bộ gõ về mặc định")
                    }
                }
            }

            // Laban Key Ecosystem Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.Keyboard, "Hệ sinh thái Tiếng Việt (Chuẩn Laban Key)")

                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Telex Nâng Cao (gõ nhanh 2 phím trùng)",
                        subtitle = "cc→ch, gg→gi, kk→kh, nn→ng, qq→qu, pp→ph, tt→th, uu→ư (gõ lần 3 để hoàn tác)",
                        checked = featurePrefs.telexAdvancedEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(telexAdvancedEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Gõ tắt phụ âm đầu & cuối",
                        subtitle = "Phụ âm đầu f→ph, j→gi, w→qu; phụ âm cuối g→ng, h→nh, k→ch",
                        checked = featurePrefs.consonantShorthandEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(consonantShorthandEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Thanh dấu nhanh 1 chạm (Laban Accent Bar)",
                        subtitle = "Hiển thị thanh ◌́ ◌̀ ◌̉ ◌̃ ◌̣ ◌̂ ◌̆ ◌̛ đ trên đỉnh bàn phím để bỏ dấu trực tiếp",
                        checked = featurePrefs.labanAccentBarEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(labanAccentBarEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Gợi ý mở rộng viết tắt Việt tự nhiên",
                        subtitle = "Gợi ý ko→không, dc→được, hnay→hôm nay, nt→nhắn tin trên thanh đề xuất",
                        checked = featurePrefs.vietnameseSlangExpandEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(vietnameseSlangExpandEnabled = checked) }
                        }
                    )
                }
            }

            // Latin Keyboard Layout Selector (QWERTY, PC, Dvorak, Colemak, Morse)
            val currentLatinLayout = runCatching { LatinKeyboardLayout.valueOf(featurePrefs.latinLayout) }
                .getOrDefault(LatinKeyboardLayout.QWERTY)
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.Keyboard, "Bố cục bàn phím & Trợ năng Morse")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LatinKeyboardLayout.entries.forEach { layout ->
                            FilterChip(
                                selected = currentLatinLayout == layout,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(latinLayout = layout.name) }
                                },
                                label = { Text(layout.label) },
                                modifier = Modifier.testTag("latin_layout_${layout.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentLatinLayout.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingSwitchRow(
                        icon = Icons.Rounded.Draw,
                        title = "Cử chỉ bút cảm ứng Stylus (^ | ↵ gạch xóa)",
                        subtitle = "Vẽ ^ để chèn, vẽ | để tách/nối từ, vẽ nét xuống-trái để xuống dòng, gạch ngang để xóa",
                        checked = featurePrefs.stylusGestureEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(stylusGestureEnabled = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Thời gian chờ chốt ký tự Mã Morse", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.morseCharTimeoutMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.morseCharTimeoutMs.toFloat().coerceIn(300f, 2500f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(morseCharTimeoutMs = v.roundToInt()) }
                            },
                            valueRange = 300f..2500f
                        )
                    }
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Thời gian chờ tách từ Mã Morse", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.morseWordTimeoutMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.morseWordTimeoutMs.toFloat().coerceIn(600f, 4000f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(morseWordTimeoutMs = v.roundToInt()) }
                            },
                            valueRange = 600f..4000f
                        )
                    }
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Đa ngôn ngữ bàn phím (Nhấn giữ phím Cách để đổi)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Chọn các ngôn ngữ muốn bật. Hỗ trợ đầy đủ Hangul 2-Beolsik (Hàn), Romaji→Kana (Nhật), Pinyin→Hán tự (Trung), ЙЦУКЕН (Nga), Kedmanee (Thái), AZERTY/QWERTZ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    KeyboardLanguage.entries.forEach { lang ->
                        val enabled = lang.code in featurePrefs.enabledLanguages
                        val isActive = lang.code == featurePrefs.activeLanguageCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleEnabledLanguage(lang.code) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = enabled,
                                onCheckedChange = { viewModel.toggleEnabledLanguage(lang.code) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            if (enabled && !isActive) {
                                OutlinedButton(
                                    onClick = { viewModel.setActiveLanguage(lang.code) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Mặc định", style = MaterialTheme.typography.labelSmall)
                                }
                            } else if (isActive) {
                                Text(
                                    text = "Đang dùng",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
