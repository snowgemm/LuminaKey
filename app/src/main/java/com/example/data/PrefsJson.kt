package com.example.data

import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTOCORRECT_MIGRATED_V2
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_FONT_PATH
import com.example.data.LocalKeyboardMirror.Companion.KEY_OPENROUTER_API_KEY
import com.example.data.LocalKeyboardMirror.Companion.KEY_OPENROUTER_SHARED_KEY
import com.example.data.LocalKeyboardMirror.Companion.KEY_SCREENSHOTS_TREE_URI
import com.example.data.LocalKeyboardMirror.Companion.KEY_UPDATE_REPO_SLUG
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_PATH
import org.json.JSONObject

/** Tùy chọn thành JSON và ngược lại, đi qua đúng đường đọc ghi của máy nên giới hạn và mặc định luôn khớp. */
internal object PrefsJson {
    /**
     * Không bao giờ ra khỏi máy và không nhận từ tệp: khóa AI, nơi tải bản cập nhật,
     * và đường dẫn tệp chỉ có nghĩa trên chính máy này.
     */
    val PRIVATE_KEYS = setOf(
        KEY_OPENROUTER_API_KEY, KEY_OPENROUTER_SHARED_KEY, KEY_UPDATE_REPO_SLUG,
        KEY_WALLPAPER_PATH, KEY_CUSTOM_FONT_PATH, KEY_SCREENSHOTS_TREE_URI, KeysPrefs.SOUND_PATH_KEY
    )
    private const val MAX_TEXT = 500

    private fun mapOf(prefs: GboardFeaturePrefs) = MemoryPreferences().also { writeFeaturePrefs(it.edit(), prefs) }.values

    fun toJson(prefs: GboardFeaturePrefs, onlyChanged: Boolean = false): JSONObject {
        val defaults = if (onlyChanged) mapOf(GboardFeaturePrefs()) else emptyMap()
        return JSONObject().apply {
            mapOf(prefs).forEach { (key, value) ->
                if (key !in PRIVATE_KEYS && defaults[key] != value) put(key, if (value is Float) value.toDouble() else value)
            }
        }
    }

    /** Khóa lạ, sai kiểu hoặc chữ quá dài bị bỏ qua, phần còn lại vẫn được nhận. */
    fun fromJson(json: JSONObject, onto: GboardFeaturePrefs): GboardFeaturePrefs {
        val values = mapOf(onto)
        values.keys.filter { it !in PRIVATE_KEYS && json.has(it) }.forEach { key ->
            val given = json.get(key)
            val accepted: Any? = when (values[key]) {
                is Boolean -> given as? Boolean
                is Int -> (given as? Number)?.toDouble()?.takeIf { it.isFinite() }?.toInt()
                is Float -> (given as? Number)?.toFloat()?.takeIf { it.isFinite() }
                is String -> (given as? String)?.takeIf { it.length <= MAX_TEXT }
                else -> null
            }
            if (accepted != null) values[key] = accepted
        }
        values[KEY_AUTOCORRECT_MIGRATED_V2] = true
        return readFeaturePrefs(MemoryPreferences(values))
    }
}
