# Cẩm nang Kỹ sư LuminaKey (Engineering Playbook)

Tài liệu này gom gọn những nguyên tắc thực chiến nhất để bất kỳ người phát triển hay AI agent nào mở kho **LuminaKey** đều biết cách viết mã, sửa lỗi, chọn câu chữ và kiểm thử đúng ngay từ lần đầu.

Người dùng chính của LuminaKey là **người Việt nhắn tin hằng ngày, không rành kỹ thuật**, thường dùng máy Android phổ thông (RAM 2–4 GB) trên Zalo, Messenger, TikTok, Shopee, Chrome. Mọi quyết định kỹ thuật phải trả lời một câu hỏi duy nhất: *có giúp ngón tay gõ tự nhiên hơn, đỡ khựng hơn và an toàn hơn không?*

---

## 1. Câu chữ tự nhiên, không văn mẫu AI (`blader/humanizer`)

Bàn phím xuất hiện hàng trăm lần mỗi ngày. Câu chữ rườm rà hoặc sáo rỗng sẽ làm người dùng khó chịu ngay lập tức.

### Mẫu câu bị cấm trong UI, README, trang web và ghi chú phát hành
- Không dùng khẩu hiệu phóng đại: *"đột phá"*, *"cách mạng"*, *"tối thượng"*, *"siêu việt"*, *"mở khóa sức mạnh"*, *"nâng tầm trải nghiệm"*, *"dẫn đầu kỷ nguyên"*.
- Không dùng cấu trúc đối xứng khuôn mẫu: *"Không chỉ là X, mà còn là Y"*, *"Từ A đến B, mọi thứ đều..."*.
- Không liệt kê 3 tính từ đồng nghĩa liên tiếp (*"nhanh chóng, mượt mà, liền mạch"*).
- Không lạm dụng dấu gạch ngang dài (`—`) để nhồi nhiều vế câu. Nói thẳng vào việc nút đó làm gì.

### Bảng đối chiếu Trước / Sau

| Vị trí | Tránh viết (văn mẫu) | Nên viết (tự nhiên, ngắn gọn) |
|---|---|---|
| Mô tả bàn phím | *"Trải nghiệm gõ phím đột phá, không chỉ thông minh mà còn liền mạch"* | *"Bàn phím tiếng Việt gõ nhanh, gọn và giữ nguyên quyền riêng tư."* |
| Nút Hoàn tác | *"Khôi phục lại đoạn văn bản vừa bị xóa bỏ trước đó"* | *"Hoàn tác"* |
| Xóa thẻ giao diện phụ | *"Thao tác này sẽ vĩnh viễn hủy bỏ cấu hình tùy chỉnh của bạn"* | *"Bộ màu tự chọn sẽ bị xóa khỏi danh sách."* |
| Thông báo ngoại tuyến | *"Kết nối mạng hiện không khả dụng, vui lòng kiểm tra lại hệ thống"* | *"Đang ngoại tuyến. Bạn vẫn dùng được emoji, meme và bảng nhớ."* |

Quy tắc chi tiết hơn nằm trong `docs/spec/copy.md`. Mọi chuỗi giao diện mới phải vượt qua `InterfaceTextTest`.

---

## 2. Kỷ luật sửa lỗi và viết mã (`obra/superpowers`)

Tuyệt đối không sửa mò, không chắp vá bằng `delay()` hay `try/catch` che lỗi gốc. Mọi thay đổi đi qua đúng **5 bước**:

1. **Tìm nguyên nhân gốc bằng chứng cứ (`systematic-debugging`)**: Đọc thẳng mã chạy thực tế, truy vết chuỗi trạng thái từ lúc chạm phím đến lúc ghi xuống `InputConnection` hoặc `SharedPreferences`. Không đoán.
2. **Viết test đỏ tái hiện lỗi trước (`TDD`)**: Đặc biệt bắt buộc với `VietnameseInputEngine`, các bộ gõ ngôn ngữ phụ, `EditHistoryStack`, con trỏ, bảng nhớ và logic thẻ giao diện.
3. **Sửa gọn, tách mô-đun dưới ~400 dòng**: Khi thêm logic mới (như máy trạng thái Hoàn tác/Làm lại hay bộ xếp hạng ngữ cảnh), tách thành lớp Kotlin thuần dễ kiểm thử thay vì phình to `LuminaInputMethodService.kt`.
4. **Xác minh bằng lệnh chạy thật (`verification-before-completion`)**: Chỉ kết luận "đã xong" sau khi tự tay chạy test và build xanh (`scripts/check.sh` hoặc `./gradlew :app:testDebugUnitTest` + build APK).
5. **Rà tác dụng phụ & tương thích ngược**: Kiểm tra khóa lưu cũ, `firestore.rules`, phiên bản Android cũ (API 24+), máy RAM thấp, cỡ chữ `1.3x–1.5x` và TalkBack.

### 6 điều cấm kỵ trên Android IME
1. **Không dùng `DropdownMenu`, `Dialog`, `Popup` bên trong bàn phím**: Android sẽ cướp focus và đóng bàn phím ngay lập tức. Luôn dùng `ImeOverlayMenu`.
2. **Không cấp phát nặng hoặc I/O trên Main Thread (120 Hz)**: Không `HashMap(map)` clone toàn bộ từ điển cá nhân trên luồng UI, không giải mã ảnh/GZIP trên luồng UI, không `.asSequence()` tạo rác thừa trong vòng lặp phím bấm.
3. **Không phá tương thích khóa lưu trữ**: Giữ nguyên tên khóa `SharedPreferences`, tên trường Firestore và `firestore.rules`; giá trị cũ hoặc đã gỡ (như `WEB_SEARCH`) phải tự lọc bỏ êm ái thay vì crash.
4. **Không lệch pha lưu 2 tầng**: Thay đổi giao diện phải ghi nguyên tử cả `KeyboardSettings` lẫn `GboardFeaturePrefs` để tiêu đề App và bàn phím thật luôn đồng bộ.
5. **Không dùng `KEYCODE_DPAD_LEFT/RIGHT` làm đường chính**: WebView/Chrome thường bỏ qua hoặc đẩy focus ra ngoài; ưu tiên `setSelection` chuẩn cụm ký tự Unicode (`BreakIterator`), chỉ dự phòng key event khi editor trả trạng thái rỗng.
6. **Không để lộ secrets hay dữ liệu người dùng**: Không in khóa ký, không ghi log văn bản gõ, clipboard hay OTP.

---

## 3. Cây năng lực 4 tầng: Cục bộ trước, Đám mây có chủ ý (`unicodef1wn/aiskilltree`)

Mọi tính năng mới phải được xếp đúng tầng trước khi viết dòng mã đầu tiên:

| Tầng | Độ trễ mục tiêu | Mạng | Phạm vi trên LuminaKey |
|---|---|---|---|
| **Tầng 1 — Đường chạm tức thì** | `< 0.5 ms` | 100% cục bộ | Bỏ dấu Telex/VNI tự do, bảo vệ tiếng Anh (tra O(1)), 9 bộ gõ ngôn ngữ phụ, xóa 4 tầng, Hoàn tác/Làm lại, con trỏ. |
| **Tầng 2 — Thông minh cục bộ** | `< 2 ms` | 100% cục bộ | Học từ cá nhân (tần suất × độ gần đây), bigram/trigram Việt–Anh & đa ngôn ngữ, phản hồi âm, tra cụm emoji 1–3 từ O(1), sửa trượt phím. |
| **Tầng 3 — Media nạp lười có trần** | Nạp nền IO | Cục bộ + CDN không tracking | 5 tab Biểu cảm (Emoji 17.0 + `Paint.hasGlyph()`, 113.687 cặp Emoji Kitchen, 881 GIF Noto, 36+ GIF phản ứng Việt, 60+ Meme chữ, 1.037+ Kaomoji, 1.712+ Ký hiệu), đệm đĩa LRU 30 MB, tối đa 4 luồng tải, tự hồi phục sau `trimMemory()`. |
| **Tầng 4 — Đám mây có chủ ý** | Theo mạng | Chỉ khi người dùng bấm | Dịch trực tiếp và AI viết lại. Tắt sạch ngay khi ngoại tuyến hoặc bật Chế độ thi (`allowNetwork == false`). |

---

## 4. Tư duy chuẩn từ các Bàn phím Hàng đầu & Phong cách Rust trên Kotlin

### Học từ Gboard, Laban Key, EVKey/UniKey, HeliBoard, FlorisBoard, iOS & Rime
- **Cách nhập đúng (Input Discipline)**:
  - Lưu chuỗi phím thô (`rawKeys`) để thoát dấu phím lặp (`dd -> đ -> dd`, `z-a-a-y-j-j -> zâyj`), bỏ dấu muộn (`truongwf -> trường`) và dịch dấu giữa từ (`t-o-s-a-n -> toán`) luôn tất định.
  - Tái ghép từ (*re-compose*) khi bấm Xóa lùi qua dấu cách vào từ vừa gõ để sửa dấu ngay mà không phải xóa cả từ.
  - **Phantom Space**: Khoảng trắng tự chèn sau gợi ý hoặc thay emoji tự động co lại nếu ngay sau đó người dùng gõ dấu câu (`. , ! ? : ; )`).
  - **Tôn trọng `InputType`**: Tự tắt tự sửa, tự viết hoa, thay emoji và học từ ở ô mật khẩu, OTP, email, URL và chế độ ẩn danh.
- **Cách xóa chuẩn 4 tầng (4-Stage Deletion)**:
  1. *Trong từ đang gõ*: Xóa 1 ký tự/dấu sạch sẽ, đặt lại dấu tiếng Việt chuẩn.
  2. *Hoàn tác 1 chạm ("Never Fight the User")*: Bấm Xóa ngay sau tự sửa, thay cụm 1–3 từ bằng emoji, double-space `. ` hay lướt chữ -> trả nguyên văn trước khi xóa chữ khác.
  3. *Giữ phím Xóa tăng tốc & gộp 1 lệnh*: 0–650 ms đầu xóa từng cụm grapheme (không chẻ đôi `👨‍👩‍👧‍👦`, `🇻🇳`, `👍🏽`), giữ quá ~650 ms tự tăng tốc xóa từng từ; toàn bộ đợt giữ phím hoặc bấm xóa liên tiếp được gộp thành **1 lệnh `EditCommand.Delete` duy nhất**.
  4. *Vuốt trái phím Xóa & Xóa vùng chọn*: Tô sáng xem trước từng từ, kéo ngược phải để hủy, nhả tay phát ra đúng 1 lệnh `Delete`.
- **Hoàn tác / Làm lại 1 nút căn giữa kiểu Gboard**:
  - Dùng `QuickUndoBanner` (`Hidden` | `Undo` | `Redo`) — chỉ hiện **đúng 1 nút duy nhất ở giữa thanh trên**, giữ nguyên nút Mic bên phải.
  - Hiện `↩ Hoàn tác` trước; bấm xong mới đổi tại chỗ sang `↪ Làm lại`; bấm `Làm lại` đổi ngược về `↩ Hoàn tác` đúng 1-1. Tự ẩn ngay khi gõ chữ mới hoặc dời con trỏ sang chỗ khác (`onUpdateSelection`).
- **Batch Edit & Grapheme Safety**: Mọi thao tác xóa + chèn kết hợp bọc trọn trong `InputConnectionQuirks.runBatchEdit(ic)`. Di chuyển con trỏ và xóa luôn theo `BreakIterator.getCharacterInstance()` và băng qua được ký tự xuống dòng `\n`.

### Tư duy Rust áp dụng trên Kotlin thuần (không dùng C++/NDK)
- **Vì sao không dùng C++/NDK**: Bàn phím tương tác liên tục qua `InputConnection` và Compose ở mức 0.1–0.5 ms; chi phí chuyển chuỗi UTF-16 ↔ UTF-8 qua JNI triệt tiêu lợi thế C++, dễ sập tiến trình bàn phím (`SIGSEGV`) và làm phình APK theo từng ABI `.so`. ART AOT + Kotlin viết sạch đã đạt tốc độ native an toàn bộ nhớ.
- **5 nguyên tắc Rust bắt buộc trong Kotlin**:
  1. *Zero-allocation hot path*: Vòng lặp theo chỉ số nguyên thủy, CSR `IntArray`, bảng tra O(1).
  2. *Make illegal states unrepresentable*: Dùng `sealed interface` (`EditCommand`, `QuickUndoBanner`, `WordClassification`) thay cho nhiều biến `Boolean`/`String?` rời rạc dễ lệch nhau.
  3. *Immutable snapshots*: Đẩy bản chụp bất biến từ UI sang worker, không chia sẻ `MutableMap` giữa hai luồng.
  4. *Bounded resources*: Mọi cache (đĩa, RAM, lịch sử hoàn tác, từ học cá nhân, trigram) đều có trần cứng.
  5. *Fault isolation*: Lỗi ở một phân hệ phụ (GIF, Kitchen, AI, đồng bộ) không bao giờ được làm rớt phím gõ.

---

## 5. Tuân thủ Pháp luật Việt Nam & Minh bạch Dữ liệu (`mhfed/vn-law-check`)

> *Lưu ý: Đây là checklist kỹ thuật tham khảo cho đội ngũ phát triển (đối chiếu Nghị định 13/2023/NĐ-CP, Luật Bảo vệ dữ liệu cá nhân 2026–2027, quy định An ninh mạng và Minh bạch AI), không thay thế tư vấn pháp lý chính thức.*

1. **Khớp 100% giữa lời hứa và mã nguồn**: Mọi cam kết trên README, trang web và trong app (*không đọc mật khẩu/OTP, không quảng cáo/SDK theo dõi, không gửi văn bản ngầm*) phải đúng với mã thực thi.
2. **Ranh giới dữ liệu nhạy cảm tuyệt đối**: Tắt học từ, tắt ngữ cảnh và tắt gợi ý emoji tại mọi ô `PASSWORD`, `WEB_PASSWORD`, `VISIBLE_PASSWORD`, `NUMBER_PASSWORD`, `IME_FLAG_NO_PERSONALIZED_LEARNING`, chuỗi số OTP 4–8 ký tự, số thẻ, email và URL.
3. **Minh bạch xử lý AI & Dịch**: Chỉ gửi văn bản ra máy chủ khi người dùng chủ động bấm nút AI hoặc Dịch; luôn duy trì công tắc tắt mạng / Chế độ thi 1 chạm.
4. **Quyền làm chủ dữ liệu của người dùng**: Người dùng xem, xóa từng từ hoặc xóa sạch từ điển cá nhân và bảng nhớ bất cứ lúc nào; giữ nguyên quyền sao lưu/khôi phục chủ động.
5. **Không tự ý đổi phiên bản Điều khoản**: Chỉ cập nhật `legal_*.json` và `CURRENT_LEGAL_POLICY_VERSION` khi có thay đổi pháp lý được chủ dự án phê duyệt rõ ràng.

---

## 6. Checklist 10 ô trước khi Commit / Mở PR

- [ ] Đã tìm tận gốc lỗi và viết unit test đỏ trước khi sửa.
- [ ] Bộ gõ Telex/VNI & từ điển đạt chuẩn (không phá từ điển chuẩn, bảo toàn tiếng Anh, hoạt động tốt trên từ tự do).
- [ ] Không có `Dialog` / `DropdownMenu` / `Popup` bên trong bàn phím; mọi nút chạm đạt tối thiểu `48.dp`.
- [ ] Không có cấp phát nặng, clone `Map` hay I/O trên luồng UI.
- [ ] Mọi thay đổi lưu cài đặt/giao diện đồng bộ nguyên tử, không đổi khóa cũ hay `firestore.rules` ngoài ý muốn.
- [ ] Dữ liệu nhạy cảm (mật khẩu, OTP, ẩn danh) được bảo vệ sạch ở cả học từ lẫn gợi ý.
- [ ] Hoạt động gọn khi ngoại tuyến, Chế độ thi và sau `trimMemory()`.
- [ ] Câu chữ UI/docs ngắn gọn, tự nhiên, không văn mẫu AI; không lộ secrets/log riêng tư.
- [ ] GitHub Actions giữ chuẩn Node 24 (`@v5`/`@v6`/`@v7`), JDK 21 (Android) & JDK 25 (Firestore).
- [ ] Đã chạy kiểm thử và build APK xanh ngay trước khi kết thúc (`scripts/check.sh`).
