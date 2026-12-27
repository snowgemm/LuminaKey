## Tóm tắt thay đổi

- Mô tả ngắn gọn vấn đề gốc và cách xử lý.

## Kiểm chứng

- [ ] Đã chạy `scripts/check.sh` (unit test + đóng gói debug APK)
- [ ] Đã chạy `./gradlew :app:lintDebug` không còn lỗi Lint
- [ ] Đã thêm hoặc cập nhật unit test cho lỗi vừa sửa / hành vi mới
- [ ] Không sửa tên khóa `SharedPreferences`, trường Firestore hay `firestore.rules` ngoài phạm vi yêu cầu
- [ ] Không chứa khóa bí mật, nhật ký gõ phím, OTP hay ảnh chụp tin nhắn thật
- [ ] Câu chữ giao diện tuân theo `docs/spec/copy.md` và vượt qua `InterfaceTextTest`
