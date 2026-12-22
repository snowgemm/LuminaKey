package com.example.engine

import com.example.data.LanguageMode
import kotlin.math.hypot

/**
 * Gboard-inspired Dynamic Hitbox Spatial Decoder.
 *
 * Uses physical QWERTY key proximity (Euclidean key distance) to catch adjacent-key
 * fat-finger slips (e.g., "khpng" -> "không", "dupc" -> "được", "ngupi" -> "người", "helo" -> "hello")
 * without interfering with valid words or intentional slang.
 */
object DynamicHitboxDecoder {

    private val keyPositions: Map<Char, Pair<Float, Float>> = mapOf(
        'q' to (0.0f to 0.0f), 'w' to (1.0f to 0.0f), 'e' to (2.0f to 0.0f), 'r' to (3.0f to 0.0f),
        't' to (4.0f to 0.0f), 'y' to (5.0f to 0.0f), 'u' to (6.0f to 0.0f), 'i' to (7.0f to 0.0f),
        'o' to (8.0f to 0.0f), 'p' to (9.0f to 0.0f),
        'a' to (0.4f to 1.0f), 's' to (1.4f to 1.0f), 'd' to (2.4f to 1.0f), 'f' to (3.4f to 1.0f),
        'g' to (4.4f to 1.0f), 'h' to (5.4f to 1.0f), 'j' to (6.4f to 1.0f), 'k' to (7.4f to 1.0f),
        'l' to (8.4f to 1.0f),
        'z' to (1.2f to 2.0f), 'x' to (2.2f to 2.0f), 'c' to (3.2f to 2.0f), 'v' to (4.2f to 2.0f),
        'b' to (5.2f to 2.0f), 'n' to (6.2f to 2.0f), 'm' to (7.2f to 2.0f)
    )

    // Frequent Vietnamese/English fat-finger slips with spatial proximity guarantee
    private val highPrioritySlips: Map<String, String> = mapOf(
        "khpng" to "không",
        "khomg" to "không",
        "khong" to "không",
        "khpnh" to "không",
        "dupc" to "được",
        "duoc" to "được",
        "dươc" to "được",
        "ngupi" to "người",
        "nguoi" to "người",
        "ngươj" to "người",
        "nhumg" to "nhưng",
        "nhung" to "nhưng",
        "trpng" to "trong",
        "tromg" to "trong",
        "phai" to "phải",
        "cung" to "cũng",
        "chumg" to "chúng",
        "nhieu" to "nhiều",
        "nhjeu" to "nhiều",
        "thoj" to "thôi",
        "thoi" to "thôi",
        "viec" to "việc",
        "vjec" to "việc",
        "helo" to "hello",
        "hellp" to "hello",
        "teh" to "the",
        "thw" to "the",
        "amd" to "and",
        "yoi" to "you",
        "ypu" to "you",
        "wiht" to "with",
        "thsi" to "this",
        "thnk" to "thank",
        "thnaks" to "thanks",
        "pleae" to "please",
        "sorru" to "sorry",
        "tomorow" to "tomorrow",
        "becuase" to "because"
    )

    private val coreVocabVi: List<String> = listOf(
        "không", "được", "người", "trong", "nhưng", "những", "chúng", "cũng", "phải",
        "nhiều", "việc", "thời", "gian", "ngày", "hôm", "nay", "mai", "đang", "rồi",
        "cảm", "ơn", "xin", "chào", "bạn", "mình", "anh", "chị", "em", "nhé", "nha",
        "với", "cho", "của", "này", "đây", "kia", "làm", "sao", "thế", "nào", "đâu",
        "biết", "muốn", "cần", "thích", "yêu", "học", "chơi", "ăn", "uống", "ngủ",
        "tiếng", "việt", "nhanh", "chậm", "đẹp", "tốt", "xong", "chưa", "luôn", "quá",
        "thật", "rất", "hơn", "nhất", "mới", "cũ", "nhà", "công", "ty", "tiền", "gửi",
        "nhắn", "tin", "gọi", "điện", "thoại", "máy", "tính", "bàn", "phím", "ứng", "dụng"
    )

    private val coreVocabEn: List<String> = listOf(
        "the", "and", "you", "that", "with", "this", "have", "from", "they", "would",
        "there", "their", "what", "about", "which", "when", "make", "like", "time", "just",
        "know", "take", "people", "into", "year", "your", "good", "some", "could", "them",
        "other", "than", "then", "now", "look", "only", "come", "over", "think", "also",
        "back", "after", "work", "first", "well", "even", "want", "because", "these", "give",
        "hello", "thanks", "please", "sorry", "today", "tomorrow", "meeting", "project",
        "message", "email", "great", "awesome", "keyboard", "android"
    )

    fun keyDistance(a: Char, b: Char): Float {
        val la = stripToBaseAscii(a.lowercaseChar())
        val lb = stripToBaseAscii(b.lowercaseChar())
        if (la == lb) return 0f
        val pa = keyPositions[la] ?: return 4.5f
        val pb = keyPositions[lb] ?: return 4.5f
        return hypot(pa.first - pb.first, pa.second - pb.second)
    }

    /**
     * Suggests a spatial adjacent-key correction for [typedWord] if it appears to contain
     * a 1-character fat-finger slip (substitution or single missing/transposed letter).
     * Returns null if [typedWord] is already a valid known word or too short.
     */
    fun correctAdjacentKeySlip(
        typedWord: String,
        languageMode: LanguageMode,
        learnedWords: Map<String, Int> = emptyMap()
    ): String? {
        val clean = typedWord.trim()
        if (clean.length < 3 || clean.any { it.isDigit() || it == '@' || it == '/' || it == '.' }) {
            return null
        }

        val lower = clean.lowercase()
        val baseLower = lower.map { stripToBaseAscii(it) }.joinToString("")

        // Never "correct" a word already learned or already in our exact vocab
        if (learnedWords.containsKey(lower)) return null

        val candidatePool = buildList {
            if (languageMode != LanguageMode.EN) addAll(coreVocabVi)
            if (languageMode != LanguageMode.VI) addAll(coreVocabEn)
            addAll(learnedWords.keys.filter { it.length >= 3 })
        }.distinct()

        if (candidatePool.any { it.equals(lower, ignoreCase = true) }) {
            return null
        }

        // 1. Direct high-priority slip table (respecting language mode)
        highPrioritySlips[lower]?.let { mapped ->
            val isViWord = mapped.any { it.code > 127 }
            if (!(languageMode == LanguageMode.EN && isViWord)) {
                return matchCase(clean, mapped)
            }
        }

        // 2. Spatial substitution / single missing-char / adjacent transposition scoring
        var bestWord: String? = null
        var bestCost = 1.65f

        for (candidate in candidatePool) {
            val candBase = candidate.lowercase().map { stripToBaseAscii(it) }.joinToString("")
            val lenDiff = kotlin.math.abs(candBase.length - baseLower.length)
            if (lenDiff > 1) continue

            val cost = when {
                candBase.length == baseLower.length -> spatialSubstitutionCost(baseLower, candBase)
                candBase.length == baseLower.length + 1 -> missingCharCost(baseLower, candBase)
                else -> extraCharCost(baseLower, candBase)
            }

            if (cost < bestCost) {
                bestCost = cost
                bestWord = candidate
            }
        }

        return bestWord?.let { matchCase(clean, it) }
    }

    private fun spatialSubstitutionCost(typed: String, target: String): Float {
        var diffs = 0
        var totalCost = 0f
        var i = 0
        while (i < typed.length) {
            if (typed[i] != target[i]) {
                // Check adjacent transposition (e.g. "teh" -> "the")
                if (i + 1 < typed.length && typed[i] == target[i + 1] && typed[i + 1] == target[i]) {
                    diffs++
                    totalCost += 0.85f
                    i += 2
                    continue
                }
                diffs++
                if (diffs > 1) return 99f
                val d = keyDistance(typed[i], target[i])
                if (d > 1.55f) return 99f // Must be a physically adjacent key on QWERTY
                totalCost += d
            }
            i++
        }
        return if (diffs == 1) totalCost else 99f
    }

    private fun missingCharCost(typed: String, target: String): Float {
        // e.g. "helo" -> "hello" (missed double-letter or 1 char)
        var i = 0
        var j = 0
        var misses = 0
        while (i < typed.length && j < target.length) {
            if (typed[i] == target[j]) {
                i++
                j++
            } else {
                misses++
                if (misses > 1) return 99f
                // Bonus if missed char is a duplicate of neighbor (e.g., "helo" -> "hello")
                j++
            }
        }
        return if (misses <= 1) 1.05f else 99f
    }

    private fun extraCharCost(typed: String, target: String): Float {
        // e.g. "helllo" -> "hello" (accidental extra adjacent press)
        var i = 0
        var j = 0
        var extras = 0
        while (i < typed.length && j < target.length) {
            if (typed[i] == target[j]) {
                i++
                j++
            } else {
                extras++
                if (extras > 1) return 99f
                val prevDist = if (i > 0) keyDistance(typed[i], typed[i - 1]) else 2f
                val nextDist = if (i + 1 < typed.length) keyDistance(typed[i], typed[i + 1]) else 2f
                if (minOf(prevDist, nextDist) > 1.5f) return 99f
                i++
            }
        }
        return if (extras <= 1) 1.2f else 99f
    }

    private fun stripToBaseAscii(c: Char): Char = when (c) {
        'à', 'á', 'ả', 'ã', 'ạ', 'ă', 'ằ', 'ắ', 'ẳ', 'ẵ', 'ặ', 'â', 'ầ', 'ấ', 'ẩ', 'ẫ', 'ậ' -> 'a'
        'đ' -> 'd'
        'è', 'é', 'ẻ', 'ẽ', 'ẹ', 'ê', 'ề', 'ế', 'ể', 'ễ', 'ệ' -> 'e'
        'ì', 'í', 'ỉ', 'ĩ', 'ị' -> 'i'
        'ò', 'ó', 'ỏ', 'õ', 'ọ', 'ô', 'ồ', 'ố', 'ổ', 'ỗ', 'ộ', 'ơ', 'ờ', 'ớ', 'ở', 'ỡ', 'ợ' -> 'o'
        'ù', 'ú', 'ủ', 'ũ', 'ụ', 'ư', 'ừ', 'ứ', 'ử', 'ữ', 'ự' -> 'u'
        'ỳ', 'ý', 'ỷ', 'ỹ', 'ỵ' -> 'y'
        else -> c
    }

    private fun matchCase(source: String, target: String): String {
        return when {
            source.length > 1 && source.all { !it.isLetter() || it.isUpperCase() } -> target.uppercase()
            source.firstOrNull()?.isUpperCase() == true -> target.replaceFirstChar { it.uppercase() }
            else -> target
        }
    }
}
