package com.example.ui.editor

import com.example.ui.options.resetAll
import com.example.ui.options.anyChanged
import com.example.ui.components.LuminaSheet
import com.example.ui.components.CompactRow
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.ui.KeyboardLook
import com.example.ui.KeyboardPreview
import com.example.ui.LookHistory
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RoundButton
import com.example.ui.components.SegmentedControl
import com.example.ui.docked
import com.example.ui.options.Change
import com.example.ui.options.Choices
import com.example.ui.options.EditorTab
import com.example.ui.options.OptionCatalog
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.keySp
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.viewmodel.LuminaViewModel

/** Mọi thứ một thẻ của màn hình chỉnh cần. */
internal class EditorScope(
    val viewModel: LuminaViewModel,
    val look: KeyboardLook,
    /** Cài đặt thật đã mặc giao diện đang chỉnh. */
    val now: Choices,
    /** Màu bàn phím đang hiện ở dưới. */
    val tokens: LuminaTokens,
    val focus: String?,
    val onLook: (step: String, KeyboardLook) -> Unit,
    val onSave: () -> Unit
) {
    val change: Change = { step, change -> onLook(step, KeyboardLook(change(now))) }
}

/** Chỉnh phím và chữ: năm thẻ ở trên, bàn phím thật bấm được ở đáy để thấy ngay từng thay đổi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LookEditor(
    viewModel: LuminaViewModel,
    history: LookHistory,
    onHistory: (LookHistory) -> Unit,
    real: Choices,
    resolve: (Choices) -> LuminaTokens,
    tab: EditorTab,
    onTab: (EditorTab) -> Unit,
    focus: String?,
    changed: Boolean,
    onApply: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val look = history.now
    val now = remember(look, real) { Choices(look.applyTo(real.s), look.applyTo(real.p)) }
    val tokens = remember(now) { resolve(now) }
    val scope = EditorScope(viewModel, look, now, tokens, focus, { step, next -> onHistory(history.push(step, next, System.currentTimeMillis())) }, onSave)
    // App giữ màu của mình, chỉ màu nhấn đi theo bàn phím đang chỉnh.
    val app = LuminaThemes.app(LocalLumina.current.isDark, tokens)
    val reduce = LocalReduceMotion.current
    val typing = WindowInsets.isImeVisible
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var menu by remember { mutableStateOf(false) }
    val tabStateHolder = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(tab) {
        focusManager.clearFocus()
    }

    CompositionLocalProvider(LocalLumina provides app) {
        BoxWithConstraints(modifier.fillMaxSize().statusBarsPadding()) {
            val sideways = maxWidth > maxHeight
            val body: @Composable ColumnScope.() -> Unit = {
                EditorBar(history, onHistory, changed, onApply, onBack) { menu = true }
                SegmentedControl(
                    EditorTab.entries.map { it.title }, tab.ordinal, { onTab(EditorTab.entries[it]) },
                    Modifier.padding(horizontal = 16.dp).testTag("editor_tabs")
                )
                Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.navigationBars), contentAlignment = Alignment.TopCenter) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            LuminaMotion.sharedAxisX(
                                forward = targetState.ordinal >= initialState.ordinal,
                                reduce = reduce,
                                durationMs = LuminaMotion.EDITOR_TAB_MS,
                                slideFraction = 0.10f
                            )
                        },
                        label = "editor_tab_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { activeTab ->
                        tabStateHolder.SaveableStateProvider(activeTab) {
                            when (activeTab) {
                                EditorTab.PHOTO -> PhotoTab(scope)
                                EditorTab.COLOR -> ColorTab(scope)
                                EditorTab.KEYS -> KeysTab(scope)
                                EditorTab.TEXT -> TextTab(scope)
                                EditorTab.TOUCH -> TouchTab(scope)
                            }
                        }
                    }
                }
            }
            if (menu) EditorMenu(scope, tab) { menu = false }
            val shown = remember(now) { Choices(now.s.docked().copy(hapticFeedback = now.s.hapticFeedback), now.p.docked().copy(bottomLiftDp = now.p.bottomLiftDp)) }
            if (sideways) {
                val half = maxWidth / 2
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxHeight(), content = body)
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        KeyboardPreview(shown.s, shown.p, bottom, space = DpSize(half, 780.dp), live = true)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.weight(1f).widthIn(max = 720.dp), content = body)
                    // Đang gõ số hoặc tìm font thì bàn phím của máy đã chiếm chỗ này.
                    if (!typing) KeyboardPreview(shown.s, shown.p, bottom, live = true)
                }
            }
        }
    }
}

@Composable
private fun EditorBar(
    history: LookHistory, onHistory: (LookHistory) -> Unit, changed: Boolean, onApply: () -> Unit, onBack: () -> Unit, onMenu: () -> Unit
) {
    val tokens = LocalLumina.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundButton(Icons.AutoMirrored.Outlined.ArrowBack, "Quay lại", onBack)
        Text(
            "Chỉnh", style = MaterialTheme.typography.titleLarge, fontSize = keySp(15f), color = tokens.ink, maxLines = 1, softWrap = false,
            modifier = Modifier.weight(1f).padding(horizontal = 2.dp).semantics { heading(); contentDescription = "Chỉnh phím và chữ" }
        )
        val quiet = tokens.ink.copy(alpha = 0.3f)
        RoundButton(
            Icons.AutoMirrored.Outlined.Undo, "Hoàn tác", { onHistory(history.undo()) }, Modifier.testTag("editor_undo"),
            tint = if (history.past.isEmpty()) quiet else tokens.ink
        )
        RoundButton(
            Icons.AutoMirrored.Outlined.Redo, "Làm lại", { onHistory(history.redo()) }, Modifier.testTag("editor_redo"),
            tint = if (history.next.isEmpty()) quiet else tokens.ink
        )
        RoundButton(Icons.Outlined.MoreVert, "Lưu và đặt lại", onMenu, Modifier.testTag("editor_menu"))
        if (changed) PrimaryButton("Dùng", onApply, Modifier.padding(start = 4.dp).testTag("appearance_apply"))
        else Box(Modifier.padding(start = 4.dp).size(48.dp), Alignment.Center) { Icon(Icons.Outlined.Check, "Đang dùng", tint = tokens.ink) }
    }
}

/** Hai việc cho cả thẻ: lưu những gì đang thấy, hoặc đưa riêng thẻ này về ban đầu. */
@Composable
private fun EditorMenu(scope: EditorScope, tab: EditorTab, onDismiss: () -> Unit) {
    val options = OptionCatalog.of(tab)
    val canReset = options.anyChanged(scope.now)
    LuminaSheet("Lưu và đặt lại", onDismiss) {
        CompactRow("Lưu thành giao diện mới", null, Icons.Outlined.BookmarkBorder, { onDismiss(); scope.onSave() }, Modifier.testTag("editor_save"))
        if (canReset) {
            CompactRow("Đặt lại thẻ ${tab.title}", null, Icons.Outlined.RestartAlt, {
                onDismiss()
                scope.change("reset") { options.resetAll(it) }
            }, Modifier.testTag("reset_options"))
        } else {
            EditorNote("Thẻ ${tab.title} chưa đổi gì nên không cần đặt lại.")
        }
    }
}
