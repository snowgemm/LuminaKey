package com.example.engine

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.TextShortcut

/**
 * Pure-Kotlin high-speed Vietnamese Telex & VNI input processor with smart tone placement,
 * undo-on-repeat, local shortcut expansion, local autocorrect, and bilingual next-word predictions.
 */
object VietnameseInputEngine {

    private enum class Tone(val index: Int) {
        NONE(0),
        ACUTE(1),    // sắc (s / 1)
        GRAVE(2),    // huyền (f / 2)
        HOOK(3),     // hỏi (r / 3)
        TILDE(4),    // ngã (x / 4)
        DOT(5)       // nặng (j / 5)
    }

    private val vowelTable: Map<Char, String> = mapOf(
        'a' to "aáàảãạ",
        'ă' to "ăắằẳẵặ",
        'â' to "âấầẩẫậ",
        'e' to "eéèẻẽẹ",
        'ê' to "êếềểễệ",
        'i' to "iíìỉĩị",
        'o' to "oóòỏõọ",
        'ô' to "ôốồổỗộ",
        'ơ' to "ơớờởỡợ",
        'u' to "uúùủũụ",
        'ư' to "ưứừửữự",
        'y' to "yýỳỷỹỵ"
    )

    private val charToBaseAndTone: Map<Char, Pair<Char, Tone>> = buildMap {
        vowelTable.forEach { (base, forms) ->
            forms.forEachIndexed { idx, ch ->
                val tone = Tone.entries[idx]
                put(ch, base to tone)
                put(ch.uppercaseChar(), base to tone)
            }
        }
    }

    private fun composeVowel(base: Char, tone: Tone, upper: Boolean): Char {
        val forms = vowelTable[base.lowercaseChar()] ?: return if (upper) base.uppercaseChar() else base
        val result = forms[tone.index]
        return if (upper) result.uppercaseChar() else result
    }

    private fun isVowel(c: Char): Boolean = charToBaseAndTone.containsKey(c)

    private fun baseOf(c: Char): Char = charToBaseAndTone[c]?.first ?: c.lowercaseChar()

    private fun toneOf(c: Char): Tone = charToBaseAndTone[c]?.second ?: Tone.NONE

    /**
     * Processes a single typed character appended to the currently composing word.
     * Returns the transformed word.
     */
    fun processChar(
        currentWord: String,
        typedChar: Char,
        mode: InputMethodMode,
        languageMode: LanguageMode
    ): String {
        if (languageMode == LanguageMode.EN) {
            return currentWord + typedChar
        }
        if (currentWord.isEmpty()) {
            return if (mode == InputMethodMode.TELEX && (typedChar == 'w' || typedChar == 'W')) {
                if (typedChar.isUpperCase()) "Ư" else "ư"
            } else {
                typedChar.toString()
            }
        }

        val lower = typedChar.lowercaseChar()
        return when (mode) {
            InputMethodMode.TELEX -> processTelex(currentWord, typedChar, lower)
            InputMethodMode.VNI -> processVni(currentWord, typedChar, lower)
        }
    }

    private fun processTelex(word: String, rawChar: Char, lower: Char): String {
        // Tone marks: s, f, r, x, j, z (remove)
        val telexTone = when (lower) {
            's' -> Tone.ACUTE
            'f' -> Tone.GRAVE
            'r' -> Tone.HOOK
            'x' -> Tone.TILDE
            'j' -> Tone.DOT
            'z' -> Tone.NONE
            else -> null
        }
        if (telexTone != null) {
            val applied = applyTone(word, telexTone, rawChar, isRemoveKey = (lower == 'z'))
            if (applied != null) return applied
            return word + rawChar
        }

        // Consonants & circumflex/breve/horn
        return when (lower) {
            'd' -> toggleD(word, rawChar)
            'a' -> toggleCircumflex(word, 'a', 'â', rawChar)
            'e' -> toggleCircumflex(word, 'e', 'ê', rawChar)
            'o' -> toggleCircumflex(word, 'o', 'ô', rawChar)
            'w' -> applyTelexW(word, rawChar)
            else -> {
                val appended = word + rawChar
                rebalanceTone(appended)
            }
        }
    }

    private fun processVni(word: String, rawChar: Char, lower: Char): String {
        val vniTone = when (lower) {
            '1' -> Tone.ACUTE
            '2' -> Tone.GRAVE
            '3' -> Tone.HOOK
            '4' -> Tone.TILDE
            '5' -> Tone.DOT
            '0' -> Tone.NONE
            else -> null
        }
        if (vniTone != null) {
            val applied = applyTone(word, vniTone, rawChar, isRemoveKey = (lower == '0'))
            if (applied != null) return applied
            return word + rawChar
        }

        return when (lower) {
            '9' -> toggleD(word, rawChar)
            '6' -> toggleAnyCircumflex(word, rawChar)
            '7' -> toggleHorn(word, rawChar)
            '8' -> toggleBreve(word, rawChar)
            else -> {
                val appended = word + rawChar
                rebalanceTone(appended)
            }
        }
    }

    private fun toggleD(word: String, rawChar: Char): String {
        val chars = word.toCharArray()
        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (c == 'd' || c == 'D') {
                chars[i] = if (c.isUpperCase()) 'Đ' else 'đ'
                return String(chars)
            }
            if (c == 'đ' || c == 'Đ') {
                // Undo đ -> d + rawChar
                chars[i] = if (c.isUpperCase()) 'D' else 'd'
                return String(chars) + rawChar
            }
        }
        return word + rawChar
    }

    private fun toggleCircumflex(word: String, plain: Char, target: Char, rawChar: Char): String {
        val chars = word.toCharArray()
        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            if (base == plain) {
                chars[i] = composeVowel(target, tone, upper)
                return rebalanceTone(String(chars))
            }
            if (base == target) {
                chars[i] = composeVowel(plain, tone, upper)
                return rebalanceTone(String(chars)) + rawChar
            }
        }
        return rebalanceTone(word + rawChar)
    }

    private fun toggleAnyCircumflex(word: String, rawChar: Char): String {
        val chars = word.toCharArray()
        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'a' -> 'â'
                'e' -> 'ê'
                'o' -> 'ô'
                'â' -> 'a'
                'ê' -> 'e'
                'ô' -> 'o'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base in setOf('â', 'ê', 'ô')
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars))
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    private fun toggleHorn(word: String, rawChar: Char): String {
        val chars = word.toCharArray()
        // Handle uo -> ươ pair first
        val uoIndex = findUoPair(chars)
        if (uoIndex != -1) {
            val uChar = chars[uoIndex]
            val oChar = chars[uoIndex + 1]
            val uBase = baseOf(uChar)
            val oBase = baseOf(oChar)
            if (uBase == 'u' || oBase == 'o') {
                chars[uoIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('ơ', toneOf(oChar), oChar.isUpperCase())
                return rebalanceTone(String(chars))
            } else if (uBase == 'ư' && oBase == 'ơ') {
                chars[uoIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('o', toneOf(oChar), oChar.isUpperCase())
                return rebalanceTone(String(chars)) + rawChar
            }
        }

        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'o' -> 'ơ'
                'u' -> 'ư'
                'ơ' -> 'o'
                'ư' -> 'u'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base == 'ơ' || base == 'ư'
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars))
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    private fun toggleBreve(word: String, rawChar: Char): String {
        val chars = word.toCharArray()
        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            if (base == 'a') {
                chars[i] = composeVowel('ă', tone, upper)
                return rebalanceTone(String(chars))
            }
            if (base == 'ă') {
                chars[i] = composeVowel('a', tone, upper)
                return rebalanceTone(String(chars)) + rawChar
            }
        }
        return word + rawChar
    }

    private fun applyTelexW(word: String, rawChar: Char): String {
        val chars = word.toCharArray()
        // Check uo -> ươ first
        val uoIndex = findUoPair(chars)
        if (uoIndex != -1) {
            val uChar = chars[uoIndex]
            val oChar = chars[uoIndex + 1]
            val uBase = baseOf(uChar)
            val oBase = baseOf(oChar)
            if (uBase == 'u' || oBase == 'o') {
                chars[uoIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('ơ', toneOf(oChar), oChar.isUpperCase())
                return rebalanceTone(String(chars))
            }
            if (uBase == 'ư' && oBase == 'ơ') {
                chars[uoIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('o', toneOf(oChar), oChar.isUpperCase())
                return rebalanceTone(String(chars)) + rawChar
            }
        }

        for (i in chars.indices.reversed()) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'a' -> 'ă'
                'o' -> 'ơ'
                'u' -> 'ư'
                'ă' -> 'a'
                'ơ' -> 'o'
                'ư' -> 'u'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base in setOf('ă', 'ơ', 'ư')
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars))
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    private fun findUoPair(chars: CharArray): Int {
        for (i in 0 until chars.size - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            if ((b1 == 'u' || b1 == 'ư') && (b2 == 'o' || b2 == 'ơ')) {
                return i
            }
        }
        return -1
    }

    private fun normalizeUhornO(word: String): String {
        val chars = word.toCharArray()
        var changed = false
        for (i in 0 until chars.size - 1) {
            if (baseOf(chars[i]) == 'ư' && baseOf(chars[i + 1]) == 'o') {
                // Upgrade ưo -> ươ whenever there is a trailing character or a tone on either vowel
                val hasTrailing = (i + 1) < chars.lastIndex
                val hasTone = toneOf(chars[i]) != Tone.NONE || toneOf(chars[i + 1]) != Tone.NONE
                if (hasTrailing || hasTone) {
                    chars[i + 1] = composeVowel('ơ', toneOf(chars[i + 1]), chars[i + 1].isUpperCase())
                    changed = true
                }
            }
        }
        return if (changed) String(chars) else word
    }

    private fun applyTone(
        word: String,
        targetTone: Tone,
        rawChar: Char,
        isRemoveKey: Boolean
    ): String? {
        val normalizedWord = normalizeUhornO(word)
        val vowelIndices = findToneEligibleVowelIndices(normalizedWord)
        if (vowelIndices.isEmpty()) return null

        val chars = normalizedWord.toCharArray()
        var existingTone = Tone.NONE
        for (idx in vowelIndices) {
            val t = toneOf(chars[idx])
            if (t != Tone.NONE) {
                existingTone = t
                chars[idx] = composeVowel(baseOf(chars[idx]), Tone.NONE, chars[idx].isUpperCase())
            }
        }

        if (isRemoveKey) {
            return if (existingTone == Tone.NONE) null else String(chars)
        }

        // Pressing same tone key twice removes tone and outputs the raw key (undo behavior)
        if (existingTone == targetTone) {
            return String(chars) + rawChar
        }

        val anchor = pickToneAnchorIndex(chars, vowelIndices)
        chars[anchor] = composeVowel(baseOf(chars[anchor]), targetTone, chars[anchor].isUpperCase())
        return String(chars)
    }

    private fun rebalanceTone(word: String): String {
        val normalizedWord = normalizeUhornO(word)
        val vowelIndices = findToneEligibleVowelIndices(normalizedWord)
        if (vowelIndices.isEmpty()) return normalizedWord
        val chars = normalizedWord.toCharArray()
        var currentTone = Tone.NONE
        var currentIdx = -1
        for (idx in vowelIndices) {
            val t = toneOf(chars[idx])
            if (t != Tone.NONE) {
                currentTone = t
                currentIdx = idx
                chars[idx] = composeVowel(baseOf(chars[idx]), Tone.NONE, chars[idx].isUpperCase())
            }
        }
        if (currentTone == Tone.NONE) return normalizedWord
        val targetIdx = pickToneAnchorIndex(chars, vowelIndices)
        if (targetIdx == currentIdx) return normalizedWord
        chars[targetIdx] = composeVowel(baseOf(chars[targetIdx]), currentTone, chars[targetIdx].isUpperCase())
        return String(chars)
    }

    private fun findToneEligibleVowelIndices(word: String): List<Int> {
        val indices = mutableListOf<Int>()
        for (i in word.indices) {
            if (!isVowel(word[i])) continue
            val lower = baseOf(word[i])
            // Skip 'u' in "qu..." when followed by another vowel
            if (lower == 'u' && i > 0 && word[i - 1].lowercaseChar() == 'q' &&
                i + 1 < word.length && isVowel(word[i + 1])
            ) {
                continue
            }
            // Skip 'i' in "gi..." when followed by another vowel
            if (lower == 'i' && i > 0 && word[i - 1].lowercaseChar() == 'g' &&
                i + 1 < word.length && isVowel(word[i + 1])
            ) {
                continue
            }
            indices.add(i)
        }
        return indices
    }

    private fun pickToneAnchorIndex(chars: CharArray, vowelIndices: List<Int>): Int {
        if (vowelIndices.size == 1) return vowelIndices[0]

        // Prefer modified vowels (ê, ô, ơ, ă, â, ư)
        val priorityBases = setOf('ê', 'ơ', 'ô', 'â', 'ă', 'ư')
        val modified = vowelIndices.filter { baseOf(chars[it]) in priorityBases }
        if (modified.size == 1) return modified[0]
        if (modified.size >= 2) return modified[1] // e.g., ươ -> place tone on ơ

        val hasTrailingConsonant = vowelIndices.last() < chars.lastIndex
        return when {
            vowelIndices.size >= 3 -> vowelIndices[1]
            hasTrailingConsonant -> vowelIndices[1]
            else -> {
                // Modern Vietnamese rule: oa, oe, uy -> tone on second vowel
                val pair = "${baseOf(chars[vowelIndices[0]])}${baseOf(chars[vowelIndices[1]])}"
                if (pair == "oa" || pair == "oe" || pair == "uy") vowelIndices[1] else vowelIndices[0]
            }
        }
    }

    /**
     * Checks whether the current composing word matches an enabled user shortcut (gõ tắt).
     */
    fun findMatchingShortcut(word: String, shortcuts: List<TextShortcut>): TextShortcut? {
        if (word.isBlank()) return null
        val normalized = word.trim().lowercase()
        return shortcuts.firstOrNull { it.enabled && it.trigger.trim().lowercase() == normalized }
    }

    /**
     * Quick local spell-correction map for frequent Vietnamese typing slips (zero latency, offline).
     */
    private val localAutocorrectMap: Map<String, String> = mapOf(
        "viet" to "Việt",
        "tieng" to "tiếng",
        "duoc" to "được",
        "khong" to "không",
        "nguoi" to "người",
        "cam" to "cảm",
        "chao" to "chào",
        "ban" to "bạn",
        "hom" to "hôm",
        "ngay" to "ngày",
        "nhieu" to "nhiều",
        "thong" to "thông",
        "minh" to "minh",
        "muot" to "mượt",
        "tien" to "tiện",
        "loi" to "lợi",
        "ung" to "ứng",
        "dung" to "dụng",
        "banphim" to "bàn phím",
        "teh" to "the",
        "recieve" to "receive",
        "definately" to "definitely"
    )

    fun suggestAutoCorrection(word: String, languageMode: LanguageMode): String? {
        if (word.length < 2) return null
        val lower = word.lowercase()
        val fixed = localAutocorrectMap[lower] ?: return null
        if (fixed.equals(word, ignoreCase = false)) return null
        if (languageMode == LanguageMode.EN && fixed.any { it.code > 127 }) return null
        return if (word.first().isUpperCase()) {
            fixed.replaceFirstChar { it.uppercaseChar() }
        } else {
            fixed
        }
    }

    private val vietnameseNextWords: Map<String, List<String>> = mapOf(
        "xin" to listOf("chào", "lỗi", "cảm ơn"),
        "chào" to listOf("bạn", "mọi người", "anh/chị"),
        "cảm" to listOf("ơn", "thấy", "giác"),
        "ơn" to listOf("bạn", "nhiều nhé", "rất nhiều"),
        "hôm" to listOf("nay", "qua", "kia"),
        "ngày" to listOf("mai", "hôm nay", "mới"),
        "bạn" to listOf("khỏe không", "có rảnh không", "nhé"),
        "không" to listOf("sao đâu", "có gì", "thể"),
        "được" to listOf("rồi", "không", "nhé"),
        "mình" to listOf("đang", "sẽ", "muốn"),
        "chúc" to listOf("bạn", "mừng", "ngủ ngon"),
        "bàn" to listOf("phím", "làm việc", "luận"),
        "tiếng" to listOf("Việt", "Anh", "nói"),
        "trân" to listOf("trọng,", "quý", "thành"),
        "hello" to listOf("everyone", "there", "friend"),
        "thank" to listOf("you", "you so much", "you!"),
        "good" to listOf("morning", "evening", "luck")
    )

    private val commonVietnameseWords: List<String> = listOf(
        "xin chào", "cảm ơn", "không", "được", "người", "tiếng Việt", "bàn phím",
        "thông minh", "hôm nay", "ngày mai", "mọi người", "chúc bạn", "trân trọng",
        "tuyệt vời", "nhanh chóng", "bảo mật", "tiện lợi", "hiện đại", "mượt mà",
        "gõ tắt", "chính tả", "ứng dụng", "kính lỏng", "tùy chỉnh", "đồng bộ",
        "hello", "thanks", "please", "meeting", "schedule", "awesome", "smart"
    )

    /**
     * Generates instant zero-latency local suggestions (shortcut match, prefix completions,
     * autocorrect, and next-word predictions).
     */
    fun getLocalSuggestions(
        fullText: String,
        composingWord: String,
        shortcuts: List<TextShortcut>,
        languageMode: LanguageMode,
        autoSpellCheck: Boolean
    ): List<String> {
        val results = linkedSetOf<String>()

        if (composingWord.isNotBlank()) {
            // 1. Exact shortcut match first
            findMatchingShortcut(composingWord, shortcuts)?.let {
                results.add(it.expansion)
            }
            // 2. Prefix shortcut matches
            val lowerComp = composingWord.lowercase()
            shortcuts
                .filter { it.enabled && it.trigger.lowercase().startsWith(lowerComp) }
                .take(2)
                .forEach { results.add(it.expansion) }

            // 3. Auto spell correction
            if (autoSpellCheck) {
                suggestAutoCorrection(composingWord, languageMode)?.let { results.add(it) }
            }

            // 4. Dictionary prefix completions
            commonVietnameseWords
                .filter { word ->
                    val match = word.lowercase().startsWith(lowerComp) &&
                        !word.equals(composingWord, ignoreCase = true)
                    if (languageMode == LanguageMode.EN) match && word.all { it.code < 128 }
                    else match
                }
                .take(4)
                .forEach { results.add(it) }
        } else {
            // Next-word prediction based on previous completed word
            val lastWord = fullText.trimEnd()
                .split(Regex("\\s+"))
                .lastOrNull()
                ?.trim('.', ',', '!', '?', ';', ':')
                ?.lowercase()
                .orEmpty()

            vietnameseNextWords[lastWord]?.forEach { results.add(it) }

            if (results.isEmpty()) {
                val defaults = when (languageMode) {
                    LanguageMode.EN -> listOf("Hello", "Thanks", "Please", "Great")
                    LanguageMode.VI -> listOf("Xin chào", "Cảm ơn", "Được rồi", "Hôm nay")
                    LanguageMode.VI_EN -> listOf("Xin chào", "Cảm ơn", "Hello", "Được nhé")
                }
                results.addAll(defaults)
            }
        }

        return results.take(5)
    }
}
