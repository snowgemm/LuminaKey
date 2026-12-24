package com.example.data

import android.content.SharedPreferences

/** SharedPreferences nằm trong bộ nhớ, để xuất và nhập cài đặt đi qua đúng đường đọc ghi của máy. */
internal class MemoryPreferences(val values: MutableMap<String, Any> = LinkedHashMap()) : SharedPreferences {
    override fun getAll(): MutableMap<String, *> = values
    override fun getString(key: String, defValue: String?) = values[key]?.let { it as String } ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: MutableSet<String>?) = values[key]?.let { it as MutableSet<String> } ?: defValues
    override fun getInt(key: String, defValue: Int) = values[key]?.let { it as Int } ?: defValue
    override fun getLong(key: String, defValue: Long) = values[key]?.let { it as Long } ?: defValue
    override fun getFloat(key: String, defValue: Float) = values[key]?.let { it as Float } ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key]?.let { it as Boolean } ?: defValue
    override fun contains(key: String) = key in values
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun edit(): SharedPreferences.Editor = Direct()

    private inner class Direct : SharedPreferences.Editor {
        private fun put(key: String, value: Any?) = apply { if (value == null) values.remove(key) else values[key] = value }
        override fun putString(key: String, value: String?) = put(key, value)
        override fun putStringSet(key: String, value: MutableSet<String>?) = put(key, value)
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun putLong(key: String, value: Long) = put(key, value)
        override fun putFloat(key: String, value: Float) = put(key, value)
        override fun putBoolean(key: String, value: Boolean) = put(key, value)
        override fun remove(key: String) = put(key, null)
        override fun clear() = apply { values.clear() }
        override fun commit() = true
        override fun apply() = Unit
    }
}
