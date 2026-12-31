package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class LegalClause(
    val id: String = "",
    val title: String = "",
    val body: String = ""
)

@Immutable
data class LegalPolicyDocument(
    val version: String = LegalPolicyRepository.CURRENT_LEGAL_POLICY_VERSION,
    val effectiveDate: String = "2026-04-01",
    val languageCode: String = "en",
    val languageNativeName: String = "English",
    val popupTitle: String = "",
    val popupSubtitle: String = "",
    val popupSummaryBullets: List<String> = emptyList(),
    val agreeButton: String = "",
    val declineButton: String = "",
    val viewFullButton: String = "",
    val backToSummaryButton: String = "",
    val privacyTabTitle: String = "",
    val termsTabTitle: String = "",
    val privacySections: List<LegalClause> = emptyList(),
    val termsSections: List<LegalClause> = emptyList()
)

@Immutable
data class LegalLanguageOption(
    val code: String,
    val nativeName: String
)

/**
 * Loads offline versioned Legal Policy & Terms documents across 10 languages from
 * `assets/legal/legal_<code>.json` with automatic locale resolution and English fallback.
 */
object LegalPolicyRepository {
    const val CURRENT_LEGAL_POLICY_VERSION = "2026-04-v1"

    val SUPPORTED_LANGUAGES: List<LegalLanguageOption> = listOf(
        LegalLanguageOption("vi", "Tiếng Việt"),
        LegalLanguageOption("en", "English"),
        LegalLanguageOption("ko", "한국어"),
        LegalLanguageOption("ja", "日本語"),
        LegalLanguageOption("zh", "中文"),
        LegalLanguageOption("ru", "Русский"),
        LegalLanguageOption("th", "ไทย"),
        LegalLanguageOption("fr", "Français"),
        LegalLanguageOption("de", "Deutsch"),
        LegalLanguageOption("es", "Español")
    )

    private val supportedCodeSet: Set<String> = SUPPORTED_LANGUAGES.mapTo(HashSet()) { it.code }
    private val cache = ConcurrentHashMap<String, LegalPolicyDocument>()

    /** Maps BCP-47 locale tags or language prefixes (e.g., `vi-VN`, `zh-TW`, `pt-BR`) to a supported legal code. */
    fun resolveLanguageCode(localeTag: String?): String {
        val raw = localeTag?.trim().orEmpty()
        if (raw.isEmpty()) return "en"
        val primary = raw.replace('_', '-').substringBefore('-').lowercase(Locale.ROOT)
        return if (primary in supportedCodeSet) primary else "en"
    }

    fun defaultLanguageCode(): String = resolveLanguageCode(Locale.getDefault().toLanguageTag())

    fun load(context: Context, languageCode: String? = null): LegalPolicyDocument {
        val resolved = resolveLanguageCode(languageCode ?: defaultLanguageCode())
        cache[resolved]?.let { return it }
        val loaded = readAssetDocument(context, resolved)
            ?: readAssetDocument(context, "en")
            ?: fallbackEnglishDocument()
        cache[resolved] = loaded
        return loaded
    }

    /** JVM test helper reading directly from an assets directory on disk without Android Context. */
    internal fun loadFromDirectoryForTest(legalDir: File, languageCode: String?): LegalPolicyDocument {
        val resolved = resolveLanguageCode(languageCode)
        val file = File(legalDir, "legal_$resolved.json").takeIf { it.isFile }
            ?: File(legalDir, "legal_en.json")
        return parseJson(file.readText(Charsets.UTF_8))
    }

    private fun readAssetDocument(context: Context, code: String): LegalPolicyDocument? = runCatching {
        context.assets.open("legal/legal_$code.json").bufferedReader(Charsets.UTF_8).use { reader ->
            parseJson(reader.readText())
        }
    }.getOrNull()

    /** Pure-Kotlin RFC-8259 JSON parser for legal assets (zero Android framework dependency so JVM unit tests run directly). */
    internal fun parseJson(raw: String): LegalPolicyDocument {
        val root = MiniJsonParser(raw).parseObject()
        fun str(key: String, default: String = ""): String =
            (root[key] as? String) ?: default
        fun strList(key: String): List<String> =
            (root[key] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
        fun clauses(key: String): List<LegalClause> =
            (root[key] as? List<*>)?.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                LegalClause(
                    id = (map["id"] as? String).orEmpty(),
                    title = (map["title"] as? String).orEmpty(),
                    body = (map["body"] as? String).orEmpty()
                )
            }.orEmpty()

        return LegalPolicyDocument(
            version = str("version", CURRENT_LEGAL_POLICY_VERSION),
            effectiveDate = str("effectiveDate", "2026-04-01"),
            languageCode = str("languageCode", "en"),
            languageNativeName = str("languageNativeName", "English"),
            popupTitle = str("popupTitle"),
            popupSubtitle = str("popupSubtitle"),
            popupSummaryBullets = strList("popupSummaryBullets"),
            agreeButton = str("agreeButton"),
            declineButton = str("declineButton"),
            viewFullButton = str("viewFullButton"),
            backToSummaryButton = str("backToSummaryButton"),
            privacyTabTitle = str("privacyTabTitle"),
            termsTabTitle = str("termsTabTitle"),
            privacySections = clauses("privacySections"),
            termsSections = clauses("termsSections")
        )
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun expect(ch: Char) {
            skipWs()
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at index $pos")
            }
            pos++
        }

        fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWs()
                when {
                    pos < src.length && src[pos] == ',' -> pos++
                    pos < src.length && src[pos] == '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Malformed JSON object at index $pos")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                when {
                    pos < src.length && src[pos] == ',' -> pos++
                    pos < src.length && src[pos] == ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Malformed JSON array at index $pos")
                }
            }
            return list
        }

        private fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                else -> parseLiteral()
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, (pos + 4).coerceAtMost(src.length))
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                pos = (pos + 4).coerceAtMost(src.length)
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseLiteral(): Any? {
            val start = pos
            while (pos < src.length && src[pos] !in charArrayOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                pos++
            }
            return when (val token = src.substring(start, pos)) {
                "true" -> true
                "false" -> false
                "null" -> null
                else -> token.toDoubleOrNull() ?: token
            }
        }
    }

    private fun fallbackEnglishDocument(): LegalPolicyDocument = LegalPolicyDocument(
        version = CURRENT_LEGAL_POLICY_VERSION,
        effectiveDate = "2026-04-01",
        languageCode = "en",
        languageNativeName = "English",
        popupTitle = "Terms of Use and Privacy Policy",
        popupSubtitle = "Please review these key points before using LuminaKey.",
        popupSummaryBullets = listOf(
            "What you type, including passwords, OTP codes, and clipboard items, stays on your device.",
            "Network access happens only when you actively use Translate, AI Rewrite, Web Search, Google Sign-In, or Community Themes.",
            "LuminaKey never requests SMS reading, notification listener, contacts, call logs, or location permissions."
        ),
        agreeButton = "I Agree and Continue",
        declineButton = "Decline and Exit",
        viewFullButton = "Read All Clauses",
        backToSummaryButton = "Back to Summary",
        privacyTabTitle = "Privacy Policy",
        termsTabTitle = "Terms of Use",
        privacySections = emptyList(),
        termsSections = emptyList()
    )
}
