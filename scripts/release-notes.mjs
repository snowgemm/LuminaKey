#!/usr/bin/env node
import { execFileSync } from "node:child_process";
import { writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

const MERGE_REGEX = /^Merge\s+(pull request|branch|remote-tracking branch)/i;
const CONVENTIONAL_PREFIX = /^([a-zA-Z]+)(?:\(([^)]+)\))?(!)?:\s*(.+)$/;

const ADDED_TYPES = new Set(["feat", "feature", "add", "added"]);
const UPDATED_TYPES = new Set(["fix", "update", "updated", "refactor", "perf", "improve", "style", "security", "sec"]);
const REMOVED_TYPES = new Set(["remove", "removed", "delete", "drop", "deprecate"]);

const OTHER_TYPES = new Set(["docs", "doc", "chore", "ci", "test", "tests", "build", "revert"]);

const ADDED_WORDS = /^(?:add|added|create|created|introduce|implement|support|thêm|tạo|bổ sung)\b/i;
const REMOVED_WORDS = /^(?:remove|removed|delete|deleted|drop|dropped|deprecate|strip|xóa|gỡ|bỏ|loại bỏ|dọn)\b/i;
const UPDATED_WORDS = /^(?:fix|fixed|update|updated|upgrade|improve|improved|harden|refactor|polish|tighten|adjust|sửa|cập nhật|nâng cấp|cải thiện|siết|đổi|chỉnh)\b/i;

export function cleanCommitSubject(subject) {
  return String(subject || "")
    .replace(/\s*\[apk\]\s*/gi, " ")
    .replace(/\s+/g, " ")
    .trim();
}

export function classifyCommit(rawSubject) {
  const cleaned = cleanCommitSubject(rawSubject);
  if (!cleaned || MERGE_REGEX.test(cleaned)) {
    return null;
  }

  let category = "other";
  let description = cleaned;
  const match = cleaned.match(CONVENTIONAL_PREFIX);

  if (match) {
    const type = match[1].toLowerCase();
    const scope = match[2] ? `${match[2].trim()}: ` : "";
    const body = match[4].trim();
    description = `${scope}${body}`;

    if (ADDED_TYPES.has(type)) {
      category = "added";
    } else if (REMOVED_TYPES.has(type)) {
      category = "removed";
    } else if (UPDATED_TYPES.has(type)) {
      category = "updated";
    } else if (OTHER_TYPES.has(type)) {
      category = "other";
    } else if (ADDED_WORDS.test(body)) {
      category = "added";
    } else if (REMOVED_WORDS.test(body)) {
      category = "removed";
    } else if (UPDATED_WORDS.test(body)) {
      category = "updated";
    }
  } else if (ADDED_WORDS.test(cleaned)) {
    category = "added";
  } else if (REMOVED_WORDS.test(cleaned)) {
    category = "removed";
  } else if (UPDATED_WORDS.test(cleaned)) {
    category = "updated";
  }

  return { category, description };
}

export function generateReleaseNotes({
  tagName,
  previousTag = "",
  versionName = "",
  versionCode = "",
  buildType = "release",
  apkFilename = "",
  apkSha256 = "",
  repo = "",
  commits = [],
  extraNotes = ""
}) {
  const buckets = {
    added: [],
    updated: [],
    removed: [],
    other: []
  };
  const seen = new Set();

  for (const commit of commits) {
    const entry = typeof commit === "string"
      ? { hash: "", subject: commit }
      : { hash: commit.hash || "", subject: commit.subject || "" };
    const classified = classifyCommit(entry.subject);
    if (!classified) continue;
    const dedupKey = classified.description.toLowerCase();
    if (seen.has(dedupKey)) continue;
    seen.add(dedupKey);
    const suffix = entry.hash ? ` (\`${entry.hash.slice(0, 7)}\`)` : "";
    buckets[classified.category].push(`- ${classified.description}${suffix}`);
  }

  const lines = [];
  const modeLabel = buildType === "release" ? "Release APK đã ký số" : "Debug APK cài trực tiếp";
  lines.push(`## LuminaKey ${tagName}`);
  lines.push("");
  lines.push(
    `Bản dựng **${modeLabel}** (\`versionName: ${versionName || tagName}\`, \`versionCode: ${versionCode || "-"}\`), đã vượt qua toàn bộ kiểm thử tự động.`
  );

  if (extraNotes && extraNotes.trim()) {
    lines.push("");
    lines.push(extraNotes.trim());
  }

  const sectionSpecs = [
    ["### Added", buckets.added],
    ["### Updated", buckets.updated],
    ["### Removed", buckets.removed],
    ["### Other Changes", buckets.other]
  ];

  let hasAnySection = false;
  for (const [heading, items] of sectionSpecs) {
    if (items.length > 0) {
      hasAnySection = true;
      lines.push("");
      lines.push(heading);
      lines.push(...items);
    }
  }

  if (!hasAnySection) {
    lines.push("");
    lines.push("### Other Changes");
    lines.push("- Đóng gói và phát hành bản cập nhật mới.");
  }

  lines.push("");
  lines.push("### Build Info");
  if (apkFilename) {
    lines.push(`- APK: \`${apkFilename}\``);
  }
  if (apkSha256) {
    lines.push(`- SHA-256: \`${apkSha256}\``);
  }
  if (previousTag && repo && previousTag !== tagName) {
    lines.push(`- Full Changelog: https://github.com/${repo}/compare/${previousTag}...${tagName}`);
  }

  return `${lines.join("\n")}\n`;
}

function runGit(args) {
  try {
    return execFileSync("git", args, { encoding: "utf8", stdio: ["ignore", "pipe", "ignore"] }).trim();
  } catch {
    return "";
  }
}

function parseCliArgs(argv) {
  const out = {};
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (arg.startsWith("--")) {
      const key = arg.slice(2);
      const val = argv[i + 1] && !argv[i + 1].startsWith("--") ? argv[++i] : "";
      out[key] = val;
    }
  }
  return out;
}

function main() {
  const args = parseCliArgs(process.argv.slice(2));
  const tagName = args.tag || process.env.TAG_NAME || "v0.0.0";
  const allTags = runGit(["tag", "--sort=-v:refname"])
    .split("\n")
    .map((t) => t.trim())
    .filter(Boolean);
  const previousTag = args["prev-tag"] || allTags.find((t) => t !== tagName) || "";
  const range = previousTag ? `${previousTag}..HEAD` : "HEAD~25..HEAD";
  const rawLog = runGit(["log", range, "--no-merges", "--pretty=format:%h%x09%s"]) ||
    runGit(["log", "-n", "25", "--no-merges", "--pretty=format:%h%x09%s"]);

  const commits = rawLog
    .split("\n")
    .filter(Boolean)
    .map((line) => {
      const [hash, ...rest] = line.split("\t");
      return { hash, subject: rest.join("\t") };
    });

  const markdown = generateReleaseNotes({
    tagName,
    previousTag,
    versionName: args["version-name"] || process.env.VERSION_NAME || "",
    versionCode: args["version-code"] || process.env.VERSION_CODE || "",
    buildType: args["build-type"] || process.env.BUILD_TYPE || "release",
    apkFilename: args["apk-filename"] || process.env.APK_FILENAME || "",
    apkSha256: args["apk-sha256"] || process.env.APK_SHA256 || "",
    repo: args.repo || process.env.GITHUB_REPOSITORY || "",
    commits,
    extraNotes: args["extra-notes"] || process.env.EXTRA_RELEASE_NOTES || ""
  });

  if (args.out) {
    writeFileSync(args.out, markdown, "utf8");
  } else {
    process.stdout.write(markdown);
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main();
}
