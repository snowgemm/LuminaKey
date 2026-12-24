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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import com.example.ui.components.LuminaCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.SettingsSectionId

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
            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Outlined.Spellcheck, "Sửa chữ và gợi ý")

                    SettingSwitchRow(
                        icon = Icons.Outlined.Spellcheck,
                        title = "Thanh gợi ý và tính nhanh",
                        subtitle = "Hiện từ gợi ý và tính nhẩm (125*4= → 500) để bạn chạm khi cần. Không tự đổi chữ khi tắt Tự sửa lỗi",
                        checked = settings.autoSpellCheck,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(autoSpellCheck = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Keyboard,
                        title = "Nhấn Xóa để trả lại từ gốc",
                        subtitle = "Bấm Xóa ngay sau khi máy tự sửa để lấy lại từ gốc",
                        checked = featurePrefs.undoAutoCorrectOnBackspace,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(undoAutoCorrectOnBackspace = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Tune,
                        title = "Tự viết hoa đầu câu",
                        subtitle = "Tự bật viết hoa sau dấu chấm, hỏi, than hoặc xuống dòng",
                        checked = featurePrefs.autoCapitalization,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoCapitalization = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Keyboard,
                        title = "Chạm 2 lần phím Cách để thêm dấu chấm",
                        subtitle = "Chạm đúp phím Cách để chấm câu nhanh",
                        checked = featurePrefs.doubleSpacePeriod,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(doubleSpacePeriod = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Spellcheck,
                        title = "Tự căn khoảng trắng dấu câu",
                        subtitle = "Tự bỏ dấu cách thừa trước dấu phẩy, chấm và tự cách sau dấu",
                        checked = featurePrefs.smartPunctuationSpacing,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(smartPunctuationSpacing = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Shield,
                        title = "Ẩn từ nhạy cảm",
                        subtitle = "Không hiện từ thô tục trên thanh gợi ý",
                        checked = featurePrefs.blockOffensiveWords,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(blockOffensiveWords = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Sửa lại từ trước theo ngữ cảnh",
                        subtitle = "Sửa từ đứng trước khi từ sau làm rõ nghĩa (vd: 'im going' → 'I'm going')",
                        checked = featurePrefs.postCorrectionEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(postCorrectionEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.Spellcheck,
                        title = "Tự tách từ bị dính",
                        subtitle = "Gợi ý tách từ gõ liền, vd: camonban → cảm ơn bạn",
                        checked = featurePrefs.splitMissingSpaceEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(splitMissingSpaceEnabled = checked) }
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mức độ tự sửa lỗi", style = MaterialTheme.typography.bodyMedium)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to "Tắt (khuyên dùng)",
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
                                0 -> "Gõ gì ra nấy, bàn phím không tự đổi chữ khi nhấn Cách hay dấu câu."
                                1 -> "Chỉ hiện gợi ý trên thanh trên để bạn tự chọn."
                                2 -> "Chỉ tự sửa lỗi gõ nhầm rõ ràng (vd: khpng → không, dupc → được), không đụng từ có dấu hay viết tắt."
                                else -> "Tự thêm dấu tiếng Việt và sửa chính tả khi nhấn Cách."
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
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại mục sửa chữ")
                    }
                }
            }

            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Outlined.EmojiEmotions, "Emoji, sticker, GIF và Viết lại")

                    SettingSwitchRow(
                        icon = Icons.Outlined.EmojiEmotions,
                        title = "Gợi ý emoji khi gõ",
                        subtitle = "Tự gợi ý 😂 ❤️ 🍜 ☕ khi gõ từ liên quan",
                        checked = featurePrefs.emojiSuggestionsEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiSuggestionsEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Outlined.EmojiEmotions,
                        title = "Hàng emoji dùng gần đây",
                        subtitle = "Hiện 10 emoji vừa dùng ngay phía trên bàn phím",
                        checked = featurePrefs.emojiFastAccessBar,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiFastAccessBar = checked) }
                        }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Dịch nhanh, Viết lại và đọc chữ viết tay đã sẵn sàng trên bàn phím (tự tắt ở ô mật khẩu và OTP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            PersonalLearnedWordsCard(viewModel)
        }
    }
}

/** Dịch và trợ lý viết. */
@Composable
internal fun WritingAssistantSection(viewModel: LuminaViewModel) {
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val openRouterTestState by viewModel.openRouterTestState.collectAsStateWithLifecycle()
    val isTestingOpenRouter by viewModel.isTestingOpenRouter.collectAsStateWithLifecycle()
    val currentAiMode = runCatching { AiProviderMode.valueOf(featurePrefs.aiProviderMode) }
        .getOrDefault(AiProviderMode.AUTO_HYBRID)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Outlined.AutoAwesome, "Nguồn AI: Firebase và OpenRouter")
                    Text(
                        text = "Dùng sẵn OpenRouter miễn phí làm dự phòng khi Firebase bận hoặc cài bản APK ngoài, không cần nhập khóa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Cách chọn dịch vụ AI",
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
                        text = "Mẫu AI OpenRouter ưu tiên",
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

                    val currentUser = remember { com.example.data.currentFirebaseUser() }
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
                                imageVector = if (hasOpenRouterKey) Icons.Outlined.CloudDone else Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = if (hasOpenRouterKey) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (hasOpenRouterKey) {
                                        "Đã nhận khóa OpenRouter từ Firebase, dùng miễn phí và không cần nhập gì thêm."
                                    } else {
                                        "Đang dùng Firebase mặc định (chưa có khóa OpenRouter dùng chung)."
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
                            text = "Chủ app: lưu khóa OpenRouter lên Firebase",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Chỉ chủ app mới thấy mục này để lưu khóa lên Firebase (/appConfig/openrouter). Máy khác sẽ tự nhận khóa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = ownerKeyDraft,
                            onValueChange = { ownerKeyDraft = it },
                            label = { Text("Khóa OpenRouter dùng chung") },
                            placeholder = { Text("sk-or-v1-...") },
                            singleLine = true,
                            visualTransformation = if (showOwnerKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOwnerKey = !showOwnerKey }) {
                                    Icon(
                                        imageVector = if (showOwnerKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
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
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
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
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kiểm tra kết nối OpenRouter")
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
