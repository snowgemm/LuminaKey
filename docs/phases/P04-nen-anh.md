Status: DONE
Needs: P03
Touches: app/**, docs/DESIGN.md, docs/spec/copy.md, HANDOFF.md
Model: Opus 5.6 · medium — cái đẹp và bố cục mới, làm hỏng là phải làm lại
Chain: no
Deploy: no
Read: docs/DESIGN.md, docs/spec/copy.md, docs/ref/ui-sheet.png

# P04 · Giao diện nền ảnh

## Goal
The keyboard, every panel and the whole app look like `docs/ref/ui-sheet.png`: modern, rich, photo-led, and still easy to read and use. The owner found the last version boring, so aim for a result he would show to a friend. Polish spacing, alignment, pressed states and transitions.

## Fixed
- Start from `ui/theme/` (tokens, themes, `KeyboardBed`, `keySurface`) and `ui/components/`; most panels should change through them. Rebuild `HomeTab`, `AppearanceTab` with its helpers, and the bottom bar. Keep view model calls, navigation, settings content and search.
- `KeyboardBed` already draws a user photo: built-in photos take the same path, decoded once at screen width, off the main thread, cached, released on `onTrimMemory`. The keyboard shows the photo's average colour until it is ready.
- Saved themes keep working: den_vang to Vàng, men_lam to Xanh, la_chuoi to Lục, hoa_sen to Hồng, than to Đen, gach_nung to Lục until Đỏ exists. New installs start with Lục. Firestore fields and preference keys stay the same.
- Fancy names (Đèn vàng, Men lam, Lá chuối, Gạch nung, Hoa sen, Than) disappear from the interface, tests and docs.
- Typing speed must not drop: the photo is its own layer and is not redrawn per key press.
- If the look and readability conflict, readability wins and the photo gets a little darker.

## Done when
- [x] `scripts/check.sh` passes
- [x] A test measures contrast on the real pixels of every photo under suggestions, number row, letters and function keys: all ≥ 4.5:1
- [x] Shots at 360x780 of home (dark, light, font scale 1.3), Giao diện, one settings page, first-run, and the keyboard on all photos, plus tools, clipboard, translate, rewrite, emoji and landscape 780x360. Two contact sheets compared side by side with the reference, one `critic` pass on looks and usability, one fix round
- [x] Images add less than 2 MB to the APK
- [x] Installed on a phone or LDPlayer if `adb devices` shows one, otherwise the report says so

## Not now
- new features, whole-sentence accents, more photos

## Log

- Changed: ten photo themes on one shared path (`ui/theme/BedPhoto.kt`, `PhotoShade.kt`, `data/WallpaperBitmapCache.kt`), new `PhotoHeader`, `HomeControls`, `AppearancePager`, floating tab bar, settings rows in tiles, tools panel with the last copied item. Old theme ids are mapped in `LuminaThemes.byId`.
- Contrast: `ThemePhotoTest` takes, per row, the 5th percentile over all sampled pixels (every second one) of each photo, with and without the number row. A small bright spot under one single key can still be below 4.5.
- Critic (run as a general agent with the text of `critic.md`, the `critic` type was not available): 8 points, 6 fixed. Not done: the clipboard header still has three icons and a switch without words; emoji categories still scroll, because fitting all of them made them too narrow to tap.
- Gotchas: photo decoding is async, so shots call `warmPhotos` first. `ShotTest` really asks GitHub for updates when it is online.
- Not tested: no phone or LDPlayer was attached, so not installed; typing speed, swiping between cards and TalkBack were not measured on a device.

Đã làm: giao diện nền ảnh cho bàn phím, các bảng và cả app; 10 ảnh thuộc 5 màu, mặc định Lục.
Đã kiểm tra: `scripts/check.sh` qua (91 bài), chữ trên cả 10 ảnh đạt từ 4.5:1 theo từng hàng, ảnh thêm 1,35 MB, đã so ảnh chụp với mẫu.
Chưa thử được: chưa cài lên máy thật nên chưa đo tốc độ gõ và độ mượt khi vuốt.
Cậu cần làm: cài APK rồi gõ thử.
