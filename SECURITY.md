# Chính sách bảo mật (Security Policy)

## Báo lỗ hổng bảo mật

Nếu bạn phát hiện lỗi bảo mật liên quan đến bàn phím, bảng nhớ, tệp sao lưu, luật Firestore hoặc trang quản trị `site/admin.html`, đừng mở Issue công khai.

Hãy gửi báo cáo riêng qua **GitHub Security Advisories**:
https://github.com/snowgemm/LuminaKey/security/advisories/new

Ghi rõ phiên bản APK, dòng máy / phiên bản Android và các bước tái hiện. Mình sẽ xác nhận và phản hồi sớm nhất có thể.

## Ranh giới dữ liệu của LuminaKey

- **Ô mật khẩu & chế độ ẩn danh:** Không học từ, không lưu bảng nhớ, không hiện gợi ý.
- **Tệp nhạy cảm tách riêng:** Khóa OpenRouter, bảng nhớ và từ đã học nằm trong `luminakey_sensitive_local.xml` và thư mục `clipboard_images/`, đã loại khỏi Google Auto Backup và sao lưu chuyển máy.
- **Khóa ký & cấu hình Firebase:** Tệp keystore phát hành và `app/google-services.json` thật chỉ tồn tại trong GitHub Actions Secrets, không bao giờ nằm trong mã nguồn công khai.
- **Chữ đã gõ:** Không ghi log và không gửi ra ngoài trừ khi người dùng chủ động bấm nút Dịch, Viết lại, Quét chữ hoặc nhập giọng nói của hệ thống.
