package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DictionaryPackInfo
import com.example.data.DictionaryPackManager
import com.example.data.InputMethodMode
import com.example.engine.KeyboardLanguage
import com.example.ui.components.LuminaCard
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.components.ValueRow
import com.example.ui.options.Choices
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.saver
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun TypingStyleScreen(viewModel: LuminaViewModel, focus: String?, onOpenLanguages: () -> Unit) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val methods = InputMethodMode.entries

    ScrollScreen {
        LuminaCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
            SegmentedControl(
                options = methods.map { it.label },
                selectedIndex = methods.indexOf(InputMethodMode.fromRaw(settings.inputMethod)),
                onSelect = { index -> viewModel.updateSettings { it.copy(inputMethod = methods[index].name) } },
                modifier = Modifier.padding(10.dp).testTag("typing_method")
            )
        }
        OptionTiles(OptionCatalog.of(SettingsGroup.TYPING), Choices(settings, prefs), viewModel.saver(), focus, moreTag = "typing_more")
        SettingsTile {
            ValueRow(
                "Ngôn ngữ và Kho từ điển",
                prefs.enabledLanguages.map { KeyboardLanguage.fromCode(it).shortName() }.distinct().joinToString(", "),
                onOpenLanguages
            )
        }
    }
}

@Composable
internal fun LanguagesScreen(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val installedIds by DictionaryPackManager.installedPackIds.collectAsStateWithLifecycle()
    var catalog by remember { mutableStateOf(DictionaryPackManager.defaultCatalog) }
    var busyPackId by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var usedKb by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            DictionaryPackManager.refreshInstalledAndLoad(context)
            usedKb = DictionaryPackManager.installedStorageKb(context)
        }
        catalog = DictionaryPackManager.fetchCatalog()
    }

    ScrollScreen {
        Text(
            "Giữ phím cách trên bàn phím để đổi qua lại giữa các ngôn ngữ đang bật.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalLumina.current.ink2,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        SettingsTile {
            KeyboardLanguage.entries.forEach { language ->
                val enabled = language.code in prefs.enabledLanguages
                SwitchRow(
                    language.displayName,
                    if (language.code == prefs.activeLanguageCode) "Đang dùng" else null,
                    enabled,
                    {
                        val turningOn = !enabled
                        viewModel.toggleEnabledLanguage(language.code)
                        if (turningOn) {
                            scope.launch(Dispatchers.IO) {
                                val downloaded = DictionaryPackManager.autoDownloadLanguagePackIfNeeded(context, language.code)
                                if (downloaded) {
                                    usedKb = DictionaryPackManager.installedStorageKb(context)
                                }
                            }
                        }
                    }
                )
            }
        }

        // Kho gói từ điển tải theo nhu cầu (giữ APK nhẹ, bền vững qua cập nhật)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(
                "Gói từ điển mở rộng (${installedIds.size} gói, ${usedKb} KB)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LocalLumina.current.ink
            )
            Text(
                "Chỉ tải ngôn ngữ hoặc chủ đề bạn cần để giữ app nhẹ và tiết kiệm bộ nhớ. Xóa bất kỳ lúc nào.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalLumina.current.ink2,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (!statusMsg.isNullOrBlank()) {
                Text(
                    statusMsg!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        SettingsTile {
            catalog.forEach { pack ->
                DictionaryPackRow(
                    pack = pack,
                    installed = pack.id in installedIds,
                    busy = busyPackId == pack.id,
                    onDownload = {
                        if (busyPackId != null) return@DictionaryPackRow
                        busyPackId = pack.id
                        statusMsg = null
                        scope.launch {
                            val res = DictionaryPackManager.downloadPack(context, pack)
                            usedKb = withContext(Dispatchers.IO) { DictionaryPackManager.installedStorageKb(context) }
                            statusMsg = if (res.isSuccess) {
                                "Đã tải ${pack.title}"
                            } else {
                                "Chưa tải được ${pack.title}. Kiểm tra mạng rồi thử lại nhé."
                            }
                            busyPackId = null
                        }
                    },
                    onDelete = {
                        DictionaryPackManager.deletePack(context, pack.id)
                        usedKb = DictionaryPackManager.installedStorageKb(context)
                        statusMsg = "Đã xóa ${pack.title}"
                    }
                )
            }
        }
    }
}

@Composable
private fun DictionaryPackRow(
    pack: DictionaryPackInfo,
    installed: Boolean,
    busy: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalLumina.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("dict_pack_${pack.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pack.title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.ink
            )
            Text(
                text = "${pack.subtitle} (${pack.sizeKb} KB)" + if (installed) " - Đã tải" else "",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.ink2
            )
        }
        Spacer(Modifier.width(8.dp))
        when {
            busy -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            installed -> IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("dict_delete_${pack.id}")
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Xóa ${pack.title}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
            else -> IconButton(
                onClick = onDownload,
                modifier = Modifier.testTag("dict_download_${pack.id}")
            ) {
                Icon(
                    Icons.Outlined.CloudDownload,
                    contentDescription = "Tải ${pack.title}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun KeyboardLanguage.shortName(): String = displayName.substringBefore(" (")
