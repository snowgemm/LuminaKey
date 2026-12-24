Status: TODO
Needs: P02
Touches: app/**, docs/**, README.md
Model: Sonnet 5.6 · medium — áp mẫu có sẵn và sửa lỗi theo bảng, test chứng minh
Chain: no
Deploy: no
Read: docs/DESIGN.md, docs/spec/product.md, docs/spec/copy.md, docs/ref/ui-sheet.png

# P03 · Hoàn thiện và soát lỗi

## Goal
Every remaining screen uses the P02 components, the known typing and layout bugs are fixed, and the APK is ready for daily use.

## Fixed
**Look.** Remaining settings groups per the table in product.md; keyboard panels (công cụ, bảng nhớ, dịch, viết lại, con trỏ, bàn số, viết tay, quét chữ, emoji/sticker/GIF) and "Gõ tắt". Reuse `ui/components/`; no new colours or shapes. Every panel is exactly as tall as the letter grid. Rename the `LiquidGlass*` and `Gboard*` leftovers in `ui/`.

**Behaviour**
- WHEN the phone turns to landscape THE SYSTEM SHALL use `AdaptiveKeyboardMetricsCalculator` (built, tested by nobody, wired nowhere): total height ≤ 50% of the screen, equal side insets around a camera cutout, background to both edges, no black band under the keyboard, `CENTERED_COMPACT` by default. Auto-floating in landscape goes away.
- WHEN a physical keyboard sends letters THE SYSTEM SHALL compose Telex/VNI through the same path as touch, and pass Ctrl, Alt and Meta combinations to the app untouched.
- WHEN the user types `ddag`, `khoog`, `cuxg`, `oog` (any case) and turned on gõ tắt phụ âm cuối or uses these abbreviations THE SYSTEM SHALL give `đag`, `khôg`, `cũg`, `ôg`; `google`, `book`, `zoom`, `windows`, `keyboard` stay unchanged. Failing test first; the existing engine tests must stay green.
- WHEN a menu opens from a long press inside the keyboard THE SYSTEM SHALL keep the keyboard open: replace every `DropdownMenu` there with `ImeOverlayMenu`.
- WHEN the system is on silent, has touch vibration off, animations off or battery saver on THE SYSTEM SHALL follow it.
- The clipboard chip hugs its text, max 220 dp. On the number pad `, 0 .` and space line up with the columns above.

**Text.** If `docs/strings/acc1.json` exists and P01 did not apply it, apply it now. Then check new text against copy.md.

## Done when
- [ ] `scripts/check.sh` passes, with new tests for landscape geometry (640x360, 850x390, 915x412 with a 40 dp cutout), hardware keys and the abbreviations
- [ ] `grep -rn "DropdownMenu" app/src/main/java/com/example/ui` finds nothing used inside the keyboard; no `!!` in `ui/` and `ime/`
- [ ] A test scans interface strings for the banned words in copy.md and finds none
- [ ] One contact sheet of all panels in light and dark plus landscape, then one `critic` pass that reports only spec gaps, missing edge cases, lost data or crashes, each with proof; fix them
- [ ] README.md rewritten under 80 lines, matching what the app does now

## Not now
- new features. Put ideas in the report

## Log
