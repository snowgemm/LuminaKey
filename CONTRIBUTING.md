# Hướng dẫn đóng góp (Contributing)

Cảm ơn bạn quan tâm đóng góp cho **LuminaKey**. Trước khi gửi Pull Request, hãy đọc nhanh [`AGENTS.md`](AGENTS.md) và cẩm nang kỹ thuật [`docs/PLAYBOOK.md`](docs/PLAYBOOK.md) để nắm cấu trúc thư mục, tư duy thiết kế bàn phím và quy tắc chung của kho.

## Chuẩn bị môi trường

- **JDK 21** (build Android), **JDK 25** (chạy Firestore Emulator) và **Android SDK** (API 24–37)
- **Node.js 22 / 24** (cho kiểm thử `scripts/release-notes.test.mjs` và `firestore.test.js`)

## Chạy kiểm thử cục bộ

```bash
# Kiểm thử toàn bộ (unit test, release-notes test và đóng gói debug APK)
scripts/check.sh

# Kiểm tra Android Lint
./gradlew :app:lintDebug

# Chạy một bộ test cụ thể
./gradlew -q :app:testDebugUnitTest --tests "com.example.VietnameseInputEngineTest"
```

Bản build cục bộ không cần `google-services.json` hay khóa ký phát hành và phải luôn biên dịch thành công.

## Quy tắc viết mã và câu chữ

1. **Test trước khi sửa lỗi:** Viết một unit test tái hiện đúng lỗi trước khi sửa mã nguồn (đặc biệt với bộ gõ `VietnameseInputEngine`, con trỏ, bảng nhớ và tệp giao diện `.zip`).
2. **Không phá tương thích ngược:** Giữ nguyên tên khóa `SharedPreferences`, tên trường Firestore và `firestore.rules` trừ khi PR chủ đích thay đổi và đã kiểm thử qua Firestore Emulator.
3. **An toàn trong khung IME:** Không dùng `DropdownMenu`, `Dialog` hay `Popup` bên trong giao diện bàn phím (Android sẽ chuyển tiêu điểm và đóng bàn phím); hãy dùng `ImeOverlayMenu`.
4. **Câu chữ tự nhiên:** Mọi chuỗi giao diện theo [`docs/spec/copy.md`](docs/spec/copy.md) và phải vượt qua `InterfaceTextTest`.
5. **Quy ước commit:** Dùng tiền tố rõ ràng (`feat:`, `fix:`, `refactor:`, `docs:`, `test:`, `chore:`) để `scripts/release-notes.mjs` tự phân nhóm nhật ký phát hành chuẩn xác.
