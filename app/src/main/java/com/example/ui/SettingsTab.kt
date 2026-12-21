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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CuratedPresets
import com.example.data.InputMethodMode
import com.example.data.KeyboardSettings
import com.example.data.LanguageMode
import com.example.data.OneHandedMode
import com.example.data.ThemeMode
import com.example.data.signOutUser
import com.example.ui.theme.EcoAmber
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.ShieldEmerald
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

enum class GboardSettingCategory(
    val title: String,
    val icon: ImageVector,
    val testTag: String
) {
    LANGUAGES("Ngôn ngữ & Kiểu gõ", Icons.Rounded.Language, "gboard_cat_languages"),
    PREFERENCES("Tùy chọn & Kích thước", Icons.Rounded.Tune, "gboard_cat_preferences"),
    THEME("Chủ đề Kính lỏng", Icons.Rounded.Palette, "gboard_cat_theme"),
    TEXT_CORRECTION("Sửa văn bản & Trợ lý AI", Icons.Rounded.Spellcheck, "gboard_cat_correction"),
    DICTIONARY("Từ điển & Gõ tắt", Icons.AutoMirrored.Rounded.Shortcut, "gboard_cat_dictionary"),
    PRIVACY_BATTERY("Quyền riêng tư & Pin", Icons.Rounded.Shield, "gboard_cat_privacy")
}

@Composable
fun SettingsTab(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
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
                    shortcutCount = shortcutCount,
                    userEmail = currentUser?.email ?: currentUser?.displayName,
                    selectedCategory = activeCategory,
                    onSelectCategory = { selectedCategory = it },
                    modifier = Modifier
                        .width(310.dp)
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
    shortcutCount: Int,
    userEmail: String?,
    selectedCategory: GboardSettingCategory?,
    onSelectCategory: (GboardSettingCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)
    val themeMode = ThemeMode.fromRaw(settings.themeMode)
    val themeSummary = when (themeMode) {
        ThemeMode.SYSTEM_DYNAMIC -> "Tự động theo hệ thống Android"
        ThemeMode.PRESET -> CuratedPresets.all.firstOrNull { it.id == settings.selectedPresetId }?.name ?: "Kính lỏng"
        ThemeMode.CUSTOM -> "Tùy chỉnh (${settings.customAccentHex})"
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "Cài đặt",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sắp xếp gọn theo chuẩn Gboard • Đồng bộ đám mây",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Compact Cloud Sync Account Strip
        LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = ShieldEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userEmail ?: "Tài khoản Google đã kết nối",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Đồng bộ Gõ tắt, Chủ đề & Tùy chọn an toàn",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Gboard-style Clean Categorized List Card
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val items = listOf(
                    Triple(
                        GboardSettingCategory.LANGUAGES,
                        "${langMode.displayLabel} · ${inputMode.label}",
                        MaterialTheme.colorScheme.primary
                    ),
                    Triple(
                        GboardSettingCategory.PREFERENCES,
                        "Chiều cao ${(settings.keyboardHeightScale * 100).roundToInt()}% · ${if (settings.showNumberRow) "Có hàng số" else "Nhấn giữ nhập số"}",
                        MaterialTheme.colorScheme.secondary
                    ),
                    Triple(
                        GboardSettingCategory.THEME,
                        themeSummary,
                        MaterialTheme.colorScheme.tertiary
                    ),
                    Triple(
                        GboardSettingCategory.TEXT_CORRECTION,
                        if (settings.autoSpellCheck) "Tự sửa chính tả & Gợi ý 3 cột AI bật" else "Chỉ dùng gợi ý từ",
                        MaterialTheme.colorScheme.primary
                    ),
                    Triple(
                        GboardSettingCategory.DICTIONARY,
                        "$shortcutCount mẫu gõ tắt đám mây",
                        MaterialTheme.colorScheme.secondary
                    ),
                    Triple(
                        GboardSettingCategory.PRIVACY_BATTERY,
                        buildString {
                            append(if (settings.incognitoMode) "Ẩn danh bật" else "Lá chắn mật khẩu")
                            if (settings.ecoBatteryMode) append(" · Eco Pin")
                        },
                        ShieldEmerald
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
                            .padding(horizontal = 16.dp, vertical = 14.dp)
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
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        when (category) {
            GboardSettingCategory.LANGUAGES -> LanguagesDetailSection(viewModel = viewModel)
            GboardSettingCategory.PREFERENCES -> PreferencesDetailSection(viewModel = viewModel)
            GboardSettingCategory.THEME -> ThemesTab(viewModel = viewModel, modifier = Modifier.weight(1f))
            GboardSettingCategory.TEXT_CORRECTION -> TextCorrectionDetailSection(viewModel = viewModel)
            GboardSettingCategory.DICTIONARY -> ShortcutsTab(viewModel = viewModel, modifier = Modifier.weight(1f))
            GboardSettingCategory.PRIVACY_BATTERY -> PrivacyBatteryDetailSection(
                viewModel = viewModel,
                onSignedOut = onSignedOut
            )
        }
    }
}

@Composable
private fun LanguagesDetailSection(viewModel: LuminaViewModel) {
    val context = LocalContext.current
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val inputMode = InputMethodMode.fromRaw(settings.inputMethod)
    val langMode = LanguageMode.fromRaw(settings.languageMode)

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
                    Text("Kiểu gõ Tiếng Việt", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    Text("Ngôn ngữ bàn phím", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LanguageMode.entries.forEach { mode ->
                            FilterChip(
                                selected = langMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(languageMode = mode.name) } },
                                label = { Text(mode.displayLabel) }
                            )
                        }
                    }
                    Text(
                        text = "Mẹo Gboard: Nhấn giữ nút Emoji ở hàng đáy để chuyển nhanh giữa Tiếng Việt, Tiếng Anh và Song ngữ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Bàn phím hệ thống Android", style = MaterialTheme.typography.titleMedium)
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bật IME")
                        }
                        Button(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Chọn LuminaKey")
                        }
                    }
                }
            }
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
                    Text("Bố cục & Tính năng chuẩn Gboard", style = MaterialTheme.typography.titleMedium)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Gesture,
                        title = "Gõ lướt thông minh (Glide Typing)",
                        subtitle = "Lướt ngón tay qua các phím chữ để ghép từ nhanh kèm vệt sáng kính lỏng",
                        checked = featurePrefs.glideTypingEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(glideTypingEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Mic,
                        title = "Hiển thị nút Micro nhập giọng nói",
                        subtitle = "Đặt nút nhận diện giọng nói Android trực tiếp ở góc phải thanh công cụ",
                        checked = featurePrefs.voiceButtonEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(voiceButtonEnabled = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Chế độ Bàn phím nổi (Floating)",
                        subtitle = "Thu gọn bàn phím để kéo tự do trên màn hình lớn hoặc gõ linh hoạt",
                        checked = featurePrefs.floatingKeyboardMode,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(floatingKeyboardMode = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Keyboard,
                        title = "Hiển thị hàng phím số riêng (1–0)",
                        subtitle = "Khi tắt, bạn vẫn có thể nhấn giữ hàng Q–P để gõ số nhanh như Gboard",
                        checked = settings.showNumberRow,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(showNumberRow = checked) }
                        }
                    )

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Phản hồi rung khi nhấn phím (Haptic)",
                        subtitle = "Rung nhẹ khi chạm phím, nhấn giữ ký tự phụ và trượt phím Cách",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(hapticFeedback = checked) }
                        }
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Chiều cao bàn phím", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) }
                            },
                            valueRange = 0.8f..1.3f
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Độ bo góc mặt phím", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${settings.keyCornerRadiusDp.roundToInt()} dp",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyCornerRadiusDp.toFloat().coerceIn(6f, 20f),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(keyCornerRadiusDp = v.toDouble()) }
                            },
                            valueRange = 6f..20f
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chế độ gõ một tay", style = MaterialTheme.typography.bodyMedium)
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
        }
    }
}

@Composable
private fun TextCorrectionDetailSection(viewModel: LuminaViewModel) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()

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
                    SectionHeader(Icons.Rounded.Spellcheck, "Sửa chính tả & Thanh gợi ý 3 cột")
                    SettingSwitchRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Tự động sửa lỗi chính tả Tiếng Việt",
                        subtitle = "Tự khôi phục dấu thanh và sửa từ viết sai phổ biến khi nhấn Space",
                        checked = settings.autoSpellCheck,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(autoSpellCheck = checked) }
                        }
                    )
                    Text(
                        text = "Thanh gợi ý 3 cột kiểu Gboard luôn đặt gợi ý chính xác nhất (gõ tắt khớp, từ sửa chính tả hoặc gợi ý ngữ cảnh AI) ngay ở cột giữa nổi bật.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.AutoAwesome, "Trợ lý AI Tư duy sâu")
                    Text(
                        text = "Chạm biểu tượng AI trên thanh công cụ bàn phím để soát lỗi chính tả cả đoạn, viết lại theo phong cách lịch sự/tự nhiên hoặc dịch song ngữ Việt ↔ Anh tức thì.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyBatteryDetailSection(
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
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Lá chắn Bảo mật & Bảng nhớ tạm",
                        tint = ShieldEmerald
                    )
                    Text(
                        text = "LuminaKey tự động nhận diện ô mật khẩu, mã OTP và thẻ thanh toán trên Android để ngắt hoàn toàn AI đám mây và không bao giờ lưu lịch sử phím bấm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ContentPaste,
                        title = "Lịch sử Bảng nhớ tạm cục bộ",
                        subtitle = "Chỉ lưu trên máy, giữ vĩnh viễn mục đã ghim và tự động xóa mục thường sau 1 giờ (${clipboardItems.size} mục hiện có)",
                        checked = featurePrefs.clipboardHistoryEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateGboardFeaturePrefs { it.copy(clipboardHistoryEnabled = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Chế độ Ẩn danh (Incognito)",
                        subtitle = "Tạm dừng AI gợi ý và không lưu emoji hay bảng nhớ tạm",
                        checked = settings.incognitoMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(incognitoMode = checked) }
                        }
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.WifiOff,
                        title = "Chỉ xử lý trên thiết bị (Offline Privacy)",
                        subtitle = "Ngắt mọi yêu cầu AI đám mây, chỉ dùng bộ gõ & gõ tắt cục bộ",
                        checked = settings.offlinePrivacyMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(offlinePrivacyMode = checked) }
                        }
                    )
                    OutlinedButton(
                        onClick = { viewModel.clearUnpinnedClipboardItems() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_unpinned_clipboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa mục bảng nhớ tạm chưa ghim")
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearLocalCacheAndHistory() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_local_cache_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa sạch bộ nhớ đệm cục bộ")
                    }
                }
            }

            LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Hiệu suất & Tối ưu hóa Pin",
                        tint = EcoAmber
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Chế độ Tiết kiệm Pin (Eco Glass)",
                        subtitle = "Tắt bong bóng nổi phím & hiệu ứng nặng, giảm tần suất gọi AI để tối ưu pin",
                        checked = settings.ecoBatteryMode,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(ecoBatteryMode = checked) }
                        }
                    )
                }
            }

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
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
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
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
