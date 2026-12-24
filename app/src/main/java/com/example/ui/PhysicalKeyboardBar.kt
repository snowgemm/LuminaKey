package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina

/** Thanh mỏng thay cho hàng phím khi cắm bàn phím rời. */
@Composable
internal fun PhysicalKeyboardBar(typing: String, keysShown: Boolean, onToggleInputMethod: () -> Unit, onToggleKeys: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp).testTag("physical_keyboard_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            typing, style = MaterialTheme.typography.labelMedium, color = LocalLumina.current.ink,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        BarButton("Đổi Telex/VNI", onToggleInputMethod)
        BarButton(if (keysShown) "Ẩn phím" else "Hiện phím", onToggleKeys, Modifier.testTag("physical_toggle_keys"))
    }
}

@Composable
private fun BarButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    TouchTarget(onClick, modifier, Modifier.background(tokens.round)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = tokens.ink, maxLines = 1)
    }
}
