# LuminaKey

Bàn phím tiếng Việt cho Android, kèm app cài đặt. Viết bằng Kotlin và Jetpack Compose. Cần Android 7.0 trở lên.

## Cài và bật

1. Cài file APK vào máy.
2. Mở LuminaKey, bấm "Bật LuminaKey" rồi bật trong danh sách của Android.
3. Quay lại app, bấm "Chọn LuminaKey".

Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Máy hiện câu này với mọi bàn phím cài thêm.

## Có gì

- Gõ Telex hoặc VNI, giữ từ tiếng Anh, sửa dấu từ đã gõ, gõ lướt, gợi ý và tự sửa lỗi.
- Bảng nhớ chữ và ảnh, mục ghim, mã OTP và số điện thoại dán một chạm.
- Gõ tắt: gõ từ viết tắt rồi bấm cách, cả câu hiện ra.
- Emoji, sticker, GIF, viết tay, quét chữ, nói thay vì gõ.
- Dịch và viết lại câu bằng AI.
- Đổi giao diện: màu, phông, bo góc phím, ảnh nền.
- Một tay, phím nổi, khi xoay ngang chọn giữa, tách đôi hoặc đầy màn.

## Riêng tư

- Ô mật khẩu: không học, không lưu.
- Chữ chỉ được gửi đi khi bạn bấm Dịch, Viết lại, Đọc chữ hoặc bật giọng nói của máy.
- Tắt "Dịch và trợ lý viết" hoặc bật "Không dùng mạng" thì không gửi gì để dịch hay viết lại.
- Không cần đăng nhập. Đăng nhập Google chỉ để đồng bộ cài đặt và đăng chủ đề.

## AI (không bắt buộc)

Dán khóa lấy ở [openrouter.ai/keys](https://openrouter.ai/keys) vào Cài đặt, mục "Dịch và trợ lý viết", phần "Tùy chọn khác". Khóa chỉ lưu trên máy.

## Cập nhật

App kiểm tra bản mới trên GitHub Releases (`snowgemm/LuminaKey`, đổi được trong mục Phiên bản) và tải APK vào thư mục Tải xuống.

## Cho người phát triển

```bash
scripts/check.sh                      # unit test và APK debug
./gradlew :app:testDebugUnitTest -Pshots --tests com.example.ShotTest   # ảnh chụp màn hình vào app/build/shots
```

APK debug nằm ở `app/build/outputs/apk/debug/app-debug.apk`. Bản đồ mã nguồn và quy tắc: `AGENTS.md`. Đặc tả: `docs/`.

### GitHub Actions

`.github/workflows/build-release-apk.yml` đặt số phiên bản (tag `v*`, ô `release_tag` khi chạy tay, hoặc `1.1.<số lần chạy>` khi đẩy nhánh chính), chạy test, đóng gói APK và tạo GitHub Release.

| Secret | Cần khi | Nội dung |
|---|---|---|
| `KEYSTORE_BASE64` | bản release | file khóa `.jks` mã hóa Base64 một dòng |
| `STORE_PASSWORD`, `KEY_PASSWORD` | bản release | mật khẩu kho khóa và khóa |
| `KEY_ALIAS` | tên alias khác `upload` | tên alias |
| `GOOGLE_SERVICES_JSON_BASE64` | đăng nhập và đồng bộ | `app/google-services.json` mã hóa Base64 |

Thiếu khóa ký thì workflow đóng gói bản debug. Với bản release, thêm SHA-1 và SHA-256 (in ở phần Summary của lần chạy) vào Firebase để đăng nhập Google chạy được.

Không đưa file khóa hay `.env` vào mã nguồn.
