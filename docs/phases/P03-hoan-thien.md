Status: CLAIMED 2026-12-24T08:59Z
Needs: P02
Touches: app/**, docs/**, README.md
Model: Sonnet 5.6 · medium — áp mẫu có sẵn và sửa lỗi theo bảng, test chứng minh
Chain: no
Deploy: no
Read: docs/DESIGN.md, docs/spec/product.md, docs/spec/copy.md, docs/ref/ui-sheet.png

# P03 · Hoàn thiện và soát lỗi

## Goal
Every remaining screen uses the P02 components, the known layout bugs are fixed, and the APK is ready for daily use.

## Fixed
**Look.** Remaining settings groups per the table in product.md; keyboard panels (công cụ, bảng nhớ, dịch, viết lại, con trỏ, bàn số, viết tay, quét chữ, emoji/sticker/GIF) and "Gõ tắt". Reuse `ui/components/`; no new colours or shapes. Every panel is exactly as tall as the letter grid. Rename the `LiquidGlass*` and `Gboard*` leftovers in `ui/`.

**Behaviour**
- WHEN the phone turns to landscape THE SYSTEM SHALL use `AdaptiveKeyboardMetricsCalculator` (built, tested by nobody, wired nowhere): total height ≤ 50% of the screen, equal side insets around a camera cutout, background to both edges, no black band under the keyboard, `CENTERED_COMPACT` by default. Auto-floating in landscape goes away.
- WHEN a menu opens from a long press inside the keyboard THE SYSTEM SHALL keep the keyboard open: replace every `DropdownMenu` there with `ImeOverlayMenu`.
- WHEN the system is on silent, has touch vibration off, animations off or battery saver on THE SYSTEM SHALL follow it.
- The clipboard chip hugs its text, max 220 dp. On the number pad `, 0 .` and space line up with the columns above.

**Gõ tắt.** The empty state offers "Thêm số tài khoản", "Thêm địa chỉ", "Thêm số điện thoại", each opening the editor with a multi-line field and a suggested trigger.

**Text.** Check all interface text against copy.md. The big rewrite is already in the code.

## Done when
- [ ] `scripts/check.sh` passes, with new tests for landscape geometry (640x360, 850x390, 915x412 with a 40 dp cutout)
- [ ] `grep -rn "DropdownMenu" app/src/main/java/com/example/ui` finds nothing used inside the keyboard; no `!!` in `ui/` and `ime/`
- [ ] A test scans interface strings for the banned words in copy.md and finds none
- [ ] One contact sheet of all panels in light and dark plus landscape, then one `critic` pass that reports only spec gaps, missing edge cases, lost data or crashes, each with proof; fix them
- [ ] README.md rewritten under 80 lines, matching what the app does now

## Not now
- new features. Put ideas in the report

## Log
