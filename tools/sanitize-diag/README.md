# sanitize-diag

Rules every Diagnostics report must pass before it leaves the tablet or the PC (PLAN.md §3.6, CLAUDE.md rule 10). Implemented in **Phase 1** on both sides (Kotlin in `core:diagnostics`, C# in the agent) and covered by a fixture test that must come out clean.

| Remove | How |
|---|---|
| IPv4 / IPv6 addresses | replace with `<ip>` (TEST-NET `192.0.2.x` stays allowed in fixtures) |
| MAC addresses | `<mac>` |
| Hostnames, PC display names, Wi-Fi SSIDs | `<host>` / `<pc-N>` (stable per report) |
| Tokens, keys, passwords, `Authorization` values, URLs with credentials or query strings | `<redacted>` |
| User names and paths under the user profile (`C:\Users\<name>`, `/home/<name>`) | `<user>` |
| Serial numbers, Android ID, advertising ID | dropped |

Kept: app/agent version, protocol version, device model, Android version, screen size and density, per-screen jank, memory, latency numbers, GPU vendor/model, which sensors are available, admin yes/no.
