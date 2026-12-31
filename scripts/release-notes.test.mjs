import test from "node:test";
import assert from "node:assert/strict";
import { classifyCommit, generateReleaseNotes } from "./release-notes.mjs";

test("classifies English and Vietnamese commits into Added, Updated, Removed, and Other Changes", () => {
  assert.equal(classifyCommit("feat(updater): add Zalith-style update dialog").category, "added");
  assert.equal(classifyCommit("Thêm trang quản trị web cho LuminaKey").category, "added");
  assert.equal(classifyCommit("fix(ime): close CameraX provider on dispose").category, "updated");
  assert.equal(classifyCommit("Sửa lỗi lưu tệp sao lưu trên Android 14").category, "updated");
  assert.equal(classifyCommit("remove: hardcoded admin email from firestore rules").category, "removed");
  assert.equal(classifyCommit("Xóa tệp ảnh tạm sau khi kiểm thử").category, "removed");
  assert.equal(classifyCommit("chore: bump gradle wrapper").category, "other");
  assert.equal(classifyCommit("Merge pull request #12 from snowgemm/fix"), null);
});

test("strips [apk] marker and generates structured 4-section markdown with SHA-256 and changelog link", () => {
  const md = generateReleaseNotes({
    tagName: "v2.1.0",
    previousTag: "v2.0.0",
    versionName: "2.1.0",
    versionCode: "20030",
    buildType: "release",
    apkFilename: "LuminaKey-v2.1.0-release.apk",
    apkSha256: "abcdef1234567890",
    repo: "snowgemm/LuminaKey",
    commits: [
      { hash: "1111111", subject: "feat: add file backup and restore [apk]" },
      { hash: "2222222", subject: "fix: harden firestore admin rules" },
      { hash: "3333333", subject: "remove: unused auth emulator port" },
      { hash: "4444444", subject: "docs: update README guide" },
      { hash: "5555555", subject: "Merge branch 'main' into release" }
    ],
    extraNotes: "Lưu ý: nhớ bấm Publish luật Firestore mới."
  });

  assert.match(md, /### Added\n- add file backup and restore \(`1111111`\)/);
  assert.match(md, /### Updated\n- harden firestore admin rules \(`2222222`\)/);
  assert.match(md, /### Removed\n- unused auth emulator port \(`3333333`\)/);
  assert.match(md, /### Other Changes\n- update README guide \(`4444444`\)/);
  assert.match(md, /SHA-256: `abcdef1234567890`/);
  assert.match(md, /https:\/\/github\.com\/snowgemm\/LuminaKey\/compare\/v2\.0\.0\.\.\.v2\.1\.0/);
  assert.doesNotMatch(md, /\[apk\]/i);
  assert.doesNotMatch(md, /Merge branch/);
  assert.doesNotMatch(md, /Bản dựng.*đã vượt qua toàn bộ kiểm thử tự động/);
});
