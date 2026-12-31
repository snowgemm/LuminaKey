package com.example.data

import android.content.Context
import com.example.engine.KeyboardLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.GZIPInputStream

data class DictionaryPackInfo(
    val id: String,
    val languageCode: String,
    val title: String,
    val subtitle: String,
    val sizeKb: Int,
    val wordCount: Int,
    val url: String
)

data class LoadedPackData(
    val words: List<String> = emptyList(),
    val abbreviations: Map<String, List<String>> = emptyMap(),
    val bigrams: Map<String, List<String>> = emptyMap()
)

/**
 * Kho gói từ điển, từ viết tắt và cụm nối từ tích hợp sẵn hoàn toàn trong ứng dụng
 * (`assets/dict/builtin_packs.txt.gz`, ~29 KB nén). Hoạt động 100% ngoại tuyến,
 * không cần tải thêm từ mạng.
 */
object DictionaryPackManager {

    private const val BASE_URL = "https://snowgemm.github.io/LuminaKey/dictionaries/"
    private const val BUILTIN_ASSET_PATH = "dict/builtin_packs.txt.gz"
    private const val BUILTIN_ASSET_PLAIN_PATH = "dict/builtin_packs.txt"
    private const val LEGACY_PACKS_DIR = "dict_packs"

    private val packLock = Any()

    val defaultCatalog: List<DictionaryPackInfo> = listOf(
        DictionaryPackInfo("vi_extended", "vi", "Tiếng Việt Mở rộng", "Từ phổ thông Viet74K, nối từ và viết tắt", 48, 3200, "${BASE_URL}vi_extended.txt"),
        DictionaryPackInfo("en_extended", "en", "Tiếng Anh Mở rộng", "Oxford 3000+, giao tiếp và viết tắt", 36, 2400, "${BASE_URL}en_extended.txt"),
        DictionaryPackInfo("tech_office", "vi", "Công nghệ, Văn phòng, Tài chính", "Thuật ngữ IT, kế toán, ngân hàng, hợp đồng", 24, 1200, "${BASE_URL}tech_office.txt"),
        DictionaryPackInfo("chat_lifestyle", "vi", "Hội thoại mạng và Đời sống", "Ẩm thực, du lịch, mua sắm, địa danh VN", 22, 1100, "${BASE_URL}chat_lifestyle.txt"),
        DictionaryPackInfo("ja_pack", "ja", "Tiếng Nhật (日本語)", "Từ vựng thông dụng và viết tắt hội thoại", 26, 900, "${BASE_URL}ja_pack.txt"),
        DictionaryPackInfo("ko_pack", "ko", "Tiếng Hàn (한국어)", "Từ vựng Hangul và viết tắt 초성 phổ biến", 24, 850, "${BASE_URL}ko_pack.txt"),
        DictionaryPackInfo("zh_pack", "zh", "Tiếng Trung (中文)", "Từ vựng Hán tự thông dụng và viết tắt Pinyin", 28, 950, "${BASE_URL}zh_pack.txt"),
        DictionaryPackInfo("fr_pack", "fr", "Tiếng Pháp (Français)", "Từ vựng Pháp có dấu và viết tắt SMS", 22, 850, "${BASE_URL}fr_pack.txt"),
        DictionaryPackInfo("de_pack", "de", "Tiếng Đức (Deutsch)", "Từ vựng Đức có umlaut và viết tắt phổ thông", 22, 850, "${BASE_URL}de_pack.txt"),
        DictionaryPackInfo("es_pack", "es", "Tiếng Tây Ban Nha (Español)", "Từ vựng Tây Ban Nha và viết tắt trò chuyện", 22, 850, "${BASE_URL}es_pack.txt"),
        DictionaryPackInfo("ru_pack", "ru", "Tiếng Nga (Русский)", "Từ vựng Cyrillic và viết tắt giao tiếp", 24, 850, "${BASE_URL}ru_pack.txt"),
        DictionaryPackInfo("th_pack", "th", "Tiếng Thái (ภาษาไทย)", "Từ vựng tiếng Thái thông dụng và giao tiếp", 22, 800, "${BASE_URL}th_pack.txt")
    )

    private val allBuiltinIds: Set<String> = defaultCatalog.map { it.id }.toSet()

    private val _installedPackIds = MutableStateFlow<Set<String>>(allBuiltinIds)
    val installedPackIds: StateFlow<Set<String>> = _installedPackIds.asStateFlow()

    private val revisionCounter = java.util.concurrent.atomic.AtomicInteger(0)
    val revision: Int get() = revisionCounter.get()

    @Volatile
    private var loadedByLang: Map<String, LoadedPackData> = emptyMap()

    @Volatile
    private var builtinLoaded: Boolean = false

    internal fun isAllowedPackUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        if (trimmed.contains("..") || trimmed.contains('\\')) return false
        return runCatching {
            val uri = URI(trimmed).normalize()
            uri.scheme.equals("https", ignoreCase = true) &&
                uri.host.equals("snowgemm.github.io", ignoreCase = true) &&
                (uri.path ?: "").startsWith("/LuminaKey/dictionaries/")
        }.getOrDefault(false)
    }

    /**
     * Nạp toàn bộ từ vựng chuyên đề, từ viết tắt và cụm nối từ tích hợp sẵn trong APK.
     * Đồng thời dọn dẹp thư mục gói tải cũ (nếu còn từ phiên bản trước) để giải phóng bộ nhớ máy.
     */
    fun refreshInstalledAndLoad(context: Context) {
        synchronized(packLock) {
            if (builtinLoaded && loadedByLang.isNotEmpty()) {
                _installedPackIds.value = allBuiltinIds
                return
            }
            val parsedByLang = runCatching {
                val am = context.applicationContext.assets
                val stream = runCatching { GZIPInputStream(am.open(BUILTIN_ASSET_PATH), 16_384) }
                    .getOrElse { am.open(BUILTIN_ASSET_PLAIN_PATH) }
                stream.use { input ->
                    BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                        parseBundledPacksText(reader.readText())
                    }
                }
            }.getOrDefault(emptyMap())

            loadedByLang = parsedByLang
            _installedPackIds.value = allBuiltinIds
            builtinLoaded = parsedByLang.isNotEmpty()
            revisionCounter.incrementAndGet()

            // Dọn các tệp gói từ điển tải cũ từ phiên bản trước vì toàn bộ đã gộp sẵn vào app.
            runCatching {
                val dp = context.applicationContext.createDeviceProtectedStorageContext()
                val legacyDir = File(dp.filesDir, LEGACY_PACKS_DIR)
                if (legacyDir.exists() && legacyDir.isDirectory) {
                    legacyDir.listFiles()?.forEach { runCatching { it.delete() } }
                }
            }
        }
    }

    /** Phân tích định dạng gói nhiều ngôn ngữ với tiêu đề `[lang=<code>]`. */
    internal fun parseBundledPacksText(raw: String): Map<String, LoadedPackData> {
        val grouped = mutableMapOf<String, MutableList<String>>()
        val abbrevs = mutableMapOf<String, MutableMap<String, MutableList<String>>>()
        val bigrams = mutableMapOf<String, MutableMap<String, MutableList<String>>>()
        var currentLang = "vi"

        raw.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            if (line.startsWith("[lang=") && line.endsWith("]")) {
                currentLang = line.substring(6, line.length - 1).trim().lowercase(Locale.ROOT).ifEmpty { "vi" }
                return@forEach
            }
            when {
                line.startsWith("abbr:") -> {
                    val body = line.removePrefix("abbr:")
                    val eq = body.indexOf('=')
                    if (eq > 0 && eq < body.lastIndex) {
                        val key = body.substring(0, eq).trim().lowercase(Locale.ROOT)
                        val vals = body.substring(eq + 1).split('|').map { it.trim() }.filter { it.isNotEmpty() }
                        if (key.isNotEmpty() && vals.isNotEmpty()) {
                            abbrevs.getOrPut(currentLang) { LinkedHashMap() }
                                .getOrPut(key) { ArrayList() }
                                .addAll(vals)
                        }
                    }
                }
                line.startsWith("bi:") -> {
                    val body = line.removePrefix("bi:")
                    val eq = body.indexOf('=')
                    if (eq > 0 && eq < body.lastIndex) {
                        val prev = body.substring(0, eq).trim().lowercase(Locale.ROOT)
                        val nexts = body.substring(eq + 1).split('|').map { it.trim() }.filter { it.isNotEmpty() }
                        if (prev.isNotEmpty() && nexts.isNotEmpty()) {
                            bigrams.getOrPut(currentLang) { LinkedHashMap() }
                                .getOrPut(prev) { ArrayList() }
                                .addAll(nexts)
                        }
                    }
                }
                else -> grouped.getOrPut(currentLang) { ArrayList() }.add(line)
            }
        }

        val allLangs = grouped.keys + abbrevs.keys + bigrams.keys
        return allLangs.associateWith { lang ->
            LoadedPackData(
                words = grouped[lang].orEmpty().distinct(),
                abbreviations = abbrevs[lang].orEmpty().mapValues { (_, list) -> list.distinct() },
                bigrams = bigrams[lang].orEmpty().mapValues { (_, list) -> list.distinct() }
            )
        }
    }

    /** Phân tích định dạng gói từ điển gọn: `#` bình luận, `abbr:k=v1|v2`, `bi:w1=w2|w3`, còn lại là từ vựng. */
    fun parsePackText(raw: String): LoadedPackData {
        val words = ArrayList<String>()
        val abbreviations = LinkedHashMap<String, List<String>>()
        val bigrams = LinkedHashMap<String, List<String>>()
        raw.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            when {
                line.startsWith("abbr:") -> {
                    val body = line.removePrefix("abbr:")
                    val eq = body.indexOf('=')
                    if (eq > 0 && eq < body.lastIndex) {
                        val key = body.substring(0, eq).trim().lowercase(Locale.ROOT)
                        val vals = body.substring(eq + 1).split('|').map { it.trim() }.filter { it.isNotEmpty() }
                        if (key.isNotEmpty() && vals.isNotEmpty()) abbreviations[key] = vals
                    }
                }
                line.startsWith("bi:") -> {
                    val body = line.removePrefix("bi:")
                    val eq = body.indexOf('=')
                    if (eq > 0 && eq < body.lastIndex) {
                        val prev = body.substring(0, eq).trim().lowercase(Locale.ROOT)
                        val nexts = body.substring(eq + 1).split('|').map { it.trim() }.filter { it.isNotEmpty() }
                        if (prev.isNotEmpty() && nexts.isNotEmpty()) bigrams[prev] = nexts
                    }
                }
                else -> words.add(line)
            }
        }
        return LoadedPackData(words = words, abbreviations = abbreviations, bigrams = bigrams)
    }

    fun getExtraWords(language: KeyboardLanguage): List<String> =
        loadedByLang[language.code]?.words.orEmpty()

    fun getExtraAbbreviations(language: KeyboardLanguage): Map<String, List<String>> =
        loadedByLang[language.code]?.abbreviations.orEmpty()

    fun getExtraBigrams(language: KeyboardLanguage): Map<String, List<String>> =
        loadedByLang[language.code]?.bigrams.orEmpty()

    fun predictFromInstalledPack(language: KeyboardLanguage, prefix: String, limit: Int = 4): List<String> {
        val clean = prefix.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return emptyList()
        val words = loadedByLang[language.code]?.words ?: return emptyList()
        val strippedClean = com.example.engine.FastTextTables.stripDiacriticsFast(clean)
        val exact = ArrayList<String>(2)
        val starts = ArrayList<String>(limit * 2)
        val asciiStarts = ArrayList<String>(limit * 2)
        val fuzzy = ArrayList<String>(2)

        for (w in words) {
            val lw = w.lowercase(Locale.ROOT)
            val asciiW = com.example.engine.FastTextTables.stripDiacriticsFast(lw)
            when {
                lw == clean || (strippedClean.length >= 2 && asciiW == strippedClean) -> exact.add(w)
                lw.startsWith(clean) -> if (starts.size < limit * 2) starts.add(w)
                strippedClean.length >= 2 && asciiW.startsWith(strippedClean) ->
                    if (asciiStarts.size < limit * 2) asciiStarts.add(w)
                strippedClean.length >= 4 && asciiW.length == strippedClean.length && fuzzy.size < 2 -> {
                    var diffs = 0
                    var adjacent = true
                    for (i in strippedClean.indices) {
                        if (strippedClean[i] != asciiW[i]) {
                            diffs++
                            if (diffs > 1 || com.example.engine.FastTextTables.hitboxDistance(strippedClean[i], asciiW[i]) > 1.55f) {
                                adjacent = false
                                break
                            }
                        }
                    }
                    if (diffs == 1 && adjacent) fuzzy.add(w)
                }
            }
            if (exact.size + starts.size >= limit * 2) break
        }
        return (exact + starts + asciiStarts + fuzzy).distinct().take(limit)
    }

    /** Mọi gói ngôn ngữ đã tích hợp sẵn trong ứng dụng nên luôn sẵn sàng mà không gọi mạng. */
    suspend fun autoDownloadLanguagePackIfNeeded(context: Context, languageCode: String): Boolean {
        refreshInstalledAndLoad(context)
        return true
    }

    suspend fun fetchCatalog(): List<DictionaryPackInfo> = defaultCatalog

    suspend fun downloadPack(context: Context, pack: DictionaryPackInfo): Result<Unit> {
        refreshInstalledAndLoad(context)
        return Result.success(Unit)
    }

    fun deletePack(context: Context, packId: String): Boolean = false

    fun isInstalled(packId: String): Boolean = packId in allBuiltinIds

    fun installedStorageKb(context: Context): Int = 0
}
