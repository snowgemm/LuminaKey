package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

data class WebSearchResultItem(
    val title: String,
    val url: String,
    val displayDomain: String,
    val snippet: String,
    val isWikipediaSummary: Boolean = false
)

data class WebReaderArticle(
    val title: String,
    val url: String,
    val displayDomain: String,
    val summary: String,
    val paragraphs: List<String>,
    val isLimitedPreview: Boolean = false,
    val notice: String? = null
)

sealed interface WebLookupUiState {
    data object Idle : WebLookupUiState
    data class Loading(val label: String) : WebLookupUiState
    data class Results(
        val query: String,
        val items: List<WebSearchResultItem>,
        val wikiLead: WebSearchResultItem? = null
    ) : WebLookupUiState
    data class Reader(
        val article: WebReaderArticle,
        val previousResults: Results? = null
    ) : WebLookupUiState
    data class Error(
        val message: String,
        val fallbackUrl: String? = null,
        val previousResults: Results? = null
    ) : WebLookupUiState
}

/**
 * Lightweight pure-HTTP in-keyboard web search & article reader (< 2 MB RAM, zero WebView,
 * zero browsing history saved). Enforces strict scheme/SSRF validation across every redirect hop,
 * strict 512 KB byte cap, and 4s connect / 6s read timeouts.
 */
object WebSearchEngine {

    const val CONNECT_TIMEOUT_MS = 4_000
    const val READ_TIMEOUT_MS = 6_000
    const val MAX_RESPONSE_BYTES = 512 * 1024
    const val MAX_REDIRECTS = 3

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    private val urlLikeRegex = Regex(
        """^(?:https?://)?(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(?:/[^\s]*)?$"""
    )

    private val scriptStyleRegex = Regex(
        """(?is)<(script|style|noscript|svg|iframe|nav|footer|header|aside|form)[^>]*>.*?</\1>"""
    )
    private val titleRegex = Regex("""(?is)<title[^>]*>(.*?)</title>""")
    private val metaDescRegex = Regex(
        """(?is)<meta[^>]+(?:name|property)\s*=\s*["'](?:description|og:description)["'][^>]+content\s*=\s*["'](.*?)["'][^>]*>"""
    )
    private val metaDescAltRegex = Regex(
        """(?is)<meta[^>]+content\s*=\s*["'](.*?)["'][^>]+(?:name|property)\s*=\s*["'](?:description|og:description)["'][^>]*>"""
    )
    private val paragraphRegex = Regex("""(?is)<(?:p|li|h2|h3|blockquote)[^>]*>(.*?)</(?:p|li|h2|h3|blockquote)>""")
    private val ddgResultBlockRegex = Regex(
        """(?is)<a[^>]+class\s*=\s*["'][^"']*result__a[^"']*["'][^>]+href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>"""
    )
    private val ddgSnippetRegex = Regex(
        """(?is)<(?:a|div|span)[^>]+class\s*=\s*["'][^"']*result__snippet[^"']*["'][^>]*>(.*?)</(?:a|div|span)>"""
    )
    private val htmlTagRegex = Regex("""(?s)<[^>]+>""")
    private val whitespaceRegex = Regex("""\s+""")

    fun isDirectUrlInput(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return true
        }
        return urlLikeRegex.matches(trimmed)
    }

    fun normalizeUrlInput(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    /**
     * Validates that [rawUrl] uses http/https ONLY and does not target localhost, private LAN,
     * link-local, metadata, or loopback IP ranges. Safe to call in pure JVM unit tests with
     * [resolveDns] = false when testing syntax/IP literals, and true in real network calls.
     */
    fun validateSafePublicUrl(rawUrl: String, resolveDns: Boolean = true): Result<URI> {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrElse {
            return Result.failure(IllegalArgumentException("Địa chỉ trang web không hợp lệ."))
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Chỉ mở được liên kết http hoặc https."))
        }
        val host = uri.host?.trim()?.lowercase(Locale.ROOT)?.trimEnd('.').orEmpty()
        if (host.isEmpty()) {
            return Result.failure(IllegalArgumentException("Thiếu tên miền trong liên kết."))
        }
        if (isBlockedHostLiteral(host)) {
            return Result.failure(IllegalArgumentException("Không cho phép truy cập địa chỉ mạng nội bộ."))
        }
        if (resolveDns) {
            val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull()
                ?: return Result.failure(IllegalArgumentException("Không tìm thấy máy chủ $host."))
            if (addresses.isEmpty() || addresses.any { isBlockedAddress(it) }) {
                return Result.failure(IllegalArgumentException("Địa chỉ đích thuộc mạng nội bộ nên bị chặn."))
            }
        }
        return Result.success(uri)
    }

    internal fun isBlockedHostLiteral(host: String): Boolean {
        val clean = host.lowercase(Locale.ROOT).removePrefix("[").removeSuffix("]")
        if (clean == "localhost" || clean.endsWith(".localhost") || clean.endsWith(".local") || clean.endsWith(".internal")) {
            return true
        }
        if (clean == "0.0.0.0" || clean == "::" || clean == "::1") return true
        // IPv4 literal check without DNS
        val ipv4Parts = clean.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            return isBlockedIpv4Bytes(a, b)
        }
        // IPv6 literal prefix check (ULA fc00::/7, link-local fe80::/10, loopback, v4-mapped)
        if (clean.contains(':')) {
            if (clean.startsWith("fc") || clean.startsWith("fd") ||
                clean.startsWith("fe8") || clean.startsWith("fe9") ||
                clean.startsWith("fea") || clean.startsWith("feb") ||
                clean.startsWith("::ffff:")
            ) {
                return true
            }
        }
        return false
    }

    private fun isBlockedAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) {
            return true
        }
        val bytes = addr.address
        if (bytes.size == 4) {
            val a = bytes[0].toInt() and 0xFF
            val b = bytes[1].toInt() and 0xFF
            return isBlockedIpv4Bytes(a, b)
        }
        if (bytes.size == 16) {
            val first = bytes[0].toInt() and 0xFF
            // fc00::/7 (Unique Local Address)
            if ((first and 0xFE) == 0xFC) return true
            // fe80::/10 (Link-local)
            val second = bytes[1].toInt() and 0xFF
            if (first == 0xFE && (second and 0xC0) == 0x80) return true
        }
        return false
    }

    private fun isBlockedIpv4Bytes(a: Int, b: Int): Boolean = when {
        a == 0 -> true
        a == 10 -> true
        a == 127 -> true
        a == 169 && b == 254 -> true
        a == 172 && b in 16..31 -> true
        a == 192 && b == 168 -> true
        a == 100 && b in 64..127 -> true // CGNAT 100.64.0.0/10
        a >= 224 -> true // multicast / reserved
        else -> false
    }

    suspend fun lookup(rawInput: String): WebLookupUiState = withContext(Dispatchers.IO) {
        val query = rawInput.trim()
        if (query.isEmpty()) return@withContext WebLookupUiState.Idle
        if (isDirectUrlInput(query)) {
            val normalized = normalizeUrlInput(query)
            return@withContext readArticleInternal(normalized, previousResults = null)
        }
        searchQueryInternal(query)
    }

    suspend fun openArticle(url: String, previousResults: WebLookupUiState.Results?): WebLookupUiState =
        withContext(Dispatchers.IO) {
            readArticleInternal(url, previousResults)
        }

    private fun searchQueryInternal(query: String): WebLookupUiState {
        val wiki = fetchWikipediaSummary(query)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val ddgUrl = "https://html.duckduckgo.com/html/?q=$encoded&kl=vn-vi"
        val ddgRes = fetchSafeText(ddgUrl)
        val items = ddgRes.getOrNull()?.let { parseDuckDuckGoHtml(it) }.orEmpty()

        val combined = buildList {
            if (wiki != null) add(wiki)
            items.forEach { item ->
                if (none { it.url == item.url }) add(item)
            }
        }.take(8)

        return if (combined.isNotEmpty()) {
            WebLookupUiState.Results(query = query, items = combined, wikiLead = wiki)
        } else {
            val errMsg = ddgRes.exceptionOrNull()?.message
                ?: "Không tìm thấy kết quả phù hợp cho \"$query\"."
            WebLookupUiState.Error(
                message = errMsg,
                fallbackUrl = "https://duckduckgo.com/?q=$encoded"
            )
        }
    }

    private fun fetchWikipediaSummary(query: String): WebSearchResultItem? {
        val slug = URLEncoder.encode(query.trim().replace(' ', '_'), "UTF-8")
        for (lang in listOf("vi", "en")) {
            val endpoint = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$slug"
            val body = fetchSafeText(endpoint, accept = "application/json").getOrNull() ?: continue
            val parsed = runCatching {
                val json = JSONObject(body)
                val type = json.optString("type", "")
                if (type == "disambiguation" || type.contains("not_found")) return@runCatching null
                val title = json.optString("title", "").trim()
                val extract = json.optString("extract", "").trim()
                val pageUrl = json.optJSONObject("content_urls")
                    ?.optJSONObject("mobile")?.optString("page")
                    ?: json.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page")
                    ?: "https://$lang.wikipedia.org/wiki/$slug"
                if (title.isBlank() || extract.length < 30) return@runCatching null
                WebSearchResultItem(
                    title = title,
                    url = pageUrl,
                    displayDomain = "$lang.wikipedia.org",
                    snippet = extract.take(260),
                    isWikipediaSummary = true
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun readArticleInternal(
        rawUrl: String,
        previousResults: WebLookupUiState.Results?
    ): WebLookupUiState {
        val valid = validateSafePublicUrl(rawUrl, resolveDns = true)
        if (valid.isFailure) {
            return WebLookupUiState.Error(
                message = valid.exceptionOrNull()?.message ?: "Liên kết không an toàn.",
                fallbackUrl = null,
                previousResults = previousResults
            )
        }
        val fetched = fetchSafeText(rawUrl)
        val html = fetched.getOrElse { err ->
            return WebLookupUiState.Error(
                message = err.message ?: "Không tải được trang web này.",
                fallbackUrl = rawUrl,
                previousResults = previousResults
            )
        }
        val article = parseHtmlArticle(rawUrl, html)
        return WebLookupUiState.Reader(article = article, previousResults = previousResults)
    }

    internal fun parseDuckDuckGoHtml(html: String): List<WebSearchResultItem> {
        val links = ddgResultBlockRegex.findAll(html).toList()
        val snippets = ddgSnippetRegex.findAll(html).map { cleanHtmlText(it.groupValues[1]) }.toList()
        val results = ArrayList<WebSearchResultItem>(8)
        for (i in links.indices) {
            if (results.size >= 7) break
            val rawHref = decodeHtmlEntities(links[i].groupValues[1])
            val resolvedUrl = unwrapDuckDuckGoUrl(rawHref) ?: continue
            if (validateSafePublicUrl(resolvedUrl, resolveDns = false).isFailure) continue
            val title = cleanHtmlText(links[i].groupValues[2])
            if (title.isBlank()) continue
            val snippet = snippets.getOrNull(i).orEmpty()
            results += WebSearchResultItem(
                title = title,
                url = resolvedUrl,
                displayDomain = extractDomain(resolvedUrl),
                snippet = snippet
            )
        }
        return results
    }

    internal fun unwrapDuckDuckGoUrl(rawHref: String): String? {
        val href = rawHref.trim()
        if (href.contains("uddg=")) {
            val encoded = href.substringAfter("uddg=").substringBefore('&')
            val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrNull()?.trim()
            if (!decoded.isNullOrBlank()) return decoded
        }
        if (href.startsWith("//")) return "https:$href"
        if (href.startsWith("http://", ignoreCase = true) || href.startsWith("https://", ignoreCase = true)) {
            return href
        }
        return null
    }

    internal fun parseHtmlArticle(url: String, html: String): WebReaderArticle {
        val domain = extractDomain(url)
        val rawTitle = titleRegex.find(html)?.groupValues?.getOrNull(1)?.let(::cleanHtmlText).orEmpty()
        val title = rawTitle.ifBlank { domain }
        val metaDesc = (metaDescRegex.find(html) ?: metaDescAltRegex.find(html))
            ?.groupValues?.getOrNull(1)?.let(::cleanHtmlText).orEmpty()

        val lowered = html.lowercase(Locale.ROOT)
        val isBlockedChallenge = lowered.contains("just a moment...") ||
            lowered.contains("cf-browser-verification") ||
            lowered.contains("enable javascript and cookies to continue") ||
            lowered.contains("checking your browser")

        val stripped = scriptStyleRegex.replace(html, " ")
        val paragraphs = paragraphRegex.findAll(stripped)
            .map { cleanHtmlText(it.groupValues[1]) }
            .filter { it.length >= 28 }
            .distinct()
            .take(12)
            .toList()

        val limited = isBlockedChallenge || paragraphs.isEmpty()
        val summary = when {
            metaDesc.length >= 24 -> metaDesc
            paragraphs.isNotEmpty() -> paragraphs.first().take(280)
            else -> "Trang này cần JavaScript hoặc xác minh trình duyệt nên chỉ xem được tiêu đề."
        }
        val notice = if (limited) {
            "Trang này cần trình duyệt đầy đủ để hiển thị hết nội dung."
        } else {
            null
        }
        return WebReaderArticle(
            title = title,
            url = url,
            displayDomain = domain,
            summary = summary,
            paragraphs = if (paragraphs.isNotEmpty()) paragraphs else listOfNotNull(metaDesc.takeIf { it.isNotBlank() }),
            isLimitedPreview = limited,
            notice = notice
        )
    }

    private fun fetchSafeText(
        initialUrl: String,
        accept: String = "text/html,application/xhtml+xml,text/plain;q=0.9"
    ): Result<String> {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            val validated = validateSafePublicUrl(currentUrl, resolveDns = true)
            if (validated.isFailure) return Result.failure(validated.exceptionOrNull()!!)

            var conn: HttpURLConnection? = null
            try {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", accept)
                    setRequestProperty("Accept-Language", "vi-VN,vi;q=0.9,en;q=0.7")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim()
                        ?: return Result.failure(IllegalStateException("Chuyển hướng không hợp lệ."))
                    val resolved = runCatching { URI(currentUrl).resolve(location).toString() }.getOrNull()
                        ?: return Result.failure(IllegalStateException("Liên kết chuyển hướng không hợp lệ."))
                    currentUrl = resolved
                    continue
                }
                if (code !in 200..299) {
                    return Result.failure(IllegalStateException("Trang web phản hồi mã lỗi HTTP $code."))
                }
                val body = readBoundedUtf8(conn.inputStream, MAX_RESPONSE_BYTES)
                return Result.success(body)
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Không thể kết nối mạng hoặc hết thời gian chờ."))
            } finally {
                conn?.disconnect()
            }
        }
        return Result.failure(IllegalStateException("Trang web chuyển hướng quá nhiều lần."))
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream(minOf(maxBytes, 32_768))
        val buf = ByteArray(8_192)
        var total = 0
        input.use { stream ->
            while (total < maxBytes) {
                val n = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
                if (n <= 0) break
                out.write(buf, 0, n)
                total += n
            }
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    internal fun extractDomain(url: String): String =
        runCatching { URI(url).host?.removePrefix("www.").orEmpty() }
            .getOrDefault("")
            .ifBlank { url.removePrefix("https://").removePrefix("http://").substringBefore('/') }

    internal fun cleanHtmlText(raw: String): String {
        val noTags = htmlTagRegex.replace(raw, " ")
        return whitespaceRegex.replace(decodeHtmlEntities(noTags), " ").trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&#x27;", "'")
            .replace("&#x2F;", "/")
    }
}
