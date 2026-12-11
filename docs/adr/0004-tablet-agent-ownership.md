# ADR-0004: The tablet owns layout and network integrations; agents own their PC

- Status: accepted · 2026-12-11 · Phase 0

## Context
The tablet is used with several PCs (PLAN.md §0). The deck, widgets and integrations must follow the tablet, not the PC.

## Decision
| Tablet | Agent (per PC) |
|---|---|
| Layout (deck pages, folders, widgets, canvas) | Bindings: app paths, audio device ids, monitors |
| List of paired PCs, auto-connect order | Sensors, processes, FPS |
| Spotify, SCYDE Hub, Zabbix, weather, web widgets, WoL + their tokens (Keystore/Tink) | Actions, media (GSMTC), audio, OBS, second screen; PC secrets in DPAPI |

- Actions reference apps portably (`app:<name>`); each agent resolves them (Start menu, AppX, PATH) and reports "not found on this PC" otherwise.
- Studio edits the layout *through* the agent (`LayoutGet`/`LayoutPatch` forwarded to the tablet). Secrets typed in Studio go over the pinned connection straight into the tablet Keystore and are never written on the PC.

## Consequences
- Backups (`.scydebox` export) are a tablet feature.
- Network integrations work with every PC off.
