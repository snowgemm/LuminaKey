package com.example.engine

import com.example.data.LanguageMode
import java.util.Locale

/**
 * Gboard-inspired Dynamic Hitbox Spatial Decoder.
 *
 * Uses a precomputed 26x26 flat QWERTY key-distance matrix to catch adjacent-key
 * fat-finger slips (e.g., "khpng" -> "không", "dupc" -> "được", "ngupi" -> "người", "helo" -> "hello")
 * without interfering with valid words or intentional slang.
 */
object DynamicHitboxDecoder {

    // Only unmistakable impossible-letter fat-finger slips (NEVER valid unaccented Vietnamese words or slang!)
    private val highPrioritySlips: Map<String, String> = mapOf(
        "khpng" to "không",
        "khomg" to "không",
        "khpnh" to "không",
        "dupc" to "được",
        "ngupi" to "người",
        "ngươj" to "người",
        "nhumg" to "nhưng",
        "trpng" to "trong",
        "tromg" to "trong",
        "chumg" to "chúng",
        "nhjeu" to "nhiều",
        "thoj" to "thôi",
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

    private val coreVocabEnSet: Set<String> by lazy {
        HashSet<String>(coreVocabEn.size * 2).apply {
            for (i in coreVocabEn.indices) add(coreVocabEn[i].lowercase(Locale.ROOT))
        }
    }

    // Pre-indexed by word length (0..16) so exact-length spatial checks touch only same-length entries
    private val coreVocabEnByLength: Array<Array<String>> by lazy {
        val grouped = Array(17) { ArrayList<String>() }
        for (i in coreVocabEn.indices) {
            val w = coreVocabEn[i].lowercase(Locale.ROOT)
            if (w.length in 5..16) grouped[w.length].add(w)
        }
        Array(17) { len -> grouped[len].toTypedArray() }
    }

    fun keyDistance(a: Char, b: Char): Float = FastTextTables.hitboxDistance(a, b)

    /**
     * Suggests a spatial adjacent-key correction ONLY for unmistakable fat-finger slips
     * (e.g. "khpng" -> "không", "dupc" -> "được", "helo" -> "hello") so normal Vietnamese
     * words, diacritic words, slang, and short words are NEVER mangled.
     */
    fun correctAdjacentKeySlip(
        typedWord: String,
        languageMode: LanguageMode,
        learnedWords: Map<String, Int> = emptyMap()
    ): String? {
        val clean = typedWord.trim()
        val len = clean.length
        if (len < 3) return null
        var hasNonAscii = false
        for (i in 0 until len) {
            val c = clean[i]
            if (c.isDigit() || c == '@' || c == '/' || c == '.') return null
            if (c.code > 127) hasNonAscii = true
        }

        val lower = clean.lowercase(Locale.ROOT)

        // Never "correct" a word already learned
        if (learnedWords.isNotEmpty() && learnedWords.containsKey(lower)) return null

        // 1. Direct high-priority slip table (only impossible-letter typos, respecting language mode)
        highPrioritySlips[lower]?.let { mapped ->
            var isViWord = false
            for (i in 0 until mapped.length) {
                if (mapped[i].code > 127) {
                    isViWord = true
                    break
                }
            }
            if (!(languageMode == LanguageMode.EN && isViWord)) {
                return matchCase(clean, mapped)
            }
        }

        // 2. Never fuzzy-replace words that already have Vietnamese diacritics (user typed Telex/VNI intentionally!)
        if (hasNonAscii) return null

        // Never replace words that are already valid in Vietnamese or English dictionaries
        if (lower in coreVocabEnSet ||
            OfflineLexiconStore.isKnownEnglishWord(lower) ||
            OfflineLexiconStore.isKnownVietnameseWord(lower)
        ) {
            return null
        }

        val baseLower = FastTextTables.stripDiacriticsFast(lower)
        var bestWord: String? = null
        var bestCost = 1.18f

        // 3. Vietnamese adjacent-key slip recovery against top-ranked CSR OfflineLexiconStore entries (len >= 4)
        if (languageMode != LanguageMode.EN && baseLower.length >= 4) {
            val snap = OfflineLexiconStore.snapshot
            if (snap != null && baseLower.length <= OfflineLexiconStore.MAX_LEN_BUCKET) {
                val start = snap.viLenOffsets[baseLower.length]
                val end = snap.viLenOffsets[baseLower.length + 1]
                val ids = snap.viLenIds
                val asciis = snap.viAscii
                val words = snap.viWords
                for (p in start until end) {
                    val id = ids[p]
                    if (id > 3000) break
                    val cost = spatialSubstitutionCost(baseLower, asciis[id])
                    if (cost < bestCost) {
                        bestCost = cost
                        bestWord = words[id]
                    }
                }
            }
        }

        // 4. English adjacent-key slip recovery (core + top-ranked CSR OfflineLexiconStore)
        if ((languageMode != LanguageMode.VI || bestWord == null) && baseLower.length >= 4) {
            if (baseLower.length < coreVocabEnByLength.size) {
                val bucket = coreVocabEnByLength[baseLower.length]
                for (i in bucket.indices) {
                    val candBase = bucket[i]
                    val cost = spatialSubstitutionCost(baseLower, candBase)
                    if (cost < bestCost) {
                        bestCost = cost
                        bestWord = candBase
                    }
                }
            }
            val snap = OfflineLexiconStore.snapshot
            if (snap != null && baseLower.length <= OfflineLexiconStore.MAX_LEN_BUCKET) {
                val start = snap.enLenOffsets[baseLower.length]
                val end = (start + 900).coerceAtMost(snap.enLenOffsets[baseLower.length + 1])
                val ids = snap.enLenIds
                val lowers = snap.enLower
                for (p in start until end) {
                    val candBase = lowers[ids[p]]
                    val cost = spatialSubstitutionCost(baseLower, candBase)
                    if (cost < bestCost) {
                        bestCost = cost
                        bestWord = candBase
                    }
                }
            }
        }

        if (learnedWords.isNotEmpty()) {
            for (candidate in learnedWords.keys) {
                if (candidate.length != baseLower.length) continue
                val candBase = FastTextTables.stripDiacriticsFast(candidate.lowercase(Locale.ROOT))
                if (candBase == lower) return null
                val cost = spatialSubstitutionCost(baseLower, candBase)
                if (cost < bestCost) {
                    bestCost = cost
                    bestWord = candidate
                }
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
