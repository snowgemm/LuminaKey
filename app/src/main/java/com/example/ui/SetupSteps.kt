package com.example.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.ImeStatus

/** Nhớ rằng hai bước đầu đã xong, để khối này không bao giờ hiện lại. */
internal object SetupState {
    private const val FILE = "lumina_setup"
    private const val KEY_DONE = "setup_done"
    private const val KEY_ONBOARDING_DONE = "onboarding_done_v1"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()

    fun isOnboardingDone(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_ONBOARDING_DONE, false)

    fun markOnboardingDone(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
}

/** Lần mở đầu tiên: chỉ hai nút, tự đánh dấu khi người dùng quay lại app. */
@Composable
internal fun SetupSteps(status: ImeStatus, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tokens = LocalLumina.current
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            if (status.isEnabledInSystem) "Còn một bước nữa là gõ được." else "Còn hai bước nữa là gõ được.",
            style = MaterialTheme.typography.bodyLarge, color = tokens.ink
        )
        Text(
            "Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Máy hiện câu này với mọi bàn phím cài thêm.",
            style = MaterialTheme.typography.bodyMedium, color = tokens.ink2
        )
        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Promise("Không học, không lưu chữ ở ô mật khẩu")
            Promise("Không cần đăng nhập")
        }
        Step(
            label = "Bật LuminaKey", doneLabel = "Đã bật LuminaKey", tag = "setup_enable",
            done = status.isEnabledInSystem, ready = true,
            hint = "Tìm LuminaKey trong danh sách rồi gạt công tắc"
        ) {
            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Step(
            label = "Chọn LuminaKey", doneLabel = "Đã chọn LuminaKey", tag = "setup_select",
            done = status.isEnabledInSystem && status.isSelectedDefault, ready = status.isEnabledInSystem,
            hint = "Bấm nút rồi chọn LuminaKey trong bảng hiện ra"
        ) {
            (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker()
        }
    }
}

@Composable
private fun Promise(text: String) {
    val tokens = LocalLumina.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.Check, contentDescription = null, tint = tokens.ink2, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
    }
}

@Composable
private fun Step(
    label: String,
    doneLabel: String,
    hint: String,
    tag: String,
    done: Boolean,
    ready: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalLumina.current
    val button = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            done -> Row(
                Modifier.heightIn(min = 56.dp).testTag("${tag}_done"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(24.dp))
                Text(doneLabel, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            }
            ready -> {
                PrimaryButton(label, onClick, button)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
            }
            else -> SecondaryButton(label, onClick, button, enabled = false)
        }
    }
}
