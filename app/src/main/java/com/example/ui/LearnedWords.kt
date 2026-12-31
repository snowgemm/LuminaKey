package com.example.ui

import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.components.SecondaryButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PersonalDictionarySyncStatus
import com.example.ui.components.ChoiceChip
import com.example.ui.components.SettingRow
import com.example.viewmodel.LuminaViewModel

/** Từ bàn phím đã học và từ được giữ nguyên. Chạm một từ để gỡ. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalLearnedWords(viewModel: LuminaViewModel) {
    val learned by viewModel.learnedWords.collectAsStateWithLifecycle()
    val keepRaw by viewModel.keepRawWords.collectAsStateWithLifecycle()
    val syncStatus by viewModel.personalDictionarySyncStatus.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val signedIn = remember { com.example.data.currentFirebaseUser() != null }
    var query by rememberSaveable { mutableStateOf("") }
    val wanted = SettingsIndex.plain(query.trim())
    val sorted = remember(learned, wanted) {
        learned.entries.filter { wanted.isEmpty() || wanted in SettingsIndex.plain(it.key) }.sortedByDescending { it.value }.take(if (wanted.isEmpty()) 24 else 60).map { it.key }
    }
    var forgetting by remember { mutableStateOf<String?>(null) }
    val fresh = query.trim().let { it.length >= 2 && it !in learned }
    val syncCaption = when (val st = syncStatus) {
        PersonalDictionarySyncStatus.Syncing -> "Đang đồng bộ từ đã học"
        is PersonalDictionarySyncStatus.Synced -> "Đã đồng bộ với Google"
        is PersonalDictionarySyncStatus.Paused -> st.reason
        PersonalDictionarySyncStatus.LocalOnly -> if (signedIn && featurePrefs.syncLearnedWordsEnabled) {
            "Sẵn sàng đồng bộ với Google"
        } else {
            "Chỉ lưu trên máy"
        }
    }

    SettingRow(
        "Từ đã học",
        if (learned.isEmpty() && keepRaw.isEmpty()) "Chưa có từ nào, $syncCaption" else "Có ${learned.size} từ, chạm một từ để gỡ. $syncCaption"
    )
    if (signedIn && featurePrefs.syncLearnedWordsEnabled) {
        SecondaryButton(
            text = if (syncStatus == PersonalDictionarySyncStatus.Syncing) "Đang đồng bộ" else "Đồng bộ ngay",
            onClick = { viewModel.syncPersonalDictionary(force = true, announceResult = true) },
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth().testTag("sync_learned_words_now_button")
        )
    }
    PlainField(query, { query = it.take(36) }, "Tìm hoặc thêm một từ", Modifier.padding(horizontal = 18.dp, vertical = 4.dp), singleLine = true)
    if (fresh) {
        SecondaryButton("Thêm \"${query.trim()}\"", {
            viewModel.addLearnedWord(query)
            query = ""
        }, Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth())
    }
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
