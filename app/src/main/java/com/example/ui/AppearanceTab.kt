package com.example.ui

import com.example.ui.options.EditorTab
import com.example.ui.options.Choices
import com.example.ui.editor.LookEditor
import com.example.data.DayNightMode
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.community.CommunityDockedPage
import com.example.ui.community.PublishForm
import com.example.viewmodel.UseAs
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.data.LuminaCrashGuard
import com.example.data.currentFirebaseUser
import com.example.ui.components.CompactRow
import com.example.ui.components.LuminaSheet
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RoundButton
import com.example.ui.components.ScreenTitle
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.systemTokens
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.flow.drop

private enum class AppearancePage(val title: String) {
    MAIN("Giao diện"), EDIT("Chỉnh phím và chữ"), OWN("Của bạn"), COMMUNITY("Cộng đồng")
}

/** Yêu cầu từ chỗ khác: mở thẳng một thẻ của Chỉnh phím và chữ, tới đúng một tùy chọn. [tab] trống là chỉ mở tab Giao diện. */
internal data class EditorRequest(val tab: EditorTab?, val option: String?)

private enum class AppearanceSheet { MORE, SAVE, PUBLISH }

/**
 * Tab Giao diện: dãy thẻ ảnh với bàn phím thật bên trong. Vuốt để xem thử, bấm "Dùng giao diện này" mới lưu.
 * Ba trang con đặt bàn phím thật ở đáy màn hình để thấy ngay từng thay đổi.
 */
@Composable
internal fun AppearanceTab(
    viewModel: LuminaViewModel,
    request: EditorRequest?,
    onRequestDone: () -> Unit,
    onBack: (() -> Unit)?,
    onDetailChange: (Boolean) -> Unit,
    draftHistory: LookHistory? = null,
    onDraftHistoryChange: (LookHistory) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val looks by viewModel.savedLooks.looks.collectAsStateWithLifecycle()
    val shown = rememberShownLook(settings, prefs, looks)
    val active = remember(shown) { KeyboardLook(shown.settings, shown.prefs) }
    var saved by remember { mutableStateOf(active) }
    var history by remember { mutableStateOf(draftHistory ?: LookHistory(active)) }
    val setHistory: (LookHistory) -> Unit = { next ->
        history = next
        onDraftHistoryChange(next)
    }
    val look = history.now
    var page by rememberSaveable { mutableStateOf(AppearancePage.MAIN) }
    var sheet by remember { mutableStateOf<AppearanceSheet?>(null) }
    var publishTarget by remember { mutableStateOf<Pair<KeyboardLook, String>?>(null) }
    var pendingDeleteCard by remember { mutableStateOf<LookCard?>(null) }
    var editorTab by rememberSaveable { mutableStateOf(EditorTab.COLOR) }
    var editorFocus by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(request) {
        if (request?.tab != null) {
            editorTab = request.tab
            editorFocus = request.option
            page = AppearancePage.EDIT
        }
        if (request != null) onRequestDone()
    }
    LaunchedEffect(page) { onDetailChange(page != AppearancePage.MAIN) }

    // Chỗ khác đổi giao diện (bàn phím, đồng bộ, ngày đêm) thì theo, trừ khi đang xem thử dở.
    LaunchedEffect(active) {
        // Vừa bấm Dùng thì active chính là bản đang chỉnh: giữ các bước để còn hoàn tác.
        if (history.now == saved && active != saved) setHistory(LookHistory(active))
        saved = active
    }

    val dynamic = remember(context, dark) { systemTokens(context, dark) }
    val latest by rememberUpdatedState(history)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let { viewModel.savedLooks.importPhoto(context, it) { path -> setHistory(latest.push("photo_$path", latest.now.withPhoto(path), 0L)) } }
    }
    val pickPhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val change = { next: KeyboardLook ->
        setHistory(history.push("pick", next, 0L))
    }
    val use = { next: KeyboardLook ->
        viewModel.updateSettings { next.applyTo(it) }
        viewModel.updateGboardFeaturePrefs { next.applyTo(it).let { next -> next.copy(keys = next.keys.copy(dayNightMode = DayNightMode.OFF.name)) } }
        if (DayNightMode.fromRaw(prefs.keys.dayNightMode) != DayNightMode.OFF) viewModel.showSnackbar("Đã tắt tự đổi ngày đêm để giữ giao diện bạn vừa chọn.")
        saved = next
    }
    val apply = { use(look) }
    val applyButton: @Composable (Modifier) -> Unit = { place ->
        val changed = look != active
        // Nút mang màu nhấn của giao diện đang xem thử, không phải của giao diện đang dùng.
        val accent = LuminaThemes.app(LocalLumina.current.isDark, look.tokens(dark, dynamic))
        CompositionLocalProvider(LocalLumina provides accent) {
            PrimaryButton(if (changed) "Dùng giao diện này" else "Đang dùng", apply, place.fillMaxWidth().testTag("appearance_apply"), enabled = changed)
        }
    }
    val signedIn = remember { currentFirebaseUser() != null }
    val community = remember(viewModel) { viewModel.community(context) }

    if (page != AppearancePage.MAIN) BackHandler { page = AppearancePage.MAIN } else if (onBack != null) BackHandler(onBack = onBack)

    val crashState by LuminaCrashGuard.state.collectAsStateWithLifecycle()
    val reduce = LocalReduceMotion.current

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != AppearancePage.MAIN &&
                (initialState == AppearancePage.MAIN || targetState.ordinal > initialState.ordinal)
            LuminaMotion.sharedAxisX(forward = forward, reduce = reduce)
        },
        label = "appearance_page_transition",
        modifier = modifier.fillMaxSize()
    ) { activePage ->
        when (activePage) {
            AppearancePage.MAIN -> {
                val cards = remember(look, looks, dark, dynamic) { lookCards(look, looks, dark, dynamic) }
                val selected = cards.indexOfFirst { it.look == look }.let { if (it in cards.indices) it else 0 }
                val pager = rememberPagerState(selected) { cards.size }
                val shownCards by rememberUpdatedState(cards)
                val shownAt by rememberUpdatedState(selected)
                LaunchedEffect(pager) {
                    snapshotFlow { pager.settledPage }.drop(1).collect { at ->
                        if (at != shownAt) shownCards.getOrNull(at)?.let { change(it.look) }
                    }
                }
                LaunchedEffect(selected, cards.size) {
                    if (selected in cards.indices && pager.targetPage != selected) pager.animateScrollToPage(selected)
                }

                ScrollScreen(Modifier.fillMaxSize().statusBarsPadding(), bottomSpace = 100.dp, wide = true) {
                    Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp)) {
                        ScreenTitle(AppearancePage.MAIN.title) {
                            RoundButton(Icons.Outlined.Tune, "Thêm lựa chọn", { sheet = AppearanceSheet.MORE }, Modifier.testTag("appearance_more"))
                        }
                        if (crashState.safeModeEnabled) {
                            val tokens = LocalLumina.current
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, tokens.hairline),
                                modifier = Modifier
                                    .padding(horizontal = 20.dp, vertical = 4.dp)
                                    .fillMaxWidth()
                                    .testTag("appearance_safe_mode_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.HealthAndSafety,
                                        contentDescription = "Chế độ tự bảo vệ",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Đang ở Chế độ tự bảo vệ",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            "Xem trước dùng chế độ nhẹ để tránh văng app.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            LuminaCrashGuard.setSafeMode(context, false)
                                            viewModel.showSnackbar("Đã tắt Chế độ tự bảo vệ.")
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("appearance_disable_safe_mode")
                                    ) {
                                        Text("Tắt")
                                    }
                                }
                            }
                        }
                    }
                    LookPager(cards, pager, settings, prefs)
                    val currentCard = cards.getOrNull(selected)
                    val isDeletableCard = currentCard != null && (
                        currentCard.key == "photo" ||
                            currentCard.key == "own" ||
                            currentCard.key.startsWith("saved:")
                        )
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            currentCard?.name.orEmpty(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = LocalLumina.current.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isDeletableCard && currentCard != null) {
                            RoundButton(
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = "Xóa giao diện ${currentCard.name}",
                                onClick = { pendingDeleteCard = currentCard },
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .testTag("appearance_delete_look")
                            )
                        }
                    }
                    LookThumbs(cards, selected, { idx -> cards.getOrNull(idx)?.let { change(it.look) } }, pickPhoto, Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp))
                    applyButton(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 14.dp))
                }
            }
            AppearancePage.EDIT -> {
                LookEditor(
                    viewModel, history, setHistory, Choices(settings, prefs), { resolveKeyboardTokens(it.s, it.p, dark, dynamic) },
                    editorTab, { editorTab = it; editorFocus = null }, editorFocus,
                    changed = look != active, onApply = apply, onSave = { sheet = AppearanceSheet.SAVE }, onBack = { page = AppearancePage.MAIN },
                    modifier = Modifier.fillMaxSize()
                )
            }
            AppearancePage.COMMUNITY -> {
                CommunityDockedPage(
                    viewModel, look, { it.tokens(dark, dynamic) }, { page = AppearancePage.MAIN }, Modifier.fillMaxSize(),
                    onUse = { next, how ->
                        setHistory(history.push("community", next, 0L))
                        if (how == UseAs.EDIT) page = AppearancePage.EDIT else use(next)
                    }
                )
            }
            AppearancePage.OWN -> {
                val shownSettings = remember(settings, look) { look.applyTo(settings).docked() }
                val shownPrefs = remember(prefs, look) { look.applyTo(prefs).docked() }
                DockedPage(activePage.title, { page = AppearancePage.MAIN }, applyButton, { KeyboardPreview(shownSettings, shownPrefs, it) }, Modifier.fillMaxSize()) {
                    SavedLooksPage(
                        viewModel = viewModel,
                        look = look,
                        now = Choices(settings, prefs),
                        tokensOf = { it.tokens(dark, dynamic) },
                        onChange = change,
                        onShare = if (signedIn && community.configured) {
                            { saved ->
                                publishTarget = look.withSaved(saved) to saved.name
                                sheet = AppearanceSheet.PUBLISH
                            }
                        } else null
                    )
                    AccountThemes(viewModel, look, signedIn, dark, change)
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
            if (signedIn && community.configured) {
                CompactRow(
                    "Chia sẻ lên cộng đồng",
                    null,
                    Icons.Outlined.Share,
                    {
                        publishTarget = look to ""
                        sheet = AppearanceSheet.PUBLISH
                    },
                    Modifier.testTag("appearance_share")
                )
            }
            CompactRow("Về giao diện ban đầu", null, Icons.Outlined.RestartAlt, { sheet = null; change(look.reset()) })
        }
        AppearanceSheet.SAVE -> SaveThemeSheet({ sheet = null }) { name ->
            viewModel.savedLooks.save(name, look.s, look.p)
            sheet = null
        }
        AppearanceSheet.PUBLISH -> LuminaSheet("Chia sẻ lên cộng đồng", { sheet = null; publishTarget = null }) {
            val state by community.state.collectAsStateWithLifecycle()
            val targetLook = publishTarget?.first ?: look
            val initialName = publishTarget?.second.orEmpty()
            val targetTokens = remember(targetLook, dark, dynamic) { targetLook.tokens(dark, dynamic) }
            val readyLook = remember(targetLook, targetTokens) { targetLook.withResolvedColorsForPublish(targetTokens) }
            val publishSettings = remember(settings, readyLook) { readyLook.applyTo(settings) }
            val publishPrefs = remember(prefs, readyLook) { readyLook.applyTo(prefs) }
            PublishForm(
                publishing = state.publishing,
                previewSettings = publishSettings,
                previewPrefs = publishPrefs,
                previewTokens = targetTokens,
                initialName = initialName
            ) { name, note, category ->
                community.publish(
                    name = name,
                    note = note,
                    category = category,
                    author = currentFirebaseUser()?.displayName.orEmpty(),
                    settings = publishSettings,
                    prefs = publishPrefs
                ) {
                    sheet = null
                    publishTarget = null
                }
            }
        }
        null -> Unit
    }

    pendingDeleteCard?.let { card ->
        val message = when {
            card.key == "photo" -> "Ảnh nền riêng sẽ bị gỡ khỏi danh sách và chuyển bàn phím về giao diện mặc định."
            card.key == "own" -> "Bộ màu tự chọn sẽ bị xóa và chuyển bàn phím về giao diện mặc định."
            else -> "Giao diện đã lưu này sẽ bị xóa khỏi máy."
        }
        ConfirmDialog(
            title = "Xóa \"${card.name}\"?",
            text = message,
            confirm = "Xóa",
            onConfirm = {
                when {
                    card.key == "photo" -> {
                        val oldPath = look.p.wallpaperImagePath
                        val next = look.withDeletedPhoto()
                        change(next)
                        use(next)
                        if (oldPath.isNotBlank() && looks.none { it.prefs.wallpaperImagePath == oldPath }) {
                            runCatching { java.io.File(oldPath).takeIf { it.exists() }?.delete() }
                        }
                        viewModel.showSnackbar("Đã xóa ảnh nền riêng.")
                    }
                    card.key == "own" -> {
                        val next = look.withDeletedOwnColors()
                        change(next)
                        use(next)
                        viewModel.showSnackbar("Đã xóa màu tự chọn.")
                    }
                    card.key.startsWith("saved:") -> {
                        val savedId = card.key.removePrefix("saved:")
                        viewModel.savedLooks.delete(savedId)
                        if (look == card.look) {
                            val fallback = look.withRow(LuminaThemes.all.first())
                            change(fallback)
                            if (active == card.look) use(fallback)
                        }
                        viewModel.showSnackbar("Đã xóa giao diện \"${card.name}\".")
                    }
                }
            },
            onDismiss = { pendingDeleteCard = null }
        )
    }
}

/** Trang con: nội dung cuộn ở trên, nút lưu và bàn phím thật đứng yên ở đáy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DockedPage(
    title: String,
    onBack: () -> Unit,
    applyButton: @Composable (Modifier) -> Unit,
    keyboard: @Composable (bottomInset: androidx.compose.ui.unit.Dp) -> Unit,
    modifier: Modifier,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenTitle(title, onBack = onBack)
        val scroll: @Composable (Modifier) -> Unit = { place ->
            ScrollScreen(place.consumeWindowInsets(WindowInsets.navigationBars), bottomSpace = 8.dp, content = content)
        }
        if (onRefresh == null) scroll(Modifier.weight(1f))
        else PullToRefreshBox(refreshing, onRefresh, Modifier.weight(1f)) { scroll(Modifier.fillMaxSize()) }
        applyButton(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 10.dp))
        keyboard(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    }
}

/** Các ảnh có sẵn, màu theo máy, ảnh riêng, màu tự chọn và giao diện đã lưu trên máy. */
private fun lookCards(
    look: KeyboardLook,
    savedLooks: List<com.example.data.SavedLook>,
    dark: Boolean,
    dynamic: LuminaTokens?
): List<LookCard> = buildList {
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
    if (look.p.wallpaperImagePath.isNotBlank()) put("photo", "Ảnh riêng", if (choice == ThemeChoice.Photo) look else look.withPhoto())
    if (choice == ThemeChoice.Custom || look.hasOwnColors) put("own", "Của bạn", if (choice == ThemeChoice.Custom) look else look.withOwnColors())
    savedLooks.forEach { saved ->
        val next = look.withSaved(saved)
        put("saved:${saved.id}", saved.name, next)
    }
}
