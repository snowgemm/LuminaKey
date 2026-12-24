package com.example.ui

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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KeyFontStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeySoundProfile
import com.example.data.OneHandedMode
import com.example.ui.theme.LiquidGlassCard
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.SettingsSectionId
import kotlin.math.roundToInt

@Composable
internal fun PreferencesDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Bố cục và phản hồi", style = MaterialTheme.typography.titleMedium)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hàng phím số riêng",
                        subtitle = "Hiện hàng số 1–0 trên cùng. Nhấn giữ số vẫn có ½, ², °, ∞",
                        checked = settings.showNumberRow,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(showNumberRow = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Ký tự phụ và phóng to phím",
                        subtitle = "Hiện ký hiệu nhỏ ở góc phím và phóng to phím khi chạm",
                        checked = featurePrefs.showKeyPopupPreview,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(showKeyPopupPreview = checked, showSecondaryHints = checked)
                            }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Rung khi gõ",
                        subtitle = "Rung nhẹ khi chạm phím, trượt phím Cách hay nhấn giữ",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(hapticFeedback = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = "Âm thanh khi gõ",
                        subtitle = "Phát tiếng tách nhẹ khi chạm phím",
                        checked = featurePrefs.keypressSoundEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(keypressSoundEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Mic,
                        title = "Nút micro trên thanh công cụ",
                        subtitle = "Hỗ trợ đọc dấu câu và lệnh như 'dấu chấm', 'xuống dòng', 'xóa'",
                        checked = featurePrefs.voiceButtonEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Phím nổi",
                        subtitle = "Kéo phím đi khắp màn hình, không đẩy chữ lên. Thả xuống đáy để gắn lại",
                        checked = featurePrefs.floatingKeyboardMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(floatingKeyboardMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.VerticalSplit,
                        title = "Tách đôi bàn phím",
                        subtitle = "Chia phím sang hai bên cho dễ gõ trên màn hình lớn hoặc máy gập",
                        checked = featurePrefs.splitKeyboardMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(splitKeyboardMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Gõ lướt và vuốt xóa",
                        subtitle = "Lướt chữ để gõ, vuốt phím Cách dời con trỏ, vuốt trái phím Xóa để xóa nhiều từ",
                        checked = featurePrefs.glideTypingEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(
                                    glideTypingEnabled = checked,
                                    gestureDeleteEnabled = checked,
                                    spacebarCursorEnabled = checked
                                )
                            }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Tự hiện hàng số ở ô mật khẩu",
                        subtitle = "Tự hiện hàng số 1–0 ở ô mật khẩu kể cả khi bạn đang tắt hàng số",
                        checked = featurePrefs.dynamicPasswordNumberRow,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(dynamicPasswordNumberRow = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Vuốt xuống để gõ ký hiệu",
                        subtitle = "Vuốt nhẹ phím chữ xuống để gõ nhanh số hoặc ký hiệu góc phím",
                        checked = featurePrefs.flickKeysEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(flickKeysEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Ẩn dấu phẩy, chấm cạnh phím Cách",
                        subtitle = "Làm phím Cách dài hơn để đỡ bấm nhầm",
                        checked = featurePrefs.hideCommaPeriod,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(hideCommaPeriod = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Language,
                        title = "Hiện phím quả cầu đổi ngôn ngữ",
                        subtitle = "Chạm để đổi nhanh ngôn ngữ ngay cạnh phím Cách",
                        checked = featurePrefs.showGlobeKey,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(showGlobeKey = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Hàng emoji trong bảng ký hiệu",
                        subtitle = "Hiện hàng emoji vừa dùng ở đầu bảng số và ký hiệu",
                        checked = featurePrefs.showEmojisInSymbols,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(showEmojisInSymbols = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chiều cao bàn phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${(settings.keyboardHeightScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f),
                            onValueChange = { v -> viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) } },
                            valueRange = 0.8f..1.3f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cỡ chữ trên phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${(featurePrefs.keyFontScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f),
                            onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyFontScale = v) } },
                            valueRange = 0.85f..1.30f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nâng đáy bàn phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${featurePrefs.bottomLiftDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.bottomLiftDp.toFloat().coerceIn(0f, 56f),
                            onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(bottomLiftDp = v.roundToInt()) } },
                            valueRange = 0f..56f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Thời gian nhấn giữ phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${featurePrefs.longPressDelayMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.longPressDelayMs.toFloat().coerceIn(180f, 600f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(longPressDelayMs = v.roundToInt()) }
                            },
                            valueRange = 180f..600f
                        )
                    }

                    if (settings.hapticFeedback) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Độ mạnh khi rung", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(featurePrefs.vibrationStrength * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.vibrationStrength.coerceIn(0.1f, 1.0f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(vibrationStrength = v) }
                                },
                                valueRange = 0.1f..1.0f
                            )
                        }
                    }

                    if (featurePrefs.keypressSoundEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Âm lượng gõ phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(featurePrefs.keypressVolume * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.keypressVolume.coerceIn(0.1f, 1.0f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(keypressVolume = v) }
                                },
                                valueRange = 0.1f..1.0f
                            )
                            val currentSoundProfile = runCatching { KeySoundProfile.valueOf(featurePrefs.keySoundProfile) }
                                .getOrDefault(KeySoundProfile.SYSTEM)
                            Text("Kiểu âm thanh phím", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeySoundProfile.entries.forEach { profile ->
                                    FilterChip(
                                        selected = currentSoundProfile == profile,
                                        onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keySoundProfile = profile.name) } },
                                        label = { Text(profile.label) }
                                    )
                                }
                            }
                        }
                    }

                    val currentShape = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hình dạng phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyShapeStyle.entries.forEach { shape ->
                                FilterChip(
                                    selected = currentShape == shape,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyShapeStyle = shape.name) } },
                                    label = { Text(shape.label) },
                                    modifier = Modifier.testTag("key_shape_${shape.name.lowercase()}")
                                )
                            }
                        }
                    }

                    val currentFont = KeyFontStyle.fromRaw(featurePrefs.keyFontStyle)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kiểu chữ trên phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyFontStyle.entries.forEach { font ->
                                FilterChip(
                                    selected = currentFont == font,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyFontStyle = font.name) } },
                                    label = { Text(font.label) },
                                    modifier = Modifier.testTag("key_font_${font.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text("Gõ nhanh và nâng cao", style = MaterialTheme.typography.titleSmall)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Chống kẹt phím khi gõ nhanh 2 ngón (Key Rollover)",
                        subtitle = "Chốt ngay phím ngón đầu khi ngón sau chạm xuống, đỡ mất chữ",
                        checked = featurePrefs.keyRolloverEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(keyRolloverEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Kéo-chọn nhanh Chording (Shift & ?123)",
                        subtitle = "Giữ Shift hoặc ?123 rồi kéo sang phím khác và thả tay để tự quay về chữ thường",
                        checked = featurePrefs.chordingEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(chordingEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Giữ phím Xóa để xóa nhanh",
                        subtitle = "Giữ phím Xóa để xóa từng chữ, giữ lâu hơn sẽ tự xóa từng từ",
                        checked = featurePrefs.progressiveBackspaceEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(progressiveBackspaceEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Tự bật phím nổi khi xoay ngang",
                        subtitle = "Tự bật phím nổi lúc xoay ngang để khỏi che tin nhắn hay tài liệu",
                        checked = featurePrefs.autoFloatOnLandscape,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoFloatOnLandscape = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hàng phím cho lập trình viên",
                        subtitle = "Tự hiện phím Tab, Esc, mũi tên và ngoặc {} [] | ~ khi mở app code hay terminal",
                        checked = featurePrefs.perAppProgrammerRowEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(perAppProgrammerRowEnabled = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Vùng lọc chạm nhầm mép cong (Palm Rejection)", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.edgePalmRejectionDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.edgePalmRejectionDp.toFloat().coerceIn(0f, 16f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(edgePalmRejectionDp = v.roundToInt()) }
                            },
                            valueRange = 0f..16f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Độ nhạy khi vuốt phím Cách", style = MaterialTheme.typography.bodyMedium)
                            Text("${(featurePrefs.spacebarSensitivity * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.spacebarSensitivity.coerceIn(0.5f, 2.0f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(spacebarSensitivity = v) }
                            },
                            valueRange = 0.5f..2.0f
                        )
                    }

                    if (settings.hapticFeedback) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Độ dài nhịp rung", style = MaterialTheme.typography.bodyMedium)
                                Text("${featurePrefs.vibrationDurationMs} ms", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.vibrationDurationMs.toFloat().coerceIn(5f, 40f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(vibrationDurationMs = v.roundToInt()) }
                                },
                                valueRange = 5f..40f
                            )
                        }
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Khoảng cách khi tách đôi", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.splitGapDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.splitGapDp.toFloat().coerceIn(24f, 110f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(splitGapDp = v.roundToInt()) }
                            },
                            valueRange = 24f..110f
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chế độ gõ một tay", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OneHandedMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = oneHanded == mode,
                                    onClick = { viewModel.setOneHandedMode(mode) },
                                    label = { Text(mode.displayLabel) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.HAPTIC_GESTURE) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại mục bố cục và phản hồi")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
