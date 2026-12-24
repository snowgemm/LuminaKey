package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CommunityTheme
import com.example.data.currentFirebaseUser
import com.example.ui.components.CompactRow
import com.example.ui.components.LuminaSheet
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RoundButton
import com.example.ui.components.ScreenTitle
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyCorner
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.systemTokens
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.flow.drop

private enum class AppearancePage(val title: String) {
    MAIN("Giao diện"), EDIT("Chỉnh phím và chữ"), OWN("Của bạn"), COMMUNITY("Cộng đồng")
}

private enum class AppearanceSheet { MORE, SAVE, PUBLISH }

/**
 * Tab Giao diện: dãy thẻ ảnh với bàn phím thật bên trong. Vuốt để xem thử, bấm "Dùng giao diện này" mới lưu.
 * Ba trang con đặt bàn phím thật ở đáy màn hình để thấy ngay từng thay đổi.
 */
@Composable
internal fun AppearanceTab(
    viewModel: LuminaViewModel,
    onBack: (() -> Unit)?,
    onDetailChange: (Boolean) -> Unit,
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
    var page by rememberSaveable { mutableStateOf(AppearancePage.MAIN) }
    var sheet by remember { mutableStateOf<AppearanceSheet?>(null) }
    LaunchedEffect(page) { onDetailChange(page != AppearancePage.MAIN) }

    // Thêm font hoặc ảnh thì view model lưu luôn. Thêm font không được làm mất chủ đề đang xem thử.
    LaunchedEffect(active) {
        look = if (look != saved && active.withFontOf(saved) == saved) look.withFontOf(active) else active
        saved = active
    }

    val dynamic = remember(context, dark) { systemTokens(context, dark) }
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
    val applyButton: @Composable (Modifier) -> Unit = { place ->
        val changed = look != active
        // Nút mang màu nhấn của giao diện đang xem thử, không phải của giao diện đang dùng.
        val accent = LuminaThemes.app(LocalLumina.current.isDark, look.tokens(dark, dynamic))
        CompositionLocalProvider(LocalLumina provides accent) {
            PrimaryButton(if (changed) "Dùng giao diện này" else "Đang dùng", apply, place.fillMaxWidth().testTag("appearance_apply"), enabled = changed)
        }
    }
    val signedIn = remember { currentFirebaseUser() != null }

    if (page != AppearancePage.MAIN) BackHandler { page = AppearancePage.MAIN } else if (onBack != null) BackHandler(onBack = onBack)

    if (page == AppearancePage.MAIN) {
        val cards = remember(look, active, dark, dynamic) { lookCards(look, dark, dynamic) }
        val selected = cards.indexOfFirst { it.look == look }.coerceAtLeast(0)
        val pager = rememberPagerState(selected) { cards.size }
        val latest by rememberUpdatedState(cards)
        val shown by rememberUpdatedState(selected)
        LaunchedEffect(pager) {
            snapshotFlow { pager.settledPage }.drop(1).collect { at ->
                if (at != shown) latest.getOrNull(at)?.let { change(it.look) }
            }
        }
        LaunchedEffect(selected) { if (pager.targetPage != selected) pager.animateScrollToPage(selected) }

        ScrollScreen(modifier.statusBarsPadding(), bottomSpace = 100.dp, wide = true) {
            Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp)) {
                ScreenTitle(AppearancePage.MAIN.title) {
                    RoundButton(Icons.Outlined.Tune, "Thêm lựa chọn", { sheet = AppearanceSheet.MORE }, Modifier.testTag("appearance_more"))
                }
            }
            LookPager(cards, pager, settings, prefs)
            Text(
                cards[selected].name, style = MaterialTheme.typography.headlineMedium, color = LocalLumina.current.ink,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)
            )
            LookThumbs(cards, selected, { change(cards[it].look) }, pickPhoto, Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp))
            applyButton(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 14.dp))
        }
    } else {
        val shownSettings = remember(settings, look) { look.applyTo(settings).docked() }
        val shownPrefs = remember(prefs, look) { look.applyTo(prefs).docked() }
        val tokens = remember(shownSettings, shownPrefs, dark) { resolveKeyboardTokens(shownSettings, shownPrefs, dark, dynamic) }
        DockedPage(page.title, { page = AppearancePage.MAIN }, applyButton, { KeyboardPreview(shownSettings, shownPrefs, it) }, modifier) {
            when (page) {
                AppearancePage.OWN -> OwnThemes(viewModel, look, signedIn, dark, change, onSave = { sheet = AppearanceSheet.SAVE })
                AppearancePage.COMMUNITY -> CommunityThemes(viewModel, look, onPreview = { theme ->
                    community = theme
                    look = look.withCommunity(theme)
                })
                else -> CompositionLocalProvider(LocalLumina provides LuminaThemes.app(LocalLumina.current.isDark, tokens)) {
                    AppearanceEditor(
                        look, tokens, resolveKeyCorner(shownSettings, shownPrefs).value, customFonts,
                        onChange = change,
                        onImportFont = { viewModel.importCustomFont(context, it) },
                        onPickPhoto = pickPhoto
                    )
                }
            }
        }
    }

    when (sheet) {
        AppearanceSheet.MORE -> LuminaSheet("Thêm lựa chọn", { sheet = null }) {
            val open = { next: AppearancePage -> sheet = null; page = next }
            CompactRow(AppearancePage.EDIT.title, null, Icons.Outlined.TextFields, { open(AppearancePage.EDIT) }, Modifier.testTag("appearance_edit"))
            CompactRow(AppearancePage.OWN.title, null, Icons.Outlined.BookmarkBorder, { open(AppearancePage.OWN) })
            CompactRow(AppearancePage.COMMUNITY.title, null, Icons.Outlined.Groups, { open(AppearancePage.COMMUNITY) })
            if (signedIn && look == active && look.choice == ThemeChoice.Custom) {
                CompactRow("Chia sẻ lên cộng đồng", null, Icons.Outlined.Share, { sheet = AppearanceSheet.PUBLISH })
            }
            CompactRow("Về giao diện ban đầu", null, Icons.Outlined.RestartAlt, { sheet = null; change(look.reset()) })
        }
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

/** Trang con: nội dung cuộn ở trên, nút lưu và bàn phím thật đứng yên ở đáy. */
@Composable
private fun DockedPage(
    title: String,
    onBack: () -> Unit,
    applyButton: @Composable (Modifier) -> Unit,
    keyboard: @Composable (bottomInset: androidx.compose.ui.unit.Dp) -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenTitle(title, onBack = onBack)
        ScrollScreen(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars), bottomSpace = 8.dp, content = content)
        applyButton(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 10.dp))
        keyboard(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    }
}

/** Các ảnh có sẵn, màu theo máy, rồi ảnh riêng và màu tự chọn nếu đã có. */
private fun lookCards(look: KeyboardLook, dark: Boolean, dynamic: LuminaTokens?): List<LookCard> = buildList {
    fun put(key: String, name: String, next: KeyboardLook, spoken: String = name) =
        add(LookCard(key, name, spoken, next, next.tokens(dark, dynamic)))
    val choice = look.choice
    LuminaThemes.all.forEach { row ->
        val same = LuminaThemes.all.filter { it.name == row.name }
        val at = same.indexOf(row)
        // Mã cũ trong máy vẫn được giữ nguyên cho tới khi người dùng chọn lại.
        val next = if (choice == ThemeChoice.Row(row)) look else look.withRow(row)
        put(row.id, row.name, next, if (at == 0) row.name else "${row.name} ${at + 1}")
    }
    if (dynamic != null) put("system", "Theo máy", if (choice == ThemeChoice.System) look else look.withSystem())
    if (look.photoPath.isNotBlank()) put("photo", "Ảnh riêng", if (choice == ThemeChoice.Photo) look else look.withPhoto())
    if (choice == ThemeChoice.Custom || look.hasOwnColors) put("own", "Của bạn", if (choice == ThemeChoice.Custom) look else look.withOwnColors())
}
