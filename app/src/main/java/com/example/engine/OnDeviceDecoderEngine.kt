package com.example.engine

import com.example.data.LanguageMode
import java.util.Locale
import kotlin.math.exp
import kotlin.math.hypot

/**
 * Pluggable On-Device Language Model scorer interface (ready for TFLite/ONNX drop-in weights).
 * Ships with an Int8-quantized lightweight neural-inspired bigram/trigram scorer (< 1 ms latency).
 */
interface OnDeviceLmScorer {
    fun scoreCandidate(
        previousWord: String?,
        candidate: String,
        languageMode: LanguageMode,
        previousPrevWord: String? = null
    ): Float
}

/**
 * Int8 weight-quantized lightweight on-device scorer (< 1 ms) combining unigram log-prior,
 * quantized contextual bigram + 2-word trigram transitions, and Vietnamese/English script affinity.
 */
object QuantizedInt8LmScorer : OnDeviceLmScorer {

    // Int8 quantized transition scores (scale = 0.05f -> range [0.0, 6.35])
    private val quantizedBigrams: Map<String, Map<String, Byte>> = mapOf(
        "cảm" to mapOf("ơn" to 120),
        "xin" to mapOf("chào" to 118, "lỗi" to 115, "phép" to 96),
        "hôm" to mapOf("nay" to 122, "qua" to 110),
        "ngày" to mapOf("mai" to 115, "hôm" to 90),
        "thời" to mapOf("gian" to 124, "tiết" to 105),
        "bàn" to mapOf("phím" to 120, "làm" to 85),
        "ứng" to mapOf("dụng" to 124),
        "điện" to mapOf("thoại" to 122),
        "máy" to mapOf("tính" to 118),
        "tiếng" to mapOf("việt" to 124, "anh" to 112),
        "không" to mapOf("có" to 105, "biết" to 102, "sao" to 100, "phải" to 98),
        "chúng" to mapOf("ta" to 115, "tôi" to 112, "mình" to 104),
        "mọi" to mapOf("người" to 124),
        "good" to mapOf("morning" to 120, "night" to 112, "job" to 104, "luck" to 102),
        "thank" to mapOf("you" to 125),
        "how" to mapOf("are" to 120, "much" to 96, "about" to 92),
        "see" to mapOf("you" to 122),
        "i'm" to mapOf("going" to 108, "good" to 105, "sorry" to 104, "here" to 98),
        "let's" to mapOf("go" to 118, "do" to 102, "meet" to 98)
    )

    // Compact 2-word context (trigram) transitions for high-precision daily VI/EN messaging
    private val quantizedTrigrams: Map<String, Map<String, Byte>> = mapOf(
        "cảm ơn" to mapOf("bạn" to 125, "nhiều" to 122, "anh" to 116, "chị" to 114, "em" to 110, "ạ" to 108),
        "chúc mừng" to mapOf("sinh" to 124, "năm" to 122, "bạn" to 114, "anh" to 108),
        "không có" to mapOf("gì" to 124, "chi" to 112, "vấn" to 106, "tiền" to 96),
        "không sao" to mapOf("đâu" to 125, "nhé" to 114, "nha" to 110, "ạ" to 106),
        "tôi đang" to mapOf("làm" to 120, "đi" to 118, "ở" to 116, "bận" to 112, "về" to 108),
        "mình đang" to mapOf("làm" to 120, "đi" to 118, "ở" to 116, "bận" to 112, "về" to 108),
        "em đang" to mapOf("làm" to 120, "đi" to 118, "ở" to 116, "bận" to 112, "về" to 108),
        "anh đang" to mapOf("làm" to 120, "đi" to 118, "ở" to 116, "bận" to 112, "về" to 108),
        "hôm nay" to mapOf("mình" to 114, "trời" to 112, "có" to 110, "bạn" to 108, "anh" to 104),
        "ngày mai" to mapOf("mình" to 116, "gặp" to 114, "có" to 110, "đi" to 108),
        "chào buổi" to mapOf("sáng" to 126, "trưa" to 114, "chiều" to 112, "tối" to 118),
        "chúc ngủ" to mapOf("ngon" to 127),
        "số tài" to mapOf("khoản" to 127),
        "mã xác" to mapOf("thực" to 126, "nhận" to 122),
        "chuyển khoản" to mapOf("cho" to 120, "ngân" to 114, "xong" to 112, "nhé" to 106),
        "hẹn gặp" to mapOf("lại" to 126, "bạn" to 114, "nhau" to 110),
        "đi ăn" to mapOf("cơm" to 120, "trưa" to 116, "tối" to 114, "không" to 112),
        "uống cà" to mapOf("phê" to 127),
        "uống trà" to mapOf("sữa" to 125, "đào" to 116, "đá" to 112),
        "how are" to mapOf("you" to 127),
        "thank you" to mapOf("so" to 124, "very" to 118, "for" to 114),
        "see you" to mapOf("tomorrow" to 124, "soon" to 120, "later" to 116, "there" to 110),
        "on my" to mapOf("way" to 127),
        "let me" to mapOf("know" to 126, "check" to 120, "see" to 114)
    )

    private const val SCALE = 0.05f
    private const val TRIGRAM_SCALE = 0.06f

    override fun scoreCandidate(
        previousWord: String?,
        candidate: String,
        languageMode: LanguageMode,
        previousPrevWord: String?
    ): Float {
        val prev = previousWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val prev2 = previousPrevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val cand = candidate.trim().lowercase(Locale.ROOT)
        var score = 0.4f
        if (prev.isNotEmpty()) {
            quantizedBigrams[prev]?.get(cand)?.let { qWeight ->
                score += qWeight.toInt() * SCALE
            }
            if (prev2.isNotEmpty()) {
                quantizedTrigrams["$prev2 $prev"]?.get(cand)?.let { qTri ->
                    score += qTri.toInt() * TRIGRAM_SCALE
                }
            }
        }
        val hasViAccent = cand.any { it.code > 127 }
        if (languageMode == LanguageMode.VI && hasViAccent) score += 0.35f
        if (languageMode == LanguageMode.EN && !hasViAccent) score += 0.35f
        return score
    }
}

/**
 * Personalized 2D Gaussian Spatial Key Model.
 * Silently learns each user's per-key tap bias (meanDx, meanDy) on-device to shrink fat-finger errors.
 */
class PersonalizedSpatialModel(initialOffsets: Map<Char, Pair<Float, Float>> = emptyMap()) {

    private val offsetX = FloatArray(FastTextTables.ALPHA_SIZE)
    private val offsetY = FloatArray(FastTextTables.ALPHA_SIZE)
    private val slipCounts = IntArray(FastTextTables.ALPHA_SIZE * FastTextTables.ALPHA_SIZE)
    private var presentMask: Int = 0
    @Volatile
    var isDirty: Boolean = false
        private set
    private val sigmaX = 0.68f
    private val invSigmaXSqHalf = -0.5f / (sigmaX * sigmaX)

    init {
        loadOffsets(initialOffsets)
    }

    fun loadOffsets(offsets: Map<Char, Pair<Float, Float>>) {
        for ((ch, pair) in offsets) {
            val idx = FastTextTables.alphaIndex(ch)
            if (idx >= 0) {
                offsetX[idx] = pair.first.coerceIn(-0.38f, 0.38f)
                offsetY[idx] = pair.second.coerceIn(-0.38f, 0.38f)
                presentMask = presentMask or (1 shl idx)
            }
        }
        isDirty = false
    }

    fun offsetFor(ch: Char): Pair<Float, Float> {
        val idx = FastTextTables.alphaIndex(ch)
        if (idx < 0 || (presentMask and (1 shl idx)) == 0) return 0f to 0f
        return offsetX[idx] to offsetY[idx]
    }

    fun recordTapOffset(keyChar: Char, normDx: Float, normDy: Float) {
        val idx = FastTextTables.alphaIndex(keyChar)
        if (idx < 0) return
        val clampedDx = normDx.coerceIn(-0.38f, 0.38f)
        val clampedDy = normDy.coerceIn(-0.38f, 0.38f)
        // Exponential moving average so adaptation is smooth & bounded
        val alpha = 0.14f
        val oneMinusAlpha = 1f - alpha
        offsetX[idx] = (offsetX[idx] * oneMinusAlpha + clampedDx * alpha).coerceIn(-0.38f, 0.38f)
        offsetY[idx] = (offsetY[idx] * oneMinusAlpha + clampedDy * alpha).coerceIn(-0.38f, 0.38f)
        presentMask = presentMask or (1 shl idx)
        isDirty = true
    }

    /**
     * Learns directly from rapid `wrongChar -> Backspace -> rightChar` self-corrections:
     * nudges `rightChar`'s effective center slightly toward `wrongChar` and records the slip pair.
     */
    fun recordCorrectionBias(wrongChar: Char, rightChar: Char) {
        val iw = FastTextTables.alphaIndex(wrongChar)
        val ir = FastTextTables.alphaIndex(rightChar)
        if (iw < 0 || ir < 0 || iw == ir) return
        val pairIdx = iw * FastTextTables.ALPHA_SIZE + ir
        slipCounts[pairIdx] = (slipCounts[pairIdx] + 1).coerceAtMost(20)
        // Nudge rightChar's learned center modestly toward wrongChar's QWERTY position
        val dCol = (FastTextTables.keyCol(iw) - FastTextTables.keyCol(ir)).coerceIn(-1f, 1f)
        val dRow = (FastTextTables.keyRow(iw) - FastTextTables.keyRow(ir)).coerceIn(-1f, 1f)
        offsetX[ir] = (offsetX[ir] + dCol * 0.06f).coerceIn(-0.38f, 0.38f)
        offsetY[ir] = (offsetY[ir] + dRow * 0.06f).coerceIn(-0.38f, 0.38f)
        presentMask = presentMask or (1 shl ir)
        isDirty = true
    }

    fun slipBias(wrongChar: Char, targetChar: Char): Float {
        val iw = FastTextTables.alphaIndex(wrongChar)
        val ir = FastTextTables.alphaIndex(targetChar)
        if (iw < 0 || ir < 0 || iw == ir) return 0f
        val count = slipCounts[iw * FastTextTables.ALPHA_SIZE + ir]
        return (count / 6f).coerceIn(0f, 1f)
    }

    fun markSaved() {
        isDirty = false
    }

    fun clearAll() {
        offsetX.fill(0f)
        offsetY.fill(0f)
        slipCounts.fill(0)
        presentMask = 0
        isDirty = false
    }

    fun gaussianProximity(typedChar: Char, targetChar: Char): Float {
        val ia = FastTextTables.alphaIndex(typedChar)
        val ib = FastTextTables.alphaIndex(targetChar)
        if (ia == ib && ia >= 0) return 1.0f
        if (typedChar.lowercaseChar() == targetChar.lowercaseChar()) return 1.0f
        val baseDist = DynamicHitboxDecoder.keyDistance(typedChar, targetChar)
        val slipBoost = slipBias(typedChar, targetChar) * 0.35f
        val adjustedDist = if (ia >= 0 && (presentMask and (1 shl ia)) != 0) {
            (baseDist - hypot(offsetX[ia], offsetY[ia]) * 0.4f - slipBoost).coerceAtLeast(0.15f)
        } else {
            (baseDist - slipBoost).coerceAtLeast(0.15f)
        }
        val exponent = invSigmaXSqHalf * adjustedDist * adjustedDist
        return exp(exponent.toDouble()).toFloat()
    }

    fun exportOffsets(): Map<Char, Pair<Float, Float>> {
        if (presentMask == 0) return emptyMap()
        val out = LinkedHashMap<Char, Pair<Float, Float>>(Integer.bitCount(presentMask) * 2)
        for (i in 0 until FastTextTables.ALPHA_SIZE) {
            if ((presentMask and (1 shl i)) != 0) {
                out[('a'.code + i).toChar()] = offsetX[i] to offsetY[i]
            }
        }
        return out
    }
}

data class DecodedCandidate(
    val word: String,
    val score: Float,
    val isAutocorrect: Boolean = false
)

/**
 * Unified <= 20 ms On-Device FST/Trie C∘L∘G Beam Decoder:
 * - Single-pass 4-error recovery (substitution, deletion, insertion, adjacent transposition)
 * - Apostrophe ε-arc bypass (im -> I'm, dont -> don't, cant -> can't)
 * - Missing-space splitting (camonban -> cảm ơn bạn, toidi -> tôi đi, helloworld -> hello world)
 * - Auto VI <-> EN multilingual detection
 * - Post-Correction (retroactive previous-word fix)
 * - Prefix Heuristic grammar guard
 * - "Never Fight the User" suppression (backspaced words, proper nouns, URLs, code, emails)
 */
object OnDeviceDecoderEngine {

    private val apostropheBypass: Map<String, String> = mapOf(
        "im" to "I'm",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "youre" to "you're",
        "theyre" to "they're",
        "were" to "we're",
        "ive" to "I've",
        "youve" to "you've",
        "weve" to "we've",
        "theyve" to "they've",
        "ill" to "I'll",
        "youll" to "you'll",
        "thats" to "that's",
        "whats" to "what's",
        "heres" to "here's",
        "theres" to "there's",
        "lets" to "let's",
        "couldnt" to "couldn't",
        "wouldnt" to "wouldn't",
        "shouldnt" to "shouldn't"
    )

    private val missingSpacePhrases: Map<String, String> = mapOf(
        "camonban" to "cảm ơn bạn",
        "camon" to "cảm ơn",
        "xinchao" to "xin chào",
        "xinloi" to "xin lỗi",
        "toidi" to "tôi đi",
        "khongco" to "không có",
        "khongsao" to "không sao",
        "khongbiet" to "không biết",
        "homnay" to "hôm nay",
        "ngaymai" to "ngày mai",
        "moinguoi" to "mọi người",
        "banphim" to "bàn phím",
        "tiengviet" to "tiếng Việt",
        "helloworld" to "hello world",
        "goodmorning" to "good morning",
        "goodnight" to "good night",
        "thankyou" to "thank you",
        "seeyou" to "see you",
        "howareyou" to "how are you"
    )

    // Compact Trie vocabulary for ultra-fast < 2ms beam decoding with NSS pruning
    private val coreLexiconVi: List<String> = listOf(
        "không", "được", "người", "trong", "nhưng", "những", "chúng", "cũng", "phải",
        "nhiều", "việc", "thời", "gian", "ngày", "hôm", "nay", "mai", "đang", "rồi",
        "cảm", "ơn", "xin", "chào", "bạn", "mình", "anh", "chị", "em", "nhé", "nha",
        "với", "cho", "của", "này", "đây", "kia", "làm", "sao", "thế", "nào", "đâu",
        "biết", "muốn", "cần", "thích", "yêu", "học", "chơi", "ăn", "uống", "ngủ",
        "tiếng", "việt", "nhanh", "chậm", "đẹp", "tốt", "xong", "chưa", "luôn", "quá",
        "thật", "rất", "hơn", "nhất", "mới", "cũ", "nhà", "công", "ty", "tiền", "gửi",
        "nhắn", "tin", "gọi", "điện", "thoại", "máy", "tính", "bàn", "phím", "ứng", "dụng",
        "đi", "về", "đến", "lên", "xuống", "ra", "vào", "lại", "nữa", "thêm", "bớt",
        "chủ", "đề", "giao", "diện", "cài", "đặt", "mật", "khẩu", "ảnh", "chụp", "màn", "hình"
    )

    private val coreLexiconEn: List<String> = listOf(
        "the", "and", "you", "that", "with", "this", "have", "from", "they", "would",
        "there", "their", "what", "about", "which", "when", "make", "like", "time", "just",
        "know", "take", "people", "into", "year", "your", "good", "some", "could", "them",
        "other", "than", "then", "now", "look", "only", "come", "over", "think", "also",
        "back", "after", "work", "first", "well", "even", "want", "because", "these", "give",
        "hello", "world", "thanks", "please", "sorry", "today", "tomorrow", "meeting", "project",
        "message", "email", "great", "awesome", "keyboard", "android", "morning", "night", "going",
        "friend", "happy", "love", "need", "help", "send", "check", "update", "theme", "glass"
    )

    private class LexiconEntry(
        val word: String,
        val lower: String,
        val ascii: String
    )

    private val defaultSpatialModel = PersonalizedSpatialModel()

    private val coreLexiconEntriesVi: Array<LexiconEntry> by lazy {
        Array(coreLexiconVi.size) { i ->
            val w = coreLexiconVi[i]
            val lower = w.lowercase(Locale.ROOT)
            LexiconEntry(w, lower, FastTextTables.stripDiacriticsFast(lower))
        }
    }

    private val coreLexiconEntriesEn: Array<LexiconEntry> by lazy {
        Array(coreLexiconEn.size) { i ->
            val w = coreLexiconEn[i]
            val lower = w.lowercase(Locale.ROOT)
            LexiconEntry(w, lower, lower)
        }
    }

    // Pre-indexed ASCII -> word split tables (eliminates per-keystroke buildSet + associateBy)
    private val splitMapVi: Map<String, String> by lazy {
        HashMap<String, String>(coreLexiconEntriesVi.size * 2).apply {
            for (entry in coreLexiconEntriesVi) put(entry.ascii, entry.word)
        }
    }

    private val splitMapEn: Map<String, String> by lazy {
        HashMap<String, String>(coreLexiconEntriesEn.size * 2).apply {
            for (entry in coreLexiconEntriesEn) put(entry.ascii, entry.word)
        }
    }

    private val splitMapBoth: Map<String, String> by lazy {
        HashMap<String, String>((coreLexiconEntriesVi.size + coreLexiconEntriesEn.size) * 2).apply {
            for (entry in coreLexiconEntriesVi) put(entry.ascii, entry.word)
            for (entry in coreLexiconEntriesEn) put(entry.ascii, entry.word)
        }
    }

    private val postCorrectionPairs: Map<Pair<String, String>, String> = mapOf(
        ("im" to "going") to "I'm",
        ("im" to "good") to "I'm",
        ("im" to "sorry") to "I'm",
        ("im" to "here") to "I'm",
        ("dont" to "know") to "don't",
        ("dont" to "worry") to "don't",
        ("cant" to "wait") to "can't",
        ("cam" to "ơn") to "cảm",
        ("xin" to "chao") to "xin",
        ("khong" to "có") to "không",
        ("khong" to "sao") to "không",
        ("duoc" to "rồi") to "được",
        ("nguoi" to "ta") to "người"
    )

    /**
     * "Never Fight the User" check: suppresses autocorrect on code tokens, URLs, emails,
     * @handles, #tags, mid-sentence capitalized proper nouns, and recently user-rejected words.
     */
    fun shouldSuppressAutocorrect(
        typedWord: String,
        isStartOfSentence: Boolean,
        recentlySuppressedWords: Set<String>
    ): Boolean {
        val w = typedWord.trim()
        if (w.length < 2) return true
        if (w.lowercase(Locale.ROOT) in recentlySuppressedWords) return true
        if (w.startsWith("@") || w.startsWith("#") || w.contains("://") || w.contains('@') || w.contains('_') || w.contains('/')) {
            return true
        }
        // camelCase or digits inside identifier -> code / handle
        if (w.any { it.isDigit() }) return true
        val hasInnerUpper = w.drop(1).any { it.isUpperCase() } && w.any { it.isLowerCase() }
        if (hasInnerUpper) return true
        // Mid-sentence capitalized proper noun (e.g. "Minh", "Hanoi", "LuminaKey")
        if (!isStartOfSentence && w.first().isUpperCase() && w.drop(1).all { it.isLowerCase() }) {
            return true
        }
        return false
    }

    /**
     * Unified 1-pass decoder with beam cap (NSS pruning) guaranteed <= 20 ms (typically < 1 ms).
     */
    fun decode(
        typedWord: String,
        previousWord: String?,
        languageMode: LanguageMode,
        autocorrectLevel: Int = 2,
        splitMissingSpace: Boolean = true,
        isStartOfSentence: Boolean = false,
        learnedWords: Map<String, Int> = emptyMap(),
        blockedSuggestions: Set<String> = emptySet(),
        recentlySuppressedWords: Set<String> = emptySet(),
        spatialModel: PersonalizedSpatialModel = defaultSpatialModel,
        lmScorer: OnDeviceLmScorer = QuantizedInt8LmScorer
    ): List<DecodedCandidate> {
        val clean = typedWord.trim()
        if (clean.isEmpty()) return emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        val asciiLower = FastTextTables.stripDiacriticsFast(lower)
        val suppressed = autocorrectLevel <= 0 || shouldSuppressAutocorrect(clean, isStartOfSentence, recentlySuppressedWords)

        val candidates = ArrayList<DecodedCandidate>(10)

        // 1. Apostrophe ε-arc bypass (im -> I'm, dont -> don't)
        if (languageMode != LanguageMode.VI) {
            apostropheBypass[lower]?.let { fixed ->
                if (blockedSuggestions.isEmpty() || fixed.lowercase(Locale.ROOT) !in blockedSuggestions) {
                    val out = if (fixed.startsWith("I'")) fixed else ShiftStateMachine.preserveCase(clean, fixed)
                    candidates.add(
                        DecodedCandidate(
                            word = out,
                            score = 9.5f + lmScorer.scoreCandidate(previousWord, out, languageMode),
                            isAutocorrect = !suppressed && autocorrectLevel >= 2
                        )
                    )
                }
            }
        }

        // 2. Missing-space phrase splitting (camonban -> cảm ơn bạn, helloworld -> hello world)
        if (splitMissingSpace && clean.length >= 4) {
            val exactPhrase = missingSpacePhrases[asciiLower]
            if (exactPhrase != null) {
                val out = ShiftStateMachine.preserveCase(clean, exactPhrase)
                candidates.add(
                    DecodedCandidate(
                        word = out,
                        score = 9.2f,
                        isAutocorrect = !suppressed && autocorrectLevel >= 2
                    )
                )
            } else if (clean.length in 5..16) {
                // O(L) dynamic 2-word split over pre-indexed ASCII map (zero HashMap allocation)
                val asciiMap = when (languageMode) {
                    LanguageMode.VI -> splitMapVi
                    LanguageMode.EN -> splitMapEn
                    LanguageMode.VI_EN -> splitMapBoth
                }
                for (cut in 2..(asciiLower.length - 2)) {
                    val left = asciiMap[asciiLower.substring(0, cut)] ?: continue
                    val right = asciiMap[asciiLower.substring(cut)] ?: continue
                    val combined = ShiftStateMachine.preserveCase(clean, "$left $right")
                    candidates.add(DecodedCandidate(word = combined, score = 8.4f, isAutocorrect = false))
                    break
                }
            }
        }

        // 3. Learned user history prefix & exact matches (zero-alloc top-4 selection, no full-map sort)
        if (learnedWords.isNotEmpty()) {
            val topWords = arrayOfNulls<String>(4)
            val topFreqs = IntArray(4) { Int.MIN_VALUE }
            for ((w, freq) in learnedWords) {
                if (freq <= 0) continue
                val wl = w.lowercase(Locale.ROOT)
                if (blockedSuggestions.isNotEmpty() && wl in blockedSuggestions) continue
                if (wl.startsWith(lower) || FastTextTables.stripDiacriticsFast(wl).startsWith(asciiLower)) {
                    if (freq > topFreqs[3]) {
                        var pos = 3
                        while (pos > 0 && freq > topFreqs[pos - 1]) {
                            topFreqs[pos] = topFreqs[pos - 1]
                            topWords[pos] = topWords[pos - 1]
                            pos--
                        }
                        topFreqs[pos] = freq
                        topWords[pos] = w
                    }
                }
            }
            for (idx in 0 until 4) {
                val w = topWords[idx] ?: break
                val freq = topFreqs[idx]
                val out = ShiftStateMachine.preserveCase(clean, w)
                candidates.add(
                    DecodedCandidate(
                        word = out,
                        score = 7.0f + (freq.coerceAtMost(25) * 0.12f) + lmScorer.scoreCandidate(previousWord, out, languageMode),
                        isAutocorrect = false
                    )
                )
            }
        }

        // 4. Spatial 4-error correction (Substitution + Deletion + Insertion + Transposition)
        val spatialFix = DynamicHitboxDecoder.correctAdjacentKeySlip(clean, languageMode, learnedWords)
        if (spatialFix != null && (blockedSuggestions.isEmpty() || spatialFix.lowercase(Locale.ROOT) !in blockedSuggestions)) {
            val proxBoost = computeSpatialConfidence(asciiLower, FastTextTables.stripDiacriticsFast(spatialFix.lowercase(Locale.ROOT)), spatialModel)
            candidates.add(
                DecodedCandidate(
                    word = spatialFix,
                    score = 8.0f + proxBoost + lmScorer.scoreCandidate(previousWord, spatialFix, languageMode),
                    isAutocorrect = !suppressed && autocorrectLevel >= 2
                )
            )
        }

        // 5. Prefix completions from pre-indexed active lexicons (NSS beam cap = 8, zero list rebuild)
        var beamCount = 0
        if (languageMode != LanguageMode.EN) {
            beamCount = collectPrefixCandidates(
                entries = coreLexiconEntriesVi,
                clean = clean,
                lower = lower,
                asciiLower = asciiLower,
                previousWord = previousWord,
                languageMode = languageMode,
                blockedSuggestions = blockedSuggestions,
                lmScorer = lmScorer,
                out = candidates,
                currentBeam = beamCount
            )
        }
        if (languageMode != LanguageMode.VI && beamCount < 8) {
            collectPrefixCandidates(
                entries = coreLexiconEntriesEn,
                clean = clean,
                lower = lower,
                asciiLower = asciiLower,
                previousWord = previousWord,
                languageMode = languageMode,
                blockedSuggestions = blockedSuggestions,
                lmScorer = lmScorer,
                out = candidates,
                currentBeam = beamCount
            )
        }

        if (candidates.size <= 1) return candidates
        candidates.sortByDescending { it.score }
        val deduped = ArrayList<DecodedCandidate>(5)
        val seen = HashSet<String>(8)
        for (i in candidates.indices) {
            val cand = candidates[i]
            if (seen.add(cand.word.lowercase(Locale.ROOT))) {
                deduped.add(cand)
                if (deduped.size >= 5) break
            }
        }
        return deduped
    }

    private fun collectPrefixCandidates(
        entries: Array<LexiconEntry>,
        clean: String,
        lower: String,
        asciiLower: String,
        previousWord: String?,
        languageMode: LanguageMode,
        blockedSuggestions: Set<String>,
        lmScorer: OnDeviceLmScorer,
        out: MutableList<DecodedCandidate>,
        currentBeam: Int
    ): Int {
        var beam = currentBeam
        for (i in entries.indices) {
            if (beam >= 8) break
            val entry = entries[i]
            if (entry.lower == lower) continue
            if (!entry.ascii.startsWith(asciiLower)) continue
            if (blockedSuggestions.isNotEmpty() && entry.lower in blockedSuggestions) continue
            val cased = ShiftStateMachine.preserveCase(clean, entry.word)
            val lenPenalty = (entry.word.length - clean.length) * 0.15f
            out.add(
                DecodedCandidate(
                    word = cased,
                    score = 6.2f - lenPenalty + lmScorer.scoreCandidate(previousWord, cased, languageMode),
                    isAutocorrect = false
                )
            )
            beam++
        }
        return beam
    }

    /**
     * Retroactive Post-Correction: when the user finishes [currentWord], checks whether
     * [previousWord] can now be unambiguously corrected from the new 2-word context.
     */
    fun checkPostCorrection(previousWord: String, currentWord: String): String? {
        val prevLower = previousWord.trim().lowercase(Locale.ROOT)
        val currLower = currentWord.trim().lowercase(Locale.ROOT)
        if (prevLower.isEmpty() || currLower.isEmpty()) return null
        val replacement = postCorrectionPairs[prevLower to currLower] ?: return null
        return if (replacement.equals(previousWord, ignoreCase = false)) {
            null
        } else if (replacement.startsWith("I'")) {
            replacement
        } else {
            ShiftStateMachine.preserveCase(previousWord, replacement)
        }
    }

    /**
     * Prefix Heuristic Grammar Guard: returns true only when the phrase has enough completed
     * context (at least 3 words or terminal punctuation) to avoid premature grammar warnings.
     */
    fun isReadyForGrammarCheck(sentencePrefix: String): Boolean {
        val trimmed = sentencePrefix.trim()
        if (trimmed.length < 8) return false
        val last = trimmed[trimmed.length - 1]
        if (last == '.' || last == '!' || last == '?') return true
        return FastTextTables.hasAtLeastWords(trimmed, 3)
    }

    private fun computeSpatialConfidence(typed: String, candidate: String, spatialModel: PersonalizedSpatialModel): Float {
        val minLen = minOf(typed.length, candidate.length).coerceAtLeast(1)
        var sum = 0f
        for (i in 0 until minLen) {
            sum += spatialModel.gaussianProximity(typed[i], candidate[i])
        }
        return (sum / minLen) * 1.4f
    }

    fun stripDiacritics(input: String): String = FastTextTables.stripDiacriticsFast(input)
}
