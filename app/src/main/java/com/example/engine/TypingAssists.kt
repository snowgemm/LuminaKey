package com.example.engine

/** Một số tiền vừa gõ và dạng viết đầy đủ để gợi ý. */
data class AmountChip(val typed: String, val formatted: String)

enum class HardwareKey { PASS, LETTER, SYMBOL, SPACE, BACKSPACE }

/** Luật gõ nhỏ, thuần Kotlin để test được. */
object TypingAssists {
    private const val NOT_AFTER = "(?<![\\p{L}\\p{N}.,])"
    private val THOUSANDS = Regex("$NOT_AFTER([1-9]\\d{0,3}(?:[.,]\\d)?)k$", RegexOption.IGNORE_CASE)
    private val MILLIONS = Regex("$NOT_AFTER([1-9]\\d{0,3}(?:[.,]\\d{1,2})?)tr(\\d{0,3})$", RegexOption.IGNORE_CASE)
    // Chỉ khi có đơn vị tiền: số trơn (OTP, tài khoản) không bao giờ được gợi ý.
    private val DONG = Regex("$NOT_AFTER([1-9]\\d{3,11}) ?(?:đ|vnd)$", RegexOption.IGNORE_CASE)

    fun amount(textBeforeCursor: String): AmountChip? {
        val len = textBeforeCursor.length
        if (len < 2) return null
        val tailChar = textBeforeCursor[len - 1]
        val (match, value) = when (tailChar) {
            'k', 'K' -> THOUSANDS.find(textBeforeCursor)?.let { it to scaled(it.groupValues[1], 1_000) }
            'đ', 'Đ', 'd', 'D' -> DONG.find(textBeforeCursor)?.let { it to it.groupValues[1].toLong() }
            'r', 'R', in '0'..'9' -> MILLIONS.find(textBeforeCursor)?.let { m ->
                val tail = m.groupValues[2]
                val extra = if (tail.isEmpty()) 0L else tail.padEnd(3, '0').toLong() * 1_000
                m to scaled(m.groupValues[1], 1_000_000) + extra
            }
            else -> return null
        } ?: return null
        val grouped = value.toString().reversed().chunked(3).joinToString(".").reversed()
        return AmountChip(match.value, "${grouped}đ")
    }

    private fun scaled(number: String, unit: Long): Long =
        number.replace(',', '.').toBigDecimal().multiply(unit.toBigDecimal()).toLong()

    /** Chuỗi phím gốc để gợi ý khi Telex/VNI đã đổi chữ. */
    fun rawKeysChoice(display: String, rawKeys: String): String? =
        rawKeys.takeIf { it.length > 1 && display.isNotEmpty() && it != display }

    /** Từ đã được người dùng giữ nguyên thì hiện đúng phím đã gõ. */
    fun shownWord(display: String, rawKeys: String, exceptions: Set<String>): String =
        if (rawKeys.lowercase() in exceptions) rawKeys else display

    /**
     * Xóa một chữ của từ đang gõ. Giữ chuỗi phím dài nhất mà gõ lại vẫn ra đúng chữ còn trên màn hình,
     * để gợi ý "trả về phím gốc" vẫn đúng; không có chuỗi nào thì lấy chính chữ còn lại.
     */
    fun backspace(
        rawKeys: String,
        shown: String,
        replay: (String) -> VietnameseCompositionState
    ): VietnameseCompositionState {
        val left = shown.dropLast(1)
        if (left.isEmpty()) return VietnameseCompositionState()
        for (length in rawKeys.length downTo 1) {
            val state = replay(rawKeys.take(length))
            if (state.displayText == left) return state
        }
        return VietnameseCompositionState(rawKeys = left, displayText = left)
    }

    fun routeHardware(
        unicodeChar: Int,
        isBackspace: Boolean,
        command: Boolean,
        composing: Boolean,
        vni: Boolean
    ): HardwareKey {
        if (command) return HardwareKey.PASS
        if (isBackspace) return if (composing) HardwareKey.BACKSPACE else HardwareKey.PASS
        val c = unicodeChar.toChar()
        return when {
            c in 'a'..'z' || c in 'A'..'Z' -> HardwareKey.LETTER
            !composing || unicodeChar < 32 -> HardwareKey.PASS
            c == ' ' -> HardwareKey.SPACE
            vni && c in '0'..'9' -> HardwareKey.LETTER
            else -> HardwareKey.SYMBOL
        }
    }
}
