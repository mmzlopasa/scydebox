# SCYDEBOX — kickoff promptovi za Claude Code

Svaki prompt kopiraj u novu Claude Code sesiju (u oblaku, nad repoom `mmzlopasa/scydebox`). Jedna faza = jedna ili više sesija; ne miješaj faze. Sve se builda na GitHubu; na svom računalu ne instaliraš ništa.

---

## Prije faze 0 (jednom, sve u pregledniku)

**GitHub repo → Settings**
1. *Code security*: uključi **Secret scanning** + **Push protection**, **Dependabot alerts**, **Private vulnerability reporting**.
2. *Actions → General → Workflow permissions*: **Read repository contents and packages permissions**.

**Claude Code (web)**
3. Napravi okruženje za repo s mrežnim pristupom za package registryje (Google Maven i `dl.google.com` za Android SDK, NuGet, npm, `dot.net`). Kad faza 0 napravi `tools/cloud-setup.sh`, postavi ga kao setup skriptu okruženja.

**Tablet**
4. Spoji ga na 5 GHz Wi-Fi.
5. *Postavke → Baterija*: ako postoji *Battery protection* / zaštita punjenja, uključi je (tablet će biti stalno na punjaču).

---

## Faza 0 — Temelji i CI

```
Pročitaj CLAUDE.md, PLAN.md (§0, §2, §3 i Faza 0) i DESIGN.md. Uđi u plan mode.

Zadatak: temelji monorepa SCYDEBOX, s CI-jem kao jedinim buildom.
1. tools/cloud-setup.sh: idempotentno instalira JDK 17, Android cmdline-tools + platform 36 + build-tools, .NET 10 SDK, Node 22 + pnpm. Pokreni ga i provjeri.
2. Struktura iz PLAN.md §2.4, .gitignore, .editorconfig, README.md (engleski, kratko), LICENSE (MIT), SECURITY.md, THIRD-PARTY-NOTICES.md.
3. ADR-ovi 0001–0004 iz PLAN.md Faza 0.
4. proto/scydebox/v1/: envelope, hello (protocol_min/max), telemetry, actions, layout, media. Android: Wire Gradle plugin; .NET: Grpc.Tools <Protobuf> u Scydebox.Protocol. Ništa generirano se ne commita.
5. Android: version catalog, moduli iz PLAN.md §2.3, Hilt, RailNav, core:designsystem po DESIGN.md (boje, Geist i Geist Mono, oblici, motion tokeni; komponente GlassPanel, HudLabel, DeckTile, RingGauge, Sparkline, StatusPill, StatusStrip s PcSwitcherom), ekran Showcase s UGRAĐENIM demo podacima koji se mijenjaju 2× u sekundi, core:diagnostics s JankStatsom i osnovnim Diagnostics ekranom (bez slanja još).
6. Roborazzi testovi za sve komponente i Showcase. Otvori PNG-ove i provjeri ih prema DESIGN.md.
7. Agent: Scydebox.sln + Scydebox.CrossPlatform.slnf, prazni Windows projekti koji se kompajliraju, DemoHost (WSS :47800, lažna telemetrija, bez TLS-a, jasno označen kao dev).
8. .github: ci.yml (jobovi iz PLAN.md §3.1; emulator job može biti placeholder dok faza 1 ne doda veze), edge.yml (rolling prerelease "edge": APK, agent zip win-x64 self-contained single-file, SHA256SUMS.txt; versionCode = git rev-list --count HEAD), codeql.yml, dependabot.yml, gitleaks. Sve po pravilima iz PLAN.md §3.7 (pinned SHA, minimalne permissions).
9. APK potpis: ako postoje secreti ANDROID_KEYSTORE_B64 / _PASSWORD / ANDROID_KEY_ALIAS / ANDROID_KEY_PASSWORD, koristi ih; inače debug potpis i upozorenje u logu.
10. docs/RELEASING.md: kako radi edge/stable i kako vlasnik postavlja secrete.

Rad kroz granu i PR. Gotovo kad: CI zelen, edge release postoji s tri datoteke, Roborazzi PNG-ovi odgovaraju DESIGN.md. Na kraju mi napiši točne korake da instaliram APK s edge releasea na tablet i što da gledam u Diagnosticsu.
```

### Nakon faze 0: ključ za potpis APK-a (jednom)

```
Generiraj release keystore za Android u ovoj sesiji: keytool, RSA 4096, valjanost 30 godina, alias "scydebox", nasumične jake lozinke. NE commitaj ništa.
Ispiši mi jednom: base64 keystorea, lozinku keystorea, alias i lozinku ključa, u obliku spremnom za GitHub Secrets (ANDROID_KEYSTORE_B64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD).
Zatim obriši keystore iz sesije (shred) i potvrdi da ga nema u git statusu ni historyju.
```
Vrijednosti upiši u *Settings → Secrets and variables → Actions* i spremi ih kao Secure Note u svoj Vaultwarden. Bez tog backupa svako buduće ažuriranje appa traži deinstalaciju.

---

## Faza 1 — Veza, pairing, više PC-a, ažuriranja

```
Pročitaj CLAUDE.md, PLAN.md (§2.1, §2.5, §2.6, §3.4–3.6, Faza 1) i docs/PROTOCOL.md. Uđi u plan mode.

Agent:
- Tray (Pair tablet, Open Studio, Diagnostics, Check for updates, Quit), Kestrel WSS :47800 sa self-signed certom (privatni ključ DPAPI), mDNS _scydebox._tcp, pairing QR (jednokratni token 2 min, 6-znamenkasti kod potvrde, ime PC-a, MAC), trajni device tokeni + opoziv.
- Self-update iz GitHub Releasesa (kanal edge/stable, SHA-256 provjera, mali updater koji zamijeni datoteke i ponovno pokrene agenta).
- setup.ps1 i uninstall.ps1 po PLAN.md §3.4 (bez admina; opcionalne komponente samo pripremi kao stavke izbornika, implementacija u kasnijim fazama).
- USB način: ako je adb dostupan, adb reverse tcp:47800 tcp:47800.

Tablet:
- Pairing (CameraX + ML Kit QR + ručni unos), LISTA PC-a, PcSwitcher, automatsko spajanje (USB > zadnji > prvi dostupan), AgentLink s SPKI pinningom i reconnectom s jitterom, foreground servis, autostart, ekran "PC spava" s WoL.
- feature:update: OTA iz GitHub Releases API-ja (edge/stable), SHA-256 provjera, PackageInstaller.
- Diagnostics → Prijavi: sanirani JSON (tools/sanitize-diag pravila: bez IP-ova, MAC-ova, hostnameova, tokena) → otvori https://github.com/mmzlopasa/scydebox/issues/new s naslovom, labelom diag i tijelom. Isto za tray Diagnostics na agentu.
- Pregovaranje protocol_min/max i "ažuriraj agenta" gumb.

Testovi: istek pairing tokena, pogrešan cert odbijen, opozvan uređaj odbijen, sanitizacija (fixture s lažnim IP/MAC/tokenima mora izaći čist), emulator test spajanja na DemoHost u CI-ju.

Gotovo kad: CI zelen; kriteriji iz PLAN.md Faza 1 koji traže hardver označeni "čeka diag" s točnim uputama za mene.
```

---

## Faza 2 — Vitals

```
Pročitaj CLAUDE.md, PLAN.md (§2.3 GPU tablica, §4.2, Faza 2) i DESIGN.md (§8, §9 Vitals). Uđi u plan mode.

- Provideri: PDH (CPU ukupno/po jezgri, disk, mreža), memorija, Windows GPU PDH counteri (load, VRAM) za sve proizvođače; AMD: ADL kroz LibreHardwareMonitorLib (samo GPU hardver otvoren, bez PawnIO) za temperaturu, hotspot, snagu, ventilator, takt; NVIDIA: NVML P/Invoke. Svaki izvor se gracefully gasi ako ga nema.
- Dodaj u Diagnostics agenta koji su GPU senzori dostupni i radi li agent s adminom, da iz mog diag issuea utvrdimo radi li AMD temperatura bez admina. Rezultat zapiši u ADR.
- Scydebox.Sensors: opcionalni Windows servis (LocalSystem) s LHM + PawnIO za CPU temperaturu, ventilatore, snagu; named pipe s ACL-om za interaktivnog korisnika; setup.ps1 opcija koja ga instalira (traži admina; PawnIO preko winget).
- SensorCatalog + Subscribe, 1 Hz / 2–4 Hz, povijest 1 h memorija + 24 h SQLite.
- Tablet: Vitals ekran po DESIGN.md §9, pragovi + AlertBanner, top procesi s hold-to-kill (iza per-PC zastavice).
- Windows testovi bez hardvera (Demo provideri, PDH smije vratiti prazno).

Gotovo kad: CI zelen, Roborazzi Vitals ekrana pregledan; hardverski kriteriji označeni "čeka diag" s uputom: "otvori Vitals 60 s uz Task Manager i Adrenalin, pa Diagnostics → Prijavi".
```

---

## Faza 3 — Deck

```
Pročitaj CLAUDE.md, PLAN.md (§2.1, §4.1, Faza 3) i DESIGN.md (DeckTile, Dial, Deck ekran). Uđi u plan mode.

- Scydebox.Core: action engine (IAction, registry, timeout, rezultat sa sent_at/done_at, log), razrješavanje prenosivih referenci app:<ime> (Start meni, AppX, PATH) + per-PC bindingi, akcije P0 iz §4.1 pa P1.
- Hotkeyi preko SendInput sa scan kodovima, uključujući F13–F24 i medijske tipke; ikone iz .exe → GET /v1/img/{sha256}.
- Profili, stranice, mape (layout na tabletu); auto-profil po aktivnoj aplikaciji (SetWinEventHook).
- AMD Adrenalin preset (Instant Replay spremanje, snimanje, metrics overlay) kao predložak tipki, s napomenom da se prečaci provjere u Adrenalinu.
- Tablet: Deck ekran, točkice stranica, čip profila, press animacija, toggle i live stanja, tipke za glasnoću mijenjaju stranicu, edit mod; tipka bez bindinga na ovom PC-u ima jasno stanje.
- Studio v1 (React + Vite + TS + Tailwind): profili, uređivač tipke, snimanje prečaca, odabir aplikacije, per-PC binding, live grid. Pristup samo 127.0.0.1 + nasumični session token koji tray otvara u URL-u. Layout čita/piše kroz agenta s tableta.

Gotovo kad: CI zelen, Roborazzi Deck i edit moda pregledan, testovi razrješavanja referenci; latencija i auto-profil "čeka diag".
```

---

## Faza 4 — Media i zvuk

```
Pročitaj CLAUDE.md, PLAN.md (§4.3, Faza 4) i DESIGN.md (Media ekran, §7 album art backdrop). Uđi u plan mode.

Agent:
- GSMTC: sesije, stanje, pozicija, thumbnail → hash; play/pause/next/prev/seek.
- Vizualizer: WASAPI loopback (NAudio) → FFT → 32 trake na 30 Hz.
- Mixer po aplikaciji, prebacivanje izlaza/ulaza (IPolicyConfig), globalni mic mute, ON AIR (CapabilityAccessManager ConsentStore za mikrofon i kameru).

Tablet:
- Media ekran po DESIGN.md: backdrop trikom iz §7, akcent iz palete, Scrubber, kontrole, NowPlayingCard widget.
- Spotify direktno s tableta: Client ID se unosi u postavkama (nikad u repou), PKCE preko Custom Tabsa, redirect http://127.0.0.1/callback s lokalnim listenerom na nasumičnom portu samo za vrijeme prijave; tokeni u Keystoreu (Tink); refresh. Queue, /me/playlists, /me/tracks, like preko PUT/DELETE /me/library, shuffle/repeat, Connect uređaji i transfer. Poštuj promjene Web API-ja iz veljače 2026. (playlist /items, /me/library, search limit 10).
- Kad je spojen PC s GSMTC sesijom i Spotify, prikaži jedan spojen Now Playing (bez duplikata).

Gotovo kad: CI zelen, testovi Spotify klijenta s mock serverom, Roborazzi Media ekrana pregledan; "čeka diag": promjena pjesme < 500 ms i Spotify kontrole bez spojenog PC-a.

Prije ove faze (ja, u pregledniku): developer.spotify.com → Create app → Web API → redirect URI http://127.0.0.1/callback → User Management: dodaj svoj email.
```

---

## Faza 5 — Canvas i integracije

```
Pročitaj CLAUDE.md, PLAN.md (§4.4, Faza 5) i DESIGN.md (Home, WidgetFrame). Uđi u plan mode.

- Widget sustav na tabletu: Canvas 12×6, widget = {id, type, size, options}, Smart Stack, više stranica, edit mod.
- Integracije s jednim sučeljem (status, konfiguracija, health, akcije) i stanjima "nije konfigurirano / greška / radi":
  Tablet: vrijeme (Open-Meteo, Zagreb zadano), sat, timer, štoperica, Pomodoro, WoL za svaki PC, SCYDE Hub (URL + token), Zabbix (problem.get, API token), web widget (WebView, npr. Grafana kiosk).
  Agent: OBS (obs-websocket v5), sysadmin launcher (mstsc /v, wt ssh, snippeti), clipboard sync, webhook API (POST /v1/notify, POST /v1/tiles/{id}/value, token po klijentu).
- Tajne mrežnih integracija unesene u Studiju idu pinnanom vezom u Keystore tableta; test da ništa ne ostane na disku PC-a.
- U testovima i Previewima samo izmišljeni hostovi (example.invalid, 192.0.2.x).

Gotovo kad: CI zelen, test izolacije (pad jedne integracije ne ruši ostale), Roborazzi Home s widgetima pregledan.
```

---

## Faza 6 — Drugi ekran

```
Pročitaj CLAUDE.md, PLAN.md (§4.5, Faza 6) i DESIGN.md (Display ekran). Uđi u plan mode.

Gate G1 radim JA na svom PC-u (RX 6600). Ti:
- Dodaj setup.ps1 opciju za Virtual Display Driver (instalacija s njihovog službenog releasea ili winget, provjera potpisa, dodavanje rezolucije 1344×800@60) i tools/vdd-check.ps1 koji ispiše stanje u formatu za diag issue.
- Napiši mi točne korake za G1 i stani dok ne javim rezultat.

Nakon G1:
- scydebox-display.exe: DDA za odabrani izlaz → D3D11 → Media Foundation H.264 hardverski MFT (na mom PC-u AMD VCN 3.0; ne hardkodiraj AMD), low latency, bez B-frameova, CBR ~12 Mbit/s, IDR na zahtjev; ništa se ne šalje dok se ekran ne mijenja. Kursor zasebno.
- TCP :47801, TCP_NODELAY, framing iz PLAN.md. Touch → InjectSyntheticPointerInput (PT_TOUCH) mapirano na rect monitora.
- Rezervni način bez drivera i admina: Windows.Graphics.Capture za postojeći monitor ili jedan prozor.
- Tablet feature:display: MediaCodec (KEY_LOW_LATENCY), SurfaceView, kursor overlay, handle → Exit, Touch/Mouse, Latency HUD, kvaliteta. Latency HUD i display statistika idu u Diagnostics.
- tools/latency-probe.
- CI: mock izvor + mock enkoder na windows-latest, unit testovi framinga i mapiranja koordinata.

Gotovo kad: CI zelen; sve iz PLAN.md Faza 6 "Gotovo kad" je "čeka diag" s preciznim test scenarijem za mene (što otvoriti, koliko dugo, što poslati).
```

---

## Faza 7 — Game mode i polish

```
Pročitaj CLAUDE.md, PLAN.md (Faza 7, §6) i DESIGN.md. Uđi u plan mode.

- PresentMon (FPS, 1 % low, frametime) za aktivnu igru + Game profil koji se pali sam.
- Ambient/idle mod, ekran prati stanje PC-a (lock/sleep/wake), raspored svjetline.
- Export/import .scydebox (layout, PC-i bez tokena, ikone).
- docs/DEVICE-SETUP.md: opcionalni kiosk/device owner postupak (samo dokumentacija; app podržava lock task kad je device owner).
- release.yml za stabilne tagove v*, changelog iz Conventional Commitsa.
- Baseline Profile generiran na emulatoru u CI-ju; Macrobenchmark trend kao artefakt.
- UI QA prolaz po svim ekranima (break-ui skill ako je dostupan): prazna stanja, greške, dugi nazivi, 0 % i 100 %, gubitak veze usred akcije, stari agent.
- Pregled svih otvorenih "čeka diag" stavki: popiši što je potvrđeno, a što još treba izmjeriti.
```
