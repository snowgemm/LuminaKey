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
</p>

<p>
  <img src="https://img.shields.io/badge/Android-7.0%20%E2%80%93%2016%20(API%2024%2B)-19211F?style=flat-square&logo=android&logoColor=FFC27A" alt="Android 7.0 to 16" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-19211F?style=flat-square&logo=kotlin&logoColor=FFC27A" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/Vietnamese%20Engine-681%2F681%20Verified-19211F?style=flat-square&color=19211F&labelColor=0C1312" alt="681/681 Dictionary Words Verified" />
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
      <h3>Verified Vietnamese Input Engine</h3>
      <p>Supports <strong>Telex</strong> and <strong>VNI</strong>, with both modern (<code>hoà</code>, <code>thuỷ</code>, <code>uý</code>) and classic (<code>hòa</code>, <code>thủy</code>, <code>úy</code>) tone placement. Preserves English words in bilingual typing (<code>win</code>, <code>music</code>, <code>cursor</code>, <code>warm</code>), edits accents on committed words, and supports shorthand typing.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Photo-First Theme Customization</h3>
      <p>10 curated real photographs or your own wallpaper, paired with <strong>120 palettes</strong>, <strong>8 key shapes × 6 fill styles</strong>, <strong>32 fonts</strong> (plus custom font files), corner radius, opacity, borders, and custom key sounds. Export and import full looks as a single <code>.zip</code>.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Clipboard, OTP &amp; Fast Typing</h3>
      <p>Staggered auto-sizing clipboard for text and recent screenshots, pinned items, and instant <strong>OTP</strong> &amp; phone number extraction. Includes text shortcuts, glide typing, next-word predictions, and configurable autocorrect.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Comfortable in Every Posture</h3>
      <p>One-handed mode, floating keyboard, split mode, and <strong>centered compact landscape</strong> with a tightly hugging key bed. Shields the keyboard area from accidental system Back swipes, supports 2D spacebar cursor control, and swipe-to-delete whole words.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Built-In Keyboard Tools</h3>
      <p>Emoji, stickers, GIFs, numpad, programmer row, Vietnamese handwriting, camera text scan, voice input, and a dedicated text-editing panel with Undo/Redo — all without leaving your active app.</p>
    </td>
    <td width="50%" valign="top">
      <h3>Optional AI Translate &amp; Rewrite</h3>
      <p>Bring your own OpenRouter key stored locally on device for instant translation and rewriting. Turning the toggle off or enabling <strong>Offline Mode</strong> guarantees zero text leaves the device.</p>
    </td>
  </tr>
</table>

---

## Typing Engine Verification

`VietnameseInputEngine` is continuously verified in CI against the complete dictionary and nearly 90 complex Vietnamese edge-case syllables:

| Verification Suite | Result | Details |
| :--- | :---: | :--- |
| Vietnamese dictionary (Telex tone-last & inline) | **681 / 681** | Passes lowercase, Title Case, ALL CAPS, and mid-word Backspace |
| Vietnamese dictionary (VNI tone-last & inline) | **681 / 681** | Accurately handles `ươ`, `uơ`, `uă`, `oă`, `ưa`, `ưu` at every key position |
| Complex triphthongs & edge syllables | **100%** | `ngoèo`, `ngoẹo`, `ngoáo`, `khoèo`, `giường`, `giếng`, `khuỷu`, `rượu`, `hươu`, `quốc`, `quyết` |
| Bilingual English auto-restore (VI–EN) | **459 vocab + extended** | Cleanly restores `cursor`, `sure`, `win`, `wing`, `music`, `warm`, `suit`, `fruit`, `coin`, `point` |
| Telex repeat-key undo & quick accent bar | **Verified** | `aaa → aa`, `ddd → dd`, `ww → w`, `tww → tw`, `uww → uw`, re-tapping tone toggles off cleanly |

---

## Privacy Guarantees

Every promise below is directly enforced in application code:

| Area | Actual LuminaKey Behavior |
| :--- | :--- |
| **Password fields** | Never learns words, never saves to clipboard, never displays suggestions |
| **Incognito & Offline Mode** | Auto-enables incognito in private browser tabs; Offline Mode blocks all network calls for translate/rewrite |
| **Outbound text** | Text leaves the device only when you explicitly press **Translate**, **Rewrite**, **Text Scan**, or system voice input |
| **Account** | Full keyboard works with zero sign-in; Google Sign-In is strictly optional for settings sync and community themes |
| **Personal AI key** | OpenRouter API keys remain local to your phone and are never included in backups or sent to any intermediate server |

---

## Install in 3 Steps

Requires **Android 7.0 (API 24) or higher** — verified through **Android 16**.

1. **Download the latest APK** from [GitHub Releases](https://github.com/snowgemm/LuminaKey/releases/latest) or the [LuminaKey Website](https://snowgemm.github.io/LuminaKey/) and install it.
2. **Open LuminaKey**, tap **Enable LuminaKey**, and toggle it on in Android keyboard settings.
3. **Return to the app**, tap **Select LuminaKey**, and start typing immediately.

> [!NOTE]
> Android displays a standard system warning whenever you enable any third-party keyboard stating it may collect typed text. This prompt is shown by Android for every custom IME.

### Updates & Optional AI Key

- **In-App Updates**: Checks GitHub Releases (`snowgemm/LuminaKey`, configurable under **Version**) and downloads the APK straight to your Downloads folder.
- **AI Translate & Rewrite**: Paste a key from [openrouter.ai/keys](https://openrouter.ai/keys) under **Settings → Translate & Rewrite → More options**.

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
<summary><strong>GitHub Actions (Release APK &amp; GitHub Pages)</strong></summary>

Two workflows automate releases and web publishing inside `.github/workflows/`:

1. **`build-release-apk.yml`**: Computes version numbers (`v*` tags, manual `release_tag`, or auto-increment on main), runs all unit tests, signs the APK, and publishes a GitHub Release.
2. **`deploy-pages.yml`**: Automatically deploys the static showcase website from `site/` to GitHub Pages whenever `site/` changes on the default branch.

| Secret | Required For | Value |
| :--- | :--- | :--- |
| `KEYSTORE_BASE64` | Signed Release APK | Single-line Base64-encoded `.jks` keystore |
| `STORE_PASSWORD`, `KEY_PASSWORD` | Signed Release APK | Keystore and key passwords |
| `KEY_ALIAS` | Alias other than `upload` | Keystore entry alias |
| `GOOGLE_SERVICES_JSON_BASE64` | Sign-In & Sync | Base64-encoded `app/google-services.json` |

Without signing secrets, the workflow gracefully falls back to an installable Debug APK. For Release builds with Google Sign-In, register the **SHA-1** and **SHA-256** printed in the run Summary inside Firebase Console.

> [!CAUTION]
> Never commit keystores, real `google-services.json`, or `.env` files to a public repository.

</details>

---

<div align="center">
  <sub>Built with Kotlin &amp; Jetpack Compose for everyday Vietnamese typing · <a href="https://snowgemm.github.io/LuminaKey/">Website</a> · <a href="https://github.com/snowgemm/LuminaKey/releases">Releases</a> · <a href="https://github.com/snowgemm/LuminaKey/issues">Issues</a></sub>
</div>
