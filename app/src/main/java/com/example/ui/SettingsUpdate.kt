package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.UpdateCheckResult
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel

/**
 * Play-Policy-compliant In-App Update Center ("Cập nhật ngay trong app"):
 * Checks GitHub Releases API (`snowgemm/LuminaKey`) against BuildConfig.VERSION_NAME,
 * supports Pre-release/Beta toggles, downloads APK directly to Downloads via Android DownloadManager
 * with live progress & cancel, and offers safe ACTION_VIEW fallback to GitHub Releases.
 */
@Composable
internal fun UpdateCenterDetailSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val updateState by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val downloadState by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    var repoDraft by remember(featurePrefs.updateRepoSlug) { mutableStateOf(featurePrefs.updateRepoSlug) }
    var showChangelogDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LuminaKey v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Mã bản dựng: ${BuildConfig.VERSION_CODE} • Kho: ${featurePrefs.updateRepoSlug}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    when (val res = updateState) {
                        UpdateCheckResult.Idle -> {
                            Text(
                                text = "Nhấn nút bên dưới để kiểm tra phiên bản mới nhất của LuminaKey trên GitHub Releases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        UpdateCheckResult.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Đang kiểm tra bản phát hành mới...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        is UpdateCheckResult.UpToDate -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ShieldEmerald.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ShieldEmerald
                                    )
                                    Column {
                                        Text(
                                            text = "Bạn đang dùng bản mới nhất (v${res.currentVersion})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = res.checkedAtLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        is UpdateCheckResult.UpdateAvailable -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Có bản cập nhật mới: v${res.latestVersion}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (res.isPreRelease) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            ) {
                                                Text(
                                                    text = "Beta",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "${res.releaseTitle}${if (res.publishedDate.isNotBlank()) " • ${res.publishedDate}" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (res.apkFileName != null) {
                                        val sizeLabel = if (res.apkSizeBytes > 0L) {
                                            val mb = res.apkSizeBytes / (1024.0 * 1024.0)
                                            " (%.1f MB)".format(mb)
                                        } else ""
                                        Text(
                                            text = "Tệp APK: ${res.apkFileName}$sizeLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Text(
                                        text = res.releaseNotes.take(260),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (res.releaseNotes.length > 120) {
                                        TextButton(
                                            onClick = { showChangelogDialog = true },
                                            modifier = Modifier.testTag("view_full_changelog_button")
                                        ) {
                                            Text("Xem chi tiết thay đổi (Changelog)")
                                        }
                                    }

                                    if (showChangelogDialog) {
                                        AlertDialog(
                                            onDismissRequest = { showChangelogDialog = false },
                                            title = {
                                                Text(
                                                    text = "LuminaKey v${res.latestVersion}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            text = {
                                                Column(
                                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "${res.releaseTitle}${if (res.publishedDate.isNotBlank()) " • ${res.publishedDate}" else ""}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = res.releaseNotes.ifBlank { "Cải thiện hiệu năng và sửa lỗi." },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            },
                                            confirmButton = {
                                                if (res.apkDownloadUrl != null && downloadState !is ApkDownloadState.Downloading) {
                                                    Button(
                                                        onClick = {
                                                            showChangelogDialog = false
                                                            viewModel.startApkDownload(context)
                                                        }
                                                    ) {
                                                        Text("Tải cập nhật ngay")
                                                    }
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showChangelogDialog = false }) {
                                                    Text("Đóng")
                                                }
                                            }
                                        )
                                    }

                                    // Live APK DownloadManager State UI
                                    when (val dl = downloadState) {
                                        is ApkDownloadState.Downloading -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Đang tải ${dl.fileName}...",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    val mbDone = dl.downloadedBytes / (1024.0 * 1024.0)
                                                    val mbLabel = if (dl.totalBytes > 0L) {
                                                        val mbTotal = dl.totalBytes / (1024.0 * 1024.0)
                                                        "${dl.progressPercent}% (%.1f/%.1f MB)".format(mbDone, mbTotal)
                                                    } else {
                                                        "%.1f MB".format(mbDone)
                                                    }
                                                    Text(
                                                        text = mbLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                if (dl.totalBytes > 0L) {
                                                    LinearProgressIndicator(
                                                        progress = { (dl.progressPercent / 100f).coerceIn(0f, 1f) },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.cancelApkDownload(context) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("cancel_apk_download_button")
                                                ) {
                                                    Text("Hủy tải xuống")
                                                }
                                            }
                                        }
                                        is ApkDownloadState.Completed -> {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = ShieldEmerald.copy(alpha = 0.16f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Đã tải xong ${dl.fileName} vào thư mục Tải xuống (Downloads).",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Button(
                                                        onClick = { viewModel.openDownloadsFolder(context) },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("open_downloads_folder_button")
                                                    ) {
                                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("Mở thư mục Tải xuống để cài đặt")
                                                    }
                                                }
                                            }
                                        }
                                        is ApkDownloadState.Failed -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = dl.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                        ApkDownloadState.Idle -> {}
                                    }

                                    if (res.apkDownloadUrl != null && downloadState !is ApkDownloadState.Downloading) {
                                        Button(
                                            onClick = { viewModel.startApkDownload(context) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("download_apk_direct_button")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Tải APK v${res.latestVersion} trực tiếp")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(res.releasePageUrl)).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("open_release_download_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Mở trang GitHub Release")
                                    }
                                }
                            }
                        }
                        is UpdateCheckResult.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = res.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (repoDraft.isNotBlank() && repoDraft != featurePrefs.updateRepoSlug) {
                                viewModel.updateGboardFeaturePrefs { it.copy(updateRepoSlug = repoDraft.trim()) }
                            }
                            viewModel.checkForAppUpdates(BuildConfig.VERSION_NAME, silentIfUpToDate = false)
                        },
                        enabled = updateState !is UpdateCheckResult.Checking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("check_updates_now_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kiểm tra cập nhật ngay")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tự động kiểm tra khi mở ứng dụng",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hiển thị thẻ thông báo khi có bản phát hành mới",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = featurePrefs.autoCheckUpdates,
                            onCheckedChange = { checked ->
                                viewModel.updateGboardFeaturePrefs { it.copy(autoCheckUpdates = checked) }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bao gồm bản thử nghiệm (Pre-release / Beta)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Nhận sớm các bản cập nhật thử nghiệm từ GitHub Releases",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = featurePrefs.includePreReleases,
                            onCheckedChange = { checked ->
                                viewModel.updateGboardFeaturePrefs { it.copy(includePreReleases = checked) }
                            },
                            modifier = Modifier.testTag("include_prereleases_switch")
                        )
                    }

                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text("Kho GitHub Releases (owner/repo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
