package com.example.engine

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.TextShortcut
import java.util.Locale

/**
 * Composing buffer pairing raw ASCII keystrokes with the live Vietnamese transformed syllable.
 * Enables real-time OpenKey/UniKey-grade English auto-restore without losing original casing.
 */
data class VietnameseCompositionState(
    val rawKeys: String = "",
    val displayText: String = "",
    val autoRestored: Boolean = false
)

/**
 * High-speed, OpenKey / UniKey / Gboard-grade Vietnamese Telex & VNI syllable input processor.
 *
 * Key guarantees:
 * - Full C1–V–C2 Vietnamese syllable structure & spelling validation
 * - Exact handling of ua+w -> ưa (chưa, mưa, sữa, cửa, giữa), qu+a+w -> quă (quăn), closed ua+C+w -> uă (khuắt)
 * - Exact handling of uu+w -> ưu (lưu, cứu, hưu), ui+w -> ưi (gửi), oa+w -> oă (hoặc), gi+a+w -> giă (giăng)
 * - Exact OpenKey uo+w rule: open uo+w stays uơ (thuở, huơ), upgrades to ươ upon coda/i/u (được, người, hươu, trường)
 * - Standalone w after valid consonant onset -> ư (tw -> tư, nhw -> như, chwa -> chưa, ngwoif -> người)
 * - Direct circumflex <-> breve/horn conversion (â+w -> ă, ă+a -> â, ô+w -> ơ, ơ+o -> ô)
 * - Initial-only dd -> đ (never corrupts add, android, reddit)
 * - Stopped-coda tone rule (c, ch, p, t accept only sắc/nặng)
 * - Real-time English auto-restore using rawKeys buffer
 * - Configurable Modern (hoà, uý, thuỷ) vs Classic (hòa, úy, thủy) tone placement
 * - Shift case cycling & smart punctuation spacing helpers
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

    private val validOnsets: Set<String> = setOf(
        "", "b", "c", "ch", "d", "đ", "g", "gh", "gi", "h", "k", "kh",
        "l", "m", "n", "ng", "ngh", "nh", "p", "ph", "qu", "r", "s",
        "t", "th", "tr", "v", "x"
    )

    // Onsets that can take standalone Telex 'w' -> 'ư' (excludes k, gh, ngh, qu, gi, p)
    private val validStandaloneWOnsets: Set<String> = setOf(
        "", "b", "c", "ch", "d", "đ", "g", "h", "kh",
        "l", "m", "n", "ng", "nh", "ph", "r", "s",
        "t", "th", "tr", "v", "x"
    )

    private val validCodas: Set<String> = setOf(
        "", "c", "ch", "m", "n", "ng", "nh", "p", "t"
    )

    private val stoppedCodas: Set<String> = setOf("c", "ch", "p", "t")

    // Valid Vietnamese vowel nuclei + intermediate typing prefixes (ie, ye, uo, ue, uye, ieu, yeu, uoi, uou)
    private val validVowelNuclei: Set<String> = setOf(
        "a", "ă", "â", "e", "ê", "i", "o", "ô", "ơ", "u", "ư", "y",
        "ai", "ao", "au", "ay", "âu", "ây",
        "eo", "êu",
        "ia", "ie", "iê", "iu",
        "oa", "oă", "oe", "oi", "oo", "ôi", "ơi",
        "ua", "uă", "uâ", "ue", "uê", "ui", "uo", "uô", "uơ", "uy", "uu",
        "ưa", "ưi", "ưo", "ươ", "ưu",
        "ya", "ye", "yê",
        "ieu", "iêu", "oai", "oao", "oay", "oeo", "uay", "uây", "uoi", "uôi", "uou",
        "uya", "uye", "uyê", "uyu", "ưoi", "ươi", "ưou", "uơu", "ươu", "yeu", "yêu"
    )

    // Strictly open Vietnamese vowel nuclei: never take a final consonant coda (c, ch, m, n, ng, nh, p, t)
    private val strictlyOpenVowelNuclei: Set<String> = setOf(
        "ai", "ao", "au", "ay", "âu", "ây",
        "eo", "êu",
        "ia", "iu",
        "oi", "ôi", "ơi",
        "ui", "ưi", "ưa", "ưu",
        "ya",
        "ieu", "iêu", "oai", "oao", "oay", "oeo", "uay", "uây", "uoi", "uôi", "uou",
        "uya", "uyu", "ưoi", "ươi", "ưou", "uơu", "ươu", "yeu", "yêu"
    )

    // Intermediate-only vowel nuclei that never exist as standalone completed Vietnamese syllables
    private val intermediateOnlyVowelNuclei: Set<String> = setOf(
        "ie", "ye", "uo", "ue", "ưo", "uye", "ieu", "uoi", "uou", "yeu", "ưoi", "ưou"
    )

    private fun composeVowel(base: Char, tone: Tone, upper: Boolean): Char {
        val forms = vowelTable[base.lowercaseChar()] ?: return if (upper) base.uppercaseChar() else base
        val result = forms[tone.index]
        return if (upper) result.uppercaseChar() else result
    }

    private fun isVowel(c: Char): Boolean = charToBaseAndTone.containsKey(c)
    private fun baseOf(c: Char): Char = charToBaseAndTone[c]?.first ?: c.lowercaseChar()
    private fun toneOf(c: Char): Tone = charToBaseAndTone[c]?.second ?: Tone.NONE

    private data class SyllableParts(
        val onset: String,
        val vowelStart: Int,
        val vowelEndExclusive: Int,
        val vowelBases: String,
        val coda: String,
        val hasTrailingLettersAfterCoda: Boolean
    )

    private fun parseSyllable(word: String): SyllableParts? {
        if (word.isEmpty()) return null
        val len = word.length
        val lower = word.lowercase(Locale.ROOT)

        // 1. Extract initial consonant onset (handling qu and gi carefully)
        var i = 0
        val onsetEnd = when {
            lower.startsWith("ngh") -> 3
            len > 2 && lower[0] == 'q' && baseOf(word[1]) == 'u' && isVowel(word[2]) -> 2
            len > 2 && lower[0] == 'g' && baseOf(word[1]) == 'i' && isVowel(word[2]) -> 2
            lower.startsWith("ch") || lower.startsWith("gh") || lower.startsWith("kh") ||
                lower.startsWith("ng") || lower.startsWith("nh") || lower.startsWith("ph") ||
                lower.startsWith("th") || lower.startsWith("tr") -> 2
            else -> {
                while (i < len && !isVowel(word[i])) i++
                i
            }
        }
        val onset = lower.substring(0, onsetEnd)
        var vStart = onsetEnd
        var vEnd = vStart
        while (vEnd < len && isVowel(word[vEnd])) vEnd++

        if (vStart == vEnd) {
            // Consonant-only prefix so far (e.g. "ch", "ng", "tr", "đ")
            return SyllableParts(
                onset = lower,
                vowelStart = len,
                vowelEndExclusive = len,
                vowelBases = "",
                coda = "",
                hasTrailingLettersAfterCoda = false
            )
        }

        val vBases = buildString(vEnd - vStart) {
            for (k in vStart until vEnd) append(baseOf(word[k]))
        }

        var cEnd = vEnd
        while (cEnd < len && !isVowel(word[cEnd])) cEnd++
        val coda = lower.substring(vEnd, cEnd)
        val hasTrailing = cEnd < len // Another vowel after coda => multi-syllable (English!)

        return SyllableParts(
            onset = onset,
            vowelStart = vStart,
            vowelEndExclusive = vEnd,
            vowelBases = vBases,
            coda = coda,
            hasTrailingLettersAfterCoda = hasTrailing
        )
    }

    /**
     * Checks whether [candidate] is structurally valid as a Vietnamese syllable (or in-progress prefix).
     */
    fun isValidVietnameseSyllable(candidate: String): Boolean {
        if (candidate.isEmpty()) return true
        val lower = candidate.lowercase(Locale.ROOT)
        // Foreign letters f, j, w, z are never part of a valid rendered Vietnamese syllable
        for (c in lower) {
            if (c == 'f' || c == 'j' || c == 'w' || c == 'z') return false
        }
        val parts = parseSyllable(candidate) ?: return false
        if (parts.hasTrailingLettersAfterCoda) return false
        if (parts.onset !in validOnsets) return false
        if (parts.vowelBases.isEmpty()) return true // valid onset prefix like "ch", "ng", "ngh"

        // Vietnamese orthography constraints on initial consonant + first vowel
        // Only 'k' pairs with e, ê, i, y; 'gh' and 'ngh' strictly pair with e, ê, i (never y).
        val firstV = parts.vowelBases[0]
        if (parts.onset == "k" && firstV !in setOf('e', 'ê', 'i', 'y')) {
            return false
        }
        if ((parts.onset == "gh" || parts.onset == "ngh") && firstV !in setOf('e', 'ê', 'i')) {
            return false
        }
        if ((parts.onset == "c" || parts.onset == "ng") &&
            firstV in setOf('e', 'ê', 'i')
        ) {
            return false
        }
        if (parts.onset == "g" && firstV in setOf('e', 'ê')) {
            return false
        }
        if (parts.onset == "q" && firstV != 'u') return false

        if (parts.vowelBases !in validVowelNuclei) return false
        if (parts.coda !in validCodas) return false
        if (parts.coda.isNotEmpty() && parts.vowelBases in strictlyOpenVowelNuclei) return false

        // Stopped-coda tone restriction: c, ch, p, t only permit NONE, ACUTE, or DOT
        if (parts.coda in stoppedCodas) {
            for (k in parts.vowelStart until parts.vowelEndExclusive) {
                val t = toneOf(candidate[k])
                if (t != Tone.NONE && t != Tone.ACUTE && t != Tone.DOT) {
                    return false
                }
            }
        }
        return true
    }

    /**
     * Stateful key processor with raw-key English auto-restore and configurable tone placement.
     */
    fun processKey(
        state: VietnameseCompositionState,
        typedChar: Char,
        mode: InputMethodMode,
        languageMode: LanguageMode,
        modernTonePlacement: Boolean = true,
        autoRestoreEnglish: Boolean = true,
        telexAdvancedEnabled: Boolean = false,
        consonantShorthandEnabled: Boolean = false
    ): VietnameseCompositionState {
        val nextRaw = state.rawKeys + typedChar
        if (languageMode == LanguageMode.EN) {
            return VietnameseCompositionState(
                rawKeys = nextRaw,
                displayText = state.displayText + typedChar,
                autoRestored = false
            )
        }

        // Once auto-restored to English for this word, stay raw unless user backspaces into valid Vietnamese
        if (state.autoRestored && autoRestoreEnglish) {
            return VietnameseCompositionState(
                rawKeys = nextRaw,
                displayText = nextRaw,
                autoRestored = true
            )
        }

        val transformed = processCharInternal(
            currentWord = state.displayText,
            typedChar = typedChar,
            mode = mode,
            modernTonePlacement = modernTonePlacement,
            telexAdvancedEnabled = telexAdvancedEnabled,
            consonantShorthandEnabled = consonantShorthandEnabled,
            rawKeysBefore = state.rawKeys
        )

        if (!autoRestoreEnglish) {
            return VietnameseCompositionState(
                rawKeys = nextRaw,
                displayText = transformed,
                autoRestored = false
            )
        }

        val rawLower = nextRaw.lowercase(Locale.ROOT)
        val hasVietnameseDiacritic = transformed.any { it.code > 127 }
        val isTransformDifferentFromRaw = !transformed.equals(nextRaw, ignoreCase = true)

        // 1. High-confidence English word check (e.g., "pass", "good", "water", "word", "free", "text", "fix", "window", "cursor", "sure")
        if (rawLower.length >= 4 &&
            isTransformDifferentFromRaw &&
            rawLower in VietnameseDictionary.englishWordSet &&
            (!isValidVietnameseSyllable(transformed) || hasToneOnIntermediateOnlyNucleus(transformed))
        ) {
            return VietnameseCompositionState(
                rawKeys = nextRaw,
                displayText = nextRaw,
                autoRestored = true
            )
        }

        // Preserve pending single-letter Laban initial consonant shorthand prefixes (f, j, w) before vowel arrives
        val isPendingConsonantShorthandPrefix = consonantShorthandEnabled &&
            transformed.length == 1 &&
            transformed[0].lowercaseChar() in setOf('f', 'j', 'w')

        // 2. Structural Vietnamese syllable violation -> auto-restore raw English keystrokes
        // Preserve authentic 1-key Telex repeat-key undo (e.g., "aa"+"a"->"aa", "as"+"s"->"as", "dd"+"d"->"dd", "w"+"w"->"w", "tw"+"w"->"tw")
        // and Laban Telex Advanced 3rd-tap onset escape (e.g., "c"+"c"->"ch", +"c"->"cc")
        val wasStandaloneWUndo = mode == InputMethodMode.TELEX &&
            !hasVietnameseDiacritic &&
            typedChar.lowercaseChar() == 'w' &&
            transformed.length == state.displayText.length &&
            transformed.endsWith(typedChar) &&
            state.displayText.lastOrNull()?.lowercaseChar() == 'ư' &&
            nextRaw.length >= 2 &&
            nextRaw[nextRaw.lastIndex - 1].lowercaseChar() == 'w'

        val wasTelexRepeatUndo = mode == InputMethodMode.TELEX &&
            !hasVietnameseDiacritic &&
            (
                wasStandaloneWUndo ||
                (transformed.length == state.displayText.length + 1 &&
                    nextRaw.length >= 2 &&
                    nextRaw.last().lowercaseChar() == nextRaw[nextRaw.lastIndex - 1].lowercaseChar()) ||
                (telexAdvancedEnabled &&
                    transformed.length == 2 &&
                    transformed[0].lowercaseChar() == transformed[1].lowercaseChar() &&
                    nextRaw.length == 3 &&
                    nextRaw.all { it.lowercaseChar() == transformed[0].lowercaseChar() })
            ) &&
            rawLower !in VietnameseDictionary.englishWordSet

        val isProtectedVietnameseShorthand = isProtectedVietnameseShorthand(
            transformed = transformed,
            rawLower = rawLower
        )

        if (!isValidVietnameseSyllable(transformed) &&
            !wasTelexRepeatUndo &&
            !isPendingConsonantShorthandPrefix &&
            !isProtectedVietnameseShorthand
        ) {
            // Only auto-restore when a Telex/VNI transform occurred or non-Vietnamese letters (f,j,w,z) are present.
            val hasForeignLetter = transformed.any { c ->
                val lc = c.lowercaseChar()
                lc == 'f' || lc == 'j' || lc == 'w' || lc == 'z'
            }
            if (isTransformDifferentFromRaw || hasForeignLetter) {
                return VietnameseCompositionState(
                    rawKeys = nextRaw,
                    displayText = nextRaw,
                    autoRestored = true
                )
            }
        }

        return VietnameseCompositionState(
            rawKeys = nextRaw,
            displayText = transformed,
            autoRestored = false
        )
    }

    private fun hasToneOnIntermediateOnlyNucleus(word: String): Boolean {
        val parts = parseSyllable(word) ?: return false
        if (parts.hasTrailingLettersAfterCoda) return false
        if (parts.vowelBases !in intermediateOnlyVowelNuclei) return false
        for (k in parts.vowelStart until parts.vowelEndExclusive) {
            if (toneOf(word[k]) != Tone.NONE) return true
        }
        return false
    }

    /**
     * Protects common Vietnamese shorthands containing 'đ'/'Đ' (e.g. đc, đk, đt, đg, đh, đb, đn,
     * sđt, gđ, hđ, vđ, qđ, bđs) from being reverted back to raw ASCII "ddc", "ddk", "sddt".
     * Real English words with 'dd' (add, odd, reddit, address, middle) contain vowels or exist in
     * English dictionary so they continue to auto-restore normally.
     */
    private fun isProtectedVietnameseShorthand(transformed: String, rawLower: String): Boolean {
        if (transformed.isEmpty() || rawLower in VietnameseDictionary.englishWordSet) return false
        val lower = transformed.lowercase(Locale.ROOT)
        // Viết tắt bỏ chữ n cuối: đag, khôg, cũg, ôg. "org", "arg" là chữ tiếng Anh, không giữ.
        if (lower.endsWith("g") && lower.any { it.code > 127 } && rawLower !in setOf("org", "arg", "erg") &&
            isValidVietnameseSyllable(lower.dropLast(1) + "ng")
        ) {
            return true
        }
        if (!lower.contains('đ')) return false
        if (lower.length !in 1..5) return false
        val hasForeign = lower.any { it == 'f' || it == 'j' || it == 'w' || it == 'z' }
        if (hasForeign) return false
        // Consonant-only abbreviation with 'đ' (đ, đc, đk, đt, đg, đh, sđt, gđ, hđ, qđ, vđ, bđs...)
        val allLettersNoVowel = lower.all { it.isLetter() && !isVowel(it) }
        return allLettersNoVowel
    }

    /**
     * Handles Backspace on a stateful Vietnamese composition buffer cleanly.
     */
    fun processBackspace(state: VietnameseCompositionState): VietnameseCompositionState {
        if (state.displayText.isEmpty()) return VietnameseCompositionState()
        val nextDisplay = state.displayText.dropLast(1)
        val nextRaw = if (state.autoRestored) {
            state.rawKeys.dropLast(1)
        } else {
            nextDisplay
        }
        return VietnameseCompositionState(
            rawKeys = nextRaw,
            displayText = nextDisplay,
            autoRestored = false
        )
    }

    /**
     * Stateless compatibility overload for single-character transformation.
     */
    fun processChar(
        currentWord: String,
        typedChar: Char,
        mode: InputMethodMode,
        languageMode: LanguageMode,
        modernTonePlacement: Boolean = true,
        telexAdvancedEnabled: Boolean = false,
        consonantShorthandEnabled: Boolean = false
    ): String {
        if (languageMode == LanguageMode.EN) {
            return currentWord + typedChar
        }
        return processCharInternal(
            currentWord = currentWord,
            typedChar = typedChar,
            mode = mode,
            modernTonePlacement = modernTonePlacement,
            telexAdvancedEnabled = telexAdvancedEnabled,
            consonantShorthandEnabled = consonantShorthandEnabled,
            rawKeysBefore = currentWord
        )
    }

    private fun processCharInternal(
        currentWord: String,
        typedChar: Char,
        mode: InputMethodMode,
        modernTonePlacement: Boolean,
        telexAdvancedEnabled: Boolean = false,
        consonantShorthandEnabled: Boolean = false,
        rawKeysBefore: String = currentWord
    ): String {
        if (currentWord.isEmpty()) {
            return if (mode == InputMethodMode.TELEX && (typedChar == 'w' || typedChar == 'W')) {
                if (consonantShorthandEnabled) {
                    typedChar.toString()
                } else {
                    if (typedChar.isUpperCase()) "Ư" else "ư"
                }
            } else {
                typedChar.toString()
            }
        }

        val lower = typedChar.lowercaseChar()

        // Laban Key Initial Consonant Shorthands (f->ph, j->gi, w->qu before vowel)
        if (consonantShorthandEnabled && currentWord.length == 1 && isVowel(typedChar)) {
            val firstLower = currentWord[0].lowercaseChar()
            val firstUpper = currentWord[0].isUpperCase()
            val expanded = when {
                firstLower == 'f' -> (if (firstUpper) "Ph" else "ph") + typedChar
                firstLower == 'j' -> {
                    val onset = if (firstUpper) "Gi" else "gi"
                    if (lower == 'i') onset else onset + typedChar
                }
                firstLower == 'w' && lower in setOf('a', 'e', 'i', 'o', 'y') ->
                    (if (firstUpper) "Qu" else "qu") + typedChar
                else -> null
            }
            if (expanded != null) {
                return expanded
            }
        }

        return when (mode) {
            InputMethodMode.TELEX -> processTelex(
                word = currentWord,
                rawChar = typedChar,
                lower = lower,
                modernTonePlacement = modernTonePlacement,
                telexAdvancedEnabled = telexAdvancedEnabled,
                rawKeysBefore = rawKeysBefore
            )
            InputMethodMode.VNI -> processVni(currentWord, typedChar, lower, modernTonePlacement)
        }
    }

    private val telexAdvancedOnsetMap: Map<Char, String> = mapOf(
        'c' to "ch",
        'g' to "gi",
        'k' to "kh",
        'n' to "ng",
        'q' to "qu",
        'p' to "ph",
        't' to "th"
    )

    private fun processTelex(
        word: String,
        rawChar: Char,
        lower: Char,
        modernTonePlacement: Boolean,
        telexAdvancedEnabled: Boolean = false,
        rawKeysBefore: String = word
    ): String {
        // Laban Key Telex Nâng Cao:
        // Initial doubled consonants: cc->ch, gg->gi, kk->kh, nn->ng, qq->qu, pp->ph, tt->th (3rd tap escapes!)
        if (telexAdvancedEnabled) {
            val mappedDigraph = telexAdvancedOnsetMap[lower]
            if (mappedDigraph != null) {
                if (word.length == 1 && word[0].lowercaseChar() == lower) {
                    return if (word[0].isUpperCase()) {
                        mappedDigraph.replaceFirstChar { it.uppercaseChar() }
                    } else {
                        mappedDigraph
                    }
                }
                // 3rd-tap escape: e.g. c+c -> ch, then +c -> cc
                if (word.length == 2 &&
                    word.lowercase(Locale.ROOT) == mappedDigraph &&
                    rawKeysBefore.length == 2 &&
                    rawKeysBefore.lowercase(Locale.ROOT) == "$lower$lower"
                ) {
                    val first = if (word[0].isUpperCase()) lower.uppercaseChar() else lower
                    return "$first$rawChar"
                }
            }

            // Laban Key Telex Nâng Cao: uu -> ươ (3rd tap escapes to uu!)
            if (lower == 'u') {
                val parts = parseSyllable(word)
                if (parts != null && !parts.hasTrailingLettersAfterCoda && parts.onset != "q") {
                    if (parts.vowelBases == "ươ" && word.endsWith("ươ", ignoreCase = true) &&
                        rawKeysBefore.lowercase(Locale.ROOT).endsWith("uu")
                    ) {
                        val prefix = word.dropLast(2)
                        val firstU = if (word[word.length - 2].isUpperCase()) 'U' else 'u'
                        return "$prefix$firstU$rawChar"
                    }
                    if (parts.vowelBases == "u" && parts.coda.isEmpty() && word.last().lowercaseChar() == 'u') {
                        val uChar = word.last()
                        val tone = toneOf(uChar)
                        val prefix = word.dropLast(1)
                        val newU = composeVowel('ư', Tone.NONE, uChar.isUpperCase())
                        val newO = composeVowel('ơ', tone, rawChar.isUpperCase())
                        return rebalanceTone("$prefix$newU$newO", modernTonePlacement)
                    }
                }
            }
        }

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
            val applied = applyTone(
                word = word,
                targetTone = telexTone,
                rawChar = rawChar,
                isRemoveKey = (lower == 'z'),
                modernTonePlacement = modernTonePlacement
            )
            if (applied != null) return applied
            return word + rawChar
        }

        return when (lower) {
            'd' -> toggleInitialD(word, rawChar)
            'a' -> toggleCircumflex(word, 'a', 'â', rawChar, modernTonePlacement)
            'e' -> toggleCircumflex(word, 'e', 'ê', rawChar, modernTonePlacement)
            'o' -> toggleCircumflex(word, 'o', 'ô', rawChar, modernTonePlacement)
            'w' -> applyTelexW(word, rawChar, modernTonePlacement, rawKeysBefore)
            else -> {
                val appended = normalizeNucleusAfterAppend(word + rawChar, modernTonePlacement)
                rebalanceTone(appended, modernTonePlacement)
            }
        }
    }

    private fun processVni(
        word: String,
        rawChar: Char,
        lower: Char,
        modernTonePlacement: Boolean
    ): String {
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
            val applied = applyTone(
                word = word,
                targetTone = vniTone,
                rawChar = rawChar,
                isRemoveKey = (lower == '0'),
                modernTonePlacement = modernTonePlacement
            )
            if (applied != null) return applied
            return word + rawChar
        }

        return when (lower) {
            '9' -> toggleInitialD(word, rawChar)
            '6' -> toggleAnyCircumflex(word, rawChar, modernTonePlacement)
            '7' -> toggleHorn(word, rawChar, modernTonePlacement)
            '8' -> toggleBreve(word, rawChar, modernTonePlacement)
            else -> {
                val appended = normalizeNucleusAfterAppend(word + rawChar, modernTonePlacement)
                rebalanceTone(appended, modernTonePlacement)
            }
        }
    }

    /**
     * OpenKey/UniKey phonological auto-pivot on appending a coda/trailing letter:
     * 1. 'ưa' + final consonant (t, n, c, m, p) -> 'uă' + consonant (e.g. khưa+t -> khuăt -> khuắt!)
     *    because 'ưa' is strictly open-syllable in Vietnamese, never 'ưat/ưan/ưac'.
     * 2. 'uơ' + final consonant or 'i'/'u' -> 'ươ' + char (e.g. duơ+c -> dươc -> được, huơ+u -> hươu!).
     */
    private fun normalizeNucleusAfterAppend(word: String, modernTonePlacement: Boolean): String {
        val parts = parseSyllable(word) ?: return word
        if (parts.hasTrailingLettersAfterCoda) return word
        val chars = word.toCharArray()
        val vLen = parts.vowelEndExclusive - parts.vowelStart

        // Case 1: 'ưa' with consonant onset followed by a final consonant -> pivot to 'uă' (khuaw+t -> khuăt)
        // Guard parts.onset.isNotEmpty() so onsetless English words like "warm" (w->ư->ưa->ửa+m) do not mutate into "uẳm".
        if (parts.vowelBases == "ưa" && parts.onset.isNotEmpty() && parts.coda.isNotEmpty() && vLen == 2) {
            val uIdx = parts.vowelStart
            val aIdx = parts.vowelStart + 1
            val tone = if (toneOf(chars[uIdx]) != Tone.NONE) toneOf(chars[uIdx]) else toneOf(chars[aIdx])
            chars[uIdx] = composeVowel('u', Tone.NONE, chars[uIdx].isUpperCase())
            chars[aIdx] = composeVowel('ă', tone, chars[aIdx].isUpperCase())
            return rebalanceTone(String(chars), modernTonePlacement)
        }

        // Case 2: 'uơ' followed by a coda OR 'uơi'/'uơu' -> upgrade 'u' to 'ư' -> 'ươ'
        if ((parts.vowelBases == "uơ" && parts.coda.isNotEmpty()) ||
            parts.vowelBases == "uơi" ||
            parts.vowelBases == "uơu"
        ) {
            val uIdx = parts.vowelStart
            chars[uIdx] = composeVowel('ư', toneOf(chars[uIdx]), chars[uIdx].isUpperCase())
            return rebalanceTone(String(chars), modernTonePlacement)
        }

        return word
    }

    /**
     * Restricts dd -> đ strictly to initial consonant position (index 0).
     * Allows deferred 'd' (e.g., "duoc"+"d" -> "được") ONLY when word is valid Vietnamese so far.
     * Never mutates English words like "add", "android", "reddit", "middle".
     */
    private fun toggleInitialD(word: String, rawChar: Char): String {
        if (word.isEmpty()) return rawChar.toString()
        val first = word[0]
        if (first != 'd' && first != 'D' && first != 'đ' && first != 'Đ') {
            // Support Vietnamese consonant-only abbreviations containing 'đ' (sđt, gđ, hđ, bđs, qđ, vđ)
            // without ever affecting English words with vowels before 'dd' (add, odd, reddit, address, middle).
            val last = word.last()
            val isConsonantOnlyPrefix = word.length in 2..3 &&
                (last == 'd' || last == 'D' || last == 'đ' || last == 'Đ') &&
                word.all { ch ->
                    val lc = ch.lowercaseChar()
                    ch.isLetter() && !isVowel(ch) && lc != 'f' && lc != 'j' && lc != 'w' && lc != 'z'
                }
            if (isConsonantOnlyPrefix) {
                val chars = word.toCharArray()
                val idx = chars.lastIndex
                return when (last) {
                    'd', 'D' -> {
                        chars[idx] = if (last.isUpperCase()) 'Đ' else 'đ'
                        String(chars)
                    }
                    'đ', 'Đ' -> {
                        chars[idx] = if (last.isUpperCase()) 'D' else 'd'
                        String(chars) + rawChar
                    }
                    else -> word + rawChar
                }
            }
            return word + rawChar
        }
        // If typing deferred d on an already-invalid English word (e.g. "download", "dead"), keep raw
        if (word.length > 1 && !isValidVietnameseSyllable(word)) {
            return word + rawChar
        }
        val chars = word.toCharArray()
        return when (first) {
            'd', 'D' -> {
                chars[0] = if (first.isUpperCase()) 'Đ' else 'đ'
                String(chars)
            }
            'đ', 'Đ' -> {
                chars[0] = if (first.isUpperCase()) 'D' else 'd'
                String(chars) + rawChar
            }
            else -> word + rawChar
        }
    }

    private fun toggleCircumflex(
        word: String,
        plain: Char,
        target: Char,
        rawChar: Char,
        modernTonePlacement: Boolean
    ): String {
        val parts = parseSyllable(word) ?: return rebalanceTone(word + rawChar, modernTonePlacement)
        if (parts.hasTrailingLettersAfterCoda) return word + rawChar
        // Preserve authentic Vietnamese triphthongs "oeo" (ngoèo, khoèo, ngoẹo) and "oao" (ngoáo, ngoào)
        // rather than mutating the earlier 'o' into invalid "ôe" / "ôa".
        if (parts.coda.isEmpty() && plain == 'o' && (parts.vowelBases == "oe" || parts.vowelBases == "oa")) {
            return rebalanceTone(word + rawChar, modernTonePlacement)
        }
        val chars = word.toCharArray()

        for (i in (parts.vowelEndExclusive - 1) downTo parts.vowelStart) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            // Direct breve/horn -> circumflex switch (ă + a -> â, ơ + o -> ô)
            val altSwitch = when {
                plain == 'a' && base == 'ă' -> 'â'
                plain == 'o' && base == 'ơ' -> 'ô'
                else -> null
            }
            if (altSwitch != null) {
                chars[i] = composeVowel(altSwitch, tone, upper)
                return rebalanceTone(String(chars), modernTonePlacement)
            }
            if (base == plain) {
                chars[i] = composeVowel(target, tone, upper)
                return rebalanceTone(String(chars), modernTonePlacement)
            }
            if (base == target) {
                chars[i] = composeVowel(plain, tone, upper)
                return rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }
        return rebalanceTone(word + rawChar, modernTonePlacement)
    }

    private fun toggleAnyCircumflex(
        word: String,
        rawChar: Char,
        modernTonePlacement: Boolean
    ): String {
        val parts = parseSyllable(word) ?: return word + rawChar
        val chars = word.toCharArray()
        for (i in (parts.vowelEndExclusive - 1) downTo parts.vowelStart) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'a', 'ă' -> 'â'
                'e' -> 'ê'
                'o', 'ơ' -> 'ô'
                'â' -> 'a'
                'ê' -> 'e'
                'ô' -> 'o'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base in setOf('â', 'ê', 'ô')
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars), modernTonePlacement)
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    private fun toggleHorn(
        word: String,
        rawChar: Char,
        modernTonePlacement: Boolean
    ): String {
        val parts = parseSyllable(word) ?: return word + rawChar
        val chars = word.toCharArray()

        // 1. Handle uo pair (excluding onset 'qu')
        val uoIndex = findUoPairInNucleus(chars, parts)
        if (uoIndex != -1) {
            return applyUoHornTransform(chars, uoIndex, rawChar, modernTonePlacement)
        }

        // 2. Handle ua -> ưa (open syllable, excluding onset 'qu')
        val uaIndex = findUaPairInNucleus(chars, parts)
        if (uaIndex != -1 && parts.coda.isEmpty()) {
            val uChar = chars[uaIndex]
            val uBase = baseOf(uChar)
            return if (uBase == 'u') {
                chars[uaIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            } else {
                chars[uaIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }

        // 3. Handle uu -> ưu (first u gets horn!)
        val uuIndex = findUuPairInNucleus(chars, parts)
        if (uuIndex != -1) {
            val uChar = chars[uuIndex]
            val uBase = baseOf(uChar)
            return if (uBase == 'u') {
                chars[uuIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            } else {
                chars[uuIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }

        for (i in (parts.vowelEndExclusive - 1) downTo parts.vowelStart) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'o', 'ô' -> 'ơ'
                'u' -> 'ư'
                'ơ' -> 'o'
                'ư' -> 'u'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base == 'ơ' || base == 'ư'
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars), modernTonePlacement)
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    private fun toggleBreve(
        word: String,
        rawChar: Char,
        modernTonePlacement: Boolean
    ): String {
        val parts = parseSyllable(word) ?: return word + rawChar
        val chars = word.toCharArray()
        for (i in (parts.vowelEndExclusive - 1) downTo parts.vowelStart) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            if (base == 'a' || base == 'â') {
                chars[i] = composeVowel('ă', tone, upper)
                return rebalanceTone(String(chars), modernTonePlacement)
            }
            if (base == 'ă') {
                chars[i] = composeVowel('a', tone, upper)
                return rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }
        return word + rawChar
    }

    /**
     * Full OpenKey / UniKey / Gboard Telex 'w' processor.
     * Fixes: chuaw -> chưa, luuw -> lưu, thuowr -> thuở, huow -> huơ, duocw -> được,
     *        tw -> tư, chwa -> chưa, quawn -> quăn, quow -> quơ, khuawt -> khuắt, guiwr -> gửi.
     */
    private fun applyTelexW(
        word: String,
        rawChar: Char,
        modernTonePlacement: Boolean,
        rawKeysBefore: String = word
    ): String {
        val parts = parseSyllable(word) ?: return word + rawChar
        if (parts.hasTrailingLettersAfterCoda) return word + rawChar

        // 0. Standalone 'w' right after a valid Vietnamese consonant onset (no vowel yet): tw -> tư, chwa -> chưa
        if (parts.vowelBases.isEmpty()) {
            return if (parts.onset in validStandaloneWOnsets) {
                word + if (rawChar.isUpperCase()) 'Ư' else 'ư'
            } else {
                word + rawChar
            }
        }

        val chars = word.toCharArray()

        // 1. Handle uo pair inside nucleus (not 'qu')
        val uoIndex = findUoPairInNucleus(chars, parts)
        if (uoIndex != -1) {
            return applyUoHornTransform(chars, uoIndex, rawChar, modernTonePlacement)
        }

        // 2. Handle ua pair inside nucleus (not 'qu'):
        //    - Open syllable (no coda): u -> ư (chưa, mưa, nữa, cửa, sữa, giữa) — NEVER chuă!
        //    - Closed syllable (has coda): a -> ă (khuắt, khuăng, huăng)
        val uaIndex = findUaPairInNucleus(chars, parts)
        if (uaIndex != -1) {
            if (parts.coda.isEmpty()) {
                val uChar = chars[uaIndex]
                val uBase = baseOf(uChar)
                return if (uBase == 'u') {
                    chars[uaIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                    rebalanceTone(String(chars), modernTonePlacement)
                } else {
                    chars[uaIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                    rebalanceTone(String(chars), modernTonePlacement) + rawChar
                }
            } else {
                val aChar = chars[uaIndex + 1]
                val aBase = baseOf(aChar)
                return if (aBase == 'a' || aBase == 'â') {
                    chars[uaIndex + 1] = composeVowel('ă', toneOf(aChar), aChar.isUpperCase())
                    rebalanceTone(String(chars), modernTonePlacement)
                } else {
                    chars[uaIndex + 1] = composeVowel('a', toneOf(aChar), aChar.isUpperCase())
                    rebalanceTone(String(chars), modernTonePlacement) + rawChar
                }
            }
        }

        // 3. Handle uu pair inside nucleus: first u -> ư (lưu, cứu, hưu — NEVER luư!)
        val uuIndex = findUuPairInNucleus(chars, parts)
        if (uuIndex != -1) {
            val uChar = chars[uuIndex]
            val uBase = baseOf(uChar)
            return if (uBase == 'u') {
                chars[uuIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            } else {
                chars[uuIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }

        // 4. Handle oa pair: a -> ă (hoặc, xoăn, loăng — NEVER ơa!)
        val oaIndex = findOaPairInNucleus(chars, parts)
        if (oaIndex != -1) {
            val aChar = chars[oaIndex + 1]
            val aBase = baseOf(aChar)
            return if (aBase == 'a' || aBase == 'â') {
                chars[oaIndex + 1] = composeVowel('ă', toneOf(aChar), aChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            } else {
                chars[oaIndex + 1] = composeVowel('a', toneOf(aChar), aChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
        }

        // 5. Avoid corrupting 'au' (no ău or aư exists in Vietnamese — protects English draw/saw/auto)
        if (parts.vowelBases == "au") {
            return word + rawChar
        }

        // 6. Standard single/remaining vowel transform in nucleus (includes qu+a->quă, qu+o->quơ, ui->ưi, gi+a->giă)
        for (i in (parts.vowelEndExclusive - 1) downTo parts.vowelStart) {
            val c = chars[i]
            if (!isVowel(c)) continue
            val base = baseOf(c)
            val tone = toneOf(c)
            val upper = c.isUpperCase()
            val mapped = when (base) {
                'a', 'â' -> 'ă'
                'o', 'ô' -> 'ơ'
                'u' -> 'ư'
                'ă' -> 'a'
                'ơ' -> 'o'
                'ư' -> 'u'
                else -> null
            }
            if (mapped != null) {
                val wasUndo = base in setOf('ă', 'ơ', 'ư')
                // Special undo for standalone 'w' -> 'ư' (e.g. "w"+"w"->"w", "tw"+"w"->"tw"),
                // while keeping "u"+"w"+"w"->"uw" when 'ư' originated from 'u'+'w'.
                val wasStandaloneW = rawKeysBefore.length == word.length &&
                    rawKeysBefore.lastOrNull()?.lowercaseChar() == 'w'
                if (wasStandaloneW && base == 'ư' && parts.vowelBases == "ư" && parts.coda.isEmpty() && word.length <= parts.onset.length + 1) {
                    val prefix = word.substring(0, i)
                    return prefix + rawChar
                }
                chars[i] = composeVowel(mapped, tone, upper)
                val out = rebalanceTone(String(chars), modernTonePlacement)
                return if (wasUndo) out + rawChar else out
            }
        }
        return word + rawChar
    }

    /**
     * OpenKey / UniKey uo + w/7 rule:
     * - If uo is at end of word (no trailing vowel/coda): uo -> uơ (thuở, huơ).
     * - If uo already has a trailing char (coda or i/u) OR u is already ư: upgrade BOTH to ươ (được, người, hươu).
     * - If both already ươ (or open uơ pressed again): undo back to uo + rawChar.
     */
    private fun applyUoHornTransform(
        chars: CharArray,
        uoIndex: Int,
        rawChar: Char,
        modernTonePlacement: Boolean
    ): String {
        val uChar = chars[uoIndex]
        val oChar = chars[uoIndex + 1]
        val uBase = baseOf(uChar)
        val oBase = baseOf(oChar)
        val hasTrailingAfterO = (uoIndex + 1) < chars.lastIndex

        return when {
            uBase == 'ư' && oBase == 'ơ' -> {
                chars[uoIndex] = composeVowel('u', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('o', toneOf(oChar), oChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
            uBase == 'u' && oBase == 'ơ' && !hasTrailingAfterO -> {
                // Undo open uơ -> uo + rawChar
                chars[uoIndex + 1] = composeVowel('o', toneOf(oChar), oChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement) + rawChar
            }
            uBase == 'u' && oBase == 'o' && !hasTrailingAfterO -> {
                // Open uo -> uơ (preserves thuở, huơ; auto-upgrades to ươ as soon as coda/i/u is typed!)
                chars[uoIndex + 1] = composeVowel('ơ', toneOf(oChar), oChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            }
            else -> {
                // Either u is already ư (dduwowcj / nguwowif), or has trailing char (duocw / nguoiwf / huouw)
                chars[uoIndex] = composeVowel('ư', toneOf(uChar), uChar.isUpperCase())
                chars[uoIndex + 1] = composeVowel('ơ', toneOf(oChar), oChar.isUpperCase())
                rebalanceTone(String(chars), modernTonePlacement)
            }
        }
    }

    private fun findUoPairInNucleus(chars: CharArray, parts: SyllableParts): Int {
        for (i in parts.vowelStart until parts.vowelEndExclusive - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            if ((b1 == 'u' || b1 == 'ư') && (b2 == 'o' || b2 == 'ơ')) return i
        }
        return -1
    }

    private fun findUaPairInNucleus(chars: CharArray, parts: SyllableParts): Int {
        for (i in parts.vowelStart until parts.vowelEndExclusive - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            if ((b1 == 'u' || b1 == 'ư') && (b2 == 'a' || b2 == 'ă' || b2 == 'â')) return i
        }
        return -1
    }

    private fun findUuPairInNucleus(chars: CharArray, parts: SyllableParts): Int {
        for (i in parts.vowelStart until parts.vowelEndExclusive - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            if ((b1 == 'u' || b1 == 'ư') && b2 == 'u') return i
        }
        return -1
    }

    private fun findOaPairInNucleus(chars: CharArray, parts: SyllableParts): Int {
        for (i in parts.vowelStart until parts.vowelEndExclusive - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            if (b1 == 'o' && (b2 == 'a' || b2 == 'ă' || b2 == 'â')) return i
        }
        return -1
    }

    /**
     * Automatically upgrades incomplete horn pairs when followed by another letter (coda or i/u):
     * - ưo + trailing -> ươ (nguwoif -> người, dduwocj -> được)
     * - uơ + trailing -> ươ (dduowcj -> được, nguowif -> người, huowu -> hươu)
     * Preserves open uơ (thuở, huơ) when NO trailing letter follows ơ!
     */
    private fun normalizeHornPairs(word: String): String {
        val parts = parseSyllable(word) ?: return word
        if (parts.vowelEndExclusive - parts.vowelStart < 2) return word
        val chars = word.toCharArray()
        var changed = false
        for (i in parts.vowelStart until parts.vowelEndExclusive - 1) {
            val b1 = baseOf(chars[i])
            val b2 = baseOf(chars[i + 1])
            val hasTrailingAfterPair = (i + 1) < chars.lastIndex
            if (b1 == 'ư' && b2 == 'o' && hasTrailingAfterPair) {
                chars[i + 1] = composeVowel('ơ', toneOf(chars[i + 1]), chars[i + 1].isUpperCase())
                changed = true
            } else if (b1 == 'u' && b2 == 'ơ' && hasTrailingAfterPair) {
                chars[i] = composeVowel('ư', toneOf(chars[i]), chars[i].isUpperCase())
                changed = true
            }
        }
        return if (changed) String(chars) else word
    }

    private fun applyTone(
        word: String,
        targetTone: Tone,
        rawChar: Char,
        isRemoveKey: Boolean,
        modernTonePlacement: Boolean
    ): String? {
        val normalizedWord = normalizeHornPairs(word)
        val parts = parseSyllable(normalizedWord) ?: return null
        if (parts.hasTrailingLettersAfterCoda) return null
        val vowelIndices = findToneEligibleVowelIndices(normalizedWord)
        if (vowelIndices.isEmpty()) return null

        // Enforce stopped-coda tone rule: words ending in c, ch, p, t only accept sắc (ACUTE) or nặng (DOT) or remove (NONE)
        if (!isRemoveKey && parts.coda in stoppedCodas && targetTone != Tone.ACUTE && targetTone != Tone.DOT) {
            return null
        }

        val chars = normalizedWord.toCharArray()
        var existingTone = Tone.NONE
        for (idx in chars.indices) {
            if (!isVowel(chars[idx])) continue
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

        val anchor = pickToneAnchorIndex(chars, vowelIndices, modernTonePlacement)
        chars[anchor] = composeVowel(baseOf(chars[anchor]), targetTone, chars[anchor].isUpperCase())
        return String(chars)
    }

    private fun rebalanceTone(word: String, modernTonePlacement: Boolean): String {
        val normalizedWord = normalizeHornPairs(word)
        val vowelIndices = findToneEligibleVowelIndices(normalizedWord)
        if (vowelIndices.isEmpty()) return normalizedWord
        val chars = normalizedWord.toCharArray()
        var currentTone = Tone.NONE
        var currentIdx = -1
        for (idx in chars.indices) {
            if (!isVowel(chars[idx])) continue
            val t = toneOf(chars[idx])
            if (t != Tone.NONE) {
                currentTone = t
                currentIdx = idx
                chars[idx] = composeVowel(baseOf(chars[idx]), Tone.NONE, chars[idx].isUpperCase())
            }
        }
        if (currentTone == Tone.NONE) return normalizedWord
        val targetIdx = pickToneAnchorIndex(chars, vowelIndices, modernTonePlacement)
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

    private fun pickToneAnchorIndex(
        chars: CharArray,
        vowelIndices: List<Int>,
        modernTonePlacement: Boolean
    ): Int {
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
                val pair = "${baseOf(chars[vowelIndices[0]])}${baseOf(chars[vowelIndices[1]])}"
                if (modernTonePlacement && (pair == "oa" || pair == "oe" || pair == "uy")) {
                    // Modern Vietnamese rule: hoà, khoẻ, uý, thuỷ
                    vowelIndices[1]
                } else {
                    // Classic rule (hòa, khỏe, úy, thủy) and all other open diphthongs (ai, ao, au, ia, ua, ưa...)
                    vowelIndices[0]
                }
            }
        }
    }

    /**
     * Gboard Shift Case Cycling on highlighted text:
     * lowercase -> Title Case -> UPPERCASE -> lowercase.
     */
    fun cycleTextCase(selectedText: String): String {
        if (selectedText.isEmpty()) return selectedText
        val letters = selectedText.filter { it.isLetter() }
        if (letters.isEmpty()) return selectedText

        val isAllUpper = letters.all { it.isUpperCase() }
        val isAllLower = letters.all { it.isLowerCase() }
        val viLocale = Locale.forLanguageTag("vi-VN")

        return when {
            isAllUpper -> selectedText.lowercase(viLocale)
            isAllLower -> toTitleCase(selectedText, viLocale)
            else -> selectedText.uppercase(viLocale)
        }
    }

    private fun toTitleCase(text: String, locale: Locale): String {
        val sb = StringBuilder(text.length)
        var capNext = true
        for (ch in text) {
            if (ch.isLetter()) {
                sb.append(if (capNext) ch.titlecase(locale) else ch.lowercase(locale))
                capNext = false
            } else {
                sb.append(ch)
                if (ch.isWhitespace() || ch in ".!?\n-/(") capNext = true
            }
        }
        return sb.toString()
    }

    /**
     * Laban Key Final Consonant Shorthand expansion on word commit (space / punctuation):
     * g -> ng (khôg -> không, đag -> đang), h -> nh (mìh -> mình, bìh -> bình), k -> ch (thík -> thích).
     */
    fun expandFinalConsonantShorthand(word: String): String {
        if (word.length < 2) return word
        val last = word.last()
        val lastLower = last.lowercaseChar()
        if (lastLower !in setOf('g', 'h', 'k')) return word
        val prevChar = word[word.length - 2]
        if (!isVowel(prevChar)) return word

        val replacement = when (lastLower) {
            'g' -> if (last.isUpperCase()) "NG" else "ng"
            'h' -> if (last.isUpperCase()) "NH" else "nh"
            'k' -> if (last.isUpperCase()) "CH" else "ch"
            else -> return word
        }
        val candidate = word.dropLast(1) + replacement
        return if (isValidVietnameseSyllable(candidate)) candidate else word
    }

    /**
     * Laban Key Quick Vietnamese Accent Bar direct applicator.
     * Supports tone keys ('s', 'f', 'r', 'x', 'j', 'z'), vowel modifiers ('^', 'w'), and 'đ' ('d').
     */
    fun applyDirectAccent(
        word: String,
        accentKey: Char,
        modernTonePlacement: Boolean = true
    ): String {
        if (word.isEmpty()) return word
        return when (accentKey.lowercaseChar()) {
            's' -> applyTone(word, Tone.ACUTE, 's', isRemoveKey = false, modernTonePlacement)?.let {
                if (it.endsWith('s') && !word.endsWith('s')) it.dropLast(1) else it
            } ?: word
            'f' -> applyTone(word, Tone.GRAVE, 'f', isRemoveKey = false, modernTonePlacement)?.let {
                if (it.endsWith('f') && !word.endsWith('f')) it.dropLast(1) else it
            } ?: word
            'r' -> applyTone(word, Tone.HOOK, 'r', isRemoveKey = false, modernTonePlacement)?.let {
                if (it.endsWith('r') && !word.endsWith('r')) it.dropLast(1) else it
            } ?: word
            'x' -> applyTone(word, Tone.TILDE, 'x', isRemoveKey = false, modernTonePlacement)?.let {
                if (it.endsWith('x') && !word.endsWith('x')) it.dropLast(1) else it
            } ?: word
            'j' -> applyTone(word, Tone.DOT, 'j', isRemoveKey = false, modernTonePlacement)?.let {
                if (it.endsWith('j') && !word.endsWith('j')) it.dropLast(1) else it
            } ?: word
            'z' -> applyTone(word, Tone.NONE, 'z', isRemoveKey = true, modernTonePlacement) ?: word
            '^' -> toggleAnyCircumflex(word, '6', modernTonePlacement).let {
                if (it.endsWith('6') && !word.endsWith('6')) word else it
            }
            'w' -> applyTelexW(word, 'w', modernTonePlacement).let {
                if (it.endsWith('w') && !word.endsWith('w')) word else it
            }
            'd' -> toggleInitialD(word, 'd').let {
                if (it.length > word.length && it.endsWith('d')) word else it
            }
            else -> word
        }
    }

    /**
     * Gboard Auto-Brackets Wrap: typing an opening bracket/quote while text is selected
     * wraps the selection cleanly instead of overwriting it.
     */
    fun wrapWithBrackets(selectedText: String, openChar: Char): String? {
        if (selectedText.isEmpty()) return null
        val closeChar = when (openChar) {
            '(' -> ')'
            '[' -> ']'
            '{' -> '}'
            '"' -> '"'
            '\'' -> '\''
            '«' -> '»'
            '<' -> '>'
            else -> return null
        }
        return "$openChar$selectedText$closeChar"
    }

    /**
     * Checks whether punctuation should strip an automatically inserted trailing space (Gboard Smart Punctuation).
     */
    fun shouldStripPrecedingSpace(symbol: String): Boolean {
        return symbol in setOf(".", ",", "!", "?", ":", ";")
    }

    fun findMatchingShortcut(word: String, shortcuts: List<TextShortcut>): TextShortcut? {
        if (word.isBlank()) return null
        val normalized = word.trim().lowercase(Locale.ROOT)
        return shortcuts.firstOrNull { it.enabled && it.trigger.trim().lowercase(Locale.ROOT) == normalized }
    }

    fun suggestAutoCorrection(word: String, languageMode: LanguageMode): String? {
        return VietnameseDictionary.suggestAutoCorrection(word, languageMode)
    }

    fun getLocalSuggestions(
        fullText: String,
        composingWord: String,
        shortcuts: List<TextShortcut>,
        languageMode: LanguageMode,
        autoSpellCheck: Boolean,
        learnedWords: Map<String, Int> = emptyMap(),
        blockedWords: Set<String> = emptySet(),
        blockOffensive: Boolean = true,
        includeEmoji: Boolean = true
    ): List<String> {
        return VietnameseDictionary.getSuggestions(
            fullText = fullText,
            composingWord = composingWord,
            shortcuts = shortcuts,
            languageMode = languageMode,
            autoSpellCheck = autoSpellCheck,
            learnedWords = learnedWords,
            blockedWords = blockedWords,
            blockOffensive = blockOffensive,
            includeEmoji = includeEmoji
        )
    }
}
