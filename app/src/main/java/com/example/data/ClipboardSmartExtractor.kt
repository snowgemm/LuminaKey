package com.example.data

enum class ClipboardSmartChipType {
    OTP,
    URL,
    EMAIL,
    PHONE,
    DATE_TIME,
    ADDRESS,
    TRACKING
}

data class ClipboardSmartChip(
    val type: ClipboardSmartChipType,
    val chipLabel: String,
    val pastePayload: String,
    val isEphemeralSensitive: Boolean = false
)

/**
 * Multi-Component Smart Clipboard & Zero-Permission OTP Extractor:
 * - Parses Vietnamese bank / e-wallet / telco SMS (with or without diacritics: VCB, TCB, MB, BIDV,
 *   VPBank, ACB, TPBank, MoMo, ZaloPay, VNPay, Shopee, Grab, Viettel, G-xxxxxx, FB-xxxxxx, 482 910).
 * - Filters false positives: bank account numbers (TK/STK), currency amounts (VND/đ), calendar years
 *   (1990-2099), and round numbers (1000, 5000, 10000...).
 * - Extracts URLs, addresses, dates/times, emails, phone numbers, and shipping tracking codes.
 * - Orders chips by active [KeyboardFieldType] so OTP/Email/URL/Phone fields get the right chip first.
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
        """(?i)(?:(?<![\d:\-/])\d{1,2}[:h]\d{2}(?:\s*(?:am|pm|giờ|g))?(?![\d:\-/])|(?<![\d\-/])\d{1,2}[/\-]\d{1,2}(?:[/\-]\d{2,4})?(?![\d\-/]))"""
    )

    private val addressRegex = Regex(
        """(?i)(?:\b(?:số\s*)?\d{1,4}[A-Za-z]?(?:/\d{1,3})?\s+(?:đường\s+|phố\s+|ngõ\s+|hẻm\s+)?[\p{L}0-9\s]{3,36}(?:,\s*(?:P\.?|Phường|Q\.?|Quận|TP\.?|Hà Nội|HCM|Hồ Chí Minh|Đà Nẵng)[\p{L}0-9\s,]{1,28})|\b\d{1,5}\s+[A-Za-z0-9\s]{2,28}\s+(?:St|Street|Ave|Avenue|Rd|Road|Blvd|Lane|Ln)\b)"""
    )

    private val trackingCodeRegex = Regex(
        """\b((?:SPXVN|GHN|GHTK|VNPOST|JNT|VTP)[A-Z0-9]{6,16})\b"""
    )

    // Explicit provider-prefixed OTPs: G-482910, FB-123456, Zalo-123456
    private val prefixedOtpRegex = Regex(
        """(?i)\b(?:G|FB|IG|ZALO|VNP|MOMO)[\-\s:](\d{4,8})\b"""
    )

    // Both Vietnamese accented AND non-accented bank / e-wallet / telco OTP keywords
    // Supports spaced or dashed 6-digit codes like "482 910" or "482-910", even before "." or ","
    private val otpKeywordRegex = Regex(
        """(?i)(?:\b(?:smart\s*|soft\s*)?otp\b|(?:mã|ma)\s*(?:xác\s*(?:thực|nhận)|xac\s*(?:thuc|nhan)|bảo\s*mật|bao\s*mat|kích\s*hoạt|kich\s*hoat|đăng\s*nhập|dang\s*nhap|giao\s*dịch|giao\s*dich|kiểm\s*tra|kiem\s*tra|otp)|verification\s*code|security\s*code|auth(?:entication)?\s*code|confirm(?:ation)?\s*code|one[\-\s]?time\s*(?:code|password)|passcode|pin\s*code|\b2fa\b)[^\d\n]{0,36}(?<!\d)(?<!\d[.,])(\d{3}[\s\-]\d{3}|\d{4,8})(?!\d)(?![.,]\d)"""
    )

    private val otpSuffixKeywordRegex = Regex(
        """(?i)(?<!\d)(?<!\d[.,])(\d{3}[\s\-]\d{3}|\d{4,8})(?!\d)(?![.,]\d)[^\d\n]{0,24}(?:là\s*mã\s*(?:xác\s*(?:thực|nhận)|bảo\s*mật|giao\s*dịch|otp)|la\s*ma\s*(?:xac\s*(?:thuc|nhan)|bao\s*mat|giao\s*dich|otp)|is\s*your\s*(?:otp|verification|security|login|passcode)|otp\b|xác\s*(?:thực|nhận)|xac\s*(?:thuc|nhan))"""
    )

    // Recognizes known Vietnamese bank/e-wallet/telco sender hints when message contains "ma" / "code"
    private val vnSenderHintRegex = Regex(
        """(?i)\b(?:VCB|Vietcombank|TCB|Techcombank|MBBank|MB|BIDV|VPBank|ACB|TPBank|VietinBank|Agribank|Sacombank|OCB|VIB|HDBank|SHB|MoMo|ZaloPay|VNPay|ShopeePay|Shopee|Lazada|Tiki|Grab|Viettel|MobiFone|VinaPhone|TikTok|Zalo)\b"""
    )

    private val looseCodeAfterMaRegex = Regex(
        """(?i)(?:\bmã\b|\bma\b|\bcode\b)[^\d\n]{0,20}(?<!\d)(?<!\d[.,])(\d{3}[\s\-]\d{3}|\d{4,8})(?!\d)(?![.,]\d)"""
    )

    private val strictLineOtpRegex = Regex(
        """(?i)(?:\botp\b|(?:mã|ma)\s*(?:xác\s*(?:thực|nhận)|xac\s*(?:thuc|nhan)))[^\d\n]{0,16}(?<!\d)(?<!\d[.,])(\d{3}[\s\-]\d{3}|\d{4,8})(?!\d)(?![.,]\d)"""
    )

    private val standaloneOtpRegex = Regex("""^\s*(\d{3}[\s\-]\d{3}|\d{4,8})\s*$""")

    // False-positive context guards around a matched numeric token
    private val accountPrefixGuardRegex = Regex(
        """(?i)(?:\b(?:tk|stk|tai\s*khoan|tài\s*khoản|acct|account|so\s*tk|số\s*tk|card|the|thẻ|so\s*the|số\s*thẻ|hd|hđ|ma\s*kh|mã\s*kh|ref|ft)\b[\s.:#/\-]*)$"""
    )

    private val currencySuffixGuardRegex = Regex(
        """(?i)^\s*(?:vnd|vnđ|đ\b|d\b|usd|eur|k\b|tr\b|triệu|trieu|nghìn|nghin|ngàn|ngan|đồng|dong)"""
    )

    private val yearContextGuardRegex = Regex(
        """(?i)(?:\b(?:năm|nam|year|sinh|born|tháng|thang|ngày|ngay|từ|tu|đến|den)\b[\s.:/\-]*)$"""
    )

    fun isRawContentUriPollution(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return rawUriPrefixRegex.matches(trimmed)
    }

    private const val MAX_ANALYZE_CHARS = 2048

    fun extractSmartChips(
        text: String,
        fieldType: KeyboardFieldType = KeyboardFieldType.NORMAL
    ): List<ClipboardSmartChip> {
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

        // 3. Tracking code (Shopee Express, GHN, GHTK, VNPost...)
        trackingCodeRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { code ->
            val shortCode = if (code.length > 16) code.take(14) + "…" else code
            addUnique(
                type = ClipboardSmartChipType.TRACKING,
                label = "Đơn: $shortCode",
                payload = code
            )
        }

        // 4. Street Address (Vietnamese & English)
        addressRegex.find(trimmed)?.value?.trim()?.trimEnd(',', ';', '.')?.let { addr ->
            val shortAddr = if (addr.length > 22) addr.take(20) + "…" else addr
            addUnique(
                type = ClipboardSmartChipType.ADDRESS,
                label = shortAddr,
                payload = addr
            )
        }

        // 5. Date / Time
        dateTimeRegex.find(trimmed)?.value?.trim()?.let { dt ->
            addUnique(
                type = ClipboardSmartChipType.DATE_TIME,
                label = dt,
                payload = dt
            )
        }

        // 6. Email
        emailRegex.find(trimmed)?.value?.let { email ->
            val shortLabel = if (email.length > 20) email.take(18) + "…" else email
            addUnique(
                type = ClipboardSmartChipType.EMAIL,
                label = shortLabel,
                payload = email
            )
        }

        // 7. Vietnamese Phone Number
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

        return orderChipsForField(result, fieldType).take(4)
    }

    /** Reorders extracted chips so the chip matching the active editor field appears first. */
    fun orderChipsForField(
        chips: List<ClipboardSmartChip>,
        fieldType: KeyboardFieldType
    ): List<ClipboardSmartChip> {
        if (chips.size <= 1) return chips
        val priority: (ClipboardSmartChip) -> Int = when (fieldType) {
            KeyboardFieldType.EMAIL -> { chip ->
                when (chip.type) {
                    ClipboardSmartChipType.EMAIL -> 0
                    ClipboardSmartChipType.OTP -> 1
                    else -> 2
                }
            }
            KeyboardFieldType.URI -> { chip ->
                when (chip.type) {
                    ClipboardSmartChipType.URL -> 0
                    ClipboardSmartChipType.TRACKING -> 1
                    else -> 2
                }
            }
            KeyboardFieldType.NUMBER_PHONE -> { chip ->
                when (chip.type) {
                    ClipboardSmartChipType.OTP -> 0
                    ClipboardSmartChipType.PHONE -> 1
                    else -> 2
                }
            }
            KeyboardFieldType.NORMAL -> { chip ->
                when (chip.type) {
                    ClipboardSmartChipType.OTP -> 0
                    ClipboardSmartChipType.URL -> 1
                    ClipboardSmartChipType.TRACKING -> 2
                    else -> 3
                }
            }
        }
        return chips.sortedBy(priority)
    }

    /**
     * Produces the full-text paste chip label + exact full payload for the fresh clipboard bar.
     * Smart extracted chips (OTP/URL/Phone/Email) are displayed alongside this chip, never replacing it.
     */
    fun buildFreshBarChip(text: String): Pair<String, String> {
        val trimmed = text.trim()
        val compactPreview = trimmed
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
        val label = if (compactPreview.length > 26) compactPreview.take(24) + "…" else compactPreview
        return label to trimmed
    }

    /**
     * Extracts a clean 4-8 digit OTP code (normalizing spaced/dashed forms like "482 910" -> "482910")
     * while strictly rejecting bank account numbers, currency amounts, calendar years, and round numbers.
     */
    fun extractOtp(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        // 1. Standalone code (e.g. user tapped "Copy code" in notification -> "482910" or "482 910")
        standaloneOtpRegex.matchEntire(trimmed)?.groupValues?.getOrNull(1)?.let { raw ->
            val digits = normalizeDigits(raw)
            if (isPlausibleStandaloneOtp(digits)) return digits
            return null
        }

        // 2. Explicit provider-prefixed code (G-482910, FB-123456)
        findValidMatch(trimmed, prefixedOtpRegex, allowYearOrRound = true)?.let { return it }

        val isLongDocument = trimmed.length > 360 || trimmed.count { it == '\n' } >= 5
        if (isLongDocument) {
            return findValidMatch(trimmed, strictLineOtpRegex, allowYearOrRound = true)
        }

        // 3. Explicit OTP keyword (Vietnamese accented, non-accented, or English)
        findValidMatch(trimmed, otpKeywordRegex, allowYearOrRound = true)?.let { return it }

        // 4. Suffix keyword ("482910 la ma xac thuc...", "123456 is your OTP")
        findValidMatch(trimmed, otpSuffixKeywordRegex, allowYearOrRound = true)?.let { return it }

        // 5. Known Vietnamese bank / e-wallet / telco sender + "ma"/"code"
        if (vnSenderHintRegex.containsMatchIn(trimmed)) {
            findValidMatch(trimmed, looseCodeAfterMaRegex, allowYearOrRound = false)?.let { return it }
        }

        return null
    }

    private fun findValidMatch(
        text: String,
        regex: Regex,
        allowYearOrRound: Boolean
    ): String? {
        for (match in regex.findAll(text)) {
            val group = match.groups[1] ?: continue
            val digits = normalizeDigits(group.value)
            if (digits.length !in 4..8) continue
            val before = text.substring((group.range.first - 24).coerceAtLeast(0), group.range.first)
            val after = text.substring((group.range.last + 1).coerceAtMost(text.length), (group.range.last + 16).coerceAtMost(text.length))
            if (isRejectedByContext(before, after, digits, allowYearOrRound)) continue
            return digits
        }
        return null
    }

    private fun isRejectedByContext(
        before: String,
        after: String,
        digits: String,
        allowYearOrRound: Boolean
    ): Boolean {
        if (accountPrefixGuardRegex.containsMatchIn(before)) return true
        if (currencySuffixGuardRegex.containsMatchIn(after)) return true
        if (yearContextGuardRegex.containsMatchIn(before)) return true
        // Reject comma/dot formatted numbers (e.g. 500,000 or 1.000.000) while allowing sentence-ending "482910." or "482 910,"
        val precededByNumericSep = before.length >= 2 && (before.last() == ',' || before.last() == '.') && before[before.length - 2].isDigit()
        val followedByNumericSep = after.length >= 2 && (after[0] == ',' || after[0] == '.') && after[1].isDigit()
        if (precededByNumericSep || followedByNumericSep) return true
        // Reject if part of a date like 12/05/2026
        if (before.endsWith("/") || after.startsWith("/")) return true
        if (!allowYearOrRound && !isPlausibleStandaloneOtp(digits)) return true
        return false
    }

    private fun isPlausibleStandaloneOtp(digits: String): Boolean {
        if (digits.length !in 4..8) return false
        val num = digits.toLongOrNull() ?: return false
        // Reject calendar years (1990..2099) as standalone codes
        if (digits.length == 4 && num in 1990L..2099L) return false
        // Reject obvious round money/quantity numbers (1000, 2000, 5000, 10000, 50000, 100000...)
        if (num >= 1000L && num % 1000L == 0L) return false
        if (digits.length == 4 && num % 500L == 0L) return false
        return true
    }

    private fun normalizeDigits(raw: String): String =
        buildString(raw.length) {
            for (ch in raw) if (ch in '0'..'9') append(ch)
        }
}
