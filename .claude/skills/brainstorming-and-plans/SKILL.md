---
name: brainstorming-and-plans
description: Socratic scoping, short design specs, and granular implementation plans before writing code on non-trivial tasks (inspired by obra/superpowers).
---
1. **Clarify before coding:** On ambiguous or multi-file tasks, surface hidden constraints (Android API 24–37 limits, IME focus rules, preference compatibility, privacy boundaries) and align on trade-offs before editing files.
2. **Write a crisp spec:** Capture only concrete behavior, data invariants, edge cases, and non-goals (YAGNI). Rewrite existing spec sections in place instead of appending "v2" addenda.
3. **Plan in small verifiable steps:** Break work into small chunks where each chunk has an explicit test or verification command (`./gradlew :app:testDebugUnitTest --tests ...`, `./gradlew :app:lintDebug`, `scripts/check.sh`).
4. **Stay within scope:** Do what was asked. Note adjacent improvements briefly at the end without making unrequested refactors.
