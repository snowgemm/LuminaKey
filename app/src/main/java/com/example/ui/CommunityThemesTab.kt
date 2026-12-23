package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommunityTheme
import com.example.data.CommunityThemeCategory
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.ThemeMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeycapShape
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Dedicated Community Theme Gallery ("Kho Chủ đề Cộng đồng"):
 * Browse, search, filter, interactively preview, like, apply in 1 tap, and publish
 * Liquid Glass keyboard themes shared via Firebase Firestore.
 */
@Composable
fun CommunityThemesTab(
    viewModel: LuminaViewModel,
    modifier: Modifier = Modifier
) {
    val themes by viewModel.communityThemes.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedCommunityThemeIds.collectAsStateWithLifecycle()
    val currentSettings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val currentPrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val currentUid = remember { Firebase.auth.currentUser?.uid.orEmpty() }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var previewTheme by remember { mutableStateOf<CommunityTheme?>(null) }
    var showPublishDialog by rememberSaveable { mutableStateOf(false) }

    val filteredThemes = remember(themes, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        themes.filter { theme ->
            val matchesCat = selectedCategory == null || theme.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                theme.name.lowercase().contains(q) ||
                theme.description.lowercase().contains(q) ||
                theme.authorName.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 166.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kho Chủ đề Cộng đồng",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Khám phá, xem thử trực tiếp và áp dụng 1 chạm các mẫu Liquid Glass từ cộng đồng",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm tên chủ đề, tác giả...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("community_theme_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Tất cả (${themes.size})") },
                            modifier = Modifier.testTag("community_cat_all")
                        )
                        CommunityThemeCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.name,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat.name) null else cat.name
                                },
                                label = { Text(cat.displayLabel) },
                                modifier = Modifier.testTag("community_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredThemes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Chưa tìm thấy chủ đề phù hợp",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Hãy thử từ khóa khác hoặc đăng chủ đề Liquid Glass của riêng bạn lên cộng đồng.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredThemes, key = { it.id }) { theme ->
                    CommunityThemeCard(
                        theme = theme,
                        isLiked = theme.id in likedIds,
                        isOwner = currentUid.isNotBlank() && theme.authorUid == currentUid && !theme.id.startsWith("featured_"),
                        onPreview = { previewTheme = theme },
                        onApply = { viewModel.applyCommunityTheme(theme) },
                        onToggleLike = { viewModel.toggleLikeCommunityTheme(theme) },
                        onDelete = { viewModel.deleteCommunityTheme(theme.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showPublishDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("publish_community_theme_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text("Đăng chủ đề", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // Interactive Live Keyboard Preview Modal
    previewTheme?.let { selected ->
        CommunityThemePreviewDialog(
            theme = selected,
            baseSettings = currentSettings,
            basePrefs = currentPrefs,
            onDismiss = { previewTheme = null },
            onApply = {
                viewModel.applyCommunityTheme(selected)
                previewTheme = null
            }
        )
    }

    // Publish Current Theme to Community Dialog
    if (showPublishDialog) {
        PublishCommunityThemeDialog(
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, cat ->
                viewModel.publishCurrentThemeToCommunity(title, desc, cat)
                showPublishDialog = false
            }
        )
    }
}

@Composable
private fun CommunityThemeCard(
    theme: CommunityTheme,
    isLiked: Boolean,
    isOwner: Boolean,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = parseHexColor(theme.accentHex, MaterialTheme.colorScheme.primary)
    val tint = parseHexColor(theme.tintHex, if (theme.darkSurface) Color(0xFF0F172A) else Color(0xFFE0F2FE))
    val keyFill = parseHexColor(theme.keyFillHex, if (theme.darkSurface) Color(0xFF1E293B) else Color.White)
    val keyText = parseHexColor(theme.keyTextHex, if (theme.darkSurface) Color(0xFFF8FAFC) else Color(0xFF0F172A))
    val shapeStyle = KeyShapeStyle.fromRaw(theme.keyShapeStyle)
    val fontFamily = resolveKeyFontFamily(theme.keyFontStyle)
    val keyShape = resolveKeycapShape(shapeStyle, cornerRadiusDp = 8f)

    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_theme_card_${theme.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live Mini Liquid Glass Keyboard Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                tint.copy(alpha = 0.95f),
                                accent.copy(alpha = if (theme.darkSurface) 0.42f else 0.28f),
                                tint.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.65f), accent.copy(alpha = 0.3f))
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(onClick = onPreview)
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Mini suggestion strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = KeyMaterialStyle.fromRaw(theme.keyMaterialStyle).label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = keyText.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Row 1 mini keys
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf("Q", "W", "E", "R", "T", "Y").forEach { letter ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .clip(keyShape)
                                    .background(keyFill.copy(alpha = theme.glassOpacity.toFloat().coerceIn(0.45f, 0.95f)))
                                    .border(0.6.dp, Color.White.copy(alpha = 0.45f), keyShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    fontFamily = fontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = keyText
                                )
                            }
                        }
                    }
                    // Bottom row with Space & Accent Enter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(20.dp)
                                .clip(keyShape)
                                .background(keyFill.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("123", fontSize = 8.sp, color = keyText)
                        }
                        Box(
                            modifier = Modifier
                                .weight(3.2f)
                                .height(20.dp)
                                .clip(keyShape)
                                .background(keyFill.copy(alpha = 0.85f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.4f), keyShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Lumina", fontSize = 8.sp, fontFamily = fontFamily, color = keyText.copy(alpha = 0.75f))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(20.dp)
                                .clip(keyShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("↵", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "bởi ${theme.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_theme_${theme.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Thích chủ đề",
                            tint = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${theme.likesCount + if (isLiked) 1 else 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.testTag("preview_theme_${theme.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Xem thử chủ đề",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (isOwner) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_community_theme_${theme.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Xóa chủ đề của tôi",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onApply,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_community_theme_${theme.id}")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Áp dụng", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CommunityThemePreviewDialog(
    theme: CommunityTheme,
    baseSettings: KeyboardSettings,
    basePrefs: GboardFeaturePrefs,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    var previewInput by remember { mutableStateOf("Xin chào LuminaKey! ") }
    var previewShifted by remember { mutableStateOf(false) }
    var previewSymbols by remember { mutableStateOf(false) }

    val previewSettings = remember(theme, baseSettings) {
        baseSettings.copy(
            themeMode = ThemeMode.CUSTOM.name,
            customAccentHex = theme.accentHex,
            glassOpacity = theme.glassOpacity.coerceIn(0.2, 0.95)
        )
    }
    val previewPrefs = remember(theme, basePrefs) {
        basePrefs.copy(
            visualStyle = if (theme.wallpaperPresetId.isNotBlank()) {
                KeyboardVisualStyle.CUSTOM_WALLPAPER.name
            } else {
                KeyboardVisualStyle.LIQUID_GLASS.name
            },
            customThemeDarkSurface = theme.darkSurface,
            wallpaperPresetId = theme.wallpaperPresetId,
            wallpaperImagePath = "",
            wallpaperTintHex = theme.tintHex,
            glassBlurDp = theme.glassBlurDp.toFloat().coerceIn(0f, 28f),
            keyShapeStyle = KeyShapeStyle.fromRaw(theme.keyShapeStyle).name,
            keyMaterialStyle = KeyMaterialStyle.fromRaw(theme.keyMaterialStyle).name,
            keyFontStyle = KeyFontStyle.fromRaw(theme.keyFontStyle).name,
            customKeyFillHex = theme.keyFillHex,
            customKeyTextHex = theme.keyTextHex,
            floatingKeyboardMode = false,
            splitKeyboardMode = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.95f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = theme.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${theme.authorName} · ${CommunityThemeCategory.fromRaw(theme.category).displayLabel} · ${theme.downloadsCount} lượt dùng",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng xem thử")
                    }
                }

                if (theme.description.isNotBlank()) {
                    Text(
                        text = theme.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live interactive typed buffer
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewInput + "▌",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Real LiquidGlassKeyboard rendered with the exact community theme!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    LuminaKeyTheme(settings = previewSettings, featurePrefs = previewPrefs) {
                        LiquidGlassKeyboard(
                            settings = previewSettings,
                            featurePrefs = previewPrefs,
                            isShifted = previewShifted,
                            isCapsLock = false,
                            isSymbolsLayer = previewSymbols,
                            isSensitiveField = false,
                            suggestions = listOf("Xin chào", "Kính lỏng", "Đẹp quá"),
                            aiSuggestions = emptyList(),
                            spellFix = null,
                            matchingShortcutExpansion = null,
                            isFetchingAiSuggestions = false,
                            aiAssistState = AiAssistUiState.Idle,
                            recentEmojis = listOf("✨", "❤️", "😂", "🔥"),
                            showAiControls = false,
                            onCharKey = { c ->
                                val out = if (previewShifted) c.uppercaseChar() else c.lowercaseChar()
                                previewInput += out
                                previewShifted = false
                            },
                            onPunctuationKey = { p -> previewInput += p },
                            onBackspace = { if (previewInput.isNotEmpty()) previewInput = previewInput.dropLast(1) },
                            onSpace = { previewInput += " " },
                            onEnter = { previewInput += "\n" },
                            onShift = { previewShifted = !previewShifted },
                            onToggleSymbols = { previewSymbols = !previewSymbols },
                            onToggleInputMethod = {},
                            onCycleLanguage = {},
                            onSetOneHanded = {},
                            onSuggestionClick = { w -> previewInput += "$w " },
                            onEmojiClick = { e -> previewInput += e },
                            onRunAiAction = {},
                            onApplyAiResult = {},
                            onDismissAi = {}
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Đóng")
                    }
                    Button(
                        onClick = onApply,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_apply_preview_theme")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Áp dụng chủ đề này")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishCommunityThemeDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, CommunityThemeCategory) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(CommunityThemeCategory.LIQUID_GLASS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đăng chủ đề lên Kho Cộng đồng") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hệ thống sẽ đóng gói màu sắc, độ mờ Liquid Glass, font chữ, hình dáng phím và ảnh nền mẫu hiện tại để chia sẻ với cộng đồng LuminaKey.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Tên chủ đề *") },
                    placeholder = { Text("Ví dụ: Cực Quang Kính Trong") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_theme_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 120) description = it },
                    label = { Text("Mô tả ngắn") },
                    placeholder = { Text("Phong cách tinh khiết, dịu mắt khi gõ đêm...") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_theme_desc_input")
                )
                Text("Danh mục", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CommunityThemeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifEmpty { "Chủ đề Liquid Glass" }
                    onPublish(cleanTitle, description.trim(), category)
                },
                modifier = Modifier.testTag("confirm_publish_community_theme")
            ) {
                Text("Đăng ngay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
