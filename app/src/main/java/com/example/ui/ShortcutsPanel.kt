package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TextShortcut
import com.example.ui.components.PanelHeader
import com.example.ui.theme.LocalLumina

@Composable
internal fun QuickShortcutsDrawer(
    shortcuts: List<TextShortcut>,
    onInsertShortcut: (String) -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalLumina.current
    val active = remember(shortcuts) { shortcuts.filter { it.enabled } }
    Column(Modifier.fillMaxSize()) {
        PanelHeader("Gõ tắt", onClose)
        if (active.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Chưa có từ gõ tắt. Thêm trong app LuminaKey, mục Gõ tắt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.ink2,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(active, key = { it.id.ifEmpty { it.trigger } }) { item ->
                    Surface(
                        onClick = { onInsertShortcut(item.expansion) },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.key,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(item.trigger, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1)
                            Text(
                                item.expansion,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.ink2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
