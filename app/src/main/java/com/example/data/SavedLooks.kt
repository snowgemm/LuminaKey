package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Một giao diện đã lưu trên máy. [settings] và [prefs] chỉ mang phần vẻ ngoài, phần còn lại là mặc định. */
data class SavedLook(val id: String, val name: String, val settings: KeyboardSettings, val prefs: GboardFeaturePrefs) {
    companion object {
        const val MAX_NAME = 40

        fun of(name: String, settings: KeyboardSettings, prefs: GboardFeaturePrefs, id: String = newId()) = SavedLook(
            id, name.trim().take(MAX_NAME).ifBlank { "Giao diện của bạn" },
            KeyboardSettings().withLookOf(settings), GboardFeaturePrefs().withLookOf(prefs)
        )

        fun newId() = "look_" + UUID.randomUUID().toString().take(12)
    }
}

/** Phần vẻ ngoài trong cài đặt đồng bộ. */
fun KeyboardSettings.withLookOf(o: KeyboardSettings) = copy(
    themeMode = o.themeMode, selectedPresetId = o.selectedPresetId, customAccentHex = o.customAccentHex, keyCornerRadiusDp = o.keyCornerRadiusDp
)

/** Mọi thứ nhìn thấy được trên bàn phím. Rung, tiếng và chiều cao không thuộc về một giao diện. */
fun GboardFeaturePrefs.withLookOf(o: GboardFeaturePrefs) = copy(
    visualStyle = o.visualStyle, wallpaperImagePath = o.wallpaperImagePath, wallpaperDimAlpha = o.wallpaperDimAlpha,
    wallpaperBlurDp = o.wallpaperBlurDp, wallpaperZoom = o.wallpaperZoom, wallpaperOffsetX = o.wallpaperOffsetX,
    wallpaperOffsetY = o.wallpaperOffsetY, wallpaperSaturation = o.wallpaperSaturation, wallpaperTintAlpha = o.wallpaperTintAlpha,
    wallpaperTintHex = o.wallpaperTintHex, customKeyFillHex = o.customKeyFillHex, customKeyTextHex = o.customKeyTextHex,
    customThemeDarkSurface = o.customThemeDarkSurface, showKeyBorders = o.showKeyBorders, keyMaterialStyle = o.keyMaterialStyle,
    keyShapeStyle = o.keyShapeStyle, keyGapDp = o.keyGapDp, keyVerticalGapDp = o.keyVerticalGapDp,
    keyFontStyle = o.keyFontStyle, customFontPath = o.customFontPath, customFontDisplayName = o.customFontDisplayName,
    keyFontScale = o.keyFontScale, keyFontWeightLevel = o.keyFontWeightLevel, keyLetterSpacingSp = o.keyLetterSpacingSp,
    showSecondaryHints = o.showSecondaryHints, secondaryHintScale = o.secondaryHintScale, showKeyPopupPreview = o.showKeyPopupPreview,
    showGlideTrail = o.showGlideTrail, glideTrailThicknessDp = o.glideTrailThicknessDp, activeCommunityThemeId = o.activeCommunityThemeId,
    look = o.look
)

internal object SavedLooks {
    private const val PHOTO = "photoPath"
    private const val FONT = "fontPath"

    fun toJson(looks: List<SavedLook>, withPaths: Boolean = true): JSONArray = JSONArray().apply { looks.forEach { put(toJson(it, withPaths)) } }

    /** [withPaths] false khi đưa ra ngoài máy: đường dẫn tệp không có nghĩa ở máy khác. */
    fun toJson(look: SavedLook, withPaths: Boolean = true): JSONObject = JSONObject().apply {
        put("id", look.id)
        put("name", look.name)
        put("themeMode", look.settings.themeMode)
        put("presetId", look.settings.selectedPresetId)
        put("accentHex", look.settings.customAccentHex)
        put("cornerDp", look.settings.keyCornerRadiusDp)
        put("prefs", PrefsJson.toJson(look.prefs, onlyChanged = true))
        if (withPaths) {
            put(PHOTO, look.prefs.wallpaperImagePath)
            put(FONT, look.prefs.customFontPath)
        }
    }

    /** [keepPaths] false khi tệp đến từ ngoài máy. Mục hỏng bị bỏ qua. */
    fun fromJson(array: JSONArray, keepPaths: Boolean = true): List<SavedLook> = (0 until array.length())
        .mapNotNull { i -> array.optJSONObject(i)?.let { runCatching { fromJson(it, keepPaths) }.getOrNull() } }
        .distinctBy { it.id }

    fun fromJson(json: JSONObject, keepPaths: Boolean): SavedLook {
        val base = KeyboardSettings()
        val settings = base.copy(
            themeMode = ThemeMode.fromRaw(json.getString("themeMode")).name,
            selectedPresetId = json.optString("presetId", base.selectedPresetId).take(64),
            customAccentHex = json.optString("accentHex", base.customAccentHex).take(9),
            keyCornerRadiusDp = json.optDouble("cornerDp", base.keyCornerRadiusDp).takeIf { it.isFinite() }?.coerceIn(4.0, 24.0) ?: base.keyCornerRadiusDp
        )
        val prefs = PrefsJson.fromJson(json.getJSONObject("prefs"), GboardFeaturePrefs()).copy(
            wallpaperImagePath = if (keepPaths) json.optString(PHOTO, "") else "",
            customFontPath = if (keepPaths) json.optString(FONT, "") else ""
        )
        return SavedLook.of(json.optString("name"), settings, prefs, json.optString("id").take(40).ifBlank { SavedLook.newId() })
    }
}
