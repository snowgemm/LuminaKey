package com.example.ui

import com.example.ui.options.EditorTab
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LuminaCrashGuard
import com.example.data.UpdateCheckResult
import com.example.ui.components.CompactRow
import com.example.ui.components.RoundButton
import com.example.ui.components.ScreenTitle
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.photoTextStyle
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel

@Immutable
private sealed interface HomeRoute {
    data object Main : HomeRoute
    data object Search : HomeRoute
    data class Group(val group: SettingsGroup) : HomeRoute
}

private fun isHomeRouteForward(from: HomeRoute, to: HomeRoute): Boolean = when {
    from is HomeRoute.Main && to !is HomeRoute.Main -> true
    from !is HomeRoute.Main && to is HomeRoute.Main -> false
    from is HomeRoute.Search && to is HomeRoute.Group -> true
    from is HomeRoute.Group && to is HomeRoute.Search -> false
    from is HomeRoute.Group && to is HomeRoute.Group ->
        (to.group == SettingsGroup.LANGUAGES && from.group == SettingsGroup.TYPING) ||
            (to.group == SettingsGroup.LEGAL && from.group == SettingsGroup.PRIVACY)
    else -> true
}

/** Tab Bàn phím: hai bước bật máy lần đầu, sau đó là điều khiển hay dùng và các nhóm cài đặt. */
@Composable
internal fun HomeTab(
    viewModel: LuminaViewModel,
    setupDone: Boolean,
    onOpenAppearance: (EditorTab?, option: String?) -> Unit,
    onOpenShortcuts: () -> Unit = {},
    onDetailChange: (Boolean) -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var openGroup by rememberSaveable { mutableStateOf<SettingsGroup?>(null) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val update by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val savedLooks by viewModel.savedLooks.looks.collectAsStateWithLifecycle()
    val activeShortcuts by viewModel.activeShortcutsState.collectAsStateWithLifecycle()
    val crashState by LuminaCrashGuard.state.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(context) { LuminaCrashGuard.refresh(context) }

    val group = openGroup
    val inDetail = group != null || searching
    LaunchedEffect(inDetail) { onDetailChange(inDetail) }

    val route: HomeRoute = when {
        group != null -> HomeRoute.Group(group)
        searching -> HomeRoute.Search
        else -> HomeRoute.Main
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            LuminaMotion.sharedAxisX(
                forward = isHomeRouteForward(initialState, targetState),
                reduce = reduceMotion
            )
        },
        label = "home_tab_transition",
        modifier = modifier.fillMaxSize()
    ) { activeRoute ->
        when (activeRoute) {
            is HomeRoute.Group -> {
                val activeGroup = activeRoute.group
                val back = {
                    focus = null
                    openGroup = when {
                        activeGroup == SettingsGroup.LANGUAGES && !searching -> SettingsGroup.TYPING
                        activeGroup == SettingsGroup.LEGAL && !searching -> SettingsGroup.PRIVACY
                        else -> null
                    }
                }
                BackHandler(onBack = back)
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    ScreenTitle(activeGroup.title, onBack = back)
                    when (activeGroup) {
                        SettingsGroup.TYPING -> TypingStyleScreen(viewModel, focus) { openGroup = SettingsGroup.LANGUAGES }
                        SettingsGroup.LANGUAGES -> LanguagesScreen(viewModel)
                        SettingsGroup.LAYOUT -> PreferencesDetailSection(viewModel, focus) { onOpenAppearance(it, null) }
                        SettingsGroup.CORRECTION -> TextCorrectionDetailSection(viewModel, focus)
                        SettingsGroup.TOOLBAR -> ToolbarSection(viewModel, focus)
                        SettingsGroup.CLIPBOARD -> ClipboardMediaAndOcrSection(viewModel, focus)
                        SettingsGroup.WRITING -> WritingAssistantSection(viewModel)
                        SettingsGroup.PRIVACY -> PrivacyPerformanceDetailSection(
                            viewModel = viewModel,
                            focus = focus,
                            onSignedOut = onSignedOut,
                            onOpenLegal = { openGroup = SettingsGroup.LEGAL }
                        )
                        SettingsGroup.LEGAL -> {
                            val acceptedVersion = remember(context) {
                                com.example.data.LocalKeyboardMirror(context.applicationContext).getAcceptedLegalPolicyVersion()
                            }
                            LegalPolicyScreen(acceptedVersion = acceptedVersion)
                        }
                        SettingsGroup.VERSION -> UpdateCenterDetailSection(viewModel)
                    }
                }
            }
            HomeRoute.Search -> {
                BackHandler { searching = false }
                SearchScreen(
                    onBack = { searching = false },
                    onOpen = { entry ->
                        if (entry.group != null) {
                            focus = entry.option
                            openGroup = entry.group
                        } else {
                            onOpenAppearance(entry.tab, entry.option)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            HomeRoute.Main -> {
                val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
                val shortcutCount = (activeShortcuts as? DataUiState.Success)?.data?.size ?: 0
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    var trialFocused by remember { mutableStateOf(false) }
                    val rawShort = maxHeight < 480.dp
                    var stableShort by remember { mutableStateOf(rawShort) }
                    LaunchedEffect(rawShort, trialFocused) {
                        if (!trialFocused) stableShort = rawShort
                    }
                    ScrollScreen(Modifier.fillMaxSize(), bottomSpace = 100.dp, wide = true) {
                        PhotoHeader(minHeight = (if (stableShort) 150.dp else 224.dp) + top) {
                            Column(
                                Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp).padding(top = top + 12.dp, start = 20.dp, end = 16.dp).fillMaxWidth()
                            ) {
                                OnPhoto {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Bàn phím", style = MaterialTheme.typography.displaySmall.merge(photoTextStyle().let { TextStyle(shadow = it.shadow) }),
                                            color = LocalLumina.current.ink, modifier = Modifier.weight(1f).semantics { heading() }
                                        )
                                        if (setupDone) RoundButton(Icons.Outlined.Search, "Tìm cài đặt", { searching = true }, Modifier.testTag("settings_search"))
                                    }
                                }
                            }
                            if (setupDone) {
                                TrialPill(
                                    modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                    onFocusChanged = { trialFocused = it }
                                )
                            }
                        }
                        Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth()) {
                            val showCrashBanner = crashState.safeModeEnabled || crashState.entries.any { it.fatal }
                            val bannerEnter = if (reduceMotion) EnterTransition.None else {
                                fadeIn(tween(170, easing = LuminaMotion.EmphasizedDecelerate)) +
                                    expandVertically(tween(180, easing = LuminaMotion.EmphasizedDecelerate))
                            }
                            val bannerExit = if (reduceMotion) ExitTransition.None else {
                                fadeOut(tween(110, easing = FastOutLinearInEasing)) +
                                    shrinkVertically(tween(130, easing = FastOutLinearInEasing))
                            }
                            AnimatedVisibility(
                                visible = showCrashBanner,
                                enter = bannerEnter,
                                exit = bannerExit
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .fillMaxWidth()
                                        .clickable { openGroup = SettingsGroup.VERSION }
                                        .testTag("home_safe_mode_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 56.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.HealthAndSafety,
                                            contentDescription = "Chế độ tự bảo vệ và nhật ký lỗi",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (crashState.safeModeEnabled) "Đang bật Chế độ tự bảo vệ (Safe Mode)"
                                                else "Đã ghi nhận sự cố gần đây",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Text(
                                                if (crashState.safeModeEnabled) "Chạm để xem nhật ký lỗi hoặc tắt chế độ tự bảo vệ"
                                                else "Chạm để xem hoặc sao chép nhật ký lỗi (${crashState.entries.size})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f)
                                            )
                                        }
                                    }
                                }
                            }
                            if (setupDone) {
                                val available = update as? UpdateCheckResult.UpdateAvailable
                                AnimatedVisibility(
                                    visible = available != null,
                                    enter = bannerEnter,
                                    exit = bannerExit
                                ) {
                                    if (available != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                                .fillMaxWidth()
                                                .clickable { viewModel.openUpdateDialog() }
                                                .testTag("home_update_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 52.dp)
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.SystemUpdate,
                                                    contentDescription = "Có bản cập nhật mới",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Có bản mới ${available.latestVersion}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Text(
                                                        "Chạm để xem thay đổi và tải về",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HomeControls(viewModel, settings, prefs) { openGroup = SettingsGroup.TYPING }
                                PersonalOverviewStrip(
                                    savedLookCount = savedLooks.size,
                                    shortcutCount = shortcutCount,
                                    learnedWordCount = learnedWords.size,
                                    onOpenAppearance = { onOpenAppearance(null, null) },
                                    onOpenShortcuts = onOpenShortcuts,
                                    onOpenCorrection = { openGroup = SettingsGroup.CORRECTION }
                                )
                                Spacer(Modifier.height(8.dp))
                                HomeSectionHeader(
                                    title = "Cơ bản hằng ngày",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                                )
                                SettingsGroup.basic.forEach { item ->
                                    CompactRow(
                                        title = item.title,
                                        value = item.homeSummary(settings, prefs, update),
                                        icon = item.icon,
                                        onClick = { openGroup = item },
                                        modifier = Modifier.testTag("settings_group_${item.name.lowercase()}")
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                HomeSectionHeader(
                                    title = "Mở rộng và hệ thống",
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                                )
                                SettingsGroup.advanced.forEach { item ->
                                    CompactRow(
                                        title = item.title,
                                        value = item.homeSummary(settings, prefs, update),
                                        icon = item.icon,
                                        onClick = { openGroup = item },
                                        modifier = Modifier.testTag("settings_group_${item.name.lowercase()}")
                                    )
                                }
                            } else {
                                val status by viewModel.imeStatus.collectAsStateWithLifecycle()
                                SetupSteps(status)
                                Spacer(Modifier.height(8.dp))
                                CompactRow(
                                    title = "Tự bảo vệ và nhật ký lỗi",
                                    value = if (crashState.safeModeEnabled) "Đang bật tự bảo vệ" else "Xem nhật ký nếu bàn phím không hiện",
                                    icon = Icons.Outlined.HealthAndSafety,
                                    onClick = { openGroup = SettingsGroup.VERSION },
                                    modifier = Modifier.testTag("setup_diagnostics_row")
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
private fun PersonalOverviewStrip(
    savedLookCount: Int,
    shortcutCount: Int,
    learnedWordCount: Int,
    onOpenAppearance: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenCorrection: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OverviewMetricPill(
            value = "$savedLookCount",
            label = "Chủ đề đã lưu",
            onClick = onOpenAppearance,
            modifier = Modifier.weight(1f).testTag("overview_looks_card")
        )
        OverviewMetricPill(
            value = "$shortcutCount",
            label = "Mẫu gõ tắt",
            onClick = onOpenShortcuts,
            modifier = Modifier.weight(1f).testTag("overview_shortcuts_card")
        )
        OverviewMetricPill(
            value = "$learnedWordCount",
            label = "Từ đã học",
            onClick = onOpenCorrection,
            modifier = Modifier.weight(1f).testTag("overview_words_card")
        )
    }
}

@Composable
private fun OverviewMetricPill(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lumina = LocalLumina.current
    Surface(
        color = lumina.key,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, lumina.hairline),
        modifier = modifier
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = lumina.ink
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = lumina.ink2,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchScreen(onBack: () -> Unit, onOpen: (SearchEntry) -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val found = remember(query) { SettingsIndex.find(query) }

    Column(modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("Tìm cài đặt", onBack = onBack)
        ScrollScreen {
            PlainField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Ví dụ: rung, cỡ chữ, mật khẩu",
                singleLine = true,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).focusRequester(focus)
            )
            if (query.isNotBlank() && found.isEmpty()) {
                Text(
                    "Không có cài đặt nào tên như vậy. Thử một từ ngắn hơn nhé.",
                    style = MaterialTheme.typography.bodyMedium, color = LocalLumina.current.ink2,
                    modifier = Modifier.padding(20.dp)
                )
            }
            found.forEach { entry ->
                ValueRow(
                    entry.title,
                    entry.where.takeIf { it != entry.title },
                    { onOpen(entry) },
                    showArrow = true
                )
            }
        }
    }
}

/** Cột cuộn được, không rộng quá 640 dp trên máy tính bảng. */
@Composable
internal fun ScrollScreen(
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    /** Khoảng trống cuối trang. Trang có thanh tab nổi cần 100 dp. */
    bottomSpace: Dp = 24.dp,
    /** true: nội dung tự giới hạn bề rộng, để ảnh đầu trang chạy hết màn hình. */
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = if (wide) Dp.Unspecified else 640.dp).fillMaxSize().verticalScroll(scroll).navigationBarsPadding().padding(bottom = bottomSpace),
            content = content
        )
    }
}

/** Ô nhập bo 28. */
@Composable
internal fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false
) {
    val tokens = LocalLumina.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (tokens.isDark) tokens.fnKey else tokens.key,
        border = if (tokens.isDark) null else BorderStroke(1.dp, tokens.hairline),
        modifier = modifier.fillMaxWidth()
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 4,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.ink),
            cursorBrush = SolidColor(tokens.ink),
            decorationBox = { field ->
                Box(Modifier.heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
                    field()
                }
            }
        )
    }
}
