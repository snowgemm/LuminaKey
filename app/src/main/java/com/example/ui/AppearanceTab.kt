package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommunityTheme
import com.example.data.currentFirebaseUser
import com.example.ui.components.PanelHeader
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.pick
import com.example.ui.theme.resolveKeyCorner
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.systemTokens
import com.example.viewmodel.LuminaViewModel

/**
 * Tab Giao diện. Bản xem thử là bàn phím thật, nằm đúng chỗ của nó ở đáy màn hình.
 * Chạm chủ đề là đổi ngay ở bản xem thử, bấm "Dùng giao diện này" mới lưu.
 */
@Composable
internal fun AppearanceTab(
    viewModel: LuminaViewModel,
    bottomInset: Dp,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val customFonts by viewModel.customFonts.collectAsStateWithLifecycle()
    val active = remember(settings, prefs) { KeyboardLook(settings, prefs) }
    var saved by remember { mutableStateOf(active) }
    var look by remember { mutableStateOf(active) }
    var community by remember { mutableStateOf<CommunityTheme?>(null) }
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<AppearanceSheet?>(null) }

    // Thêm font hoặc ảnh thì view model lưu luôn. Thêm font không được làm mất chủ đề đang xem thử.
    LaunchedEffect(active) {
        look = if (look != saved && active.withFontOf(saved) == saved) look.withFontOf(active) else active
        saved = active
    }

    val shownSettings = remember(settings, look) { look.applyTo(settings).docked() }
    val shownPrefs = remember(prefs, look) { look.applyTo(prefs).docked() }
    val dynamic = remember(context, dark) { systemTokens(context, dark) }
    val tokens = remember(shownSettings, shownPrefs, dark) { resolveKeyboardTokens(shownSettings, shownPrefs, dark, dynamic) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let { viewModel.setCustomWallpaper(context, it) }
    }
    val pickPhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val change = { next: KeyboardLook ->
        look = next
        community = community?.takeIf { it.id == next.communityId }
    }
    val apply = {
        val theme = community
        if (theme != null) viewModel.applyCommunityTheme(theme)
        viewModel.updateSettings { look.applyTo(it) }
        viewModel.updateGboardFeaturePrefs { look.applyTo(it) }
        community = null
    }
    val signedIn = remember { currentFirebaseUser() != null }

    if (editing) BackHandler { editing = false } else if (onBack != null) BackHandler(onBack = onBack)

    val scroll = rememberScrollState()
    LaunchedEffect(editing) { scroll.scrollTo(0) }
    Column(modifier.fillMaxSize()) {
        ScrollScreen(Modifier.weight(1f), scroll) {
            if (editing) {
                PanelHeader("Chỉnh phím và chữ", { editing = false })
                AppearanceEditor(
                    look, tokens, resolveKeyCorner(shownSettings, shownPrefs).value, customFonts,
                    onChange = change,
                    onImportFont = { viewModel.importCustomFont(context, it) },
                    onPickPhoto = pickPhoto
                )
            } else {
                ScreenTitle("Giao diện", onBack = onBack) {
                    AppearanceMenu(
                        canPublish = signedIn && look == active && look.choice == ThemeChoice.Custom,
                        onPublish = { sheet = AppearanceSheet.PUBLISH },
                        onReset = { change(KeyboardLook.Default.copy(photoPath = look.photoPath, bedHex = look.bedHex, keyHex = look.keyHex, accentHex = look.accentHex, inkHex = look.inkHex, darkSurface = look.darkSurface)) }
                    )
                }
                SegmentedControl(
                    listOf("Có sẵn", "Của bạn", "Cộng đồng"), segment, { segment = it },
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                )
                when (segment) {
                    0 -> ThemeTileGrid(builtInTiles(look, dark, dynamic, change, pickPhoto))
                    1 -> OwnThemes(viewModel, look, signedIn, dark, change, onSave = { sheet = AppearanceSheet.SAVE })
                    else -> CommunityThemes(viewModel, look, onPreview = { theme ->
                        community = theme
                        look = look.withCommunity(theme)
                    })
                }
            }
        }
        // Hai nút đứng yên ngay trên bàn phím để luôn với tới, kể cả khi danh sách dài.
        HorizontalDivider(color = if (scroll.canScrollForward) LocalLumina.current.hairline else Color.Transparent)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!editing) {
                SecondaryButton("Chỉnh phím và chữ", { editing = true }, Modifier.weight(1f).fillMaxHeight().testTag("appearance_edit"))
            }
            val changed = look != active
            PrimaryButton(
                if (changed) "Dùng giao diện này" else "Đang dùng", apply,
                Modifier.weight(1f).fillMaxHeight().testTag("appearance_apply"), enabled = changed
            )
        }
        KeyboardPreview(shownSettings, shownPrefs, bottomInset)
    }

    when (sheet) {
        AppearanceSheet.SAVE -> SaveThemeSheet({ sheet = null }) { name ->
            apply()
            viewModel.saveCustomTheme(name, look.accentHex, look.bedHex, settings.glassOpacity, look.darkSurface)
            sheet = null
        }
        AppearanceSheet.PUBLISH -> PublishThemeSheet({ sheet = null }) { name, note, category ->
            viewModel.publishCurrentThemeToCommunity(name, note, category)
            sheet = null
        }
        null -> Unit
    }
}

internal enum class AppearanceSheet { SAVE, PUBLISH }

private fun builtInTiles(
    look: KeyboardLook,
    dark: Boolean,
    dynamic: LuminaTokens?,
    onChange: (KeyboardLook) -> Unit,
    onPickPhoto: () -> Unit
): List<ThemeTileData> {
    val choice = look.choice
    return buildList {
        LuminaThemes.all.forEach { row ->
            add(ThemeTileData(row.id, row.name, row.pick(dark), choice == ThemeChoice.Row(row)) { onChange(look.withRow(row)) })
        }
        if (dynamic != null) {
            add(ThemeTileData("system", "Theo máy", dynamic, choice == ThemeChoice.System) { onChange(look.withSystem()) })
        }
        add(
            ThemeTileData("photo", "Ảnh riêng", null, choice == ThemeChoice.Photo) {
                if (look.photoPath.isBlank() || choice == ThemeChoice.Photo) onPickPhoto() else onChange(look.withPhoto())
            }
        )
    }
}

@Composable
private fun AppearanceMenu(canPublish: Boolean, onPublish: () -> Unit, onReset: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val tokens = LocalLumina.current
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "Thêm lựa chọn", tint = tokens.ink)
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            if (canPublish) {
                DropdownMenuItem(
                    text = { Text("Chia sẻ lên cộng đồng", style = MaterialTheme.typography.bodyMedium) },
                    onClick = { open = false; onPublish() }
                )
            }
            DropdownMenuItem(
                text = { Text("Về giao diện ban đầu", style = MaterialTheme.typography.bodyMedium) },
                onClick = { open = false; onReset() }
            )
        }
    }
}
