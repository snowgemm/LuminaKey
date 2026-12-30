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
        "🏂", "🏌️", "🏄", "🚣", "🏊", "⛹️", "🏋️", "🚴", "🚵", "🤸", "🤽", "🤾", "🤹", "🧘"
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

    fun supportsSkinTone(emoji: String): Boolean {
        val base = emoji.replace("\uFE0F", "")
        return emoji in skinToneEligibleSet || base in skinToneEligibleSet
    }

    fun skinToneVariants(emoji: String): List<String> {
        if (!supportsSkinTone(emoji)) return listOf(emoji)
        val cleanBase = emoji.replace("\uFE0F", "")
        return skinToneModifiers.map { mod ->
            if (mod.isEmpty()) emoji else cleanBase + mod
        }
    }

    val quickSearchChips: List<Pair<String, String>> = listOf(
        "😊 Vui" to "vui",
        "❤️ Tim" to "tim",
        "😢 Buồn" to "buon",
        "🍜 Ăn" to "an",
        "☕ Cafe" to "cafe",
        "🐱 Mèo" to "meo",
        "🌸 Hoa" to "hoa",
        "🎉 Tiệc" to "tiec",
        "🔥 Ngầu" to "lua",
        "🇻🇳 VN" to "viet"
    )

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
        "🎈" to "bong bay tiec", "🎵" to "nhac music", "🎮" to "game choi",
        "⚽" to "bong da football", "🏆" to "cup vo dich", "🚗" to "o to xe car",
        "🛵" to "xe may", "✈️" to "may bay du lich", "🚀" to "ten lua nhanh rocket",
        "📱" to "dien thoai phone", "💻" to "may tinh laptop", "📷" to "anh camera",
        "💡" to "y tuong den", "💰" to "tien giau money", "💸" to "tien bay",
        "⏰" to "dong ho gio", "📅" to "lich ngay", "📌" to "ghim pin",
        "✅" to "dung chuan ok check", "❌" to "sai xoa", "⚡" to "nhanh set flash",
        "⭐" to "sao star", "🇻🇳" to "viet nam vn co flag", "🇺🇸" to "my us en flag",
        "🇰🇷" to "han quoc kr flag", "🇯🇵" to "nhat ban jp flag", "🇨🇳" to "trung quoc cn flag",
        "🇫🇷" to "phap fr flag", "🇩🇪" to "duc de flag", "🇪🇸" to "tay ban nha es flag",
        "🇹🇭" to "thai lan th flag", "🇬🇧" to "anh uk flag"
    )

    val categories: List<EmojiCategory> by lazy {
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
        // Pack: Việt Nam Chat Hằng Ngày
        StickerTemplate("vn_okela", "Việt Chat", "👌", "Okela nha!", 0xFF0E7490, 0xFF2563EB),
        StickerTemplate("vn_dinh", "Việt Chat", "🔥", "Đỉnh nóc!", 0xFFEA580C, 0xFFDC2626),
        StickerTemplate("vn_camon", "Việt Chat", "🙏", "Cảm ơn nhiều!", 0xFF059669, 0xFF0D9488),
        StickerTemplate("vn_yeu", "Việt Chat", "🥰", "Yêu lắm luôn", 0xFFDB2777, 0xFFF43F5E),
        StickerTemplate("vn_chut", "Việt Chat", "⏳", "Chờ chút xíu", 0xFF4F46E5, 0xFF7C3AED),
        StickerTemplate("vn_ngungon", "Việt Chat", "🌙", "Ngủ ngon nhé", 0xFF1E3A8A, 0xFF312E81),
        StickerTemplate("vn_cafe", "Việt Chat", "☕", "Đi cà phê ko?", 0xFF78350F, 0xFFB45309),
        StickerTemplate("vn_trasua", "Việt Chat", "🧋", "Trà sữa thôi!", 0xFFD97706, 0xFFEA580C),
        // Pack: Cảm Xúc Gen Z
        StickerTemplate("gz_hetnc", "Gen Z", "💯", "Hết nước chấm", 0xFF0284C7, 0xFF06B6D4),
        StickerTemplate("gz_hong", "Gen Z", "👀", "Hóng biến!", 0xFF7C3AED, 0xFFA855F7),
        StickerTemplate("gz_botay", "Gen Z", "🤦", "Bó tay luôn", 0xFF475569, 0xFF334155),
        StickerTemplate("gz_toilien", "Gen Z", "🛵", "Đang tới liền!", 0xFF16A34A, 0xFF15803D),
        StickerTemplate("gz_chucmung", "Gen Z", "🎉", "Chúc mừng!", 0xFFCA8A04, 0xFFEA580C),
        StickerTemplate("gz_haha", "Gen Z", "🤣", "Cười xỉu luôn", 0xFFE11D48, 0xFFF97316),
        StickerTemplate("gz_xinloi", "Gen Z", "🥺", "Xin lỗi nha", 0xFF6366F1, 0xFF3B82F6),
        StickerTemplate("gz_xinchao", "Gen Z", "👋", "Xin chào nè!", 0xFF0D9488, 0xFF10B981)
    )

    val gifTemplates: List<GifReactionTemplate> = listOf(
        GifReactionTemplate("gif_haha", "😂", "✨", "HAHAHA!", "cuoi vui haha", 0xFFFEF3C7, 0xFFD97706, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_love", "❤️", "💖", "Yêu quá!", "yeu tim love", 0xFFFCE7F3, 0xFFDB2777, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_ok", "👍", "⭐", "OK CHUẨN!", "ok duoc like", 0xFFDCFCE7, 0xFF16A34A, GifAnimStyle.BOUNCE),
        GifReactionTemplate("gif_fire", "🔥", "⚡", "QUÁ ĐỈNH!", "lua dinh ngau fire", 0xFFFFEDD5, 0xFFEA580C, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_party", "🥳", "🎉", "CHÚC MỪNG!", "tiec chuc mung party", 0xFFEDE9FE, 0xFF7C3AED, GifAnimStyle.SPARKLE),
        GifReactionTemplate("gif_cry", "😭", "💧", "HUHUHU!", "khoc buon cry", 0xFFE0F2FE, 0xFF0284C7, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_thanks", "🙏", "✨", "CẢM ƠN!", "cam on thanks", 0xFFCCFBF1, 0xFF0D9488, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_hi", "👋", "💫", "XIN CHÀO!", "chao hello hi", 0xFFDBEAFE, 0xFF2563EB, GifAnimStyle.WAVE),
        GifReactionTemplate("gif_sleep", "😴", "🌙", "NGỦ NGON", "ngu dem sleep", 0xFF1E293B, 0xFF38BDF8, GifAnimStyle.PULSE),
        GifReactionTemplate("gif_wow", "🤯", "💥", "TRỜI ƠI!", "soc wow bat ngo", 0xFFFAE8FF, 0xFFC026D3, GifAnimStyle.BOUNCE)
    )

    val emojiKitchenPartners: List<String> = listOf("❤️", "🔥", "✨", "😂", "😎", "🎉", "🥺", "👑")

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

    fun search(query: String): List<String> {
        val clean = VietnameseDictionary.stripDiacritics(query.trim().lowercase(Locale.ROOT))
        if (clean.isEmpty()) return emptyList()
        return categories
            .asSequence()
            .flatMap { it.items.asSequence() }
            .filter { entry ->
                entry.keywords.contains(clean, ignoreCase = true) || entry.symbol.contains(clean)
            }
            .map { it.symbol }
            .distinct()
            .take(64)
            .toList()
    }

    fun searchGifs(query: String): List<GifReactionTemplate> {
        val clean = VietnameseDictionary.stripDiacritics(query.trim().lowercase(Locale.ROOT))
        if (clean.isEmpty()) return gifTemplates
        return gifTemplates.filter {
            it.keywords.contains(clean, ignoreCase = true) ||
                VietnameseDictionary.stripDiacritics(it.caption.lowercase(Locale.ROOT)).contains(clean)
        }
    }

    fun searchStickers(query: String): List<StickerTemplate> {
        val clean = VietnameseDictionary.stripDiacritics(query.trim().lowercase(Locale.ROOT))
        if (clean.isEmpty()) return stickerTemplates
        return stickerTemplates.filter {
            VietnameseDictionary.stripDiacritics(it.caption.lowercase(Locale.ROOT)).contains(clean) ||
                VietnameseDictionary.stripDiacritics(it.pack.lowercase(Locale.ROOT)).contains(clean)
        }
    }
}
