package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

/** Riêng tư và dữ liệu. */
@Composable
internal fun PrivacyPerformanceDetailSection(viewModel: LuminaViewModel, onSignedOut: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentials = remember(context) { CredentialManager.create(context) }
    val clipboard = LocalClipboardManager.current
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val user = remember { com.example.data.currentFirebaseUser() }
    var backup by rememberSaveable { mutableStateOf<String?>(null) }
    var confirm by rememberSaveable { mutableStateOf("") }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    ScrollScreen {
        SettingsTile {
            SwitchRow("Ẩn danh", "Không học từ mới, không lưu bảng nhớ, không dịch hay viết lại", settings.incognitoMode, { on ->
                viewModel.updateSettings { it.copy(incognitoMode = on) }
            })
            SwitchRow("Không dùng mạng", "Chỉ dùng bộ gõ và từ điển trên máy", settings.offlinePrivacyMode, { on ->
                viewModel.updateSettings { it.copy(offlinePrivacyMode = on) }
            })
        }
        // Bản cài không có Firebase thì ẩn hẳn phần tài khoản.
        if (com.example.data.firebaseAuthOrNull() != null) {
            SettingsTile {
                if (user == null) {
                    SettingRow("Đăng nhập Google", "Để đồng bộ cài đặt và đăng chủ đề")
                    SecondaryButton("Đăng nhập với Google", {
                        onGoogleSignInClicked(
                            context = context, credentialManager = credentials, onAuthSuccess = {},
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
            ValueRow("Sao lưu và khôi phục", "Chép cài đặt ra một đoạn mã, dán lại khi cần", { backup = viewModel.exportBackupJson() })
            ValueRow("Xóa dữ liệu đã học", "Từ riêng, cụm từ hay dùng và thói quen gõ", { confirm = "learned" })
            ValueRow("Xóa bảng nhớ và ảnh tạm", "Kể cả mục đã ghim", { confirm = "cache" })
        }
        SettingsTile {
            ValueRow("Quyền micro", "Dùng khi nói thay vì gõ", { microphone.launch(Manifest.permission.RECORD_AUDIO) })
            ValueRow("Quyền máy ảnh", "Dùng khi quét chữ", { camera.launch(Manifest.permission.CAMERA) })
        }
    }

    backup?.let { code ->
        AlertDialog(
            onDismissRequest = { backup = null },
            title = { Text("Sao lưu và khôi phục") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Chép đoạn mã để cất lại, hoặc dán bản cũ vào rồi bấm Khôi phục.")
                    OutlinedTextField(value = code, onValueChange = { backup = it }, maxLines = 8, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { clipboard.setText(AnnotatedString(code)) }) { Text("Chép mã", color = LocalLumina.current.ink) }
                }
            },
            confirmButton = {
                TextButton(onClick = { if (viewModel.importBackupJson(code)) backup = null }) {
                    Text("Khôi phục", color = LocalLumina.current.ink)
                }
            },
            dismissButton = { TextButton(onClick = { backup = null }) { Text("Đóng", color = LocalLumina.current.ink) } }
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
