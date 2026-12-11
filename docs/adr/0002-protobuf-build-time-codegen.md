# ADR-0002: Protobuf protocol, code generated at build time

- Status: accepted · 2026-12-11 · Phase 0

## Context
Tablet (Kotlin) and agent (C#) must agree on one protocol, across agent versions on several PCs (PLAN.md §2.6).

## Decision
- `proto/scydebox/v1/*.proto` is the **only** source of truth. One WSS connection, binary frames, each frame is one `Envelope { id, reply_to, oneof payload }`.
- **Android:** `core:proto` is a plain Kotlin/JVM module with the Square Wire Gradle plugin (`kotlin {}` target). Pure JVM keeps it out of AGP's variant machinery and makes it testable without Android.
- **.NET:** `Scydebox.Protocol` uses `Grpc.Tools` `<Protobuf GrpcServices="None">` (messages only).
- Generated code goes to `build/` and `obj/` and is never committed or edited.
- Changes are additive only (new field numbers, never rename or reuse). `Hello` carries `protocol_min/max`; the agent picks the highest common version or answers `Error{PROTOCOL_MISMATCH}` and closes.

## Consequences
- A proto change rebuilds both sides automatically; CI fails if either side does not compile.
- `docs/PROTOCOL.md` must be updated with every proto change.
