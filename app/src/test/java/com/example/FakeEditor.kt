package com.example

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.SurroundingText
import com.example.ime.LuminaInputMethodService
import java.lang.reflect.Method
import java.time.Duration
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Cách ứng dụng giả trả lời bàn phím. */
enum class EditorHabit { INSTANT, SLOW, NULL_READS, ONE_EDIT_BEHIND }

/** Ô nhập giả: nhận lệnh sửa đúng thứ tự, nhưng trả lời chậm, trả null hoặc trễ một lần sửa. Tin con trỏ luôn đến trễ. */
class FakeEditor(private val habit: EditorHabit, private val echoDelayMs: Long = 90L) : BaseInputConnection(View(RuntimeEnvironment.getApplication()), true) {
    private val handler = Handler(Looper.getMainLooper())
    private val content = StringBuilder()
    private var previous = ""
    private var composingFrom = -1
    private var reported = 0
    var onSelection: (old: Int, new: Int) -> Unit = { _, _ -> }

    val text: String get() = content.toString()

    private fun edit(change: () -> Unit): Boolean {
        previous = text
        change()
        val at = content.length
        val old = reported
        reported = at
        if (habit == EditorHabit.INSTANT) handler.post { onSelection(old, at) } else handler.postDelayed({ onSelection(old, at) }, echoDelayMs)
        return true
    }

    private fun seen(): String? {
        if (habit == EditorHabit.SLOW) SystemClock.sleep(8)
        return when (habit) {
            EditorHabit.INSTANT, EditorHabit.SLOW -> text
            EditorHabit.NULL_READS -> null
            EditorHabit.ONE_EDIT_BEHIND -> previous
        }
    }

    override fun commitText(text: CharSequence?, newCursorPosition: Int) = edit {
        if (composingFrom >= 0) content.setLength(composingFrom)
        composingFrom = -1
        content.append(text)
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int) = edit {
        if (composingFrom >= 0) content.setLength(composingFrom) else composingFrom = content.length
        content.append(text)
    }

    override fun finishComposingText(): Boolean {
        composingFrom = -1
        return true
    }

    override fun setComposingRegion(start: Int, end: Int): Boolean {
        composingFrom = start
        return true
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) = edit { content.setLength(maxOf(0, content.length - beforeLength)) }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) = edit {
        val keep = maxOf(0, content.codePointCount(0, content.length) - beforeLength)
        content.setLength(content.offsetByCodePoints(0, keep))
    }

    override fun getTextBeforeCursor(length: Int, flags: Int): CharSequence? = seen()?.takeLast(length)
    override fun getTextAfterCursor(length: Int, flags: Int): CharSequence? = if (seen() == null) null else ""
    override fun getSelectedText(flags: Int): CharSequence? = null
    override fun getSurroundingText(beforeLength: Int, afterLength: Int, flags: Int): SurroundingText? =
        seen()?.takeLast(beforeLength)?.let { SurroundingText(it, it.length, it.length, -1) }
    override fun getCursorCapsMode(reqModes: Int) = 0
    override fun beginBatchEdit() = true
    override fun endBatchEdit() = true

    /** Ứng dụng đổi chữ mà không báo con trỏ. */
    fun silentlyReplaceAll(next: String) {
        content.clear()
        content.append(next)
        previous = next
        reported = next.length
    }

    /** Người dùng hoặc ứng dụng tự đổi nội dung. */
    fun replaceAll(next: String) {
        val old = content.length
        content.clear()
        content.append(next)
        previous = next
        reported = next.length
        onSelection(old, next.length)
    }
}

/** Dịch vụ bàn phím thật nối vào [editor], gõ được từng phím theo nhịp. */
class TypingRig(val editor: FakeEditor) {
    val service: LuminaInputMethodService = Robolectric.buildService(LuminaInputMethodService::class.java).create().get()

    init {
        val info = EditorInfo().apply {
            packageName = "com.example.chat"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            initialSelStart = 0
            initialSelEnd = 0
        }
        editor.onSelection = { old, new -> service.onUpdateSelection(old, old, new, new, -1, -1) }
        @Suppress("DEPRECATION")
        service.onCreateInputMethodInterface().startInput(editor as InputConnection, info)
        settle()
    }

    fun type(keys: String, everyMs: Long = 30L) = keys.forEach { key ->
        typeWithoutIdle(key)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(everyMs))
    }

    fun typeWithoutIdle(key: Char) = when (key) {
        ' ' -> call("handleSpace")
        '<' -> call("handleBackspace", false)
        else -> call("handleCharKey", key, false)
    }

    fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1000))

    private fun call(name: String, vararg args: Any) {
        val method: Method = methods.getOrPut(name) {
            service.javaClass.declaredMethods.first {
                (it.name == name || it.name.startsWith("$name\$app")) && !it.name.endsWith("\$default") && !java.lang.reflect.Modifier.isStatic(it.modifiers)
            }.apply { isAccessible = true }
        }
        method.invoke(service, *args.take(method.parameterCount).toTypedArray())
    }

    private val methods = HashMap<String, Method>()
}
