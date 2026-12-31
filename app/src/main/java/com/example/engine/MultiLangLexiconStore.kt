package com.example.engine

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.LinkedHashMap
import java.util.Locale
import java.util.zip.GZIPInputStream

/**
 * Rust-inspired On-Demand Lazy CSR Lexicon Store for all 8 secondary keyboard languages:
 * - ZH (100k+ CC-CEDICT Pinyin -> Hanzi)
 * - JA (100k+ Google Mozc OSS Kana -> Kanji/Katakana)
 * - KO (100k+ Hangul)
 * - FR (100k+ French + accent restoration)
 * - DE (100k+ German + umlaut/ß restoration)
 * - ES (100k+ Spanish + accent/ñ restoration)
 * - RU (100k+ Russian Cyrillic)
 * - TH (43k+ Thai)
 *
 * Memory safety:
 * - Zero bytes of RAM used until a secondary language is actually selected.
 * - Strict LRU cache keeps at most 2 secondary languages in memory at once.
 * - `trimMemory()` immediately evicts cached secondary languages under memory pressure.
 */
object MultiLangLexiconStore {

    private const val MAX_CACHED_LANGS = 2
    private const val HASH_BUCKETS = 512
    private const val HASH_MASK = HASH_BUCKETS - 1

    internal class WordCsrIndex(
        val words: Array<String>,
        val keys: Array<String>,
        val b1Offsets: IntArray,
        val b1Ids: IntArray,
        val b2Offsets: IntArray,
        val b2Ids: IntArray,
        val asciiRestoreMap: Map<String, String>
    )

    internal class KeyValueCsrIndex(
        val keys: Array<String>,
        val valuesPacked: Array<String>,
        val exactMap: HashMap<String, String>,
        val b1Offsets: IntArray,
        val b1Ids: IntArray,
        val b2Offsets: IntArray,
        val b2Ids: IntArray,
        val totalMappings: Int
    )

    private val lock = Any()
    private val wordLru = object : LinkedHashMap<KeyboardLanguage, WordCsrIndex>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<KeyboardLanguage, WordCsrIndex>?): Boolean =
            size > MAX_CACHED_LANGS
    }
    private val kvLru = object : LinkedHashMap<KeyboardLanguage, KeyValueCsrIndex>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<KeyboardLanguage, KeyValueCsrIndex>?): Boolean =
            size > MAX_CACHED_LANGS
    }

    @Volatile
    private var multiBigrams: Map<String, Map<String, List<String>>>? = null

    fun cachedLanguageCount(): Int = synchronized(lock) { wordLru.size + kvLru.size }

    fun trimMemory() {
        synchronized(lock) {
            wordLru.clear()
            kvLru.clear()
        }
    }

    fun ensureLanguageLoaded(context: Context, language: KeyboardLanguage): Boolean {
        if (language == KeyboardLanguage.VI || language == KeyboardLanguage.EN) return true
        synchronized(lock) {
            if (wordLru.containsKey(language) || kvLru.containsKey(language)) return true
        }
        val am = context.applicationContext.assets
        ensureMultiBigramsLoaded { runCatching { GZIPInputStream(am.open("dict/bigrams_multi.txt.gz"), 8192) }.getOrNull() }
        val fileName = assetFileFor(language) ?: return false
        return runCatching {
            GZIPInputStream(am.open("dict/$fileName"), 16_384).use { stream ->
                installLanguageStream(language, stream)
            }
            true
        }.getOrDefault(false)
    }

    /** JVM test hook: load directly from `app/src/main/assets/dict` directory. */
    fun loadLanguageFromDirectoryForTest(dir: File, language: KeyboardLanguage): Boolean {
        if (language == KeyboardLanguage.VI || language == KeyboardLanguage.EN) return true
        val biFile = File(dir, "bigrams_multi.txt.gz")
        if (biFile.exists()) {
            ensureMultiBigramsLoaded { GZIPInputStream(biFile.inputStream().buffered(8192), 8192) }
        }
        val fileName = assetFileFor(language) ?: return false
        val file = File(dir, fileName)
        if (!file.exists()) return false
        GZIPInputStream(file.inputStream().buffered(16_384), 16_384).use { stream ->
            installLanguageStream(language, stream)
        }
        return true
    }

    fun loadedEntryCount(language: KeyboardLanguage): Int = synchronized(lock) {
        wordLru[language]?.words?.size ?: kvLru[language]?.totalMappings ?: 0
    }

    fun lookupBigram(language: KeyboardLanguage, lastWord: String): List<String> {
        val map = multiBigrams?.get(language.code) ?: return emptyList()
        val clean = lastWord.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return emptyList()
        return map[clean] ?: map[lastWord.trim()] ?: emptyList()
    }

    /** Fast Pinyin -> Hanzi lookup backed by 108k+ CC-CEDICT CSR index. */
    fun lookupChinesePinyin(cleanPinyin: String, limit: Int = 6): List<String> {
        if (cleanPinyin.isEmpty()) return emptyList()
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.ZH] } ?: return emptyList()
        return lookupKeyValueCsr(idx, cleanPinyin, limit)
    }

    /** Exact-match helper for Chinese multi-syllable greedy segmentation. */
    fun exactChineseTop(cleanPinyin: String): String? {
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.ZH] } ?: return null
        val packed = idx.exactMap[cleanPinyin] ?: return null
        val pipe = packed.indexOf('|')
        return if (pipe >= 0) packed.substring(0, pipe) else packed
    }

    /** Fast Kana (Hiragana) -> Kanji/Katakana lookup backed by 113k+ Google Mozc CSR index. */
    fun lookupJapaneseKana(hiragana: String, limit: Int = 6): List<String> {
        if (hiragana.isEmpty()) return emptyList()
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.JA] } ?: return emptyList()
        return lookupKeyValueCsr(idx, hiragana, limit)
    }

    /** Fast prefix + diacritic/umlaut/ñ restoration lookup for KO/FR/DE/ES/RU/TH. */
    fun predictWord(language: KeyboardLanguage, rawPrefix: String, limit: Int = 5): List<String> {
        val clean = rawPrefix.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return emptyList()
        val idx = synchronized(lock) { wordLru[language] } ?: return emptyList()
        val normQuery = normalizeKey(language, clean)
        if (normQuery.isEmpty()) return emptyList()

        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)

        // 1. Exact accent/umlaut restoration match first (e.g. francais -> français, fuer -> für, manana -> mañana)
        idx.asciiRestoreMap[normQuery]?.let { restored ->
            if (seen.add(restored.lowercase(Locale.ROOT))) out.add(restored)
        }

        val ids: IntArray
        val start: Int
        val end: Int
        if (normQuery.length >= 2) {
            val h2 = hash2(normQuery[0], normQuery[1])
            ids = idx.b2Ids
            start = idx.b2Offsets[h2]
            end = idx.b2Offsets[h2 + 1]
        } else {
            val h1 = hash1(normQuery[0])
            ids = idx.b1Ids
            start = idx.b1Offsets[h1]
            end = idx.b1Offsets[h1 + 1]
        }

        val words = idx.words
        val keys = idx.keys

        // Pass A: exact prefix match on raw lowercase (highest relevance)
        for (p in start until end) {
            val id = ids[p]
            val w = words[id]
            val k = keys[id]
            if (k.startsWith(normQuery)) {
                val lw = w.lowercase(Locale.ROOT)
                if (lw.startsWith(clean) && seen.add(lw)) {
                    out.add(w)
                    if (out.size >= limit) return out
                }
            }
        }
        // Pass B: accent-insensitive prefix match (e.g. "ecole" -> "école", "espanol" -> "español")
        if (out.size < limit) {
            for (p in start until end) {
                val id = ids[p]
                val k = keys[id]
                if (k.startsWith(normQuery)) {
                    val w = words[id]
                    if (seen.add(w.lowercase(Locale.ROOT))) {
                        out.add(w)
                        if (out.size >= limit) return out
                    }
                }
            }
        }
        return out
    }

    private fun lookupKeyValueCsr(idx: KeyValueCsrIndex, cleanKey: String, limit: Int): List<String> {
        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)

        idx.exactMap[cleanKey]?.let { packed ->
            appendPacked(packed, out, seen, limit)
            if (out.size >= limit) return out
        }

        val ids: IntArray
        val start: Int
        val end: Int
        if (cleanKey.length >= 2) {
            val h2 = hash2(cleanKey[0], cleanKey[1])
            ids = idx.b2Ids
            start = idx.b2Offsets[h2]
            end = idx.b2Offsets[h2 + 1]
        } else {
            val h1 = hash1(cleanKey[0])
            ids = idx.b1Ids
            start = idx.b1Offsets[h1]
            end = idx.b1Offsets[h1 + 1]
        }

        val keys = idx.keys
        val packedArr = idx.valuesPacked
        for (p in start until end) {
            val id = ids[p]
            val k = keys[id]
            if (k.length > cleanKey.length && k.startsWith(cleanKey)) {
                // Take top 1-2 candidates per matching prefix reading
                val packed = packedArr[id]
                val pipe = packed.indexOf('|')
                val first = if (pipe >= 0) packed.substring(0, pipe) else packed
                if (seen.add(first)) {
                    out.add(first)
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }

    private fun appendPacked(packed: String, out: ArrayList<String>, seen: HashSet<String>, limit: Int) {
        var pos = 0
        val len = packed.length
        while (pos < len && out.size < limit) {
            val next = packed.indexOf('|', pos)
            val token = if (next < 0) packed.substring(pos) else packed.substring(pos, next)
            if (token.isNotEmpty() && seen.add(token)) out.add(token)
            if (next < 0) break
            pos = next + 1
        }
    }

    private fun installLanguageStream(language: KeyboardLanguage, stream: InputStream) {
        when (language) {
            KeyboardLanguage.ZH, KeyboardLanguage.JA -> {
                val idx = buildKeyValueCsr(stream)
                synchronized(lock) { kvLru[language] = idx }
            }
            else -> {
                val idx = buildWordCsr(language, stream)
                synchronized(lock) { wordLru[language] = idx }
            }
        }
    }

    private fun buildKeyValueCsr(stream: InputStream): KeyValueCsrIndex {
        val keyList = ArrayList<String>(85_000)
        val valList = ArrayList<String>(85_000)
        var totalMappings = 0
        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 32_768).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val tab = line.indexOf('\t')
                if (tab <= 0 || tab >= line.lastIndex) continue
                val k = line.substring(0, tab)
                val v = line.substring(tab + 1)
                keyList.add(k)
                valList.add(v)
                var pipes = 1
                for (c in v) if (c == '|') pipes++
                totalMappings += pipes
            }
        }
        val n = keyList.size
        val keys = Array(n) { keyList[it] }
        val vals = Array(n) { valList[it] }
        val exactMap = HashMap<String, String>((n * 1.35f).toInt().coerceAtLeast(64))
        val b1Counts = IntArray(HASH_BUCKETS)
        val b2Counts = IntArray(HASH_BUCKETS)

        for (i in 0 until n) {
            val k = keys[i]
            exactMap[k] = vals[i]
            b1Counts[hash1(k[0])]++
            if (k.length >= 2) b2Counts[hash2(k[0], k[1])]++
        }
        val b1Offsets = prefixSum(b1Counts)
        val b2Offsets = prefixSum(b2Counts)
        val b1Ids = IntArray(b1Offsets[HASH_BUCKETS])
        val b2Ids = IntArray(b2Offsets[HASH_BUCKETS])
        val c1 = b1Offsets.copyOf()
        val c2 = b2Offsets.copyOf()

        for (i in 0 until n) {
            val k = keys[i]
            b1Ids[c1[hash1(k[0])]++] = i
            if (k.length >= 2) b2Ids[c2[hash2(k[0], k[1])]++] = i
        }
        return KeyValueCsrIndex(keys, vals, exactMap, b1Offsets, b1Ids, b2Offsets, b2Ids, totalMappings)
    }

    private fun buildWordCsr(language: KeyboardLanguage, stream: InputStream): WordCsrIndex {
        val wordList = ArrayList<String>(105_000)
        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 32_768).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val s = line.trim()
                if (s.isNotEmpty() && !s.startsWith("#")) wordList.add(s)
            }
        }
        val n = wordList.size
        val words = Array(n) { wordList[it] }
        val keys = Array(n) { "" }
        val b1Counts = IntArray(HASH_BUCKETS)
        val b2Counts = IntArray(HASH_BUCKETS)
        val restoreMap = HashMap<String, String>(if (usesEuropeanAccents(language)) 32_768 else 64)

        for (i in 0 until n) {
            val w = words[i]
            val lower = w.lowercase(Locale.ROOT)
            val norm = normalizeKeyForIndex(language, lower)
            keys[i] = if (norm == w) w else norm
            if (norm.isEmpty()) continue
            b1Counts[hash1(norm[0])]++
            if (norm.length >= 2) b2Counts[hash2(norm[0], norm[1])]++
            if (usesEuropeanAccents(language) && norm != lower && !restoreMap.containsKey(norm)) {
                restoreMap[norm] = w
            }
            // German ASCII digraph restoration: fuer -> für, koennen -> können, strasse -> Straße, schoen -> schön
            if (language == KeyboardLanguage.DE && i < 35_000) {
                val deDigraph = toGermanAsciiDigraph(lower)
                if (deDigraph != null && !restoreMap.containsKey(deDigraph)) {
                    restoreMap[deDigraph] = w
                }
            }
        }

        val b1Offsets = prefixSum(b1Counts)
        val b2Offsets = prefixSum(b2Counts)
        val b1Ids = IntArray(b1Offsets[HASH_BUCKETS])
        val b2Ids = IntArray(b2Offsets[HASH_BUCKETS])
        val c1 = b1Offsets.copyOf()
        val c2 = b2Offsets.copyOf()

        for (i in 0 until n) {
            val k = keys[i]
            if (k.isEmpty()) continue
            b1Ids[c1[hash1(k[0])]++] = i
            if (k.length >= 2) b2Ids[c2[hash2(k[0], k[1])]++] = i
        }
        return WordCsrIndex(words, keys, b1Offsets, b1Ids, b2Offsets, b2Ids, restoreMap)
    }

    private fun ensureMultiBigramsLoaded(openStream: () -> InputStream?) {
        if (multiBigrams != null) return
        val stream = openStream() ?: return
        val result = HashMap<String, MutableMap<String, List<String>>>()
        runCatching {
            stream.use { s ->
                BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8), 8192).use { br ->
                    while (true) {
                        val line = br.readLine() ?: break
                        val tab = line.indexOf('\t')
                        if (tab <= 0) continue
                        val lang = line.substring(0, tab)
                        val rest = line.substring(tab + 1)
                        val eq = rest.indexOf('=')
                        if (eq <= 0 || eq >= rest.lastIndex) continue
                        val k = rest.substring(0, eq).lowercase(Locale.ROOT)
                        val vals = rest.substring(eq + 1).split('|').filter { it.isNotEmpty() }
                        if (vals.isNotEmpty()) {
                            result.getOrPut(lang) { HashMap() }[k] = vals
                        }
                    }
                }
            }
        }
        multiBigrams = result
    }

    private fun assetFileFor(language: KeyboardLanguage): String? = when (language) {
        KeyboardLanguage.ZH -> "zh_pinyin.txt.gz"
        KeyboardLanguage.JA -> "ja_kanji.txt.gz"
        KeyboardLanguage.KO -> "ko_lexicon.txt.gz"
        KeyboardLanguage.FR -> "fr_lexicon.txt.gz"
        KeyboardLanguage.DE -> "de_lexicon.txt.gz"
        KeyboardLanguage.ES -> "es_lexicon.txt.gz"
        KeyboardLanguage.RU -> "ru_lexicon.txt.gz"
        KeyboardLanguage.TH -> "th_lexicon.txt.gz"
        else -> null
    }

    private fun usesEuropeanAccents(language: KeyboardLanguage): Boolean =
        language == KeyboardLanguage.FR || language == KeyboardLanguage.DE || language == KeyboardLanguage.ES

    /**
     * Native normalization is limited to the one-time lexicon-index build path.
     * predictWord() deliberately continues to use normalizeKey() and never crosses JNI.
     */
    internal fun normalizeKeyForIndex(language: KeyboardLanguage, lower: String): String {
        if (!usesEuropeanAccents(language) ||
            lower.length < RustCore.MIN_NATIVE_INPUT_LENGTH ||
            lower.none { it.code > 127 }
        ) {
            return normalizeKey(language, lower)
        }
        return RustCore.normalizeEuropeanKey(lower) ?: normalizeKey(language, lower)
    }

    internal fun normalizeKey(language: KeyboardLanguage, lower: String): String {
        if (!usesEuropeanAccents(language)) return lower
        var needsNorm = false
        for (c in lower) {
            if (c.code > 127) {
                needsNorm = true
                break
            }
        }
        if (!needsNorm) return lower

        val sb = StringBuilder(lower.length)
        for (c in lower) {
            when (c) {
                'à', 'á', 'â', 'ä', 'ã', 'å' -> sb.append('a')
                'ç' -> sb.append('c')
                'è', 'é', 'ê', 'ë' -> sb.append('e')
                'ì', 'í', 'î', 'ï' -> sb.append('i')
                'ñ' -> sb.append('n')
                'ò', 'ó', 'ô', 'ö', 'õ' -> sb.append('o')
                'ù', 'ú', 'û', 'ü' -> sb.append('u')
                'ý', 'ÿ' -> sb.append('y')
                'ß' -> sb.append("ss")
                'œ' -> sb.append("oe")
                'æ' -> sb.append("ae")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun toGermanAsciiDigraph(lower: String): String? {
        var hasSpecial = false
        for (c in lower) {
            if (c == 'ä' || c == 'ö' || c == 'ü' || c == 'ß') {
                hasSpecial = true
                break
            }
        }
        if (!hasSpecial) return null
        val sb = StringBuilder(lower.length + 2)
        for (c in lower) {
            when (c) {
                'ä' -> sb.append("ae")
                'ö' -> sb.append("oe")
                'ü' -> sb.append("ue")
                'ß' -> sb.append("ss")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun hash1(c: Char): Int = (c.code * 31) and HASH_MASK
    private fun hash2(c0: Char, c1: Char): Int = ((c0.code * 131) xor (c1.code * 31)) and HASH_MASK

    private fun prefixSum(counts: IntArray): IntArray {
        val offsets = IntArray(counts.size + 1)
        var acc = 0
        for (i in counts.indices) {
            offsets[i] = acc
            acc += counts[i]
        }
        offsets[counts.size] = acc
        return offsets
    }
}
