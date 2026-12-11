# SCYDEBOX protocol

Source of truth: [`proto/scydebox/v1/`](../proto/scydebox/v1). This document explains it; if they disagree, the `.proto` files win.

| | |
|---|---|
| Current range | `protocol_min = 1`, `protocol_max = 1` (tablet `core:net/ProtocolVersion.kt`, agent `Scydebox.Core/Protocol/ProtocolInfo.cs`) |
| Transport | One WebSocket per tablet ↔ agent, binary frames. Phase 1: `wss://<pc>:47800/v1/ws` with a pinned self-signed certificate. DemoHost: plain `ws://`, **dev only** |
| Framing | Every frame is exactly one `Envelope`. Max inbound frame: 64 KiB |
| Images | `GET /v1/img/{sha256}` with ETag (Phase 3/4) |
| Second screen | Separate TCP on `:47801`, `[u32 len][u8 type][payload]` (Phase 6) |

## Envelope

```proto
message Envelope {
  uint64 id = 1;        // sender-assigned, increasing per connection
  uint64 reply_to = 2;  // id of the request this answers, 0 for pushes
  oneof payload { ... }
}
```

| Field | Payload | Direction | Since |
|---|---|---|---|
| 10 | `Hello` | both (tablet first) | v1 |
| 11 | `HelloAck` | agent → tablet | v1 |
| 12 | `Error` | both | v1 |
| 13/14 | `Ping` / `Pong` | both | v1 |
| 20 | `SensorCatalog` | agent → tablet | v1 |
| 21 | `Subscribe` | tablet → agent | v1 |
| 22 | `TelemetryFrame` | agent → tablet | v1 |
| 30/31 | `ActionInvoke` / `ActionResult` | tablet → agent / reply | v1 |
| 40/41/42 | `LayoutGet` / `LayoutPatch` / `LayoutSnapshot` | Studio ↔ agent ↔ tablet | v1 (used from Phase 3) |
| 50 | `NowPlaying` | agent → tablet | v1 |
| 51 | `MediaCommand` | tablet → agent | v1 |

## Handshake

1. Tablet sends `Hello{role=TABLET, protocol_min, protocol_max, software_version, display_name, capabilities, device_token}`.
2. Agent picks `max(min_a, min_b) .. min(max_a, max_b)` and uses the **highest** common version.
   - No overlap → `Error{PROTOCOL_MISMATCH, "agent speaks a..b, peer c..d"}` and close (WebSocket 1008). The tablet then shows *"Agent on this PC is old"* with an **Update agent** button.
3. Agent answers `HelloAck{protocol_version, agent_id, demo}`, then pushes `SensorCatalog` and `NowPlaying`.
4. Anything before a successful `Hello` → `Error{UNAUTHORIZED}` and close.

## Telemetry

- `SensorCatalog` lists sensors with stable `id` and `key` (`cpu.load.total`, `gpu0.temp.edge`, …), unit, range and group.
- Nothing streams until the tablet sends `Subscribe{sensor_ids, rate_hz}`. Rate is clamped to 1–4 Hz (1 Hz default, 2–4 Hz while Vitals is open). An empty list stops the stream.
- `TelemetryFrame{sampled_at, values: map<uint32,float>}` carries only subscribed ids.

## Actions

`ActionInvoke{action_ref, gesture, sent_at, delta, args}` → `ActionResult{ok, error, new_state, done_at, sent_at}`. `action_ref` is portable (`app:Spotify`, `hotkey:F13`, `media:play_pause`); the agent resolves it per PC (ADR-0004). `sent_at`/`done_at` feed the tap → action budget (PLAN.md §6).

## Validation (agent, CLAUDE.md rule 13)

| Check | Limit | On failure |
|---|---|---|
| Frame size | 64 KiB | `BAD_REQUEST` + close |
| Unparseable frame | — | `BAD_REQUEST` + close |
| `Hello.role` | `TABLET` or `STUDIO` | `BAD_REQUEST` + close |
| `display_name`, `software_version` | ≤ 64 chars | `BAD_REQUEST` + close |
| `capabilities` | ≤ 32 items, ≤ 32 chars each | `BAD_REQUEST` + close |
| `Subscribe.sensor_ids` | ≤ 256, all known | `BAD_REQUEST` |
| `ActionInvoke.action_ref` | 1–256 chars, ≤ 16 args | `BAD_REQUEST` |
| `MediaCommand` | known command, `seek_to_ms ≥ 0` | `BAD_REQUEST` |
| Unknown payload | — | `UNSUPPORTED` |

## Changing the protocol

1. Edit only `proto/`. Add fields with **new numbers**; never rename, renumber or reuse.
2. If the tablet needs the new behaviour, raise `protocol_max` on both sides.
3. The tablet must keep working with any agent inside `protocol_min`.
4. Update this file (table above + a changelog line).

## Changelog

| Version | Change |
|---|---|
| 1 | Initial: envelope, hello, telemetry, actions, layout, media (Phase 0) |
