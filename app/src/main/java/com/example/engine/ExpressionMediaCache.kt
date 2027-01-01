package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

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
    private const val NOTO_MANIFEST_URL = "https://googlefonts.github.io/noto-emoji-animation/data/api.json"
    private const val NOTO_MANIFEST_TTL_MS = 24L * 60L * 60L * 1000L
    private val ALLOWED_MEDIA_HOSTS = setOf("www.gstatic.com", "fonts.gstatic.com", "googlefonts.github.io")
    private val downloadSemaphore = Semaphore(permits = 4)
    private val catalogRev = AtomicInteger(0)

    @Volatile
    private var syncedNotoGifs: List<AnimatedNotoGif>? = null

    val catalogRevision: Int get() = catalogRev.get()

    // Các mốc phát hành chính thức của Google Emoji Kitchen CDN (2020–2027)
    private val KITCHEN_DATES = listOf(
        "20270115", "20260915", "20260501", "20260128",
        "20250501", "20250203", "20241029", "20240530", "20240206",
        "20231113", "20230301", "20220823", "20220506", "20210831", "20210521", "20210218", "20201001"
    )

    internal fun isAllowedMediaUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) &&
                (uri.host?.lowercase(Locale.ROOT) in ALLOWED_MEDIA_HOSTS)
        }.getOrDefault(false)
    }

    fun trimMemory() {
        syncedNotoGifs = null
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
        AnimatedNotoGif("hundred", "1f4af", "💯", "Chuẩn 100", "chuan chuẩn điểm 100 perfect"),
        AnimatedNotoGif("wink", "1f609", "😉", "Nháy mắt", "nhay nháy mắt vui wink"),
        AnimatedNotoGif("blush", "1f60a", "😊", "Hihi", "vui hihi hien happy smile"),
        AnimatedNotoGif("yum", "1f60b", "😋", "Ngon quá", "ngon ăn uống yum food"),
        AnimatedNotoGif("drool", "1f924", "🤤", "Thèm quá", "them thèm ngon ăn drool"),
        AnimatedNotoGif("rolling_eyes", "1f644", "🙄", "Bó tay", "chan chán bó tay eyeroll"),
        AnimatedNotoGif("grimace", "1f62c", "😬", "Ngại quá", "ngai ngại ngùng awkward"),
        AnimatedNotoGif("scream", "1f631", "😱", "Hết hồn", "soc sốc sợ hãi scream"),
        AnimatedNotoGif("clown", "1f921", "🤡", "Tẻn tẻn", "he hề hài hước clown"),
        AnimatedNotoGif("shush", "1f92b", "🤫", "Suỵt", "im im lặng bí mật shush"),
        AnimatedNotoGif("peeking", "1fae3", "🫣", "Lén nhìn", "ngai ngại lén nhìn peek"),
        AnimatedNotoGif("holding_tears", "1f979", "🥹", "Cảm động", "cam cảm động thương cute"),
        AnimatedNotoGif("heart_hands", "1faf6", "🫶", "Bắn tim", "tim yêu thương love heart"),
        AnimatedNotoGif("muscle", "1f4aa", "💪", "Cố lên", "co cố lên mạnh mẽ strong"),
        AnimatedNotoGif("ok_hand", "1f44c", "👌", "Chuẩn rồi", "ok chuẩn được good"),
        AnimatedNotoGif("victory", "270c_fe0f", "✌️", "Hi nè", "chao chào vui peace"),
        AnimatedNotoGif("rocket", "1f680", "🚀", "Lên luôn", "nhanh tên lửa đi rocket"),
        AnimatedNotoGif("rainbow", "1f308", "🌈", "Cầu vồng", "dep đẹp cầu vồng rainbow"),
        AnimatedNotoGif("sun", "2600_fe0f", "☀️", "Ngày mới", "nang nắng sáng vui sun"),
        AnimatedNotoGif("coffee", "2615", "☕", "Cà phê", "ca cà phê sáng coffee"),
        AnimatedNotoGif("cake", "1f382", "🎂", "Sinh nhật", "sinh sinh nhật chúc mừng cake"),
        AnimatedNotoGif("gift", "1f381", "🎁", "Quà tặng", "qua quà chúc mừng gift"),
        AnimatedNotoGif("dog", "1f436", "🐶", "Cún con", "cho chó cún thú cưng dog"),
        AnimatedNotoGif("butterfly", "1f98b", "🦋", "Lung linh", "buom bướm đẹp thiên nhiên butterfly"),
        AnimatedNotoGif("flower", "1f338", "🌸", "Hoa nở", "hoa đẹp mùa xuân flower"),
        AnimatedNotoGif("trophy", "1f3c6", "🏆", "Chiến thắng", "thang thắng giỏi cúp trophy"),
        AnimatedNotoGif("drum", "1f941", "🥁", "Đánh trống", "trong trống nhạc chúc mừng drum"),
        AnimatedNotoGif("music", "1f3b5", "🎵", "Chill nhạc", "nhac nhạc vui music"),
        AnimatedNotoGif("heart_fire", "2764_fe0f_200d_1f525", "❤️‍🔥", "Cháy tim", "yeu yêu cháy nồng nhiệt love fire"),
        AnimatedNotoGif("pink_heart", "1fa77", "🩷", "Tim hồng", "tim hồng yêu dễ thương pink heart"),
        AnimatedNotoGif("smiling_tear", "1f972", "🥲", "Cười trong nước mắt", "cuoi cười buồn vui tear smile"),
        AnimatedNotoGif("zany", "1f92a", "🤪", "Lầy lội", "lay lầy vui hài crazy zany"),
        AnimatedNotoGif("smirk", "1f60f", "😏", "Cà khịa", "khia cà khịa ngầu smirk"),
        AnimatedNotoGif("unamused", "1f612", "😒", "Chán đời", "chan chán bực unamused"),
        AnimatedNotoGif("relieved", "1f60c", "😌", "Nhẹ nhõm", "nhe nhẹ chill an tâm relieved"),
        AnimatedNotoGif("pensive", "1f614", "😔", "Tâm trạng", "buon buồn trầm tư sad pensive"),
        AnimatedNotoGif("weary", "1f629", "😩", "Mệt quá trời", "met mệt deadline kiệt sức weary"),
        AnimatedNotoGif("triumph", "1f624", "😤", "Hậm hực", "gian giận quyết tâm triumph"),
        AnimatedNotoGif("cursing", "1f92c", "🤬", "Cay cú", "gian giận tức bực angry"),
        AnimatedNotoGif("hot_face", "1f975", "🥵", "Nóng chảy mỡ", "nong nóng nắng hot"),
        AnimatedNotoGif("cold_face", "1f976", "🥶", "Lạnh cóng", "lanh lạnh đông cold"),
        AnimatedNotoGif("woozy", "1f974", "🥴", "Lú quá rồi", "lu lú say chóng mặt woozy"),
        AnimatedNotoGif("dizzy_face", "1f635_200d_1f4ab", "😵‍💫", "Bất ổn", "bat bất ổn chóng mặt dizzy"),
        AnimatedNotoGif("nerd", "1f913", "🤓", "Mọt sách", "hoc học chăm nerd study"),
        AnimatedNotoGif("monocle", "1f9d0", "🧐", "Soi kỹ", "soi kiểm tra thắc mắc monocle"),
        AnimatedNotoGif("yawn", "1f971", "🥱", "Buồn ngủ", "ngu ngủ ngáp mệt yawn"),
        AnimatedNotoGif("skull", "1f480", "💀", "Hết cứu", "cuoi cười chết hết cứu skull dead"),
        AnimatedNotoGif("poop", "1f4a9", "💩", "Tấu hài", "hai hài troll poop"),
        AnimatedNotoGif("alien", "1f47d", "👽", "Ngoài hành tinh", "la lạ hài alien"),
        AnimatedNotoGif("robot", "1f916", "🤖", "Bot đây", "ai máy robot tech"),
        AnimatedNotoGif("cat_cry", "1f63f", "😿", "Mèo khóc", "meo mèo buồn khóc cat sad"),
        AnimatedNotoGif("monkey_see", "1f648", "🙈", "Ngại quá", "ngai ngại che mắt monkey shy"),
        AnimatedNotoGif("kiss_mark", "1f48b", "💋", "Dấu hôn", "hon hôn yêu kiss love"),
        AnimatedNotoGif("handshake", "1f91d", "🤝", "Chốt kèo", "chot chốt hợp tác ok handshake"),
        AnimatedNotoGif("raised_hands", "1f64c", "🙌", "Tuyệt vời", "vui chúc mừng yeah hands"),
        AnimatedNotoGif("pointing_right", "1f449", "👉", "Kìa bạn", "chi chỉ xem look"),
        AnimatedNotoGif("eyes", "1f440", "👀", "Chấm hóng", "hong hóng drama xem eyes"),
        AnimatedNotoGif("crown", "1f451", "👑", "Mãi đỉnh", "dinh đỉnh vua chúa crown king"),
        AnimatedNotoGif("gem", "1f48e", "💎", "Xịn sò", "xin xịn quý hiếm gem diamond"),
        AnimatedNotoGif("balloon", "1f388", "🎈", "Sinh nhật", "tiec tiệc sinh nhật balloon"),
        AnimatedNotoGif("confetti", "1f38a", "🎊", "Quẩy tung", "chuc chúc mừng tiệc confetti"),
        AnimatedNotoGif("fireworks", "1f386", "🎆", "Pháo hoa", "tet tết năm mới fireworks"),
        AnimatedNotoGif("red_envelope", "1f9e7", "🧧", "Lì xì Tết", "tet tết lì xì tiền red envelope"),
        AnimatedNotoGif("boba", "1f9cb", "🧋", "Trà sữa", "tra trà sữa uống ngon boba"),
        AnimatedNotoGif("ramen", "1f35c", "🍜", "Ăn phở nè", "pho phở mì ăn ngon ramen"),
        AnimatedNotoGif("pizza", "1f355", "🍕", "Ăn pizza", "an ăn ngon pizza food"),
        AnimatedNotoGif("beer", "1f37b", "🍻", "Dzô nào", "nhau nhậu bia cụng ly cheers"),
        AnimatedNotoGif("moon", "1f319", "🌙", "Đêm khuya", "ngu ngủ tối đêm moon night"),
        AnimatedNotoGif("cloud_rain", "1f327_fe0f", "🌧️", "Trời mưa", "mua mưa buồn thời tiết rain"),
        AnimatedNotoGif("lightning", "26a1", "⚡", "Siêu nhanh", "nhanh tốc độ mạnh lightning"),
        AnimatedNotoGif("clover", "1f340", "🍀", "May mắn", "may may mắn thi tốt clover luck"),
        AnimatedNotoGif("rose", "1f339", "🌹", "Tặng hoa", "hoa yêu tặng lãng mạn rose"),
        AnimatedNotoGif("rabbit", "1f430", "🐰", "Thỏ con", "tho thỏ dễ thương animal bunny"),
        AnimatedNotoGif("bear", "1f43b", "🐻", "Gấu dễ thương", "gau gấu ôm dễ thương bear"),
        AnimatedNotoGif("panda", "1f43c", "🐼", "Gấu trúc", "gau gấu trúc dễ thương panda"),
        AnimatedNotoGif("frog", "1f438", "🐸", "Ếch xanh", "ech ếch meme hài frog"),
        AnimatedNotoGif("penguin", "1f427", "🐧", "Chim cánh cụt", "chim cánh cụt dễ thương penguin"),
        AnimatedNotoGif("chick", "1f423", "🐣", "Gà con", "ga gà con mới nở dễ thương chick"),
        AnimatedNotoGif("unicorn", "1f984", "🦄", "Kỳ lân", "ky kỳ lân phép màu unicorn"),
        AnimatedNotoGif("gamepad", "1f3ae", "🎮", "Chơi game", "game chơi gánh team gamepad"),
        AnimatedNotoGif("soccer", "26bd", "⚽", "Bóng đá", "da đá bóng thể thao soccer")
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
        "giận" to listOf(KitchenMashupPair("😡", "🔥"), KitchenMashupPair("😱", "👻")),
        "cà phê" to listOf(KitchenMashupPair("☕", "😴"), KitchenMashupPair("😊", "🌸")),
        "trống" to listOf(KitchenMashupPair("🥳", "🎉"), KitchenMashupPair("🤩", "🔥"))
    )

    fun moodPairsForWord(lastWord: String?, shuffleSeed: Int = 0, limit: Int = 80): List<KitchenMashupPair> {
        val clean = lastWord?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val verifiedPool = ExpressionAssetStore.trendingKitchenPairs(shuffleSeed = shuffleSeed, limit = limit)
        val basePool = if (verifiedPool.isNotEmpty()) verifiedPool else curatedKitchenPairs
        if (clean.isEmpty()) return basePool
        val matched = moodKeywordToPairs.entries
            .firstOrNull { (kw, _) -> clean.contains(kw) }
            ?.value
            .orEmpty()
        return (matched + basePool).distinctBy { it.pairKey }
    }

    fun allAvailableAnimatedGifs(): List<AnimatedNotoGif> {
        val live = syncedNotoGifs
        if (live.isNullOrEmpty()) return animatedNotoGifs
        return live
    }

    fun searchAnimatedGifs(
        query: String,
        categoryFilter: String = "",
        shuffleSeed: Int = 0,
        contextWord: String = ""
    ): List<AnimatedNotoGif> {
        val pool = allAvailableAnimatedGifs()
        val rawQ = FastTextTables.stripDiacriticsFast(query.trim().lowercase(Locale.ROOT))
        val catQ = FastTextTables.stripDiacriticsFast(categoryFilter.trim().lowercase(Locale.ROOT))
        val ctxNorm = FastTextTables.stripDiacriticsFast(contextWord.trim().lowercase(Locale.ROOT))
        val filtered = pool.filter { item ->
            val hay = FastTextTables.stripDiacriticsFast("${item.label} ${item.keywords}".lowercase(Locale.ROOT))
            val matchQ = rawQ.isEmpty() || hay.contains(rawQ) || item.emoji.contains(query.trim())
            val matchCat = catQ.isEmpty() || catQ == "all" || when (catQ) {
                "context", "smart" -> true
                "laugh" -> hay.contains("cuoi") || hay.contains("laugh") || hay.contains("joy") || hay.contains("rofl") || hay.contains("grin") || hay.contains("clown") || hay.contains("hai")
                "love" -> hay.contains("yeu") || hay.contains("tim") || hay.contains("love") || hay.contains("heart") || hay.contains("kiss") || hay.contains("hug") || hay.contains("hoa")
                "animal" -> hay.contains("meo") || hay.contains("cho") || hay.contains("cat") || hay.contains("dog") || hay.contains("animal") || hay.contains("bear") || hay.contains("rabbit") || hay.contains("butterfly") || hay.contains("gau") || hay.contains("tho") || hay.contains("ech")
                "party" -> hay.contains("tiec") || hay.contains("chuc") || hay.contains("party") || hay.contains("fire") || hay.contains("sparkle") || hay.contains("star") || hay.contains("cake") || hay.contains("gift") || hay.contains("tet")
                "greet" -> hay.contains("chao") || hay.contains("cam") || hay.contains("wave") || hay.contains("clap") || hay.contains("thumb") || hay.contains("pray") || hay.contains("ok") || hay.contains("chot")
                else -> hay.contains(catQ)
            }
            matchQ && matchCat
        }
        val ranked = if ((catQ == "context" || catQ == "smart") && ctxNorm.length >= 2) {
            val matchedCtx = ArrayList<AnimatedNotoGif>()
            val rest = ArrayList<AnimatedNotoGif>(filtered.size)
            val predictedEmoji = VietnameseDictionary.predictEmoji("", contextWord)
            for (item in filtered) {
                val hay = FastTextTables.stripDiacriticsFast("${item.label} ${item.keywords}".lowercase(Locale.ROOT))
                if (hay.contains(ctxNorm) || (predictedEmoji != null && item.emoji == predictedEmoji)) {
                    matchedCtx.add(item)
                } else {
                    rest.add(item)
                }
            }
            matchedCtx + rest
        } else {
            filtered
        }
        if (shuffleSeed == 0 || ranked.size <= 4) return ranked
        val offset = ((shuffleSeed * 23) and 0x7FFFFFFF) % ranked.size
        return ranked.drop(offset) + ranked.take(offset)
    }

    /**
     * Đồng bộ danh mục chính thức 500+ GIF động Google Noto (cache đĩa 24h, không cần API key).
     * Tự dừng ngay khi `allowNetwork == false` (Ngoại tuyến / Chế độ thi).
     */
    suspend fun syncNotoCatalogIfNeeded(context: Context, allowNetwork: Boolean): Int = withContext(Dispatchers.IO) {
        if (syncedNotoGifs != null) return@withContext syncedNotoGifs!!.size
        val manifestFile = File(cacheDir(context, "meta"), "noto_api_v1.json")
        var rawJson: String? = null
        val fresh = manifestFile.exists() &&
            manifestFile.length() > 1000L &&
            (System.currentTimeMillis() - manifestFile.lastModified()) < NOTO_MANIFEST_TTL_MS
        if (fresh) {
            rawJson = runCatching { manifestFile.readText(StandardCharsets.UTF_8) }.getOrNull()
        }
        if (rawJson == null && allowNetwork) {
            val bytes = downloadSemaphore.withPermit { downloadBytes(NOTO_MANIFEST_URL) }
            if (bytes != null && bytes.size > 1000) {
                writeAtomic(manifestFile, bytes)
                rawJson = String(bytes, StandardCharsets.UTF_8)
            }
        }
        if (rawJson == null && manifestFile.exists()) {
            rawJson = runCatching { manifestFile.readText(StandardCharsets.UTF_8) }.getOrNull()
        }
        if (rawJson != null) {
            val parsed = parseNotoApiJson(rawJson)
            if (parsed.size > animatedNotoGifs.size) {
                syncedNotoGifs = parsed
                catalogRev.incrementAndGet()
                return@withContext parsed.size
            }
        }
        animatedNotoGifs.size
    }

    internal fun parseNotoApiJson(rawJson: String): List<AnimatedNotoGif> = runCatching {
        val root = JSONObject(rawJson)
        val icons = root.optJSONArray("icons") ?: return@runCatching animatedNotoGifs
        val curatedByCp = animatedNotoGifs.associateBy { it.codepointHex.lowercase(Locale.ROOT) }
        val out = ArrayList<AnimatedNotoGif>(icons.length() + 32)
        val seen = HashSet<String>(icons.length() * 2)
        // Put curated Vietnamese-labeled GIFs first so top rows feel natural immediately
        for (c in animatedNotoGifs) {
            if (seen.add(c.codepointHex.lowercase(Locale.ROOT))) out.add(c)
        }
        for (i in 0 until icons.length()) {
            val obj = icons.optJSONObject(i) ?: continue
            val cp = obj.optString("codepoint").trim().lowercase(Locale.ROOT)
            if (cp.isEmpty() || !seen.add(cp)) continue
            if (curatedByCp.containsKey(cp)) continue
            val emojiStr = codepointHexToEmoji(cp)
            if (emojiStr.isEmpty()) continue
            val tagsArr = obj.optJSONArray("tags")
            val tags = buildList {
                if (tagsArr != null) {
                    for (t in 0 until tagsArr.length()) {
                        val s = tagsArr.optString(t).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val label = tags.firstOrNull()?.removePrefix(":")?.removeSuffix(":")?.replace('_', ' ')
                ?.replaceFirstChar { it.uppercase(Locale.ROOT) }
                ?: emojiStr
            val kw = tags.joinToString(" ") { it.replace(':', ' ').replace('_', ' ') }
            out.add(
                AnimatedNotoGif(
                    id = "noto_$cp",
                    codepointHex = cp,
                    emoji = emojiStr,
                    label = label.take(18),
                    keywords = kw
                )
            )
        }
        out
    }.getOrDefault(animatedNotoGifs)

    private fun codepointHexToEmoji(cpHex: String): String {
        val parts = cpHex.split('_')
        val sb = StringBuilder(parts.size * 2)
        for (p in parts) {
            val code = p.toIntOrNull(16) ?: continue
            sb.append(Character.toChars(code))
        }
        return sb.toString()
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
        val urls = ArrayList<String>(16)
        // 1. Exact verified Google CDN URL from our 113,687-pair index (0% 404!)
        ExpressionAssetStore.resolveVerifiedKitchen(left, right)?.let { (resolvedL, resolvedR, verifiedDate) ->
            urls.add("https://www.gstatic.com/android/keyboard/emojikitchen/$verifiedDate/$resolvedL/${resolvedL}_$resolvedR.png")
        }
        val a = emojiToKitchenCodepoint(left)
        val b = emojiToKitchenCodepoint(right)
        if (a.isEmpty() || b.isEmpty()) return urls
        val dates = if (preferredDate != null) {
            (listOf(preferredDate) + KITCHEN_DATES).distinct()
        } else {
            KITCHEN_DATES
        }
        for (d in dates) {
            val u1 = "https://www.gstatic.com/android/keyboard/emojikitchen/$d/$a/${a}_$b.png"
            if (u1 !in urls) urls.add(u1)
            if (a != b) {
                val u2 = "https://www.gstatic.com/android/keyboard/emojikitchen/$d/$b/${b}_$a.png"
                if (u2 !in urls) urls.add(u2)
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
            downloadSemaphore.withPermit {
                for (url in urls.take(5)) {
                    val bytes = downloadBytes(url)
                    if (bytes != null && bytes.size > 200) {
                        writeAtomic(dst, bytes)
                        trimCacheLru(safeCacheRoot(context))
                        return@withContext dst
                    }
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
        val bytes = downloadSemaphore.withPermit { downloadBytes(item.gifUrl) }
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
 * Tiện ích biến đổi chữ chuẩn tiếng Việt & 23 kiểu chữ Unicode hoạt động trực tiếp khi gõ.
 * Tách NFD (ký tự gốc + dấu tổ hợp) để chữ tiếng Việt có dấu (á, ệ, ờ, đ...) vẫn đổi kiểu mượt
 * và không bị ô vuông lỗi font trên mọi máy Android.
 */
object TextTransformTools {

    private val viLocale = Locale.forLanguageTag("vi-VN")

    enum class UnicodeStyle(val label: String, val sample: String) {
        BOLD("Đậm cổ điển", "𝐁𝐨𝐥𝐝"),
        SANS_BOLD("Đậm hiện đại", "𝗕𝗼𝗹𝗱"),
        ITALIC("Nghiêng cổ điển", "𝐼𝑡𝑎𝑙𝑖𝑐"),
        SANS_ITALIC("Nghiêng hiện đại", "𝘐𝘵𝘢𝘭𝘪𝘤"),
        BOLD_ITALIC("Đậm nghiêng", "𝑩𝒐𝒍𝒅"),
        SANS_BOLD_ITALIC("Đậm nghiêng Sans", "𝘽𝙤𝙡𝙙"),
        SCRIPT_BOLD("Thư pháp đậm", "𝓑𝓸𝓵𝓭"),
        SCRIPT("Viết tay", "𝒮𝒸𝓇𝒾𝓅𝓉"),
        FRAKTUR_BOLD("Gothic đậm", "𝕲𝖔𝖙𝖍𝖎𝖈"),
        FRAKTUR("Gothic cổ", "𝔊𝔬𝔱𝔥𝔦𝔠"),
        DOUBLE_STRUCK("Nét đôi", "𝔻𝕠𝕦𝕓𝕝𝕖"),
        SMALL_CAPS("Chữ hoa nhỏ", "ꜱᴍᴀʟʟ"),
        MONO("Máy chữ", "𝙼𝚘𝚗𝚘"),
        FULLWIDTH("Rộng kiểu Nhật", "Ｆｕｌｌ"),
        SUPERSCRIPT("Chữ nhỏ trên", "ˢᵘᵖᵉʳ"),
        UPSIDE_DOWN("Lộn ngược", "uʍop"),
        CIRCLED("Vòng tròn", "ⓒⓘⓡⓒⓛⓔ"),
        CIRCLED_FILLED("Tròn đặc", "🅒🅘🅡🅒🅛🅔"),
        SQUARED("Ô vuông", "🅂🅀🅄🄰🅁🄴"),
        SQUARED_FILLED("Vuông đặc", "🆂🆀🆄🅰🆁🅴"),
        STRIKE("Gạch ngang", "G̶ạ̶c̶h̶"),
        UNDERLINE("Gạch chân", "G̲ạ̲c̲h̲"),
        SLASH("Gạch chéo", "G̷ạ̷c̷h̷")
    }

    enum class WrapPair(val label: String, val open: String, val close: String) {
        QUOTES("“…”", "\"", "\""),
        PARENS("(…)", "(", ")"),
        BRACKETS("[…]", "[", "]"),
        BACKTICKS("`…`", "`", "`")
    }

    private const val SMALL_CAPS_LOWER = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ"
    private const val SUPER_LOWER = "ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖᵠʳˢᵗᵘᵛʷˣʸᶻ"
    private const val SUPER_UPPER = "ᴬᴮᶜᴰᴱᶠᴳᴴᴵᴶᴷᴸᴹᴺᴼᴾᵠᴿˢᵀᵁⱽᵂˣʸᶻ"
    private const val SUPER_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    private const val FLIP_LOWER = "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz"
    private const val FLIP_UPPER = "∀qƆpƎℲפHIſʞ˥WNOԀQɹS┴∩ΛMX⅄Z"
    private const val FLIP_DIGITS = "0ƖᄅƐㄣϛ9ㄥ86"
    private const val FILLED_CIRCLED_DIGITS = "⓿❶❷❸❹❺❻❼❽❾"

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
        when (style) {
            UnicodeStyle.STRIKE -> return applyCombiningOverlay(text, '\u0336')
            UnicodeStyle.UNDERLINE -> return applyCombiningOverlay(text, '\u0332')
            UnicodeStyle.SLASH -> return applyCombiningOverlay(text, '\u0337')
            UnicodeStyle.UPSIDE_DOWN -> {
                val mapped = buildList(text.length) {
                    for (ch in text) add(mapUpsideDown(ch))
                }
                return mapped.asReversed().joinToString("")
            }
            else -> Unit
        }
        return buildString(text.length * 2) {
            for (ch in text) {
                append(mapCharWithVietnameseNfd(ch, style))
            }
        }
    }

    private fun applyCombiningOverlay(text: String, mark: Char): String = buildString(text.length * 2) {
        for (ch in text) {
            append(ch)
            if (!ch.isWhitespace() && Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                append(mark)
            }
        }
    }

    private fun mapCharWithVietnameseNfd(ch: Char, style: UnicodeStyle): String {
        if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9') {
            return mapAsciiChar(ch, style)
        }
        // Vietnamese đ / Đ doesn't decompose in NFD — style base d/D + combining stroke overlay
        if (ch == 'đ' || ch == 'Đ') {
            val base = mapAsciiChar(if (ch == 'Đ') 'D' else 'd', style)
            return "$base\u0335"
        }
        if (style == UnicodeStyle.FULLWIDTH && ch.code in 0x21..0x7E) {
            return (0xFF00 + (ch.code - 0x20)).toChar().toString()
        }
        // Preserve Vietnamese diacritics via NFD decomposition (e.g. 'ệ' -> 'e' + circumflex + dot below)
        if (ch.code >= 0xC0) {
            val nfd = java.text.Normalizer.normalize(ch.toString(), java.text.Normalizer.Form.NFD)
            if (nfd.length >= 2) {
                val base = nfd[0]
                if (base in 'A'..'Z' || base in 'a'..'z') {
                    val styledBase = mapAsciiChar(base, style)
                    return if (style == UnicodeStyle.CIRCLED ||
                        style == UnicodeStyle.CIRCLED_FILLED ||
                        style == UnicodeStyle.SQUARED ||
                        style == UnicodeStyle.SQUARED_FILLED
                    ) {
                        // Enclosed glyphs look cleaner with diacritic attached only if non-enclosed; keep diacritic for legibility
                        styledBase + nfd.substring(1)
                    } else {
                        styledBase + nfd.substring(1)
                    }
                }
            }
        }
        return ch.toString()
    }

    private fun mapUpsideDown(ch: Char): String {
        val base = when {
            ch in 'a'..'z' -> return FLIP_LOWER[ch - 'a'].toString()
            ch in 'A'..'Z' -> return FLIP_UPPER[ch - 'A'].toString()
            ch in '0'..'9' -> return FLIP_DIGITS[ch - '0'].toString()
            ch == '?' -> return "¿"
            ch == '!' -> return "¡"
            ch == '.' -> return "˙"
            ch == ',' -> return "'"
            ch == '\'' -> return ","
            ch == '(' -> return ")"
            ch == ')' -> return "("
            ch == '[' -> return "]"
            ch == ']' -> return "["
            ch == '{' -> return "}"
            ch == '}' -> return "{"
            ch == 'đ' -> 'd'
            ch == 'Đ' -> 'D'
            ch.code >= 0xC0 -> {
                val nfd = java.text.Normalizer.normalize(ch.toString(), java.text.Normalizer.Form.NFD)
                nfd.firstOrNull() ?: ch
            }
            else -> return ch.toString()
        }
        return when (base) {
            in 'a'..'z' -> FLIP_LOWER[base - 'a'].toString()
            in 'A'..'Z' -> FLIP_UPPER[base - 'A'].toString()
            else -> ch.toString()
        }
    }

    private fun cp(codePoint: Int): String = String(Character.toChars(codePoint))

    private fun mapAsciiChar(ch: Char, style: UnicodeStyle): String {
        val code = ch.code
        return when (style) {
            UnicodeStyle.BOLD -> when (ch) {
                in 'A'..'Z' -> cp(0x1D400 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D41A + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7CE + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SANS_BOLD -> when (ch) {
                in 'A'..'Z' -> cp(0x1D5D4 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D5EE + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7EC + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.ITALIC -> when (ch) {
                in 'A'..'Z' -> cp(0x1D434 + (code - 'A'.code))
                'h' -> "\u210E"
                in 'a'..'z' -> cp(0x1D44E + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SANS_ITALIC -> when (ch) {
                in 'A'..'Z' -> cp(0x1D608 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D622 + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.BOLD_ITALIC -> when (ch) {
                in 'A'..'Z' -> cp(0x1D468 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D482 + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7CE + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SANS_BOLD_ITALIC -> when (ch) {
                in 'A'..'Z' -> cp(0x1D63C + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D656 + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7EC + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SCRIPT_BOLD -> when (ch) {
                in 'A'..'Z' -> cp(0x1D4D0 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D4EA + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7CE + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SCRIPT -> when (ch) {
                'B' -> "\u212C"
                'E' -> "\u2130"
                'F' -> "\u2131"
                'H' -> "\u210B"
                'I' -> "\u2110"
                'L' -> "\u2112"
                'M' -> "\u2133"
                'R' -> "\u211B"
                'e' -> "\u212F"
                'g' -> "\u210A"
                'o' -> "\u2134"
                in 'A'..'Z' -> cp(0x1D49C + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D4B6 + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.FRAKTUR_BOLD -> when (ch) {
                in 'A'..'Z' -> cp(0x1D56C + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D586 + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7CE + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.FRAKTUR -> when (ch) {
                'C' -> "\u212D"
                'H' -> "\u210C"
                'I' -> "\u2111"
                'R' -> "\u211C"
                'Z' -> "\u2128"
                in 'A'..'Z' -> cp(0x1D504 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D51E + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.DOUBLE_STRUCK -> when (ch) {
                'C' -> "\u2102"
                'H' -> "\u210D"
                'N' -> "\u2115"
                'P' -> "\u2119"
                'Q' -> "\u211A"
                'R' -> "\u211D"
                'Z' -> "\u2124"
                in 'A'..'Z' -> cp(0x1D538 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D552 + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7D8 + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SMALL_CAPS -> when (ch) {
                in 'a'..'z' -> SMALL_CAPS_LOWER[ch - 'a'].toString()
                else -> ch.toString()
            }
            UnicodeStyle.MONO -> when (ch) {
                in 'A'..'Z' -> cp(0x1D670 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1D68A + (code - 'a'.code))
                in '0'..'9' -> cp(0x1D7F6 + (code - '0'.code))
                else -> ch.toString()
            }
            UnicodeStyle.FULLWIDTH -> when (ch) {
                in 'A'..'Z' -> (0xFF21 + (code - 'A'.code)).toChar().toString()
                in 'a'..'z' -> (0xFF41 + (code - 'a'.code)).toChar().toString()
                in '0'..'9' -> (0xFF10 + (code - '0'.code)).toChar().toString()
                else -> ch.toString()
            }
            UnicodeStyle.SUPERSCRIPT -> when (ch) {
                in 'a'..'z' -> SUPER_LOWER[ch - 'a'].toString()
                in 'A'..'Z' -> SUPER_UPPER[ch - 'A'].toString()
                in '0'..'9' -> SUPER_DIGITS[ch - '0'].toString()
                else -> ch.toString()
            }
            UnicodeStyle.CIRCLED -> when (ch) {
                in 'A'..'Z' -> cp(0x24B6 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x24D0 + (code - 'a'.code))
                '0' -> "⓪"
                in '1'..'9' -> cp(0x2460 + (code - '1'.code))
                else -> ch.toString()
            }
            UnicodeStyle.CIRCLED_FILLED -> when (ch) {
                in 'A'..'Z' -> cp(0x1F150 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1F150 + (code - 'a'.code))
                in '0'..'9' -> FILLED_CIRCLED_DIGITS[ch - '0'].toString()
                else -> ch.toString()
            }
            UnicodeStyle.SQUARED -> when (ch) {
                in 'A'..'Z' -> cp(0x1F130 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1F130 + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.SQUARED_FILLED -> when (ch) {
                in 'A'..'Z' -> cp(0x1F170 + (code - 'A'.code))
                in 'a'..'z' -> cp(0x1F170 + (code - 'a'.code))
                else -> ch.toString()
            }
            UnicodeStyle.STRIKE -> "$ch\u0336"
            UnicodeStyle.UNDERLINE -> "$ch\u0332"
            UnicodeStyle.SLASH -> "$ch\u0337"
            UnicodeStyle.UPSIDE_DOWN -> mapUpsideDown(ch)
        }
    }

    fun countWordsAndChars(selected: String): Pair<Int, Int> {
        if (selected.isEmpty()) return 0 to 0
        val words = selected.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        return words to selected.length
    }
}
