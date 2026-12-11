# SCYDEBOX — design sustav "Obsidian HUD"

> Vizualni jezik tablet appa. Sve komponente žive u `android/core/designsystem`. Nijedan feature modul ne definira vlastite boje, fontove ili animacije: koristi tokene odavde.

---

## 1. Smjer

**Digitalni kokpit modernog auta noću**, ne gaming RGB. Tamno staklo, precizni tanki rubovi, veliki monospace brojevi, jedna akcentna boja koja svijetli samo kad nešto znači. Inspiracija: instrument cluster električnih GT automobila, telemetrija utrka, avionski HUD.

Tri pravila:
1. **Podaci su heroji.** Najveći element na ekranu je uvijek broj ili slika (temperatura, album art), ne dekoracija.
2. **Svjetlo = značenje.** Glow i akcent samo za aktivno stanje, alarm ili ono što se upravo promijenilo. Sve ostalo je mirno.
3. **Brzo prije lijepog.** Ako efekt ruši 60 fps na Mali-G52, efekt ne ide u build (vidi §7).

---

## 2. Ekran i grid

| | Vrijednost |
|---|---|
| Fizički | 1340 × 800 px, landscape, 60 Hz |
| Gustoća | Stvarnu vrijednost prikazuje Diagnostics ekran (i šalje je u `diag` issue). Dizajniraj za najgori slučaj **893 × 533 dp** (density 1,5); na 1,33 dobiješ ~1005 × 601 dp i layout se samo širi |
| Rail (lijevo) | 72 dp |
| Status traka (gore) | 32 dp |
| Rubni padding | 16 dp |
| Razmak (gutter) | 12 dp |
| Deck tile 5×3 | ~140 × 140 dp na 893 dp širine |
| Minimalna touch meta | **64 dp** (tablet je na stolu, na dohvat ruke, prst ne gleda) |
| Canvas grid | 12 stupaca × 6 redova unutar sadržajnog područja |

Orijentacija: landscape je primarna. Portrait se podržava samo za Deck i Media (tablet na stalku uspravno).

---

## 3. Boje

Sve boje su tokeni u `ScydeColors`; nema hex vrijednosti u feature kodu.

### Površine
| Token | Hex | Upotreba |
|---|---|---|
| `void` | `#05060A` | Pozadina appa |
| `base` | `#0B0D12` | Pozadina sadržajnog područja |
| `surface1` | `#11141B` | Paneli, tileovi |
| `surface2` | `#171B24` | Ugniježđeni paneli, input polja |
| `surface3` | `#1F2430` | Pritisnuto stanje |
| `hairline` | `#FFFFFF` @ 7 % | 1 dp rub panela |
| `sheen` | `#FFFFFF` @ 4 % → 0 % | Gradijent na vrhu panela (lažno staklo) |

### Tekst
| Token | Hex | Napomena |
|---|---|---|
| `textPrimary` | `#F3F5F9` | |
| `textSecondary` | `#A4ABBA` | ~8:1 na `surface1` |
| `textTertiary` | `#687083` | Samo labele ≥ 12 sp i veliki brojevi; nije za tijelo teksta |
| `textDisabled` | `#454B59` | |

### Akcent (korisnik bira, zadano Ion)
| Preset | Hex |
|---|---|
| **Ion** (zadano) | `#4FD8FF` |
| Volt | `#C8FF4D` |
| Ember | `#FF7A3C` |
| Plasma | `#9C7BFF` |
| Rosso | `#FF3B4E` |

Na Media ekranu akcent se privremeno izvodi iz album arta (AndroidX Palette, `vibrant` → `lightVibrant` → fallback na preset), s prijelazom od 600 ms.

### Semantika i podaci
| Token | Hex |
|---|---|
| `ok` | `#34D399` |
| `warn` | `#FBBF24` |
| `crit` | `#F43F5E` |
| `heatRamp` (temperature) | 30 °C `#4FD8FF` → 60 °C `#A3E635` → 75 °C `#FBBF24` → 90 °C `#F43F5E` |
| `series` (do 4 linije u grafu) | akcent, `#9C7BFF`, `#FBBF24`, `#A4ABBA` |

Status se nikad ne prikazuje samo bojom: uvijek uz ikonu ili tekst.

---

## 4. Tipografija

- **Geist** (UI) i **Geist Mono** (svi brojevi), oba SIL OFL, bundlana u `res/font`. Varijabilni fontovi, težine 300–700.
- Svi brojevi koji se mijenjaju: Geist Mono ili `fontFeatureSettings = "tnum"`, da znamenke ne plešu.

| Stil | Font | Veličina / težina | Upotreba |
|---|---|---|---|
| `displayXL` | Geist Mono | 72 sp / 300 | Hero brojevi (CPU %, sat u ambient modu) |
| `display` | Geist Mono | 48 sp / 400 | Gauge centar, timer |
| `headline` | Geist | 28 sp / 600 | Naslov pjesme, naslov ekrana |
| `title` | Geist | 20 sp / 600 | Naslovi panela |
| `body` | Geist | 15 sp / 400 | Tekst |
| `label` | Geist | 12 sp / 500, VERZAL, tracking +8 % | HUD labele ("CPU", "VRAM") |
| `micro` | Geist Mono | 11 sp / 500 | Jedinice, timestampovi |

Jezik UI-ja: engleski (zadano) + hrvatski, sve u `strings.xml`.

---

## 5. Oblici, razmaci, dubina

- Radijusi: `sm` 12 dp · `tile` 20 dp · `panel` 28 dp · `pill` pun. Kontinuirani kutovi (squircle) kao jedan custom `Shape` u design systemu.
- Razmaci na mreži od 4 dp: 4 / 8 / 12 / 16 / 24 / 32.
- **Bez Android sjena** (skupe i mutne na tamnom). Dubina = korak površine + 1 dp `hairline` + `sheen` gradijent na vrhu + glow za aktivno stanje.

---

## 6. Pokret

| Token | Spec | Upotreba |
|---|---|---|
| `press` | scale → 0,96, `spring(dampingRatio 0.7, stiffness 900)` | Svaki tap na tile/tipku |
| `toggle` | `spring(0.8, 600)` | Prekidači, stanje tipke |
| `enter` | fade + translateY 8 dp, 220 ms, ease-out-cubic; stagger 30 ms, najviše 6 elemenata | Pojava panela |
| `page` | shared axis X, 280 ms | Promjena ekrana iz raila, stranice decka |
| `data` | tween 500 ms, ease-out-quart, **bez overshoota** | Gauge, brojevi, barovi: podaci se ne smiju "odbijati" |
| `accentShift` | color tween 600 ms | Promjena akcenta iz album arta |
| `holdConfirm` | 800 ms prsten oko tipke | Shutdown, kill procesa, skripte |

- Beskonačne animacije: **najviše 2 istovremeno na ekranu** (npr. vizualizer + "live" puls). Pauziraju se kad ekran nije vidljiv (`LifecycleResumeEffect`).
- Poštuj `ANIMATOR_DURATION_SCALE == 0` i prekidač "Reduce motion" u postavkama appa.
- Haptika: tablet ima spori ERM motor. Kratki tick samo kao opcija; vizualni feedback (press + flash) je primarni.

---

## 7. Efekti i performance pravila (Mali-G52 MC2)

| Efekt | Kako se radi | Zabranjeno |
|---|---|---|
| **Staklo** | `surface1` @ 92 % preko statične "aurora" pozadine, `hairline` rub i `sheen` gradijent | `Modifier.blur`/`RenderEffect` na velikim ili animiranim površinama |
| **Album art backdrop** | Na IO threadu smanji art na 24 × 24 px, nacrtaj preko cijelog ekrana s bilinearnim filtriranjem (izgleda kao blur, košta ~0), + 55 % tamni scrim + grain | Runtime blur pune rezolucije |
| **Aurora pozadina** | 2–3 radijalna gradijenta renderirana jednom u bitmap na 1/4 rezolucije; opcionalno sporo pomicanje (60 s ciklus) samo na Home | Animirani gradijenti preko cijelog ekrana na svakom frameu |
| **Glow** | `drawWithCache { radialGradient(akcent @ 35 % → transparent) }` iza elementa | Sjene, blur |
| **Grain** | 128 × 128 noise PNG, tiled, 3 % opacity, statičan | Proceduralni noise po frameu |
| **Grafovi** | `Canvas` + `drawWithCache`, ponovno korištenje `Path`a, najviše 120 točaka po sparklineu | Nova `Path` alokacija svaki frame |

Opća pravila:
- Animiraj samo `graphicsLayer` svojstva (scale, translation, alpha, rotation), nikad layout.
- Brzo promjenjive vrijednosti čitaj u draw fazi (lambda modifieri), da se ne rekomponira cijelo stablo.
- Overdraw ≤ 2× na većini ekrana (*Developer options → Debug GPU overdraw*).
- **"Lite effects"** prekidač gasi auroru, glow i grain; zadano upaljen ako mjerenje pokaže > 5 % janky frameova.

Skillovi: ako su u Claude Code okruženju instalirani design skillovi (impeccable, emil-design-eng, apple-design, mobile-native, taste-skill, break-ui), koristi ih kao smjernice za kvalitetu, ali ova pravila performansi imaju prednost.

Provjera: Roborazzi PNG-ovi pokazuju izgled, ali ne i brzinu. Svaki efekt iz ove tablice mora se potvrditi JankStats brojkom iz `diag` issuea s pravog tableta prije nego postane zadani.

---

## 8. Komponente (`core/designsystem`)

| Komponenta | Opis | Stanja |
|---|---|---|
| `RailNav` | Lijevi rail, ikone, aktivna stavka s akcentnom crtom i glowom | default, active, badge |
| `StatusStrip` | Gornja traka: sat · `PcSwitcher` · veza (Wi-Fi/USB + ping ms) · ON AIR · broj alarma | connected, usb, degraded, offline |
| `PcSwitcher` | Ime aktivnog PC-a sa strelicom; tap otvara listu uparenih PC-a (online točka, zadnji put viđen, Wake) | single, multiple, switching, none online |
| `UpdateBadge` | Mala točka na Settings ikoni u railu kad je dostupna nova verzija appa ili agenta | app update, agent update |
| `GlassPanel` | Osnovni kontejner (staklo iz §7) | default, highlighted, alert |
| `HudLabel` | VERZAL mikro labela | |
| `DeckTile` | Ikona, naziv, opcionalna live vrijednost, prsten za hold-to-confirm, badge | idle, pressed, on, off, running, error, disabled, edit |
| `Dial` | Kružni slider s kvačicama (detents), centralna vrijednost | idle, dragging, disabled |
| `RingGauge` | Luk od 270°, boja iz `heatRamp`, veliki broj u sredini, jedinica | normal, warn, crit, stale |
| `BarMeter` | Vertikalni barovi (jezgre CPU-a, frekvencije) | |
| `Sparkline` / `AreaChart` | Linija + gradijentna ispuna, opcionalna os | live, paused, stale |
| `NowPlayingCard` | Compact (widget) i expanded (Media ekran) | playing, paused, no media |
| `Scrubber` | Progres pjesme s drag seekom | |
| `SpectrumBars` | 32 trake, zrcaljene | active, silent |
| `AlertBanner` | Gornji banner (prag, Claude Code prompt, webhook) | info, warn, crit, approval |
| `ApprovalCard` | Claude Code: alat, naredba, cwd, Allow / Deny / Reply | pending, sent, expired |
| `StatusPill` | Online/offline/warn s ikonom i tekstom | |
| `WidgetFrame` | Okvir widgeta na Canvasu; u edit modu ručke za resize i outline | view, edit, dragging |
| `Skeleton` | Statični blokovi `surface2` (bez shimmera) | |
| `DiagnosticsPanel` | Jank po ekranu, memorija, latencija veze i drugog ekrana, verzije appa i agenta; gumb "Prijavi" (sanirani GitHub issue) | idle, collecting, ready |
| `EmptyState` / `ErrorState` | Ikona, jedna rečenica, jedna akcija | |

Ikone: Lucide (ISC) kao osnovni set, ikone aplikacija dolaze s agenta (izvađene iz `.exe`). Stroke 1,75 dp, veličine 20 / 24 / 32 / 48 dp.

---

## 9. Ekrani

### Struktura
```
┌────┬───────────────────────────────────────────────────────────────┐
│    │ 21:47 · DESK-PC ▾ · ⟂ USB 3 ms         ● ON AIR   ⚠ 1          │ ← StatusStrip 32dp
│ ⌂  ├───────────────────────────────────────────────────────────────┤
│ ▦  │                                                               │
│ ◔  │                     sadržaj ekrana                            │
│ ♫  │                                                               │
│ ▭  │                                                               │
│    │                                                               │
│ ⚙  │                                                               │
└────┴───────────────────────────────────────────────────────────────┘
 Rail 72dp: Home · Deck · Vitals · Media · Display ··· Settings
```

### Home (Canvas)
```
┌──────────────────────────┬─────────────────┬────────────────────────┐
│  21:47                   │  CPU      GPU    │  ▶ Now playing         │
│  četvrtak, 11. 12.       │  ◔ 34 %   ◔ 61 % │  [art] Naslov          │
│  Zagreb 3° ☁             │  52 °C    67 °C  │        Izvođač  ━━━○── │
├──────────────────────────┴─────────────────┼────────────────────────┤
│  Deck mini (2×4 omiljene tipke)            │  Claude Code: 2 sesije  │
│  [OBS] [MIC] [RDP] [SNAP] ...              │  ⚠ Allow `npm test`?    │
├────────────────────────────────────────────┴────────────────────────┤
│  NET ↓ 42 Mb/s ↑ 3 Mb/s ~~~~~~~~~~     PING gw 2ms · 1.1.1.1 9ms    │
└─────────────────────────────────────────────────────────────────────┘
```
Widgeti se slažu na 12 × 6 gridu; korisnik slaže stranice u edit modu ili Studiju.

### Deck
- Grid tipki (zadano 5 × 3), točkice stranica dolje, čip profila gore desno ("AUTO · DaVinci Resolve" ili "MANUAL").
- Opcionalni red od 4 `Dial`a ispod 2 reda tipki (Stream Deck+ raspored).
- Tipke za glasnoću na tabletu mijenjaju stranicu.

### Vitals
- Hero red: dva `RingGauge` (CPU, GPU) s temperaturom i snagom ispod.
- Srednji red: RAM bar, mreža `AreaChart`, diskovi.
- Desni stupac: top procesi (hold-to-kill), ping board.
- Kad igra radi: FPS kartica (FPS, 1 % low, frametime graf) zamijeni mrežu.

### Media
- Backdrop: zamućeni album art (trik iz §7).
- Lijevo album art 320 dp s glowom u boji palete; desno naslov (`headline`), izvođač, `Scrubber`, kontrole (play 88 dp, ostale 64 dp), like, shuffle, repeat, izlazni uređaj.
- Dolje: queue (horizontalni red) ili `SpectrumBars` (prekidač).

### Display (drugi ekran)
- Video preko cijelog ekrana, bez raila i status trake.
- Mali poluprozirni "handle" u kutu (kut po izboru) otvara overlay: Exit · Touch/Mouse način · Latency HUD · Kvaliteta.

### Stanja cijelog appa
| Stanje | Prikaz |
|---|---|
| PC spava / nedostupan | Puni ekran: zadnji put viđen, veliki **Wake** (WoL), sat; ako je upareno više PC-a, lista s Wake gumbom za svaki |
| Nijedan PC nije spojen | Ekrani koji ovise o PC-u pokazuju stanje gore; Home widgeti koji rade s tableta (Spotify, vrijeme, SCYDE Hub, Zabbix, timeri) rade normalno |
| Agent je stariji od appa | Banner "Agent na DESK-PC je star" + gumb **Ažuriraj agenta**; funkcije koje stari agent ne podržava su sive s objašnjenjem |
| Veza degradirana | `StatusStrip` žut, podaci stariji od 5 s dobivaju 50 % opacity i oznaku "stale" |
| Ambient (neaktivnost) | Veliki sat (`displayXL`), datum, vrijeme, mini now playing; svjetlina 20 % |
| Pairing | QR tražilo s animiranim kutovima + ručni unos IP-a |

---

## 10. Brand

- Wordmark: `SCYDEBOX` u Geist Mono, verzal, tracking +12 %.
- Ikona appa: zaobljeni kvadrat u `void` boji, tanka izometrijska kocka (outline) u gradijentu akcenta Ion → Plasma.
- Splash: samo wordmark na `void`, bez animacije duže od 400 ms.
