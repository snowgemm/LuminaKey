package com.example.data

import android.content.Context
import com.example.engine.KeyboardLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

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
 * Kho gói từ điển 2 tầng tải về máy (nhẹ APK, bền vững qua cập nhật trong deviceProtectedStorage).
 * Người dùng chỉ tải ngôn ngữ hoặc chủ đề họ cần và có thể xóa bất cứ lúc nào để tiết kiệm dung lượng.
 */
object DictionaryPackManager {

    private const val BASE_URL = "https://snowgemm.github.io/LuminaKey/dictionaries/"
    private const val MANIFEST_URL = "${BASE_URL}manifest.json"
    private const val PACKS_DIR = "dict_packs"
    private const val MAX_MANIFEST_BYTES = 512 * 1024
    private const val MAX_PACK_BYTES = 2 * 1024 * 1024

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

    private val _installedPackIds = MutableStateFlow<Set<String>>(emptySet())
    val installedPackIds: StateFlow<Set<String>> = _installedPackIds.asStateFlow()

    private val revisionCounter = java.util.concurrent.atomic.AtomicInteger(0)
    val revision: Int get() = revisionCounter.get()

    @Volatile
    private var loadedByLang: Map<String, LoadedPackData> = emptyMap()

    private val autoDownloadAttempted = java.util.Collections.synchronizedSet(HashSet<String>())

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

    private fun readBoundedUtf8(stream: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = stream.read(buf)
            if (n <= 0) break
            total += n
            require(total <= maxBytes) { "Tệp vượt quá dung lượng cho phép" }
            out.write(buf, 0, n)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    private fun packsDir(context: Context): File {
        val dp = context.applicationContext.createDeviceProtectedStorageContext()
        return File(dp.filesDir, PACKS_DIR).apply { mkdirs() }
    }

    private fun packFile(context: Context, packId: String): File {
        val safeId = packId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifEmpty { "pack" }
        return File(packsDir(context), "$safeId.txt")
    }

    fun refreshInstalledAndLoad(context: Context) {
        synchronized(packLock) {
            runCatching {
                val dir = packsDir(context)
                val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") && f.length() > 0L }.orEmpty()
                val ids = files.map { it.name.removeSuffix(".txt") }.toSet()
                _installedPackIds.value = ids
                val grouped = mutableMapOf<String, MutableList<String>>()
                val abbrevs = mutableMapOf<String, MutableMap<String, MutableList<String>>>()
                val bigrams = mutableMapOf<String, MutableMap<String, MutableList<String>>>()

                files.forEach { file ->
                    val packId = file.name.removeSuffix(".txt")
                    val lang = defaultCatalog.firstOrNull { it.id == packId }?.languageCode
                        ?: packId.substringBefore('_').lowercase(Locale.ROOT)
                    val parsed = parsePackText(runCatching { file.readText() }.getOrDefault(""))
                    grouped.getOrPut(lang) { ArrayList() }.addAll(parsed.words)
                    val langAbbr = abbrevs.getOrPut(lang) { LinkedHashMap() }
                    parsed.abbreviations.forEach { (k, v) ->
                        langAbbr.getOrPut(k) { ArrayList() }.addAll(v)
                    }
                    val langBi = bigrams.getOrPut(lang) { LinkedHashMap() }
                    parsed.bigrams.forEach { (k, v) ->
                        langBi.getOrPut(k) { ArrayList() }.addAll(v)
                    }
                }

                val allLangs = grouped.keys + abbrevs.keys + bigrams.keys
                loadedByLang = allLangs.associateWith { lang ->
                    LoadedPackData(
                        words = grouped[lang].orEmpty().distinct(),
                        abbreviations = abbrevs[lang].orEmpty().mapValues { (_, list) -> list.distinct() },
                        bigrams = bigrams[lang].orEmpty().mapValues { (_, list) -> list.distinct() }
                    )
                }
                revisionCounter.incrementAndGet()
            }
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

    /**
     * Automatically downloads the matching language dictionary pack in the background
     * when a user enables a secondary language (JA/KO/ZH/FR/DE/ES/RU/TH) and it is not installed yet.
     */
    suspend fun autoDownloadLanguagePackIfNeeded(context: Context, languageCode: String): Boolean {
        val code = languageCode.trim().lowercase(Locale.ROOT)
        if (code.isEmpty() || code == "vi" || code == "en") return false
        val pack = defaultCatalog.firstOrNull { it.languageCode == code } ?: return false
        if (isInstalled(pack.id)) return true
        if (!autoDownloadAttempted.add(pack.id)) return false
        val result = downloadPack(context, pack)
        if (result.isFailure) autoDownloadAttempted.remove(pack.id)
        return result.isSuccess
    }

    suspend fun fetchCatalog(): List<DictionaryPackInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                if (code in 200..299) {
                    val json = conn.inputStream.use { readBoundedUtf8(it, MAX_MANIFEST_BYTES) }
                    val root = JSONObject(json)
                    val arr: JSONArray = root.optJSONArray("packs") ?: return@runCatching defaultCatalog
                    buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val id = o.optString("id").trim()
                            val file = o.optString("file").trim()
                            val resolvedUrl = if (file.startsWith("https://", ignoreCase = true)) file else "$BASE_URL$file"
                            if (id.isNotEmpty() && file.isNotEmpty() && isAllowedPackUrl(resolvedUrl)) {
                                add(
                                    DictionaryPackInfo(
                                        id = id,
                                        languageCode = o.optString("lang", "vi"),
                                        title = o.optString("title", id),
                                        subtitle = o.optString("subtitle", ""),
                                        sizeKb = o.optInt("sizeKb", 24),
                                        wordCount = o.optInt("wordCount", 800),
                                        url = resolvedUrl
                                    )
                                )
                            }
                        }
                    }.ifEmpty { defaultCatalog }
                } else {
                    defaultCatalog
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(defaultCatalog)
    }

    suspend fun downloadPack(context: Context, pack: DictionaryPackInfo): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(isAllowedPackUrl(pack.url)) { "Địa chỉ gói từ điển không hợp lệ" }
            val conn = (URL(pack.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 15_000
                requestMethod = "GET"
            }
            val text = try {
                val code = conn.responseCode
                require(code in 200..299) { "Máy chủ chưa sẵn sàng (mã $code)" }
                conn.inputStream.use { readBoundedUtf8(it, MAX_PACK_BYTES) }
            } finally {
                conn.disconnect()
            }
            require(text.isNotBlank()) { "Gói từ điển trống" }
            synchronized(packLock) {
                val dst = packFile(context, pack.id)
                dst.parentFile?.mkdirs()
                val tmp = File(dst.parentFile, "${dst.name}.${UUID.randomUUID()}.tmp")
                try {
                    tmp.writeText(text, StandardCharsets.UTF_8)
                    val renamed = tmp.renameTo(dst) || run {
                        dst.writeText(text, StandardCharsets.UTF_8)
                        true
                    }
                    check(renamed) { "Không lưu được gói từ điển vào máy" }
                } finally {
                    if (tmp.exists()) runCatching { tmp.delete() }
                }
            }
            refreshInstalledAndLoad(context)
        }
    }

    fun deletePack(context: Context, packId: String): Boolean {
        val ok = synchronized(packLock) {
            runCatching { packFile(context, packId).delete() }.getOrDefault(false)
        }
        refreshInstalledAndLoad(context)
        return ok
    }

    fun isInstalled(packId: String): Boolean = packId in _installedPackIds.value

    fun installedStorageKb(context: Context): Int {
        val bytes = runCatching { packsDir(context).listFiles()?.sumOf { it.length() } }.getOrNull() ?: 0L
        return ((bytes + 1023L) / 1024L).toInt()
    }
}
