# SCYDEBOX — upute za Claude Code

SCYDEBOX pretvara Lenovo Tab One (TB305FU, Helio G85, 4 GB RAM, 1340×800 @ 60 Hz) u premium kontrolnu ploču za Windows PC-e: Stream Deck, PC vitals, media/Spotify, widgeti i bežični drugi ekran. Dijelovi: **Android app** (Kotlin + Compose, vlasnik layouta i mrežnih integracija), **Windows agent** (.NET 10, jedan po PC-u) i **Studio** (React, poslužuje ga agent).

Prije svakog zadatka pročitaj:
- `PLAN.md` — odluke vlasnika (§0), arhitektura, CI/distribucija (§3), faze i kriteriji "Gotovo kad"
- `DESIGN.md` — tokeni, komponente, pravila performansi za Mali-G52
- `docs/PROTOCOL.md` — kad diraš komunikaciju tablet ↔ agent

## Okruženje (važno)

- Radiš **u oblaku (Linux) nad GitHub repoom**. Vlasnik ništa ne builda lokalno i koristi projekt s više računala.
- **GitHub Actions je mjerodavan build.** Ono što Linux ne može (Windows testovi, potpisani release) radi `windows-latest` runner.
- **Nemaš pristup tabletu ni PC-u.** Nema `adb`, nema pokretanja agenta na Windowsu. Provjera ide ovim redom: Roborazzi screenshotovi → testovi → CI → `diag` issue koji vlasnik pošalje s pravog uređaja (`PLAN.md §3.6`).
- Ako alati nedostaju, pokreni `bash tools/cloud-setup.sh` (JDK 17, Android SDK 36, .NET 10, Node 22, pnpm).

## Struktura

```
proto/scydebox/v1/   protokol — JEDINI izvor istine (kod se generira pri buildu, ne commita se)
android/             app + core:{designsystem,model,net,data,proto,diagnostics} + feature:{home,deck,vitals,media,display,settings,pairing,update}
agent/src/           Scydebox.{Protocol,Core,Agent,Sensors,Display,DemoHost}
agent/tests/         xUnit testovi
studio/              React 19 + Vite + TS + Tailwind → build u agent wwwroot
tools/               cloud-setup.sh, latency-probe/, sanitize-diag/
setup.ps1            instalacija agenta na bilo koji PC iz GitHub Releasesa
.github/workflows/   ci.yml, edge.yml, release.yml, codeql.yml
```

## Naredbe (bash, iz roota)

```bash
# Android (Wire plugin generira protokol automatski)
cd android
./gradlew lint testDebugUnitTest verifyRoborazziDebug assembleDebug
./gradlew recordRoborazziDebug          # nakon namjerne promjene UI-ja
#   PNG-ovi: */build/outputs/roborazzi/  → OTVORI ih i usporedi s DESIGN.md
cd ..

# .NET na Linuxu
dotnet build agent/Scydebox.CrossPlatform.slnf
dotnet test  agent/Scydebox.CrossPlatform.slnf
dotnet build agent/Scydebox.sln -p:EnableWindowsTargeting=true   # samo provjera da se Windows dio kompajlira
dotnet run --project agent/src/Scydebox.DemoHost                  # lažni agent za testove

# Studio
cd studio && pnpm install && pnpm test && pnpm build && cd ..

# CI i povratna informacija s hardvera
gh pr checks --watch
gh run list --limit 5
gh run download <run-id> -n roborazzi-diff
gh issue list --label diag
gh issue view <broj>
```

## Pravila

### Općenito
1. Svaku fazu počni u **plan modu**: pročitaj fazu u `PLAN.md`, predloži korake i datoteke, pa implementiraj.
2. Rad ide preko grane i PR-a; merge na `main` tek kad je CI zelen (svaki merge radi novi `edge` release koji vlasnik instalira).
3. Mali commitovi, Conventional Commits (`feat(deck): …`). Kod, komentari i commit poruke na engleskom; dokumentacija smije biti na hrvatskom.
4. Faza nije gotova dok kriteriji "Gotovo kad" nisu ispunjeni. Kriterije koji traže pravi hardver označi kao **"čeka diag"** i reci vlasniku što točno treba izmjeriti u appu. Nikad ne pretpostavljaj brojke s hardvera.
5. Veće odluke idu u `docs/adr/NNNN-naslov.md`.
6. Nova ovisnost samo s razlogom i provjerenom licencom. Licenca projekta je MIT (dok vlasnik ne kaže drugačije): **bez GPL/AGPL ovisnosti**.
7. Ne kopiraj kod iz PhoneBoxa ili drugih repozitorija. Ako nešto preuzmeš (samo MIT/Apache/BSD), dodaj obavijest u `THIRD-PARTY-NOTICES.md`.

### Javni repo i tajne
8. Nikad u repou, testovima, fixtureima, screenshotovima, commit porukama ni issueima: tokeni, lozinke, ključevi, keystore, Spotify Client ID, **stvarni IP-ovi, hostnameovi, MAC adrese i URL-ovi vlasnikove infrastrukture** (homelab, Zabbix, Callidus). U testovima koristi `192.0.2.x` (TEST-NET), `example.invalid` i izmišljena imena.
9. Secreti se koriste samo u `edge`/`release` jobovima na `push`. Workflowi: zadano `permissions: contents: read`, third-party actions pinnani na commit SHA, nikad `pull_request_target`.
10. Diagnostics izvještaji moraju proći sanitizaciju (`tools/sanitize-diag`) i to mora biti pokriveno testom.

### Protokol
11. Protokol se mijenja **samo** u `proto/`. Generirani kod se ne commita i ne uređuje (Wire Gradle plugin, `Grpc.Tools`).
12. Promjene su samo aditivne: novi broj polja, bez recikliranja i preimenovanja. Podigni `protocol_max`, ažuriraj `docs/PROTOCOL.md`. Tablet mora raditi sa starijim agentom unutar `protocol_min`.
13. Agent validira svaku dolaznu poruku (veličine, rasponi, poznati ID-jevi).

### Vlasništvo podataka
14. Layout, popis PC-a i mrežne integracije (Spotify, SCYDE Hub, Zabbix, vrijeme, WoL) žive **na tabletu**. Agent drži samo stvari vezane uz svoj PC (bindingi, senzori, akcije, zvuk, mediji, OBS, drugi ekran).
15. Akcije koje pokreću aplikacije koriste prenosive reference (`app:<ime>`); putanje su per-PC bindingi na agentu.
16. Tokeni na tabletu: Android Keystore (Tink). Tokeni na PC-u: DPAPI (CurrentUser). Tokeni se nikad ne logiraju.

### Android
17. Boje, fontovi, oblici i animacije **samo** iz `core:designsystem`. Nema hex vrijednosti ni `tween(…)` brojeva u feature modulima.
18. Poštuj `DESIGN.md §7`: bez runtime blura na velikim/animiranim površinama, animiraju se samo `graphicsLayer` svojstva, brze vrijednosti se čitaju u draw fazi, najviše 2 beskonačne animacije na ekranu.
19. Svaka nova komponenta ili ekran: `@Preview` s demo podacima + Roborazzi test. Nakon promjene UI-ja **otvori generirane PNG-ove** i provjeri ih prije nego kažeš da je gotovo.
20. Ništa blokirajuće na main threadu (StrictMode u debugu). `minSdk 30`, `targetSdk 36`, FGS tip `connectedDevice`.
21. Svaki novi ekran registrira se u JankStats/Diagnostics s vlastitim imenom stanja, da `diag` izvještaj pokaže gdje je jank.

### Agent (Windows)
22. Agent radi bez admin prava; sve što traži admina je opcionalna komponenta i agent mora raditi bez nje.
23. Win32 preko **CsWin32** (`NativeMethods.txt`); D3D11/DXGI/Media Foundation preko Vortice. Ručni `DllImport` samo kad CsWin32 ne može.
24. Svaki Windows provider ima sučelje u `Scydebox.Core` i `Demo*` implementaciju. Testovi na `windows-latest` ne smiju ovisiti o GPU-u, audio uređajima ni aktivnoj media sesiji.
25. Vendor-neutralno: GPU load/VRAM preko PDH-a za sve; AMD ADL, NVIDIA NVML i Intel LHM kao dodatni izvori. Enkoder preko Media Foundationa (sam izabere AMD/NVIDIA/Intel hardverski MFT).
26. DPI-aware (PerMonitorV2); touch i prozori u fizičkim pikselima virtualnog desktopa. UIPI ograničenje se prikazuje, ne zaobilazi se.

## Definition of done (svaki PR)
- [ ] CI zelen (Android, .NET Linux, .NET Windows, Studio, gitleaks, CodeQL)
- [ ] Roborazzi PNG-ovi pogledani i usklađeni s `DESIGN.md`
- [ ] Prazna stanja, greške i gubitak veze obrađeni
- [ ] Ništa iz pravila 8 nije završilo u diffu
- [ ] `docs/PROTOCOL.md` / ADR ažurirani ako treba
- [ ] Ako nešto treba potvrditi na hardveru: točne upute za vlasnika ("otvori X, napravi Y, pošalji diag")
