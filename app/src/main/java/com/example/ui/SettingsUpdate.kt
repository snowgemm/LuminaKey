package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.UpdateCheckResult
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.viewmodel.LuminaViewModel

/** Phiên bản và cập nhật. */
@Composable
internal fun UpdateCenterDetailSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val update by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val download by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    ScrollScreen {
        SettingsTile {
            SettingRow("LuminaKey ${BuildConfig.VERSION_NAME}", "Bản dựng ${BuildConfig.VERSION_CODE}")
            when (val result = update) {
                UpdateCheckResult.Idle -> {}
                UpdateCheckResult.Checking -> NoteText("Đang kiểm tra bản mới…")
                is UpdateCheckResult.UpToDate -> NoteText("Bạn đang dùng bản mới nhất")
                is UpdateCheckResult.Error -> NoteText(result.message)
                is UpdateCheckResult.UpdateAvailable -> {
                    SettingRow(
                        "Có bản mới ${result.latestVersion}" + if (result.isPreRelease) " (thử nghiệm)" else "",
                        result.releaseTitle
                    )
                    if (result.releaseNotes.isNotBlank()) NoteText(result.releaseNotes.replace(Regex("[*`#]+"), ""))
                    when (val state = download) {
                        is ApkDownloadState.Downloading -> {
                            NoteText(if (state.waitingForNetwork) "Đang chờ mạng, đã tải ${state.sizeLabel}" else "Đang tải ${state.sizeLabel}")
                            SecondaryButton("Hủy tải", { viewModel.cancelApkDownload(context) }, button)
                        }
                        is ApkDownloadState.Completed -> {
                            NoteText("Đã tải xong ${state.fileName} vào thư mục Tải xuống")
                            PrimaryButton("Mở thư mục để cài", { viewModel.openDownloadsFolder(context) }, button)
                        }
                        else -> {
                            if (state is ApkDownloadState.Failed) NoteText(state.message)
                            if (result.apkDownloadUrl != null) {
                                PrimaryButton("Tải bản mới", { viewModel.startApkDownload(context) }, button)
                            }
                        }
                    }
                    SecondaryButton("Mở trang tải trên GitHub", {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(result.releasePageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }, button)
                }
            }
            SecondaryButton(
                "Kiểm tra bản mới",
                { viewModel.checkForAppUpdates(BuildConfig.VERSION_NAME, silentIfUpToDate = false) },
                button,
                enabled = update !is UpdateCheckResult.Checking
            )
        }
        SettingsTile {
            SwitchRow("Tự kiểm tra khi mở app", "Báo khi có bản mới", prefs.autoCheckUpdates, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(autoCheckUpdates = on) }
            })
        }
        MoreOptions {
            SwitchRow("Nhận cả bản thử nghiệm", "Dùng sớm tính năng mới, có thể còn lỗi", prefs.includePreReleases, { on ->
                viewModel.updateGboardFeaturePrefs { it.copy(includePreReleases = on) }
            })
            var repo by remember(prefs.updateRepoSlug) { mutableStateOf(prefs.updateRepoSlug) }
            SettingRow("Kho GitHub", "Nơi tải bản mới")
            PlainField(repo, { repo = it }, "tên-chủ/tên-kho", Modifier.padding(horizontal = 18.dp), singleLine = true)
            SecondaryButton(
                "Lưu kho", { viewModel.updateGboardFeaturePrefs { it.copy(updateRepoSlug = repo.trim()) } }, button,
                enabled = repo.isNotBlank() && repo.trim() != prefs.updateRepoSlug
            )
        }
    }
}
