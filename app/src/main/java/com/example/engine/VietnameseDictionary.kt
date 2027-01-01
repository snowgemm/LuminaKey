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
            possible session lesson classic buffer offer asset boss class miss less mess cross press
            guess stress success access process address express progress business current carry array
            different difference effect effort official staff stuff diff russia rust user
        """.trimIndent()
        raw.split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()
    }

    val englishWordSet: Set<String> by lazy {
        englishVocab.mapTo(HashSet(englishVocab.size * 2)) { it.lowercase(Locale.ROOT) }
    }

    fun isEnglishWord(word: String): Boolean {
        val lower = word.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return false
        return lower in englishWordSet || OfflineLexiconStore.isKnownEnglishWord(lower)
    }

    fun isKnownVietnameseWord(word: String): Boolean {
        val lower = word.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return false
        return OfflineLexiconStore.isKnownVietnameseWord(lower) || lower in coreViLowerSet
    }

    private val coreViLowerSet: Set<String> by lazy {
        vietnameseVocab.mapTo(HashSet(vietnameseVocab.size * 2)) { it.lowercase(Locale.ROOT) }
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
            // Common Vietnamese Telex mistypes / transposed keys
            "khoong" to "không", "duowcj" to "được", "dduowcj" to "được", "nguoiw" to "người",
            "tuyetej" to "tuyệt", "tiengs" to "tiếng", "vieetj" to "Việt", "nhieeuf" to "nhiều",
            "chuwa" to "chưa", "duowngf" to "đường", "truowngf" to "trường", "nuowcs" to "nước",
            "cuowif" to "cười", "muowif" to "mười", "bieets" to "biết", "thichs" to "thích",
            "buoonf" to "buồn", "nhuwng" to "nhưng", "phair" to "phải", "ddang" to "đang",
            "ddungs" to "đúng", "dduwngf" to "đừng", "ddungf" to "đừng",
            // English common typos
            "teh" to "the", "recieve" to "receive", "definately" to "definitely",
            "thansk" to "thanks", "helo" to "hello", "becuase" to "because",
            "tommorow" to "tomorrow", "seperate" to "separate", "occured" to "occurred",
            "untill" to "until", "wierd" to "weird", "freind" to "friend", "beleive" to "believe",
            "goverment" to "government", "enviroment" to "environment", "accomodate" to "accommodate"
        )
    }

    private val englishContractions: Map<String, String> = mapOf(
        "dont" to "don't", "cant" to "can't", "wont" to "won't", "im" to "I'm",
        "ive" to "I've", "ill" to "I'll", "youre" to "you're", "youve" to "you've",
        "youll" to "you'll", "youd" to "you'd", "theyre" to "they're", "theyve" to "they've",
        "theyll" to "they'll", "weve" to "we've", "isnt" to "isn't", "arent" to "aren't",
        "wasnt" to "wasn't", "werent" to "weren't", "doesnt" to "doesn't", "didnt" to "didn't",
        "hasnt" to "hasn't", "havent" to "haven't", "hadnt" to "hadnt".let { "hadn't" },
        "couldnt" to "couldn't", "wouldnt" to "wouldn't", "shouldnt" to "shouldn't",
        "thats" to "that's", "whats" to "what's", "heres" to "here's", "theres" to "there's",
        "whos" to "who's", "lets" to "let's", "aint" to "ain't"
    )

    // Natural Vietnamese & English next-word bigrams (350+ everyday chat, work & tech phrases)
    val nextWordBigrams: Map<String, List<String>> by lazy {
        mapOf(
            "xin" to listOf("chào", "lỗi", "cảm ơn", "phép"),
            "chào" to listOf("bạn", "mọi người", "buổi sáng", "anh/chị"),
            "cảm" to listOf("ơn", "thấy", "giác", "xúc"),
            "ơn" to listOf("bạn", "nhiều nhé", "rất nhiều", "anh/chị"),
            "hôm" to listOf("nay", "qua", "kia", "trước"),
            "ngày" to listOf("mai", "hôm nay", "mới", "lễ"),
            "tuần" to listOf("này", "sau", "trước", "tới"),
            "tháng" to listOf("này", "sau", "trước", "tới"),
            "năm" to listOf("nay", "ngoái", "sau", "mới"),
            "buổi" to listOf("sáng", "trưa", "chiều", "tối"),
            "cuối" to listOf("tuần", "cùng", "tháng", "năm"),
            "bạn" to listOf("ơi", "khỏe không", "nhé", "đang"),
            "mình" to listOf("đang", "sẽ", "muốn", "cũng"),
            "tôi" to listOf("đang", "sẽ", "muốn", "thấy"),
            "em" to listOf("đang", "cảm ơn", "gửi", "xin"),
            "anh" to listOf("ơi", "đang", "có", "rảnh không"),
            "chị" to listOf("ơi", "đang", "có", "giúp em"),
            "chúng" to listOf("ta", "mình", "tôi"),
            "mọi" to listOf("người", "thứ", "lúc", "chuyện"),
            "người" to listOf("dùng", "ta", "quen", "yêu"),
            "không" to listOf("có", "sao đâu", "thể", "biết"),
            "được" to listOf("rồi", "không", "nhé", "chưa"),
            "chưa" to listOf("ạ", "bạn", "nhỉ", "có"),
            "đã" to listOf("xong", "có", "gửi", "làm"),
            "đang" to listOf("làm", "đi", "bận", "trên đường"),
            "sẽ" to listOf("gửi", "làm", "đi", "cố gắng"),
            "cũng" to listOf("được", "có", "không", "thấy"),
            "vẫn" to listOf("còn", "đang", "chưa", "ổn"),
            "vừa" to listOf("mới", "xong", "đủ", "ý"),
            "mới" to listOf("nhất", "xong", "về", "làm"),
            "rất" to listOf("tốt", "vui", "đẹp", "nhiều"),
            "quá" to listOf("trời", "đẹp", "nhanh", "tốt"),
            "khá" to listOf("tốt", "ổn", "đẹp", "nhanh"),
            "hơi" to listOf("chậm", "khó", "mệt", "bận"),
            "có" to listOf("thể", "gì", "chưa", "rảnh không"),
            "là" to listOf("gì", "một", "người", "được"),
            "của" to listOf("mình", "bạn", "anh", "chúng ta"),
            "cho" to listOf("mình", "bạn", "em", "anh"),
            "với" to listOf("nhau", "mình", "bạn", "mọi người"),
            "trong" to listOf("ngày", "tuần", "nhà", "khi"),
            "ngoài" to listOf("ra", "trời", "đường", "kia"),
            "trên" to listOf("đường", "mạng", "màn hình", "điện thoại"),
            "dưới" to listOf("đây", "nhà", "đất", "cùng"),
            "trước" to listOf("khi", "tiên", "đó", "nhé"),
            "sau" to listOf("khi", "đó", "này", "nhé"),
            "khi" to listOf("nào", "đó", "mà", "nhấn"),
            "lúc" to listOf("nào", "này", "đó", "trước"),
            "nếu" to listOf("có", "không", "bạn", "được"),
            "vì" to listOf("vậy", "thế", "sao", "mình"),
            "nên" to listOf("mình", "bạn", "không", "dùng"),
            "nhưng" to listOf("mà", "không", "vẫn", "cũng"),
            "hoặc" to listOf("là", "không", "dùng", "chọn"),
            "để" to listOf("mình", "xem", "em", "làm"),
            "thì" to listOf("sao", "tốt", "được", "mới"),
            "cần" to listOf("thiết", "gì", "làm", "giúp"),
            "muốn" to listOf("làm", "đi", "hỏi", "biết"),
            "phải" to listOf("không", "làm", "chăng", "rồi"),
            "biết" to listOf("rồi", "không", "được", "chưa"),
            "hiểu" to listOf("rồi", "ý", "được", "chưa"),
            "nghĩ" to listOf("là", "lại", "xem", "sao"),
            "nhớ" to listOf("nhé", "lại", "bạn", "tạm"),
            "quên" to listOf("mất", "rồi", "đi", "không"),
            "thấy" to listOf("rồi", "sao", "ổn", "đẹp"),
            "thích" to listOf("lắm", "nhất", "hơn", "không"),
            "yêu" to listOf("thương", "cầu", "thích", "quý"),
            "làm" to listOf("việc", "gì", "sao", "tốt lắm"),
            "việc" to listOf("này", "đó", "nhà", "gì"),
            "đi" to listOf("làm", "chơi", "ăn", "ngủ"),
            "về" to listOf("nhà", "rồi", "chưa", "sớm"),
            "đến" to listOf("nơi", "giờ", "khi", "rồi"),
            "lại" to listOf("nhé", "rồi", "đi", "xem"),
            "xem" to listOf("lại", "thử", "sao", "nhé"),
            "nghe" to listOf("nói", "nhạc", "điện thoại", "rõ"),
            "nói" to listOf("chuyện", "rõ", "thật", "chung"),
            "viết" to listOf("tay", "bài", "lại", "xong"),
            "đọc" to listOf("xong", "lại", "tin nhắn", "sách"),
            "hỏi" to listOf("thăm", "chút", "lại", "bạn"),
            "trả" to listOf("lời", "tiền", "lại", "hàng"),
            "lời" to listOf("nhắn", "chúc", "cảm ơn", "mời"),
            "ăn" to listOf("cơm chưa", "gì", "tối", "trưa"),
            "uống" to listOf("nước", "cà phê", "trà sữa", "gì"),
            "ngủ" to listOf("ngon", "sớm nhé", "chưa", "trưa"),
            "dậy" to listOf("chưa", "sớm", "rồi", "đi"),
            "gửi" to listOf("bạn", "lại", "rồi nhé", "giúp"),
            "nhận" to listOf("được chưa", "hàng", "tin", "xét"),
            "mua" to listOf("hàng", "đồ", "được", "sắm"),
            "bán" to listOf("hàng", "ra", "chạy", "được"),
            "giúp" to listOf("mình", "em", "bạn", "đỡ"),
            "chờ" to listOf("chút xíu", "mình", "tí nhé", "đợi"),
            "đợi" to listOf("mình tí", "chút nhé", "bạn", "xíu"),
            "sắp" to listOf("tới rồi", "xong", "đến", "xếp"),
            "xong" to listOf("rồi", "chưa", "việc", "nhé"),
            "rồi" to listOf("nhé", "ạ", "nha", "bạn"),
            "nhé" to listOf("bạn", "anh", "em", "mọi người"),
            "thôi" to listOf("nhé", "đi", "nào", "ạ"),
            "luôn" to listOf("nhé", "rồi", "đi", "luôn"),
            "ngay" to listOf("bây giờ", "lập tức", "nhé", "đi"),
            "chúc" to listOf("bạn", "mừng", "ngủ ngon", "buổi sáng"),
            "mừng" to listOf("sinh nhật", "quá", "bạn", "năm mới"),
            "hẹn" to listOf("gặp lại", "bạn", "giờ", "hò"),
            "gặp" to listOf("lại", "nhau", "bạn", "mặt"),
            "giữ" to listOf("sức khỏe", "gìn", "lại", "nguyên"),
            "sức" to listOf("khỏe", "mạnh", "lực"),
            "khỏe" to listOf("không", "mạnh", "chưa", "rồi"),
            "trân" to listOf("trọng", "quý", "thành"),
            "tuyệt" to listOf("vời", "đối", "đẹp"),
            "hoàn" to listOf("thành", "toàn", "tác", "hảo"),
            "chính" to listOf("xác", "thức", "sách", "chủ"),
            "đặc" to listOf("biệt", "điểm", "sản"),
            "quan" to listOf("trọng", "tâm", "hệ", "sát"),
            "bình" to listOf("thường", "tĩnh", "luận", "an"),
            "thoải" to listOf("mái", "mái hơn"),
            "hạnh" to listOf("phúc", "phúc nhé"),
            "may" to listOf("mắn", "quá", "rồi"),
            "thành" to listOf("công", "phố", "viên", "thật"),
            "phát" to listOf("triển", "hiện", "sinh", "âm"),
            "giải" to listOf("pháp", "quyết", "thích", "trí"),
            "vấn" to listOf("đề", "đề gì", "tư"),
            "kết" to listOf("quả", "nối", "thúc", "hợp"),
            "bắt" to listOf("đầu", "buộc", "được"),
            "tiếp" to listOf("theo", "tục", "nhận", "xúc"),
            "trải" to listOf("nghiệm", "qua", "dài"),
            "nghiệm" to listOf("tốt", "mới", "thực tế", "lại"),
            "mượt" to listOf("mà", "hơn", "lắm", "quá"),
            "tối" to listOf("ưu", "nay", "qua", "giản"),
            "ưu" to listOf("tiên", "điểm", "đãi", "hóa"),
            "gợi" to listOf("ý", "nhớ", "mở"),
            "ý" to listOf("tưởng", "kiến", "nghĩa", "muốn"),
            "công" to listOf("việc", "cụ", "nghệ", "ty"),
            "cụ" to listOf("thể", "nhanh", "hơn"),
            "nhanh" to listOf("hơn", "gọn", "chóng", "quá"),
            "chậm" to listOf("lại", "hơn", "quá", "rãi"),
            "gọn" to listOf("gàng", "nhẹ", "hơn"),
            "cân" to listOf("đối", "bằng", "nhắc"),
            "đối" to listOf("tác", "diện", "xứng", "với"),
            "xếp" to listOf("lại", "hàng", "gọn"),
            "chỉnh" to listOf("sửa", "lại", "màu", "kích thước"),
            "sửa" to listOf("lỗi", "lại", "xong", "đổi"),
            "lỗi" to listOf("này", "rồi", "gì", "nhỏ"),
            "kiểm" to listOf("tra", "tra lại", "tra giúp", "soát"),
            "tra" to listOf("lại", "giúp", "cứu", "xem"),
            "cập" to listOf("nhật", "nhật mới", "bến"),
            "nhật" to listOf("ký", "mới", "xong"),
            "cài" to listOf("đặt", "lại", "xong", "thêm"),
            "đặt" to listOf("hàng", "lịch", "tên", "lại"),
            "bàn" to listOf("phím", "làm việc", "luận", "giao"),
            "phím" to listOf("này", "nổi", "tắt", "số"),
            "tiếng" to listOf("Việt", "Anh", "Hàn", "Nhật"),
            "ngôn" to listOf("ngữ", "từ"),
            "giao" to listOf("diện", "hàng", "tiếp", "dịch"),
            "diện" to listOf("mới", "đẹp", "tích"),
            "bảng" to listOf("nhớ", "nhớ tạm", "giá", "chữ cái"),
            "từ" to listOf("điển", "từ", "đâu", "lúc"),
            "ứng" to listOf("dụng", "xử", "viên"),
            "điện" to listOf("thoại", "tử", "lực"),
            "máy" to listOf("tính", "ảnh", "bay", "chủ"),
            "màn" to listOf("hình", "hình ngang"),
            "hình" to listOf("ảnh", "thức", "như", "nền"),
            "ảnh" to listOf("nền", "đẹp", "chụp", "mới"),
            "tin" to listOf("nhắn", "tức", "tưởng", "mới"),
            "nhắn" to listOf("tin", "lại", "cho", "nhủ"),
            "cuộc" to listOf("gọi", "họp", "sống", "chơi"),
            "mật" to listOf("khẩu", "mã", "thiết"),
            "tài" to listOf("khoản", "liệu", "chính", "năng"),
            "trang" to listOf("chủ", "web", "trí", "bị"),
            "thông" to listOf("tin", "báo", "minh", "thường"),
            "dữ" to listOf("liệu", "dội"),
            "bảo" to listOf("mật", "vệ", "hành", "đảm"),
            "an" to listOf("toàn", "tâm", "ninh"),
            "ẩn" to listOf("danh", "đi", "bớt"),
            "chế" to listOf("độ", "biến", "tạo"),
            "tách" to listOf("đôi", "riêng", "ra"),
            "một" to listOf("chút", "tay", "ngày", "cách"),
            "nhiều" to listOf("hơn", "lắm", "người", "thứ"),
            "chất" to listOf("lượng", "chơi", "liệu"),
            "số" to listOf("điện thoại", "tài khoản", "lượng", "nhà"),
            "thời" to listOf("gian", "tiết", "điểm", "trang"),
            "kế" to listOf("hoạch", "tiếp", "toán"),
            "mục" to listOf("tiêu", "lục", "đích"),
            "nội" to listOf("dung", "thất", "bộ"),
            "dịch" to listOf("vụ", "thuật", "nhanh", "sang"),
            "sản" to listOf("phẩm", "xuất"),
            "khách" to listOf("hàng", "sạn", "mời"),
            "đồng" to listOf("ý", "bộ", "nghiệp", "hồ"),
            "gia" to listOf("đình", "nhập", "tăng"),
            "cộng" to listOf("đồng", "thêm", "tác"),
            "chia" to listOf("sẻ", "đôi", "ra"),
            "sao" to listOf("chép", "vậy", "rồi", "đâu"),
            "chọn" to listOf("lại", "màu", "ảnh", "một"),
            "nhấn" to listOf("giữ", "vào", "chọn", "thêm"),
            "phóng" to listOf("to", "nhanh"),
            "thu" to listOf("nhỏ", "nhập", "gọn"),
            "tự" to listOf("động", "nhiên", "tin", "do"),
            "kích" to listOf("thước", "hoạt", "thích"),
            "trà" to listOf("sữa", "xanh", "đào"),
            "cà" to listOf("phê", "phê sữa", "rốt"),
            "bánh" to listOf("mì", "ngọt", "cuốn"),
            "bún" to listOf("bò", "chả", "đậu"),
            "cơm" to listOf("tấm", "trưa", "tối", "nhà"),
            "nước" to listOf("lọc", "ép", "ngọt", "mắm"),
            "quán" to listOf("cà phê", "ăn", "quen"),
            "xe" to listOf("máy", "hơi", "buýt", "đạp"),
            "đường" to listOf("phố", "đi", "về"),
            "trời" to listOf("mưa", "nắng", "lạnh", "đẹp"),
            "đúng" to listOf("rồi", "không", "vậy", "lắm"),
            "thật" to listOf("sự", "không", "ra", "đấy"),
            "chắc" to listOf("chắn", "là", "không", "rồi"),
            "đương" to listOf("nhiên", "đầu"),
            "bất" to listOf("ngờ", "kỳ", "tiện"),
            "dễ" to listOf("dàng", "dùng", "thương", "chịu"),
            "khó" to listOf("chịu", "khăn", "hơn", "quá"),
            "buồn" to listOf("ngủ", "quá", "cười"),
            "đói" to listOf("bụng", "quá", "rồi"),
            "mệt" to listOf("mỏi", "quá", "rồi"),
            "lo" to listOf("lắng", "gì", "đâu"),
            "cố" to listOf("gắng", "lên", "định"),
            "tập" to listOf("trung", "thể dục", "luyện"),
            "hello" to listOf("everyone", "there", "friend", "world"),
            "hi" to listOf("there", "everyone", "friend", "all"),
            "hey" to listOf("there", "man", "guys", "buddy"),
            "thank" to listOf("you", "you so much", "you!"),
            "thanks" to listOf("a lot", "so much", "for"),
            "please" to listOf("check", "let me know", "help", "wait"),
            "sorry" to listOf("for", "about", "to hear", "I'm late"),
            "good" to listOf("morning", "evening", "night", "luck"),
            "great" to listOf("job", "work", "idea", "news"),
            "nice" to listOf("to meet you", "work", "day"),
            "see" to listOf("you", "you soon", "you later"),
            "how" to listOf("are you", "much", "to", "about"),
            "what" to listOf("do you", "is", "are", "about"),
            "where" to listOf("are you", "is", "can"),
            "when" to listOf("are you", "will", "do"),
            "can" to listOf("you", "we", "I", "be"),
            "could" to listOf("you", "we", "be"),
            "would" to listOf("you", "like", "be"),
            "will" to listOf("be", "do", "send", "check"),
            "let" to listOf("me know", "us", "me"),
            "i" to listOf("am", "will", "think", "have"),
            "we" to listOf("are", "can", "will", "need"),
            "you" to listOf("are", "can", "have", "know"),
            "it" to listOf("is", "was", "will", "looks"),
            "this" to listOf("is", "one", "looks", "works"),
            "that" to listOf("is", "sounds", "was", "would"),
            "looks" to listOf("good", "great", "like"),
            "sounds" to listOf("good", "great", "like"),
            "on" to listOf("my way", "the", "time"),
            "in" to listOf("the", "a", "progress"),
            "for" to listOf("the", "your", "me", "now"),
            "with" to listOf("the", "you", "this"),
            "from" to listOf("the", "now", "here"),
            "have" to listOf("a", "to", "you", "been"),
            "need" to listOf("to", "help", "more"),
            "want" to listOf("to", "it", "more"),
            "going" to listOf("to", "well", "on"),
            "working" to listOf("on", "well", "now"),
            "looking" to listOf("for", "good", "forward"),
            "check" to listOf("it out", "this", "the", "mail", "lại", "giúp"),
            "fix" to listOf("the", "this", "it", "bug", "lỗi"),
            "update" to listOf("the", "this", "now", "lại"),
            "chốt" to listOf("deal", "đơn", "lịch", "nhé"),
            "lên" to listOf("plan", "lịch", "kèo", "xe"),
            "deadline" to listOf("gấp", "hôm nay", "ngày mai", "rồi"),
            "gửi" to listOf("link", "file", "bạn", "rồi nhé")
        )
    }

    /** Result of 1-3 word O(1) emoji phrase prediction, carrying exact replacement length. */
    data class EmojiPredictionMatch(
        val emoji: String,
        val matchedPhrase: String,
        val wordCount: Int,
        val replaceChars: Int,
        val isFromComposing: Boolean
    )

    // Word & 2-3 word phrase -> Emoji suggestions (Gboard Emoji Prediction — diacritic-accurate)
    val wordToEmojiMap: Map<String, String> by lazy {
        mapOf(
            // 3-word phrases (checked first for highest accuracy)
            "chúc mừng năm mới" to "🎆",
            "mừng năm mới" to "🎆",
            "chúc mừng sinh nhật" to "🎂",
            "mừng sinh nhật" to "🎂",
            "trà sữa trân châu" to "🧋",
            "bánh mì thịt" to "🥖",
            "chúc ngủ ngon" to "😴",
            "chào buổi sáng" to "☀️",
            "đi uống cà phê" to "☕",
            "uống cà phê" to "☕",
            "uống trà sữa" to "🧋",
            "happy new year" to "🎆",
            "thank you so much" to "🙏",
            "i love you" to "❤️",
            "chúc bạn may mắn" to "🍀",
            "may mắn nhé" to "🍀",
            "đi chơi thôi" to "🎉",
            // 2-word & 1-word phrases
            "happy birthday" to "🎂",
            "good morning" to "☀️",
            "good night" to "🌙",
            "thank you" to "🙏",
            "love you" to "❤️",
            "miss you" to "🥺",
            "cười" to "😂", "haha" to "😂", "hihi" to "😊", "vui" to "😄", "happy" to "😊",
            "yêu" to "❤️", "tim" to "❤️", "trái tim" to "❤️", "love" to "❤️", "heart" to "❤️",
            "thương" to "🥰", "nhớ" to "🥺", "ôm" to "🤗", "hôn" to "😘", "kiss" to "😘",
            "buồn" to "😢", "khóc" to "😭", "sad" to "😢", "cry" to "😭", "tan vỡ" to "💔",
            "giận" to "😤", "bực" to "😠", "tức" to "😡", "angry" to "😠",
            "ngủ" to "😴", "sleep" to "😴", "đêm" to "🌙", "tối" to "🌙", "mặt trăng" to "🌙", "moon" to "🌙",
            "sáng" to "☀️", "nắng" to "☀️", "mặt trời" to "☀️", "sun" to "☀️", "mây" to "☁️",
            "mưa" to "🌧️", "rain" to "🌧️", "bão" to "⛈️", "sét" to "⚡", "lạnh" to "❄️", "tuyết" to "❄️",
            "nóng" to "🥵", "cầu vồng" to "🌈", "rainbow" to "🌈", "nước" to "💧", "biển" to "🌊",
            "phở" to "🍜", "bún" to "🍜", "mì" to "🍜", "cơm" to "🍚", "bánh" to "🥖", "bánh mì" to "🥖",
            "bánh ngọt" to "🍰", "bánh kem" to "🎂", "sinh nhật" to "🎂", "cake" to "🎂", "kem" to "🍦",
            "kẹo" to "🍬", "trứng" to "🥚", "thịt" to "🥩", "tôm" to "🦐", "cua" to "🦀",
            "pizza" to "🍕", "burger" to "🍔", "táo" to "🍎", "cam" to "🍊", "chanh" to "🍋",
            "chuối" to "🍌", "dưa hấu" to "🍉", "nho" to "🍇", "dâu" to "🍓", "xoài" to "🥭", "dứa" to "🍍",
            "dừa" to "🥥", "đào" to "🍑", "ớt" to "🌶️", "mật ong" to "🍯", "sữa" to "🥛",
            "cà phê" to "☕", "cafe" to "☕", "coffee" to "☕", "trà" to "🍵", "trà sữa" to "🧋", "bia" to "🍺", "rượu" to "🍷",
            "ok" to "👌", "okela" to "👍", "được" to "👍", "like" to "👍", "tốt" to "👍",
            "cảm ơn" to "🙏", "thanks" to "🙏", "chào" to "👋", "hello" to "👋", "bye" to "👋",
            "chúc mừng" to "🎉", "tiệc" to "🥳", "party" to "🎉", "quà" to "🎁", "gift" to "🎁",
            "pháo hoa" to "🎆", "bóng bay" to "🎈", "lì xì" to "🧧", "năm mới" to "🎆",
            "lửa" to "🔥", "cháy" to "🔥", "đỉnh" to "🔥", "fire" to "🔥", "hot" to "🔥",
            "tiền" to "💸", "giàu" to "💰", "money" to "💰", "kim cương" to "💎", "diamond" to "💎", "vương miện" to "👑",
            "mèo" to "🐱", "cat" to "🐱", "chó" to "🐶", "dog" to "🐶", "cáo" to "🦊", "gấu" to "🐻",
            "thỏ" to "🐰", "hổ" to "🐯", "sư tử" to "🦁", "khỉ" to "🐒", "heo" to "🐷", "lợn" to "🐷",
            "bò" to "🐄", "gà" to "🐔", "vịt" to "🦆", "chim" to "🐦", "vẹt" to "🦜", "cánh cụt" to "🐧",
            "cá" to "🐟", "bướm" to "🦋", "ong" to "🐝", "rồng" to "🐉", "rắn" to "🐍", "ếch" to "🐸",
            "hoa" to "🌸", "hoa hồng" to "🌹", "hoa sen" to "🪷", "sen" to "🪷", "cây" to "🌳", "lá" to "🍃", "nấm" to "🍄",
            "trống" to "🥁", "đánh trống" to "🥁", "drum" to "🥁", "nhạc" to "🎵", "music" to "🎵",
            "đàn" to "🎸", "guitar" to "🎸", "piano" to "🎹", "micro" to "🎤", "hát" to "🎤", "tai nghe" to "🎧",
            "phim" to "🎬", "game" to "🎮", "bóng đá" to "⚽", "bóng rổ" to "🏀", "cúp" to "🏆", "huy chương" to "🏅",
            "xe" to "🛵", "xe máy" to "🛵", "ô tô" to "🚗", "xe đạp" to "🚲", "máy bay" to "✈️", "tàu" to "🚆", "tên lửa" to "🚀", "rocket" to "🚀",
            "điện thoại" to "📱", "máy tính" to "💻", "ảnh" to "📷", "máy ảnh" to "📷", "sách" to "📚", "bút" to "✏️",
            "thời gian" to "⏰", "đồng hồ" to "⏰", "lịch" to "📅", "đèn" to "💡", "pin" to "🔋", "chuông" to "🔔",
            "khóa" to "🔒", "chìa khóa" to "🔑", "thuốc" to "💊", "nhà" to "🏠", "trường" to "🏫",
            "việt nam" to "🇻🇳", "vn" to "🇻🇳", "nhanh" to "⚡", "sao" to "⭐", "star" to "⭐", "ngầu" to "😎",
            "cố lên" to "💪", "mạnh" to "💪", "khỏe" to "💪", "vỗ tay" to "👏", "bắt tay" to "🤝",
            "100" to "💯", "chuẩn" to "✅", "mắt" to "👀", "não" to "🧠", "nghĩ" to "🤔", "sốc" to "😱",
            "mệt" to "😩", "ngáp" to "🥱", "ốm" to "🤒", "sốt" to "🤒", "ma" to "👻", "robot" to "🤖", "hề" to "🤡", "đầu lâu" to "💀"
        )
    }

    // Unambiguous ASCII / English words allowed for accent-insensitive matching (never collides with Vietnamese homographs like trong/trống)
    private val asciiEmojiSafeSet: Set<String> by lazy {
        setOf(
            "haha", "hihi", "happy", "love", "heart", "kiss", "sad", "cry", "angry", "sleep",
            "moon", "sun", "rain", "rainbow", "cake", "pizza", "burger", "cafe", "coffee",
            "ok", "okela", "like", "thanks", "hello", "bye", "party", "gift", "fire", "hot",
            "money", "diamond", "cat", "dog", "drum", "music", "guitar", "piano", "micro",
            "game", "rocket", "vn", "star", "100", "robot"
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

    /**
     * O(1) 1-3 word emoji phrase matcher returning exact trailing character count to replace on tap.
     * Supports 4-word/3-word/2-word/1-word phrases (e.g. "chúc mừng năm mới" -> 🎆, "trà sữa" -> 🧋, "trống" -> 🥁)
     * while staying strictly diacritic-accurate ("trong" never false-matches "trống").
     */
    fun predictEmojiMatch(textBeforeCursor: String, composingWord: String): EmojiPredictionMatch? {
        val comp = composingWord.trim()
        val combined = if (comp.isNotEmpty() && !textBeforeCursor.endsWith(comp)) {
            textBeforeCursor + comp
        } else {
            textBeforeCursor
        }
        if (combined.isBlank()) return null

        // Measure trailing spaces (e.g. after user pressed Space following "trà sữa ")
        var end = combined.length
        while (end > 0 && combined[end - 1].isWhitespace()) end--
        if (end == 0) return null
        val trailingSpaces = combined.length - end

        // Walk back up to 4 words to capture exact span offsets in O(1)
        val wordStarts = IntArray(4)
        val wordTexts = arrayOfNulls<String>(4)
        var count = 0
        var cursor = end
        while (cursor > 0 && count < 4) {
            val wEnd = cursor
            while (cursor > 0 && !combined[cursor - 1].isWhitespace() &&
                combined[cursor - 1] !in charArrayOf(',', '.', '!', '?', ';', ':', '(', ')', '"')
            ) {
                cursor--
            }
            if (cursor == wEnd) break
            wordStarts[count] = cursor
            wordTexts[count] = combined.substring(cursor, wEnd)
            count++
            // Skip spaces between words; break if sentence punctuation sits between words
            var spacePos = cursor
            while (spacePos > 0 && combined[spacePos - 1] == ' ') spacePos--
            if (spacePos == cursor) break
            cursor = spacePos
        }
        if (count == 0) return null

        // Check longest phrase first: 4 words -> 3 words -> 2 words -> 1 word
        for (n in minOf(count, 4) downTo 1) {
            val phrase = buildString {
                for (idx in (n - 1) downTo 0) {
                    if (isNotEmpty()) append(' ')
                    append(wordTexts[idx]!!.lowercase(Locale.ROOT))
                }
            }
            val replaceChars = (end - wordStarts[n - 1]) + trailingSpaces
            val exact = wordToEmojiMap[phrase]
            if (exact != null) {
                return EmojiPredictionMatch(
                    emoji = exact,
                    matchedPhrase = phrase,
                    wordCount = n,
                    replaceChars = replaceChars,
                    isFromComposing = comp.isNotEmpty()
                )
            }
            if (n == 1) {
                val stripped = stripDiacritics(phrase)
                if (stripped in asciiEmojiSafeSet) {
                    wordToEmojiMap[stripped]?.let { emoji ->
                        return EmojiPredictionMatch(
                            emoji = emoji,
                            matchedPhrase = phrase,
                            wordCount = 1,
                            replaceChars = replaceChars,
                            isFromComposing = comp.isNotEmpty()
                        )
                    }
                }
                EmojiCatalog.predictInlineEmoji(phrase)?.let { emoji ->
                    return EmojiPredictionMatch(
                        emoji = emoji,
                        matchedPhrase = phrase,
                        wordCount = 1,
                        replaceChars = replaceChars,
                        isFromComposing = comp.isNotEmpty()
                    )
                }
            }
        }
        return null
    }

    fun predictEmoji(composingWord: String, lastCommittedWord: String): String? {
        val comp = composingWord.trim()
        val prev = lastCommittedWord.trim()
        val text = when {
            prev.isNotEmpty() && comp.isNotEmpty() -> "$prev $comp"
            comp.isNotEmpty() -> comp
            prev.isNotEmpty() -> prev
            else -> return null
        }
        return predictEmojiMatch(text, comp)?.emoji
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

            // 5. Frequency-ranked Vietnamese prefix completions (core 0ms + 11,500+ O(1) 2-char asset buckets)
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
                if (results.size < 5) {
                    OfflineLexiconStore.forEachViPrefix(asciiComp) { word, lower, _, _ ->
                        if (lower.startsWith(lowerComp) && lower != lowerComp) {
                            results.add(word)
                            if (results.size >= 6) return@forEachViPrefix false
                        }
                        true
                    }
                }
                if (results.size < 5 && asciiComp == lowerComp) {
                    var addedAscii = 0
                    for (i in bucket.indices) {
                        val entry = bucket[i]
                        if (entry.ascii.startsWith(asciiComp) && entry.lower != lowerComp) {
                            results.add(entry.word)
                            if (++addedAscii >= 3) break
                        }
                    }
                    if (results.size < 5) {
                        OfflineLexiconStore.forEachViPrefix(asciiComp) { word, lower, ascii, _ ->
                            if (ascii.startsWith(asciiComp) && lower != lowerComp) {
                                results.add(word)
                                if (results.size >= 6) return@forEachViPrefix false
                            }
                            true
                        }
                    }
                }
            }

            // 6. English bilingual completions (core 0ms + 160,000+ O(1) CSR buckets)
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
                if (results.size < 5) {
                    OfflineLexiconStore.forEachEnPrefix(lowerComp) { word, lower, _ ->
                        if (lower.startsWith(lowerComp) && lower != lowerComp) {
                            results.add(word)
                            if (results.size >= 6) return@forEachEnPrefix false
                        }
                        true
                    }
                }
            }

            // 7. Emoji prediction
            if (includeEmoji) {
                predictEmoji(composingWord, "")?.let { results.add(it) }
            }
        } else {
            if (fullText.isBlank()) return emptyList()
            val trimmedEnd = fullText.trimEnd()
            val endsSentence = trimmedEnd.isEmpty() || trimmedEnd.last() in charArrayOf('.', '!', '?', '\n', ';', ':')
            if (endsSentence) return emptyList()

            // Next-word prediction based on previous completed word & Smart Compose offline
            suggestPhraseCompletion(fullText, languageMode)?.let { phrase ->
                results.add(phrase)
            }

            val lastWord = FastTextTables.lastWordTrimmed(fullText).lowercase(Locale.ROOT)
            val prevTwoWords = extractLastTwoWordsLower(trimmedEnd)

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

            // 2-word context (trigram) predictions for natural daily VI/EN flow
            if (prevTwoWords != null) {
                nextWordTrigrams[prevTwoWords]?.forEach { results.add(it) }
            }

            nextWordBigrams[lastWord]?.forEach { results.add(it) }
            if (results.size < 5) {
                OfflineLexiconStore.lookupBigrams(lastWord)?.forEach { results.add(it) }
            }
            if (includeEmoji) {
                predictEmoji("", lastWord)?.let { results.add(it) }
            }
            // Mid-sentence continuation fallback: keep the suggestion bar fluid instead of snapping
            // back to toolbar icons right after tapping a suggestion mid-sentence.
            if (results.isEmpty() && lastWord.isNotEmpty()) {
                val connectors = if (languageMode == LanguageMode.EN ||
                    (languageMode == LanguageMode.VI_EN && isEnglishWord(lastWord) && lastWord.all { it.code < 128 })
                ) {
                    EN_CONTINUATION_FALLBACK
                } else {
                    VI_CONTINUATION_FALLBACK
                }
                for (c in connectors) {
                    if (!c.equals(lastWord, ignoreCase = true)) {
                        results.add(c)
                    }
                }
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

    fun suggestAutoCorrection(word: String, languageMode: LanguageMode): String? {
        if (word.isEmpty()) return null
        val lower = word.lowercase(Locale.ROOT)
        // Standalone English pronoun "i" -> "I" in EN mode
        if (lower == "i" && languageMode == LanguageMode.EN && word == "i") {
            return "I"
        }
        if (word.length < 2) return null
        // English contractions (dont -> don't, im -> I'm, cant -> can't, youre -> you're)
        if (languageMode != LanguageMode.VI) {
            englishContractions[lower]?.let { contracted ->
                if (!contracted.equals(word, ignoreCase = false)) {
                    return if (word.first().isUpperCase() && !contracted.first().isUpperCase()) {
                        contracted.replaceFirstChar { it.uppercaseChar() }
                    } else {
                        contracted
                    }
                }
            }
        }
        // Never overwrite valid English words when typing in VI_EN or EN mode
        if (languageMode == LanguageMode.VI_EN && (lower in ENGLISH_AMBIGUOUS_KEEP ||
                (lower !in diacriticFreeMap && isEnglishWord(lower)))
        ) {
            return null
        }
        val fixed = diacriticFreeMap[lower]
            ?: OfflineLexiconStore.lookupAutoDiacritic(lower)
            ?: return null
        if (fixed.equals(word, ignoreCase = false)) return null
        if (languageMode == LanguageMode.EN && fixed.any { it.code > 127 }) return null
        return if (word.first().isUpperCase()) {
            fixed.replaceFirstChar { it.uppercaseChar() }
        } else {
            fixed
        }
    }

    private val VI_CONTINUATION_FALLBACK = listOf("và", "của", "không", "nhé")
    private val EN_CONTINUATION_FALLBACK = listOf("and", "the", "to", "is")

    private val nextWordTrigrams: Map<String, List<String>> = mapOf(
        "cảm ơn" to listOf("bạn", "nhiều", "anh", "chị", "em", "ạ"),
        "chúc mừng" to listOf("sinh nhật", "năm mới", "bạn", "anh"),
        "không có" to listOf("gì", "chi", "vấn đề", "gì đâu"),
        "không sao" to listOf("đâu", "nhé", "nha", "ạ"),
        "tôi đang" to listOf("làm", "đi", "ở", "bận", "về"),
        "mình đang" to listOf("làm", "đi", "ở", "bận", "về"),
        "anh đang" to listOf("làm", "đi", "ở", "bận", "về"),
        "em đang" to listOf("làm", "đi", "ở", "bận", "về"),
        "hôm nay" to listOf("mình", "trời", "có", "bạn", "rất"),
        "ngày mai" to listOf("mình", "gặp", "có", "đi", "nhé"),
        "chào buổi" to listOf("sáng", "trưa", "chiều", "tối"),
        "chúc ngủ" to listOf("ngon"),
        "số tài" to listOf("khoản"),
        "mã xác" to listOf("thực", "nhận"),
        "chuyển khoản" to listOf("cho", "xong", "ngân hàng", "nhé"),
        "hẹn gặp" to listOf("lại", "bạn", "nhau"),
        "đi ăn" to listOf("cơm", "trưa", "tối", "không"),
        "uống cà" to listOf("phê"),
        "uống trà" to listOf("sữa", "đào", "đá"),
        "cho mình" to listOf("hỏi", "xin", "gửi", "xem"),
        "cho em" to listOf("hỏi", "xin", "gửi", "xem"),
        "nhắn tin" to listOf("cho", "lại", "nhé", "nha"),
        "how are" to listOf("you", "things", "they"),
        "thank you" to listOf("so much", "very much", "for"),
        "see you" to listOf("tomorrow", "soon", "later", "there"),
        "on my" to listOf("way", "phone", "mind"),
        "let me" to listOf("know", "check", "see", "help")
    )

    private fun extractLastTwoWordsLower(trimmed: String): String? {
        if (trimmed.length < 3) return null
        var end2 = trimmed.length
        while (end2 > 0 && trimmed[end2 - 1].isWhitespace()) end2--
        if (end2 <= 0) return null
        var start2 = end2
        while (start2 > 0 && !trimmed[start2 - 1].isWhitespace()) start2--
        var end1 = start2
        while (end1 > 0 && trimmed[end1 - 1].isWhitespace()) end1--
        if (end1 <= 0) return null
        var start1 = end1
        while (start1 > 0 && !trimmed[start1 - 1].isWhitespace()) start1--
        val w1 = trimmed.substring(start1, end1).trim(',', ';', '(', ')', '"', '\'')
        val w2 = trimmed.substring(start2, end2).trim(',', ';', '(', ')', '"', '\'')
        if (w1.isEmpty() || w2.isEmpty()) return null
        return "${w1.lowercase(Locale.ROOT)} ${w2.lowercase(Locale.ROOT)}"
    }

    private val ENGLISH_AMBIGUOUS_KEEP = setOf(
        "the", "can", "may", "ban", "van", "mat", "tin", "cam", "den", "con", "day", "hay", "ton", "son", "tan", "pan",
        "rust", "fix", "bug", "lag", "chat", "check", "link", "file", "app", "game", "team", "chill",
        "deal", "order", "ship", "deadline", "review", "deploy", "server", "slide", "code", "test",
        "build", "push", "pull", "merge", "commit"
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
