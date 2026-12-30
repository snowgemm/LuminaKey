package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.delay

/**
 * Luồng thiết lập lần đầu 3 bước toàn màn hình trước khi vào ứng dụng chính:
 * 1. Xin các quyền cần thiết (Micro, Máy ảnh OCR, Cài cập nhật trực tiếp).
 * 2. Hỏi nhanh 4 thói quen gõ (Telex/VNI + kiểu dấu, hàng số + cỡ phím, sửa lỗi, rung/âm).
 * 3. Bật & chọn LuminaKey làm bàn phím mặc định.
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
    var installGranted by remember { mutableStateOf(canInstallPackagesCompat(context)) }

    // Trạng thái câu hỏi Bước 2
    var chosenMethod by rememberSaveable {
        mutableStateOf(
            if (settings.inputMethod.equals(InputMethodMode.VNI.name, ignoreCase = true)) InputMethodMode.VNI.name
            else InputMethodMode.TELEX.name
        )
    }
    var chosenModernTone by rememberSaveable { mutableStateOf(prefs.modernTonePlacement) }
    var chosenNumberRow by rememberSaveable { mutableStateOf(settings.showNumberRow) }
    var chosenHeightScale by rememberSaveable { mutableDoubleStateOf(settings.keyboardHeightScale) }
    var chosenAutoCorrect by rememberSaveable { mutableIntStateOf(prefs.autocorrectLevel) }
    var chosenHaptic by rememberSaveable { mutableStateOf(settings.hapticFeedback) }
    var chosenSound by rememberSaveable { mutableStateOf(prefs.keypressSoundEnabled) }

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
            installGranted = canInstallPackagesCompat(context)
            viewModel.refreshImeStatus(context)
            delay(450L)
            viewModel.refreshImeStatus(context)
        }
    }

    val imeReady = imeStatus.isEnabledInSystem && imeStatus.isSelectedDefault
    var autoPickerShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(step) {
        if (step != 2) autoPickerShown = false
    }
    LaunchedEffect(step, focused, imeStatus.isEnabledInSystem, imeStatus.isSelectedDefault) {
        if (step == 2 && focused && imeStatus.isEnabledInSystem && !imeStatus.isSelectedDefault && !autoPickerShown) {
            autoPickerShown = true
            delay(220L)
            runCatching {
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)
                    ?.showInputMethodPicker()
            }
        }
    }
    LaunchedEffect(step, imeReady) {
        if (step == 2 && imeReady) {
            SetupState.markDone(context)
            SetupState.markOnboardingDone(context)
            onCompleted()
        }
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
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Thanh tiến trình 3 bước
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (idx <= step) MaterialTheme.colorScheme.primary else tokens.hairline)
                    )
                }
            }

            Text(
                text = "Bước ${step + 1} / 3",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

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
                                text = "Chào mừng đến với LuminaKey",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Cấp nhanh các quyền cần thiết để dùng giọng nói, quét chữ máy ảnh và cập nhật bản mới ngay trong ứng dụng.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )
                            PermissionStatusCard(
                                icon = Icons.Outlined.Mic,
                                title = "Micro (Nhập liệu giọng nói)",
                                subtitle = "Nói tiếng Việt hoặc tiếng Anh trực tiếp trên bàn phím",
                                granted = micGranted
                            )
                            PermissionStatusCard(
                                icon = Icons.Outlined.CameraAlt,
                                title = "Máy ảnh (Quét chữ OCR)",
                                subtitle = "Chụp văn bản, số tài khoản hoặc mã để chèn nhanh",
                                granted = cameraGranted
                            )
                            PermissionStatusCard(
                                icon = Icons.Outlined.SystemUpdate,
                                title = "Cài bản cập nhật trực tiếp",
                                subtitle = "Cài ngay bản LuminaKey mới khi có cập nhật (tùy chọn)",
                                granted = installGranted,
                                actionLabel = if (installGranted) null else "Mở quyền",
                                onAction = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                    Uri.parse("package:${context.packageName}")
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                }
                            )
                            if (!micGranted || !cameraGranted) {
                                SecondaryButton(
                                    text = "Cấp quyền Micro và Máy ảnh",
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

                        1 -> {
                            Text(
                                text = "Thiết lập thói quen gõ của bạn",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            Text(
                                text = "Chọn nhanh vài tùy chọn quen thuộc. Bạn luôn có thể đổi lại sau trong Cài đặt.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.ink2
                            )

                            QuestionCard("1. Kiểu gõ tiếng Việt và vị trí dấu") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Telex", chosenMethod == InputMethodMode.TELEX.name, { chosenMethod = InputMethodMode.TELEX.name })
                                    ChoiceChip("VNI", chosenMethod == InputMethodMode.VNI.name, { chosenMethod = InputMethodMode.VNI.name })
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Dấu mới (hoà)", chosenModernTone, { chosenModernTone = true })
                                    ChoiceChip("Dấu cũ (hòa)", !chosenModernTone, { chosenModernTone = false })
                                }
                            }

                            QuestionCard("2. Hàng phím số và chiều cao bàn phím") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Hiện hàng số 1–0", chosenNumberRow, { chosenNumberRow = true })
                                    ChoiceChip("Ẩn hàng số", !chosenNumberRow, { chosenNumberRow = false })
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Gọn", chosenHeightScale <= 0.92, { chosenHeightScale = 0.88 })
                                    ChoiceChip("Vừa", chosenHeightScale in 0.93..1.07, { chosenHeightScale = 1.0 })
                                    ChoiceChip("Lớn", chosenHeightScale >= 1.08, { chosenHeightScale = 1.14 })
                                }
                            }

                            QuestionCard("3. Mức sửa lỗi chính tả tự động") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Tắt", chosenAutoCorrect == 0, { chosenAutoCorrect = 0 })
                                    ChoiceChip("Vừa", chosenAutoCorrect == 1, { chosenAutoCorrect = 1 })
                                    ChoiceChip("Mạnh", chosenAutoCorrect >= 2, { chosenAutoCorrect = 2 })
                                }
                            }

                            QuestionCard("4. Rung và âm thanh khi chạm phím") {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip("Rung nhẹ", chosenHaptic, { chosenHaptic = !chosenHaptic })
                                    ChoiceChip("Âm thanh gõ", chosenSound, { chosenSound = !chosenSound })
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = "Bật và chọn LuminaKey",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.ink
                            )
                            SetupSteps(status = imeStatus, modifier = Modifier.padding(horizontal = 0.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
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
                        modifier = Modifier.weight(0.9f)
                    )
                }
                when (step) {
                    0 -> PrimaryButton(
                        text = "Tiếp tục",
                        onClick = { step = 1 },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_1")
                    )
                    1 -> PrimaryButton(
                        text = "Lưu và chọn bàn phím",
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(
                                    inputMethod = chosenMethod,
                                    showNumberRow = chosenNumberRow,
                                    keyboardHeightScale = chosenHeightScale,
                                    hapticFeedback = chosenHaptic
                                )
                            }
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(
                                    modernTonePlacement = chosenModernTone,
                                    autocorrectLevel = chosenAutoCorrect,
                                    keypressSoundEnabled = chosenSound
                                )
                            }
                            step = 2
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_step_2")
                    )
                    else -> {
                        if (imeReady) {
                            PrimaryButton(
                                text = "Vào LuminaKey",
                                onClick = {
                                    SetupState.markDone(context)
                                    SetupState.markOnboardingDone(context)
                                    onCompleted()
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("onboarding_finish_button")
                            )
                        } else {
                            TextButton(
                                onClick = {
                                    SetupState.markOnboardingDone(context)
                                    onCompleted()
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("onboarding_skip_to_app")
                            ) {
                                Text("Để sau, vào ứng dụng", color = tokens.ink2)
                            }
                        }
                    }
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
    granted: Boolean,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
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
            } else if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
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

private fun canInstallPackagesCompat(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    } else {
        true
    }
