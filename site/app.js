/* ==========================================================================
   LuminaKey Showcase — Interactive 3D Scroll, 10-Theme Switcher, I18n & Releases
   ========================================================================== */

const THEMES = [
  {
    id: "a_luc",
    groupVi: "Lục",
    groupEn: "Forest",
    nameVi: "Lục · Rừng sương",
    nameEn: "Forest · Misty Pine",
    photo: "assets/themes/nen_a_luc.webp",
    keys: "dark",
    accent: "#FFC27A",
    onAccent: "#2A1A06",
    accentRgb: "255, 194, 122",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.18) 0%, rgba(0,0,0,0.28) 100%)",
    bgFallback: "#152622"
  },
  {
    id: "a_vang",
    groupVi: "Vàng",
    groupEn: "Gold",
    nameVi: "Vàng · Đồi cát chiều",
    nameEn: "Gold · Dusk Dunes",
    photo: "assets/themes/nen_a_vang.webp",
    keys: "dark",
    accent: "#F6B81A",
    onAccent: "#1B1603",
    accentRgb: "246, 184, 26",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.34) 0%, rgba(0,0,0,0.40) 100%)",
    bgFallback: "#2e2214"
  },
  {
    id: "d_vang",
    groupVi: "Vàng",
    groupEn: "Gold",
    nameVi: "Vàng · Nắng sớm",
    nameEn: "Gold · Morning Light",
    photo: "assets/themes/nen_d_vang.webp",
    keys: "light",
    accent: "#F6B81A",
    onAccent: "#1B1603",
    accentRgb: "246, 184, 26",
    scrim: "linear-gradient(180deg, rgba(255,255,255,0.10) 0%, rgba(255,255,255,0.18) 100%)",
    bgFallback: "#ebe0cc"
  },
  {
    id: "e_vang",
    groupVi: "Vàng",
    groupEn: "Gold",
    nameVi: "Vàng · Hổ phách",
    nameEn: "Gold · Warm Amber",
    photo: "assets/themes/nen_e_vang.webp",
    keys: "dark",
    accent: "#F6B81A",
    onAccent: "#1B1603",
    accentRgb: "246, 184, 26",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.34) 0%, rgba(0,0,0,0.40) 100%)",
    bgFallback: "#2b1d12"
  },
  {
    id: "d_xanh",
    groupVi: "Xanh",
    groupEn: "Blue",
    nameVi: "Xanh · Trăng đêm",
    nameEn: "Blue · Crescent Night",
    photo: "assets/themes/nen_d_xanh.webp",
    keys: "dark",
    accent: "#A9CBFF",
    onAccent: "#0A1B33",
    accentRgb: "169, 203, 255",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.18) 0%, rgba(0,0,0,0.28) 100%)",
    bgFallback: "#0e1d33"
  },
  {
    id: "a_xanh",
    groupVi: "Xanh",
    groupEn: "Blue",
    nameVi: "Xanh · Đỉnh mây",
    nameEn: "Blue · Alpine Mist",
    photo: "assets/themes/nen_a_xanh.webp",
    keys: "dark",
    accent: "#A9CBFF",
    onAccent: "#0A1B33",
    accentRgb: "169, 203, 255",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.34) 0%, rgba(0,0,0,0.40) 100%)",
    bgFallback: "#14263b"
  },
  {
    id: "b_hong",
    groupVi: "Hồng",
    groupEn: "Rose",
    nameVi: "Hồng · Bình minh dịu",
    nameEn: "Rose · Soft Dawn",
    photo: "assets/themes/nen_b_hong.webp",
    keys: "light",
    accent: "#B93A6B",
    onAccent: "#FFFFFF",
    accentRgb: "185, 58, 107",
    scrim: "linear-gradient(180deg, rgba(255,255,255,0.10) 0%, rgba(255,255,255,0.18) 100%)",
    bgFallback: "#f2dce4"
  },
  {
    id: "c_den",
    groupVi: "Đen",
    groupEn: "Obsidian",
    nameVi: "Đen · Đường cong ánh sáng",
    nameEn: "Obsidian · Light Arc",
    photo: "assets/themes/nen_c_den.webp",
    keys: "dark",
    accent: "#F2F4F5",
    onAccent: "#101215",
    accentRgb: "242, 244, 245",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.16) 0%, rgba(0,0,0,0.24) 100%)",
    bgFallback: "#121417"
  },
  {
    id: "b_den",
    groupVi: "Đen",
    groupEn: "Obsidian",
    nameVi: "Đen · Vệt sương",
    nameEn: "Obsidian · Silk Grain",
    photo: "assets/themes/nen_b_den.webp",
    keys: "dark",
    accent: "#F2F4F5",
    onAccent: "#101215",
    accentRgb: "242, 244, 245",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.16) 0%, rgba(0,0,0,0.24) 100%)",
    bgFallback: "#141618"
  },
  {
    id: "d_den",
    groupVi: "Đen",
    groupEn: "Obsidian",
    nameVi: "Đen · Nhật thực",
    nameEn: "Obsidian · Eclipse",
    photo: "assets/themes/nen_d_den.webp",
    keys: "dark",
    accent: "#F2F4F5",
    onAccent: "#101215",
    accentRgb: "242, 244, 245",
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.16) 0%, rgba(0,0,0,0.24) 100%)",
    bgFallback: "#101215"
  }
];

const I18N = {
  vi: {
    "nav.story": "Tính năng",
    "nav.themes": "Giao diện",
    "nav.details": "Chi tiết",
    "nav.privacy": "Riêng tư",
    "nav.install": "Cài đặt",
    "nav.download": "Tải APK",
    "hero.eyebrow": "Mã nguồn mở · Android 7.0 đến 16",
    "hero.title1": "Gõ tiếng Việt mượt tay,",
    "hero.title2": "ảnh nền sắc nét trên từng phím",
    "hero.lead": "LuminaKey là bàn phím tiếng Việt cho Android viết bằng Kotlin và Jetpack Compose. Gõ Telex hoặc VNI chuẩn từng vần khó, giữ nguyên từ tiếng Anh khi nhắn tin song ngữ và không theo dõi ô mật khẩu.",
    "hero.downloadCta": "Tải APK mới nhất",
    "hero.githubCta": "Xem mã nguồn trên GitHub",
    "hero.noLoginNote": "Cài là dùng ngay, không cần đăng nhập",
    "release.loading": "GitHub Releases · snowgemm/LuminaKey",
    "metric.engine": "Từ điển kiểm chứng Telex và VNI",
    "metric.themes": "Ảnh nền thật và bảng màu",
    "metric.privacy": "Ghi nhận ở ô mật khẩu",
    "float.telexTitle": "Bộ gõ đã kiểm chứng",
    "float.contrastTitle": "Tự giữ chữ dễ đọc",
    "chat.in1": "Mai mấy giờ mình đi vậy?",
    "chat.in2": "Nhớ mang áo khoác nha, trên đó lạnh lắm",
    "chat.out1": "6 giờ sáng ở bến xe nhé",
    "story.kicker": "Trình diễn theo cuộn",
    "story.title": "Bốn điểm khác biệt bạn cảm nhận ngay khi gõ",
    "story.desc": "Cuộn xuống hoặc chạm từng mục để quan sát khung máy 3D chuyển đổi giữa từng tính năng thực tế của LuminaKey.",
    "story.tab0": "Bộ gõ",
    "story.tab1": "Bảng nhớ",
    "story.tab2": "Xoay ngang",
    "story.tab3": "Công cụ",
    "ch1.title": "Bộ gõ tiếng Việt 681/681 từ điển",
    "ch1.desc": "Xử lý gọn cả vần ba khó (ngoèo, ngoáo, khuỷu, rượu) lẫn từ tiếng Anh, URL và email (www, was, two, cursor, https://, user@gmail.com). Bỏ quy tắc w → ư đứng riêng nên không nhảy dấu vặt khi nhắn tin song ngữ.",
    "tone.modern": "Dấu mới (hoà)",
    "tone.classic": "Dấu cũ (hòa)",
    "ch2.title": "Bảng nhớ tự co giãn và dán mã OTP",
    "ch2.desc": "Lưới so le tự co giãn theo độ dài từng đoạn chữ đã chép, hiển thị cả ảnh chụp màn hình gần đây và ghim mục hay dùng. Mã OTP hay số điện thoại vừa nhận hiện ngay thành nút dán ở đầu bảng.",
    "ch3.title": "Xoay ngang thu gọn ôm nền, chặn vuốt nhầm",
    "ch3.desc": "Khi xoay ngang máy, bàn phím tự thu gọn về giữa với khung nền ôm gọn đúng tỉ lệ, cỡ chữ và bo góc cân đối. Toàn bộ vùng phím chặn thao tác vuốt quay lại của hệ thống để không bị thoát nhầm khi gõ nhanh ở mép màn hình.",
    "ch4.title": "Đủ công cụ ngay trong khung nhắn tin",
    "ch4.desc": "Mở nhanh Bảng nhớ, Dịch, Viết lại, Quét chữ bằng máy ảnh, Viết tay tiếng Việt, bảng Con trỏ có Hoàn tác / Làm lại và chế độ Một tay. Mọi công cụ dùng chung ảnh nền và màu nhấn của bàn phím.",
    "screen0.peer": "Gõ song ngữ Việt – Anh",
    "screen0.b1": "Gửi mình file nhạc với link cursor nha",
    "screen1.peer": "Xác nhận đơn hàng",
    "screen1.b1": "Nhập mã OTP 6 số gửi về SMS để hoàn tất",
    "screen1.clipTitle": "Bảng nhớ (4)",
    "screen1.autoGrid": "Tự co giãn",
    "screen1.otpLabel": "Mã OTP: 482913",
    "screen1.paste": "Dán",
    "screen1.pinned": "Đã ghim",
    "screen1.card1": "Số nhà 18, ngõ 42 đường Láng, giao giờ hành chính giúp mình nhé.",
    "screen1.card2": "0912 345 678",
    "screen1.card3": "Hẹn 19h ở quán cũ",
    "screen1.shot": "Ảnh chụp",
    "screen1.card4": "Screenshot_0912.png",
    "screen2.bar": "Tìm trên YouTube · Chế độ ngang thu gọn",
    "screen2.shield": "Chặn vuốt Back",
    "screen3.peer": "Thanh công cụ tích hợp",
    "screen3.b1": "Nhờ bạn dịch nhanh đoạn này sang tiếng Anh giúp mình",
    "screen3.input": "Bấm chọn công cụ ngay bên dưới",
    "tool.clip": "Bảng nhớ",
    "tool.translate": "Dịch",
    "tool.rewrite": "Viết lại",
    "tool.ocr": "Quét chữ",
    "tool.hand": "Viết tay",
    "tool.cursor": "Con trỏ",
    "tool.onehand": "Một tay",
    "tool.settings": "Cài đặt",
    "themes.kicker": "Ảnh thật làm nền",
    "themes.title": "10 bộ ảnh nền có sẵn, tự giữ chữ rõ ràng trên từng phím",
    "themes.desc": "Không nền xám phẳng, không họa tiết rối mắt. Bấm từng ảnh thu nhỏ bên dưới để xem phím và màu nhấn đổi thật ngay trên trang.",
    "themes.pickerHelp": "Chọn bất kỳ trong 10 ảnh nền tích hợp bên dưới. Các ảnh sáng tự chuyển sang bộ phím chữ đậm để giữ độ tương phản cao.",
    "themes.fact1": "120 bảng màu có sẵn",
    "themes.fact2": "8 dáng phím × 6 kiểu nền",
    "themes.fact3": "32 font chữ + file font riêng",
    "themes.fact4": "Xuất và nhập gói .zip",
    "themes.darkKeys": "Phím tối",
    "themes.lightKeys": "Phím sáng",
    "sheet.kicker": "Ảnh chụp thật từ ứng dụng",
    "sheet.title": "Xem toàn bộ màn hình thật và 10 chủ đề",
    "sheet.desc": "Mở ảnh độ phân giải đầy đủ của màn hình Cài đặt, Giao diện, Thanh công cụ và cả 10 bộ ảnh nền thực tế.",
    "sheet.zoom": "Phóng to ảnh thật",
    "bento.kicker": "Chi tiết kỹ thuật",
    "bento.title": "Chăm chút từ độ nhạy phím tới dung lượng RAM",
    "bento.c1.tag": "CỬ CHỈ & NHẬP LIỆU",
    "bento.c1.title": "Gõ hai ngón nhanh, vuốt con trỏ và xóa nguyên từ",
    "bento.c1.desc": "Hai ngón chạm chồng nhau không rơi chữ, vuốt phím cách di chuyển con trỏ hai chiều không vỡ emoji hay trượt dòng, và vuốt trái phím Xóa kèm bôi đậm xem trước từ sắp xóa.",
    "bento.c1.chip1": "Gõ chồng 2 ngón",
    "bento.c1.chip2": "Con trỏ 2 chiều giữ nguyên emoji",
    "bento.c1.chip3": "Vuốt xóa kèm xem trước",
    "bento.c2.tag": "GÕ TẮT & SỐ TIỀN",
    "bento.c2.title": "Gõ tắt cả câu và tự định dạng số tiền",
    "bento.c2.desc": "Tạo từ viết tắt để bấm dấu cách là bung cả đoạn địa chỉ hay lời chào. Gõ nhanh 150k hay 2tr5 hiện ngay gợi ý 150.000đ, 2.500.000đ.",
    "bento.c3.tag": "AI (TÙY CHỌN)",
    "bento.c3.title": "Dịch và viết lại câu tự nhiên bằng khóa riêng",
    "bento.c3.desc": "Dán khóa OpenRouter của bạn để dịch nhanh, sửa lỗi hoặc viết lại theo kiểu Tự nhiên như người viết. Tắt mục này hoặc bật Không dùng mạng là hoàn toàn ngoại tuyến.",
    "bento.c4.tag": "BỐ CỤC PHÍM",
    "bento.c4.title": "QWERTY, Dvorak, Colemak và hàng lập trình",
    "bento.c4.desc": "Chuyển nhanh bố cục chữ, bật hàng số riêng cho màn hình dọc, ngang hoặc ô mật khẩu, kèm hàng ký tự lập trình khi cần.",
    "bento.c5.tag": "ANDROID 7 – 16",
    "bento.c5.title": "Mượt trên máy cũ lẫn đời mới",
    "bento.c5.desc": "Không dùng hiệu ứng làm mờ nặng khung hình. Bộ nhớ đệm ảnh nền tự điều chỉnh theo RAM máy và có sẵn Chế độ nhẹ cho máy cấu hình thấp.",
    "privacy.kicker": "Riêng tư minh bạch",
    "privacy.title": "Mọi cam kết đều kiểm chứng được trong mã nguồn",
    "privacy.p1.t": "Không học, không lưu ở ô mật khẩu",
    "privacy.p1.d": "Tự động tắt học từ, tắt gợi ý và không ghi bảng nhớ khi con trỏ nằm trong ô mật khẩu.",
    "privacy.p2.t": "Không cần đăng nhập để dùng",
    "privacy.p2.d": "Đăng nhập Google chỉ là tùy chọn nếu bạn muốn đồng bộ cài đặt hoặc chia sẻ giao diện cộng đồng.",
    "privacy.p3.t": "Chỉ gửi chữ khi bạn chủ động bấm",
    "privacy.p3.d": "Chữ chỉ rời máy khi bạn bấm Dịch, Viết lại, Quét chữ hoặc dùng nhập giọng nói của hệ thống.",
    "privacy.p4.t": "Dữ liệu nhạy cảm nằm gọn trên máy",
    "privacy.p4.d": "Khóa AI, bảng nhớ và từ đã học được tách khỏi Google Auto Backup; chế độ Ẩn danh và Không dùng mạng bật ngay khi cần.",
    "install.kicker": "Cài trong một phút",
    "install.title": "Tải APK và bật bàn phím trong 3 bước",
    "install.s1.t": "Tải tệp APK mới nhất",
    "install.s1.d": "Tải trực tiếp từ GitHub Releases chính thức (cần Android 7.0 trở lên) rồi mở tệp để cài.",
    "install.s2.t": "Bật LuminaKey trong cài đặt Android",
    "install.s2.d": "Mở app LuminaKey, bấm nút \"Bật LuminaKey\" và gạt bật trong danh sách bàn phím của máy.",
    "install.s3.t": "Chọn làm bàn phím mặc định",
    "install.s3.d": "Quay lại ứng dụng, bấm \"Chọn LuminaKey\" và bắt đầu gõ tiếng Việt ngay lập tức.",
    "install.warning": "Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Hệ thống luôn hiện câu này với mọi bàn phím cài thêm.",
    "install.cta": "Tải APK từ GitHub Releases",
    "install.allReleases": "Tất cả phiên bản",
    "footer.license": "Apache 2.0",
    "footer.issues": "Báo lỗi",
    "footer.note": "LuminaKey: bàn phím tiếng Việt mã nguồn mở (Apache 2.0) cho Android, viết bằng Kotlin và Jetpack Compose."
  },
  en: {
    "nav.story": "Features",
    "nav.themes": "Themes",
    "nav.details": "Details",
    "nav.privacy": "Privacy",
    "nav.install": "Install",
    "nav.download": "Get APK",
    "hero.eyebrow": "Open Source · Android 7.0 to 16",
    "hero.title1": "Fluid Vietnamese typing,",
    "hero.title2": "real photography behind every key",
    "hero.lead": "LuminaKey is a Vietnamese Android keyboard built with Kotlin and Jetpack Compose. Verified Telex and VNI typing across complex rhymes, automatic English preservation, and zero password field tracking.",
    "hero.downloadCta": "Download Latest APK",
    "hero.githubCta": "View Source on GitHub",
    "hero.noLoginNote": "Install and type immediately, no account required",
    "release.loading": "GitHub Releases · snowgemm/LuminaKey",
    "metric.engine": "Dictionary words verified (Telex & VNI)",
    "metric.themes": "Curated photos & color palettes",
    "metric.privacy": "Tracking in password fields",
    "float.telexTitle": "Verified Vietnamese Engine",
    "float.contrastTitle": "Auto-Legible Contrast",
    "chat.in1": "What time are we heading out tomorrow?",
    "chat.in2": "Bring a jacket, it gets cold up there",
    "chat.out1": "6 AM at the bus station",
    "story.kicker": "Scroll-Driven Showcase",
    "story.title": "Four details you notice from the very first sentence",
    "story.desc": "Scroll or tap any chapter to watch the 3D phone transition through LuminaKey's real capabilities.",
    "story.tab0": "Engine",
    "story.tab1": "Clipboard",
    "story.tab2": "Landscape",
    "story.tab3": "Tools",
    "ch1.title": "681 / 681 Verified Vietnamese Engine",
    "ch1.desc": "Handles tricky triphthongs (ngoèo, ngoáo, khuỷu, rượu) while leaving English words, URLs, and emails untouched (www, was, two, cursor, https://, user@gmail.com). Standalone w → ư is gone so bilingual chat never flickers.",
    "tone.modern": "Modern (hoà)",
    "tone.classic": "Classic (hòa)",
    "ch2.title": "Auto-Sizing Clipboard & Instant OTP",
    "ch2.desc": "Staggered multi-column clipboard adapts cleanly to short and long clips, includes recent screenshots and pins, and surfaces incoming SMS OTP codes right at the top.",
    "ch3.title": "Compact Landscape & Edge Back Shield",
    "ch3.desc": "In landscape, the keyboard centers cleanly with a tightly hugging background bed and balanced key scaling. The entire keyboard zone shields against accidental Android system Back gestures.",
    "ch4.title": "Built-In Tools Without Leaving Chat",
    "ch4.desc": "Jump directly to Clipboard, Translate, Rewrite, Camera Text Scan, Vietnamese Handwriting, 2D Cursor with Undo/Redo, and One-Handed mode — all matching your chosen photo theme.",
    "screen0.peer": "Bilingual VI – EN Typing",
    "screen0.b1": "Send me the music file and cursor link",
    "screen1.peer": "Order Verification",
    "screen1.b1": "Enter the 6-digit SMS OTP code to confirm",
    "screen1.clipTitle": "Clipboard (4)",
    "screen1.autoGrid": "Auto-sizing",
    "screen1.otpLabel": "OTP Code: 482913",
    "screen1.paste": "Paste",
    "screen1.pinned": "Pinned",
    "screen1.card1": "18 Lane 42 Lang Road, please deliver during business hours.",
    "screen1.card2": "0912 345 678",
    "screen1.card3": "Meet at 7 PM at our usual spot",
    "screen1.shot": "Screenshot",
    "screen1.card4": "Screenshot_0912.png",
    "screen2.bar": "Search YouTube · Centered Compact Landscape",
    "screen2.shield": "Back Shield On",
    "screen3.peer": "Integrated Tools Panel",
    "screen3.b1": "Could you translate this paragraph to English?",
    "screen3.input": "Pick any tool right below",
    "tool.clip": "Clipboard",
    "tool.translate": "Translate",
    "tool.rewrite": "Rewrite",
    "tool.ocr": "Text Scan",
    "tool.hand": "Handwrite",
    "tool.cursor": "Cursor",
    "tool.onehand": "One-hand",
    "tool.settings": "Settings",
    "themes.kicker": "Real Photography",
    "themes.title": "10 bundled real-photo themes with guaranteed legibility",
    "themes.desc": "No flat gray defaults or noisy procedural backgrounds. Tap any thumbnail below to switch the live keyboard preview and accent palette.",
    "themes.pickerHelp": "Pick any of the 10 bundled photos below. Bright photos automatically switch to dark-ink light keys to preserve strong contrast.",
    "themes.fact1": "120 curated palettes",
    "themes.fact2": "8 key shapes × 6 fills",
    "themes.fact3": "32 fonts + custom files",
    "themes.fact4": "Export & import .zip looks",
    "themes.darkKeys": "Dark keys",
    "themes.lightKeys": "Light keys",
    "sheet.kicker": "Actual App Captures",
    "sheet.title": "Inspect every real screen & all 10 themes",
    "sheet.desc": "Open the full-resolution contact sheet of Settings, Theme Pager, Tools Panel, and all 10 real photo keyboards.",
    "sheet.zoom": "Zoom full capture",
    "bento.kicker": "Engineering Craft",
    "bento.title": "Tuned from rollover precision down to bitmap RAM",
    "bento.c1.tag": "GESTURES & INPUT",
    "bento.c1.title": "Two-thumb rollover, 2D cursor & swipe delete",
    "bento.c1.desc": "Overlapping thumb taps never drop keys. Glide the spacebar in 2D without splitting emoji or drifting across lines, or swipe left from Backspace with live word-deletion preview.",
    "bento.c1.chip1": "2-thumb rollover",
    "bento.c1.chip2": "Emoji-safe 2D cursor",
    "bento.c1.chip3": "Swipe-delete preview",
    "bento.c2.tag": "SHORTCUTS & AMOUNTS",
    "bento.c2.title": "Text shortcuts & instant currency chips",
    "bento.c2.desc": "Expand short triggers into full addresses or replies on Space. Typing 150k or 2tr5 automatically offers formatted 150.000đ and 2.500.000đ chips.",
    "bento.c3.tag": "AI (OPTIONAL)",
    "bento.c3.title": "Natural AI translate & rewrite with your key",
    "bento.c3.desc": "Paste your own OpenRouter key to translate, polish, or Humanize drafts. Turning it off or enabling Offline Mode keeps everything 100% offline.",
    "bento.c4.tag": "LAYOUTS",
    "bento.c4.title": "QWERTY, Dvorak, Colemak & programmer row",
    "bento.c4.desc": "Switch alpha layouts, configure the number row independently for portrait, landscape, or passwords, and toggle a dedicated programmer symbol row.",
    "bento.c5.tag": "ANDROID 7 – 16",
    "bento.c5.title": "Smooth on Android 7 through Android 16",
    "bento.c5.desc": "No heavy live blur that drops frames on older phones. Wallpaper bitmap cache scales dynamically with device RAM alongside an optional Lite Mode.",
    "privacy.kicker": "Verifiable Privacy",
    "privacy.title": "Every promise is enforced in open source code",
    "privacy.p1.t": "Zero learning in password fields",
    "privacy.p1.d": "Automatically disables learning, predictions, and clipboard capture inside password inputs.",
    "privacy.p2.t": "No account required",
    "privacy.p2.d": "Google Sign-In is optional and only used if you choose to sync settings or share community themes.",
    "privacy.p3.t": "Text leaves only when you ask",
    "privacy.p3.d": "Outbound requests happen only when you tap Translate, Rewrite, Text Scan, or system voice input.",
    "privacy.p4.t": "Sensitive data stays off cloud backup",
    "privacy.p4.d": "AI keys, clipboard history, and learned words live in a backup-excluded local store, alongside Incognito and Offline Mode.",
    "install.kicker": "Ready in One Minute",
    "install.title": "Install APK & enable in 3 steps",
    "install.s1.t": "Download the latest APK",
    "install.s1.d": "Grab the latest build from official GitHub Releases (Android 7.0+) and install it.",
    "install.s2.t": "Enable LuminaKey in Android Settings",
    "install.s2.d": "Open LuminaKey, tap \"Enable LuminaKey\", and toggle it on in your keyboard list.",
    "install.s3.t": "Select LuminaKey & start typing",
    "install.s3.d": "Return to the app, tap \"Select LuminaKey\", and start typing Vietnamese right away.",
    "install.warning": "Android displays a standard privacy warning whenever you enable any third-party keyboard. This message is shown by Android for every custom IME.",
    "install.cta": "Download APK",
    "install.allReleases": "All Releases",
    "footer.license": "Apache 2.0",
    "footer.issues": "Report Issue",
    "footer.note": "LuminaKey: open-source (Apache 2.0) Vietnamese keyboard for Android built with Kotlin and Jetpack Compose."
  }
};

const RHYME_SAMPLES = {
  telex: {
    modern: [
      { keys: "ngoeof", out: "ngoèo" },
      { keys: "dduowcj", out: "được" },
      { keys: "hoaf · thuyr", out: "hoà · thuỷ" },
      { keys: "cursor", out: "cursor" }
    ],
    classic: [
      { keys: "ngoeof", out: "ngoèo" },
      { keys: "dduowcj", out: "được" },
      { keys: "hoaf · thuyr", out: "hòa · thủy" },
      { keys: "cursor", out: "cursor" }
    ]
  },
  vni: {
    modern: [
      { keys: "ngoeo2", out: "ngoèo" },
      { keys: "d9uo7c5", out: "được" },
      { keys: "hoa2 · thuy3", out: "hoà · thuỷ" },
      { keys: "ruo7u5", out: "rượu" }
    ],
    classic: [
      { keys: "ngoeo2", out: "ngoèo" },
      { keys: "d9uo7c5", out: "được" },
      { keys: "hoa2 · thuy3", out: "hòa · thủy" },
      { keys: "ruo7u5", out: "rượu" }
    ]
  }
};

function readStoredLang() {
  try {
    return localStorage.getItem("luminakey_lang") === "en" ? "en" : "vi";
  } catch {
    return "vi";
  }
}

function writeStoredLang(lang) {
  try {
    localStorage.setItem("luminakey_lang", lang);
  } catch {
    // Ignore storage errors in private browsing modes
  }
}

let currentLang = readStoredLang();
let activeTheme = THEMES[0];
let activeMode = "telex";
let activeTone = "modern";
let activeChapter = 0;
let themeRequestSeq = 0;
const preloadedThemePhotos = new Map();

const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

/* ==========================================================================
   1. Bilingual I18n Engine
   ========================================================================== */
function applyLanguage(lang) {
  currentLang = lang === "en" ? "en" : "vi";
  writeStoredLang(currentLang);
  document.documentElement.lang = currentLang;

  const dict = I18N[currentLang];
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    if (dict[key]) el.textContent = dict[key];
  });

  document.querySelectorAll(".lang-btn").forEach((btn) => {
    btn.setAttribute("aria-pressed", String(btn.dataset.lang === currentLang));
  });

  const isEn = currentLang === "en";
  document.title = isEn
    ? "LuminaKey — Vietnamese Keyboard for Android"
    : "LuminaKey — Bàn phím tiếng Việt cho Android";

  document.querySelector(".nav-pill")?.setAttribute("aria-label", isEn ? "Main navigation" : "Điều hướng chính");
  document.querySelector(".lang-switch")?.setAttribute("aria-label", isEn ? "Choose language" : "Chọn ngôn ngữ");
  document.getElementById("storyMobileTabs")?.setAttribute("aria-label", isEn ? "Choose feature chapter" : "Chọn mục tính năng");
  document.querySelector(".story-dots")?.setAttribute("aria-label", isEn ? "Switch feature chapter" : "Chuyển mục tính năng");
  document.querySelectorAll(".story-dot").forEach((dot, idx) => {
    dot.setAttribute("aria-label", isEn ? `Chapter ${idx + 1}` : `Mục ${idx + 1}`);
  });
  updateMobileNavAria();
  document.getElementById("themeThumbs")?.setAttribute("aria-label", isEn ? "Choose LuminaKey photo theme" : "Chọn ảnh nền LuminaKey");
  document.getElementById("openSheetBtn")?.setAttribute("aria-label", isEn ? "View actual app screenshots" : "Xem ảnh chụp giao diện thực tế");
  document.getElementById("sheetLightbox")?.setAttribute("aria-label", isEn ? "Actual app screenshots" : "Ảnh chụp giao diện thực tế");
  document.getElementById("closeSheetBtn")?.setAttribute("aria-label", isEn ? "Close" : "Đóng");
  document.getElementById("sheetLightboxImg")?.setAttribute(
    "alt",
    isEn ? "Full contact sheet of real LuminaKey screens and 10 photo themes" : "Toàn bộ màn hình thực tế và 10 ảnh nền của LuminaKey"
  );

  renderThemeMeta();
  renderThemeThumbLabels();
  renderRhymeDemos();
}

/* Mobile Navigation Drawer */
const navMenuBtn = document.getElementById("navMenuBtn");
const mobileNavDrawer = document.getElementById("mobileNavDrawer");
const navWrap = document.querySelector(".nav-wrap");

function updateMobileNavAria() {
  if (!navMenuBtn) return;
  const isOpen = navMenuBtn.getAttribute("aria-expanded") === "true";
  const isEn = currentLang === "en";
  navMenuBtn.setAttribute(
    "aria-label",
    isOpen
      ? (isEn ? "Close navigation menu" : "Đóng menu điều hướng")
      : (isEn ? "Open navigation menu" : "Mở menu điều hướng")
  );
}

function setMobileNavOpen(open) {
  if (!navMenuBtn || !mobileNavDrawer) return;
  navMenuBtn.setAttribute("aria-expanded", String(open));
  mobileNavDrawer.hidden = !open;
  updateMobileNavAria();
}

navMenuBtn?.addEventListener("click", () => {
  const isOpen = navMenuBtn.getAttribute("aria-expanded") === "true";
  setMobileNavOpen(!isOpen);
});

mobileNavDrawer?.querySelectorAll("a").forEach((link) => {
  link.addEventListener("click", () => setMobileNavOpen(false));
});

document.addEventListener("click", (e) => {
  if (!mobileNavDrawer || mobileNavDrawer.hidden) return;
  if (navWrap && !navWrap.contains(e.target)) {
    setMobileNavOpen(false);
  }
});

window.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && mobileNavDrawer && !mobileNavDrawer.hidden) {
    setMobileNavOpen(false);
    navMenuBtn?.focus();
  }
});

document.querySelectorAll(".lang-btn").forEach((btn) => {
  btn.addEventListener("click", () => applyLanguage(btn.dataset.lang));
});

/* ==========================================================================
   2. Telex/VNI & Tone Style Interactive Showcase
   ========================================================================== */
function renderRhymeDemos() {
  const grid = document.getElementById("rhymeDemoGrid");
  const modePill = document.getElementById("screen0ModePill");
  const toneSample = document.getElementById("screen0ToneSample");
  if (!grid) return;

  const list = RHYME_SAMPLES[activeMode][activeTone];
  grid.innerHTML = list
    .map(
      (item) =>
        `<div class="rhyme-pill"><code>${item.keys}</code><strong>${item.out}</strong></div>`
    )
    .join("");

  if (modePill) modePill.textContent = activeMode === "telex" ? "Telex" : "VNI";
  if (toneSample) {
    toneSample.textContent =
      activeTone === "modern" ? "hoà · thuỷ · uý · khoẻ" : "hòa · thủy · úy · khỏe";
  }
}

document.querySelectorAll("[data-mode]").forEach((btn) => {
  btn.addEventListener("click", (e) => {
    e.stopPropagation();
    activeMode = btn.dataset.mode;
    document.querySelectorAll("[data-mode]").forEach((b) => {
      b.setAttribute("aria-pressed", String(b.dataset.mode === activeMode));
    });
    renderRhymeDemos();
  });
});

document.querySelectorAll("[data-tone]").forEach((btn) => {
  btn.addEventListener("click", (e) => {
    e.stopPropagation();
    activeTone = btn.dataset.tone;
    document.querySelectorAll("[data-tone]").forEach((b) => {
      b.setAttribute("aria-pressed", String(b.dataset.tone === activeTone));
    });
    renderRhymeDemos();
  });
});

/* ==========================================================================
   3. 10 Real-Photo Live Theme Gallery
   ========================================================================== */
const thumbsContainer = document.getElementById("themeThumbs");

function buildThemeThumbs() {
  if (!thumbsContainer) return;
  thumbsContainer.innerHTML = THEMES.map(
    (t) => `
      <button
        type="button"
        class="theme-thumb"
        data-theme-id="${t.id}"
        aria-pressed="${t.id === activeTheme.id}"
        aria-label="${t.nameVi}"
      >
        <img src="${t.photo}" alt="${t.nameVi}" loading="lazy" />
        <span data-thumb-group="${t.id}">${currentLang === "en" ? t.groupEn : t.groupVi}</span>
      </button>
    `
  ).join("");

  thumbsContainer.querySelectorAll(".theme-thumb").forEach((btn) => {
    btn.addEventListener("click", () => {
      const found = THEMES.find((t) => t.id === btn.dataset.themeId);
      if (found) selectTheme(found);
    });
  });
}

function renderThemeThumbLabels() {
  THEMES.forEach((t) => {
    const localizedName = currentLang === "en" ? t.nameEn : t.nameVi;
    const btn = document.querySelector(`.theme-thumb[data-theme-id="${t.id}"]`);
    if (btn) {
      btn.setAttribute("aria-label", localizedName);
      const img = btn.querySelector("img");
      if (img) img.setAttribute("alt", localizedName);
    }
    const label = document.querySelector(`[data-thumb-group="${t.id}"]`);
    if (label) label.textContent = currentLang === "en" ? t.groupEn : t.groupVi;
  });
}

function renderThemeMeta() {
  const nameEl = document.getElementById("themeActiveName");
  const accentEl = document.getElementById("themeActiveAccent");
  const badgeEl = document.getElementById("themeModeBadge");
  if (nameEl) nameEl.textContent = currentLang === "en" ? activeTheme.nameEn : activeTheme.nameVi;
  if (accentEl) accentEl.textContent = `Accent ${activeTheme.accent}`;
  if (badgeEl) {
    badgeEl.textContent =
      activeTheme.keys === "light"
        ? I18N[currentLang]["themes.lightKeys"]
        : I18N[currentLang]["themes.darkKeys"];
  }
}

function preloadImage(src) {
  if (preloadedThemePhotos.has(src)) {
    return preloadedThemePhotos.get(src);
  }
  const promise = new Promise((resolve) => {
    const img = new Image();
    img.decoding = "async";
    img.src = src;
    if (typeof img.decode === "function") {
      img.decode().then(() => resolve(true)).catch(() => resolve(false));
    } else {
      img.onload = () => resolve(true);
      img.onerror = () => resolve(false);
    }
  });
  preloadedThemePhotos.set(src, promise);
  return promise;
}

function warmThemeGalleryImages() {
  const startWarmup = () => {
    THEMES.forEach((t) => preloadImage(t.photo));
  };
  if (typeof window.requestIdleCallback === "function") {
    window.requestIdleCallback(startWarmup, { timeout: 1500 });
  } else {
    setTimeout(startWarmup, 400);
  }
}

async function selectTheme(theme) {
  activeTheme = theme;
  const reqId = ++themeRequestSeq;
  const surface = document.getElementById("galleryKbSurface");
  const photo = document.getElementById("galleryKbPhoto");
  const scrim = document.getElementById("galleryKbScrim");

  // Update controls, metadata, and page accent immediately for crisp responsiveness
  const root = document.documentElement;
  root.style.setProperty("--accent", theme.accent);
  root.style.setProperty("--on-accent", theme.onAccent);
  root.style.setProperty("--accent-rgb", theme.accentRgb);

  document.querySelectorAll(".theme-thumb").forEach((btn) => {
    btn.setAttribute("aria-pressed", String(btn.dataset.themeId === theme.id));
  });
  renderThemeMeta();

  // Wait until the new wallpaper is decoded before flipping light/dark key contrast
  await preloadImage(theme.photo);
  if (reqId !== themeRequestSeq) return;

  if (photo) {
    photo.src = theme.photo;
    photo.alt = currentLang === "en" ? theme.nameEn : theme.nameVi;
    photo.style.opacity = "1";
  }
  if (scrim) scrim.style.background = theme.scrim;
  if (surface) {
    surface.style.backgroundColor = theme.bgFallback;
    surface.classList.toggle("is-light", theme.keys === "light");
    surface.style.setProperty("--kb-accent", theme.accent);
    surface.style.setProperty("--kb-on-accent", theme.onAccent);
  }
}

/* ==========================================================================
   4. Sticky 4-Chapter 3D Scroll Story Controller (Desktop Scroll + Mobile Tabs/Swipe)
   ========================================================================== */
const chapters = Array.from(document.querySelectorAll(".chapter"));
const screens = Array.from(document.querySelectorAll(".story-screen-view"));
const dots = Array.from(document.querySelectorAll(".story-dot"));
const mobileTabs = Array.from(document.querySelectorAll(".story-mobile-tab"));
const storyDevice = document.getElementById("storyPhoneDevice");
const mobileLayoutMq = window.matchMedia("(max-width: 980px)");

function setChapter(index, { scrollTabIntoView = false } = {}) {
  const clamped = Math.max(0, Math.min(chapters.length - 1, index));
  if (clamped === activeChapter && storyDevice) return;
  activeChapter = clamped;

  chapters.forEach((ch, i) => ch.classList.toggle("is-active", i === clamped));
  screens.forEach((sc, i) => sc.classList.toggle("is-visible", i === clamped));
  dots.forEach((d, i) => {
    d.classList.toggle("is-active", i === clamped);
    d.setAttribute("aria-pressed", String(i === clamped));
  });
  const tabsContainer = document.getElementById("storyMobileTabs");
  const tabsScrollable = tabsContainer ? tabsContainer.scrollWidth > tabsContainer.clientWidth + 2 : false;
  mobileTabs.forEach((tab, i) => {
    const active = i === clamped;
    tab.classList.toggle("is-active", active);
    tab.setAttribute("aria-selected", String(active));
    if (active && scrollTabIntoView && mobileLayoutMq.matches && tabsScrollable) {
      tab.scrollIntoView({ behavior: reducedMotion ? "auto" : "smooth", block: "nearest", inline: "center" });
    }
  });

  if (storyDevice) {
    storyDevice.classList.toggle("is-landscape", clamped === 2);
  }
}

chapters.forEach((ch, idx) => {
  ch.addEventListener("click", () => setChapter(idx));
  ch.addEventListener("keydown", (e) => {
    if (e.key === "Enter" || e.key === " ") {
      e.preventDefault();
      setChapter(idx);
    }
  });
});

mobileTabs.forEach((tab, idx) => {
  tab.addEventListener("click", () => setChapter(idx, { scrollTabIntoView: true }));
});

dots.forEach((dot, idx) => {
  dot.addEventListener("click", () => setChapter(idx, { scrollTabIntoView: true }));
});

// Touch swipe left/right on the story phone mockup on mobile
if (storyDevice) {
  let touchStartX = 0;
  let touchStartY = 0;
  storyDevice.addEventListener(
    "touchstart",
    (e) => {
      if (!mobileLayoutMq.matches || e.touches.length !== 1) return;
      touchStartX = e.touches[0].clientX;
      touchStartY = e.touches[0].clientY;
    },
    { passive: true }
  );
  storyDevice.addEventListener(
    "touchend",
    (e) => {
      if (!mobileLayoutMq.matches || e.changedTouches.length !== 1) return;
      const dx = e.changedTouches[0].clientX - touchStartX;
      const dy = e.changedTouches[0].clientY - touchStartY;
      if (Math.abs(dx) > 42 && Math.abs(dx) > Math.abs(dy) * 1.4) {
        const next = dx < 0 ? activeChapter + 1 : activeChapter - 1;
        if (next >= 0 && next < chapters.length) {
          setChapter(next, { scrollTabIntoView: true });
        }
      }
    },
    { passive: true }
  );
}

const chapterObserver = new IntersectionObserver(
  (entries) => {
    if (mobileLayoutMq.matches) return;
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        const idx = Number(entry.target.dataset.chapter);
        if (!Number.isNaN(idx)) setChapter(idx);
      }
    });
  },
  { rootMargin: "-35% 0px -45% 0px", threshold: 0.1 }
);

chapters.forEach((ch) => chapterObserver.observe(ch));

/* ==========================================================================
   5. Smooth Lerp 3D Perspective & Specular Lighting Engine
   ========================================================================== */
const motion = {
  targetMouseX: 0,
  targetMouseY: 0,
  mouseX: 0,
  mouseY: 0,
  targetScroll: window.scrollY,
  scroll: window.scrollY,
  rafId: null
};

const heroRig = document.getElementById("heroPhoneRig");
const heroDevice = document.getElementById("heroPhoneDevice");
const heroWordmark = document.getElementById("heroWordmark");
const heroFloatA = document.getElementById("heroFloatA");
const heroFloatB = document.getElementById("heroFloatB");
const storyRig = document.getElementById("storyPhoneRig");

const lerp = (a, b, f) => a + (b - a) * f;

window.addEventListener(
  "pointermove",
  (e) => {
    if (e.pointerType !== "mouse") return;
    motion.targetMouseX = (e.clientX / window.innerWidth) * 2 - 1;
    motion.targetMouseY = (e.clientY / window.innerHeight) * 2 - 1;
  },
  { passive: true }
);

window.addEventListener(
  "scroll",
  () => {
    motion.targetScroll = window.scrollY;
  },
  { passive: true }
);

const desktopMotionMq = window.matchMedia("(hover: hover) and (pointer: fine) and (min-width: 981px)");

function shouldRun3DMotion() {
  return !reducedMotion && desktopMotionMq.matches;
}

function reset3DTransforms() {
  if (heroRig) heroRig.style.transform = "";
  if (heroWordmark) heroWordmark.style.transform = "";
  if (heroFloatA) heroFloatA.style.transform = "";
  if (heroFloatB) heroFloatB.style.transform = "";
  if (storyRig) storyRig.style.transform = "";
}

function tick3D() {
  if (document.hidden || !shouldRun3DMotion()) {
    motion.rafId = null;
    if (!shouldRun3DMotion()) reset3DTransforms();
    return;
  }

  motion.mouseX = lerp(motion.mouseX, motion.targetMouseX, 0.08);
  motion.mouseY = lerp(motion.mouseY, motion.targetMouseY, 0.08);
  motion.scroll = lerp(motion.scroll, motion.targetScroll, 0.09);

  const heroProgress = Math.min(1, motion.scroll / Math.max(1, window.innerHeight));

  if (heroRig) {
    const rx = motion.mouseY * -10 + heroProgress * 8;
    const ry = motion.mouseX * 14 - 8 + heroProgress * 12;
    const tz = heroProgress * -30;
    const ty = heroProgress * -18;
    heroRig.style.transform = `translate3d(0, ${ty.toFixed(2)}px, ${tz.toFixed(2)}px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg)`;
  }

  if (heroDevice) {
    const sx = 50 + motion.mouseX * 36;
    const sy = 28 + motion.mouseY * 32;
    heroDevice.style.setProperty("--sx", `${sx.toFixed(1)}%`);
    heroDevice.style.setProperty("--sy", `${sy.toFixed(1)}%`);
  }

  if (heroWordmark) {
    const shiftX = motion.mouseX * -28;
    const shiftY = motion.scroll * 0.22;
    heroWordmark.style.transform = `translate3d(calc(-50% + ${shiftX.toFixed(1)}px), calc(-50% + ${shiftY.toFixed(1)}px), 0)`;
  }

  if (heroFloatA) {
    heroFloatA.style.transform = `translate3d(${(motion.mouseX * -14).toFixed(1)}px, ${(motion.mouseY * -12).toFixed(1)}px, 65px)`;
  }

  if (heroFloatB) {
    heroFloatB.style.transform = `translate3d(${(motion.mouseX * -22).toFixed(1)}px, ${(motion.mouseY * -18).toFixed(1)}px, 90px)`;
  }

  if (storyRig) {
    const chapterAngles = [
      { rx: 4, ry: -10 },
      { rx: -4, ry: 9 },
      { rx: 8, ry: -4 },
      { rx: 3, ry: -8 }
    ];
    const target = chapterAngles[activeChapter] || chapterAngles[0];
    const srx = target.rx + motion.mouseY * -6;
    const sry = target.ry + motion.mouseX * 8;
    storyRig.style.transform = `rotateX(${srx.toFixed(2)}deg) rotateY(${sry.toFixed(2)}deg)`;
  }

  motion.rafId = requestAnimationFrame(tick3D);
}

function startMotionLoop() {
  if (shouldRun3DMotion() && !motion.rafId) {
    motion.rafId = requestAnimationFrame(tick3D);
  } else if (!shouldRun3DMotion()) {
    reset3DTransforms();
  }
}

desktopMotionMq.addEventListener?.("change", () => {
  if (shouldRun3DMotion()) {
    startMotionLoop();
  } else {
    if (motion.rafId) {
      cancelAnimationFrame(motion.rafId);
      motion.rafId = null;
    }
    reset3DTransforms();
  }
});

mobileLayoutMq.addEventListener?.("change", (e) => {
  if (!e.matches) setMobileNavOpen(false);
});

document.addEventListener("visibilitychange", () => {
  if (!document.hidden) startMotionLoop();
});

/* ==========================================================================
   6. Subtle Hero Key Tap Animation & Bento Specular Tracking
   ========================================================================== */
const heroKeySeq = ["n", "g", "o", "e", "o", "f", "d", "u", "o", "w", "c", "j"];
let keyTick = 0;

if (!reducedMotion) {
  setInterval(() => {
    if (document.hidden) return;
    const letter = heroKeySeq[keyTick % heroKeySeq.length];
    keyTick += 1;
    const keyEl = document.querySelector(`#heroKbSurface [data-k="${letter}"]`);
    if (!keyEl) return;
    keyEl.classList.add("is-pressed");
    setTimeout(() => keyEl.classList.remove("is-pressed"), 170);
  }, 540);
}

document.querySelectorAll(".bento-card").forEach((card) => {
  card.addEventListener(
    "pointermove",
    (e) => {
      if (e.pointerType !== "mouse") return;
      const rect = card.getBoundingClientRect();
      card.style.setProperty("--mx", `${e.clientX - rect.left}px`);
      card.style.setProperty("--my", `${e.clientY - rect.top}px`);
    },
    { passive: true }
  );
});

/* ==========================================================================
   7. Scroll Reveal Observer & UI Sheet Lightbox
   ========================================================================== */
const revealObserver = new IntersectionObserver(
  (entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add("is-in");
        revealObserver.unobserve(entry.target);
      }
    });
  },
  { threshold: 0.12 }
);

document.querySelectorAll(".reveal").forEach((el) => revealObserver.observe(el));

const lightbox = document.getElementById("sheetLightbox");
const openSheetBtn = document.getElementById("openSheetBtn");
const closeSheetBtn = document.getElementById("closeSheetBtn");

function toggleLightbox(open) {
  if (!lightbox) return;
  const wasOpen = lightbox.classList.contains("is-open");
  lightbox.classList.toggle("is-open", open);
  document.body.style.overflow = open ? "hidden" : "";
  if (open && closeSheetBtn) {
    closeSheetBtn.focus();
  } else if (!open && wasOpen && openSheetBtn) {
    openSheetBtn.focus();
  }
}

openSheetBtn?.addEventListener("click", () => toggleLightbox(true));
closeSheetBtn?.addEventListener("click", () => toggleLightbox(false));
lightbox?.addEventListener("click", (e) => {
  if (e.target === lightbox) toggleLightbox(false);
});
window.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && lightbox?.classList.contains("is-open")) {
    toggleLightbox(false);
  }
});

/* ==========================================================================
   8. Live GitHub Releases API Fetcher (with graceful static fallback)
   ========================================================================== */
async function hydrateLatestRelease() {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 5000);
  try {
    const res = await fetch("https://api.github.com/repos/snowgemm/LuminaKey/releases/latest", {
      headers: { Accept: "application/vnd.github+json" },
      signal: controller.signal
    });
    if (!res.ok) return;
    const data = await res.json();
    const tag = data.tag_name || "";
    const apk = Array.isArray(data.assets)
      ? data.assets.find((a) => typeof a.name === "string" && a.name.endsWith(".apk"))
      : null;

    if (apk?.browser_download_url) {
      document.querySelectorAll(".js-apk-link").forEach((link) => {
        link.href = apk.browser_download_url;
      });
    } else if (data.html_url) {
      document.querySelectorAll(".js-apk-link").forEach((link) => {
        link.href = data.html_url;
      });
    }

    if (tag) {
      document.querySelectorAll(".js-release-tag-inline").forEach((el) => {
        el.textContent = `(${tag})`;
      });
      const sizeText = apk?.size ? ` · ${(apk.size / (1024 * 1024)).toFixed(1)} MB` : "";
      document.querySelectorAll(".js-release-pill").forEach((el) => {
        el.textContent = `${tag}${sizeText} · GitHub Releases`;
      });
    }
  } catch {
    // Graceful static fallback already wired in HTML hrefs
  } finally {
    clearTimeout(timeout);
  }
}

/* ==========================================================================
   Boot
   ========================================================================== */
buildThemeThumbs();
applyLanguage(currentLang);
renderRhymeDemos();
warmThemeGalleryImages();
startMotionLoop();
hydrateLatestRelease();
