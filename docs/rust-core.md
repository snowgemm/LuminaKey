# Optional Rust Core

LuminaKey remains an Android application written in Kotlin and Jetpack Compose. The input method service, lifecycle, UI, Firebase integration and Telex/VNI engine remain Kotlin-owned.

## Scope

The first native function mirrors the existing French/German/Spanish lookup-key normalization. Kotlin calls it only while building the language lexicon index, and only for keys of at least 32 UTF-16 code units. The live `predictWord()` path, ordinary search prefixes, IME handling and all Telex/VNI key processing stay entirely in Kotlin; JNI is never called for a keystroke.

This is an isolation and portability step, not a performance claim. JNI transitions and string conversion have a cost; any broader native migration requires device benchmarks and behavior-parity tests first.

## Runtime fallback

| Situation | Behavior |
| --- | --- |
| Native library is absent | Existing Kotlin normalization runs |
| Device ABI has no bundled library | Existing Kotlin normalization runs |
| Native API version differs | Existing Kotlin normalization runs |
| JNI linkage or runtime call fails | Existing Kotlin normalization runs |
| Input is short or contains an unpaired UTF-16 surrogate | Native path is skipped |
| Native returns null | Existing Kotlin normalization runs |

The JNI entry points do not log or transmit text. Rust input is only the explicit string passed by the local dictionary lookup.

## Android ABI build

CI cross-compiles the Rust `cdylib` for `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` with Android API 24 as the minimum native platform. The generated libraries are placed in `app/src/main/jniLibs/<abi>/` and packaged by the Android Gradle Plugin.

The pinned NDK version is 28.2.13676358. A source-only Gradle build that has not run the Rust build action does not require Cargo or a native library; Kotlin fallback remains available.

## Verification

- Rust unit tests cover ASCII, French/Spanish diacritics, German umlauts and sharp-s, ligature expansions, empty strings and unmapped Unicode.
- Kotlin JVM tests cover API-version gating, short-key behavior, UTF-16 surrogate validation, and all existing Kotlin fallback language mappings.
- Android instrumented tests prove the packaged native library loads on an x86_64 emulator and that the JNI output matches the Kotlin normalization contract.
- CI checks that all four ABI libraries are present in the produced APK.
