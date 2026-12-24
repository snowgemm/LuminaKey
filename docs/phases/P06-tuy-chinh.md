Status: CLAIMED 2026-12-24T12:40Z
Needs: P05
Touches: app/**, docs/spec/**, docs/DESIGN.md
Model: Opus 5.6 · medium — rất nhiều tùy chọn mà vẫn phải dễ tìm, cần quyết định bố cục
Chain: no
Deploy: no
Read: docs/DESIGN.md, docs/spec/product.md, docs/spec/copy.md

# P06 · Tùy chỉnh thoải mái

## Goal
Someone who wants to change something can change it, sees it at once on the real keyboard, and can undo it. Someone who wants nothing changed never meets the extra options. The owner asked for freedom: where product.md says a setting is removed or hidden, this phase wins; update product.md to match. Still gone: Morse, sign reading, seasonal and drawn backgrounds.

## Fixed
**Files the manager already added, use as they are**
- `assets/bang_mau.json`: 120 palettes in 12 colours, every pair measured at 4.5:1 or better. Fields match `LuminaTokens`.
- 23 more fonts in `res/font/`, all with every Vietnamese letter: with `_regular` and `_semibold` inter, quicksand, comfortaa, raleway, josefin_sans, barlow, exo_2, oswald, bitter, playfair_display, roboto_slab, space_grotesk, plus_jakarta_sans, manrope, dancing_script, mali, signika; `_regular` only pacifico, patrick_hand, vt323, bungee, itim, dela_gothic_one, lobster. Old saved names that match a real font again (QUICKSAND, COMFORTAA, MANROPE…) map to it.

**Editor** opened from "Chỉnh phím và chữ" on Giao diện. Full screen, real keyboard docked at the bottom and tappable, tabs above it, undo and redo (30 steps), "Đặt lại" per tab, "Lưu thành giao diện mới".
| Tab | Options |
|---|---|
| Nền | built-in photos, own photo, plain colour; move by dragging, zoom, darken, blur, saturation, tint |
| Màu | 120 palettes with colour filter, search, favourites, random; then each on its own: background, letter keys, function keys, Enter, letters, letters on Enter, small symbols, suggestion strip, glide trail, key border. Picker with hue and shade, hex field, pick from the photo. "Tự giữ chữ dễ đọc" on by default, may be turned off |
| Phím | 8 shapes x 6 fills (đặc, trong, viền, bóng, chỉ chữ, chỉ Enter có nền) x 3 sizes of gap = 144 looks as three rows of chips; sliders for corner of letters, function keys and Space, opacity, border, shadow, gaps, side margins, height upright and sideways, lift from the bottom |
| Chữ | all fonts with search and favourites, own font files, size, weight, spacing, lower or upper case, vertical position, small symbols on/off, their size and strength |
| Chạm | press effect: none, sáng, lún, phóng nhẹ, nảy, gợn; its speed; popup on/off and size; glide trail width; key sound (kinds that exist plus own short file), volume; vibration strength and length, separately for letters, Space and Xóa |
Saved looks: unlimited, rename, duplicate, delete, export and import as one file through the system file picker. One look for day and one for night, by system dark mode or by hours.

**Keyboard settings to add or bring back**, each with its default unchanged, under "Tùy chọn khác" of the matching group
- Phím và bố cục: number row upright / sideways / password fields separately, which keys sit on the bottom row and in what order, what the symbols layer opens with, long-press delay, Xóa repeat speed and word-by-word start, Space swipe sensitivity, down-swipe symbols, palm margin, floating size, split gap, landscape layout, return to letters after a symbol, programmer row (tự động / luôn / tắt).
- Gợi ý: 3 or 5 suggestions, strip height, next-word prediction, every existing correction switch on its own, learned words list with search and add.
- Bảng nhớ: time limit including "không tự xóa", number of items, screenshots.
- Thanh công cụ: choose, order and hide tools; microphone on/off.
- Existing preferences that already work but have no switch get one. Do not store a setting nothing reads.

**How it stays easy**: sliders show their value, tap the value to type it, long-press returns it to default; changed rows have a small accent dot and each group offers "Đặt lại"; search finds every option, with or without accents; no option appears in two places.

New preference keys only, old ones keep name and meaning. Do not change what is written to Firestore (P07 does). Lists are lazy; the palette and font files load off the main thread. Typing stays as fast as after P05.

## Done when
- [ ] `scripts/check.sh` passes, including P05's typing tests
- [ ] A test walks every preference: it is stored, restored, reset, exported, imported, and read by at least one place outside settings
- [ ] A test renders all 144 key looks and 120 palettes without a crash and checks contrast; every font shows `ẤẰỄỘỮỲĐ ấằễộữỳđ` without a missing glyph
- [ ] Damaged or huge import files, wrong font files and deleted photos give a plain message and change nothing
- [ ] Shots of the five tabs, saved looks and two settings groups, light, dark and font scale 1.3; one contact sheet, one `critic` pass ("find an option in 10 seconds, understand it without help"), one fix round

## Not now
- community, account, cloud

## Log
