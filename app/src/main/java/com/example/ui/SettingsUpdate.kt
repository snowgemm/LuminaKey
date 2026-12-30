package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.CrashLogEntry
import com.example.data.LuminaCrashGuard
import com.example.data.UpdateCheckResult
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SettingRow
import com.example.ui.components.SettingsTile
import com.example.ui.components.SwitchRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Phiên bản, cập nhật, tự bảo vệ và nhật ký lỗi. */
@Composable
internal fun UpdateCenterDetailSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val update by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val download by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    val ignoredVersion by viewModel.ignoredUpdateVersion.collectAsStateWithLifecycle()
    val crashState by LuminaCrashGuard.state.collectAsStateWithLifecycle()
    val button = Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth()

    LaunchedEffect(context) { LuminaCrashGuard.refresh(context) }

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
                            NoteText("Đã tải xong ${state.fileName}")
                            PrimaryButton("Cài đặt ngay", { viewModel.installDownloadedApk(context) }, button)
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
        SettingsTile(modifier = Modifier.testTag("crash_guard_tile")) {
            SettingRow("Tự bảo vệ và nhật ký lỗi", "Giữ bàn phím mở được và ghi lại lỗi trên máy")
            SwitchRow(
                title = "Chế độ tự bảo vệ (Safe Mode)",
                subtitle = "Dùng giao diện phẳng nhẹ, tắt hiệu ứng nặng để bàn phím và tab Giao diện luôn ổn định",
                checked = crashState.safeModeEnabled,
                onCheckedChange = { on ->
                    LuminaCrashGuard.setSafeMode(context, on)
                    viewModel.showSnackbar(
                        if (on) "Đã bật Chế độ tự bảo vệ (Safe Mode)." else "Đã tắt Chế độ tự bảo vệ."
                    )
                },
                modifier = Modifier.testTag("safe_mode_switch")
            )
            NoteText(
                when {
                    crashState.safeModeEnabled && crashState.autoTriggered ->
                        "Đã tự bật sau sự cố gần nhất để bàn phím không bị văng."
                    crashState.entries.isEmpty() ->
                        "Chưa ghi nhận lỗi nào trên máy này."
                    else ->
                        "Đã lưu ${crashState.entries.size} sự cố gần nhất trên máy (không lưu nội dung bạn gõ)."
                }
            )
            SecondaryButton(
                "Sao chép nhật ký lỗi",
                {
                    val report = LuminaCrashGuard.formatReport(context)
                    val copied = runCatching {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("LuminaKey Crash Log", report))
                        cm != null
                    }.getOrDefault(false)
                    viewModel.showSnackbar(
                        if (copied) "Đã sao chép nhật ký lỗi." else "Không thể sao chép nhật ký lỗi."
                    )
                },
                button.testTag("crash_log_copy_button")
            )
            if (crashState.entries.isNotEmpty()) {
                SecondaryButton(
                    "Xóa nhật ký lỗi",
                    {
                        LuminaCrashGuard.clearLogs(context)
                        viewModel.showSnackbar("Đã xóa nhật ký lỗi.")
                    },
                    button.testTag("crash_log_clear_button")
                )
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    crashState.entries.take(5).forEachIndexed { idx, entry ->
                        CrashLogEntryCard(
                            entry = entry,
                            modifier = Modifier.testTag("crash_log_entry_$idx")
                        )
                    }
                }
            }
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
            val validRepoPattern = remember { Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$") }
            LaunchedEffect(repo) {
                val trimmed = repo.trim()
                if (trimmed != prefs.updateRepoSlug && validRepoPattern.matches(trimmed)) {
                    kotlinx.coroutines.delay(600L)
                    viewModel.updateGboardFeaturePrefs { it.copy(updateRepoSlug = trimmed) }
                }
            }
            SettingRow("Kho GitHub", "Tự lưu ngay khi nhập đúng định dạng tên-chủ/tên-kho")
            PlainField(repo, { repo = it }, "tên-chủ/tên-kho", Modifier.padding(horizontal = 18.dp), singleLine = true)
            SecondaryButton(
                "Lưu kho", { viewModel.updateGboardFeaturePrefs { it.copy(updateRepoSlug = repo.trim()) } }, button,
                enabled = repo.isNotBlank() && repo.trim() != prefs.updateRepoSlug
            )
        }
    }
}

@Composable
private fun CrashLogEntryCard(
    entry: CrashLogEntry,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    var expanded by remember(entry.timestampMs, entry.source) { mutableStateOf(false) }
    val timeText = remember(entry.timestampMs) {
        runCatching { SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs)) }
            .getOrDefault("")
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.bed,
        border = BorderStroke(1.dp, tokens.hairline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (entry.fatal) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (entry.fatal) "VĂNG" else "ĐÃ CHẶN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (entry.fatal) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = entry.source,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.ink2
                )
            }
            Text(
                text = entry.summary.ifBlank { "Lỗi không xác định" },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.ink,
                maxLines = if (expanded) 10 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (expanded && entry.stackTrace.isNotBlank()) {
                Text(
                    text = entry.stackTrace.take(1200),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = tokens.ink2
                )
            }
        }
    }
}
