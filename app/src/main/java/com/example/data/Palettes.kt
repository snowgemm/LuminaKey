package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Một bảng màu trong assets/bang_mau.json. Màu ở dạng RRGGBB. */
data class Palette(
    val id: String, val name: String, val group: String, val dark: Boolean,
    val bed: String, val key: String, val fn: String, val ink: String, val ink2: String, val accent: String, val onAccent: String
)

object Palettes {
    @Volatile private var loaded: List<Palette>? = null

    val cached: List<Palette>? get() = loaded

    /** Đọc tệp, gọi ngoài luồng chính. */
    fun load(context: Context): List<Palette> = loaded ?: runCatching {
        val array = JSONArray(context.assets.open("bang_mau.json").bufferedReader().use { it.readText() })
        (0 until array.length()).map { parse(array.getJSONObject(it)) }
    }.getOrDefault(emptyList()).also { if (it.isNotEmpty()) loaded = it }

    private fun parse(o: JSONObject): Palette {
        fun hex(key: String) = "#" + o.getString(key)
        return Palette(
            o.getString("id"), o.getString("name"), o.getString("group"), o.getBoolean("dark"),
            hex("bed"), hex("key"), hex("fn"), hex("ink"), hex("ink2"), hex("accent"), hex("onAccent")
        )
    }
}

/** Bảng màu và font người dùng thích, chỉ dùng trong màn hình chỉnh. */
class Favourites(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lumina_favourites", Context.MODE_PRIVATE)

    fun load(kind: String): Set<String> = prefs.getStringSet(kind, null)?.toSet().orEmpty()

    fun toggle(kind: String, id: String): Set<String> {
        val now = load(kind)
        val next = if (id in now) now - id else now + id
        prefs.edit().putStringSet(kind, next).apply()
        return next
    }

    companion object {
        const val PALETTES = "palettes"
        const val FONTS = "fonts"
    }
}
