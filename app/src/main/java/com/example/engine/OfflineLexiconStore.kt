package com.example.engine

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * High-coverage offline Vietnamese & English lexicon loaded asynchronously from APK assets
 * (`assets/dict/vi_lexicon.txt`, `en_lexicon.txt`, `bigrams_vi_en.txt`).
 *
 * Design:
 * - Zero startup cost: core 650-word lexicon serves frame 1 at 0ms while this store loads
 *   17,000+ words + 3,500+ bigram pairs on Dispatchers.IO (~15ms).
 * - O(1) 2-char stripped-prefix buckets (27x27 = 729 flat arrays) so hot keystroke queries
 *   scan ~10-30 entries (<0.1ms) with zero allocations.
 * - Automatically derives a frequency-ranked diacritic-free restoration table for thousands
 *   of Vietnamese words/compounds/provinces.
 */
object OfflineLexiconStore {

    internal class Entry(
        val word: String,
        val lower: String,
        val ascii: String,
        val rank: Int
    )

    internal class Snapshot(
        val viWords: List<String>,
        val enWords: List<String>,
        val viSingleBuckets: Array<Array<Entry>>,
        val viTwoCharBuckets: Array<Array<Entry>>,
        val enSingleBuckets: Array<Array<Entry>>,
        val enTwoCharBuckets: Array<Array<Entry>>,
        val viWordLowerSet: Set<String>,
        val viAsciiSet: Set<String>,
        val enWordLowerSet: Set<String>,
        val autoDiacriticMap: Map<String, String>,
        val bigrams: Map<String, List<String>>,
        val viByAsciiLength: Array<Array<Entry>>,
        val enByLength: Array<Array<String>>
    )

    private const val BUCKET_1 = FastTextTables.BUCKET_COUNT // 27
    private const val BUCKET_2 = BUCKET_1 * BUCKET_1 // 729
    private const val MAX_LEN_BUCKET = 18

    private val loadStarted = AtomicBoolean(false)
    private val versionCounter = AtomicInteger(0)

    @Volatile
    internal var snapshot: Snapshot? = null
        private set

    val isLoaded: Boolean get() = snapshot != null
    val revision: Int get() = versionCounter.get()

    fun loadedViCount(): Int = snapshot?.viWords?.size ?: 0
    fun loadedEnCount(): Int = snapshot?.enWords?.size ?: 0
    fun loadedBigramCount(): Int = snapshot?.bigrams?.size ?: 0

    /**
     * Safe to call multiple times from background IO threads (no-op after first load).
     */
    fun ensureLoaded(context: Context): Boolean {
        if (snapshot != null) return true
        if (!loadStarted.compareAndSet(false, true)) return snapshot != null
        return runCatching {
            val am = context.applicationContext.assets
            val vi = am.open("dict/vi_lexicon.txt").use { readLines(it) }
            val en = am.open("dict/en_lexicon.txt").use { readLines(it) }
            val bi = am.open("dict/bigrams_vi_en.txt").use { readBigrams(it) }
            installLoadedData(vi, en, bi)
            true
        }.getOrElse {
            loadStarted.set(false)
            false
        }
    }

    /** JVM test hook: loads directly from asset directory on disk without Robolectric. */
    fun loadFromDirectoryForTest(dir: File): Boolean {
        val viFile = File(dir, "vi_lexicon.txt")
        val enFile = File(dir, "en_lexicon.txt")
        val biFile = File(dir, "bigrams_vi_en.txt")
        if (!viFile.exists() || !enFile.exists()) return false
        val vi = viFile.inputStream().use { readLines(it) }
        val en = enFile.inputStream().use { readLines(it) }
        val bi = if (biFile.exists()) biFile.inputStream().use { readBigrams(it) } else emptyMap()
        installLoadedData(vi, en, bi)
        loadStarted.set(true)
        return true
    }

    internal fun resetForTest() {
        snapshot = null
        loadStarted.set(false)
        versionCounter.incrementAndGet()
    }

    private fun installLoadedData(
        viWords: List<String>,
        enWords: List<String>,
        bigrams: Map<String, List<String>>
    ) {
        val vi1 = Array(BUCKET_1) { ArrayList<Entry>() }
        val vi2 = Array(BUCKET_2) { ArrayList<Entry>() }
        val viLowerSet = HashSet<String>(viWords.size * 2)
        val viAsciiSet = HashSet<String>(viWords.size * 2)
        val diacriticMap = HashMap<String, String>(viWords.size)
        val viLenGroups = Array(MAX_LEN_BUCKET + 1) { ArrayList<Entry>() }

        for (i in viWords.indices) {
            val w = viWords[i]
            val lower = w.lowercase(Locale.ROOT)
            val ascii = FastTextTables.stripDiacriticsFast(lower)
            if (ascii.isEmpty()) continue
            val entry = Entry(w, lower, ascii, i)
            viLowerSet.add(lower)
            viAsciiSet.add(ascii)

            val b1 = FastTextTables.bucketIndex(ascii[0])
            vi1[b1].add(entry)
            if (ascii.length >= 2) {
                val b2 = b1 * BUCKET_1 + FastTextTables.bucketIndex(ascii[1])
                vi2[b2].add(entry)
            }
            if (ascii.length in 3..MAX_LEN_BUCKET && !ascii.contains(' ')) {
                viLenGroups[ascii.length].add(entry)
            }
            // Highest-frequency accented Vietnamese entry wins for diacritic-free auto-restoration.
            if (ascii != lower && ascii.length >= 2 && !diacriticMap.containsKey(ascii)) {
                diacriticMap[ascii] = w
            }
        }

        val en1 = Array(BUCKET_1) { ArrayList<Entry>() }
        val en2 = Array(BUCKET_2) { ArrayList<Entry>() }
        val enLowerSet = HashSet<String>(enWords.size * 2)
        val enLenGroups = Array(MAX_LEN_BUCKET + 1) { ArrayList<String>() }

        for (i in enWords.indices) {
            val w = enWords[i]
            val lower = w.lowercase(Locale.ROOT)
            if (lower.isEmpty()) continue
            val entry = Entry(w, lower, lower, i)
            enLowerSet.add(lower)
            val b1 = FastTextTables.bucketIndex(lower[0])
            en1[b1].add(entry)
            if (lower.length >= 2) {
                val b2 = b1 * BUCKET_1 + FastTextTables.bucketIndex(lower[1])
                en2[b2].add(entry)
            }
            if (lower.length in 3..MAX_LEN_BUCKET) {
                enLenGroups[lower.length].add(lower)
            }
        }

        snapshot = Snapshot(
            viWords = viWords,
            enWords = enWords,
            viSingleBuckets = Array(BUCKET_1) { vi1[it].toTypedArray() },
            viTwoCharBuckets = Array(BUCKET_2) { vi2[it].toTypedArray() },
            enSingleBuckets = Array(BUCKET_1) { en1[it].toTypedArray() },
            enTwoCharBuckets = Array(BUCKET_2) { en2[it].toTypedArray() },
            viWordLowerSet = viLowerSet,
            viAsciiSet = viAsciiSet,
            enWordLowerSet = enLowerSet,
            autoDiacriticMap = diacriticMap,
            bigrams = bigrams,
            viByAsciiLength = Array(MAX_LEN_BUCKET + 1) { viLenGroups[it].toTypedArray() },
            enByLength = Array(MAX_LEN_BUCKET + 1) { enLenGroups[it].toTypedArray() }
        )
        versionCounter.incrementAndGet()
    }

    internal fun viBucketFor(asciiPrefix: String): Array<Entry> {
        val snap = snapshot ?: return emptyArray()
        if (asciiPrefix.isEmpty()) return emptyArray()
        val b1 = FastTextTables.bucketIndex(asciiPrefix[0])
        return if (asciiPrefix.length >= 2) {
            val b2 = b1 * BUCKET_1 + FastTextTables.bucketIndex(asciiPrefix[1])
            snap.viTwoCharBuckets[b2]
        } else {
            snap.viSingleBuckets[b1]
        }
    }

    internal fun enBucketFor(lowerPrefix: String): Array<Entry> {
        val snap = snapshot ?: return emptyArray()
        if (lowerPrefix.isEmpty()) return emptyArray()
        val b1 = FastTextTables.bucketIndex(lowerPrefix[0])
        return if (lowerPrefix.length >= 2) {
            val b2 = b1 * BUCKET_1 + FastTextTables.bucketIndex(lowerPrefix[1])
            snap.enTwoCharBuckets[b2]
        } else {
            snap.enSingleBuckets[b1]
        }
    }

    fun isKnownVietnameseWord(lowerWord: String): Boolean {
        val snap = snapshot ?: return false
        return lowerWord in snap.viWordLowerSet || lowerWord in snap.viAsciiSet
    }

    fun isKnownEnglishWord(lowerWord: String): Boolean {
        val snap = snapshot ?: return false
        return lowerWord in snap.enWordLowerSet
    }

    fun lookupAutoDiacritic(asciiLower: String): String? =
        snapshot?.autoDiacriticMap?.get(asciiLower)

    fun lookupBigrams(lastWordLower: String): List<String>? =
        snapshot?.bigrams?.get(lastWordLower)

    /**
     * Fast contextual next-character frequency score for Adaptive Dynamic Hitbox:
     * returns a bounded 0f..1f probability score for how well `asciiPrefix + nextChar`
     * starts high-frequency VI/EN words in our 17,000+ lexicon.
     */
    fun nextCharContinuationScore(
        asciiPrefix: String,
        nextChar: Char,
        includeVi: Boolean,
        includeEn: Boolean
    ): Float {
        val nextLower = nextChar.lowercaseChar()
        if (nextLower !in 'a'..'z') return 0f
        val probe = asciiPrefix + nextLower
        var bestScore = 0f

        if (includeVi) {
            val bucket = viBucketFor(probe)
            var count = 0
            for (i in bucket.indices) {
                val e = bucket[i]
                if (e.ascii.startsWith(probe)) {
                    val rankScore = (1f - (e.rank / 12000f)).coerceIn(0.15f, 1f)
                    if (rankScore > bestScore) bestScore = rankScore
                    if (++count >= 6) break
                }
            }
            if (count > 0) {
                bestScore = (bestScore * 0.75f + (count / 6f) * 0.25f).coerceIn(0f, 1f)
            }
        }
        if (includeEn) {
            val bucket = enBucketFor(probe)
            var count = 0
            var enBest = 0f
            for (i in bucket.indices) {
                val e = bucket[i]
                if (e.lower.startsWith(probe)) {
                    val rankScore = (1f - (e.rank / 6000f)).coerceIn(0.15f, 1f)
                    if (rankScore > enBest) enBest = rankScore
                    if (++count >= 6) break
                }
            }
            if (count > 0) {
                val combined = (enBest * 0.75f + (count / 6f) * 0.25f).coerceIn(0f, 1f)
                if (combined > bestScore) bestScore = combined
            }
        }
        return bestScore
    }

    private fun readLines(stream: InputStream): List<String> {
        val out = ArrayList<String>(4096)
        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val s = line.trim()
                if (s.isNotEmpty() && !s.startsWith("#")) out.add(s)
            }
        }
        return out
    }

    private fun readBigrams(stream: InputStream): Map<String, List<String>> {
        val out = HashMap<String, List<String>>(1024)
        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val s = line.trim()
                if (s.isEmpty() || s.startsWith("#")) continue
                val eq = s.indexOf('=')
                if (eq <= 0 || eq >= s.lastIndex) continue
                val key = s.substring(0, eq).trim().lowercase(Locale.ROOT)
                val vals = s.substring(eq + 1).split('|').map { it.trim() }.filter { it.isNotEmpty() }
                if (key.isNotEmpty() && vals.isNotEmpty()) out[key] = vals
            }
        }
        return out
    }
}
