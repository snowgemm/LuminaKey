package com.example.engine

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Tiện ích vi mô chạy tức thì trên thanh gợi ý:
 * - Tính nhanh tiền Việt & biểu thức cơ bản: "125k*3=" -> "375.000đ", "1.5tr/4=" -> "375.000đ"
 * - Chèn nhanh ngày giờ tiếng Việt: "homnay", "ngaymai", "homqua", "baygio", "thumay"
 */
object InlineMicroTools {

    private val vndExprRegex = Regex(
        """([0-9]+(?:[.,][0-9]+)?\s*(?:k|nghin|nghìn|ngan|ngàn|tr|trieu|triệu|ty|tỷ|tỉ)?\s*[+\-*/x×:]\s*[0-9]+(?:[.,][0-9]+)?\s*(?:k|nghin|nghìn|ngan|ngàn|tr|trieu|triệu|ty|tỷ|tỉ)?)\s*=$""",
        RegexOption.IGNORE_CASE
    )

    private val tokenRegex = Regex(
        """([0-9]+(?:[.,][0-9]+)?)\s*(k|nghin|nghìn|ngan|ngàn|tr|trieu|triệu|ty|tỷ|tỉ)?""",
        RegexOption.IGNORE_CASE
    )

    fun evaluateVndExpression(textEndingWithEquals: String): String? {
        val trimmed = textEndingWithEquals.trimEnd()
        if (!trimmed.endsWith("=")) return null
        val match = vndExprRegex.find(trimmed) ?: return null
        val expr = match.groupValues[1].trim()

        val opIdx = findOperatorIndex(expr)
        if (opIdx <= 0 || opIdx >= expr.lastIndex) return null
        val op = expr[opIdx]
        val leftStr = expr.substring(0, opIdx).trim()
        val rightStr = expr.substring(opIdx + 1).trim()

        val (leftVal, leftIsVnd) = parseVndOperand(leftStr) ?: return null
        val (rightVal, rightIsVnd) = parseVndOperand(rightStr) ?: return null
        val isCurrency = leftIsVnd || rightIsVnd

        val rawResult = when (op) {
            '+' -> leftVal + rightVal
            '-' -> leftVal - rightVal
            '*', 'x', 'X', '×' -> leftVal * rightVal
            '/', ':' -> {
                if (abs(rightVal) < 1e-9) return null
                leftVal / rightVal
            }
            else -> return null
        }
        if (!rawResult.isFinite()) return null

        return if (isCurrency) {
            formatVnd(rawResult)
        } else {
            formatPlainNumber(rawResult)
        }
    }

    private fun findOperatorIndex(expr: String): Int {
        for (i in 1 until expr.length) {
            val c = expr[i]
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == ':' || c == '×' || c == 'x' || c == 'X') {
                return i
            }
        }
        return -1
    }

    private fun parseVndOperand(raw: String): Pair<Double, Boolean>? {
        val m = tokenRegex.matchEntire(raw.trim()) ?: return null
        val num = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val unit = m.groupValues[2].lowercase(Locale.ROOT)
        val multiplier = when (unit) {
            "k", "nghin", "nghìn", "ngan", "ngàn" -> 1_000.0
            "tr", "trieu", "triệu" -> 1_000_000.0
            "ty", "tỷ", "tỉ" -> 1_000_000_000.0
            "" -> 1.0
            else -> return null
        }
        return (num * multiplier) to unit.isNotEmpty()
    }

    private fun formatVnd(value: Double): String {
        val rounded = value.roundToLong()
        val symbols = DecimalFormatSymbols(Locale.ROOT).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val df = DecimalFormat("#,###", symbols)
        return "${df.format(rounded)}đ"
    }

    private fun formatPlainNumber(value: Double): String {
        val rounded = value.roundToLong()
        return if (abs(value - rounded.toDouble()) < 1e-6) {
            rounded.toString()
        } else {
            String.format(Locale.ROOT, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun resolveDateTimeToken(composingWord: String, nowMillis: Long = System.currentTimeMillis()): String? {
        val key = composingWord.trim().lowercase(Locale.ROOT)
        if (key.length < 4) return null
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.ROOT)
        return when (key) {
            "homnay", "hômnay", "today" -> dateFmt.format(Date(cal.timeInMillis))
            "ngaymai", "ngàymai", "tomorrow" -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                dateFmt.format(Date(cal.timeInMillis))
            }
            "homqua", "hômqua", "yesterday" -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                dateFmt.format(Date(cal.timeInMillis))
            }
            "baygio", "bâygiờ", "giohientai", "now" -> timeFmt.format(Date(cal.timeInMillis))
            "thumay", "thứmấy" -> {
                val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.SUNDAY -> "Chủ Nhật"
                    Calendar.MONDAY -> "Thứ 2"
                    Calendar.TUESDAY -> "Thứ 3"
                    Calendar.WEDNESDAY -> "Thứ 4"
                    Calendar.THURSDAY -> "Thứ 5"
                    Calendar.FRIDAY -> "Thứ 6"
                    Calendar.SATURDAY -> "Thứ 7"
                    else -> ""
                }
                "$dayName, ${dateFmt.format(Date(cal.timeInMillis))}"
            }
            else -> null
        }
    }
}
