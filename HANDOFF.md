# Bàn giao cho chat quản lý sau

- Người dùng: trả lời tiếng Việt, ngắn. Ghét chữ sượng, ghét "AI slop", muốn ít phase và ít quota. Chỉ một phase dùng Opus 5.6 medium, còn lại Sonnet 5.6 medium. Làm local, không push.
- Đã chốt: `docs/DESIGN.md`, `docs/spec/product.md`, `docs/spec/copy.md`, ảnh `docs/ref/ui-sheet.png`.
- Đã làm trong chat đầu: bỏ lớp nền theo mùa viết dở (nguyên nhân không build), tách file lớn, thay 24 font thiếu dấu bằng 8 font đủ dấu, xóa log và ảnh riêng tư, công cụ `tools/strings.py`. Mới kiểm cú pháp và tham chiếu, chưa build Android thật.
- Chờ về: JSON của acc 1 lưu thành `docs/strings/acc1.json`; báo cáo của acc 2 chỉ để chọn việc sau P03.
- Bước kế: P01, P02, P03 theo `python3 tools/phase.py list`.
- Chưa làm vì cần chủ dự án quyết: thêm Gmail quản trị thứ hai trong `firestore.rules`.
