package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PanelHeader
import com.example.ui.components.RowDivider
import com.example.ui.components.ScreenTitle
import com.example.ui.components.ValueRow
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel

/** Tab Bàn phím: hai bước bật máy lần đầu, sau đó là sáu nhóm cài đặt. */
@Composable
internal fun HomeTab(
    viewModel: LuminaViewModel,
    setupDone: Boolean,
    onOpenAppearance: () -> Unit,
    onDetailChange: (Boolean) -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var openGroup by rememberSaveable { mutableStateOf<SettingsGroup?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val group = openGroup
    val inDetail = group != null || searching
    LaunchedEffect(inDetail) { onDetailChange(inDetail) }

    if (group != null) {
        val back = { openGroup = if (group == SettingsGroup.LANGUAGES && !searching) SettingsGroup.TYPING else null }
        BackHandler(onBack = back)
        Column(modifier.fillMaxSize()) {
            PanelHeader(group.title, back)
            when (group) {
                SettingsGroup.TYPING -> TypingStyleScreen(viewModel) { openGroup = SettingsGroup.LANGUAGES }
                SettingsGroup.LANGUAGES -> LanguagesScreen(viewModel)
                SettingsGroup.LAYOUT -> PreferencesDetailSection(viewModel)
                SettingsGroup.CORRECTION -> TextCorrectionDetailSection(viewModel)
                SettingsGroup.CLIPBOARD -> ClipboardMediaAndOcrSection(viewModel)
                SettingsGroup.WRITING -> WritingAssistantSection(viewModel)
                SettingsGroup.PRIVACY -> PrivacyPerformanceDetailSection(viewModel, onSignedOut)
                SettingsGroup.VERSION -> UpdateCenterDetailSection(viewModel)
            }
        }
        return
    }

    if (searching) {
        BackHandler { searching = false }
        SearchScreen(
            onBack = { searching = false },
            onOpen = { entry -> if (entry.group != null) openGroup = entry.group else onOpenAppearance() },
            modifier = modifier
        )
        return
    }

    ScrollScreen(modifier) {
        ScreenTitle("Bàn phím") {
            if (setupDone) {
                IconButton(onClick = { searching = true }, modifier = Modifier.testTag("settings_search")) {
                    Icon(Icons.Outlined.Search, contentDescription = "Tìm cài đặt", tint = LocalLumina.current.ink)
                }
            }
        }
        if (setupDone) {
            GroupList(viewModel) { openGroup = it }
        } else {
            val status by viewModel.imeStatus.collectAsStateWithLifecycle()
            SetupSteps(status)
        }
    }
}

@Composable
private fun GroupList(viewModel: LuminaViewModel, onOpen: (SettingsGroup) -> Unit) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val update by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    var trial by rememberSaveable { mutableStateOf("") }

    PlainField(
        value = trial,
        onValueChange = { trial = it },
        placeholder = "Gõ thử ở đây",
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp).testTag("home_trial_field")
    )
    SettingsGroup.main.forEach { item ->
        ValueRow(item.title, item.status(settings, prefs, update), { onOpen(item) }, icon = item.icon)
    }
    RowDivider()
    val version = SettingsGroup.VERSION
    ValueRow(version.title, version.status(settings, prefs, update), { onOpen(version) }, icon = version.icon)
}

@Composable
private fun SearchScreen(onBack: () -> Unit, onOpen: (SearchEntry) -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val found = remember(query) { SettingsIndex.find(query) }

    Column(modifier.fillMaxSize()) {
        PanelHeader("Tìm cài đặt", onBack)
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
                    (entry.group?.title ?: "Giao diện").takeIf { it != entry.title },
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
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(scroll).padding(bottom = 16.dp),
            content = content
        )
    }
}

/** Ô nhập phẳng, bo 12, viền mảnh. */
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tokens.hairline),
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
                Box(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
                    field()
                }
            }
        )
    }
}
