package com.example

import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeysPrefs
import com.example.data.LocalKeyboardMirror
import com.example.data.LookPrefs
import com.example.data.MemoryPreferences
import com.example.data.PrefsJson
import com.example.data.readFeaturePrefs
import com.example.data.writeFeaturePrefs
import com.example.ui.options.Choices
import com.example.ui.options.OptionCatalog
import com.example.ui.options.resetAll
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Đi qua từng tùy chọn: lưu, đọc lại, đặt lại, xuất, nhập, và có nơi thật sự dùng tới. */
@RunWith(RobolectricTestRunner::class)
class EveryPreferenceTest {
    private val defaults = GboardFeaturePrefs()

    /** Có chỗ chỉnh riêng ngoài danh mục (bảng trong bàn phím, tab khác), nên nút đặt lại của nhóm không đụng tới. */
    private val setElsewhere = mapOf(
        "floatingKeyboardMode" to "nút Phím nổi", "splitKeyboardMode" to "nút Tách đôi", "floatingXFraction" to "kéo bàn phím nổi",
        "floatingYFraction" to "kéo bàn phím nổi", "floatingHeightScale" to "kéo góc bàn phím nổi", "enabledLanguages" to "trang Ngôn ngữ", "activeLanguageCode" to "giữ phím cách",
        "katakanaMode" to "giữ phím cách", "globalEmojiSkinTone" to "bảng emoji", "autoCheckUpdates" to "trang Phiên bản",
        "updateRepoSlug" to "trang Phiên bản", "includePreReleases" to "trang Phiên bản", "aiProviderMode" to "trang Dịch và trợ lý viết",
        "openRouterApiKey" to "trang Dịch và trợ lý viết", "sharedOpenRouterApiKey" to "chủ app", "openRouterModel" to "trang Dịch và trợ lý viết",
        "writingAssistEnabled" to "trang Dịch và trợ lý viết", "screenshotsTreeUri" to "chọn thư mục",
        "visualStyle" to "chọn nền", "wallpaperImagePath" to "chọn nền", "wallpaperPresetId" to "giao diện cộng đồng", "glassBlurDp" to "giao diện cộng đồng",
        "activeCommunityThemeId" to "giao diện cộng đồng", "keyShapeStyle" to "giá trị cũ, thay bằng look.keyOutline",
        "customThemeDarkSurface" to "đi cùng màu nền", "wallpaperTintHex" to "giữ để quay lại màu của bạn",
        "customKeyFillHex" to "giữ để quay lại màu của bạn", "customKeyTextHex" to "giữ để quay lại màu của bạn", "photoAdjusted" to "đi cùng thanh chỉnh ảnh",
        "dayNightMode" to "trang Của bạn", "dayLookId" to "trang Của bạn", "nightLookId" to "trang Của bạn",
        "nightStartMinute" to "trang Của bạn", "nightEndMinute" to "trang Của bạn",
        "examAutoDetectEnabled" to "mục Chế độ thi an toàn", "examBlockVoiceEnabled" to "mục Chế độ thi an toàn",
        "examHideSuggestionsEnabled" to "mục Chế độ thi an toàn", "examShowTimerEnabled" to "mục Chế độ thi an toàn",
        "examCustomPackages" to "mục Chế độ thi an toàn"
    )

    /** Chỉ là tên để hiện cho người dùng. */
    private val labelsOnly = setOf("customFontDisplayName", "soundName", "activeCommunityThemeId")

    private fun stored(prefs: GboardFeaturePrefs) = MemoryPreferences().also { writeFeaturePrefs(it.edit(), prefs) }.values

    /** Vài giá trị khác mặc định: mỗi tùy chọn có khoảng riêng, giá trị đầu tiên lọt vào khoảng sẽ được dùng. */
    private fun others(value: Any): List<Any> = when (value) {
        is Boolean -> listOf(!value)
        is Int -> listOf(value + 1, value - 1)
        is Float -> listOf(0.7f, value + 0.13f, value - 0.13f)
        is String -> listOf("en", "UNDO", "SPLIT_THUMB")
        else -> error("Kiểu lạ: $value")
    }

    /** Mỗi khóa lưu đổi đúng một trường. */
    private val changedByKey: Map<String, Pair<String, GboardFeaturePrefs>> by lazy {
        val base = stored(defaults)
        base.mapValues { (key, value) ->
            others(value).firstNotNullOfOrNull { next ->
                val read = readFeaturePrefs(MemoryPreferences(LinkedHashMap(base).apply { put(key, next); put(MIGRATED, true) }))
                fieldsThatDiffer(defaults, read).takeIf { it.isNotEmpty() }?.also { assertEquals("Khóa $key đổi các trường $it", 1, it.size) }?.let { it.single() to read }
            } ?: error("Khóa $key không đổi được trường nào")
        }
    }

    private fun fieldsThatDiffer(a: GboardFeaturePrefs, b: GboardFeaturePrefs): List<String> =
        differ(a, b).filter { it != "look" && it != "keys" } + differ(a.look, b.look) + differ(a.keys, b.keys)

    private fun differ(a: Any, b: Any) = names(a.javaClass).filter { name ->
        a.javaClass.getDeclaredField(name).run { isAccessible = true; get(a) != get(b) }
    }

    private fun names(type: Class<*>) = type.declaredFields.filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) && !it.name.startsWith("$") }.map { it.name }

    @Test
    fun everyFieldHasAKey() {
        val all = (names(GboardFeaturePrefs::class.java) - setOf("look", "keys") + names(LookPrefs::class.java) + names(KeysPrefs::class.java)).toSet()
        assertEquals(emptySet<String>(), all - changedByKey.values.map { it.first }.toSet())
    }

    @Test
    fun everyValueIsStoredAndRestored() {
        val mirror = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
        mirror.loadGboardFeaturePrefs()
        changedByKey.forEach { (key, change) ->
            mirror.saveGboardFeaturePrefs(change.second)
            assertEquals(key, change.second, mirror.loadGboardFeaturePrefs())
        }
    }

    @Test
    fun everyValueCanBeResetInItsPlace() {
        changedByKey.values.forEach { (field, prefs) ->
            if (field in setElsewhere) return@forEach
            // Các thanh chỉnh ảnh chỉ có hiệu lực khi đang dùng ảnh riêng.
            val base = if (field.startsWith("wallpaper") || field == "photoTintHex") defaults.copy(visualStyle = "CUSTOM_WALLPAPER", wallpaperImagePath = "/anh.jpg") else defaults
            val now = Choices(KeyboardSettings(), prefs.copy(visualStyle = base.visualStyle, wallpaperImagePath = base.wallpaperImagePath))
            val left = fieldsThatDiffer(base, OptionCatalog.all.resetAll(now).p)
            assertEquals("Đặt lại bỏ sót $field", emptyList<String>(), left)
            assertTrue("$field không hiện chấm đã đổi", OptionCatalog.all.any { it.changed(now) } || field in labelsOnly || field == "customFontPath" || field == "soundPath")
        }
        assertEquals("Danh sách ngoại lệ còn tên không có thật", emptySet<String>(), setElsewhere.keys - changedByKey.values.map { it.first }.toSet())
    }

    @Test
    fun everyValueSurvivesExportAndImportExceptPrivateOnes() {
        changedByKey.forEach { (key, change) ->
            val text = PrefsJson.toJson(change.second).toString()
            val back = PrefsJson.fromJson(JSONObject(text), defaults)
            if (key in PrefsJson.PRIVATE_KEYS) {
                assertEquals("$key không được ra khỏi máy", defaults, back)
                assertFalse(key in JSONObject(text).keys().asSequence().toSet())
            } else {
                assertEquals(key, change.second, back)
            }
        }
    }

    @Test
    fun backupBringsBackSettingsToo() {
        val mirror = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
        val settings = mirror.loadSettings().copy(
            inputMethod = "VNI", languageMode = "VI", themeMode = "CUSTOM", selectedPresetId = "d_xanh", customAccentHex = "#112233", glassOpacity = 0.5,
            keyCornerRadiusDp = 9.0, keyboardHeightScale = 1.1, oneHandedMode = "LEFT", showNumberRow = false, autoSpellCheck = false, hapticFeedback = false,
            incognitoMode = true, offlinePrivacyMode = true
        )
        mirror.saveSettings(settings)
        val code = mirror.exportBackupJson()
        mirror.saveSettings(KeyboardSettings())
        assertNotEquals(settings, mirror.loadSettings())
        assertTrue(mirror.importBackupJson(code))
        val back = mirror.loadSettings()
        assertEquals(settings.copy(glassOpacity = back.glassOpacity, keyboardHeightScale = back.keyboardHeightScale), back)
        assertEquals(1.1, back.keyboardHeightScale, 0.001)
    }

    @Test
    fun strangeStoredValuesFallBackToDefaults() {
        val junk = stored(defaults).mapValues { (_, value) -> if (value is String) 12345 else "không phải số" as Any }
        val specs = readFeaturePrefs(MemoryPreferences(LinkedHashMap(junk.filterKeys { it.startsWith("look_") || it.startsWith("keys_") }).apply { put(MIGRATED, true) }))
        assertEquals(LookPrefs(), specs.look)
        assertEquals(KeysPrefs(), specs.keys)
        val json = JSONObject("""{"look_press_speed": 1e40, "keys_strip_height_dp": 99999, "look_key_shadow_dp": "to", "keys_bottom_row": "${"X".repeat(900)}", "lạ": 1}""")
        val read = PrefsJson.fromJson(json, defaults)
        assertEquals(66, read.keys.stripHeightDp)
        assertEquals(LookPrefs.AUTO, read.look.keyShadowDp)
        assertEquals("", read.keys.bottomRow)
    }

    /** Không giữ một cài đặt mà không ai đọc. */
    @Test
    fun everyValueIsReadOutsideTheSettingsScreens() {
        val root = File("src/main/java/com/example")
        val screens = Regex("ui/(options|editor|Settings|Appearance|TypingStyle|HomeControls|OrderEditors|SavedLooks)|data/(FeaturePrefsCodec|LookPrefs|SavedLooks|PrefsJson|LookFile|LocalKeyboardMirror)")
        val files = root.walk().filter { it.extension == "kt" && !screens.containsMatchIn(it.relativeTo(root).path) }.associate { it.name to it.readText() }
        // Ô nhớ tối đa đọc thẳng từ kho, vì bảng nhớ được cắt ngay lúc ghi.
        val inMirror = File(root, "data/LocalKeyboardMirror.kt").readText()
        val unread = changedByKey.values.map { it.first }.filter { field ->
            field !in labelsOnly && files.none { (name, text) ->
                Regex("(?:\\.|\\b)$field\\b(?!\\s*=[^=])(?!:)").findAll(text).any() && !(name == "KeyboardPrefs.kt" && field != "sharedOpenRouterApiKey") &&
                    !(name == "KeysPrefs.kt" && !Regex("(keys\\.|if \\().*$field|else $field").containsMatchIn(text))
            }
        }
        assertEquals(listOf("clipboardMaxItems", "clipboardTtlMinutes"), unread.sorted())
        assertTrue("CLIPBOARD_MAX_KEY" in inMirror && "KEY_CLIPBOARD_TTL_MINUTES, 60" in inMirror)
    }

    @Test
    fun noOptionLivesInTwoPlaces() {
        val ids = OptionCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        OptionCatalog.all.forEach { option ->
            assertTrue(option.id, (option.place.group == null) != (option.place.tab == null))
            assertFalse("Mặc định của ${option.id} đang hiện là đã đổi", option.changed(Choices.Default))
        }
        val titles = OptionCatalog.all.map { it.title }
        assertEquals(titles.size, titles.toSet().size)
    }

    private companion object {
        const val MIGRATED = "ime_autocorrect_migrated_v2"
    }
}
