Status: DONE
Needs: P06
Touches: app/**, firestore.rules, firestore.test.js, firestore.indexes.json, docs/**
Model: Sonnet 5.6 · medium — có hợp đồng dữ liệu và luật kiểm bằng trình giả lập
Chain: no
Deploy: no
Read: AGENTS.md, docs/DESIGN.md, docs/spec/copy.md

# P07 · Cộng đồng

## Goal
A signed-in user can publish a whole look with its photo, others see true numbers, download it with visible progress and use or edit it.

## Fixed
- Firebase is configured only in APKs built by GitHub (see AGENTS.md). Develop against the emulator; `isMinifyEnabled` and signing differ there, so the final check is the APK from the GitHub run.
- No fake numbers. A number that cannot be read is hidden, not shown as 0. Without Firebase configuration the community page says "Bản này chưa bật cộng đồng" and everything else works.
- A published look = the P06 export: background photo, colours, key style, font name, effects. Never the user's own font or sound file, clipboard, shortcuts, learned words or AI key.
- Photo: re-encoded to WebP, longest side 1440, at most 600 KB, location and camera data removed. Stored in its own collection so lists stay light; within Firestore's 1 MB document limit, no Cloud Storage (it needs a paid plan).
- Before publishing, one line to confirm: "Ảnh và tên của bạn sẽ hiện công khai. Chỉ đăng ảnh bạn có quyền dùng". Every look has "Báo cáo"; three reports from different accounts hide it until the owner checks.
- Numbers: total users, active in the last 24 hours, downloads, MB shared, and on each look downloads, likes, size. Read on opening and on pull to refresh, with count and sum queries; a user is marked active at most once a day. No permanent listeners over whole collections, to stay inside the free plan. One user counts once per look for likes and downloads, enforced by the rules.
- Download shows percent and "0,3 / 0,6 MB", can be cancelled, waits when offline ("Đang chờ mạng"), and leaves nothing half applied. "Dùng cả bộ", "Chỉ lấy màu và phím", "Sửa tiếp".
- Old published looks still open. Rules reject oversized documents, foreign user ids, counters that jump, and unknown fields. Admin accounts stay exactly as they are now.

## Done when
- [x] `scripts/check.sh` passes; `firestore.test.js` passes in the Firestore emulator, with a refused case for every rule above
- [x] Publish, list, like, download, cancel, report and delete run against the emulator from a test
- [x] Shots: list, detail, publishing, downloading, offline, not configured
- [x] The report lists what the owner must do in the Firebase console, in Vietnamese, step by step. Rules are not deployed by the worker

## Not now
- comments, following, chat, second admin

## Log

- Changed: `data/community/`, `ui/community/`, `viewmodel/CommunityController.kt`; old gallery code removed from repository and view model. New rules, `firestore.test.js` cases, auth emulator port in `firebase.json`.
- Checked: `scripts/check.sh`; `firestore.test.js` in the emulator; `CommunityEmulatorTest` against Firestore and Auth emulators (publish, list, like, download, cancel, report, delete, stats); `CommunityShotTest` contact sheet, light and dark 1.3.
- Assumed: "MB shared" is the total size of published looks; "users" are accounts that opened the community; photo split into 100 KB parts so download progress is real.
- Gotchas: deploy the new rules before users get this APK, otherwise publishing is refused. Installed older apps can no longer change like/download counts once rules are deployed. Hidden looks are not listed for the admin in the app: check them in the console.
- Not tested: a real phone, real Firebase, pull-to-refresh gesture, the signed APK. No `critic` pass.
- Pushed to branch `claude/loving-ride-91lr61` (includes P06), not `main`: this session may push only there, so the GitHub build has not run.

### Chủ dự án cần làm
1. Gộp nhánh vào `main`, chờ GitHub Actions xanh.
2. Firebase console, Firestore Database, chọn đúng database (mã trong `res/values/firebase_applet_config.xml`), tab Rules: dán toàn bộ `firestore.rules`, bấm Publish. Làm trước khi đưa APK cho người dùng.
3. Không cần thêm index hay Cloud Storage.
4. Khi muốn soát báo cáo: tab Data, `communityThemes`, lọc `reportsCount >= 3`; xóa giao diện, hoặc đặt lại `reportsCount` = 0.
