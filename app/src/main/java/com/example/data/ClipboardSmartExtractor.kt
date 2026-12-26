package com.example.data

enum class ClipboardSmartChipType {
    OTP,
    URL,
    EMAIL,
    PHONE,
    DATE_TIME,
    ADDRESS
}

data class ClipboardSmartChip(
    val type: ClipboardSmartChipType,
    val chipLabel: String,
    val pastePayload: String
)

/**
 * Multi-Component Smart Clipboard Extractor:
 * Splits a single copied message containing URLs, addresses, dates/times, phone numbers,
 * emails, or OTP codes into separate one-tap paste chips, while filtering raw Android
 * content/file URI noise.
 */
object ClipboardSmartExtractor {

    private val rawUriPrefixRegex = Regex(
        "^(content|file|android\\.resource)://\\S+$",
        RegexOption.IGNORE_CASE
    )

    private val urlRegex = Regex(
        """https?://[^\s<>"{}|\\^`\[\]]+""",
        RegexOption.IGNORE_CASE
    )

    private val emailRegex = Regex(
        """[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}"""
    )

    private val vnPhoneRegex = Regex(
        """(?<!\d)(?:\+?84|0)(?:3|5|7|8|9)(?:[\s.\-]?\d){8}(?!\d)"""
    )

    private val dateTimeRegex = Regex(
        """(?i)(?:\b\d{1,2}[:h]\d{2}(?:\s*(?:am|pm|giờ|g))?\b|\b\d{1,2}[/\-]\d{1,2}(?:[/\-]\d{2,4})?\b)"""
    )

    private val addressRegex = Regex(
        """(?i)(?:\b(?:số\s*)?\d{1,4}[A-Za-z]?(?:/\d{1,3})?\s+(?:đường\s+|phố\s+|ngõ\s+|hẻm\s+)?[\p{L}0-9\s]{3,36}(?:,\s*(?:P\.?|Phường|Q\.?|Quận|TP\.?|Hà Nội|HCM|Hồ Chí Minh|Đà Nẵng)[\p{L}0-9\s,]{1,28})|\b\d{1,5}\s+[A-Za-z0-9\s]{2,28}\s+(?:St|Street|Ave|Avenue|Rd|Road|Blvd|Lane|Ln)\b)"""
    )

    private val otpKeywordRegex = Regex(
        """(?i)(?:otp|mã\s*(?:xác\s*(?:thực|nhận)|bảo\s*mật|kích\s*hoạt|đăng\s*nhập|giao\s*dịch)?|code|pin|passcode|verification|verify|auth|security|token)[^\d\n]{0,42}(\d{4,8})\b"""
    )

    private val otpSuffixKeywordRegex = Regex(
        """(?i)\b(\d{4,8})[^\d\n]{0,20}(?:là\s*mã|is\s*your|otp|code|verification|xác\s*(?:thực|nhận))"""
    )

    private val standaloneOtpRegex = Regex("""^\s*(\d{4,8})\s*$""")

    fun isRawContentUriPollution(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return rawUriPrefixRegex.matches(trimmed)
    }

    private const val MAX_ANALYZE_CHARS = 2048

    fun extractSmartChips(text: String): List<ClipboardSmartChip> {
        val rawTrimmed = text.trim()
        if (rawTrimmed.isEmpty() || isRawContentUriPollution(rawTrimmed)) return emptyList()
        val trimmed = if (rawTrimmed.length > MAX_ANALYZE_CHARS) rawTrimmed.take(MAX_ANALYZE_CHARS) else rawTrimmed

        val result = mutableListOf<ClipboardSmartChip>()
        val seenPayloads = mutableSetOf<String>()

        fun addUnique(type: ClipboardSmartChipType, label: String, payload: String) {
            val clean = payload.trim()
            if (clean.isNotEmpty() && seenPayloads.add("${type.name}:$clean")) {
                result += ClipboardSmartChip(type = type, chipLabel = label, pastePayload = clean)
            }
        }

        // 1. OTP has highest priority for 1-tap verification code paste
        val otpCode = extractOtp(trimmed)
        if (otpCode != null) {
            addUnique(
                type = ClipboardSmartChipType.OTP,
                label = "OTP: $otpCode",
                payload = otpCode
            )
        }

        // 2. URL
        urlRegex.find(trimmed)?.value?.trimEnd('.', ',', ';', ')', ']', '!', '?')?.let { url ->
            val host = url
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .ifBlank { url.take(20) }
            val shortHost = if (host.length > 20) host.take(18) + "…" else host
            addUnique(
                type = ClipboardSmartChipType.URL,
                label = shortHost,
                payload = url
            )
        }

        // 3. Street Address (Vietnamese & English)
        addressRegex.find(trimmed)?.value?.trim()?.trimEnd(',', ';', '.')?.let { addr ->
            val shortAddr = if (addr.length > 22) addr.take(20) + "…" else addr
            addUnique(
                type = ClipboardSmartChipType.ADDRESS,
                label = shortAddr,
                payload = addr
            )
        }

        // 4. Date / Time
        dateTimeRegex.find(trimmed)?.value?.trim()?.let { dt ->
            addUnique(
                type = ClipboardSmartChipType.DATE_TIME,
                label = dt,
                payload = dt
            )
        }

        // 5. Email
        emailRegex.find(trimmed)?.value?.let { email ->
            val shortLabel = if (email.length > 20) email.take(18) + "…" else email
            addUnique(
                type = ClipboardSmartChipType.EMAIL,
                label = shortLabel,
                payload = email
            )
        }

        // 6. Vietnamese Phone Number
        vnPhoneRegex.find(trimmed)?.value?.let { rawPhone ->
            val compactPhone = rawPhone.replace(Regex("""[\s.\-]"""), "")
            if (compactPhone != otpCode) {
                addUnique(
                    type = ClipboardSmartChipType.PHONE,
                    label = compactPhone,
                    payload = compactPhone
                )
            }
        }

        return result.take(4)
    }

    /**
     * Produces the best primary suggestion chip label + exact paste payload for the
     * fresh clipboard bar on top of the keyboard.
     */
    fun buildFreshBarChip(text: String): Pair<String, String> {
        val trimmed = text.trim()
        val chips = extractSmartChips(trimmed)
        val primary = chips.firstOrNull()
        if (primary != null) {
            return primary.chipLabel to primary.pastePayload
        }
        val compactPreview = trimmed
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
        val label = if (compactPreview.length > 24) compactPreview.take(22) + "…" else compactPreview
        return label to trimmed
    }

    private fun extractOtp(text: String): String? {
        standaloneOtpRegex.matchEntire(text)?.groupValues?.getOrNull(1)?.let { return it }
        otpKeywordRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        otpSuffixKeywordRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }
}
