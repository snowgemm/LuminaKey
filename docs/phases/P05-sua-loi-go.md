Status: DONE
Needs: P04
Touches: app/**, .github/workflows/**, docs/**
Model: Opus 5.6 · low — lỗi mất chữ và mất dữ liệu, chạm nhiều phần nhưng đã chỉ rõ chỗ hỏng
Chain: no
Deploy: no
Read: AGENTS.md, docs/DESIGN.md (Keyboard)

# P05 · Gõ không mất chữ, không mất dữ liệu

## Goal
Fast typing never loses or doubles a letter, the keyboard opens at once, a physical keyboard never locks the user out, and settings made offline survive sign-in. The manager checked each item below in the code; causes are real unless marked "check".

## Fixed
**Typing** (`ime/LuminaInputMethodService.kt`, `engine/ImeInputCore.kt`)
1. `applyAtomicDelta` returns false when the text before the cursor does not match, and all six callers ignore it, so the key vanishes while `composingWord` moves on. WHEN the check fails THE SYSTEM SHALL insert the typed character as plain text, then rebuild the composing state from the real text before the cursor. Keep the check: it runs only when Telex must delete, and it prevents corrupting other text. A null answer counts as "unknown", not as a mismatch.
2. Stale-echo window in `CursorSyncGuard`: 140 ms to 240 ms. A tap elsewhere, a selection and a Send that clears the box still reset at once.
3. Bounce filter in one place for all keys: the same key going down again within 40 ms of its last down is ignored. A real double press at 60 ms passes (`aa`, `ee`, `dd`, `oo` are Telex). Auto-repeat and different keys are untouched.
4. Read ringer mode, touch vibration and touch sound settings once and refresh through observers, unregistered in `onDestroy`; none of them per key. Key sound also obeys `SOUND_EFFECTS_ENABLED`.
5. `prefsChangeListener` reloads all 15 stores on any key, on the main thread, after every learned word. Reload only what the changed key needs, parse off the main thread, ignore the service's own writes. `onStartInput` and `onStartInputView` do not load twice. A settings change made in the app still shows in the keyboard within 300 ms.
6. `onFinishInputView` empties the photo, font and clipboard image caches, so each opening decodes again. Trim only in `onTrimMemory` (UI_HIDDEN keeps the current photo and font), `onLowMemory` and `onDestroy`.
7. The delayed clipboard check in `onWindowShown` is cancelled when the window hides.

**Physical keyboard**
8. The slim bar has no way back to the on-screen keys: add a button that shows and hides them, remembered until the keyboard is unplugged. Android's own "show on-screen keyboard" setting is already respected by the base class; do not override it away.
9. With the translate bar or the AI prompt open, physical keys type into that field. Other panels: a letter closes the panel and types.

**Data**
10. `uploadOfflineEdits` calls `set` with a new `createdAt` on documents that may exist, which `firestore.rules` refuses, runs twice in parallel, and clears `hasOfflineEdits` before anything succeeded. Single flight; create if missing, else update only the allowed fields; clear the flag after success; keep the edits on failure. Put the decision in a pure function with tests. Do not change the rules.
11. `openRouterApiKey` holds both the user's key and the shared one (`LuminaViewModel` near line 441 overwrites it). Separate them: own key wins, shared key is the fallback, own key saved on "Lưu" or leaving the field and never uploaded. An existing stored value counts as the user's own unless it equals the shared one.

**Layout** (`ui/LuminaKeyboard.kt`, `ui/PopupTray.kt`)
12. Bottom row weights add up to 10.3. Every combination of comma, period and globe key adds up to 10.0 with `123` and Enter at 1.5, so their edges line up with Shift and Xóa.
13. `keyBoundsMap` is cleared when layout, language, orientation or width changes. `rows.row1.indexOf(raw)` becomes the loop index.
14. The popup of the top row must be fully visible: clamp it inside the window, or add touch-transparent space above.
15. Transparent navigation bar for the keyboard window, no forced contrast, icon colour from the brightness of the photo's bottom strip.
16. Landscape and split screen measure the space really available, not `LocalConfiguration`. The number row follows the user's switch when the window is at least 480 dp high; on phones held sideways it stays hidden so chat and games keep room.
17. Buttons in `TopStrip`, `ToolsPanel` and `ResizeBar` get a 48 dp touch area without growing visually, as long as neighbours do not overlap.

**App**
18. Pager: a live keyboard only on the settled page; neighbours show the photo with a cached picture or simple drawing of the keys.
19. Update download: paused state reads "Đang chờ mạng", with progress as "12,4 / 36,4 MB".
20. Version becomes 2.0.0 with a version code above anything the GitHub workflow has produced, and the workflow numbers releases 2.0.x. The app must not offer 1.1.14 as newer.
21. Remove unused imports and the last `DropdownMenu` import.

Check: after deleting back into a word, does the "trả về max" suggestion still make sense? `processBackspace` replaces the raw keys with the visible text. Right behaviour: keep the longest prefix of the raw keys that still produces the visible text, else the visible text. Simply dropping the last raw key is wrong (`max` shows `mã`; one Xóa leaves `m`, not `ma`).

## Done when
- [x] `scripts/check.sh` passes; items 1, 2, 3, 5, 9, 10, 11, 12, 13, 16, 20 and the check each have a test that failed before the fix
- [x] A test types 300 mixed Telex words with keys 30 ms apart into a fake `InputConnection` that answers late, returns null, or lags one edit behind: final text is exact
- [x] A test proves no settings, audio or disk call happens on the main thread between key down and commit
- [x] Shots: bottom row in all combinations, top-row popup, slim bar with its button, landscape; one contact sheet
- [x] If `adb devices` shows a device: install, type in a real app, open and close ten times. Otherwise the report says it was not tried

## Not now
- event themes, bigger catalogues, community numbers, second admin account

## Log

- Changed: all 21 items and the check. New: `engine/EditorShadow.kt` (what the keyboard believes stands before the cursor; every edit goes through `TrackedConnection`), `KeyBounceFilter`, `ime/KeyFeedback.kt`, `NavigationBarStyle.kt`, `data/OfflineEdits.kt`, `OwnWritesPreferences.kt`, `ui/KeyboardSpace.kt`, `PhysicalKeyboardBar.kt`, `KeyboardSketch.kt`, `TouchTarget.kt`.
- Found by the 300-word test: a null answer was read as an empty box (capital letters inside words), and an app one edit behind lost every accent.
- Failed before the fix, run on a copy of the old code: 1, 5, 9, 12, the check, 300 words with null and lagging answers. Items 2, 3, 10, 11, 13, 16, 20 test limits or functions the old code did not have, so they were not run there.
- Gotchas: tests drive the real service through `TypingRig` in `FakeEditor.kt`. An IME cannot know the height of the other half in split screen; it uses its measured width and the window height.
- Assumed: a shortcut deleted while signed out is not deleted in the cloud (as before). An own key equal to an older shared key counts as own. Navigation icon colour applies to the docked keyboard only.
- Not tested: no phone attached, so not installed. Vibration, key sound, navigation bar colour, a real physical keyboard, Firestore upload and the paused download were not tried for real. The pager drawing was not looked at in a shot.

Đã làm: sửa đủ 21 lỗi gõ, bàn phím rời, dữ liệu, bố cục và cập nhật; phiên bản lên 2.0.0.
Đã kiểm tra: `scripts/check.sh` qua (121 bài), gõ 300 từ nhanh đúng từng chữ ở bốn kiểu ứng dụng, đã xem ảnh các bố cục.
Chưa thử được: chưa có máy thật nên chưa thử rung, tiếng phím, bàn phím rời thật và đồng bộ thật.
Cậu cần làm: 1. Chép `app/build/outputs/apk/debug/app-debug.apk` vào điện thoại và cài. 2. Gõ nhanh trong Zalo. 3. Mở đóng bàn phím mười lần.
