# LuminaKey optional Rust core design

## Intent

Add a small Rust native component to the existing Android app without replacing the working Kotlin/Jetpack Compose app or destabilizing the input-method service. The immediate native use is limited to long French/German/Spanish dictionary keys during the one-time `buildWordCsr` index construction. The live `predictWord` query path remains Kotlin-only, so JNI is never invoked from a keypress.

## Goals

- Compile the Rust crate for Android ABIs: `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86`.
- Load the native library lazily and reject unknown native API versions.
- Preserve identical lookup normalization when the native library is absent, incompatible, or errors.
- Keep standard Gradle builds valid when no Rust toolchain, NDK, or prebuilt JNI library is present.
- Verify the actual JNI bridge on an Android emulator in CI.

## Non-goals

- Rewrite the IME, Compose UI, app lifecycle, Firebase, or Telex/VNI typing engine in Rust.
- Route per-keystroke typing through JNI.
- Claim a speed improvement before measuring it on real devices.
- Change signing configuration, preference keys, Firestore fields/rules, or user-data/network behavior.

## Approaches

1. **Rewrite the Android app in Rust:** rejected because Android's IME/Compose/lifecycle integration is already Kotlin and would create a large migration surface.
2. **Require native Rust for every Gradle build:** rejected because environments without Cargo/NDK or generated `.so` files would fail to build.
3. **Optional Rust JNI component with Kotlin fallback:** selected. CI builds and packages the native libraries; source-only/IDE builds continue with Kotlin. The native call is limited to long dictionary keys to avoid JNI overhead on normal short prefixes.

## Constraints

- Keep the existing Android app as Kotlin + Jetpack Compose.
- Respect `minSdk = 24`.
- Keep `engine/VietnameseInputEngine.kt` unchanged.
- Preserve current signing configuration and secret handling.
- Do not log or transmit typed text, clipboard contents, or OTPs.
- Native normalization must match the current Kotlin mapping exactly.

## Verification

- Rust unit tests cover ASCII, Vietnamese/European accents, expansions (`ß`, `œ`, `æ`), empty input, and unmapped characters.
- Kotlin unit tests prove fallback and language-gating behavior.
- Android instrumented test proves the packaged JNI library loads, exposes the expected ABI version, and returns the expected Unicode result.
- CI checks all four ABI libraries are produced and packaged into the debug APK, then runs Android unit tests, lint, build, and JNI emulator smoke test.
