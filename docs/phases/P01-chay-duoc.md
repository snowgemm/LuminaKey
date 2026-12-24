Status: CLAIMED 2026-12-24T06:55Z
Needs: none
Touches: app/**, gradle/**, docs/strings/**
Model: Sonnet 5.6 · medium — cắt bỏ, sửa build và luật gõ nhỏ, test chứng minh được
Chain: no
Deploy: no
Read: AGENTS.md, docs/spec/product.md

# P01 · App build được, mở là vào thẳng

## Goal
The code builds on this machine, the app opens straight into its tabs without a Google account, the features listed as removed are gone, and typing gains a few small things people complain about in other keyboards. Leave the look alone: P02 replaces it.

## Fixed
- This tree has never been compiled. AI Studio stopped halfway; the manager removed the broken seasonal layer, added `LandscapeLayoutMode`, split big files and replaced the 24 fonts (each missed 101 Vietnamese letters) with 8 complete ones. Expect a few leftover compile errors.
- `MainActivity` calls `Firebase.auth` at start and there is no `google-services.json`: check `FirebaseApp.getApps()` first and treat "no Firebase" as "signed out". The view model must also work signed out, on local storage only.
- Settings made while signed out survive signing in later.
- For removed enums keep a tolerant `fromRaw`; publishing a community theme still sends every field `firestore.rules` requires.
- The new interface text is already applied (uncommitted, about 29 files). Commit it first as its own commit. Update tests that expected old labels; do not open `docs/strings/`.

**Typing.** Already in the code, so only check that they still work: cursor by sliding on Space, swipe left on Xóa, domain tray on long-press `.`, case cycling with Shift, inline autofill, sensitive-clipboard skip, backup file. New or broken, each with a failing test first:
- WHEN a physical keyboard sends letters THE SYSTEM SHALL compose Telex/VNI through the same path as touch, and pass Ctrl, Alt and Meta combinations to the app untouched.
- WHEN the user types `ddag`, `khoog`, `cuxg`, `oog` (any case) and turned on gõ tắt phụ âm cuối or uses these abbreviations THE SYSTEM SHALL give `đag`, `khôg`, `cũg`, `ôg`; `google`, `book`, `zoom`, `windows`, `keyboard` stay unchanged. Failing test first; the existing engine tests must stay green.
- WHEN the user deletes by swipe or selection THE SYSTEM SHALL offer one chip that restores the whole deleted text, line breaks included. Today it keeps 64 characters (`take(64)`). Never in password fields.
- WHEN Telex changed the letters of the current word (`max` to `mã`, `test` to `tét`) THE SYSTEM SHALL show the raw keys as the last suggestion; tapping it restores them and remembers that word on this phone as an exception, until it is removed in "từ đã học". No accents-off rule for capitals: `DDUWOWNGF` must still give `ĐƯỜNG`.
- WHEN the current word is an amount (`150k`, `2tr5`, `150000` before `đ` or `vnd`) THE SYSTEM SHALL suggest `150.000đ`, `2.500.000đ`; insert on tap only. Phone numbers, OTPs and account numbers get no such chip.
- WHEN a trigger from "Gõ tắt" is followed by Space THE SYSTEM SHALL expand it even with tự sửa lỗi off, multi-line text included; Xóa right after brings the trigger back.
- Microphone and camera permission are asked only when the user taps that tool.

## Done when
- [ ] `scripts/check.sh` passes; tests of removed features are deleted, the other old tests still pass
- [ ] A Robolectric test starts `MainActivity` without Firebase and finds the tab bar, not the sign-in screen
- [ ] New `ShotTest` (Robolectric `@GraphicsMode(NATIVE)`, `captureToImage`, no new dependency) writes PNGs to `app/build/shots/` for the keyboard in light, dark and landscape 780x360 and for each app tab at 360x780; excluded from `check.sh`
- [ ] `grep -riE "morse|asl_|rainbow|neon_rim|LUMINOUS" app/src/main/java` finds nothing except stored-key compatibility
- [ ] APK installed on the connected device or emulator, or the report says none was connected

## Not now
- colours, layout, renaming screens, new features, splitting more files

## Log
