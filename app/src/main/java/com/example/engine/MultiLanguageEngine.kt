package com.example.engine

import java.util.Locale

/**
 * Full multi-language catalog & authentic input engines (Korean 2-Beolsik Hangul,
 * Japanese Romaji -> Hiragana/Katakana, Chinese Pinyin -> Hanzi, Russian ЙЦУКЕН,
 * Thai Kedmanee 2-layer, French AZERTY, German QWERTZ, Spanish QWERTY-ES).
 */
enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val spaceLabel: String,
    val voiceLocale: String,
    val usesLatinAlphabet: Boolean = true
) {
    VI("vi", "Tiếng Việt", "Tiếng Việt", "vi-VN", true),
    EN("en", "English", "English", "en-US", true),
    KO("ko", "한국어 (Tiếng Hàn)", "한국어", "ko-KR", false),
    JA("ja", "日本語 (Tiếng Nhật)", "日本語 · あ", "ja-JP", true),
    ZH("zh", "中文 (Tiếng Trung)", "中文 · 拼音", "zh-CN", true),
    RU("ru", "Русский (Tiếng Nga)", "Русский", "ru-RU", false),
    TH("th", "ภาษาไทย (Tiếng Thái)", "ภาษาไทย", "th-TH", false),
    FR("fr", "Français (AZERTY)", "Français", "fr-FR", true),
    DE("de", "Deutsch (QWERTZ)", "Deutsch", "de-DE", true),
    ES("es", "Español (Tây Ban Nha)", "Español", "es-ES", true);

    companion object {
        fun fromCode(raw: String?): KeyboardLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: VI
    }
}

data class LanguageKeyRows(
    val row1: List<String>,
    val row2: List<String>,
    val row3: List<String>
)

object MultiLanguageLayouts {

    private val QWERTY = LanguageKeyRows(
        row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        row3 = listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val AZERTY = LanguageKeyRows(
        row1 = listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
        row2 = listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
        row3 = listOf("w", "x", "c", "v", "b", "n", "'")
    )

    private val QWERTZ = LanguageKeyRows(
        row1 = listOf("q", "w", "e", "r", "t", "z", "u", "i", "o", "p"),
        row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        row3 = listOf("y", "x", "c", "v", "b", "n", "m")
    )

    private val SPANISH = LanguageKeyRows(
        row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ"),
        row3 = listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val KOREAN_NORMAL = LanguageKeyRows(
        row1 = listOf("ㅂ", "ㅈ", "ㄷ", "ㄱ", "ㅅ", "ㅛ", "ㅕ", "ㅑ", "ㅐ", "ㅔ"),
        row2 = listOf("ㅁ", "ㄴ", "ㅇ", "ㄹ", "ㅎ", "ㅗ", "ㅓ", "ㅏ", "ㅣ"),
        row3 = listOf("ㅋ", "ㅌ", "ㅊ", "ㅍ", "ㅠ", "ㅜ", "ㅡ")
    )

    private val KOREAN_SHIFT = LanguageKeyRows(
        row1 = listOf("ㅃ", "ㅉ", "ㄸ", "ㄲ", "ㅆ", "ㅛ", "ㅕ", "ㅑ", "ㅒ", "ㅖ"),
        row2 = listOf("ㅁ", "ㄴ", "ㅇ", "ㄹ", "ㅎ", "ㅗ", "ㅓ", "ㅏ", "ㅣ"),
        row3 = listOf("ㅋ", "ㅌ", "ㅊ", "ㅍ", "ㅠ", "ㅜ", "ㅡ")
    )

    private val RUSSIAN = LanguageKeyRows(
        row1 = listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"),
        row2 = listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"),
        row3 = listOf("я", "ч", "с", "м", "и", "т", "ь", "б", "ю")
    )

    private val THAI_NORMAL = LanguageKeyRows(
        row1 = listOf("ๆ", "ไ", "ำ", "พ", "ะ", "ั", "ี", "ร", "น", "ย", "บ"),
        row2 = listOf("ฟ", "ห", "ก", "ด", "เ", "้", "่", "า", "ส", "ว", "ง"),
        row3 = listOf("ผ", "ป", "แ", "อ", "ิ", "ื", "ท", "ม", "ใ", "ฝ")
    )

    private val THAI_SHIFT = LanguageKeyRows(
        row1 = listOf("๐", "ฎ", "ฑ", "ธ", "ํ", "๊", "ณ", "ฯ", "ญ", "ฐ", "ล"),
        row2 = listOf("ฤ", "ฆ", "ฏ", "โ", "ฌ", "็", "๋", "ษ", "ศ", "ซ", "ช"),
        row3 = listOf("ฉ", "ฮ", "ฺ", "์", "ฒ", "ฬ", "ฦ", "?", "ฅ", "ข")
    )

    private val DVORAK = LanguageKeyRows(
        row1 = listOf("'", ",", ".", "p", "y", "f", "g", "c", "r", "l"),
        row2 = listOf("a", "o", "e", "u", "i", "d", "h", "t", "n", "s"),
        row3 = listOf(";", "q", "j", "k", "x", "b", "m", "w", "v", "z")
    )

    private val COLEMAK = LanguageKeyRows(
        row1 = listOf("q", "w", "f", "p", "g", "j", "l", "u", "y", ";"),
        row2 = listOf("a", "r", "s", "t", "d", "h", "n", "e", "i", "o"),
        row3 = listOf("z", "x", "c", "v", "b", "k", "m")
    )

    private val PC_LAYOUT = LanguageKeyRows(
        row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", ";"),
        row3 = listOf("z", "x", "c", "v", "b", "n", "m", ",", ".")
    )

    fun rowsFor(
        language: KeyboardLanguage,
        shifted: Boolean,
        latinLayout: com.example.data.LatinKeyboardLayout = com.example.data.LatinKeyboardLayout.QWERTY
    ): LanguageKeyRows {
        return when (language) {
            KeyboardLanguage.KO -> if (shifted) KOREAN_SHIFT else KOREAN_NORMAL
            KeyboardLanguage.RU -> if (shifted) {
                LanguageKeyRows(
                    RUSSIAN.row1.map { it.uppercase(Locale.ROOT) },
                    RUSSIAN.row2.map { it.uppercase(Locale.ROOT) },
                    RUSSIAN.row3.map { it.uppercase(Locale.ROOT) }
                )
            } else RUSSIAN
            KeyboardLanguage.TH -> if (shifted) THAI_SHIFT else THAI_NORMAL
            KeyboardLanguage.FR -> if (shifted) uppercaseRows(AZERTY) else AZERTY
            KeyboardLanguage.DE -> if (shifted) uppercaseRows(QWERTZ) else QWERTZ
            KeyboardLanguage.ES -> if (shifted) uppercaseRows(SPANISH) else SPANISH
            KeyboardLanguage.VI,
            KeyboardLanguage.EN,
            KeyboardLanguage.JA,
            KeyboardLanguage.ZH -> {
                val baseRows = when (latinLayout) {
                    com.example.data.LatinKeyboardLayout.QWERTZ -> QWERTZ
                    com.example.data.LatinKeyboardLayout.AZERTY -> AZERTY
                    com.example.data.LatinKeyboardLayout.DVORAK -> DVORAK
                    com.example.data.LatinKeyboardLayout.COLEMAK -> COLEMAK
                    com.example.data.LatinKeyboardLayout.PC -> PC_LAYOUT
                    com.example.data.LatinKeyboardLayout.QWERTY -> QWERTY
                }
                if (shifted) uppercaseRows(baseRows) else baseRows
            }
        }
    }

    private fun uppercaseRows(rows: LanguageKeyRows): LanguageKeyRows = LanguageKeyRows(
        row1 = rows.row1.map { it.uppercase(Locale.ROOT) },
        row2 = rows.row2.map { it.uppercase(Locale.ROOT) },
        row3 = rows.row3.map { it.uppercase(Locale.ROOT) }
    )
}

/**
 * Standard Korean 2-Beolsik Hangul Automaton.
 * Supports all 19 Choseong, 21 Jungseong (including 7 compound vowels), 27 Jongseong
 * (including 11 compound finals), automatic syllable boundary splitting on incoming vowel
 * (e.g. 한+ㅏ -> 하나, 닭+ㅏ -> 달가), and Jamo-by-Jamo Backspace decomposition (닭->달->다->ㄷ).
 */
object Hangul2BeolsikEngine {

    private val CHOSEONG = charArrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
        'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )
    private val JUNGSEONG = charArrayOf(
        'ㅏ', 'ㅐ', 'ㅑ', 'ㅒ', 'ㅓ', 'ㅔ', 'ㅕ', 'ㅖ', 'ㅗ', 'ㅘ',
        'ㅙ', 'ㅚ', 'ㅛ', 'ㅜ', 'ㅝ', 'ㅞ', 'ㅟ', 'ㅠ', 'ㅡ', 'ㅢ', 'ㅣ'
    )
    private val JONGSEONG = charArrayOf(
        '\u0000', 'ㄱ', 'ㄲ', 'ㄳ', 'ㄴ', 'ㄵ', 'ㄶ', 'ㄷ', 'ㄹ', 'ㄺ',
        'ㄻ', 'ㄼ', 'ㄽ', 'ㄾ', 'ㄿ', 'ㅀ', 'ㅁ', 'ㅂ', 'ㅄ', 'ㅅ',
        'ㅆ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    private val COMPOUND_VOWEL: Map<Pair<Char, Char>, Char> = mapOf(
        ('ㅗ' to 'ㅏ') to 'ㅘ',
        ('ㅗ' to 'ㅐ') to 'ㅙ',
        ('ㅗ' to 'ㅣ') to 'ㅚ',
        ('ㅜ' to 'ㅓ') to 'ㅝ',
        ('ㅜ' to 'ㅔ') to 'ㅞ',
        ('ㅜ' to 'ㅣ') to 'ㅟ',
        ('ㅡ' to 'ㅣ') to 'ㅢ'
    )

    private val SPLIT_VOWEL: Map<Char, Pair<Char, Char>> = COMPOUND_VOWEL.entries.associate { (k, v) -> v to k }

    private val COMPOUND_FINAL: Map<Pair<Char, Char>, Char> = mapOf(
        ('ㄱ' to 'ㅅ') to 'ㄳ',
        ('ㄴ' to 'ㅈ') to 'ㄵ',
        ('ㄴ' to 'ㅎ') to 'ㄶ',
        ('ㄹ' to 'ㄱ') to 'ㄺ',
        ('ㄹ' to 'ㅁ') to 'ㄻ',
        ('ㄹ' to 'ㅂ') to 'ㄼ',
        ('ㄹ' to 'ㅅ') to 'ㄽ',
        ('ㄹ' to 'ㅌ') to 'ㄾ',
        ('ㄹ' to 'ㅍ') to 'ㄿ',
        ('ㄹ' to 'ㅎ') to 'ㅀ',
        ('ㅂ' to 'ㅅ') to 'ㅄ'
    )

    private val SPLIT_FINAL: Map<Char, Pair<Char, Char>> = COMPOUND_FINAL.entries.associate { (k, v) -> v to k }

    private fun isConsonant(c: Char): Boolean = CHOSEONG.indexOf(c) >= 0
    private fun isVowel(c: Char): Boolean = JUNGSEONG.indexOf(c) >= 0
    private fun isSyllable(c: Char): Boolean = c.code in 0xAC00..0xD7A3

    private fun composeSyllable(lIdx: Int, vIdx: Int, tIdx: Int = 0): Char =
        (0xAC00 + (lIdx * 21 + vIdx) * 28 + tIdx).toChar()

    private fun decomposeSyllable(c: Char): Triple<Int, Int, Int> {
        val code = c.code - 0xAC00
        val t = code % 28
        val v = (code / 28) % 21
        val l = code / (28 * 21)
        return Triple(l, v, t)
    }

    fun processJamo(currentWord: String, jamo: Char): String {
        if (!isConsonant(jamo) && !isVowel(jamo)) return currentWord + jamo
        if (currentWord.isEmpty()) return jamo.toString()

        val last = currentWord.last()
        val prefix = currentWord.dropLast(1)

        // Case 1: Last char is standalone initial consonant (e.g. 'ㅎ')
        if (isConsonant(last)) {
            if (isVowel(jamo)) {
                val lIdx = CHOSEONG.indexOf(last)
                val vIdx = JUNGSEONG.indexOf(jamo)
                if (lIdx >= 0 && vIdx >= 0) {
                    return prefix + composeSyllable(lIdx, vIdx, 0)
                }
            }
            return currentWord + jamo
        }

        // Case 2: Last char is standalone vowel (e.g. 'ㅗ' + 'ㅏ' -> 'ㅘ')
        if (isVowel(last)) {
            if (isVowel(jamo)) {
                COMPOUND_VOWEL[last to jamo]?.let { return prefix + it }
            }
            return currentWord + jamo
        }

        // Case 3: Last char is a composed Hangul syllable (0xAC00..0xD7A3)
        if (isSyllable(last)) {
            val (lIdx, vIdx, tIdx) = decomposeSyllable(last)
            if (isVowel(jamo)) {
                if (tIdx == 0) {
                    // Try compound vowel: 고 + ㅏ -> 과
                    val curVowel = JUNGSEONG[vIdx]
                    val combined = COMPOUND_VOWEL[curVowel to jamo]
                    if (combined != null) {
                        val newVIdx = JUNGSEONG.indexOf(combined)
                        return prefix + composeSyllable(lIdx, newVIdx, 0)
                    }
                    return currentWord + jamo
                } else {
                    // Syllable boundary split!
                    val curFinal = JONGSEONG[tIdx]
                    val splitPair = SPLIT_FINAL[curFinal]
                    val vNewIdx = JUNGSEONG.indexOf(jamo)
                    return if (splitPair != null) {
                        // Compound final split: 닭(ㄹ+ㄱ) + ㅏ -> 달가
                        val keepTIdx = JONGSEONG.indexOf(splitPair.first)
                        val moveLIdx = CHOSEONG.indexOf(splitPair.second)
                        prefix + composeSyllable(lIdx, vIdx, keepTIdx) + composeSyllable(moveLIdx, vNewIdx, 0)
                    } else {
                        // Single final moves to next syllable onset: 한 + ㅏ -> 하나
                        val moveLIdx = CHOSEONG.indexOf(curFinal)
                        if (moveLIdx >= 0) {
                            prefix + composeSyllable(lIdx, vIdx, 0) + composeSyllable(moveLIdx, vNewIdx, 0)
                        } else {
                            currentWord + jamo
                        }
                    }
                }
            } else {
                // Incoming consonant
                if (tIdx == 0) {
                    val newTIdx = JONGSEONG.indexOf(jamo)
                    return if (newTIdx > 0) {
                        prefix + composeSyllable(lIdx, vIdx, newTIdx)
                    } else {
                        currentWord + jamo
                    }
                } else {
                    // Try compound final: 달 + ㄱ -> 닭
                    val curFinal = JONGSEONG[tIdx]
                    val combinedFinal = COMPOUND_FINAL[curFinal to jamo]
                    if (combinedFinal != null) {
                        val newTIdx = JONGSEONG.indexOf(combinedFinal)
                        return prefix + composeSyllable(lIdx, vIdx, newTIdx)
                    }
                    return currentWord + jamo
                }
            }
        }

        return currentWord + jamo
    }

    /**
     * Authentic Korean Gboard Jamo-by-Jamo Backspace decomposition:
     * 닭 -> 달 -> 다 -> ㄷ -> ""
     * 과 -> 고 -> ㄱ -> ""
     */
    fun processBackspace(currentWord: String): String {
        if (currentWord.isEmpty()) return ""
        val last = currentWord.last()
        val prefix = currentWord.dropLast(1)
        if (!isSyllable(last)) {
            val splitV = SPLIT_VOWEL[last]
            return if (splitV != null) prefix + splitV.first else prefix
        }

        val (lIdx, vIdx, tIdx) = decomposeSyllable(last)
        return when {
            tIdx != 0 -> {
                val curFinal = JONGSEONG[tIdx]
                val splitPair = SPLIT_FINAL[curFinal]
                if (splitPair != null) {
                    prefix + composeSyllable(lIdx, vIdx, JONGSEONG.indexOf(splitPair.first))
                } else {
                    prefix + composeSyllable(lIdx, vIdx, 0)
                }
            }
            else -> {
                val curVowel = JUNGSEONG[vIdx]
                val splitV = SPLIT_VOWEL[curVowel]
                if (splitV != null) {
                    prefix + composeSyllable(lIdx, JUNGSEONG.indexOf(splitV.first), 0)
                } else {
                    prefix + CHOSEONG[lIdx]
                }
            }
        }
    }

    /**
     * Decomposes Hangul text into flat compatibility Jamo (splitting compound vowels & finals)
     * so prefix prediction matches mid-syllable input (e.g. "안녕ㅎ" matches "안녕하세요").
     */
    fun decomposeToJamo(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length * 3)
        for (i in 0 until text.length) {
            val c = text[i]
            if (isSyllable(c)) {
                val code = c.code - 0xAC00
                val t = code % 28
                val v = (code / 28) % 21
                val l = code / (28 * 21)
                sb.append(CHOSEONG[l])
                val vowel = JUNGSEONG[v]
                val splitV = SPLIT_VOWEL[vowel]
                if (splitV != null) {
                    sb.append(splitV.first).append(splitV.second)
                } else {
                    sb.append(vowel)
                }
                if (t != 0) {
                    val fin = JONGSEONG[t]
                    val splitF = SPLIT_FINAL[fin]
                    if (splitF != null) {
                        sb.append(splitF.first).append(splitF.second)
                    } else {
                        sb.append(fin)
                    }
                }
            } else {
                val splitV = SPLIT_VOWEL[c]
                if (splitV != null) {
                    sb.append(splitV.first).append(splitV.second)
                } else {
                    sb.append(c)
                }
            }
        }
        return sb.toString()
    }

    /**
     * Extracts leading Choseong consonant sequence for shorthand prediction
     * (e.g. "감사합니다" -> "ㄱㅅㅎㄴㄷ", enabling "ㄱㅅ" -> "감사합니다").
     */
    fun extractChoseong(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        for (i in 0 until text.length) {
            val c = text[i]
            when {
                isSyllable(c) -> sb.append(CHOSEONG[(c.code - 0xAC00) / (28 * 21)])
                isConsonant(c) -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun isAllChoseong(text: String): Boolean {
        if (text.length < 2) return false
        for (i in 0 until text.length) {
            if (!isConsonant(text[i])) return false
        }
        return true
    }
}

/**
 * Japanese Romaji -> Hiragana / Katakana Automaton (Hepburn + Kunrei-shiki).
 * Supports sokuon (kk/tt/pp/ss -> っ), n-before-consonant -> ん, nn/n' -> ん, small kana (x/l),
 * and Hiragana <-> Katakana conversion.
 */
object JapaneseRomajiEngine {

    private val romajiTable: Map<String, String> = mapOf(
        // 4-char & 3-char combinations
        "ltsu" to "っ", "xtu" to "っ", "xtsu" to "っ", "ltu" to "っ",
        "sha" to "しゃ", "shi" to "し", "shu" to "しゅ", "she" to "しぇ", "sho" to "しょ",
        "sya" to "しゃ", "syu" to "しゅ", "sye" to "しぇ", "syo" to "しょ",
        "cha" to "ちゃ", "chi" to "ち", "chu" to "ちゅ", "che" to "ちぇ", "cho" to "ちょ",
        "tya" to "ちゃ", "tyu" to "ちゅ", "tye" to "ちぇ", "tyo" to "ちょ",
        "cya" to "ちゃ", "cyu" to "ちゅ", "cye" to "ちぇ", "cyo" to "ちょ",
        "tsu" to "つ", "tsa" to "つぁ", "tsi" to "つぃ", "tse" to "つぇ", "tso" to "つぉ",
        "thi" to "てぃ", "thu" to "てゅ", "twu" to "とぅ",
        "dhi" to "でぃ", "dhu" to "でゅ", "dwu" to "どぅ",
        "dyi" to "ぢぃ", "dya" to "ぢゃ", "dyu" to "ぢゅ", "dyo" to "ぢょ",
        "wha" to "うぁ", "whi" to "うぃ", "whe" to "うぇ", "who" to "うぉ",
        "kwa" to "くぁ", "gwa" to "ぐぁ",
        "fya" to "ふゃ", "fyu" to "ふゅ", "fyo" to "ふょ",
        "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
        "gya" to "ぎゃ", "gyu" to "ぎゅ", "gyo" to "ぎょ",
        "nya" to "にゃ", "nyu" to "にゅ", "nyo" to "にょ",
        "hya" to "ひゃ", "hyu" to "ひゅ", "hyo" to "ひょ",
        "bya" to "びゃ", "byu" to "びゅ", "byo" to "びょ",
        "pya" to "ぴゃ", "pyu" to "ぴゅ", "pyo" to "ぴょ",
        "mya" to "みゃ", "myu" to "みゅ", "myo" to "みょ",
        "rya" to "りゃ", "ryu" to "りゅ", "ryo" to "りょ",
        "jya" to "じゃ", "jyu" to "じゅ", "jye" to "じぇ", "jyo" to "じょ",
        "zya" to "じゃ", "zyu" to "じゅ", "zye" to "じぇ", "zyo" to "じょ",
        "xya" to "ゃ", "xyu" to "ゅ", "xyo" to "ょ",
        "lya" to "ゃ", "lyu" to "ゅ", "lyo" to "ょ",
        "xwa" to "ゎ", "lwa" to "ゎ",
        // 2-char combinations (modern Hepburn / Mozc / Gboard standard)
        "nn" to "ん", "n'" to "ん", "xn" to "ん",
        "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
        "sa" to "さ", "si" to "し", "su" to "す", "se" to "せ", "so" to "そ",
        "ta" to "た", "ti" to "ち", "tu" to "つ", "te" to "て", "to" to "と",
        "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
        "ha" to "は", "hi" to "ひ", "hu" to "ふ", "fu" to "ふ", "he" to "へ", "ho" to "ほ",
        "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
        "ya" to "や", "yu" to "ゆ", "ye" to "いぇ", "yo" to "よ",
        "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
        "wa" to "わ", "wi" to "うぃ", "we" to "うぇ", "wo" to "を",
        "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
        "za" to "ざ", "zi" to "じ", "ji" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
        "ja" to "じゃ", "ju" to "じゅ", "je" to "じぇ", "jo" to "じょ",
        "da" to "だ", "di" to "ぢ", "du" to "づ", "de" to "で", "do" to "ど",
        "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
        "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
        "fa" to "ふぁ", "fi" to "ふぃ", "fe" to "ふぇ", "fo" to "ふぉ",
        "va" to "ゔぁ", "vi" to "ゔぃ", "vu" to "ゔ", "ve" to "ゔぇ", "vo" to "ゔぉ",
        "xa" to "ぁ", "xi" to "ぃ", "xu" to "ぅ", "xe" to "ぇ", "xo" to "ぉ",
        "la" to "ぁ", "li" to "ぃ", "lu" to "ぅ", "le" to "ぇ", "lo" to "ぉ",
        // 1-char vowels & punctuation
        "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お",
        "-" to "ー"
    )

    private val sokuonConsonants = setOf('k', 's', 't', 'p', 'c', 'g', 'z', 'd', 'b', 'h', 'f', 'm', 'r', 'w', 'j')
    private val commonParticles = setOf("は", "が", "を", "に", "で", "と", "へ", "の", "も", "や", "か", "ね", "よ", "わ", "から", "まで", "です", "ます", "した")

    fun toKatakana(hiragana: String): String {
        val sb = StringBuilder(hiragana.length)
        for (c in hiragana) {
            if (c.code in 0x3041..0x3096) {
                sb.append((c.code + 0x60).toChar())
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    fun processChar(currentWord: String, typedChar: Char, katakanaMode: Boolean = false): String {
        val lower = typedChar.lowercaseChar()
        val buf = currentWord + lower

        // Find trailing ASCII Latin tail inside buf
        var tailStart = buf.length
        while (tailStart > 0 && (buf[tailStart - 1] in 'a'..'z' || buf[tailStart - 1] == '\'' || buf[tailStart - 1] == '-')) {
            tailStart--
        }
        val prefix = buf.substring(0, tailStart)
        var tail = buf.substring(tailStart)
        val out = StringBuilder(prefix)

        var progressed = true
        while (progressed && tail.isNotEmpty()) {
            progressed = false

            // 1. Check n followed by consonant (not y, not vowel, not n, not ') -> ん
            if (tail.length >= 2 && tail[0] == 'n' && tail[1] !in "aiueoyn'") {
                out.append(if (katakanaMode) "ン" else "ん")
                tail = tail.substring(1)
                progressed = true
                continue
            }

            // 1b. Traditional Hepburn m before b/p -> ん (e.g. tempura -> てんぷら, shimbun -> しんぶん)
            if (tail.length >= 2 && tail[0] == 'm' && (tail[1] == 'b' || tail[1] == 'p')) {
                out.append(if (katakanaMode) "ン" else "ん")
                tail = tail.substring(1)
                progressed = true
                continue
            }

            // 2. Check Hepburn tch -> っち (e.g. matcha -> まっちゃ, ketchap -> けっちゃぷ)
            if (tail.length >= 3 && tail[0] == 't' && tail[1] == 'c' && tail[2] == 'h') {
                out.append(if (katakanaMode) "ッ" else "っ")
                tail = tail.substring(1)
                progressed = true
                continue
            }

            // 2b. Check double consonant sokuon (kk, tt, pp, ss, cc...) -> っ + consonant
            if (tail.length >= 2 && tail[0] == tail[1] && tail[0] in sokuonConsonants) {
                out.append(if (katakanaMode) "ッ" else "っ")
                tail = tail.substring(1)
                progressed = true
                continue
            }

            // 3. Longest-match Romaji table (4 down to 1)
            for (len in minOf(4, tail.length) downTo 1) {
                val key = tail.substring(0, len)
                val kana = romajiTable[key]
                if (kana != null) {
                    out.append(if (katakanaMode) toKatakana(kana) else kana)
                    tail = tail.substring(len)
                    progressed = true
                    break
                }
            }
        }
        out.append(tail)
        return out.toString()
    }

    fun flushTrailingN(word: String, katakanaMode: Boolean = false): String {
        return if (word.endsWith("n")) {
            word.dropLast(1) + if (katakanaMode) "ン" else "ん"
        } else {
            word
        }
    }

    /**
     * Converts current composing Hiragana/Katakana/Romaji into Kanji/Katakana candidates
     * using the 85k+ Google Mozc OSS CSR dictionary + bunsetsu longest-prefix splitting
     * (e.g. きょうは -> 今日は, にほんごを -> 日本語を).
     */
    fun getKanjiCandidates(composing: String, katakanaMode: Boolean = false, limit: Int = 5): List<String> {
        if (composing.isEmpty()) return emptyList()
        val flushed = flushTrailingN(composing, katakanaMode = false)
        // Normalize Katakana back to Hiragana for Mozc reading lookup
        val hiragana = buildString(flushed.length) {
            for (c in flushed) {
                if (c in '\u30A1'..'\u30F6') append((c.code - 0x60).toChar()) else append(c)
            }
        }
        val results = linkedSetOf<String>()
        val exactMatch = MultiLangLexiconStore.exactJapaneseTop(hiragana)
        MultiLangLexiconStore.lookupJapaneseKana(hiragana, limit = limit).forEach { results.add(it) }

        // Bunsetsu longest-prefix split when full reading has no exact dictionary entry
        if (exactMatch == null && hiragana.length >= 3) {
            segmentBunsetsu(hiragana)?.let { segmented ->
                if (segmented != hiragana) {
                    // Prioritize full bunsetsu conversion at the front if no exact whole-word match existed
                    val reordered = linkedSetOf<String>()
                    reordered.add(segmented)
                    reordered.addAll(results)
                    results.clear()
                    results.addAll(reordered)
                }
            }
        }

        if (hiragana.isNotEmpty()) {
            results.add(if (katakanaMode) toKatakana(hiragana) else hiragana)
            val altKana = if (katakanaMode) hiragana else toKatakana(hiragana)
            if (altKana != hiragana) results.add(altKana)
        }
        return results.take(limit)
    }

    private fun segmentBunsetsu(hiragana: String): String? {
        val sb = StringBuilder(hiragana.length)
        var pos = 0
        var convertedPieces = 0
        val n = hiragana.length
        while (pos < n) {
            // Try longest exact Mozc reading first (preferring multi-char content words over 1-char particles)
            var matchedLen = 0
            var matchedSurface: String? = null
            val maxLen = minOf(10, n - pos)
            for (len in maxLen downTo 2) {
                val sub = hiragana.substring(pos, pos + len)
                if (pos > 0 && sub in commonParticles && pos + len == n) {
                    matchedLen = len
                    matchedSurface = sub
                    break
                }
                val top = MultiLangLexiconStore.exactJapaneseTop(sub)
                if (top != null) {
                    matchedLen = len
                    matchedSurface = top
                    convertedPieces++
                    break
                }
            }
            if (matchedLen > 0 && matchedSurface != null) {
                sb.append(matchedSurface)
                pos += matchedLen
            } else {
                // Keep particle or unmatched kana as-is
                sb.append(hiragana[pos])
                pos++
            }
        }
        return if (convertedPieces > 0) sb.toString() else null
    }
}

/**
 * Chinese Pinyin -> Hanzi multi-syllable & single-syllable candidate engine.
 * Supports v -> ü (nv -> 女, lv -> 绿) and common conversational Chinese phrases.
 */
object ChinesePinyinEngine {

    private val phraseMap: Map<String, List<String>> = mapOf(
        "nihao" to listOf("你好", "您好", "你好吗"),
        "xiexie" to listOf("谢谢", "谢谢你"),
        "woaini" to listOf("我爱你"),
        "zhongguo" to listOf("中国"),
        "yuenan" to listOf("越南", "越南语"),
        "zaoshanghao" to listOf("早上好"),
        "wanshanghao" to listOf("晚上好"),
        "wanan" to listOf("晚安"),
        "duibuqi" to listOf("对不起"),
        "meiguanxi" to listOf("没关系"),
        "zaijian" to listOf("再见"),
        "henhao" to listOf("很好"),
        "kaixin" to listOf("开心"),
        "pengyou" to listOf("朋友"),
        "jiaren" to listOf("家人"),
        "gongzuo" to listOf("工作"),
        "xuexi" to listOf("学习"),
        "dianhua" to listOf("电话"),
        "shouji" to listOf("手机"),
        "jianpan" to listOf("键盘"),
        "jintian" to listOf("今天"),
        "mingtian" to listOf("明天"),
        "zuotian" to listOf("昨天"),
        "xianzai" to listOf("现在"),
        "keyi" to listOf("可以"),
        "meiyou" to listOf("没有"),
        "zhidao" to listOf("知道"),
        "xihuan" to listOf("喜欢"),
        "kuaile" to listOf("快乐"),
        "shenme" to listOf("什么"),
        "weishenme" to listOf("为什么"),
        "zenme" to listOf("怎么"),
        "duoshao" to listOf("多少"),
        "chifan" to listOf("吃饭"),
        "shuijiao" to listOf("睡觉"),
        "haode" to listOf("好的"),
        "meiwenti" to listOf("没问题"),
        "jiayou" to listOf("加油"),
        "gongxi" to listOf("恭喜")
    )

    private val syllableMap: Map<String, List<String>> = mapOf(
        "a" to listOf("啊", "阿", "爱"),
        "ai" to listOf("爱", "矮", "哎"),
        "an" to listOf("安", "按", "暗"),
        "ba" to listOf("吧", "把", "爸", "八"),
        "bai" to listOf("白", "百", "拜"),
        "ban" to listOf("班", "办", "半"),
        "bang" to listOf("帮", "棒", "榜"),
        "bao" to listOf("包", "报", "保", "宝"),
        "bei" to listOf("北", "被", "杯"),
        "ben" to listOf("本", "笨"),
        "bi" to listOf("比", "笔", "必"),
        "bian" to listOf("边", "变", "便"),
        "biao" to listOf("表", "标"),
        "bie" to listOf("别"),
        "bu" to listOf("不", "步", "部"),
        "cai" to listOf("菜", "才", "猜"),
        "can" to listOf("参", "餐"),
        "cha" to listOf("茶", "查", "差"),
        "chang" to listOf("长", "常", "场", "唱"),
        "che" to listOf("车", "撤"),
        "cheng" to listOf("成", "城", "程"),
        "chi" to listOf("吃", "迟", "尺"),
        "chu" to listOf("出", "初", "除"),
        "chuan" to listOf("穿", "船", "传"),
        "chun" to listOf("春"),
        "ci" to listOf("次", "词", "此"),
        "cong" to listOf("从", "聪"),
        "cuo" to listOf("错"),
        "da" to listOf("大", "打", "答"),
        "dai" to listOf("带", "代", "待"),
        "dan" to listOf("但", "单", "蛋"),
        "dang" to listOf("当", "党"),
        "dao" to listOf("到", "道", "倒"),
        "de" to listOf("的", "得", "地"),
        "deng" to listOf("等", "灯"),
        "di" to listOf("第", "地", "低", "弟"),
        "dian" to listOf("点", "电", "店"),
        "diao" to listOf("掉", "调"),
        "ding" to listOf("定", "订", "顶"),
        "dong" to listOf("东", "懂", "冬", "动"),
        "dou" to listOf("都", "豆"),
        "du" to listOf("读", "度", "都"),
        "duan" to listOf("短", "段"),
        "dui" to listOf("对", "队"),
        "duo" to listOf("多", "朵"),
        "e" to listOf("饿", "额"),
        "er" to listOf("二", "儿", "而"),
        "fa" to listOf("发", "法"),
        "fan" to listOf("饭", "反", "翻"),
        "fang" to listOf("方", "放", "房"),
        "fei" to listOf("飞", "非", "费"),
        "fen" to listOf("分", "份", "粉"),
        "feng" to listOf("风", "封", "丰"),
        "fu" to listOf("服", "付", "父", "福"),
        "gai" to listOf("该", "改"),
        "gan" to listOf("感", "干", "敢"),
        "gang" to listOf("刚", "港"),
        "gao" to listOf("高", "告"),
        "ge" to listOf("个", "哥", "歌", "给"),
        "gei" to listOf("给"),
        "gen" to listOf("跟", "根"),
        "geng" to listOf("更"),
        "gong" to listOf("工", "公", "共", "功"),
        "gou" to listOf("够", "狗", "购"),
        "gu" to listOf("故", "古", "顾"),
        "gua" to listOf("瓜", "挂"),
        "guan" to listOf("关", "管", "馆"),
        "guang" to listOf("光", "广", "逛"),
        "gui" to listOf("贵", "归", "规"),
        "guo" to listOf("国", "过", "果"),
        "hai" to listOf("还", "海", "孩"),
        "han" to listOf("汉", "寒", "喊"),
        "hao" to listOf("好", "号", "豪"),
        "he" to listOf("和", "喝", "合", "河"),
        "hei" to listOf("黑"),
        "hen" to listOf("很", "恨"),
        "hong" to listOf("红", "宏"),
        "hou" to listOf("后", "候"),
        "hu" to listOf("湖", "护", "互"),
        "hua" to listOf("花", "话", "画", "华"),
        "huai" to listOf("坏", "怀"),
        "huan" to listOf("欢", "换", "还"),
        "huang" to listOf("黄", "皇"),
        "hui" to listOf("会", "回", "灰"),
        "huo" to listOf("火", "或", "活"),
        "ji" to listOf("几", "机", "记", "级", "极"),
        "jia" to listOf("家", "加", "假", "价"),
        "jian" to listOf("见", "间", "件", "简", "键"),
        "jiang" to listOf("讲", "江", "将"),
        "jiao" to listOf("叫", "教", "交", "觉"),
        "jie" to listOf("姐", "接", "节", "解"),
        "jin" to listOf("今", "进", "近", "金"),
        "jing" to listOf("经", "京", "精", "静"),
        "jiu" to listOf("就", "九", "久", "酒"),
        "ju" to listOf("句", "具", "居"),
        "jue" to listOf("觉", "决"),
        "kai" to listOf("开", "凯"),
        "kan" to listOf("看", "砍"),
        "kao" to listOf("考", "靠"),
        "ke" to listOf("可", "课", "客", "科"),
        "kong" to listOf("空", "控"),
        "kou" to listOf("口", "扣"),
        "ku" to listOf("哭", "苦", "酷"),
        "kuai" to listOf("快", "块"),
        "lai" to listOf("来", "赖"),
        "lan" to listOf("蓝", "懒", "兰"),
        "lao" to listOf("老", "劳"),
        "le" to listOf("了", "乐"),
        "lei" to listOf("累", "类", "雷"),
        "leng" to listOf("冷"),
        "li" to listOf("里", "离", "力", "礼", "理"),
        "lian" to listOf("连", "脸", "练", "联"),
        "liang" to listOf("两", "亮", "凉"),
        "liao" to listOf("聊", "了", "料"),
        "lin" to listOf("林", "临"),
        "ling" to listOf("零", "灵", "领"),
        "liu" to listOf("六", "流", "留"),
        "long" to listOf("龙"),
        "lou" to listOf("楼"),
        "lu" to listOf("路", "录", "陆"),
        "lv" to listOf("绿", "旅", "律"),
        "ma" to listOf("吗", "妈", "马", "麻"),
        "mai" to listOf("买", "卖", "麦"),
        "man" to listOf("慢", "满", "漫"),
        "mang" to listOf("忙", "盲"),
        "mao" to listOf("猫", "毛", "帽"),
        "mei" to listOf("没", "美", "每", "妹"),
        "men" to listOf("们", "门"),
        "mi" to listOf("米", "密", "迷"),
        "mian" to listOf("面", "免", "眠"),
        "ming" to listOf("明", "名", "命"),
        "mu" to listOf("母", "目", "木"),
        "na" to listOf("那", "哪", "拿", "呐"),
        "nan" to listOf("南", "男", "难"),
        "ne" to listOf("呢"),
        "nei" to listOf("内"),
        "neng" to listOf("能"),
        "ni" to listOf("你", "呢", "尼", "拟"),
        "nian" to listOf("年", "念"),
        "nin" to listOf("您"),
        "niu" to listOf("牛"),
        "nv" to listOf("女", "暖"),
        "pa" to listOf("怕", "爬"),
        "pai" to listOf("拍", "排", "派"),
        "pan" to listOf("盘", "判"),
        "pang" to listOf("旁", "胖"),
        "pao" to listOf("跑", "泡"),
        "pei" to listOf("陪", "配"),
        "peng" to listOf("朋", "碰"),
        "pi" to listOf("皮", "批", "啤"),
        "pian" to listOf("片", "便", "骗"),
        "piao" to listOf("票", "漂"),
        "pin" to listOf("品", "拼"),
        "ping" to listOf("平", "苹", "瓶", "评"),
        "pu" to listOf("普", "铺"),
        "qi" to listOf("起", "七", "气", "期", "奇"),
        "qian" to listOf("前", "钱", "千", "签"),
        "qiang" to listOf("强", "墙", "抢"),
        "qiao" to listOf("桥", "巧", "敲"),
        "qie" to listOf("切", "且"),
        "qin" to listOf("亲", "琴", "勤"),
        "qing" to listOf("请", "青", "清", "情", "晴"),
        "qiu" to listOf("球", "秋", "求"),
        "qu" to listOf("去", "区", "取", "趣"),
        "quan" to listOf("全", "权", "圈"),
        "que" to listOf("确", "缺", "却"),
        "ran" to listOf("然", "染"),
        "rang" to listOf("让"),
        "re" to listOf("热"),
        "ren" to listOf("人", "认", "任", "忍"),
        "ri" to listOf("日"),
        "rong" to listOf("容", "荣", "融"),
        "rou" to listOf("肉", "柔"),
        "ru" to listOf("如", "入", "乳"),
        "ruan" to listOf("软"),
        "san" to listOf("三", "散", "伞"),
        "sao" to listOf("扫", "嫂"),
        "se" to listOf("色"),
        "shan" to listOf("山", "善", "闪"),
        "shang" to listOf("上", "商", "伤", "赏"),
        "shao" to listOf("少", "烧", "绍"),
        "she" to listOf("社", "设", "射", "舌"),
        "shei" to listOf("谁"),
        "shen" to listOf("什", "身", "深", "神"),
        "sheng" to listOf("生", "声", "省", "胜"),
        "shi" to listOf("是", "时", "十", "事", "实", "师"),
        "shou" to listOf("手", "收", "受", "首", "瘦"),
        "shu" to listOf("书", "数", "树", "舒", "输"),
        "shui" to listOf("水", "睡", "谁"),
        "shuo" to listOf("说"),
        "si" to listOf("四", "思", "死", "司"),
        "song" to listOf("送", "松"),
        "su" to listOf("速", "素", "诉"),
        "suan" to listOf("算", "酸"),
        "sui" to listOf("岁", "虽", "随", "碎"),
        "sun" to listOf("孙", "损"),
        "suo" to listOf("所", "锁", "缩"),
        "ta" to listOf("他", "她", "它", "塔"),
        "tai" to listOf("太", "台", "态"),
        "tan" to listOf("谈", "探", "弹"),
        "tang" to listOf("糖", "汤", "堂", "躺"),
        "tao" to listOf("套", "讨", "逃", "桃"),
        "te" to listOf("特"),
        "teng" to listOf("疼", "腾"),
        "ti" to listOf("提", "题", "体", "替"),
        "tian" to listOf("天", "甜", "田", "添"),
        "tiao" to listOf("条", "跳", "调"),
        "tie" to listOf("铁", "贴"),
        "ting" to listOf("听", "停", "挺", "厅"),
        "tong" to listOf("同", "通", "痛", "统"),
        "tou" to listOf("头", "投", "透"),
        "tu" to listOf("图", "土", "突", "吐"),
        "tuan" to listOf("团"),
        "tui" to listOf("推", "退", "腿"),
        "wai" to listOf("外"),
        "wan" to listOf("晚", "玩", "完", "万", "碗"),
        "wang" to listOf("王", "网", "望", "忘", "往"),
        "wei" to listOf("为", "位", "未", "味", "微", "伟"),
        "wen" to listOf("问", "文", "温", "闻"),
        "wo" to listOf("我", "握", "卧"),
        "wu" to listOf("五", "无", "物", "午", "屋", "舞"),
        "xi" to listOf("喜", "西", "系", "习", "洗", "细"),
        "xia" to listOf("下", "夏", "吓"),
        "xian" to listOf("先", "现", "线", "显", "鲜"),
        "xiang" to listOf("想", "向", "像", "香", "响", "相"),
        "xiao" to listOf("小", "笑", "校", "效", "消"),
        "xie" to listOf("谢", "写", "些", "鞋"),
        "xin" to listOf("新", "心", "信", "辛"),
        "xing" to listOf("行", "星", "兴", "姓", "性", "醒"),
        "xiong" to listOf("兄", "熊", "胸"),
        "xiu" to listOf("休", "修", "秀"),
        "xu" to listOf("需", "许", "续", "序"),
        "xuan" to listOf("选", "宣"),
        "xue" to listOf("学", "雪", "血"),
        "ya" to listOf("呀", "压", "牙", "鸭"),
        "yan" to listOf("眼", "言", "颜", "研", "演", "烟"),
        "yang" to listOf("样", "阳", "养", "洋", "羊"),
        "yao" to listOf("要", "药", "邀", "摇"),
        "ye" to listOf("也", "夜", "业", "叶", "爷"),
        "yi" to listOf("一", "以", "已", "意", "医", "衣", "易"),
        "yin" to listOf("因", "音", "银", "引", "印"),
        "ying" to listOf("应", "英", "影", "迎", "赢"),
        "yong" to listOf("用", "永", "勇", "泳"),
        "you" to listOf("有", "又", "友", "右", "游", "油", "优"),
        "yu" to listOf("与", "于", "雨", "鱼", "语", "遇", "玉"),
        "yuan" to listOf("元", "远", "院", "愿", "圆", "原"),
        "yue" to listOf("月", "越", "约", "乐"),
        "yun" to listOf("云", "运", "允"),
        "za" to listOf("杂", "砸"),
        "zai" to listOf("在", "再", "载"),
        "zan" to listOf("赞", "咱", "暂"),
        "zao" to listOf("早", "造", "糟"),
        "ze" to listOf("责", "则", "择"),
        "zen" to listOf("怎"),
        "zeng" to listOf("增", "曾"),
        "zha" to listOf("炸", "扎", "查"),
        "zhan" to listOf("站", "战", "展", "占"),
        "zhang" to listOf("张", "长", "章", "涨", "掌"),
        "zhao" to listOf("找", "照", "着", "招"),
        "zhe" to listOf("这", "着", "者", "折"),
        "zhen" to listOf("真", "针", "阵", "珍"),
        "zheng" to listOf("正", "整", "证", "政", "争"),
        "zhi" to listOf("只", "知", "之", "直", "指", "纸", "值"),
        "zhong" to listOf("中", "重", "种", "终", "钟"),
        "zhou" to listOf("周", "州", "舟"),
        "zhu" to listOf("主", "住", "祝", "助", "注", "猪"),
        "zhuan" to listOf("转", "专", "赚"),
        "zhuang" to listOf("装", "状", "撞"),
        "zhui" to listOf("追"),
        "zhun" to listOf("准"),
        "zhuo" to listOf("桌", "捉"),
        "zi" to listOf("字", "自", "子", "资", "紫"),
        "zong" to listOf("总", "宗", "综"),
        "zou" to listOf("走"),
        "zu" to listOf("组", "足", "租", "族"),
        "zui" to listOf("最", "嘴", "醉"),
        "zun" to listOf("尊"),
        "zuo" to listOf("做", "作", "坐", "左", "昨", "座")
    )

    // Jianpin (简拼 / initial-letter shorthand) for rapid Chinese chat input
    private val jianpinMap: Map<String, List<String>> = mapOf(
        "nh" to listOf("你好", "您好"),
        "nhm" to listOf("你好吗"),
        "zg" to listOf("中国", "这个"),
        "zw" to listOf("中文", "中午"),
        "xx" to listOf("谢谢", "学习", "消息"),
        "xxn" to listOf("谢谢你"),
        "wsm" to listOf("为什么"),
        "bzd" to listOf("不知道"),
        "mgx" to listOf("没关系"),
        "dbq" to listOf("对不起"),
        "zj" to listOf("再见", "最近", "自己"),
        "yn" to listOf("越南"),
        "jt" to listOf("今天"),
        "mt" to listOf("明天"),
        "zt" to listOf("昨天"),
        "xz" to listOf("现在", "选择"),
        "ky" to listOf("可以"),
        "my" to listOf("没有"),
        "xh" to listOf("喜欢"),
        "sm" to listOf("什么"),
        "zm" to listOf("怎么"),
        "zml" to listOf("怎么了"),
        "ds" to listOf("多少", "但是"),
        "hd" to listOf("好的", "很多"),
        "mwt" to listOf("没问题"),
        "jy" to listOf("加油"),
        "py" to listOf("朋友", "拼音"),
        "gz" to listOf("工作"),
        "srkl" to listOf("生日快乐"),
        "xnkl" to listOf("新年快乐"),
        "zsh" to listOf("早上好"),
        "wsh" to listOf("晚上好"),
        "hh" to listOf("很好", "哈哈"),
        "kx" to listOf("开心"),
        "bkq" to listOf("不客气"),
        "bhys" to listOf("不好意思"),
        "gx" to listOf("恭喜", "感谢"),
        "dh" to listOf("电话"),
        "sj" to listOf("手机", "时间", "睡觉"),
        "jp" to listOf("键盘"),
        "cf" to listOf("吃饭"),
        "wan" to listOf("晚安", "晚", "玩", "完")
    )

    private val apostrophePhrases: Map<String, List<String>> = mapOf(
        "xi'an" to listOf("西安", "喜安"),
        "fan'gan" to listOf("反感"),
        "tian'anmen" to listOf("天安门"),
        "chang'an" to listOf("长安"),
        "hai'an" to listOf("海岸"),
        "ping'an" to listOf("平安"),
        "wan'an" to listOf("晚安"),
        "jin'an" to listOf("金安"),
        "ji'nan" to listOf("济南"),
        "dang'an" to listOf("档案"),
        "fang'an" to listOf("方案"),
        "ming'e" to listOf("名额"),
        "chao'e" to listOf("超额"),
        "qi'e" to listOf("企鹅"),
        "pi'ao" to listOf("皮袄")
    )

    /**
     * Returns Hanzi candidates for single-syllable, apostrophe-separated (xi'an -> 西安),
     * Jianpin initial shorthand (nh -> 你好, wsm -> 为什么), and DP multi-syllable Pinyin input
     * (woxihuanni -> 我喜欢你).
     */
    fun getCandidates(pinyinRaw: String): List<String> {
        val trimmed = pinyinRaw.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return emptyList()
        val hasApostrophe = trimmed.indexOf('\'') >= 0
        val results = linkedSetOf<String>()

        if (hasApostrophe) {
            val normalizedSep = buildString(trimmed.length) {
                for (c in trimmed) {
                    if (c in 'a'..'z' || c == '\'') append(c)
                }
            }.trim('\'')
            if (normalizedSep.isEmpty()) return emptyList()
            apostrophePhrases[normalizedSep]?.forEach { results.add(it) }
            val parts = normalizedSep.split('\'').filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                val combined = StringBuilder()
                var ok = true
                for (part in parts) {
                    val piece = phraseMap[part]?.firstOrNull()
                        ?: MultiLangLexiconStore.exactChineseTop(part)
                        ?: syllableMap[part]?.firstOrNull()
                        ?: segmentToHanziDp(part)
                    if (piece != null) {
                        combined.append(piece)
                    } else {
                        ok = false
                        break
                    }
                }
                if (ok && combined.isNotEmpty()) {
                    results.add(combined.toString())
                }
            }
            val joined = parts.joinToString("")
            if (results.size < 6 && joined.isNotEmpty()) {
                MultiLangLexiconStore.lookupChinesePinyin(joined, limit = 6 - results.size).forEach { results.add(it) }
            }
            return results.take(6)
        }

        val clean = buildString(trimmed.length) {
            for (c in trimmed) if (c in 'a'..'z') append(c)
        }
        if (clean.isEmpty()) return emptyList()

        // 1. High-priority curated everyday phrases (0ms instant)
        phraseMap[clean]?.forEach { results.add(it) }

        // 1b. Jianpin initial shorthand (nh -> 你好, zg -> 中国, wsm -> 为什么, bzd -> 不知道)
        jianpinMap[clean]?.forEach { results.add(it) }

        // 2. 80k+ CC-CEDICT CSR index exact match first
        val exactCedict = MultiLangLexiconStore.exactChineseAll(clean, limit = 6)
        exactCedict.forEach { results.add(it) }

        // 3. DP multi-syllable segmentation for full sentences/clauses (woxihuanni -> 我喜欢你)
        // Always attempt when no exact full-length match exists and length >= 4
        if (exactCedict.isEmpty() && phraseMap[clean] == null && clean.length >= 4) {
            segmentToHanziDp(clean)?.let { segmented ->
                results.add(segmented)
            }
        }

        // 4. CC-CEDICT prefix matches
        if (results.size < 6) {
            MultiLangLexiconStore.lookupChinesePinyin(clean, limit = 6).forEach { results.add(it) }
        }

        // 5. Curated prefix phrase matches
        if (results.size < 5) {
            var added = 0
            for ((k, v) in phraseMap) {
                if (k.startsWith(clean) && k != clean) {
                    v.firstOrNull()?.let { results.add(it) }
                    if (++added >= 3) break
                }
            }
        }

        // 6. Exact single syllable match (e.g. "nv" -> "女")
        if (results.size < 6) {
            syllableMap[clean]?.forEach { results.add(it) }
        }

        // 7. DP segmentation fallback for 3-char combos when still sparse
        if (results.size < 2 && clean.length >= 3) {
            segmentToHanziDp(clean)?.let { results.add(it) }
        }

        // 8. Prefix single-syllable fallback
        if (results.size < 4) {
            var added = 0
            for ((k, v) in syllableMap) {
                if (k.startsWith(clean)) {
                    v.firstOrNull()?.let { results.add(it) }
                    if (++added >= 4) break
                }
            }
        }

        return results.take(6)
    }

    /**
     * Dynamic-programming multi-syllable Pinyin -> Hanzi decoder.
     * Minimizes piece count and strongly rewards multi-syllable dictionary phrases
     * (so "woxihuanni" prefers "我"+"喜欢"+"你" over bad greedy splits).
     */
    private fun segmentToHanziDp(input: String): String? {
        val n = input.length
        if (n < 2 || n > 48) return null
        val bestScore = IntArray(n + 1) { Int.MIN_VALUE / 4 }
        val prevIdx = IntArray(n + 1) { -1 }
        val pieceText = arrayOfNulls<String>(n + 1)
        bestScore[0] = 0

        for (i in 0 until n) {
            val base = bestScore[i]
            if (base <= Int.MIN_VALUE / 8) continue
            val maxLen = minOf(12, n - i)
            for (len in 1..maxLen) {
                val sub = input.substring(i, i + len)
                var hanzi: String? = null
                var bonus = 0
                val phr = phraseMap[sub]?.firstOrNull()
                if (phr != null) {
                    hanzi = phr
                    bonus = len * 20 + 30
                } else {
                    val cedict = MultiLangLexiconStore.exactChineseTop(sub)
                    if (cedict != null) {
                        hanzi = cedict
                        // Multi-char Hanzi words score strongly above concatenating 1-char syllables
                        bonus = len * 15 + if (cedict.length >= 2) 25 else 5
                    } else if (len <= 6) {
                        val syl = syllableMap[sub]?.firstOrNull()
                        if (syl != null) {
                            hanzi = syl
                            bonus = len * 10
                        }
                    }
                }
                if (hanzi != null) {
                    // Penalize each segment slightly so fewer, longer words win
                    val candidateScore = base + bonus - 8
                    val next = i + len
                    if (candidateScore > bestScore[next]) {
                        bestScore[next] = candidateScore
                        prevIdx[next] = i
                        pieceText[next] = hanzi
                    }
                }
            }
        }

        if (prevIdx[n] < 0) return null
        val pieces = ArrayList<String>(8)
        var cur = n
        while (cur > 0) {
            val p = pieceText[cur] ?: return null
            pieces.add(p)
            cur = prevIdx[cur]
        }
        if (pieces.size < 2) return null
        val sb = StringBuilder(n)
        for (idx in pieces.lastIndex downTo 0) {
            sb.append(pieces[idx])
        }
        return sb.toString()
    }
}

/**
 * Thai WTT 2.0 combining-mark stacking guard and unspaced suffix helper.
 * Prevents invalid floating tone marks or double above/below vowel collisions
 * (replaces same-class combining mark in place, matching Gboard Thai behavior).
 */
object ThaiInputEngine {

    private enum class ThaiClass { BASE, ABOVE_VOWEL, BELOW_VOWEL, TONE, OTHER }

    private fun classify(c: Char): ThaiClass = when (c.code) {
        in 0x0E01..0x0E2E -> ThaiClass.BASE
        0x0E31, 0x0E34, 0x0E35, 0x0E36, 0x0E37, 0x0E47, 0x0E4C, 0x0E4D, 0x0E4E -> ThaiClass.ABOVE_VOWEL
        0x0E38, 0x0E39, 0x0E3A -> ThaiClass.BELOW_VOWEL
        0x0E48, 0x0E49, 0x0E4A, 0x0E4B -> ThaiClass.TONE
        else -> ThaiClass.OTHER
    }

    /**
     * Applies a Thai character to [currentWord] with WTT 2.0 tone & combining-vowel guard:
     * - Tone or combining vowel without a preceding base consonant is rejected.
     * - Typing a second tone mark replaces the previous tone mark cleanly instead of stacking.
     * - Typing a second above/below vowel replaces the previous same-plane vowel instead of stacking.
     */
    fun processChar(currentWord: String, ch: Char): String {
        val incoming = classify(ch)
        if (incoming == ThaiClass.BASE || incoming == ThaiClass.OTHER) {
            return currentWord + ch
        }
        if (currentWord.isEmpty()) return currentWord

        val last = currentWord.last()
        val lastClass = classify(last)

        // Same combining plane back-to-back -> replace previous mark cleanly
        if (incoming == lastClass) {
            return currentWord.dropLast(1) + ch
        }

        // Prevent tone mark directly after non-Thai/space/standalone vowel (must follow a consonant cluster)
        var hasConsonantInCluster = false
        var i = currentWord.lastIndex
        while (i >= 0) {
            when (classify(currentWord[i])) {
                ThaiClass.BASE -> {
                    hasConsonantInCluster = true
                    break
                }
                ThaiClass.ABOVE_VOWEL, ThaiClass.BELOW_VOWEL, ThaiClass.TONE -> i--
                ThaiClass.OTHER -> break
            }
        }
        if (!hasConsonantInCluster) return currentWord

        // Do not place an above/below vowel after a tone mark; reorder before tone cleanly if safe
        if ((incoming == ThaiClass.ABOVE_VOWEL || incoming == ThaiClass.BELOW_VOWEL) && lastClass == ThaiClass.TONE) {
            val beforeTone = currentWord.dropLast(1)
            val beforeToneLast = beforeTone.lastOrNull()
            return if (beforeToneLast != null && classify(beforeToneLast) == incoming) {
                beforeTone.dropLast(1) + ch + last
            } else {
                beforeTone + ch + last
            }
        }

        return currentWord + ch
    }
}

