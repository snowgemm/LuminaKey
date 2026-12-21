package com.example.engine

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

object EmojiCatalog {
    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            title = "Cảm xúc",
            icon = "😊",
            items = listOf(
                EmojiEntry("😊", "vui cuoi smile happy"),
                EmojiEntry("😂", "cuoi haha lol vui"),
                EmojiEntry("🤣", "cuoi lan lon rofl"),
                EmojiEntry("🥰", "yeu thuong tim love"),
                EmojiEntry("😍", "me man love heart eyes"),
                EmojiEntry("🤩", "tuyet voi ngoi sao star"),
                EmojiEntry("😎", "ngau kinh ram cool"),
                EmojiEntry("🥳", "chuc mung tiec party"),
                EmojiEntry("😉", "nhay mat wink"),
                EmojiEntry("😌", "nhe nhang thu gian calm"),
                EmojiEntry("🤔", "suy nghi think"),
                EmojiEntry("🤗", "om hug"),
                EmojiEntry("😅", "cuoi tru ngai sweat"),
                EmojiEntry("😭", "khoc buon cry"),
                EmojiEntry("😢", "buon sad"),
                EmojiEntry("😤", "tuc gian angry"),
                EmojiEntry("🤯", "bat ngo shock mind blown"),
                EmojiEntry("😴", "ngu buon ngu sleep"),
                EmojiEntry("😇", "thien than angel"),
                EmojiEntry("🥺", "nang ni de thuong plead")
            )
        ),
        EmojiCategory(
            id = "gestures",
            title = "Cử chỉ",
            icon = "👍",
            items = listOf(
                EmojiEntry("👍", "thich ok tot like"),
                EmojiEntry("👎", "khong thich dislike"),
                EmojiEntry("👏", "vo tay chuc mung clap"),
                EmojiEntry("🙌", "hoan ho yay"),
                EmojiEntry("🙏", "cam on xin chao thanks pray"),
                EmojiEntry("🤝", "bat tay hop tac handshake"),
                EmojiEntry("👌", "ok chuan"),
                EmojiEntry("✌️", "chien thang peace hi"),
                EmojiEntry("🤞", "may man luck"),
                EmojiEntry("🫶", "tha tim yeu thuong heart hands"),
                EmojiEntry("💪", "co len manh me strong"),
                EmojiEntry("👋", "vay tay chao bye hello"),
                EmojiEntry("✍️", "viet soan thao write"),
                EmojiEntry("☝️", "chu y mot point"),
                EmojiEntry("🫡", "san sang ro salute"),
                EmojiEntry("🤙", "goi nha call")
            )
        ),
        EmojiCategory(
            id = "hearts",
            title = "Trái tim",
            icon = "❤️",
            items = listOf(
                EmojiEntry("❤️", "tim do yeu love red heart"),
                EmojiEntry("🩵", "tim xanh ngoc glass cyan heart"),
                EmojiEntry("💙", "tim xanh duong blue heart"),
                EmojiEntry("💜", "tim tim purple heart"),
                EmojiEntry("🩷", "tim hong pink heart"),
                EmojiEntry("🤍", "tim trang white heart"),
                EmojiEntry("🖤", "tim den black heart"),
                EmojiEntry("💖", "tim lap lanh sparkle heart"),
                EmojiEntry("💘", "mui ten tinh yeu cupid"),
                EmojiEntry("💝", "qua tang tim gift"),
                EmojiEntry("✨", "lap lanh sang sparkle ai"),
                EmojiEntry("🌟", "ngoi sao sang star"),
                EmojiEntry("🔥", "chay hot fire"),
                EmojiEntry("💯", "tram phan tram chuan 100"),
                EmojiEntry("🎉", "chuc mung phao hoa party"),
                EmojiEntry("🎊", "le hoi confetti")
            )
        ),
        EmojiCategory(
            id = "food",
            title = "Ẩm thực",
            icon = "🍜",
            items = listOf(
                EmojiEntry("🍜", "pho mi bun food noodle"),
                EmojiEntry("🥖", "banh mi bread"),
                EmojiEntry("🍚", "com rice"),
                EmojiEntry("☕", "ca phe coffee"),
                EmojiEntry("🧋", "tra sua boba milk tea"),
                EmojiEntry("🍵", "tra xanh tea"),
                EmojiEntry("🍰", "banh ngot cake"),
                EmojiEntry("🍕", "pizza"),
                EmojiEntry("🍔", "burger"),
                EmojiEntry("🍣", "sushi"),
                EmojiEntry("🍉", "dua hau watermelon"),
                EmojiEntry("🥭", "xoai mango"),
                EmojiEntry("🍓", "dau tay strawberry"),
                EmojiEntry("🍺", "bia beer"),
                EmojiEntry("🥂", "nang ly chuc mung cheers"),
                EmojiEntry("🍨", "kem ice cream")
            )
        ),
        EmojiCategory(
            id = "nature",
            title = "Thiên nhiên",
            icon = "🌸",
            items = listOf(
                EmojiEntry("🌸", "hoa dao hoa anh dao blossom"),
                EmojiEntry("🪷", "hoa sen lotus vietnam"),
                EmojiEntry("🌻", "huong duong sunflower"),
                EmojiEntry("🌿", "la xanh tu nhien leaf"),
                EmojiEntry("🍀", "co bon la may man clover"),
                EmojiEntry("☀️", "mat troi nang sun"),
                EmojiEntry("🌙", "mat trang dem moon"),
                EmojiEntry("🌈", "cau vong rainbow"),
                EmojiEntry("❄️", "tuyet bang lanh snow ice"),
                EmojiEntry("💧", "giot nuoc kinh long water drop"),
                EmojiEntry("🌊", "song bien wave"),
                EmojiEntry("🐱", "meo cat"),
                EmojiEntry("🐶", "cho dog"),
                EmojiEntry("🦋", "buom butterfly"),
                EmojiEntry("🐉", "rong dragon"),
                EmojiEntry("🌏", "trai dat toan cau earth")
            )
        ),
        EmojiCategory(
            id = "symbols",
            title = "Biểu tượng",
            icon = "💎",
            items = listOf(
                EmojiEntry("💎", "kim cuong pha le crystal glass"),
                EmojiEntry("🔮", "qua cau pha le crystal"),
                EmojiEntry("⚡", "nhanh tia set fast lightning"),
                EmojiEntry("🔒", "bao mat khoa lock privacy"),
                EmojiEntry("🛡️", "la chan bao ve shield"),
                EmojiEntry("🔋", "pin tiet kiem battery"),
                EmojiEntry("☁️", "dam may dong bo cloud sync"),
                EmojiEntry("🚀", "ten lua toc do rocket"),
                EmojiEntry("💡", "y tuong thong minh idea"),
                EmojiEntry("🎯", "muc tieu chinh xac target"),
                EmojiEntry("📌", "ghim pin"),
                EmojiEntry("📅", "lich hen calendar"),
                EmojiEntry("⏰", "dong ho bao thuc alarm"),
                EmojiEntry("✅", "hoan thanh check ok"),
                EmojiEntry("❌", "huy xoa cross"),
                EmojiEntry("🇻🇳", "viet nam co do sao vang vn")
            )
        )
    )

    val kaomojiCategories: List<KaomojiCategory> = listOf(
        KaomojiCategory(
            id = "happy",
            title = "Vui vẻ",
            items = listOf(
                "(◕‿◕)", "(*^‿^*)", "(づ｡◕‿‿◕｡)づ", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧",
                "╰(*°▽°*)╯", "(＾▽＾)", "o(*￣▽￣*)ブ", "(☆▽☆)",
                "(✿◠‿◠)", "＼(＾▽＾)／", "(≧◡≦)", "(●'◡'●)"
            )
        ),
        KaomojiCategory(
            id = "love",
            title = "Yêu thương",
            items = listOf(
                "(♥ω♥*)", "(♡˙︶˙♡)", "(´∀｀)♡", "( ˘ ³˘)♥",
                "♡(ŐωŐ人)", "(●♡∀♡)", "(づ￣ ³￣)づ", "(*˘︶˘*).｡.:*♡",
                "(✿ ♥‿♥)", "(/▽＼*)", "(｡♥‿♥｡)", "ღ( ´･ᴗ･` )ღ"
            )
        ),
        KaomojiCategory(
            id = "shrug",
            title = "Hài & Bất ngờ",
            items = listOf(
                "¯\\_(ツ)_/¯", "(⊙_⊙;)", "(・_・;)", "(°o°)",
                "(ง •̀_•́)ง", "(╯°□°)╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)", "(☞ﾟヮﾟ)☞",
                "☜(ﾟヮﾟ☜)", "(⌐■_■)", "(¬_¬ )", "(•_•)"
            )
        ),
        KaomojiCategory(
            id = "sad",
            title = "Buồn & Ngủ",
            items = listOf(
                "(╥_╥)", "(T_T)", "(ಥ﹏ಥ)", "(；′⌒`)",
                "(っ˘̩╭╮˘̩)っ", "(´；ω；`)", "(－_－) zzZ", "(∪.∪ )...zzz",
                "(｡•́︿•̀｡)", "(ノ_<。)", "(︶︹︺)", "(´-﹏-`；)"
            )
        )
    )

    val specialSymbolCategories: List<SymbolCategory> = listOf(
        SymbolCategory(
            id = "arrows",
            title = "Mũi tên",
            items = listOf("→", "←", "↑", "↓", "↔", "↕", "↗", "↘", "↙", "↖", "⇒", "⇐", "⇔", "➔", "➜", "➤")
        ),
        SymbolCategory(
            id = "math",
            title = "Toán học",
            items = listOf("±", "×", "÷", "≠", "≈", "≤", "≥", "∞", "√", "π", "∑", "∆", "°", "‰", "²", "³")
        ),
        SymbolCategory(
            id = "currency",
            title = "Tiền tệ",
            items = listOf("₫", "$", "€", "£", "¥", "₩", "₹", "฿", "¢", "₿", "₽", "₱", "₦", "₴", "₪", "¤")
        ),
        SymbolCategory(
            id = "decor",
            title = "Trang trí",
            items = listOf("★", "☆", "♥", "♡", "♦", "♣", "♠", "♪", "♫", "✓", "✗", "•", "·", "—", "…", "©", "®", "™", "§", "¶")
        )
    )

    fun search(query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return categories
            .flatMap { it.items }
            .filter { it.keywords.contains(q) || it.symbol.contains(q) }
            .map { it.symbol }
            .distinct()
    }
}

data class KaomojiCategory(
    val id: String,
    val title: String,
    val items: List<String>
)

data class SymbolCategory(
    val id: String,
    val title: String,
    val items: List<String>
)
