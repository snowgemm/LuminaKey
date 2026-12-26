package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
    val ignoredVersion by viewModel.ignoredUpdateVersion.collectAsStateWithLifecycle()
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
                    if (result.releaseNotes.isNotBlank()) {
                        ReleaseChangelogCard(
                            rawNotes = result.releaseNotes,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                    when (val state = download) {
                        is ApkDownloadState.Downloading -> {
                            val animatedProgress by animateFloatAsState(
                                targetValue = (state.progressPercent / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(220),
                                label = "settings_apk_progress"
                            )
                            if (state.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .padding(horizontal = 18.dp, vertical = 4.dp)
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .padding(horizontal = 18.dp, vertical = 4.dp)
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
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
                    SecondaryButton(
                        "Xem hộp thoại cập nhật",
                        { viewModel.openUpdateDialog() },
                        button.testTag("settings_open_update_dialog")
                    )
                    SecondaryButton("Mở trang tải trên GitHub", {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(result.releasePageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }, button)
                }
            }
            if (ignoredVersion.isNotBlank()) {
                NoteText("Đang ẩn thông báo tự động cho bản $ignoredVersion.")
                SecondaryButton(
                    "Hiện lại thông báo bản $ignoredVersion",
                    { viewModel.clearIgnoredUpdateVersion() },
                    button
                )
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
