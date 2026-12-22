package com.example.data

enum class ClipboardSmartChipType {
    OTP,
    URL,
    EMAIL,
    PHONE
}

data class ClipboardSmartChip(
    val type: ClipboardSmartChipType,
    val chipLabel: String,
    val pastePayload: String
)

/**
 * Extracts structured one-tap actionable payloads (OTP, URL, Email, Phone)
 * from raw clipboard text and filters out raw Android content/file URI noise
 * that apps sometimes place in ClipData text alongside images.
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

    fun extractSmartChips(text: String): List<ClipboardSmartChip> {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isRawContentUriPollution(trimmed)) return emptyList()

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

        // 2. Email
        emailRegex.find(trimmed)?.value?.let { email ->
            val shortLabel = if (email.length > 22) email.take(20) + "…" else email
            addUnique(
                type = ClipboardSmartChipType.EMAIL,
                label = shortLabel,
                payload = email
            )
        }

        // 3. URL
        urlRegex.find(trimmed)?.value?.trimEnd('.', ',', ';', ')', ']', '!', '?')?.let { url ->
            val host = url
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .ifBlank { url.take(20) }
            val shortHost = if (host.length > 22) host.take(20) + "…" else host
            addUnique(
                type = ClipboardSmartChipType.URL,
                label = shortHost,
                payload = url
            )
        }

        // 4. Vietnamese Phone Number
        vnPhoneRegex.find(trimmed)?.value?.let { rawPhone ->
            val compactPhone = rawPhone.replace(Regex("""[\s.\-]"""), "")
            // Don't emit phone if it's already identical to an extracted OTP
            if (compactPhone != otpCode) {
                addUnique(
                    type = ClipboardSmartChipType.PHONE,
                    label = compactPhone,
                    payload = compactPhone
                )
            }
        }

        return result
    }

    /**
     * Produces the best primary suggestion chip label + exact paste payload for the
     * fresh clipboard bar on top of the keyboard (so an OTP SMS pastes just "482910"
     * instead of the entire 200-character bank message).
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
        val label = if (compactPreview.length > 26) compactPreview.take(24) + "…" else compactPreview
        return label to trimmed
    }

    private fun extractOtp(text: String): String? {
        standaloneOtpRegex.matchEntire(text)?.groupValues?.getOrNull(1)?.let { return it }
        otpKeywordRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        otpSuffixKeywordRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }
}
