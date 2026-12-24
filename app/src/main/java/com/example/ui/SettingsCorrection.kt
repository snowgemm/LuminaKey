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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.OpenRouterClient
import com.example.data.APP_OWNER_EMAIL
import com.example.data.AiProviderMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.SettingsSectionId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
internal fun TextCorrectionDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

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
                    SectionHeader(Icons.Rounded.Spellcheck, "Sửa văn bản & Gợi ý chuẩn Gboard")

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Thanh gợi ý chính tả & máy tính nhanh",
                        subtitle = "Hiển thị từ gợi ý và phép tính (125*4= → 500) trên thanh đề xuất để bạn chạm khi cần — không tự đổi chữ nếu Tự sửa lỗi đang Tắt",
                        checked = settings.autoSpellCheck,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(autoSpellCheck = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hoàn tác tự sửa khi nhấn Xóa (Backspace)",
                        subtitle = "Nhấn Xóa ngay sau khi bàn phím tự sửa từ để trả lại từ gốc bạn gõ",
                        checked = featurePrefs.undoAutoCorrectOnBackspace,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(undoAutoCorrectOnBackspace = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Tự động viết hoa đầu câu",
                        subtitle = "Tự bật Shift sau dấu chấm, chấm hỏi, chấm than hoặc xuống dòng",
                        checked = featurePrefs.autoCapitalization,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoCapitalization = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Nhấn 2 lần phím Cách thành dấu chấm (. )",
                        subtitle = "Kết thúc câu cực nhanh như Gboard gốc",
                        checked = featurePrefs.doubleSpacePeriod,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(doubleSpacePeriod = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Khoảng trắng dấu câu thông minh",
                        subtitle = "Tự bỏ khoảng trắng thừa trước dấu phẩy, dấu chấm và tự thêm khoảng trắng sau dấu",
                        checked = featurePrefs.smartPunctuationSpacing,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(smartPunctuationSpacing = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Chặn từ ngữ nhạy cảm trên thanh gợi ý",
                        subtitle = "Ẩn từ tục tĩu khỏi thanh dự đoán từ",
                        checked = featurePrefs.blockOffensiveWords,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(blockOffensiveWords = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Sửa ngược theo ngữ cảnh từ phía sau (Post-Correction)",
                        subtitle = "Tự sửa lại từ đứng trước khi từ tiếp theo làm rõ ngữ cảnh (vd: 'im going' → 'I'm going')",
                        checked = featurePrefs.postCorrectionEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(postCorrectionEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Tự tách từ dính thiếu dấu cách (Missing-Space Split)",
                        subtitle = "Tự gợi ý tách camonban → cảm ơn bạn, helloworld → hello world",
                        checked = featurePrefs.splitMissingSpaceEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(splitMissingSpaceEnabled = checked) }
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mức độ Tự sửa lỗi (Autocorrect)", style = MaterialTheme.typography.bodyMedium)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to "Tắt (Khuyên dùng)",
                                1 to "Chỉ gợi ý",
                                2 to "Sửa lỗi rõ ràng",
                                3 to "Tự thêm dấu"
                            ).forEach { (lvl, lbl) ->
                                FilterChip(
                                    selected = featurePrefs.autocorrectLevel == lvl,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(autocorrectLevel = lvl) } },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("autocorrect_level_$lvl")
                                )
                            }
                        }
                        Text(
                            text = when (featurePrefs.autocorrectLevel) {
                                0 -> "Gõ gì ra nấy — bàn phím không bao giờ tự thay chữ khi nhấn Cách hay dấu câu."
                                1 -> "Chỉ hiện gợi ý sửa trên thanh đề xuất để bạn chủ động chạm."
                                2 -> "Chỉ tự sửa lỗi gõ nhầm rõ ràng (vd: khpng → không, dupc → được), không đụng từ có dấu hay viết tắt."
                                else -> "Tự phục hồi dấu tiếng Việt và sửa lỗi chính tả khi nhấn Cách."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.CORRECTION_DICT) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại nhóm Sửa văn bản")
                    }
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Rounded.EmojiEmotions, "Emoji, Sticker, GIF & Trợ lý AI")

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Gợi ý Emoji trên thanh dự đoán",
                        subtitle = "Tự gợi ý 😂 ❤️ 🍜 ☕ khi gõ từ liên quan",
                        checked = featurePrefs.emojiSuggestionsEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiSuggestionsEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Thanh truy cập nhanh Emoji (Fast-Access Bar)",
                        subtitle = "Hiển thị hàng 10 Emoji gần đây ngay trên bàn phím chữ",
                        checked = featurePrefs.emojiFastAccessBar,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiFastAccessBar = checked) }
                        }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Dịch trực tiếp, Trợ lý AI & Đọc chữ viết tay AI đã được kích hoạt ngay trên bàn phím hệ thống (tự ngắt ở ô mật khẩu/OTP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // Hybrid AI Engine Card: Firebase AI Logic + OpenRouter Free (built-in shared key)
            val openRouterTestState by viewModel.openRouterTestState.collectAsStateWithLifecycle()
            val isTestingOpenRouter by viewModel.isTestingOpenRouter.collectAsStateWithLifecycle()
            val currentAiMode = runCatching { AiProviderMode.valueOf(featurePrefs.aiProviderMode) }
                .getOrDefault(AiProviderMode.AUTO_HYBRID)

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.AutoAwesome, "Trợ lý AI Kép (Firebase + OpenRouter Free)")
                    Text(
                        text = "Tích hợp sẵn OpenRouter Free (openrouter/free) miễn phí dùng chung, tự động dự phòng khi Firebase bận hoặc chạy trên bản APK cài ngoài — không cần nhập khóa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Chế độ định tuyến AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiProviderMode.entries.forEach { mode ->
                            FilterChip(
                                selected = currentAiMode == mode,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(aiProviderMode = mode.name) }
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("ai_provider_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentAiMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Text(
                        text = "Mô hình OpenRouter Free ưu tiên",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OpenRouterClient.FREE_MODEL_PRESETS.forEach { (modelId, label) ->
                            FilterChip(
                                selected = featurePrefs.openRouterModel == modelId,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(openRouterModel = modelId) }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    val currentUser = remember { Firebase.auth.currentUser }
                    val isAppOwner = currentUser?.email?.equals(APP_OWNER_EMAIL, ignoreCase = true) == true
                    val cloudAiStatus by viewModel.cloudAiConfigStatus.collectAsStateWithLifecycle()
                    val hasOpenRouterKey = OpenRouterClient.hasConfiguredKey(featurePrefs.openRouterApiKey)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasOpenRouterKey) {
                            ShieldEmerald.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasOpenRouterKey) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = if (hasOpenRouterKey) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (hasOpenRouterKey) {
                                        "Trạng thái: Đã đồng bộ OpenRouter Free từ Firebase — hoạt động miễn phí, không cần nhập khóa."
                                    } else {
                                        "Trạng thái: Đang dùng Firebase AI mặc định (chưa có khóa OpenRouter dùng chung trên Firebase)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = cloudAiStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Owner-only admin control: ONLY visible when signed in as the app owner email.
                    // Writes to /appConfig/openrouter (strictly enforced server-side by firestore.rules).
                    if (isAppOwner) {
                        var ownerKeyDraft by remember(featurePrefs.openRouterApiKey) {
                            mutableStateOf(featurePrefs.openRouterApiKey)
                        }
                        var showOwnerKey by remember { mutableStateOf(false) }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Text(
                            text = "Quản trị chủ app — Đẩy khóa OpenRouter lên Firebase",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Chỉ tài khoản chủ app mới thấy mục này và có quyền ghi lên Firebase (/appConfig/openrouter). Người dùng khác sẽ tự nhận khóa mà không thấy ô nhập.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = ownerKeyDraft,
                            onValueChange = { ownerKeyDraft = it },
                            label = { Text("Khóa OpenRouter Free dùng chung (Firebase)") },
                            placeholder = { Text("sk-or-v1-...") },
                            singleLine = true,
                            visualTransformation = if (showOwnerKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOwnerKey = !showOwnerKey }) {
                                    Icon(
                                        imageVector = if (showOwnerKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showOwnerKey) "Ẩn khóa" else "Hiện khóa"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_firebase_openrouter_key_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val clean = OpenRouterClient.sanitizeApiKey(ownerKeyDraft)
                                    ownerKeyDraft = clean
                                    viewModel.saveSharedOpenRouterConfigToFirebase(
                                        apiKey = clean,
                                        model = featurePrefs.openRouterModel
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_push_openrouter_firebase_button")
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lưu lên Firebase")
                            }
                            if (ownerKeyDraft.isNotEmpty() || hasOpenRouterKey) {
                                OutlinedButton(
                                    onClick = {
                                        ownerKeyDraft = ""
                                        viewModel.saveSharedOpenRouterConfigToFirebase(
                                            apiKey = "",
                                            model = featurePrefs.openRouterModel
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Gỡ khóa")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.testOpenRouterConnection() },
                        enabled = !isTestingOpenRouter,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_openrouter_connection_button")
                    ) {
                        if (isTestingOpenRouter) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang kiểm tra...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kiểm tra kết nối OpenRouter Free")
                        }
                    }

                    if (!openRouterTestState.isNullOrBlank()) {
                        val isError = openRouterTestState?.startsWith("Lỗi:") == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isError) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                ShieldEmerald.copy(alpha = 0.16f)
                            },
                            contentColor = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = openRouterTestState.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
