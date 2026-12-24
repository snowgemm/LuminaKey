---
name: verify
description: Checks a change by really running this project the way a person uses it. Run before committing code and before marking a phase DONE.
---
1. `scripts/check.sh` (returns at once if this exact code already passed).
2. Go through the part that changed as a user would, once: start the app in the background, drive it with a short script, include one thing that should fail or be refused.
3. Show evidence as text (assertion output, `tools/imgdiff.py`). Only for a new look: one contact sheet.
Commands for this repo:
- Fast unit loop: `tools/q.sh ./gradlew -q :app:testDebugUnitTest --tests "com.example.VietnameseInputEngineTest"`
- Screens without a phone: `ShotTest` (added in P01) writes PNGs to `app/build/shots/`; tile them with `tools/contact_sheet.py` and open only the sheet.
- Phone or LDPlayer: `adb devices` (LDPlayer: `adb connect 127.0.0.1:5555`), `./gradlew -q :app:installDebug`, then `adb shell ime enable com.aistudio.luminakey.vnkqpx/com.example.ime.LuminaInputMethodService` and `adb shell ime set <same>`. No device: say so in the report, do not guess.
