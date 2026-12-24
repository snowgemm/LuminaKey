package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ai.OpenRouterClient
import com.example.data.APP_OWNER_EMAIL
import com.example.data.AiProviderMode
import com.example.data.CuratedPresets
import com.example.data.DevicePerformanceInspector
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyFontStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeySoundProfile
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.PerformanceTier
import com.example.data.ThemeMode
import com.example.data.UpdateCheckResult
import com.example.data.signOutUser
import com.example.engine.KeyboardLanguage
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.ImeStatus
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.QuickSettingsProfile
import com.example.viewmodel.SettingsSectionId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

enum class GboardSettingCategory(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    LANGUAGES("Ngôn ngữ & Bộ gõ (10 ngôn ngữ)", Icons.Rounded.Language, "gboard_cat_languages"),
    THEME("Giao diện, Font & Liquid Glass", Icons.Rounded.Palette, "gboard_cat_theme"),
    PREFERENCES("Tùy chọn, Cử chỉ & Layout", Icons.Rounded.Tune, "gboard_cat_preferences"),
    TEXT_CORRECTION("Autocorrect, Emoji & Trợ lý AI", Icons.Rounded.Spellcheck, "gboard_cat_correction"),
    CLIPBOARD_MEDIA("Clipboard, Sticker & OCR", Icons.Rounded.ContentPaste, "gboard_cat_clipboard"),
    DICTIONARY("Từ điển cá nhân & Gõ tắt", Icons.AutoMirrored.Rounded.Shortcut, "gboard_cat_dictionary"),
    PRIVACY_PERFORMANCE("Hiệu năng Máy yếu & Bảo mật", Icons.Rounded.Speed, "gboard_cat_privacy"),
    UPDATE_CENTER("Cập nhật trong ứng dụng", Icons.Rounded.SystemUpdate, "gboard_cat_update")
}

@Composable
fun SettingsTab(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val updateState by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val shortcutsState by viewModel.activeShortcutsState.collectAsStateWithLifecycle()
    val shortcutCount = (shortcutsState as? DataUiState.Success)?.data?.size ?: 0
    val currentUser = remember { Firebase.auth.currentUser }

    var selectedCategory by rememberSaveable { mutableStateOf<GboardSettingCategory?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 700.dp

        if (isTwoPane) {
            val activeCategory = selectedCategory ?: GboardSettingCategory.LANGUAGES
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GboardSettingsCategoryList(
                    settings = settings,
                    featurePrefs = featurePrefs,
                    imeStatus = imeStatus,
                    updateState = updateState,
                    shortcutCount = shortcutCount,
                    userEmail = currentUser?.email ?: currentUser?.displayName,
                    selectedCategory = activeCategory,
                    onSelectCategory = { selectedCategory = it },
                    onApplyQuickProfile = viewModel::applyQuickSettingsProfile,
                    modifier = Modifier
                        .width(330.dp)
                        .fillMaxHeight()
                )
                GboardSettingDetailPane(
                    category = activeCategory,
                    viewModel = viewModel,
                    onSignedOut = onSignedOut,
                    showBackButton = false,
                    onBack = {},
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            BackHandler(enabled = selectedCategory != null) {
                selectedCategory = null
            }

            val current = selectedCategory
            if (current == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GboardSettingsCategoryList(
                        settings = settings,
                        featurePrefs = featurePrefs,
                        imeStatus = imeStatus,
                        updateState = updateState,
                        shortcutCount = shortcutCount,
                        userEmail = currentUser?.email ?: currentUser?.displayName,
                        selectedCategory = null,
                        onSelectCategory = { selectedCategory = it },
                        onApplyQuickProfile = viewModel::applyQuickSettingsProfile,
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxSize()
                    )
                }
            } else {
                GboardSettingDetailPane(
                    category = current,
                    viewModel = viewModel,
                    onSignedOut = onSignedOut,
                    showBackButton = true,
                    onBack = { selectedCategory = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GboardSettingsCategoryList(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    imeStatus: ImeStatus,
    updateState: UpdateCheckResult,
    shortcutCount: Int,
    userEmail: String?,
    selectedCategory: GboardSettingCategory?,
    onSelectCategory: (GboardSettingCategory) -> Unit,
    onApplyQuickProfile: (QuickSettingsProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val visualStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)
    val themeSummary = when (visualStyle) {
        KeyboardVisualStyle.CUSTOM_WALLPAPER -> "Ảnh nền tùy chọn"
        KeyboardVisualStyle.OLED_DARK -> "AMOLED Đen thuần"
        KeyboardVisualStyle.HIGH_CONTRAST -> "Tương phản cao"
        KeyboardVisualStyle.GBOARD_MATERIAL -> "Gboard Material You"
        KeyboardVisualStyle.LIQUID_GLASS -> {
            val preset = CuratedPresets.all.firstOrNull { it.id == settings.selectedPresetId }
            preset?.name ?: "Liquid Glass"
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "LuminaKey",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Cài đặt bàn phím chuẩn Gboard • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = { onSelectCategory(GboardSettingCategory.UPDATE_CENTER) },
                shape = RoundedCornerShape(14.dp),
                color = if (updateState is UpdateCheckResult.UpdateAvailable) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = if (updateState is UpdateCheckResult.UpdateAvailable) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (updateState is UpdateCheckResult.UpdateAvailable) {
                            "Có v${updateState.latestVersion}"
                        } else {
                            "Cập nhật"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (updateState is UpdateCheckResult.UpdateAvailable) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }
        }

        if (updateState is UpdateCheckResult.UpdateAvailable) {
            Surface(
                onClick = { onSelectCategory(GboardSettingCategory.UPDATE_CENTER) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_top_update_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Có bản cập nhật LuminaKey v${updateState.latestVersion}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Nhấn để xem thay đổi & tải APK trực tiếp trong ứng dụng",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Top System Keyboard Activation Status Card (replaces typing playground)
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (imeStatus.isSelectedDefault) ShieldEmerald.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (imeStatus.isSelectedDefault) Icons.Rounded.CheckCircle else Icons.Rounded.Keyboard,
                            contentDescription = null,
                            tint = if (imeStatus.isSelectedDefault) ShieldEmerald else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                imeStatus.isSelectedDefault -> "LuminaKey đang là bàn phím mặc định"
                                imeStatus.isEnabledInSystem -> "Đã bật trong hệ thống — hãy chọn LuminaKey"
                                else -> "Bật LuminaKey làm bàn phím hệ thống"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = userEmail ?: "Đã đồng bộ đám mây Google",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_enable_ime_button")
                    ) {
                        Text("1. Bật trong Cài đặt")
                    }
                    Button(
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_select_ime_button")
                    ) {
                        Text("2. Chọn LuminaKey")
                    }
                }
            }
        }

        // UX-First Quick Profiles (1-tap presets) + Live Test Box + Instant Search
        var settingsSearchQuery by rememberSaveable { mutableStateOf("") }
        var liveTestTypingText by rememberSaveable { mutableStateOf("") }

        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cấu hình nhanh 1 chạm & Gõ thử trực tiếp",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickSettingsProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplyQuickProfile(profile) },
                            label = { Text(profile.label) },
                            modifier = Modifier.testTag("quick_profile_${profile.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = liveTestTypingText,
                    onValueChange = { liveTestTypingText = it },
                    placeholder = { Text("Chạm vào đây để gõ thử bàn phím LuminaKey ngay...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        if (liveTestTypingText.isNotEmpty()) {
                            IconButton(onClick = { liveTestTypingText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Xóa ô gõ thử")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_live_typing_test_input")
                )
            }
        }

        OutlinedTextField(
            value = settingsSearchQuery,
            onValueChange = { settingsSearchQuery = it },
            placeholder = { Text("Tìm nhanh cài đặt (morse, rung, nổi, ảnh chụp, AI, backup...)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (settingsSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { settingsSearchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm cài đặt")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_instant_search_input")
        )

        // Gboard-style Categorized Settings Card
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val queryLower = settingsSearchQuery.trim().lowercase()
                val categoryKeywords = mapOf(
                    GboardSettingCategory.LANGUAGES to "tieng viet telex vni morse stylus ngon ngu recompose quay lai dau",
                    GboardSettingCategory.THEME to "giao dien kinh long liquid glass anh nen font mau chu nut phim",
                    GboardSettingCategory.PREFERENCES to "rung haptic am thanh luot glide chording noi floating tach doi split spacebar rollover palm lap trinh",
                    GboardSettingCategory.TEXT_CORRECTION to "tu sua autocorrect emoji ai openrouter firebase dich post correction tach tu",
                    GboardSettingCategory.CLIPBOARD_MEDIA to "bang nho clipboard anh chup man hinh screenshot ocr camera asl sticker gif",
                    GboardSettingCategory.DICTIONARY to "tu dien go tat snippet ca nhan",
                    GboardSettingCategory.PRIVACY_PERFORMANCE to "bao mat an danh pin may yeu lite sao luu backup json micro camera xoa du lieu",
                    GboardSettingCategory.UPDATE_CENTER to "cap nhat update apk github phien ban"
                )
                val items = listOf(
                    Triple(
                        GboardSettingCategory.LANGUAGES,
                        "${featurePrefs.enabledLanguages.size} ngôn ngữ bật · ${inputMode.label} · ${if (featurePrefs.modernTonePlacement) "Dấu kiểu mới" else "Dấu kiểu cũ"}",
                        MaterialTheme.colorScheme.primary
                    ),
                    Triple(
                        GboardSettingCategory.THEME,
                        "$themeSummary · ${if (featurePrefs.showKeyBorders) "Có viền phím" else "Không viền"}",
                        MaterialTheme.colorScheme.tertiary
                    ),
                    Triple(
                        GboardSettingCategory.PREFERENCES,
                        "Cao ${(settings.keyboardHeightScale * 100).roundToInt()}% · ${if (featurePrefs.floatingKeyboardMode) "Nổi tự do" else if (featurePrefs.splitKeyboardMode) "Tách đôi" else "Chuẩn"}",
                        MaterialTheme.colorScheme.secondary
                    ),
                    Triple(
                        GboardSettingCategory.TEXT_CORRECTION,
                        "Tự sửa, Hoàn tác, Emoji, Dịch & AI trong IME",
                        MaterialTheme.colorScheme.primary
                    ),
                    Triple(
                        GboardSettingCategory.CLIPBOARD_MEDIA,
                        "Ghim ảnh/QR, Quét chữ OCR, Sticker & GIF tùy chỉnh",
                        MaterialTheme.colorScheme.secondary
                    ),
                    Triple(
                        GboardSettingCategory.DICTIONARY,
                        "$shortcutCount mẫu gõ tắt đám mây & từ vựng cá nhân",
                        MaterialTheme.colorScheme.tertiary
                    ),
                    Triple(
                        GboardSettingCategory.PRIVACY_PERFORMANCE,
                        buildString {
                            val tier = runCatching { PerformanceTier.valueOf(featurePrefs.performanceTier) }
                                .getOrDefault(PerformanceTier.AUTO)
                            append("Hiệu năng: ${tier.label}")
                            if (settings.incognitoMode) append(" · Ẩn danh")
                        },
                        ShieldEmerald
                    ),
                    Triple(
                        GboardSettingCategory.UPDATE_CENTER,
                        when (updateState) {
                            is UpdateCheckResult.UpdateAvailable -> "Có bản mới v${updateState.latestVersion}!"
                            is UpdateCheckResult.UpToDate -> "Đang ở bản mới nhất v${BuildConfig.VERSION_NAME}"
                            else -> "Phiên bản hiện tại v${BuildConfig.VERSION_NAME}"
                        },
                        EcoAmber
                    )
                )

                val visibleItems = if (queryLower.isEmpty()) {
                    items
                } else {
                    items.filter { (cat, sub, _) ->
                        cat.title.lowercase().contains(queryLower) ||
                            sub.lowercase().contains(queryLower) ||
                            (categoryKeywords[cat]?.contains(queryLower) == true)
                    }
                }

                visibleItems.forEachIndexed { idx, (category, subtitle, accent) ->
                    val isSelected = selectedCategory == category
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else Color.Transparent
                            )
                            .clickable { onSelectCategory(category) }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                            .testTag(category.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (idx < visibleItems.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun GboardSettingDetailPane(
    category: GboardSettingCategory,
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (showBackButton) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("gboard_settings_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại danh sách cài đặt",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        when (category) {
            GboardSettingCategory.LANGUAGES -> LanguagesDetailSection(viewModel = viewModel)
            GboardSettingCategory.THEME -> {
                ThemesTab(
                    viewModel = viewModel,
                    headerContent = { KeyboardAppearanceCustomizerCard(viewModel = viewModel) },
                    modifier = Modifier.weight(1f)
                )
            }
            GboardSettingCategory.PREFERENCES -> PreferencesDetailSection(viewModel = viewModel)
            GboardSettingCategory.TEXT_CORRECTION -> TextCorrectionDetailSection(viewModel = viewModel)
            GboardSettingCategory.CLIPBOARD_MEDIA -> ClipboardMediaAndOcrSection(viewModel = viewModel)
            GboardSettingCategory.DICTIONARY -> {
                Column(modifier = Modifier.weight(1f)) {
                    PersonalLearnedWordsCard(viewModel = viewModel)
                    ShortcutsTab(viewModel = viewModel, modifier = Modifier.weight(1f))
                }
            }
            GboardSettingCategory.PRIVACY_PERFORMANCE -> PrivacyPerformanceDetailSection(
                viewModel = viewModel,
                onSignedOut = onSignedOut
            )
            GboardSettingCategory.UPDATE_CENTER -> UpdateCenterDetailSection(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguagesDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)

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
                    Text("Bộ gõ Tiếng Việt (Chuẩn OpenKey/UniKey)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InputMethodMode.entries.forEach { mode ->
                            FilterChip(
                                selected = inputMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(inputMethod = mode.name) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("settings_input_${mode.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Bỏ dấu kiểu mới (hoà, uý, thuỷ)",
                        subtitle = "Khi tắt sẽ đặt dấu kiểu cũ (hòa, úy, thủy). Khắc phục triệt để lỗi chưa, lưu, được, thuở.",
                        checked = featurePrefs.modernTonePlacement,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(modernTonePlacement = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Language,
                        title = "Tự giữ từ tiếng Anh khi gõ Telex",
                        subtitle = "Tự khôi phục water, word, window, google, firefox, pass, good, text, fix… ngay khi gõ",
                        checked = featurePrefs.autoRestoreEnglish,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoRestoreEnglish = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Cho phép sửa lại dấu khi quay lại từ đã gõ",
                        subtitle = "Khi chạm hoặc bấm Xóa quay lại cuối từ Tiếng Việt vừa gõ, tự nối lại để thêm/đổi dấu mượt mà",
                        checked = featurePrefs.recomposeOnCursorReturn,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(recomposeOnCursorReturn = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hiện gạch chân từ đang gõ (Composing Underline)",
                        subtitle = "Tắt mặc định để không bao giờ bị dính gạch trắng hay lặp chữ khi nhắn Zalo / Messenger",
                        checked = featurePrefs.useComposingUnderline,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(useComposingUnderline = checked) }
                        }
                    )

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.TYPING_VI) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại nhóm Bộ gõ về mặc định")
                    }
                }
            }

            // Laban Key Ecosystem Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.Keyboard, "Hệ sinh thái Tiếng Việt (Chuẩn Laban Key)")

                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Telex Nâng Cao (gõ nhanh 2 phím trùng)",
                        subtitle = "cc→ch, gg→gi, kk→kh, nn→ng, qq→qu, pp→ph, tt→th, uu→ư (gõ lần 3 để hoàn tác)",
                        checked = featurePrefs.telexAdvancedEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(telexAdvancedEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Gõ tắt phụ âm đầu & cuối",
                        subtitle = "Phụ âm đầu f→ph, j→gi, w→qu; phụ âm cuối g→ng, h→nh, k→ch",
                        checked = featurePrefs.consonantShorthandEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(consonantShorthandEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Thanh dấu nhanh 1 chạm (Laban Accent Bar)",
                        subtitle = "Hiển thị thanh ◌́ ◌̀ ◌̉ ◌̃ ◌̣ ◌̂ ◌̆ ◌̛ đ trên đỉnh bàn phím để bỏ dấu trực tiếp",
                        checked = featurePrefs.labanAccentBarEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(labanAccentBarEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Gợi ý mở rộng viết tắt Việt tự nhiên",
                        subtitle = "Gợi ý ko→không, dc→được, hnay→hôm nay, nt→nhắn tin trên thanh đề xuất",
                        checked = featurePrefs.vietnameseSlangExpandEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(vietnameseSlangExpandEnabled = checked) }
                        }
                    )
                }
            }

            // Latin Keyboard Layout Selector (QWERTY, PC, Dvorak, Colemak, Morse)
            val currentLatinLayout = runCatching { LatinKeyboardLayout.valueOf(featurePrefs.latinLayout) }
                .getOrDefault(LatinKeyboardLayout.QWERTY)
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.Keyboard, "Bố cục bàn phím & Trợ năng Morse")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LatinKeyboardLayout.entries.forEach { layout ->
                            FilterChip(
                                selected = currentLatinLayout == layout,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(latinLayout = layout.name) }
                                },
                                label = { Text(layout.label) },
                                modifier = Modifier.testTag("latin_layout_${layout.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentLatinLayout.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SettingSwitchRow(
                        icon = Icons.Rounded.Draw,
                        title = "Cử chỉ bút cảm ứng Stylus (^ | ↵ gạch xóa)",
                        subtitle = "Vẽ ^ để chèn, vẽ | để tách/nối từ, vẽ nét xuống-trái để xuống dòng, gạch ngang để xóa",
                        checked = featurePrefs.stylusGestureEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(stylusGestureEnabled = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Thời gian chờ chốt ký tự Mã Morse", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.morseCharTimeoutMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.morseCharTimeoutMs.toFloat().coerceIn(300f, 2500f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(morseCharTimeoutMs = v.roundToInt()) }
                            },
                            valueRange = 300f..2500f
                        )
                    }
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Thời gian chờ tách từ Mã Morse", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.morseWordTimeoutMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.morseWordTimeoutMs.toFloat().coerceIn(600f, 4000f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(morseWordTimeoutMs = v.roundToInt()) }
                            },
                            valueRange = 600f..4000f
                        )
                    }
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Đa ngôn ngữ bàn phím (Nhấn giữ phím Cách để đổi)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Chọn các ngôn ngữ muốn bật. Hỗ trợ đầy đủ Hangul 2-Beolsik (Hàn), Romaji→Kana (Nhật), Pinyin→Hán tự (Trung), ЙЦУКЕН (Nga), Kedmanee (Thái), AZERTY/QWERTZ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    KeyboardLanguage.entries.forEach { lang ->
                        val enabled = lang.code in featurePrefs.enabledLanguages
                        val isActive = lang.code == featurePrefs.activeLanguageCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleEnabledLanguage(lang.code) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = enabled,
                                onCheckedChange = { viewModel.toggleEnabledLanguage(lang.code) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            if (enabled && !isActive) {
                                OutlinedButton(
                                    onClick = { viewModel.setActiveLanguage(lang.code) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Mặc định", style = MaterialTheme.typography.labelSmall)
                                }
                            } else if (isActive) {
                                Text(
                                    text = "Đang dùng",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PreferencesDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Bố cục & Phản hồi chuẩn Gboard", style = MaterialTheme.typography.titleMedium)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hàng phím số riêng (1–0)",
                        subtitle = "Nhấn giữ số vẫn có phân số & ký hiệu toán học (½, ², °, ∞)",
                        checked = settings.showNumberRow,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(showNumberRow = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Ký tự phụ trên phím & Bong bóng xem trước",
                        subtitle = "Hiển thị gợi ý ký hiệu góc phím và phóng to chữ khi chạm",
                        checked = featurePrefs.showKeyPopupPreview,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(showKeyPopupPreview = checked, showSecondaryHints = checked)
                            }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Phản hồi rung khi gõ (Haptic)",
                        subtitle = "Rung nhẹ phản hồi phím, trượt phím Cách và nhấn giữ",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(hapticFeedback = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = "Âm thanh gõ phím hệ thống",
                        subtitle = "Phát tiếng tách nhẹ khi chạm phím",
                        checked = featurePrefs.keypressSoundEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(keypressSoundEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Mic,
                        title = "Nút Micro nhập giọng nói trên thanh trên",
                        subtitle = "Hỗ trợ đọc dấu câu & lệnh giọng nói ('dấu chấm', 'xuống dòng', 'xóa')",
                        checked = featurePrefs.voiceButtonEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Bàn phím nổi tự do (True Floating)",
                        subtitle = "Nổi trong suốt trên mọi app, không đẩy màn hình lên, kéo tự do và thả đáy để ghim lại",
                        checked = featurePrefs.floatingKeyboardMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(floatingKeyboardMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.VerticalSplit,
                        title = "Chế độ Tách đôi bàn phím (Split)",
                        subtitle = "Tách bàn phím sang hai bên ngón cái, thuận tiện cho máy màn hình lớn & màn hình gập",
                        checked = featurePrefs.splitKeyboardMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(splitKeyboardMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Gõ lướt (Glide Typing) & Vuốt xóa nhiều từ",
                        subtitle = "Lướt chữ ghép từ, vuốt phím Cách di chuyển con trỏ, vuốt trái phím Xóa để xóa nhiều từ",
                        checked = featurePrefs.glideTypingEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(
                                    glideTypingEnabled = checked,
                                    gestureDeleteEnabled = checked,
                                    spacebarCursorEnabled = checked
                                )
                            }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Tự hiện hàng số ở ô Mật khẩu (Password)",
                        subtitle = "Tự động bật hàng số 1–0 khi bạn nhập mật khẩu dù đang tắt hàng số mặc định",
                        checked = featurePrefs.dynamicPasswordNumberRow,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(dynamicPasswordNumberRow = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Vuốt xuống nhanh nhập ký hiệu (Flick Keys)",
                        subtitle = "Vuốt nhẹ phím chữ xuống dưới để gõ ngay số hoặc ký tự phụ góc phím",
                        checked = featurePrefs.flickKeysEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(flickKeysEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Ẩn dấu phẩy (,) & dấu chấm (.) cạnh phím Cách",
                        subtitle = "Mở rộng phím Cách tối đa theo phong cách Gboard 2025 để giảm gõ nhầm",
                        checked = featurePrefs.hideCommaPeriod,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(hideCommaPeriod = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Language,
                        title = "Hiển thị phím Quả cầu (🌐) chuyển ngôn ngữ",
                        subtitle = "Chạm 1 lần để đổi ngôn ngữ nhanh cạnh phím Cách",
                        checked = featurePrefs.showGlobeKey,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(showGlobeKey = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Hàng Emoji nhanh trong bảng ký hiệu (?123)",
                        subtitle = "Hiển thị dải Emoji gần đây ngay đầu bảng số & ký hiệu",
                        checked = featurePrefs.showEmojisInSymbols,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(showEmojisInSymbols = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chiều cao bàn phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${(settings.keyboardHeightScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f),
                            onValueChange = { v -> viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) } },
                            valueRange = 0.8f..1.3f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cỡ chữ nhãn phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${(featurePrefs.keyFontScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f),
                            onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyFontScale = v) } },
                            valueRange = 0.85f..1.30f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nâng đệm đáy bàn phím (Bottom Lift)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${featurePrefs.bottomLiftDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.bottomLiftDp.toFloat().coerceIn(0f, 56f),
                            onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(bottomLiftDp = v.roundToInt()) } },
                            valueRange = 0f..56f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Độ trễ nhấn giữ mở bảng ký hiệu", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${featurePrefs.longPressDelayMs} ms", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.longPressDelayMs.toFloat().coerceIn(180f, 600f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(longPressDelayMs = v.roundToInt()) }
                            },
                            valueRange = 180f..600f
                        )
                    }

                    if (settings.hapticFeedback) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cường độ rung phản hồi", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(featurePrefs.vibrationStrength * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.vibrationStrength.coerceIn(0.1f, 1.0f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(vibrationStrength = v) }
                                },
                                valueRange = 0.1f..1.0f
                            )
                        }
                    }

                    if (featurePrefs.keypressSoundEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Âm lượng gõ phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(featurePrefs.keypressVolume * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.keypressVolume.coerceIn(0.1f, 1.0f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(keypressVolume = v) }
                                },
                                valueRange = 0.1f..1.0f
                            )
                            val currentSoundProfile = runCatching { KeySoundProfile.valueOf(featurePrefs.keySoundProfile) }
                                .getOrDefault(KeySoundProfile.SYSTEM)
                            Text("Kiểu âm thanh phím", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeySoundProfile.entries.forEach { profile ->
                                    FilterChip(
                                        selected = currentSoundProfile == profile,
                                        onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keySoundProfile = profile.name) } },
                                        label = { Text(profile.label) }
                                    )
                                }
                            }
                        }
                    }

                    val currentShape = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hình dạng phím (Material 3 Expressive)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyShapeStyle.entries.forEach { shape ->
                                FilterChip(
                                    selected = currentShape == shape,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyShapeStyle = shape.name) } },
                                    label = { Text(shape.label) },
                                    modifier = Modifier.testTag("key_shape_${shape.name.lowercase()}")
                                )
                            }
                        }
                    }

                    val currentFont = KeyFontStyle.fromRaw(featurePrefs.keyFontStyle)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kiểu chữ trên phím", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyFontStyle.entries.forEach { font ->
                                FilterChip(
                                    selected = currentFont == font,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyFontStyle = font.name) } },
                                    label = { Text(font.label) },
                                    modifier = Modifier.testTag("key_font_${font.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Text("Cảm giác gõ 2 ngón & Tối ưu Trải nghiệm Chuyên sâu", style = MaterialTheme.typography.titleSmall)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Chống kẹt phím khi gõ nhanh 2 ngón (Key Rollover)",
                        subtitle = "Tự chốt phím ngón 1 ngay khi ngón 2 chạm xuống, không bao giờ nuốt chữ",
                        checked = featurePrefs.keyRolloverEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(keyRolloverEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Kéo-chọn nhanh Chording (Shift & ?123)",
                        subtitle = "Giữ Shift hoặc ?123 rồi kéo sang phím khác và thả tay để tự quay về chữ thường",
                        checked = featurePrefs.chordingEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(chordingEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Tăng tốc giữ phím Xóa (Progressive Backspace)",
                        subtitle = "Giữ nút Xóa ban đầu xóa từng chữ, sau 1.15s tự chuyển sang xóa nhanh từng từ",
                        checked = featurePrefs.progressiveBackspaceEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(progressiveBackspaceEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Tự chuyển bàn phím nổi khi xoay ngang màn hình",
                        subtitle = "Tự mở chế độ Nổi khi xoay ngang để không che khuất nội dung chat/tài liệu",
                        checked = featurePrefs.autoFloatOnLandscape,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoFloatOnLandscape = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hàng phím Lập trình viên tự động (Termux / IDE / SSH)",
                        subtitle = "Tự hiện thanh Tab, Esc, mũi tên và ngoặc {} [] | ~ khi mở ứng dụng terminal hoặc code",
                        checked = featurePrefs.perAppProgrammerRowEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(perAppProgrammerRowEnabled = checked) }
                        }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Vùng lọc chạm nhầm mép cong (Palm Rejection)", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.edgePalmRejectionDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.edgePalmRejectionDp.toFloat().coerceIn(0f, 16f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(edgePalmRejectionDp = v.roundToInt()) }
                            },
                            valueRange = 0f..16f
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Độ nhạy trượt con trỏ trên phím Cách", style = MaterialTheme.typography.bodyMedium)
                            Text("${(featurePrefs.spacebarSensitivity * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.spacebarSensitivity.coerceIn(0.5f, 2.0f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(spacebarSensitivity = v) }
                            },
                            valueRange = 0.5f..2.0f
                        )
                    }

                    if (settings.hapticFeedback) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Độ dài xung rung (Haptic Duration)", style = MaterialTheme.typography.bodyMedium)
                                Text("${featurePrefs.vibrationDurationMs} ms", color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = featurePrefs.vibrationDurationMs.toFloat().coerceIn(5f, 40f),
                                onValueChange = { v ->
                                    viewModel.updateGboardFeaturePrefs { it.copy(vibrationDurationMs = v.roundToInt()) }
                                },
                                valueRange = 5f..40f
                            )
                        }
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Khoảng hở giữa khi Tách đôi (Split Gap)", style = MaterialTheme.typography.bodyMedium)
                            Text("${featurePrefs.splitGapDp} dp", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = featurePrefs.splitGapDp.toFloat().coerceIn(24f, 110f),
                            onValueChange = { v ->
                                viewModel.updateGboardFeaturePrefs { it.copy(splitGapDp = v.roundToInt()) }
                            },
                            valueRange = 24f..110f
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chế độ gõ một tay", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OneHandedMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = oneHanded == mode,
                                    onClick = { viewModel.setOneHandedMode(mode) },
                                    label = { Text(mode.displayLabel) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.HAPTIC_GESTURE) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại nhóm Cử chỉ & Phản hồi")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TextCorrectionDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Rounded.Spellcheck, "Sửa văn bản & Gợi ý chuẩn Gboard")

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Thanh gợi ý chính tả & máy tính nhanh",
                        subtitle = "Hiển thị từ gợi ý và phép tính (125*4= → 500) trên thanh đề xuất để bạn chạm khi cần — không tự đổi chữ nếu Tự sửa lỗi đang Tắt",
                        checked = settings.autoSpellCheck,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(autoSpellCheck = checked) } }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hoàn tác tự sửa khi nhấn Xóa (Backspace)",
                        subtitle = "Nhấn Xóa ngay sau khi bàn phím tự sửa từ để trả lại từ gốc bạn gõ",
                        checked = featurePrefs.undoAutoCorrectOnBackspace,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(undoAutoCorrectOnBackspace = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = "Tự động viết hoa đầu câu",
                        subtitle = "Tự bật Shift sau dấu chấm, chấm hỏi, chấm than hoặc xuống dòng",
                        checked = featurePrefs.autoCapitalization,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoCapitalization = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Nhấn 2 lần phím Cách thành dấu chấm (. )",
                        subtitle = "Kết thúc câu cực nhanh như Gboard gốc",
                        checked = featurePrefs.doubleSpacePeriod,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(doubleSpacePeriod = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Khoảng trắng dấu câu thông minh",
                        subtitle = "Tự bỏ khoảng trắng thừa trước dấu phẩy, dấu chấm và tự thêm khoảng trắng sau dấu",
                        checked = featurePrefs.smartPunctuationSpacing,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(smartPunctuationSpacing = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Chặn từ ngữ nhạy cảm trên thanh gợi ý",
                        subtitle = "Ẩn từ tục tĩu khỏi thanh dự đoán từ",
                        checked = featurePrefs.blockOffensiveWords,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(blockOffensiveWords = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Sửa ngược theo ngữ cảnh từ phía sau (Post-Correction)",
                        subtitle = "Tự sửa lại từ đứng trước khi từ tiếp theo làm rõ ngữ cảnh (vd: 'im going' → 'I'm going')",
                        checked = featurePrefs.postCorrectionEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(postCorrectionEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Tự tách từ dính thiếu dấu cách (Missing-Space Split)",
                        subtitle = "Tự gợi ý tách camonban → cảm ơn bạn, helloworld → hello world",
                        checked = featurePrefs.splitMissingSpaceEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(splitMissingSpaceEnabled = checked) }
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mức độ Tự sửa lỗi (Autocorrect)", style = MaterialTheme.typography.bodyMedium)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to "Tắt (Khuyên dùng)",
                                1 to "Chỉ gợi ý",
                                2 to "Sửa lỗi rõ ràng",
                                3 to "Tự thêm dấu"
                            ).forEach { (lvl, lbl) ->
                                FilterChip(
                                    selected = featurePrefs.autocorrectLevel == lvl,
                                    onClick = { viewModel.updateGboardFeaturePrefs { it.copy(autocorrectLevel = lvl) } },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("autocorrect_level_$lvl")
                                )
                            }
                        }
                        Text(
                            text = when (featurePrefs.autocorrectLevel) {
                                0 -> "Gõ gì ra nấy — bàn phím không bao giờ tự thay chữ khi nhấn Cách hay dấu câu."
                                1 -> "Chỉ hiện gợi ý sửa trên thanh đề xuất để bạn chủ động chạm."
                                2 -> "Chỉ tự sửa lỗi gõ nhầm rõ ràng (vd: khpng → không, dupc → được), không đụng từ có dấu hay viết tắt."
                                else -> "Tự phục hồi dấu tiếng Việt và sửa lỗi chính tả khi nhấn Cách."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetSettingsSection(SettingsSectionId.CORRECTION_DICT) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại nhóm Sửa văn bản")
                    }
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(Icons.Rounded.EmojiEmotions, "Emoji, Sticker, GIF & Trợ lý AI")

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Gợi ý Emoji trên thanh dự đoán",
                        subtitle = "Tự gợi ý 😂 ❤️ 🍜 ☕ khi gõ từ liên quan",
                        checked = featurePrefs.emojiSuggestionsEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiSuggestionsEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "Thanh truy cập nhanh Emoji (Fast-Access Bar)",
                        subtitle = "Hiển thị hàng 10 Emoji gần đây ngay trên bàn phím chữ",
                        checked = featurePrefs.emojiFastAccessBar,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(emojiFastAccessBar = checked) }
                        }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Dịch trực tiếp, Trợ lý AI & Đọc chữ viết tay AI đã được kích hoạt ngay trên bàn phím hệ thống (tự ngắt ở ô mật khẩu/OTP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // Hybrid AI Engine Card: Firebase AI Logic + OpenRouter Free (built-in shared key)
            val openRouterTestState by viewModel.openRouterTestState.collectAsStateWithLifecycle()
            val isTestingOpenRouter by viewModel.isTestingOpenRouter.collectAsStateWithLifecycle()
            val currentAiMode = runCatching { AiProviderMode.valueOf(featurePrefs.aiProviderMode) }
                .getOrDefault(AiProviderMode.AUTO_HYBRID)

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.AutoAwesome, "Trợ lý AI Kép (Firebase + OpenRouter Free)")
                    Text(
                        text = "Tích hợp sẵn OpenRouter Free (openrouter/free) miễn phí dùng chung, tự động dự phòng khi Firebase bận hoặc chạy trên bản APK cài ngoài — không cần nhập khóa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Chế độ định tuyến AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiProviderMode.entries.forEach { mode ->
                            FilterChip(
                                selected = currentAiMode == mode,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(aiProviderMode = mode.name) }
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("ai_provider_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentAiMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Text(
                        text = "Mô hình OpenRouter Free ưu tiên",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OpenRouterClient.FREE_MODEL_PRESETS.forEach { (modelId, label) ->
                            FilterChip(
                                selected = featurePrefs.openRouterModel == modelId,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs { it.copy(openRouterModel = modelId) }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    val currentUser = remember { Firebase.auth.currentUser }
                    val isAppOwner = currentUser?.email?.equals(APP_OWNER_EMAIL, ignoreCase = true) == true
                    val cloudAiStatus by viewModel.cloudAiConfigStatus.collectAsStateWithLifecycle()
                    val hasOpenRouterKey = OpenRouterClient.hasConfiguredKey(featurePrefs.openRouterApiKey)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasOpenRouterKey) {
                            ShieldEmerald.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasOpenRouterKey) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = if (hasOpenRouterKey) ShieldEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (hasOpenRouterKey) {
                                        "Trạng thái: Đã đồng bộ OpenRouter Free từ Firebase — hoạt động miễn phí, không cần nhập khóa."
                                    } else {
                                        "Trạng thái: Đang dùng Firebase AI mặc định (chưa có khóa OpenRouter dùng chung trên Firebase)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = cloudAiStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Owner-only admin control: ONLY visible when signed in as the app owner email.
                    // Writes to /appConfig/openrouter (strictly enforced server-side by firestore.rules).
                    if (isAppOwner) {
                        var ownerKeyDraft by remember(featurePrefs.openRouterApiKey) {
                            mutableStateOf(featurePrefs.openRouterApiKey)
                        }
                        var showOwnerKey by remember { mutableStateOf(false) }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Text(
                            text = "Quản trị chủ app — Đẩy khóa OpenRouter lên Firebase",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Chỉ tài khoản chủ app mới thấy mục này và có quyền ghi lên Firebase (/appConfig/openrouter). Người dùng khác sẽ tự nhận khóa mà không thấy ô nhập.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = ownerKeyDraft,
                            onValueChange = { ownerKeyDraft = it },
                            label = { Text("Khóa OpenRouter Free dùng chung (Firebase)") },
                            placeholder = { Text("sk-or-v1-...") },
                            singleLine = true,
                            visualTransformation = if (showOwnerKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOwnerKey = !showOwnerKey }) {
                                    Icon(
                                        imageVector = if (showOwnerKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showOwnerKey) "Ẩn khóa" else "Hiện khóa"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_firebase_openrouter_key_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val clean = OpenRouterClient.sanitizeApiKey(ownerKeyDraft)
                                    ownerKeyDraft = clean
                                    viewModel.saveSharedOpenRouterConfigToFirebase(
                                        apiKey = clean,
                                        model = featurePrefs.openRouterModel
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_push_openrouter_firebase_button")
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lưu lên Firebase")
                            }
                            if (ownerKeyDraft.isNotEmpty() || hasOpenRouterKey) {
                                OutlinedButton(
                                    onClick = {
                                        ownerKeyDraft = ""
                                        viewModel.saveSharedOpenRouterConfigToFirebase(
                                            apiKey = "",
                                            model = featurePrefs.openRouterModel
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Gỡ khóa")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.testOpenRouterConnection() },
                        enabled = !isTestingOpenRouter,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_openrouter_connection_button")
                    ) {
                        if (isTestingOpenRouter) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang kiểm tra...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kiểm tra kết nối OpenRouter Free")
                        }
                    }

                    if (!openRouterTestState.isNullOrBlank()) {
                        val isError = openRouterTestState?.startsWith("Lỗi:") == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isError) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                ShieldEmerald.copy(alpha = 0.16f)
                            },
                            contentColor = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = openRouterTestState.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PrivacyPerformanceDetailSection(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val currentUser = remember { Firebase.auth.currentUser }

    val clipboardManager = LocalClipboardManager.current
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var backupJsonDraft by rememberSaveable { mutableStateOf("") }
    var showClearLearnedConfirm by rememberSaveable { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = true) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Play-policy-compliant SAF Screenshots folder picker (ZERO READ_MEDIA_IMAGES permission!)
    val screenshotsFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateGboardFeaturePrefs {
                it.copy(
                    recentScreenshotsInClipboard = true,
                    screenshotsTreeUri = uri.toString()
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Low-RAM / Weak Phone Performance Card (3-Tier Hardware Engine)
            val currentPerfTier = remember(featurePrefs.performanceTier) {
                runCatching { PerformanceTier.valueOf(featurePrefs.performanceTier) }
                    .getOrDefault(PerformanceTier.AUTO)
            }
            val hardwareSummary = remember(context) {
                DevicePerformanceInspector.describeDeviceSummary(context)
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Speed,
                        title = "Hiệu năng & Tối ưu Máy yếu (RAM 2–4 GB)",
                        tint = EcoAmber
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hardwareSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Text(
                        text = "Mức đồ họa & độ mượt bàn phím",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PerformanceTier.entries.forEach { tier ->
                            FilterChip(
                                selected = currentPerfTier == tier,
                                onClick = {
                                    viewModel.updateGboardFeaturePrefs {
                                        it.copy(
                                            performanceTier = tier.name,
                                            litePerformanceMode = tier == PerformanceTier.LITE
                                        )
                                    }
                                },
                                label = { Text(tier.label) },
                                modifier = Modifier.testTag("perf_tier_${tier.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = currentPerfTier.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Bật nhanh Chế độ Siêu Nhẹ (Lite)",
                        subtitle = "Tắt GPU Blur thời gian thực, nén ảnh nền RGB_565, giảm 70% RAM cho máy cấu hình thấp",
                        checked = featurePrefs.litePerformanceMode || currentPerfTier == PerformanceTier.LITE,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs {
                                it.copy(
                                    litePerformanceMode = checked,
                                    performanceTier = if (checked) PerformanceTier.LITE.name else PerformanceTier.AUTO.name
                                )
                            }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Tiết kiệm Pin (Eco Battery)",
                        subtitle = "Giảm tần suất xử lý nền giúp kéo dài thời lượng pin",
                        checked = settings.ecoBatteryMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(ecoBatteryMode = checked) }
                        }
                    )
                }
            }

            // Privacy, Smart Clipboard, Recent Screenshots & Hardware Permissions Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Bảo mật, Clipboard, Ảnh chụp màn hình & Quyền",
                        tint = ShieldEmerald
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ContentPaste,
                        title = "Lịch sử Clipboard (Văn bản & Hình ảnh)",
                        subtitle = "Chỉ lưu cục bộ trên máy, tự tách OTP/URL/Địa chỉ (${clipboardItems.size} mục)",
                        checked = featurePrefs.clipboardHistoryEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(clipboardHistoryEnabled = checked) }
                        }
                    )

                    if (featurePrefs.clipboardHistoryEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tự xóa mục Clipboard chưa ghim sau", style = MaterialTheme.typography.bodySmall)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15 to "15 phút", 30 to "30 phút", 60 to "1 giờ", 180 to "3 giờ").forEach { (mins, lbl) ->
                                    FilterChip(
                                        selected = featurePrefs.clipboardTtlMinutes == mins,
                                        onClick = { viewModel.updateGboardFeaturePrefs { it.copy(clipboardTtlMinutes = mins) } },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow(
                            icon = Icons.Rounded.Screenshot,
                            title = "Hiện Ảnh chụp màn hình gần đây trong Clipboard",
                            subtitle = if (featurePrefs.screenshotsTreeUri.isNotBlank()) {
                                "Đã cấp quyền chọn thư mục Screenshots (an toàn theo chuẩn Google Play)"
                            } else {
                                "Bật & chọn thư mục Pictures/Screenshots để tự hiện ảnh vừa chụp trong Clipboard"
                            },
                            checked = featurePrefs.recentScreenshotsInClipboard,
                            onCheckedChange = { checked ->
                                if (checked && featurePrefs.screenshotsTreeUri.isBlank()) {
                                    screenshotsFolderLauncher.launch(null)
                                } else {
                                    viewModel.updateGboardFeaturePrefs { it.copy(recentScreenshotsInClipboard = checked) }
                                }
                            }
                        )
                        OutlinedButton(
                            onClick = { screenshotsFolderLauncher.launch(null) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_screenshots_folder_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (featurePrefs.screenshotsTreeUri.isBlank()) "Chọn thư mục Ảnh chụp màn hình"
                                else "Đổi thư mục Ảnh chụp màn hình"
                            )
                        }
                    }

                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Chế độ Ẩn danh (Incognito)",
                        subtitle = "Không học từ mới, không lưu bảng nhớ tạm và tắt AI",
                        checked = settings.incognitoMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(incognitoMode = checked) } }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Shield,
                        title = "Tự ẩn danh ở tab Riêng tư & ô Mật khẩu",
                        subtitle = "Tự động kích hoạt lá chắn ẩn danh khi trình duyệt báo cờ riêng tư",
                        checked = featurePrefs.autoIncognitoPrivateBrowser,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(autoIncognitoPrivateBrowser = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.WifiOff,
                        title = "Chế độ Ngoại tuyến 100% (Offline Privacy)",
                        subtitle = "Ngắt mọi kết nối AI đám mây, chỉ dùng bộ gõ & từ điển trên máy",
                        checked = settings.offlinePrivacyMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(offlinePrivacyMode = checked) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quyền Micro")
                        }
                        OutlinedButton(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("grant_camera_permission_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quyền Camera")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            backupJsonDraft = viewModel.exportBackupJson()
                            showBackupDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_backup_restore_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sao lưu & Khôi phục Cấu hình (JSON)")
                    }

                    OutlinedButton(
                        onClick = { showClearLearnedConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_all_learned_data_button")
                    ) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa sạch từ điển cá nhân & dữ liệu đã học")
                    }

                    OutlinedButton(
                        onClick = { viewModel.clearLocalCacheAndHistory() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_local_cache_button")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa bộ nhớ đệm ảnh tạm & bảng nhớ")
                    }
                }
            }

            if (showBackupDialog) {
                AlertDialog(
                    onDismissRequest = { showBackupDialog = false },
                    title = { Text("Sao lưu & Khôi phục JSON") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sao chép đoạn JSON bên dưới để lưu trữ, hoặc dán bản sao lưu cũ vào đây rồi nhấn Khôi phục.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = backupJsonDraft,
                                onValueChange = { backupJsonDraft = it },
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { clipboardManager.setText(AnnotatedString(backupJsonDraft)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sao chép JSON vào Clipboard")
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (viewModel.importBackupJson(backupJsonDraft)) {
                                showBackupDialog = false
                            }
                        }) {
                            Text("Khôi phục")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showBackupDialog = false }) {
                            Text("Đóng")
                        }
                    }
                )
            }

            if (showClearLearnedConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearLearnedConfirm = false },
                    title = { Text("Xóa sạch dữ liệu đã học?") },
                    text = { Text("Toàn bộ từ vựng cá nhân, cụm từ hay dùng (bigrams) và tọa độ gõ đã học sẽ bị xóa khỏi thiết bị.") },
                    confirmButton = {
                        Button(onClick = {
                            viewModel.clearAllLearnedData()
                            showClearLearnedConfirm = false
                        }) {
                            Text("Xóa ngay")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearLearnedConfirm = false }) {
                            Text("Hủy")
                        }
                    }
                )
            }

            // Cloud Account Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.CloudDone, "Tài khoản Đồng bộ")
                    Text(
                        text = currentUser?.email ?: currentUser?.displayName ?: "Đã kết nối tài khoản Google",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Button(
                        onClick = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản Google")
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
