# LuminaKey — Bàn Phím Tiếng Việt Thông Minh Liquid Glass

Ứng dụng bàn phím tiếng Việt cho Android theo phong cách **Liquid Glass** kết hợp đầy đủ bố cục & tính năng chuẩn **Gboard**: hỗ trợ **Telex & VNI**, **Gõ lướt (Glide Typing)** kèm vệt sáng, **kéo trái phím Xóa để xóa nguyên từ + Hoàn tác**, **Bảng nhớ tạm cục bộ** (ghim vĩnh viễn, tự xóa sau 1 giờ), **Dịch trực tiếp trên phím**, **nhập giọng nói Android**, **bảng chỉnh sửa văn bản 4 chiều**, **bàn phím số**, **Emoji/Kaomoji/Ký hiệu**, **Bàn phím nổi**, **Lá chắn Bảo mật**, và **Trợ lý AI**.

---

## Tự động Build APK bằng GitHub Actions

Kho lưu trữ đã tích hợp sẵn workflow `.github/workflows/build-release-apk.yml` sẽ tự động:
1. Chạy unit test bộ gõ tiếng Việt (`VietnameseInputEngineTest`) và gõ lướt (`GlideTypingEngineTest`).
2. Tự động đóng gói **Signed Release APK** (`LuminaKey-release.apk`) nếu đã cài đủ 3 Secrets khóa ký, hoặc tự động chuyển sang **Signed Debug APK** (`LuminaKey-debug.apk`) cài trực tiếp nếu chưa cài Secrets.
3. Lưu file APK vào **Actions → Artifacts** (30 ngày) và tự động tạo **GitHub Release** đính kèm file `.apk`.

> **Khuyến nghị bảo mật:** Nên để kho GitHub ở chế độ **Private**.

### Cấu hình GitHub Secrets (Tùy chọn cho Release & Firebase)

Vào **Settings → Secrets and variables → Actions → New repository secret** trên kho GitHub của bạn:

| Tên Secret | Bắt buộc? | Ý nghĩa |
| :--- | :---: | :--- |
| `KEYSTORE_BASE64` | Khi xuất Release | Chuỗi Base64 một dòng của file khóa `.jks` (tạo với `-alias upload`) |
| `STORE_PASSWORD` | Khi xuất Release | Mật khẩu kho khóa (keystore password) |
| `KEY_PASSWORD` | Khi xuất Release | Mật khẩu khóa ký cho alias `upload` |
| `GOOGLE_SERVICES_JSON_BASE64` | Tùy chọn | Chuỗi Base64 của file `app/google-services.json` nếu muốn bật đầy đủ Đăng nhập Google & Đồng bộ Firebase trên bản APK build từ GitHub |

#### Cách tạo khóa ký `.jks` và lấy chuỗi Base64 nhanh

Chạy trên máy tính (macOS / Linux / Git Bash):

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
base64 -w 0 my-upload-key.jks
```

*(Trên macOS, thay dòng thứ 2 bằng `base64 -i my-upload-key.jks | tr -d '\n'`)*

Dán chuỗi kết quả vào `KEYSTORE_BASE64`, cùng mật khẩu bạn vừa đặt vào `STORE_PASSWORD` và `KEY_PASSWORD`.

> **Lưu ý về Đăng nhập Google ở bản Release:** Nếu bạn dùng tính năng đồng bộ Google Sign-In trên bản Release APK, hãy lấy mã SHA-1 và SHA-256 của file `my-upload-key.jks` (`keytool -list -v -keystore my-upload-key.jks -alias upload`) và thêm vào phần **Project Settings → Android App** trong Firebase Console.
