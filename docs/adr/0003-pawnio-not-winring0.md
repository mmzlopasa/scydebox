# ADR-0003: PawnIO (not WinRing0) for privileged sensors

- Status: accepted · 2026-12-11 · Phase 0 (implemented in Phase 2)

## Context
CPU temperature, fan speeds and package power need ring-0 access. LibreHardwareMonitor historically used WinRing0, which Microsoft Defender flags as a vulnerable driver since 2025 (CVE-2020-14979).

## Decision
- Privileged sensors live in an **optional** Windows service, `Scydebox.Sensors` (LocalSystem), using LibreHardwareMonitorLib (MPL-2.0, used as a library) with the **PawnIO** driver, installed via `setup.ps1` (admin, winget).
- The service talks to the agent over a named pipe with an ACL for the interactive user only.
- The agent never needs admin: without the service it still reports load/VRAM via PDH (all vendors), GPU temperature via AMD ADL / NVIDIA NVML where those work without admin (to be measured in Phase 2).

## Consequences
- No WinRing0 anywhere in the dependency tree (checked in Phase 2).
- Phase 2 records in a follow-up ADR whether AMD GPU temperature works without admin, from a real `diag` report.
