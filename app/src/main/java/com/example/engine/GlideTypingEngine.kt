package com.example.engine

import com.example.data.LanguageMode
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Ultra-fast offline Gboard-style Glide Typing (Swipe-to-Type) path decoder.
 * Matches a finger's sequence of traversed QWERTY keys against Vietnamese (with natural diacritics)
 * and English dictionaries in <10ms completely on-device.
 */
object GlideTypingEngine {

    private data class KeyCoord(val row: Float, val col: Float)

    private val KEY_COORDS: Map<Char, KeyCoord> = mapOf(
        'q' to KeyCoord(0f, 0f), 'w' to KeyCoord(0f, 1f), 'e' to KeyCoord(0f, 2f),
        'r' to KeyCoord(0f, 3f), 't' to KeyCoord(0f, 4f), 'y' to KeyCoord(0f, 5f),
        'u' to KeyCoord(0f, 6f), 'i' to KeyCoord(0f, 7f), 'o' to KeyCoord(0f, 8f),
        'p' to KeyCoord(0f, 9f),
        'a' to KeyCoord(1f, 0.35f), 's' to KeyCoord(1f, 1.35f), 'd' to KeyCoord(1f, 2.35f),
        'f' to KeyCoord(1f, 3.35f), 'g' to KeyCoord(1f, 4.35f), 'h' to KeyCoord(1f, 5.35f),
        'j' to KeyCoord(1f, 6.35f), 'k' to KeyCoord(1f, 7.35f), 'l' to KeyCoord(1f, 8.35f),
        'z' to KeyCoord(2f, 1.15f), 'x' to KeyCoord(2f, 2.15f), 'c' to KeyCoord(2f, 3.15f),
        'v' to KeyCoord(2f, 4.15f), 'b' to KeyCoord(2f, 5.15f), 'n' to KeyCoord(2f, 6.15f),
        'm' to KeyCoord(2f, 7.15f)
    )

    private data class LexEntry(
        val word: String,
        val skeleton: String,
        val isVietnamese: Boolean,
        val priority: Int
    )

    private val VIETNAMESE_WORDS = listOf(
        "xin", "chào", "cảm", "ơn", "bạn", "mình", "tôi", "anh", "chị", "em",
        "không", "được", "rồi", "nhé", "nha", "luôn", "quá", "lắm", "nhiều", "ít",
        "hôm", "nay", "ngày", "mai", "qua", "tuần", "tháng", "năm", "giờ", "phút",
        "việt", "nam", "tiếng", "bàn", "phím", "thông", "minh", "nhanh", "đẹp", "mượt",
        "làm", "việc", "học", "tập", "đi", "về", "ăn", "uống", "ngủ", "nghỉ",
        "nhà", "trường", "công", "ty", "điện", "thoại", "máy", "tính", "ứng", "dụng",
        "gửi", "nhắn", "tin", "gọi", "nghe", "xem", "đọc", "viết", "nói", "hỏi",
        "trả", "lời", "biết", "hiểu", "nghĩ", "muốn", "cần", "phải", "nên", "thích",
        "yêu", "thương", "vui", "buồn", "khỏe", "mệt", "ngon", "tuyệt", "vời", "tốt",
        "xấu", "mới", "cũ", "lớn", "nhỏ", "cao", "thấp", "gần", "xa", "đúng", "sai",
        "rất", "cũng", "đang", "sẽ", "đã", "vẫn", "còn", "chưa", "mới", "vừa",
        "nhưng", "vì", "nên", "nếu", "thì", "mà", "và", "hoặc", "hay", "cùng",
        "với", "cho", "của", "trong", "ngoài", "trên", "dưới", "trước", "sau", "giữa",
        "người", "mọi", "tất", "cả", "một", "hai", "ba", "bốn", "năm", "sáu",
        "bảy", "tám", "chín", "mười", "trăm", "nghìn", "triệu", "tiền", "mua", "bán",
        "hàng", "đặt", "giao", "nhận", "chuyển", "khoản", "thành", "phố", "đường", "phố",
        "hà", "nội", "sài", "gòn", "đà", "nẵng", "cà", "phê", "trà", "sữa",
        "phở", "bún", "cơm", "bánh", "mì", "nước", "trời", "mưa", "nắng", "gió",
        "sáng", "trưa", "chiều", "tối", "đêm", "chúc", "mừng", "sinh", "nhật", "hạnh",
        "phúc", "bình", "an", "may", "mắn", "thành", "công", "sức", "khỏe", "gia",
        "đình", "bạn", "bè", "đồng", "nghiệp", "khách", "hợp", "đồng", "báo", "cáo",
        "lịch", "hẹn", "cuộc", "họp", "dự", "án", "kế", "hoạch", "mục", "tiêu",
        "chính", "sách", "bảo", "mật", "riêng", "tư", "đám", "mây", "tính", "năng",
        "giao", "diện", "màu", "sắc", "kính", "lỏng", "giọng", "dịch", "thuật", "chữ",
        "từ", "câu", "đoạn", "văn", "bản", "chỉnh", "sửa", "xóa", "chép", "dán",
        "ghim", "lưu", "tìm", "kiếm", "chia", "sẻ", "đợi", "chờ", "chút", "nhanh",
        "chậm", "dễ", "khó", "sao", "nào", "đâu", "khi", "bao", "nhiêu", "thế",
        "vậy", "thôi", "nhé", "ơi", "ạ", "nhỉ", "chứ", "đấy", "kia", "này",
        "đây", "đó", "lại", "tiếp", "tục", "bắt", "đầu", "kết", "thúc", "xong",
        "kiểm", "tra", "xác", "nhận", "hoàn", "tất", "cập", "nhật", "cài", "đặt",
        "tùy", "chọn", "kích", "thước", "ngôn", "ngữ", "giúp", "đỡ", "hỗ", "trợ",
        "cảm", "giác", "tuyệt", "quá", "chơi", "game", "nhạc", "phim", "ảnh", "video"
    )

    private val ENGLISH_WORDS = listOf(
        "hello", "thanks", "thank", "please", "sorry", "great", "good", "morning",
        "evening", "night", "today", "tomorrow", "yesterday", "keyboard", "smart",
        "quick", "swipe", "glide", "typing", "voice", "translate", "clipboard",
        "message", "email", "meeting", "project", "update", "ready", "working",
        "perfect", "awesome", "beautiful", "modern", "clean", "design", "glass",
        "liquid", "android", "mobile", "phone", "friend", "family", "coffee",
        "lunch", "dinner", "happy", "love", "smile", "welcome", "sure", "okay",
        "yes", "no", "maybe", "later", "soon", "here", "there", "where", "when",
        "what", "why", "how", "with", "from", "about", "after", "before", "because",
        "should", "would", "could", "have", "make", "take", "give", "send", "check",
        "done", "start", "finish", "help", "support", "privacy", "secure", "cloud",
        "sync", "theme", "color", "light", "dark", "search", "share", "copy", "paste"
    )

    private val LEXICON: List<LexEntry> by lazy {
        val viEntries = VIETNAMESE_WORDS.distinct().mapIndexed { idx, w ->
            LexEntry(
                word = w,
                skeleton = stripDiacritics(w),
                isVietnamese = true,
                priority = 300 - idx.coerceAtMost(250)
            )
        }
        val enEntries = ENGLISH_WORDS.distinct().mapIndexed { idx, w ->
            LexEntry(
                word = w,
                skeleton = w.lowercase(),
                isVietnamese = false,
                priority = 240 - idx.coerceAtMost(200)
            )
        }
        viEntries + enEntries
    }

    /**
     * Decodes a list of consecutively touched lowercase letters during a glide gesture
     * into up to 3 best-matching candidate words.
     */
    fun decode(
        traversedKeys: List<Char>,
        languageMode: LanguageMode,
        capitalizeFirst: Boolean = false
    ): List<String> {
        val collapsed = buildList<Char> {
            traversedKeys.forEach { raw ->
                val c = raw.lowercaseChar()
                if (c in KEY_COORDS && (isEmpty() || last() != c)) {
                    add(c)
                }
            }
        }
        if (collapsed.size < 2) return emptyList()

        val firstKey = collapsed.first()
        val lastKey = collapsed.last()

        val candidates = LEXICON
            .asSequence()
            .filter { entry ->
                when (languageMode) {
                    LanguageMode.VI -> entry.isVietnamese
                    LanguageMode.EN -> !entry.isVietnamese
                    LanguageMode.VI_EN -> true
                }
            }
            .mapNotNull { entry ->
                val skel = entry.skeleton
                if (skel.length < 2) return@mapNotNull null

                val startDist = keyDistance(firstKey, skel.first())
                val endDist = keyDistance(lastKey, skel.last())
                // Require start & end keys to be exact or immediate neighbor on QWERTY
                if (startDist > 1.35f || endDist > 1.35f) return@mapNotNull null

                val seqScore = orderedPathScore(collapsed, skel)
                if (seqScore < 0.55f) return@mapNotNull null

                val lengthPenalty = abs(skel.length - collapsed.size) * 0.045f
                val langBoost = if (languageMode == LanguageMode.VI_EN && entry.isVietnamese) 0.08f else 0f
                val freqBoost = entry.priority * 0.0005f

                val totalScore = (1.5f - startDist) * 1.4f +
                    (1.5f - endDist) * 1.4f +
                    seqScore * 2.8f +
                    langBoost +
                    freqBoost -
                    lengthPenalty

                entry.word to totalScore
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(3)
            .toList()

        val finalList = if (candidates.isNotEmpty()) {
            candidates
        } else {
            // Graceful fallback to raw collapsed letters when swiping an unknown word/name
            listOf(collapsed.joinToString(""))
        }

        return if (capitalizeFirst) {
            finalList.map { w -> w.replaceFirstChar { it.uppercaseChar() } }
        } else {
            finalList
        }
    }

    private fun orderedPathScore(path: List<Char>, target: String): Float {
        var pathIdx = 0
        var matchedWeight = 0f
        for (ch in target) {
            var bestLocal = 0f
            var bestIdx = pathIdx
            for (i in pathIdx until path.size) {
                val dist = keyDistance(path[i], ch)
                if (dist == 0f) {
                    bestLocal = 1.0f
                    bestIdx = i + 1
                    break
                } else if (dist <= 1.25f && bestLocal < 0.62f) {
                    bestLocal = 0.62f
                    bestIdx = i + 1
                }
            }
            matchedWeight += bestLocal
            if (bestLocal > 0f) {
                pathIdx = bestIdx.coerceAtMost(path.size - 1)
            }
        }
        return matchedWeight / target.length.toFloat()
    }

    private fun keyDistance(a: Char, b: Char): Float {
        if (a == b) return 0f
        val ca = KEY_COORDS[a] ?: return 5f
        val cb = KEY_COORDS[b] ?: return 5f
        return hypot(ca.row - cb.row, ca.col - cb.col)
    }

    private fun stripDiacritics(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input.lowercase()) {
            val mapped = when (c) {
                'á', 'à', 'ả', 'ã', 'ạ', 'ă', 'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ', 'â', 'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ' -> 'a'
                'é', 'è', 'ẻ', 'ẽ', 'ẹ', 'ê', 'ế', 'ề', 'ể', 'ễ', 'ệ' -> 'e'
                'í', 'ì', 'ỉ', 'ĩ', 'ị' -> 'i'
                'ó', 'ò', 'ỏ', 'õ', 'ọ', 'ô', 'ố', 'ồ', 'ổ', 'ỗ', 'ộ', 'ơ', 'ớ', 'ờ', 'ở', 'ỡ', 'ợ' -> 'o'
                'ú', 'ù', 'ủ', 'ũ', 'ụ', 'ư', 'ứ', 'ừ', 'ử', 'ữ', 'ự' -> 'u'
                'ý', 'ỳ', 'ỷ', 'ỹ', 'ỵ' -> 'y'
                'đ' -> 'd'
                else -> c
            }
            if (mapped in 'a'..'z') sb.append(mapped)
        }
        return sb.toString()
    }
}
