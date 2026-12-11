# SCYDEBOX — glavni plan

> Lenovo Tab One (TB305FU) kao premium kontrolna ploča za PC: Stream Deck, PC vitals, Spotify, widgeti i bežični mini ekran.
> Ovaj dokument je izvor istine za opseg, arhitekturu i faze. Pravila rada za Claude Code su u `CLAUDE.md`, vizualni sustav u `DESIGN.md`, promptovi po fazama u `docs/KICKOFF.md`.

Stanje: plan v2 · 2026-12-11 · repo: `github.com/mmzlopasa/scydebox` (javni)

---

## 0. Odluke vlasnika

| Odluka | Posljedica u planu |
|---|---|
| **Sve se builda na GitHubu, ništa na lokalnom računalu** | Claude Code radi u oblaku (Linux) nad repoom; GitHub Actions builda APK, agenta i Studio; instalacija ide isključivo iz GitHub Releasesa (§3) |
| **Koristit će se s više računala** | Tablet je vlasnik layouta i mrežnih integracija; agent je lagan per-PC instalater bez admin prava; tablet pamti više PC-a i prebacuje se (§2.1) |
| **Repo ostaje javan** | Stroga pravila za tajne i osobne podatke, CodeQL, secret scanning, pinned actions (§3.7) |
| **Spotify Premium: da** | Spotify Web API je puni dio plana; auth i pozivi idu direktno s tableta (rade i kad je PC ugašen) |
| **PC: AMD Radeon RX 6600** (Navi 23, RDNA 2, VCN 3.0) | GPU telemetrija preko AMD ADL-a (kroz LibreHardwareMonitorLib) + Windows GPU countera; drugi ekran koristi VCN hardverski H.264 enkoder preko Media Foundationa. Agent ostaje vendor-neutralan za druga računala (NVIDIA → NVML, Intel → LHM) |

---

## 1. Što gradimo

| Dio | Gdje radi | Uloga |
|---|---|---|
| **SCYDEBOX app** | Tablet (Android, Kotlin + Jetpack Compose) | Fullscreen ploča: deck, vitals, media, widgeti, drugi ekran. Vlasnik layouta, popisa PC-a i mrežnih integracija |
| **SCYDEBOX agent** | Svaki PC koji koristiš (Windows 10/11, .NET 10, self-contained) | Senzori, akcije, zvuk, mediji, prozori, drugi ekran za taj PC |
| **SCYDEBOX Studio** | Preglednik na PC-u (`http://127.0.0.1:47810`) | Udobno uređivanje layouta, akcija i integracija; kroz agenta uređuje stanje na tabletu |

Referenca je [PhoneBox](https://github.com/ersinkoc/phonebox) (MIT, .NET agent + Android WebView ploča). Od njega uzimamo ideje, ne kod. Po čemu je SCYDEBOX "naš":

- **Nativni Compose umjesto WebViewa**: glađe animacije na slabom GPU-u, prava premium ploča.
- **Pravi drugi ekran** (virtualni monitor + H.264 + touch natrag), što PhoneBox nema.
- **Deck kao prvi građanin**: profili po aktivnoj aplikaciji, live tipke sa stanjem, virtualni dialovi.
- **Tablet kao centar, PC-i kao "dockovi"**: isti deck i widgeti na svakom računalu.

### 1.1 Ciljni hardver (provjereno)

| | Lenovo Tab One TB305FU |
|---|---|
| SoC | MediaTek Helio G85 (2× A75 + 6× A55), GPU Mali-G52 MC2 |
| RAM / storage | 4 GB / 64 GB + microSD |
| Ekran | 8,7" TFT LCD (IPS), 1340 × 800, ~179 ppi, **60 Hz**, ~480 nita |
| OS | Android 14, nadogradivo na Android 15 |
| Senzori | akcelerometar, Hall, **virtualni** senzor svjetla (nema pravog) |
| Vibra | ERM motor (spor, mutan; ne oslanjati se na haptiku) |
| USB | USB-C 2.0 (dovoljno za USB način drugog ekrana) |

| | Tvoj glavni PC |
|---|---|
| GPU | AMD Radeon RX 6600 — Navi 23, VCN 3.0: hardverski H.264/HEVC encode i decode, AV1 samo decode |

Posljedice za dizajn su u `DESIGN.md §7` (nema runtime blura, samo `graphicsLayer` animacije, 60 fps strop, svjetlina po rasporedu).

---

## 2. Arhitektura

```mermaid
flowchart LR
  subgraph TAB["Tablet — SCYDEBOX app (Kotlin/Compose)"]
    UI["Compose UI<br/>Deck · Vitals · Media · Canvas · Display"]
    STORE["Vlasnik: layout, popis PC-a,<br/>mrežne integracije (Keystore)"]
    LINK["AgentLink<br/>OkHttp WSS + pinning"]
    DEC["Display client<br/>MediaCodec H.264 → SurfaceView"]
    UI --> STORE
    UI --> LINK
    UI --> DEC
  end

  subgraph PC["Bilo koji PC — Windows"]
    AG["scydebox-agent.exe (user session, tray)<br/>WSS :47800 · Studio :47810<br/>Akcije · Mediji · Zvuk · Prozori · OBS"]
    SEN["Scydebox.Sensors (opcionalni servis, admin)<br/>LibreHardwareMonitorLib + PawnIO"]
    DSP["scydebox-display.exe<br/>DDA capture → MF H.264 (AMD VCN) → :47801"]
    SEN -- "named pipe (ACL)" --> AG
    AG -- "start/stop" --> DSP
  end

  LINK <-->|"WSS (protobuf) · Wi-Fi ili USB"| AG
  DEC <-->|"TCP stream + touch"| DSP
  NET[("Spotify Web API · SCYDE Hub · Zabbix<br/>Open-Meteo · Wake-on-LAN")] <--> STORE
  GH[("GitHub Releases<br/>APK · agent · SHA256SUMS")] -. "OTA" .-> TAB
  GH -. "self-update" .-> AG
```

### 2.1 Tko je vlasnik čega (više računala)

| Na tabletu (putuje s tobom) | Na agentu (vezano uz taj PC) |
|---|---|
| Layout: deck stranice, mape, widgeti, Canvas | PC-specifični *bindingi*: putanja do aplikacije, ID audio uređaja, monitor |
| Popis uparenih PC-a i prebacivanje između njih | Senzori, procesi, FPS |
| Mrežne integracije: Spotify, SCYDE Hub, Zabbix, vrijeme, web widgeti, WoL | Akcije (prečaci, pokretanje, skripte, prozori, sustav) |
| Tokeni mrežnih integracija (Android Keystore) | Mediji (GSMTC), zvuk, mic/ON AIR, OBS, Claude Code hookovi |
| | Drugi ekran |

- **Prenosive akcije:** tipka "Spotify" ne sprema `C:\Users\...\Spotify.exe`, nego referencu (`app:Spotify`). Svaki agent je razriješi na svom PC-u (Start meni, AppX katalog, PATH). Ako ne uspije, tipka je označena "nije pronađeno na ovom PC-u" i Studio nudi ručni binding samo za taj PC.
- **Studio** uređuje layout na tabletu kroz agenta dok je tablet spojen; tajne mrežnih integracija unesene u Studiju idu pinnanom vezom ravno u Keystore tableta i ne ostaju na PC-u.

### 2.2 Zašto ovako

- **Agent radi u korisničkoj sesiji i bez admin prava**: `SendInput`, GSMTC, audio sesije i praćenje aktivnog prozora rade samo u interaktivnoj sesiji. Bez admina se može instalirati na bilo koji PC, pa i službeni.
- **Senzori su opcionalni servis s admin pravima**: temperature CPU-a, ventilatori i snaga traže kernel driver. Koristimo **PawnIO**, ne WinRing0, jer Microsoft Defender od 2025. WinRing0 označava kao ranjiv driver (CVE-2020-14979).
- **Display je zaseban proces**: D3D11/Media Foundation ne smiju srušiti agenta.
- **Mrežne integracije na tabletu**: rade kad je PC ugašen ili kad si za drugim računalom, i ne treba ih konfigurirati na svakom PC-u.

### 2.3 Tehnološki stack

**Android (`android/`)**

| Područje | Izbor |
|---|---|
| Jezik / UI | Kotlin 2.x, Jetpack Compose (BOM), vlastiti design system (`core:designsystem`) |
| SDK | `minSdk 30` (treba `MediaFormat.KEY_LOW_LATENCY`), `targetSdk`/`compileSdk` 36 |
| Moduli | `app`, `core:{designsystem,model,net,data,proto,diagnostics}`, `feature:{home,deck,vitals,media,display,settings,pairing,update}` |
| DI / async | Hilt, Coroutines + Flow |
| Mreža | OkHttp WebSocket + `CertificatePinner` (SPKI SHA-256), NsdManager za mDNS |
| Protokol | **Wire Gradle plugin** generira Kotlin iz `proto/` pri svakom buildu (ništa generirano se ne commita) |
| Pohrana | DataStore (layout, postavke) + Tink/Android Keystore za tokene |
| Spotify | PKCE preko Custom Tabsa, redirect na loopback tableta (§4.3) |
| Slike | Coil 3 |
| QR pairing | CameraX + ML Kit barcode (bundled model) |
| Video | `MediaCodec` (H.264) → `SurfaceView` |
| Dijagnostika | AndroidX JankStats, memorija, latencija veze → Diagnostics ekran |
| Testovi | JUnit, Turbine, **Roborazzi** (screenshot testovi na JVM-u, rade u oblaku), instrumented testovi na emulatoru u CI-ju |

**PC (`agent/`)**

| Projekt | Target | Sadržaj |
|---|---|---|
| `Scydebox.Protocol` | `net10.0` | C# iz `proto/` pri buildu (`Grpc.Tools` `<Protobuf>` stavke, samo messages) |
| `Scydebox.Core` | `net10.0` | Action engine, razrješavanje prenosivih akcija, config, history (SQLite), sučelja providera |
| `Scydebox.Agent` | `net10.0-windows10.0.19041.0` | Kestrel (WSS + REST + Studio), tray, Windows provideri, self-update |
| `Scydebox.Sensors` | `net10.0-windows` | Opcionalni Windows servis: LibreHardwareMonitorLib + PawnIO, named pipe |
| `Scydebox.Display` | `net10.0-windows` | `scydebox-display.exe`: DXGI Desktop Duplication, MF H.264 enkoder, TCP, injektiranje toucha |
| `Scydebox.DemoHost` | `net10.0` | Isti protokol s lažnim podacima; radi na Linuxu (oblak, CI emulator testovi) |

Biblioteke: `Microsoft.Windows.CsWin32`, `Vortice.Windows` (DXGI/D3D11/MediaFoundation), `NAudio`, `LibreHardwareMonitorLib` (MPL-2.0), `Microsoft.Data.Sqlite`, `Google.Protobuf` + `Grpc.Tools`, `QRCoder`, `Serilog`.

GPU telemetrija po proizvođaču (vendor-neutralno, jer agent ide na više PC-a):

| GPU | Load / VRAM | Temp, hotspot, snaga, ventilator, takt |
|---|---|---|
| **AMD (tvoj RX 6600)** | Windows GPU PDH counteri | ADL kroz LibreHardwareMonitorLib (provjeriti u fazi 2 radi li bez admina; ako ne, kroz Sensors servis) |
| NVIDIA | Windows GPU PDH counteri | NVML (`nvml.dll`, bez admina) |
| Intel | Windows GPU PDH counteri | LibreHardwareMonitorLib |

**Studio (`studio/`)**: React 19 + Vite + TypeScript + Tailwind, buildan u `agent/.../wwwroot` u CI-ju.

### 2.4 Repo struktura

```
scydebox/
├─ CLAUDE.md  PLAN.md  DESIGN.md  README.md  LICENSE  SECURITY.md  THIRD-PARTY-NOTICES.md
├─ setup.ps1  uninstall.ps1               ← instalacija agenta na bilo koji PC iz Releasesa
├─ docs/  KICKOFF.md · PROTOCOL.md · RELEASING.md · DEVICE-SETUP.md · perf/ · adr/
├─ proto/scydebox/v1/*.proto              ← JEDINI izvor istine za protokol
├─ android/                               ← Gradle projekt (moduli iz §2.3)
├─ agent/
│  ├─ Scydebox.sln · Scydebox.CrossPlatform.slnf
│  ├─ src/Scydebox.{Protocol,Core,Agent,Sensors,Display,DemoHost}/
│  └─ tests/Scydebox.{Core,Agent,Display}.Tests/
├─ studio/                                ← React + Vite
├─ tools/  cloud-setup.sh · latency-probe/ · sanitize-diag/
└─ .github/  workflows/{ci,edge,release,codeql}.yml · dependabot.yml
```

### 2.5 Povezivanje i sigurnost

| Tema | Rješenje |
|---|---|
| Otkrivanje | Agent oglašava `_scydebox._tcp` (Windows `DnsServiceRegister`); tablet traži preko `NsdManager` i nudi poznate PC-e |
| Pairing | Tray → "Pair tablet" prikazuje QR: `scydebox://pair?h=<ip>&p=47800&fp=<sha256 certa>&t=<jednokratni token>&mac=<MAC>&n=<ime PC-a>`. Potvrda 6-znamenkastim kodom na oba ekrana. Tablet čuva **listu** PC-a |
| Više PC-a | `PcSwitcher` u status traci; tablet se automatski spaja na PC koji je online (prioritet: USB > zadnji korišteni > prvi dostupan) |
| Transport | WSS na `:47800`, self-signed cert koji agent generira pri prvom startu, tablet ga pinna |
| USB način | `adb reverse tcp:47800 tcp:47800`, ako na tom PC-u postoji adb (opcionalna komponenta u `setup.ps1`) |
| Bind | Samo LAN sučelja + loopback; Studio samo na `127.0.0.1` |
| Opasne akcije | Skripte, gašenje PC-a i kill procesa su isključeni dok ih ne uključiš za taj PC; na tabletu hold-to-confirm |
| Tajne na PC-u | OBS lozinka i slično u DPAPI (`ProtectedData`, CurrentUser) |
| Tajne na tabletu | Spotify, SCYDE Hub, Zabbix tokeni u Android Keystoreu (Tink) |
| Daljinski pristup | Opcionalno kasnije preko Tailscalea; agent se nikad ne izlaže internetu |

**UIPI zamka:** agent bez admina ne može slati `SendInput` u prozore koji rade kao administrator (Task Manager, admin terminal). Na PC-ima gdje imaš admina `setup.ps1` nudi pokretanje s najvišim pravima preko Task Schedulera; na ostalima Studio jasno pokazuje ograničenje.

### 2.6 Protokol (sažetak, puni opis u `docs/PROTOCOL.md`)

- Jedna WSS veza, binarni frameovi, svaki frame je `Envelope { uint64 id; oneof payload {...} }`.
- `Hello` nosi `protocol_min` i `protocol_max` obje strane. Budući da različiti PC-i mogu imati različite verzije agenta, tablet pokazuje "Agent na ovom PC-u je star" i nudi gumb za self-update agenta.
- Promjene su samo aditivne (novo polje = novi broj, nikad preimenovanje ni recikliranje).
- **Telemetrija:** `SensorCatalog` jednom, zatim `TelemetryFrame { map<uint32,float> }` na 1 Hz (Vitals otvoren: 2–4 Hz), samo za senzore na koje je tablet pretplaćen (`Subscribe`).
- **Slike** (album art, ikone): `GET /v1/img/{sha256}` s ETagom.
- **Akcije:** `ActionInvoke { action_ref, gesture, sent_at }` → `ActionResult { ok, error, new_state, done_at }`.
- **Layout:** tablet šalje agentu samo ono što agent treba izvršiti; Studio čita i piše layout kroz `LayoutGet`/`LayoutPatch` koje agent prosljeđuje tabletu.
- **Drugi ekran:** zaseban TCP na `:47801` (faza 6).

---

## 3. Build, CI i distribucija (sve na GitHubu)

### 3.1 Workflowi

| Workflow | Okidač | Runner | Što radi |
|---|---|---|---|
| `ci.yml` | PR i push | `ubuntu-latest` | Android: lint, unit testovi, Roborazzi verify (diff screenshotova kao artefakt), debug APK |
| | | `ubuntu-latest` | .NET cross-platform (`Scydebox.CrossPlatform.slnf`): build + testovi |
| | | `ubuntu-latest` | Instrumented testovi na emulatoru (API 34) protiv DemoHosta |
| | | `windows-latest` | Cijeli `Scydebox.sln`: build + Windows testovi (bez hardvera, mock enkoder) |
| | | `ubuntu-latest` | Studio: typecheck, testovi, build · gitleaks |
| `edge.yml` | push na `main` | ubuntu + windows | Potpisani APK + agent zip + `SHA256SUMS.txt` → rolling prerelease **`edge`** |
| `release.yml` | tag `v*` | ubuntu + windows | Isto, kao stabilni release s changelogom |
| `codeql.yml` | PR, push, tjedno | | CodeQL za C#, Kotlin, TypeScript (besplatno za javne repoe) |

### 3.2 Kanali i verzije

- **edge**: svaki merge na `main`. Ovo instaliraš tijekom razvoja.
- **stable**: tagovi `v0.x.y`.
- Android `versionCode` = broj commitova na `main` (`git rev-list --count HEAD`, checkout s `fetch-depth: 0`), pa je monoton na oba kanala.
- Tablet i agent sami biraju kanal (Postavke → Ažuriranja).

### 3.3 Potpisivanje

- APK se potpisuje **release keystoreom iz GitHub Secrets** (`ANDROID_KEYSTORE_B64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`). Isti ključ zauvijek, inače se ažuriranje ne može instalirati preko stare verzije. Backup ključa: tvoj Vaultwarden.
- Dok secreti ne postoje, `edge` se potpisuje debug ključem i release job to jasno ispisuje.
- Agent je za sada nepotpisan (SmartScreen upozorenje na novom PC-u). Kasnije: prijava na **SignPath Foundation** (besplatno potpisivanje za open source).

### 3.4 Instalacija agenta na bilo koji PC

```powershell
irm https://raw.githubusercontent.com/mmzlopasa/scydebox/main/setup.ps1 | iex
```

- Skida zadnji release (kanal po izboru), **provjerava SHA-256**, instalira u `%LOCALAPPDATA%\Programs\Scydebox` bez admin prava, autostart preko `HKCU\...\Run`.
- Self-contained single-file .NET publish: PC ne treba imati .NET.
- Opcionalne komponente (pita, traže admina): Sensors servis + PawnIO, Virtual Display Driver, adb za USB način, "Run with highest privileges".
- `setup.ps1 -Update`, `uninstall.ps1`; agent se kasnije sam ažurira iz Releasesa.

Što radi na PC-u **bez admin prava** (npr. tuđe ili službeno računalo):

| Funkcija | Bez admina | S adminom |
|---|---|---|
| Deck (prečaci, pokretanje, tekst, prozori) | ✔ (osim u admin prozorima) | ✔ svugdje uz "highest privileges" |
| Mediji, zvuk, mixer, mic mute, ON AIR | ✔ | ✔ |
| Vitals: load CPU/GPU/RAM/disk/mreža | ✔ | ✔ |
| Temperature GPU-a (AMD ADL / NVIDIA NVML) | ✔ vjerojatno (provjera u fazi 2) | ✔ |
| Temperature CPU-a, ventilatori, snaga | ✖ | ✔ (Sensors + PawnIO) |
| Drugi ekran: prošireni monitor | ✖ (driver) | ✔ (VDD ili HDMI dummy plug) |
| Drugi ekran: zrcaljenje monitora ili prozora | ✔ | ✔ |

### 3.5 Tablet: instalacija i ažuriranje

1. Prvi put: u Chromeu na tabletu otvori Releases → `edge` → skini APK → dopusti instalaciju iz Chromea.
2. Dalje: app sam provjerava GitHub Releases API (bez autentikacije, svakih 6 h ili na zahtjev), skida APK, provjerava SHA-256 i nudi instalaciju (`PackageInstaller`; Android traži potvrdu, osim u kiosk/device-owner modu).
3. USB debugging treba samo za USB način veze, ne za instalaciju.

### 3.6 Kako Claude Code provjerava rad bez tableta i PC-a

| Što | Kako |
|---|---|
| Izgled UI-ja | Roborazzi screenshotovi na JVM-u u oblaku; Claude Code ih otvori i usporedi s `DESIGN.md`. Na PR-u CI prilaže diff |
| Logika veze | DemoHost + instrumented testovi na emulatoru u CI-ju |
| Windows dio | `windows-latest` runner: build, unit testovi, provideri koji ne trebaju hardver |
| Pravi hardver (jank, latencija, senzori, enkoder) | Ti instaliraš `edge`. U appu **Diagnostics → Prijavi** otvara unaprijed ispunjen GitHub issue (label `diag`) sa **saniranim** JSON-om (bez IP-ova, MAC-ova, hostnameova i tokena). Claude Code ga čita s `gh issue view` |
| Agent na pravom PC-u | Tray → "Diagnostics" radi isto za agenta |

Posljedica: budžeti iz §6 su gotovi tek kad dođe `diag` issue s pravog tableta/PC-a.

### 3.7 Pravila javnog repoa

- Nikad u repou, testovima, fixtureima, screenshotovima ni issueima: tokeni, lozinke, ključevi, **tvoji IP-ovi, hostnameovi, MAC adrese, URL-ovi homelaba, Zabbixa ili Callidusa**, Spotify Client ID. Sve se unosi u appu ili Studiju.
- Uključeno u postavkama repoa: secret scanning + push protection, Dependabot alerts i updates, private vulnerability reporting.
- Actions: zadano `permissions: contents: read`; `contents: write` samo za release jobove; third-party actions pinnani na commit SHA; za PR-ove samo `pull_request` (nikad `pull_request_target`); secreti se koriste samo u `edge`/`release` jobovima na `push`.
- `gitleaks` u CI-ju kao druga linija obrane.
- Diagnostics izvještaji prolaze `tools/sanitize-diag` pravila i u appu i u testu.

---

## 4. Katalog featurea

Prioriteti: **P0** = MVP · **P1** = puna verzija · **P2** = kad sve ostalo radi.

### 4.1 Deck (Stream Deck)

| Feature | Prioritet | Napomena |
|---|---|---|
| Grid tipki 5×3 (zadano), 4×3, 6×4, 8×4; stranice i mape | P0 | Swipe ili tipke za glasnoću na tabletu mijenjaju stranicu |
| Akcija: prečac tipkovnice (scan kodovi, mediji, F13–F24) | P0 | F13–F24 su "nevidljive" tipke koje dodijeliš u Discordu, OBS-u i DaVinciju bez sukoba |
| Akcija: pokreni app / datoteku / URL / mapu | P0 | Prenosiva referenca `app:<ime>`, ikona iz `.exe` (`IShellItemImageFactory`) |
| Akcija: upiši tekst / snippet | P0 | PowerShell one-lineri, potpisi |
| Multi-action (niz koraka s pauzama) | P0 | |
| Toggle tipke sa stvarnim stanjem s PC-a | P1 | Mic mute, OBS snimanje, AdGuard zaštita: tipka pokazuje istinu, ne zadnji klik |
| Live tipke (vrijednost na tipki) | P1 | CPU °C, vrijeme snimanja, album art, ping |
| Auto-profil po aktivnoj aplikaciji | P1 | `SetWinEventHook(EVENT_SYSTEM_FOREGROUND)`: DaVinci Resolve, OBS, VS Code, igre, Teams |
| **AMD Adrenalin preset** | P1 | Gotove tipke za Instant Replay (spremi zadnjih N minuta), snimanje i metrics overlay preko Adrenalin prečaca; zadane prečace provjeri u Adrenalinu |
| Virtualni dialovi (Stream Deck+ stil) | P1 | Glasnoća, svjetlina monitora, scrub timelinea |
| Akcija: PowerShell / cmd skripta | P1 | Uključuje se po PC-u; izlaz skripte može na tipku |
| Akcija: HTTP zahtjev / webhook | P1 | S tableta direktno (radi bez PC-a) ili s agenta |
| Akcija: upravljanje prozorima | P1 | Premjesti na monitor X, snap, minimiziraj sve, zatvori |
| Akcija: Windows sustav | P1 | Lock, sleep, restart, shutdown (hold-to-confirm), power plan, night light, HDR |
| Akcija: svjetlina i ulaz monitora preko DDC/CI | P1 | `SetVCPFeature` |
| Edit mod na tabletu (drag, resize, swap, ikona, boja) | P1 | Duboko uređivanje akcija u Studiju |
| Soundboard | P2 | |
| Trackpad i numpad način | P2 | |

### 4.2 Vitals (PC usage)

| Feature | Prioritet | Izvor |
|---|---|---|
| CPU ukupno i po jezgri, takt | P0 | PDH (bez admina) |
| RAM, commit | P0 | `GlobalMemoryStatusEx` |
| GPU load i VRAM | P0 | Windows GPU PDH counteri (svi proizvođači) |
| GPU temperatura, hotspot, snaga, ventilator, takt | P1 | RX 6600: ADL kroz LHM · NVIDIA: NVML (vidi §2.3) |
| Disk zauzeće + R/W, mreža gore/dolje | P0 | PDH / `GetIfTable2` |
| CPU temperatura, snaga paketa, ventilatori | P1 | Sensors servis (samo na PC-ima s adminom) |
| Sparkline povijest (1 h memorija, 24 h SQLite) | P1 | |
| Top procesi + kill (hold-to-confirm) | P1 | |
| Ping board (gateway, 1.1.1.1, homelab) | P1 | Tablet direktno, pa radi i bez PC-a |
| Pragovi i alarmi | P1 | Tile bljesne + banner |
| **FPS / frametime / 1 % low** | P1 | Intel PresentMon (radi s AMD-om, od 2.3.1 bez admina) |

### 4.3 Media i zvuk

| Feature | Prioritet | Napomena |
|---|---|---|
| Now playing (bilo koji player na PC-u) + kontrole + seek | P0 | Windows GSMTC preko agenta, bez ključeva |
| Album art + adaptivna boja ploče | P0 | Paleta iz album arta mijenja akcent |
| **Spotify Web API s tableta** | P1 | PKCE iz appa; queue, playliste, liked, like, shuffle/repeat, Spotify Connect uređaji i prebacivanje. Radi i kad je PC ugašen. Development Mode: ti si vlasnik appa s Premiumom (uvjet od veljače 2026.), najviše 5 korisnika, jedan Client ID |
| Spotify redirect | — | Zadano: loopback na samom tabletu (`http://127.0.0.1/callback`, app za vrijeme prijave sluša na nasumičnom portu; Spotify kod PKCE-a prihvaća bilo koji loopback port). Rezerva: custom scheme ili App Link na tvojoj domeni |
| Spotify pretraga | P2 | Endpoint postoji, najviše 10 rezultata po upitu |
| Audio vizualizer | P1 | WASAPI loopback → FFT na agentu → 32 trake na 30 Hz |
| Mixer po aplikaciji, prebacivanje izlaza/ulaza | P1 | Core Audio (NAudio), `IPolicyConfig` |
| Globalni mic mute + **ON AIR** | P1 | Detekcija mikrofona/kamere u upotrebi (`CapabilityAccessManager\ConsentStore`) |
| Sinkronizirani tekstovi | P2 | LRCLIB |

### 4.4 Canvas (widgeti) i integracije

| Feature | Prioritet | Gdje radi |
|---|---|---|
| Sat, datum, vrijeme (Zagreb zadano, Open-Meteo) | P0 | Tablet |
| Timer, štoperica, Pomodoro | P1 | Tablet |
| **Wake-on-LAN** za svaki upareni PC | P1 | Tablet |
| **SCYDE Hub / homelab** (status i akcije preko Hub API-ja) | P1 | Tablet |
| **Zabbix aktivni problemi** | P1 | Tablet |
| Web widget (Grafana kiosk panel, status stranice) | P1 | Tablet (WebView) |
| **OBS Studio** (obs-websocket v5) | P1 | Agent |
| Sysadmin launcher: RDP, SSH (`wt ssh`), snippeti | P1 | Agent |
| Clipboard sync PC ↔ tablet | P1 | Agent |
| Webhook API (`POST /v1/notify`, `/v1/tiles/{id}/value`) | P1 | Agent |
| Claude Code centar (Allow/Deny, odgovor na kraju turna) | P2 | Agent. Radi za Claude Code na PC-u s agentom ili na stroju koji doseže agentov webhook (npr. preko Tailscalea); cloud sesije bez toga ne |
| Kalendar (ICS ili M365) | P2 | Tablet |
| Zrcaljenje Windows obavijesti | P2 | Agent (traži package identity) |
| Pravila automatizacije | P2 | Oboje |
| Foto okvir iz Mediarra u idle modu | P2 | Tablet |

### 4.5 Drugi ekran

| Feature | Prioritet | Napomena |
|---|---|---|
| Prošireni monitor (Wi-Fi) | P1 | Virtual Display Driver + DDA + **MF H.264 na AMD VCN 3.0** + MediaCodec |
| Touch natrag kao Windows touch | P1 | `InjectSyntheticPointerInput` |
| USB način | P1 | adb reverse, ako je adb instaliran na tom PC-u |
| Kursor kao overlay | P1 | |
| **Zrcaljenje monitora ili prozora (bez drivera, bez admina)** | P1 | `Windows.Graphics.Capture`; rezervni način za tuđa računala |
| Latency HUD | P1 | |
| Alternativa bez drivera: HDMI dummy plug | — | Pravi dodatni monitor, isti pipeline |

### 4.6 Tablet kao uređaj

| Feature | Prioritet | Napomena |
|---|---|---|
| Immersive fullscreen, ekran upaljen dok je spojen | P0 | |
| Autostart + foreground servis | P0 | FGS tip `connectedDevice`, izuzeće od optimizacije baterije |
| **PC switcher** (više uparenih PC-a) | P0 | Status traka + automatsko spajanje |
| **OTA ažuriranje iz GitHub Releasesa** | P0 | Kanal edge/stable, provjera SHA-256 |
| **Diagnostics + "Prijavi" (sanirani GitHub issue)** | P0 | Jedini put kojim Claude Code vidi pravi hardver |
| Ekran prati PC (lock/sleep → zatamni) | P1 | |
| Raspored svjetline | P1 | Nema pravog senzora svjetla |
| Ambient / idle mod | P1 | |
| Briga o bateriji (24/7 na punjaču) | P1 | Battery protection u postavkama tableta ili pametna utičnica |
| Backup i export konfiguracije | P1 | `.scydebox` datoteka; layout živi na tabletu, pa je backup važan |
| Kiosk (device owner) | P2 | |

---

## 5. Faze

Svaka faza završava novim `edge` releaseom. Faza je gotova tek kad su ispunjeni kriteriji "Gotovo kad". Ono što traži pravi hardver potvrđuješ ti kroz `diag` issue. Promptovi su u `docs/KICKOFF.md`.

### Faza 0 — Temelji i CI
- `tools/cloud-setup.sh` (JDK 17, Android SDK 36, .NET 10, Node 22, pnpm) za Claude Code cloud okruženje.
- Struktura iz §2.4, `LICENSE`, `SECURITY.md`, ADR-0001 (Compose), ADR-0002 (protobuf, generiranje pri buildu), ADR-0003 (PawnIO), ADR-0004 (vlasništvo tablet/agent).
- `proto/scydebox/v1/` osnovne poruke; Wire Gradle plugin i `Grpc.Tools` generiraju pri buildu.
- Android: moduli, Hilt, `RailNav`, design system iz `DESIGN.md`, **Showcase** ekran s ugrađenim demo podacima, osnovni Diagnostics ekran (JankStats).
- Agent: solution + `Scydebox.CrossPlatform.slnf`, DemoHost.
- Workflowi `ci.yml`, `edge.yml`, `codeql.yml`, `dependabot.yml`, gitleaks; pravila iz §3.7.
- **Gotovo kad:** CI zelen na svim jobovima; `edge` release sadrži APK, agent zip i `SHA256SUMS.txt`; Roborazzi screenshotovi Showcasea odgovaraju `DESIGN.md`; tvoj `diag` issue s tableta pokazuje < 5 % janky frameova na Showcaseu.

### Faza 1 — Veza, pairing, više PC-a, ažuriranja
- Agent: tray, WSS + cert, mDNS, QR pairing, device tokeni, DPAPI, `setup.ps1`/`uninstall.ps1`, self-update iz Releasesa, Diagnostics u trayu.
- Tablet: pairing, lista PC-a + `PcSwitcher`, `AgentLink` s pinningom i reconnectom, foreground servis, autostart, "PC spava" + WoL, **OTA iz GitHub Releasesa**, Diagnostics → Prijavi (sanirano).
- Pregovaranje verzije protokola + "ažuriraj agenta" s tableta.
- **Gotovo kad:** novi PC od nule do spojenog tableta < 3 min samo sa `setup.ps1`; reconnect < 5 s nakon starta agenta; prebacivanje između 2 PC-a radi; OTA podiže app na noviji `edge` bez gubitka podataka; sanitizacija pokrivena testom.

### Faza 2 — Vitals
- PDH provideri, Windows GPU counteri, ADL kroz LHM za AMD (+ NVML za NVIDIA), opcionalni Sensors servis (PawnIO), povijest, `Subscribe`.
- Vitals ekran, pragovi i alarmi, top procesi.
- **Gotovo kad:** na tvom RX 6600 PC-u brojke se slažu s Task Managerom/Adrenalinom (±2 %, iz `diag` issuea); utvrđeno i zapisano u ADR radi li AMD temperatura bez admina; agent u mirovanju < 1 % CPU i < 150 MB RAM.

### Faza 3 — Deck
- Action engine, prenosive reference aplikacija i per-PC bindingi, akcije iz §4.1 (P0 pa P1), profili, auto-profil, Adrenalin preset.
- Deck ekran, edit mod; Studio v1 (layout na tabletu kroz agenta).
- **Gotovo kad:** isti deck radi na 2 PC-a, a tipka bez bindinga jasno kaže "nije pronađeno"; tap → akcija < 50 ms Wi-Fi (iz `diag`); auto-profil < 300 ms.

### Faza 4 — Media i zvuk
- GSMTC, Media ekran, vizualizer, mixer, uređaji, mic mute + ON AIR (agent).
- Spotify s tableta: PKCE (loopback redirect), Keystore, queue, playliste, liked, Connect uređaji.
- **Gotovo kad:** promjena pjesme vidljiva < 500 ms; Spotify kontrole rade i kad nijedan PC nije spojen; bez Spotify prijave media ekran radi preko GSMTC-a.

### Faza 5 — Canvas i integracije
- Widget sustav (12×6, Smart Stack, više stranica); tablet integracije (vrijeme, WoL, SCYDE Hub, Zabbix, web widget, timeri); agent integracije (OBS, launcher, clipboard, webhook API).
- **Gotovo kad:** svaka integracija ima stanje "nije konfigurirano / greška / radi"; pad jedne ne ruši ostale (test); tajne iz Studija završe u Keystoreu tableta, ne na disku PC-a (test).

### Faza 6 — Drugi ekran
1. **Gate G1 (ručno, ti):** na RX 6600 PC-u instaliraj [Virtual Display Driver](https://github.com/VirtualDrivers/Virtual-Display-Driver) (MIT, potpisan) kroz `setup.ps1` opciju; provjeri da Windows vidi monitor 1340×800 (ili 1344×800). Ako ne prolazi: HDMI dummy plug.
2. `scydebox-display.exe`: DDA → D3D11 tekstura → MF H.264 (na RX 6600 to je AMD VCN 3.0 MFT; `CODECAPI_AVLowLatencyMode`, bez B-frameova, CBR ~12 Mbit/s, IDR na zahtjev). Na mirnom ekranu ne šalje ništa.
3. Transport: TCP + `TCP_NODELAY`, frame `[u32 len][u8 type][payload]` (`CONFIG`, `FRAME`, `CURSOR_SHAPE`, `CURSOR_POS`, `PING`).
4. Tablet: `MediaCodec` + `KEY_LOW_LATENCY`, `SurfaceView`, kursor overlay, touch → `InjectSyntheticPointerInput`.
5. Zrcaljenje monitora/prozora preko `Windows.Graphics.Capture` (bez drivera) kao rezervni način.
6. CI: pipeline se testira s mock izvorom i mock enkoderom na `windows-latest`; stvarni enkoder i latencija samo na tvom PC-u.
- Napomene: 1340 nije djeljivo sa 16 (makroblokovi), pa enkodiraj 1344×800 s cropom u SPS-u. UAC promptovi (secure desktop) se ne mogu uhvatiti.
- **Gotovo kad (iz `diag`):** 60 fps, latencija < 60 ms Wi-Fi 5 GHz i < 40 ms USB, touch ±2 px, 30 min bez prekida, enkoder < 5 % GPU-a.

### Faza 7 — Game mode i polish
- PresentMon FPS widget + Game profil; ambient/idle; ekran prati PC; raspored svjetline; kiosk (dokumentacija, bez automatike); backup/export; `release.yml` za stabilne verzije.
- Performance prolaz: Baseline Profile (generira se na emulatoru u CI-ju), svi budžeti iz §6 potvrđeni `diag` issueima.
- UI QA po svim ekranima (break-ui skill ako je dostupan).

### Faza 8 — Opcionalno (P2)
Claude Code centar, kalendar, obavijesti, tekstovi pjesama, soundboard, trackpad, pravila, Mediarr foto okvir, Tailscale, SignPath potpisivanje agenta.

---

## 6. Performance budžeti

| Metrika | Cilj | Kako se mjeri |
|---|---|---|
| Cold start do prvog framea | < 1,5 s | Diagnostics na tabletu |
| Janky frameovi (Home s 8 live widgeta) | < 5 % | JankStats u Diagnosticsu |
| Memorija appa | < 250 MB PSS | Diagnostics |
| Agent u mirovanju | < 1 % CPU, < 150 MB RAM | Tray Diagnostics |
| Tap → izvršena akcija | < 50 ms Wi-Fi, < 20 ms USB | `sent_at`/`done_at` u `ActionResult` |
| Drugi ekran glass-to-glass | < 60 ms Wi-Fi, < 40 ms USB | `tools/latency-probe` + Latency HUD |

Emulator u CI-ju služi samo za otkrivanje regresija (Macrobenchmark trend), ne za apsolutne brojke.

---

## 7. Rizici

| Rizik | Utjecaj | Ublažavanje |
|---|---|---|
| Claude Code ne vidi pravi tablet ni PC | Bugovi koji se vide samo na hardveru | Roborazzi + emulator + Windows runner u CI-ju; Diagnostics → `diag` issue kao povratna petlja od faze 0 |
| Mali-G52 ne drži premium efekte | Jank | Pravila iz `DESIGN.md §7`, "Lite effects", mjerenje od faze 0 |
| Gubitak APK ključa | Svako ažuriranje traži deinstalaciju i gubitak layouta | Backup ključa u Vaultwardenu; export layouta (§4.6) |
| Spotify opet mijenja pravila (rezao ih je 2024. i u veljači 2026.) | Gubitak dijela featurea | GSMTC kao osnovni put; Spotify je dodatak |
| Spotify custom scheme redirect zna biti odbijen | Prijava ne radi | Loopback redirect na tabletu kao zadani |
| AMD ADL traži admina | Nema GPU temperature na tuđim PC-ima | Sensors servis gdje ima admina; load/VRAM uvijek preko PDH-a |
| Službeni PC-i blokiraju nepotpisane exe (AppLocker/Defender) | Agent se ne pokreće | SignPath potpisivanje (faza 8); dokumentirati |
| VDD ne radi ili nema admina | Nema proširenog monitora | Zrcaljenje bez drivera; HDMI dummy plug |
| Javni repo | Curenje tajni ili osobnih podataka | §3.7: push protection, gitleaks, sanirani `diag` |
| Android ubija servis | Prekidi veze | FGS + izuzeće od baterije + kiosk mod |
| UIPI | Prečaci ne rade u admin prozorima | "Highest privileges" gdje imaš admina |
| Baterija 24/7 na punjaču | Napuhavanje | Battery protection ili pametna utičnica |

---

## 8. Otvorene odluke

| # | Pitanje | Prijedlog (vrijedi dok ne kažeš drugačije) |
|---|---|---|
| 1 | Licenca | **MIT** (kao PhoneBox; LHM kao MPL-2.0 biblioteka je kompatibilan) |
| 2 | Drugi ekran na glavnom PC-u | Virtual Display Driver, HDMI dummy plug kao rezerva |
| 3 | "Highest privileges" na tvojim PC-ima | Da, kao opcija u `setup.ps1` |
| 4 | Studio | React (kao SCYDE Hub) |
| 5 | Kanal ažuriranja tijekom razvoja | `edge` |
