package com.example.ui

import androidx.compose.material3.TextButton
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ClipboardImageStore
import com.example.data.KeyboardVisualStyle
import com.example.ui.theme.LiquidGlassCard
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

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
 * Displays locally learned personal dictionary words with 1-tap forget chips.
 * Collapsible so ShortcutsTab below always has generous viewport space.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalLearnedWordsCard(viewModel: LuminaViewModel) {
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val keepRawWords by viewModel.keepRawWords.collectAsStateWithLifecycle()
    val sorted = remember(learnedWords) {
        learnedWords.entries.sortedByDescending { it.value }.take(24)
    }

    if (sorted.isEmpty() && keepRawWords.isEmpty()) return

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
                if (keepRawWords.isNotEmpty()) {
                    Text("Giữ nguyên, không bỏ dấu (chạm để gỡ):", style = MaterialTheme.typography.labelSmall)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        keepRawWords.sorted().forEach { word ->
                            TextButton(onClick = { viewModel.removeKeepRawWord(word) }) { Text(word) }
                        }
                    }
                }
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
