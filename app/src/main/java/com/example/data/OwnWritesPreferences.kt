package com.example.data

import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** Các kho mà bàn phím giữ sẵn trong bộ nhớ. Khóa nào đổi thì chỉ kho đó phải đọc lại. */
enum class KeyboardStore {
    SETTINGS, FEATURES, SHORTCUTS, RECENT_EMOJIS, KITCHEN_FAVORITES, CLIPBOARD,
    LEARNED_WORDS, KEEP_RAW_WORDS, BIGRAMS, BLOCKED, STICKERS, GIFS, LOOKS
}

/** Nhớ giá trị chính nó vừa ghi, để phân biệt với thay đổi từ nơi khác. */
internal class OwnWritesPreferences(private val real: SharedPreferences) : SharedPreferences by real {
    private object Removed

    private val written = ConcurrentHashMap<String, Any>()
    private val writes = AtomicInteger()

    val writeCount: Int get() = writes.get()

    fun isOwnValue(key: String): Boolean {
        val mine = written[key] ?: return false
        if (mine === Removed) return !real.contains(key)
        return runCatching {
            when (mine) {
                is String -> real.getString(key, null) == mine
                is Int -> real.contains(key) && real.getInt(key, 0) == mine
                is Long -> real.contains(key) && real.getLong(key, 0L) == mine
                is Float -> real.contains(key) && real.getFloat(key, 0f) == mine
                is Boolean -> real.contains(key) && real.getBoolean(key, false) == mine
                else -> real.getStringSet(key, null) == mine
            }
        }.getOrDefault(false)
    }

    override fun edit(): SharedPreferences.Editor = OwnEditor(real.edit())

    private inner class OwnEditor(private val editor: SharedPreferences.Editor) : SharedPreferences.Editor {
        private val pending = HashMap<String, Any>()

        private fun note(key: String, value: Any?): SharedPreferences.Editor {
            pending[key] = value ?: Removed
            return this
        }

        override fun putString(key: String, value: String?) = note(key, value).also { editor.putString(key, value) }
        override fun putStringSet(key: String, values: Set<String>?) = note(key, values?.toSet()).also { editor.putStringSet(key, values) }
        override fun putInt(key: String, value: Int) = note(key, value).also { editor.putInt(key, value) }
        override fun putLong(key: String, value: Long) = note(key, value).also { editor.putLong(key, value) }
        override fun putFloat(key: String, value: Float) = note(key, value).also { editor.putFloat(key, value) }
        override fun putBoolean(key: String, value: Boolean) = note(key, value).also { editor.putBoolean(key, value) }
        override fun remove(key: String) = note(key, null).also { editor.remove(key) }

        override fun clear(): SharedPreferences.Editor {
            written.clear()
            editor.clear()
            return this
        }

        private fun publish() {
            // Ghi nhận trước: listener chạy ngay trong apply().
            written.putAll(pending)
            writes.incrementAndGet()
        }

        override fun commit(): Boolean {
            publish()
            return editor.commit()
        }

        override fun apply() {
            publish()
            editor.apply()
        }
    }
}
