/* ==========================================================================
   LuminaKey Showcase — Interactive Story, 10-Theme Switcher, I18n & Releases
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
    scrim: "linear-gradient(180deg, rgba(0,0,0,0.16) 0%, rgba(0,0,0,0.24) 100%)",
    bgFallback: "#101215"
  }
];

const I18N = {
  vi: {
    "nav.story": "Tính năng",
    "nav.themes": "Giao diện",
    "nav.privacy": "Quyền riêng tư",
    "nav.install": "Cài đặt",
    "nav.download": "Tải APK",
    "hero.title": "Bàn phím tiếng Việt gọn nhẹ cho Android",
    "hero.lead": "Gõ Telex, VNI chuẩn vần và giữ nguyên từ tiếng Anh. Tùy biến ảnh nền dễ đọc, mã nguồn mở, không theo dõi mật khẩu.",
    "hero.downloadCta": "Tải APK",
    "hero.githubCta": "Mã nguồn GitHub",
    "hero.metaFallback": "Android 7.0+ · Miễn phí, không cần đăng nhập",
    "hero.kbMode": "Telex",
    "kb.space": "Tiếng Việt",
    "kb.sug1": "trường",
    "kb.sug2": "trưa",
    "kb.sug3": "trước",
    "chat.in1": "Mai mấy giờ mình đi vậy?",
    "chat.in2": "Nhớ mang áo khoác nha, trên đó lạnh lắm",
    "chat.out1": "6 giờ sáng ở bến xe nhé",
    "story.title": "Tính năng dùng hằng ngày",
    "story.tab0": "Bộ gõ",
    "story.tab1": "Bộ nhớ tạm",
    "story.tab2": "Xoay ngang",
    "story.tab3": "Công cụ",
    "ch1.title": "Gõ tiếng Việt và song ngữ chính xác",
    "ch1.desc": "Xử lý đúng các vần khó (ngoèo, ngoáo, khuỷu, rượu), giữ nguyên từ tiếng Anh/URL và tích hợp sẵn hơn 1,1 triệu từ điển 10 ngôn ngữ (~5,8 MB ngoại tuyến, không cần tải thêm gói) cùng 350+ từ viết tắt đa ngữ cảnh.",
    "tone.modern": "Dấu mới (hoà)",
    "tone.classic": "Dấu cũ (hòa)",
    "ch2.title": "Bộ nhớ tạm Masonry gọn nhẹ, vuốt để xóa & dán mã OTP",
    "ch2.desc": "Ưu tiên hiển thị Gần đây trên Đã ghim, lưu tới 200 mục gần đây cùng 100 mục ghim tách biệt cho cả chữ lẫn ảnh chụp màn hình, vuốt trái/phải để xóa nhanh và dán ngay mã OTP ngân hàng.",
    "ch3.title": "Xoay ngang phím lớn, tách đôi 5-5 và Chế độ thi",
    "ch3.desc": "Ảnh nền tràn sát mép với cụm phím lớn căn giữa tự né lỗ camera khi xoay ngang, tách đôi 5-5, phím nổi kéo 4 góc và Chế độ thi an toàn tự nhận diện 15+ app thi cùng app tự thêm.",
    "ch4.title": "Kho Biểu cảm 5 tab & dự đoán Emoji theo cụm từ",
    "ch4.desc": "Unicode 17.0 Emoji, 113.000+ Emoji Kitchen kèm thanh trộn trực tiếp, 115+ GIF động Noto tiếng Việt, 70+ meme sticker, 1.037 Kaomoji, 1.712 Ký hiệu kèm tìm kiếm nội tuyến, Dịch, Viết lại, Quét chữ, Viết tay và Trackpad con trỏ.",
    "screen0.peer": "Gõ song ngữ Việt – Anh",
    "screen0.b1": "Gửi mình file nhạc với link cursor nha",
    "screen0.b2": "Đang mở music trên windows, đường hơi ngoèo nên tới muộn chút",
    "screen1.peer": "Xác nhận đơn hàng",
    "screen1.b1": "Nhập mã OTP 6 số gửi về SMS để hoàn tất",
    "screen1.clipTitle": "Bộ nhớ tạm (4)",
    "screen1.autoGrid": "Tự co giãn",
    "screen1.otpLabel": "Mã OTP: 482913",
    "screen1.paste": "Dán",
    "screen1.pinned": "Đã ghim",
    "screen1.card1": "Số nhà 18, ngõ 42 đường Láng, giao giờ hành chính giúp mình nhé.",
    "screen1.card2": "0912 345 678",
    "screen1.card3": "Hẹn 19h ở quán cũ",
    "screen1.shot": "Ảnh chụp",
    "screen1.card4": "Screenshot_0912.png",
    "screen2.bar": "Tìm trên YouTube · Đầy màn tự né camera",
    "screen2.shield": "Chặn vuốt Back",
    "screen3.peer": "Thanh công cụ tích hợp",
    "screen3.b1": "Nhờ bạn dịch nhanh đoạn này sang tiếng Anh giúp mình",
    "screen3.input": "Bấm chọn công cụ ngay bên dưới",
    "tool.clip": "Bộ nhớ tạm",
    "tool.translate": "Dịch",
    "tool.rewrite": "Viết lại",
    "tool.ocr": "Quét chữ",
    "tool.hand": "Viết tay",
    "tool.cursor": "Con trỏ",
    "tool.onehand": "Một tay",
    "tool.settings": "Cài đặt",
    "themes.title": "Giao diện ảnh nền, dễ đọc trên mọi tông màu",
    "themes.desc": "Chọn từ 10 ảnh nền tích hợp sẵn hoặc ảnh cá nhân. Bàn phím tự điều chỉnh độ tương phản chữ và màu phím theo độ sáng của ảnh.",
    "themes.pickerHelp": "Chọn bất kỳ trong 10 ảnh nền tích hợp bên dưới. Các ảnh sáng tự chuyển sang bộ phím chữ đậm để giữ độ tương phản cao.",
    "themes.fact1": "120 bảng màu có sẵn",
    "themes.fact2": "8 dáng phím × 6 kiểu nền",
    "themes.fact3": "32 font chữ + file font riêng",
    "themes.fact4": "Xuất và nhập gói .zip",
    "themes.darkKeys": "Phím tối",
    "themes.lightKeys": "Phím sáng",
    "sheet.title": "Ảnh chụp thực tế từ ứng dụng",
    "sheet.desc": "Màn hình Cài đặt, Giao diện, Thanh công cụ và toàn bộ 10 bộ ảnh nền thực tế trên Android.",
    "sheet.zoom": "Xem ảnh đầy đủ",
    "bento.title": "Chi tiết kỹ thuật",
    "bento.c1.title": "Gõ hai ngón nhanh, xóa 4 cấp độ & Hoàn tác giữa thanh",
    "bento.c1.desc": "Hai ngón chạm chồng nhau không rơi chữ, giữ phím Xóa tự tăng tốc từ từng ký tự sang từng từ kèm nút Hoàn tác / Làm lại đơn giữa thanh kiểu Gboard, vuốt con trỏ không vỡ emoji và kéo 4 góc chỉnh cỡ phím nổi.",
    "bento.c2.title": "Gõ tắt đa ngữ cảnh, máy tính VND và ngày giờ tức thì",
    "bento.c2.desc": "Hơn 350 từ viết tắt đa ngữ cảnh cho 10 ngôn ngữ, gõ 125k*3= ra ngay 375.000đ và gõ homnay / ngaymai / baygio để chèn nhanh ngày giờ tiếng Việt.",
    "bento.c3.title": "Hỗ trợ AI bằng API key riêng (tùy chọn)",
    "bento.c3.desc": "Nhập API key OpenRouter của bạn để dịch nhanh hoặc chỉnh câu. Nếu không dùng hoặc bật chế độ ngoại tuyến, bàn phím không kết nối mạng.",
    "bento.c4.title": "Từ điển 1,1 triệu từ tích hợp sẵn & Chế độ thi an toàn",
    "bento.c4.desc": "Hơn 1,1 triệu từ cho 10 ngôn ngữ dùng ngoại tuyến ngay không cần tải thêm gói, kèm Chế độ thi tự khóa AI, bảng nhớ, giọng nói, gợi ý và đếm giờ thi; hỗ trợ QWERTY, Dvorak, Colemak và hàng lập trình.",
    "bento.c5.title": "Bền dữ liệu qua cập nhật, đồng bộ đa thiết bị & sao lưu tệp",
    "bento.c5.desc": "Từ gõ tắt và từ đã học giữ nguyên qua mọi bản cập nhật, đồng bộ Firebase hoặc sao lưu/khôi phục tệp .json khi đổi máy, hỗ trợ Android 7 đến 16 và cài đặt trực tiếp bản cập nhật APK.",
    "privacy.title": "Quyền riêng tư minh bạch",
    "privacy.subtitle": "Toàn bộ mã nguồn công khai trên GitHub để kiểm chứng.",
    "privacy.p1.t": "Không ghi nhận ở ô mật khẩu",
    "privacy.p1.d": "Tự động tắt học từ, tắt gợi ý và không ghi bộ nhớ tạm khi con trỏ nằm trong ô mật khẩu.",
    "privacy.p2.t": "Không bắt buộc đăng nhập",
    "privacy.p2.d": "Đăng nhập Google chỉ là tùy chọn khi muốn đồng bộ cài đặt, từ gõ tắt, từ đã học (tắt riêng được) hoặc chia sẻ giao diện cộng đồng.",
    "privacy.p3.t": "Chỉ gửi dữ liệu khi bạn chủ động bấm",
    "privacy.p3.d": "Chỉ kết nối khi bạn bấm Dịch, Viết lại, Quét chữ hoặc dùng giọng nói của hệ thống; tự khóa khi bật Không dùng mạng hay Chế độ thi.",
    "privacy.p4.t": "Điều khoản minh bạch, bảng nhớ nằm gọn trên máy",
    "privacy.p4.d": "Điều khoản & Chính sách bảo mật tích hợp ngoại tuyến 10 ngôn ngữ theo ngôn ngữ máy; khóa AI và bảng nhớ tách khỏi Google Auto Backup và không bao giờ tải lên đám mây.",
    "install.title": "Cài đặt trong 3 bước",
    "install.s1.t": "Tải tệp APK mới nhất",
    "install.s1.d": "Tải trực tiếp từ GitHub Releases chính thức (cần Android 7.0 trở lên) rồi mở tệp để cài.",
    "install.s2.t": "Xác nhận điều khoản & thiết lập 5 bước",
    "install.s2.d": "Mở LuminaKey, xác nhận Điều khoản & Chính sách bảo mật, bật bàn phím rồi chọn nhanh Telex/VNI, giao diện và chạm thử độ rung ngay trên tay.",
    "install.s3.t": "Chọn làm bàn phím mặc định",
    "install.s3.d": "Chọn LuminaKey trong bảng chuyển bàn phím của Android là có thể bắt đầu gõ tiếng Việt ngay lập tức.",
    "install.warning": "Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Hệ thống luôn hiện câu này với mọi bàn phím cài thêm.",
    "install.cta": "Tải APK",
    "install.allReleases": "Các phiên bản khác",
    "footer.license": "Apache 2.0",
    "footer.issues": "Báo lỗi",
    "footer.note": "LuminaKey: bàn phím tiếng Việt mã nguồn mở (Apache 2.0) cho Android, viết bằng Kotlin và Jetpack Compose."
  },
  en: {
    "nav.story": "Features",
    "nav.themes": "Themes",
    "nav.privacy": "Privacy",
    "nav.install": "Install",
    "nav.download": "Get APK",
    "hero.title": "Lightweight Vietnamese keyboard for Android",
    "hero.lead": "Accurate Telex and VNI typing that leaves English words untouched. Custom legible photo themes, open source, and zero password tracking.",
    "hero.downloadCta": "Download APK",
    "hero.githubCta": "GitHub Source",
    "hero.metaFallback": "Android 7.0+ · Free, no account required",
    "hero.kbMode": "VI · EN",
    "kb.space": "English",
    "kb.sug1": "morning",
    "kb.sug2": "jacket",
    "kb.sug3": "station",
    "chat.in1": "What time are we heading out tomorrow?",
    "chat.in2": "Bring a jacket, it gets cold up there",
    "chat.out1": "6 AM at the bus station",
    "story.title": "Built for everyday typing",
    "story.tab0": "Typing",
    "story.tab1": "Clipboard",
    "story.tab2": "Landscape",
    "story.tab3": "Tools",
    "ch1.title": "Accurate Vietnamese and bilingual typing",
    "ch1.desc": "Handles tricky Vietnamese rhymes (ngoèo, ngoáo, khuỷu, rượu), keeps English/URLs intact, and ships with 1.1M+ built-in offline words across 10 languages (~5.8 MB, zero extra downloads) plus 350+ abbreviations.",
    "tone.modern": "Modern (hoà)",
    "tone.classic": "Classic (hòa)",
    "ch2.title": "Compact Masonry clipboard, swipe-to-delete & bank OTP paste",
    "ch2.desc": "Prioritizes Recent clips above Pinned items, holds up to 200 recent plus 100 separate pinned clips (text & screenshots), with swipe left/right to delete and one-tap OTP paste.",
    "ch3.title": "Full-size landscape, 5-5 split & Exam Safe Mode",
    "ch3.desc": "Edge-to-edge photo landscape with generous centered keys that dodge cutouts, 5-5 split layout, 4-corner floating resize, and Exam Safe Mode auto-detecting 15+ exam/LMS apps plus custom packages.",
    "ch4.title": "5-tab Expression Hub & phrase emoji prediction",
    "ch4.desc": "Unicode 17.0 Emoji, 113,000+ Emoji Kitchen with interactive mixer, 115+ Vietnamese-tagged Noto GIFs, 70+ meme stickers, 1,037 Kaomoji, and 1,712 Symbols with inline QWERTY search, plus Translate, Rewrite, Text Scan, Handwriting, and Trackpad cursor.",
    "screen0.peer": "Bilingual VI – EN Typing",
    "screen0.b1": "Send me the music file and cursor link",
    "screen0.b2": "Opening music on windows, đường hơi ngoèo so I'll be a bit late",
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
    "screen2.bar": "Search YouTube · Full-width Cutout Dodge",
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
    "themes.title": "Photo themes that stay legible on any tone",
    "themes.desc": "Choose from 10 bundled photos or your own image. Key colors and label contrast adjust automatically to your wallpaper brightness.",
    "themes.pickerHelp": "Pick any of the 10 bundled photos below. Bright photos automatically switch to dark-ink light keys to preserve strong contrast.",
    "themes.fact1": "120 curated palettes",
    "themes.fact2": "8 key shapes × 6 fills",
    "themes.fact3": "32 fonts + custom files",
    "themes.fact4": "Export & import .zip looks",
    "themes.darkKeys": "Dark keys",
    "themes.lightKeys": "Light keys",
    "sheet.title": "Real app screenshots",
    "sheet.desc": "Actual Android captures of Settings, Theme Picker, Tools Panel, and all 10 bundled photo keyboards.",
    "sheet.zoom": "View full image",
    "bento.title": "Technical details",
    "bento.c1.title": "Two-thumb rollover, 4-stage delete & centered Undo pill",
    "bento.c1.desc": "Overlapping thumb taps never drop keys. Hold Backspace to escalate cleanly from character to word with a Gboard-style centered Undo / Redo pill, glide a grapheme-safe Trackpad cursor, or drag any of 4 floating corners to resize.",
    "bento.c2.title": "Context abbreviations, VND math & date tokens",
    "bento.c2.desc": "350+ context-aware shortcuts across 10 languages, instant currency math (125k*3= → 375.000đ), and quick date/time tokens (homnay, ngaymai, baygio).",
    "bento.c3.title": "Optional AI tools with your own API key",
    "bento.c3.desc": "Add your own OpenRouter API key to translate or polish text. If unused or in Offline Mode, the keyboard stays completely offline.",
    "bento.c4.title": "Built-in 1.1M+ 10-language dictionary & Exam Safe Mode",
    "bento.c4.desc": "Over 1.1M offline words across 10 languages ready right inside the app (no extra pack downloads), paired with Exam Safe Mode locking AI, clipboard, voice, and suggestions with a live exam timer.",
    "bento.c5.title": "Update-safe data, cross-device sync & direct APK updates",
    "bento.c5.desc": "Shortcuts and learned words persist across every update, sync across devices via Firebase or .json file backup, support Android 7 to 16, and install APK updates directly inside the app.",
    "privacy.title": "Transparent privacy",
    "privacy.subtitle": "Full source code is public on GitHub for independent review.",
    "privacy.p1.t": "No recording in password fields",
    "privacy.p1.d": "Automatically disables learning, predictions, and clipboard capture inside password inputs.",
    "privacy.p2.t": "No account required",
    "privacy.p2.d": "Google Sign-In is optional and only used if you choose to sync settings, shortcuts, learned words (independently toggleable), or community themes.",
    "privacy.p3.t": "Data leaves only when you ask",
    "privacy.p3.d": "Outbound requests happen only when you tap Translate, Rewrite, Text Scan, or system voice input, and are blocked in Offline Mode or Exam Safe Mode.",
    "privacy.p4.t": "Clear terms & strictly local clipboard",
    "privacy.p4.d": "Terms & Privacy Policy are bundled offline in 10 languages matching your phone language; AI keys and clipboard stay backup-excluded on device and never upload to cloud.",
    "install.title": "Set up in 3 steps",
    "install.s1.t": "Download the latest APK",
    "install.s1.d": "Grab the latest build from official GitHub Releases (Android 7.0+) and open the file to install.",
    "install.s2.t": "Confirm terms & 5-step interactive setup",
    "install.s2.d": "Open LuminaKey, accept the Terms & Privacy Policy, enable the keyboard, then pick Telex/VNI, preview themes, and test haptic feedback live.",
    "install.s3.t": "Select LuminaKey as default",
    "install.s3.d": "Pick LuminaKey in Android's keyboard switcher to start typing immediately in any app.",
    "install.warning": "Android displays a standard privacy warning whenever you enable any third-party keyboard. This message is shown by Android for every custom IME.",
    "install.cta": "Download APK",
    "install.allReleases": "Other versions",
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
let latestApkSizeBytes = null;
const preloadedThemePhotos = new Map();

const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

function renderHeroMeta() {
  const el = document.querySelector(".js-hero-meta");
  if (!el) return;
  const isEn = currentLang === "en";
  if (typeof latestApkSizeBytes === "number" && latestApkSizeBytes > 0) {
    const mbRaw = (latestApkSizeBytes / (1024 * 1024)).toFixed(1);
    const mb = isEn ? mbRaw : mbRaw.replace(".", ",");
    el.textContent = isEn
      ? `Android 7.0+ · ${mb} MB · Free, no account required`
      : `Android 7.0+ · ${mb} MB · Miễn phí, không cần đăng nhập`;
  } else {
    el.textContent = I18N[currentLang]["hero.metaFallback"];
  }
}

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
    ? "LuminaKey — Lightweight Vietnamese keyboard for Android"
    : "LuminaKey — Bàn phím tiếng Việt gọn nhẹ cho Android";

  document.querySelector(".nav-bar")?.setAttribute("aria-label", isEn ? "Main navigation" : "Điều hướng chính");
  document.querySelector(".lang-switch")?.setAttribute("aria-label", isEn ? "Choose language" : "Chọn ngôn ngữ");
  document.getElementById("storyMobileTabs")?.setAttribute("aria-label", isEn ? "Choose feature chapter" : "Chọn mục tính năng");
  document.querySelector(".story-dots")?.setAttribute("aria-label", isEn ? "Switch feature chapter" : "Chuyển mục tính năng");
  document.querySelectorAll(".story-dot").forEach((dot, idx) => {
    dot.setAttribute("aria-label", isEn ? `Feature ${idx + 1}` : `Mục ${idx + 1}`);
  });
  updateMobileNavAria();
  document.getElementById("themeThumbs")?.setAttribute("aria-label", isEn ? "Choose LuminaKey photo theme" : "Chọn ảnh nền LuminaKey");
  const openLabel = isEn ? "View actual app screenshots" : "Xem ảnh chụp giao diện thực tế";
  document.getElementById("openSheetBtn")?.setAttribute("aria-label", openLabel);
  document.getElementById("openSheetFrameBtn")?.setAttribute("aria-label", openLabel);
  document.getElementById("sheetLightbox")?.setAttribute("aria-label", isEn ? "Actual app screenshots" : "Ảnh chụp giao diện thực tế");
  document.getElementById("closeSheetBtn")?.setAttribute("aria-label", isEn ? "Close" : "Đóng");
  document.getElementById("sheetLightboxImg")?.setAttribute(
    "alt",
    isEn ? "Real LuminaKey app screens and all 10 photo themes" : "Ảnh chụp thực tế các màn hình và 10 bộ ảnh nền của LuminaKey"
  );

  renderHeroMeta();
  renderThemeMeta();
  renderThemeThumbLabels();
  renderRhymeDemos();
  resetHeroTypingDemo();
}

/* Mobile Navigation Drawer */
const navMenuBtn = document.getElementById("navMenuBtn");
const mobileNavDrawer = document.getElementById("mobileNavDrawer");
const siteHeader = document.querySelector(".site-header");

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
  if (siteHeader && !siteHeader.contains(e.target)) {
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

  document.querySelectorAll(".theme-thumb").forEach((btn) => {
    btn.setAttribute("aria-pressed", String(btn.dataset.themeId === theme.id));
  });
  renderThemeMeta();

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
   4. 4-Chapter Interactive Story Controller (Desktop Scroll + Mobile Tabs/Swipe)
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
   5. Subtle Desktop Perspective Motion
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
    const rx = motion.mouseY * -6 + heroProgress * 4;
    const ry = motion.mouseX * 9 - 4 + heroProgress * 6;
    const ty = heroProgress * -12;
    heroRig.style.transform = `translate3d(0, ${ty.toFixed(2)}px, 0) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg)`;
  }

  if (heroDevice) {
    const sx = 50 + motion.mouseX * 32;
    const sy = 28 + motion.mouseY * 28;
    heroDevice.style.setProperty("--sx", `${sx.toFixed(1)}%`);
    heroDevice.style.setProperty("--sy", `${sy.toFixed(1)}%`);
  }

  if (storyRig) {
    const chapterAngles = [
      { rx: 3, ry: -6 },
      { rx: -2, ry: 6 },
      { rx: 5, ry: -3 },
      { rx: 2, ry: -5 }
    ];
    const target = chapterAngles[activeChapter] || chapterAngles[0];
    const srx = target.rx + motion.mouseY * -4;
    const sry = target.ry + motion.mouseX * 5;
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
   6. Synchronized Hero Live Typing Demo (VI Telex + EN)
   ========================================================================== */
const HERO_TYPING_SCRIPTS = {
  vi: {
    finalText: "Đường đèo hơi ngoằn ngoèo",
    finalSugs: ["ngoèo", "ngoằn", "đường"],
    steps: [
      { k: "d", text: "D", sugs: ["đi", "được", "đường"] },
      { k: "d", text: "Đ", sugs: ["đi", "được", "đường"] },
      { k: "u", text: "Đu", sugs: ["được", "đường", "đưa"] },
      { k: "o", text: "Đuo", sugs: ["được", "đường", "đưa"] },
      { k: "w", text: "Đươ", sugs: ["được", "đường", "đưa"] },
      { k: "n", text: "Đươn", sugs: ["đường", "đương", "được"] },
      { k: "g", text: "Đương", sugs: ["đường", "đương", "được"] },
      { k: "f", text: "Đường", sugs: ["đèo", "đường", "đi"] },
      { k: " ", text: "Đường ", sugs: ["đèo", "lên", "xa"] },
      { k: "d", text: "Đường d", sugs: ["đèo", "dài", "dốc"] },
      { k: "d", text: "Đường đ", sugs: ["đèo", "đi", "đẹp"] },
      { k: "e", text: "Đường đe", sugs: ["đèo", "đẹp", "đèn"] },
      { k: "o", text: "Đường đeo", sugs: ["đèo", "đeo", "đẻo"] },
      { k: "f", text: "Đường đèo", sugs: ["hơi", "đèo", "dốc"] },
      { k: " ", text: "Đường đèo ", sugs: ["hơi", "rất", "khá"] },
      { k: "h", text: "Đường đèo h", sugs: ["hơi", "hẹp", "hay"] },
      { k: "o", text: "Đường đèo ho", sugs: ["hơi", "hơn", "hỏi"] },
      { k: "w", text: "Đường đèo hơ", sugs: ["hơi", "hơn", "hở"] },
      { k: "i", text: "Đường đèo hơi", sugs: ["ngoằn", "hơi", "dốc"] },
      { k: " ", text: "Đường đèo hơi ", sugs: ["ngoằn", "dốc", "lạnh"] },
      { k: "n", text: "Đường đèo hơi n", sugs: ["ngoằn", "ngắn", "nhiều"] },
      { k: "g", text: "Đường đèo hơi ng", sugs: ["ngoằn", "ngoài", "nguy"] },
      { k: "o", text: "Đường đèo hơi ngo", sugs: ["ngoằn", "ngoài", "ngoèo"] },
      { k: "a", text: "Đường đèo hơi ngoa", sugs: ["ngoằn", "ngoài", "ngoan"] },
      { k: "w", text: "Đường đèo hơi ngoă", sugs: ["ngoằn", "ngoặt", "ngoắt"] },
      { k: "n", text: "Đường đèo hơi ngoăn", sugs: ["ngoằn", "ngoăn", "ngoặt"] },
      { k: "f", text: "Đường đèo hơi ngoằn", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: " ", text: "Đường đèo hơi ngoằn ", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "n", text: "Đường đèo hơi ngoằn n", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "g", text: "Đường đèo hơi ngoằn ng", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "o", text: "Đường đèo hơi ngoằn ngo", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "e", text: "Đường đèo hơi ngoằn ngoe", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "o", text: "Đường đèo hơi ngoằn ngoeo", sugs: ["ngoèo", "ngoằn", "đường"] },
      { k: "f", text: "Đường đèo hơi ngoằn ngoèo", sugs: ["ngoèo", "ngoằn", "đường"] }
    ]
  },
  en: {
    finalText: "The road up gets winding",
    finalSugs: ["windy", "winding", "winter"],
    steps: [
      { k: "t", text: "T", sugs: ["they", "the", "that"] },
      { k: "h", text: "Th", sugs: ["they", "the", "there"] },
      { k: "e", text: "The", sugs: ["road", "the", "way"] },
      { k: " ", text: "The ", sugs: ["road", "bus", "trip"] },
      { k: "r", text: "The r", sugs: ["route", "road", "ride"] },
      { k: "o", text: "The ro", sugs: ["route", "road", "rocky"] },
      { k: "a", text: "The roa", sugs: ["roads", "road", "roam"] },
      { k: "d", text: "The road", sugs: ["up", "road", "is"] },
      { k: " ", text: "The road ", sugs: ["up", "gets", "looks"] },
      { k: "u", text: "The road u", sugs: ["upon", "up", "us"] },
      { k: "p", text: "The road up", sugs: ["gets", "up", "there"] },
      { k: " ", text: "The road up ", sugs: ["gets", "is", "there"] },
      { k: "g", text: "The road up g", sugs: ["going", "gets", "good"] },
      { k: "e", text: "The road up ge", sugs: ["get", "gets", "getting"] },
      { k: "t", text: "The road up get", sugs: ["get", "gets", "getting"] },
      { k: "s", text: "The road up gets", sugs: ["winding", "gets", "steep"] },
      { k: " ", text: "The road up gets ", sugs: ["winding", "steep", "cold"] },
      { k: "w", text: "The road up gets w", sugs: ["windy", "winding", "wet"] },
      { k: "i", text: "The road up gets wi", sugs: ["windy", "winding", "wide"] },
      { k: "n", text: "The road up gets win", sugs: ["windy", "winding", "winter"] },
      { k: "d", text: "The road up gets wind", sugs: ["windy", "winding", "wind"] },
      { k: "i", text: "The road up gets windi", sugs: ["windy", "winding", "winter"] },
      { k: "n", text: "The road up gets windin", sugs: ["windy", "winding", "winter"] },
      { k: "g", text: "The road up gets winding", sugs: ["windy", "winding", "winter"] }
    ]
  }
};

const heroTypingState = {
  phase: "deleting",
  index: 0,
  chars: [],
  stepTimer: null,
  keyTimer: null,
  activeKeyEl: null
};

function renderHeroSuggestions(sugs) {
  if (!Array.isArray(sugs)) return;
  for (let i = 0; i < 3; i += 1) {
    const el = document.getElementById(`heroSug${i}`);
    if (el && sugs[i] !== undefined) el.textContent = sugs[i];
  }
}

function clearHeroPressedKey() {
  if (heroTypingState.keyTimer) {
    clearTimeout(heroTypingState.keyTimer);
    heroTypingState.keyTimer = null;
  }
  if (heroTypingState.activeKeyEl) {
    heroTypingState.activeKeyEl.classList.remove("is-pressed");
    heroTypingState.activeKeyEl = null;
  }
}

function pressHeroKey(letter, holdMs = 135) {
  clearHeroPressedKey();
  const keyEl = document.querySelector(`#heroKbSurface [data-k="${letter}"]`);
  if (!keyEl) return;
  keyEl.classList.add("is-pressed");
  heroTypingState.activeKeyEl = keyEl;
  if (holdMs > 0) {
    heroTypingState.keyTimer = setTimeout(() => {
      keyEl.classList.remove("is-pressed");
      if (heroTypingState.activeKeyEl === keyEl) heroTypingState.activeKeyEl = null;
      heroTypingState.keyTimer = null;
    }, holdMs);
  }
}

function scheduleHeroTypingStep(delayMs) {
  if (heroTypingState.stepTimer) clearTimeout(heroTypingState.stepTimer);
  heroTypingState.stepTimer = setTimeout(runHeroTypingStep, delayMs);
}

function runHeroTypingStep() {
  heroTypingState.stepTimer = null;
  const typingEl = document.getElementById("heroTypingText");
  if (!typingEl) return;

  const script = HERO_TYPING_SCRIPTS[currentLang] || HERO_TYPING_SCRIPTS.vi;
  if (reducedMotion) {
    typingEl.textContent = script.finalText;
    renderHeroSuggestions(script.finalSugs);
    return;
  }
  if (document.hidden) {
    clearHeroPressedKey();
    scheduleHeroTypingStep(500);
    return;
  }

  if (heroTypingState.phase === "deleting") {
    if (heroTypingState.chars.length === 0) {
      clearHeroPressedKey();
      heroTypingState.phase = "typing";
      heroTypingState.index = 0;
      renderHeroSuggestions(script.steps[0].sugs);
      scheduleHeroTypingStep(360);
      return;
    }

    heroTypingState.chars.pop();
    const remaining = heroTypingState.chars.join("");
    pressHeroKey("backspace", 0);
    typingEl.textContent = remaining;

    const matchingStep = script.steps.findLast?.((s) => s.text === remaining);
    if (matchingStep) {
      renderHeroSuggestions(matchingStep.sugs);
    } else if (!remaining) {
      renderHeroSuggestions(script.steps[0].sugs);
    }

    if (heroTypingState.chars.length === 0) {
      clearHeroPressedKey();
      heroTypingState.phase = "typing";
      heroTypingState.index = 0;
      scheduleHeroTypingStep(380);
    } else {
      scheduleHeroTypingStep(55);
    }
    return;
  }

  const step = script.steps[heroTypingState.index];
  heroTypingState.index += 1;
  pressHeroKey(step.k, 135);
  typingEl.textContent = step.text;
  renderHeroSuggestions(step.sugs);

  const isDone = heroTypingState.index >= script.steps.length;
  if (isDone) {
    heroTypingState.phase = "deleting";
    heroTypingState.chars = Array.from(script.finalText);
    scheduleHeroTypingStep(2200);
  } else {
    scheduleHeroTypingStep(step.k === " " ? 240 : 155);
  }
}

function resetHeroTypingDemo() {
  if (heroTypingState.stepTimer) {
    clearTimeout(heroTypingState.stepTimer);
    heroTypingState.stepTimer = null;
  }
  clearHeroPressedKey();

  const typingEl = document.getElementById("heroTypingText");
  const script = HERO_TYPING_SCRIPTS[currentLang] || HERO_TYPING_SCRIPTS.vi;
  if (!typingEl) return;

  if (reducedMotion) {
    typingEl.textContent = script.finalText;
    renderHeroSuggestions(script.finalSugs);
    return;
  }

  // Show the full localized sentence briefly, then smoothly backspace it and retype.
  typingEl.textContent = script.finalText;
  renderHeroSuggestions(script.finalSugs);
  heroTypingState.phase = "deleting";
  heroTypingState.index = script.steps.length;
  heroTypingState.chars = Array.from(script.finalText);
  scheduleHeroTypingStep(1300);
}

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
const openSheetFrameBtn = document.getElementById("openSheetFrameBtn");
const closeSheetBtn = document.getElementById("closeSheetBtn");
let lastLightboxTrigger = null;

function toggleLightbox(open, triggerEl = null) {
  if (!lightbox) return;
  const wasOpen = lightbox.classList.contains("is-open");
  if (open && triggerEl) lastLightboxTrigger = triggerEl;
  lightbox.classList.toggle("is-open", open);
  document.body.style.overflow = open ? "hidden" : "";
  if (open && closeSheetBtn) {
    closeSheetBtn.focus();
  } else if (!open && wasOpen && lastLightboxTrigger) {
    lastLightboxTrigger.focus();
  }
}

openSheetBtn?.addEventListener("click", () => toggleLightbox(true, openSheetBtn));
openSheetFrameBtn?.addEventListener("click", () => toggleLightbox(true, openSheetFrameBtn));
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
    }
    if (typeof apk?.size === "number" && apk.size > 0) {
      latestApkSizeBytes = apk.size;
      renderHeroMeta();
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
