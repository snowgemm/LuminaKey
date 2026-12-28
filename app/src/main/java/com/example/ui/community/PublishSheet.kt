package com.example.ui.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CommunityThemeCategory
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.KeyboardSketch
import com.example.ui.PlainField
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.KeyboardBed
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens

@Composable
internal fun PublishForm(
    publishing: Boolean,
    previewSettings: KeyboardSettings? = null,
    previewPrefs: GboardFeaturePrefs? = null,
    previewTokens: LuminaTokens? = null,
    initialName: String = "",
    onPublish: (String, String, CommunityThemeCategory) -> Unit
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName.take(48)) }
    var note by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(CommunityThemeCategory.ARTISTIC) }
    val uiTokens = LocalLumina.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
        if (previewSettings != null && previewPrefs != null && previewTokens != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, uiTokens.hairline),
                modifier = Modifier.fillMaxWidth().testTag("publish_preview_card")
            ) {
                CompositionLocalProvider(LocalLumina provides previewTokens) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                        KeyboardBed(Modifier.matchParentSize())
                        Box(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            KeyboardSketch(
                                settings = previewSettings.copy(keyboardHeightScale = 0.8),
                                prefs = previewPrefs,
                                tokens = previewTokens
                            )
                        }
                    }
                }
            }
        }
        PlainField(name, { name = it.take(48) }, "Tên giao diện", singleLine = true)
        PlainField(note, { note = it.take(160) }, "Lời giới thiệu ngắn")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CommunityThemeCategory.entries.forEach { ChoiceChip(it.displayLabel, it == category, { category = it }) }
        }
        Text(
            "Ảnh và tên của bạn sẽ hiện công khai. Chỉ đăng ảnh bạn có quyền dùng.",
            style = MaterialTheme.typography.bodyMedium, color = uiTokens.ink
        )
        PrimaryButton(
            if (publishing) "Đang đăng…" else "Chia sẻ", { onPublish(name.trim(), note.trim(), category) },
            Modifier.fillMaxWidth().testTag("publish_submit_button"), enabled = name.isNotBlank() && !publishing
        )
    }
}
