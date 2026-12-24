package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina

/** Mặt phẳng bo 12, không viền, không bóng. */
@Composable
fun LuminaCard(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
        Box(content = content)
    }
}

/** Nhãn nhỏ chỉ để đọc. */
@Composable
fun LuminaPill(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(10.dp), color = LocalLumina.current.fnKey) {
        Box(content = content)
    }
}

/**
 * Tờ kéo từ đáy lên, chỉ dùng trong app: nó mở cửa sổ riêng nên không được dùng trong bàn phím.
 * [dimBehind] false để nhìn rõ phần màn hình đang được chỉnh ở phía sau.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuminaSheet(
    title: String,
    onDismiss: () -> Unit,
    dimBehind: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalLumina.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = tokens.ink,
        scrimColor = if (dimBehind) Color.Black.copy(alpha = 0.4f) else Color.Transparent
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                title, style = MaterialTheme.typography.headlineMedium, color = tokens.ink,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).semantics { heading() }
            )
            content()
        }
    }
}
