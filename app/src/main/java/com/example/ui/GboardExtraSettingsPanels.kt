package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ApkDownloadState
import com.example.data.ClipboardImageStore
import com.example.data.KeyboardVisualStyle
import com.example.data.UpdateCheckResult
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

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

/**
 * Keyboard Visual Style & Custom Wallpaper picker card shown at the top of Theme settings.
 */
@Composable
internal fun KeyboardAppearanceCustomizerCard(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val currentStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(context, uri)
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Phong cách & Ảnh nền bàn phím",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyboardVisualStyle.entries.forEach { style ->
                    FilterChip(
                        selected = currentStyle == style,
                        onClick = {
                            if (style == KeyboardVisualStyle.CUSTOM_WALLPAPER && featurePrefs.wallpaperImagePath.isBlank()) {
                                wallpaperPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                viewModel.updateGboardFeaturePrefs { it.copy(visualStyle = style.name) }
                            }
                        },
                        label = { Text(style.label) },
                        modifier = Modifier.testTag("visual_style_${style.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_keyboard_wallpaper_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chọn ảnh nền")
                }
                if (featurePrefs.wallpaperImagePath.isNotBlank()) {
                    OutlinedButton(
                        onClick = { viewModel.clearCustomWallpaper() },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Bỏ ảnh")
                    }
                }
            }

            if (featurePrefs.wallpaperImagePath.isNotBlank()) {
                val preview by produceState<Bitmap?>(initialValue = null, key1 = featurePrefs.wallpaperImagePath) {
                    value = withContext(Dispatchers.IO) {
                        ClipboardImageStore.decodeThumbnail(featurePrefs.wallpaperImagePath, 420)
                    }
                }
                val safePreview = preview
                if (safePreview != null && !safePreview.isRecycled) {
                    Image(
                        bitmap = safePreview.asImageBitmap(),
                        contentDescription = "Xem trước ảnh nền bàn phím",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Độ tối lớp phủ ảnh nền",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${(featurePrefs.wallpaperDimAlpha * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = featurePrefs.wallpaperDimAlpha.coerceIn(0.1f, 0.85f),
                        onValueChange = { alpha ->
                            viewModel.updateGboardFeaturePrefs { it.copy(wallpaperDimAlpha = alpha) }
                        },
                        valueRange = 0.1f..0.85f
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hiển thị viền phím",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tắt để dùng giao diện phím phẳng tối giản như Gboard",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = featurePrefs.showKeyBorders,
                    onCheckedChange = { checked ->
                        viewModel.updateGboardFeaturePrefs { it.copy(showKeyBorders = checked) }
                    }
                )
            }
        }
    }
}

/**
 * Image + Text Clipboard Manager, Custom Photo Stickers/GIFs Importer, and Scan Text OCR (zero storage permission!).
 */
@Composable
internal fun ClipboardMediaAndOcrSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val customStickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val customGifs by viewModel.customGifs.collectAsStateWithLifecycle()
    val ocrResult by viewModel.ocrResultText.collectAsStateWithLifecycle()
    val isScanningOcr by viewModel.isScanningOcr.collectAsStateWithLifecycle()
    var newPinText by rememberSaveable { mutableStateOf("") }

    val pinImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.pinImageToClipboard(context, uri, "Ảnh/QR ghim") }

    val ocrImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.scanTextFromImageUri(context, uri) }

    val stickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.importCustomSticker(context, uri) }

    val gifPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.importCustomGif(context, uri) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Pinned Images & Text Clipboard Manager
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Clipboard Hình ảnh & Văn bản (${clipboardItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Ghim sẵn mã QR ngân hàng, số tài khoản hoặc câu mẫu để dán 1 chạm. Nhấn giữ thẻ để xóa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPinText,
                            onValueChange = { newPinText = it },
                            placeholder = { Text("Nhập văn bản cần ghim...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clipboard_manual_pin_input")
                        )
                        Button(
                            onClick = {
                                if (newPinText.isNotBlank()) {
                                    viewModel.addManualClipboardItem(newPinText.trim(), pinned = true)
                                    newPinText = ""
                                }
                            },
                            enabled = newPinText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("clipboard_manual_pin_button")
                        ) {
                            Text("Ghim")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                pinImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_clipboard_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ghim ảnh / QR")
                        }
                        if (clipboardItems.any { !it.isPinned }) {
                            OutlinedButton(
                                onClick = { viewModel.clearUnpinnedClipboardItems() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("clear_unpinned_clipboard_button")
                            ) {
                                Text("Xóa chưa ghim")
                            }
                        }
                    }

                    val imageClips = remember(clipboardItems) { clipboardItems.filter { it.isImage } }
                    if (imageClips.isNotEmpty()) {
                        @OptIn(ExperimentalFoundationApi::class)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            imageClips.take(3).forEach { clip ->
                                var showImgMenu by remember(clip.id) { mutableStateOf(false) }
                                val bmp by produceState<Bitmap?>(initialValue = null, key1 = clip.imagePath) {
                                    value = withContext(Dispatchers.IO) {
                                        clip.imagePath?.let { ClipboardImageStore.decodeThumbnail(it, 200) }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(82.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .combinedClickable(
                                            onClick = { viewModel.togglePinClipboardItem(clip.id) },
                                            onLongClick = { showImgMenu = true }
                                        )
                                ) {
                                    val safeBmp = bmp
                                    if (safeBmp != null && !safeBmp.isRecycled) {
                                        Image(
                                            bitmap = safeBmp.asImageBitmap(),
                                            contentDescription = clip.text,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showImgMenu,
                                        onDismissRequest = { showImgMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (clip.isPinned) "Bỏ ghim ảnh" else "Ghim ảnh") },
                                            onClick = {
                                                showImgMenu = false
                                                viewModel.togglePinClipboardItem(clip.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Xóa ảnh", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showImgMenu = false
                                                viewModel.deleteClipboardItem(clip.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val textClips = remember(clipboardItems) { clipboardItems.filter { !it.isImage } }
                    if (textClips.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        @OptIn(ExperimentalFoundationApi::class)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            textClips.take(8).forEach { clip ->
                                var showClipMenu by remember(clip.id) { mutableStateOf(false) }
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (clip.isPinned) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { viewModel.togglePinClipboardItem(clip.id) },
                                                onLongClick = { showClipMenu = true }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = clip.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { viewModel.togglePinClipboardItem(clip.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = if (clip.isPinned) "Bỏ ghim" else "Ghim",
                                                    tint = if (clip.isPinned) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showClipMenu,
                                        onDismissRequest = { showClipMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (clip.isPinned) "Bỏ ghim" else "Ghim mục này") },
                                            onClick = {
                                                showClipMenu = false
                                                viewModel.togglePinClipboardItem(clip.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Xóa mục này", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showClipMenu = false
                                                viewModel.deleteClipboardItem(clip.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quét chữ từ ảnh (OCR)
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Quét chữ từ ảnh (OCR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Chọn ảnh chụp tài liệu, hóa đơn hoặc tin nhắn để trích xuất chữ tiếng Việt có dấu và tự lưu vào Clipboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            ocrImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isScanningOcr,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_text_ocr_button")
                    ) {
                        if (isScanningOcr) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang trích xuất chữ...")
                        } else {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Chọn ảnh để quét văn bản")
                        }
                    }
                    if (ocrResult.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = ocrResult,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Custom Stickers & Imported GIFs
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GifBox, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Hình dán & GIF tùy chỉnh (${customStickers.size + customGifs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Ngoài bộ Sticker Việt Nam & GIF động có sẵn, bạn có thể nhập thêm ảnh cá nhân hoặc tệp GIF yêu thích vào ngăn biểu cảm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                stickerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Thêm Hình dán")
                        }
                        OutlinedButton(
                            onClick = {
                                gifPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Nhập tệp GIF")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Displays locally learned personal dictionary words with 1-tap forget chips.
 * Collapsible so ShortcutsTab below always has generous viewport space.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalLearnedWordsCard(viewModel: LuminaViewModel) {
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val sorted = remember(learnedWords) {
        learnedWords.entries.sortedByDescending { it.value }.take(24)
    }

    if (sorted.isEmpty()) return

    var expanded by rememberSaveable { mutableStateOf(sorted.size <= 6) }

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Từ vựng cá nhân đã học (${learnedWords.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Thu gọn" else "Mở rộng",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Text(
                    text = "Nhấn giữ một từ để quên khỏi từ điển cá nhân.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalFoundationApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sorted.forEach { (word, count) ->
                        var showForget by remember(word) { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { showForget = true }
                                    )
                            ) {
                                Text(
                                    text = "$word ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showForget,
                                onDismissRequest = { showForget = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Quên từ \"$word\"", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showForget = false
                                        viewModel.removeLearnedWord(word)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
