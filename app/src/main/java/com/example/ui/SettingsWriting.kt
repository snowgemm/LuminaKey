package com.example.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.OpenRouterClient
import com.example.data.APP_OWNER_EMAIL
import com.example.data.AiProviderMode
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.viewmodel.LuminaViewModel

/** Dịch và trợ lý viết. Tắt công tắc đầu là không gửi gì đi. */
@Composable
internal fun WritingAssistantSection(viewModel: LuminaViewModel) {
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val testState by viewModel.openRouterTestState.collectAsStateWithLifecycle()
    val testing by viewModel.isTestingOpenRouter.collectAsStateWithLifecycle()
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    ScrollScreen {
        SettingsTile {
            SwitchRow("Dịch và trợ lý viết", "Chữ chỉ được gửi đi khi bạn bấm Dịch, Viết lại hoặc Đọc chữ", prefs.writingAssistEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(writingAssistEnabled = on) }
            })
        }
        if (!prefs.writingAssistEnabled) return@ScrollScreen
        SettingsTile {
            SwitchRow("Giọng nói", "Nút micro trên thanh gợi ý, đọc được cả dấu câu", prefs.voiceButtonEnabled, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = on) }
            })
        }
        MoreOptions {
            ChoiceRow("Dịch vụ AI", null, AiProviderMode.entries.map { it.name to it.label }, prefs.aiProviderMode) { mode ->
                viewModel.updateGboardFeaturePrefs { it.copy(aiProviderMode = mode) }
            }
            ChoiceRow("Mô hình AI", "Dùng khi gọi qua OpenRouter", OpenRouterClient.FREE_MODEL_PRESETS, prefs.openRouterModel) { model ->
                viewModel.updateGboardFeaturePrefs { it.copy(openRouterModel = model) }
            }
            var key by remember(prefs.openRouterApiKey) { mutableStateOf(prefs.openRouterApiKey) }
            val saveKey = {
                val clean = OpenRouterClient.sanitizeApiKey(key)
                if (clean != viewModel.gboardFeaturePrefs.value.openRouterApiKey) {
                    viewModel.updateGboardFeaturePrefs { it.copy(openRouterApiKey = clean) }
                }
            }
            val saveOnLeave by rememberUpdatedState(saveKey)
            var typing by remember { mutableStateOf(false) }
            DisposableEffect(Unit) { onDispose { if (typing) saveOnLeave() } }
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("Khóa OpenRouter của bạn") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = button.onFocusChanged {
                    if (typing && !it.isFocused) saveKey()
                    typing = it.isFocused
                }
            )
            NoteText("Không bắt buộc. Khóa chỉ lưu trên máy này.")
            SecondaryButton("Lưu", saveKey, button, enabled = OpenRouterClient.sanitizeApiKey(key) != prefs.openRouterApiKey)
            SecondaryButton(if (testing) "Đang kiểm tra…" else "Kiểm tra kết nối", {
                saveKey()
                viewModel.testOpenRouterConnection()
            }, button, enabled = !testing)
            testState?.takeIf { it.isNotBlank() }?.let { NoteText(it) }
            val user = remember { com.example.data.currentFirebaseUser() }
            if (user?.email?.equals(APP_OWNER_EMAIL, ignoreCase = true) == true) {
                // Chỉ chủ app thấy. firestore.rules chặn người khác ghi.
                val status by viewModel.cloudAiConfigStatus.collectAsStateWithLifecycle()
                SecondaryButton("Lưu khóa này cho mọi máy", {
                    viewModel.saveSharedOpenRouterConfigToFirebase(apiKey = OpenRouterClient.sanitizeApiKey(key), model = prefs.openRouterModel)
                }, button, enabled = key.isNotBlank())
                NoteText(status)
            }
        }
    }
}
