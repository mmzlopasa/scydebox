# Releasing and installing

Everything is built by GitHub Actions. Nothing is built on the owner's computers.

## Channels

| Channel | Trigger | Workflow | Release |
|---|---|---|---|
| **edge** | every push to `main` (each merged PR) | `.github/workflows/edge.yml` | rolling prerelease `edge`, replaced each time |
| **stable** | tag `v0.x.y` | `release.yml` (Phase 7) | normal release with changelog |

Every release has three files:

| File | What |
|---|---|
| `scydebox.apk` | Android app, release build (minified) |
| `scydebox-agent-win-x64.zip` | Windows agent, self-contained single file (no .NET needed on the PC) |
| `SHA256SUMS.txt` | SHA-256 of both |

Android `versionCode` = number of commits on `main` (`git rev-list --count HEAD`), so it only grows. `versionName` = `0.0.<count>-edge+<sha>`.

## APK signing

The APK must be signed with **the same key forever**, otherwise Android refuses to update over the old install (and the layout stored on the tablet would be lost).

Until the secrets exist, `edge` is signed with a **debug key** and the workflow prints a warning. Installing the first release-signed build then needs a one-time uninstall.

### Owner: set up the release key once

1. Run the "APK signing key" prompt from `docs/KICKOFF.md` in a Claude Code session. It generates a keystore, prints four values once and deletes the file.
2. GitHub → repository **Settings → Secrets and variables → Actions → New repository secret**, add:

   | Secret | Value |
   |---|---|
   | `ANDROID_KEYSTORE_B64` | base64 of the `.jks` |
   | `ANDROID_KEYSTORE_PASSWORD` | keystore password |
   | `ANDROID_KEY_ALIAS` | `scydebox` |
   | `ANDROID_KEY_PASSWORD` | key password |

3. Save the same four values as a Secure Note in your password manager. **Without this backup, a lost key means every future update needs an uninstall.**

Secrets are only read by the `edge`/`release` jobs on `push` to `main`/tags, never on pull requests. The decoded keystore lives in `$RUNNER_TEMP` and is deleted after the build.

## Installing on the tablet (first time)

1. On the tablet, open Chrome → `https://github.com/mmzlopasa/scydebox/releases/tag/edge`.
2. Download `scydebox.apk`. (Optional: compare its SHA-256 with `SHA256SUMS.txt`.)
3. Open the download; allow *Install unknown apps* for Chrome when Android asks; install.
4. From Phase 1 the app updates itself from GitHub Releases (Settings → Updates).

USB debugging is not needed to install; it is only for the USB connection mode (Phase 1).

## Installing the agent on a PC

Phase 1 adds `setup.ps1` (`irm https://raw.githubusercontent.com/mmzlopasa/scydebox/main/setup.ps1 | iex`): downloads the release, checks SHA-256, installs to `%LOCALAPPDATA%\Programs\Scydebox` without admin. In Phase 0 the zip only contains placeholder executables.

The agent is not code-signed yet (SmartScreen warns on first run). Signing via SignPath Foundation is planned for Phase 8.
