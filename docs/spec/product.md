# Scope

Goal: install, turn on, type Vietnamese right away. A person who never opens settings gets a good keyboard; every setting explains itself in one line.

## App
Three tabs: **Bàn phím**, **Giao diện**, **Gõ tắt**. No sign-in to enter. Google sign-in is one row in "Riêng tư và dữ liệu", used for sync and publishing themes. Without Firebase configuration the app runs normally and hides those rows.

First open, keyboard not enabled: "Bàn phím" shows only two steps, "Bật LuminaKey" then "Chọn LuminaKey", each a big button that ticks itself when the user returns. After that this block is gone for good.

Above the first button, plain text: "Android sẽ cảnh báo rằng bàn phím có thể đọc chữ bạn gõ. Máy hiện câu này với mọi bàn phím cài thêm." then three short lines: "Không học, không lưu chữ ở ô mật khẩu", "Không cần đăng nhập", "Chỉ gửi chữ đi khi bạn bấm Dịch hoặc Viết lại". Each line must be true in the code; drop the line if it is not (cloud suggestions and voice included).

## Settings (seven groups; anything marked * sits under "Tùy chọn khác" of its group)
Every option is one entry in the catalogue `ui/options/*Options.kt`. The rows, search, the "đã đổi" dot, "Đặt lại" and the tests all read it, so an option can live in one place only. Exceptions with their own controls: the quick tiles on the home tab and the buttons inside the keyboard.

| Group | Rows |
|---|---|
| Kiểu gõ | Telex/VNI, dấu kiểu mới, giữ từ tiếng Anh, sửa dấu từ đã gõ, hiểu từ viết tắt, ngôn ngữ, Telex nhanh*, gõ tắt phụ âm*, thanh dấu*, gạch chân từ đang gõ*, bố cục QWERTY/Dvorak/Colemak* |
| Phím và bố cục | hàng số khi cầm dọc / xoay ngang / ô mật khẩu, gõ lướt, một tay, khi xoay ngang, phím ở hàng cuối*, phím 123 mở ra*, quay về chữ sau ký hiệu*, emoji trên trang ký hiệu*, độ trễ nhấn giữ*, vuốt xuống*, giữ rồi trượt*, hai ngón chồng nhau*, tốc độ xóa và xóa cả từ*, vuốt trái phím Xóa*, trượt phím cách và độ nhạy*, chống chạm nhầm ở mép*, cỡ phím nổi*, khoảng tách đôi*, hàng phím lập trình*, hàng emoji và cỡ emoji*, chế độ nhẹ* |
| Gợi ý và sửa lỗi | hiện gợi ý, mức tự sửa, viết hoa đầu câu, hai lần cách thành dấu chấm, gợi ý emoji, 3 hay 5 gợi ý*, chiều cao thanh*, đoán từ tiếp theo*, từng loại sửa*, ẩn từ tục*, từ đã học (tìm, thêm, gỡ)* |
| Thanh công cụ | nút giọng nói, thứ tự, ghim và ẩn công cụ |
| Bảng nhớ tạm | bật, tự xóa sau (cả "Không tự xóa"), mục ghim, số mục*, ảnh chụp màn hình gần đây* |
| Dịch và trợ lý viết | bật (tắt = không gửi gì đi), mô hình AI*, khóa OpenRouter* |
| Riêng tư và dữ liệu | ẩn danh, không dùng mạng, tự ẩn danh ở tab riêng tư, tài khoản và đồng bộ, sao lưu/khôi phục, xóa dữ liệu đã học, quyền micro và máy ảnh |

Below: "Phiên bản x" (updates). Search at the top right finds any row, with or without diacritics, and opens it in place.

Sliders show their value: tap it to type a number, hold the title to go back to the default. A new option keeps the old behaviour as its default. Stored values nobody reads are not kept.

## Chỉnh phím và chữ (Giao diện)
Full screen, the real keyboard at the bottom (it can be pressed, with the chosen sound and vibration), undo and redo up to 30 steps, "Đặt lại" per tab, "Lưu thành giao diện mới". Nothing is saved until "Dùng".

| Tab | Options |
|---|---|
| Nền | photos, own photo, plain colour; move, zoom, veil, blur, saturation, tint |
| Màu | 120 palettes with filter, search, favourites, random; ten parts one by one with a picker, hex and "lấy màu từ ảnh nền"; "Tự giữ chữ dễ đọc" |
| Phím | 8 shapes x 6 fills x 3 gaps; corners, opacity, border, shadow, gaps, margins, heights, lift |
| Chữ | 32 fonts, own files, favourites; size, weight, case, spacing, position, small symbols |
| Chạm | press effect and speed, popup, glide trail, key sound (also an own file under 2 seconds), vibration for letters, Space and Xóa |

"Của bạn": saved looks on this phone (rename, duplicate, delete, export and import as one .zip with photo and font), and one look for day and one for night, by system dark mode or by hours. Using a look by hand turns the day and night switch off. A saved look carries appearance only: vibration, sound and height stay with the phone.

A chosen palette or background drops colours picked part by part, because they were picked for the old one.

## Files from outside
Size limits, checked fully before anything is stored; a bad file gives one plain sentence and changes nothing. AI keys, the update repository and file paths never leave the phone and are never accepted from a file.

## Removed (code and settings; stored values are ignored)
Morse, ASL sign reading, seasonal, particle and drawn backgrounds, gradient builder, theme JSON text, "Cấu hình nhanh" profiles, performance tiers other than "Chế độ nhẹ", stylus gestures, landscape "Thu gọn" (`CENTERED_COMPACT`, stored value falls back to `FULL_WIDTH`), in-keyboard Web Search (`WEB_SEARCH` / `WebBrowserPanel`, legacy stored entries in toolbar order/pins are skipped safely).

## Community
Signed-in users share a whole look: background photo (WebP, longest side 1440, at most 600 KB, no camera data), colours, key style, font name, effects. Never the user's own font or sound file. Each look shows downloads, likes and size; the page shows users, users active in 24 hours, downloads and MB of looks shared, read on opening and pull to refresh, hidden when unreadable. A look can be used whole, for colours and keys only, or edited. One like, download and report per account; three reports hide a look until the owner clears `reportsCount` or deletes it in the Firebase console. Data: `communityThemes` (+ `likes`, `downloads`, `reports`), `communityPhotos/{id}/parts`, `communityUsers`. Emulator test: `CommunityEmulatorTest`.

## Not planned
live community counters, barcode scanner and DeX modes, a second admin account.
