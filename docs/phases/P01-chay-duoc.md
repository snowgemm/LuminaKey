Status: TODO
Needs: none
Touches: app/**, gradle/**, docs/strings/**
Model: Sonnet 5.6 · medium — cắt bỏ và sửa lỗi build, có test chứng minh
Chain: no
Deploy: no
Read: AGENTS.md, docs/spec/product.md

# P01 · App build được, mở là vào thẳng

## Goal
The code builds on this machine, the app opens straight into its tabs without a Google account, and the features listed as removed are gone. Leave the look alone: P02 replaces it.

## Fixed
- This tree has never been compiled. AI Studio stopped halfway; the manager removed the broken seasonal layer, added `LandscapeLayoutMode`, split big files and replaced the 24 fonts (each missed 101 Vietnamese letters) with 8 complete ones. Expect a few leftover compile errors.
- `MainActivity` calls `Firebase.auth` at start and there is no `google-services.json`: check `FirebaseApp.getApps()` first and treat "no Firebase" as "signed out". The view model must also work signed out, on local storage only.
- Settings made while signed out survive signing in later.
- For removed enums keep a tolerant `fromRaw`; publishing a community theme still sends every field `firestore.rules` requires.
- If `docs/strings/acc1.json` exists run `python3 tools/strings.py apply docs/strings/acc1.json` first, before editing code. Do not open the file. Missing file: skip, P03 does it.

## Done when
- [ ] `scripts/check.sh` passes; tests of removed features are deleted, the other old tests still pass
- [ ] A Robolectric test starts `MainActivity` without Firebase and finds the tab bar, not the sign-in screen
- [ ] New `ShotTest` (Robolectric `@GraphicsMode(NATIVE)`, `captureToImage`, no new dependency) writes PNGs to `app/build/shots/` for the keyboard in light, dark and landscape 780x360 and for each app tab at 360x780; excluded from `check.sh`
- [ ] `grep -riE "morse|asl_|rainbow|neon_rim|LUMINOUS" app/src/main/java` finds nothing except stored-key compatibility
- [ ] APK installed on the connected device or emulator, or the report says none was connected

## Not now
- colours, layout, renaming screens, new features, splitting more files

## Log
