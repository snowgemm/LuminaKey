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

## Google AI Studio Build Mode

Google's current Android Build Mode documentation limits Android projects to a single-activity, single-module Kotlin/Jetpack Compose application and explicitly does not support the Android NDK or native code. LuminaKey already uses one Gradle app module and one launcher activity.

The source-only project deliberately does not commit generated Rust shared libraries or run Cargo/NDK from Gradle. When those libraries are absent, RustCore catches the native-library load failure and the existing Kotlin normalization remains active. This is the compatibility path for environments that build only Kotlin/Compose, including AI Studio's documented Android Build Mode.

The separate GitHub Actions pipeline is responsible for compiling Rust and packaging its JNI libraries into APKs built outside AI Studio. The Kotlin-only Gradle build is checked independently in CI. AI Studio's own cloud emulator has not been used as a verification environment for this repository, so platform-level runtime compatibility is not claimed.

Reference: [Google AI Studio — Build Android apps](https://aistudio.google.com/docs/aistudio-android).

## Verification

- Rust unit tests cover ASCII, French/Spanish diacritics, German umlauts and sharp-s, ligature expansions, empty strings and unmapped Unicode.
- Kotlin JVM tests cover API-version gating, short-key behavior, UTF-16 surrogate validation, and all existing Kotlin fallback language mappings.
- Android instrumented tests prove the packaged native library loads on an x86_64 emulator and that the JNI output matches the Kotlin normalization contract.
- CI checks that all four ABI libraries are present in the produced APK.
