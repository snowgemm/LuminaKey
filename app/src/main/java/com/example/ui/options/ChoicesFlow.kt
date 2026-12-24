package com.example.ui.options

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun rememberChoices(viewModel: LuminaViewModel): Choices {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    return remember(settings, prefs) { Choices(settings, prefs) }
}

/** Các trang cài đặt lưu ngay từng thay đổi. */
internal fun LuminaViewModel.saver(): Change = { _, change ->
    val before = Choices(activeSettings.value, gboardFeaturePrefs.value)
    val after = change(before)
    if (after.s != before.s) updateSettings { after.s }
    if (after.p != before.p) updateGboardFeaturePrefs { after.p }
}
