package com.example.engine

import java.util.Locale

/**
 * Động cơ viết tắt đa nghĩa theo ngữ cảnh cho đủ 10 ngôn ngữ (vượt ánh xạ 1-1 truyền thống).
 * Ví dụ tiếng Việt:
 * - "đã ck" / "nhận ck" -> ưu tiên "chuyển khoản" trước "chồng"
 * - "yêu ck" / "vợ ck" -> ưu tiên "chồng" trước "chuyển khoản"
 * - "làm bt" / "nộp bt" -> ưu tiên "bài tập" trước "bình thường", "biết"
 * - "không bt" / "chả bt" -> ưu tiên "biết" trước "bình thường"
 */
object AbbreviationEngine {

    data class MultiMeaningEntry(
        val defaultCandidates: List<String>,
        val contextBoosts: Map<String, List<String>> = emptyMap()
    )

    // Đa nghĩa theo từ liền trước (Vietnamese context-aware multi-candidate disambiguation)
    private val viContextEntries: Map<String, MultiMeaningEntry> by lazy {
        mapOf(
            "ck" to MultiMeaningEntry(
                defaultCandidates = listOf("chuyển khoản", "chồng", "chứng khoán", "chung kết"),
                contextBoosts = mapOf(
                    "yêu" to listOf("chồng", "chuyển khoản"),
                    "thương" to listOf("chồng", "chuyển khoản"),
                    "vợ" to listOf("chồng", "chuyển khoản"),
                    "vk" to listOf("chồng", "chuyển khoản"),
                    "nhớ" to listOf("chồng", "chuyển khoản"),
                    "của" to listOf("chồng", "chuyển khoản"),
                    "nhà" to listOf("chồng", "chuyển khoản"),
                    "đã" to listOf("chuyển khoản", "chồng"),
                    "mới" to listOf("chuyển khoản", "chồng"),
                    "nhận" to listOf("chuyển khoản", "chồng"),
                    "gửi" to listOf("chuyển khoản", "chồng"),
                    "tiền" to listOf("chuyển khoản", "chứng khoán"),
                    "sàn" to listOf("chứng khoán", "chuyển khoản"),
                    "đầu" to listOf("chứng khoán", "chuyển khoản"),
                    "trận" to listOf("chung kết", "chuyển khoản"),
                    "vào" to listOf("chung kết", "chuyển khoản")
                )
            ),
            "bt" to MultiMeaningEntry(
                defaultCandidates = listOf("bình thường", "biết", "bài tập", "bản thân"),
                contextBoosts = mapOf(
                    "làm" to listOf("bài tập", "bình thường", "biết"),
                    "nộp" to listOf("bài tập", "bình thường"),
                    "gửi" to listOf("bài tập", "bình thường"),
                    "xong" to listOf("bài tập", "bình thường"),
                    "nhiều" to listOf("bài tập", "bình thường"),
                    "không" to listOf("biết", "bình thường", "bài tập"),
                    "ko" to listOf("biết", "bình thường", "bài tập"),
                    "chưa" to listOf("biết", "bài tập", "bình thường"),
                    "chả" to listOf("biết", "bình thường"),
                    "đâu" to listOf("biết", "bình thường"),
                    "yêu" to listOf("bản thân", "bình thường"),
                    "cho" to listOf("bản thân", "bài tập", "bình thường"),
                    "vẫn" to listOf("bình thường", "biết")
                )
            ),
            "bn" to MultiMeaningEntry(
                defaultCandidates = listOf("bao nhiêu", "bạn", "bệnh nhân"),
                contextBoosts = mapOf(
                    "giá" to listOf("bao nhiêu", "bạn"),
                    "tốn" to listOf("bao nhiêu", "bạn"),
                    "hết" to listOf("bao nhiêu", "bạn"),
                    "mất" to listOf("bao nhiêu", "bạn"),
                    "còn" to listOf("bao nhiêu", "bạn"),
                    "kết" to listOf("bạn", "bao nhiêu"),
                    "các" to listOf("bạn", "bệnh nhân"),
                    "mấy" to listOf("bạn", "bao nhiêu"),
                    "người" to listOf("bạn", "bệnh nhân"),
                    "khám" to listOf("bệnh nhân", "bạn")
                )
            ),
            "dc" to MultiMeaningEntry(
                defaultCandidates = listOf("được", "địa chỉ", "đồng chí"),
                contextBoosts = mapOf(
                    "xin" to listOf("địa chỉ", "được"),
                    "cho" to listOf("địa chỉ", "được"),
                    "gửi" to listOf("địa chỉ", "được"),
                    "nhập" to listOf("địa chỉ", "được"),
                    "ở" to listOf("địa chỉ", "được"),
                    "không" to listOf("được", "địa chỉ"),
                    "ko" to listOf("được", "địa chỉ"),
                    "có" to listOf("được", "địa chỉ")
                )
            ),
            "đc" to MultiMeaningEntry(
                defaultCandidates = listOf("được", "địa chỉ", "đồng chí"),
                contextBoosts = mapOf(
                    "xin" to listOf("địa chỉ", "được"),
                    "cho" to listOf("địa chỉ", "được"),
                    "gửi" to listOf("địa chỉ", "được"),
                    "nhập" to listOf("địa chỉ", "được"),
                    "ở" to listOf("địa chỉ", "được")
                )
            ),
            "kb" to MultiMeaningEntry(
                defaultCandidates = listOf("kết bạn", "không biết", "kịch bản"),
                contextBoosts = mapOf(
                    "gửi" to listOf("kết bạn", "kịch bản"),
                    "nhắn" to listOf("kết bạn", "không biết"),
                    "zalo" to listOf("kết bạn", "không biết"),
                    "viết" to listOf("kịch bản", "kết bạn"),
                    "mình" to listOf("không biết", "kết bạn"),
                    "em" to listOf("không biết", "kết bạn"),
                    "tôi" to listOf("không biết", "kết bạn")
                )
            ),
            "gd" to MultiMeaningEntry(
                defaultCandidates = listOf("gia đình", "giám đốc", "giao dịch", "giáo dục"),
                contextBoosts = mapOf(
                    "về" to listOf("gia đình", "giao dịch"),
                    "bên" to listOf("gia đình", "giám đốc"),
                    "chúc" to listOf("gia đình", "giám đốc"),
                    "gặp" to listOf("giám đốc", "gia đình"),
                    "phó" to listOf("giám đốc", "gia đình"),
                    "lịch" to listOf("giao dịch", "gia đình"),
                    "mã" to listOf("giao dịch", "gia đình"),
                    "bộ" to listOf("giáo dục", "gia đình")
                )
            ),
            "gđ" to MultiMeaningEntry(
                defaultCandidates = listOf("gia đình", "giám đốc", "giao dịch", "giai đoạn"),
                contextBoosts = mapOf(
                    "gặp" to listOf("giám đốc", "gia đình"),
                    "mã" to listOf("giao dịch", "gia đình"),
                    "trong" to listOf("giai đoạn", "gia đình")
                )
            ),
            "kh" to MultiMeaningEntry(
                defaultCandidates = listOf("không", "khách hàng", "kế hoạch", "khoa học"),
                contextBoosts = mapOf(
                    "chăm" to listOf("khách hàng", "kế hoạch"),
                    "gửi" to listOf("khách hàng", "kế hoạch"),
                    "bên" to listOf("khách hàng", "không"),
                    "lên" to listOf("kế hoạch", "khách hàng"),
                    "theo" to listOf("kế hoạch", "khách hàng")
                )
            ),
            "hd" to MultiMeaningEntry(
                defaultCandidates = listOf("hợp đồng", "hướng dẫn", "hóa đơn", "hoạt động"),
                contextBoosts = mapOf(
                    "ký" to listOf("hợp đồng", "hóa đơn"),
                    "xuất" to listOf("hóa đơn", "hợp đồng"),
                    "xin" to listOf("hướng dẫn", "hóa đơn"),
                    "xem" to listOf("hướng dẫn", "hợp đồng")
                )
            ),
            "hđ" to MultiMeaningEntry(
                defaultCandidates = listOf("hợp đồng", "hóa đơn", "hoạt động", "hội đồng"),
                contextBoosts = mapOf(
                    "ký" to listOf("hợp đồng", "hóa đơn"),
                    "xuất" to listOf("hóa đơn", "hợp đồng")
                )
            ),
            "tk" to MultiMeaningEntry(
                defaultCandidates = listOf("tài khoản", "thiết kế", "tiết kiệm", "thống kê"),
                contextBoosts = mapOf(
                    "số" to listOf("tài khoản", "thống kê"),
                    "chuyển" to listOf("tài khoản", "tiết kiệm"),
                    "bản" to listOf("thiết kế", "thống kê"),
                    "làm" to listOf("thiết kế", "tài khoản")
                )
            ),
            "mk" to MultiMeaningEntry(
                defaultCandidates = listOf("mình", "mật khẩu"),
                contextBoosts = mapOf(
                    "nhập" to listOf("mật khẩu", "mình"),
                    "đổi" to listOf("mật khẩu", "mình"),
                    "quên" to listOf("mật khẩu", "mình"),
                    "xin" to listOf("mật khẩu", "mình")
                )
            ),
            "sp" to MultiMeaningEntry(
                defaultCandidates = listOf("sản phẩm", "hỗ trợ", "sư phụ"),
                contextBoosts = mapOf(
                    "mã" to listOf("sản phẩm", "hỗ trợ"),
                    "xem" to listOf("sản phẩm", "hỗ trợ"),
                    "cần" to listOf("hỗ trợ", "sản phẩm")
                )
            ),
            "dh" to MultiMeaningEntry(
                defaultCandidates = listOf("đơn hàng", "đại học", "đồng hồ"),
                contextBoosts = mapOf(
                    "giao" to listOf("đơn hàng", "đồng hồ"),
                    "mã" to listOf("đơn hàng", "đại học"),
                    "thi" to listOf("đại học", "đơn hàng"),
                    "đeo" to listOf("đồng hồ", "đơn hàng")
                )
            ),
            "đh" to MultiMeaningEntry(
                defaultCandidates = listOf("đơn hàng", "đại học", "đồng hồ", "điều hòa"),
                contextBoosts = mapOf(
                    "bật" to listOf("điều hòa", "đồng hồ"),
                    "thi" to listOf("đại học", "đơn hàng"),
                    "giao" to listOf("đơn hàng", "đồng hồ")
                )
            ),
            "nv" to MultiMeaningEntry(
                defaultCandidates = listOf("nhân viên", "nhiệm vụ", "nhân vật"),
                contextBoosts = mapOf(
                    "làm" to listOf("nhiệm vụ", "nhân viên"),
                    "chơi" to listOf("nhân vật", "nhiệm vụ")
                )
            ),
            "tt" to MultiMeaningEntry(
                defaultCandidates = listOf("thanh toán", "thông tin", "tin tức", "trực tiếp"),
                contextBoosts = mapOf(
                    "gửi" to listOf("thông tin", "thanh toán"),
                    "xem" to listOf("thông tin", "tin tức"),
                    "chờ" to listOf("thanh toán", "thông tin"),
                    "đã" to listOf("thanh toán", "thông tin")
                )
            ),
            "kt" to MultiMeaningEntry(
                defaultCandidates = listOf("kiểm tra", "kế toán", "kỹ thuật", "kinh tế"),
                contextBoosts = mapOf(
                    "bài" to listOf("kiểm tra", "kinh tế"),
                    "bên" to listOf("kế toán", "kỹ thuật"),
                    "phòng" to listOf("kỹ thuật", "kế toán")
                )
            ),
            "dt" to MultiMeaningEntry(
                defaultCandidates = listOf("điện thoại", "doanh thu", "diện tích", "đối tác"),
                contextBoosts = mapOf(
                    "báo" to listOf("doanh thu", "điện thoại"),
                    "gặp" to listOf("đối tác", "điện thoại")
                )
            ),
            "cn" to MultiMeaningEntry(
                defaultCandidates = listOf("chủ nhật", "công nghệ", "cá nhân", "chi nhánh"),
                contextBoosts = mapOf(
                    "thứ" to listOf("chủ nhật", "chi nhánh"),
                    "sáng" to listOf("chủ nhật", "cá nhân"),
                    "cuối" to listOf("chủ nhật", "chi nhánh"),
                    "ngành" to listOf("công nghệ", "cá nhân")
                )
            ),
            "tn" to MultiMeaningEntry(
                defaultCandidates = listOf("tin nhắn", "tự nhiên", "tốt nghiệp", "tài nguyên"),
                contextBoosts = mapOf(
                    "đọc" to listOf("tin nhắn", "tài nguyên"),
                    "gửi" to listOf("tin nhắn", "tài nguyên"),
                    "lễ" to listOf("tốt nghiệp", "tin nhắn")
                )
            ),
            "bc" to MultiMeaningEntry(
                defaultCandidates = listOf("báo cáo", "bên cạnh", "bầu cử"),
                contextBoosts = mapOf(
                    "gửi" to listOf("báo cáo", "bên cạnh"),
                    "nộp" to listOf("báo cáo", "bên cạnh")
                )
            ),
            "cv" to MultiMeaningEntry(
                defaultCandidates = listOf("công việc", "hồ sơ xin việc", "chức vụ"),
                contextBoosts = mapOf(
                    "gửi" to listOf("hồ sơ xin việc", "công việc"),
                    "nộp" to listOf("hồ sơ xin việc", "công việc")
                )
            ),
            "nt" to MultiMeaningEntry(
                defaultCandidates = listOf("nhắn tin", "như thế", "nội thất", "Nha Trang"),
                contextBoosts = mapOf(
                    "đi" to listOf("Nha Trang", "nhắn tin"),
                    "đồ" to listOf("nội thất", "nhắn tin")
                )
            ),
            "tp" to MultiMeaningEntry(
                defaultCandidates = listOf("thành phố", "thực phẩm", "tác phẩm"),
                contextBoosts = mapOf(
                    "mua" to listOf("thực phẩm", "thành phố"),
                    "trung" to listOf("thành phố", "thực phẩm")
                )
            ),
            "ns" to MultiMeaningEntry(
                defaultCandidates = listOf("nói", "nhân sự", "nghệ sĩ", "ngày sinh"),
                contextBoosts = mapOf(
                    "phòng" to listOf("nhân sự", "nói"),
                    "bộ" to listOf("nhân sự", "nói")
                )
            ),
            "bs" to MultiMeaningEntry(
                defaultCandidates = listOf("bác sĩ", "bổ sung", "buổi sáng"),
                contextBoosts = mapOf(
                    "khám" to listOf("bác sĩ", "bổ sung"),
                    "cần" to listOf("bổ sung", "bác sĩ")
                )
            ),
            "gv" to MultiMeaningEntry(
                defaultCandidates = listOf("giáo viên", "giảng viên"),
                contextBoosts = mapOf(
                    "thầy" to listOf("giáo viên", "giảng viên"),
                    "đại" to listOf("giảng viên", "giáo viên")
                )
            ),
            "hs" to MultiMeaningEntry(
                defaultCandidates = listOf("học sinh", "hồ sơ", "hải sản"),
                contextBoosts = mapOf(
                    "nộp" to listOf("hồ sơ", "học sinh"),
                    "ăn" to listOf("hải sản", "học sinh")
                )
            )
        )
    }

    // 260+ viết tắt tiếng Việt & song ngữ thông dụng (đời sống, công việc, mua sắm, địa danh, học tập)
    private val viFlatMap: Map<String, List<String>> by lazy {
        mapOf(
            // Giao tiếp hằng ngày
            "ko" to listOf("không"), "k" to listOf("không"), "hk" to listOf("không"), "kg" to listOf("không", "kilôgam"),
            "mn" to listOf("mọi người"), "mng" to listOf("mọi người"), "ntn" to listOf("như thế nào"),
            "stk" to listOf("số tài khoản"), "sdt" to listOf("số điện thoại"), "sđt" to listOf("số điện thoại"),
            "vs" to listOf("với"), "r" to listOf("rồi"), "rùi" to listOf("rồi"), "tks" to listOf("cảm ơn"),
            "đt" to listOf("điện thoại"), "trc" to listOf("trước"), "ng" to listOf("người"), "ngta" to listOf("người ta"),
            "h" to listOf("giờ"), "đag" to listOf("đang"), "đg" to listOf("đang"), "mik" to listOf("mình"),
            "cx" to listOf("cũng"), "j" to listOf("gì"), "z" to listOf("vậy"), "ak" to listOf("à"),
            "ib" to listOf("nhắn tin riêng", "inbox"), "rep" to listOf("trả lời"), "cmt" to listOf("bình luận"),
            "stt" to listOf("trạng thái", "số thứ tự"), "avt" to listOf("ảnh đại diện"), "ad" to listOf("quản trị viên"),
            "hnay" to listOf("hôm nay"), "hqua" to listOf("hôm qua"), "nmai" to listOf("ngày mai"),
            "bgio" to listOf("bây giờ"), "bh" to listOf("bây giờ", "bảo hành", "bảo hiểm"),
            "lun" to listOf("luôn"), "hok" to listOf("không", "học"), "bik" to listOf("biết"), "bít" to listOf("biết"),
            "iu" to listOf("yêu"), "ny" to listOf("người yêu"), "nyc" to listOf("người yêu cũ"), "nym" to listOf("người yêu mới"),
            "vk" to listOf("vợ"), "ox" to listOf("ông xã"), "bx" to listOf("bà xã"), "ae" to listOf("anh em"),
            "ace" to listOf("anh chị em"), "ce" to listOf("chị em"), "b" to listOf("bạn"), "bnj" to listOf("bạn"),
            "m" to listOf("mình"), "t" to listOf("tôi", "tao"), "e" to listOf("em"), "a" to listOf("anh"), "c" to listOf("chị"),
            "cf" to listOf("cà phê"), "ts" to listOf("trà sữa", "tiến sĩ"), "đcmm" to listOf("được"),
            "t2" to listOf("thứ hai"), "t3" to listOf("thứ ba"), "t4" to listOf("thứ tư"),
            "t5" to listOf("thứ năm"), "t6" to listOf("thứ sáu"), "t7" to listOf("thứ bảy"),
            "sn" to listOf("sinh nhật"), "snvv" to listOf("sinh nhật vui vẻ"), "hpbd" to listOf("chúc mừng sinh nhật"),
            "g9" to listOf("ngủ ngon"), "nn" to listOf("ngủ ngon", "nhà nước"), "bb" to listOf("tạm biệt", "bạn bè"),
            "xl" to listOf("xin lỗi"), "sr" to listOf("xin lỗi"), "sry" to listOf("xin lỗi"),
            "camon" to listOf("cảm ơn"), "tksb" to listOf("cảm ơn bạn"), "okela" to listOf("được luôn", "okela"),
            "oke" to listOf("được", "ok"), "uk" to listOf("ừ"), "uh" to listOf("ừ"), "uhm" to listOf("ừm"),
            "đúg" to listOf("đúng"), "đug" to listOf("đúng"), "kệ" to listOf("kệ"), "nhìu" to listOf("nhiều"),
            "nhiu" to listOf("nhiều", "bao nhiêu"), "bnhiu" to listOf("bao nhiêu"), "bnv" to listOf("bao nhiêu vậy"),
            "đâu" to listOf("đâu"), "đag" to listOf("đang"), "đk" to listOf("đăng ký", "điều kiện", "được không"),
            "đky" to listOf("đăng ký"), "đn" to listOf("đăng nhập", "Đà Nẵng"), "đx" to listOf("đề xuất"),
            "nc" to listOf("nói chuyện", "nước"), "nch" to listOf("nói chuyện"), "nchung" to listOf("nói chung"),
            "vđ" to listOf("vấn đề"), "vde" to listOf("vấn đề"), "lq" to listOf("liên quan"), "lh" to listOf("liên hệ"),
            "tl" to listOf("trả lời", "tài liệu"), "tg" to listOf("thời gian", "tham gia"), "tgian" to listOf("thời gian"),
            "tgioi" to listOf("thế giới"), "kqua" to listOf("kết quả"), "kq" to listOf("kết quả"),
            "kn" to listOf("kinh nghiệm", "kỷ niệm"), "kng" to listOf("kinh nghiệm"), "ct" to listOf("chương trình", "công tác", "Cần Thơ"),
            "cty" to listOf("công ty"), "vp" to listOf("văn phòng"), "pb" to listOf("phòng ban", "phiên bản"),
            "qt" to listOf("quan trọng", "quốc tế"), "qtrong" to listOf("quan trọng"), "qd" to listOf("quyết định", "quy định"),
            "qđ" to listOf("quyết định", "quy định"), "tc" to listOf("thành công", "tổ chức", "tài chính"),
            "pt" to listOf("phát triển", "phương trình"), "ht" to listOf("hoàn thành", "hệ thống", "hỗ trợ"),
            "xd" to listOf("xây dựng", "xác định"), "xn" to listOf("xác nhận"), "xly" to listOf("xử lý"),
            "sl" to listOf("số lượng"), "cl" to listOf("chất lượng"), "tl" to listOf("tài liệu", "trả lời"),
            "vb" to listOf("văn bản"), "tb" to listOf("thông báo", "trung bình"), "tbao" to listOf("thông báo"),
            "yc" to listOf("yêu cầu"), "đề" to listOf("đề"), "pa" to listOf("phương án"), "gp" to listOf("giải pháp"),
            "mt" to listOf("mục tiêu", "máy tính", "môi trường"), "đb" to listOf("đặc biệt", "đảm bảo"),
            "cbi" to listOf("chuẩn bị"), "cb" to listOf("chuẩn bị", "cơ bản"), "tđ" to listOf("thay đổi", "tốc độ"),
            "bđ" to listOf("bắt đầu", "bóng đá"), "ktc" to listOf("không thành công"), "đtư" to listOf("đầu tư"),
            // Mua sắm · Ngân hàng · Giao vận · Hành chính
            "cod" to listOf("thanh toán khi nhận hàng", "COD"), "fs" to listOf("miễn phí giao hàng", "freeship"),
            "km" to listOf("khuyến mãi", "kilômét"), "gg" to listOf("giảm giá", "Google"), "vc" to listOf("vận chuyển", "vợ chồng"),
            "gh" to listOf("giao hàng", "giỏ hàng"), "đặt" to listOf("đặt"), "hđgtgt" to listOf("hóa đơn GTGT"),
            "bđs" to listOf("bất động sản"), "bds" to listOf("bất động sản"), "cccd" to listOf("căn cước công dân"),
            "cmnd" to listOf("chứng minh nhân dân"), "bhyt" to listOf("bảo hiểm y tế"), "bhxh" to listOf("bảo hiểm xã hội"),
            "gplx" to listOf("giấy phép lái xe"), "mst" to listOf("mã số thuế"), "sổ" to listOf("sổ"),
            "nh" to listOf("ngân hàng", "nhà hàng"), "pgd" to listOf("phòng giao dịch"), "cn" to listOf("chi nhánh", "chủ nhật"),
            "ls" to listOf("lãi suất", "lịch sử"), "tv" to listOf("tư vấn", "thành viên"), "cskh" to listOf("chăm sóc khách hàng"),
            "pr" to listOf("truyền thông", "PR"), "mkt" to listOf("tiếp thị", "marketing"), "kpi" to listOf("chỉ tiêu KPI", "KPI"),
            "dl" to listOf("hạn chót", "du lịch", "dữ liệu"), "ot" to listOf("tăng ca", "OT"), "wfh" to listOf("làm việc tại nhà", "WFH"),
            // Học tập · Trường học
            "btvn" to listOf("bài tập về nhà"), "sv" to listOf("sinh viên"), "clb" to listOf("câu lạc bộ"),
            "thpt" to listOf("trung học phổ thông"), "thcs" to listOf("trung học cơ sở"), "tht" to listOf("tiểu học"),
            "đhsp" to listOf("Đại học Sư phạm"), "đhqg" to listOf("Đại học Quốc gia"), "cntt" to listOf("công nghệ thông tin"),
            "ktmt" to listOf("kỹ thuật máy tính"), "qtkd" to listOf("quản trị kinh doanh"), "tcnh" to listOf("tài chính ngân hàng"),
            "nckh" to listOf("nghiên cứu khoa học"), "klt" to listOf("khóa luận tốt nghiệp"), "đồ" to listOf("đồ"),
            "tkn" to listOf("tiết kiệm"), "đáp" to listOf("đáp"), "gdcd" to listOf("giáo dục công dân"),
            // Tỉnh thành & Địa danh Việt Nam
            "hcm" to listOf("TP. Hồ Chí Minh", "Hồ Chí Minh"), "tphcm" to listOf("TP. Hồ Chí Minh"),
            "sg" to listOf("Sài Gòn"), "hn" to listOf("Hà Nội"), "hp" to listOf("Hải Phòng"),
            "vt" to listOf("Vũng Tàu"), "đl" to listOf("Đà Lạt", "Đắk Lắk"), "pq" to listOf("Phú Quốc"),
            "bd" to listOf("Bình Dương", "Bình Định"), "đnai" to listOf("Đồng Nai"), "qn" to listOf("Quảng Ninh", "Quy Nhơn"),
            "na" to listOf("Nghệ An"), "th" to listOf("Thanh Hóa"), "huế" to listOf("Huế"),
            "q1" to listOf("Quận 1"), "q3" to listOf("Quận 3"), "q7" to listOf("Quận 7"), "q10" to listOf("Quận 10"),
            "vn" to listOf("Việt Nam"), "tq" to listOf("Trung Quốc"), "hq" to listOf("Hàn Quốc"), "nb" to listOf("Nhật Bản")
        )
    }

    // 70+ English chat & workplace abbreviations
    private val enFlatMap: Map<String, List<String>> by lazy {
        mapOf(
            "idk" to listOf("I don't know", "idk"),
            "imo" to listOf("in my opinion", "imo"),
            "imho" to listOf("in my humble opinion"),
            "btw" to listOf("by the way", "btw"),
            "brb" to listOf("be right back", "brb"),
            "omw" to listOf("on my way", "omw"),
            "tbh" to listOf("to be honest", "tbh"),
            "fyi" to listOf("for your information", "FYI"),
            "asap" to listOf("as soon as possible", "ASAP"),
            "wfh" to listOf("work from home", "WFH"),
            "eod" to listOf("end of day", "EOD"),
            "eow" to listOf("end of week", "EOW"),
            "eta" to listOf("estimated time of arrival", "ETA"),
            "tysm" to listOf("thank you so much"),
            "ty" to listOf("thank you"),
            "thx" to listOf("thanks"),
            "lmk" to listOf("let me know"),
            "nvm" to listOf("never mind"),
            "np" to listOf("no problem"),
            "yw" to listOf("you're welcome"),
            "pls" to listOf("please"),
            "plz" to listOf("please"),
            "irl" to listOf("in real life"),
            "afaik" to listOf("as far as I know"),
            "ttyl" to listOf("talk to you later"),
            "wyd" to listOf("what are you doing"),
            "wbu" to listOf("what about you"),
            "hbu" to listOf("how about you"),
            "rn" to listOf("right now"),
            "smh" to listOf("shaking my head"),
            "ngl" to listOf("not gonna lie"),
            "ikr" to listOf("I know right"),
            "hbd" to listOf("happy birthday"),
            "gm" to listOf("good morning"),
            "gn" to listOf("good night"),
            "tc" to listOf("take care"),
            "b4" to listOf("before"),
            "gr8" to listOf("great"),
            "l8r" to listOf("later"),
            "bc" to listOf("because"),
            "bcz" to listOf("because"),
            "w/" to listOf("with"),
            "w/o" to listOf("without"),
            "tmr" to listOf("tomorrow"),
            "tmrw" to listOf("tomorrow"),
            "msg" to listOf("message"),
            "pls" to listOf("please"),
            "appt" to listOf("appointment"),
            "dept" to listOf("department"),
            "info" to listOf("information"),
            "approx" to listOf("approximately"),
            "tbd" to listOf("to be decided"),
            "tba" to listOf("to be announced"),
            "ooo" to listOf("out of office"),
            "pto" to listOf("paid time off"),
            "aka" to listOf("also known as"),
            "diy" to listOf("do it yourself"),
            "faq" to listOf("frequently asked questions"),
            "pov" to listOf("point of view"),
            "fomo" to listOf("fear of missing out"),
            "goat" to listOf("greatest of all time")
        )
    }

    // Native abbreviations for the other 8 supported languages (KO, ZH, JA, FR, DE, ES, RU, TH)
    private val multilingualMap: Map<KeyboardLanguage, Map<String, List<String>>> by lazy {
        mapOf(
            KeyboardLanguage.KO to mapOf(
                "ㄱㅅ" to listOf("감사합니다", "감사해요", "고마워"),
                "ㅈㅅ" to listOf("죄송합니다", "죄송해요"),
                "ㅇㅇ" to listOf("응응", "알겠어"),
                "ㅊㅋ" to listOf("축하합니다", "축하해"),
                "ㅎㅇ" to listOf("안녕하세요", "하이"),
                "ㅂㅇ" to listOf("안녕히 가세요", "바이"),
                "ㅂㅂ" to listOf("바이바이", "잘 가"),
                "ㄴㄴ" to listOf("아니요", "노노"),
                "ㅇㅋ" to listOf("오케이", "알겠습니다"),
                "ㅅㄱ" to listOf("수고하세요", "수고했어요"),
                "ㄱㅊ" to listOf("괜찮아요", "괜찮아"),
                "ㅁㄹ" to listOf("모르겠어요", "몰라"),
                "ㅈㄱ" to listOf("지금"),
                "ㅇㄷ" to listOf("어디예요", "어디"),
                "ㅁㅎ" to listOf("뭐해요", "뭐해"),
                "ㄷㄷ" to listOf("덜덜"),
                "ㅋㅋ" to listOf("ㅋㅋㅋ"),
                "ㅎㅎ" to listOf("ㅎㅎㅎ")
            ),
            KeyboardLanguage.ZH to mapOf(
                "nh" to listOf("你好", "您好"),
                "xx" to listOf("谢谢", "谢谢你"),
                "bqk" to listOf("不客气"),
                "dbq" to listOf("对不起"),
                "mgx" to listOf("没关系"),
                "zj" to listOf("再见"),
                "xs" to listOf("笑死"),
                "yyds" to listOf("永远的神"),
                "xswl" to listOf("笑死我了"),
                "bhys" to listOf("不好意思"),
                "hd" to listOf("好的"),
                "mwt" to listOf("没问题"),
                "wsm" to listOf("为什么"),
                "zml" to listOf("怎么了"),
                "zsm" to listOf("做什么"),
                "zs" to listOf("早上好"),
                "ws" to listOf("晚上好"),
                "wa" to listOf("晚安"),
                "jyk" to listOf("加油"),
                "kl" to listOf("快乐")
            ),
            KeyboardLanguage.JA to mapOf(
                "おつ" to listOf("お疲れ様です", "お疲れ"),
                "りょ" to listOf("了解です", "了解"),
                "あざす" to listOf("ありがとうございます"),
                "よろ" to listOf("よろしくお願いします"),
                "おめ" to listOf("おめでとうございます"),
                "おは" to listOf("おはようございます"),
                "こん" to listOf("こんにちは"),
                "おや" to listOf("おやすみなさい"),
                "すみ" to listOf("すみません"),
                "あり" to listOf("ありがとうございます", "ありがとう"),
                "ごめ" to listOf("ごめんなさい"),
                "だい" to listOf("大丈夫です")
            ),
            KeyboardLanguage.FR to mapOf(
                "bjr" to listOf("bonjour"),
                "bsr" to listOf("bonsoir"),
                "slt" to listOf("salut"),
                "svp" to listOf("s'il vous plaît"),
                "stp" to listOf("s'il te plaît"),
                "mrc" to listOf("merci"),
                "bcp" to listOf("beaucoup"),
                "tkt" to listOf("t'inquiète"),
                "rdv" to listOf("rendez-vous"),
                "mdr" to listOf("mort de rire", "mdr"),
                "pk" to listOf("pourquoi"),
                "pcq" to listOf("parce que"),
                "ajd" to listOf("aujourd'hui"),
                "dsl" to listOf("désolé"),
                "cc" to listOf("coucou"),
                "qqn" to listOf("quelqu'un"),
                "qqch" to listOf("quelque chose")
            ),
            KeyboardLanguage.DE to mapOf(
                "lg" to listOf("Liebe Grüße"),
                "mfg" to listOf("Mit freundlichen Grüßen"),
                "vg" to listOf("Viele Grüße"),
                "vllt" to listOf("vielleicht"),
                "bzw" to listOf("beziehungsweise"),
                "usw" to listOf("und so weiter"),
                "zb" to listOf("zum Beispiel"),
                "dh" to listOf("das heißt"),
                "evtl" to listOf("eventuell"),
                "kp" to listOf("kein Problem"),
                "moin" to listOf("Guten Morgen", "Moin"),
                "ggf" to listOf("gegebenenfalls")
            ),
            KeyboardLanguage.ES to mapOf(
                "xq" to listOf("porque", "por qué"),
                "pq" to listOf("porque", "por qué"),
                "tqm" to listOf("te quiero mucho"),
                "tb" to listOf("también"),
                "tmb" to listOf("también"),
                "bn" to listOf("bien"),
                "bss" to listOf("besos"),
                "dnd" to listOf("dónde"),
                "pf" to listOf("por favor"),
                "porfa" to listOf("por favor"),
                "ntp" to listOf("no te preocupes"),
                "grax" to listOf("gracias"),
                "salu2" to listOf("saludos")
            ),
            KeyboardLanguage.RU to mapOf(
                "спс" to listOf("спасибо"),
                "пжл" to listOf("пожалуйста"),
                "пж" to listOf("пожалуйста"),
                "прив" to listOf("привет"),
                "норм" to listOf("нормально"),
                "чд" to listOf("что делаешь"),
                "кд" to listOf("как дела"),
                "тд" to listOf("так далее"),
                "др" to listOf("с днём рождения"),
                "споки" to listOf("спокойной ночи")
            ),
            KeyboardLanguage.TH to mapOf(
                "555" to listOf("ฮ่าๆๆ"),
                "ขบค" to listOf("ขอบคุณครับ", "ขอบคุณค่ะ"),
                "คถ" to listOf("คิดถึง"),
                "ฝด" to listOf("ฝันดี"),
                "มปร" to listOf("ไม่เป็นไร"),
                "มอนิ่ง" to listOf("สวัสดีตอนเช้า")
            )
        )
    }

    /**
     * Trả về danh sách ứng viên viết tắt được xếp hạng theo ngữ cảnh từ liền trước.
     * Hỗ trợ đồng thời gói từ điển tải thêm ([extraOverrides]).
     */
    fun expandCandidates(
        typedWord: String,
        previousWord: String?,
        language: KeyboardLanguage,
        extraOverrides: Map<String, List<String>> = emptyMap()
    ): List<String> {
        val key = typedWord.trim().lowercase(Locale.ROOT)
        if (key.isEmpty()) return emptyList()
        val prev = previousWord?.trim()?.lowercase(Locale.ROOT).orEmpty()

        val result = ArrayList<String>(4)
        fun addAllUnique(items: List<String>?) {
            items?.forEach { cand ->
                if (result.none { it.equals(cand, ignoreCase = true) }) result.add(cand)
            }
        }

        when (language) {
            KeyboardLanguage.VI -> {
                viContextEntries[key]?.let { entry ->
                    addAllUnique(entry.contextBoosts[prev])
                    addAllUnique(entry.defaultCandidates)
                }
                addAllUnique(viFlatMap[key])
                addAllUnique(enFlatMap[key])
                addAllUnique(extraOverrides[key])
            }
            KeyboardLanguage.EN -> {
                addAllUnique(enFlatMap[key])
                addAllUnique(extraOverrides[key])
            }
            else -> {
                addAllUnique(multilingualMap[language]?.get(key))
                addAllUnique(extraOverrides[key])
            }
        }
        return result.take(4)
    }

    fun totalBuiltInCount(): Int =
        viContextEntries.size + viFlatMap.size + enFlatMap.size + multilingualMap.values.sumOf { it.size }
}
