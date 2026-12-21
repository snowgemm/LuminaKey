# LuminaKey — Bàn Phím Tiếng Việt Thông Minh Liquid Glass

Ứng dụng bàn phím tiếng Việt cho Android theo phong cách **Liquid Glass** thích ứng màu sắc hệ thống, hỗ trợ đầy đủ **Telex & VNI**, kho **gõ tắt** đồng bộ đám mây qua Firebase Firestore, bảng **Emoji** đa danh mục, **chế độ gõ một tay**, **Lá chắn Bảo mật**, và **Trợ lý AI** (gợi ý từ thông minh, sửa chính tả, viết lại tư duy sâu).

---

## Tự động Build Release APK bằng GitHub Actions

Kho lưu trữ đã được tích hợp sẵn workflow `.github/workflows/build-release-apk.yml` sẽ tự động:
1. Chạy unit test bộ gõ tiếng Việt (`VietnameseInputEngineTest`).
2. Ký số và biên dịch **Release APK** (`LuminaKey-release.apk`).
3. Lưu file APK vào **Actions → Artifacts** (30 ngày) và tự động tạo **GitHub Release** đính kèm file `.apk`.

> **Khuyến nghị bảo mật:** Nên để kho GitHub ở chế độ **Private**.

### Cấu hình 3 GitHub Secrets (Thực hiện 1 lần)

Vào **Settings → Secrets and variables → Actions → New repository secret** trên kho GitHub của bạn và thêm đủ 3 mục sau:

| Tên Secret | Ý nghĩa |
| :--- | :--- |
| `KEYSTORE_BASE64` | Chuỗi Base64 một dòng của file khóa `.jks` (bắt buộc tạo với `-alias upload`) |
| `STORE_PASSWORD` | Mật khẩu kho khóa (keystore password) |
| `KEY_PASSWORD` | Mật khẩu khóa ký cho alias `upload` |

#### Cách tạo khóa ký `.jks` và lấy chuỗi Base64 nhanh

Chạy trên máy tính (macOS / Linux / Git Bash):

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
base64 -w 0 my-upload-key.jks
```

*(Trên macOS, thay dòng thứ 2 bằng `base64 -i my-upload-key.jks | tr -d '\n'`)*

Dán chuỗi kết quả vào `KEYSTORE_BASE64`, cùng mật khẩu bạn vừa đặt vào `STORE_PASSWORD` và `KEY_PASSWORD`.

> **Lưu ý về Đăng nhập Google ở bản Release:** Nếu bạn dùng tính năng đồng bộ Google Sign-In trên bản Release APK, hãy lấy mã SHA-1 và SHA-256 của file `my-upload-key.jks` (`keytool -list -v -keystore my-upload-key.jks -alias upload`) và thêm vào phần **Project Settings → Android App** trong Firebase Console.
