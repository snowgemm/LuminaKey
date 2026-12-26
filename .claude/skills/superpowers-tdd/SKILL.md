---
name: superpowers-tdd
description: Strict Red-Green-Refactor TDD and verification-before-completion discipline for LuminaKey (inspired by obra/superpowers). Use before fixing any bug or changing keyboard engine, cursor, storage, or Firestore behavior.
---
1. **Red first:** Write a focused unit test reproducing the exact bug or desired behavior before touching production code. Run it (`./gradlew -q :app:testDebugUnitTest --tests "com.example.<TestClass>"`) and confirm it fails for the expected reason.
2. **Minimal Green:** Implement the smallest root-cause fix that turns the test green without unrelated refactors or breaking existing preference keys / Firestore rules.
3. **Full verification before completion:** Never claim a fix works from memory or partial runs. Run the full JVM suite (`./gradlew :app:testDebugUnitTest`) and, when touching `firestore.rules` or `firestore.test.js`, run `firebase emulators:exec --only firestore "node --test firestore.test.js"`.
4. **Two-stage review:** Check (a) every requirement from the user prompt and `docs/spec/product.md` is met with zero silent omissions, and (b) run a fresh-eyes critique against `docs/DESIGN.md` and `docs/spec/copy.md`.
