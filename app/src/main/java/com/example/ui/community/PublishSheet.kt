package com.example.ui.community

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.CommunityThemeCategory
import com.example.ui.PlainField
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.LocalLumina

@Composable
internal fun PublishForm(publishing: Boolean, onPublish: (String, String, CommunityThemeCategory) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(CommunityThemeCategory.ARTISTIC) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
        PlainField(name, { name = it.take(48) }, "Tên giao diện", singleLine = true)
        PlainField(note, { note = it.take(160) }, "Lời giới thiệu ngắn")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CommunityThemeCategory.entries.forEach { ChoiceChip(it.displayLabel, it == category, { category = it }) }
        }
        Text(
            "Ảnh và tên của bạn sẽ hiện công khai. Chỉ đăng ảnh bạn có quyền dùng",
            style = MaterialTheme.typography.bodyMedium, color = LocalLumina.current.ink
        )
        PrimaryButton(
            if (publishing) "Đang đăng…" else "Chia sẻ", { onPublish(name.trim(), note.trim(), category) },
            Modifier.fillMaxWidth(), enabled = name.isNotBlank() && !publishing
        )
    }
}
