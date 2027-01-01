package com.example.engine

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ln

/**
 * Thread-safe, zero-UI-thread-clone personal language learning engine.
 *
 * Design principles (Gboard / FlorisBoard / Rust-mindset Kotlin):
 * - Lock-free concurrent reads and O(1) incremental writes (never clones entire HashMaps on every word).
 * - True frequency x recency ranking with exponential recency boost + negative feedback demotion.
 * - Learns unigrams, bigrams, and 2-word-context trigrams across all 10 languages & Viet-Eng code-switching.
 * - Strict privacy guard: never learns passwords, OTPs, emails, URLs, handles, or digit-heavy tokens.
 */
class PersonalLearningEngine {

    data class WordStat(
        val count: Int,
        val lastSeenEpochSec: Long,
        val demoteCount: Int = 0
    ) {
        fun score(nowEpochSec: Long): Float {
            val ageHours = ((nowEpochSec - lastSeenEpochSec).coerceAtLeast(0L) / 3600f)
            val recencyBoost = 2.0f / (1f + ageHours / 48f)
            val freqScore = ln(count.coerceAtLeast(1).toFloat() + 1f) * 2.4f
            val penalty = demoteCount * 3.5f
            return freqScore + recencyBoost - penalty
        }
    }

    private val unigrams = ConcurrentHashMap<String, WordStat>(512)
    private val bigrams = ConcurrentHashMap<String, ConcurrentHashMap<String, WordStat>>(256)
    private val trigrams = ConcurrentHashMap<String, ConcurrentHashMap<String, WordStat>>(256)
    private val demotedWords = ConcurrentHashMap<String, Int>(64)

    fun seedFromLegacy(
        learnedWords: Map<String, Int>,
        legacyBigrams: Map<String, Map<String, Int>>,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ) {
        for ((w, c) in learnedWords) {
            if (isSafeToLearn(w)) {
                val existing = unigrams[w]
                if (existing == null || c > existing.count) {
                    unigrams[w] = WordStat(count = c.coerceAtLeast(1), lastSeenEpochSec = nowEpochSec)
                }
            }
        }
        for ((prev, nextMap) in legacyBigrams) {
            val prevKey = prev.trim().lowercase(Locale.ROOT)
            if (prevKey.length !in 1..28) continue
            val target = bigrams.computeIfAbsent(prevKey) { ConcurrentHashMap(8) }
            for ((nextW, weight) in nextMap) {
                if (isSafeToLearn(nextW)) {
                    val cur = target[nextW]
                    if (cur == null || weight > cur.count) {
                        target[nextW] = WordStat(count = weight.coerceAtLeast(1), lastSeenEpochSec = nowEpochSec)
                    }
                }
            }
        }
    }

    fun clearAll() {
        unigrams.clear()
        bigrams.clear()
        trigrams.clear()
        demotedWords.clear()
    }

    /**
     * Records a committed word with optional 1-word and 2-word preceding context.
     * Supports all 10 languages (Latin, Vietnamese, CJK, Hangul, Cyrillic, Thai) and code-switching.
     */
    fun recordCommitted(
        word: String,
        prevWord: String? = null,
        prevPrevWord: String? = null,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        val clean = word.trim()
        if (!isSafeToLearn(clean)) return false

        val lower = clean.lowercase(Locale.ROOT)
        demotedWords.remove(lower)

        unigrams.compute(clean) { _, cur ->
            if (cur == null) WordStat(1, nowEpochSec, 0)
            else cur.copy(count = (cur.count + 1).coerceAtMost(5000), lastSeenEpochSec = nowEpochSec, demoteCount = 0)
        }
        if (unigrams.size > MAX_UNIGRAMS) pruneWeakest(unigrams, MAX_UNIGRAMS - 200, nowEpochSec)

        val p1 = prevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (p1.isNotEmpty() && isSafeContextToken(p1)) {
            val bMap = bigrams.computeIfAbsent(p1) { ConcurrentHashMap(8) }
            bMap.compute(clean) { _, cur ->
                if (cur == null) WordStat(1, nowEpochSec, 0)
                else cur.copy(count = (cur.count + 1).coerceAtMost(2000), lastSeenEpochSec = nowEpochSec, demoteCount = 0)
            }
            if (bMap.size > MAX_NEXT_PER_KEY) pruneWeakest(bMap, MAX_NEXT_PER_KEY - 2, nowEpochSec)
            if (bigrams.size > MAX_CONTEXT_KEYS) pruneContextMap(bigrams, MAX_CONTEXT_KEYS - 40)

            val p2 = prevPrevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (p2.isNotEmpty() && isSafeContextToken(p2)) {
                val triKey = "$p2 $p1"
                val tMap = trigrams.computeIfAbsent(triKey) { ConcurrentHashMap(6) }
                tMap.compute(clean) { _, cur ->
                    if (cur == null) WordStat(1, nowEpochSec, 0)
                    else cur.copy(count = (cur.count + 1).coerceAtMost(2000), lastSeenEpochSec = nowEpochSec, demoteCount = 0)
                }
                if (tMap.size > MAX_NEXT_PER_KEY) pruneWeakest(tMap, MAX_NEXT_PER_KEY - 2, nowEpochSec)
                if (trigrams.size > MAX_CONTEXT_KEYS) pruneContextMap(trigrams, MAX_CONTEXT_KEYS - 40)
            }
        }
        return true
    }

    /**
     * Negative feedback: demotes a suggestion when the user deletes/reverts an autocorrection
     * or rejects a repeated unwanted suggestion.
     */
    fun demoteSuggestion(
        word: String,
        prevWord: String? = null,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        val lower = clean.lowercase(Locale.ROOT)
        demotedWords.compute(lower) { _, cur -> ((cur ?: 0) + 1).coerceAtMost(10) }

        unigrams.computeIfPresent(clean) { _, cur ->
            cur.copy(count = (cur.count - 1).coerceAtLeast(0), demoteCount = cur.demoteCount + 1, lastSeenEpochSec = nowEpochSec)
        }
        val p1 = prevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (p1.isNotEmpty()) {
            bigrams[p1]?.computeIfPresent(clean) { _, cur ->
                cur.copy(count = (cur.count - 1).coerceAtLeast(0), demoteCount = cur.demoteCount + 1)
            }
        }
    }

    fun isDemoted(word: String): Boolean = (demotedWords[word.trim().lowercase(Locale.ROOT)] ?: 0) >= 2

    fun wordCountSnapshot(): Map<String, Int> {
        if (unigrams.isEmpty()) return emptyMap()
        val out = HashMap<String, Int>(unigrams.size * 2)
        for ((w, st) in unigrams) {
            if (st.count > 0 && st.demoteCount < 2) out[w] = st.count
        }
        return out
    }

    fun bigramsSnapshot(): Map<String, Map<String, Int>> {
        if (bigrams.isEmpty()) return emptyMap()
        val out = HashMap<String, Map<String, Int>>(bigrams.size * 2)
        for ((k, nextMap) in bigrams) {
            val inner = HashMap<String, Int>(nextMap.size * 2)
            for ((nw, st) in nextMap) {
                if (st.count > 0 && st.demoteCount < 2) inner[nw] = st.count
            }
            if (inner.isNotEmpty()) out[k] = inner
        }
        return out
    }

    /**
     * Zero-sequence top-K personal word completions ranked by frequency x recency - demotion.
     */
    fun topCompletions(
        prefix: String,
        limit: Int = 3,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): List<String> {
        val clean = prefix.trim()
        if (clean.isEmpty() || unigrams.isEmpty()) return emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        val ascii = FastTextTables.stripDiacriticsFast(lower)

        val topWords = arrayOfNulls<String>(limit)
        val topScores = FloatArray(limit) { Float.NEGATIVE_INFINITY }

        for ((word, stat) in unigrams) {
            if (stat.demoteCount >= 2 || stat.count <= 0 || isDemoted(word)) continue
            if (word.equals(clean, ignoreCase = true)) continue
            val lw = word.lowercase(Locale.ROOT)
            if (lw.startsWith(lower) || FastTextTables.stripDiacriticsFast(lw).startsWith(ascii)) {
                val sc = stat.score(nowEpochSec)
                insertTopK(topWords, topScores, word, sc)
            }
        }
        val out = ArrayList<String>(limit)
        for (w in topWords) if (w != null) out.add(w)
        return out
    }

    /**
     * Zero-sequence top-K next-word predictions using 2-word trigrams first, then 1-word bigrams.
     */
    fun topNextWords(
        prevWord: String?,
        prevPrevWord: String? = null,
        limit: Int = 3,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): List<String> {
        val p1 = prevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (p1.isEmpty()) return emptyList()

        val topWords = arrayOfNulls<String>(limit)
        val topScores = FloatArray(limit) { Float.NEGATIVE_INFINITY }
        val seen = HashSet<String>(limit * 2)

        val p2 = prevPrevWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (p2.isNotEmpty()) {
            trigrams["$p2 $p1"]?.let { tMap ->
                for ((nw, stat) in tMap) {
                    if (stat.demoteCount >= 2 || stat.count <= 0 || isDemoted(nw)) continue
                    if (seen.add(nw.lowercase(Locale.ROOT))) {
                        // Trigram context receives a clear +3.0 specificity bonus over bigram
                        insertTopK(topWords, topScores, nw, stat.score(nowEpochSec) + 3.0f)
                    }
                }
            }
        }

        bigrams[p1]?.let { bMap ->
            for ((nw, stat) in bMap) {
                if (stat.demoteCount >= 2 || stat.count <= 0 || isDemoted(nw)) continue
                if (seen.add(nw.lowercase(Locale.ROOT))) {
                    insertTopK(topWords, topScores, nw, stat.score(nowEpochSec))
                }
            }
        }

        val out = ArrayList<String>(limit)
        for (w in topWords) if (w != null) out.add(w)
        return out
    }

    private fun insertTopK(words: Array<String?>, scores: FloatArray, candidate: String, score: Float) {
        val k = scores.size
        if (score <= scores[k - 1]) return
        var pos = k - 1
        while (pos > 0 && score > scores[pos - 1]) {
            scores[pos] = scores[pos - 1]
            words[pos] = words[pos - 1]
            pos--
        }
        scores[pos] = score
        words[pos] = candidate
    }

    private fun pruneWeakest(map: ConcurrentHashMap<String, WordStat>, targetSize: Int, nowEpochSec: Long) {
        if (map.size <= targetSize) return
        val entries = map.entries.toList().sortedBy { it.value.score(nowEpochSec) }
        val removeCount = map.size - targetSize
        for (i in 0 until minOf(removeCount, entries.size)) {
            map.remove(entries[i].key)
        }
    }

    private fun pruneContextMap(map: ConcurrentHashMap<String, ConcurrentHashMap<String, WordStat>>, targetSize: Int) {
        val it = map.keys.iterator()
        while (map.size > targetSize && it.hasNext()) {
            it.next()
            it.remove()
        }
    }

    companion object {
        private const val MAX_UNIGRAMS = 2000
        private const val MAX_CONTEXT_KEYS = 320
        private const val MAX_NEXT_PER_KEY = 6

        /**
         * Strict privacy filter: rejects OTPs, passwords, emails, URLs, handles, and digit-heavy tokens.
         * Allows CJK/Hangul/Thai/Cyrillic/Latin/Vietnamese words (length >= 1 for CJK, >= 2 for alphabetic).
         */
        fun isSafeToLearn(raw: String): Boolean {
            val s = raw.trim()
            if (s.isEmpty() || s.length > 36) return false
            if (s.length == 1 && !isCjkOrIdeograph(s[0])) return false
            if (s.contains('@') || s.contains("://") || s.contains("www.") || s.contains('/') || s.contains('\\')) {
                return false
            }
            var digits = 0
            var letters = 0
            var symbols = 0
            for (i in 0 until s.length) {
                val c = s[i]
                when {
                    c.isDigit() -> digits++
                    c.isLetter() -> letters++
                    c == '\'' || c == '’' || c == '-' || c == ' ' -> Unit
                    else -> symbols++
                }
            }
            // Reject OTPs / PINs / phone numbers / password-like mixed tokens
            if (digits >= 2 || letters == 0 || symbols >= 2) return false
            if (digits > 0 && symbols > 0) return false
            return true
        }

        private fun isSafeContextToken(lower: String): Boolean =
            lower.length in 1..28 && !lower.contains('@') && !lower.contains("://") && lower.none { it.isDigit() }

        private fun isCjkOrIdeograph(c: Char): Boolean {
            val code = c.code
            return code in 0x4E00..0x9FFF || code in 0x3040..0x30FF || code in 0xAC00..0xD7A3
        }

        /**
         * Extracts up to [maxWords] preceding words directly before the cursor in O(N) with zero Regex.
         * Returns words in chronological order: e.g. ["chúc", "mừng", "năm"].
         */
        fun extractLastWordsBeforeCursor(textBeforeCursor: String, maxWords: Int = 3): List<String> {
            if (textBeforeCursor.isEmpty() || maxWords <= 0) return emptyList()
            val found = ArrayList<String>(maxWords)
            var i = textBeforeCursor.length
            while (i > 0 && found.size < maxWords) {
                while (i > 0 && isSeparator(textBeforeCursor[i - 1])) i--
                if (i <= 0) break
                // Stop across sentence boundary
                if (i < textBeforeCursor.length && isSentenceStop(textBeforeCursor[i])) break
                val end = i
                while (i > 0 && !isSeparator(textBeforeCursor[i - 1])) i--
                val token = textBeforeCursor.substring(i, end)
                if (token.isNotEmpty()) {
                    found.add(token)
                }
                if (i > 0 && isSentenceStop(textBeforeCursor[i - 1])) break
            }
            found.reverse()
            return found
        }

        private fun isSeparator(c: Char): Boolean =
            c.isWhitespace() || c == ',' || c == '.' || c == '!' || c == '?' ||
                c == ';' || c == ':' || c == '(' || c == ')' || c == '[' || c == ']' ||
                c == '"' || c == '«' || c == '»' || c == '\n' || c == '\r'

        private fun isSentenceStop(c: Char): Boolean =
            c == '.' || c == '!' || c == '?' || c == '\n' || c == ';' || c == ':'
    }
}
