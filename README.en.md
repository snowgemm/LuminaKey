<div align="center">

<a href="https://snowgemm.github.io/LuminaKey/">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero-light.jpg">
    <img alt="LuminaKey — Vietnamese Keyboard for Android" src="docs/assets/hero-dark.jpg" width="100%">
  </picture>
</a>

<br />
<br />

# LuminaKey

**A Vietnamese keyboard for Android built with Kotlin and Jetpack Compose.**<br />
Verified Telex and VNI typing, real-photo themes, and zero password tracking.

<br />

[Tiếng Việt](README.md) &nbsp;·&nbsp; **English**

<br />

<p>
  <a href="https://github.com/snowgemm/LuminaKey/releases/latest">
    <img src="https://img.shields.io/github/v/release/snowgemm/LuminaKey?style=for-the-badge&color=FFC27A&labelColor=0C1312&label=Download%20APK" alt="Latest Release" />
  </a>
  <a href="https://snowgemm.github.io/LuminaKey/">
    <img src="https://img.shields.io/badge/Website-snowgemm.github.io%2FLuminaKey-19211F?style=for-the-badge&labelColor=0C1312&color=26302D" alt="LuminaKey Website" />
  </a>
  <a href="https://github.com/snowgemm/LuminaKey/actions/workflows/build-release-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/snowgemm/LuminaKey/build-release-apk.yml?style=for-the-badge&labelColor=0C1312&label=Build" alt="Build Status" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache%202.0-19211F?style=for-the-badge&labelColor=0C1312&color=26302D" alt="Apache 2.0 License" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%20%E2%80%93%2016%20(API%2024%2B)-19211F?style=flat-square&logo=android&logoColor=FFC27A" alt="Android 7.0 to 16" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-19211F?style=flat-square&logo=kotlin&logoColor=FFC27A" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/Vietnamese%20Engine-681%2F681%20Verified-19211F?style=flat-square&color=19211F&labelColor=0C1312" alt="681/681 Dictionary Words Verified" />
  <a href="https://github.com/snowgemm/LuminaKey/actions/workflows/test-firestore-rules.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/snowgemm/LuminaKey/test-firestore-rules.yml?style=flat-square&label=Firestore%20Rules" alt="Firestore Rules CI" />
  </a>
  <img src="https://img.shields.io/badge/Privacy-No%20Sign--In%20Required-19211F?style=flat-square" alt="No Sign-In Required" />
</p>

<p>
  <a href="https://snowgemm.github.io/LuminaKey/">Visit Website</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="https://github.com/snowgemm/LuminaKey/releases/latest">Download Latest APK</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#install-in-3-steps">Install Guide</a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#for-developers">Build from Source</a>
</p>

</div>

---

## Real Interface Preview

Actual screens showing the companion settings app, tools panel, light/dark keyboards, and **10 bundled real-photo themes** across 5 color families (**Forest**, **Gold**, **Blue**, **Rose**, **Obsidian**). Suggestion and number rows dynamically measure background luminance to keep legibility above WCAG contrast targets on every photo.

<div align="center">
  <img src="docs/ref/ui-sheet.png" alt="LuminaKey real screens across all 10 photo themes" width="100%" />
</div>

---

## Highlights

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Verified Vietnamese Engine &amp; Built-In 10-Language Dictionary</h3>
      <p>Supports <strong>Telex</strong> and <strong>VNI</strong>, modern (<code>hoà</code>, <code>thuỷ</code>) and classic (<code>hòa</code>, <code>thủy</code>) tones, and raw English/URL/email passthrough. Ships with <strong>1.1M+ built-in offline words across 10 languages</strong> (~5.8 MB ready immediately with zero extra pack downloads), <strong>350+ context-aware abbreviations</strong>, instant VND math (<code>125k*3= → 375.000đ</code>), and date/time tokens (<code>homnay</code>, <code>baygio</code>).</p>
    </td>
    <td width="50%" valign="top">
      <h3>Photo-First Theme Studio &amp; 1:1 Community Previews</h3>
      <p>10 bundled photographs or your own wallpaper, paired with <strong>120 palettes</strong>, <strong>8 key shapes × 6 fill styles</strong>, <strong>32 fonts</strong> (plus custom font files), corner radius, opacity, borders, and custom key sounds. Community themes render true 1:1 previews with full photo and accent fidelity, plus single-file <code>.zip</code> import/export.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Masonry Clipboard, Durable Shortcuts &amp; Learned-Word Sync</h3>
      <p>Responsive <strong>Masonry</strong> grid for text and recent screenshots with in-keyboard long-press Pin/Edit/Delete actions and one-tap <strong>OTP</strong> paste. Text shortcuts and learned words use atomic local mirrors so they survive every app update, with optional Firebase sync and <code>.json</code> file backup when switching devices.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Every Posture &amp; Complete Exam Safe Mode</h3>
      <p>One-handed mode, <strong>balanced 5-5 split layout</strong>, symmetric cutout-aware landscape, and a <strong>4-corner resizable floating keyboard</strong>. Velocity <strong>Trackpad cursor</strong> with Vietnamese case cycling (<code>Aa</code>), bracket wrap, and long-delete Undo/Redo. Built-in <strong>Exam Safe Mode</strong> auto-detects 15+ Vietnamese &amp; international exam/LMS apps (OLM, Azota, Shub, VioEdu, K12Online, Classroom, Teams…) plus custom package IDs, locking AI/translate/clipboard/voice/suggestions with an elapsed exam timer.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Expanded 5-Tab Expression Hub &amp; Built-In Tools</h3>
      <p>Full <strong>Unicode 16.0 Emoji</strong>, <strong>113,000+ Google Emoji Kitchen</strong> mashups, <strong>500+ Noto animated GIFs</strong>, <strong>1,037 Kaomoji</strong>, <strong>1,712 Symbols</strong>, transparent stickers, Unicode text styling, numpad, programmer row, Vietnamese handwriting, camera text scan, and voice typing with a clear red Stop button.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Optional AI Translate &amp; Rewrite</h3>
      <p>Bring your own OpenRouter key stored locally on your phone to translate, fix phrasing, or rewrite messages with polite, concise, or <strong>Humanize</strong> styles on a zero-jump fixed bar. Turn it off or enable <strong>Offline Mode</strong> and zero text leaves your device.</p>
    </td>
  </tr>
</table>

---

## Typing Engine Verification

`VietnameseInputEngine` is tested in CI against the complete dictionary and nearly 90 complex Vietnamese edge-case syllables:

| Verification Suite | Result | Details |
| :--- | :---: | :--- |
| Vietnamese dictionary (Telex tone-last & inline) | **681 / 681** | Passes lowercase, Title Case, ALL CAPS, and mid-word Backspace |
| Vietnamese dictionary (VNI tone-last & inline) | **681 / 681** | Accurately handles `ươ`, `uơ`, `uă`, `oă`, `ưa`, `ưu` at every key position |
| Complex triphthongs & edge syllables | **100%** | `ngoèo`, `ngoẹo`, `ngoáo`, `khoèo`, `giường`, `giếng`, `khuỷu`, `rượu`, `hươu`, `quốc`, `quyết` |
| English & technical tokens (VI–EN) | **Zero flicker** | No standalone `w → ư` (`www`, `was`, `two`, `win` stay raw); bypasses diacritics inside URLs, emails, paths, and `_` identifiers |
| Telex repeat-key undo & quick accent bar | **Verified** | `aaa → aa`, `ddd → dd`, `uww → uw`, `aww → aw`, re-tapping tone toggles off cleanly |

---

## Privacy Guarantees

Every line below maps directly to code in this repository:

| Area | Actual LuminaKey Behavior |
| :--- | :--- |
| **Password fields** | Never learns words, never saves to clipboard, never shows suggestions |
| **Incognito & Offline Mode** | Auto-enables incognito in private browser tabs; Offline Mode blocks all network calls for translate and rewrite |
| **Outbound text** | Text leaves the device only when you tap **Translate**, **Rewrite**, **Text Scan**, or system voice input |
| **Account & Sync** | Full keyboard works with zero sign-in; Google Sign-In is optional for syncing settings, shortcuts, learned words (with its own toggle), or community themes |
| **AI keys & clipboard** | AI keys and clipboard history (including `clipboard_images/`) stay strictly local in `luminakey_sensitive_local.xml`, excluded from Google Auto Backup and never synced to cloud |
| **Exam Safe Mode** | Detects active exam apps exclusively via Android's standard `EditorInfo.packageName` (zero sensitive permissions, no Accessibility Service or `QUERY_ALL_PACKAGES`) |

---

## Install in 3 Steps

Requires **Android 7.0 (API 24) or higher**, verified through **Android 16**.

1. **Download the latest APK** from [GitHub Releases](https://github.com/snowgemm/LuminaKey/releases/latest) or the [LuminaKey Website](https://snowgemm.github.io/LuminaKey/) and install it.
2. **Open LuminaKey**: The 3-step onboarding flow walks you through needed permissions (Microphone, Camera, Notifications) and a quick typing-habit setup (Telex/VNI, tone style, number row, languages).
3. **Enable and select LuminaKey** as your default keyboard to enter the app and start typing immediately.

> [!NOTE]
> Android displays a standard system warning whenever you enable any third-party keyboard stating it may collect typed text. This prompt is shown by Android for every custom IME.

### Direct Updates, File Backup & Optional AI Key

- **Direct In-App Updater**: Shows a structured Material 3 update dialog when a new GitHub Release is available (`Added`, `Updated`, `Removed`, `Other Changes`), inline download progress, and a **Install Now** button that launches Android's APK installer directly via `FileProvider` (guiding you to allow app installs if needed).
- **File Backup & Restore**: Save and restore typing settings, shortcuts, saved looks, and learned words directly as a local file via Android Storage Access Framework (zero storage permissions required).
- **AI Translate & Rewrite**: Paste a key from [openrouter.ai/keys](https://openrouter.ai/keys) under **Settings → Translate & Rewrite → More options**.
- **Web Admin Dashboard**: Project administrators can open `site/admin.html` (two-layer gate + Firebase Google Sign-In verified against `/admins/{uid}`) to publish app launch notices, manage shared OpenRouter config, toggle remote controls, and moderate community themes.

---

## For Developers

<details>
<summary><strong>Build commands, testing, and codebase map</strong></summary>

```bash
# Run full unit test suite and assemble debug APK
scripts/check.sh

# Run exhaustive Vietnamese typing verification suite
./gradlew :app:testDebugUnitTest --tests "com.example.VietnameseExhaustiveVerificationTest"

# Generate UI screenshot sheets into app/build/shots
./gradlew :app:testDebugUnitTest -Pshots --tests com.example.ShotTest
```

- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
- Architecture map and engineering rules: [`AGENTS.md`](AGENTS.md)
- Design tokens, product scope, and copy rules: [`docs/DESIGN.md`](docs/DESIGN.md), [`docs/spec/product.md`](docs/spec/product.md), [`docs/spec/copy.md`](docs/spec/copy.md)

</details>

<details>
<summary><strong>GitHub Actions (Release APK, Firestore Rules CI &amp; GitHub Pages)</strong></summary>

Three workflows automate builds, rules testing, and web publishing inside `.github/workflows/`:

1. **`build-release-apk.yml`**: Computes version numbers (`v*` tags, manual `release_tag`, or auto-increment on main), runs all unit tests, generates categorized release notes (`Added`, `Updated`, `Removed`, `Other Changes`) with APK SHA-256, signs the APK, and publishes a GitHub Release.
2. **`test-firestore-rules.yml`**: Runs `firestore.test.js` against the Firestore Emulator on pushes and pull requests touching security rules.
3. **`deploy-pages.yml`**: Automatically deploys the static showcase website and admin console from `site/` to GitHub Pages whenever `site/` changes on the default branch.

| Secret | Required For | Value |
| :--- | :--- | :--- |
| `KEYSTORE_BASE64` | Signed Release APK | Single-line Base64-encoded `.jks` keystore |
| `STORE_PASSWORD`, `KEY_PASSWORD` | Signed Release APK | Keystore and key passwords |
| `KEY_ALIAS` | Alias other than `upload` | Keystore entry alias |
| `GOOGLE_SERVICES_JSON_BASE64` | Sign-In & Sync | Base64-encoded `app/google-services.json` |

Without signing secrets, the workflow falls back to an installable Debug APK. For Release builds with Google Sign-In, register the **SHA-1** and **SHA-256** printed in the run Summary inside Firebase Console.

> [!CAUTION]
> Never commit keystores, real `google-services.json`, or `.env` files to a public repository.

</details>

---

## License

Released under the **[Apache License 2.0](LICENSE)**.

<div align="center">
  <sub>Built with Kotlin &amp; Jetpack Compose for everyday Vietnamese typing · <a href="https://snowgemm.github.io/LuminaKey/">Website</a> · <a href="https://github.com/snowgemm/LuminaKey/releases">Releases</a> · <a href="LICENSE">Apache 2.0</a> · <a href="https://github.com/snowgemm/LuminaKey/issues">Issues</a></sub>
</div>
