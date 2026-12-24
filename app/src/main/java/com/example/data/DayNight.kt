package com.example.data

import java.util.Calendar

/** Lúc [minute] (phút trong ngày) có nằm trong khoảng ban đêm không. Khoảng này thường vắt qua nửa đêm. */
fun KeysPrefs.isNight(systemDark: Boolean, minute: Int): Boolean = when (DayNightMode.fromRaw(dayNightMode)) {
    DayNightMode.OFF -> false
    DayNightMode.SYSTEM -> systemDark
    DayNightMode.HOURS -> if (nightStartMinute <= nightEndMinute) minute in nightStartMinute until nightEndMinute
    else minute >= nightStartMinute || minute < nightEndMinute
}

/** Giao diện ngày hoặc đêm đang tới lượt, null nếu không tự đổi hoặc giao diện đó đã bị xóa. */
fun dayNightLook(keys: KeysPrefs, looks: List<SavedLook>, systemDark: Boolean, minute: Int): SavedLook? {
    if (DayNightMode.fromRaw(keys.dayNightMode) == DayNightMode.OFF) return null
    val id = if (keys.isNight(systemDark, minute)) keys.nightLookId else keys.dayLookId
    return looks.firstOrNull { it.id == id }
}

fun minuteOfDay(calendar: Calendar = Calendar.getInstance()): Int =
    calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
