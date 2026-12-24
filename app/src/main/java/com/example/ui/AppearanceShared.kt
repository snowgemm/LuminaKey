package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommunityTheme
import com.example.data.CommunityThemeCategory
import com.example.data.currentFirebaseUser
import com.example.data.firebaseAuthOrNull
import com.example.ui.components.ChoiceChip
import com.example.ui.components.LuminaSheet
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyboardTokens
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel

internal fun KeyboardLook.tokens(dark: Boolean, dynamic: LuminaTokens? = null): LuminaTokens =
    resolveKeyboardTokens(applyTo(KeyboardSettings()), applyTo(GboardFeaturePrefs()), dark, dynamic)

/** Mục Của bạn: màu tự chọn đang có trên máy và các giao diện đã lưu theo tài khoản. */
@Composable
internal fun OwnThemes(
    viewModel: LuminaViewModel,
    look: KeyboardLook,
    signedIn: Boolean,
    dark: Boolean,
    onChange: (KeyboardLook) -> Unit,
    onSave: () -> Unit
) {
    val state by viewModel.themesState.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMoreThemes.collectAsStateWithLifecycle()
    val presets = (state as? DataUiState.Success)?.data.orEmpty()
    val isCustom = look.choice == ThemeChoice.Custom
    val selected = presets.firstOrNull { isCustom && look == look.withPreset(it) }
    val tiles = buildList {
        if (look.hasOwnColors && look.communityId.isBlank() && selected == null) {
            add(ThemeTileData("own", "Màu tự chọn", look.withOwnColors().tokens(dark), isCustom) { onChange(look.withOwnColors()) })
        }
        presets.forEach { preset ->
            add(ThemeTileData(preset.id, preset.name, look.withPreset(preset).tokens(dark), preset == selected) { onChange(look.withPreset(preset)) })
        }
    }

    if (tiles.isEmpty()) {
        Note("Bạn chưa có giao diện riêng", "Vào Chỉnh phím và chữ rồi chọn màu, giao diện của bạn sẽ hiện ở đây.")
    } else {
        ThemeTileGrid(tiles)
    }
    (state as? DataUiState.Error)?.let { Note(null, it.message) }
    if (!signedIn && firebaseAuthOrNull() != null) {
        Note(null, "Muốn lưu nhiều giao diện, bạn đăng nhập Google trong Riêng tư và dữ liệu.")
    }
    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (signedIn && isCustom && selected == null) SecondaryButton("Lưu giao diện này", onSave)
        if (selected != null) SecondaryButton("Xóa ${selected.name}", { viewModel.deleteCustomTheme(selected.id) })
        if (hasMore) SecondaryButton("Xem thêm", viewModel::loadMoreThemes)
    }
}

/** Mục Cộng đồng. Chạm để xem thử, bấm tim để thích. */
@Composable
internal fun CommunityThemes(viewModel: LuminaViewModel, look: KeyboardLook, onPreview: (CommunityTheme) -> Unit) {
    val themes by viewModel.communityThemes.collectAsStateWithLifecycle()
    val liked by viewModel.likedCommunityThemeIds.collectAsStateWithLifecycle()
    val myUid = remember { currentFirebaseUser()?.uid }
    val current = themes.firstOrNull { it.id == look.communityId }

    ThemeTileGrid(themes.map { theme ->
        ThemeTileData(theme.id, theme.name, look.withCommunity(theme).tokens(false), theme == current) { onPreview(theme) }
    })
    if (current == null) {
        Note(null, "Chạm một giao diện để xem thử trên bàn phím bên dưới.")
        return
    }
    val builtIn = current.id.startsWith("featured_")
    val tokens = LocalLumina.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(current.name, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            Text(
                current.description.ifBlank { "Chưa có lời giới thiệu" },
                style = MaterialTheme.typography.bodySmall, color = tokens.ink2
            )
            Text(
                if (builtIn) "Có sẵn từ LuminaKey" else "${current.authorName} chia sẻ, ${current.likesCount} lượt thích",
                style = MaterialTheme.typography.bodySmall, color = tokens.ink2
            )
        }
        if (!builtIn) {
            val isLiked = current.id in liked
            IconButton(onClick = { viewModel.toggleLikeCommunityTheme(current) }) {
                Icon(
                    if (isLiked) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Bỏ thích" else "Thích", tint = tokens.ink
                )
            }
        }
    }
    if (!builtIn && myUid != null && current.authorUid == myUid) {
        SecondaryButton(
            "Gỡ khỏi cộng đồng", { viewModel.deleteCommunityTheme(current.id) },
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun Note(title: String?, body: String) {
    val tokens = LocalLumina.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
    }
}

@Composable
internal fun SaveThemeSheet(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    LuminaSheet("Lưu giao diện này", onDismiss) {
        SheetBody {
            PlainField(name, { name = it.take(40) }, "Tên, ví dụ: Xanh đi học", singleLine = true)
            PrimaryButton("Lưu", { onSave(name.trim()) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
    }
}

@Composable
internal fun PublishThemeSheet(onDismiss: () -> Unit, onPublish: (String, String, CommunityThemeCategory) -> Unit) {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CommunityThemeCategory.LIQUID_GLASS) }
    LuminaSheet("Chia sẻ lên cộng đồng", onDismiss) {
        SheetBody {
            Text(
                "Người khác sẽ thấy tên tài khoản Google của bạn cùng giao diện này.",
                style = MaterialTheme.typography.bodyMedium, color = LocalLumina.current.ink2
            )
            PlainField(name, { name = it.take(48) }, "Tên giao diện", singleLine = true)
            PlainField(note, { note = it.take(160) }, "Lời giới thiệu ngắn")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommunityThemeCategory.entries.forEach { ChoiceChip(it.displayLabel, it == category, { category = it }) }
            }
            PrimaryButton("Chia sẻ", { onPublish(name.trim(), note.trim(), category) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
        }
    }
}

@Composable
private fun SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content
    )
}
