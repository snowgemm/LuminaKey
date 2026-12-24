package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.DayNightMode
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeysPrefs
import com.example.data.SavedLook
import com.example.data.dayNightLook
import com.example.data.minuteOfDay
import com.example.data.withLookOf
import kotlinx.coroutines.delay

/** Cài đặt sau khi đã thay vẻ ngoài bằng giao diện ngày hoặc đêm đang tới lượt. */
internal data class ShownLook(val settings: KeyboardSettings, val prefs: GboardFeaturePrefs)

internal fun shownLook(settings: KeyboardSettings, prefs: GboardFeaturePrefs, looks: List<SavedLook>, dark: Boolean, minute: Int): ShownLook {
    val turn = dayNightLook(prefs.keys, looks, dark, minute) ?: return ShownLook(settings, prefs)
    return ShownLook(settings.withLookOf(turn.settings), prefs.withLookOf(turn.prefs))
}

@Composable
internal fun rememberShownLook(settings: KeyboardSettings, prefs: GboardFeaturePrefs, looks: List<SavedLook>): ShownLook {
    val dark = isSystemInDarkTheme()
    var minute by remember { mutableIntStateOf(minuteOfDay()) }
    if (DayNightMode.fromRaw(prefs.keys.dayNightMode) == DayNightMode.HOURS) {
        LaunchedEffect(prefs.keys.nightStartMinute, prefs.keys.nightEndMinute) {
            while (true) {
                minute = minuteOfDay()
                delay(minutesToNextSwitch(prefs.keys, minute) * 60_000L)
            }
        }
    }
    return remember(settings, prefs, looks, dark, minute) { shownLook(settings, prefs, looks, dark, minute) }
}

internal fun minutesToNextSwitch(keys: KeysPrefs, minute: Int): Int =
    listOf(keys.nightStartMinute, keys.nightEndMinute).minOf { at -> Math.floorMod(at - minute, 1440).let { if (it == 0) 1440 else it } }
