package com.example.engine

import java.util.Locale

data class KaomojiGroup(
    val id: String,
    val label: String,
    val items: List<String>
)

/**
 * 28 nhóm Kaomoji (1.037+ mẫu) nạp theo nhu cầu từ `assets/expr/kaomoji_symbols.txt.gz`,
 * kèm bộ dự phòng sẵn khi chưa nạp và hỗ trợ tìm kiếm tiếng Việt + Xu hướng xoay vòng.
 */
object RichKaomojiCatalog {
    private val fallbackGroups: List<KaomojiGroup> = listOf(
        KaomojiGroup("vui", "Vui vẻ", listOf("(◕‿◕)", "(^▽^)", "(✿◠‿◠)", "(≧◡≦)", "(´∀`)", "(^o^)", "(^‿^)", "(*^▽^*)", "(｡◕‿◕｡)", "(●'◡'●)", "(o^▽^o)", "(^ω^)", "(๑˃̵ᴗ˂̵)و", "٩(◕‿◕｡)۶", "(＾▽＾)", "(´▽`ʃ♡ƪ)")),
        KaomojiGroup("yeu", "Yêu thương", listOf("(♥‿♥)", "(´∀｀)♡", "(｡♥‿♥｡)", "(づ￣ ³￣)づ", "(♡˙︶˙♡)", "(灬º‿º灬)♡", "(˘³˘)♥", "(๑′ᴗ‵๑)♡", "(っ˘з(˘⌣˘ )", "(♡°▽°♡)", "(*˘︶˘*).｡.:*♡", "(っ´∀`)っ", "ʕっ•ᴥ•ʔっ", "(づ｡◕‿‿◕｡)づ", "♡(ŐωŐ人)", "(´ε｀ )♡")),
        KaomojiGroup("khoc", "Khóc và buồn", listOf("(╥﹏╥)", "(T_T)", "(;_;)", "(ಥ﹏ಥ)", "(个_个)", "(っ˘̩╭╮˘̩)っ", "(｡•́︿•̀｡)", "(´;ω;`)", "(ToT)", "(ノ_<。)", "｡ﾟ(ﾟ´Д｀ﾟ)ﾟ｡", "(இ﹏இ`｡)", "(p_q)", "(;´༎ຶД༎ຶ`)", "(´；д；`)", "(｡T ω T｡)")),
        KaomojiGroup("ngai", "Ngại ngùng", listOf("(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "(*/ω＼*)", "(｡>﹏<｡)", "(〃▽〃)", "(o´▽`o)", "(//▽//)", "(*ﾉωﾉ)", "(๑•́ ₃ •̀๑)", "(つω`｡)", "(〃ﾟ3ﾟ〃)", "(/ω＼)", "(ᗒᗣᗕ)՞", "(๑´ㅂ`๑)", "(✿◡‿◡)", "(´///ω///`)", "( 〃▽〃)")),
        KaomojiGroup("ngau", "Ngầu và tự tin", listOf("(⌐■_■)", "(•_•) ( •_•)>⌐■-■", "(▀̿Ĺ̯▀̿ ̿)", "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(ง •̀_•́)ง", "¯\\_(ツ)_/¯", "(¬‿¬)", "( •̀ ω •́ )✧", "(✧ω✧)", "(☆▽☆)", "(｀・ω・´)", "ヽ(⌐■_■)ノ♪♬", "(╭☞•́⍛•̀)╭☞", "( •_•)>⌐■-■", "(ง'̀-'́)ง")),
        KaomojiGroup("soc", "Sốc và bất ngờ", listOf("(⊙_⊙)", "(°o°)", "(O_O)", "Σ(°△°|||)", "(゜ロ゜)", "(ﾟдﾟ)", "(・o・)", "(꒪ȏ꒪)", "(((;ꏿ_ꏿ;)))", "(⊙_☉)", "(◎_◎;)", "ヽ(ﾟДﾟ)ﾉ", "(〇_〇)", "w(°ｏ°)w", "Σ(O_O)", "(ﾉﾟ0ﾟ)ﾉ")),
        KaomojiGroup("gian", "Giận và hờn", listOf("(╯°□°)╯︵ ┻━┻", "(ಠ_ಠ)", "(╬ಠ益ಠ)", "(ノಠ益ಠ)ノ", "( `д´)", "(；一_一)", "(¬_¬)", "(>_<)", "(#`Д´)", "凸(￣ヘ￣)", "(ﾒ` ﾛ ´)", "┻━┻︵ \\(°□°)/ ︵ ┻━┻", "(ò_óˇ)", "(ง ͠° ͟ل͜ ͡°)ง", "┬─┬ノ( º _ ºノ)", "(눈_눈)")),
        KaomojiGroup("meo", "Mèo dễ thương", listOf("(=^･ω･^=)", "(=^･ｪ･^=)", "(=①ω①=)", "(=；ェ；=)", "(=｀ω´=)", "(=^‥^=)", "(=ＴェＴ=)", "ฅ^•ﻌ•^ฅ", "(^・ω・^ )", "(=^･^=)", "(=^･ω･^=)ﾉ", "(=｀ェ´=)", "(=^･^=)♡", "(=ΦｴΦ=)", "(=^-ω-^=)", "(=^ ◡ ^=)")),
        KaomojiGroup("coquette", "Dịu dàng", listOf("୨୧(｡•ᴗ•｡)୨୧", "꒰ა ◕‿◕ ໒꒱", "₊˚⊹♡( ˶ˊᵕˋ˶ )♡⊹˚₊", "⋆˙⟡(✿◠‿◠)⟡˙⋆", "૮ ˶ᵔ ᵕ ᵔ˶ ა", "૮₍ ˃ ⤙ ˂ ₎ა", "₍ᐢ.ˬ.ᐢ₎", "𐙚( ˘͈ ᵕ ˘͈ )𐙚")),
        KaomojiGroup("khung", "Khung và chia dòng", listOf("────── ⋆⋅☆⋅⋆ ──────", "━━━━━ ◦ ❖ ◦ ━━━━━", "─── ･ ｡ﾟ☆: *.☽ .* :☆ﾟ. ───", "✧･ﾟ: *✧･ﾟ:*", "୨୧ ────────── ୨୧", "⋆｡°✩", "‧₊˚✧", "⋆˙⟡♡"))
    )

    val groups: List<KaomojiGroup>
        get() = ExpressionAssetStore.ksSnapshot?.kaomojiGroups?.ifEmpty { fallbackGroups } ?: fallbackGroups

    fun trending(shuffleSeed: Int = 0, limit: Int = 36): List<String> {
        val all = groups.flatMap { it.items }
        if (all.isEmpty()) return emptyList()
        val seed = (ExpressionAssetStore.daySeed() + shuffleSeed * 37) and 0x7FFFFFFF
        val out = ArrayList<String>(limit)
        val used = HashSet<String>(limit * 2)
        var idx = seed % all.size
        val step = 19
        var attempts = 0
        while (out.size < limit && attempts < all.size) {
            attempts++
            val item = all[idx]
            if (used.add(item)) out.add(item)
            idx = (idx + step) % all.size
        }
        return out
    }

    fun search(query: String, limit: Int = 60): List<String> {
        val fromAssets = ExpressionAssetStore.searchKaomoji(query, limit)
        if (fromAssets.isNotEmpty()) return fromAssets
        val q = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (q.isEmpty()) return emptyList()
        return groups.filter {
            FastTextTables.stripDiacriticsFast(it.label.lowercase(Locale.ROOT)).contains(q) ||
                it.id.contains(q)
        }.flatMap { it.items }.distinct().take(limit)
    }
}

data class SymbolGroup(
    val id: String,
    val label: String,
    val items: List<String>
)

/**
 * 24 nhóm Ký hiệu (1.712+ mẫu) nạp theo nhu cầu từ `assets/expr/kaomoji_symbols.txt.gz`,
 * kèm bộ dự phòng sẵn khi chưa nạp và hỗ trợ tìm kiếm tiếng Việt + Xu hướng xoay vòng.
 */
object RichSymbolsCatalog {
    private val fallbackGroups: List<SymbolGroup> = listOf(
        SymbolGroup("bio", "Trang trí Bio", listOf("୨୧", "⋆˙⟡", "₊˚⊹♡", "꒰ა", "໒꒱", "✧˖°", "𐙚", "ᰔ", "˚₊·", "˗ˏˋ", "ˎˊ˗", "╰┈➤", "↳", "❝", "❞", "࿐", "★", "☆", "✦", "✧", "♥", "♡", "♪", "♫")),
        SymbolGroup("muiten", "Mũi tên", listOf("→", "←", "↑", "↓", "↔", "↕", "↗", "↘", "↙", "↖", "⇒", "⇐", "⇔", "➔", "➜", "➤", "➥", "↩", "↪", "↺", "↻", "⇄", "⇅", "↠")),
        SymbolGroup("toan", "Toán học", listOf("±", "×", "÷", "≠", "≈", "≤", "≥", "∞", "√", "∑", "∏", "∫", "∂", "∆", "π", "µ", "‰", "½", "⅓", "¼", "¾", "²", "³", "°")),
        SymbolGroup("tiente", "Tiền tệ", listOf("₫", "$", "€", "£", "¥", "₩", "฿", "₹", "₽", "¢", "₿", "₴", "₱", "₦", "₲", "₡", "₪", "₺")),
        SymbolGroup("sao", "Sao và lấp lánh", listOf("★", "☆", "✦", "✧", "✩", "✪", "✫", "✬", "✭", "✮", "✯", "✰", "✶", "✷", "✸", "✹", "✺", "✻", "✼", "✽", "✾", "✿", "❀", "❁")),
        SymbolGroup("khoi", "Khối và hình học", listOf("■", "□", "▪", "▫", "●", "○", "◉", "◎", "◆", "◇", "◈", "▲", "△", "▼", "▽", "◀", "▶", "◁", "▷", "⬢", "⬡", "⬟", "❖", "▣")),
        SymbolGroup("ngoac", "Dấu câu và ngoặc", listOf("“", "”", "‘", "’", "«", "»", "‹", "›", "「", "」", "『", "』", "【", "】", "《", "》", "〈", "〉", "〔", "〕", "〖", "〗", "〘", "〙")),
        SymbolGroup("so", "Số kiểu và La Mã", listOf("①", "②", "③", "④", "⑤", "⑥", "⑦", "⑧", "⑨", "⑩", "❶", "❷", "❸", "❹", "❺", "❻", "❼", "❽", "❾", "❿", "Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ"))
    )

    val groups: List<SymbolGroup>
        get() = ExpressionAssetStore.ksSnapshot?.symbolGroups?.ifEmpty { fallbackGroups } ?: fallbackGroups

    fun trending(shuffleSeed: Int = 0, limit: Int = 48): List<String> {
        val all = groups.flatMap { it.items }
        if (all.isEmpty()) return emptyList()
        val seed = (ExpressionAssetStore.daySeed() + shuffleSeed * 43) and 0x7FFFFFFF
        val out = ArrayList<String>(limit)
        val used = HashSet<String>(limit * 2)
        var idx = seed % all.size
        val step = 29
        var attempts = 0
        while (out.size < limit && attempts < all.size) {
            attempts++
            val item = all[idx]
            if (used.add(item)) out.add(item)
            idx = (idx + step) % all.size
        }
        return out
    }

    fun search(query: String, limit: Int = 80): List<String> {
        val fromAssets = ExpressionAssetStore.searchSymbols(query, limit)
        if (fromAssets.isNotEmpty()) return fromAssets
        val q = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        if (q.isEmpty()) return emptyList()
        return groups.filter {
            FastTextTables.stripDiacriticsFast(it.label.lowercase(Locale.ROOT)).contains(q) ||
                it.id.contains(q)
        }.flatMap { it.items }.distinct().take(limit)
    }
}
