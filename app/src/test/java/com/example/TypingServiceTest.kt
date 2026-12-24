package com.example

import android.content.SharedPreferences
import android.media.AudioManager
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.LocalKeyboardMirror
import com.example.engine.InternalBufferState
import com.example.engine.VietnameseCompositionState
import com.example.viewmodel.KeyboardPanelMode
import java.lang.reflect.Proxy
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAudioManager

/** Lỗi gõ được sửa ở dịch vụ bàn phím thật, với ô nhập giả. */
@RunWith(RobolectricTestRunner::class)
class TypingServiceTest {

    @Before
    fun quietSettings() {
        mainThreadCalls.clear()
        val mirror = mirror()
        mirror.saveSettings(mirror.loadSettings().copy(autoSpellCheck = false))
    }

    private fun mirror() = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
    private fun letPass(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    private fun rig(text: String = ""): TypingRig {
        val rig = TypingRig(FakeEditor(EditorHabit.INSTANT))
        if (text.isNotEmpty()) { rig.editor.replaceAll(text); letPass(300) }
        return rig
    }

    private fun TypingRig.read(name: String): Any? =
        service.javaClass.getDeclaredMethod("get" + name.replaceFirstChar { it.uppercase() }).apply { isAccessible = true }.invoke(service)

    private fun TypingRig.write(name: String, type: Class<*>, value: Any) {
        service.javaClass.getDeclaredMethod("set" + name.replaceFirstChar { it.uppercase() }, type).apply { isAccessible = true }.invoke(service, value)
    }

    private fun TypingRig.hardware(keyCode: Int) {
        val now = android.os.SystemClock.uptimeMillis()
        service.routeHardwareKey(keyCode, KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        letPass(100)
    }

    @Test
    fun `key is typed even when the app changed the text by itself`() {
        val rig = rig("xin ")
        rig.type("vie")
        letPass(400)
        rig.editor.silentlyReplaceAll("xin chao ba")
        rig.type("x")
        assertEquals("phím vừa gõ không được mất", "xin chao bax", rig.editor.text)
        rig.type(" di")
        assertEquals("xin chao bax di", rig.editor.text)
    }

    @Test
    fun `sending a message starts a clean word`() {
        val rig = rig("xin ")
        rig.type("vie")
        rig.editor.replaceAll("")
        rig.type("sa")
        assertEquals("sa", rig.editor.text.lowercase())
    }

    @Test
    fun `tapping another place right after typing starts there`() {
        val rig = rig("xin ")
        rig.type("ba")
        rig.editor.replaceAll("co")
        rig.type("s")
        assertEquals("có", rig.editor.text)
    }

    @Test
    fun `deleting back into a word removes one visible letter at a time`() {
        val rig = rig("xin ")
        rig.type("max")
        assertEquals("xin mã", rig.editor.text)
        rig.type("<")
        assertEquals("xin m", rig.editor.text)
        rig.type("ax <<")
        assertEquals("xin m", rig.editor.text)
    }

    @Test
    fun `deleting back keeps the raw keys that still give the visible word`() {
        val rig = rig("xin ")
        rig.type("laam<")
        assertEquals("xin lâ", rig.editor.text)
        val state = rig.service.javaClass.getDeclaredField("viState").apply { isAccessible = true }.get(rig.service)
        assertEquals("laa", (state as VietnameseCompositionState).rawKeys)
    }

    @Test
    fun `setting changed in the app reaches the keyboard within 300 ms`() {
        val rig = rig()
        val other = mirror()
        other.saveSettings(other.loadSettings().copy(showNumberRow = !other.loadSettings().showNumberRow))
        waitForWorker(300)
        assertEquals(other.loadSettings().showNumberRow, (rig.read("settings") as KeyboardSettings).showNumberRow)
    }

    /** Đồng hồ giả chạy [ms], xen kẽ chờ thật để luồng nền kịp đọc. */
    private fun waitForWorker(ms: Long) = repeat(10) {
        letPass(ms / 10)
        Thread.sleep(20)
    }

    @Test
    fun `keyboard does not reload what it wrote itself`() {
        val rig = rig()
        val mirror = service(rig)
        val reads = CopyOnWriteArrayList<String>()
        spyOnStorage(mirror) { method, _ -> if (method.startsWith("get")) reads += method }
        mirror.saveGboardFeaturePrefs(mirror.loadGboardFeaturePrefs().copy(keypressVolume = 0.31f))
        reads.clear()
        waitForWorker(400)
        assertEquals(emptyList<String>(), reads.toList())
    }

    @Test
    fun `one changed setting reloads only its own store and never on the main thread`() {
        val rig = rig()
        waitForWorker(200)
        val reads = CopyOnWriteArrayList<Pair<String, Boolean>>()
        spyOnStorage(service(rig)) { method, args ->
            if (method.startsWith("get")) reads += "${args?.firstOrNull()}" to Looper.getMainLooper().isCurrentThread
        }
        val other = mirror()
        other.saveSettings(other.loadSettings().copy(showNumberRow = !other.loadSettings().showNumberRow))
        waitForWorker(400)
        assertTrue(reads.isNotEmpty())
        assertEquals(emptyList<String>(), reads.map { it.first }.filter { it == "clipboard_json" || it == "gboard_clipboard_enabled" })
        assertEquals(emptyList<String>(), reads.filter { it.second }.map { it.first }.distinct())
    }

    @Test
    fun `physical keys type into the translate bar`() {
        val rig = rig("xin ")
        rig.write("panelMode", KeyboardPanelMode::class.java, KeyboardPanelMode.TRANSLATE)
        listOf(KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_O, KeyEvent.KEYCODE_S).forEach { rig.hardware(it) }
        val field = rig.service.javaClass.getDeclaredField("translateBuffer").apply { isAccessible = true }.get(rig.service) as InternalBufferState
        assertEquals("có", (field.committedText + field.composingWord).lowercase())
        assertEquals("xin ", rig.editor.text)
    }

    @Test
    fun `physical letter closes another panel and types`() {
        val rig = rig("xin ")
        rig.write("panelMode", KeyboardPanelMode::class.java, KeyboardPanelMode.CLIPBOARD)
        listOf(KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_O, KeyEvent.KEYCODE_S).forEach { rig.hardware(it) }
        assertEquals("xin có", rig.editor.text)
        assertEquals(KeyboardPanelMode.NONE, rig.read("panelMode"))
    }

    @Test
    @Config(shadows = [WatchedAudioManager::class, WatchedSettings::class])
    fun `nothing slow runs on the main thread between key down and commit`() {
        val rig = rig("xin ")
        waitForWorker(200)
        val spied = service(rig)
        spyOnStorage(spied) { method, _ -> if (Looper.getMainLooper().isCurrentThread) mainThreadCalls += "kho: $method" }
        val loud = GboardFeaturePrefs(keypressSoundEnabled = true)
        val feedback = rig.service.javaClass.getDeclaredField("keyFeedback").apply { isAccessible = true }.get(rig.service) as com.example.ime.KeyFeedback
        mainThreadCalls.clear()
        "tieengs ".forEach { key ->
            // Đúng thứ tự khi chạm phím: rung, tiếng, rồi mới tới chữ.
            feedback.vibrate(true, loud, false)
            feedback.playSound(loud)
            rig.typeWithoutIdle(key)
        }
        assertEquals("xin tiếng ", rig.editor.text)
        assertEquals(emptyList<String>(), mainThreadCalls.toList())
    }

    @Test
    @Config(shadows = [WatchedAudioManager::class])
    fun `the audio watcher sees a call`() {
        (RuntimeEnvironment.getApplication().getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager).ringerMode
        assertTrue(mainThreadCalls.isNotEmpty())
    }

    private fun service(rig: TypingRig): LocalKeyboardMirror =
        rig.service.javaClass.getDeclaredField("mirror").apply { isAccessible = true }.get(rig.service) as LocalKeyboardMirror

    private fun spyOnStorage(mirror: LocalKeyboardMirror, onCall: (String, Array<out Any?>?) -> Unit) {
        val wrapper = mirror.javaClass.getDeclaredField("prefs").apply { isAccessible = true }.get(mirror)
        val fields = wrapper.javaClass.declaredFields.filter { it.type == SharedPreferences::class.java }.onEach { it.isAccessible = true }
        check(fields.isNotEmpty())
        val real = fields.first().get(wrapper) as SharedPreferences
        val spy = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
            onCall(method.name, args)
            method.invoke(real, *(args ?: emptyArray()))
        }
        fields.forEach { it.set(wrapper, spy) }
    }

    @Implements(AudioManager::class)
    class WatchedAudioManager : ShadowAudioManager() {
        @Implementation
        override fun getRingerMode(): Int = super.getRingerMode().also { note("ringerMode") }

        @Implementation
        fun playSoundEffect(effectType: Int, volume: Float) = note("playSoundEffect")
    }

    @Implements(Settings.System::class)
    class WatchedSettings {
        companion object {
            @JvmStatic
            @Implementation
            fun getInt(resolver: android.content.ContentResolver?, name: String?, default: Int): Int {
                note("Settings.System $name")
                return 1
            }
        }
    }

    private companion object {
        val mainThreadCalls = CopyOnWriteArrayList<String>()
        fun note(call: String) {
            if (Looper.getMainLooper().isCurrentThread) mainThreadCalls += call
        }
    }
}
