package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ChoiceChip
import com.example.ui.components.SettingRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

/** Từ bàn phím đã học và từ được giữ nguyên. Chạm một từ để gỡ. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalLearnedWords(viewModel: LuminaViewModel) {
    val learned by viewModel.learnedWords.collectAsStateWithLifecycle()
    val keepRaw by viewModel.keepRawWords.collectAsStateWithLifecycle()
    val sorted = remember(learned) { learned.entries.sortedByDescending { it.value }.take(24).map { it.key } }
    var forgetting by remember { mutableStateOf<String?>(null) }

    SettingRow("Từ đã học", if (sorted.isEmpty() && keepRaw.isEmpty()) "Chưa có từ nào" else "Chạm một từ để gỡ")
    @Composable
    fun words(list: List<String>, onClick: (String) -> Unit) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            list.forEach { word -> ChoiceChip(word, false, { onClick(word) }) }
        }
    }
    if (keepRaw.isNotEmpty()) {
        NoteText("Giữ nguyên, không bỏ dấu")
        words(keepRaw.sorted()) { viewModel.removeKeepRawWord(it) }
    }
    if (sorted.isNotEmpty()) words(sorted) { forgetting = it }
    forgetting?.let { word ->
        ConfirmDialog("Quên từ \"$word\"?", "Bàn phím sẽ không gợi ý từ này nữa.", "Quên", { viewModel.removeLearnedWord(word) }) {
            forgetting = null
        }
    }
}
