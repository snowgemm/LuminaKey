package com.example.engine

import java.util.Locale

data class EmojiEntry(
    val symbol: String,
    val keywords: String
)

data class EmojiCategory(
    val id: String,
    val title: String,
    val icon: String,
    val items: List<EmojiEntry>
)

data class TextSymbolCategory(
    val id: String,
    val title: String,
    val items: List<String>
)

data class StickerTemplate(
    val id: String,
    val pack: String,
    val emoji: String,
    val caption: String,
    val startColorHex: Long,
    val endColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF
)

enum class GifAnimStyle {
    BOUNCE,
    PULSE,
    SPARKLE,
    WAVE
}

data class GifReactionTemplate(
    val id: String,
    val emoji: String,
    val accentEmoji: String,
    val caption: String,
    val keywords: String,
    val bgColorHex: Long,
    val accentColorHex: Long,
    val style: GifAnimStyle
)

/**
 * Complete Gboard-grade Expression Catalog:
 * - 1,000+ Unicode emojis across all 9 standard Gboard categories + Recent
 * - Vietnamese & English keyword search + quick search chips
 * - 6 Fitzpatrick skin-tone modifiers for eligible emojis
 * - Built-in Vietnamese Reaction Sticker packs
 * - Built-in Animated GIF89a Reaction templates
 * - Emoji Kitchen mashup partners
 * - Kaomoji & Special Symbols
 */
object EmojiCatalog {

    val skinToneModifiers: List<String> = listOf(
        "",
        "\uD83C\uDFFB", // Light
        "\uD83C\uDFFC", // Medium-Light
        "\uD83C\uDFFD", // Medium
        "\uD83C\uDFFE", // Medium-Dark
        "\uD83C\uDFFF"  // Dark
    )

    private val skinToneEligibleSet: Set<String> = setOf(
        "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙",
        "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏",
        "🙌", "🫶", "👐", "🤲", "🙏", "✍️", "💅", "🤳", "💪", "🦵", "🦶", "👂", "🦻", "👃",
        "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩", "🧓", "👴", "👵", "🙍", "🙎",
        "🙅", "🙆", "💁", "🙋", "🧏", "🙇", "🤦", "🤷", "👮", "🕵️", "💂", "🥷", "👷", "🤴",
        "👸", "👳", "👲", "🧕", "🤵", "👰", "🤰", "🤱", "👼", "🎅", "🤶", "🦸", "🦹", "🧙",
        "🧚", "🧛", "🧜", "🧝", "💆", "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺", "🧗", "🏇",
        "🏂", "🏌️", "🏄", "🚣", "🏊", "⛹️", "🏋️", "🚴", "🚵", "🤸", "🤽", "🤾", "🤹", "🧘",
        "🤝", "🧑‍🤝‍🧑", "👭", "👫", "👬", "💑", "💏", "🫷", "🫸", "🫃", "🫄", "🫅"
    )

    private val dualSkinToneEmojis: Set<String> = setOf(
        "🤝", "🧑‍🤝‍🧑", "👭", "👫", "👬", "💑", "💏"
    )

    /** Unicode 16.0 / 17.0 additions (filtered on-device via Paint.hasGlyph so zero tofu boxes ever show). */
    val unicode17Entries: List<Pair<String, EmojiEntry>> = listOf(
        "smileys" to EmojiEntry("🫩", "mệt quầng mắt thiếu ngủ tired exhausted bags"),
        "smileys" to EmojiEntry("🫪", "méo mặt sốc bất ngờ distorted face"),
        "smileys" to EmojiEntry("🫯", "đánh nhau khói bụi cãi nhau fight cloud"),
        "animals" to EmojiEntry("🫍", "cá voi sát thủ biển orca whale"),
        "animals" to EmojiEntry("🫈", "quái thú lông lá hairy creature bigfoot"),
        "animals" to EmojiEntry("🪾", "cây khô mùa đông leafless tree"),
        "food" to EmojiEntry("🫜", "củ cải rau củ root vegetable"),
        "activities" to EmojiEntry("🪊", "kèn đồng nhạc trombone music"),
        "activities" to EmojiEntry("🪉", "đàn hạc âm nhạc harp music"),
        "objects" to EmojiEntry("🪎", "rương kho báu vàng treasure chest"),
        "objects" to EmojiEntry("🪏", "xẻng đào đất shovel"),
        "objects" to EmojiEntry("🫆", "vân tay bảo mật fingerprint"),
        "symbols" to EmojiEntry("🫟", "vết sơn bắn màu splatter paint")
    )

    const val RECENT_EMOJI_COLUMNS = 8
    const val RECENT_EMOJI_MAX_ROWS = 4
    const val MAX_RECENT_EMOJIS = RECENT_EMOJI_COLUMNS * RECENT_EMOJI_MAX_ROWS

    private val knownEmojiBaseSet: Set<String> by lazy {
        categories.asSequence()
            .flatMap { it.items.asSequence() }
            .map { stripEmojiModifiers(it.symbol) }
            .toHashSet()
    }

    private fun stripEmojiModifiers(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isSkinTone = cp in 0x1F3FB..0x1F3FF
            if (cp != 0xFE0F && !isSkinTone) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString()
    }

    /**
     * Chỉ chấp nhận emoji chuẩn (bao gồm tổ hợp màu da, ZWJ, cờ quốc gia, phím số keycap).
     * Lọc bỏ hoàn toàn chữ cái Latin/tiếng Việt, chữ kiểu Unicode (Bold/Italic/Circle...),
     * kaomoji và ký hiệu toán học/mũi tên để mục Gần đây luôn sạch sẽ.
     */
    fun isStrictEmoji(raw: String): Boolean {
        val token = raw.trim()
        if (token.isEmpty() || token.length > 24) return false
        if (token.any { it.isWhitespace() }) return false

        // Keycap emoji: 0️⃣..9️⃣, #️⃣, *️⃣
        if (token.contains('\u20E3')) {
            val stripped = token.replace("\uFE0F", "")
            return stripped.length == 2 &&
                (stripped[0] in '0'..'9' || stripped[0] == '#' || stripped[0] == '*') &&
                stripped[1] == '\u20E3'
        }

        val base = stripEmojiModifiers(token)
        if (base.isNotEmpty() && base in knownEmojiBaseSet) return true

        var hasPictographic = false
        var hasVariationSelector = false
        var hasMiscSymbol = false
        var regionalCount = 0
        var totalCodePoints = 0
        var i = 0
        while (i < token.length) {
            val cp = token.codePointAt(i)
            val count = Character.charCount(cp)
            totalCodePoints++

            // Từ chối chữ cái (kể cả chữ kiểu Unicode Mathematical Alphanumerics 1D400..1D7FF),
            // ký tự ASCII/Fullwidth/Enclosed chữ số và ngoặc Kaomoji.
            if (cp < 0x80 || cp in 0x1D400..0x1D7FF || cp in 0xFF00..0xFFEF || Character.isLetter(cp)) {
                return false
            }

            when {
                cp in 0x1F300..0x1F6FF || cp in 0x1F900..0x1FAFF -> hasPictographic = true
                cp in 0x1F1E6..0x1F1FF -> regionalCount++
                cp == 0xFE0F -> hasVariationSelector = true
                cp == 0x200D || cp in 0x1F3FB..0x1F3FF || cp in 0xE0020..0xE007F -> Unit
                cp in 0x2600..0x27BF || cp in 0x2300..0x23FF || cp in 0x2B00..0x2BFF -> hasMiscSymbol = true
                else -> return false
            }
            i += count
        }

        if (regionalCount > 0) {
            return regionalCount == 2 && totalCodePoints == 2
        }
        return hasPictographic || (hasMiscSymbol && hasVariationSelector)
    }

    fun sanitizeRecentEmojis(
        items: List<String>,
        maxCount: Int = MAX_RECENT_EMOJIS
    ): List<String> = items.asSequence()
        .map { it.trim() }
        .filter { isStrictEmoji(it) }
        .distinct()
        .take(maxCount.coerceAtLeast(0))
        .toList()

    private fun firstCodePointString(emoji: String): String {
        if (emoji.isEmpty()) return ""
        val cp = emoji.codePointAt(0)
        return String(Character.toChars(cp))
    }

    fun supportsSkinTone(emoji: String): Boolean {
        val assetSet = ExpressionAssetStore.emojiSnapshot?.skinToneSet
        if (assetSet != null && emoji in assetSet) return true
        val base = emoji.replace("\uFE0F", "")
        if (emoji in skinToneEligibleSet || base in skinToneEligibleSet) return true
        // ZWJ human sequences (e.g. 🏃‍♂️, 👩‍💻, 🤷‍♀️, 👮‍♂️) inherit skin-tone support from first base codepoint
        if (emoji.indexOf('\u200D') > 0) {
            val first = firstCodePointString(emoji)
            if (first in skinToneEligibleSet) return true
        }
        return false
    }

    fun supportsDualSkinTone(emoji: String): Boolean {
        val base = stripEmojiModifiers(emoji)
        return emoji in dualSkinToneEmojis || base in dualSkinToneEmojis
    }

    /**
     * Correctly inserts a Fitzpatrick skin-tone modifier into both simple emojis (👍, ✌️)
     * and ZWJ human sequences (🏃‍♂️ -> 🏃🏽‍♂️, 👩‍💻 -> 👩🏽‍💻), stripping VS16 only on the
     * modified base codepoint while keeping ZWJ suffixes intact.
     */
    fun applySkinTone(emoji: String, toneModifier: String): String {
        if (toneModifier.isEmpty() || !supportsSkinTone(emoji)) return emoji
        val firstCp = emoji.codePointAt(0)
        val firstLen = Character.charCount(firstCp)
        var restStart = firstLen
        if (restStart < emoji.length && emoji[restStart] == '\uFE0F') {
            restStart++
        }
        // Replace any existing Fitzpatrick modifier right after the base
        if (restStart < emoji.length) {
            val nextCp = emoji.codePointAt(restStart)
            if (nextCp in 0x1F3FB..0x1F3FF) {
                restStart += Character.charCount(nextCp)
            }
        }
        return buildString(emoji.length + toneModifier.length) {
            append(emoji, 0, firstLen)
            append(toneModifier)
            if (restStart < emoji.length) {
                append(emoji, restStart, emoji.length)
            }
        }
    }

    fun skinToneVariants(emoji: String): List<String> {
        if (!supportsSkinTone(emoji)) return listOf(emoji)
        return skinToneModifiers.map { mod ->
            if (mod.isEmpty()) emoji else applySkinTone(emoji, mod)
        }
    }

    /** Curated dual skin-tone variants for multi-person emojis like 🤝, 👭, 👫, 👬, 💑, 💏. */
    fun dualSkinToneVariants(emoji: String): List<String> {
        if (!supportsDualSkinTone(emoji)) return emptyList()
        val tones = listOf("\uD83C\uDFFB", "\uD83C\uDFFC", "\uD83C\uDFFD", "\uD83C\uDFFE", "\uD83C\uDFFF")
        return when (stripEmojiModifiers(emoji)) {
            "🤝" -> listOf(
                "\uD83E\uDEF1${tones[0]}\u200D\uD83E\uDEF2${tones[2]}",
                "\uD83E\uDEF1${tones[1]}\u200D\uD83E\uDEF2${tones[3]}",
                "\uD83E\uDEF1${tones[0]}\u200D\uD83E\uDEF2${tones[4]}",
                "\uD83E\uDEF1${tones[2]}\u200D\uD83E\uDEF2${tones[4]}"
            )
            "👭" -> listOf(
                "👩${tones[0]}\u200D🤝\u200D👩${tones[2]}",
                "👩${tones[1]}\u200D🤝\u200D👩${tones[3]}",
                "👩${tones[0]}\u200D🤝\u200D👩${tones[4]}"
            )
            "👫" -> listOf(
                "👩${tones[0]}\u200D🤝\u200D👨${tones[2]}",
                "👩${tones[1]}\u200D🤝\u200D👨${tones[3]}",
                "👩${tones[2]}\u200D🤝\u200D👨${tones[0]}"
            )
            "👬" -> listOf(
                "👨${tones[0]}\u200D🤝\u200D👨${tones[2]}",
                "👨${tones[1]}\u200D🤝\u200D👨${tones[3]}",
                "👨${tones[0]}\u200D🤝\u200D👨${tones[4]}"
            )
            "🧑‍🤝‍🧑" -> listOf(
                "🧑${tones[0]}\u200D🤝\u200D🧑${tones[2]}",
                "🧑${tones[1]}\u200D🤝\u200D🧑${tones[3]}",
                "🧑${tones[0]}\u200D🤝\u200D🧑${tones[4]}"
            )
            "💑" -> listOf(
                "🧑${tones[0]}\u200D❤️\u200D🧑${tones[2]}",
                "🧑${tones[1]}\u200D❤️\u200D🧑${tones[3]}",
                "👩${tones[0]}\u200D❤️\u200D👨${tones[2]}"
            )
            "💏" -> listOf(
                "🧑${tones[0]}\u200D❤️\u200D💋\u200D🧑${tones[2]}",
                "🧑${tones[1]}\u200D❤️\u200D💋\u200D🧑${tones[3]}",
                "👩${tones[0]}\u200D❤️\u200D💋\u200D👨${tones[2]}"
            )
            else -> emptyList()
        }
    }

    val quickSearchChips: List<Pair<String, String>> = listOf(
        "Cười xỉu" to "cuoi",
        "Thả tim" to "tim",
        "Yêu lắm" to "yeu",
        "Buồn khóc" to "khoc",
        "Mèo con" to "meo",
        "Trà sữa" to "tra sua",
        "Cà phê" to "ca phe",
        "Cháy phố" to "lua",
        "Ngầu" to "ngau",
        "Tiệc mừng" to "tiec",
        "Ngủ ngon" to "ngu",
        "Hoa lá" to "hoa",
        "Sao sáng" to "sao",
        "Bio nơ" to "bio",
        "Deadline" to "deadline",
        "Cảm ơn" to "cam on"
    )

    private val trendingEmojiPool: List<String> = listOf(
        "😭", "😂", "🥹", "🥰", "🫶", "🔥", "✨", "💀", "🤡", "🫠", "🫡", "💅", "👀", "🥺", "❤️‍🔥", "🩷",
        "🩵", "🤍", "🎀", "🧸", "🧋", "☕", "🍜", "🐱", "🐶", "🐣", "🦋", "🌸", "🌙", "⭐", "🎉", "🥳",
        "💯", "🤝", "🙏", "👍", "😎", "🤩", "🤯", "😱", "😤", "😴", "🤤", "😋", "🫣", "🤭", "🤫", "🤔",
        "🙂‍↔️", "🙂‍↕️", "🐦‍🔥", "🍋‍🟩", "🍄‍🟫", "⛓️‍💥", "🫩", "🫆", "🪾", "🫜", "🪉", "🪏", "🫟", "🪩", "🫧", "🪷"
    )

    fun trendingEmojis(shuffleSeed: Int = 0, limit: Int = 32): List<String> {
        val seed = (ExpressionAssetStore.daySeed() + shuffleSeed * 17) and 0x7FFFFFFF
        val n = trendingEmojiPool.size
        val out = ArrayList<String>(limit.coerceAtMost(n))
        var idx = seed % n
        val step = 5
        val seen = HashSet<String>(limit * 2)
        var tries = 0
        while (out.size < limit && tries < n * 2) {
            tries++
            val e = trendingEmojiPool[idx]
            if (seen.add(e)) out.add(e)
            idx = (idx + step) % n
        }
        return out
    }

    private fun parseEmojiBlock(raw: String, defaultKeywords: String): List<EmojiEntry> {
        return raw.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .distinct()
            .map { sym ->
                val kw = KEYWORD_MAP[sym]?.let { "$it $defaultKeywords" } ?: defaultKeywords
                EmojiEntry(sym, kw)
            }
    }

    private val KEYWORD_MAP: Map<String, String> = mapOf(
        "😀" to "vui cuoi smile happy", "😃" to "vui cuoi grin", "😄" to "vui cuoi happy",
        "😁" to "vui cuoi haha", "😆" to "cuoi haha", "😅" to "ngai cuoi sweat",
        "🤣" to "cuoi lan haha rofl lol", "😂" to "cuoi khoc haha lol", "🙂" to "mim cuoi ok",
        "🙃" to "nguoc troll", "😉" to "nhay mat wink", "😊" to "vui hihi hien happy",
        "😇" to "thien than angel", "🥰" to "yeu thuong tim love", "😍" to "yeu me tim love",
        "🤩" to "sao tuyet star", "😘" to "hon tim kiss love", "😗" to "hon kiss",
        "😚" to "hon ngai kiss", "😙" to "hon kiss", "🥲" to "cam dong cuoi buon",
        "😋" to "ngon an yum", "😛" to "le luoi", "😜" to "nhay mat troll",
        "🤪" to "nhay nhot vui", "😝" to "le luoi", "🤑" to "tien giau money",
        "🤗" to "om hug", "🤭" to "che mieng hihi", "🤫" to "suyt im lang",
        "🤔" to "nghi suy nghi think", "🫡" to "chao tuan lenh salute", "🤐" to "im mieng",
        "🤨" to "nghi ngo", "😐" to "binh thuong", "😑" to "bo tay chan",
        "😶" to "im lang", "😏" to "deu nhay", "😒" to "chan khinh",
        "🙄" to "bo tay tro mat", "😬" to "ngai ngung", "😌" to "nhe nhom",
        "😔" to "buon sad", "😪" to "buon ngu sleep", "🤤" to "them ngon",
        "😴" to "ngu ngon sleep zzz", "😷" to "khau trang om", "🤒" to "sot om",
        "🤕" to "dau benh", "🤢" to "buon non", "🤮" to "non",
        "🤧" to "hat xi cam", "🥵" to "nong hot", "🥶" to "lanh cold",
        "🥴" to "say chong mat", "😵" to "chong mat", "🤯" to "no nao soc wow",
        "🤠" to "cao boi", "🥳" to "tiec chuc mung party", "🥸" to "hoa trang",
        "😎" to "ngau kinh cool", "🤓" to "mot sach", "🧐" to "soi xet",
        "😕" to "bo roi", "😟" to "lo lang", "🙁" to "buon sad",
        "😮" to "ngac nhien o", "😯" to "bat ngo", "😲" to "soc wow",
        "😳" to "do mat ngai", "🥺" to "nan ni thuong please", "🥹" to "cam dong",
        "😦" to "lo", "😧" to "so", "😨" to "so hai", "😰" to "lo lang",
        "😥" to "buon", "😢" to "buon khoc sad cry", "😭" to "khoc to buon cry",
        "😱" to "hoang hot soc", "😖" to "kho chiu", "😣" to "co gang",
        "😞" to "that vong buon", "😓" to "met", "😩" to "met moi",
        "😫" to "met qua", "🥱" to "ngap buon ngu", "😤" to "gian buc tuc",
        "😡" to "gian du angry", "😠" to "gian angry", "🤬" to "tuc gian",
        "😈" to "quy tinh nghich", "👿" to "quy gian", "💀" to "dau lau chet",
        "💩" to "cuc", "🤡" to "he clown", "👻" to "ma ghost", "👽" to "nguoi ngoai hanh tinh",
        "🤖" to "robot ai", "🫶" to "tim yeu love", "❤️" to "tim yeu love heart",
        "🧡" to "tim cam love", "💛" to "tim vang love", "💚" to "tim xanh love",
        "💙" to "tim xanh love", "💜" to "tim tim love", "🖤" to "tim den",
        "🤍" to "tim trang", "🩷" to "tim hong", "💔" to "tan vo buon",
        "💕" to "tim yeu love", "💞" to "tim yeu", "💓" to "tim dap",
        "💗" to "tim hong", "💖" to "tim lap lanh", "💘" to "tim mui ten",
        "🔥" to "lua chay dinh ngau fire hot", "✨" to "lap lanh sao dep sparkle",
        "💯" to "100 diem chuan", "👍" to "like ok duoc tot", "👎" to "khong thich",
        "👏" to "vo tay chuc mung", "🙌" to "hoan ho vui", "🙏" to "cam on xin chao thanks",
        "🤝" to "bat tay hop tac", "👌" to "ok duoc chuan", "✌️" to "hoa binh hi",
        "👋" to "chao bye hello", "💪" to "manh me co len",
        "🐶" to "cho cun dog", "🐱" to "meo cat", "🐰" to "tho bunny", "🦊" to "cao",
        "🐻" to "gau bear", "🐼" to "gau truc panda", "🐯" to "ho tiger", "🦁" to "su tu",
        "🐸" to "ech frog", "🐵" to "khi", "🐔" to "ga", "🦆" to "vit", "🦋" to "buom",
        "🌸" to "hoa anh dao dep flower", "🌹" to "hoa hong rose", "🌻" to "hoa huong duong",
        "🪷" to "hoa sen viet nam lotus", "🌺" to "hoa", "🍀" to "co bon la may man",
        "☀️" to "nang mat troi sang sun", "🌙" to "mat trang dem toi moon",
        "🌧️" to "mua rain", "⛈️" to "bao sam", "🌈" to "cau vong rainbow", "❄️" to "tuyet lanh",
        "🍜" to "pho bun mi an food", "🍚" to "com an rice", "🥖" to "banh mi an",
        "☕" to "ca phe cafe coffee", "🧋" to "tra sua boba", "🍵" to "tra xanh tea",
        "🍺" to "bia beer", "🍻" to "nhau bia", "🎂" to "banh sinh nhat tiec",
        "🍰" to "banh ngot", "🍕" to "pizza an", "🍔" to "burger an", "🍟" to "khoai tay",
        "🍉" to "dua hau", "🍓" to "dau tay", "🥭" to "xoai", "🍌" to "chuoi",
        "🎉" to "tiec chuc mung party", "🎊" to "chuc mung tiec", "🎁" to "qua tang gift",
        "🎈" to "bong bay tiec", "🎵" to "nhac music", "🥁" to "trống danh trong drum nhac", "🎸" to "đàn guitar nhac",
        "🎹" to "piano đàn nhac", "🎤" to "micro hát nhac", "🎧" to "tai nghe nhac", "🎮" to "game choi",
        "⚽" to "bong da football", "🏆" to "cup vo dich", "🚗" to "o to xe car",
        "🛵" to "xe may", "✈️" to "may bay du lich", "🚀" to "ten lua nhanh rocket",
        "📱" to "dien thoai phone", "💻" to "may tinh laptop", "📷" to "anh camera",
        "💡" to "y tuong den", "💰" to "tien giau money", "💸" to "tien bay",
        "⏰" to "dong ho gio", "📅" to "lich ngay", "📌" to "ghim pin", "💎" to "kim cương diamond",
        "👑" to "vương miện crown", "🧧" to "lì xì tet", "🎆" to "pháo hoa firework",
        "✅" to "dung chuan ok check", "❌" to "sai xoa", "⚡" to "nhanh set flash",
        "⭐" to "sao star", "🇻🇳" to "viet nam vn co flag", "🇺🇸" to "my us en flag",
        "🇰🇷" to "han quoc kr flag", "🇯🇵" to "nhat ban jp flag", "🇨🇳" to "trung quoc cn flag",
        "🇫🇷" to "phap fr flag", "🇩🇪" to "duc de flag", "🇪🇸" to "tay ban nha es flag",
        "🇹🇭" to "thai lan th flag", "🇬🇧" to "anh uk flag"
    )

    val categories: List<EmojiCategory>
        get() = ExpressionAssetStore.emojiSnapshot?.categories?.ifEmpty { fallbackCategories } ?: fallbackCategories

    private val fallbackCategories: List<EmojiCategory> by lazy {
        listOf(
            EmojiCategory(
                id = "smileys",
                title = "Biểu cảm",
                icon = "😀",
                items = parseEmojiBlock(
                    """
                    😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 🫠 😉 😊 😇 🥰 😍 🤩 😘 😗 ☺️ 😚 😙 🥲
                    😋 😛 😜 🤪 😝 🤑 🤗 🤭 🫢 🫣 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😏 😒 🙄 😬 😮‍💨
                    🤥 🫨 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 😵‍💫 🤯 🤠 🥳 🥸 😎 🤓
                    🧐 😕 🫤 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 🥹 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓
                    😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👹 👺 👻 👽 👾 🤖 😺 😸 😹 😻 😼
                    😽 🙀 😿 😾 🙈 🙉 🙊 💋 💌 💘 💝 💖 💗 💓 💞 💕 💟 ❣️ 💔 ❤️‍🔥 ❤️‍🩹 ❤️ 🩷 🧡
                    💛 💚 💙 🩵 💜 🤎 🖤 🩶 🤍 💯 💢 💥 💫 💦 💨 🕳️ 💬 👁️‍🗨️ 🗨️ 🗯️ 💭 💤
                    """,
                    "bieu cam mat cuoi vui buon"
                )
            ),
            EmojiCategory(
                id = "people",
                title = "Con người",
                icon = "👋",
                items = parseEmojiBlock(
                    """
                    👋 🤚 🖐️ ✋ 🖖 🫱 🫲 🫳 🫴 🫷 🫸 👌 🤌 🤏 ✌️ 🤞 🫰 🤟 🤘 🤙 👈 👉 👆 🖕
                    👇 ☝️ 🫵 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 🫶 👐 🤲 🤝 🙏 ✍️ 💅 🤳 💪 🦾 🦿 🦵 🦶
                    👂 🦻 👃 🧠 🫀 🫁 🦷 🦴 👀 👁️ 👅 👄 🫦 👶 🧒 👦 👧 🧑 👱 👨 🧔 👩 🧓 👴
                    👵 🙍 🙎 🙅 🙆 💁 🙋 🧏 🙇 🤦 🤷 👮 🕵️ 💂 🥷 👷 🫅 🤴 👸 👳 👲 🧕 🤵 👰
                    🤰 🫃 🫄 🤱 👼 🎅 🤶 🦸 🦹 🧙 🧚 🧛 🧜 🧝 🧞 🧟 🧌 💆 💇 🚶 🧍 🧎 🏃 💃
                    🕺 🕴️ 👯 🧖 🧗 🤺 🏇 ⛷️ 🏂 🏌️ 🏄 🚣 🏊 ⛹️ 🏋️ 🚴 🚵 🤸 🤼 🤽 🤾 🤹 🧘 🛀
                    🛌 👭 👫 👬 💏 💑 🗣️ 👤 👥 🫂 👪 👣
                    """,
                    "tay nguoi chao like ok"
                )
            ),
            EmojiCategory(
                id = "animals",
                title = "Thiên nhiên",
                icon = "🐱",
                items = parseEmojiBlock(
                    """
                    🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐻‍❄️ 🐨 🐯 🦁 🐮 🐷 🐽 🐸 🐵 🐔 🐧 🐦 🐤 🐣 🐥 🦆
                    🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🪱 🐛 🦋 🐌 🐞 🐜 🪰 🪲 🪳 🦟 🦗 🕷️ 🕸️ 🦂 🐢 🐍
                    🦎 🦖 🦕 🐙 🦑 🦐 🦞 🦀 🪸 🪼 🐡 🐠 🐟 🐬 🐳 🐋 🦈 🐊 🐅 🐆 🦓 🫏 🦍 🦧
                    🦣 🐘 🦛 🦏 🐪 🐫 🦒 🦘 🦬 🐃 🐂 🐄 🐎 🐖 🐏 🐑 🦙 🐐 🦌 🐕 🐩 🦮 🐈 🐓
                    🦃 🦤 🦚 🦜 🦢 🦩 🕊️ 🐇 🦝 🦨 🦡 🦫 🦦 🦥 🐁 🐀 🐿️ 🦔 🐾 🐉 🐲 🌵 🎄 🌲
                    🌳 🌴 🪹 🪺 🪵 🌱 🌿 ☘️ 🍀 🎍 🪴 🎋 🍃 🍂 🍁 🍄 🐚 🪨 🌾 💐 🌷 🌹 🥀 🌺 🌸
                    🌼 🌻 🪷 🌞 🌝 🌛 🌜 🌚 🌕 🌖 🌗 🌘 🌑 🌒 🌓 🌔 🌙 🌎 🌍 🌏 🪐 💫 ⭐ 🌟 ✨
                    ⚡ ☄️ 💥 🔥 🌪️ 🌈 ☀️ 🌤️ ⛅ 🌥️ ☁️ 🌦️ 🌧️ ⛈️ 🌩️ 🌨️ ❄️ ☃️ ⛄ 🌬️ 💨 💧 💦 🫧 ☔ ☂️ 🌊 🌫️
                    """,
                    "dong vat thu hoa cay troi thien nhien"
                )
            ),
            EmojiCategory(
                id = "food",
                title = "Ẩm thực",
                icon = "🍜",
                items = parseEmojiBlock(
                    """
                    🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍈 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🍆 🥑 🥦 🥬 🥒 🌶️
                    🫑 🌽 🥕 🫒 🧄 🧅 🥔 🍠 🫚 🥐 🥯 🍞 🥖 🥨 🧀 🥚 🍳 🧈 🥞 🧇 🥓 🥩 🍗 🍖
                    🦴 🌭 🍔 🍟 🍕 🫓 🥪 🥙 🧆 🌮 🌯 🫔 🥗 🥘 🫕 🥫 🍝 🍜 🍲 🍛 🍣 🍱 🥟 🦪
                    🍤 🍙 🍚 🍘 🍥 🥠 🥮 🍢 🍡 🍧 🍨 🍦 🥧 🧁 🍰 🎂 🍮 🍭 🍬 🍫 🍿 🍩 🍪 🌰
                    🥜 🫘 🍯 🥛 🍼 🫖 ☕ 🍵 🧃 🥤 🧋 🫙 🍶 🍺 🍻 🥂 🍷 🫗 🥃 🍸 🍹 🧉 🍾 🧊
                    🥄 🍴 🍽️ 🥣 🥡 🥢 🧂
                    """,
                    "an uong mon ngon do an cafe tra sua pho"
                )
            ),
            EmojiCategory(
                id = "travel",
                title = "Du lịch",
                icon = "✈️",
                items = parseEmojiBlock(
                    """
                    🚗 🚕 🚙 🚌 🚎 🏎️ 🚓 🚑 🚒 🚐 🛻 🚚 🚛 🚜 🦯 🦽 🦼 🛴 🚲 🛵 🏍️ 🛺 🚨 🚔
                    🚍 🚘 🚖 🛞 🚡 🚠 🚟 🚃 🚋 🚞 🚝 🚄 🚅 🚈 🚂 🚆 🚇 🚊 🚉 ✈️ 🛫 🛬 🛩️ 💺
                    🛰️ 🚀 🛸 🚁 🛶 ⛵ 🚤 🛥️ 🛳️ ⛴️ 🚢 ⚓ 🛟 ⛽ 🚧 🚦 🚥 🚏 🗺️ 🗿 🗽 🗼 🏰 🏯
                    🏟️ 🎡 🎢 🎠 ⛲ ⛱️ 🏖️ 🏝️ 🏜️ 🌋 ⛰️ 🏔️ 🗻 🏕️ ⛺ 🛖 🏠 🏡 🏘️ 🏚️ 🏗️ 🏭 🏢 🏬
                    🏣 🏤 🏥 🏦 🏨 🏪 🏫 🏩 💒 🏛️ ⛪ 🕌 🕍 🛕 🕋 ⛩️ 🛤️ 🛣️ 🗾 🎑 🏞️ 🌅 🌄 🌠
                    🎇 🎆 🌇 🌆 🏙️ 🌃 🌌 🌉 🌁
                    """,
                    "xe du lich nha thanh pho may bay"
                )
            ),
            EmojiCategory(
                id = "activities",
                title = "Hoạt động",
                icon = "🎉",
                items = parseEmojiBlock(
                    """
                    ⚽ 🏀 🏈 ⚾ 🥎 🎾 🏐 🏉 🥏 🎱 🪀 🏓 🏸 🏒 🏑 🥍 🏏 🪃 🥅 ⛳ 🪁 🏹 🎣 🤿
                    🥊 🥋 🎽 🛹 🛼 🛷 ⛸️ 🥌 🎿 ⛷️ 🏂 🪂 🏋️ 🤼 🤸 ⛹️ 🤺 🤾 🏌️ 🏇 🧘 🏄 🏊 🤽
                    🚣 🧗 🚵 🚴 🏆 🥇 🥈 🥉 🏅 🎖️ 🏵️ 🎗️ 🎫 🎟️ 🎪 🤹 🎭 🩰 🎨 🎬 🎤 🎧 🎼 🎹
                    🥁 🪘 🎷 🎺 🪗 🎸 🪕 🎻 🪈 🎲 ♟️ 🎯 🎳 🎮 🎰 🧩 🎀 🎁 🎂 🎃 🎄 🎅 🎆 🎇
                    🧨 ✨ 🎈 🎉 🎊 🎋 🎍 🎎 🎏 🎐 🎑 🧧 🪄 🪅 🪩 🪅
                    """,
                    "the thao choi game tiec chuc mung nhac"
                )
            ),
            EmojiCategory(
                id = "objects",
                title = "Đồ vật",
                icon = "💡",
                items = parseEmojiBlock(
                    """
                    ⌚ 📱 📲 💻 ⌨️ 🖥️ 🖨️ 🖱️ 🖲️ 🕹️ 🗜️ 💽 💾 💿 📀 📼 📷 📸 📹 🎥 📽️ 🎞️ 📞 ☎️
                    📟 📠 📺 📻 🎙️ 🎚️ 🎛️ 🧭 ⏱️ ⏲️ ⏰ 🕰️ ⌛ ⏳ 📡 🔋 🪫 🔌 💡 🔦 🕯️ 🪔 🧯 🛢️
                    💸 💵 💴 💶 💷 🪙 💰 💳 💎 ⚖️ 🪜 🧰 🪛 Wrench 🔧 🔨 ⚒️ 🛠️ ⛏️ 🪚 🔩 ⚙️ 🪤
                    🧱 ⛓️ 🧲 🔫 💣 🧨 🪓 🔪 🗡️ ⚔️ 🛡️ 🚬 ⚰️ 🪦 ⚱️ 🏺 🔮 📿 🧿 🪬 💈 ⚗️ 🔭 🔬
                    🕳️ 🩹 🩺 🩻 🩼 💊 💉 🩸 🧬 🦠 🧫 🧪 🌡️ 🧹 🪠 🧺 🧻 🚽 🚰 🚿 🛁 🛀 🧼 🫧
                    🪥 🪒 🧽 🪣 🧴 🛎️ 🔑 🗝️ 🚪 🪑 🛋️ 🛏️ 🛌 🧸 🪆 🖼️ 🪞 🪟 🛍️ 🛒 🎁 🎈 🎏 🎀
                    📩 📨 📧 💌 📥 📤 📦 🏷️ 🪧 📪 📫 📬 📭 📮 📯 📜 📃 📄 📑 🧾 📊 📈 📉 🗒️
                    🗓️ 📆 📅 🗑️ 📇 🗃️ 🗳️ 🗄️ 📋 📁 📂 🗂️ 🗞️ 📰 📓 📔 📒 📕 📗 📘 📙 📚 📖 🔖
                    🧷 🔗 📎 🖇️ 📐 📏 🧮 📌 📍 ✂️ 🖊️ 🖋️ ✒️ 🖌️ 🖍️ 📝 ✏️ 🔍 🔎 🔏 🔐 🔒 🔓
                    """.replace("Wrench ", ""),
                    "do vat cong viec dien thoai may tinh tien"
                )
            ),
            EmojiCategory(
                id = "symbols",
                title = "Biểu tượng",
                icon = "✨",
                items = parseEmojiBlock(
                    """
                    ❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ☮️ ✝️ ☪️ 🕉️ ☸️
                    ✡️ 🔯 🕎 ☯️ ☦️ 🛐 ⛎ ♈ ♉ ♊ ♋ ♌ ♍ ♎ ♏ ♐ ♑ ♒ ♓ 🆔 ⚛️ 🉑 ☢️ ☣️ 📴 📳 🈶
                    🈚 🈸 🈺 🈷️ ✴️ 🆚 💮 🉐 ㊙️ ㊗️ 🈴 🈵 🈹 🈲 🅰️ 🅱️ 🆎 🆑 🅾️ 🆘 ❌ ⭕ 🛑 ⛔ 📛
                    🚫 💯 💢 ♨️ 🚷 🚯 🚳 🚱 🔞 📵 🚭 ❗ ❕ ❓ ❔ ‼️ ⁉️ 🔅 🔆 〽️ ⚠️ 🚸 🔱 ⚜️ 🔰
                    ♻️ ✅ 🈯 💹 ❇️ ✳️ ❎ 🌐 💠 Ⓜ️ 🌀 💤 🏧 🚾 ♿ 🅿️ 🛗 🈳 🈂️ 🛂 🛃 🛄 🛅 🚹 🚺
                    🚼 ⚧️ 🚻 🚮 🎦 📶 🈁 🔣 ℹ️ 🔤 🔡 🔠 🆖 🆗 🆙 🆒 🆕 🆓 0️⃣ 1️⃣ 2️⃣ 3️⃣ 4️⃣ 5️⃣
                    6️⃣ 7️⃣ 8️⃣ 9️⃣ 🔟 🔢 #️⃣ *️⃣ ⏏️ ▶️ ⏸️ ⏯️ ⏹️ ⏺️ ⏭️ ⏮️ ⏩ ⏪ ⏫ ⏬ ◀️ 🔼 🔽 ➡️
                    ⬅️ ⬆️ ⬇️ ↗️ ↘️ ↙️ ↖️ ↕️ ↔️ ↪️ ↩️ ⤴️ ⤵️ 🔀 🔁 🔂 🔄 🔃 🎵 🎶 ➕ ➖ ➗ ✖️ ♾️
                    💲 💱 ™️ ©️ ®️ 〰️ ➰ ➿ 🔚 🔙 🔛 🔝 🔜 ✔️ ☑️ 🔘 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🟤
                    🔺 🔻 🔸 🔹 🔶 🔷 🔳 🔲 ▪️ ▫️ ◾ ◽ ◼️ ◻️ 🟥 🟧 🟨 🟩 🟦 🟪 ⬛ ⬜ 🟫 🔈 🔇
                    🔉 🔊 🔔 🔕 📣 📢 👁️‍🗨️ 💬 💭 🗯️ ♠️ ♣️ ♥️ ♦️ 🃏 🎴 🀄 🕐 🕑 🕒 🕓 🕔 🕕 🕖 🕗
                    """,
                    "ky hieu mui ten so dung sai bieu tuong"
                )
            ),
            EmojiCategory(
                id = "flags",
                title = "Quốc kỳ",
                icon = "🇻🇳",
                items = parseEmojiBlock(
                    """
                    🏁 🚩 🎌 🏴 🏳️ 🏳️‍🌈 🏳️‍⚧️ 🏴‍☠️ 🇻🇳 🇺🇸 🇬🇧 🇰🇷 🇯🇵 🇨🇳 🇹🇼 🇭🇰 🇸🇬 🇹🇭 🇱🇦 🇰🇭 🇲🇾 🇮🇩 🇵🇭 🇲🇲
                    🇧🇳 🇮🇳 🇦🇺 🇳🇿 🇨🇦 🇫🇷 🇩🇪 🇪🇸 🇮🇹 🇵🇹 🇳🇱 🇧🇪 🇨🇭 🇦🇹 🇸🇪 🇳🇴 🇩🇰 🇫🇮 🇵🇱 🇨🇿 🇷🇺 🇺🇦 🇹🇷 🇬🇷
                    🇧🇷 🇦🇷 🇲🇽 🇨🇴 🇨🇱 🇵🇪 🇿🇦 🇪🇬 🇲🇦 🇳🇬 🇰🇪 🇸🇦 🇦🇪 🇶🇦 🇮🇱 🇮🇷 🇵🇰 🇧🇩 🇱🇰 🇳🇵 🇰🇿 🇺🇿 🇲🇳
                    """,
                    "co quoc ky nuoc flag viet nam"
                )
            )
        )
    }

    val stickerTemplates: List<StickerTemplate> = listOf(
        // Việt Chat hằng ngày
        StickerTemplate("vn_okela", "Việt Chat", "👌", "Okela nha", 0xFF0E7490, 0xFF2563EB),
        StickerTemplate("vn_dinh", "Việt Chat", "🔥", "Đỉnh của chóp", 0xFFEA580C, 0xFFDC2626),
        StickerTemplate("vn_camon", "Việt Chat", "🙏", "Cảm ơn nhiều", 0xFF059669, 0xFF0D9488),
        StickerTemplate("vn_yeu", "Việt Chat", "🥰", "Yêu lắm luôn", 0xFFDB2777, 0xFFF43F5E),
        StickerTemplate("vn_chut", "Việt Chat", "⏳", "Chờ chút xíu", 0xFF4F46E5, 0xFF7C3AED),
        StickerTemplate("vn_ngungon", "Việt Chat", "🌙", "Ngủ ngon nhé", 0xFF1E3A8A, 0xFF312E81),
        StickerTemplate("vn_cafe", "Việt Chat", "☕", "Đi cà phê không", 0xFF78350F, 0xFFB45309),
        StickerTemplate("vn_trasua", "Việt Chat", "🧋", "Trà sữa thôi", 0xFFD97706, 0xFFEA580C),
        StickerTemplate("vn_chao", "Việt Chat", "👋", "Chào buổi sáng", 0xFF0284C7, 0xFF38BDF8),
        StickerTemplate("vn_ve", "Việt Chat", "🏠", "Đang về nhà", 0xFF16A34A, 0xFF22C55E),
        StickerTemplate("vn_an", "Việt Chat", "🍜", "Ăn cơm chưa", 0xFFEA580C, 0xFFF97316),
        StickerTemplate("vn_nho", "Việt Chat", "💭", "Nhớ bạn quá", 0xFF9333EA, 0xFFC084FC),
        // Gen Z & Mạng xã hội
        StickerTemplate("gz_hetnc", "Gen Z", "💯", "Hết nước chấm", 0xFF0284C7, 0xFF06B6D4),
        StickerTemplate("gz_hong", "Gen Z", "👀", "Chấm hóng", 0xFF7C3AED, 0xFFA855F7),
        StickerTemplate("gz_botay", "Gen Z", "🤦", "Bó tay luôn", 0xFF475569, 0xFF334155),
        StickerTemplate("gz_toilien", "Gen Z", "🛵", "Đang tới liền", 0xFF16A34A, 0xFF15803D),
        StickerTemplate("gz_chucmung", "Gen Z", "🎉", "Chúc mừng nhé", 0xFFCA8A04, 0xFFEA580C),
        StickerTemplate("gz_haha", "Gen Z", "🤣", "Cười xỉu luôn", 0xFFE11D48, 0xFFF97316),
        StickerTemplate("gz_xinloi", "Gen Z", "🥺", "Xin lỗi nha", 0xFF6366F1, 0xFF3B82F6),
        StickerTemplate("gz_xinchao", "Gen Z", "👋", "Xin chào nè", 0xFF0D9488, 0xFF10B981),
        StickerTemplate("gz_ulatroi", "Gen Z", "😱", "U là trời", 0xFFDC2626, 0xFFF97316),
        StickerTemplate("gz_keoli", "Gen Z", "💅", "Keo lì quá trời", 0xFFDB2777, 0xFFA855F7),
        StickerTemplate("gz_maidinh", "Gen Z", "👑", "Mãi đỉnh luôn", 0xFFD97706, 0xFFF59E0B),
        StickerTemplate("gz_etoes", "Gen Z", "🆘", "Ét ô ét cứu tui", 0xFFDC2626, 0xFFEF4444),
        StickerTemplate("gz_tenten", "Gen Z", "🤡", "Tẻn tẻn rồi", 0xFF7C3AED, 0xFFEC4899),
        StickerTemplate("gz_ode", "Gen Z", "🫠", "Ô dề quá nha", 0xFF0891B2, 0xFF06B6D4),
        StickerTemplate("gz_chualanh", "Gen Z", "🌿", "Đi chữa lành", 0xFF059669, 0xFF34D399),
        StickerTemplate("gz_xanhchin", "Gen Z", "🤝", "Xanh chín luôn", 0xFF2563EB, 0xFF3B82F6),
        StickerTemplate("gz_baton", "Gen Z", "😵‍💫", "Bất ổn quá", 0xFF4F46E5, 0xFF6366F1),
        StickerTemplate("gz_flex", "Gen Z", "😎", "Flex nhẹ cái", 0xFF0F172A, 0xFF334155),
        StickerTemplate("gz_hetcuu", "Gen Z", "💀", "Ca này hết cứu", 0xFF334155, 0xFF64748B),
        StickerTemplate("gz_khoc", "Gen Z", "😭", "Khóc dòng sông", 0xFF0284C7, 0xFF38BDF8),
        // Thả thính & Cặp đôi
        StickerTemplate("tt_iu", "Thả thính", "❤️", "Thương bạn nhất", 0xFFE11D48, 0xFFF43F5E),
        StickerTemplate("tt_tim", "Thả thính", "🫶", "Gửi ngàn trái tim", 0xFFDB2777, 0xFFEC4899),
        StickerTemplate("tt_hon", "Thả thính", "😘", "Hôn cái nè", 0xFFBE185D, 0xFFF43F5E),
        StickerTemplate("tt_xinh", "Thả thính", "🌸", "Xinh xỉu luôn", 0xFFEC4899, 0xFFF472B6),
        StickerTemplate("tt_om", "Thả thính", "🤗", "Lại đây ôm cái", 0xFFD97706, 0xFFF59E0B),
        StickerTemplate("tt_ngu", "Thả thính", "🌟", "Mơ đẹp nha", 0xFF312E81, 0xFF4F46E5),
        StickerTemplate("tt_doi", "Thả thính", "🥺", "Đừng giận nữa", 0xFF6366F1, 0xFF818CF8),
        StickerTemplate("tt_hen", "Thả thính", "🎬", "Đi chơi nhé", 0xFF7C3AED, 0xFF9333EA),
        // Đi làm & Deadline
        StickerTemplate("dl_rosep", "Đi làm", "🫡", "Rõ thưa sếp", 0xFF1D4ED8, 0xFF3B82F6),
        StickerTemplate("dl_chay", "Đi làm", "🔥", "Đang chạy deadline", 0xFFDC2626, 0xFFEA580C),
        StickerTemplate("dl_luong", "Đi làm", "🤑", "Ting ting lương về", 0xFF15803D, 0xFF22C55E),
        StickerTemplate("dl_tan", "Đi làm", "🏃", "Tan làm thôi", 0xFF0284C7, 0xFF0EA5E9),
        StickerTemplate("dl_met", "Đi làm", "🫩", "Hết pin rồi", 0xFF475569, 0xFF64748B),
        StickerTemplate("dl_hop", "Đi làm", "💻", "Đang họp nha", 0xFF1E3A8A, 0xFF2563EB),
        StickerTemplate("dl_ck", "Đi làm", "💸", "Đã chuyển khoản", 0xFF059669, 0xFF10B981),
        StickerTemplate("dl_chot", "Đi làm", "✅", "Chốt đơn ngay", 0xFF16A34A, 0xFF22C55E),
        // Học hành & Thi cử
        StickerTemplate("hh_bai", "Học tập", "📚", "Đang làm bài", 0xFF4F46E5, 0xFF6366F1),
        StickerTemplate("hh_thi", "Học tập", "🍀", "Chúc thi tốt", 0xFF15803D, 0xFF22C55E),
        StickerTemplate("hh_muoi", "Học tập", "💯", "Mười điểm luôn", 0xFFCA8A04, 0xFFEAB308),
        StickerTemplate("hh_lu", "Học tập", "🤯", "Lú cái đầu rồi", 0xFF9333EA, 0xFFA855F7),
        // Ăn uống & Mèo chó & Game
        StickerTemplate("au_doi", "Ăn uống", "🤤", "Đói bụng quá", 0xFFEA580C, 0xFFF59E0B),
        StickerTemplate("au_pho", "Ăn uống", "🍲", "Làm tô phở không", 0xFFB45309, 0xFFD97706),
        StickerTemplate("au_mlem", "Ăn uống", "😋", "Ngon nhức nách", 0xFFDB2777, 0xFFF97316),
        StickerTemplate("au_khao", "Ăn uống", "🧋", "Khao trà sữa đi", 0xFF0891B2, 0xFF06B6D4),
        StickerTemplate("mc_meo", "Mèo chó", "🐱", "Meo meo nè", 0xFFEA580C, 0xFFF59E0B),
        StickerTemplate("mc_cho", "Mèo chó", "🐶", "Gâu gâu yêu", 0xFF0284C7, 0xFF38BDF8),
        StickerTemplate("mc_ngu", "Mèo chó", "😴", "Mèo đi ngủ", 0xFF1E293B, 0xFF475569),
        StickerTemplate("gm_ganh", "Game", "🎮", "Vào gánh team", 0xFF7C3AED, 0xFF2563EB),
        StickerTemplate("gm_gg", "Game", "🏆", "Thắng lớn rồi", 0xFFD97706, 0xFFEAB308),
        StickerTemplate("gm_len", "Game", "⚡", "Lên kèo thôi", 0xFF2563EB, 0xFF06B6D4),
        // Chúc lễ & Sinh nhật
        StickerTemplate("cl_hpbd", "Chúc mừng", "🎂", "Sinh nhật vui vẻ", 0xFFDB2777, 0xFFF43F5E),
        StickerTemplate("cl_tet", "Chúc mừng", "🧧", "Chúc mừng năm mới", 0xFFDC2626, 0xFFF59E0B),
        StickerTemplate("cl_tot", "Chúc mừng", "💐", "Mọi điều tốt lành", 0xFF059669, 0xFF10B981),
        StickerTemplate("cl_co", "Chúc mừng", "💪", "Cố lên bạn ơi", 0xFF2563EB, 0xFF0EA5E9),
        // Đời thường Việt Nam
        StickerTemplate("dt_cafe", "Đời thường", "☕", "Đi cà phê không", 0xFF78350F, 0xFFB45309),
        StickerTemplate("dt_ok", "Đời thường", "👌", "Chốt kèo luôn", 0xFF0F766E, 0xFF14B8A6),
        StickerTemplate("dt_cho", "Đời thường", "⏳", "Đợi mình chút nhé", 0xFF1D4ED8, 0xFF38BDF8),
        StickerTemplate("dt_ve", "Đời thường", "🛵", "Đang trên đường về", 0xFF047857, 0xFF10B981),
        StickerTemplate("dt_mua", "Đời thường", "🌧️", "Trời mưa to quá", 0xFF1E3A8A, 0xFF3B82F6),
        StickerTemplate("dt_camon", "Đời thường", "🙏", "Cảm ơn nhiều nhé", 0xFF6D28D9, 0xFF8B5CF6),
        StickerTemplate("dt_nang", "Đời thường", "☀️", "Nắng cháy da rồi", 0xFFD97706, 0xFFF59E0B),
        StickerTemplate("dt_ketxe", "Đời thường", "🚦", "Đang kẹt xe nha", 0xFFDC2626, 0xFFF97316),
        StickerTemplate("dt_nhanh", "Đời thường", "🚀", "Tới liền đây", 0xFF2563EB, 0xFF38BDF8),
        StickerTemplate("dt_xinvai", "Đời thường", "🙇", "Xin lỗi nhiều nha", 0xFF4F46E5, 0xFF818CF8),
        StickerTemplate("dt_ngungon", "Đời thường", "🌙", "Chúc ngủ ngon", 0xFF1E293B, 0xFF6366F1),
        StickerTemplate("gz_dinhnoc", "Gen Z", "🔥", "Đỉnh nóc kịch trần", 0xFFEA580C, 0xFFF97316),
        StickerTemplate("gz_cringe", "Gen Z", "😬", "Ngượng giùm luôn", 0xFF475569, 0xFF64748B),
        StickerTemplate("gz_slay", "Gen Z", "💅", "Quá keo lì luôn", 0xFFDB2777, 0xFFF472B6),
        StickerTemplate("gz_duoc", "Gen Z", "🫶", "Duyệt luôn nha", 0xFF059669, 0xFF34D399),
        StickerTemplate("gz_chill", "Gen Z", "🎧", "Bật mood chill", 0xFF0891B2, 0xFF38BDF8),
        StickerTemplate("gz_tamlinh", "Gen Z", "🔮", "Tâm linh không đùa", 0xFF7C3AED, 0xFFA855F7),
        StickerTemplate("dl_tangca", "Đi làm", "🌙", "Lại tăng ca rồi", 0xFF1E1B4B, 0xFF4338CA),
        StickerTemplate("dl_nghiphep", "Đi làm", "🏖️", "Xin nghỉ phép nha", 0xFF0284C7, 0xFF38BDF8),
        StickerTemplate("dl_gui", "Đi làm", "📩", "Đã gửi file rồi", 0xFF0F766E, 0xFF14B8A6),
        StickerTemplate("au_bunbo", "Ăn uống", "🍜", "Làm tô bún bò đi", 0xFFB91C1C, 0xFFEF4444),
        StickerTemplate("au_banhmi", "Ăn uống", "🥖", "Ổ bánh mì đầy đủ", 0xFFB45309, 0xFFF59E0B),
        StickerTemplate("au_lau", "Ăn uống", "🍲", "Tối nay đi ăn lẩu", 0xFFDC2626, 0xFFF97316)
    )

    val gifTemplates: List<GifReactionTemplate> = listOf(
        GifReactionTemplate("gif_haha", "😂", "✨", "Cười xỉu", "cuoi vui haha xu huong", 0xFFFEF3C7, 0xFFD97706, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_love", "❤️", "💖", "Yêu quá", "yeu tim love tha thinh", 0xFFFCE7F3, 0xFFDB2777, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_ok", "👍", "⭐", "Okela luôn", "ok duoc like chao cam on", 0xFFDCFCE7, 0xFF16A34A, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_fire", "🔥", "⚡", "Đỉnh của chóp", "lua dinh ngau fire xu huong", 0xFFFFEDD5, 0xFFEA580C, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_party", "🥳", "🎉", "Chúc mừng", "tiec chuc mung party", 0xFFEDE9FE, 0xFF7C3AED, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_cry", "😭", "💧", "Khóc dòng sông", "khoc buon cry", 0xFFE0F2FE, 0xFF0284C7, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_thanks", "🙏", "✨", "Cảm ơn nhé", "cam on thanks chao", 0xFFCCFBF1, 0xFF0D9488, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_hi", "👋", "💫", "Xin chào nè", "chao hello hi", 0xFFDBEAFE, 0xFF2563EB, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_sleep", "😴", "🌙", "Ngủ ngon nhé", "ngu dem sleep", 0xFF1E293B, 0xFF38BDF8, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_wow", "🤯", "💥", "U là trời", "soc wow bat ngo ca khia", 0xFFFAE8FF, 0xFFC026D3, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_hong", "👀", "☕", "Chấm hóng", "hong drama ca khia xu huong", 0xFFF3E8FF, 0xFF7C3AED, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_keoli", "💅", "✨", "Keo lì quá", "keo li ngau xu huong", 0xFFFCE7F3, 0xFFEC4899, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_deadline", "💻", "🔥", "Cứu deadline", "deadline di lam met", 0xFFFFEDD5, 0xFFDC2626, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_trasua", "🧋", "💖", "Trà sữa thôi", "tra sua an uong", 0xFFFEF3C7, 0xFFB45309, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_cat", "🐱", "❤️", "Meo meo yêu", "meo thu cung cat", 0xFFFEE2E2, 0xFFE11D48, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_game", "🎮", "⚡", "Vào gánh team", "game choi thang", 0xFFE0E7FF, 0xFF4F46E5, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_salute", "🫡", "⭐", "Rõ thưa sếp", "sep deadline ok", 0xFFDCFCE7, 0xFF15803D, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_luong", "🤑", "💸", "Lương về rồi", "tien luong deadline", 0xFFECFCCB, 0xFF16A34A, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_clown", "🤡", "✨", "Tẻn tẻn rồi", "he ca khia cuoi", 0xFFFDF2F8, 0xFFDB2777, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_hug", "🤗", "💕", "Ôm cái nào", "om tha thinh yeu", 0xFFFFF1F2, 0xFFF43F5E, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_tet", "🧧", "🎆", "Chúc mừng năm mới", "tet nam moi li xi chuc mung", 0xFFFEE2E2, 0xFFDC2626, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_cafe", "☕", "✨", "Đi cà phê nha", "ca phe sang chieu an uong", 0xFFFEF3C7, 0xFF78350F, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_pho", "🍜", "🔥", "Làm tô phở", "pho an uong doi bung", 0xFFFFEDD5, 0xFFC2410C, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_hetcuu", "💀", "💨", "Ca này hết cứu", "het cuu hai huoc ca khia", 0xFFE2E8F0, 0xFF334155, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_chotdon", "🛒", "✅", "Chốt đơn ngay", "chot don mua sam ok", 0xFFDCFCE7, 0xFF15803D, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_bantim", "🫶", "💖", "Bắn tim nè", "tim yeu thuong love", 0xFFFCE7F3, 0xFFEC4899, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_colen", "💪", "🔥", "Cố lên bạn ơi", "co len dong vien thi cu", 0xFFDBEAFE, 0xFF1D4ED8, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_thitot", "🍀", "💯", "Chúc thi tốt", "thi hoc tap chuc mung diem 10", 0xFFDCFCE7, 0xFF059669, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_mua", "🌧️", "☔", "Mưa to quá trời", "mua thoi tiet buon", 0xFFE0F2FE, 0xFF0369A1, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_nang", "☀️", "🥵", "Nắng chảy mỡ", "nang nong thoi tiet", 0xFFFEF9C3, 0xFFD97706, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_sorry", "🥺", "🙏", "Xin lỗi nha", "xin loi buon nan ni", 0xFFEDE9FE, 0xFF6D28D9, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_dog", "🐶", "💕", "Gâu gâu thương", "cho cun thu cung dog", 0xFFE0F2FE, 0xFF0284C7, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_chill", "🎧", "🎵", "Bật mood chill", "nhac chill thu gian", 0xFFE0E7FF, 0xFF4338CA, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_drum", "🥁", "🎉", "Trống hội lên", "trong chuc mung nhac", 0xFFFEF3C7, 0xFFEA580C, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_wait", "⏳", "✨", "Đợi chút nha", "doi cho chut chao", 0xFFF1F5F9, 0xFF475569, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_bye", "👋", "🌙", "Tạm biệt nhé", "tam biet bye chao ngu", 0xFFDBEAFE, 0xFF2563EB, GifAnimStyle.WAVE)
    )

    val emojiKitchenPartners: List<String> = listOf(
        "❤️", "🔥", "✨", "😂", "😎", "🎉", "🥺", "👑",
        "😭", "🥰", "🐱", "🐶", "👻", "💀", "🌸", "🌙",
        "⭐", "☕", "🧋", "😡", "🤯", "🤩", "😴", "🍀"
    )

    val kaomojiCategories: List<TextSymbolCategory> = listOf(
        TextSymbolCategory(
            id = "happy",
            title = "Vui vẻ",
            items = listOf(
                "(◕‿◕)", "(＾▽＾)", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "(づ｡◕‿‿◕｡)づ",
                "(*^▽^*)", "(｡♥‿♥｡)", "٩(◕‿◕｡)۶", "(o^▽^o)",
                "(⌒‿⌒)", "(≧◡≦)", "(´｡• ᵕ •｡`)", "(☆▽☆)"
            )
        ),
        TextSymbolCategory(
            id = "love",
            title = "Yêu thương",
            items = listOf(
                "(♥ω♥*)", "(´∀｀)♡", "(˘³˘)♥", "(つ✧ω✧)つ",
                "(っ˘з(˘⌣˘ )", "(♡°▽°♡)", "♡(ŐωŐ人)", "(●♡∀♡)"
            )
        ),
        TextSymbolCategory(
            id = "cute",
            title = "Dễ thương",
            items = listOf(
                "(・ω・)", "ʕ•ᴥ•ʔ", "(=^･ω･^=)", "(◕ᴥ◕)",
                "(｡･ω･｡)", "(≧ω≦)", "(づ￣ ³￣)づ", "＼(＾O＾)／"
            )
        ),
        TextSymbolCategory(
            id = "shrug",
            title = "Hài hước",
            items = listOf(
                "¯\\_(ツ)_/¯", "(╯°□°）╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)", "(¬_¬ )",
                "(ಥ﹏ಥ)", "(；一_一)", "(•_•)", "(☞ﾟヮﾟ)☞",
                "(⊙_⊙;)", "ಠ_ಠ", "(ノ_<。)", "(T_T)"
            )
        )
    )

    val specialSymbolCategories: List<TextSymbolCategory> = listOf(
        TextSymbolCategory(
            id = "arrows",
            title = "Mũi tên",
            items = listOf("→", "←", "↑", "↓", "↔", "↕", "⇒", "⇐", "⇔", "↗", "↘", "➜", "➤", "➔", "↩", "↪")
        ),
        TextSymbolCategory(
            id = "math",
            title = "Toán học",
            items = listOf("±", "×", "÷", "≠", "≈", "≤", "≥", "∞", "√", "∑", "π", "°", "‰", "²", "³", "½", "¼", "¾")
        ),
        TextSymbolCategory(
            id = "currency",
            title = "Tiền tệ",
            items = listOf("₫", "$", "€", "£", "¥", "₩", "₹", "฿", "¢", "₿", "₽", "₱")
        ),
        TextSymbolCategory(
            id = "decor",
            title = "Trang trí",
            items = listOf("★", "☆", "✦", "✧", "❖", "◆", "◇", "●", "○", "■", "□", "▪", "•", "※", "§", "¶", "†", "‡", "✓", "✗", "♡", "♥", "♪", "♫")
        )
    )

    private val exactInlineTokenIndex: Map<String, String> by lazy {
        val map = LinkedHashMap<String, String>(256)
        KEYWORD_MAP.forEach { (symbol, kw) ->
            kw.lowercase(Locale.ROOT).split(' ').forEach { tok ->
                if (tok.length >= 2 && tok !in map && tok.any { it.code > 127 }) {
                    map[tok] = symbol
                }
            }
        }
        map
    }

    /**
     * Exact diacritic-preserved inline emoji prediction from keyword index & loaded asset store.
     * Avoids stripping Vietnamese diacritics so words like "trong" never falsely match "trống".
     */
    fun predictInlineEmoji(exactLowerWord: String): String? {
        if (exactLowerWord.length < 2) return null
        exactInlineTokenIndex[exactLowerWord]?.let { return it }
        val source = ExpressionAssetStore.emojiSnapshot?.allItems ?: return null
        val hasVietnameseDiacritic = exactLowerWord.any { it.code > 127 }
        if (!hasVietnameseDiacritic) return null
        for (entry in source) {
            val kw = entry.keywords.lowercase(Locale.ROOT)
            val idx = kw.indexOf(exactLowerWord)
            if (idx >= 0) {
                val leftOk = idx == 0 || !kw[idx - 1].isLetter()
                val endIdx = idx + exactLowerWord.length
                val rightOk = endIdx == kw.length || !kw[endIdx].isLetter()
                if (leftOk && rightOk) return entry.symbol
            }
        }
        return null
    }

    fun search(query: String): List<String> {
        val raw = query.trim().lowercase(Locale.ROOT)
        val clean = FastTextTables.stripDiacriticsFast(raw)
        if (clean.isEmpty()) return emptyList()
        val hasDiacritic = raw.any { it.code > 127 }
        val exactHits = ArrayList<String>(24)
        val broadHits = ArrayList<String>(72)
        val seen = HashSet<String>(96)

        // Prioritize exact wordToEmoji / KEYWORD_MAP hits first
        VietnameseDictionary.wordToEmojiMap[raw]?.let { sym ->
            if (seen.add(sym)) exactHits.add(sym)
        }
        KEYWORD_MAP.forEach { (sym, kw) ->
            val kwLower = kw.lowercase(Locale.ROOT)
            val kwNorm = FastTextTables.stripDiacriticsFast(kwLower)
            val isExact = kwLower.contains(raw) || sym.contains(raw)
            val isBroad = !isExact && kwNorm.contains(clean)
            if (isExact && seen.add(sym)) exactHits.add(sym)
            else if (isBroad && seen.add(sym)) broadHits.add(sym)
        }

        val source = ExpressionAssetStore.emojiSnapshot?.allItems
        if (source != null) {
            for (entry in source) {
                val kwLower = entry.keywords.lowercase(Locale.ROOT)
                val isExact = kwLower.contains(raw) || entry.symbol.contains(raw)
                if (isExact) {
                    if (seen.add(entry.symbol)) exactHits.add(entry.symbol)
                } else if (!hasDiacritic || exactHits.size < 16) {
                    val kwNorm = FastTextTables.stripDiacriticsFast(kwLower)
                    if (kwNorm.contains(clean) && seen.add(entry.symbol)) {
                        broadHits.add(entry.symbol)
                    }
                }
                if (exactHits.size + broadHits.size >= 84) break
            }
        } else {
            categories.asSequence()
                .flatMap { it.items.asSequence() }
                .forEach { entry ->
                    val kwLower = entry.keywords.lowercase(Locale.ROOT)
                    val kwNorm = FastTextTables.stripDiacriticsFast(kwLower)
                    if ((kwLower.contains(raw) || entry.symbol.contains(raw)) && seen.add(entry.symbol)) {
                        exactHits.add(entry.symbol)
                    } else if (kwNorm.contains(clean) && seen.add(entry.symbol)) {
                        broadHits.add(entry.symbol)
                    }
                }
        }
        return (exactHits + broadHits).take(72)
    }

    fun searchGifs(query: String): List<GifReactionTemplate> {
        val clean = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (clean.isEmpty()) return gifTemplates
        return gifTemplates.filter {
            FastTextTables.stripDiacriticsFast(it.keywords.lowercase(Locale.ROOT)).contains(clean) ||
                FastTextTables.stripDiacriticsFast(it.caption.lowercase(Locale.ROOT)).contains(clean)
        }
    }

    fun searchStickers(query: String): List<StickerTemplate> {
        val clean = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (clean.isEmpty()) return stickerTemplates
        return stickerTemplates.filter {
            FastTextTables.stripDiacriticsFast(it.caption.lowercase(Locale.ROOT)).contains(clean) ||
                FastTextTables.stripDiacriticsFast(it.pack.lowercase(Locale.ROOT)).contains(clean)
        }
    }
}
