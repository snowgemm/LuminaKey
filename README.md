# LuminaKey — Bàn Phím Tiếng Việt Thông Minh (v1.1.0)

Ứng dụng bàn phím tiếng Việt cho Android kết hợp phong cách **Material 3 Expressive / Liquid Glass**, hệ sinh thái tính năng chuẩn **Gboard**, bộ gõ tiếng Việt chuyên sâu chuẩn **OpenKey / Laban Key**, **Bảng nhớ tạm thông minh** và **Trợ lý AI Kép (Firebase AI Logic + OpenRouter Free)**.

---

## Tính năng nổi bật

### 1. Bộ gõ Tiếng Việt & Hệ sinh thái Laban Key
- **Telex & VNI chuẩn OpenKey/UniKey**: xử lý chính xác cụm nguyên âm (`chưa`, `lưu`, `được`, `thuở`), tự giữ từ tiếng Anh (`water`, `window`, `google`, `firefox`, `pass`...), tùy chọn bỏ dấu kiểu mới (`hoà`, `uý`) hoặc kiểu cũ (`hòa`, `úy`).
- **Telex Nâng Cao (Laban Key)**: gõ nhanh phụ âm đầu trùng (`cc→ch`, `gg→gi`, `kk→kh`, `nn→ng`, `qq→qu`, `pp→ph`, `tt→th`, `uu→ươ`), nhấn lần 3 để hoàn tác.
- **Gõ tắt phụ âm đầu & cuối**: phụ âm đầu `f→ph`, `j→gi`, `w→qu`; phụ âm cuối `g→ng`, `h→nh`, `k→ch`.
- **Thanh dấu nhanh 1 chạm (Laban Accent Bar)** & **mở rộng viết tắt Việt** (`ko→không`, `dc→được`, `hnay→hôm nay`, `mn→mọi người`...).

### 2. Trải nghiệm chuẩn Gboard Material 3 Expressive
- **Dự đoán & Sửa lỗi thông minh**: Dynamic Hitbox tự sửa trượt phím lân cận (`khpng→không`, `dupc→được`, `helo→hello`), Smart Compose hoàn thành cụm từ ngoại tuyến, học từ & cặp từ cá nhân (Personal Bigrams), máy tính nhanh (`125*4= → 500`).
- **Công cụ chỉnh sửa nhanh**: Hoàn tác / Làm lại (**Undo / Redo** kèm nhấn giữ xem lịch sử), **Shift đổi kiểu chữ** (`thường → Title → HOA`), **Tự động bọc ngoặc** khi đang bôi đen (`( )`, `[ ]`, `" "`), **Vuốt xuống nhập ký hiệu (Flick Keys)**, **Trackpad 2D trên phím Cách**, vuốt trái phím Xóa để xóa nhiều từ.
- **Đa ngôn ngữ & Trợ năng**: 10 ngôn ngữ (Việt, Anh, Hàn 2-Beolsik, Nhật Romaji→Kana, Trung Pinyin, Nga, Thái, Pháp, Đức, Tây Ban Nha), bố cục **QWERTY / PC / Dvorak / Colemak / Mã Morse**, gợi ý tự điền **Inline Autofill** (Android 11+), bàn phím **Nổi tự do**, **Tách đôi**, **Một tay**, **Nâng đệm đáy (Bottom Lift)** và **Hàng số động ở ô Mật khẩu**.

### 3. Giao diện, Tương phản & Tối ưu Máy Yếu
- **5 phong cách hiển thị**: Gboard Material You, Liquid Glass, **OLED Đen Tuyệt Đối**, **Tương phản cao (High Contrast)** và **Ảnh nền tùy chọn** (dùng Android Photo Picker, không cần quyền bộ nhớ rộng).
- **Chủ đề bản sắc Việt**: Tết Hoa Đào, Sen Hồng Tây Hồ, Đèn Lồng Hội An, Trà Xanh Bảo Lộc cùng trình tạo chủ đề cá nhân đồng bộ đám mây.
- **Tùy biến sâu**: hình dạng phím (Bo tròn / Viên thuốc M3 / Phẳng), 4 kiểu phông chữ, cỡ chữ nhãn phím, cường độ rung & 4 hồ sơ âm thanh phím.
- **Chế độ Siêu Nhẹ (Lite Performance Mode)**: tách biệt hoàn toàn với Tiết kiệm Pin, bật/tắt khôi phục tức thì giao diện gốc, tối ưu phản hồi nhanh cho máy RAM 2–4GB.

### 4. Bảng nhớ tạm Thông minh, OCR & Biểu cảm
- **Lưu văn bản & hình ảnh / mã QR cục bộ** (không đồng bộ đám mây, mục chưa ghim tự xóa sau 1 giờ, lọc bỏ dữ liệu nhạy cảm & URI rác).
- **Trích xuất 1 chạm (Smart Chips)**: tự tách mã **OTP**, **URL**, **Email**, **SĐT** ngay trên thanh gợi ý và từng thẻ nhớ tạm.
- **Quản lý tiện lợi**: chế độ Chọn nhiều để Ghim/Xóa hàng loạt, thêm/ghim trực tiếp trong Cài đặt.
- **Quét chữ từ ảnh (Scan Text OCR)**, **Emoji** (nhớ tông da toàn cục, thanh truy cập nhanh), **Sticker Việt Nam**, **GIF** & **Viết tay AI**.

### 5. Trợ lý AI Kép (Firebase AI Logic + OpenRouter Free)
- Hỗ trợ **Sửa chính tả 1 chạm**, **Công cụ viết Writing Tools** (nhập yêu cầu tùy chỉnh hoặc chọn mẫu lịch sự/ngắn gọn/email), **Dịch trực tiếp trên bàn phím**, **Viết tay & Quét chữ OCR**.
- **Định tuyến dự phòng thông minh**: mặc định dùng Firebase AI Logic và tự động chuyển sang **OpenRouter Free** (`openrouter/free` + chuỗi dự phòng Gemma 3 / Llama 3.3 / Qwen 3 Free) khi cài APK độc lập hoặc khi Firebase lỗi, đảm bảo AI luôn hoạt động.
- **Lá chắn Bảo mật**: tự động ngắt hoàn toàn AI, dịch trực tuyến và bảng nhớ tạm tại ô Mật khẩu / OTP hoặc khi bật Chế độ Ẩn danh / Ngoại tuyến 100%.

### 6. Cập nhật trong ứng dụng (`snowgemm/LuminaKey`)
- Kiểm tra bản phát hành mới trực tiếp từ GitHub Releases (hỗ trợ cả **Pre-release / Beta** và fallback theo Git tags).
- Tải tệp `.apk` trực tiếp vào thư mục **Tải xuống (Downloads)** qua `DownloadManager` kèm thanh tiến trình, nút hủy tải và nút mở thư mục cài đặt (không yêu cầu quyền cài đặt gói hay quyền bộ nhớ rộng).

---

## Cấu hình OpenRouter Free API Key (Tùy chọn)

Bạn có thể lấy API key miễn phí tại [openrouter.ai/keys](https://openrouter.ai/keys) và dùng theo 1 trong 2 cách:

1. **Khuyên dùng (trên từng thiết bị):** Mở **LuminaKey → Cài đặt → Sửa văn bản, Emoji & AI**, dán API key vào mục **OpenRouter API Key cá nhân** và nhấn **Kiểm tra kết nối OpenRouter Free**. Key chỉ lưu cục bộ trên máy, không đồng bộ lên Firestore.
2. **Khi phát triển trong AI Studio:** Khai báo `OPENROUTER_API_KEY` trong bảng **Secrets của AI Studio** (tham chiếu từ `.env.example`). Không chia sẻ công khai tệp APK có nhúng key cá nhân.

---

## Tự động Đánh số Phiên bản & Build APK bằng GitHub Actions

Kho lưu trữ đã tích hợp sẵn workflow `.github/workflows/build-release-apk.yml` (kết nối trực tiếp với `app/build.gradle.kts` qua `-PversionCode` và `-PversionName`) sẽ tự động:

1. **Đánh số phiên bản tự động (theo thứ tự ưu tiên):**
   - Push Git tag dạng `v*` (ví dụ `v1.2.0`) → `versionName = 1.2.0`, tag `v1.2.0`.
   - Chạy tay qua **Actions → Run workflow** và điền ô `release_tag` → dùng đúng phiên bản bạn nhập.
   - Push nhánh `main` / `master` → đọc `major.minor` từ `app/build.gradle.kts` (`1.1`) và tự tăng thành **`v1.1.<GITHUB_RUN_NUMBER>`**, `versionCode = <GITHUB_RUN_NUMBER>` giúp luôn cài đè được APK và đồng bộ chính xác với trình cập nhật trong app.
2. **Chạy kiểm thử đơn vị (Unit Tests)** tự động cho bộ gõ tiếng Việt & gõ lướt (`./gradlew :app:testDebugUnitTest` trên máy cục bộ chạy toàn bộ 52 unit test).
3. **Tự động đóng gói APK**: xuất **Signed Release APK** (`LuminaKey-<tag>-release.apk`) nếu đã cài đủ 3 Secrets khóa ký, hoặc tự chuyển sang **Signed Debug APK** (`LuminaKey-<tag>-debug.apk`) cài trực tiếp nếu chưa cấu hình khóa ký.
4. **Lưu & Phát hành**: tải APK lên **Actions → Artifacts** (30 ngày) và tự động tạo **GitHub Release** đính kèm tệp `.apk` để người dùng nhận cập nhật trực tiếp ngay trong LuminaKey.

> **Khuyến nghị bảo mật:** Nên giữ khóa ký `.jks` và các Secrets trong phần GitHub Repository Secrets, không commit file khóa hay `.env` vào mã nguồn.

### Cấu hình GitHub Secrets (Tùy chọn cho Release & Firebase)

Vào **Settings → Secrets and variables → Actions → New repository secret** trên kho GitHub của bạn:

| Tên Secret | Bắt buộc? | Ý nghĩa |
| :--- | :---: | :--- |
| `KEYSTORE_BASE64` | Khi xuất Release | Chuỗi Base64 một dòng của file khóa `.jks` |
| `STORE_PASSWORD` | Khi xuất Release | Mật khẩu kho khóa (keystore password) |
| `KEY_PASSWORD` | Khi xuất Release | Mật khẩu khóa ký (key password) |
| `KEY_ALIAS` | Tùy chọn | Tên alias nguồn trong `.jks` nếu khác `upload` (workflow tự chuẩn hóa tạm sang `upload`) |
| `GOOGLE_SERVICES_JSON_BASE64` | Tùy chọn | Chuỗi Base64 của file `app/google-services.json` để bật đầy đủ Đăng nhập Google & Đồng bộ Firebase trên APK build từ GitHub |

#### Cách tạo khóa ký `.jks` và lấy chuỗi Base64 nhanh

Chạy trên máy tính (Linux / Git Bash):

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
base64 -w 0 my-upload-key.jks
```

*(Trên macOS, thay dòng thứ 2 bằng `base64 -i my-upload-key.jks | tr -d '\n'`)*

Dán chuỗi kết quả vào `KEYSTORE_BASE64`, cùng mật khẩu bạn vừa đặt vào `STORE_PASSWORD` và `KEY_PASSWORD`.

> **Lưu ý về Đăng nhập Google ở bản Release:** Khi build Release thành công, workflow sẽ in sẵn **SHA-1** và **SHA-256** trong mục **Summary** của lần chạy GitHub Actions. Hãy thêm hai mã này vào **Project Settings → Android App** trong Firebase Console để Google Sign-In hoạt động trên APK Release.
