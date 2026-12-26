---
name: systematic-debugging
description: Root-cause debugging workflow (inspired by obra/superpowers) for IME InputConnection quirks, Telex syllable bugs, cursor math, and Android 7-16 compatibility issues.
---
1. **Reproduce deterministically:** Isolate the failing input sequence (exact keystrokes, UTF-16 surrounding text, pointer deltas, or EditorInfo flags) in a pure Kotlin test before proposing a fix.
2. **Trace the root cause:** Read the full call path end-to-end (e.g., pointer event -> `SpacebarCursorController` -> `LuminaInputMethodService` -> `InputConnection`) instead of patching symptoms at the surface.
3. **Check invariants:** Verify `AGENTS.md` guardrails — never change existing SharedPreferences key names, never break `EveryPreferenceTest` or `InterfaceTextTest`, and keep API 24–36 compatibility intact.
4. **Lock with regression tests:** Keep the minimal reproducing test permanently in `app/src/test/java/com/example/` so the bug can never silently return.
