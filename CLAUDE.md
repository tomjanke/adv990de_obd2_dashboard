# OBD Dashboard — Projekt-Instruktionen

> Diese Datei wird automatisch in jeder Claude-Code-Session in diesem Repo geladen. Sie definiert verbindliche Konventionen für Code und vor allem für UI/UX-Entscheidungen.

**Bereichsregeln (2026-12-22):** Regeln zu einzelnen Bereichen stehen in `.claude/rules/*.md` und laden erst, wenn eine passende Datei mit Read, Write oder Edit (oder `cat`/`head` auf eine Datei) angefasst wird — **nicht** bei Grep oder `sed` und nicht bei einer reinen Frage. Bei Arbeit an einem Bereich ohne solches Lesen (Planen, Erklären, Suchen) die genannte Regeldatei selbst lesen. In `CLAUDE.md` bleiben je Bereich die Überschrift, der Verweis und was immer gilt; neue Regeln eines Bereichs kommen in seine Regeldatei. **Immer gültig:** das Fahrzeug wird nur gelesen (nie Modus 04).

**Chronik ausgelagert (2026-12-22):** Messungen, Testläufe, Grenzen der Prüfung, Test-Fallen und der Verlauf je Abschnitt stehen wörtlich in `docs/claude-history/feature-chronik.md`, **unter derselben Überschrift wie hier**. Vor Änderungen an einem Bereich und vor Tests dazu dort den Abschnitt lesen. Neue Belege und Chronik dorthin schreiben, hier nur Regeln, Verträge und Verhalten.

## Projekt-Kontext

Android-App zur OBD2-Live-Diagnose. Single-Module (`app/`), Kotlin 2.4.21 (built-in Kotlin von AGP 9.5), Jetpack Compose (Material 3), Hilt, Room, minSdk 26 / targetSdk 37 / compileSdk 37.1. Architektur-Highlights stehen in `README.md` und im Auto-Memory.

**Paketname (umbenannt am 2026-11-03, Auftrag des Nutzers für die geplante Veröffentlichung):** `de.adv990de.obd2` — Namespace, `applicationId` (Debug: `.debug`), Verzeichnisse und Room-Schemaordner (`app/schemas/de.adv990de.obd2.data.db.AppDatabase/`); vor der Veröffentlichung hieß er anders. Für Android ist eine ältere Installation unter dem früheren Paketnamen **eine andere App**: sie wird nicht aktualisiert, sondern bleibt mit ihren eigenen Daten daneben stehen (Fahrten, Logbuch, Einstellungen, Tankzähler gehen nicht über; das Logbuch lässt sich per CSV-Export und -Import mitnehmen, die Fahrten per CSV-Export und, seit der Funktion „Fahrten importieren“ (s. dort), auch per Import). Die historischen Pläne (im internen Ordner, s. u.) nennen weiter den alten Namen — sie sind Aufzeichnungen, keine Anleitungen. Die DataStore-Schlüssel, Datenbank- und Dateinamen, Kanal-IDs und Splash-Theme-Namen hängen nicht am Paket und blieben unverändert.

**Interne Unterlagen (ausgelagert am 2026-11-03, Auftrag des Nutzers für die geplante Veröffentlichung):** Pläne, Spezifikationen, QS-Bericht, Entscheidungsprotokoll und Fahrtauswertungen samt ihren Analyse-Skripten liegen nicht mehr im Repository, sondern im Geschwisterordner `../android_obd2_internal` — ein eigenes Git-Repository, **seit 2026-11-04 mit einem PRIVATEN GitHub-Remote** (`origin` = `tomjanke/adv990de_obd2_dashboard_internal`; vorher bewusst ohne Remote, damit nichts versehentlich hochgeladen wird — es bleibt privat und wird **nie öffentlich geschaltet**). Autor, Committer und Tagger aller Commits und Tags sind `adv990de` (im internen Ordner ist die Git-Identität wie hier lokal gesetzt), und in allen Dateien der ganzen Historie sind der frühere Paketname, Home-Pfade, der Keystore-Name, die Firmenadresse und der Klarname durch Platzhalter ersetzt (`de.adv990de.obd2`, `/Users/<user>`, `<name>.jks`, `<old-address>`, „der Projektinhaber“, `<old-company>`). **Folge:** die Prozedur-Skripte dort (`procedures/history-rewrite/`, `procedures/publish-public/`) sind **Aufzeichnungen mit Platzhaltern und lassen sich nicht erneut ausführen**. **Seit 2026-11-08 laden sie die Muster aus `local/forbidden-terms.txt` des Repositorys `android_obd2` (dieselbe untrackte Datei wie beim `ForbiddenTermsTest`, aber Syntax von `grep -E`, nicht Java; gemeinsamer Code `procedures/lib/forbidden-terms.sh` im internen Ordner) und brechen ohne brauchbare Datei mit Fehler ab, bevor sie etwas tun**; die Klarname-Prüfungen von `verify-rewrite.sh` brauchen eine zweite Datei `local/forbidden-name-terms.txt`. Der interne Ordner ist ein **anderes Repository als dieses**: Änderungen dort und hier werden getrennt committet und gepusht. In dieser Datei, im README, in den Release Notes und in Quelltext-Kommentaren heißt der Ordner **`<intern>`**: `<intern>/qa/2026-10-12-decisions.md` ist die Datei `qa/2026-10-12-decisions.md` dort. **Im Repository bleiben** `docs/qa/coverage.md` und `docs/qa/2026-10-19-battery-baseline.md` (Tests und ein öffentliches Skript lesen sie; die Basis nennt nur Daten, nie Uhrzeiten), `docs/ideas/` und `docs/licenses/`. **Neue Pläne und Spezifikationen** — auch die der Superpowers-Skills — gehören in den internen Ordner: die Ordner `plans/` und `superpowers/` unter `docs/` stehen in der `.gitignore`, `RepositoryHygieneTest` hält fest, dass nichts davon getrackt ist, dass kein Dokument mehr auf die alten Pfade zeigt und dass `docs/qa/` nur diese zwei Dateien hat (neue Auswertungen von Fahrten kommen in den internen Ordner). Wer die ausgelagerten Dokumente lesen will (z. B. „Protokoll Punkt 69“), liest sie im internen Ordner.

**README-Dateien (seit 2026-11-03, Auftrag des Nutzers: „eine kurze, prägnante Readme in deutsch und englisch und dann eine ausführliche Readme in englisch und deutsch“):** `README.md` ist die **Kurzfassung** (Englisch zuerst, Deutsch darunter, **ohne Versionsangabe**), `docs/README.en.md` und `docs/README.de.md` sind die **ausführlichen Fassungen** (Version, Befehle, Testzahlen, Berechtigungen, Architektur, Lizenzabschnitt). **„Das README“ in dieser Datei meint, wo nicht anders gesagt, die beiden ausführlichen Fassungen**; was für beide gilt (Version, Testzahl, Ziel-SDK, Befehle, Dateinamen), steht in beiden. Einzelheiten und Grenzen: Abschnitt „Dateien für das öffentliche Repository“, Punkt „Drei READMEs“. **KI-Hinweis (2026-11-03, Auftrag des Nutzers: „bitte den KI-Hinweis in meine Readme mit aufnehmen“):** alle drei READMEs tragen den Punkt „Mit KI-Hilfe entstanden“ bzw. „Written with AI assistance“ (Kurzfassung in beiden Sprachen, bei den ausführlichen unter „Auf einen Blick“ bzw. „At a glance“): der Großteil des Codes, der Tests und der Dokumentation entstand mit Claude (Anthropic) in Claude Code; Anforderungen, Entscheidungen und die Erprobung am Motorrad stammen vom Nutzer; automatische Tests und die Prüfungen der KI ersetzen keine unabhängige Durchsicht. **Der Wortlaut ist mein Entwurf** (vom Nutzer nicht gegengelesen; „Großteil“ nach dem Vorbild des Auftrags, nicht gemessen). `ReadmeFilesTest` hält den Punkt in allen vier Teilen fest. „Funktionen“ ist jetzt in Gruppen (Dashboard, Fahrzeug, Logbuch, Fahrten und Tracks, Daten und Einstellungen) mit kurzen Punkten gegliedert, ohne „seit x.y.z“-Marker und ohne Messwerte. **Die Einzelheiten stehen weiter hier in CLAUDE.md und in `docs/claude-history/`** — nicht ins README zurückkopieren. Eine ausführliche spanische Fassung gibt es nicht (bewusst gestrichen, die Kurzfassung hat einen spanischen Teil).
**Name und Zweck (seit 2026-11-03, Auftrag des Nutzers: „OBD2 Monitor“ und „OBD2 diagnostic app“ sollen „OBD Dashboard“ oder ähnlich heißen, und README und About sollen klar sagen, dass er die App in erster Linie für seine KTM Adventure 990 geschrieben hat, um Fahrt- und OBD-Daten anzuzeigen; Entscheidungen des Nutzers: Name „OBD Dashboard“, Umfang „Texte und App-Name“):** das Projekt heißt **OBD Dashboard**. **In der App:** `app_name` (Zeile „Name“ der App-Info) und `app_label` (Launcher) lauten in allen drei Sprachen „OBD Dashboard“, der Debug-Build heißt „OBD Dashboard Debug“. **Texte:** die drei READMEs, `NOTICE`, der Titel dieser Datei und der About-Text bei GitHub: „OBD Dashboard — an Android dashboard for ride and OBD data, written for the KTM 990 Adventure. Live RPM, speed, temperatures, voltage, gear and fuel gauge via a classic-Bluetooth ELM327 adapter; Jetpack Compose.“ mit den Themen `dashboard`, `motorcycle`, `ktm` und `ktm-990-adventure` zusätzlich zu den bisherigen (gesetzt mit `gh repo edit`, nicht im Repository; dasselbe steht im Skript `publish-public.sh` des internen Ordners). **Nicht umbenannt** (Kennungen, nicht der Name, den ein Mensch liest): die Theme-Namen `Theme.OBD2Monitor…` (der System-Splash speichert sie app-weit, nie umbenennen), der Gradle-Projektname `OBD2Monitor` (`settings.gradle.kts`) und der User-Agent der Wetterabfrage (`OBD2Monitor/<Version>`); die historischen Einträge der `RELEASE_NOTES.md` behalten die Namen von damals. **Das Motorrad:** die READMEs nennen die **KTM 990 Adventure** (so habe ich es geschrieben; der Nutzer schrieb „KTM Adventure 990“, Baujahr und Variante nenne ich nicht, weil ich sie nicht weiß) und sagen deutlich, dass die App nur an diesem einen Motorrad mit einem Adapter (MWT_OBD2) erprobt ist und an anderen Fahrzeugen vielleicht läuft; „Namen und Marken“ nennt KTM und 990 Adventure als Namen des Herstellers und des Motorrads, ohne Verbindung zu KTM. Das ist eine Abkehr von der früheren Neutralisierung der Marke in einem Test-Fixture (die Daten stammten aus einer echten Datei des Nutzers; dort steht im Baum weiter „Motorrad“, in der Historie der alte Text): der Nutzer will die KTM jetzt öffentlich nennen. **Nicht recherchiert:** ob „OBD Dashboard“ mit einer fremden Marke kollidiert (offen, gehört zum Store-Titel; für den alten Namen galt dasselbe).


---

## UI/UX Design-Profil

**Aesthetic Direction: racing-monitor + premium + utility**
**Referenz-App: [DMD²](https://www.dmdnavigation.com/dmd2-app/) (Drive Mode Dashboard 2 von Thork Racing)**

Diese drei Worte sind **gleichberechtigt** — verletze keines davon:
- **racing-monitor** — Glanceable, Cockpit-Feeling, große Zahlen, Performance-Vibe (nicht Toy-Racing)
- **premium** — Refined Typografie, durchdachte Spacings, harte Kanten erlaubt aber nie billig
- **utility** — Daten zuerst, Deko zuletzt; jede Pixel-Entscheidung muss Funktion rechtfertigen können

### Design-Prinzipien (Top-Down)

1. **Glanceability First.** Der Fahrer schaut max. 0.5 s aufs Display. Primäre Werte müssen ohne Lesen erfassbar sein — Größe + Position + Farbe transportieren Bedeutung, nicht Text.
2. **Die drei Cockpit-Farbschemata (Blau/Amber/Grün) sind dark-only.** Keine Light-Variante für diese drei — Ambient-Light-Probleme im Auto/Motorrad bei Tag lösen sie über *Kontrast*, nicht über Helligkeit. Background ist immer fast-schwarz mit Farbhauch (`#050D1A` Blau, `#110A02` Amber, `#030F08` Grün — siehe `ui/theme/ColorSchemes.kt`). **Korrektur (2026-09-23):** Das gilt NUR für diese drei Cockpit-Schemata, nicht für die App insgesamt — das „Default"-Farbschema (M3-Standardfarben, keines der drei Cockpit-Schemata) bietet bewusst zusätzlich Hell/Dunkel/System zur Wahl (`AppPreferences.THEME_LIGHT`/`THEME_DARK`/`THEME_SYSTEM`, s. `SettingsComponents.kt`/`MainActivity.kt`) — Light Mode ist dort eine unterstützte, reguläre Option, kein Fehler.
3. **Tabular Numerals immer.** Wo Zahlen sich ändern (RPM, Speed, Temp, alle Sensorwerte), MUSS die Schrift `fontFeatureSettings = "tnum"` setzen. **IBM Plex Mono** ist als Live-Wert-Schrift in `R.font.ibm_plex_mono_{regular,medium,bold}` geladen; verwenden über `LiveValueText` Composable (`ui/components/LiveValueText.kt`) oder `TextStyle.asLiveValue()` Extension (`ui/theme/AppTypography.kt`). Space Grotesk bleibt für UI-Text (Labels, Body, Headlines).
4. **Glove-Friendly Tap-Targets.** Minimum 56 dp × 56 dp für jeden Touch (seit v1.24.8 von `AppTheme` für alle Material-Komponenten erzwungen, s. „Touch-Ziele und Barrierefreiheit“). Bei Settings-Listen mind. 64 dp Zeilenhöhe. Keine Swipe-Only-Gesten an kritischen Stellen (DMD2-Regel: „avoid swipes while wearing gloves"); Swipe-to-Delete gibt es nur **zusätzlich** zum sichtbaren Papierkorb-Button (s. „Lösch-Vertrag").
5. **Information Density ≥ Decoration.** Karte ohne Daten ist verloren. Wenn ein Tile leerer Raum ist, dann mit Absicht (Atemraum), nicht aus Faulheit.

### Color & Theme

Drei vorhandene Themes (`blueColorScheme`, `amberColorScheme`, `greenColorScheme`) → vom User wählbar in Settings. Beim Bauen neuer Screens **nur** über `MaterialTheme.colorScheme.*` zugreifen — **niemals** hardcoded `Color(0xFF…)` außerhalb der Theme-Datei.

| Semantik | Token | Beispielwert (Blue Scheme) |
|---|---|---|
| App-Hintergrund | `background` | `#050D1A` |
| Tile-Hintergrund | `surface` | `#0A1628` |
| Tile-Hintergrund (akzentuiert) | `surfaceVariant` | `#0D2035` |
| Primärer Live-Wert | `primary` | `#38BDF8` (cyan) |
| Sekundär (Labels, Sub-Werte) | `onSurfaceVariant` | `#9DC5D6` |
| Outline (Hairlines) | `outline` | `#3D6070` |

**Statusfarben (cross-theme, immer gleich):** definiert in `ui/theme/StatusColors.kt` — nicht hardcoded inline!
- `StatusColors.Warning` (`#EAB308`, Tailwind Yellow 500 — **Korrektur 2026-09-28**, User-Wunsch nach kräftigerem Gelb, vorher `#F59E0B`/Amber 500) — non-blocking Caution (Coolant zu heiß, Voltage niedrig, Bluetooth schwach). **Als TEXT oder Akzent auf einer Fläche immer über `StatusColors.warningOn(surface)`** (seit v1.24.6, B28): auf hellen Flächen (Leuchtdichte > 0,5, das helle Default-Schema) liefert das `WarningOnLight` (`#A16207`, Tailwind Yellow 700, ≈ 4,9:1) statt des kräftigen Gelbs, das dort nur 1,87:1 hat; auf den dunklen Cockpit-Schemata bleibt es `Warning`. Punkte und Balken in den dokumentierten Ampel-Ausnahmen behalten das kräftige Gelb.
- `StatusColors.Critical` (`#EF4444`, Tailwind Red 500) — Redline, Fault, harter Limit-Treffer
- OK / Verbunden: `MaterialTheme.colorScheme.tertiary` (per-Theme getönt — bewusst nicht fixe Farbe, da OK kein Alarm-Signal ist)
- `StatusColors.TrafficLightGreen` (`#22C55E`, Tailwind Green 500) — **nur** das feste Grün der unten dokumentierten Ausnahmen (Bluetooth-Dot, Öl-Temperatur-Balken und Tankanzeige als Rot/Gelb/Grün-Ampel, Neutral-Anzeige „N“ der Ganganzeige), **kein** allgemeines OK-Grün
- Form-Validation / Empty-State-Error-Texte: `MaterialTheme.colorScheme.error` (M3-Standard, andere Semantik als Dashboard-Critical)

**Dokumentierte Ausnahme — Bluetooth-Verbindungs-Dot (Stand 2026-09-23, Nutzerwunsch):** Der
Verbindungsstatus-Dot im Dashboard (neben dem Bluetooth-Icon, `ConnectionIndicator` in `ConnectionIndicator.kt`, eingehängt in `DashboardScreen.kt`) nutzt
entgegen der obigen Regel eine klassische Rot/Gelb/Grün-Ampel-Semantik statt theme-getönter
Non-Alarm-Farben: `connectionDotColor()` (`ui/dashboard/DashboardStatusDot.kt`) liefert `Ok` →
`StatusColors.TrafficLightGreen` (`#22C55E`, Tailwind Green 500 — seit 2026-09-27 benannte Konstante
statt Inline-Literal, geteilt mit dem Öl-Temperatur-Balken unten), `Connecting` → `#EAB308`
(Tailwind Yellow 500), `Critical` weiterhin `StatusColors.Critical`. Gilt **nur** für diesen einen
Dot — `StatusDot()`s neuer optionaler `color`-Parameter ist ein Override; ohne ihn behält die
Komponente ihre bisherige, nicht-alarmierte Standardfarbgebung für jede andere Verwendung.

**Dokumentierte Ausnahme — Öl-Temperatur-Balken (Stand 2026-09-27, Nutzerwunsch):** Der
simulierte Öl-Temperatur-Balken unter der RPM-Segmentanzeige (`OilTemperatureBarStrip` in
`ui/dashboard/OilTemperatureBarStrip.kt`) nutzt **invertierte** Rot/Gelb/Grün-Semantik statt der
üblichen App-Farb-Logik: Rot = zu kalt (≤75 °C), nicht gefährlich/heiß. `oilBarColor()`
(`ui/dashboard/OilTemperatureBar.kt`) liefert den Zustand, `oilBarStripColor()`
(`RpmBarLogic.kt`, reine Funktion, JVM-getestet) ordnet ihm die Farbe zu:
- `Red` (≤75 °C) → `StatusColors.Critical` (Rot)
- `Yellow` (>75 °C, unter dem Grün-Schwellwert) → `StatusColors.Warning` (Gelb)
- `Green` (>80 °C **ununterbrochen für 10 Minuten**, mit Hysterese-Zone 79–80 °C und Entprellen von Einbrüchen ≤ 78 °C um 120 s, s. u.) → `StatusColors.TrafficLightGreen` (`#22C55E`, dasselbe Grün wie der Bluetooth-Dot oben)

Die invertierte Semantik ist inhaltlich korrekt (ein kalter Motor braucht längere Aufwärm-Zeit,
nicht als Alarm sondern als Hilfe-Info) und vom User bestätigt. Alle drei Farben sind benannte
`StatusColors`-Tokens; keine Hardcoded-Werte im Composable. Hysterese-Details: `GREEN_ENTER_THRESHOLD_C = 80 °C`,
`GREEN_RESET_THRESHOLD_C = 78 °C`, `GREEN_HOLD_MS = 10 min`, `RESET_DEBOUNCE_MS = 120 s` — die Zone 79–80 °C hält den
Timer unverändert (verhindert Thermostat-Pendeln) und unterbricht einen laufenden Einbruch; ein Einbruch (≤ 78 °C bei laufendem Timer) setzt den Timer erst zurück,
wenn er **120 s ununterbrochen** anhält (seit 2026-10-12, s. „Entprellen des Resets“ unten); bei ≤ 75 °C (Rot) gilt sofort der Reset.

**Dokumentierte Ausnahme — Tankanzeige (Stand 2026-10-15, Nutzerwunsch):** Der Balken der virtuellen Tankanzeige (`FuelGauge`, s. „Tankanzeige“ unten) nutzt die
klassische Rot/Gelb/Grün-Ampel mit der **üblichen** Semantik (voll = Grün, wenig = Rot), nicht die invertierte des Öl-Balkens: 5–10 leuchtende Segmente → `StatusColors.TrafficLightGreen`, 3–4 →
`StatusColors.Warning`, 2 → `StatusColors.Critical`, 1 `Critical` blinkend. Die Zuordnung steckt in `fuelBarColor()` (`ui/components/FuelGauge.kt`, reine Funktion,
JVM-getestet), die Stufen in `fuelLevelForSegments()` / `fuelLevel()` (`fuel/FuelGauge.kt`). Das feste Ampel-Grün, nicht Theme-`tertiary`, aus demselben Grund wie beim Öl-Balken (nur im grünen
Cockpit-Schema ist `tertiary` grün); das Symbol links bleibt neutral (`onSurfaceVariant`), die Farbe trägt allein der Balken.

**Dokumentierte Ausnahme — Lade-/Entlade-Balken der Spannungs-Kachel (Stand 2026-10-19, Nutzerwunsch):** Der senkrechte Balken in der Spannungs-Kachel (`VoltageGauge`, s. „Lade-/Entlade-Balken“) nutzt wie Tankanzeige und Ölbalken das **feste** Ampel-Farbtrio: `StatusColors.TrafficLightGreen` (lädt, ≥ 13,3 V), `StatusColors.Warning` (lädt kaum, 12,7 bis < 13,3 V), `StatusColors.Critical` (entlädt, < 12,7 V) — Theme-`tertiary` scheidet aus demselben Grund aus (nur im grünen Cockpit-Schema grün). Die Zuordnung steckt in `voltageGaugeColor()` (reine Funktion, JVM-getestet). **Rot heißt hier „die Batterie wird entladen“, nicht „Gefahr“:** im Stand mit Lüfter (Median 12,3 V bei 90 °C) ist der Balken rot, obwohl alles normal ist; die Spannungs-Alarme bleiben davon unabhängig. Der Balken behält wie die übrigen Ampel-Balken das kräftige Gelb: auf dem hellen Standard-Schema hat es gegen die Fläche nur 1,87:1 (wie bei der Tankanzeige akzeptiert).

**Dokumentierte Ausnahme — Neutral-Anzeige „N“ in der Ganganzeige (Stand 2026-10-04, Nutzerwunsch):**
Steht das Fahrzeug und läuft der Motor, zeigt die Gang-Box neben dem RPM-Balken (s. „RPM-Balken“) ein
**grünes „N“** statt des „–“. Das Grün ist in jedem Farbschema `StatusColors.TrafficLightGreen`
(`#22C55E`, dasselbe wie Bluetooth-Dot und Öl-Balken) — wie die grüne Leerlauf-Kontrollleuchte am
Motorrad; Theme-`tertiary` scheidet aus, weil es nur im grünen Cockpit-Schema grün ist. Die
Farbzuordnung steckt in `gearBoxColor()` (`ui/dashboard/RpmBarLogic.kt`, reine Funktion,
JVM-getestet). Kontrast: auf den drei dunklen Cockpit-Schemata ≈ 8:1; auf dem hellen Default-Schema
nur ≈ 2,3:1, dort wegen der großen Ziffer (53 sp) und der gesättigten Farbe aber klar lesbar
(Screenshot-Prüfung auf dem Pixel 8 Pro, 2026-10-04). Falls das je bemängelt wird: dunkleres Grün für
helle Oberflächen (z. B. `#15803D`, ≈ 5:1) als zweiter Token.

**Dokumentierte Ausnahme — Marke „Nachfahren“ am Track-Symbol (Stand 2026-12-12, Phase 5, meine Auslegung, nicht eigens bestellt):** die grüne Eckmarke (Punkt mit Dreieck) am Track-Symbol im Kopf des Dashboards nutzt `StatusColors.TrafficLightGreen`, dasselbe feste Ampel-Grün wie Bluetooth-Punkt und Neutral-Anzeige; Theme-`tertiary` scheidet aus demselben Grund aus. Die rote Marke bei laufender Aufzeichnung ist `StatusColors.Critical`.

**Dokumentierte M3-Abweichung — Hintergrund der Navigationsleiste (Stand 2026-09-27):** Die
`NavigationBar` in `ui/components/BottomNav.kt` setzt `containerColor = MaterialTheme.colorScheme.surface`
statt des Material3-1.4.0-Defaults `surfaceContainer` (die Default-Tonal-Elevation ist dort 0 dp —
beides per `javap` im Material3-1.4.0-AAR geprüft). Die `AmbientStatusRow`, die die
Leiste während der Fahrt ersetzt, ist eine `surface`-Fläche — mit dem Default gäbe es beim
`AnimatedContent`-Wechsel einen Farbsprung.
Nebenwirkung im Default-Farbschema:
dort sind `surface` und `background` gleich, die Leiste hebt sich nur noch über die Trennlinie ab.

**Dokumentierte M3-Abweichungen — Phase 2 „Cockpit-Feinschliff“ (Stand 2026-12-12, Auftrag des Nutzers, Spec `<intern>/superpowers/specs/2026-12-06-app-redesign-cockpit-pro-design.md` samt den Entscheidungen 6 bis 9, Plan `<intern>/superpowers/plans/2026-12-12-redesign-phase2-cockpit-polish.md`):** (1) **Alle Formen sind eckig:** `AppTheme` setzt `shapes = CockpitShapes` (`ui/theme/CockpitShapes.kt`, fünf Rundungen mit 0 dp; **`RoundedCornerShape(0.dp)` statt `RectangleShape`, weil Material3 1.5.0 für `Shapes` und `itemShape(baseShape)` eine `CornerBasedShape` verlangt**, pixelgleich eckig); damit werden Chips, der Knopf „Eintrag“, Karten, Menüs, Snackbar, Bottom Sheet und Datumsdialog ohne Eingriff an der Aufrufstelle eckig — **Schalter (Switch), Symbolknöpfe und Badges haben in Material feste Rundungen und bleiben rund** (Entscheidung des Nutzers). Ausnahmen: der Knopf „Eintrag“ bleibt **gefüllt** wie vorher. (2) **Haarlinien überall in `outline`** (Entscheidung des Nutzers): `AppHorizontalDivider`/`AppVerticalDivider` (`ui/components/Hairlines.kt`, 1 dp) ersetzen jeden `HorizontalDivider`/`VerticalDivider` (58 Stellen; `DividerSourceTest`), Kopfleisten (`AppTopBar`, Linie am unteren Rand per `drawWithContent`, **über** dem Inhalt: `drawBehind` läge hinter der Fläche der Leiste; gleiche Höhe wie Materials `TopAppBar`, `TopBarSourceTest`), die Linie über der Leiste und über der `AmbientStatusRow`, Dialoge, Auswahl-Chips (`appFilterChipBorder`: ungewählt 1 dp `outline`, gewählt kein Rand — Material nähme `outlineVariant`) und Segmente. **`outlineVariant` bleibt die Kachelfuge des Dashboards** (und bis Phase 5 der 0,5-dp-Rahmen des Roadbook-HUD; `OutlineVariantSourceTest` führt beide mit Grund). (3) **Leiste: Linie statt Pille:** der Indikator von `NavigationBarItem` ist transparent (`NavigationBarItemDefaults.colors(indicatorColor = Transparent)`), der gewählte Punkt trägt oben eine **3 dp** hohe Linie in `primary` über die ganze Breite seiner Zelle (`NAV_INDICATOR_HEIGHT`, `Modifier.selectedLine` per `drawBehind`); „Beenden“ (kein Navigationsziel) bekommt nie eine; Höhe 64 dp und Gleichheit mit der Statuszeile bleiben. Farben von Symbol und Text des gewählten Punkts sind die Material-Standardwerte (`onSecondaryContainer`/`secondary`), nicht auf `primary` umgestellt. (4) **Segmente ohne Häkchen:** `AppSegmentedButton` (`ui/components/`) = Materials `SegmentedButton` mit `itemShape(index, count, baseShape = SquareCorners)`, leerem `icon`-Slot und mindestens 56 dp; **allein die Füllung (`secondaryContainer`) zeigt die Auswahl** (Entscheidung des Nutzers, gilt für alle Segmentzeilen einschließlich `ChoiceSetting` und der Farbschema-Wahl); `SegmentedButtonSourceTest` verbietet die rohen Aufrufe. `ColorSchemesTest` hält den Kontrast gewählt/ungewählt fest: Cockpit-Schemata ≥ 1,5:1, **Standard-Schema hell und dunkel ≥ 1,2:1 (meine Schwelle, nicht aus der Spec)**, dazu `outline` gegen `surface` ≥ 2:1 in den drei Cockpit-Schemata. (5) **Dialoge:** `AppAlertDialog` (`ui/components/AppAlertDialog.kt`) = Materials `AlertDialog` mit eckiger Form und **1-dp-Rand in `outline`** (Material kennt keinen Rand; er sitzt am äußeren Rahmen des Dialogfensters, der genau so groß ist wie die Fläche), `ProvideMinTouchTarget` einmal in jedem Slot (der Aufrufer setzt es nicht mehr; die alten Aufrufe tragen es noch, harmlos), der **Text scrollt** (`scrollableText`, Standard an; **aus** für `SessionDetailDialog`, der selbst scrollt — verschachteltes Scrollen mit unbegrenzter Höhe wäre ein Fehler; **Materials `AlertDialog` scrollt seinen Text nicht von selbst**); 16 Aufrufe umgestellt, `DialogSourceTest` verbietet den rohen `AlertDialog(`. `ModalBottomSheet` (Slot-Auswahl, Tracks) und `DatePickerDialog` erben nur die eckigen Formen. (6) **Symbolgrößen:** `IconSizeSourceTest` hält fest, dass jede feste `Icon`-Größe 20/24/32/48 dp ist (Größen über benannte Konstanten sieht der Test nicht; die Ölkanne ist ein `Image` und ausgenommen).

**Dokumentierte M3-Abweichungen — Einstellungsseite (Stand 2026-12-11, Phase 3 der Neugestaltung, s. „Einstellungen: Struktur“):** (1) Die zwei Spalten und die Liste→Detail-Ansicht sind ein **eigener Host** (`SettingsHost`), kein M3-`ListDetailPaneScaffold`/`NavigableListDetailPaneScaffold`; die 600 dp sind **von Hand** nach der Fensterbreite entschieden (derselbe Wert wie im Logbuch). (2) Die gewählte Kategoriezeile trägt `secondaryContainer` **plus** einen 4 dp breiten `primary`-Streifen am Anfang (M3 kennt nur die Fläche; der Streifen entspricht der Status-Side-Bar der Kacheln), Text darauf `onSecondaryContainer`. (3) Das Suchfeld ist ein `TextField` im **Titel** einer `TopAppBar` (feste Höhe 64 dp), nicht der M3-`SearchBar`/`DockedSearchBar` (meine Wahl, einen Grund hält weder der Plan noch eine Messung fest: so bleibt die Kopfleiste die der übrigen Seiten); Preis: ab Schriftskala rund 1,35 wird das Feld abgeschnitten (nicht gebaut: höhere Leiste). (4) Die **Markierung der Trefferzeile** wird über den Inhalt gezeichnet (Streifen und Rand in `primary`), nicht als Hintergrund: `ListItem` hat einen deckenden Hintergrund.

**Hauptmenü-Item „Beenden" (seit 2026-09-29, User-Wunsch; seit 1.54.0 das fünfte von fünf Items: Live, Fahrten, Fahrzeug, Mehr, Beenden — s. „Menüpunkt „Fahrten““ und „Menüpunkt „Fahrzeug““):** Ganz rechts, neben „Mehr",
sitzt ein `NavigationBarItem` (`AppIcons.PowerSettingsNew`, kein Navigationsziel —
`onClick` öffnet einen Bestätigungsdialog statt `navController.navigate()`). Bestätigt, ruft
`ExitAppViewModel.exitApp()` (dieselbe Logik wie der bestehende `SettingsViewModel.disconnect()`:
`ObdRepository.disconnect()` + `ObdForegroundService`-Stop) und danach `Activity.finishAffinity()`
auf — vollständiges Beenden, kein Monitoring läuft im Hintergrund weiter. Der Dialog (Material3
`AlertDialog`, **keine** Bottom Sheet, s. „Verbotene Patterns" unten) ist bewusst vorgeschaltet:
das Icon sitzt permanent im Hauptmenü, ein Griff mit Handschuhen auf holpriger Strecke könnte es
sonst versehentlich treffen.

**Symbol „Fahrten“ in der Leiste (seit Phase 5, 2026-12-12, Wunsch des Nutzers):** der Reiter „Fahrten“ nutzt `RouteIcon` (die Doppelkurve) statt `Icons.AutoMirrored.Filled.List` — dasselbe Symbol wie die Track-Zelle im Kopf des Dashboards (`NavIconSourceTest` hält es fest). Die Maße der Leiste bleiben.

**Nav-Label-Schriftgröße 12sp, unskaliert (seit 1.54.0; vorher 10sp, seit 2026-09-29):** die Leiste hat fünf Spalten (Live, Fahrten, Fahrzeug, Mehr, Beenden, je rund 72 dp im Hochformat).
Alle Nav-Labels nutzen ein explizites `TextStyle(fontSize = 12.sp)`, bewusst ohne `BIKE_SCALE` — sekundäre Chrome-Elemente, keine Live-Werte, in keiner Zeile der Typografie-Hierarchie. **Nicht gerechnet, sondern gemessen:**
der Geräte-Test `BottomNavTest` prüft bei 360 dp Breite in Englisch, Deutsch und Spanisch, dass kein Label umbricht oder abgeschnitten wird; `NavLabelCollisionTest` (JVM) hält zusätzlich fest, dass kein `nav_*`-Text einem `settings_group_*`-Text gleicht (deshalb „Fahrzeug & Tank“ statt „Fahrzeug“). Die Leistenhöhe bleibt 64 dp (gleich der `AmbientStatusRow`). Wer ein Label verlängert oder eine Sprache ergänzt, lässt diese Tests laufen.

**Ergänzte Farbrollen der Cockpit-Schemata (Stand 2026-10-04, v1.21.0):** Die drei Cockpit-Schemata
(`ui/theme/ColorSchemes.kt`) definierten neben den zwölf Basisfarben keine der Rollen, die Material-3-Komponenten
tatsächlich benutzen — M3 fiel dort auf seine violett-grauen Standardtöne zurück (gewähltes Segment und Nav-Indikator
im Orange-Schema violett-grau, Snackbar helles Lavendel mit violetter Aktion, Dialog neutral-grau). Jetzt definiert
jedes Schema: `secondaryContainer`/`onSecondaryContainer` (gewählte Segmente, Nav-Indikator), `inverseSurface`/
`inverseOnSurface`/`inversePrimary` (Snackbar), `surfaceContainerLowest…Highest` (Dialog = `High`; Schalter- und
Slider-Spur = `Highest`). Ableitung aus der eigenen Palette: Container = `surface` zu 28 % Richtung `primary`;
`inverse*` = helle `onSurface`-Tonlage mit dunklem `inversePrimary`; Container-Leiter = `surfaceVariant` zu 6 % bzw.
12 % Richtung `onSurface`. `ColorSchemesTest` hält fest: Text ≥ 7:1, Snackbar-Aktion ≥ 4,5:1, gewähltes Segment
≥ 1,5:1 gegen `surface`, alle neuen Rollen im Farbton ihres Schemas (≤ 30°) und eine aufsteigende Leiter. **Neue
Material-Komponenten zuerst im Orange-Schema ansehen** — fehlt eine Rolle, erscheint wieder M3-Violett; dann die
Rolle im Schema ergänzen und im Test abdecken. Das „Default“-Farbschema (M3-Standardfarben) bleibt unberührt.
**Restlücke geschlossen (v1.24.9):** `primaryContainer`/`tertiaryContainer` (Surface zu 28 % Richtung `primary`/`tertiary`),
`errorContainer` (Surface zu 28 % Richtung `StatusColors.Critical` — dunkles Rot im Ton der Palette; der Swipe-Hintergrund zum Löschen nutzt ihn)
samt `on…`-Rollen (= `onSurface`, ≥ 7:1) und `outlineVariant` (Surface zu 50 % Richtung `outline`: die ruhige 1-dp-Linie zwischen den Dashboard-Kacheln, ≥ 1,3:1 gegen die Kachel)
sind in den drei Cockpit-Schemata jetzt aus der Palette abgeleitet (`ColorSchemesTest`: Regel, Kontrast, Farbton). `error` bleibt bewusst M3-Standard. **Die Level-Chips der App-Logs**
(`logLevelChipColors`): INFO = `primaryContainer`, ERROR = `errorContainer`, **WARN = `StatusColors.container(Warning, surface)` (gelb), nicht `tertiaryContainer`** — im blauen und grünen
Schema liegt `tertiaryContainer` nur 1–2° im Farbton neben `primaryContainer`, INFO und WARN wären nicht zu unterscheiden.

### Typografie

Display-Font: **Space Grotesk** (bereits geladen, `R.font.space_grotesk_*`).
Globaler Scale: `BIKE_SCALE = 1.18f` (motorcycle readability) — nicht ändern ohne Begründung.

**Hierarchie (verbindlich):**
| Verwendung | M3-Token | Beispiel |
|---|---|---|
| Live-Hauptwert (Speed/RPM) | `displayLarge` (oder größer via custom) | „2.840" RPM in 64 sp |
| Live-Werte in Kacheln | `ValueTileStyle` (`displayMedium`-Größe, Plex Mono, `tnum`) | „87 °C" |
| Tile-Label | `labelMedium` ALL-CAPS letterspaced | „COOLANT" |
| Body / Settings-Text | `bodyMedium` | Standardtext |
| Kleine Hinweise / Footer | `labelSmall` | „last update 0.4 s" |

**ALL-CAPS-Labels** mit `letterSpacing = 0.12.em` für Cockpit-Charakter. Sparsam — nur Tile-Labels und Sektions-Überschriften.

**`GearIndicatorStyle` == `ValueTileStyle` (Stand 2026-09-24, User-Wunsch):** Die Gang-Ziffer neben
der RpmBar (`ui/theme/AppTypography.kt`) ist jetzt bewusst identisch mit dem Kachel-Wert-Style —
optisch exakt so groß wie die Sensorwerte in den Dashboard-Kacheln. Damit sie hineinpasst, wurden
zwei zuvor feste Maße in `RpmBar` (`ui/dashboard/DashboardComponents.kt`) vergrößert: die
Zeilenhöhe von 72 dp auf **78 dp** (Innenhöhe der Gang-Box 56 dp → 62 dp, für
`ValueTileStyle.lineHeight` 61,36 dp) und die Gang-Box-Breite von 32 dp auf **40 dp** (für
`ValueTileStyle.fontSize` 53,1 sp — breiter als die vorherige, auf 46 sp zugeschnittene Box
erlaubte).

Da `GearIndicatorStyle` nun eine reine Referenz auf `ValueTileStyle`
ist, zieht eine künftige `BIKE_SCALE`-Änderung automatisch nach — keine unabhängige Nachpflege mehr
nötig.

Die System-Schriftskalierung (`fontScale`) bleibt für diese Ziffer weiterhin lokal auf `1f` fixiert
(`CompositionLocalProvider`/`LocalDensity` in `RpmBar`) — auch die jetzt größere, feste 40×62dp-Box
würde bei der Bedienungshilfe „Große Schrift" sonst zu klein. Die `contentDescription` der Box
bleibt davon unberührt lesbar.

### Layout-Patterns

**`LiveValueTile`** (in `ui/components/LiveValueTile.kt`) ist das zentrale UI-Element. Verbindliche Anatomie (Stand 2026-05-15):

```
┌─┬───────────────────────────┐
│▓│ COOLANT                   │  ← labelMedium ALL-CAPS, 0.12 em, onSurfaceVariant
│▓│                           │
│▓│ ╲╱╲╱────╲╱╲──╲╱╲╱╲──╲╱●  │  ← Sparkline (primary), eigenes Band ueber dem
│▓│                    87 °C  │    Wert, volle Kachelbreite, 48 dp hoch
└─┴───────────────────────────┘  ← Wert ValueTileStyle (Plex Mono, accent),
 ↑                                 Einheit titleSmall onSurfaceVariant
 4 dp Status-Side-Bar:
   `TileStatus.Ok`       → `MaterialTheme.colorScheme.primary`
   `TileStatus.Warning`  → `StatusColors.Warning`
   `TileStatus.Critical` → `StatusColors.Critical`
```

Signatur: `LiveValueTile(label, value, unit?, modifier, sparkline, status = Ok, onClick?, onLongPress?, gauge?)` (`gauge` = optionaler senkrechter Balken links vom Inhalt, s. „Lade-/Entlade-Balken“). Domain-agnostisch — die Adapter-Logik (PID-Name, Einheit-Konvertierung, NaN-Handling) liegt im rufenden Code (z.B. `SensorCard` für die Dashboard-PIDs).

- Höhe: mindestens 120 dp, idealerweise 140–170 dp (vom Grid-Caller via Modifier gesetzt). **Seit Phase 5 sind die Dashboard-Kacheln bis 243 dp (quer) bzw. 240 dp (hoch) hoch (Obergrenzen, s. „RPM-Balken“, `TILE_HEIGHT_*`); die folgenden Zeilen nennen den Stand davor (200/170 dp).**
  **Nie** `weight(1f)` ueber die volle Resthoehe: bei ~270 dp liegen Label und Wert so weit
  auseinander, dass die Zuordnung beim Blick von 0,5 s nicht mehr gelingt (Stand 1.9.0).
  **Dokumentierte Ausnahme:** Dashboard-Kacheln im Querformat sind bis zu 200dp hoch (Stand
  2026-09-22, kein fester Wert — auf kuerzeren Bildschirmen schrumpft die Reihe auf die
  verfuegbare Hoehe, genau wie 160dp es zuvor tat) — dort bleibt sonst Bildschirmhoehe unter der
  Kachel-Reihe ungenutzt. Der zusaetzliche Raum ist bewusster Atemraum, kein neuer Inhalt.
  Die 200dp stuetzen sich allein auf die
  Querformat-Geometrie.
- Sparkline liegt **ueber** dem Wert, nicht daneben und nicht dahinter: neben dem Wert bleiben
  bei vierstelligen Zahlen nur wenige dp, dahinter schneidet die Linie durch die Ziffern.
- Form: `RectangleShape` (scharfe Kanten — Cockpit-Look). Falls später Rundungen gewünscht: über Modifier-Clip von außen.
- Elevation: 0 dp. **Keine Shadows.** Tile-Abgrenzung über `surface`/`background`-Kontrast und die 4 dp Status-Side-Bar.
- Padding innen: 12 dp
- Tap: optional via `onClick`/`onLongPress`; combinedClickable mit explizitem `ripple(color = accentColor)`
  (Stand 2026-09-29) — der Ripple ist damit in der Akzentfarbe der Kachel (Status-Side-Bar-Farbe) statt
  im generischen M3-Grau von `LocalIndication`, gleiche Semantik wie die Side-Bar selbst. Braucht ein
  eigenes `MutableInteractionSource` (`remember { MutableInteractionSource() }`), da `ripple()` als
  expliziter `indication`-Parameter kein `LocalIndication.current` mehr mitbekommt.

**Grid:**
- Portrait: 2 Spalten Standard, optional 1 Spalte für Premium-Slots (RPM dominant)
- Landscape: 3-4 Spalten (DMD2 erlaubt bis zu 9 Slots)
- **Ist-Stand (Korrektur 2026-10-05, B39):** Das Dashboard nutzt **kein** `LazyVerticalGrid`. Die vier Slots liegen in festen `Row`/`Column`-Reihen
  (`DashboardScreen`): Portrait 2×2, Querformat 4 in einer Reihe, mit **1-dp-Trennlinien** (`outlineVariant` als Hintergrund der Reihe, `spacedBy(1.dp)`)
  statt 12-dp-Abständen — der Cockpit-Look aus „scharfe Kanten, keine Karten“. Die 12-dp-Vorgabe gilt für andere Raster, die es bisher nicht gibt.

**Slot-Picker (Long-Press auf eine Kachel, seit 2026-10-04, Nutzerentscheidung):** `ModalBottomSheet` mit
`skipPartiallyExpanded = true` — öffnet immer in voller Höhe. Das halbhohe M3-Standardverhalten zeigte im
Querformat (~1008 px Fensterhöhe) anfangs nur ~3 Zeilen, im Hochformat ~8; der Preis der vollen Höhe ist, dass die
Kachel dahinter nicht mehr sichtbar bleibt. Nicht zurück auf den Default stellen, ohne diese Abwägung neu zu treffen.
**Reihenfolge (seit v1.24.12, UID-15):** nach dem **angezeigten, übersetzten** Namen (`sortByDisplayLabel`, `Collator` der Gerätesprache: „Ö“ bei „O“, Groß-/Kleinschreibung egal, stabil) —
nicht nach dem englischen `PidDefinition.name`, nach dem `DashboardViewModel.availablePids` weiter vorsortiert; die Namen werden in der Komposition aufgelöst (`stringResource`).

### RPM-Balken

→ `.claude/rules/rpm-balken.md` · **Immer gültig:** Persistiert: der `SavedStateHandle`-Schlüssel `oilBarBelowResetSinceMillis` (nie umbenennen).

### Ambient-Statuszeile (statt Hauptmenü während der Fahrt, seit 2026-09-27)

→ `.claude/rules/statuszeile.md`

### Tankanzeige (virtuell, seit 2026-10-15, Nutzerwunsch)

→ `.claude/rules/tankanzeige.md` · **Immer gültig:** Persistiert: `fuel_range_full_km`, `fuel_km_since_fill` (nie umbenennen).

### Einstellungen: Struktur (seit 2026-10-04, v1.21.0)

→ `.claude/rules/einstellungen.md` · **Immer gültig:** Neue Einstellung = `SettingsRow` mit Literal-Id `<kategorie>.<name>` **und** Eintrag in `SETTINGS_INDEX`.

### Lösch-Vertrag für lokale Daten (seit 2026-10-04, v1.20.0; Verlauf ergänzt mit Phase 3)

Gilt für jede Liste, die Daten löschen lässt (App-Logs, Verlauf, Fehlerhistorie). **Gelöscht wird
ausschließlich lokal — die App schreibt nie ins Fahrzeug** (kein Fehlerspeicher-Löschen, kein Modus 04).
- **Papierkorb in der Top-Bar** (56 dp, ausgegraut ohne Einträge) → `ConfirmDeleteDialog` (Titel · Folge · Abbrechen/Löschen) →
  die Einträge verschwinden **sofort** → `UndoSnackbarEffect` mit „Rückgängig“ für 10 s (`UNDO_WINDOW_MS`, so lang wie
  `SnackbarDuration.Long`) → erst danach wird wirklich gelöscht.
- **Einen Takt, eine Wahrheit:** `UndoableDeletion<K>` (`ui/components/`, rein, mit virtueller Zeit getestet) besitzt die Uhr; die
  Snackbar zeigt nur seinen Zustand. Nur der **letzte** Löschvorgang ist rückgängig-bar (ein neuer committet den vorigen sofort).
  Die Schlüssel bleiben nach dem Commit noch `DELETE_SETTLE_MS` (300 ms) ausgeblendet, weil Room seinen Flow asynchron neu emittiert
  (sonst flackern gelöschte Zeilen kurz zurück). Verlässt der Nutzer die Seite, wird sofort committet (`onCleared` → `flush()`).
- **Löschen per „bis einschließlich Id“** (`AppLogDao.deleteUpTo(maxId)`), nicht „alles“: Zeilen, die im Fenster neu entstehen,
  überleben. Der Commit läuft im `@ApplicationScope`, damit er das ViewModel überlebt.
- **Einzelne Zeile (Verlauf): Papierkorb ODER Swipe, ohne Dialog, nur Undo.** Nur „Alle löschen“ (Top-Bar) fragt vorher. Das Swipe
  (`SwipeToDeleteRow`, `ui/components/`) ist **nur zusätzlich** zum Button (Prinzip 4): eine Richtung (zum Zeilenende), ab
  50 % der Zeilenbreite — oder mit dem Material3-Schwung beim Loslassen (≥ 125 dp/s, nicht konfigurierbar), Hintergrund `errorContainer` mit Papierkorb nur während des Ziehens. `onDelete` feuert genau **einmal**
  über `SwipeToDismissBox(onDismiss = …)` — **nie** aus `confirmValueChange` (in Material3 1.4.0 deprecated; fragt pro Geste mehrfach ab;
  jedes weitere `schedule()` committet den vorigen Löschvorgang sofort und hebelt das Undo-Fenster aus).
- **Verlauf: die laufende Aufzeichnung ist unlöschbar.** `SessionRepository.activeSessionId` (gesetzt von `startSession`, geleert von
  `endSession`/`discardSession`) — `endTime == null` markiert sie nicht verlässlich. Die Zeile zeigt ein Badge „Aufzeichnung läuft“
  (Theme-`tertiary`) statt Papierkorb, ist nicht wischbar, und `deleteSessions` überspringt sie auch dann, wenn ein Aufrufer sie übergibt.
  „Alle löschen“ nimmt beim Bestätigen einen **Schnappschuss der abgeschlossenen Fahrten** (Id-Menge, minus bereits ausstehende) und löscht
  genau diese: eine Fahrt, die im Undo-Fenster endet, wird nicht mitgerissen. Gelöscht wird in Blöcken à 50 (SQLite erlaubt auf API 26
  nur 999 Variablen; zwischen den Blöcken kommen die Schreibzugriffe des Recorders durch).
- **Beenden einer Fahrt ist abbruchsicher** (`withContext(Dispatchers.IO + NonCancellable)`): `ReadingsPipeline` beendet die Fahrt im
  `finally`, und eine Fahrt endet normalerweise DURCH Abbruch (Trennen, Slot-Wechsel, App-Ende); `withContext` wirft in einer bereits
  abgebrochenen Coroutine sofort — vor v1.22.0 bekamen solche Fahrten nie ein `endTime`, und „Nur Fahrten mit DTCs speichern“ verwarf
  sie nicht. Die aktive Id wird vor dem Datenbankzugriff geleert, damit ein Fehler dort keine beendete Fahrt geschützt zurücklässt.

### Automatische Aufbewahrung (seit v1.24.0)

→ `.claude/rules/fahrten.md`

### Aufzeichnen ist Beiwerk der Live-Anzeige (seit v1.24.0)

→ `.claude/rules/fahrten.md` · **Immer gültig:** Ein Aufzeichnungsfehler beendet nie die Anzeige. Zahlen in der Fahrt nie ändern: `GEAR` 1–6, 0 = „N“, −1; `OIL_BAR` 0 rot, 1 gelb, 2 grün, −1 grau; `VALUES_STATE` 0, 1, 2.

### Fehlerzustände ehrlich anzeigen (seit v1.24.1)

- **Ein Fehler gilt nur, solange seine Ursache besteht (seit v1.24.14).** `SettingsViewModel.error` hat zwei Ursachen, die sich nicht gegenseitig aufräumen: ein Fehler beim Laden der Geräteliste (fehlende Bluetooth-Berechtigung; `errorFromDeviceList`)
  endet mit dem nächsten **erfolgreichen** `loadDevices()`; ein Verbindungsfehler endet, sobald eine Verbindung steht — **auf jedem Weg**, auch bei der Wiederverbindung des Dashboards, die `connect()` dieser Seite gar nicht durchläuft (vorher blieb „Verbindung
  fehlgeschlagen“ neben einer stehenden Verbindung stehen). Ein neuer Verbindungsversuch ersetzt beides. Neue Fehlerzustände fragen sich, wer sie wieder löscht.
- **Ein Fehler hat immer einen sichtbaren Text.** Fehlerzustände in ViewModels sind `UiText?` und kommen aus
  `ObdErrorMapper.toUiText(e)` — **nie** aus `e.message`: Eine Ausnahme ohne Meldung (`null`) sah die Oberfläche als „kein Fehler“,
  die DTC-Seite zeigte dann das grüne „Keine Fehlercodes“. Der Mapper lokalisiert bekannte Ursachen (`ObdException`,
  `BluetoothException`, `SecurityException`) und fällt sonst auf Meldung bzw. Klassenname zurück, nie auf leer. Neue Ausnahmetypen
  dort ergänzen (+ Test, + alle `values*/strings.xml`: Englisch, Deutsch, Spanisch).
- **„Nicht verbunden“ ≠ „nicht verfügbar“.** Seiten, die etwas vom Fahrzeug lesen (Fehlercodes, Freeze-Frame, FIN), prüfen
  `isConnectedFlow` zuerst: ohne Verbindung wird **nichts gelesen** und `R.string.not_connected` gezeigt — ein „keine Daten“ würde
  eine Antwort behaupten, die das Fahrzeug nie gegeben hat. Sie laden per `LaunchedEffect(isConnected)` bei jedem Verbindungswechsel
  neu; weil dabei ein älterer Lesevorgang noch laufen kann, verwirft das ViewModel späte Ergebnisse per Generationszähler
  (`FreezeFrameViewModel`, `VehicleInfoViewModel`).
- **Der Grund steht im Vorschau-Band.** `PreviewBanner(reason)` des Dashboards schreibt den Fehlertext des Zustands aus
  (`previewBannerReason`: nur ohne Verbindung und **nicht** während eines Reconnects — sonst widerspräche das Band dem pulsierenden
  Punkt, weil `startReconnecting()` den alten Fehler bewusst stehen lässt). Farbe `colorScheme.error` (themesicher), Größe `labelLarge`.
  Jeder gescheiterte Reconnect-Versuch steht zusätzlich mit Ursache im App-Log.
  **Seit v1.24.12 nennt das Band den Versuch:** `previewBannerLabel(isReconnecting, attempt, total)` (reine Funktion, `PreviewBannerLabel.kt`) → „Vorschau · Verbindungsversuch 2/5“
  bei laufender Wiederverbindung, „Vorschau · verbinde …“ beim Auto-Connect beim Start (und in dem kurzen Moment zwischen Verlust und erstem Versuch), sonst „Vorschau · nicht verbunden“.
  Der Koordinator meldet einen Versuch, **bevor** seine Wartezeit beginnt: „1/5“ steht
  also auch während der ersten 3 s (wie die Zeile im App-Log). Bewusst nicht gebaut: „nächster Versuch in X s“ (bräuchte ein neues Ereignis mit der Wartezeit).
- **Beschädigte Einstellungen führen nicht zum Absturz.** `Context.dataStore` hat einen `corruptionHandler`
  (`appPreferencesCorruptionHandler()`: leere Einstellungen = Standardwerte), und `AppPreferences` liest über einen Flow, der
  `IOException` abfängt. Alle Lesezugriffe gehen über `AppPreferences.data`, nie direkt über `dataStore.data`.

### Verbindungs-Entscheidungen gehören unter den Lock (seit v1.24.2)

→ `.claude/rules/verbindung.md` · **Immer gültig:** „Schon verbunden?“ wird im Repository unter `connectMutex` entschieden. Trennen auf Nutzerwunsch = `disconnectByUser()`.

### Fahrbetrieb: „fährt“, „frisch“ und „veraltet“ (seit v1.24.3)

→ `.claude/rules/verbindung.md`

### Berechtigungen sichtbar machen (seit v1.24.4)

- **Eine Berechtigung kann sich außerhalb der App ändern.** `rememberLocationPermissionState()` (`ui/permission/`) liest FINE/COARSE bei jedem
  `ON_RESUME` neu; Aufrufer, die selbst einen Dialog starten, rufen `refresh()` mit dem Ergebnis. Nie `LocationPermissions.hasFineLocation(context)`
  einmal beim Komponieren lesen und weiterverwenden.
- **Fehlt eine Berechtigung, sagt die Oberfläche es** — an der Stelle, die darunter leidet: `PermissionHintRow` (Text in `colorScheme.error`,
  Knopf ≥ 56 dp „In den App-Einstellungen erteilen“, öffnet `appSettingsIntent`) unter dem GPS-Schalter und unter „Navigationsleiste ausblenden“;
  die GPS-Geschwindigkeits-Kachel sagt „Standortberechtigung fehlt“ statt „Warte auf GPS-Signal“. Die Entscheidung „Hinweis ja/nein“ liegt in den
  reinen Funktionen `gpsSpeedPermissionHint` / `weatherPermissionHint` (`ui/settings/LocationHints.kt`, JVM-getestet). Der Schalter selbst wird NICHT
  still umgelegt.
- **Der Knopf öffnet die Systemeinstellungen, nicht den Dialog:** nach zweimaligem Ablehnen zeigt Android ihn nicht mehr.
- **Nachträglich erteilt wirkt sofort:** `GpsSpeedSource` prüft eine fehlende Berechtigung alle `PERMISSION_RECHECK_MS` = 2 s neu (Tests, die ohne
  Berechtigung `advanceUntilIdle()` rufen, laufen sonst endlos — `advanceTimeBy(1); runCurrent()` verwenden).
- **Listen mit Pull-to-Refresh:** Fehler- und Leerzustand gehören in einen scrollbaren Container (`PullableBox` in `DtcScreen`), sonst greift der Zug
  nicht; der Fehlerzustand hat immer einen „Erneut versuchen“-Knopf.
- **Kein Hintergrund-Standort (entschieden und umgesetzt 2026-11-10, Auftrag des Nutzers: „Ich benötige die GPS Daten nur, wenn die Option in den Einstellungen aktiviert ist und die App aktiv genutzt wird“, danach Wahl „A“ unter zwei Wegen):** die App deklariert **`ACCESS_BACKGROUND_LOCATION` nicht mehr** und fragt „Immer zulassen“ nie. … *(Rest wörtlich in `docs/claude-history/lange-absaetze.md`, Nr. 2)*

### Demo-Modus und Einführung (gebaut 2026-12-20/21, Branch `demo-mode-onboarding`, **nicht released, nicht gemergt**; Auftrag des Nutzers „Entwurf für Wert ohne Adapter und Einführung machen“, danach Umsetzung nach Plan; Spezifikation `<intern>/superpowers/specs/2026-12-20-demo-mode-and-onboarding-design.md`, Plan `…/plans/2026-12-20-demo-mode-and-onboarding.md`)

→ `.claude/rules/demo-einfuehrung.md` · **Immer gültig:** Eine Demo schreibt nichts (keine Fahrt, kein Dienst, kein Zähler, kein Alarm). Nie umbenennen: `onboarding_done`, die Routen `welcome`/`pairing_help`, die Zeilen-Ids `connection.demo`, `connection.pairing_help`, `info.onboarding`, `BtType.DEMO`.

### Verbindungsaufbau: begrenzt und abbrechbar (seit v1.24.6)

→ `.claude/rules/verbindung.md`

### Anzeige-Details (seit v1.24.6)

→ `.claude/rules/dashboard-anzeige.md`

### Sitzung und Vordergrunddienst (seit v1.24.7)

→ `.claude/rules/verbindung.md` · **Immer gültig:** Nur `ObdServiceController` startet und stoppt den Dienst.

### Touch-Ziele und Barrierefreiheit (seit v1.24.8)

- **Die 56-dp-Regel steht im Theme, nicht an jeder Stelle:** `AppTheme(colorScheme, typography)` (`ui/theme/AppTheme.kt`, genutzt von `MainActivity`) setzt zwei Werte auf `MIN_TOUCH_TARGET` = 56 dp:
  `LocalViewConfiguration.minimumTouchTargetSize` (Standard 48 dp) ist die **Trefferfläche** — das, was der Finger sieht und `SemanticsNode.touchBoundsInRoot` misst — und
  `LocalMinimumInteractiveComponentSize` (Material, Standard 48 dp) reserviert den **Platz** im Layout. **Nur den zweiten anzuheben ändert die Trefferfläche nicht** (gemessen: weiter 48 dp).
  Wer ein Touch-Ziel ohne Material-Komponente baut (`clickable`), setzt `heightIn(min = MIN_TOUCH_TARGET)` selbst.
- **Dokumentierte Ausnahme: die Berührfläche des Tank-Resets** (`FuelGauge`, s. „Tankanzeige“; bis Phase 5 die 40 dp hohe Tankzeile ganz unten, Nutzerwunsch 2026-10-15): die **ganze rechte Hälfte der Linie** im Kopf, quer rund 390 × 37 dp (ab y 50 bis zur Haarlinie), hoch rund 177 × 31 dp (ab y 56) — damit unter den 56 dp Höhe. Der Long-Press ist eine seltene, per Rückfrage abgesicherte Handlung (`FuelResetDialog`). Die Zellen von Track und Bluetooth bleiben 56 × 56 dp. Jede weitere Ausnahme braucht eine eigene Entscheidung und steht hier.
- **Fenster-Komponenten erben die Regel NICHT:** `AlertDialog`, `ModalBottomSheet`, Menüs und `Popup` haben ein eigenes Compose-Root mit der `ViewConfiguration` des Systems (der Exit-Dialog maß dort weiter 48 dp). Wer sie
- **Seit Phase 2 setzt `AppAlertDialog` die Regel selbst, in jedem Slot** (`DialogSourceTest` hält den rohen `AlertDialog(` draußen, `UiRulesSourceTest` den Rest): ein neuer Dialog nimmt `AppAlertDialog`; Menüs, `ModalBottomSheet` und `Popup` rufen `ProvideMinTouchTarget` weiter selbst.
  benutzt, ruft **`ProvideMinTouchTarget { … }` INNERHALB ihrer Slots** auf. `UiRulesSourceTest` erzwingt das (jede Datei mit `AlertDialog(`/`ModalBottomSheet(`/`DropdownMenu(`/`Popup(`/`Dialog(` nennt `ProvideMinTouchTarget`) und
  prüft, dass `MainActivity` `AppTheme(` statt eines nackten `MaterialTheme(` nutzt.
- **Grenze der Barrierefreiheit (Entscheidung des Nutzers 2026-10-12, Protokoll Punkt 24):** belegt sind nur die hier genannten Punkte (Long-Press-Bezeichnung, Kontrollkästchen mit Zustand, Slider, Drehzahlbalken, Warn-Gelb-Kontrast), per Test, **nicht mit TalkBack am Gerät**. Ob der QS-Befund SCR-18 weitere Unterpunkte hatte, ist nicht mehr feststellbar (Prüferbericht nicht erhalten); das ist kein Backlog-Punkt. Ein vollständiges TalkBack-Audit gab es nie.
- **Das Long-Press einer Dashboard-Kachel braucht eine Bezeichnung** (`LiveValueTile(onLongPressLabel)`, `R.string.dashboard_slot_change_action` — gefüllte Kachel UND leerer Slot): es ist die einzige Geste, die einen Slot belegt, TalkBack sagt sonst nur
  „Doppeltippen und halten“. Auswahlzeilen sind `toggleable(role = Role.Checkbox)` mit `Checkbox(onCheckedChange = null)` (TalkBack liest den Zustand; ein nacktes `clickable` meldet ihn nicht). Ein `Slider` trägt `contentDescription`
  (wofür) und `stateDescription` (der angezeigte Wert, „Deaktiviert“ bei 0) — sonst sagt TalkBack nur „60 Prozent“. Der Drehzahlbalken (Canvas) hat eine Beschreibung `Drehzahl N rpm`, auf 100 gerundet (`rpmForSpeech`), damit die 20-Hz-Demobewegung
  TalkBack nicht zum Dauersprechen bringt; ohne Verbindung „Drehzahl nicht verfügbar“.
- **Eine Stelle für Messwert-Zahlen:** `formatSensorNumber(value, rawUnit)` (`obd/UnitConverter.kt`): Volt mit einer Nachkommastelle, sonst ganze Zahl, Gerätelocale; **ein negativer Wert, der auf 0 rundet, zeigt kein Vorzeichen** (`"%.0f".format(-0.4f)` ergibt „-0“).
  Kachel, Slot-Auswahl und Aufzeichnungs-Liste nutzen sie; die Prüfung ist numerisch (|Wert| < halbe letzte Stelle), nicht textuell.

### CSV-Export (seit v1.24.8; mehrere Fahrten in einer Datei und Speichern seit 1.34.0)

→ `.claude/rules/fahrten.md`

### Fahrten importieren (gebaut 2026-11-03, Auftrag des Nutzers: „Die Fahrten sind exportiert. Ich benötige eine Funktion um auch die Fahrten zu importieren.“; **released als 1.44.20**; **die Bedienung ist inzwischen die Seite, s. „Daten sichern und wiederherstellen“**)

→ `.claude/rules/fahrten.md`

### App-Log exportieren (released als 1.41.0, versionCode 132; Auftrag des Nutzers 2026-10-20, Protokoll Punkt 61; **die Bedienung ist inzwischen die Seite, s. „Daten sichern und wiederherstellen“**)

→ `.claude/rules/daten-sichern.md`

### Daten sichern und wiederherstellen (released als 1.45.0, 2026-11-08; Fehlerbild beim Einlesen seit 1.45.2, Export-Hinweis seit 1.45.4)

→ `.claude/rules/daten-sichern.md` · **Immer gültig:** Paketformat 1 ist ein Vertrag. Jeder neue DataStore-Schlüssel muss eingeordnet werden (`PreferenceKeysExportGuardTest`).

### Lokale Absturzberichte (gebaut 2026-12-19, **released als 1.60.0 (versionCode 200)**, Branch `local-crash-reports` am 2026-12-20 lokal nach `main` gemergt; Auftrag des Nutzers „Nur lokal plus Teilen“; Spezifikation `<intern>/superpowers/specs/2026-12-19-local-crash-reports-design.md`, Plan `…/plans/2026-12-19-local-crash-reports.md`)

→ `.claude/rules/absturz.md` · **Immer gültig:** Persistiert: `crash_log_last_seen_ms`. Nichts verlässt das Gerät ohne Teilen oder Kopieren.

### Absturzberichte (Sentry) zur Laufzeit abschaltbar (seit v1.24.8, B33)

→ `.claude/rules/absturz.md`

### Release-Signatur und Geheimnisse (seit v1.24.7, B31)

- **Der Keystore liegt außerhalb des Projektbaums** (`~/.android-keys/<name>.jks`, Ordner 700, Datei 600); `KEYSTORE_FILE` (Property oder Umgebung, `~/` wird aufgelöst) sagt dem Build, wo.
  Ohne Angabe gilt wie bisher `keystore.jks` im Projekt. **Ein konfigurierter, aber fehlender Pfad bricht den Release-Build ab** (`signingConfig` wird gesetzt, AGPs
  `validateSigningRelease` meldet „Keystore file … not found“) statt still ein unsigniertes APK zu bauen; Debug-Builds sind davon unberührt.
- **`scripts/release.sh` verweigert** den Release, wenn Keystore oder `~/.gradle/gradle.properties` für Gruppe/Andere zugänglich sind (`is_private_file`, vorher Modus 644), und prüft, dass das APK mit
  dem Zertifikat aus `scripts/release-cert.sha256` signiert ist (öffentlicher SHA-256-Fingerabdruck; ein falscher Schlüssel nach einem Umzug ergäbe ein Update, das sich nicht einspielen lässt).
  `apksigner` fehlt → kein Release (vorher stillschweigend „nicht geprüft“). Die Prüfungen stehen in `scripts/release-lib.sh` und werden von `ReleaseScriptLibTest` mit echtem `bash` ausgeführt.
- **Freigabeliste der Claude-Sitzung (`.claude/settings.local.json`, git-ignoriert) — verschärft am 2026-10-12 (Entscheidung des Nutzers):** Die Dateirechte schützen nicht vor der Sitzung (gleicher Benutzer), deshalb sind `python3`, `curl`, `cat`, `keytool`,
  `apksigner sign`, `xargs`, `kill`, `pkill` und der Eintrag für `~/.gradle/gradle.properties` aus den Freigaben entfernt, `git push` ist auf `origin main` und `origin v*` verengt, und eine Deny-Liste sperrt `Read`/`Edit` auf `~/.android-keys/**` und
  `~/.gradle/gradle.properties` sowie jeden Bash-Aufruf, dessen Text `.android-keys` oder `/.gradle/gradle.properties` enthält. **Force-Push gesperrt (seit 2026-10-12, Auftrag des Nutzers):** fünf weitere Deny-Einträge — `git push --force*`, `git push * --force*`, `git push -f*`, `git push * -f*` und `git push * +*` (Refspec mit führendem `+`); `--force-with-lease` fällt unter `--force*`, die Deny-Liste hat damit 11 Einträge. **Grenze:** gebündelte Kurzschalter wie `-uf` erfasst das Muster nicht; ein Force-Push bleibt Handarbeit des Nutzers im eigenen Terminal. **Folgen:** `python3` (`scripts/smoke.py`), `kill`/`pkill` und `curl` fragen einzeln nach; Schlüsselnamen von
  `gradle.properties` lassen sich nicht mehr per Befehl anzeigen (`scripts/release.sh` läuft weiter, sein Aufruf enthält diese Pfade nicht). **Grenze:** Deny-Regeln prüfen den Befehlstext, nicht, was ein Skript intern liest — kein Ersatz für Vorsicht. Wer die Liste wieder lockert, schreibt hier den Grund auf.
  **Keystore-Zweitkopie:** legt der Nutzer selbst an (verschlüsselt, Passwortmanager oder Backup). Gesichert werden müssen die Datei, der Alias und beide Passwörter (ohne sie ist die Datei wertlos); ohne Zweitkopie ginge bei Verlust nur Deinstallieren und Neuinstallieren mit neuem Schlüssel (lokale Daten weg), weil Android ein Update nur bei gleichem Schlüssel einspielt. **Prüfen, dass die Kopie echt ist** (im Terminal des Nutzers, Claude fasst den Schlüssel nicht an): `keytool -list -v -keystore <Kopie> | grep 'SHA256:' | tr -d ': \t' | sed 's/SHA256//' | tr 'A-F' 'a-f'` muss dieselben 64 Zeichen liefern wie `cat scripts/release-cert.sha256`.
- **Schlüsselwechsel (2026-11-08, Backlog C, Entscheidung des Nutzers, Einzelheiten s. „APK als GitHub-Release“):** der Pin `scripts/release-cert.sha256` steht seit dem Commit zu 1.45.1 auf dem Zertifikat des **neuen** Schlüssels (`CN=adv990de`, kein O, kein C; Datei `~/.android-keys/adv990de-obd2.jks`, Alias `adv990de`). Der **alte** Schlüssel `<old-key>.jks` (`C=DE, O=<old-company>, CN=<old-key>`, gültig bis 2051-02-17) und seine Zweitkopie bleiben erhalten: die installierte 1.45.0 und alle Tags bis `v1.45.0` sind damit signiert, und ihre Archive unter `~/obd2-release-archive/` tragen sein Zertifikat. Bei einem Archiv bis 1.45.0 prüft `--publish` das Zertifikat gegen den **neuen** Pin und lehnt es ab (gewollt: die alten APKs werden nicht veröffentlicht). **Zweitkopie des neuen Schlüssels: vom Nutzer als angelegt gemeldet** — ohne Zweitkopie ginge bei Verlust des Schlüssels jede spätere Veröffentlichung nur mit einem dritten Schlüssel. Die `gradle.properties` des Nutzers zeigt auf den neuen Schlüssel (seine Angabe; ich lese sie nicht). **Die beiden ausführlichen READMEs nennen den Fingerabdruck des neuen Zertifikats** (Abschnitt „Herunterladen“ bzw. „Download“); `ReleaseDownloadDocsTest` verlangt, dass er gleich `scripts/release-cert.sha256` ist — wechselt der Schlüssel, schlägt der Test an, bis beide Stellen stimmen.

### Bluetooth: nur klassisch, nur gekoppelt (seit v1.24.9)

→ `.claude/rules/verbindung.md`

### Start ohne Blitz (seit v1.24.9)

→ `.claude/rules/dashboard-anzeige.md`

### Statusleiste und System-Splash (seit v1.24.10)

→ `.claude/rules/dashboard-anzeige.md` · **Immer gültig:** Die Splash-Theme-Namen `Theme.OBD2Monitor.Splash.*` speichert das System, nie umbenennen.

### Helligkeit: voll am Tag, gedimmt bei Dämmerung und Nacht (2026-11-18, Auftrag des Nutzers; Entscheidungen des Nutzers: Schalter standardmäßig **an**, **drei** Stufen)

→ `.claude/rules/dashboard-anzeige.md` · **Immer gültig:** Persistiert: `dim_in_dark`.

### Standort-Cache mit Altersprüfung (seit v1.24.9)

→ `.claude/rules/statuszeile.md`

### Wetter-Client und Repository-Hygiene (seit v1.24.11)

**Vollfassung (Messungen, Zahlen, Prüfläufe, Verlauf) wörtlich:** `docs/claude-history/abschnitte-vollfassung.md`, die langen Absätze zu den Community-Dateien, Vorlagen und READMEs in `docs/claude-history/lange-absaetze.md` (Nr. 6 bis 8).

- **`OpenMeteoApi` ist gegenüber dem Dritten begrenzt (SEC-9):** `User-Agent` = `weatherUserAgent(BuildConfig.VERSION_NAME)` („OBD2Monitor/<Version>“, nicht der JVM-Standard) und `Accept: application/json`. Die Antwort wird mit `readBounded` höchstens `MAX_RESPONSE_BYTES` = 16 KiB gelesen (Bytes nach dem Entpacken); ein größeres `Content-Length` wird nicht geöffnet, mehr als die Grenze ergibt `null` wie jeder andere Fehler. **Nie eine Leseschleife mit Länge 0** (`read(buf, 0, 0)` liefert 0, nie −1): `readBounded` liest höchstens `maxBytes + 1 − gelesen` ≥ 1 Byte. Das JSON läuft vor dem Parsen durch `jsonDepthWithin`.
- **Nichts Persönliches im Git (SEC-11, `RepositoryHygieneTest`):** `.idea/` ist ganz ignoriert (Ignorieren wirkt nur auf Dateien, die nicht im Index stehen — eine neu getrackte IDE-Datei bricht den Test); keine `serial=…` und kein absoluter Home-Pfad des Rechners in getrackten Dateien (Doku schreibt `<repo-root>`, `<memory>`, `<name>.jks`). Die Historie ist seit den Umschreibungen (2026-10-16 Seriennummer, 2026-11-03 Autor, Paketname, ausgelagerte Dokumente) frei davon.
- **Remotes (Stand 2026-11-03):** `origin` = `tomjanke/adv990de_obd2_dashboard` (öffentlich, Apache-2.0, Wiki aus). **`tomjanke/android_obd2` und `tomjanke/android_obd2_old` sind archiviert (nicht gelöscht) und enthalten die alte Historie (Seriennummer, Firmenadresse, früherer Paketname, ausgelagerte Dokumente) — nie als Remote anbinden**, ein `git fetch` brächte das alles zurück. **Die Git-Identität dieser Arbeitskopie ist lokal `adv990de <691263+tomjanke@users.noreply.github.com>`** (die globale des Nutzers ist eine andere und brächte die Firmenadresse zurück); ein neuer Klon braucht `git config user.name/user.email` ohne `--global`. Ein Bundle der Historie vor dem Umschreiben liegt unter `~/obd2-release-archive/android_obd2-pre-rewrite-2026-11-03.bundle` (enthält die alten Angaben, später löschen).
- **Umschreiben der Historie (2026-11-03, `git filter-repo`, einmalig):** ein Autor für alle Commits und Tags, interne Dokumente und der frühere Paketname aus allen Commits entfernt bzw. ersetzt; alle Commits und Tags haben neue Hashes (die alten Tags tragen den neuen Namen, die Release-Archive nennen in `revision.txt` die alten Hashes). Die Prozedur-Skripte im internen Ordner sind Aufzeichnungen mit Platzhaltern und nicht erneut ausführbar. Wer die Historie von `main` je wieder umschreibt, nimmt vorher das Branch-Schutz-Regelwerk weg (`--remove --execute`).
- **Geheimnis-Scan vor Veröffentlichungen:** `trufflehog --no-update --no-verification --no-color --json git file://<repo>` im Repository (nicht auf einem Bare-Klon). **`--no-verification` ist Absicht** (sonst gehen Funde an die Server der Anbieter). Grenzen: nur Formate bekannter Detektoren, die zusätzliche Mustersuche ist nur so gut wie ihre Muster. GitHub-Secret-Scanning mit Push-Schutz ist an und ergänzt ihn für künftige Pushes.
- **Keine Firmenkennung im Repository — `ForbiddenTermsTest` + `ForbiddenTermsMechanicsTest`:** Anlass: der alte Schlüsselname, die Organisation im alten Zertifikat und der alte Paketname standen kurz wieder in `CLAUDE.md`. **Die Muster stehen nicht im Repository:** `local/forbidden-terms.txt` (Java-Regex je Zeile, ohne Groß-/Kleinschreibung; `/local/` in der `.gitignore`), dazu `local/forbidden-name-terms.txt` (Klarname und private Website-Angaben, Zeilen mit dem Login `tomjanke` ausgenommen). Die Dateien liegen nur auf dem Rechner des Nutzers; ohne sie werden die Prüfungen übersprungen — **der Schutz gilt nur dort, wo die Dateien liegen.** Geprüft: Dateinamen und Text aller getrackten Dateien, Commit-Nachrichten, Autor/Committer, Tags und Referenznamen, jede Zeile jedes Patches der ganzen Historie; eine Musterdatei ohne Muster oder mit ungültigem Ausdruck lässt den Test scheitern; Meldungen nennen Fundort und Musternummer, nie den Begriff. `ForbiddenTermsMechanicsTest` prüft die Mechanik an einem Wegwerf-Repository mit erfundenem Begriff (ein Absuchen, das nie etwas findet, wäre sonst so grün wie ein sauberes Repository). **Neue Muster schreibt man einfach in die Datei.**
- **Push-Schutz (`pre-push`-Hook, eingerichtet 2026-11-08):** `procedures/lib/pre-push-check.sh` im internen Ordner prüft **alle Objekte, die der Push neu überträgt** (Commits, Dateien auch binär, Dateinamen, Tag-Texte) gegen beide Musterdateien und bricht bei einem Treffer **oder fehlender Musterdatei** ab. Eingerichtet mit `install-pre-push.sh` in App-Repo und internem Repo; **ein frischer Klon hat den Hook nicht** (dort `bash ../android_obd2_internal/procedures/lib/install-pre-push.sh`). `git push --no-verify` umgeht ihn. Vor einem Push ohne Hook bleibt die Handsuche der neuen Commits nach der Firmenkennung Pflicht.
- **Dateien für das öffentliche Repository:** `SECURITY.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md` (alle zweisprachig, Englisch zuerst, **keine E-Mail-Adresse**: Sicherheitsmeldungen über die private GitHub-Meldung, Pull Requests nur nach Absprache im Issue), Issue-Formulare (`bug_report.yml`, `idea.yml`, `config.yml`; Adapter und App-Log freiwillig) und `pull_request_template.md`, `.github/workflows/jvm-tests.yml` (JVM-Tests auf ubuntu, JetBrains-JDK 21, `permissions: contents: read`, keine Geheimnisse, kein `pull_request_target`; **Aktionen nur auf vollen Commit-SHAs mit Versionskommentar**) und `.github/dependabot.yml` **nur für Aktionen** (ein Gradle-Vorschlag bräche `verification-metadata.xml`). `RepositoryCommunityFilesTest` hält Form, Verweise, Zweisprachigkeit und die Workflow-Regeln fest.
- **Drei READMEs:** `README.md` ist die Kurzfassung (Englisch zuerst, **ohne Versionsnummer**), `docs/README.en.md` und `docs/README.de.md` die ausführlichen Fassungen. **„Das README“ meint die beiden ausführlichen**; was für beide gilt (Version, Testzahl, Ziel-SDK, Befehle) steht in beiden. `ReadmeFilesTest` prüft Links, Bilder und den Gleichlauf (Überschriften, Code-Blöcke, Tabellen, Zahlen, Code-Begriffe) — **nicht, ob ein Satz in beiden Sprachen dasselbe sagt**: wer eine Sprache ändert, zieht die andere von Hand nach.
- **Branch-Schutz (angelegt 2026-11-03):** Regelwerk `main: no force-push, no deletion` (`non_fast_forward`, `deletion`, keine Bypass-Akteure; Pull Requests, grüne Prüfungen und Signaturen werden nicht verlangt). Skript `procedures/protect-main/protect-main.sh` im internen Ordner (Probelauf Standard, `--execute`, `--remove --execute`). Tags sind nicht geschützt.
- **`uses-feature android.hardware.bluetooth` (`required="true"`, DAT-17):** ohne Bluetooth liefert `getSystemService(BLUETOOTH_SERVICE)` null und `AppModule.provideBluetoothAdapter` wirft beim Hilt-Aufbau; die Deklaration hält solche Geräte aus Stores heraus (`BluetoothScopeSourceTest`). Grenze: ein per adb installiertes Exemplar auf einem Gerät ohne Bluetooth stürzt weiter ab — dort nutzlos, ein nullbarer Adapter wäre mehr Code als Nutzen.

### Herkunft eines Messwerts (seit v1.25.0)

→ `.claude/rules/fahrten.md` · **Immer gültig:** Die Namen `ECU`/`GPS`/`DERIVED` stehen in Datenbank und CSV, nie umbenennen.

### Zeitlimit-Richtlinie und Altbytes (seit v1.25.0, PRO-13)

→ `.claude/rules/verbindung.md` · **Immer gültig:** Jeder neue Lesepfad wählt eine Zeitlimit-Form und schreibt sie in die KDoc von `ObdRepository`.

### Eingefrorene Werte erkennen (umgesetzt 2026-10-20, released als 1.40.0, versionCode 131; Auftrag des Nutzers nach einer Fahrt, Protokoll Punkt 60)

→ `.claude/rules/werte-fehlen.md`

### Fehlende Werte laut anzeigen (umgesetzt 2026-10-24, released als 1.41.1 am 2026-10-25, versionCode 133; Auftrag des Nutzers, Protokoll Punkt 62)

→ `.claude/rules/werte-fehlen.md`

### Zustand sammeln, Drehung und Vorschauen (seit v1.25.0)

→ `.claude/rules/compose-zustand.md` · **Immer gültig:** Nie `collectAsState` (immer `collectAsStateWithLifecycle`); jede Composable-Datei braucht `@Preview` oder eine Ausnahme, `PREVIEW_COUNT` mitziehen.

### Anzeige-Fixes (seit v1.24.12)

→ `.claude/rules/dashboard-anzeige.md`

### Tacho-Sweep: einmal je App-Start (seit v1.24.13)

→ `.claude/rules/rpm-balken.md`

### Fehlerhistorie: Randfälle (seit v1.24.9)

→ `.claude/rules/fehlercodes.md`

### Open-Source-Lizenzen in der App (seit v1.24.9)

→ `.claude/rules/lizenzen.md` · **Immer gültig:** Jede neue direkte Abhängigkeit braucht einen Eintrag in `LICENSED_COMPONENTS`.

### Build-Integrität: Prüfsummen (seit v1.24.9)

→ `.claude/rules/build.md` · **Immer gültig:** Neue Abhängigkeit: `verification-metadata.xml` mit `--refresh-dependencies` neu schreiben.

### Straßenname beim Nachfahren (2026-12-01, gebaut und committet, nicht released)

→ `.claude/rules/strassenname.md` · **Immer gültig:** Positionen und Namen stehen in keinem Log.

### Test-Infrastruktur: Produktion statt Nachbau (seit v1.24.5)

→ `.claude/rules/tests.md` · **Immer gültig:** Attrappen kommen aus `fakeAppPreferences`, `fakeObdRepository`, `idleObdRepository`.

### Sprachen (Englisch, Deutsch und Spanisch; Spanisch seit 1.44.18, Auftrag des Nutzers 2026-11-02)

→ `.claude/rules/sprachen.md`

### Fehlercode-Texte (seit v1.25.1, Entscheidung 2026-10-12)

→ `.claude/rules/fehlercodes.md`

### Lokale Fehlerhistorie (seit 2026-10-04, v1.23.0)

→ `.claude/rules/fehlercodes.md` · **Immer gültig:** Rein lokal; das Fahrzeug bleibt lesend (nie Modus 04).

### Fehlercodes je Fahrt (seit 1.33.0, Auftrag des Nutzers 2026-10-16)

→ `.claude/rules/fahrten.md` · **Immer gültig:** `dtcCodes`: `NULL` = nicht erfasst, leer = keine, sonst Codes (`?` = ausstehend). Format nie ändern.

### Menüpunkt „Fahrten“ (seit 1.33.0, Auftrag des Nutzers 2026-10-16; seit 1.54.0 nur noch Fahrten · Tracks)

→ `.claude/rules/navigation.md`

### Menüpunkt „Fahrzeug“ (seit 1.54.0, Umbau der Navigation Phase 1)

→ `.claude/rules/navigation.md` · **Immer gültig:** Ein neuer `Screen` braucht eine Entscheidung in `parentTab`.

### Verbindungsbericht (gebaut 2026-12-15, **released als 1.59.0 (versionCode 199)**; Auftrag des Nutzers „Verbindungsbericht: … bitte planen und umsetzen“; Spec und Plan im internen Ordner: `<intern>/superpowers/specs/2026-12-13-connection-report-design.md` und `…/plans/2026-12-13-connection-report.md`, Marktvergleich Lücke Nr. 1)

→ `.claude/rules/verbindungsbericht.md` · **Immer gültig:** Nur lesende Befehle; FIN-Wert und Fehlercodes stehen nie im Bericht.

### Min/Max je Fahrt im Detail-Dialog (released als 1.38.0, versionCode 128; Idee F11, Auftrag des Nutzers 2026-10-19)

→ `.claude/rules/fahrten.md`

### Gelände-Kachel (seit 1.35.0, Auftrag des Nutzers 2026-10-18; Idee F7)

Regeln dazu stehen in `.claude/rules/gelaende-kachel.md` und laden beim Lesen, Schreiben oder Bearbeiten der Gelände-Dateien (nicht bei Grep oder `sed`; dann die Datei selbst lesen). Immer gültig: die Slot-ID `TERRAIN` (`slot_pids`) ist persistierter Zustand, **nie umbenennen**; die Werte kommen vom Telefon und werden nicht aufgezeichnet.

### Alarme: Spannung, Kühlmittel, Fehler unterwegs (released als 1.36.0, versionCode 125; Ideen F1 und F4, Auftrag des Nutzers 2026-10-18)

→ `.claude/rules/alarme.md` · **Immer gültig:** Persistiert: die `alarm_*`-Schlüssel und die Benachrichtigungs-Ids 2001–2003.

### Lade-/Entlade-Balken in der Spannungs-Kachel (released als 1.37.0, versionCode 127; Idee F3, Auftrag des Nutzers 2026-10-19)

→ `.claude/rules/spannungsbalken.md`

### Logbuch (Phase 1 released als 1.42.0, versionCode 134; Phase 2 und 3 als 1.43.0, versionCode 137; Idee F6, Auftrag des Nutzers 2026-10-20 — Phase 1: Erfassen, Liste, Sicherung; Phase 2: Auswertung; Phase 3: Erinnerungen, s. „Logbuch, Phase 2“ und „Logbuch, Phase 3“ unten)

→ `.claude/rules/logbuch.md` · **Immer gültig:** `LogType`-Namen nie umbenennen. Das Logbuch wird nie automatisch gelöscht.

### Logbuch, Phase 2: Auswertung (released als 1.43.0, versionCode 137; Auftrag des Nutzers 2026-10-25 „bitte jetzt Phase 2 und drei umsetzen“)

→ `.claude/rules/logbuch.md`

### Logbuch, Phase 3: Erinnerungen — Wartungsintervalle und „fällig in N km“ (released als 1.43.0, versionCode 137; dieselbe Bestellung wie Phase 2)

→ `.claude/rules/wartung.md` · **Immer gültig:** Persistiert, nie umbenennen: `maintenance_interval_*_km`/`_months`, `logbook_gps_anchor_km`, `logbook_gps_km`, `maintenance_reminder_marks`, die WorkManager-Arbeit `maintenance_reminder` samt Klasse und Paket des Workers, Kanal `obd2_maintenance`, Ids 2100+.

### Animation-Disziplin

- **Werte-Updates:** `AnimatedContent` mit `slideInVertically + fadeIn` über 180 ms, `EaseOutCubic`. **Nie Spring/Bouncy** — das ist Toy-Aesthetic.
- **Connection-Status:** Pulsierender Dot via `infiniteRepeatable` `tween(600)` für „connecting"; statisch für „connected"/„disconnected".
- **Screen-Transitions (entschieden 2026-12-06 vom Nutzer, im Entwurf der Neugestaltung `<intern>/superpowers/specs/2026-12-06-app-redesign-cockpit-pro-design.md`; gebaut in Phase 4 am 2026-12-12, Branch `redesign-phase3`, released als 1.55.0):** **Unterseiten schieben sich in 220 ms herein** (`PAGE_SLIDE_MS`, `EaseOutCubic`, vom Ende her, beim Zurück zum Ende hinaus, nach `LayoutDirection`), **der Wechsel zwischen Reitern überblendet in 150 ms** (`TAB_FADE_MS`); **nie Spring**, die Werte-Updates bleiben bei 180 ms (s. o.).
  **Regel (`ui/navigation/NavTransitions.kt`, rein):** `navTransitionKind(fromRoute, toRoute, isPop)` — gehören beide Routen über `parentTab` zum **selben** Reiter, ist es `PageForward` bzw. beim Zurück `PageBack` (Schieben), sonst `TabFade`; eine unbekannte oder fehlende Route überblendet. Die Reiterzuordnung steht **nur** in `parentTab` (keine zweite Tabelle); ein neuer `Screen` braucht dort seine Entscheidung (`ParentTabTest`, und `NavTransitionsTest.everyScreenHasADefinedKind` hält fest, dass jeder `Screen` einen Übergang hat). `AppNavHost` übergibt die vier Lambdas (`appEnterTransition`, `appExitTransition`, `appPopEnterTransition`, `appPopExitTransition`) an den `NavHost`; ein Wechsel Wurzelseite → Unterseite **desselben** Reiters (z. B. Mehr → App-Info) schiebt, Fahrten → Fahrzeug überblendet. **Eine Unterseite, die von einem anderen Reiter aus geöffnet wird, überblendet (150 ms), sie schiebt nicht** — `parentTab` entscheidet: „Daten sichern und wiederherstellen“ (Reiter Mehr) von den Export-/Import-Symbolen in Fahrten, Logbuch oder Fahrzeug aus, ebenso das Nachfahren (Reiter Fahrten) vom Dashboard aus; das Schieben gilt nur innerhalb eines Reiters (Unterseite ↔ eigene Reiter-Wurzel).
- **Verboten:** parallax scroll, decorative particle effects, anything that draws attention away from data.

### Iconography

- **Material Symbols** (outlined Variante als Default, filled für aktive States).
- Konsistente Größen: 20 dp inline, 24 dp Toolbar, 32 dp in Tiles, 48 dp in Empty-States.
- **Keine** Drittanbieter-Icon-Packs vermischen.
- **Das Sammelpaket `material-icons-extended` ist nicht eingebunden** (seit 1.44.15): die App nutzt `material-icons-core` und die neun Symbole in `AppIcons` (`ui/components/AppIcons.kt`, sieben unverändert aus dem Paket übernommen, **zwei seit 1.54.0 eigene Pfade: `TwoWheeler` und `MoreHoriz`**, die Symbole `two_wheeler` und `more_horiz` aus Material Symbols, Apache 2.0, für die Reiter „Fahrzeug“ und „Mehr“; alle durch `AppIconsTest` per Fingerabdruck festgehalten). Ein weiteres Symbol, das nur das Sammelpaket hat, kommt dorthin (Pfad aus `Icons.Filled.<Name>.root`, mit Test) und holt das Paket nicht zurück — `BuildIntegrityTest` schlägt sonst an.
- **Die Größen sind festgehalten** (seit Phase 2, `IconSizeSourceTest`): jede feste `Icon`-Größe ist 20, 24, 32 oder 48 dp, eine Abweichung braucht einen Eintrag mit Grund im Test.

### App-Icon / Launcher (Logo-Redesign 2026-09-29, User-Wunsch)

Ersetzt das vorherige generische Material-Symbols-Tacho-Icon auf Teal. Adaptive Icon
(`res/drawable/ic_launcher_foreground.xml` + `ic_launcher_background.xml`,
`res/mipmap-anydpi/ic_launcher.xml` unveraendert):

- **Hintergrund Release:** Navy `#0B1B2E` (vorher Teal `#006874`).
- **Hintergrund Debug:** Amber `#B45309` (unveraendert, s. `app/src/debug/res/drawable/`) — bewusst
  nicht an die neue Palette angepasst, war schon vorher klar vom Release-Hintergrund
  unterscheidbar, kein Grund fuer eine neue Farbe nur wegen des Redesigns.
- **Vordergrund (geteilt, auch fuer `monochrome`):** Drehzahl-Bogen — 270°-Ring mit 90°-Luecke
  unten, Nadel, Naben-Punkt. Greift bewusst die Segment-Bar-Optik des echten RPM-Balkens im
  Dashboard auf (s. Abschnitt „RPM-Balken" oben), statt ein generisches Tacho-Symbol zu sein.
  Bogen in zwei Pfade geteilt (`#38BDF8` Blau 135°–315°, `#F97316` Orange 315°–45°, beide im
  Uhrzeigersinn) — **kein Farbverlauf**: entspricht der echten Schwellwert-Logik des RPM-Balkens
  (harter Farbwechsel am Schaltblitz-Schwellwert) und ist in einem Vector-Drawable zuverlaesiger
  als ein Gradient-Fill. Nadel + Naben-Punkt in Weiß. Alle Formen innerhalb `r=29,5dp` um die
  Mitte (54,54) bei 108×108dp-Viewport — klar innerhalb des 33dp-Sicherheitsradius fuer adaptive
  Icons (66dp-Sicherheitszone), damit nichts von einer OEM-Kreis-/Squircle-Maske abgeschnitten
  wird.
- Themed Icons (Android 13+): `monochrome` referenziert weiterhin denselben Vordergrund wie
  `foreground` (unveraendert seit vorher) — das OS ersetzt Fuellfarben beim Rendern ohnehin durch
  einen einzigen Systemton, Blau/Orange-Unterscheidung ist dort naturgemaess nicht sichtbar.

### Komponent-Vokabular (verbindliche Namen)

Wenn du neue Composables schreibst, halte dich an dieses Vokabular:

| Composable | Verwendung |
|---|---|
| `AppTheme(colorScheme, typography)` / `ProvideMinTouchTarget { }` | Theme der App inkl. 56-dp-Regel für Touch-Ziele (`ui/theme/AppTheme.kt`); `ProvideMinTouchTarget` setzt sie INNERHALB von Dialog-/Sheet-Slots erneut (eigenes Fenster, s. „Touch-Ziele und Barrierefreiheit“) |
| `LiveValueText(value, style, color, animated)` | Inline-Wert in Plex Mono + `tnum`; `animated=true` für langsam wechselnde Werte (Snapshots/VIN) |
| `LiveValueTile(label, value, unit, status, sparkline)` | Zentrales Tile-Pattern (s.o.) — Side-Bar-Akzent via `TileStatus` |
| `StatusDot(state, size, color?)` | 8-dp Kreis, theme-`tertiary` ok / `StatusColors.Warning` / `StatusColors.Critical` / gepulst auf primary für „connecting"; optionaler `color`-Override für Ausnahmefälle (s. Dashboard-Verbindungs-Dot unten) |
| `SectionLabel(text, textAlign?)` | ALL-CAPS labelMedium für Section-Header (0.12.em letter-spacing) |
| `ChoiceSetting(headline, supportingText, options, selected, onSelect, optionDescriptionPlural, additionalSupportingText?)` | Einstellung aus wenigen festen Ganzzahlen (`ui/settings/SettingsComponents.kt`): `ListItem` + `SingleChoiceSegmentedButtonRow`, Segmente ≥ 56 dp hoch, nur die Zahl im Segment — die Einheit steht im Hilfetext, Vorlesetext je Segment über Plurals ("20 Sekunden"). Ersetzt freie Zahleneingabe; Altwerte außerhalb der Liste setzt `AppPreferences` beim Lesen per `snapToOption` auf die nächste Option (Gleichstand → größere), ohne Migration. Genutzt für Watchdog-Timeout (10/20/30/60/120 s) und Reconnect-Basisverzögerung (3/10/30 s). **Seit 1.36.0 zusätzlich die vier Alarm-Schwellen** über die optionalen Parameter `optionLabel: ((Int) -> String)?` (Beschriftung im Segment, z. B. „12,5“) und `optionDescription: ((Int) -> String)?` (Vorlesetext, z. B. „12,5 Volt“); `optionDescriptionPlural` ist dafür `Int?` (Vorrang: `optionDescription`, dann der Plural, sonst wird die nackte Beschriftung vorgelesen — **ein Aufrufer, der keines von beiden angibt, bekäme still nur die Zahl vorgelesen — `ChoiceSettingAnnouncementSourceTest` lässt das nicht durch**); `modifier` steht vor den optionalen Parametern (Lint `ModifierParameter`), alle Aufrufer nutzen benannte Argumente |
| `SettingsGroupHeader(text)` | Gruppenüberschrift der Einstellungsseite: `SectionLabel` in `primary` mit Luft oben/unten und `heading()`-Semantik |
| `SettingsLinkRow(title, summary, onClick)` | Zeile zu einer Unterseite: Titel + Einzeiler-Zusammenfassung + Chevron, ≥ 64 dp, ganze Zeile klickbar (`ui/settings/SettingsComponents.kt`) |
| `SettingsHost(rows, summaries, connectionError, initialCategory, layoutOverride, crashReportingAvailable)` / `SettingsHostContent(layout, selected, detailOpen, rows, summaries, connectionError, …, search, highlightedRowId, scrollRequest)` | Die Einstellungsseite als Host (`ui/settings/SettingsHost.kt`, seit Phase 3, s. „Einstellungen: Struktur“): `SettingsHost` hält Zustand (`SettingsHostState`), Suche und Markierung und fängt „Zurück“ ab (Suche → Detail → Seite), `SettingsHostContent` ist der zustandslose Rahmen für Vorschauen und Tests — Kopfleiste (Titel bzw. Kategorietitel mit Pfeil, Lupe), im breiten Layout (≥ 600 dp) Kategorieliste links, Zeilen rechts, im schmalen Liste **oder** Detail; die Zeilen sind `SettingsRow(id, content)` mit Id `<kategorie>.<name>` |
| `SettingsCategoryRow(category, summary, selected, onClick, showChevron)` | Zeile der Kategorieliste: Titel + Zustandszeile (`categorySummary`), ≥ 64 dp, ein Knoten für TalkBack, gewählt = `secondaryContainer` + 4 dp `primary`-Streifen am Anfang, Chevron nur im schmalen Layout |
| `SettingsSearchButton` / `SettingsSearchTopBar` / `SettingsSearchResults` (`SettingsSearchControls`) | Die Suche der Einstellungsseite (`ui/settings/SettingsSearchUi.kt`): Lupe als Aktion der Kopfleiste, im Suchmodus ein Textfeld mit Pfeil und Löschknopf an Stelle der Kopfleiste, die Trefferliste an Stelle des Inhalts (Zeilen ≥ 64 dp: Titel, „Kategorie · Beschreibung“); Daten und Regel in `SETTINGS_INDEX`/`searchSettings` (`SettingsSearch.kt`, rein) |
| `SettingsSwitchRow(title, summary, checked, onCheckedChange)` | Ein/Aus-Einstellung als Ganz-Zeilen-Toggle (`Modifier.toggleable`, ≥ 64 dp), `Switch` nur als Zustandsanzeige |
| `ConfirmDeleteDialog(title, message, confirmLabel, dismissLabel, onConfirm, onDismiss)` | Bestätigung vor „Alles löschen“ (`ui/components/`): M3-`AlertDialog` (bewusst keine Bottom Sheet), Löschen-Button in `colorScheme.error`, beide Buttons ≥ 56 dp |
| `ExportFeedback` / `ExportFeedbackEffects(feedback, snackbarHostState, shareChooserTitle, nothingToExportMessage, savedMessage, onSavedShown)` | Rückmeldung eines CSV-Exports (`ui/components/`, seit 1.44.14, s. „App-Log exportieren“): `ExportFeedback` hält die drei Zustände Teilen-`Uri`, Fehlertext und „nichts zu exportieren“ (`launchShare`, `launchSave`, `consume…`; jedes ViewModel mit Export hat eines als `val exportFeedback`: `HistoryViewModel` für das Teilen einer Fahrt, `DataTransferViewModel` für die Seite), `ExportFeedbackEffects` zeigt sie in der Oberfläche (Teilen-Menü über `shareExport`, Snackbars hintereinander, jeder Zustand einmal); ohne Vorschau, Eintrag in `previewExempt` (reiner Effekt) |
| `DataTransferScreen(navController, pick, vm)` | Die Seite „Daten sichern und wiederherstellen“ (`ui/transfer/`, seit der Phase 1, s. dort): eigene scrollbare Seite (kein Dialog, kein Bottom Sheet) mit dem Umschalter Exportieren · Importieren; der Rahmen holt das `DataTransferViewModel`, die Launcher für Speichern und Öffnen (in `safely`, `pickHandled` in `rememberSaveable`) und die Effekte; sie ersetzt die fünf alten Export-/Import-Dialoge. Zustandslose Bausteine für Vorschauen und Tests: `DataTransferExportContent` (Zeilen mit Kästchen und Menge, Format-Wahl Paket · CSV, Speichern · Teilen, Hinweise), `DataTransferImportContent` (Datei wählen, Vorschau, Ergebnis), `TransferModeSwitch` |
| `TransferImportParts` (`TripsPreviewBody`, `LogbookPreviewBody`, `UnreadablePartBody`, `PartResultLine`) | Die Vorschau- und Ergebnis-Bausteine je Teil der Importseite (`ui/transfer/TransferImportParts.kt`, aus den alten Dialogen herausgezogen): neue Einträge, schon vorhandene, abgelehnte Zeilen mit Grund (höchstens 20 einzeln), Hinweise; ein nicht lesbarer Teil nennt seinen Grund, ein gescheiterter Teil zeigt einen festen lokalisierten Satz statt der Systemmeldung |
| `AppIcons.<Name>` | Die Symbole, die nicht im Core-Paket stehen (`ui/components/AppIcons.kt`, seit 1.44.15): Download, Upload, Book, PowerSettingsNew, LocalGasStation, CalendarToday, OpenInNew — `ImageVector` wie `Icons.Default.*`, lazy gebaut, 24 dp, Pfade unverändert aus `material-icons-extended` 1.7.8 übernommen und per Fingerabdruck-Test festgehalten; `Icons.Default.<Name>` für diese sieben gibt es nicht mehr. **Seit 1.54.0 dazu `TwoWheeler` (Reiter „Fahrzeug“) und `MoreHoriz` (Reiter „Mehr“)**: eigene Pfade nach Material Symbols (Apache 2.0), nicht aus dem Sammelpaket |
| `SectionSwitch(options, selected, label, testTag, onSelect)` | Allgemeiner Umschalter der Bereiche eines Reiters (`ui/components/SectionSwitch.kt`, seit 1.54.0; ersetzt den nur für „Fahrten“ gebauten): `SingleChoiceSegmentedButtonRow`, Segmente ≥ 56 dp, Beschriftung und Test-Tag je Option über Lambdas; genutzt von `TripsAndFaultsScreen` (Fahrten · Tracks) und `VehicleScreen` (Aktuell · Historie · Logbuch · Info), der Umschalter kommt als Slot `header` in die Seite des Bereichs |
| `AppAlertDialog(onDismissRequest, confirmButton, modifier, dismissButton, title, text, properties, scrollableText)` | Der Dialog der App (`ui/components/`, seit Phase 2): Materials `AlertDialog` mit eckiger Form, 1-dp-Rand in `outline`, `ProvideMinTouchTarget` in jedem Slot und scrollendem Text (`scrollableText = false`, wenn der Inhalt selbst scrollt); nie `AlertDialog(` direkt (`DialogSourceTest`) |
| `AppTopBar(title, modifier, navigationIcon, actions, colors, scrollBehavior)` | Die Kopfleiste jeder Seite (`ui/components/`, seit Phase 2): `TopAppBar` mit Haarlinie in `outline` am unteren Rand, gleiche Höhe; nie `TopAppBar(` direkt (`TopBarSourceTest`) |
| `AppSegmentedButton(selected, onClick, index, count, modifier, enabled, contentPadding, label)` | Das Segment der App (`ui/components/`, seit Phase 2): eckig, ohne Häkchen, ≥ 56 dp; nie `SegmentedButton(` oder `SegmentedButtonDefaults.itemShape` direkt (`SegmentedButtonSourceTest`) |
| `AppHorizontalDivider(modifier)` / `AppVerticalDivider(modifier)` / `appFilterChipBorder(selected, enabled)` | Haarlinien und Chip-Rand in `outline` (`ui/components/Hairlines.kt`, seit Phase 2); nie `HorizontalDivider(`/`VerticalDivider(` direkt (`DividerSourceTest`; die Ausnahme der Tankzeile ist seit Phase 5 weg) |
| `UndoSnackbarEffect(batchId, message, undoLabel, snackbarHostState, onUndo)` | „… gelöscht · Rückgängig“-Snackbar als reine ANSICHT von `UndoableDeletion.openBatchId`: ohne eigenen Timeout (`Indefinite`), verschwindet, wenn die Id null wird; braucht einen `SnackbarHost` im `Scaffold` |
| `SwipeToDeleteRow(onDelete, modifier, enabled, content)` | Zeile mit Swipe-zum-Löschen (`ui/components/`, Material3 `SwipeToDismissBox`): nur Richtung Zeilenende, ab 50 % der Breite, `enabled = false` für nicht löschbare Zeilen; **nur zusätzlich** zum Papierkorb-Button. `content` braucht einen deckenden Hintergrund (ein `ListItem` hat ihn) |
| `EmptyState(icon, text, modifier?)` | Leerer Zustand einer Liste: 48-dp-Icon + eine Textzeile, beides in `onSurfaceVariant`; füllt den gegebenen Platz |
| `Sparkline(points, color)` | Trend-Linie (immer primary, unabhängig von TileStatus): 4 dp, runde Enden, darunter ein auslaufender Verlauf (32 % → transparent), Punkt auf dem jüngsten Wert, Band 48 dp — bei Tageslicht auf dem Motorrad war 2 dp ohne Fläche unlesbar. Bei nahezu flachem Werteverlauf spreizt `effectiveSparklineRange` (Stand 2026-09-29) die Skala symmetrisch um mind. 5 % der Werte-Magnitude (Fallback ±0,05 bei exakt 0), damit die Linie nicht als einzelner Strich am Kachel-Rand klebt — reine Funktion, unabhängig von `sparklinePointOffset` |
| `VoltageGauge(trend, isLive)` | Lade-/Entlade-Balken der Spannungs-Kachel (`ui/dashboard/VoltageGauge.kt`, seit 1.37.0, s. „Lade-/Entlade-Balken“): senkrecht, 16 dp breit, Skala 11–15 V mit der Nulllinie bei 12,7 V, **ein** Füllrechteck von der Nulllinie in der Farbe des Zustands (`voltageGaugeColor`: Ampel-Trio, dritte Farb-Ausnahme), ohne Trend nur Spur und Nulllinie; sitzt über `TileFrame(gauge)` zwischen Statusleiste und Inhalt, keine eigene Beschreibung (das Wort steht in `sensorCardDescription`) **Vor dem Start (Motor aus, `VoltageTrend.engineRunning = false`) dieselbe Zeichnung, aber kein Zustandswort in der Beschreibung.** |
| `SessionStatsSection(state, imperial)` | Block „Messwerte der Fahrt“ im Detail-Dialog einer Fahrt (`ui/history/SessionStatsSection.kt`, seit F11, s. „Min/Max je Fahrt im Detail-Dialog“): `SectionLabel` als Überschrift, Kopf MIN/MAX, zwei Zeilen (Kühlmittel, Bordspannung) mit je zwei Werten in Plex Mono (`titleMedium.asLiveValue()`), „–“ bei fehlendem Wert, Hinweis zur Spannungsregel darunter; Zustände `SessionStatsState` Loading/Ready/Failed; ein Satz je Zeile für TalkBack. Der Dialog liest nichts selbst |
| `LogEntryContent(ui, actions)` / `LogbookRow(entry, onOpen, onDelete)` | Zustandslose Bausteine des Logbuchs (`ui/logbook/`, seit 1.42.0, s. „Logbuch“): die Felder der Eintragsseite je Art (Art-Chips, Datum, Stand, Menge/Kosten/voll, Fabrikat, Notiz, „Speichern“; `ProvideMinTouchTarget` in den Dialog-Slots) bzw. eine Listenzeile (Art mit Menge, Datum und Stand, darunter Kosten, Teiltankung, Fabrikat oder Notiz, Papierkorb ≥ 56 dp). Der Rahmen mit ViewModel, Navigation und Dialogen steht in `LogbookScreen`/`LogEntryScreen`; die Liste hat eine 1 dp hohe Anker-Marke ganz oben |
| `BarChart(values, average, valueLabel, description, modifier, showLabels)` | Balkendiagramm auf dem `Canvas`, keine Bibliothek (`ui/components/BarChart.kt`, seit 1.43.0, s. „Logbuch, Phase 2“): ein Balken je Wert, **der jüngste rechts**, höchstens die letzten 24, Skala ab 0 mit 10 % Luft über dem Höchstwert (oder dem Ø), Balken `primary`, Grundlinie als Kontur, der Ø als **gestrichelte Linie** in `onSurfaceVariant`, Beschriftung über `TextMeasurer` in Plex Mono; nicht animiert, nicht berührbar, `description` ist die TalkBack-Zusammenfassung. Die Geometrie ist die reine Funktion `barChartLayout` |
| `LogbookOverview(state, onEditInterval)` / `LogbookStatsCard(type, insights, onOpen)` / `MaintenanceIntervalDialog(…)` | Bausteine der Auswertung des Logbuchs (`ui/logbook/`, seit 1.43.0): die **Übersicht** der Wartung (Zelle je Art: „vor N km“, Datum und Stand, mittlerer Abstand, „fällig in N km“ gelb/rot mit Text, „Intervall festlegen“ ohne Intervall; zu dritt im Querformat, zu zweit im Hochformat; ein Tipp öffnet den Dialog), eine **Karte** der Auswertung (Ø in Plex Mono, Mini-`BarChart`, „n Intervalle · zuletzt …“; ein Tipp öffnet `Screen.LogbookStats`) und der **Dialog** für das Intervall (`AlertDialog`, zwei optionale Zifferneingabefelder (Kilometer 50 bis 100 000, Monate 1 bis 120, je leer = löschen; ab 496 dp Fensterbreite nebeneinander (der Dialog hat dann mindestens 400 dp Inhaltsbreite), schmaler untereinander), `ProvideMinTouchTarget` im Slot, derselbe aus der Übersicht und aus Einstellungen → Fahrzeug & Tank → „Wartungsintervalle“, `MaintenanceIntervalsList`). Alle zustandslos; ViewModels `LogbookViewModel` (`insights`, `maintenance`), `LogbookStatsViewModel`, `MaintenanceIntervalsViewModel` |
| `AlarmBanner(alarm, moreCount, onAcknowledge)` | Alarmband des Dashboards (`ui/dashboard/AlarmBanner.kt`, seit 1.36.0, s. „Alarme“): volle Breite, **überlagert** die obere Kante des Kachelrasters (nichts verschiebt sich), **mindestens 72 dp** (`ALARM_BANNER_MIN_HEIGHT`; wächst bei großer Schrift oder vielen Codes bis zwei Zeilen), Schrift `titleLarge`, Symbol 32 dp, `RectangleShape`, Hintergrund `StatusColors.container(Critical/Warning, surface)`, Text `onSurface`, Symbol links, Zahl in Plex Mono (`emphasizeValue`), „+N“ rechts, **ein Tipp quittiert**, `liveRegion = Assertive`, kein Blinken |
| `ValuesLostBanner(banner, modifier, inline)` | Lautes Band für fehlende Fahrzeugwerte (`ui/dashboard/ValuesLostBanner.kt`, seit 1.41.1, s. „Fehlende Werte laut anzeigen“): **mindestens 56 dp**, gelbe Statusfläche (`StatusColors.container(Warning, surface)`), Titel `titleLarge` in `onSurface`, Detailzeile `bodyMedium` (ebenfalls `onSurface`: `onSurfaceVariant` erreichte im Amber-Schema 4,4988:1), Warnsymbol 32 dp in `warningOn`; **nicht anklickbar, kein Blinken**; in der Spalte über dem Raster (überlagert nichts); `inline` = Detail auf der Titelzeile (Querformat, spart Höhe); Text aus `valuesBanner(…)` |
| `FuelGauge(state, onResetRequested, modifier, touchTopExtension, touchBottomExtension)` | Die virtuelle Tankanzeige als **rechte Hälfte der Linie im Kopf des Dashboards** (`ui/components/FuelGauge.kt`, seit Phase 5, s. „Tankanzeige“): Symbol, **Zahl der Restreichweite** (64-dp-Box, auf ganze Kilometer abgerundet, schrumpft statt abgeschnitten zu werden, rot in der Reserve), zehn Segmente (16 dp hoch) mit der **Reserve-Marke**, alles auf der Unterkante des Balkens; Long-Press auf die ganze Fläche (inkl. der Verlängerungen) setzt zurück, ein Tipp tut nichts; eine Beschreibung für die ganze Anzeige |
| `RouteIcon` | Das Symbol „Fahrten/Tracks“ (Doppelkurve, `ui/components/RouteIcon.kt`, seit Phase 5): eigene Strichzeichnung (zwei Kreise, S-Kurve; kein Symbol aus einer Bibliothek, keine Lizenz nötig), Hauptmenü-Symbol des Reiters „Fahrten“ **und** Symbol der Track-Zelle im Kopf; durch `RouteIconTest` per Fingerabdruck festgehalten |
| `StatusGlyphBox` / `StatusBadge` / `StatusBadgeDot` / `StatusBadgePlay` | Bausteine der Statuszellen im Kopf (`ui/components/StatusCell.kt`, seit Phase 5, s. „RPM-Balken“): 56-dp-Zelle mit 32-dp-Symbol und Eckmarke (Punkt 11 dp mit 2 dp Ring in `background`; Dreieck für „Nachfahren“); genutzt von `RecordingButton` und `ConnectionIndicator` |
| `NumberInputDialog(initialText, status, acceptsChar, maxChars, keyboardType, …)` | Gemeinsamer Eingabedialog einer Zahleneinstellung (`ui/settings/NumberInputDialog.kt`): Reichweite, Reserve und Tankinhalt der Tankanzeige; nur erlaubte Zeichen, „Speichern“ nur bei gültiger Eingabe oder leerem Feld (= löschen), die Taste „Fertig“ speichert, `ProvideMinTouchTarget` in den Slots; die Prüfung ist eine reine Funktion (`InputStatus`) |

Bestehende Screens vor neuen Composables prüfen — Pattern wiederverwenden.

### Verbotene Patterns

- ❌ Default Material `Card`-Elevation > 0 (wir nutzen 0)
- ❌ `Inter`, `Roboto`, `Arial`, System-Fonts irgendwo im UI
- ❌ Light-Variante der drei Cockpit-Farbschemata Blau/Amber/Grün — die bleiben dark-only. (Das „Default"-Farbschema selbst darf Hell/Dunkel/System anbieten, s. Design-Prinzip 2 oben — das ist keine Ausnahme von dieser Regel, sondern ein eigenes, separates Farbschema.)
- ❌ Lineare lila/pink Gradients oder generische „Material You" Auto-Farben
- ❌ Lottie-Animationen (Bloat + Off-Brand)
- ❌ Bottom Sheets für kritische Aktionen während Fahrt (zu klein, schwer zu treffen)
- ❌ Wert + Label in derselben Zeile ohne klare visuelle Hierarchie
- ❌ Random Farb-Coding („gelb weil mir gerade danach ist") — Farben tragen Semantik (s. Statusfarben oben)

### Material 3 als Anker

Bei Unsicherheit: **Material 3 default gewinnt**, aber wir biegen es Richtung Cockpit (siehe oben). Jede Abweichung von M3 muss in dieser Datei dokumentiert sein. Wenn du etwas tust, das M3 widerspricht und es nicht hier steht → frag nach.

---

## Code-Konventionen

- Tests, Läufe und Mutationsproben dieses Abschnitts: `docs/claude-history/tests-und-laeufe.md` (wörtlich).
- **UI-Strings** ausschließlich über `stringResource(R.string.…)`, niemals hardcoded. Alle Sprachen `values/` (Englisch), `values-de/` und `values-es/` pflegen — `StringResourcesParityTest` hält sie gleich vollständig (s. „Sprachen“).
- **Coroutines:** `viewModelScope` für ViewModel-internes, `@ApplicationScope CoroutineScope` (`di/ApplicationScope.kt`, bereitgestellt in `AppModule` UND in `TestAppModule`, das `AppModule` in den Hilt-androidTests ersetzt) für Lifecycle-überspannendes, z. B. ein Löschen, das noch im Rückgängig-Fenster ist, wenn der Nutzer die Seite verlässt.
- **Hilt:** `@Singleton` nur wo unverzichtbar. Repositories ja, ViewModels nie.
- **Logging:** `AppLogRepository` für persistente App-Logs (Settings-Screen sichtbar). `Log.d/w/e` nur in Tests oder für Debug-Build-Output.
- **Compose-UI-Tests (`androidTest`):** `createAndroidComposeRule` aus `androidx.compose.ui.test.junit4.v2` importieren — die v1-Variante ist deprecated (die v2-Rule nutzt `StandardTestDispatcher` statt `UnconfinedTestDispatcher`; alle bestehenden Tests laufen damit unverändert).

## Release

> Die ausfuehrlichen Release-Protokolle (Zeilen "Release X.Y.Z (Datum, Tag ...)") stehen woertlich in `docs/release-log.md`; sie werden nicht bei jedem Sitzungsstart geladen. Neue Eintraege dort anhaengen.

**Ausgelagerte Chroniken (2026-12-05):** datierte Bau-Berichte (F8-Tracks, Website-Releases, QS-Durchsichten, Tests/Läufe/Mutationsproben je Abschnitt, lange Chronik-Absätze) stehen wörtlich in `docs/claude-history/` (`sitzung-f8-und-website.md`, `qs-durchsichten.md`, `tests-und-laeufe.md`, `lange-absaetze.md`, `abschnitte-vollfassung.md`, `feature-chronik.md`) und werden nicht bei jedem Sitzungsstart geladen; CLAUDE.md hält die Regeln und je Eintrag einen Verweis. Neue Chroniken dort anhängen, nicht hier.

**Sprache der Release Notes (seit 2026-11-30, Auftrag des Nutzers):** neue Einträge in `RELEASE_NOTES.md` werden **auf Englisch** geschrieben — sie sind zugleich der Text des GitHub-Releases (`compose_release_notes` nimmt den Abschnitt der Version unverändert; der Installationsblock dahinter ist zweisprachig). Die 29 Einträge von 1.45.1 bis 1.52.1 sind übersetzt (meine Übersetzung aus dem Deutschen, vom Nutzer nicht gegengelesen; „der Nutzer“ heißt dort „the project owner“, Namen der Oberfläche folgen `values/strings.xml`); **die älteren Einträge bis 1.45.0 bleiben deutsch** (nie veröffentlicht, Variante 1 der Entscheidung). Struktur und Überschriften (`## Version X (versionCode N)`, `### What changes`) bleiben die, die `release_notes_section` und `ReleaseDocsConsistencyTest` erwarten.

Der Ablauf steht in `scripts/release.sh` (Beschreibung in `docs/README.de.md` und `docs/README.en.md`, Abschnitt „Release-Ablauf“ bzw. „Release procedure“; Signatur-Prüfungen s. „Release-Signatur und Geheimnisse“ oben; das Veröffentlichen mit `--publish` s. „APK als GitHub-Release“ unten und seit 2026-11-08 im Release-Ablauf der READMEs). Die eine Regel dahinter: **erst die Version bumpen und
committen, dann bauen** — sonst trägt das APK eine Revision, die nicht der des Tags entspricht (B32). die Zeilen „Aktuelle Version“ (`docs/README.de.md`) und „Current version“ (`docs/README.en.md`), oberster
`RELEASE_NOTES.md`-Eintrag und `app/build.gradle.kts` müssen dieselbe Version nennen (`ReleaseDocsConsistencyTest`). Die JVM-Tests laufen unter `de_DE`
(`app/build.gradle.kts`); wer eine Anzeigeformatierung testet, pinnt die Locale mit `withDefaultLocale` und prüft beide Schreibweisen.

### APK als GitHub-Release (Backlog C; `--publish` gebaut und **1.45.1 veröffentlicht am 2026-11-08**)

Auftrag des Nutzers 2026-11-08: „Bitte umsetzen: APK als GitHub-Release (C) … inkl. Plan und Rückfragen zur Entscheidung“. Plan (Reihenfolge A bis E, Risiken): `<intern>/superpowers/plans/2026-11-08-apk-github-release.md`. **Entscheidungen des Nutzers:** (1) **neuer Schlüssel mit neutralem Namen** statt `CN=<old-key>, O=<old-company>, C=DE` (der Name des Arbeitgebers stünde sonst in jeder öffentlichen APK), (2) **Common Name `adv990de`**, kein O, kein C, (3) Android-Entwicklerverifizierung **nur beobachten**, nicht registrieren, (4) Veröffentlichen per **`scripts/release.sh --publish`** mit Bestätigung. Ein neuer Schlüssel heißt: die installierte Release-App 1.45.0 lässt sich nicht aktualisieren (Android verlangt denselben Schlüssel) — **Paket speichern, deinstallieren, installieren, einlesen**; deshalb kommt die erste öffentliche APK als **1.45.1 (versionCode 160)** mit neu festgehaltenem Fingerabdruck.
- **Gebaut (A, gepusht mit 1.45.1):** `scripts/release.sh --publish` baut nichts und nimmt die APK des letzten Laufs. Prüft: sauberer Baum, Version/READMEs/Release-Notes stimmig, der Tag `v<Version>` **existiert**, ist bei origin vorhanden (`remote_tag_revision` aus `git ls-remote`) und zeigt dort und lokal auf denselben Commit, die in die APK eingebettete Revision ist die Revision des Tags (HEAD darf weiter sein), die Prüfsumme gleich der archivierten (`~/obd2-release-archive/<Version>/app-release.apk.sha256`), Zertifikat gleich dem Pin, `gh` angemeldet, noch kein Release zum Tag. **Bestätigung:** `RELEASE_PUBLISH_CONFIRM=<Version>` oder die getippte Version am Terminal (`publish_confirmed`, `confirmation_matches`: leer, `y`, Präfix, Leerzeichen drumherum zählen nie). Dann Dateien mit **festen Namen** (`OBD-Dashboard.apk`, `OBD-Dashboard.apk.sha256`; der Link `…/releases/latest/download/OBD-Dashboard.apk` bleibt nur dann stabil), Text = Abschnitt der Version aus `RELEASE_NOTES.md` plus ein Installationsblock auf Englisch und Deutsch mit Prüfsumme und Zertifikat-Fingerabdruck (`compose_release_notes`), `gh release create … --verify-tag --title "OBD Dashboard <Version>" --notes-file … --latest`, **Rücklesen** (`gh release download` in einen leeren Ordner, Prüfsumme gleich, `shasum -c`); ein Fehler dort nennt ausdrücklich, dass das Release schon öffentlich ist, und `gh release delete`. **`--publish --dry-run`:** dieselben Prüfungen bis einschließlich Text und `gh`-Befehl, legt nichts an, verlangt keine Bestätigung.
- **Weiter offen, nicht bestellt:** die Android-Entwicklerverifizierung beobachten (Entscheidung des Nutzers: nur beobachten, nicht registrieren; Stand meiner früheren Recherche, nicht erneut abgerufen: laut Googles Seite ein Weg „Limited distribution“ für bis zu 20 Geräte, kostenlos, global ab August 2026, Durchsetzung ab September 2026 zunächst in Brasilien, Indonesien, Singapur und Thailand, global ab 2027; **unklar, ob und wie direkte Downloads von GitHub betroffen sind**; eine Registrierung wäre an den Signaturschlüssel gebunden und nur vom Nutzer selbst zu machen). **Die APKs aller bisherigen Tags (bis 1.45.0) sind mit dem alten Schlüssel signiert und werden nicht veröffentlicht.** Der alte Schlüssel und seine Zweitkopie bleiben erhalten.

### QS-Durchsicht 2026-11-12 (Auftrag des Nutzers: Qualitätssicherung im Rahmen des verfügbaren Kontingents)

Ausgelagert (wörtlich) nach `docs/claude-history/qs-durchsichten.md`; die darin festgehaltenen Befunde sind behoben oder als Beobachtung dokumentiert.

### Export-Hinweis und höhere Import-Grenze (2026-11-12, Auftrag des Nutzers; released als 1.45.4)

→ `.claude/rules/daten-sichern.md`

### QS-Durchsicht 2026-11-13 (Auftrag des Nutzers: Qualitätssicherung des Codes mit Fable im Rahmen des verfügbaren Kontingents)

Ausgelagert (wörtlich) nach `docs/claude-history/qs-durchsichten.md`; die darin festgehaltenen Befunde sind behoben oder als Beobachtung dokumentiert.

### QS-Durchsicht 2026-11-14 (Auftrag des Nutzers: die Qualitätssicherung fortsetzen, bis 65 % des Fable-Wochenlimits)

Ausgelagert (wörtlich) nach `docs/claude-history/qs-durchsichten.md`; die darin festgehaltenen Befunde sind behoben oder als Beobachtung dokumentiert.

## Build & Test (lokal)

```bash
./gradlew :app:testDebugUnitTest          # 4993 JVM-Unit-Tests
./gradlew :app:connectedDebugAndroidTest  # 1530 Instrumentation-Tests (Gerät nötig; gemessen am 2026-12-20 im Hoch- und im Querformat, 1 übersprungen)
./gradlew assembleDebug                    # APK
./gradlew assembleRelease                  # signiert via env-vars (s. README)
```

**Bau durch Fremde (2026-11-03, Backlog Punkt 9, Auftrag des Nutzers):** ein **frischer Klon von GitHub** (`tomjanke/adv990de_obd2_dashboard`, `main` = `d7224fe`) im Scratchpad, ohne `local.properties`, ohne `.gradle`, ohne `.claude` und ohne Build-Ordner, mit gesetztem `ANDROID_HOME` (so wie ein Außenstehender ohne Android Studio): … *(Rest wörtlich in `docs/claude-history/lange-absaetze.md`, Nr. 22)*

**Screenshots im README (2026-11-03, Backlog Punkt 8, Auftrag des Nutzers; die Ansichten waren mein Vorschlag, der Nutzer nannte keine anderen):** vier PNG unter `docs/images/` (`dashboard.png`, `drives.png`, `logbook.png`, `fuel-consumption.png`, je 2244 × 944 px, Querformat, zusammen rund 305 kB). **Die Statusleiste ist abgeschnitten** (oberste 64 px, `magick -crop`): sie zeigte Symbole anderer Apps und die Uhrzeit; die Metadaten der PNG-Dateien (`tIME`) sind entfernt. **Regel für neue Bilder:** nur Simulator und erfundene Daten — nie Fahrten, Logbuch oder App-Logs des Nutzers, nie die Geräteliste der Einstellungen (zeigt den Namen des Adapters) und nie den Dateidialog des Systems (zeigt zuletzt verwendete Dateien und Cloud-Konten); die Statusleiste immer abschneiden. **Grenzen:** die Bilder zeigen den Stand 1.57.0 (sieben Bilder je Sprache in `docs/images/<de|en|es>/`, Quellen im internen Repository unter `docs/play-store/assets/screens-src/`) und veralten mit der Oberfläche.

### Testabdeckung (auf Abruf, seit 2026-10-26)

Die Zeilenabdeckung ist **auf Abruf** messbar und als Stand festgehalten — kein Teil des Gates. Auftrag des Nutzers: „Kann diese Info dauerhaft im Projekt zur Verfügung gestellt werden?“; mein Vorschlag (Skript plus festgehaltener Stand, Aktualisierung auf Zuruf) wurde mit „Bitte fortsetzen mit der Testabdeckung“ bestätigt. **Die Zahlen stehen nur in `docs/qa/coverage.md`** (mit Datum und Version der Messung), nicht hier und nicht in der README — sie würden dort veralten.
- **Messen:** `scripts/coverage.sh` (JVM- **und** Geräte-Tests, rund 17 Minuten; das Telefon muss angeschlossen, wach und entsperrt sein — das Skript prüft es und **umgeht die Sperre nie**) schreibt `docs/qa/coverage.md`. `scripts/coverage.sh --jvm-only` (wenige Minuten, kein Gerät) ist eine **Untergrenze** (die Oberfläche läuft fast nur über die Geräte-Tests: Pakete wie `ui.settings` oder `ui.logbook` liegen dort nahe 0 %) und schreibt deshalb **nicht** dorthin, sondern nach `app/build/reports/jacoco/coverage-jvm.md` — der festgehaltene Stand wird nie von einer Untergrenze überschrieben. Der HTML-Bericht (Zeile für Zeile) liegt in `app/build/reports/jacoco/coverageReport/html/index.html`.
- **Der Build bleibt, wie er war:** alles hängt an `-PcoverageReport` (`coverageEnabled` in `app/build.gradle.kts`, vom Skript gesetzt): ohne die Property kein JaCoCo-Plugin, kein Agent, keine Instrumentierung, keine zusätzlichen Artefakte. Das Gradle-JaCoCo-Plugin hängt sonst an **jede** `Test`-Aufgabe einen Agenten, deshalb steht `apply(plugin = "jacoco")` im Block `if (coverageEnabled)` und nicht im `plugins`-Block. `CoverageSetupTest` hält das fest.
- **Wie gerechnet wird:** `coverageReport` (ein `JacocoReport`) legt die Daten der JVM-Tests (`outputs/unit_test_code_coverage/**/*.exec`) und der Geräte-Tests (`outputs/code_coverage/**/*.ec`) auf die Klassen des Debug-Builds (Kotlin- und Java-Ausgabe). **Ausgenommen ist erzeugter Code** (`generatedCode`: Hilt/Dagger, Room `*_Impl`, `R`, `BuildConfig`), sonst verzerrt er die Zahl; **Compose-Lambdas (`ComposableSingletons`) sind dabei**, ihre Rümpfe sind der echte Quelltext der Bildschirme. `scripts/coverage_summary.py` (Tests: `scripts/test_coverage_summary.py`, vom JVM-Test mitgeführt) macht daraus das Markdown: Gesamtzahl, je Paket, die schwächsten Dateien ab 20 Zeilen, die Testzahlen **des Laufs** (eine Warnung bei fehlgeschlagenen Tests) und die Klassen, die Gradle nicht zuordnen konnte (Hilt ändert `@AndroidEntryPoint`-Klassen beim Bauen, der Bytecode passt dann nicht zum Bericht; sie zählen als nicht abgedeckt, die Zahl ist um ihren Anteil zu niedrig — unter JVM-Tests war es eine Klasse, `ObdForegroundService`). Prozente sind **kaufmännisch** gerundet (ganzzahlig gerechnet: Gleitkomma rundet 56,25 auf 56,2).
- **Abhängigkeiten:** die JaCoCo-Version ist die von AGP (`android.testCoverage.jacocoVersion`, mit AGP 9.4.1 und 9.5.0 0.8.14). Ihre Artefakte stehen in `gradle/verification-metadata.xml`. Wechselt AGP die JaCoCo-Version, schlägt der nächste `coverage.sh`-Lauf an der Prüfung fehl; dann Prüfsummen mit `./gradlew -PcoverageReport -PcoverageJvmOnly --write-verification-metadata sha256 :app:testDebugUnitTest :app:coverageReport` neu schreiben und die Änderung ansehen.
- **Was die Zahl aussagt und was nicht:** eine **Zeilenabdeckung** — welche Zeilen ein Test durchläuft, nicht, ob er sie prüft; die **Zweigabdeckung** ist durch Compose (erzeugte Zweige) weniger aussagekräftig; eine Momentaufnahme **einer Version** (nur auf Zuruf neu, nicht bei jedem Release: rund 17 Minuten); gemessen nur der Debug-Build auf dem Testgerät. Als Maß für die **Qualität** der Tests bleiben die Mutationsproben bei den Änderungen (einzelne Stichproben, kein Gesamtmaß).

### Teststufen

Welche Tests bei welcher Änderung laufen (QS-Empfehlung, vom Nutzer freigegeben am 2026-10-16). Es gibt kein CI: der Lauf vor dem Commit ist das einzige Netz vor `main`. Die Stufen sparen nur Zwischenläufe, nie das Gate.

| Stufe | Wann | Lauf |
|---|---|---|
| Doku | nur Markdown geändert | `de.adv990de.obd2.docs.*` |
| Gezielt | Zwischenläufe beim Arbeiten | die betroffenen Testklassen plus das Netz (s. u.) |
| Gate | vor jedem Code-Commit, ohne Ausnahme | die volle JVM-Suite (`:app:testDebugUnitTest`) |
| Gerät | UI/Compose, Datenbank/Migration, Dienst/Berechtigungen, Manifest, Ressourcen, Hilt-Module | `:app:connectedDebugAndroidTest`, danach die Debug-App neu installieren |
| Release | ein Release | alles, über `scripts/release.sh` samt Smoke-Test |

```bash
./gradlew :app:testDebugUnitTest --tests 'de.adv990de.obd2.docs.*'   # Doku und Regel-Tests
./gradlew :app:testDebugUnitTest --tests '*GearTrackerTest'     # eine Klasse
```

- **Das Netz über Dateien hinweg:** das Paket `de.adv990de.obd2.docs.*` (darin `CodeHygieneSourceTest`, `UiRulesSourceTest`, `BuildIntegrityTest`, `StringResourcesParityTest`) und dazu `FuelGaugePlacementSourceTest`, `FakeAppPreferencesTest` und `LicenseCatalogTest` — sie prüfen Regeln über Dateien hinweg (neue Vorschau, neuer Preferences-Flow, neue Abhängigkeit) und fangen Brüche an Stellen, die man nicht angefasst hat. **Kein Glob `*SourceTest`:** er träfe auch `GpsSpeedSourceTest` und `SpeedSourceTest` (Fachtests) und verfehlte `FakeAppPreferencesTest` und `LicenseCatalogTest`.
- **Im Zweifel die höhere Stufe:** die Teilmenge wird nach Namen gewählt, nicht nach der tatsächlichen Abhängigkeit — eine Fehlwahl ist das eigentliche Risiko.
- **Abhängigkeits- oder Toolchain-Änderung** (Gradle, AGP, Kotlin, Bibliotheken): immer Gate und Gerät.
- **Berichten:** bei jeder Änderung nennen, welche Stufe lief und was nicht lief (z. B. „nur gezielt, Geräte-Tests nicht gelaufen“).
- **Testzahlen** in README und CLAUDE.md nur aus einem vollen Lauf, nie aus einem gezielten (ein gezielter Lauf zählt nur einen Bruchteil).
- **Frisches Ergebnis:** ein unveränderter Lauf ist bei Gradle UP-TO-DATE und schreibt kein neues XML — für ein frisches Ergebnis `:app:cleanTestDebugUnitTest` voranstellen und das XML in `app/build/test-results/testDebugUnitTest/` lesen (Zeitstempel, `tests=`/`failures=`), nicht die Konsole und keine Zahl aus einem Subagenten.
- **Nicht gemessen:** die gesparte Zeit und die Trefferquote der Teilmengen. Ein gezielter Lauf kann Probleme übersehen, die nur im Zusammenspiel auftreten (z. B. Reihenfolge-Abhängigkeiten zwischen Tests) — dafür gibt es das Gate. Abgesichert ist diese Regel durch `TestLevelsDocsTest`: er hält die genannten Klassen, das Paket und den Gate-Satz fest.

## Bei UI-Änderungen IMMER

1. Vorher: bestehende Composables im selben Bereich gelesen — Pattern reused, nicht dupliziert
2. Während: `Modifier`-Chain in der Standardreihenfolge: `fillMaxWidth/Height → padding → background → clip → border → clickable`
3. Nachher: `@Preview` für jeden neuen Composable in Light- UND Dark-Surface (auch wenn wir Light nicht ausliefern — hilft beim Kontrast-Check)
4. Falls Live-Werte beteiligt: explizit `fontFeatureSettings = "tnum"` setzen oder Mono-Font wählen
