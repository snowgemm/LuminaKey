package com.example.ui

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DevicePerformanceInspector
import com.example.data.PerformanceTier
import com.example.data.signOutUser
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
internal fun PrivacyPerformanceDetailSection(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val currentUser = remember { Firebase.auth.currentUser }

    val clipboardManager = LocalClipboardManager.current
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var backupJsonDraft by rememberSaveable { mutableStateOf("") }
    var showClearLearnedConfirm by rememberSaveable { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = true) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Play-policy-compliant SAF Screenshots folder picker (ZERO READ_MEDIA_IMAGES permission!)
    val screenshotsFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateGboardFeaturePrefs {
                it.copy(
                    recentScreenshotsInClipboard = true,
                    screenshotsTreeUri = uri.toString()
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Low-RAM / Weak Phone Performance Card (3-Tier Hardware Engine)
            val currentPerfTier = remember(featurePrefs.performanceTier) {
                runCatching { PerformanceTier.valueOf(featurePrefs.performanceTier) }
                    .getOrDefault(PerformanceTier.AUTO)
            }
            val hardwareSummary = remember(context) {
                DevicePerformanceInspector.describeDeviceSummary(context)
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Speed,
                        title = "Hiệu năng và pin",
                        tint = EcoAmber
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hardwareSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Text(
                        text = "Mức hiệu ứng bàn phím",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PerformanceTier.entries.forEach { tier ->
                            FilterChip(
                                selected = currentPerfTier == tier,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs {
                                        it.copy(
                                            performanceTier = tier.name,
                                            litePerformanceMode = tier == PerformanceTier.LITE
                                        )
                                    }
                                },
                                label = { Text(tier.label) },
                                modifier = Modifier.testTag("perf_tier_${tier.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentPerfTier.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Chế độ nhẹ cho máy yếu",
                        subtitle = "Tắt hiệu ứng mờ, nén ảnh nền để nhẹ máy và ít tốn RAM hơn",
                        checked = featurePrefs.litePerformanceMode || currentPerfTier == PerformanceTier.LITE,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(
                                    litePerformanceMode = checked,
                                    performanceTier = if (checked) PerformanceTier.LITE.name else PerformanceTier.AUTO.name
                                )
                            }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Tiết kiệm pin",
                        subtitle = "Giảm chạy nền để đỡ hao pin",
                        checked = settings.ecoBatteryMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(ecoBatteryMode = checked) }
                        }
                    )
                }
            }

            // Privacy, Smart Clipboard, Recent Screenshots & Hardware Permissions Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Riêng tư, bảng nhớ và quyền",
                        tint = ShieldEmerald
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ContentPaste,
                        title = "Lưu lịch sử bảng nhớ",
                        subtitle = "Chỉ lưu trên máy, tự tách OTP, link, địa chỉ (${clipboardItems.size} mục)",
                        checked = featurePrefs.clipboardHistoryEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(clipboardHistoryEnabled = checked) }
                        }
                    )

                    if (featurePrefs.clipboardHistoryEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tự xóa mục chưa ghim sau", style = MaterialTheme.typography.bodySmall)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15 to "15 phút", 30 to "30 phút", 60 to "1 giờ", 180 to "3 giờ").forEach { (mins, lbl) ->
                                    FilterChip(
                                        selected = featurePrefs.clipboardTtlMinutes == mins,
                                        onClick = { viewModel.updateGboardFeaturePrefs { it.copy(clipboardTtlMinutes = mins) } },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow(
                            icon = Icons.Rounded.Screenshot,
                            title = "Hiện ảnh chụp màn hình trong bảng nhớ",
                            subtitle = if (featurePrefs.screenshotsTreeUri.isNotBlank()) {
                                "Đã chọn thư mục ảnh chụp màn hình"
                            } else {
                                "Chọn thư mục Screenshots để ảnh vừa chụp tự hiện trong bảng nhớ"
                            },
                            checked = featurePrefs.recentScreenshotsInClipboard,
                            onCheckedChange = { checked ->
                                if (checked && featurePrefs.screenshotsTreeUri.isBlank()) {
                                    screenshotsFolderLauncher.launch(null)
                                } else {
                                    viewModel.updateGboardFeaturePrefs { it.copy(recentScreenshotsInClipboard = checked) }
                                }
                            }
                        )
                        OutlinedButton(
                            onClick = { screenshotsFolderLauncher.launch(null) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_screenshots_folder_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (featurePrefs.screenshotsTreeUri.isBlank()) "Chọn thư mục ảnh chụp màn hình"
                                else "Đổi thư mục ảnh chụp màn hình"
                            )
                        }
                    }

                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Chế độ ẩn danh",
                        subtitle = "Không học từ mới, không lưu bảng nhớ và tắt AI",
                        checked = settings.incognitoMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(incognitoMode = checked) } }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Tự ẩn danh ở tab riêng tư và mật khẩu",
                        subtitle = "Tự bật ẩn danh khi bạn mở tab riêng tư trên trình duyệt",
                        checked = featurePrefs.autoIncognitoPrivateBrowser,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoIncognitoPrivateBrowser = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.WifiOff,
                        title = "Không dùng mạng",
                        subtitle = "Tắt mọi tính năng cần mạng, chỉ dùng bộ gõ và từ điển trên máy",
                        checked = settings.offlinePrivacyMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(offlinePrivacyMode = checked) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quyền micro")
                        }
                        OutlinedButton(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("grant_camera_permission_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quyền máy ảnh")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            backupJsonDraft = viewModel.exportBackupJson()
                            showBackupDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_backup_restore_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sao lưu và khôi phục cài đặt")
                    }

                    OutlinedButton(
                        onClick = { showClearLearnedConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_learned_data_button")
                    ) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa từ đã học")
                    }

                    OutlinedButton(
                        onClick = { viewModel.clearLocalCacheAndHistory() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_local_cache_button")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa ảnh tạm và bảng nhớ")
                    }
                }
            }

            if (showBackupDialog) {
                AlertDialog(
                    onDismissRequest = { showBackupDialog = false },
                    title = { Text("Sao lưu và khôi phục") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Chép đoạn mã bên dưới để cất lại, hoặc dán bản sao lưu cũ vào đây rồi bấm Khôi phục.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = backupJsonDraft,
                                onValueChange = { backupJsonDraft = it },
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { clipboardManager.setText(AnnotatedString(backupJsonDraft)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Chép mã sao lưu")
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (viewModel.importBackupJson(backupJsonDraft)) {
                                showBackupDialog = false
                            }
                        }) {
                            Text("Khôi phục")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showBackupDialog = false }) {
                            Text("Đóng")
                        }
                    }
                )
            }

            if (showClearLearnedConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearLearnedConfirm = false },
                    title = { Text("Xóa hết từ đã học?") },
                    text = { Text("Toàn bộ từ riêng, cụm từ hay dùng và thói quen gõ sẽ bị xóa khỏi máy.") },
                    confirmButton = {
                        Button(onClick = {
                            viewModel.clearAllLearnedData()
                            showClearLearnedConfirm = false
                        }) {
                            Text("Xóa ngay")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearLearnedConfirm = false }) {
                            Text("Hủy")
                        }
                    }
                )
            }

            // Cloud Account Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.CloudDone, "Tài khoản đồng bộ")
                    Text(
                        text = currentUser?.email ?: currentUser?.displayName ?: "Đã kết nối tài khoản Google",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Button(
                        onClick = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản Google")
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
