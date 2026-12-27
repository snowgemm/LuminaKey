---
name: rust-grade-review
description: Strict Rust-inspired static audit and two-stage code review checklist for Kotlin/Android hot paths, memory safety, ART bytecode limits, and Lint hygiene.
---
1. **Zero force-unwraps & exhaustive safety:** No `!!` in `app/src/main/java`; guard `.first()`/`.last()`/indices, handle `CancellationException` rethrow in coroutines, and catch specific exceptions (`NoCredentialException`, `IOException`) instead of swallowing errors blindly.
2. **Resource & memory ownership:** Always close streams/cursors/recyclers with `.use {}`, delete partial files in `catch` after closing streams, compare files by streaming chunks (never `readBytes()` on multi-MB user files), and validate zip entries against blank/duplicate/oversized payloads.
3. **Hot-path performance (Rust style):** Keep per-keystroke paths free of `Regex` compilation, `Normalizer.normalize`, boxed `Map<Char, Pair>`, and redundant allocations. Prefer precomputed flat primitive arrays (`FloatArray`, `IntArray`) and backward index slicing (`FastTextTables`).
4. **Android runtime & Compose guardrails:**
   - Zero Kotlin compiler warnings and zero `:app:lintDebug` errors (`RememberReturnType`, `InlinedApi`, `AutoboxingStateCreation`, `UseOfNonLambdaOffsetOverload`).
   - Keep `@Composable` parameter counts and captured lambda slots well below ART verifier limits (< 50 slots) by grouping state/callbacks into small non-`data` holders.
   - Never use `DropdownMenu`, `Dialog`, or `Popup` inside IME keyboard UI (`ImeOverlayMenu` only).
5. **Two-stage review:** Verify (a) every requirement and edge case has a passing automated test, then (b) run a fresh-eyes diff audit for hidden regressions, privacy leaks, or banned copy.
