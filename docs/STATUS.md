# STATUS

**Current phase:** 0 — foundations and CI · **Updated:** 2026-12-11

## Phase 0 checklist (KICKOFF.md)

| # | Item | State |
|---|---|---|
| 1 | `tools/cloud-setup.sh` (JDK 17, Android SDK 36 + 37.2, .NET 10, Node 22, pnpm), idempotent | ✅ run twice in the cloud |
| 2 | Structure, `.gitignore`, `.editorconfig`, README, LICENSE (MIT), SECURITY, THIRD-PARTY-NOTICES | ✅ |
| 3 | ADR-0001…0004 (+ ADR-0005 compileSdk 37.2) | ✅ |
| 4 | `proto/scydebox/v1` (envelope, hello, telemetry, actions, layout, media); Wire + Grpc.Tools codegen | ✅ |
| 5 | Android modules, Hilt, design system, RailNav, StatusStrip + PcSwitcher, components, Showcase (demo data 2×/s), Diagnostics (JankStats) | ✅ |
| 6 | Roborazzi tests for all components + Showcase + Diagnostics | ✅ 20 baselines reviewed against DESIGN.md and committed; CI runs `verifyRoborazziDebug` |
| 7 | Agent solution, `.slnf`, Windows placeholders, DemoHost (`ws://:47800/v1/ws`) + 18 tests | ✅ |
| 8 | `ci.yml`, `edge.yml`, `codeql.yml`, `dependabot.yml`, gitleaks | ✅ |
| 9 | APK signing from secrets, debug fallback with warning | ✅ |
| 10 | `docs/RELEASING.md` | ✅ |

## Waiting for diag (owner, real tablet)

- [ ] **Showcase jank < 5 %** (PLAN.md Phase 0 "done when"). Steps in the Phase 0 PR description. Report screenshots/values of the Diagnostics screen in an issue until Phase 1 adds the automatic report.
- [ ] Cold start < 1.5 s and PSS < 250 MB (shown on the same screen, PLAN.md §6).

## Notes for the next session

- Robolectric's large native-graphics jars are **rate-limited per IP on Maven Central**; the cloud sandbox may be blocked for a day. CI runners are not. Screenshots and Android unit tests are therefore checked in CI; Gradle caches them on `main`.
- `compileSdk` is 37.2 (ADR-0005); `targetSdk` stays 36.
- Hilt 2.61 needs `kotlin-metadata-jvm` matching Kotlin 2.5 (see `AndroidHiltConventionPlugin`).
