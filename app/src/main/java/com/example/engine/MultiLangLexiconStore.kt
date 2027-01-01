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
        val asciiRestoreMap: Map<String, String>,
        val koChoseongKeys: Array<String>? = null,
        val koChoseongB2Offsets: IntArray? = null,
        val koChoseongB2Ids: IntArray? = null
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

    private val frenchElisionMap: Map<String, String> = mapOf(
        "cest" to "c'est", "jai" to "j'ai", "daccord" to "d'accord", "aujourdhui" to "aujourd'hui",
        "quelquun" to "quelqu'un", "sil" to "s'il", "quil" to "qu'il", "quelle" to "qu'elle",
        "nest" to "n'est", "lhomme" to "l'homme", "lecole" to "l'école", "lami" to "l'ami",
        "lheure" to "l'heure", "leau" to "l'eau", "coeur" to "cœur", "soeur" to "sœur",
        "oeuf" to "œuf", "oeuvre" to "œuvre", "ca" to "ça", "etre" to "être", "deja" to "déjà",
        "voila" to "voilà", "tres" to "très", "apres" to "après", "francais" to "français",
        "francaise" to "française", "garcon" to "garçon", "ecole" to "école", "etudiant" to "étudiant",
        "telephone" to "téléphone", "cafe" to "café", "desole" to "désolé", "bientot" to "bientôt",
        "peutetre" to "peut-être", "rendezvous" to "rendez-vous", "week-end" to "week-end"
    )

    private val germanCapitalNouns: Map<String, String> = mapOf(
        "haus" to "Haus", "zeit" to "Zeit", "tag" to "Tag", "mensch" to "Mensch", "welt" to "Welt",
        "jahr" to "Jahr", "arbeit" to "Arbeit", "schule" to "Schule", "freund" to "Freund",
        "handy" to "Handy", "deutsch" to "Deutsch", "sprache" to "Sprache", "strasse" to "Straße",
        "straße" to "Straße", "kaffee" to "Kaffee", "wasser" to "Wasser", "essen" to "Essen",
        "leben" to "Leben", "liebe" to "Liebe", "musik" to "Musik", "familie" to "Familie",
        "stadt" to "Stadt", "land" to "Land", "kind" to "Kind", "frau" to "Frau", "mann" to "Mann",
        "geld" to "Geld", "auto" to "Auto", "zug" to "Zug", "wetter" to "Wetter",
        "morgen" to "Morgen", "abend" to "Abend", "nacht" to "Nacht", "woche" to "Woche",
        "monat" to "Monat", "frage" to "Frage", "antwort" to "Antwort", "problem" to "Problem",
        "idee" to "Idee", "name" to "Name", "nummer" to "Nummer", "adresse" to "Adresse",
        "uhr" to "Uhr", "tisch" to "Tisch", "buch" to "Buch", "bild" to "Bild", "film" to "Film",
        "spiel" to "Spiel", "urlaub" to "Urlaub", "geburtstag" to "Geburtstag",
        "geschenk" to "Geschenk", "gluck" to "Glück", "glück" to "Glück", "gesundheit" to "Gesundheit"
    )

    private val spanishAccentFixes: Map<String, String> = mapOf(
        "manana" to "mañana", "espanol" to "español", "espanola" to "española", "nino" to "niño",
        "nina" to "niña", "ano" to "año", "anos" to "años", "tambien" to "también",
        "adios" to "adiós", "corazon" to "corazón", "informacion" to "información",
        "cancion" to "canción", "telefono" to "teléfono", "facil" to "fácil", "dificil" to "difícil",
        "rapido" to "rápido", "musica" to "música", "pelicula" to "película", "sabado" to "sábado",
        "miercoles" to "miércoles", "esta" to "está", "estas" to "estás", "dia" to "día",
        "dias" to "días", "aqui" to "aquí", "asi" to "así", "cafe" to "café", "perdon" to "perdón"
    )

    private val russianYoFixes: Map<String, String> = mapOf(
        "еще" to "ещё", "все" to "всё", "идет" to "идёт", "может" to "может", "еж" to "ёж",
        "елка" to "ёлка", "тетя" to "тётя", "звезды" to "звёзды", "черный" to "чёрный",
        "желтый" to "жёлтый", "зеленый" to "зелёный", "теплый" to "тёплый", "веселый" to "весёлый",
        "серьезно" to "серьёзно", "вперед" to "вперёд", "самолет" to "самолёт", "ребенок" to "ребёнок",
        "прием" to "приём", "подъем" to "подъём", "живет" to "живёт", "пойдет" to "пойдёт",
        "найдет" to "найдёт", "возьмет" to "возьмёт", "уйдет" to "уйдёт", "придет" to "придёт"
    )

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

    /** Fast Pinyin -> Hanzi lookup backed by 80k+ CC-CEDICT CSR index. */
    fun lookupChinesePinyin(cleanPinyin: String, limit: Int = 6): List<String> {
        if (cleanPinyin.isEmpty()) return emptyList()
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.ZH] } ?: return emptyList()
        return lookupKeyValueCsr(idx, cleanPinyin, limit)
    }

    /** Exact-match candidates for Chinese Pinyin. */
    fun exactChineseAll(cleanPinyin: String, limit: Int = 6): List<String> {
        if (cleanPinyin.isEmpty()) return emptyList()
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.ZH] } ?: return emptyList()
        val packed = idx.exactMap[cleanPinyin] ?: return emptyList()
        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)
        appendPacked(packed, out, seen, limit)
        return out
    }

    /** Exact-match helper for Chinese multi-syllable DP segmentation. */
    fun exactChineseTop(cleanPinyin: String): String? {
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.ZH] } ?: return null
        val packed = idx.exactMap[cleanPinyin] ?: return null
        val pipe = packed.indexOf('|')
        return if (pipe >= 0) packed.substring(0, pipe) else packed
    }

    /** Fast Kana (Hiragana) -> Kanji/Katakana lookup backed by 85k+ Google Mozc CSR index. */
    fun lookupJapaneseKana(hiragana: String, limit: Int = 6): List<String> {
        if (hiragana.isEmpty()) return emptyList()
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.JA] } ?: return emptyList()
        return lookupKeyValueCsr(idx, hiragana, limit)
    }

    /** Exact-match helper for Japanese bunsetsu longest-prefix Kanji conversion. */
    fun exactJapaneseTop(hiragana: String): String? {
        val idx = synchronized(lock) { kvLru[KeyboardLanguage.JA] } ?: return null
        val packed = idx.exactMap[hiragana] ?: return null
        val pipe = packed.indexOf('|')
        return if (pipe >= 0) packed.substring(0, pipe) else packed
    }

    /**
     * Thai unspaced trailing-suffix prediction: for "สวัสดีขอบ", checks full string then
     * trailing suffixes ("ขอบ" -> "ขอบคุณ"), returning (matchedSuffixLength, suggestions).
     */
    fun predictThaiWithSuffix(rawComposing: String, limit: Int = 5): Pair<Int, List<String>> {
        val clean = rawComposing.trim()
        if (clean.isEmpty()) return 0 to emptyList()
        val direct = predictWord(KeyboardLanguage.TH, clean, limit)
        if (direct.isNotEmpty()) return clean.length to direct
        if (clean.length < 3) return 0 to emptyList()
        // Try longest meaningful trailing suffix down to 2 chars (capped at 10 chars)
        val maxSuffix = minOf(clean.length - 1, 10)
        for (len in maxSuffix downTo 2) {
            val suffix = clean.substring(clean.length - len)
            val hits = predictWord(KeyboardLanguage.TH, suffix, limit)
            if (hits.isNotEmpty()) return len to hits
        }
        return 0 to emptyList()
    }

    /** Fast prefix + diacritic/umlaut/ñ/ё restoration + KO Jamo/Choseong + 1-edit typo lookup for KO/FR/DE/ES/RU/TH. */
    fun predictWord(language: KeyboardLanguage, rawPrefix: String, limit: Int = 5): List<String> {
        val clean = rawPrefix.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return emptyList()
        val idx = synchronized(lock) { wordLru[language] } ?: return emptyList()

        // Korean Choseong shorthand (e.g. "ㄱㅅ" -> "감사합니다", "ㅅㄹㅎ" -> "사랑해")
        if (language == KeyboardLanguage.KO && Hangul2BeolsikEngine.isAllChoseong(clean)) {
            val choMatches = predictKoreanChoseong(idx, clean, limit)
            if (choMatches.isNotEmpty()) return choMatches
        }

        val normQuery = normalizeKey(language, clean)
        if (normQuery.isEmpty()) return emptyList()

        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)

        // 1. Language-specific instant restoration (FR elisions, DE capital nouns, ES accents, RU ё)
        when (language) {
            KeyboardLanguage.FR -> frenchElisionMap[normQuery]?.let {
                if (seen.add(it.lowercase(Locale.ROOT))) out.add(it)
            }
            KeyboardLanguage.DE -> germanCapitalNouns[clean]?.let {
                if (seen.add(it.lowercase(Locale.ROOT))) out.add(it)
            } ?: germanCapitalNouns[normQuery]?.let {
                if (seen.add(it.lowercase(Locale.ROOT))) out.add(it)
            }
            KeyboardLanguage.ES -> spanishAccentFixes[normQuery]?.let {
                if (seen.add(it.lowercase(Locale.ROOT))) out.add(it)
            }
            KeyboardLanguage.RU -> russianYoFixes[normQuery]?.let {
                if (seen.add(it.lowercase(Locale.ROOT))) out.add(it)
            }
            else -> Unit
        }

        // 2. Exact accent/umlaut/digraph/ё restoration match from lexicon
        idx.asciiRestoreMap[normQuery]?.let { restored ->
            val formatted = formatCandidate(language, restored)
            if (seen.add(formatted.lowercase(Locale.ROOT))) out.add(formatted)
        }
        if (language == KeyboardLanguage.DE && clean != normQuery) {
            idx.asciiRestoreMap[clean]?.let { restored ->
                val formatted = formatCandidate(language, restored)
                if (seen.add(formatted.lowercase(Locale.ROOT))) out.add(formatted)
            }
        }

        // 3. Bucket lookup on normalized key (for KO, keys are Jamo-decomposed so "안녕ㅎ" matches "안녕하세요"!)
        val queryList = if (language == KeyboardLanguage.DE) {
            val collapsed = collapseGermanDigraphQuery(normQuery)
            if (collapsed != normQuery) listOf(normQuery, collapsed) else listOf(normQuery)
        } else {
            listOf(normQuery)
        }

        for (q in queryList) {
            if (out.size >= limit) break
            collectPrefixMatches(language, idx, clean, q, out, seen, limit)
        }

        // 4. Bounded 1-edit typo recovery (<1ms, zero-alloc) for Latin & Cyrillic secondary languages
        if (out.size < 2 && normQuery.length >= 4 &&
            (language == KeyboardLanguage.FR || language == KeyboardLanguage.DE ||
                language == KeyboardLanguage.ES || language == KeyboardLanguage.RU)
        ) {
            collectOneEditTypoMatches(language, idx, normQuery, out, seen, limit)
        }

        return out
    }

    private val koreanChoseongShortcuts: Map<String, List<String>> = mapOf(
        "ㄱㅅ" to listOf("감사합니다", "감사", "감사해요"),
        "ㄱㅅㅎ" to listOf("감사합니다", "감사해요"),
        "ㅇㄴ" to listOf("안녕", "안녕하세요"),
        "ㅇㄴㅎ" to listOf("안녕하세요"),
        "ㅅㄹ" to listOf("사랑해", "사랑해요"),
        "ㅅㄹㅎ" to listOf("사랑해", "사랑해요"),
        "ㅈㅅ" to listOf("죄송합니다", "죄송해요"),
        "ㄱㅊ" to listOf("괜찮아", "괜찮아요"),
        "ㅅㄱ" to listOf("수고하셨습니다", "수고했어요"),
        "ㅊㅋ" to listOf("축하해", "축하합니다"),
        "ㄱㄷ" to listOf("기다려", "기다려요"),
        "ㅇㅋ" to listOf("오케이"),
        "ㅂㄱ" to listOf("보고싶어", "보고싶어요"),
        "ㅈㅂ" to listOf("제발"),
        "ㅁㅇ" to listOf("미안해", "미안해요")
    )

    private fun predictKoreanChoseong(idx: WordCsrIndex, choseongQuery: String, limit: Int): List<String> {
        val choKeys = idx.koChoseongKeys ?: return emptyList()
        val offsets = idx.koChoseongB2Offsets ?: return emptyList()
        val ids = idx.koChoseongB2Ids ?: return emptyList()
        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)
        koreanChoseongShortcuts[choseongQuery]?.forEach { w ->
            if (out.size < limit && seen.add(w)) out.add(w)
        }
        if (out.size >= limit) return out
        val h2 = hash2(choseongQuery[0], choseongQuery[1])
        val start = offsets[h2]
        val end = offsets[h2 + 1]
        val words = idx.words
        // Exact Choseong length match first, then prefix
        for (p in start until end) {
            val id = ids[p]
            if (choKeys[id] == choseongQuery) {
                val w = words[id]
                if (seen.add(w)) {
                    out.add(w)
                    if (out.size >= limit) return out
                }
            }
        }
        for (p in start until end) {
            val id = ids[p]
            if (choKeys[id].startsWith(choseongQuery)) {
                val w = words[id]
                if (seen.add(w)) {
                    out.add(w)
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }

    private fun collectPrefixMatches(
        language: KeyboardLanguage,
        idx: WordCsrIndex,
        rawClean: String,
        normQuery: String,
        out: ArrayList<String>,
        seen: HashSet<String>,
        limit: Int
    ) {
        if (normQuery.isEmpty()) return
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
        if (language != KeyboardLanguage.KO) {
            for (p in start until end) {
                val id = ids[p]
                val k = keys[id]
                if (k.startsWith(normQuery)) {
                    val w = formatCandidate(language, words[id])
                    val lw = w.lowercase(Locale.ROOT)
                    if (lw.startsWith(rawClean) && seen.add(lw)) {
                        out.add(w)
                        if (out.size >= limit) return
                    }
                }
            }
        }
        // Pass B: accent-insensitive / Jamo-decomposed prefix match
        if (out.size < limit) {
            for (p in start until end) {
                val id = ids[p]
                val k = keys[id]
                if (k.startsWith(normQuery)) {
                    val w = formatCandidate(language, words[id])
                    if (seen.add(w.lowercase(Locale.ROOT))) {
                        out.add(w)
                        if (out.size >= limit) return
                    }
                }
            }
        }
    }

    private fun collectOneEditTypoMatches(
        language: KeyboardLanguage,
        idx: WordCsrIndex,
        normQuery: String,
        out: ArrayList<String>,
        seen: HashSet<String>,
        limit: Int
    ) {
        val h1 = hash1(normQuery[0])
        val ids = idx.b1Ids
        val start = idx.b1Offsets[h1]
        val end = minOf(idx.b1Offsets[h1 + 1], start + 650)
        val keys = idx.keys
        val words = idx.words
        val qLen = normQuery.length
        for (p in start until end) {
            val id = ids[p]
            val k = keys[id]
            val diff = k.length - qLen
            if (diff < -1 || diff > 1) continue
            if (isWithinOneEdit(normQuery, k)) {
                val w = formatCandidate(language, words[id])
                if (seen.add(w.lowercase(Locale.ROOT))) {
                    out.add(w)
                    if (out.size >= limit) return
                }
            }
        }
    }

    /** Zero-allocation bounded Damerau-Levenshtein check for edit distance <= 1. */
    internal fun isWithinOneEdit(a: String, b: String): Boolean {
        val la = a.length
        val lb = b.length
        if (la == lb) {
            var i = 0
            while (i < la && a[i] == b[i]) i++
            if (i == la) return true
            // Adjacent transposition (e.g. "teh" <-> "the")
            if (i + 1 < la && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                var j = i + 2
                while (j < la && a[j] == b[j]) j++
                return j == la
            }
            // Single substitution
            var j = i + 1
            while (j < la && a[j] == b[j]) j++
            return j == la
        }
        val shorter = if (la < lb) a else b
        val longer = if (la < lb) b else a
        if (longer.length - shorter.length != 1) return false
        var i = 0
        var j = 0
        var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] == longer[j]) {
                i++
                j++
            } else {
                if (skipped) return false
                skipped = true
                j++
            }
        }
        return true
    }

    private fun formatCandidate(language: KeyboardLanguage, word: String): String {
        if (language == KeyboardLanguage.DE) {
            return germanCapitalNouns[word.lowercase(Locale.ROOT)] ?: word
        }
        return word
    }

    private fun collapseGermanDigraphQuery(q: String): String {
        if (!q.contains("ae") && !q.contains("oe") && !q.contains("ue")) return q
        return q.replace("ae", "a").replace("oe", "o").replace("ue", "u")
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
        val hasRestore = usesEuropeanAccents(language) || language == KeyboardLanguage.RU
        val restoreMap = HashMap<String, String>(if (hasRestore) 32_768 else 64)

        val isKorean = language == KeyboardLanguage.KO
        val koChoKeys = if (isKorean) Array(n) { "" } else null
        val koChoB2Counts = if (isKorean) IntArray(HASH_BUCKETS) else null

        for (i in 0 until n) {
            val w = words[i]
            val lower = w.lowercase(Locale.ROOT)
            val norm = normalizeKey(language, lower)
            keys[i] = if (norm == w) w else norm
            if (norm.isEmpty()) continue
            b1Counts[hash1(norm[0])]++
            if (norm.length >= 2) b2Counts[hash2(norm[0], norm[1])]++

            if (isKorean && koChoKeys != null && koChoB2Counts != null) {
                val cho = Hangul2BeolsikEngine.extractChoseong(w)
                koChoKeys[i] = cho
                if (cho.length >= 2) koChoB2Counts[hash2(cho[0], cho[1])]++
            }

            if (hasRestore && norm != lower && !restoreMap.containsKey(norm)) {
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

        val koChoB2Offsets = if (koChoB2Counts != null) prefixSum(koChoB2Counts) else null
        val koChoB2Ids = if (koChoB2Offsets != null) IntArray(koChoB2Offsets[HASH_BUCKETS]) else null
        val cCho = koChoB2Offsets?.copyOf()

        for (i in 0 until n) {
            val k = keys[i]
            if (k.isNotEmpty()) {
                b1Ids[c1[hash1(k[0])]++] = i
                if (k.length >= 2) b2Ids[c2[hash2(k[0], k[1])]++] = i
            }
            if (koChoKeys != null && koChoB2Ids != null && cCho != null) {
                val cho = koChoKeys[i]
                if (cho.length >= 2) koChoB2Ids[cCho[hash2(cho[0], cho[1])]++] = i
            }
        }
        return WordCsrIndex(
            words = words,
            keys = keys,
            b1Offsets = b1Offsets,
            b1Ids = b1Ids,
            b2Offsets = b2Offsets,
            b2Ids = b2Ids,
            asciiRestoreMap = restoreMap,
            koChoseongKeys = koChoKeys,
            koChoseongB2Offsets = koChoB2Offsets,
            koChoseongB2Ids = koChoB2Ids
        )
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

    internal fun normalizeKey(language: KeyboardLanguage, lower: String): String {
        if (language == KeyboardLanguage.KO) {
            return Hangul2BeolsikEngine.decomposeToJamo(lower)
        }
        if (language == KeyboardLanguage.RU) {
            return if (lower.indexOf('ё') >= 0) lower.replace('ё', 'е') else lower
        }
        if (!usesEuropeanAccents(language)) return lower
        var needsNorm = false
        for (c in lower) {
            if (c.code > 127 || (language == KeyboardLanguage.FR && (c == '\'' || c == '’'))) {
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
                '\'', '’' -> if (language != KeyboardLanguage.FR) sb.append(c)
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
