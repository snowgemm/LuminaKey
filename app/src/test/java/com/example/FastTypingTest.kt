package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseDictionary
import com.example.engine.VietnameseInputEngine
import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Gõ nhanh 300 từ vào ứng dụng trả lời chậm, trả null hoặc trễ một nhịp: chữ cuối cùng phải đúng từng ký tự. */
@RunWith(RobolectricTestRunner::class)
class FastTypingTest {

    @Before
    fun quietSettings() {
        val mirror = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
        mirror.saveSettings(mirror.loadSettings().copy(autoSpellCheck = false))
    }

    private fun telex(word: String, toneLast: Boolean): String {
        val keys = StringBuilder()
        var tone = ""
        Normalizer.normalize(word, Normalizer.Form.NFD).forEach { c ->
            when (c) {
                '\u0302' -> keys.append(keys.last { it in "aeo" })
                '\u0306', '\u031B' -> keys.append('w')
                '\u0301' -> tone = "s"
                '\u0300' -> tone = "f"
                '\u0309' -> tone = "r"
                '\u0303' -> tone = "x"
                '\u0323' -> tone = "j"
                'đ' -> keys.append("dd")
                else -> {
                    if (!toneLast && tone.isNotEmpty()) { keys.append(tone); tone = "" }
                    keys.append(c)
                }
            }
        }
        return keys.append(tone).toString()
    }

    private fun shown(keys: String): String = keys.fold(VietnameseCompositionState()) { state, key ->
        VietnameseInputEngine.processKey(state, key, InputMethodMode.TELEX, LanguageMode.VI_EN)
    }.displayText

    /** 240 từ Việt và 60 từ Anh, xen kẽ, dấu lúc gõ ngay lúc để cuối từ. */
    private val words: List<Pair<String, String>> by lazy {
        val vietnamese = VietnameseDictionary.vietnameseVocab.filter { ' ' !in it && it == it.lowercase() }.distinct()
            .mapIndexed { i, word -> word to telex(word, toneLast = i % 2 == 0) }.filter { (word, keys) -> shown(keys) == word }.take(240)
        val english = VietnameseDictionary.englishVocab.filter { word -> word.all { it in 'a'..'z' } }.distinct().map { it to it }.filter { (word, keys) -> shown(keys) == word }.take(60)
        val mixed = vietnamese.chunked(4).zip(english).flatMap { (four, one) -> four + one }
        check(mixed.size == 300) { "chỉ có ${mixed.size} từ" }
        mixed
    }

    private fun typeAll(habit: EditorHabit) {
        val editor = FakeEditor(habit)
        val rig = TypingRig(editor)
        rig.type(words.joinToString(" ", postfix = " ") { it.second })
        rig.settle()
        // Chữ đầu ô tự viết hoa.
        val typed = editor.text.replaceFirstChar { it.lowercase() }.split(' ')
        val wrong = words.mapIndexedNotNull { i, (word, keys) -> if (typed.getOrNull(i) == word) null else "$i $keys: cần $word, ra ${typed.getOrNull(i)}" }
        assertEquals(emptyList<String>(), wrong.take(12))
        assertEquals(words.joinToString(" ", postfix = " ") { it.first }.replaceFirstChar { it.uppercase() }, editor.text)
    }

    @Test fun `app that answers at once`() = typeAll(EditorHabit.INSTANT)

    @Test fun `app that answers late`() = typeAll(EditorHabit.SLOW)

    @Test fun `app that answers null`() = typeAll(EditorHabit.NULL_READS)

    @Test fun `app that is one edit behind`() = typeAll(EditorHabit.ONE_EDIT_BEHIND)
}
