# Scope

Goal: install, turn on, type Vietnamese right away. A person who never opens settings gets a good keyboard; every setting explains itself in one line.

## App
Three tabs: **Bàn phím**, **Giao diện**, **Gõ tắt**. No sign-in to enter. Google sign-in is one row in "Riêng tư và dữ liệu", used for sync and publishing themes. Without Firebase configuration the app runs normally and hides those rows.

First open, keyboard not enabled: "Bàn phím" shows only two steps, "Bật LuminaKey" then "Chọn LuminaKey", each a big button that ticks itself when the user returns. After that this block is gone for good.

Above the first button, plain text: "Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Máy hiện câu này với mọi bàn phím cài thêm." then three short lines: "Không học, không lưu chữ ở ô mật khẩu", "Không cần đăng nhập", "Chỉ gửi chữ đi khi bạn bấm Dịch hoặc Viết lại". Each line must be true in the code; drop the line if it is not (cloud suggestions and voice included).

## Settings (six groups; anything marked * sits under "Tùy chọn khác" of its group)
| Group | Rows |
|---|---|
| Kiểu gõ | Telex/VNI, dấu kiểu mới, giữ từ tiếng Anh, sửa dấu từ đã gõ, hiểu từ viết tắt, ngôn ngữ, Telex nhanh (cc thành ch)*, gõ tắt phụ âm*, thanh dấu*, gạch chân từ đang gõ*, bố cục QWERTY/Dvorak/Colemak* |
| Phím và bố cục | hàng số, chiều cao, cỡ chữ, rung (+ độ mạnh), âm phím (+ âm lượng), gõ lướt, một tay, khi xoay ngang (Giữa/Tách đôi/Đầy màn), phóng to phím khi chạm*, ký tự phụ*, độ trễ nhấn giữ*, nâng đáy*, ẩn phẩy và chấm*, phím quả cầu* |
| Gợi ý và sửa lỗi | hiện gợi ý, mức tự sửa, viết hoa đầu câu, hai lần cách thành dấu chấm, gợi ý emoji, ẩn từ tục*, tách từ dính*, từ đã học* |
| Bảng nhớ tạm | bật, tự xóa sau, mục ghim, ảnh chụp màn hình gần đây* |
| Dịch và trợ lý viết | bật (tắt = không gửi gì đi), giọng nói, mô hình AI*, khóa OpenRouter* |
| Riêng tư và dữ liệu | ẩn danh, không dùng mạng, tài khoản và đồng bộ, sao lưu/khôi phục, xóa dữ liệu đã học, quyền micro và máy ảnh |

Below: "Phiên bản x" (updates). Search at the top right finds any row, with or without diacritics.

## Removed (code, settings and toolbar entry; stored values are ignored)
Morse, ASL sign reading, seasonal and particle backgrounds, glass/frosted/3D/glowing key materials, neon/ripple/glow press effects, rainbow trail, HSV mixer and 8 colour channels, gradient builder, theme JSON text, "Cấu hình nhanh" profiles, visible performance tiers and Eco switch (detected automatically), stylus gestures.

These keep working with their current defaults and lose their switch: key rollover, chording, progressive backspace, edge palm rejection, space sensitivity, vibration length, cursor recomposition, programmer row in terminals, password number row, smart punctuation spacing, private tab detection.

"Chỉnh phím và chữ" (sheet on Giao diện): font (8 + own file), key corner, key gap, key background on/off, bed/key/accent colour. Photo theme: zoom, darkness, blur.

## Not planned
120-item catalogues (nobody scrolls them, and one theme done well beats them), live community counters, barcode scanner and DeX modes, a second admin account.
