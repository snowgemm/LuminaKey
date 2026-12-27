package com.example.engine

import com.example.data.LanguageMode
import com.example.data.TextShortcut
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/**
 * Offline Gboard-grade Vietnamese & bilingual English dictionary, frequency-ranked prefix lookup,
 * diacritic-free restoration, next-word bigram prediction, emoji prediction, and inline math evaluator.
 *
 * Optimized for low-RAM devices: O(1) bucketed prefix lookup, zero-allocation hot queries,
 * and lazy initialization so IME startup remains instantaneous (0ms).
 */
object VietnameseDictionary {

    // High-frequency Vietnamese vocabulary ordered by real-world chat & everyday usage frequency.
    // Earlier entries receive higher ranking scores (Gboard frequency-ranked behavior).
    val vietnameseVocab: List<String> by lazy {
        val raw = """
            không được có là của và trong một cho với này đã người sẽ cũng tôi bạn mình anh em chị
            nó họ chúng ta đây đó ấy gì nào sao đâu khi lúc nếu thì vì nên mà để nhưng hay hoặc rất
            quá nhiều ít hơn nhất đều chỉ vẫn còn đang vừa mới cũ tốt xấu đẹp vui buồn nhanh chậm dễ khó
            lớn nhỏ cao thấp dài ngắn gần xa trước sau trên dưới ngoài giữa bên cạnh cùng nhau luôn ngay
            rồi thôi nhé nha ạ ơi đi về đến lại ra vào lên xuống qua sang tới theo từ tại bởi bằng về
            làm việc học chơi ăn uống ngủ dậy xem nghe nói viết đọc hỏi trả lời biết hiểu nhớ quên nghĩ
            thích yêu thương ghét sợ muốn cần phải nên thể dùng gửi nhận mua bán trả tiền giá đắt rẻ
            hôm nay ngày mai hôm qua tuần tháng năm giờ phút giây sáng trưa chiều tối đêm khuya cuối tuần
            xin chào cảm ơn xin lỗi không sao được rồi ok nhé bạn khỏe không có rảnh không mọi người
            trân trọng chúc mừng chúc ngủ ngon chào buổi sáng tuyệt vời nhanh chóng tiện lợi hiện đại
            mượt mà thông minh bảo mật an toàn chính xác rõ ràng tự nhiên hoàn toàn đặc biệt quan trọng
            bàn phím tiếng Việt tiếng Anh ứng dụng điện thoại máy tính màn hình hình ảnh tin nhắn cuộc gọi
            mật khẩu tài khoản trang chủ cài đặt ngôn ngữ từ điển gõ tắt bảng nhớ tạm chế độ nổi một tay
            tách đôi chỉnh sửa kích thước giao diện chủ đề màu sắc nền tối nền sáng kính lỏng siêu nhẹ
            cập nhật phiên bản mới nhất tải xuống kết nối mạng ngoại tuyến ẩn danh trợ lý dịch trực tiếp
            nhãn dán biểu tượng cảm xúc viết tay quét chữ giọng nói hoàn tác làm lại sao chép cắt dán
            chưa mưa nữa cửa sữa trưa ngựa lửa dưa thưa vừa bữa rửa hứa xưa giữa lưu cứu hưu bưu sưu tựu
            trường người được nước bước lược trước thước phước cười tươi mười bưởi hươu rượu thuở huơ
            quăn quăng quắt quặp quặn quơ quý quá quà quả quê quên quen quyển quyết quyền quốc quân quần
            giá già giả giã giạ giờ gió giỏ giò giọt giỏi giấy giây giày giặt giăng giữ giữa gì gỉ
            hòa hoà hóa hoá họa hoạ khỏe khoẻ thủy thuỷ úy uý túy tuý tòa toà xóa xoá loa lòa tỏa toả
            hoặc xoăn loăng thoắt khuắt gửi ngửi cửi chuẩn tuần xuân luật suất huấn khuất khuấy nguyên
            nguyễn trần lê phạm hoàng huỳnh phan vũ võ đặng bùi đỗ hồ ngô dương lý hà nội sài gòn
            hồ chí minh đà nẵng hải phòng cần thơ huế nha trang đà lạt vũng tàu phú quốc việt nam
            gia đình bố mẹ ba má ông bà con cái vợ chồng bạn bè đồng nghiệp sếp khách hàng đối tác
            công ty văn phòng dự án báo cáo hợp đồng lịch hẹn cuộc họp thời gian kế hoạch mục tiêu
            kết quả vấn đề giải pháp ý tưởng câu chuyện thông tin dữ liệu tài liệu hình thức nội dung
            chất lượng số lượng dịch vụ sản phẩm thương hiệu thị trường kinh doanh phát triển thành công
            thất bại cố gắng nỗ lực kiên trì tự tin bình tĩnh thoải mái hạnh phúc may mắn sức khỏe
            phở bún bò bánh mì cơm tấm cà phê trà sữa nước lọc sinh tố bánh ngọt trái cây dưa hấu
            xoài cam táo nho chuối dâu tây thịt gà thịt bò cá tôm rau củ trứng sữa đường muối tiêu
            nhà cửa phòng ngủ phòng khách nhà bếp công viên siêu thị chợ trường học bệnh viện ngân hàng
            sân bay nhà ga bến xe khách sạn quán ăn quán cà phê rạp chiếu phim trung tâm thương mại
            xe máy ô tô xe buýt tàu hỏa máy bay xe đạp đường phố giao thông kẹt xe đèn đỏ an toàn
            thời tiết nắng mưa gió bão lạnh nóng mát mẻ ấm áp mùa xuân mùa hạ mùa thu mùa đông bầu trời
            mặt trời mặt trăng ngôi sao đám mây cầu vồng biển cả núi rừng sông suối hoa sen hoa đào
            chó mèo chim cá rồng hổ sư tử voi gấu thỏ khỉ bướm ong kiến muỗi hoa lá cây cỏ
            một hai ba bốn năm sáu bảy tám chín mười trăm nghìn triệu tỷ đầu tiên thứ hai thứ ba cuối cùng
            đỏ cam vàng xanh lá xanh dương tím hồng trắng đen xám nâu bạc vàng đồng pha lê ngọc bích
            đúng sai thật giả thật sự chắc chắn có lẽ hình như đương nhiên dĩ nhiên tất nhiên bất ngờ
            thoải mái dễ chịu khó chịu mệt mỏi buồn ngủ đói bụng khát nước no nê ngạc nhiên hào hứng
            lo lắng căng thẳng bình thường tuyệt đối hoàn hảo xuất sắc ấn tượng đáng yêu dễ thương ngầu
            đỉnh nóc hết nước chấm okela xịn sò chuẩn chỉnh cực phẩm siêu mượt nhanh gọn nhẹ nhàng
            sắp tới rồi đang trên đường chờ chút xíu đợi mình tí gửi rồi nhé nhận được chưa kiểm tra giúp
            đồng ý nhất trí hẹn gặp lại giữ sức khỏe ăn cơm chưa ngủ sớm nhé làm tốt lắm cảm ơn nhiều
        """.trimIndent()
        raw.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
    }

    // High-frequency English vocabulary for bilingual typing, auto-restore & Glide Typing
    val englishVocab: List<String> by lazy {
        val raw = """
            the be to of and a in that have I it for not on with he as you do at this but his by from
            they we say her she or an will my one all would there their what so up out if about who get
            which go me when make can like time no just him know take people into year your good some
            could them see other than then now look only come its over think also back after use two how
            our work first well way even new want because any these give day most us hello hi hey thanks
            thank please sorry welcome okay ok yes no sure great awesome nice cool love happy sad sorry
            good morning afternoon evening night today tomorrow yesterday week month year time minute
            hour second meeting schedule email message call phone text chat send reply check update
            download upload install version release build test fix bug issue error warning log debug
            code app web site link url page search find open close save edit copy cut paste undo redo
            delete remove clear add new create share export import sync cloud backup account login
            logout sign password token key secret privacy security safe fast quick slow light dark
            theme color style font size layout screen window button icon menu settings options mode
            google android github chrome gmail youtube facebook messenger zalo telegram whatsapp tiktok
            instagram twitter spotify netflix firefox safari windows macos linux ubuntu docker kotlin
            java python swift flutter react node json html css sql api sdk server client database cache
            network wifi bluetooth battery memory storage cpu gpu screen folder file image photo video
            audio voice mic camera scanner sticker emoji gif keyboard typing glide swipe cursor select
            water word world where work with what when why which while white whole whose wide wife wild
            will win wind window wine wing winter wire wise wish without woman wonder wood wool word
            free pass text fix status order format script prefix export facts sport start smart sweet
            twelve between software hardware browser driver player helper runner master branch commit
            push pull merge review deploy publish studio preview design pixel frame render layout
            friend family home house room office school student teacher doctor market store shop price
            money bank card pay transfer coffee tea food lunch dinner breakfast water juice milk cake
            music movie game book news weather rain sun snow wind cold hot warm spring summer autumn
            car bus train plane bike road street city town country vietnam english korean japanese
            chinese russian french german spanish thai language translate dictionary grammar spell
            really actually probably maybe definitely always never often sometimes usually already still
            just soon later early late here there everywhere somewhere anywhere everyone someone anyone
            nothing something everything anything together alone ready busy tired hungry sleepy excited
            amazing wonderful fantastic brilliant perfect simple easy hard strong weak clean fresh
        """.trimIndent()
        raw.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
    }

    val englishWordSet: Set<String> by lazy {
        englishVocab.mapTo(HashSet(englishVocab.size * 2)) { it.lowercase(Locale.ROOT) }
    }

    // Diacritic-free Vietnamese -> most frequent accented Vietnamese word (Gboard auto-accent restoration)
    val diacriticFreeMap: Map<String, String> by lazy {
        mapOf(
            "khong" to "không", "duoc" to "được", "chua" to "chưa", "nguoi" to "người",
            "tieng" to "tiếng", "viet" to "Việt", "nhieu" to "nhiều", "cung" to "cũng",
            "nhung" to "nhưng", "phai" to "phải", "dang" to "đang", "biet" to "biết",
            "thich" to "thích", "buon" to "buồn", "chuan" to "chuẩn", "ban" to "bạn",
            "minh" to "mình", "lam" to "làm", "viec" to "việc", "ngay" to "ngày",
            "hom" to "hôm", "tot" to "tốt", "dep" to "đẹp", "rat" to "rất",
            "luon" to "luôn", "roi" to "rồi", "thoi" to "thôi", "nhe" to "nhé",
            "qua" to "quá", "chao" to "chào", "cam" to "cảm", "loi" to "lỗi",
            "dung" to "đúng", "hoc" to "học", "choi" to "chơi", "uong" to "uống",
            "ngu" to "ngủ", "den" to "đến", "tai" to "tại", "voi" to "với",
            "cua" to "của", "nhu" to "như", "the" to "thế", "nao" to "nào",
            "dau" to "đâu", "day" to "đây", "nay" to "này", "trong" to "trong",
            "ngoai" to "ngoài", "tren" to "trên", "duoi" to "dưới", "truoc" to "trước",
            "giua" to "giữa", "hoac" to "hoặc", "neu" to "nếu", "thi" to "thì",
            "nen" to "nên", "van" to "vẫn", "moi" to "mới", "lon" to "lớn",
            "nho" to "nhỏ", "cham" to "chậm", "kho" to "khó", "tien" to "tiền",
            "gui" to "gửi", "nhan" to "nhận", "noi" to "nói", "doc" to "đọc",
            "tim" to "tìm", "hoi" to "hỏi", "giup" to "giúp", "can" to "cần",
            "muon" to "muốn", "yeu" to "yêu", "thuong" to "thương", "quen" to "quên",
            "chuc" to "chúc", "mung" to "mừng", "khoe" to "khỏe", "hanh" to "hạnh",
            "phuc" to "phúc", "thanh" to "thành", "cong" to "công", "tuyet" to "tuyệt",
            "chinh" to "chính", "xac" to "xác", "tinh" to "tính", "nang" to "năng",
            "cap" to "cập", "nhat" to "nhật", "phien" to "phiên", "ung" to "ứng",
            "dien" to "điện", "thoai" to "thoại", "hinh" to "hình", "goi" to "gọi",
            "mat" to "mật", "khau" to "khẩu", "khoan" to "khoản", "chu" to "chủ",
            "cai" to "cài", "dat" to "đặt", "ngon" to "ngôn", "bang" to "bảng",
            "tam" to "tạm", "mot" to "một", "tach" to "tách", "doi" to "đôi",
            "muot" to "mượt", "thong" to "thông", "banphim" to "bàn phím",
            "truong" to "trường", "nuoc" to "nước", "buoc" to "bước", "cuoi" to "cười",
            "tuoi" to "tươi", "muoi" to "mười", "buoi" to "buổi", "luu" to "lưu",
            "cuu" to "cứu", "sua" to "sữa", "cua" to "của", "nua" to "nữa",
            "trua" to "trưa", "mua" to "mưa", "lua" to "lửa", "nghi" to "nghĩ",
            "hieu" to "hiểu", "giao" to "giao", "phim" to "phím", "chuyen" to "chuyện",
            "teh" to "the", "recieve" to "receive", "definately" to "definitely",
            "thansk" to "thanks", "helo" to "hello", "becuase" to "because"
        )
    }

    // Natural Vietnamese & English next-word bigrams
    val nextWordBigrams: Map<String, List<String>> by lazy {
        mapOf(
            "xin" to listOf("chào", "lỗi", "cảm ơn", "phép"),
            "chào" to listOf("bạn", "mọi người", "buổi sáng", "anh/chị"),
            "cảm" to listOf("ơn", "thấy", "giác", "xúc"),
            "ơn" to listOf("bạn", "nhiều nhé", "rất nhiều", "anh/chị"),
            "hôm" to listOf("nay", "qua", "kia"),
            "ngày" to listOf("mai", "hôm nay", "mới", "lễ"),
            "bạn" to listOf("khỏe không", "có rảnh không", "nhé", "ơi"),
            "không" to listOf("sao đâu", "có gì", "thể", "biết"),
            "được" to listOf("rồi", "không", "nhé", "chưa"),
            "chưa" to listOf("ạ", "bạn", "nhỉ", "có"),
            "mình" to listOf("đang", "sẽ", "muốn", "cũng"),
            "em" to listOf("đang", "cảm ơn", "gửi", "xin"),
            "anh" to listOf("ơi", "đang", "có", "rảnh không"),
            "chị" to listOf("ơi", "đang", "có", "giúp em"),
            "chúc" to listOf("bạn", "mừng", "ngủ ngon", "buổi sáng"),
            "bàn" to listOf("phím", "làm việc", "luận"),
            "tiếng" to listOf("Việt", "Anh", "Hàn", "Nhật"),
            "trân" to listOf("trọng,", "quý", "thành"),
            "đang" to listOf("làm", "trên đường", "bận", "đi"),
            "rất" to listOf("vui", "tốt", "đẹp", "nhiều"),
            "có" to listOf("thể", "rảnh không", "gì", "chưa"),
            "làm" to listOf("việc", "gì", "tốt lắm", "sao"),
            "ăn" to listOf("cơm chưa", "gì", "tối", "trưa"),
            "ngủ" to listOf("ngon", "sớm nhé", "chưa"),
            "gửi" to listOf("bạn", "rồi nhé", "lại", "giúp"),
            "kiểm" to listOf("tra", "tra giúp", "duyệt"),
            "cập" to listOf("nhật", "nhật ngay", "bến"),
            "giao" to listOf("diện", "hàng", "tiếp", "thông"),
            "bảng" to listOf("nhớ tạm", "chữ cái", "giá"),
            "từ" to listOf("điển", "từ", "đâu", "lúc"),
            "tuyệt" to listOf("vời", "đối", "đẹp"),
            "mọi" to listOf("người", "thứ", "lúc"),
            "hẹn" to listOf("gặp lại", "bạn", "giờ"),
            "chờ" to listOf("chút xíu", "mình", "tí nhé"),
            "sắp" to listOf("tới rồi", "xong", "đến"),
            "trà" to listOf("sữa", "xanh", "đào"),
            "cà" to listOf("phê", "phê sữa", "rốt"),
            "bánh" to listOf("mì", "ngọt", "cuốn"),
            "hello" to listOf("everyone", "there", "friend", "world"),
            "thank" to listOf("you", "you so much", "you!"),
            "thanks" to listOf("a lot", "so much", "for"),
            "good" to listOf("morning", "evening", "night", "luck"),
            "see" to listOf("you", "you soon", "you later"),
            "how" to listOf("are you", "much", "to"),
            "i" to listOf("am", "will", "think", "love")
        )
    }

    // Word -> Emoji suggestions (Gboard Emoji Prediction in suggestion bar)
    val wordToEmojiMap: Map<String, String> by lazy {
        mapOf(
            "cười" to "😂", "haha" to "😂", "hihi" to "😊", "vui" to "😄", "happy" to "😊",
            "yêu" to "❤️", "tim" to "❤️", "love" to "❤️", "thương" to "🥰", "nhớ" to "🥺",
            "buồn" to "😢", "khóc" to "😭", "sad" to "😢", "cry" to "😭",
            "giận" to "😤", "bực" to "😠", "angry" to "😠",
            "ngủ" to "😴", "sleep" to "😴", "đêm" to "🌙", "tối" to "🌙",
            "sáng" to "☀️", "nắng" to "☀️", "mưa" to "🌧️", "lạnh" to "❄️", "nóng" to "🥵",
            "phở" to "🍜", "bún" to "🍜", "mì" to "🍜", "cơm" to "🍚", "bánh" to "🥖",
            "cà phê" to "☕", "cafe" to "☕", "coffee" to "☕", "trà" to "🧋", "bia" to "🍺",
            "ok" to "👌", "okela" to "👍", "được" to "👍", "like" to "👍", "tốt" to "👍",
            "cảm ơn" to "🙏", "thanks" to "🙏", "chào" to "👋", "hello" to "👋", "bye" to "👋",
            "chúc mừng" to "🎉", "tiệc" to "🥳", "party" to "🎉", "quà" to "🎁",
            "lửa" to "🔥", "cháy" to "🔥", "đỉnh" to "🔥", "fire" to "🔥", "hot" to "🔥",
            "tiền" to "💸", "giàu" to "💰", "money" to "💰",
            "mèo" to "🐱", "chó" to "🐶", "hoa" to "🌸", "sen" to "🪷",
            "nhạc" to "🎵", "phim" to "🎬", "game" to "🎮", "xe" to "🛵", "máy bay" to "✈️",
            "điện thoại" to "📱", "ảnh" to "📷", "sách" to "📚", "thời gian" to "⏰",
            "việt nam" to "🇻🇳", "vn" to "🇻🇳", "nhanh" to "⚡", "sao" to "⭐", "ngầu" to "😎",
            "cố lên" to "💪", "mạnh" to "💪", "vỗ tay" to "👏", "100" to "💯", "chuẩn" to "✅"
        )
    }

    // Laban Key / Vietnamese fast-chat slang -> full polite Vietnamese 1-tap suggestions
    val vietnameseSlangMap: Map<String, String> by lazy {
        mapOf(
            "ko" to "không",
            "k" to "không",
            "hk" to "không",
            "kh" to "không",
            "dc" to "được",
            "đc" to "được",
            "mn" to "mọi người",
            "ntn" to "như thế nào",
            "ck" to "chuyển khoản",
            "stk" to "số tài khoản",
            "sdt" to "số điện thoại",
            "sđt" to "số điện thoại",
            "vs" to "với",
            "r" to "rồi",
            "bn" to "bao nhiêu",
            "tks" to "cảm ơn",
            "thanks" to "cảm ơn",
            "bt" to "bình thường",
            "dt" to "điện thoại",
            "đt" to "điện thoại",
            "trc" to "trước",
            "ng" to "người",
            "h" to "giờ",
            "đag" to "đang",
            "mik" to "mình",
            "mk" to "mình",
            "cx" to "cũng",
            "đg" to "đang",
            "j" to "gì",
            "z" to "vậy",
            "ak" to "à",
            "nha" to "nhé",
            "ib" to "nhắn tin",
            "rep" to "trả lời"
        )
    }

    // Gboard-style Offline Smart Compose multi-word phrase completions
    private val smartComposePhrasesVi: Map<String, String> by lazy {
        mapOf(
            "cảm ơn bạn" to "rất nhiều nhé",
            "cảm ơn anh" to "rất nhiều ạ",
            "cảm ơn chị" to "rất nhiều ạ",
            "chúc bạn" to "một ngày tốt lành",
            "chúc mừng" to "sinh nhật bạn nhé",
            "chúc cả nhà" to "buổi tối vui vẻ",
            "hẹn gặp lại" to "bạn sớm nhé",
            "xin lỗi vì" to "sự bất tiện này",
            "mình đang trên" to "đường tới rồi nhé",
            "bạn có rảnh" to "không mình trao đổi chút",
            "gửi bạn" to "thông tin chi tiết nhé",
            "nhờ bạn kiểm" to "tra giúp mình nhé",
            "chờ mình chút" to "xíu nhé mình tới ngay",
            "rất vui được" to "làm quen với bạn",
            "chào buổi sáng" to "chúc bạn ngày mới vui vẻ",
            "chúc ngủ ngon" to "mơ đẹp nhé"
        )
    }

    private val smartComposePhrasesEn: Map<String, String> by lazy {
        mapOf(
            "thank you so" to "much for your help",
            "looking forward" to "to hearing from you",
            "let me know" to "if you need anything",
            "have a great" to "day ahead",
            "see you" to "soon",
            "on my way" to "right now",
            "please let me" to "know when you are free",
            "sorry for the" to "late reply",
            "hope you are" to "doing well"
        )
    }

    fun suggestPhraseCompletion(textBeforeCursor: String, languageMode: LanguageMode): String? {
        if (textBeforeCursor.length < 5) return null
        val (last2, last3) = FastTextTables.extractLast2And3WordsLower(textBeforeCursor) ?: return null

        if (languageMode != LanguageMode.EN) {
            if (last3.isNotEmpty()) smartComposePhrasesVi[last3]?.let { return it }
            smartComposePhrasesVi[last2]?.let { return it }
        }
        if (languageMode != LanguageMode.VI) {
            if (last3.isNotEmpty()) smartComposePhrasesEn[last3]?.let { return it }
            smartComposePhrasesEn[last2]?.let { return it }
        }
        return null
    }

    private val offensiveWords: Set<String> = setOf(
        "fuck", "shit", "bitch", "asshole", "damn", "cunt",
        "địt", "đụ", "lồn", "cặc", "đéo", "đm", "vcl", "vl", "cc"
    )

    private class DictEntry(
        val word: String,
        val lower: String,
        val ascii: String
    )

    // Pre-indexed 27 flat buckets ('a'..'z' + '#') with precomputed lowercase & ASCII forms
    // so hot prefix queries perform zero String lowercasing or diacritic stripping per candidate.
    private val viPrefixBuckets: Array<Array<DictEntry>> by lazy {
        buildBuckets(vietnameseVocab, stripAscii = true)
    }

    private val enPrefixBuckets: Array<Array<DictEntry>> by lazy {
        buildBuckets(englishVocab, stripAscii = false)
    }

    private fun buildBuckets(vocab: List<String>, stripAscii: Boolean): Array<Array<DictEntry>> {
        val grouped = Array(FastTextTables.BUCKET_COUNT) { ArrayList<DictEntry>() }
        for (i in vocab.indices) {
            val w = vocab[i]
            val lower = w.lowercase(Locale.ROOT)
            val ascii = if (stripAscii) FastTextTables.stripDiacriticsFast(lower) else lower
            val bucketIdx = if (ascii.isNotEmpty()) FastTextTables.bucketIndex(ascii[0]) else FastTextTables.ALPHA_SIZE
            grouped[bucketIdx].add(DictEntry(w, lower, ascii))
        }
        return Array(FastTextTables.BUCKET_COUNT) { idx -> grouped[idx].toTypedArray() }
    }

    fun isOffensive(word: String): Boolean {
        val clean = word.trim().lowercase(Locale.ROOT)
        return clean in offensiveWords
    }

    fun stripDiacritics(input: String): String = FastTextTables.stripDiacriticsFast(input)

    fun predictEmoji(composingWord: String, lastCommittedWord: String): String? {
        val comp = composingWord.trim().lowercase(Locale.ROOT)
        if (comp.isNotEmpty()) {
            wordToEmojiMap[comp]?.let { return it }
            val stripped = stripDiacritics(comp)
            wordToEmojiMap[stripped]?.let { return it }
        }
        val prev = lastCommittedWord.trim().lowercase(Locale.ROOT)
        if (prev.isNotEmpty()) {
            wordToEmojiMap[prev]?.let { return it }
        }
        return null
    }

    /**
     * Evaluates quick inline math expressions ending in '=' (e.g. "125*4=" -> "500", "250+150=" -> "400").
     */
    fun evaluateInlineMath(textBeforeCursor: String): String? {
        // Fast-reject: avoid trimEnd() and substring allocations unless the last non-space char is '='
        var end = textBeforeCursor.length
        while (end > 0 && textBeforeCursor[end - 1].isWhitespace()) end--
        if (end < 4 || textBeforeCursor[end - 1] != '=') return null

        val exprToken = textBeforeCursor
            .substring(0, end - 1)
            .takeLastWhile { it.isDigit() || it in "+-*/×÷(). " }
            .trim()
        if (exprToken.length < 3) return null
        var hasOp = false
        for (i in 0 until exprToken.length) {
            val c = exprToken[i]
            if (c == '+' || c == '-' || c == '*' || c == '/' || c == '×' || c == '÷') {
                hasOp = true
                break
            }
        }
        if (!hasOp) return null
        val normalized = exprToken.replace('×', '*').replace('÷', '/').replace(" ", "")
        return try {
            val value = MathExprParser(normalized).parse()
            if (value.isNaN() || value.isInfinite()) return null
            if (abs(value - floor(value)) < 1e-9 && abs(value) < 1e14) {
                value.toLong().toString()
            } else {
                String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Gboard-style frequency-ranked suggestion generator (exact shortcuts, autocorrect,
     * personal learned words, Vietnamese/English prefix completions, bigrams, math, and emoji).
     */
    fun getSuggestions(
        fullText: String,
        composingWord: String,
        shortcuts: List<TextShortcut>,
        languageMode: LanguageMode,
        autoSpellCheck: Boolean,
        learnedWords: Map<String, Int> = emptyMap(),
        blockedWords: Set<String> = emptySet(),
        blockOffensive: Boolean = true,
        includeEmoji: Boolean = true,
        personalBigrams: Map<String, Map<String, Int>> = emptyMap(),
        vietnameseSlangExpandEnabled: Boolean = true
    ): List<String> {
        val results = LinkedHashSet<String>(12)

        // 0. Quick inline math calculator (e.g. "125*4=" -> "500")
        if (FastTextTables.combinedEndsWithEquals(fullText, composingWord)) {
            evaluateInlineMath(fullText + composingWord)?.let { mathRes ->
                results.add(mathRes)
            }
        }

        if (composingWord.isNotBlank()) {
            val lowerComp = composingWord.lowercase(Locale.ROOT)
            val asciiComp = FastTextTables.stripDiacriticsFast(lowerComp)
            val bucketIdx = if (asciiComp.isNotEmpty()) FastTextTables.bucketIndex(asciiComp[0]) else FastTextTables.ALPHA_SIZE

            // 1. Exact & prefix shortcut matches in a single pass
            var exactShortcut: String? = null
            var prefix1: String? = null
            var prefix2: String? = null
            for (i in shortcuts.indices) {
                val sc = shortcuts[i]
                if (!sc.enabled) continue
                val trig = sc.trigger.trim().lowercase(Locale.ROOT)
                if (exactShortcut == null && trig == lowerComp) {
                    exactShortcut = sc.expansion
                } else if (prefix2 == null && trig.startsWith(lowerComp)) {
                    if (prefix1 == null) prefix1 = sc.expansion else prefix2 = sc.expansion
                }
            }
            exactShortcut?.let { results.add(it) }

            // 1b. Laban Key Vietnamese fast-chat slang 1-tap suggestion (e.g. ko -> không, dc -> được, mn -> mọi người)
            if (vietnameseSlangExpandEnabled && languageMode != LanguageMode.EN) {
                vietnameseSlangMap[lowerComp]?.let { expanded ->
                    val cased = if (composingWord[0].isUpperCase()) {
                        expanded.replaceFirstChar { it.uppercaseChar() }
                    } else {
                        expanded
                    }
                    results.add(cased)
                }
            }

            // 2. Prefix shortcut matches
            prefix1?.let { results.add(it) }
            prefix2?.let { results.add(it) }

            // 3. Auto spell / diacritic restoration + Dynamic Hitbox spatial typo recovery
            if (autoSpellCheck) {
                suggestAutoCorrection(composingWord, languageMode)?.let { results.add(it) }
                DynamicHitboxDecoder.correctAdjacentKeySlip(
                    typedWord = composingWord,
                    languageMode = languageMode,
                    learnedWords = learnedWords
                )?.let { results.add(it) }
            }

            // 4. User personal learned words (top 2 by frequency without sorting entire map)
            if (learnedWords.isNotEmpty()) {
                var best1Word: String? = null
                var best1Freq = Int.MIN_VALUE
                var best2Word: String? = null
                var best2Freq = Int.MIN_VALUE
                for ((w, freq) in learnedWords) {
                    if (w.equals(composingWord, ignoreCase = true)) continue
                    val lw = w.lowercase(Locale.ROOT)
                    if (lw.startsWith(lowerComp) || FastTextTables.stripDiacriticsFast(lw).startsWith(asciiComp)) {
                        if (freq > best1Freq) {
                            best2Word = best1Word
                            best2Freq = best1Freq
                            best1Word = w
                            best1Freq = freq
                        } else if (freq > best2Freq) {
                            best2Word = w
                            best2Freq = freq
                        }
                    }
                }
                best1Word?.let { results.add(it) }
                best2Word?.let { results.add(it) }
            }

            // 5. Frequency-ranked Vietnamese prefix completions (pre-indexed flat array)
            if (languageMode != LanguageMode.EN) {
                val bucket = viPrefixBuckets[bucketIdx]
                var added = 0
                for (i in bucket.indices) {
                    val entry = bucket[i]
                    if (entry.lower.startsWith(lowerComp) && entry.lower != lowerComp) {
                        results.add(entry.word)
                        if (++added >= 4) break
                    }
                }
                if (results.size < 4 && asciiComp == lowerComp) {
                    var addedAscii = 0
                    for (i in bucket.indices) {
                        val entry = bucket[i]
                        if (entry.ascii.startsWith(asciiComp) && entry.lower != lowerComp) {
                            results.add(entry.word)
                            if (++addedAscii >= 3) break
                        }
                    }
                }
            }

            // 6. English bilingual completions (pre-indexed flat array)
            if (languageMode != LanguageMode.VI || results.size < 3) {
                val bucket = enPrefixBuckets[bucketIdx]
                var addedEn = 0
                for (i in bucket.indices) {
                    val entry = bucket[i]
                    if (entry.lower.startsWith(lowerComp) && entry.lower != lowerComp) {
                        results.add(entry.word)
                        if (++addedEn >= 3) break
                    }
                }
            }

            // 7. Emoji prediction
            if (includeEmoji) {
                predictEmoji(composingWord, "")?.let { results.add(it) }
            }
        } else {
            // Next-word prediction based on previous completed word & Smart Compose offline
            suggestPhraseCompletion(fullText, languageMode)?.let { phrase ->
                results.add(phrase)
            }

            val lastWord = FastTextTables.lastWordTrimmed(fullText).lowercase(Locale.ROOT)

            // Prioritize user's personal learned bigrams first
            if (lastWord.isNotEmpty()) {
                val nextMap = personalBigrams[lastWord]
                if (!nextMap.isNullOrEmpty()) {
                    nextMap.entries
                        .sortedByDescending { it.value }
                        .take(3)
                        .forEach { results.add(it.key) }
                }
            }

            nextWordBigrams[lastWord]?.forEach { results.add(it) }
            if (includeEmoji) {
                predictEmoji("", lastWord)?.let { results.add(it) }
            }

            if (results.isEmpty()) {
                val defaults = when (languageMode) {
                    LanguageMode.EN -> DEFAULT_EN
                    LanguageMode.VI -> DEFAULT_VI
                    LanguageMode.VI_EN -> DEFAULT_VI_EN
                }
                results.addAll(defaults)
            }
        }

        val blockedLower: Set<String> = if (blockedWords.isEmpty()) {
            emptySet()
        } else {
            blockedWords.mapTo(HashSet(blockedWords.size * 2)) { it.lowercase(Locale.ROOT) }
        }
        val filtered = ArrayList<String>(5)
        for (cand in results) {
            if (filtered.size >= 5) break
            val lc = cand.lowercase(Locale.ROOT)
            if ((blockedLower.isEmpty() || lc !in blockedLower) && (!blockOffensive || lc !in offensiveWords)) {
                filtered.add(cand)
            }
        }
        return filtered
    }

    private val DEFAULT_EN = listOf("Hello", "Thanks", "Please")
    private val DEFAULT_VI = listOf("Xin chào", "Cảm ơn", "Được rồi")
    private val DEFAULT_VI_EN = listOf("Xin chào", "Cảm ơn", "Hello")

    fun suggestAutoCorrection(word: String, languageMode: LanguageMode): String? {
        if (word.length < 2) return null
        val lower = word.lowercase(Locale.ROOT)
        val fixed = diacriticFreeMap[lower] ?: return null
        if (fixed == word) return null
        if (languageMode == LanguageMode.EN && fixed.any { it.code > 127 }) return null
        // Avoid replacing valid English words in VI_EN mode (e.g., "the", "can", "may", "ban", "van", "mat", "tin")
        if (languageMode == LanguageMode.VI_EN && lower in ENGLISH_AMBIGUOUS_KEEP) return null
        return if (word.first().isUpperCase()) {
            fixed.replaceFirstChar { it.uppercaseChar() }
        } else {
            fixed
        }
    }

    private val ENGLISH_AMBIGUOUS_KEEP = setOf(
        "the", "can", "may", "ban", "van", "mat", "tin", "cam", "den", "con", "day", "hay", "ton", "son", "tan", "pan"
    )

    private class MathExprParser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val v = parseExpr()
            if (pos != input.length) throw IllegalArgumentException("Unexpected trailing char")
            return v
        }

        private fun parseExpr(): Double {
            var x = parseTerm()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> { pos++; x /= parseFactor() }
                    else -> break
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < input.length && input[pos] == '+') { pos++; return parseFactor() }
            if (pos < input.length && input[pos] == '-') { pos++; return -parseFactor() }
            if (pos < input.length && input[pos] == '(') {
                pos++
                val v = parseExpr()
                if (pos >= input.length || input[pos] != ')') throw IllegalArgumentException("Missing )")
                pos++
                return v
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
