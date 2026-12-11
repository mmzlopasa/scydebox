# Security policy

## Reporting a vulnerability

Please report vulnerabilities **privately** through GitHub: *Security → Report a vulnerability* on this repository (private vulnerability reporting). Do not open a public issue.

Include what you found, how to reproduce it and the affected version (`edge` build number or tag). You will get an answer within 7 days.

## Scope

- The Android app, the Windows agent (`scydebox-agent.exe`, `scydebox-display.exe`, `scydebox-sensors`), Studio and the release workflows.
- `Scydebox.DemoHost` is a development tool without TLS or authentication and is out of scope; it must never be exposed to a network you do not control.

## Design rules that keep the project safe

- The agent never requires admin rights; admin-only components are optional.
- Tablet ↔ agent traffic is WSS with a pinned self-signed certificate (Phase 1). The agent binds to LAN and loopback only and is never exposed to the internet.
- Tokens live in the Android Keystore (tablet) and DPAPI (PC) and are never logged.
- Diagnostics reports are sanitised (no IPs, MACs, hostnames or tokens) before they leave the device.
- CI: read-only token by default, actions pinned to commit SHAs, no `pull_request_target`, secrets only in release jobs on `push`, gitleaks and CodeQL on every PR.
