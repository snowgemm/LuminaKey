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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ai.OpenRouterClient
import com.example.data.AiProviderMode
import com.example.data.CuratedPresets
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

enum class GboardSettingCategory(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    LANGUAGES("Ngôn ngữ & Bộ gõ (10 ngôn ngữ)", Icons.Rounded.Language, "gboard_cat_languages"),
    THEME("Giao diện, Ảnh nền & Chủ đề", Icons.Rounded.Palette, "gboard_cat_theme"),
    PREFERENCES("Tùy chọn, Cử chỉ & Bố cục", Icons.Rounded.Tune, "gboard_cat_preferences"),
    TEXT_CORRECTION("Sửa văn bản, Emoji & AI", Icons.Rounded.Spellcheck, "gboard_cat_correction"),
    CLIPBOARD_MEDIA("Bảng nhớ ảnh, Sticker & OCR", Icons.Rounded.ContentPaste, "gboard_cat_clipboard"),
    DICTIONARY("Từ điển cá nhân & Gõ tắt", Icons.AutoMirrored.Rounded.Shortcut, "gboard_cat_dictionary"),
    PRIVACY_PERFORMANCE("Hiệu suất Máy Yếu & Bảo mật", Icons.Rounded.Speed, "gboard_cat_privacy"),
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val visualStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.GBOARD_MATERIAL)
    val themeSummary = when (visualStyle) {
        KeyboardVisualStyle.CUSTOM_WALLPAPER -> "Ảnh nền tùy chọn"
        KeyboardVisualStyle.OLED_DARK -> "OLED Đen Tuyệt Đối"
        KeyboardVisualStyle.HIGH_CONTRAST -> "Tương phản cao"
        KeyboardVisualStyle.GBOARD_MATERIAL -> "Gboard Material You"
        KeyboardVisualStyle.LIQUID_GLASS -> {
            val preset = CuratedPresets.all.firstOrNull { it.id == settings.selectedPresetId }
            preset?.name ?: "Kính lỏng"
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

        // Gboard-style Categorized Settings Card
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            append(if (featurePrefs.litePerformanceMode) "Chế độ Siêu Nhẹ bật" else "Hiệu năng tiêu chuẩn")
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

                items.forEachIndexed { idx, (category, subtitle, accent) ->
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
                    if (idx < items.lastIndex) {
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

                    val currentShape = runCatching { KeyShapeStyle.valueOf(featurePrefs.keyShapeStyle) }
                        .getOrDefault(KeyShapeStyle.ROUNDED)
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

                    val currentFont = runCatching { KeyFontStyle.valueOf(featurePrefs.keyFontStyle) }
                        .getOrDefault(KeyFontStyle.SANS)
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
                        title = "Tự động sửa chính tả & phục hồi dấu",
                        subtitle = "Gợi ý 3 cột thông minh kèm máy tính nhanh (ví dụ: 125*4= → 500)",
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
            // Hybrid AI Engine Card: Firebase AI Logic + OpenRouter Free
            val openRouterTestState by viewModel.openRouterTestState.collectAsStateWithLifecycle()
            val isTestingOpenRouter by viewModel.isTestingOpenRouter.collectAsStateWithLifecycle()
            val currentAiMode = runCatching { AiProviderMode.valueOf(featurePrefs.aiProviderMode) }
                .getOrDefault(AiProviderMode.AUTO_HYBRID)
            var apiKeyDraft by remember(featurePrefs.openRouterApiKey) { mutableStateOf(featurePrefs.openRouterApiKey) }
            var showApiKey by remember { mutableStateOf(false) }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Rounded.AutoAwesome, "Trợ lý AI Kép (Firebase + OpenRouter Free)")
                    Text(
                        text = "Tự động chuyển sang OpenRouter Free (openrouter/free) khi gọi AI trên bản APK độc lập hoặc khi Firebase quá tải — giúp AI hoạt động ổn định trong mọi app.",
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

                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { value ->
                            apiKeyDraft = value
                            viewModel.updateGboardFeaturePrefs { it.copy(openRouterApiKey = value.trim()) }
                        },
                        label = { Text("OpenRouter API Key cá nhân (tuỳ chọn)") },
                        placeholder = { Text("sk-or-v1-...") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showApiKey) "Ẩn API Key" else "Hiện API Key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("openrouter_api_key_input")
                    )
                    Text(
                        text = "Lấy API key miễn phí tại openrouter.ai/keys. Key chỉ lưu cục bộ trên máy này, tuyệt đối không đồng bộ đám mây.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.testOpenRouterConnection() },
                            enabled = !isTestingOpenRouter,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_openrouter_connection_button")
                        ) {
                            if (isTestingOpenRouter) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Đang kiểm tra...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Kiểm tra kết nối OpenRouter Free")
                            }
                        }
                        if (apiKeyDraft.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    apiKeyDraft = ""
                                    viewModel.updateGboardFeaturePrefs { it.copy(openRouterApiKey = "") }
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Xóa key")
                            }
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

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = true) }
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
            // Low-RAM / Weak Phone Performance Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Speed,
                        title = "Tối ưu cho Máy Yếu (RAM 2–4GB)",
                        tint = EcoAmber
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "Chế độ Siêu Nhẹ (Lite Performance Mode)",
                        subtitle = "Vẽ phím phẳng không đổ bóng, tắt vệt lướt & hiệu ứng nặng, giới hạn bộ nhớ ảnh để phản hồi <4ms trên máy cấu hình thấp",
                        checked = featurePrefs.litePerformanceMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(litePerformanceMode = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Chế độ Tiết kiệm Pin (Eco Battery)",
                        subtitle = "Giảm tần suất xử lý nền giúp kéo dài thời lượng pin",
                        checked = settings.ecoBatteryMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(ecoBatteryMode = checked) }
                        }
                    )
                }
            }

            // Privacy & Mic Permission Card
            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Bảo mật, Bảng nhớ tạm & Quyền Micro",
                        tint = ShieldEmerald
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ContentPaste,
                        title = "Lịch sử Bảng nhớ tạm (Văn bản & Hình ảnh)",
                        subtitle = "Chỉ lưu cục bộ trên máy, tự xóa mục chưa ghim sau 1 giờ (${clipboardItems.size} mục)",
                        checked = featurePrefs.clipboardHistoryEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(clipboardHistoryEnabled = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Chế độ Ẩn danh (Incognito)",
                        subtitle = "Không học từ mới, không lưu bảng nhớ tạm và tắt AI",
                        checked = settings.incognitoMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(incognitoMode = checked) } }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.WifiOff,
                        title = "Chế độ Ngoại tuyến 100% (Offline Privacy)",
                        subtitle = "Ngắt mọi kết nối AI đám mây, chỉ dùng bộ gõ & từ điển trên máy",
                        checked = settings.offlinePrivacyMode,
                        onCheckedChange = { checked -> viewModel.updateSettings { it.copy(offlinePrivacyMode = checked) } }
                    )
                    OutlinedButton(
                        onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cấp quyền Micro cho Nhập giọng nói")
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
                        Text("Xóa sạch bộ nhớ đệm, ảnh tạm & lịch sử")
                    }
                }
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
