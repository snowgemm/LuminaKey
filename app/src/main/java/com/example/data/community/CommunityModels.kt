package com.example.data.community

import com.example.data.CommunityTheme
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.PlainFailure
import com.example.data.SavedLook
import com.example.data.SavedLooks
import com.example.data.ThemeMode
import org.json.JSONObject
import java.io.File
import java.util.Locale

/** Giới hạn phải khớp với firestore.rules. */
object CommunityLimits {
    const val PART_BYTES = 100 * 1024
    const val MAX_PARTS = 6
    const val PHOTO_BYTES = PART_BYTES * MAX_PARTS
    const val LOOK_CHARS = 16_000
    const val HIDE_AT_REPORTS = 3
    const val PAGE = 40L
}

/** Một giao diện trên cộng đồng. [look] rỗng là giao diện đăng từ bản cũ, chỉ có các màu trong [theme]. */
data class SharedLook(
    val theme: CommunityTheme,
    val look: String = "",
    val photoBytes: Int = 0,
    val photoParts: Int = 0,
    val sizeBytes: Int = 0,
    val reports: Long = 0
) {
    val id: String get() = theme.id
    val hidden: Boolean get() = reports >= CommunityLimits.HIDE_AT_REPORTS

    fun saved(photoPath: String = ""): SavedLook? = if (look.isBlank()) null else runCatching {
        SavedLooks.fromJson(JSONObject(look), keepPaths = false)
            .let { it.copy(prefs = it.prefs.copy(wallpaperImagePath = photoPath)) }
    }.getOrNull()
}

/** Số thật đọc từ máy chủ. Số nào không đọc được thì là null và không hiện. */
data class CommunityStats(val users: Long? = null, val activeToday: Long? = null, val downloads: Long? = null, val sharedBytes: Long? = null)

object SharedLookCodec {
    private val OWN_FILES = listOf("customFontDisplayName", "soundName", "keys_sound_name", "activeCommunityThemeId")

    /** Phần vẻ ngoài để đăng: không có đường dẫn, không có tên font hay tiếng riêng của người đăng. */
    fun encode(name: String, settings: KeyboardSettings, prefs: GboardFeaturePrefs): String {
        val cleanSettings = if (prefs.visualStyle == KeyboardVisualStyle.CUSTOM_WALLPAPER.name) {
            settings.copy(themeMode = ThemeMode.CUSTOM.name, selectedPresetId = "")
        } else {
            settings
        }
        val json = SavedLooks.toJson(SavedLook.of(name, cleanSettings, prefs.copy(activeCommunityThemeId = "", customFontDisplayName = "")), withPaths = false)
        json.remove("id")
        json.optJSONObject("prefs")?.let { p -> OWN_FILES.forEach { p.remove(it) } }
        val text = json.toString()
        if (text.length > CommunityLimits.LOOK_CHARS) throw PlainFailure("Giao diện này có quá nhiều chi tiết nên chưa đăng được.")
        return text
    }

    /** Ảnh nền riêng cần đăng kèm, hoặc null nếu giao diện không dùng ảnh của người đăng. */
    fun ownPhoto(prefs: GboardFeaturePrefs): File? =
        if (prefs.visualStyle != KeyboardVisualStyle.CUSTOM_WALLPAPER.name || prefs.wallpaperImagePath.isBlank()) null
        else File(prefs.wallpaperImagePath).takeIf { it.isFile }
}

/** "0,3 MB" theo cách viết tiếng Việt. */
fun megabytes(bytes: Long): String = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0)).replace('.', ',')
