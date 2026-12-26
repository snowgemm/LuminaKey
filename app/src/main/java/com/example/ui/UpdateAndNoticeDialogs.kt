package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ApkDownloadState
import com.example.data.AppAnnouncement
import com.example.data.UpdateCheckResult
import com.example.data.UpdateChecker
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import java.util.Locale

/** Hiển thị nhật ký thay đổi phân nhóm Thêm mới, Cập nhật, Loại bỏ và Thay đổi khác. */
@Composable
internal fun ReleaseChangelogCard(
    rawNotes: String,
    modifier: Modifier = Modifier
) {
    val sections = remember(rawNotes) { UpdateChecker.parseReleaseNotes(rawNotes) }
    val lumina = LocalLumina.current
    if (sections.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        sections.forEach { section ->
            val (badgeBg, badgeFg) = when (section.category) {
                UpdateChecker.ReleaseNoteCategory.ADDED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                UpdateChecker.ReleaseNoteCategory.UPDATED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                UpdateChecker.ReleaseNoteCategory.REMOVED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                UpdateChecker.ReleaseNoteCategory.OTHER -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                UpdateChecker.ReleaseNoteCategory.GENERAL -> lumina.fnKey to lumina.ink
            }
            Surface(
                color = lumina.fnKey,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = section.category.titleVi,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    section.items.forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(lumina.ink2)
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = lumina.ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Hộp thoại cập nhật kiểu Zalith: phiên bản, nhật ký 4 nhóm, tiến trình tải và các nút điều khiển rõ ràng. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ZalithUpdateDialog(
    update: UpdateCheckResult.UpdateAvailable,
    downloadState: ApkDownloadState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenDownloads: () -> Unit,
    onIgnoreVersion: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lumina = LocalLumina.current
    val sizeMbLabel = remember(update.apkSizeBytes) {
        if (update.apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", update.apkSizeBytes / (1024.0 * 1024.0))
        } else {
            ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = lumina.key,
            border = BorderStroke(1.dp, lumina.hairline),
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("zalith_update_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = "Cập nhật ứng dụng",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (update.isPreRelease) "Có bản thử nghiệm mới" else "Có bản cập nhật mới",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = lumina.ink
                        )
                        val meta = buildList {
                            add("${update.currentVersion} -> ${update.latestVersion}")
                            if (update.publishedDate.isNotBlank()) add(update.publishedDate)
                            if (sizeMbLabel.isNotBlank()) add(sizeMbLabel)
                        }.joinToString(", ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = lumina.ink2
                        )
                    }
                }

                if (update.releaseNotes.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        ReleaseChangelogCard(rawNotes = update.releaseNotes)
                    }
                } else {
                    Text(
                        text = update.releaseTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = lumina.ink2
                    )
                }

                when (downloadState) {
                    is ApkDownloadState.Downloading -> {
                        val animatedProgress by animateFloatAsState(
                            targetValue = (downloadState.progressPercent / 100f).coerceIn(0f, 1f),
                            animationSpec = tween(220),
                            label = "apk_download_progress"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (downloadState.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                            val pct = if (downloadState.totalBytes > 0L) {
                                "${downloadState.progressPercent.coerceIn(0, 100)}%"
                            } else {
                                ""
                            }
                            val statusText = if (downloadState.waitingForNetwork) {
                                "Đang chờ mạng, đã tải ${downloadState.sizeLabel}"
                            } else if (pct.isNotEmpty()) {
                                "Đang tải ${downloadState.sizeLabel} ($pct)"
                            } else {
                                "Đang tải ${downloadState.sizeLabel}"
                            }
                            Text(statusText, style = MaterialTheme.typography.bodySmall, color = lumina.ink2)
                        }
                        SecondaryButton(
                            text = "Hủy tải",
                            onClick = onCancelDownload,
                            modifier = Modifier.fillMaxWidth().testTag("update_dialog_cancel_download")
                        )
                    }
                    is ApkDownloadState.Completed -> {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Đã tải xong ${downloadState.fileName} vào thư mục Tải xuống. Mở thư mục để chạm cài đặt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        PrimaryButton(
                            text = "Mở thư mục để cài",
                            onClick = onOpenDownloads,
                            modifier = Modifier.fillMaxWidth().testTag("update_dialog_open_downloads")
                        )
                    }
                    else -> {
                        if (downloadState is ApkDownloadState.Failed) {
                            Text(
                                text = downloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (update.apkDownloadUrl != null) {
                            PrimaryButton(
                                text = "Tải bản mới",
                                onClick = onStartDownload,
                                modifier = Modifier.fillMaxWidth().testTag("update_dialog_download")
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(update.releasePageUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.testTag("update_dialog_open_github")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = lumina.ink2
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("GitHub", color = lumina.ink2)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = onIgnoreVersion,
                            modifier = Modifier.testTag("update_dialog_ignore")
                        ) {
                            Text("Bỏ qua bản này", color = lumina.ink2)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("update_dialog_later")
                        ) {
                            Text("Để sau", color = lumina.ink)
                        }
                    }
                }
            }
        }
    }
}

/** Hộp thoại thông báo từ xa do trang quản trị phát khi người dùng mở app. */
@Composable
internal fun RemoteAnnouncementDialog(
    announcement: AppAnnouncement,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lumina = LocalLumina.current
    val safeUrl = remember(announcement.actionUrl) { announcement.safeActionUrl() }
    val (icon, badgeBg, badgeFg, typeLabel) = when (announcement.type.lowercase(Locale.ROOT)) {
        "celebration" -> Quadruple(
            Icons.Outlined.Celebration,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Tin vui"
        )
        "warning" -> Quadruple(
            Icons.Outlined.WarningAmber,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Lưu ý"
        )
        "error", "maintenance" -> Quadruple(
            Icons.Outlined.ErrorOutline,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            if (announcement.type.equals("maintenance", ignoreCase = true)) "Bảo trì" else "Thông báo quan trọng"
        )
        else -> Quadruple(
            Icons.Outlined.Campaign,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Thông báo"
        )
    }

    Dialog(
        onDismissRequest = { if (announcement.dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = announcement.dismissible,
            dismissOnClickOutside = announcement.dismissible,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = lumina.key,
            border = BorderStroke(1.dp, lumina.hairline),
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .testTag("remote_announcement_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = typeLabel, tint = badgeFg, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg
                        )
                        Text(
                            text = announcement.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = lumina.ink
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = announcement.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = lumina.ink
                    )
                }

                if (safeUrl != null) {
                    PrimaryButton(
                        text = announcement.actionLabel.ifBlank { "Mở liên kết" },
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("announcement_action_button")
                    )
                }

                if (announcement.dismissible || safeUrl == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("announcement_dismiss_button")
                        ) {
                            Text("Đã hiểu", color = lumina.ink)
                        }
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
