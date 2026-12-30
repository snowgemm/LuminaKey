package com.example.engine

import java.text.Normalizer
import kotlin.math.hypot

/**
 * Rust-style flat lookup tables and zero-allocation string slice helpers for the typing hot path.
 *
 * Replaces per-keystroke `Normalizer.normalize(NFD)`, `Regex("\\s+")`, boxed `Map<Char, Pair>`,
 * and repeated `hypot()` calls with precomputed primitive arrays and backward index scans.
 */
internal object FastTextTables {

    const val ALPHA_SIZE = 26
    const val BUCKET_COUNT = 27 // 0..25 for 'a'..'z', 26 for everything else

    private val hitboxRows = floatArrayOf(
        // a..z row coordinates matching DynamicHitboxDecoder
        1f, 2f, 2f, 1f, 0f, 1f, 1f, 1f, 0f, 1f, 1f, 1f, 2f,
        2f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 2f, 0f, 2f
    )
    private val hitboxCols = floatArrayOf(
        // a..z col coordinates matching DynamicHitboxDecoder
        0.4f, 5.2f, 3.2f, 2.4f, 2.0f, 3.4f, 4.4f, 5.4f, 7.0f, 6.4f, 7.4f, 8.4f, 7.2f,
        6.2f, 8.0f, 9.0f, 0.0f, 3.0f, 1.4f, 4.0f, 6.0f, 4.2f, 1.0f, 2.2f, 5.0f, 1.2f
    )

    fun keyRow(idx: Int): Float = if (idx in 0 until ALPHA_SIZE) hitboxRows[idx] else 0f
    fun keyCol(idx: Int): Float = if (idx in 0 until ALPHA_SIZE) hitboxCols[idx] else 0f

    // Flat 26x26 QWERTY Euclidean distance matrices (indexed by aIdx * 26 + bIdx).
    // Preserves the exact key coordinates of DynamicHitboxDecoder and GlideTypingEngine.
    val hitboxDistMatrix: FloatArray = buildDistMatrix(
        rows = hitboxRows,
        cols = hitboxCols
    )

    val glideDistMatrix: FloatArray = buildDistMatrix(
        rows = floatArrayOf(
            // a..z row coordinates matching GlideTypingEngine
            1f, 2f, 2f, 1f, 0f, 1f, 1f, 1f, 0f, 1f, 1f, 1f, 2f,
            2f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 2f, 0f, 2f, 0f, 2f
        ),
        cols = floatArrayOf(
            // a..z col coordinates matching GlideTypingEngine
            0.35f, 5.15f, 3.15f, 2.35f, 2.0f, 3.35f, 4.35f, 5.35f, 7.0f, 6.35f, 7.35f, 8.35f, 7.15f,
            6.15f, 8.0f, 9.0f, 0.0f, 3.0f, 1.35f, 4.0f, 6.0f, 4.15f, 1.0f, 2.15f, 5.0f, 1.15f
        )
    )

    // Precomputed neighbor key indices within 1.35f for O(1) glide candidate bucket pruning
    val glideStartNeighbors: Array<IntArray> = Array(ALPHA_SIZE) { a ->
        val tmp = IntArray(ALPHA_SIZE)
        var count = 0
        val rowOffset = a * ALPHA_SIZE
        for (b in 0 until ALPHA_SIZE) {
            if (glideDistMatrix[rowOffset + b] <= 1.35f) {
                tmp[count++] = b
            }
        }
        tmp.copyOf(count)
    }

    private fun buildDistMatrix(rows: FloatArray, cols: FloatArray): FloatArray {
        val matrix = FloatArray(ALPHA_SIZE * ALPHA_SIZE)
        for (a in 0 until ALPHA_SIZE) {
            val base = a * ALPHA_SIZE
            val ra = rows[a]
            val ca = cols[a]
            for (b in 0 until ALPHA_SIZE) {
                matrix[base + b] = if (a == b) 0f else hypot(ra - rows[b], ca - cols[b])
            }
        }
        return matrix
    }

    /** Returns 0..25 for ASCII a-z/A-Z (or Vietnamese accented letter), else -1. */
    fun alphaIndex(c: Char): Int {
        val code = c.code
        if (code in 'a'.code..'z'.code) return code - 'a'.code
        if (code in 'A'.code..'Z'.code) return code - 'A'.code
        if (code < 128) return -1
        val folded = foldViCharPreserveCase(c)
        val fc = folded.code
        return when {
            fc in 'a'.code..'z'.code -> fc - 'a'.code
            fc in 'A'.code..'Z'.code -> fc - 'A'.code
            else -> -1
        }
    }

    /** Maps first letter to a flat bucket index 0..25 or 26 ('#'). */
    fun bucketIndex(c: Char): Int {
        val idx = alphaIndex(c)
        return if (idx >= 0) idx else ALPHA_SIZE
    }

    /** Fast lookup for DynamicHitboxDecoder distance; zero boxing, zero hypot(). */
    fun hitboxDistance(a: Char, b: Char): Float {
        val ia = alphaIndex(a)
        val ib = alphaIndex(b)
        if (ia == ib) {
            if (ia >= 0) return 0f
            return if (a.lowercaseChar() == b.lowercaseChar()) 0f else 4.5f
        }
        if (ia < 0 || ib < 0) return 4.5f
        return hitboxDistMatrix[ia * ALPHA_SIZE + ib]
    }

    /** Fast lookup for GlideTypingEngine distance on already-indexed 0..25 letters. */
    fun glideDistanceIdx(ia: Int, ib: Int): Float {
        if (ia == ib) return 0f
        if (ia < 0 || ib < 0) return 5f
        return glideDistMatrix[ia * ALPHA_SIZE + ib]
    }

    /**
     * Folds a single Vietnamese accented character to its base ASCII character preserving case.
     * Returns [c] unchanged if it is already ASCII or outside the Vietnamese precomposed set.
     */
    fun foldViCharPreserveCase(c: Char): Char {
        if (c.code < 128) return c
        return when (c) {
            'à', 'á', 'ả', 'ã', 'ạ', 'ă', 'ằ', 'ắ', 'ẳ', 'ẵ', 'ặ', 'â', 'ầ', 'ấ', 'ẩ', 'ẫ', 'ậ' -> 'a'
            'À', 'Á', 'Ả', 'Ã', 'Ạ', 'Ă', 'Ằ', 'Ắ', 'Ẳ', 'Ẵ', 'Ặ', 'Â', 'Ầ', 'Ấ', 'Ẩ', 'Ẫ', 'Ậ' -> 'A'
            'đ' -> 'd'
            'Đ' -> 'D'
            'è', 'é', 'ẻ', 'ẽ', 'ẹ', 'ê', 'ề', 'ế', 'ể', 'ễ', 'ệ' -> 'e'
            'È', 'É', 'Ẻ', 'Ẽ', 'Ẹ', 'Ê', 'Ề', 'Ế', 'Ể', 'Ễ', 'Ệ' -> 'E'
            'ì', 'í', 'ỉ', 'ĩ', 'ị' -> 'i'
            'Ì', 'Í', 'Ỉ', 'Ĩ', 'Ị' -> 'I'
            'ò', 'ó', 'ỏ', 'õ', 'ọ', 'ô', 'ồ', 'ố', 'ổ', 'ỗ', 'ộ', 'ơ', 'ờ', 'ớ', 'ở', 'ỡ', 'ợ' -> 'o'
            'Ò', 'Ó', 'Ỏ', 'Õ', 'Ọ', 'Ô', 'Ồ', 'Ố', 'Ổ', 'Ỗ', 'Ộ', 'Ơ', 'Ờ', 'Ớ', 'Ở', 'Ỡ', 'Ợ' -> 'O'
            'ù', 'ú', 'ủ', 'ũ', 'ụ', 'ư', 'ừ', 'ứ', 'ử', 'ữ', 'ự' -> 'u'
            'Ù', 'Ú', 'Ủ', 'Ũ', 'Ụ', 'Ư', 'Ừ', 'Ứ', 'Ử', 'Ữ', 'Ự' -> 'U'
            'ỳ', 'ý', 'ỷ', 'ỹ', 'ỵ' -> 'y'
            'Ỳ', 'Ý', 'Ỷ', 'Ỹ', 'Ỵ' -> 'Y'
            else -> c
        }
    }

    /**
     * Zero-allocation fast-path diacritic stripper.
     * - Pure ASCII strings return [input] directly without allocating.
     * - Precomposed Vietnamese strings fold in a single O(N) `CharArray` pass without `Normalizer`.
     * - Rare non-Vietnamese combining marks fall back cleanly to `Normalizer.Form.NFD`.
     */
    fun stripDiacriticsFast(input: String): String {
        val len = input.length
        if (len == 0) return ""
        var firstNonAscii = -1
        for (i in 0 until len) {
            if (input[i].code >= 128) {
                firstNonAscii = i
                break
            }
        }
        if (firstNonAscii < 0) return input

        val out = CharArray(len)
        for (i in 0 until firstNonAscii) {
            out[i] = input[i]
        }
        var outLen = firstNonAscii
        for (i in firstNonAscii until len) {
            val c = input[i]
            if (c.code < 128) {
                out[outLen++] = c
            } else {
                val folded = foldViCharPreserveCase(c)
                if (folded.code < 128) {
                    out[outLen++] = folded
                } else {
                    val type = Character.getType(c)
                    if (type == Character.NON_SPACING_MARK.toInt()) {
                        continue
                    }
                    // Exotic accented Latin (e.g. ñ, ç, ü): fall back to NFD once
                    return stripDiacriticsFallbackNfd(input)
                }
            }
        }
        return String(out, 0, outLen)
    }

    private fun stripDiacriticsFallbackNfd(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        val sb = StringBuilder(input.length)
        for (c in normalized) {
            when (c) {
                'đ' -> sb.append('d')
                'Đ' -> sb.append('D')
                else -> if (Character.getType(c) != Character.NON_SPACING_MARK.toInt()) {
                    sb.append(c)
                }
            }
        }
        return sb.toString()
    }

    /**
     * Extracts the last whitespace-delimited token from [text] and strips surrounding basic
     * punctuation (`.,!?;:`) using backward index scanning — zero Regex, zero List allocation.
     */
    fun lastWordTrimmed(text: String): String {
        var end = text.length
        while (end > 0 && text[end - 1].isWhitespace()) end--
        if (end == 0) return ""
        var start = end
        while (start > 0 && !text[start - 1].isWhitespace()) start--
        while (start < end && isTrimPunct(text[start])) start++
        while (end > start && isTrimPunct(text[end - 1])) end--
        return if (start >= end) "" else text.substring(start, end)
    }

    private fun isTrimPunct(c: Char): Boolean =
        c == '.' || c == ',' || c == '!' || c == '?' || c == ';' || c == ':'

    /**
     * Counts whitespace-separated tokens without allocating a `Regex` or `List<String>`,
     * stopping early once [target] words have been seen.
     */
    fun hasAtLeastWords(text: String, target: Int): Boolean {
        var count = 0
        var inWord = false
        for (i in 0 until text.length) {
            if (text[i].isWhitespace()) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                count++
                if (count >= target) return true
            }
        }
        return false
    }

    /**
     * Extracts the last 2 and (if available) last 3 whitespace-separated lowercase tokens joined by
     * a single space using backward scanning — zero Regex, zero `split` List allocation.
     * Returns `null` if fewer than 2 words exist.
     */
    fun extractLast2And3WordsLower(text: String): Pair<String, String>? {
        var cursor = text.length
        while (cursor > 0 && text[cursor - 1].isWhitespace()) cursor--
        if (cursor == 0) return null

        // Word 1 (last)
        val w1End = cursor
        while (cursor > 0 && !text[cursor - 1].isWhitespace()) cursor--
        val w1Start = cursor

        while (cursor > 0 && text[cursor - 1].isWhitespace()) cursor--
        if (cursor == 0) return null

        // Word 2 (second to last)
        val w2End = cursor
        while (cursor > 0 && !text[cursor - 1].isWhitespace()) cursor--
        val w2Start = cursor

        val w2 = text.substring(w2Start, w2End).lowercase(java.util.Locale.ROOT)
        val w1 = text.substring(w1Start, w1End).lowercase(java.util.Locale.ROOT)
        val last2 = "$w2 $w1"

        while (cursor > 0 && text[cursor - 1].isWhitespace()) cursor--
        if (cursor == 0) return last2 to ""

        // Word 3 (third to last)
        val w3End = cursor
        while (cursor > 0 && !text[cursor - 1].isWhitespace()) cursor--
        val w3Start = cursor
        val w3 = text.substring(w3Start, w3End).lowercase(java.util.Locale.ROOT)
        return last2 to "$w3 $last2"
    }

    /** Fast check for whether `fullText + composingWord` trimmed ends with '=' without concatenating. */
    fun combinedEndsWithEquals(beforeText: String, composingWord: String): Boolean {
        for (i in composingWord.length - 1 downTo 0) {
            val c = composingWord[i]
            if (!c.isWhitespace()) return c == '='
        }
        for (i in beforeText.length - 1 downTo 0) {
            val c = beforeText[i]
            if (!c.isWhitespace()) return c == '='
        }
        return false
    }
}
