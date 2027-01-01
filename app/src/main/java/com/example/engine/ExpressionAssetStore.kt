package com.example.engine

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream

/**
 * Rust-inspired On-Demand Lazy GZIP Asset Store for the 5-tab Expression Drawer:
 * - `assets/expr/emoji_catalog.txt.gz`: 1,906 base Unicode 16.0 emojis (3,781 incl. 5 skin tones) + official CLDR VI/EN + Gen Z keywords
 * - `assets/expr/kitchen_index.txt.gz`: 113,687 verified Google Emoji Kitchen mashup pairs across 543 base emojis (0% 404 URLs)
 * - `assets/expr/kaomoji_symbols.txt.gz`: 1,037 Kaomoji (28 groups) + 1,712 Symbols (24 groups)
 *
 * Consumes 0 bytes RAM at IME startup; loads asynchronously when ExpressionDrawer opens, and
 * evicts cleanly on `trimMemory()`.
 */
object ExpressionAssetStore {

    internal class EmojiSnapshot(
        val categories: List<EmojiCategory>,
        val allItems: List<EmojiEntry>,
        val skinToneSet: Set<String>
    )

    internal class KitchenSnapshot(
        val leftCodes: Array<String>,
        val pairCountByLeft: IntArray,
        val rawSpecsByLeft: Array<String>,
        val codeToIndex: HashMap<String, Int>,
        val totalPairs: Int
    )

    internal class KaomojiSymbolSnapshot(
        val kaomojiGroups: List<KaomojiGroup>,
        val symbolGroups: List<SymbolGroup>,
        val kaomojiKeywords: Map<String, String>,
        val symbolKeywords: Map<String, String>,
        val totalKaomoji: Int,
        val totalSymbols: Int
    )

    private val loadStarted = AtomicBoolean(false)
    private val rev = AtomicInteger(0)

    @Volatile internal var emojiSnapshot: EmojiSnapshot? = null
        private set
    @Volatile internal var kitchenSnapshot: KitchenSnapshot? = null
        private set
    @Volatile internal var ksSnapshot: KaomojiSymbolSnapshot? = null
        private set

    val revision: Int get() = rev.get()
    val isLoaded: Boolean get() = emojiSnapshot != null && kitchenSnapshot != null && ksSnapshot != null

    fun trimMemory() {
        emojiSnapshot = null
        kitchenSnapshot = null
        ksSnapshot = null
        loadStarted.set(false)
        rev.incrementAndGet()
    }

    fun ensureLoaded(context: Context): Boolean {
        if (isLoaded) return true
        if (!loadStarted.compareAndSet(false, true)) return isLoaded
        return runCatching {
            val am = context.applicationContext.assets
            emojiSnapshot = GZIPInputStream(am.open("expr/emoji_catalog.txt.gz"), 16_384).use { parseEmojis(it) }
            kitchenSnapshot = GZIPInputStream(am.open("expr/kitchen_index.txt.gz"), 16_384).use { parseKitchen(it) }
            ksSnapshot = GZIPInputStream(am.open("expr/kaomoji_symbols.txt.gz"), 16_384).use { parseKaomojiSymbols(it) }
            rev.incrementAndGet()
            true
        }.getOrElse {
            loadStarted.set(false)
            false
        }
    }

    /** JVM test hook: load directly from `app/src/main/assets/expr` directory. */
    fun loadFromDirectoryForTest(dir: File): Boolean {
        val eFile = File(dir, "emoji_catalog.txt.gz")
        val kFile = File(dir, "kitchen_index.txt.gz")
        val ksFile = File(dir, "kaomoji_symbols.txt.gz")
        if (!eFile.exists() || !kFile.exists() || !ksFile.exists()) return false
        emojiSnapshot = GZIPInputStream(eFile.inputStream().buffered(16_384), 16_384).use { parseEmojis(it) }
        kitchenSnapshot = GZIPInputStream(kFile.inputStream().buffered(16_384), 16_384).use { parseKitchen(it) }
        ksSnapshot = GZIPInputStream(ksFile.inputStream().buffered(16_384), 16_384).use { parseKaomojiSymbols(it) }
        loadStarted.set(true)
        rev.incrementAndGet()
        return true
    }

    fun loadedEmojiCount(): Int = emojiSnapshot?.allItems?.size ?: 0
    fun loadedKitchenPairCount(): Int = kitchenSnapshot?.totalPairs ?: 0
    fun loadedKaomojiCount(): Int = ksSnapshot?.totalKaomoji ?: 0
    fun loadedSymbolCount(): Int = ksSnapshot?.totalSymbols ?: 0

    fun daySeed(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
    }

    /** Converts a Google Emoji Kitchen codepoint token like `u1f602` or `u2764-ufe0f` back to a String emoji. */
    fun codeToEmoji(code: String): String {
        val parts = code.split('-')
        val sb = StringBuilder(parts.size * 2)
        for (p in parts) {
            val hex = if (p.startsWith("u") || p.startsWith("U")) p.substring(1) else p
            val cp = hex.toIntOrNull(16) ?: continue
            sb.append(Character.toChars(cp))
        }
        return sb.toString()
    }

    /** Normalizes an emoji into its `uXXXX` kitchen key (with and without `ufe0f`). */
    private fun emojiToKitchenCodeVariants(emoji: String): Pair<String, String> {
        val full = ArrayList<String>(4)
        val stripped = ArrayList<String>(4)
        var i = 0
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            val hex = "u" + Integer.toHexString(cp).lowercase(Locale.ROOT)
            full.add(hex)
            if (cp != 0xFE0F) stripped.add(hex)
            i += Character.charCount(cp)
        }
        return full.joinToString("-") to stripped.joinToString("-")
    }

    /**
     * Exact verified Google CDN release date for `(left, right)` from our 113,687-pair index.
     * Returns `(resolvedLeftCode, resolvedRightCode, verifiedDate)` or null if not indexed.
     */
    fun resolveVerifiedKitchen(leftEmoji: String, rightEmoji: String): Triple<String, String, String>? {
        val snap = kitchenSnapshot ?: return null
        val (lFull, lStrip) = emojiToKitchenCodeVariants(leftEmoji)
        val (rFull, rStrip) = emojiToKitchenCodeVariants(rightEmoji)
        findPairDate(snap, lFull, rFull)?.let { return Triple(lFull, rFull, it) }
        findPairDate(snap, lStrip, rStrip)?.let { return Triple(lStrip, rStrip, it) }
        findPairDate(snap, lFull, rStrip)?.let { return Triple(lFull, rStrip, it) }
        findPairDate(snap, lStrip, rFull)?.let { return Triple(lStrip, rFull, it) }
        // Try swapped order
        findPairDate(snap, rFull, lFull)?.let { return Triple(rFull, lFull, it) }
        findPairDate(snap, rStrip, lStrip)?.let { return Triple(rStrip, lStrip, it) }
        return null
    }

    private fun findPairDate(snap: KitchenSnapshot, leftCode: String, rightCode: String): String? {
        val idx = snap.codeToIndex[leftCode] ?: return null
        val spec = snap.rawSpecsByLeft[idx]
        var groupStart = 0
        while (groupStart < spec.length) {
            val semi = spec.indexOf(';', groupStart).let { if (it < 0) spec.length else it }
            val colon = spec.indexOf(':', groupStart)
            if (colon in (groupStart + 1) until semi) {
                val date = spec.substring(groupStart, colon)
                var tokStart = colon + 1
                while (tokStart < semi) {
                    val comma = spec.indexOf(',', tokStart).let { if (it < 0 || it > semi) semi else it }
                    if (comma - tokStart == rightCode.length &&
                        spec.regionMatches(tokStart, rightCode, 0, rightCode.length)
                    ) {
                        return date
                    }
                    tokStart = comma + 1
                }
            }
            groupStart = semi + 1
        }
        return null
    }

    /** Returns verified Google Emoji Kitchen mashup pairs for a chosen base emoji (0% 404). */
    fun verifiedPairsForBaseEmoji(baseEmoji: String, limit: Int = 24, shuffleSeed: Int = 0): List<KitchenMashupPair> {
        val snap = kitchenSnapshot ?: return emptyList()
        val (full, strip) = emojiToKitchenCodeVariants(baseEmoji)
        val idx = snap.codeToIndex[full] ?: snap.codeToIndex[strip] ?: return emptyList()
        val leftCode = snap.leftCodes[idx]
        val leftStr = codeToEmoji(leftCode)
        val spec = snap.rawSpecsByLeft[idx]
        val collected = ArrayList<KitchenMashupPair>(64)

        var groupStart = 0
        while (groupStart < spec.length) {
            val semi = spec.indexOf(';', groupStart).let { if (it < 0) spec.length else it }
            val colon = spec.indexOf(':', groupStart)
            if (colon in (groupStart + 1) until semi) {
                val date = spec.substring(groupStart, colon)
                var tokStart = colon + 1
                while (tokStart < semi) {
                    val comma = spec.indexOf(',', tokStart).let { if (it < 0 || it > semi) semi else it }
                    if (comma > tokStart) {
                        val rightCode = spec.substring(tokStart, comma)
                        if (rightCode != leftCode) {
                            collected.add(KitchenMashupPair(leftStr, codeToEmoji(rightCode), date))
                        }
                    }
                    tokStart = comma + 1
                }
            }
            groupStart = semi + 1
        }
        if (collected.isEmpty()) return emptyList()
        if (shuffleSeed == 0) return collected.take(limit)
        val step = 17.coerceAtLeast(1)
        val offset = ((shuffleSeed * 31) and 0x7FFFFFFF) % collected.size
        val rotated = ArrayList<KitchenMashupPair>(limit.coerceAtMost(collected.size))
        val used = HashSet<Int>(limit * 2)
        var pos = offset
        while (rotated.size < limit && rotated.size < collected.size) {
            if (used.add(pos)) rotated.add(collected[pos])
            pos = (pos + step) % collected.size
            if (used.size == collected.size) break
        }
        return rotated
    }

    /** Returns a fresh, verified set of trending/shuffled Emoji Kitchen pairs from all 543 base emojis (113,687 pairs). */
    fun trendingKitchenPairs(shuffleSeed: Int = 0, limit: Int = 80): List<KitchenMashupPair> {
        val snap = kitchenSnapshot ?: return emptyList()
        if (snap.leftCodes.isEmpty()) return emptyList()
        val seed = daySeed() + shuffleSeed * 97
        val out = ArrayList<KitchenMashupPair>(limit)
        val seen = HashSet<String>(limit * 2)
        val poolSize = snap.leftCodes.size
        var cursor = (seed and 0x7FFFFFFF) % poolSize
        val stride = if (poolSize > 17) 17 else 1
        var attempts = 0
        while (out.size < limit && attempts < limit * 3) {
            attempts++
            val leftStr = codeToEmoji(snap.leftCodes[cursor])
            val pairs = verifiedPairsForBaseEmoji(leftStr, limit = 4, shuffleSeed = seed + attempts)
            for (p in pairs) {
                if (seen.add(p.pairKey)) {
                    out.add(p)
                    if (out.size >= limit) break
                }
            }
            cursor = (cursor + stride) % poolSize
        }
        return out
    }

    /** Returns available Kitchen base emojis for the interactive 2-emoji mixer. */
    fun kitchenBaseEmojis(limit: Int = 64): List<String> {
        val snap = kitchenSnapshot ?: return EmojiCatalog.emojiKitchenPartners
        if (snap.leftCodes.isEmpty()) return EmojiCatalog.emojiKitchenPartners
        val priority = listOf(
            "😂", "🥰", "😭", "🥺", "🔥", "❤️", "😎", "🤩", "😡", "😴",
            "🐱", "🐶", "👻", "💀", "🤡", "✨", "🥳", "🎉", "☕", "🧋",
            "🌸", "🌙", "⭐", "🤔", "😱", "🤗", "🤑", "🤯", "🫠", "🫶"
        )
        val out = ArrayList<String>(limit)
        val seen = HashSet<String>(limit * 2)
        for (p in priority) {
            val (full, strip) = emojiToKitchenCodeVariants(p)
            if ((full in snap.codeToIndex || strip in snap.codeToIndex) && seen.add(p)) {
                out.add(p)
            }
        }
        for (code in snap.leftCodes) {
            if (out.size >= limit) break
            val e = codeToEmoji(code)
            if (e.isNotEmpty() && seen.add(e)) out.add(e)
        }
        return out
    }

    fun searchKaomoji(query: String, limit: Int = 60): List<String> {
        val snap = ksSnapshot ?: return emptyList()
        val q = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<String>(limit)
        for (g in snap.kaomojiGroups) {
            val kw = snap.kaomojiKeywords[g.id].orEmpty()
            val labelNorm = FastTextTables.stripDiacriticsFast(g.label.lowercase(Locale.ROOT))
            if (kw.contains(q) || labelNorm.contains(q)) {
                for (item in g.items) {
                    out.add(item)
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }

    fun searchSymbols(query: String, limit: Int = 80): List<String> {
        val snap = ksSnapshot ?: return emptyList()
        val q = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<String>(limit)
        for (g in snap.symbolGroups) {
            val kw = snap.symbolKeywords[g.id].orEmpty()
            val labelNorm = FastTextTables.stripDiacriticsFast(g.label.lowercase(Locale.ROOT))
            if (kw.contains(q) || labelNorm.contains(q)) {
                for (item in g.items) {
                    out.add(item)
                    if (out.size >= limit) return out
                }
            }
        }
        return out
    }

    private fun parseEmojis(stream: InputStream): EmojiSnapshot {
        val groupOrder = listOf(
            "smileys" to ("😀" to "Mặt cười"),
            "people" to ("👋" to "Người và cử chỉ"),
            "animals" to ("🐱" to "Động vật và thiên nhiên"),
            "food" to ("🧋" to "Đồ ăn và đồ uống"),
            "travel" to ("✈️" to "Du lịch và địa điểm"),
            "activities" to ("🎉" to "Hoạt động"),
            "objects" to ("💡" to "Đồ vật"),
            "symbols" to ("❤️" to "Biểu tượng"),
            "flags" to ("🇻🇳" to "Quốc kỳ")
        )
        val buckets = LinkedHashMap<String, MutableList<EmojiEntry>>(12)
        groupOrder.forEach { (id, _) -> buckets[id] = ArrayList(256) }
        val allItems = ArrayList<EmojiEntry>(2000)
        val skinSet = HashSet<String>(256)

        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 32_768).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val parts = line.split('\t')
                if (parts.size < 4) continue
                val symbol = parts[0]
                val groupId = parts[1]
                val skinFlag = parts[2] == "1"
                val kw = parts[3]
                val item = EmojiEntry(symbol, kw)
                buckets.getOrPut(groupId) { ArrayList() }.add(item)
                allItems.add(item)
                if (skinFlag) skinSet.add(symbol)
            }
        }

        // Append Unicode 16.0 / 17.0 additions if not already in the compressed catalog
        val existingSymbols = HashSet<String>(allItems.size * 2)
        for (it in allItems) existingSymbols.add(it.symbol)
        for ((gid, entry) in EmojiCatalog.unicode17Entries) {
            if (existingSymbols.add(entry.symbol)) {
                buckets.getOrPut(gid) { ArrayList() }.add(entry)
                allItems.add(entry)
            }
        }

        val cats = groupOrder.mapNotNull { (id, meta) ->
            val items = buckets[id].orEmpty()
            if (items.isEmpty()) null else EmojiCategory(id, meta.second, meta.first, items)
        }
        return EmojiSnapshot(cats, allItems, skinSet)
    }

    private fun parseKitchen(stream: InputStream): KitchenSnapshot {
        val leftList = ArrayList<String>(600)
        val specList = ArrayList<String>(600)
        val countList = ArrayList<Int>(600)
        var total = 0
        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 32_768).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val tab = line.indexOf('\t')
                if (tab <= 0 || tab >= line.lastIndex) continue
                val leftCode = line.substring(0, tab)
                val spec = line.substring(tab + 1)
                // Count pairs (number of commas + number of semicolons + 1)
                var c = 1
                for (ch in spec) if (ch == ',' || ch == ';') c++
                leftList.add(leftCode)
                specList.add(spec)
                countList.add(c)
                total += c
            }
        }
        val n = leftList.size
        val leftCodes = Array(n) { leftList[it] }
        val rawSpecs = Array(n) { specList[it] }
        val counts = IntArray(n) { countList[it] }
        val map = HashMap<String, Int>(n * 2)
        for (i in 0 until n) map[leftCodes[i]] = i
        return KitchenSnapshot(leftCodes, counts, rawSpecs, map, total)
    }

    private fun parseKaomojiSymbols(stream: InputStream): KaomojiSymbolSnapshot {
        val kaoGroups = ArrayList<KaomojiGroup>(32)
        val symGroups = ArrayList<SymbolGroup>(28)
        val kaoKw = HashMap<String, String>(32)
        val symKw = HashMap<String, String>(28)
        var totalKao = 0
        var totalSym = 0

        BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8), 16_384).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                val parts = line.split('\t')
                if (parts.size < 5) continue
                val kind = parts[0]
                val gid = parts[1]
                val title = parts[2]
                val kw = parts[3]
                val items = parts[4].split('\u001f').filter { it.isNotEmpty() }
                if (items.isEmpty()) continue
                if (kind == "K") {
                    kaoGroups.add(KaomojiGroup(gid, title, items))
                    kaoKw[gid] = kw
                    totalKao += items.size
                } else if (kind == "S") {
                    symGroups.add(SymbolGroup(gid, title, items))
                    symKw[gid] = kw
                    totalSym += items.size
                }
            }
        }
        return KaomojiSymbolSnapshot(kaoGroups, symGroups, kaoKw, symKw, totalKao, totalSym)
    }
}
