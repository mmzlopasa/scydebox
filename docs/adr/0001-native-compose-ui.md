# ADR-0001: Native Jetpack Compose UI with our own design system

- Status: accepted · 2026-12-11 · Phase 0

## Context
The tablet (Helio G85, Mali-G52 MC2, 4 GB, 60 Hz) must feel premium. The reference project (PhoneBox) uses a WebView panel. WebView animation and memory overhead on this GPU are the main risk to the < 5 % jank budget (PLAN.md §6).

## Decision
- The app is Kotlin + Jetpack Compose, with **no Material components** in feature code. All tokens and components live in `android/core/designsystem` ("Obsidian HUD", DESIGN.md).
- Text and icons use foundation primitives (`BasicText`, `Image` + `ImageVector`). Lucide icons are converted to `ImageVector` path data by `tools/icons/lucide2compose.mjs`, not shipped as SVG.
- **Fonts:** Geist and Geist Mono ship as **static TTFs (300/400/500/600/700)** instead of the variable fonts named in DESIGN.md §4. Static files render identically on the device and in Robolectric/Roborazzi (which does not reliably apply variation axes), so screenshots match the device. Cost: ~1.4 MB of fonts. Revisit if APK size matters.
- Effects follow DESIGN.md §7: no runtime blur, glow = `drawWithCache` radial gradient, aurora = one bitmap at 1/4 resolution, only `graphicsLayer` properties animate, fast values are read in the draw phase.

## Consequences
- Every UI change is checked with Roborazzi PNGs; jank is measured on the real tablet via Diagnostics.
- No Material ripple: press feedback is the `press` scale token plus a surface step.
