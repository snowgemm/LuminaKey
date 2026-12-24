Status: TODO
Needs: P01
Touches: app/src/main/java/com/example/ui/**, app/src/main/java/com/example/ui/theme/**, app/src/main/res/**, app/src/test/**
Model: Opus 5.6 · medium — phase duy nhất quyết định cái đẹp và cách bố trí
Chain: no
Deploy: no
Read: docs/DESIGN.md, docs/spec/product.md, docs/spec/copy.md, docs/ref/ui-sheet.png

# P02 · Diện mạo mới

## Goal
The keyboard, the "Bàn phím" home, the "Kiểu gõ" screen and the "Giao diện" screen look like `docs/ref/ui-sheet.png` or better, in light and dark. This sets the components P03 reuses, so make them few and good. Take the time to polish: aligned icons, even rhythm, pressed states, long Vietnamese labels, large system font.

## Fixed
- One token object in `ui/theme/` replaces `LiquidGlassTokens`; the seven themes, "Theo máy" and "Ảnh riêng" are rows of data. Old saved themes map to the nearest new one.
- Write `ThemesTab.kt` and `SettingsTab.kt` anew in fresh files, then delete the old ones, `StudioProComponents.kt` and the unused wallpaper images. Do not read them through; the view model functions are the contract.
- Shared parts in `ui/components/`: row, switch row, value row, segmented control, slider row, primary/secondary button, sheet, panel header.
- Community themes become the third segment inside "Giao diện". Keep its repository calls.
- Typing must not get slower: no new allocation or recomposition of the whole grid per key press.
- New launcher icon: flat, đèn vàng on slate, readable at 48 dp, with a monochrome layer.

## Done when
- [ ] `scripts/check.sh` passes
- [ ] `ShotTest` renders: keyboard light, dark, "Men lam", photo theme; home, first-run steps, Kiểu gõ, Giao diện, all at 360x780, plus home and keyboard at font scale 1.3. One contact sheet compared with the reference, one `critic` pass, one fix round
- [ ] A test computes contrast for every theme: key text ≥ 4.5:1, function keys and accent pairs ≥ 4.5:1
- [ ] `grep -rnE "Brush\.|\.blur\(|LiquidGlass" app/src/main/java/com/example/ui` finds only the photo theme and file names scheduled for P03

## Not now
- the other five settings groups, panels inside the keyboard, landscape: P03

## Log
