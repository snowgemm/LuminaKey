package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.ValueRow
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.rememberChoices
import com.example.ui.options.saver
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Riêng tư và dữ liệu. */
@Composable
internal fun PrivacyPerformanceDetailSection(
    viewModel: LuminaViewModel,
    focus: String?,
    onSignedOut: () -> Unit,
    onOpenLegal: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentials = remember(context) { CredentialManager.create(context) }
    val clipboard = remember(context) { context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }
    val user = remember { com.example.data.currentFirebaseUser() }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showManualCode by rememberSaveable { mutableStateOf(false) }
    var backupCode by rememberSaveable { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf("") }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val createBackupFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri) { ok ->
                if (ok) showBackupDialog = false
            }
        }
    }
    val openBackupFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri) { ok ->
                if (ok) showBackupDialog = false
            }
        }
    }
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    ScrollScreen {
        OptionTiles(OptionCatalog.of(SettingsGroup.PRIVACY), rememberChoices(viewModel), viewModel.saver(), focus)
        ExamSafeModeSettingsSection(viewModel)
        // Bản cài không có Firebase thì ẩn hẳn phần tài khoản.
        if (com.example.data.firebaseAuthOrNull() != null) {
            SettingsTile {
                if (user == null) {
                    SettingRow("Đăng nhập Google", "Để đồng bộ cài đặt, gõ tắt, từ đã học và đăng chủ đề")
                    SecondaryButton("Đăng nhập với Google", {
                        onGoogleSignInClicked(
                            context = context, credentialManager = credentials,
                            onAuthSuccess = { viewModel.refreshRemoteAdminState() },
                            onAuthError = viewModel::showSnackbar, scope = scope
                        )
                    }, button)
                } else {
                    SettingRow("Tài khoản đồng bộ", user.email ?: user.displayName ?: "Đã đăng nhập Google")
                    SecondaryButton("Đăng xuất", {
                        signOutUser(credentialManager = credentials, scope = scope, onSignOutComplete = onSignedOut)
                    }, button)
                }
            }
        }
        SettingsTile {
            ValueRow(
                "Sao lưu và khôi phục",
                "Lưu thành tệp trên máy để chuyển sang máy mới khi cần",
                {
                    backupCode = viewModel.exportBackupJson()
                    showManualCode = false
                    copiedFeedback = false
                    showBackupDialog = true
                }
            )
            ValueRow("Xóa dữ liệu đã học", "Từ riêng, cụm từ hay dùng và thói quen gõ", { confirm = "learned" })
            ValueRow("Xóa bảng nhớ và ảnh tạm", "Kể cả mục đã ghim", { confirm = "cache" })
        }
        SettingsTile {
            ValueRow("Quyền micro", "Dùng khi nói thay vì gõ", { microphone.launch(Manifest.permission.RECORD_AUDIO) })
            ValueRow("Quyền máy ảnh", "Dùng khi quét chữ", { camera.launch(Manifest.permission.CAMERA) })
            ValueRow(
                "Chính sách bảo mật và điều khoản",
                "Đọc toàn bộ chính sách bảo mật và điều khoản theo ngôn ngữ của máy",
                onOpenLegal
            )
        }
    }

    if (showBackupDialog) {
        val summary = remember(showBackupDialog, backupCode) { viewModel.backupSummary() }
        val lumina = LocalLumina.current
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Sao lưu và khôi phục") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Bản sao lưu gói toàn bộ thiết lập gõ, giao diện đã lưu, gõ tắt và từ đã học vào một tệp nhỏ. Ảnh nền và mật khẩu không nằm trong tệp này.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = lumina.ink2
                    )
                    Surface(
                        color = lumina.fnKey,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Dữ liệu hiện có trong bản sao lưu",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = lumina.ink
                            )
                            Text(
                                "${summary.shortcutsCount} mẫu gõ tắt, ${summary.looksCount} chủ đề đã lưu, ${summary.learnedWordsCount} từ đã học, ${summary.keepRawWordsCount} từ giữ nguyên.",
                                style = MaterialTheme.typography.bodySmall,
                                color = lumina.ink2
                            )
                        }
                    }
                    PrimaryButton(
                        text = "Lưu tệp sao lưu",
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            createBackupFile.launch("LuminaKey-backup-$stamp.json")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("backup_save_file_button")
                    )
                    SecondaryButton(
                        text = "Chọn tệp để khôi phục",
                        onClick = {
                            openBackupFile.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("backup_load_file_button")
                    )
                    TextButton(
                        onClick = { showManualCode = !showManualCode },
                        modifier = Modifier.testTag("backup_toggle_manual_code")
                    ) {
                        Text(
                            if (showManualCode) "Ẩn đoạn mã sao lưu" else "Hoặc chép và dán đoạn mã thủ công",
                            color = lumina.ink
                        )
                    }
                    AnimatedVisibility(visible = showManualCode) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = backupCode,
                                onValueChange = { backupCode = it },
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth().testTag("backup_manual_code_input"),
                                label = { Text("Đoạn mã sao lưu") }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("LuminaKey Backup", backupCode))
                                        copiedFeedback = true
                                        viewModel.showSnackbar("Đã chép mã sao lưu.")
                                        scope.launch {
                                            delay(2000L)
                                            copiedFeedback = false
                                        }
                                    },
                                    modifier = Modifier.testTag("backup_copy_code_button")
                                ) {
                                    Text(if (copiedFeedback) "Đã chép" else "Chép mã", color = lumina.ink)
                                }
                                TextButton(
                                    onClick = {
                                        if (viewModel.importBackupJson(backupCode)) {
                                            showBackupDialog = false
                                        }
                                    },
                                    modifier = Modifier.testTag("backup_restore_code_button")
                                ) {
                                    Text("Khôi phục từ mã", color = lumina.ink)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Đóng", color = lumina.ink)
                }
            }
        )
    }
    when (confirm) {
        "learned" -> ConfirmDialog(
            "Xóa hết từ đã học?", "Từ riêng, cụm từ hay dùng và thói quen gõ sẽ bị xóa khỏi máy.", "Xóa",
            { viewModel.clearAllLearnedData() }
        ) { confirm = "" }
        "cache" -> ConfirmDialog(
            "Xóa bảng nhớ và ảnh tạm?", "Mọi mục trong bảng nhớ, kể cả mục đã ghim, sẽ bị xóa khỏi máy.", "Xóa",
            { viewModel.clearLocalCacheAndHistory() }
        ) { confirm = "" }
    }
}
