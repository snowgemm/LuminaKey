package com.example.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.CuratedPresets
import com.example.data.GboardFeaturePrefs
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.PerformanceTier
import com.example.data.UpdateCheckResult
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.ImeStatus
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.QuickSettingsProfile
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
internal fun GboardSettingsCategoryList(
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
internal fun GboardSettingDetailPane(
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
