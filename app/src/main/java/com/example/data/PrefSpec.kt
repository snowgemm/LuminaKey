package com.example.data

import android.content.SharedPreferences

/** Một tùy chọn trong máy: khóa lưu, cách đọc, cách ghi. Giá trị lạ hoặc sai kiểu thì giữ mặc định. */
internal class PrefSpec<O>(
    val key: String,
    val read: (SharedPreferences, O) -> O,
    val write: (SharedPreferences.Editor, O) -> Unit
)

internal fun <O> textPref(key: String, get: (O) -> String, set: O.(String) -> O, allowed: Collection<String>? = null) = PrefSpec<O>(
    key,
    { p, o ->
        val value = p.getString(key, null)
        if (value == null || (allowed != null && value !in allowed)) o else o.set(value)
    },
    { e, o -> e.putString(key, get(o)) }
)

internal fun <O> flagPref(key: String, get: (O) -> Boolean, set: O.(Boolean) -> O) = PrefSpec<O>(
    key, { p, o -> o.set(p.getBoolean(key, get(o))) }, { e, o -> e.putBoolean(key, get(o)) }
)

/** [unset] là giá trị "chưa chỉnh, theo giao diện", nằm ngoài [range]. */
internal fun <O> floatPref(
    key: String, range: ClosedFloatingPointRange<Float>, get: (O) -> Float, set: O.(Float) -> O, unset: Float? = null
) = PrefSpec<O>(
    key,
    { p, o ->
        val value = p.getFloat(key, get(o))
        if (value.isNaN()) o else o.set(if (unset != null && value == unset) value else value.coerceIn(range))
    },
    { e, o -> e.putFloat(key, get(o)) }
)

internal fun <O> intPref(key: String, range: IntRange, get: (O) -> Int, set: O.(Int) -> O, unset: Int? = null) = PrefSpec<O>(
    key,
    { p, o ->
        val value = p.getInt(key, get(o))
        o.set(if (unset != null && value == unset) value else value.coerceIn(range))
    },
    { e, o -> e.putInt(key, get(o)) }
)

internal fun <O> List<PrefSpec<O>>.readAll(source: SharedPreferences, defaults: O): O =
    fold(defaults) { current, spec -> runCatching { spec.read(source, current) }.getOrDefault(current) }

internal fun <O> List<PrefSpec<O>>.writeAll(editor: SharedPreferences.Editor, value: O) = forEach { it.write(editor, value) }
