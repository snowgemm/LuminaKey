package com.example.ui

import com.example.ui.options.EditorTab
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CompactRow
import com.example.ui.components.RoundButton
import com.example.ui.components.ScreenTitle
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.photoTextStyle
import com.example.viewmodel.LuminaViewModel

/** Tab Bàn phím: hai bước bật máy lần đầu, sau đó là điều khiển hay dùng và các nhóm cài đặt. */
@Composable
internal fun HomeTab(
    viewModel: LuminaViewModel,
    setupDone: Boolean,
    onOpenAppearance: (EditorTab?, option: String?) -> Unit,
    onDetailChange: (Boolean) -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var openGroup by rememberSaveable { mutableStateOf<SettingsGroup?>(null) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val group = openGroup
    val inDetail = group != null || searching
    LaunchedEffect(inDetail) { onDetailChange(inDetail) }

    if (group != null) {
        val back = {
            focus = null
            openGroup = if (group == SettingsGroup.LANGUAGES && !searching) SettingsGroup.TYPING else null
        }
        BackHandler(onBack = back)
        Column(modifier.fillMaxSize().statusBarsPadding()) {
            ScreenTitle(group.title, onBack = back)
            when (group) {
                SettingsGroup.TYPING -> TypingStyleScreen(viewModel, focus) { openGroup = SettingsGroup.LANGUAGES }
                SettingsGroup.LANGUAGES -> LanguagesScreen(viewModel)
                SettingsGroup.LAYOUT -> PreferencesDetailSection(viewModel, focus) { onOpenAppearance(it, null) }
                SettingsGroup.CORRECTION -> TextCorrectionDetailSection(viewModel, focus)
                SettingsGroup.TOOLBAR -> ToolbarSection(viewModel, focus)
                SettingsGroup.CLIPBOARD -> ClipboardMediaAndOcrSection(viewModel, focus)
                SettingsGroup.WRITING -> WritingAssistantSection(viewModel)
                SettingsGroup.PRIVACY -> PrivacyPerformanceDetailSection(viewModel, focus, onSignedOut)
                SettingsGroup.VERSION -> UpdateCenterDetailSection(viewModel)
            }
        }
        return
    }

    if (searching) {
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
            modifier = modifier
        )
        return
    }

    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val update by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val short = maxHeight < 480.dp
        ScrollScreen(Modifier.fillMaxSize(), bottomSpace = 100.dp, wide = true) {
            PhotoHeader(minHeight = (if (short) 150.dp else 224.dp) + top) {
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
                    TrialPill(Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }
            Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth()) {
                if (setupDone) {
                    HomeControls(viewModel, settings, prefs) { openGroup = SettingsGroup.TYPING }
                    Spacer(Modifier.height(10.dp))
                    (SettingsGroup.main - SettingsGroup.TYPING + SettingsGroup.VERSION).forEach { item ->
                        CompactRow(item.title, item.shortStatus(settings, prefs, update), item.icon, { openGroup = item })
                    }
                } else {
                    val status by viewModel.imeStatus.collectAsStateWithLifecycle()
                    SetupSteps(status)
                }
            }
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
