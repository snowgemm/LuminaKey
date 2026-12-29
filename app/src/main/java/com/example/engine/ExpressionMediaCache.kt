package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.UUID

data class AnimatedNotoGif(
    val id: String,
    val codepointHex: String,
    val emoji: String,
    val label: String,
    val keywords: String
) {
    val gifUrl: String
        get() = "https://fonts.gstatic.com/s/e/notoemoji/latest/$codepointHex/512.gif"
}

data class KitchenMashupPair(
    val left: String,
    val right: String,
    val date: String = "20201001"
) {
    val pairKey: String get() = "${left}_${right}"
}

/**
 * Kho tải-và-đệm đa phương tiện cho Hệ Biểu cảm (0 KB phình APK):
 * - Google Emoji Kitchen CDN thật (PNG trong suốt độ phân giải cao, tra cứu 2 chiều A+B / B+A)
 * - Google Noto Animated Emoji 512px GIF (không cần API key, tìm theo từ khóa Việt/Anh)
 * - Bộ đệm đĩa LRU tự dọn giới hạn 30 MB
 * - Cầu nối tâm trạng đọc từ vừa gõ để gợi ý bộ ghép khớp cảm xúc
 */
object ExpressionMediaCache {

    private const val MAX_CACHE_BYTES = 30L * 1024L * 1024L
    private const val MAX_MEDIA_BYTES = 4 * 1024 * 1024
    private val ALLOWED_MEDIA_HOSTS = setOf("www.gstatic.com", "fonts.gstatic.com")

    // Các mốc phát hành chính thức của Google Emoji Kitchen CDN
    private val KITCHEN_DATES = listOf("20201001", "20210218", "20210521", "20210831", "20220506", "20220823", "20230301", "20231113")

    internal fun isAllowedMediaUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) &&
                (uri.host?.lowercase(Locale.ROOT) in ALLOWED_MEDIA_HOSTS)
        }.getOrDefault(false)
    }

    val curatedKitchenPairs: List<KitchenMashupPair> = listOf(
        KitchenMashupPair("😂", "🔥", "20201001"),
        KitchenMashupPair("🥰", "❤️", "20201001"),
        KitchenMashupPair("😭", "😂", "20201001"),
        KitchenMashupPair("🥺", "❤️", "20201001"),
        KitchenMashupPair("😎", "🔥", "20201001"),
        KitchenMashupPair("🐱", "❤️", "20201001"),
        KitchenMashupPair("😍", "✨", "20201001"),
        KitchenMashupPair("🥳", "🎉", "20201001"),
        KitchenMashupPair("😴", "🌙", "20201001"),
        KitchenMashupPair("😡", "🔥", "20201001"),
        KitchenMashupPair("👻", "😂", "20201001"),
        KitchenMashupPair("🐶", "🥰", "20201001"),
        KitchenMashupPair("😭", "💔", "20201001"),
        KitchenMashupPair("🤩", "🔥", "20201001"),
        KitchenMashupPair("🤔", "💡", "20201001"),
        KitchenMashupPair("😊", "🌸", "20201001"),
        KitchenMashupPair("🤗", "❤️", "20201001"),
        KitchenMashupPair("😱", "👻", "20201001"),
        KitchenMashupPair("🤑", "💰", "20201001"),
        KitchenMashupPair("☕", "😴", "20201001")
    )

    val animatedNotoGifs: List<AnimatedNotoGif> = listOf(
        AnimatedNotoGif("joy", "1f602", "😂", "Cười xỉu", "cuoi cười haha vui laugh lol"),
        AnimatedNotoGif("rofl", "1f923", "🤣", "Cười lăn", "cuoi cười haha vui rofl"),
        AnimatedNotoGif("heart_eyes", "1f60d", "😍", "Mê mẩn", "yeu yêu thích tim love heart"),
        AnimatedNotoGif("smiling_hearts", "1f970", "🥰", "Yêu lắm", "yeu yêu thương tim love cute"),
        AnimatedNotoGif("kiss", "1f618", "😘", "Hôn gió", "hon hôn yêu tim kiss love"),
        AnimatedNotoGif("fire", "1f525", "🔥", "Cháy quá", "chay cháy đỉnh hot fire lit"),
        AnimatedNotoGif("party", "1f973", "🥳", "Quẩy lên", "tiec tiệc sinh nhật chúc mừng party birthday"),
        AnimatedNotoGif("tada", "1f389", "🎉", "Chúc mừng", "chuc chúc mừng tiệc party congrats"),
        AnimatedNotoGif("sob", "1f62d", "😭", "Khóc ròng", "khoc khóc buồn cry sad"),
        AnimatedNotoGif("pleading", "1f97a", "🥺", "Năn nỉ", "nan năn nỉ thương buồn cute please"),
        AnimatedNotoGif("sunglasses", "1f60e", "😎", "Quá ngầu", "ngau ngầu chất cool"),
        AnimatedNotoGif("clap", "1f44f", "👏", "Vỗ tay", "vo vỗ tay hay giỏi clap bravo"),
        AnimatedNotoGif("thumbs_up", "1f44d", "👍", "Okela", "ok được tốt like thumbs"),
        AnimatedNotoGif("sparkles", "2728", "✨", "Lấp lánh", "dep đẹp lung linh sparkle star"),
        AnimatedNotoGif("red_heart", "2764_fe0f", "❤️", "Thả tim", "tim yêu thương love heart"),
        AnimatedNotoGif("sparkling_heart", "1f496", "💖", "Tim lấp lánh", "tim yêu love heart"),
        AnimatedNotoGif("broken_heart", "1f494", "💔", "Tan vỡ", "buon buồn đau tim heartbreak sad"),
        AnimatedNotoGif("sleep", "1f634", "😴", "Ngủ ngon", "ngu ngủ khuya đêm sleep night"),
        AnimatedNotoGif("rage", "1f621", "😡", "Quạu rồi", "gian giận tức quạu angry mad"),
        AnimatedNotoGif("mind_blown", "1f92f", "🤯", "Sốc nặng", "soc sốc bất ngờ wow mindblown"),
        AnimatedNotoGif("thinking", "1f914", "🤔", "Suy nghĩ", "nghi nghĩ thắc mắc think hmm"),
        AnimatedNotoGif("hug", "1f917", "🤗", "Ôm cái nào", "om ôm thương hug"),
        AnimatedNotoGif("wave", "1f44b", "👋", "Chào nhé", "chao chào hi hello bye"),
        AnimatedNotoGif("pray", "1f64f", "🙏", "Cảm ơn", "cam cảm ơn nhờ thanks please"),
        AnimatedNotoGif("star_struck", "1f929", "🤩", "Đỉnh nóc", "dinh đỉnh tuyệt vời wow star"),
        AnimatedNotoGif("melting", "1fae0", "🫠", "Tan chảy", "nong nóng mệt tan chảy melt"),
        AnimatedNotoGif("salute", "1fae1", "🫡", "Rõ thưa sếp", "ok rõ nhận lệnh salute yes"),
        AnimatedNotoGif("money_mouth", "1f911", "🤑", "Chốt đơn", "tien tiền giàu lương money cash"),
        AnimatedNotoGif("ghost", "1f47b", "👻", "Hù nè", "ma hù vui ghost boo"),
        AnimatedNotoGif("cat_joy", "1f639", "😹", "Mèo cười", "meo mèo cười vui cat"),
        AnimatedNotoGif("cat_heart", "1f63b", "😻", "Mèo yêu", "meo mèo yêu tim cat love"),
        AnimatedNotoGif("hundred", "1f4af", "💯", "Chuẩn 100", "chuan chuẩn điểm 100 perfect")
    )

    private val moodKeywordToPairs: Map<String, List<KitchenMashupPair>> = mapOf(
        "cháy" to listOf(KitchenMashupPair("😂", "🔥"), KitchenMashupPair("😎", "🔥"), KitchenMashupPair("🤩", "🔥")),
        "đỉnh" to listOf(KitchenMashupPair("🤩", "🔥"), KitchenMashupPair("😎", "🔥")),
        "yêu" to listOf(KitchenMashupPair("🥰", "❤️"), KitchenMashupPair("🥺", "❤️"), KitchenMashupPair("🤗", "❤️")),
        "thương" to listOf(KitchenMashupPair("🥰", "❤️"), KitchenMashupPair("🥺", "❤️")),
        "khóc" to listOf(KitchenMashupPair("😭", "😂"), KitchenMashupPair("😭", "💔")),
        "buồn" to listOf(KitchenMashupPair("😭", "💔"), KitchenMashupPair("🥺", "❤️")),
        "cười" to listOf(KitchenMashupPair("😂", "🔥"), KitchenMashupPair("😭", "😂"), KitchenMashupPair("👻", "😂")),
        "ngủ" to listOf(KitchenMashupPair("😴", "🌙"), KitchenMashupPair("☕", "😴")),
        "mèo" to listOf(KitchenMashupPair("🐱", "❤️"), KitchenMashupPair("🐶", "🥰")),
        "tiền" to listOf(KitchenMashupPair("🤑", "💰"), KitchenMashupPair("🤩", "🔥")),
        "chúc" to listOf(KitchenMashupPair("🥳", "🎉"), KitchenMashupPair("😍", "✨")),
        "sinh" to listOf(KitchenMashupPair("🥳", "🎉"), KitchenMashupPair("😍", "✨")),
        "giận" to listOf(KitchenMashupPair("😡", "🔥"), KitchenMashupPair("😱", "👻"))
    )

    fun moodPairsForWord(lastWord: String?): List<KitchenMashupPair> {
        val clean = lastWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (clean.isEmpty()) return curatedKitchenPairs
        val matched = moodKeywordToPairs.entries
            .firstOrNull { (kw, _) -> clean.contains(kw) }
            ?.value
            .orEmpty()
        return (matched + curatedKitchenPairs).distinctBy { it.pairKey }
    }

    fun searchAnimatedGifs(query: String): List<AnimatedNotoGif> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return animatedNotoGifs
        return animatedNotoGifs.filter {
            it.label.lowercase(Locale.ROOT).contains(q) ||
                it.keywords.lowercase(Locale.ROOT).contains(q) ||
                it.emoji.contains(q)
        }
    }

    fun emojiToKitchenCodepoint(emoji: String): String {
        val parts = ArrayList<String>(4)
        var i = 0
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            i += Character.charCount(cp)
            if (cp == 0xFE0F) continue
            parts.add("u${Integer.toHexString(cp).lowercase(Locale.ROOT)}")
        }
        return parts.joinToString("-")
    }

    fun buildKitchenCandidateUrls(left: String, right: String, preferredDate: String? = null): List<String> {
        val a = emojiToKitchenCodepoint(left)
        val b = emojiToKitchenCodepoint(right)
        if (a.isEmpty() || b.isEmpty()) return emptyList()
        val dates = if (preferredDate != null) {
            (listOf(preferredDate) + KITCHEN_DATES).distinct()
        } else {
            KITCHEN_DATES
        }
        val urls = ArrayList<String>(dates.size * 2)
        for (d in dates) {
            urls.add("https://www.gstatic.com/android/keyboard/emojikitchen/$d/$a/${a}_$b.png")
            if (a != b) {
                urls.add("https://www.gstatic.com/android/keyboard/emojikitchen/$d/$b/${b}_$a.png")
            }
        }
        return urls
    }

    private fun safeCacheRoot(context: Context): File {
        val app = context.applicationContext
        val unlocked = runCatching {
            app.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true
        }.getOrDefault(true)
        val base = if (unlocked) {
            runCatching { app.cacheDir }.getOrElse { app.createDeviceProtectedStorageContext().cacheDir }
        } else {
            app.createDeviceProtectedStorageContext().cacheDir
        }
        return File(base, "expr_cache").apply { mkdirs() }
    }

    private fun cacheDir(context: Context, sub: String): File =
        File(safeCacheRoot(context), sub).apply { mkdirs() }

    suspend fun getOrFetchKitchenPng(
        context: Context,
        left: String,
        right: String,
        preferredDate: String? = null,
        allowNetwork: Boolean = true
    ): File = withContext(Dispatchers.IO) {
        val a = emojiToKitchenCodepoint(left)
        val b = emojiToKitchenCodepoint(right)
        val safeKey = "${a}_${b}".replace(Regex("[^a-zA-Z0-9_-]"), "").ifEmpty { "pair" }
        val dst = File(cacheDir(context, "kitchen"), "$safeKey.png")
        if (dst.exists() && dst.length() > 120L) {
            dst.setLastModified(System.currentTimeMillis())
            return@withContext dst
        }
        if (allowNetwork) {
            val urls = buildKitchenCandidateUrls(left, right, preferredDate)
            for (url in urls.take(6)) {
                val bytes = downloadBytes(url)
                if (bytes != null && bytes.size > 200) {
                    writeAtomic(dst, bytes)
                    trimCacheLru(safeCacheRoot(context))
                    return@withContext dst
                }
            }
        }
        // Transparent offline fallback (no ugly blue box!)
        renderTransparentKitchenFallback(dst, left, right)
        dst
    }

    suspend fun getOrFetchAnimatedGif(
        context: Context,
        item: AnimatedNotoGif,
        allowNetwork: Boolean = true
    ): File? = withContext(Dispatchers.IO) {
        val dst = File(cacheDir(context, "gifs"), "noto_${item.id}.gif")
        if (dst.exists() && dst.length() > 300L) {
            dst.setLastModified(System.currentTimeMillis())
            return@withContext dst
        }
        if (!allowNetwork) return@withContext null
        val bytes = downloadBytes(item.gifUrl)
        if (bytes != null && bytes.size > 300) {
            writeAtomic(dst, bytes)
            trimCacheLru(safeCacheRoot(context))
            return@withContext dst
        }
        null
    }

    /** Tạo sticker chữ kiểu meme nền trong suốt sắc nét (viền trắng + đổ bóng, không hộp màu thô). */
    fun renderTransparentMemeStickerPng(context: Context, emoji: String, caption: String): File {
        val dir = cacheDir(context, "meme")
        val safeId = "${emoji.hashCode()}_${caption.hashCode()}".replace('-', 'n')
        val dst = File(dir, "meme_$safeId.png")
        if (dst.exists() && dst.length() > 150L) return dst

        val size = 384
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.TRANSPARENT)

            val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 188f
                textAlign = Paint.Align.CENTER
                setShadowLayer(12f, 0f, 6f, Color.argb(110, 0, 0, 0))
            }
            canvas.drawText(emoji, size / 2f, size * 0.56f, emojiPaint)

            val cleanCaption = caption.trim().take(22)
            if (cleanCaption.isNotEmpty()) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 14f
                    strokeJoin = Paint.Join.ROUND
                    color = Color.WHITE
                    textSize = 48f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(24, 24, 28)
                    textSize = 48f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(cleanCaption, size / 2f, size * 0.85f, strokePaint)
                canvas.drawText(cleanCaption, size / 2f, size * 0.85f, fillPaint)
            }
            writeBitmapPngAtomic(dst, bitmap)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        return dst
    }

    private fun renderTransparentKitchenFallback(dst: File, left: String, right: String) {
        val size = 360
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.TRANSPARENT)
            val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 200f
                textAlign = Paint.Align.CENTER
                setShadowLayer(10f, 0f, 5f, Color.argb(95, 0, 0, 0))
            }
            canvas.drawText(left, size * 0.44f, size * 0.72f, mainPaint)
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 112f
                textAlign = Paint.Align.CENTER
                setShadowLayer(8f, 0f, 4f, Color.argb(90, 0, 0, 0))
            }
            canvas.drawText(right, size * 0.74f, size * 0.40f, subPaint)
            writeBitmapPngAtomic(dst, bitmap)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun writeBitmapPngAtomic(dst: File, bitmap: Bitmap) {
        dst.parentFile?.mkdirs()
        val tmp = File(dst.parentFile, "${dst.name}.${UUID.randomUUID()}.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                out.flush()
            }
            if (!tmp.renameTo(dst)) {
                tmp.copyTo(dst, overwrite = true)
            }
        } finally {
            if (tmp.exists()) runCatching { tmp.delete() }
        }
    }

    private fun downloadBytes(url: String): ByteArray? = runCatching {
        if (!isAllowedMediaUrl(url)) return@runCatching null
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4_500
            readTimeout = 6_000
            requestMethod = "GET"
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_MEDIA_BYTES) return@use null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun writeAtomic(dst: File, bytes: ByteArray) {
        dst.parentFile?.mkdirs()
        val tmp = File(dst.parentFile, "${dst.name}.${UUID.randomUUID()}.tmp")
        try {
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(dst)) {
                dst.writeBytes(bytes)
            }
        } finally {
            if (tmp.exists()) runCatching { tmp.delete() }
        }
    }

    private fun trimCacheLru(rootDir: File) {
        runCatching {
            val allFiles = rootDir.walkTopDown().filter { it.isFile && !it.name.endsWith(".tmp") }.toList()
            var total = allFiles.sumOf { it.length() }
            if (total <= MAX_CACHE_BYTES) return
            val oldestFirst = allFiles.sortedBy { it.lastModified() }
            for (f in oldestFirst) {
                if (total <= (MAX_CACHE_BYTES * 0.8).toLong()) break
                val len = f.length()
                if (f.delete()) total -= len
            }
        }
    }
}

/**
 * Tiện ích biến đổi chữ chuẩn tiếng Việt & Chữ kiểu Unicode 1 chạm.
 */
object TextTransformTools {

    private val viLocale = Locale.forLanguageTag("vi-VN")

    enum class UnicodeStyle(val label: String, val sample: String) {
        BOLD("Đậm", "𝐁𝐨𝐥𝐝"),
        ITALIC("Nghiêng", "𝐼𝑡𝑎𝑙𝑖𝑐"),
        MONO("Máy chữ", "𝙼𝚘𝚗𝚘"),
        CIRCLED("Tròn", "ⓒⓘⓡⓒⓛⓔ"),
        STRIKE("Gạch ngang", "G̶ạ̶c̶h̶")
    }

    enum class WrapPair(val label: String, val open: String, val close: String) {
        QUOTES("“…”", "\"", "\""),
        PARENS("(…)", "(", ")"),
        BRACKETS("[…]", "[", "]"),
        BACKTICKS("`…`", "`", "`")
    }

    fun cycleVietnameseCase(text: String): String {
        if (text.isEmpty()) return text
        val lower = text.lowercase(viLocale)
        val upper = text.uppercase(viLocale)
        val title = toVietnameseTitleCase(lower)
        return when {
            text == lower && title != lower -> title
            text == title && upper != title -> upper
            else -> lower
        }
    }

    private fun toVietnameseTitleCase(lower: String): String {
        val sb = StringBuilder(lower.length)
        var capNext = true
        for (ch in lower) {
            if (ch.isWhitespace() || ch in "(-/\"'“‘[") {
                sb.append(ch)
                capNext = true
            } else if (capNext) {
                sb.append(ch.toString().uppercase(viLocale))
                capNext = false
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun wrapText(text: String, pair: WrapPair): String = "${pair.open}$text${pair.close}"

    fun styleUnicode(text: String, style: UnicodeStyle): String {
        if (text.isEmpty()) return text
        if (style == UnicodeStyle.STRIKE) {
            return buildString {
                text.forEach { ch ->
                    append(ch)
                    if (!ch.isWhitespace()) append('\u0336')
                }
            }
        }
        return buildString {
            for (ch in text) {
                append(mapChar(ch, style))
            }
        }
    }

    private fun mapChar(ch: Char, style: UnicodeStyle): String {
        val code = ch.code
        return when (style) {
            UnicodeStyle.BOLD -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1D400 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x1D41A + (code - 'a'.code)))
                in '0'..'9' -> String(Character.toChars(0x1D7CE + (code - '0'.code)))
                else -> ch.toString()
            }
            UnicodeStyle.ITALIC -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1D434 + (code - 'A'.code)))
                'h' -> "\u210E"
                in 'a'..'z' -> String(Character.toChars(0x1D44E + (code - 'a'.code)))
                else -> ch.toString()
            }
            UnicodeStyle.MONO -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x1D670 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x1D68A + (code - 'a'.code)))
                in '0'..'9' -> String(Character.toChars(0x1D7F6 + (code - '0'.code)))
                else -> ch.toString()
            }
            UnicodeStyle.CIRCLED -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x24B6 + (code - 'A'.code)))
                in 'a'..'z' -> String(Character.toChars(0x24D0 + (code - 'a'.code)))
                '0' -> "⓪"
                in '1'..'9' -> String(Character.toChars(0x2460 + (code - '1'.code)))
                else -> ch.toString()
            }
            UnicodeStyle.STRIKE -> "$ch\u0336"
        }
    }

    fun countWordsAndChars(selected: String): Pair<Int, Int> {
        if (selected.isEmpty()) return 0 to 0
        val words = selected.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return words to selected.length
    }
}
