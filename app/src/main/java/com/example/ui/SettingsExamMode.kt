package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ime.ExamSafeGuard
import com.example.ui.components.ChoiceChip
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.viewmodel.LuminaViewModel

/** Thiết lập riêng cho Chế độ thi an toàn (không dùng quyền nhạy cảm). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExamSafeModeSettingsSection(viewModel: LuminaViewModel) {
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val customPackages = ExamSafeGuard.parseCustomExamPackages(prefs.examCustomPackages)
    var packageInput by rememberSaveable { mutableStateOf("") }
    val normalizedInput = ExamSafeGuard.parseCustomExamPackages(packageInput).firstOrNull()

    SettingsTile {
        SettingRow(
            title = "Chế độ thi an toàn",
            subtitle = "Giữ nguyên màn hình làm bài, khóa dán, dịch, viết lại và các cửa sổ dễ gây thoát phòng thi"
        )
        SwitchRow(
            title = "Tự bật khi mở ứng dụng thi",
            subtitle = "Hỗ trợ sẵn ${ExamSafeGuard.supportedPlatformsSummary}",
            checked = prefs.examAutoDetectEnabled,
            onCheckedChange = { enabled ->
                viewModel.updateGboardFeaturePrefs { it.copy(examAutoDetectEnabled = enabled) }
            }
        )
        SwitchRow(
            title = "Khóa nhập giọng nói khi thi",
            subtitle = "Ẩn nút micro và chặn ghi âm trong lúc làm bài",
            checked = prefs.examBlockVoiceEnabled,
            onCheckedChange = { enabled ->
                viewModel.updateGboardFeaturePrefs { it.copy(examBlockVoiceEnabled = enabled) }
            }
        )
        SwitchRow(
            title = "Ẩn gợi ý và tự sửa khi thi",
            subtitle = "Tắt gợi ý từ, đoán từ và tự sửa lỗi để tự kiểm tra chính tả",
            checked = prefs.examHideSuggestionsEnabled,
            onCheckedChange = { enabled ->
                viewModel.updateGboardFeaturePrefs { it.copy(examHideSuggestionsEnabled = enabled) }
            }
        )
        SwitchRow(
            title = "Hiện đồng hồ đếm giờ thi",
            subtitle = "Hiển thị thời gian đã làm bài ngay trên thanh bàn phím",
            checked = prefs.examShowTimerEnabled,
            onCheckedChange = { enabled ->
                viewModel.updateGboardFeaturePrefs { it.copy(examShowTimerEnabled = enabled) }
            }
        )
        SettingRow(
            title = "Ứng dụng thi tự thêm",
            subtitle = if (customPackages.isEmpty()) {
                "Nhập mã gói ứng dụng thi của trường bạn, ví dụ vn.truonghoc.thi"
            } else {
                "Đã thêm ${customPackages.size} ứng dụng, chạm vào mã gói để gỡ"
            }
        )
        PlainField(
            value = packageInput,
            onValueChange = { packageInput = it.take(120) },
            placeholder = "Ví dụ: vn.truonghoc.thi",
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 4.dp)
                .testTag("exam_custom_package_input"),
            singleLine = true
        )
        if (normalizedInput != null && normalizedInput !in customPackages) {
            SecondaryButton(
                text = "Thêm $normalizedInput",
                onClick = {
                    val updated = (customPackages + normalizedInput).distinct().take(20).joinToString(",")
                    viewModel.updateGboardFeaturePrefs { it.copy(examCustomPackages = updated) }
                    packageInput = ""
                },
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .testTag("exam_add_custom_package_button")
            )
        }
        if (customPackages.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                customPackages.forEach { pkg ->
                    ChoiceChip(
                        text = pkg,
                        selected = false,
                        onClick = {
                            val updated = customPackages.filterNot { it == pkg }.joinToString(",")
                            viewModel.updateGboardFeaturePrefs { it.copy(examCustomPackages = updated) }
                        }
                    )
                }
            }
        }
    }
}
