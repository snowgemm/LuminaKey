package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.data.ThemeMode
import com.example.ime.KeyFeedback
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.LuminaThemes
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.delay

private const val ONBOARDING_TOTAL_STEPS = 5

/**
 * Luồng thiết lập lần đầu 5 bước nhẹ nhàng, cho người dùng chạm thử bàn phím ngay trước khi lưu:
 * 1. Bật và chọn LuminaKey trong cài đặt hệ thống.
 * 2. Chọn kiểu gõ Telex hoặc VNI, kiểu dấu và xem bàn phím mẫu trực tiếp.
 * 3. Chọn giao diện, cỡ phím và bấm thử độ rung trên tay.
 * 4. Tùy chọn riêng tư và tiện ích (bảng nhớ, ẩn danh, chế độ thi, viết lại và quyền tùy chọn).
 * 5. Gõ thử một câu ngắn rồi vào thẳng màn hình chính.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingFlow(
    viewModel: LuminaViewModel,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalLumina.current
    val reduceMotion = LocalReduceMotion.current
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var micGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.RECORD_AUDIO)) }
    var cameraGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }

    // Trạng thái bản nháp cho các bước chọn nhanh
    var chosenMethod by rememberSaveable {
        mutableStateOf(
            if (settings.inputMethod.equals(InputMethodMode.VNI.name, ignoreCase = true)) InputMethodMode.VNI.name
            else InputMethodMode.TELEX.name
        )
    }
    var chosenModernTone by rememberSaveable { mutableStateOf(prefs.modernTonePlacement) }
    var chosenNumberRow by rememberSaveable { mutableStateOf(settings.showNumberRow) }
    var chosenHeightScale by rememberSaveable { mutableDoubleStateOf(settings.keyboardHeightScale) }
    var chosenPresetId by rememberSaveable { mutableStateOf(settings.selectedPresetId) }
    var chosenHaptic by rememberSaveable { mutableStateOf(settings.hapticFeedback) }
    var chosenSound by rememberSaveable { mutableStateOf(prefs.keypressSoundEnabled) }
    var chosenAutoCorrect by rememberSaveable { mutableIntStateOf(prefs.autocorrectLevel) }
    var chosenClipboardHistory by rememberSaveable { mutableStateOf(prefs.clipboardHistoryEnabled) }
    var chosenAutoIncognito by rememberSaveable { mutableStateOf(prefs.autoIncognitoPrivateBrowser) }
    var chosenExamAutoDetect by rememberSaveable { mutableStateOf(prefs.examAutoDetectEnabled) }
    var chosenWritingAssist by rememberSaveable { mutableStateOf(prefs.writingAssistEnabled) }
    var sampleTrialText by rememberSaveable { mutableStateOf("") }

    val previewFeedback = remember(context) { KeyFeedback(context.applicationContext) }
    DisposableEffect(previewFeedback) {
        previewFeedback.start()
        onDispose { previewFeedback.stop() }
    }

    val previewSettings = remember(
        settings, chosenMethod, chosenNumberRow, chosenHeightScale, chosenPresetId, chosenHaptic
    ) {
        settings.copy(
            inputMethod = chosenMethod,
            themeMode = ThemeMode.PRESET.name,
            selectedPresetId = chosenPresetId,
            showNumberRow = chosenNumberRow,
            keyboardHeightScale = chosenHeightScale,
            hapticFeedback = chosenHaptic
        )
    }
    val previewPrefs = remember(
        prefs, chosenModernTone, chosenAutoCorrect, chosenSound,
        chosenClipboardHistory, chosenAutoIncognito, chosenExamAutoDetect, chosenWritingAssist
    ) {
        prefs.copy(
            modernTonePlacement = chosenModernTone,
            autocorrectLevel = chosenAutoCorrect,
            keypressSoundEnabled = chosenSound,
            clipboardHistoryEnabled = chosenClipboardHistory,
            autoIncognitoPrivateBrowser = chosenAutoIncognito,
            examAutoDetectEnabled = chosenExamAutoDetect,
            writingAssistEnabled = chosenWritingAssist
        )
    }

    val presetChoices = remember { LuminaThemes.all.take(6) }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        micGranted = result[Manifest.permission.RECORD_AUDIO] == true || hasPermission(context, Manifest.permission.RECORD_AUDIO)
        cameraGranted = result[Manifest.permission.CAMERA] == true || hasPermission(context, Manifest.permission.CAMERA)
    }

    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        if (focused) {
            micGranted = hasPermission(context, Manifest.permission.RECORD_AUDIO)
            cameraGranted = hasPermission(context, Manifest.permission.CAMERA)
            viewModel.refreshImeStatus(context)
            delay(450L)
            viewModel.refreshImeStatus(context)
        }
    }

    val imeReady = imeStatus.isEnabledInSystem && imeStatus.isSelectedDefault
    var autoPickerShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step != 0) autoPickerShown = false
    }
    LaunchedEffect(step, focused, imeStatus.isEnabledInSystem, imeStatus.isSelectedDefault) {
        if (step == 0 && focused && imeStatus.isEnabledInSystem && !imeStatus.isSelectedDefault && !autoPickerShown) {
            autoPickerShown = true
            delay(220L)
            runCatching {
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)
                    ?.showInputMethodPicker()
            }
        }
    }

    fun applyChoices() {
        viewModel.updateSettings {
            it.copy(
                inputMethod = chosenMethod,
                themeMode = ThemeMode.PRESET.name,
                selectedPresetId = chosenPresetId,
                showNumberRow = chosenNumberRow,
                keyboardHeightScale = chosenHeightScale,
                hapticFeedback = chosenHaptic
            )
        }
        viewModel.updateGboardFeaturePrefs {
            it.copy(
                modernTonePlacement = chosenModernTone,
                autocorrectLevel = chosenAutoCorrect,
                keypressSoundEnabled = chosenSound,
                clipboardHistoryEnabled = chosenClipboardHistory,
                autoIncognitoPrivateBrowser = chosenAutoIncognito,
                examAutoDetectEnabled = chosenExamAutoDetect,
                writingAssistEnabled = chosenWritingAssist
            )
        }
    }

    fun finishOnboarding(saveUserChoices: Boolean) {
        if (saveUserChoices) applyChoices()
        if (imeReady) SetupState.markDone(context)
        SetupState.markOnboardingDone(context)
        onCompleted()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bed)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("onboarding_flow_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Thanh tiến trình 5 bước
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(ONBOARDING_TOTAL_STEPS) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (idx <= step) MaterialTheme.colorScheme.primary else tokens.hairline)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bước ${step + 1} / $ONBOARDING_TOTAL_STEPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = { finishOnboarding(saveUserChoices = false) },
                    modifier = Modifier.testTag("onboarding_skip_to_app")
                ) {
                    Text("Bỏ qua", color = tokens.ink2)
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { LuminaMotion.sharedAxisX(forward = targetState >= initialState, reduce = reduceMotion) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboarding_step_transition"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                text = "Bật bàn phím LuminaKey",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Bật LuminaKey trong cài đặt máy rồi chọn làm bàn phím mặc định để dùng ở mọi ứng dụng nhắn tin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            SetupSteps(status = imeStatus, modifier = Modifier.padding(horizontal = 0.dp))
                            if (imeReady) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Đã sẵn sàng",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "LuminaKey đã sẵn sàng. Bấm Tiếp tục để chỉnh kiểu gõ quen tay.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.ink
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "Chọn kiểu gõ quen tay",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Bấm thử trực tiếp trên bàn phím mẫu bên dưới để xem bố cục và hàng phím số.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            QuestionCard("Kiểu gõ tiếng Việt và cách đặt dấu") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Telex", chosenMethod == InputMethodMode.TELEX.name, { chosenMethod = InputMethodMode.TELEX.name })
                                    ChoiceChip("VNI", chosenMethod == InputMethodMode.VNI.name, { chosenMethod = InputMethodMode.VNI.name })
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Dấu mới (hoà)", chosenModernTone, { chosenModernTone = true })
                                    ChoiceChip("Dấu cũ (hòa)", !chosenModernTone, { chosenModernTone = false })
                                }
                            }
                            QuestionCard("Hàng số và tự sửa lỗi") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Hiện hàng số 1–0", chosenNumberRow, { chosenNumberRow = true })
                                    ChoiceChip("Ẩn hàng số", !chosenNumberRow, { chosenNumberRow = false })
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Không tự sửa", chosenAutoCorrect == 0, { chosenAutoCorrect = 0 })
                                    ChoiceChip("Chỉ gợi ý", chosenAutoCorrect == 1, { chosenAutoCorrect = 1 })
                                    ChoiceChip("Sửa lỗi rõ", chosenAutoCorrect >= 2, { chosenAutoCorrect = 2 })
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, tokens.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .testTag("onboarding_live_keyboard_preview")
                            ) {
                                KeyboardPreview(
                                    settings = previewSettings,
                                    prefs = previewPrefs,
                                    bottomInset = 4.dp,
                                    live = true
                                )
                            }
                        }

                        2 -> {
                            Text(
                                text = "Giao diện và cảm giác bấm",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Chọn màu nền, chiều cao phím và bấm thử độ rung trên tay bạn.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            QuestionCard("Màu bàn phím") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    presetChoices.forEach { preset ->
                                        ChoiceChip(
                                            text = preset.name,
                                            selected = chosenPresetId == preset.id,
                                            onClick = { chosenPresetId = preset.id }
                                        )
                                    }
                                }
                            }
                            QuestionCard("Chiều cao phím và phản hồi chạm") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Gọn", chosenHeightScale <= 0.92, { chosenHeightScale = 0.88 })
                                    ChoiceChip("Vừa", chosenHeightScale in 0.93..1.07, { chosenHeightScale = 1.0 })
                                    ChoiceChip("Lớn", chosenHeightScale >= 1.08, { chosenHeightScale = 1.14 })
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Rung khi gõ", chosenHaptic, { chosenHaptic = !chosenHaptic })
                                    ChoiceChip("Tiếng phím", chosenSound, { chosenSound = !chosenSound })
                                }
                                SecondaryButton(
                                    text = "Chạm thử độ rung và âm thanh",
                                    onClick = {
                                        previewFeedback.vibrate(chosenHaptic, previewPrefs, isLightTick = false)
                                        if (chosenSound) previewFeedback.playSound(previewPrefs)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_test_haptic")
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, tokens.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                            ) {
                                KeyboardPreview(
                                    settings = previewSettings,
                                    prefs = previewPrefs,
                                    bottomInset = 4.dp,
                                    live = true
                                )
                            }
                        }

                        3 -> {
                            Text(
                                text = "Riêng tư và tiện ích đi kèm",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Bật những mục bạn cần. Quyền micro và máy ảnh chỉ dùng khi bạn tự bấm nút nói hoặc quét chữ.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            QuestionCard("Tùy chọn riêng tư và hỗ trợ") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChoiceChip("Lưu bảng nhớ tạm", chosenClipboardHistory, { chosenClipboardHistory = !chosenClipboardHistory })
                                    ChoiceChip("Tự ẩn danh ở ô riêng tư", chosenAutoIncognito, { chosenAutoIncognito = !chosenAutoIncognito })
                                    ChoiceChip("Tự bật chế độ thi", chosenExamAutoDetect, { chosenExamAutoDetect = !chosenExamAutoDetect })
                                    ChoiceChip("Dịch và viết lại", chosenWritingAssist, { chosenWritingAssist = !chosenWritingAssist })
                                }
                            }
                            PermissionStatusCard(
                                icon = Icons.Outlined.Mic,
                                title = "Micro cho nhập giọng nói",
                                subtitle = "Nói tiếng Việt hoặc tiếng Anh trực tiếp trên bàn phím",
                                granted = micGranted
                            )
                            PermissionStatusCard(
                                icon = Icons.Outlined.CameraAlt,
                                title = "Máy ảnh cho quét chữ",
                                subtitle = "Chụp văn bản hoặc số tài khoản để chèn nhanh",
                                granted = cameraGranted
                            )
                            if (!micGranted || !cameraGranted) {
                                SecondaryButton(
                                    text = "Cấp quyền micro và máy ảnh",
                                    onClick = {
                                        multiPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.RECORD_AUDIO,
                                                Manifest.permission.CAMERA
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_grant_permissions")
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "Gõ thử một câu ngắn",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Chạm vào ô bên dưới để mở bàn phím LuminaKey và gõ thử. Khi thấy vừa tay, bấm Bắt đầu dùng.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            OutlinedTextField(
                                value = sampleTrialText,
                                onValueChange = { sampleTrialText = it },
                                label = { Text("Gõ thử tại đây") },
                                placeholder = { Text("Ví dụ: Hôm nay trời đẹp quá") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_trial_input")
                            )
                            QuestionCard("Tóm tắt lựa chọn của bạn") {
                                Text(
                                    text = "Kiểu gõ: $chosenMethod, ${if (chosenModernTone) "dấu mới" else "dấu cũ"}, ${if (chosenNumberRow) "có hàng số" else "ẩn hàng số"}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.ink
                                )
                                Text(
                                    text = "Phản hồi: ${if (chosenHaptic) "bật rung khi gõ" else "tắt rung"}, ${if (chosenSound) "bật tiếng phím" else "tắt tiếng phím"}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.ink2
                                )
                            }
                            if (!imeReady) {
                                SetupSteps(status = imeStatus, modifier = Modifier.padding(horizontal = 0.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Thanh nút điều hướng đáy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    SecondaryButton(
                        text = "Quay lại",
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("onboarding_back_button")
                    )
                }
                when (step) {
                    0 -> PrimaryButton(
                        text = if (imeReady) "Tiếp tục" else "Tiếp tục chỉnh kiểu gõ",
                        onClick = { step = 1 },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_1")
                    )
                    1 -> PrimaryButton(
                        text = "Tiếp tục",
                        onClick = { step = 2 },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_2")
                    )
                    2 -> PrimaryButton(
                        text = "Tiếp tục",
                        onClick = { step = 3 },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_3")
                    )
                    3 -> PrimaryButton(
                        text = "Lưu và gõ thử",
                        onClick = {
                            applyChoices()
                            step = 4
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_4")
                    )
                    else -> PrimaryButton(
                        text = "Bắt đầu dùng",
                        onClick = { finishOnboarding(saveUserChoices = true) },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_finish_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean
) {
    val tokens = LocalLumina.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.key,
        border = BorderStroke(1.dp, if (granted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else tokens.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else tokens.ink2,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.ink, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Đã cấp",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun QuestionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalLumina.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.key,
        border = BorderStroke(1.dp, tokens.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tokens.ink)
            content()
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
