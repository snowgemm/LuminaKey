package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BuiltInWallpapers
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
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeycapShape
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.LuminaViewModel

private enum class CommunityScopeFilter(val label: String) {
    ALL("Tất cả"),
    FEATURED("Nổi bật"),
    MINE("Của tôi"),
    LIKED("Đã thích")
}

private enum class CommunitySortOrder(val label: String) {
    POPULAR("Phổ biến"),
    MOST_LIKED("Yêu thích"),
    NEWEST("Mới nhất")
}

/**
 * Overhauled Community Theme Hub ("Kho Chủ đề Cộng đồng"):
 * - OCD symmetric mini-keyboard cards rendering actual wallpaper art, gradient, and synced font.
 * - Active "Đang dùng ✓" badge on currently applied community theme.
 * - Zero permanent Eye/Trash clutter: tap card to preview, long-press own theme to Remix/Delete.
 * - Fixed like double-count bug + Scope/Category/Sort filters + Remix directly into Studio.
 */
@Composable
fun CommunityThemesTab(
    viewModel: LuminaViewModel,
    onNavigateToStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val themes by viewModel.communityThemes.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedCommunityThemeIds.collectAsStateWithLifecycle()
    val currentSettings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val currentPrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val currentUid = remember { com.example.data.currentFirebaseUser()?.uid.orEmpty() }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedScope by rememberSaveable { mutableStateOf(CommunityScopeFilter.ALL) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSort by rememberSaveable { mutableStateOf(CommunitySortOrder.POPULAR) }
    var previewTheme by remember { mutableStateOf<CommunityTheme?>(null) }
    var showPublishDialog by rememberSaveable { mutableStateOf(false) }

    val filteredThemes = remember(themes, searchQuery, selectedScope, selectedCategory, selectedSort, likedIds, currentUid) {
        val q = searchQuery.trim().lowercase()
        val matched = themes.filter { theme ->
            val matchesScope = when (selectedScope) {
                CommunityScopeFilter.ALL -> true
                CommunityScopeFilter.FEATURED -> theme.id.startsWith("featured_")
                CommunityScopeFilter.MINE -> currentUid.isNotBlank() && theme.authorUid == currentUid && !theme.id.startsWith("featured_")
                CommunityScopeFilter.LIKED -> theme.id in likedIds
            }
            val matchesCat = selectedCategory == null || theme.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                theme.name.lowercase().contains(q) ||
                theme.description.lowercase().contains(q) ||
                theme.authorName.lowercase().contains(q)
            matchesScope && matchesCat && matchesQuery
        }
        when (selectedSort) {
            CommunitySortOrder.POPULAR -> matched.sortedByDescending { it.downloadsCount }
            CommunitySortOrder.MOST_LIKED -> matched.sortedByDescending { it.likesCount }
            CommunitySortOrder.NEWEST -> matched.sortedByDescending { it.createdAt?.seconds ?: 0L }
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
                    Column {
                        Text(
                            text = "Kho chủ đề cộng đồng",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Chạm để xem thử, dùng ngay hoặc sửa tiếp trong Giao diện",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

                    // Scope & Sort Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CommunityScopeFilter.entries.forEach { scope ->
                            FilterChip(
                                selected = selectedScope == scope,
                                onClick = { selectedScope = scope },
                                label = { Text(scope.label) },
                                modifier = Modifier.testTag("community_scope_${scope.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        CommunitySortOrder.entries.forEach { sort ->
                            FilterChip(
                                selected = selectedSort == sort,
                                onClick = { selectedSort = sort },
                                label = { Text(sort.label) },
                                modifier = Modifier.testTag("community_sort_${sort.name.lowercase()}")
                            )
                        }
                    }

                    // Category Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Mọi phong cách (${filteredThemes.size})") },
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
                                text = "Chưa có chủ đề nào phù hợp",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Thử đổi bộ lọc hoặc đăng chủ đề bạn tự làm lên nhé.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredThemes, key = { it.id }) { theme ->
                    val isLiked = theme.id in likedIds
                    val isOwner = currentUid.isNotBlank() && theme.authorUid == currentUid && !theme.id.startsWith("featured_")
                    val isActive = currentPrefs.activeCommunityThemeId == theme.id
                    CommunityThemeCard(
                        theme = theme,
                        isLiked = isLiked,
                        isOwner = isOwner,
                        isActive = isActive,
                        onPreview = { previewTheme = theme },
                        onApply = { viewModel.applyCommunityTheme(theme) },
                        onRemix = {
                            viewModel.applyCommunityTheme(theme, openForRemix = true)
                            onNavigateToStudio()
                        },
                        onToggleLike = { viewModel.toggleLikeCommunityTheme(theme) },
                        onDelete = { viewModel.deleteCommunityTheme(theme.id) }
                    )
                }
            }
        }

        if (com.example.data.currentFirebaseUser() != null) {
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
    }

    // Interactive Live Keyboard Preview Modal with Remix button
    previewTheme?.let { selected ->
        CommunityThemePreviewDialog(
            theme = selected,
            baseSettings = currentSettings,
            basePrefs = currentPrefs,
            onDismiss = { previewTheme = null },
            onRemixToStudio = {
                viewModel.applyCommunityTheme(selected, openForRemix = true)
                previewTheme = null
                onNavigateToStudio()
            },
            onApply = {
                viewModel.applyCommunityTheme(selected)
                previewTheme = null
            }
        )
    }

    // Publish Current Theme Dialog with Live Mini Preview
    if (showPublishDialog) {
        PublishCommunityThemeDialog(
            currentSettings = currentSettings,
            currentPrefs = currentPrefs,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, cat ->
                viewModel.publishCurrentThemeToCommunity(title, desc, cat)
                showPublishDialog = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommunityThemeCard(
    theme: CommunityTheme,
    isLiked: Boolean,
    isOwner: Boolean,
    isActive: Boolean,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    onRemix: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit
) {
    var showCardMenu by remember(theme.id) { mutableStateOf(false) }

    // Fix +2 like bug: Firestore already stores the updated likesCount; only add +1 locally for bundled featured presets.
    val displayedLikes = if (theme.id.startsWith("featured_")) {
        theme.likesCount + if (isLiked) 1L else 0L
    } else {
        theme.likesCount
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .combinedClickable(
                    onClick = onPreview,
                    onLongClick = { showCardMenu = true }
                )
                .testTag("community_theme_card_${theme.id}")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    MiniKeyboardArtworkPreview(
                        accentHex = theme.accentHex,
                        tintHex = theme.tintHex,
                        keyFillHex = theme.keyFillHex,
                        keyTextHex = theme.keyTextHex,
                        glassOpacity = theme.glassOpacity,
                        darkSurface = theme.darkSurface,
                        keyShapeStyle = theme.keyShapeStyle,
                        keyMaterialStyle = theme.keyMaterialStyle,
                        keyFontStyle = theme.keyFontStyle,
                        wallpaperPresetId = theme.wallpaperPresetId
                    )
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ShieldEmerald,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "Đang dùng",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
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
                        text = theme.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean symmetric stats row: Heart + Likes on left, Downloads on right (zero Eye/Trash clutter!)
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
                            text = "$displayedLikes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${theme.downloadsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Check else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isActive) "Đang dùng" else "Áp dụng", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Long-press Gboard-style Context Menu (Remix to Studio + Delete own theme)
        DropdownMenu(
            expanded = showCardMenu,
            onDismissRequest = { showCardMenu = false }
        ) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                text = { Text("Sửa trong Giao diện") },
                onClick = {
                    showCardMenu = false
                    onRemix()
                }
            )
            if (isOwner) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    text = { Text("Xóa chủ đề của tôi", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showCardMenu = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
internal fun MiniKeyboardArtworkPreview(
    accentHex: String,
    tintHex: String,
    keyFillHex: String,
    keyTextHex: String,
    glassOpacity: Double,
    darkSurface: Boolean,
    keyShapeStyle: String,
    keyMaterialStyle: String,
    keyFontStyle: String,
    wallpaperPresetId: String,
    modifier: Modifier = Modifier
) {
    val accent = parseHexColor(accentHex, MaterialTheme.colorScheme.primary)
    val tint = parseHexColor(tintHex, if (darkSurface) Color(0xFF0F172A) else Color(0xFFE0F2FE))
    val keyFill = parseHexColor(keyFillHex, if (darkSurface) Color(0xFF1E293B) else Color.White)
    val keyText = parseHexColor(keyTextHex, if (darkSurface) Color(0xFFF8FAFC) else Color(0xFF0F172A))
    val shapeStyle = KeyShapeStyle.fromRaw(keyShapeStyle)
    val fontFamily = remember(keyFontStyle) { resolveKeyFontFamily(keyFontStyle) }
    val keyShape = remember(shapeStyle) { resolveKeycapShape(shapeStyle, cornerRadiusDp = 8f) }
    val wallpaperRes = remember(wallpaperPresetId) {
        BuiltInWallpapers.findById(wallpaperPresetId)?.drawableRes
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(94.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.96f),
                        accent.copy(alpha = if (darkSurface) 0.42f else 0.26f),
                        tint.copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), accent.copy(alpha = 0.3f))),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        if (wallpaperRes != null) {
            Image(
                painter = painterResource(id = wallpaperRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (darkSurface) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.18f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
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
                    text = KeyMaterialStyle.fromRaw(keyMaterialStyle).label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (wallpaperRes != null) Color.White else keyText.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
                            .background(keyFill.copy(alpha = glassOpacity.toFloat().coerceIn(0.45f, 0.95f)))
                            .border(0.6.dp, Color.White.copy(alpha = 0.42f), keyShape),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(20.dp)
                        .clip(keyShape)
                        .background(keyFill.copy(alpha = 0.68f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("123", fontSize = 8.sp, fontFamily = fontFamily, color = keyText)
                }
                Box(
                    modifier = Modifier
                        .weight(3.2f)
                        .height(20.dp)
                        .clip(keyShape)
                        .background(keyFill.copy(alpha = 0.86f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.4f), keyShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Lumina", fontSize = 8.sp, fontFamily = fontFamily, color = keyText.copy(alpha = 0.78f))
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
}

@Composable
private fun CommunityThemePreviewDialog(
    theme: CommunityTheme,
    baseSettings: KeyboardSettings,
    basePrefs: GboardFeaturePrefs,
    onDismiss: () -> Unit,
    onRemixToStudio: () -> Unit,
    onApply: () -> Unit
) {
    var previewInput by remember { mutableStateOf("Xin chào LuminaKey ") }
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
            customFontPath = "",
            customKeyFillHex = theme.keyFillHex,
            customKeyTextHex = theme.keyTextHex,
            floatingKeyboardMode = false,
            splitKeyboardMode = false,
            bottomLiftDp = 0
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
                            text = "${theme.authorName}, ${CommunityThemeCategory.fromRaw(theme.category).displayLabel}, ${theme.downloadsCount} lượt dùng",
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
                            suggestions = listOf("Xin chào", "Liquid Glass", "Mượt quá"),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRemixToStudio,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("remix_community_theme_button")
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Sửa trong Giao diện", maxLines = 1)
                    }
                    Button(
                        onClick = onApply,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_apply_preview_theme")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Áp dụng ngay")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublishCommunityThemeDialog(
    currentSettings: KeyboardSettings = KeyboardSettings(),
    currentPrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    onDismiss: () -> Unit,
    onPublish: (String, String, CommunityThemeCategory) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(CommunityThemeCategory.LIQUID_GLASS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đăng chủ đề lên cộng đồng") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniKeyboardArtworkPreview(
                    accentHex = currentSettings.customAccentHex,
                    tintHex = currentPrefs.wallpaperTintHex.ifBlank {
                        if (currentPrefs.customThemeDarkSurface) "#0F172A" else "#F2F7FC"
                    },
                    keyFillHex = currentPrefs.customKeyFillHex.ifBlank {
                        if (currentPrefs.customThemeDarkSurface) "#1E293B" else "#FFFFFF"
                    },
                    keyTextHex = currentPrefs.customKeyTextHex.ifBlank {
                        if (currentPrefs.customThemeDarkSurface) "#F8FAFC" else "#0F172A"
                    },
                    glassOpacity = currentSettings.glassOpacity,
                    darkSurface = currentPrefs.customThemeDarkSurface,
                    keyShapeStyle = currentPrefs.keyShapeStyle,
                    keyMaterialStyle = currentPrefs.keyMaterialStyle,
                    keyFontStyle = currentPrefs.keyFontStyle,
                    wallpaperPresetId = currentPrefs.wallpaperPresetId
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Tên chủ đề *") },
                    placeholder = { Text("Ví dụ: Đêm lam tím") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_theme_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 120) description = it },
                    label = { Text("Mô tả ngắn") },
                    placeholder = { Text("Gõ đêm êm mắt, font sắc nét...") },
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
                    val cleanTitle = title.trim().ifEmpty { "Chủ đề trong mờ" }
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
