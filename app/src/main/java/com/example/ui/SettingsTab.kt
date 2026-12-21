package com.example.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.signOutUser
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsTab(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val currentUser = remember { Firebase.auth.currentUser }

    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Bảo Mật & Cài Đặt",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ngôn ngữ, quyền riêng tư tuyệt đối và tối ưu hóa pin",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Typing & Multilingual Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Rounded.Language, "Bộ gõ Tiếng Việt & Đa ngôn ngữ")

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kiểu gõ Tiếng Việt", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InputMethodMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = inputMode == mode,
                                    onClick = {
                                        viewModel.updateSettings { it.copy(inputMethod = mode.name) }
                                    },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("settings_input_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ngôn ngữ nhập liệu", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LanguageMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = langMode == mode,
                                    onClick = {
                                        viewModel.updateSettings { it.copy(languageMode = mode.name) }
                                    },
                                    label = { Text(mode.shortLabel) }
                                )
                            }
                        }
                    }

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Tự động sửa lỗi chính tả",
                        subtitle = "Tự động khôi phục dấu thanh và sửa lỗi gõ phổ biến khi nhấn Space",
                        checked = settings.autoSpellCheck,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(autoSpellCheck = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Phản hồi xúc giác nhẹ (Haptic)",
                        subtitle = "Rung phản hồi tinh tế khi chạm phím kính lỏng",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(hapticFeedback = checked) }
                        }
                    )
                }
            }

            // 2. Privacy Shield Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Lá chắn Bảo mật & Quyền riêng tư",
                        tint = ShieldEmerald
                    )

                    Text(
                        text = "LuminaKey tự động nhận diện ô mật khẩu, mã OTP và thẻ thanh toán trên Android để ngắt hoàn toàn AI đám mây và không bao giờ lưu lịch sử phím bấm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Chế độ Ẩn danh (Incognito)",
                        subtitle = "Tạm dừng AI gợi ý và không cập nhật lịch sử biểu tượng gần đây",
                        checked = settings.incognitoMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(incognitoMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.WifiOff,
                        title = "Chỉ xử lý trên thiết bị (Offline Privacy)",
                        subtitle = "Ngắt mọi yêu cầu AI đám mây, chỉ dùng bộ gõ & gõ tắt cục bộ",
                        checked = settings.offlinePrivacyMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(offlinePrivacyMode = checked) }
                        }
                    )

                    OutlinedButton(
                        onClick = { viewModel.clearLocalCacheAndHistory() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_local_cache_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa sạch bộ nhớ đệm cục bộ")
                    }
                }
            }

            // 3. Battery & Performance Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Hiệu suất & Tối ưu hóa Pin",
                        tint = EcoAmber
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Chế độ Tiết kiệm Pin (Eco Glass)",
                        subtitle = "Giảm hiệu ứng nền khúc xạ và kéo dài thời gian chờ gợi ý AI để tiết kiệm pin tối đa",
                        checked = settings.ecoBatteryMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(ecoBatteryMode = checked) }
                        }
                    )
                }
            }

            // 4. System Keyboard & Cloud Account Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.CloudDone, "Đồng bộ Đám mây & Hệ thống")

                    Text(
                        text = currentUser?.email ?: currentUser?.displayName ?: "Đã kết nối tài khoản Google",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Đồng bộ an toàn kho Gõ tắt, Chủ đề và Cấu hình qua Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cài đặt IME")
                        }
                        OutlinedButton(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Đổi bàn phím")
                        }
                    }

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
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản Google")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
