package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.CustomFontStore
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFontStyle
import com.example.data.KeySoundStore
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LocalKeyboardMirror
import com.example.data.LookFile
import com.example.data.LookPrefs
import com.example.data.PlainFailure
import com.example.data.SavedLook
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyboardTokens
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

/** Tệp hỏng, tệp quá nặng, font sai và ảnh đã mất: có câu giải thích, và máy không đổi gì. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LookFilesTest {
    private val app: Context get() = RuntimeEnvironment.getApplication()

    private fun photo() = File(app.cacheDir, "anh.jpg").apply {
        outputStream().use { Bitmap.createBitmap(60, 80, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }

    private fun font() = File(app.cacheDir, "chu.ttf").apply {
        outputStream().use { out -> app.resources.openRawResource(R.font.lora_regular).use { it.copyTo(out) } }
    }

    private fun look(photo: String = photo().path, font: String = font().path) = SavedLook.of(
        "Đi học", KeyboardSettings(customAccentHex = "#112233"),
        GboardFeaturePrefs(
            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, wallpaperImagePath = photo, customFontPath = font, customFontDisplayName = "Lora của tôi",
            keyFontStyle = KeyFontStyle.CUSTOM_UPLOADED.name, openRouterApiKey = "sk-bi-mat", look = LookPrefs(keyFill = "GLOSS", stripHex = "#101010")
        )
    )

    private fun zip(vararg entries: Pair<String, ByteArray>) = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { z -> entries.forEach { (name, bytes) -> z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry() } }
    }.toByteArray()

    /** Mọi tệp app đang giữ, để chắc rằng một lần nhập hỏng không để lại gì. */
    private fun kept(): Set<String> = listOf(app.filesDir, app.createDeviceProtectedStorageContext().filesDir, app.cacheDir)
        .flatMap { dir -> dir.walk().filter { it.isFile }.map { it.path } }.toSet()

    private fun refused(input: InputStream): String {
        val before = kept()
        val said = assertThrows(PlainFailure::class.java) { LookFile.read(app, input) }.message.orEmpty()
        assertEquals(before, kept())
        assertEquals(emptyList<Any>(), CustomFontStore.listFonts(app))
        return said
    }

    @Test
    fun aLookTravelsWithItsPhotoAndFont() {
        val sent = look()
        val bytes = ByteArrayOutputStream().also { LookFile.write(listOf(sent, sent.copy(id = "khac", name = "Bản hai")), it) }.toByteArray()
        assertFalse("khóa AI không được nằm trong tệp", String(bytes, Charsets.ISO_8859_1).contains("sk-bi-mat"))
        val got = LookFile.read(app, ByteArrayInputStream(bytes))
        assertEquals(listOf("Đi học", "Bản hai"), got.map { it.name })
        val first = got[0]
        assertNotEquals(sent.id, first.id)
        assertNotEquals(sent.prefs.wallpaperImagePath, first.prefs.wallpaperImagePath)
        assertEquals(File(sent.prefs.wallpaperImagePath).readBytes().toList(), File(first.prefs.wallpaperImagePath).readBytes().toList())
        assertEquals(File(sent.prefs.customFontPath).length(), File(first.prefs.customFontPath).length())
        assertEquals("Lora của tôi", CustomFontStore.listFonts(app).single().displayName)
        assertEquals("", first.prefs.openRouterApiKey)
        assertEquals(
            sent.prefs.copy(wallpaperImagePath = "", customFontPath = ""), first.prefs.copy(wallpaperImagePath = "", customFontPath = "")
        )
    }

    @Test
    fun brokenFilesAreRefusedWithAPlainMessage() {
        val good = ByteArrayOutputStream().also { LookFile.write(listOf(look()), it) }.toByteArray()
        val broken = listOf(
            ByteArray(0), "không phải zip".toByteArray(), good.copyOf(good.size / 2), good.copyOf(200),
            zip("giao-dien.json" to "{".toByteArray()), zip("khac.txt" to "a".toByteArray()),
            zip("giao-dien.json" to """{"looks":[{"id":"a"}]}""".toByteArray()),
            zip("giao-dien.json" to """{"looks":[{"id":"a","name":"b","themeMode":"PRESET","prefs":{},"photo":"photo0.jpg"}]}""".toByteArray()),
            zip(
                "giao-dien.json" to """{"looks":[{"id":"a","name":"b","themeMode":"PRESET","prefs":{},"font":"font0.ttf"}]}""".toByteArray(),
                "font0.ttf" to "MZ đây là tệp chạy".toByteArray()
            ),
            zip(
                "giao-dien.json" to """{"looks":[{"id":"a","name":"b","themeMode":"PRESET","prefs":{},"photo":"photo0.jpg"}]}""".toByteArray(),
                "photo0.jpg" to ByteArray(4000) { 7 }
            )
        )
        broken.forEachIndexed { i, bytes ->
            assertEquals("tệp thứ $i", "Tệp này hỏng hoặc không phải tệp giao diện của LuminaKey.", refused(ByteArrayInputStream(bytes)))
        }
        assertEquals("Tệp này không có giao diện nào.", refused(ByteArrayInputStream(zip("giao-dien.json" to """{"looks":[]}""".toByteArray()))))
    }

    /** Tệp zip nhỏ xíu mà bung ra hàng trăm MB phải bị dừng sớm. */
    @Test
    fun hugeFilesStopEarly() {
        val bomb = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { z ->
                z.putNextEntry(ZipEntry("photo0.jpg"))
                val zeros = ByteArray(1024 * 1024)
                repeat(200) { z.write(zeros) }
                z.closeEntry()
            }
        }.toByteArray()
        assertEquals("Tệp này nặng quá nên không mở được.", refused(ByteArrayInputStream(bomb)))
    }

    @Test
    fun namesInsideTheFileNeverBecomePaths() {
        val target = File(app.filesDir, "ngoai.txt")
        refused(ByteArrayInputStream(zip("../../files/ngoai.txt" to "a".toByteArray())))
        assertFalse(target.exists())
    }

    private fun offer(name: String, bytes: ByteArray): Uri = Uri.parse("content://thu/$name").also {
        shadowOf(app.contentResolver).registerInputStreamSupplier(it) { ByteArrayInputStream(bytes) }
    }

    @Test
    fun wrongFontAndSoundFilesAreRefused() {
        val before = kept()
        listOf("chữ thường".toByteArray(), ByteArray(3), byteArrayOf(0, 1, 0, 0) + ByteArray(500) { 9 }).forEachIndexed { i, bytes ->
            val result = CustomFontStore.importFont(app, offer("font$i", bytes))
            assertTrue("font thứ $i", result.isFailure)
            assertTrue(result.exceptionOrNull()?.message.orEmpty(), result.exceptionOrNull()?.message.orEmpty().contains("ệp"))
        }
        val wav = "RIFF".toByteArray() + ByteArray(4) + "WAVE".toByteArray() + ByteArray(100)
        fun sound(name: String, bytes: ByteArray, length: Long?) =
            assertThrows(PlainFailure::class.java) { KeySoundStore.import(app, offer(name, bytes)) { length } }.message
        assertEquals("Tệp này không phải tệp tiếng. Chọn tệp .wav, .ogg, .mp3 hoặc .m4a nhé.", sound("s1", "chữ".toByteArray(), 100))
        assertEquals("Tiếng này dài quá. Chọn tệp ngắn dưới 2 giây nhé.", sound("s2", wav, 9000))
        assertEquals("Máy không đọc được tệp tiếng này. Thử tệp khác nhé.", sound("s3", wav, null))
        assertEquals("Tệp tiếng nặng quá. Chọn tệp ngắn dưới 2 giây nhé.", sound("s4", wav + ByteArray(1100 * 1024), 100))
        assertEquals(before, kept())
        assertTrue(File(KeySoundStore.import(app, offer("s5", wav)) { 120 }.path).exists())
    }

    @Test
    fun aDeletedPhotoOrFontStillLeavesAWorkingKeyboard() {
        val lost = look(photo = "/khong/con.jpg", font = "/khong/con.ttf")
        val tokens = resolveKeyboardTokens(lost.settings, lost.prefs, false)
        assertEquals(null, tokens.photo!!.decode(app, 540))
        assertEquals(resolveKeyFontFamily("BE_VIETNAM"), resolveKeyFontFamily(lost.prefs.keyFontStyle, lost.prefs.customFontPath))
        val bytes = ByteArrayOutputStream().also { LookFile.write(listOf(lost), it) }.toByteArray()
        assertEquals("", LookFile.read(app, ByteArrayInputStream(bytes)).single().prefs.wallpaperImagePath)
    }

    @Test
    fun aDamagedBackupChangesNothing() {
        val mirror = LocalKeyboardMirror(app)
        val saved = look()
        mirror.saveLooks(listOf(saved))
        val good = mirror.exportBackupJson()
        val settings = mirror.loadSettings()
        val prefs = mirror.loadGboardFeaturePrefs()
        listOf("", "{}", "[]", "chữ", good.dropLast(40), """{"settings":{"inputMethod":"VNI"},"shortcuts":[1,2]}""", "x".repeat(5_000_000)).forEach {
            assertFalse(it.take(40), mirror.importBackupJson(it))
        }
        assertEquals(settings, mirror.loadSettings())
        assertEquals(prefs, mirror.loadGboardFeaturePrefs())
        assertEquals(listOf(saved), mirror.loadSavedLooks())
        assertTrue(mirror.importBackupJson(good))
        assertEquals(listOf(saved), mirror.loadSavedLooks())
    }
}
