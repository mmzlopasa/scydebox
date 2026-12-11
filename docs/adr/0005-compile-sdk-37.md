# ADR-0005: compileSdk 37.2, targetSdk stays 36

- Status: accepted · 2026-12-11 · Phase 0

## Context
PLAN.md §2.3 says `compileSdk`/`targetSdk` 36. The current Compose BOM (2026.12.00, Compose 1.13) and its AndroidX dependencies declare `minCompileSdk` 37.1 in their AAR metadata; the build fails on 36.

## Decision
- `compileSdk` = **37, minor 2** (`android-37.2`), via the convention plugin in `android/build-logic`.
- `targetSdk` stays **36** and `minSdk` **30**, as planned. Runtime behaviour on the Android 14/15 tablet is unchanged: compileSdk only changes which APIs we can reference.

## Consequences
- CI and `tools/cloud-setup.sh` install `platforms;android-37.2` and `build-tools;37.0.0`.
- Raising targetSdk is a separate decision.
