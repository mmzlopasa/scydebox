# SCYDEBOX

Turns an Android tablet into a premium control panel for Windows PCs: a Stream Deck–style deck, live PC vitals, media and Spotify, widgets and a wireless second screen.

| Part | Runs on | Tech |
|---|---|---|
| App | Android tablet (landscape, 60 Hz) | Kotlin, Jetpack Compose, Hilt |
| Agent | Every Windows 10/11 PC, no admin needed | .NET 10, self-contained |
| Studio | Browser on the PC (`127.0.0.1`) | React + Vite (Phase 3) |

Status: **Phase 0** (foundations, design system, CI). See [`PLAN.md`](PLAN.md) for scope and phases, [`DESIGN.md`](DESIGN.md) for the visual system, [`docs/STATUS.md`](docs/STATUS.md) for progress.

## Install

Everything is built by GitHub Actions; nothing is built locally.

- **Tablet:** download `scydebox.apk` from the [`edge` release](../../releases/tag/edge) and install it. Check it against `SHA256SUMS.txt`.
- **PC:** Phase 1 adds a one-line `setup.ps1` installer. Until then the agent zip only contains placeholders.

Details: [`docs/RELEASING.md`](docs/RELEASING.md).

## Develop

```bash
bash tools/cloud-setup.sh          # JDK 17, Android SDK, .NET 10, Node 22, pnpm
cd android && ./gradlew lint testDebugUnitTest verifyRoborazziDebug assembleDebug
dotnet test --solution agent/Scydebox.CrossPlatform.slnf
dotnet run --project agent/src/Scydebox.DemoHost   # fake agent on ws://0.0.0.0:47800/v1/ws (dev only)
```

The protocol lives only in [`proto/`](proto/scydebox/v1); Kotlin and C# are generated at build time ([`docs/PROTOCOL.md`](docs/PROTOCOL.md)).

## License

[MIT](LICENSE). Third-party notices: [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md).
