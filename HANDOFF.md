# Bàn giao cho chat quản lý sau

- Người dùng: trả lời tiếng Việt, ngắn. Ghét chữ sượng, ghét "AI slop", muốn ít phase và ít quota. Chỉ một phase dùng Opus 5.6 medium, còn lại Sonnet 5.6 medium. Làm trong repo GitHub `snowgemm/LuminaKey` (công khai, của bạn chủ dự án), đẩy thẳng `main`.
- Đã chốt: `docs/DESIGN.md`, `docs/spec/product.md`, `docs/spec/copy.md`, ảnh `docs/ref/ui-sheet.png`.
- Đã làm trong chat đầu: bỏ lớp nền theo mùa viết dở (nguyên nhân không build), tách file lớn, thay 24 font thiếu dấu bằng 8 font đủ dấu, xóa log và ảnh riêng tư, công cụ `tools/strings.py`. Mới kiểm cú pháp và tham chiếu, chưa build Android thật.
- Đã áp chữ của acc 1 vào code (454 chuỗi). Đã lọc báo cáo của acc 2: việc nhỏ vào P01 và P03, còn lại ở `docs/spec/backlog.md`.
- P01 đến P04 xong (P04 chưa thử trên máy thật). Chủ dự án chê bản phẳng xám là nhàm chán và bỏ 3 kiểu vẽ tranh; đã chốt nền ảnh thật (P04). Ảnh do Gemini tạo, thiếu màu Đỏ (F-do). Ý chờ duyệt: thêm dấu cả câu, chỉ gợi ý, không cần mạng (P05).
- Chưa làm vì cần chủ dự án quyết: thêm Gmail quản trị thứ hai trong `firestore.rules`.
- Đẩy `main` chỉ build và test; APK nằm trong Artifacts của lần chạy, `[apk]` trong commit ra bản thử công khai; tag `v*` hoặc chạy tay mới phát hành cho người dùng.
