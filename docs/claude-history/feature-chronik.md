# Feature-Chronik: Messungen, Läufe, Grenzen, Test-Fallen und Verlauf je Abschnitt von CLAUDE.md

Wörtlich aus `CLAUDE.md` herausgelöst (Stufe 1 der Verschlankung, 2026-12-22). Die Regeln und Verträge stehen weiter in `CLAUDE.md`; hier steht, was belegt, gemessen, geprüft und früher gültig war. Reihenfolge wie in `CLAUDE.md`; je Fund die ursprüngliche Zeilennummer der Datei vor dem Umbau.

## Projekt-Kontext

<!-- ursprünglich Zeile 9 -->
(die Git-Historie wurde dabei durchgehend angepasst, auch die alten Tags tragen den neuen Namen)

<!-- ursprünglich Zeile 9 -->
, released als 1.44.20 am 2026-11-03

<!-- ursprünglich Zeile 9 -->
**Falle bei der Umbenennung:** ein Paketname als Regex mit doppeltem Backslash (so in `TestLevelsDocsTest`) wird von einer Suche nach dem Paketnamen mit einfachen Punkten nicht gefunden — nach so einer Ersetzung immer auch nach dem alten Namensbestandteil allein suchen; und Hilt braucht danach einen sauberen Build (`:app:clean`), sonst meldet `hiltJavaCompileDebug` „Could not find class file“ für den alten Namen.

<!-- ursprünglich Zeile 11 -->
Es hat 91 Dateien mit ihrer Dateihistorie (per `git filter-repo` aus diesem Repository kopiert; beim Auslagern am 2026-11-03 waren es 77 Dateien und 194 Commits, nach dem Hochladen am 2026-11-04 sind es 91 Dateien und 199 Commits).

<!-- ursprünglich Zeile 11 -->
**Vor dem Hochladen am 2026-11-04 zweimal umgeschrieben** (Auftrag des Nutzers: „b umsetzen“, danach „vorher bereinigen und dann anlegen“):

<!-- ursprünglich Zeile 11 -->
; ihre Prüfungen auf die alte Firmenkennung (`verify-rewrite.sh`, `adopt-rewritten-history-local.sh`, `publish-public.sh`) suchten nach der Bereinigung nur noch den Platzhalter und meldeten immer 0, ohne etwas zu prüfen

<!-- ursprünglich Zeile 11 -->
(**seit 2026-11-08 angelegt, Muster `janke`; Zeilen mit dem GitHub-Login `tomjanke` sind ausgenommen; seit 2026-11-10 stehen dort zusätzlich Muster für Straße, Ort, Postleitzahl (nur als eigenständige Zahl, sonst träfe sie Messwerte) und den Mail-Alias der Angaben, die nur ins private Repo `adv990de_obd2_dashboard_site` gehören — die Werte stehen nur in dieser ungetrackten Datei; die Push-Hooks von App-Repo und internem Repo haben 24 echte Push-Fälle in Wegwerf-Klonen bestanden, und die ganze Historie beider Repos ist frei davon**)

<!-- ursprünglich Zeile 11 -->
und stehen ohne sie als `NICHT GEPRUEFT` im Protokoll (Exit-Code 1); mit der Datei lief das Skript gegen das Live-Repository, alle Klarname-Prüfungen `OK`. Test im internen Ordner: `procedures/lib/test-forbidden-terms.sh` (58 Prüfungen, 19 Mutationsproben erkannt). **Push-Schutz (2026-11-08):** `procedures/lib/pre-push-check.sh` (Logik des `pre-push`-Hooks) und `install-pre-push.sh` (richtet ihn ein), Test `procedures/lib/test-pre-push-check.sh` (80 Prüfungen, 16 Mutationsproben erkannt), s. „Keine Firmenkennung im Repository“. Die Skripte bleiben Aufzeichnungen und lassen sich wegen der Platzhalter in `mailmap.txt` und `replace-text.txt` nicht erneut ausführen. Die Originalwerte stehen nur noch in einem Bundle außerhalb beider Repositorys

<!-- ursprünglich Zeile 11 -->
**Auch die Git-Historie enthält sie nicht mehr:** sie wurde am 2026-11-03 mit `git filter-repo --invert-paths` umgeschrieben (zusammen mit Autorenadresse und Paketname, s. „Umschreiben der Historie“).

<!-- ursprünglich Zeile 13 -->
, Anlass: das README von `dtd442/duke390-dash` sagt offen, dass Claude den Großteil geschrieben hat

<!-- ursprünglich Zeile 13 -->
**Gekürzt am 2026-12-14 (Auftrag des Nutzers, Wahl „7000 Wörter“ statt meiner 4500):** die ausführlichen READMEs hatten rund 14 600 (EN) und 12 900 (DE) Wörter, allein „Funktionen“ rund 6 600; jetzt rund 6 400 und 5 700 (gezählt mit `wc -w`, also samt Code und Tabellen — das Ziel von 7000 ist für Englisch knapp, für Deutsch deutlich unterschritten: deutsche Wörter sind länger, die Fassung ist inhaltlich gleich).

<!-- ursprünglich Zeile 13 -->
; entfallen sind u. a. die Verzeichnisbaum-Kommentare, drei Architektur-Absätze zu Typografie/Helligkeit/Kacheln wurden auf je einen Absatz gekürzt, die CSV- und Einstellungs-Abschnitte und die langen Berechtigungs-Absätze sind verdichtet

<!-- ursprünglich Zeile 14 -->
(vorher „Bike OBD2 Monitor“ und „BOM“)

<!-- ursprünglich Zeile 14 -->
(vorher „BOM Debug“)

<!-- ursprünglich Zeile 14 -->
Die frühere Kurzfassung behauptete, die App laufe „an jedem Fahrzeug mit OBD2-Buchse“ — das stand im Widerspruch zu „andere Fahrzeuge sind nicht getestet“ und ist behoben.

<!-- ursprünglich Zeile 14 -->
**Test:** `ProjectNameTest` (4: App-Name und Launcher-Name in allen Sprachen samt Debug-Name; die READMEs und `NOTICE` tragen den Namen und keiner nennt einen alten; die KTM-990-Adventure-Aussage in beiden Sprachen der Kurzfassung und in „Namen und Marken“; der Debug-Name in den ausführlichen READMEs), 14 Mutationsproben erkannt (das erste Probenskript brach an einer falschen Annahme ab und ließ eine Datei verändert zurück — ich habe es bemerkt und zurückgestellt, die zweite Fassung stellt in einem `finally` zurück).

### Design-Prinzipien (Top-Down)

<!-- ursprünglich Zeile 32 -->
Eine frühere Version dieser Datei behauptete fälschlich „Dark Mode ist die einzige Realität" für die ganze App.

### Color & Theme

<!-- ursprünglich Zeile 77 -->
**Korrektur (2026-09-27, finales Review):** Grün war ursprünglich `MaterialTheme.colorScheme.tertiary`

<!-- ursprünglich Zeile 78 -->
— das ist aber nur im grünen Cockpit-Schema tatsächlich grün (`#86EFAC`); im blauen ist es

<!-- ursprünglich Zeile 79 -->
hellblau (`#7DD3FC`), im amber-farbenen amber (`#FCD34D`, kaum vom Gelb-Zustand — Stand 2026-09-28

<!-- ursprünglich Zeile 80 -->
`#EAB308`, davor `#F59E0B` — zu unterscheiden) und im Default-Schema mauve (`#7D5260`, hell) bzw. rosa (`#EFB8C8`, dunkel —

<!-- ursprünglich Zeile 81 -->
M3-1.4.0-Standardwerte). Deshalb jetzt das feste Ampel-Grün, auf Nutzerwunsch exakt die Farbe des

<!-- ursprünglich Zeile 82 -->
Bluetooth-Dots.

<!-- ursprünglich Zeile 83 -->


<!-- ursprünglich Zeile 93 -->
(seit 2026-10-15 an die Segmentzahl gekoppelt, vorher Prozentschwellen ≥ 40 / ≥ 20 / ≥ 5 %)

<!-- ursprünglich Zeile 93 -->
, bis Phase 5 `FuelGaugeRow.kt`

<!-- ursprünglich Zeile 115 -->
Zwei Gründe: (1)

<!-- ursprünglich Zeile 117 -->
Auf dem Pixel 8 Pro pixelgenau gemessen: Trennlinie,

<!-- ursprünglich Zeile 118 -->
64-dp-Fläche und System-Inset-Streifen sind in beiden Zuständen identisch (Blau und Default-Hell).

<!-- ursprünglich Zeile 119 -->
(2) [seit 2026-10-04 erledigt: die drei Cockpit-Schemata definieren `surfaceContainer` jetzt selbst, = `surface`, s. „Ergänzte Farbrollen“ unten — Grund (1) trägt die Abweichung allein] Die drei Cockpit-Schemata definierten kein `surfaceContainer`; der Default fiel dort auf das

<!-- ursprünglich Zeile 120 -->
neutrale M3-Grau (`#211F26`) zurück statt auf die Cockpit-Tönung.

<!-- ursprünglich Zeile 123 -->
; released als 1.56.0

<!-- ursprünglich Zeile 123 -->
, nicht am Quelltext von Material geprüft, nur beobachtet

<!-- ursprünglich Zeile 123 -->
— die Abschlussprüfung fand noch drei Stellen in Logbuch-Übersicht, Auswertungskarte und Trackrahmen, jetzt `outline`

<!-- ursprünglich Zeile 123 -->
**Die eine Ausnahme (die Linie über der Tankzeile, `FuelGaugeRow`) ist seit Phase 5 aufgelöst:** die Zeile gibt es nicht mehr, außer `Hairlines.kt` ruft nichts mehr die rohen Linien auf.

<!-- ursprünglich Zeile 123 -->
(`BottomNavTest`: Linie oben, keine Linie bei ungewählt und „Beenden“, keine Pille, Höhengleichheit)

<!-- ursprünglich Zeile 123 -->
Vorher zeigten `SectionSwitch` und die Seite „Daten sichern“ das Material-Häkchen (der Beschriftungstext rückte 13 dp nach rechts).

<!-- ursprünglich Zeile 123 -->
; gerechnet liegt das helle Schema bei rund 1,23:1, das dunkle bei rund 2:1 — im hellen Standard-Schema trägt die Füllung allein die Auswahl also nur schwach; offen, vom Nutzer zu bewerten

<!-- ursprünglich Zeile 123 -->
, am Gerät als Bildpunkte geprüft

<!-- ursprünglich Zeile 123 -->
, die frühere Annahme war falsch

<!-- ursprünglich Zeile 123 -->
Befund: alle vier waren es schon;

<!-- ursprünglich Zeile 123 -->
**Läufe (2026-12-12, Debug, Pixel 8 Pro; Zahlen aus frischem XML):** JVM 4769 Tests, 0 Fehler; Geräte-Suite 1416 Tests im Querformat und im Hochformat (je 1 übersprungen: `FollowRideSimulationDeviceTest.ride`; je ein Zeitfehler, der allein grün lief: `AndroidAlarmNotifierDeviceTest.clearLeavesTheOtherKindsAlone` im Querformat, `LogEntryScreenDeviceTest.aWarning_asksFirst_checkingGoesBack_andConfirmingSaves` im Hochformat — dort sucht der Test den zweiten Bestätigungsknopf ohne Warten auf den Dialog); Lint Debug und Release je 0 Fehler, 10 Hinweise; `smoke.py --simulator` gegen die Debug-App im Hochformat ALL PASS. **Nicht gesehen / nicht belegt:** am Motorrad und in der Sonne nie angesehen; ob das gewählte Segment ohne Häkchen auf der Fahrt gut genug erkennbar ist, entscheidet der Nutzer; Bottom Sheet, Menüs, Snackbar und Datumsdialog sind nur über die Theme-Formen geändert und **nicht eigens angesehen**; die README-Bilder (21, de/en/es) und die der Website sind am 2026-12-12 mit dem neuen Aussehen neu aufgenommen (Website 1.10.3), das **Store-Material** (`docs/play-store/assets/screenshots`, 21 Bilder im internen Repo) ist am selben Tag auf Auftrag des Nutzers ebenfalls neu erzeugt (`tools/make-screenshots.sh` aus den neuen Quellen; die Entscheidung vom 2026-12-04, es unverändert zu lassen, ist damit überholt).

<!-- ursprünglich Zeile 125 -->
(nicht eingebunden; meine Wahl, nicht gemessen oder verglichen)

<!-- ursprünglich Zeile 137 -->
, released als 1.57.0

<!-- ursprünglich Zeile 139 -->
Die 10 sp von früher

<!-- ursprünglich Zeile 140 -->
gab es, weil „Einstellungen“ in so einer Spalte selbst mit `labelSmall` (trägt wie jede Rolle in `AppTypography` `BIKE_SCALE`, 1,18×) umbrach und die zweite Zeile vom festen 64-dp-Leistenrahmen abgeschnitten wurde; der Reiter heißt jetzt „Mehr“, das längste

<!-- ursprünglich Zeile 141 -->
Label ist kurz genug für 12 sp.

<!-- ursprünglich Zeile 142 -->
Fallback wäre 11 sp gewesen, er war nicht nötig.

### Typografie

<!-- ursprünglich Zeile 186 -->
Beides visuell auf dem Pixel 8 Pro verifiziert (schmale und breite Ziffer, kein

<!-- ursprünglich Zeile 187 -->
Clipping, kein Überlappen mit Balken/Icon).

<!-- ursprünglich Zeile 189 -->
**Historie dieser Ziffer** (frühere, jetzt überholte Zwischenstände): 40 sp (ursprünglich, bewusst

<!-- ursprünglich Zeile 190 -->
NICHT mit `BIKE_SCALE` skaliert) → 45 sp → 46 sp (jeweils an die feste RpmBar-Innenhöhe angepasst,

<!-- ursprünglich Zeile 191 -->
ohne `ValueTileStyle` zu erreichen) → jetzt `ValueTileStyle` exakt, mit vergrößerter Box statt

<!-- ursprünglich Zeile 192 -->
weiterer eigener Größenpflege.

<!-- ursprünglich Zeile 194 -->
(anders als bei den früheren Zwischenständen)

### Layout-Patterns

<!-- ursprünglich Zeile 228 -->
**Korrektur (2026-09-27):** Frueher stand hier zusaetzlich „besonders bei ausgeblendetem

<!-- ursprünglich Zeile 229 -->
Hauptmenue". Das stimmt nicht mehr: Seit der Ambient-Statuszeile (s. unten) gibt das Ausblenden

<!-- ursprünglich Zeile 230 -->
keinen Platz mehr frei — die Zeile nimmt exakt die Hoehe des Hauptmenues ein (Trennlinie + 64 dp +

<!-- ursprünglich Zeile 231 -->
System-Inset, auf dem Pixel 8 Pro pixelgenau gemessen).

<!-- ursprünglich Zeile 255 -->
Regressionstest: `DashboardScreenTest.dashboard_slotPicker_opensFullyExpanded_soLowerRowsAreVisibleInLandscape`.

### RPM-Balken

<!-- ursprünglich Zeile 261 -->
; **released als 1.57.0 (versionCode 197)**

<!-- ursprünglich Zeile 267 -->
- **Gemessen (Pixel 8 Pro, Debug, nur Geräte-Tests, Bildpunkte; nie ein Fahrzeug):** alle Positionen und Maße oben in `DashboardHeaderGeometryDeviceTest` (997 dp quer und 448 dp hoch, Überlappungsprüfung in beiden Layouts, 360 dp hoch, Schriftskala 1,3), die Statuszellen in `RecordingButtonDeviceTest`/`ConnectionIndicatorDeviceTest`, die Tankanzeige in `FuelGaugeDeviceTest`, die Kachelkappen in `DashboardScreenTest` (Mutationsproben erkannt). **Nicht gesehen / nicht belegt:** am Motorrad, in der Sonne und mit Handschuhen nie angesehen; die Ablesbarkeit der geteilten Linie und der Statuszellen entscheidet der Nutzer; bei 360 dp Breite im Hochformat bleibt der Tankbalken nur rund 24 dp breit (Segmente rund 1 dp) — die Spec legt nur 448 dp fest; **Läufe (2026-12-12, Debug, Pixel 8 Pro; Zahlen aus frischem XML bzw. Bericht):** JVM 4779 Tests, 0 Fehler; Geräte-Suite **im Querformat** 1449 Tests, 0 Fehler, 1 übersprungen (`FollowRideSimulationDeviceTest.ride`); **im Hochformat** (der Nutzer drehte das Telefon) 1449 (Stand davor; danach vier Tests ergänzt) Tests, 1 Fehler, 1 übersprungen — der Fehler war ein ausrichtungsabhängiger Test (`theGearDigitKeepsItsFixedFontScale…`: der 997 dp breite Nachbau liegt im 448-dp-Fenster außerhalb des Sichtbaren), danach `assertExists`, die Klasse im Hochformat 19/19; die volle Suite lief danach nicht erneut; Lint Debug und Release je 0 Fehler, 10 Hinweise; `scripts/smoke.py --simulator 1.56.0 196` im Querformat **und im Hochformat** ALL PASS (nach `pm grant` von `BLUETOOTH_CONNECT` und `POST_NOTIFICATIONS` an die frisch installierte Debug-App, sonst blockiert der Systemdialog). **Am Gerät angesehen (Querformat, Schema Blau, Simulator-Zustand „nicht verbunden“, mit Reichweite 280 km und Reserve 40 km):** Kopf, Gangkasten mit Rahmen, Track- und Bluetooth-Symbol rechts davon, Linie mit Ölstreifen links, Trennstrich, Tankstellen-Symbol, „280 km“ und Segmentbalken rechts (Reserve-Marke rot) entsprechen dem Mockup; die neue „Fahrten“-Doppelkurve steht in der Leiste. **Befund:** im echten Dashboard mit dem Band „Vorschau · nicht verbunden“ sind die Kacheln im Querformat nur rund 212 dp hoch (Platz begrenzt, die 243 dp erreichen sie ohne Band, d. h. bei laufender Verbindung — nicht am Gerät gesehen). **Hochformat am Gerät angesehen** (Schema Blau, „nicht verbunden“, Reichweite 280 km, Reserve 40 km): Reihenfolge Band, Track, Bluetooth, Gangkasten, darunter Öl-Streifen, Trennstrich, Tankstelle, „280 km“ und rund 69 dp breiter Segmentbalken (Segmente sehr schmal, Reserve-Marke rot sichtbar); die Kacheln 540 px (240 dp) hoch, darunter leer. **Nicht angesehen:** Aufzeichnung/Nachfahren-Marken, Bluetooth-Marken, Alarmband über der neuen Kopfzeile.

<!-- ursprünglich Zeile 273 -->
released als 1.44.13;

<!-- ursprünglich Zeile 276 -->
**Verworfen:** Ziffern mit Kontur (matschig), invertierte Ziffern (Farbkipp mitten in der Zahl, Nähte).

<!-- ursprünglich Zeile 278 -->
- **Nicht gesehen:** am echten Dashboard und auf einer Fahrt nicht (nur Vorabbilder eines Prototyps und Bildpunkt-Tests); Ablesbarkeit am Motorrad (Größe, Sonne, Verlust der ersten Segmente im Hochformat) prüft der Nutzer; dass `DashboardScreen` die Freigabe wirklich übergibt, hält nur der Quelltext-Test fest.

<!-- ursprünglich Zeile 285 -->
; `RpmBarTest.oilRow_adds_up_toTheColumn_segments_gap_row_is_62dp`

<!-- ursprünglich Zeile 286 -->
(`DashboardLeftEdgeAlignmentDeviceTest` misst die Kanten als Bildpunkte)

<!-- ursprünglich Zeile 287 -->
- **Gemessen (Pixel 8 Pro, Debug, nie ein Fahrzeug, beide Ausrichtungen, Standardschema):** Kanten und Lücken wie dokumentiert (Zahlen in der Vollfassung); **Display-Ecken** (Rundung 68 px ≈ 30 dp): in den vier Eckquadraten liegt in beiden Ausrichtungen kein Inhalt — nur Vorschau-Zustand ohne Verbindung und nur das Standardschema. Praxisangaben des Nutzers (keine Messwerte, von Claude nicht gesehen): Kontur-Kanne im Querformat „passt so“ (2026-10-17), Ablesbarkeit am Motorrad „in Ordnung“ (2026-10-16).

<!-- ursprünglich Zeile 295 -->
**Herleitung der 120 s** aus zwei Aufwärmfahrten (2026-10-12, Start bei 6 bzw. 16 °C): längste Einbrüche ≤ 78 °C 82 s bzw. 74 s; Entprellen ab 90 s und 120 s ließ Grün genau 10 min nach dem ersten Wert > 80 °C erscheinen, 120 s lassen rund 36 s Abstand zum längsten Einbruch (90 s nur 8 s); verworfen: Reset nur ≤ 77 °C (nie Grün) und ≤ 75 °C (zu locker). `OilBarRecordedDrivesTest` spielt beide Fahrten durch. **Grenzen:** nur zwei Fahrten bei kühler Witterung; Einbrüche nach dem Grünwerden nicht in den Daten; ob das Öl nach 10 min wirklich warm ist, belegen die Daten nicht (die Regel bildet nur die Definition des Nutzers ab). **Praxisangabe des Nutzers (2026-10-14):** der Balken wird grün, auch wenn die Temperatur kurz fällt; die Länge der Einbrüche dort ist nicht bekannt, die 120 s sind nicht gegen längere geprüft.

<!-- ursprünglich Zeile 298 -->
Am Dashboard im Hochformat mit dem Simulator durchgespielt (linear, passend zum Timerstart); Praxisangabe des Nutzers 2026-10-16: auf der Fahrt in Ordnung.

### Ambient-Statuszeile (statt Hauptmenü während der Fahrt, seit 2026-09-27)

<!-- ursprünglich Zeile 309 -->
**Die Höhe ist gemessen gleich:** `BottomNavTest.theMainMenuAndTheAmbientStatusRowAreExactlyAsTall` komponiert `BottomNav`, schaltet von „steht“ auf „fährt“ und verlangt dieselbe Pixelhöhe von Hauptmenü und Statuszeile (mit Datum und Temperatur; Mutation: 60 statt 64 dp → rot, 200 gegen 191 px). Grenze: nicht mit großer Systemschrift geprüft — die Fläche bleibt 64 dp, der Text könnte dort abgeschnitten werden).

<!-- ursprünglich Zeile 315 -->
**Korrektur (2026-09-28, Feldbericht nach Release v1.17.0):** ursprünglich

<!-- ursprünglich Zeile 316 -->
`labelSmall.asLiveValue()` (~13sp, kleinste Textrolle im ganzen Typografie-System) — auf der

<!-- ursprünglich Zeile 317 -->
echten Fahrt unlesbar, unabhängig von der "sekundär, kein Live-Wert"-Einstufung.

<!-- ursprünglich Zeile 319 -->
Entfernt wurden der Text „Öl: m:ss“ samt `contentDescription`, der `@Singleton` `OilWarmupState`, `DriveStateViewModel.oilGreenInMillis`, `ambientOilText` und `ambientUsesCompactHeader` (`AmbientHeaderLayout.kt`) sowie `formatDashboardTime`; die Strings `ambient_oil_label` und `ambient_oil_desc`.

<!-- ursprünglich Zeile 319 -->
(der Zustand von 1.17.x bis 1.30.0)

<!-- ursprünglich Zeile 319 -->
**Aus dem auf dem Pixel 8 Pro gerenderten Vorschaubild gemessen** (2026-10-16, `PreviewAmbientStatusRowWithTemp`, Fensterbreite 448 dp, Schriftskala 1,0, Deutsch): „Fr. 16.10. · 09:37“ ist 275,6 dp breit, „18 °C“ 74,7 dp, dazwischen bleiben 61,8 dp Luft bei 16 dp Seitenrand; der Wochentag hat im Deutschen immer drei Zeichen, die Plex-Mono-Breite ist fest.

<!-- ursprünglich Zeile 363 -->
- **Test-Falle:** Tests, die einen echten `WeatherViewModel` bauen und sammeln, müssen dessen

<!-- ursprünglich Zeile 364 -->
`viewModelScope` in einem `finally` **innerhalb** des `runTest`-Blocks canceln, nicht in `@After`:

<!-- ursprünglich Zeile 365 -->
`runTest` leert beim Aufräumen den (per `setMain` geteilten) Scheduler mit `advanceUntilIdleOr`,

<!-- ursprünglich Zeile 366 -->
bevor `@After` läuft — ein dann noch aktiver Polling-Loop läuft in virtueller Zeit davon bis zum

<!-- ursprünglich Zeile 367 -->
`OutOfMemoryError` (s. `WeatherViewModelTest.runVmTest`).

### Tankanzeige (virtuell, seit 2026-10-15, Nutzerwunsch)

<!-- ursprünglich Zeile 371 -->
— vom Test gefunden

<!-- ursprünglich Zeile 371 -->
Die Hälfte ist im Hochformat bei 448 dp rund 177 dp breit, der Balken rund 68 dp (Segmente rund 6 dp), bei 360 dp nur noch rund 24 dp. **Nicht am Motorrad gesehen.**

<!-- ursprünglich Zeile 376 -->
(51 km Reichweite, 40,8 km gefahren ergab `2,0000002`, ohne Toleranz leuchtete ein Segment zu viel)

<!-- ursprünglich Zeile 377 -->
(bis 1.32.7 Prozentschwellen ≥ 40/≥ 20/≥ 5 %)

<!-- ursprünglich Zeile 378 -->
; bis 1.44.1 waren es 5

<!-- ursprünglich Zeile 378 -->
**Falle:** ein Text ohne Zeilenumbruch wird an seiner Breite still gekappt und meldet es nicht (`didOverflowWidth` bleibt false) — der Test misst deshalb, was die Zahl *braucht* (Breite der ersten Ziffer × Ziffernzahl).

<!-- ursprünglich Zeile 379 -->
; bis 1.44.2 2 × 24 dp `onSurface`

<!-- ursprünglich Zeile 380 -->
, seit 2026-10-29, vorher 10

<!-- ursprünglich Zeile 387 -->
(2) **Kachelhöhe:** im Hochformat 170 dp unverändert, im **Querformat schrumpft die Kachelreihe** (am Pixel 8 Pro von 200 auf ≈ 180 dp; die 200 dp sind eine Obergrenze) — **vom Nutzer akzeptiert** (2026-10-15); verworfen: flachere Zeile im Querformat, andere Platzierung.

<!-- ursprünglich Zeile 388 -->
- **Gemessen (Debug, Pixel 8 Pro, 2026-10-15/16, nie ein Fahrzeug):** Balkenhöhe 16,0 dp, Lücke 1,50 dp (gleich der der Drehzahlsegmente) in beiden Ausrichtungen; Segmentzahlen und Farben je Fahrstrecke wie gerechnet; das letzte Segment blinkt (Rot ↔ Deckkraft 0,15). Nach F5 ist der Balken im Hochformat 320 dp breit (Segment ≈ 30,7 dp). Die Zahlen davor in der Vollfassung.

<!-- ursprünglich Zeile 389 -->
**Praxisangaben des Nutzers (keine Messwerte, von Claude nicht gesehen):** Ablesbarkeit der Segmente, Farbstufen, Blinken, der Zahl und der Reserve-Marke am Motorrad „in Ordnung“ (2026-10-16 und 2026-10-26); GPS-Strecke gegen Tageskilometerzähler „in Ordnung“ (2026-10-16).

<!-- ursprünglich Zeile 389 -->
(Daten des Nutzers: 73 Intervalle, Fenster 1/3/5/10: mittlere Abweichung 17,5/20,1/19,7/19,6 %, Median 8,9/12,0/15,5/17,2 %; Sprung nach jeder Tankung 16/9,5/5/3 %; ein Motorrad, kein Beweis; Fenster 3 ist die Entscheidung des Nutzers)

<!-- ursprünglich Zeile 390 -->
- **Test-Fallen:** (1) Die Zeile fasst ihre Kinder zu **einem** Knoten zusammen (`combinedClickable`) — die Spur gibt es nur im **ungemergten** Baum (`useUnmergedTree = true`); `FuelGaugeDeviceTest` (bis Phase 5 `FuelGaugeRowDeviceTest`) liest Segmente und Lücken als Bildpunkte aus der Mittelzeile (`surface` = Lücke, `surfaceVariant` = unbeleuchtet, Ampelfarbe = leuchtend; Kantenpunkte zählen nicht). (2) Blink-Tests brauchen `mainClock.autoAdvance = false` und `advanceTimeBy`. (3) `fakeAppPreferences(fuelRangeFullKm, fuelKmSinceFill)`. (4) `DashboardScreenTest` nutzt das echte `FuelRepository` mit Test-DataStore; ohne Reichweite gibt es keine Tankzeile. (5) `uiautomator dump` liefert bei einem Fehler die **alte** Datei — Zustand am Gerät immer zusätzlich per Bildschirmfoto prüfen.

### Einstellungen: Struktur (seit 2026-10-04, v1.21.0)

<!-- ursprünglich Zeile 394 -->
(2026-12-11, Branch `redesign-phase3`, **released als 1.55.0 am 2026-12-12**, zusammen mit Phase 4; Auftrag des Nutzers, Spec `<intern>/superpowers/specs/2026-12-06-app-redesign-cockpit-pro-design.md`, Plan `<intern>/superpowers/plans/2026-12-11-redesign-phase3-4-settings-transitions.md`)

<!-- ursprünglich Zeile 398 -->
; bis 1.53.x hieß die Gruppe „Fahrzeug“ und hatte die Zeile „Fahrzeuginfo →“, die jetzt der Bereich „Info“ im Reiter „Fahrzeug“ ist

<!-- ursprünglich Zeile 405 -->
Annahme 5 (Release-Schnitt) ist entschieden: Phase 3 und 4 erschienen **gemeinsam als 1.55.0** (versionCode 195); vorher stand dort: kein Release bestellt, `RELEASE_NOTES.md` hatte keinen Eintrag.

<!-- ursprünglich Zeile 408 -->
(auf `onSurfaceVariant` ist dort kein Kontrast geprüft)

<!-- ursprünglich Zeile 409 -->
(33 bis zur Demo-Arbeit: Demo-Zeile, Koppelhilfe und Einführung kamen dazu; 32 bis zu den lokalen Absturzberichten, 31 bis Phase B)

<!-- ursprünglich Zeile 409 -->
, ein Hintergrund dahinter war in der ersten Fassung auf 28 von 31 Zeilen unsichtbar (Befund der Abschlussprüfung, behoben)

<!-- ursprünglich Zeile 411 -->
- **Geprüft (Hoch- und Querformat, Pixel 8 Pro, Debug; nie am Motorrad):** JVM `SettingsLayoutTest` (4), `SettingsCategoryTest` (2), `SettingsCategorySummaryTest` (6), `SettingsSearchTest` (11), `SettingsSearchUiTest` (7), `SettingsIndexSourceTest` (7); Gerät `SettingsHostDeviceTest` (22 seit Phase 4, davon 18 aus Phase 3: beide Layouts, Detail und Pfeil, Systemzurück, Wiederherstellung, Drehung in beide Richtungen, Kategoriezeilen ≥ 64 dp, jeweils eine Zeile je Kategorie mit einem Tipp erreichbar, Verbindungsfehler nur in der Verbindung), `SettingsSearchDeviceTest` (34: Treffer, Sprung und Markierung, bedingte Zeilen, Absturzberichte, Zurück-Reihenfolge, Drehung, Suchziele ≥ 56 dp, Schriftskala 1,3, Markierung als Bildpunkte), `SettingsScreenDeviceTest` (26, an die Kategorien angepasst), `SettingsRowsTest` (9). Die Skripte `scripts/smoke.py` und `scripts/freeze_check.py` öffnen die Kategorie vor der Zeile (`open_settings_category`, `settings_category_action`; Tests in `scripts/test_smoke.py`).

<!-- ursprünglich Zeile 412 -->
- **Läufe auf genau diesem Stand (2026-12-11, `d2ba606c`, Pixel 8 Pro, Debug; Zahlen aus frischem XML):** JVM **4744 Tests, 0 Fehler** (`:app:cleanTestDebugUnitTest :app:testDebugUnitTest`, 36 s); Geräte-Suite **im Hochformat 1388 Tests, 0 Fehler, 1 übersprungen** (`FollowRideSimulationDeviceTest.ride`: Annahme „nur mit `-e simulateRide true`“; 26:37 min); **Lint Debug und Release je 0 Fehler, 10 Hinweise** (AGP-Version, `GradleDependency`, 8× `NewerVersionAvailable`; keiner betrifft diese Arbeit); `scripts/smoke.py --simulator 1.54.1 194` gegen die Debug-App im Hochformat **ALL PASS** (27 Prüfungen, darunter „Kategorie Verbindung öffnet“, „Kategorie Info & Wartung öffnet“), `scripts/freeze_check.py` gegen einen Debug-Build mit `-PsimFreezeAfterSeconds=40` **ALL PASS**. **Gesehen im echten uiautomator-Abzug (Hochformat, Liste):** die Kategoriezeile erscheint **nicht** als ein zusammengefasster Knoten, sondern als **zwei Textknoten** (Titel `Verbindung`, darunter die Zustandszeile `Nicht verbunden`, je ein Knoten mit `text`, leerer `content-desc`); der Abzug im Detail trägt den Zurückpfeil als `content-desc` „Zurück“ und die Lupe als „Einstellungen durchsuchen“ — `find_category_row` greift über den Titel-Knoten, die Skripte brauchten **keine** Korrektur. **Querformat (2026-12-12, `a88b6760`):** die volle Geräte-Suite im Querformat lief erst nach einer Korrektur durch — zwei volle Läufe auf `0c3f14c5` stürzten an derselben Stelle ab (`PreviewsRenderDeviceTest`, nach 254 Tests, „performMeasureAndLayout called during measure layout“; dieselbe Suite auf dem Stand vor Phase 3, `77ac13a7`, lief im Querformat grün mit 1334 Tests); Ursache war die Vorschau `PreviewSettingsSearchDark`: das Suchfeld verlangt den Fokus und hebt damit die echte Tastatur im Fenster des Render-Tests (ein Rennen, einzeln nicht reproduzierbar; das ist die Deutung nach dem A/B-Versuch, der Weg im Compose-Inneren wurde nicht verfolgt). `SettingsSearchTopBar(autoFocus = true)`, die Vorschauen übergeben `false`; der Render-Test schreibt je Vorschau `START <Name>` ins Log. Danach **Querformat 1388 Tests, 0 Fehler, 1 übersprungen** (27:56 min), JVM 4744/0. Zwei Such-Tests musste man im Querformat mit Tastatur bis zum Treffer scrollen lassen (Testfehler, nicht der App). **`smoke.py` im Querformat (2026-12-12, Debug-App, `--simulator`):** scheiterte zuerst bei „Info & Wartung“, weil die linke Kategoriespalte im Querformat nur vier Zeilen ohne Wischen zeigt (echter Dump); `open_settings_category` wischt jetzt die Kategorieliste (`category_scroll_points`, erst nach unten, dann zurück, bei Stillstand Abbruch) — danach ALL PASS im Querformat (27 Prüfungen); das Hochformat ist nach der Änderung nur durch die Python-Tests belegt (davor ALL PASS). Die Release-App wurde nicht angefasst, `scripts/release.sh` nicht gelaufen.

<!-- ursprünglich Zeile 413 -->
- **Inventar gegen die alte Seite (2026-12-11, von Hand und gegen `77ac13a7:SettingsScreen.kt`/`SettingsSections.kt`):** jede Zeile der alten flachen Seite ist in der neuen erreichbar — Verbindung (Überschrift der gekoppelten Geräte, Geräteliste samt Leer-Hinweis, „Alle gekoppelten Geräte“, Watchdog, Basisverzögerung), Anzeige (Farbschema, Einheiten, Dimmen, Track-Karten, Roadbook samt Empfindlichkeit, Hauptmenü ausblenden samt Wetter-Hinweis, GPS-Geschwindigkeit samt Hinweis, Drehzahlgrenze, Getriebe →), Alarme (drei Schalter, sechs Schwellenzeilen, Hinweis), Aufzeichnung, Fahrzeug & Tank (vier Zeilen), Info & Wartung (Absturzberichte nur mit DSN, Daten sichern, App-Logs, App-Info). 31 Index-Einträge, fünf Ausnahmen (Leer-Hinweis, Trennlinie, drei Hinweiszeilen), fünf bedingte Kinder, die Geräte-Zeilen über ihren Präfix: `SettingsIndexSourceTest` hält das für die Zeilen im Quelltext fest; **den Abgleich mit der alten Seite hält kein Test fest** (die alte Seite steht nur in der Git-Historie).

<!-- ursprünglich Zeile 414 -->
- **Test-Fallen aus dieser Arbeit:** (1) Eine `LazyColumn` zählt Kopfzeilen mit: der Index des Scroll-Ziels = Zahl der Einträge davor (Verbindungsfehler, Überschrift) + Position — `settingsDetailItemIndex` ist die eine Stelle, ein Test ohne sie landet eine Zeile daneben. (2) `layoutOverride` ist nötig, weil das Testfenster seine Breite nicht ändert; die Tests setzen `SettingsLayout.Wide` bzw. `.Compact` und prüfen die Drehung mit `StateRestorationTester`, nicht mit einer echten. (3) Ein M3-`ListItem` hat einen **deckenden** Hintergrund: eine Markierung dahinter ist unsichtbar (der Test liest die Bildpunkte der Zeile). (4) Das Suchfeld sitzt im 64-dp-`TopAppBar`: ab Schriftskala rund 1,35 wird es **abgeschnitten** (getestet bei 1,3, nicht darüber). (5) Eine Kategorie, deren Zeilen nur in der Liste des Hosts stehen, findet ein Test nur, wenn die Kategorie gewählt ist. (6) **Eine Vorschau darf keinen Fokus anfordern:** die Tastatur hebt sich im Fenster des Render-Tests, das echte Fenster legt dann während der Messung des Tests aus und der Prozess stirbt (nur im vollen Lauf im Querformat); Vorschauen mit Eingabefeld übergeben `autoFocus = false`.

<!-- ursprünglich Zeile 415 -->
; gebaut, released als 1.55.0

<!-- ursprünglich Zeile 415 -->
(Test `compact_theContainerKeepsItsSizeWhileSliding_soTheSlideIsTheOnlyAnimation`)

<!-- ursprünglich Zeile 415 -->
Tests in `SettingsHostDeviceTest`: `compact_openingADetailSlidesIn_for220ms`, `compact_closingTheDetailSlidesBack`, `wide_switchingACategoryDoesNotAnimateTheLeftList`, dazu der Größen-Test oben (mit angehaltener Uhr).

<!-- ursprünglich Zeile 415 -->
; (3) dass eine **Drehung** keine Animation auslöst, folgt nur aus dem Aufbau (der Zustand liegt im Host), **ist nicht getestet**; (4) **nie von Auge gesehen**, nur mit angehaltener Uhr gemessen; Verhalten bei „Animationen entfernen“ (Entwickleroptionen) und mit der Vorhersage-Zurück-Geste (Android 14+) nicht gemessen

<!-- ursprünglich Zeile 416 -->
- **Läufe nach Phase 4 (2026-12-12, Branch `redesign-phase3` auf `3147b989` plus diese Doku, Pixel 8 Pro, Debug, Hochformat; Zahlen aus frischem XML):** JVM **4751 Tests, 0 Fehler** (`:app:cleanTestDebugUnitTest :app:testDebugUnitTest`); Geräte-Suite **1397 Tests, 0 Fehler, 1 übersprungen** (`FollowRideSimulationDeviceTest.ride`; 31:43 min); **Lint Debug und Release je 0 Fehler, 10 Hinweise**. Danach kam `AppNavHostTransitionsSourceTest` (2 JVM-Tests: `AppNavHost` gibt alle vier Übergänge an den `NavHost`; Mutationsproben erkannt) hinzu, JVM jetzt **4767** (frisches XML, 0 Fehler); Geräte-Suite danach nicht neu gelaufen (nur Kommentare im Geräte-Test geändert, kompiliert). Das Querformat der Geräte-Suite und die Skripte `smoke.py`/`freeze_check.py` sind für diesen Stand **nicht** gelaufen (eigener Schritt).

<!-- ursprünglich Zeile 417 -->
- **Grenzen / nicht belegt (ehrlich):** **am Motorrad nie gesehen** (die Seite ist ein Stand-Bildschirm, aber die Ablesbarkeit der Zustandszeilen, der Markierung in der Sonne und der Zweispaltigkeit im Querformat prüft der Nutzer); die **Suche nur mit eingespielten Eingaben** getestet (`performTextInput`, nie die Systemtastatur); **die Tastatur im Querformat ist in keinem Geräte-Test abgedeckt** (sie verdeckt dort einen Teil der Trefferliste; `imePadding` ist gesetzt, nicht gesehen); das Suchfeld wird ab Schriftskala rund 1,35 abgeschnitten und trägt, sobald Text drin steht, keinen eigenen Namen für TalkBack (der Hinweistext verschwindet); **die spanischen Texte sind meine Übersetzung**, nicht gegengelesen; die Zustandszeilen und Index-Texte sind die der Ressourcen (kein eigener Text im Index); der breite Modus wurde nur auf dem Pixel 8 Pro (rund 890 dp) und per `layoutOverride` geprüft, nicht auf einem Tablet. Das **Querformat des vollen Geräte-Laufs** ist ein eigener Schritt (der Nutzer dreht das Telefon selbst).

<!-- ursprünglich Zeile 423 -->
(am Pixel mit der App-Info nachgestellt)

### Lösch-Vertrag für lokale Daten (seit 2026-10-04, v1.20.0; Verlauf ergänzt mit Phase 3)

<!-- ursprünglich Zeile 441 -->
, gemessen 4×

### Automatische Aufbewahrung (seit v1.24.0)

<!-- ursprünglich Zeile 460 -->
Früher lief das nur beim Öffnen von Verlauf bzw. App-Logs (`init` der ViewModels — entfernt); wer

<!-- ursprünglich Zeile 461 -->
die Seiten nie öffnete, hatte unbegrenztes Wachstum.

### Aufzeichnen ist Beiwerk der Live-Anzeige (seit v1.24.0)

<!-- ursprünglich Zeile 477 -->
**Praxisbestätigung (Angabe des Nutzers, 2026-10-16):** die Zeilen `GEAR` in der Fahrtaufzeichnung „passen“; keine Zahlen, kein Auszug im Repository.

<!-- ursprünglich Zeile 478 -->
; am Fahrzeug nur durch die Angabe des Nutzers bestätigt, dass der Balken grün wird, nicht durch eine Aufzeichnung im Repository. **Praxisbestätigung (Angabe des Nutzers, 2026-10-16):** die Zeilen `OIL_BAR` in der Fahrtaufzeichnung „passen“; keine Zahlen, kein Auszug im Repository

<!-- ursprünglich Zeile 479 -->
**Test-Falle:** eine strenge `ReadingsPipeline`-Attrappe (`mockk<ReadingsPipeline>`) muss `recordDerived` annehmen (`DashboardViewModelTest.strictPipeline`; sie sammelt die übergebenen Zeilen in `Driven.recorded`), sonst scheitert die Sammlung der Ereignisse am ersten Zyklus.

<!-- ursprünglich Zeile 481 -->
**Nicht gemessen:** der Mehraufwand am Takt (Schätzung 0,15–0,3 s je 4. Zyklus).

<!-- ursprünglich Zeile 484 -->
(er nahm Fahrzeugen ohne Geschwindigkeit die GPS-Geschwindigkeit aus der Fahrt und war sonst fast wirkungslos, weil nicht gemeldete Kachel-PIDs bei erfolgreicher Discovery gar nicht erst abgefragt werden)

### Fehlerzustände ehrlich anzeigen (seit v1.24.1)

<!-- ursprünglich Zeile 509 -->
`DashboardUiState.reconnectAttempt` wurde schon vorher gesetzt, aber von keiner Oberfläche gelesen.

### Verbindungs-Entscheidungen gehören unter den Lock (seit v1.24.2)

<!-- ursprünglich Zeile 526 -->
Test-Rahmen: `ObdRepositoryTest.readOnReplacedConnection` baut die Lage nach (Leser wartet auf A, B hält den Lock, A „schließt“, der Leser scheitert, B wird fertig).

### Fahrbetrieb: „fährt“, „frisch“ und „veraltet“ (seit v1.24.3)

<!-- ursprünglich Zeile 561 -->
- **Test-Falle:** Tests, die einen Fluss mit `flowOf(...)` als `livePids` nutzen und `advanceUntilIdle()` rufen, sind unproblematisch (eine

<!-- ursprünglich Zeile 562 -->
beendete Quelle meldet kein Stale); für „Quelle schweigt“ muss der Fluss offen bleiben (`awaitCancellation()`).

### Demo-Modus und Einführung (gebaut 2026-12-20/21, Branch `demo-mode-onboarding`, **nicht released, nicht gemergt**; Auftrag des Nutzers „Entwurf für Wert ohne Adapter und Einführung machen“, danach Umsetzung nach Plan; Spezifikation `<intern>/superpowers/specs/2026-12-20-demo-mode-and-onboarding-design.md`, Plan `…/plans/2026-12-20-demo-mode-and-onboarding.md`)

<!-- ursprünglich Zeile 585 -->
; je Zeile ein Test mit Mutationsprobe und ein Gegentest für den echten Adapter

<!-- ursprünglich Zeile 588 -->
(ein Geräte-Test, der nach der Berechtigung nicht fragen soll, ersetzt sie mit `@UninstallModules` + `@BindValue`)

<!-- ursprünglich Zeile 590 -->
gemessen, Ursache im `NavController` nicht bestimmt;

<!-- ursprünglich Zeile 591 -->
**Die Angabe der üblichen Standard-PINs ist mein Wissen, nicht am MWT_OBD2 geprüft.**

<!-- ursprünglich Zeile 593 -->
**JVM:** `:app:cleanTestDebugUnitTest :app:testDebugUnitTest` zuletzt 5239 Tests, 0 Fehler, 0 übersprungen (frisches XML, 2026-12-21, nach der letzten Korrekturwelle; die Zahlen in „Build & Test (lokal)“ und in den READMEs stammen aus früheren vollen Läufen und sind nicht nachgezogen), je Aufgabe 9 bis 32 Mutationsproben erkannt.

<!-- ursprünglich Zeile 593 -->
**Handtest** (Debug-App, frische Installation, Hochformat, Pixel 8 Pro, Bluetooth- und Benachrichtigungsberechtigung abgelehnt): der Willkommensbildschirm erschien einmal; die Demo lief mit simulierten Werten; kein Vordergrunddienst (`dumpsys activity services` leer), keine Benachrichtigung, die Fahrtenliste leer; „Demo beenden“ führte in den Vorschau-Zustand; „Einführung“ öffnete die Seite; ein Kaltstart danach zeigte das Dashboard. **Nicht von Hand geprüft:** Querformat, Tank- und Kilometerzähler, die Koppelhilfe-Seiten, das Erteilen der Berechtigung, ein echter Adapter, der Weg „Update mit früher abgelehnter Berechtigung“ (nur durch Code und Quelltext-Tests gestützt), nichts am Motorrad.

<!-- ursprünglich Zeile 594 -->
**am Motorrad nichts gesehen**;

<!-- ursprünglich Zeile 594 -->
; **die neuen Texte (Englisch, Deutsch) und die spanischen sind mein Wortlaut, von niemandem gegengelesen**; die Schritttexte der Koppelhilfe und die PIN-Angabe sind nicht mit einem Adapter geprüft; `firstInstallTime == lastUpdateTime` bei einer Neuinstallation ist die Annahme der Spezifikation, nur am Pixel gesehen; **der echte Systemdialog** für Bluetooth und Benachrichtigungen ist im Geräte-Test nicht bedienbar (getestet über `PermissionRequester`/`BluetoothPermissionChecker`-Nähte), ebenso „Nur dieses Mal“ und die dauerhafte Ablehnung; die Release-Variante (R8) der Demo-Zeile und der Abschirmung wurde nicht gestartet; ein Release gibt es nicht, `RELEASE_NOTES.md` und die Version sind unberührt

<!-- ursprünglich Zeile 594 -->
Offen aus den Durchsichten: `TracksScreen` und `TrackFollowScreen` haben je eine eigene private Kopie von `openAppSettings` (niedrig); `welcomeAtStart` wird bei jedem `onCreate` gelesen (auch nach einer Drehung; rund 3 ms, nicht übersprungen).

<!-- ursprünglich Zeile 595 -->
- **Test-Fallen:** (1) Ein M3-`ListItem` fasst seine Kinder zusammen: ein Test-Tag auf einem Text darin gibt es **nur im ungemergten Baum** (`useUnmergedTree = true`; die `assertCountEquals(0)`-Prüfungen im gemergten Baum sind sonst leer). (2) Ein Geräte-Test, der nach der Bluetooth-Berechtigung nicht fragen soll oder sie braucht, bindet `BluetoothPermissionChecker` per `@UninstallModules(BluetoothPermissionModule::class)` + `@BindValue`; `GrantPermissionRule` bliebe für den Rest des Laufs erteilt und bräche `PermissionPromptDeviceTest`, der sie fehlend braucht (ein Entzug im Test beendet den Prozess). (3) **Ein echter Systemdialog kann zwischen Geräte-Testklassen stehen bleiben** (die Wartungserinnerung fragt beim Einschalten; der Test setzt einen `PermissionRequester` ein, der sofort antwortet) — erst der volle Lauf zeigt es. (4) `switchTab` zum Startziel direkt nach einem `popBackStack` tut nichts (s. oben): Tests und Code nach so einem Pop mit `popBackStack(route, false)` arbeiten lassen. (5) Eine Zeile mit zwei Textknoten (Willkommens-Einführung) hat im gemergten Baum keinen zusammengefassten Text — die zwei Zeilen einzeln suchen. (6) Strenge `mockk<ScannedDevice>()` müssen ihren `type` nennen, sobald `reconnect()`, `disconnectByUser()` oder `setMoving` sie anfassen; `IdleObdRepository` stubbt `isDemo`, `isDemoFlow` und `reconnecting` (ein relaxter Mock liefert Flüsse, die beim Sammeln hängen). (7) Ein Test, der den Hinweis in einer Kachel sieht, braucht genug Höhe: bei 120 dp (Mindesthöhe) entfällt der Hinweis absichtlich.

### Verbindungsaufbau: begrenzt und abbrechbar (seit v1.24.6)

<!-- ursprünglich Zeile 606 -->
- **Test-Falle:** `runTest` + echte Threads (`FakeObdConnection`, `Dispatchers.IO`) + Frist: Die virtuelle Zeit springt weiter, sobald der Test nur wartet — die 60-s-Frist liefe sofort ab.

<!-- ursprünglich Zeile 607 -->
Tests, die NICHT die Frist meinen, setzen `repo.connectTimeoutMs = Long.MAX_VALUE`; Tests mit hängenden Verbindungen nehmen `runTest(timeout = 10.seconds)` und geben ihren Latch

<!-- ursprünglich Zeile 608 -->
im Test-Body frei (sonst blockiert ein roter Test sich selbst).

<!-- ursprünglich Zeile 611 -->
Ein zusätzliches Mitloggen der Rohantwort allein brachte nichts Neues (sie stand schon im Log, leer).

<!-- ursprünglich Zeile 611 -->
**Zwei einmalige Diagnose-Runden am Motorrad (1.44.4 und 1.44.5, 2026-10-26) haben es eingegrenzt und sind mit 1.44.6 wieder entfernt** (Nutzer: „ja, bitte a) den diagnosecode wieder entfernen“, Protokoll Punkt 69; die Technik steht in der Git-Historie: Commits `42e0d31` und `d3ec2fd`, Tags `v1.44.4` und `v1.44.5`). Beide Runden stellten nach einem fehlgeschlagenen Auslesen beim Verbinden einmal je App-Start eine Reihe rein lesender Befehle und schrieben die rohen Antworten als eine INFO-Zeile ins App-Log (die zweite Runde änderte dazu zeitweise Einstellungen des Adapters, `ATSTFF` und `ATH1`, und stellte sie zurück).

<!-- ursprünglich Zeile 611 -->
; `ATH1` zeigte keine Kopfzeilen und `ATSTFF` blieb ohne erkennbare Wirkung (die zweite Runde dauerte unter 2 s; Schluss aus Antworten und Laufzeit, nicht direkt belegt)

<!-- ursprünglich Zeile 611 -->
(mit normalem Zeitlimit, mit „langem“ und mit „Kopfzeilen an“ gleich)

<!-- ursprünglich Zeile 611 -->
**Nicht belegt:** ob ein anderer Adapter (der Protokoll, Kopfzeilen und rohe Antworten zeigt) daran etwas ändert, ob Adapter oder Steuergerät die Ursache von „`03` leer“ ist und ob das Steuergerät nur langsam antwortet (mit diesem Adapter nicht prüfbar); der Nutzer vermutet, dass beide nicht voll standardkonform sind — die Daten widersprechen dem nicht, belegen aber nicht, welcher von beiden. Ein anderer Adapter ist nicht bestellt. **Release 1.44.6 (2026-10-26, Tag `v1.44.6` = `bcecdfd`, Rückbau-Commit `6f66c11`; Auftrag „ja, bitte a) den diagnosecode wieder entfernen und einen sauberen Release commiten, pushen und auf dem Gerät installieren“):** `scripts/release.sh --install` (Revision == HEAD, Zertifikat stimmt, JVM-Tests im Lauf des Skripts, Archiv `~/obd2-release-archive/1.44.6`), Release-App auf dem Pixel 8 Pro installiert, Smoke-Test ALL PASS (App-Info nennt 1.44.6 / 144; das Telefon war nach dem Installieren gesperrt, der Nutzer hat entsperrt). Vor dem Release frisch gelaufen, auf genau diesem Code: 2901 JVM-Tests (frisches XML, 0 Fehler), Lint Debug und Release 0 Fehler / dieselben 4 Hinweise, Docs-Tests grün. **Nicht gelaufen:** die Geräte-Tests (die sieben Dateien der Diagnose stehen exakt auf dem Stand von `075ec52`, für den der letzte volle Lauf mit 788 Geräte-Tests lief — **kein neuer Lauf auf dem Rückbau**).

### Sitzung und Vordergrunddienst (seit v1.24.7)

<!-- ursprünglich Zeile 626 -->
Mutationsproben 16/16 erkannt (zwei erst nach Schärfung der Tests).

<!-- ursprünglich Zeile 627 -->
- **Ausgelagert nach `docs/claude-history/sitzung-f8-und-website.md` (wörtlich, 31 datierte Bau-Chroniken; Inhalt in der Reihenfolge):** F8 Task 6 (2026-11-18, released als 1.46.0); F8 Task 7 (2026-11-18, released als 1.46.2); F8 Task 8 (2026-11-21, released als 1.47.0); F8 Task 9 (2026-11-22, released als 1.47.0); F8 Task 10 (2026-11-22, released als 1.47.0); F8 Nachtrag; Die Einstellungs-Tests waren vom Platz abhängig (2026-11-22, behoben); Nachfahren als Sitzung, Roadbook-HUD und Auto-Zoom (2026-11-22, released als 1.48.0, versionCode 172; Auftrag des Nutzers; Nachtrag zum Roadbook-HUD (2026-11-22, nach 1.48.0, noch nicht released; Wünsche des Nutzers; HUD doppelt so hoch und 30 % breiter (2026-11-22, Auftrag des Nutzers mit Vorher-Bild; released als 1.48.2, versionCode 174, Tag `v1.48.2` = `0dc0f3a1; Karte in der Trackansicht (2026-11-22, released als 1.49.0, versionCode 175; Auftrag des Nutzers; Statuszeile beim Nachfahren (2026-11-23, released als 1.49.2, versionCode 177; Anlass; Karte im HUD (2026-11-23, released als 1.49.3, s. nächster Punkt; Auftrag des Nutzers „1. und 2. umsetzen“ auf die Frage nach Spike, Mail-Entwurf und ; Roadbook früher, kürzer, empfindlicher und Tracknamen live (2026-11-23, nach 1.49.3, nicht released; Rückmeldung des Nutzers nach einer Fahrt mit dem ; Nach `SessionEvent.Failed` sauber beenden (2026-11-25, released als 1.49.5; Auftrag des Nutzers „Bitte Option 2) umsetzen“ auf meine Entscheidungsvorl; Website 1.5.0; Website 1.5.1; Website 1.5.2; Website 1.5.3; Geräte-Suite repariert (2026-11-23, nach 1.49.3, Auftrag „die Tests sollten laufen!“; kein Release); Kleine technische Reste abgearbeitet (2026-11-28, Auftrag des Nutzers; noch nicht released, kein neuer Versionsstand); Website 1.6.1; Website 1.6.2 und README; Nachfahren endet mit der App und zwei Fixes der QS-Runde vom 2026-11-29 (released als 1.49.8, versionCode 183; Aufträge des Nutzers; Einzelexport aus der Track-Liste und Wegpunkte (2026-11-29, committet `f9867fe7`, ; Wegpunkte ein- und ausblenden, Namen nach Wegpunkten im Bild (2026-11-29, committet, ; Karte je Track (2026-11-29/30, ; Zeitraum der Auswertung und Kartendaten aktualisieren (2026-11-30, ; Schalter „Karten der Tracks laden“ (2026-11-30, ; Schalter „Karten der Tracks laden“; Karten-Download von Hand am Gerät durchgespielt (2026-11-30, Pixel 8 Pro, Debug-App 1.52.1, ein Gast-WLAN, echte Quelle `build.protomaps.com`, erfunde.

<!-- ursprünglich Zeile 635 -->
Vorher lag der Aufruf im `try` des Verbindungsaufbaus: eine STEHENDE Verbindung wurde als „Reconnect-Versuch fehlgeschlagen“ geloggt, `Connected` blieb aus.

<!-- ursprünglich Zeile 638 -->
**Auf dem Gerät nicht ausgelöst** (die Ablehnung lässt sich nicht erzwingen, ohne die Berechtigung zu entziehen, was den Testprozess beendet): abgesichert nur über JVM-Tests der Entscheidung.

<!-- ursprünglich Zeile 650 -->
**Am Fahrzeug nicht geprüft** — der Wechsel im laufenden Betrieb ist per JVM-Tests der Entscheidung und Geräte-Tests des gemerkten Typs abgesichert.

<!-- ursprünglich Zeile 651 -->
- **Test-Falle:** Arbeit im `backgroundScope` eines `runTest` läuft mit `runCurrent()`, **nicht** mit `advanceUntilIdle()` — das hört auf, sobald nur noch Hintergrundaufgaben übrig sind, und führt sie nicht aus.

### Touch-Ziele und Barrierefreiheit (seit v1.24.8)

<!-- ursprünglich Zeile 657 -->
Gemessene Ausgangswerte vor v1.24.8:

<!-- ursprünglich Zeile 658 -->
Touch-Fläche 48 dp (sichtbar 40 dp) bei Button, TextButton, IconButton.

<!-- ursprünglich Zeile 664 -->
- **Messen:** `assertHeightIsAtLeast` sieht nur die sichtbare Fläche (ein IconButton meldet 40 dp). Touch-Tests lesen `fetchSemanticsNode().touchBoundsInRoot` (`TouchTargetTest.assertTouchTarget`).

<!-- ursprünglich Zeile 672 -->
- **Test-Fallen:** (1) Der Inhalt von `AppInfoScreen` scrollt (mit der Zeile „Absturzberichte“ passt er im Querformat nicht mehr auf den Schirm) — Tests scrollen mit `performScrollTo()` zur Zeile. (2) `SettingsScreenDeviceTest.scrollToClearView` schiebt eine Zeile am **Listenende** per

<!-- ursprünglich Zeile 673 -->
Rückwärts-Scroll wieder aus dem Sichtbereich — dort genügt `performScrollToNode` (`waitUntilBottomSwitchIs`); eine nicht komponierte LazyColumn-Zeile gibt es im Baum nicht.

### Fahrten importieren (gebaut 2026-11-03, Auftrag des Nutzers: „Die Fahrten sind exportiert. Ich benötige eine Funktion um auch die Fahrten zu importieren.“; **released als 1.44.20**; **die Bedienung ist inzwischen die Seite, s. „Daten sichern und wiederherstellen“**)

<!-- ursprünglich Zeile 689 -->
Anlass: der Umzug von der alten App (Launcher „BOM“) in die neue — Android behandelt sie als zwei Apps; die Fahrten gab es nur als Export-Datei.

<!-- ursprünglich Zeile 697 -->
Gemessen (Pixel 8 Pro, Debug): 150 000 Zeilen in 2,3–2,4 s.

<!-- ursprünglich Zeile 699 -->
- **Gegen die echte Datei geprüft** (2026-11-03, 9,7 MB aus der alten App, nur gelesen, nichts davon im Repository): 224 774 Zeilen, 61 Fahrten, 0 abgelehnt, 61 neu; Beginn, Ende, Zeilenzahl jeder Fahrt, Herkunftszahlen und PID-Liste stimmen mit einer unabhängigen Python-Rechnung überein. Von Hand am Gerät durchgespielt (Debug-App, Querformat, echter Dateidialog): Vorschau → Import „61 Fahrten importiert“ → zweiter Import „Nichts zu importieren, schon in der App“; dabei fiel auf, dass die Messwerte ohne Tausendertrennzeichen standen — behoben mit `%1$,d` in `trip_import_readings`, ein Geräte-Test hält es fest. Die Daten standen nur in der **Debug**-App und sind mit `pm clear` gelöscht; die Release-App und ihre Daten habe ich nicht angefasst.

<!-- ursprünglich Zeile 700 -->
**Grenzen / nicht belegt:** der Systemdialog zur Dateiwahl ist im Geräte-Test nicht bedienbar (getestet ist alles dahinter mit `file:`-Uris); nicht gesehen: Abbruch im Dateidialog, eine zweite Datei mit teils neuen Fahrten über den Dialog, das Hochformat; mit der Release-App habe ich den Import nicht benutzt; eine Fahrt, die der Nutzer **nach** der Vorschau selbst aufzeichnet und die eine Fahrt der Datei berührt, würde doppelt; die Zeitstempel der Datei gelten wie sie sind (zeigt die Uhr der Quelle falsch, steht die Fahrt zu falscher Zeit, die 90 Tage rechnen von dort);

<!-- ursprünglich Zeile 701 -->
- **Test-Fallen:** (1) Der Inhalt der Vorschau scrollt: im Querformat liegt unten, was im Hochformat noch zu sehen ist — `performScrollTo()` vor `assertIsDisplayed()`. (2) Ein Test, der Sitzungen für „schon vorhanden“ anlegt, braucht Beginn und Ende **um die Messwerte herum** (`repo.startSession()` setzt `startTime` auf „jetzt“, die Messwerte eines Tests liegen Tage zurück). (3) Wegwerf-Tests, die „jetzt“ brauchen, nehmen `System.currentTimeMillis()`, nie eine feste Zahl. (4) `mockkStatic("androidx.room.RoomDatabaseKt")` für `withTransaction`, aufgeräumt in `@After`; die Attrappe führt den Block aus und merkt sich, ob sie in der Transaktion ist.

### App-Log exportieren (released als 1.41.0, versionCode 132; Auftrag des Nutzers 2026-10-20, Protokoll Punkt 61; **die Bedienung ist inzwischen die Seite, s. „Daten sichern und wiederherstellen“**)

<!-- ursprünglich Zeile 705 -->
Anlass: das App-Log der Fahrt vom 16.10. war nicht mehr da (vom Nutzer gelöscht), der Vergleich mit der eingefrorenen Fahrt 60 ließ sich nicht machen. Der Nutzer wollte „analog zu den Fahrten Gesamt“; Ansatz vorher erklärt und bestätigt.

<!-- ursprünglich Zeile 706 -->
(bis 1.44.20 ein Dialog mit „n Log-Einträge als eine CSV-Datei“ und Speichern · Teilen · Abbrechen; Test-Tags `APP_LOG_EXPORT_SAVE_TEST_TAG`/`…_SHARE_…`)

<!-- ursprünglich Zeile 710 -->
**Grenzen / nicht belegt:** der Dateidialog und das Teilen-Menü des Systems lassen sich im Geräte-Test nicht bedienen — belegt sind das Schreiben ins Ziel (Datei-`Uri`) und was der Bildschirm von der Exporter-Attrappe verlangt, **nicht** der echte Weg durch die Systemdialoge (**„Speichern“ am echten Dateidialog benutzt der Nutzer** — am 2026-10-20 12:13 lag `applog_20261020T101328491Z.csv` in Downloads, 24 605 Bytes, 315 Zeilen, Kopfzeile `timestamp,level,message`, Zeit aufsteigend, vom 18.10. 21:21 bis 20.10. 12:06 (von mir per `adb` gelesen, Dateiname wie vom Vorschlag der App); **„Teilen“ ist nach Angabe des Nutzers erledigt (2026-10-26, keine Einzelheiten, von Claude nicht gesehen)**, Abbruch im Dateidialog nicht gestartet).

### Daten sichern und wiederherstellen (released als 1.45.0, 2026-11-08; Fehlerbild beim Einlesen seit 1.45.2, Export-Hinweis seit 1.45.4)

<!-- ursprünglich Zeile 729 -->
Ein strenger `mockk<TransferImporter>` braucht den Stub `displayName(any())`.

<!-- ursprünglich Zeile 730 -->
; Einstellungen, Zähler und Fehlerhistorie sind nie durch einen **echten Umzug** zwischen zwei Installationen gelaufen, nur als Runde im Test

<!-- ursprünglich Zeile 731 -->
- **Nicht belegt:** Dateidialog (Speichern/Öffnen) und Teilen-Menü sind im Geräte-Test nicht bedienbar (erscheinen vor der Test-App); getestet ist alles dahinter mit `file:`-Uris und einem `ActivityResultRegistry`. Spanische Texte sind meine Übersetzung.

<!-- ursprünglich Zeile 732 -->
- **Test-Fallen:** (1) Der Test-Tag `transfer_import_part_*` sitzt auf der Spalte, Kästchen findet man über `isToggleable() and hasText(Teilname)`. (2) `launchSingleTop` und das Doppeltippen: Navigations-Tests halten die Uhr an und zählen den Back Stack. (3) `callOriginal()` in `coAnswers` auf einem `spyk`-Suspend-Setter erzeugt eine `ClassCastException`. (4) Abbruch-Tests mit DataStore laufen in `runBlocking` mit `Dispatchers.Default`, nicht in `runTest`. (5) Der Fahrt-Beginn nach einem Import ist der kleinste Zeitstempel ihrer Zeilen, nicht der aufgezeichnete. (6) Geräte-Tests, die nur kompiliert wurden, sind rot-verdächtig. (7) Die Referenz-`JSONObject` der JVM ordnet Schlüssel nicht — `settingsToJson` schreibt den Text von Hand.

<!-- ursprünglich Zeile 733 -->
. Tests je Teil: `…/transfer/*Test`, `TransferRoundTripDeviceTest` (Runde hin und zurück), `DataTransfer*DeviceTest`

### Lokale Absturzberichte (gebaut 2026-12-19, **released als 1.60.0 (versionCode 200)**, Branch `local-crash-reports` am 2026-12-20 lokal nach `main` gemergt; Auftrag des Nutzers „Nur lokal plus Teilen“; Spezifikation `<intern>/superpowers/specs/2026-12-19-local-crash-reports-design.md`, Plan `…/plans/2026-12-19-local-crash-reports.md`)

<!-- ursprünglich Zeile 742 -->
**Grenzen / nicht belegt:** **Am Gerät (Pixel 8 Pro, 2026-12-20, Debug-App): die volle Geräte-Suite lief im Hoch- und im Querformat (je 1530 Tests, 0 Fehler, 1 übersprungen), der Absturz wurde per `DebugCrashReceiver` von Hand ausgelöst und Hinweis, Liste, Bericht, Kopieren am Bildschirm gesehen (Querformat); nicht gesehen: Teilen-Menü, Issue-Formular, Löschen mit Rückgängig, Auszug mit echten Log-Zeilen; die Obergrenze von fünf Berichten ist nur per JVM-Test belegt (Android stoppt eine Absturzschleife nach dem zweiten Absturz selbst).** Weiter:

<!-- ursprünglich Zeile 742 -->
; **die spanischen und deutschen Texte sind mein Entwurf, nicht gegengelesen**; **Website und Datenschutzseite sind erst mit Task 6 nachgezogen** (kein Upload ohne Auftrag); README-Testzahlen (4934) stehen bis zum Release auf dem alten Stand; offene Kleinigkeiten der Abschlussprüfung: „gesehen“-Marke feuert auch bei Drehung der Seite, Hinweis geht bei Neuaufbau der Activity verloren, zwei Zeilen „Absturzberichte“ in Info & Wartung (lokal und Sentry-Schalter), Suppressed-Ausnahmen fehlen im Bericht

### Absturzberichte (Sentry) zur Laufzeit abschaltbar (seit v1.24.8, B33)

<!-- ursprünglich Zeile 750 -->
; das Release-APK wurde dadurch von 5,73 auf 2,92 MB kleiner

### Release-Signatur und Geheimnisse (seit v1.24.7, B31)

<!-- ursprünglich Zeile 763 -->
(116 → 106 Einträge)

<!-- ursprünglich Zeile 764 -->
(am Gerät geprüft: `ls -ld ~/.android-keys` wird abgelehnt)

<!-- ursprünglich Zeile 764 -->
Am Gerät mit `--dry-run` geprüft: alle fünf Formen werden abgelehnt, ein normaler `git push origin main` bleibt erlaubt.

<!-- ursprünglich Zeile 766 -->
; **Stand 2026-10-13: angelegt** — gesichert am 13.10.2026 12:55, Passwörter mitgesichert (Angabe des Nutzers, Entscheidungsprotokoll `<intern>/qa/2026-10-12-decisions.md`, Punkt 2; der Fingerabdruck der Kopie stimmte laut Nutzer mit dem damaligen Pin überein — das ist der **alte** Schlüssel `<old-key>.jks`, seit 2026-11-08 nicht mehr der Pin, s. „Schlüsselwechsel“ unten; vorher, am 2026-10-12, gab es keine Zweitkopie)

<!-- ursprünglich Zeile 767 -->
; der Fingerabdruck stammt vom Nutzer (er nannte ihn im Chat, ich habe den Schlüssel nie gesehen; **am 2026-11-08 hat `scripts/release.sh` das APK gegen den Pin gehalten: Zertifikat entspricht** — `apksigner` nannte `CN=adv990de` und denselben SHA-256)

<!-- ursprünglich Zeile 767 -->
(2026-11-08, „ja, ja“ auf meine Frage nach Zweitkopie und gesichertem Paket, ohne Einzelheiten; den Fingerabdruck der Kopie habe ich nicht gesehen, ob sie gegen den Pin geprüft wurde, ist nicht bekannt)

### Bluetooth: nur klassisch, nur gekoppelt (seit v1.24.9)

<!-- ursprünglich Zeile 772 -->
; die README warb trotzdem mit BLE-Adaptern

<!-- ursprünglich Zeile 775 -->
**Auf API ≤ 30 nicht am Gerät geprüft** (das Testgerät ist API 37; ein Test auf älteren Android-Versionen ist nach Entscheidung des Nutzers vom 2026-10-12 nicht notwendig und steht nicht im Backlog).

### Start ohne Blitz (seit v1.24.9)

<!-- ursprünglich Zeile 780 -->
am Pixel gemessen: ~3 ms für den ersten Zugriff beim Kaltstart;

<!-- ursprünglich Zeile 781 -->
; vorher `emptyList()` bzw. Standard

### Statusleiste und System-Splash (seit v1.24.10)

<!-- ursprünglich Zeile 787 -->
(am Pixel mit „Standard + Hell“ bei dunklem System nachgestellt und behoben)

<!-- ursprünglich Zeile 789 -->
; gemessen war er `#303030` (das neutrale `DayNight`-Grau)

<!-- ursprünglich Zeile 794 -->
- **Messen des Splash am Gerät:** Der Splash steht nur wenige Millisekunden (Release: 153–170 ms bis zur Anzeige, gemessen). Ein Bild direkt nach `am start` zeigt meist die Startanimation über dem Homescreen oder — **liegt der Task noch in den zuletzt benutzten Apps — dessen letzten Schnappschuss** statt des Splash (Android nimmt dann

<!-- ursprünglich Zeile 795 -->
das Schnappschuss-Fenster). Brauchbar: Task aus der Übersicht wischen, dann `am start -D …` (hält den Start vor dem ersten Frame an, der Splash bleibt stehen; der Systemdialog „Waiting For Debugger“ dunkelt ihn gleichmäßig ab, der Faktor ≈ 0,35 ist aus dem Standard-Schema kalibriert) und die Hintergrundfarbe samplen.

<!-- ursprünglich Zeile 796 -->
Dasselbe Schnappschuss-Fenster zeigt Nutzern mit einer noch in der Übersicht liegenden App deren letztes Bild — dann spielt die Splash-Farbe keine Rolle.

### Helligkeit: voll am Tag, gedimmt bei Dämmerung und Nacht (2026-11-18, Auftrag des Nutzers; Entscheidungen des Nutzers: Schalter standardmäßig **an**, **drei** Stufen)

<!-- ursprünglich Zeile 801 -->
**NIGHT war bis 1.46.2 0,2** und dem Nutzer bei 21 lx auf der Fahrt noch zu hell, Angabe vom 2026-11-18: „könnte noch weiter reduziert werden“;

<!-- ursprünglich Zeile 801 -->
— **nicht an der Fahrt gesehen**, nur nachgestellt nach der Angabe des Nutzers

<!-- ursprünglich Zeile 804 -->
(damals 37, seit der Wartungserinnerung **47** Einstellungen)

<!-- ursprünglich Zeile 805 -->
- **Praxisangabe des Nutzers (2026-11-18, mit 1.46.1 auf einer Fahrt im Dunkeln):** die Helligkeit bei Dunkelheit sei „viel besser“, die Blendung merklich weniger; für seinen Geschmack dürfe sie noch weiter sinken. Der App-Log trug einen Wechsel bei **21 lx (Median)**, also die Nachtstufe (unter 30 lx), damals 0,2 — daraus die Senkung auf 0,1. Keine weiteren Zeilen, keine Messwerte, von Claude nicht gesehen. **Danach mit 1.46.3 (Nachtstufe 0,1), Angabe des Nutzers (2026-11-21): „Die Helligkeit ist jetzt optimal nachts“** — ohne Einzelheiten (Wetter, Lux-Wert, Gegenlicht), von Claude nicht gesehen; die Dämmerungsstufe (0,5) und die Schwellen sind damit nicht bewertet.

<!-- ursprünglich Zeile 808 -->
**Grenzen / nicht belegt:** Die Verdrahtung `MainActivity` → Sensor → Fensterhelligkeit hat **keinen automatischen Test** (die Activity lässt sich im Geräte-Test nicht starten, ohne die echte Debug-App zu verändern); sie ist nur durch die reinen Teile und die Sensor-Tests belegt. **Am Motorrad nicht gesehen:** weder die Stufen noch das Spiegeln im Visier noch die Lesbarkeit bei gedimmter Anzeige; ob 0,5 und 0,1 passen, entscheidet der Nutzer auf einer Fahrt in der Dämmerung. Der Lichtsensor des Pixel 8 Pro liefert (Test): ein Wert ≥ 0 nach der Anmeldung; wie schnell er bei Lichtwechsel meldet, ist nicht gemessen.

### Wetter-Client und Repository-Hygiene (seit v1.24.11)

<!-- ursprünglich Zeile 824 -->
Letzter Lauf über die ganze Historie: 0 Treffer.

<!-- ursprünglich Zeile 827 -->
Die Wortlaute von Kodex und „Namen und Marken“ sind mein Entwurf, keine Rechtsberatung.

<!-- ursprünglich Zeile 828 -->
Die englische Fassung ist mein Text, ungegengelesen.

### Herkunft eines Messwerts (seit v1.25.0)

<!-- ursprünglich Zeile 837 -->
Ein früher exportiertes, nie ausgeliefertes `4.json` (Kopie von 3.json, Commit 1c9e3f6) wurde vom echten Schema ersetzt.

### Zeitlimit-Richtlinie und Altbytes (seit v1.25.0, PRO-13)

<!-- ursprünglich Zeile 845 -->
Vorher lief die Freeze-Frame-Schleife mit allen ~40 PIDs weiter (bei einem stillen Adapter 40 × 5 s) und meldete „keine Daten“.

<!-- ursprünglich Zeile 848 -->
**Am Fahrzeug nicht geprüft** — nur per Test (Mutation: ohne das Verwerfen scheitern zwei Tests).

<!-- ursprünglich Zeile 849 -->
- **Test-Falle:** Ein Adapter-Fake, der alle Antworten schon VOR dem ersten Befehl im Eingang liegen hat (`ByteArrayInputStream` mit allem), verträgt das Verwerfen nicht. `ElmControllerTest.ScriptedAdapter` gibt eine Antwort erst frei, wenn ein Befehl geschrieben und geflusht wurde — wie der echte Adapter;

<!-- ursprünglich Zeile 850 -->
`stale =` legt die verspätete Antwort eines früheren Befehls vorab in den Eingang.

<!-- ursprünglich Zeile 852 -->
Bis 1.26.0 wurde -1 ohne ein einziges Byte schon als Verlust gemeldet, eine **halbe Antwort** (Bytes da, Prompt fehlt) aber als Ergebnis zurückgegeben — der Abriss fiel erst beim nächsten Befehl auf.

<!-- ursprünglich Zeile 853 -->
Tests: `ElmControllerTest` (halbe Antwort → `ConnectionLost`; eine vollständige Antwort bleibt eine Antwort, auch wenn der Strom danach endet). **Am echten Adapter nicht geprüft** (das Fake bildet -1 nach). Ein vorab gefüllter `ByteArrayInputStream` taugt für so einen Test nicht (das Verwerfen der Altbytes frisst ihn) — `ScriptedAdapter`.

### Eingefrorene Werte erkennen (umgesetzt 2026-10-20, released als 1.40.0, versionCode 131; Auftrag des Nutzers nach einer Fahrt, Protokoll Punkt 60)

<!-- ursprünglich Zeile 857 -->
**Der Fall:** Der Nutzer sah auf der Fahrt vom 2026-10-20 alle Kacheln und den Drehzahlbalken stehen, ohne Band, mit grünem Verbindungspunkt; die GPS-Aufzeichnung lief weiter. Beendet hat er es, indem er das Motorrad abstellte und die App beendete. **Aus der CSV aller Fahrten nachvollzogen** (Fahrt 60, 28 Minuten): ab Fahrtminute 12,6 standen Drehzahl (1612), Kühlmittel (79 °C) und Spannung (13,7 V) **15 Minuten lang bis zum Ende** auf demselben Wert, während die GPS-Geschwindigkeit von 0 bis 106 km/h lief; jede Zeile trug einen neuen Zeitstempel, alle Fahrzeugwerte kamen in jedem Zyklus — **die Abfrage hing nicht**, das Fahrzeug (oder der Adapter) antwortete mit denselben Werten, und der Takt wuchs dabei von rund 1,15 auf 1,6 s (Antwort je Befehl von rund 0,1 auf 0,35 s).

<!-- ursprünglich Zeile 857 -->
**Nicht neu:** Fahrt 52 (2026-10-16) zeigt dasselbe (ab Fahrtminute 12,5 acht Minuten bis zum Ende, Drehzahl 4619, auch im Stand); in den übrigen 13 Fahrten standen die Werte bei laufendem Motor höchstens 5 Zyklen (rund 6 s) am Stück. **Auffälligkeit, Ursache offen:** beide Fälle begannen 757 bzw. 759 s nach Fahrtbeginn, sechs andere Fahrten liefen länger, ohne einzufrieren — kein einfacher Timer.

<!-- ursprünglich Zeile 858 -->
**Aus dem App-Log der Fahrt 60 (Bildschirmfoto des Nutzers):** die Fahrt begann nach **zwei fehlgeschlagenen Verbindungsversuchen** („read failed, socket might closed or timeout, read ret: -1“), der dritte gelang, und **das Auslesen der Fehlercodes beim Verbinden lieferte eine leere, unlesbare Antwort** („Fault-code read failed: UnknownResponse: Unknown response:“). Zum Einfrieren steht **keine Zeile** im Log (nichts hat es bemerkt); das Ende war ein Verbindungsverlust („OBD connection lost, reconnecting“) mit fehlgeschlagenem Neuverbinden, wie beim Abschalten des Adapters mit dem Motorrad. **Ob ein holpriger Start mit dem späteren Einfrieren zusammenhängt, ist offen** (die Daten zeigen nur das Zusammentreffen in dieser einen Fahrt; für Fahrt 52 und die nicht eingefrorenen Fahrten ist die Gegenprobe **nicht mehr möglich**: der Nutzer hat das App-Log vom 16.10. gelöscht (Angabe, 2026-10-20) — der Zusammenhang bleibt eine Beobachtung an einer Fahrt und lässt sich erst bei einem weiteren Fall prüfen; das Log gehört dafür beim nächsten Einfrieren gesichert, bevor es gelöscht oder von der 30-Tage-Aufbewahrung entfernt wird).

<!-- ursprünglich Zeile 859 -->
; bis 1.44.6 waren es 20, s. „Vierter Fall“ unter „Fehlende Werte laut anzeigen“

<!-- ursprünglich Zeile 860 -->
**Tests:** `FrozenValuesDetectorTest` (16), `FrozenValuesGuardTest` (9), in `ReadingsPipelineTest` 10 (Reconnect mit Grund im Log, kein zweiter Reconnect und Halten nach dem Neuverbinden samt „Keine aktuellen Werte“, Rückkehr der Werte, sich ändernde Werte, stehender Motor, die 60-s-Einstellung an beiden Seiten der Grenze, Reentrancy-Rennen von `isConnectedFlow`, eine Verbindung, die beim Trennen stirbt, Nutzer-Trennen), in `ObdRepositoryTest` 5 (`dropFrozenLink`: Diagnose, ATRV ohne Antwort, kurze einzeilige Antworten, ohne Verbindung, kein Nutzer-Trennen). **Mutationsproben:** 19 Änderungen an Grenzen, Zählung, Entscheidung, Verdrahtung und Diagnose, **alle erkannt** — zwei überlebten zuerst und schärften die Tests (ein Neustart nach dem Abstellen mit anderen Werten darf keine „Änderung“ sein; `NonCancellable` beim Trennen trägt nur, wenn die Verbindung währenddessen stirbt). Nicht unterscheidbar bleibt, ob `dropFrozenLink()` die Verbindung über `disconnectIfCurrent` oder bedingungslos trennt (das Ersetzen der Verbindung mitten im Trennen ist nicht nachgestellt). **Test-Falle:** die Attrappe `livePids(any())` passt nur auf die **Standardwerte** der übrigen Parameter; ein Test mit anderer Watchdog-Zeit braucht alle sechs Parameter offen, sonst endet die Sitzung mit `Failed` und ein „nicht aufgerufen“ ist grün aus dem falschen Grund (einer meiner ersten Tests war deshalb wertlos).

<!-- ursprünglich Zeile 861 -->
**Grenzen / nicht belegt:** **Am Fahrzeug nichts geprüft; die Ursache des Einfrierens ist unbekannt** (Adapter, Steuergerät oder Bluetooth) und **ob ein Neuverbinden es heilt: bisher in keinem der vier Fälle** (24.10. und 28.10., je automatisch und von Hand, s. „Vierter Fall“) — dafür gibt es das Log mit Rohantworten und `ATRV`; liegt es am Steuergerät, endet die App nach einem Neuverbinden bei „Keine aktuellen Werte“ (seit der Umsetzung vom 2026-10-24, nicht released: bei „Werte eingefroren“ in einem lauten Band, s. „Fehlende Werte laut anzeigen“; dort auch der dritte Fall, Fahrt 67 bis 69).

<!-- ursprünglich Zeile 861 -->
; bis 1.44.6 waren es rund 30 s bei 20 Zyklen

<!-- ursprünglich Zeile 861 -->
(nach dem Neuverbinden seit 1.44.7 nicht mehr, s. „Vierter Fall“)

<!-- ursprünglich Zeile 861 -->
; in den 31 gesunden Sitzungen des Nutzers (Stand 2026-10-28) kam das nicht vor (höchstens 8 Zyklen in 10,2 s, mit der Zeitgrenze von 20 s ein Abstand von rund dem Doppelten)

<!-- ursprünglich Zeile 861 -->
**Das Trennen und Verbinden von Hand ist am 24.10. und 28.10. versucht worden und hat nicht geholfen** (die Werte, die danach „aktuell“ aussahen, waren die eingefrorenen — s. „Vierter Fall“). **Nächster Schritt (Nutzer, nur sicher geparkt, bei laufendem Motor):** friert es wieder ein, den Adapter 5 s aus der OBD-Buchse ziehen und wieder stecken — heilt das, sitzt der Fehler im Adapter, sonst im Steuergerät; das ist der einzige Versuch, der beides trennt.

### Fehlende Werte laut anzeigen (umgesetzt 2026-10-24, released als 1.41.1 am 2026-10-25, versionCode 133; Auftrag des Nutzers, Protokoll Punkt 62)

<!-- ursprünglich Zeile 867 -->
Das damalige Band war sichtbar, aber leise (32 dp, geringer Kontrast).

<!-- ursprünglich Zeile 875 -->
- **Gesehen/gemessen (Pixel 8 Pro, Debug, Simulator, nie ein Fahrzeug):** Kontrast Titel/Detail 7,9–13,7:1 in fünf Schemata; Kachelhöhe Hochformat unverändert 170 dp, Querformat im Test-Rahmen mit Tankzeile 156 dp (Regel mindestens 120). `scripts/freeze_check.py` gegen `-PsimFreezeAfterSeconds=40`: ALL PASS. **Praxisangabe des Nutzers (2026-10-30):** Kachelhöhe im Querformat mit Band „passt“ — keine Messwerte, von Claude nicht gesehen.

<!-- ursprünglich Zeile 876 -->
- **Grenzen / nicht belegt:** am Fahrzeug nichts geprüft. **Ein Neuverbinden hat bisher in keinem Fall geheilt** (24.10. und 28.10., automatisch und von Hand); Fehler sitzt im Adapter oder Steuergerät, die App kann beides nicht trennen. Die Zeit vom Einfrieren bis zum Band (rund 20 s) läuft als normale Zeilen in die Fahrt; Auswertungen müssen Zyklen ohne Fahrzeugwerte (nur GPS-Zeile) vertragen. Ablesbarkeit in Sonne und Cockpit-Schemata prüft der Nutzer.

<!-- ursprünglich Zeile 880 -->
- **Befund, ehrlich:** alle fünf echten Fälle (Fahrten 52, 60, 67, 80, 83) begannen 539–899 s nach Motorstart, ohne gemeinsamen Auslöser; Trend 5 von 23 Fahrten (22 %), **kein Anstieg erkennbar** (kleine Zahlen, ein Motorrad, ein Adapter); Deutung „eher Steuergerät“ ist **kein Beleg**. Der Versuch „Adapter im Stand bei laufendem Motor 5 s aus der OBD-Buchse ziehen“ steht **aus** (er trennt als einziger Adapter und Steuergerät). Die Dateien der Auswertung liegen nicht mehr vor, die Zahlen sind nicht neu gerechnet.

<!-- ursprünglich Zeile 881 -->
- **Test-Fallen:** (1) `DashboardValuesLostDeviceTest` castet `uiState` auf `MutableStateFlow` und setzt nach 400 ms erneut (ein spätes `Idle` setzte ihn sonst zurück). (2) `Modifier.width(900.dp)` überschreitet das Fenster nicht — `requiredWidth`. (3) Der Knoten des Bandes ist sein **Inneres** (`semantics` hinter `padding`): die Bandhöhe misst man an der Fläche (`testTag` am Rahmen). (4) `-Pandroid.testInstrumentationRunnerArguments.class=a,b` lief nur die erste Klasse — Klassen einzeln starten. (5) Der Querformat-Test der Kachelhöhe dreht per `requestedOrientation` (wie `DashboardAlarmDeviceTest`).

### Zustand sammeln, Drehung und Vorschauen (seit v1.25.0)

<!-- ursprünglich Zeile 888 -->
Geprüft per `StateRestorationTester`, nicht per echter Rotation (die dreht der Nutzer physisch).

<!-- ursprünglich Zeile 889 -->
(vorher drei feste Muster, eines einmal beim Laden der Klasse gebaut)

<!-- ursprünglich Zeile 891 -->
**Falle:** `connectedDebugAndroidTest` deinstalliert die Debug-App danach, die Bilder sind weg — direkt laufen lassen: beide APKs per `adb install -r -t`, dann `adb shell am instrument -w -e class de.adv990de.obd2.ui.PreviewsRenderDeviceTest -e previewShots true de.adv990de.obd2.debug.test/de.adv990de.obd2.HiltTestRunner`, Bilder per `adb exec-out run-as de.adv990de.obd2.debug cat files/preview_shots/<Name>.png`.

<!-- ursprünglich Zeile 899 -->
- **Toter Code entfernt** (u. a. `ObdRepository.latestReadings`, `SessionRepository.allSessions`, `parsePositiveFloat`, `ValueDisplayStyle`, die Aliase `FAULT_WATCH_INTERVAL_MS`/`FAULT_RECHECK_MS`).

<!-- ursprünglich Zeile 902 -->
Debug-APK −27 %, Release-APK unverändert (R8).

<!-- ursprünglich Zeile 903 -->
- **Kleinigkeiten:** `SparklineBuffer.snapshot()` liefert ohne Änderung dieselbe Instanz; `FuelRepository` abonniert die Reichweite einmal (`shareIn`).

<!-- ursprünglich Zeile 904 -->
**Ursache des Ausfalls bei 1.44.11 weiter ungeklärt;** der Wiederholungspfad ist nur durch Python-Tests belegt.

<!-- ursprünglich Zeile 905 -->
- **Bewusst nicht geändert** (nach Lesen des Codes, Aufwand ohne Nutzen): Stale-Job je Fix in `GpsSpeedSource`/`TerrainSource`, Mindestbreite der `RpmDigits` je Zeichnung, Start-Sweep, Tank-Blinken, `itemSnapshotList` bei offenem Fahrt-Dialog, zweite `checkForm`-Rechnung im Preis je Liter, zwei Room-Inserts je OBD-Zyklus, Statistiklisten und die drei Tank-Einstellungszeilen.

<!-- ursprünglich Zeile 906 -->
- **Fallen:** (1) **Der Bildschirm des Testgeräts geht nach 30 Minuten ohne Berührung aus** (`screen_off_timeout` 1 800 000 ms; „Wach bleiben“ gilt nur für USB, nicht am Netzteil): ein langer Geräte-Lauf, der spät `PreviewsRenderDeviceTest` erreicht, scheitert mit „No compose hierarchies found“ (am 2026-11-02 125 von 140; die Klasse allein danach grün) — das Telefon vor dem Lauf anfassen und alle paar Minuten wecken (`KEYCODE_WAKEUP`, nur wenn nicht gesperrt; die Sperre wird nie umgangen). (2) Ein Hintergrundlauf der Form `( … ) &` in `run_in_background` meldet „fertig“ sofort — auf eine Zeile `gradle-exit=` im Log warten. (3) Eine Mutationsprobe braucht ein Snippet, das **genau einmal** vorkommt (sonst wird die Probe übersprungen und sieht aus wie erledigt). (4) **Ein Test, der roh schreibt und „nichts“ erwartet, pinnt keinen Schlüsselnamen** (ein umbenannter Schlüssel liest genauso als Standard) — `FuelPreferencesTest`/`GearPreferencesTest` prüfen jeden Namen in beide Richtungen.

### Anzeige-Fixes (seit v1.24.12)

<!-- ursprünglich Zeile 914 -->
Vorher beendete eine Ausnahme aus dem Trennen die Komposition-Coroutine (Prozess-Absturz) und `finishAffinity()` lief nie.

<!-- ursprünglich Zeile 918 -->
Er lag bis 1.24.11 nur im Scratchpad einer Sitzung und ging verloren.

<!-- ursprünglich Zeile 919 -->
: 0,7 × 2244 = 1570 px liegt auf einem 1008 px hohen Bildschirm ausserhalb, die Liste scrollte nie, die Suche lief 40 Schritte ins Leere

<!-- ursprünglich Zeile 920 -->
**Am Gerät in beiden Ausrichtungen gelaufen** (Release 1.32.4 auf dem Pixel 8 Pro, 2026-10-15): Querformat und Hochformat je ALL PASS, App-Info nennt 1.32.4 / 114.

<!-- ursprünglich Zeile 921 -->
**Robuster gegen einen verpassten Dump (Nachtrag zu 1.44.14, 2026-11-02):** der Dump löscht vorab die alte Datei, `tap_until` wartet auf das Ziel und tippt bei Bedarf neu, ein fehlgeschlagener Check druckt die gesehenen Texte; Einzelheiten und Grenzen im „Nachtrag nach 1.44.14“ unter „Aufteilung der großen Klassen“.

### Tacho-Sweep: einmal je App-Start (seit v1.24.13)

<!-- ursprünglich Zeile 936 -->
(vorher blinkte der Sweep bei kaltem Motor mit eingeschalteter Skalierung schon ab 50 % der Grenze)

<!-- ursprünglich Zeile 936 -->
(vorher hing der 7 000-rpm-Fallback bei Grenze 0 noch am Animationswert und blinkte kurz auch für echte Werte)

<!-- ursprünglich Zeile 936 -->
Tests: `RpmBarAlertsDeviceTest` liest den Balken als Bildpunkte (rot über der Grenze, blinkt nach der Periode aus, ein Balken ohne Verbindung und ohne Animation bleibt `primary`, TalkBack bleibt „nicht verfügbar“); **nicht abgesichert** ist, dass `DashboardScreen` die Funktion wirklich aufruft (der Screen-Canvas ist nicht auslesbar). Die Mutation an `redlineFrom` (`isLive` statt `alertsEnabled`) ist gleichwertig: jeder Wert über der Grenze löst ohnehin `isAlert` aus und färbt alles rot. Die Verdrahtung im Screen (Animatable → `demoRpm` → Balken) ist nicht per Test abgesichert (der Balken ist ein `Canvas`, s. `DashboardScreenTest`), die Entscheidung selbst schon.

<!-- ursprünglich Zeile 937 -->
- **Praxisangabe des Nutzers (2026-10-30):** der Start-Sweep mit 1.44.10 und 1.44.11 (nur eingestellte Blinkgrenze, kein Skalieren nach Motortemperatur, Rot und Blinken in jedem Verbindungszustand) „sieht jetzt wie gewünscht aus“ — keine Einzelheiten (welches Farbschema, welche Ausrichtung, ob mit oder ohne Verbindung, ob bei kaltem oder warmem Motor), keine Messwerte, kein Bildschirmfoto im Repository; **Claude hat den Sweep am Gerät weder gesehen noch nachgemessen.** Die Verdrahtung im Screen (Animatable → `demoRpm` → Balken) bleibt damit nur durch diese Angabe und die Geräte-Suite ohne Fehler gestützt, nicht durch einen Test des Screens.

<!-- ursprünglich Zeile 938 -->
Nicht am Gerät geprüft: die Drehung (das Testgerät wird vom Nutzer physisch gedreht).

### Fehlerhistorie: Randfälle (seit v1.24.9)

<!-- ursprünglich Zeile 942 -->
(vorher galt nach Trennen + Wiederverbinden ohne offene Seite die alte Liste wieder als „Aktiv“)

### Open-Source-Lizenzen in der App (seit v1.24.9)

<!-- ursprünglich Zeile 951 -->
; vorher `assets.srcDir(…)`, das AGP 9.4 als veraltet meldet

### Build-Integrität: Prüfsummen (seit v1.24.9)

<!-- ursprünglich Zeile 960 -->
(Stand 2026-11-30: Gradle 9.9.3, Summe aus downloads.gradle.org **und** gradle.org/release-checksums bestätigt)

<!-- ursprünglich Zeile 960 -->
Das Wrapper-JAR selbst habe ich nie gegen die Liste von gradle.org gehalten.

<!-- ursprünglich Zeile 961 -->
(Paging 3.5.3 ging so, später nachgeprüft: Metadaten unverändert)

<!-- ursprünglich Zeile 963 -->
Dass ein fehlendes JDK wirklich abbricht, ist nicht nachgestellt.

<!-- ursprünglich Zeile 964 -->
Der erste Lauf auf GitHub (Linux) scheiterte genau daran.

<!-- ursprünglich Zeile 964 -->
Ob weitere Artefakte eigene Jars je System brauchen und ob ein Windows-Bau läuft, ist nicht geprüft.

<!-- ursprünglich Zeile 966 -->
(offiziell nur bis Gradle 9.7.0 und AGP 9.3.1 freigegeben; der Build läuft ohne Toolchain-Warnung, ein Fehler dort würde sich erst bei Kotlin-Update oder neuer Build-Logik zeigen)

<!-- ursprünglich Zeile 966 -->
Ob 1.5.0 irgendwo anders aussieht als 1.4.0, ist nicht von Hand angesehen.

<!-- ursprünglich Zeile 967 -->
Gegen den Quelltext geprüft und nicht betroffen: Hintergrund-Activity-Starts, `ACCESS_LOCAL_NETWORK`, Klartext-Verkehr (nur HTTPS), Content Capture u. a. Certificate Transparency ist ab Ziel 37 an; der Wetter-Abruf lief am Gerät (Debug-Build), ob CT erzwungen wird und der Release-Build (R8) getrennt, ist nicht belegt. **Falle:** `OpenMeteoApi.currentTemperatureC` fängt jede Ausnahme und liefert `null` — ein Netztest braucht eine Rohanfrage davor, sonst fehlt der Grund.

<!-- ursprünglich Zeile 970 -->
Alle Versionen sind nur auf dem Pixel 8 Pro (API 37) und nicht am Fahrzeug geprüft.

### Straßenname beim Nachfahren (2026-12-01, gebaut und committet, nicht released)

<!-- ursprünglich Zeile 980 -->
- **Grenzen:** nie mit echtem GPS-Fix, nie auf einer Fahrt, nie mit den echten Tracks des Nutzers; die Schwellen (30 m, 35°, 25 m, 2 Fixe, 10 s) sind meine Schätzung; parallele Fahrbahnen können die falsche Straße gewinnen; unbenannte Wege zeigen „–“; die Namen sind die der Karte (OSM, lokale Sprache), nicht die des Schilds; der Spike (echte Kacheln, eine Gegend, ein Build) belegt die Namensdichte nur dafür. Spanisch ist meine Übersetzung. Website nicht geändert (Datenschutz bleibt gültig: kein Netz, keine Position gespeichert).

### Test-Infrastruktur: Produktion statt Nachbau (seit v1.24.5)

<!-- ursprünglich Zeile 994 -->
**Test-Falle bei automatischen Umbauten:** ein „unbenutzte Imports entfernen“-Skript darf `androidx.compose.runtime.getValue`/`setValue` nicht löschen (`by`-Delegate, kein Name im Text) — erst der Compiler zeigt es.

<!-- ursprünglich Zeile 996 -->
Zehn Kopien der Suche nach `settings.gradle.kts`

<!-- ursprünglich Zeile 997 -->
trugen je eine Compilerwarnung (`System.getProperty` ist nullable); die JVM-Tests laufen jetzt ohne Kompilerwarnung. **Test-Falle:** `docs/*` in einem KDoc beginnt einen verschachtelten Kommentar (`/*`) — „Unclosed comment“; im Kommentar umschreiben.

<!-- ursprünglich Zeile 1000 -->
**Test-Falle (Mutationsproben):** Eine von Hand zurückgesetzte (`mv`/`cp`) Quelldatei sieht der inkrementelle Kotlin-Compiler nicht als geändert — die mutierte Klasse bleibt kompiliert, bis die Datei angefasst wird (`touch`). Nach jeder Mutation die Datei anfassen, und vor dem Schlusslauf einmal sauber bauen.

<!-- ursprünglich Zeile 1002 -->
Ein echter Tiefschlaf lässt sich im Test nicht herbeiführen.

### Sprachen (Englisch, Deutsch und Spanisch; Spanisch seit 1.44.18, Auftrag des Nutzers 2026-11-02)

<!-- ursprünglich Zeile 1012 -->
**Nicht geprüft:** ob Android 13 und neuer für die App einen eigenen Eintrag „App-Sprache“ in den Systemeinstellungen anbietet (ohne `localeConfig`).

<!-- ursprünglich Zeile 1014 -->
Das war eine Rechnung (Zeichenzahl × Zeichenbreite), **keine Messung am Gerät**.

<!-- ursprünglich Zeile 1014 -->
**Nicht am Gerät gesehen:** wie die spanischen Texte in Navigation, Segmenten, Dialogen und Kacheln umbrechen oder gekürzt werden — gemessen ist nur, dass sie vollständig und platzhaltertreu sind; die Längen habe ich von den deutschen ausgehend knapp gehalten.

<!-- ursprünglich Zeile 1015 -->
Lint (`MissingQuantity`) meldet dazu nichts (0 Hinweise).

<!-- ursprünglich Zeile 1016 -->
— aus der `cmap`-Tabelle der Schriftdateien gelesen (2026-11-02)

<!-- ursprünglich Zeile 1017 -->
**Mutationsproben:** 15 (fehlender und überzähliger Text, fehlendes `many`, dritte Kategorie im Deutschen, verlorener und geänderter Platzhalter in Text und Mengenform in beiden Sprachen, ein ins Englische zurückkopierter Text, leerer Text, unbekannte Sprache, veralteter und fehlender Listeneintrag, zu enge Regel „technisch“) — 14 erkannt; die 15. (README-Zeile mit `values-es/` entfernt) überlebte, weil das README den Ordner an einer zweiten Stelle nennt (**gleichwertig**; mit beiden Stellen entfernt schlägt der Test an, von Hand geprüft).

<!-- ursprünglich Zeile 1019 -->
**Übersetzen mit Skript (Vorgehen 2026-11-02, nicht im Repository):** die englische `strings.xml` wurde mit einem Skript Text für Text durch die spanische Fassung ersetzt (Reihenfolge, Kommentare und `tools:ignore` des Originals bleiben, die Mengenformen bekommen `many`); das Skript prüft vorher Platzhalter, Escapes (`\'`, `\"`, `&amp;`), Anfangszeichen `@` und `?` und Wohlgeformtheit.

### Fehlercode-Texte (seit v1.25.1, Entscheidung 2026-10-12)

<!-- ursprünglich Zeile 1026 -->
**Vom Nutzer gegengelesen am 2026-10-12, keine Korrekturen** (`<intern>/qa/2026-10-12-dtc-texte-gegenlesen.md`); die englischen Namen sind dabei nicht gegen den Normtext SAE J2012 geprüft.

### Lokale Fehlerhistorie (seit 2026-10-04, v1.23.0)

<!-- ursprünglich Zeile 1036 -->
`AppDatabaseMigrationTest` prüft

<!-- ursprünglich Zeile 1037 -->
2→3 und 1→3 gegen das exportierte Schema und dass Altdaten (Fahrten, Messwerte, Logs) erhalten bleiben.

<!-- ursprünglich Zeile 1054 -->
- **Hilt/Tests:** `DtcHistoryDao` hat einen Provider in `AppModule` **und** in `TestAppModule` (dieses ersetzt jenes in den androidTests; fehlt er dort,

<!-- ursprünglich Zeile 1055 -->
bricht der Hilt-Graph aller UI-Tests).

### Fehlercodes je Fahrt (seit 1.33.0, Auftrag des Nutzers 2026-10-16)

<!-- ursprünglich Zeile 1061 -->
; `AppDatabaseMigrationTest` validiert gegen `5.json`, Altdaten bleiben

<!-- ursprünglich Zeile 1065 -->
; `HistoryScreenTest.theDetailsOfATripWithoutAVin_…`, vor dem Fix rot

<!-- ursprünglich Zeile 1065 -->
(am Pixel 8 Pro gesehen)

<!-- ursprünglich Zeile 1065 -->
Am Gerät im Querformat gesehen: beide Codes, Ende/FIN und der Knopf ohne Scrollen sichtbar.

<!-- ursprünglich Zeile 1065 -->
`HistoryScreenTest.theDetails_areAsWideAsTheWindowAllows_inEveryOrientation` misst die echte Breite des Dialoginhalts gegen eine unabhängige Erwartung aus der Gerätekonfiguration (Mutation: Rechnung liefert 0 dp → genau dieser Test rot). **Hochformat (Angabe des Nutzers, 2026-10-16):** Menü (vier Punkte) und Fahrt-Details im Hochformat angesehen — „passt und sieht gut aus“; keine Messwerte, kein Bildschirmfoto im Repository (Claude hat das Hochformat nicht gesehen, das Testgerät dreht der Nutzer). Der Breiten-Test ist nur im Querformat gelaufen.

<!-- ursprünglich Zeile 1066 -->
(`SwipeToDeleteRowTest`: Wischen ist nie ein Tipp, ein echter Tipp klickt weiter)

### Menüpunkt „Fahrzeug“ (seit 1.54.0, Umbau der Navigation Phase 1)

<!-- ursprünglich Zeile 1081 -->
in 1.54.0 las auch die „Historie“ beim Öffnen, vorher seit 1.33 ebenso;

<!-- ursprünglich Zeile 1084 -->
**Nicht am Gerät gesehen** (von Claude): der Reiter auf einer Fahrt; die Anordnung gibt der Nutzer vor.

### Verbindungsbericht (gebaut 2026-12-15, **released als 1.59.0 (versionCode 199)**; Auftrag des Nutzers „Verbindungsbericht: … bitte planen und umsetzen“; Spec und Plan im internen Ordner: `<intern>/superpowers/specs/2026-12-13-connection-report-design.md` und `…/plans/2026-12-13-connection-report.md`, Marktvergleich Lücke Nr. 1)

<!-- ursprünglich Zeile 1094 -->
; im Querformat der Pixel-Höhe lag der Knopf sonst unter dem Rand, am Gerät gesehen

<!-- ursprünglich Zeile 1097 -->
- **Läufe (2026-12-15):** JVM **4934 Tests, 0 Fehler, 0 übersprungen** (`:app:cleanTestDebugUnitTest :app:testDebugUnitTest`, Zahl aus frischem XML; vorher 4893), Docs-Tests 197/0; Lint Debug und Release je 0 Fehler, 10 Hinweise (keiner betrifft diese Arbeit). **Gerät (Pixel 8 Pro, API 37, Querformat, Debug; alle Läufe per `ANDROID_SERIAL` auf das Pixel gepinnt — zeitweise hing zusätzlich ein Nexus 7 mit Android 13 am Rechner, auf dem nur `ShareTextDeviceTest` lief):** `ConnectionReportSectionDeviceTest` 7/7, `VehicleInfoScreenTest` 7/7, `ShareTextDeviceTest` 3/3; die **volle Geräte-Suite 1513 Tests, 0 Fehler, 1 übersprungen** (`FollowRideSimulationDeviceTest.ride`; 34:47 min, bei HEAD `55d11974`; Hochformat nicht gelaufen). Der erste volle Lauf brach nach 1427 Tests ab, weil das Pixel von selbst neu startete (SIGABRT von `init`, Uptime 0 min; dasselbe Muster wie bei 1.55.0), kein Testfehler. Mutationsproben: 5 an `ConnectionReportReads` (alle erkannt), 6 am ViewModel (alle erkannt, eine überlebte zuerst und schärfte einen Test), 2 am Format (erkannt).

<!-- ursprünglich Zeile 1098 -->
- **Grenzen / nicht belegt:** **am Fahrzeug und mit einem Fremdadapter nie geprüft** — getestet wird mit Attrappen; die Praxisprüfung mit dem MWT_OBD2 macht der Nutzer; die Aussagekraft einzelner Befehle (`ATI`, `ATDPN`) hängt vom Adapter ab; der Simulator „OBD Sim“ beantwortet `ATI`, `ATDPN`, `ATRV`, `03`, `0902` nach seinen eigenen Regeln (nicht angesehen); **am Gerät gesehen (2026-12-15, Pixel 8 Pro, Querformat, Debug-App, Simulator „OBD Sim“):** Knopf ohne Scrollen sichtbar, Bericht wird erstellt und steht mit den Abschnitten App, Adapter (`name: OBD Sim`, `ATZ … ELM327 v1.5`), Modus 01, 03 (`stored codes: 0`) und 09 (`vin: not available [no data]`), Hinweis darunter; Hochformat, Hell-Schema, Teilen-Menü, Kopieren und die Zeilen für Modus 01 habe ich am Bildschirm nicht angesehen (der Simulator antwortet auf `ATI` nur mit `OK`); Teilen-Menü und Zwischenablage des Systems sind im Geräte-Test nicht bedienbar (geprüft nur der Intent und der Aufruf); der Hilfetext sagt „keine FIN, keine Fehlercodes, keinen Standort“ — das stimmt für den Bericht, nicht für das, was der Nutzer selbst dazuschreibt.

### Min/Max je Fahrt im Detail-Dialog (released als 1.38.0, versionCode 128; Idee F11, Auftrag des Nutzers 2026-10-19)

<!-- ursprünglich Zeile 1102 -->
(Diagramme je Fahrt lehnte der Nutzer ab, Protokoll Punkt 46; F11 stand als „nur mit ausdrücklichem Ja“ in der Ideenliste, das Ja kam am 2026-10-19: „Kühlmittel min und max und Spannung min und max im Detail-Dialog einer Fahrt mit anzeigen“)

<!-- ursprünglich Zeile 1102 -->
Entwurf ohne eigene Spezifikation (klein): dieser Abschnitt und Protokoll Punkt 54.

<!-- ursprünglich Zeile 1108 -->
- **Grenzen / nicht belegt (ehrlich):** am Fahrzeug nichts gesehen. Die Spannung steht erst **seit 1.36.0 auch ohne Spannungs-Kachel** in der Fahrt (Alarm an: jeder 4. Zyklus), davor nur mit Kachel — ältere Fahrten zeigen bei der Spannung oft „–“. Die Spannung ist die des Steuergeräts, nicht die der Batterieklemme. **Am Gerät gesehen (2026-10-19, Pixel 8 Pro, Querformat, Debug-App, eine vom ECU-Simulator aufgezeichnete Fahrt von rund 2 Minuten — nie ein Fahrzeug):** Kühlmittel 20 bis 79 °C, Spannung 14,2 bis 14,2 V (der Simulator hält die Spannung konstant: ein Unterschied zwischen Min und Max ist damit **nicht** belegt, ebenso wenig Lüfter- oder Heizgriff-Einbrüche); der Weg Aufzeichnung → Datenbank → Block ist damit mit echten Zeitstempeln durchgespielt, und ohne Fehlercodes stehen Tabelle und Hinweis im Querformat ohne Scrollen im Dialog (mit 32-dp-Zeilen war die letzte Zeile des Hinweises angeschnitten, deshalb 28 dp). **Nicht gesehen:** der Dialog im Hochformat und der Fall **mit** Fehlercodes (der Simulator meldet keine) — dort liegt der Block unter dem Rand und braucht Scrollen; die gerenderten Vorschauen zeigen den Block allein (420 dp breit, Hell und Dunkel). Die Aussage „zeigt, ob der Lüfter reicht und die Heizgriffe die Spannung drücken“ ist eine Erwartung aus der Auswertung der 9 Fahrten, an echten Fahrten nicht geprüft.

<!-- ursprünglich Zeile 1109 -->
- **Test-Fallen:** (1) Ein Accumulator-Test für den Wiederanlauf braucht **Drehzahlzeilen in jedem Zyklus** nach dem Neustart — eine einzelne Zeile verfällt nach 12 s, und die Spannung dahinter zählt nicht (zwei meiner ersten Tests waren deshalb falsch, nicht der Code). (2) Testdaten chronologisch ordnen: in der Datenbank steht die Aufzeichnungsreihenfolge, ein Test mit nachträglich angehängten Spannungswerten früherer Zeit prüft eine Folge, die es nie gibt. (3) Ein Geräte-Lauf braucht ein **waches** Telefon: bei schlafendem Bildschirm (`isSleeping=true`) hängt der Vorschau-Lauf, ohne eine Fehlermeldung zu liefern.

### Gelände-Kachel (seit 1.35.0, Auftrag des Nutzers 2026-10-18; Idee F7)

<!-- ursprünglich Zeile 1114 -->
; `SparklineStrokeSourceTest` und `TerrainTileDeviceTest.theGradeLineIsAsThickAsASparkline` halten es fest, der zweite misst die Strichhöhe in Bildpunkten

<!-- ursprünglich Zeile 1114 -->
(am Gerät gesehen, Bildschirmfoto der gerenderten Vorschau)

<!-- ursprünglich Zeile 1117 -->
; **released als 1.35.1**

<!-- ursprünglich Zeile 1117 -->
(`DashboardViewModelTerrainTest`: Idle, Verbindungsverlust und Stale lassen sie unberührt)

<!-- ursprünglich Zeile 1119 -->
; `TerrainStringsTest` liest die Ressourcendateien und hält fest, dass der Name der Kachel — derselbe wie in der Slot-Auswahl — darin steht

<!-- ursprünglich Zeile 1121 -->
- **Gemessen und gesehen (2026-10-18, Pixel 8 Pro, API 37):** der Drucksensor ist da (`ICP20100 Pressure Sensor`, `dumpsys sensorservice`) und liefert am Gerät einen Druck zwischen 800 und 1100 hPa (`AndroidPressureProviderDeviceTest`). Das Layout in 224 × 170, 250 × 200, 180 × 170 dp und bei Schriftskala 1,3 hält jedes Feld in der Kachel und auseinander (`TerrainTileDeviceTest`, Größen- und Überlappungsprüfung; **Mutationen:** Rose 140 dp → rot erst nach Schärfung des Tests — zuerst überlebte sie, weil ein zusammengedrückter Text ein leeres Rechteck hat, das nie „überlappt“); die Nadel zeigt in die richtige Richtung (als Bildpunkte gelesen, vier Richtungen; Mutation Nadel fest nach Norden → rot). Die gerenderte Vorschau habe ich als Bildschirmfoto gesehen (Hell und Dunkel). **Release 1.35.0 (2026-10-18):** Release-App auf dem Pixel 8 Pro installiert, Smoke-Test ALL PASS (App-Info nennt 1.35.0 / 123); die Kachel selbst wurde mit der Release-App nicht gewählt oder gesehen. **Release 1.35.1 (2026-10-18, Tag `v1.35.1`):** die Änderung „auch ohne Verbindung“ — `scripts/release.sh --install` (Revision = HEAD, Fingerabdruck stimmt, 1820 JVM-Tests aus frischem XML), Smoke-Test ALL PASS (App-Info nennt 1.35.1 / 124); auch hier wurde die Kachel mit der Release-App weder gewählt noch gesehen (der Smoke-Test wählt sie nicht), belegt ist sie nur durch die Geräte-Tests im echten Dashboard mit einer Attrappe für die Eingaben.

<!-- ursprünglich Zeile 1122 -->
- **Grenzen / nicht belegt:** **Praxisprüfung (Angabe des Nutzers, 2026-10-26): die Gelände-Kachel ist als erledigt gemeldet — keine Einzelheiten, keine Messwerte, von Claude nicht gesehen; die folgenden Grenzen beschreiben, was Claude selbst geprüft hat.** **am Motorrad nicht geprüft, und ein echter GPS-Fix wurde nie erzeugt** (im Testraum gibt es keinen) — Höhe, Steigung und Peilung sind nur gegen eingespielte Fixe getestet; Rauschen und Drift des Barometers am Motorrad, die GPS-Höhe unter Bäumen und in Tälern und die Ablesbarkeit der Kachel während der Fahrt sind **nicht gemessen** (Praxisprüfung beim Nutzer); die Höhe braucht nach dem Start eine GPS-Probe mit Vertikalgenauigkeit ≤ 20 m; Android ≤ 13: Höhe über dem Ellipsoid (auf dem Testgerät nicht relevant, nicht geprüft); keine Aufzeichnung, also keine Höhe in der CSV-Auswertung.

<!-- ursprünglich Zeile 1123 -->
- **Test-Fallen:** (1) Die Kachel im Dashboard ist anklickbar und fasst ihre Kinder zu **einem** Knoten zusammen — Felder nur im **ungemergten** Baum (`onNodeWithTag(…, useUnmergedTree = true)`); ohne Long-Press (`onLongPress = null`) bleiben sie einzeln auffindbar. (2) In JVM-Tests liefert `SystemClock.elapsedRealtime()` immer 0: ein Fix mit der Zeit 1000 liegt dann „in der Zukunft“ und zählt nicht — das ViewModel-Test-Setup setzt `vm.nowMillis` (`DashboardViewModelTerrainTest`). (3) Ein `WhileSubscribed`-Fluss (`vm.terrain`) läuft im Test nur mit Sammler, und Arbeit im `backgroundScope` läuft mit `runCurrent()`, nicht mit `advanceUntilIdle()` (der zweite Sammler startete den Fluss sonst nie neu; `DashboardViewModelTerrainTest.watchTerrain`). (3b) Eine Attrappe für `TerrainInputs` ersetzt die Hilt-Bindung nur mit `@UninstallModules(TerrainModule::class)` (eigene Testklasse `DashboardTerrainSlotTest`, damit `DashboardScreenTest` unberührt bleibt). (4) Zwei Fixe mit Abstand ≤ 0 oder ein Fix aus der Zukunft erzeugen nie eine Steigung. (5) `docs`-Tests lesen Dateien zur Laufzeit und sind für Gradle UP-TO-DATE, solange sich keine Klasse ändert — für ein frisches Ergebnis `:app:cleanTestDebugUnitTest` voranstellen.

### Alarme: Spannung, Kühlmittel, Fehler unterwegs (released als 1.36.0, versionCode 125; Ideen F1 und F4, Auftrag des Nutzers 2026-10-18)

<!-- ursprünglich Zeile 1130 -->
(löste noch am selben Tag die gestapelte Zeile ab)

<!-- ursprünglich Zeile 1131 -->
— am Motorrad beim Abstellen gemessen, ein Absterben im Fahren ist nicht aufgezeichnet

<!-- ursprünglich Zeile 1133 -->
(Test hält es fest)

<!-- ursprünglich Zeile 1134 -->
Text 7,9–13,7:1 in fünf Schemata;

<!-- ursprünglich Zeile 1134 -->
Gemessen: die Kachelhöhe ändert sich mit dem Band nicht (`DashboardAlarmDeviceTest`, Pixel 8 Pro, beide Ausrichtungen); am echten Dashboard nicht nachgemessen.

<!-- ursprünglich Zeile 1135 -->
; am Lenker nicht erprobt

<!-- ursprünglich Zeile 1137 -->
**am Fahrzeug nichts geprüft, kein echter Alarm wurde unterwegs ausgelöst** (der ECU-Simulator meldet nie Fehlercodes und löst die anderen Alarme nicht aus). **Praxisangabe des Nutzers (2026-10-26):** die Alarmanzeige ist „erledigt“ — ohne Einzelheiten, ob ein Alarm ausgelöst wurde, ist nicht bekannt; von Claude nicht gesehen.

<!-- ursprünglich Zeile 1137 -->
**Der Ton am Lenker ist vermutlich schwer zu hören** (Einschätzung), das Band ist die Hauptanzeige; wie die Benachrichtigung am Gerät klingt, wurde nie beobachtet. Nicht gemessen: Mehraufwand der Spannungsabfrage am Takt (Schätzung 0,15–0,3 s je 4. Zyklus) und die Dauer des Fehlercode-Auslesens (geschätzt 0,3–0,5 s je Minute).

<!-- ursprünglich Zeile 1137 -->
Das Verhalten bei zwei Zeitlimits ist am Adapter nicht geprüft.

<!-- ursprünglich Zeile 1138 -->
- **Test-Fallen:** (1) `AlarmController` hat einen internen Konstruktor mit `AlarmTracker` (Tests: `spyk(AlarmTracker())`); der öffentliche `@Inject`-Konstruktor delegiert. (2) Ein Hilt-Test mit eigener Attrappe nutzt `@UninstallModules(AlarmModule::class)` und muss **auch `AlarmLog` binden**. (3) Ein `AlarmController` als `@BindValue` (`DashboardAlarmDeviceTest`) erlaubt einen bleibenden Fehler-Alarm ohne Verbindung (`onFaultCodes`: Basis, dann zwei Auslesungen mit neuem Code); die Zeit läuft über `DashboardViewModel.nowMillis`, der Test wartet, bis das ViewModel jeden Zyklus verarbeitet hat. (4) Eine frisch installierte Test-App hat Benachrichtigungen **gesperrt**: ein Test der Hinweiszeile braucht `AlarmHintGrantedDeviceTest` (erteilt `POST_NOTIFICATIONS`, entzieht nie — das beendet den Testprozess). (5) `cancel(id)` und `if (!shouldPost(…)) return` in `AndroidAlarmNotifier` sind von keinem Test zu unterscheiden. (6) Ein Test, der `onCleared` per Reflexion ruft, bricht den `viewModelScope` nicht vorher ab. (7) Ein Band mit `heightIn(min = 100 dp)` ließ eine zu niedrige Kachelgrenze (100 dp) grün — die Grenze ist 120. (8) Mutationen, die zunächst überlebten und die Tests schärften: Basis-Flag der Fehlerwache, `shown` nach unlesbarem Tracker, Löschen zweier erloschener Arten im selben Durchlauf.

### Lade-/Entlade-Balken in der Spannungs-Kachel (released als 1.37.0, versionCode 127; Idee F3, Auftrag des Nutzers 2026-10-19)

<!-- ursprünglich Zeile 1149 -->
ausgewertet an `session_all_20261029T092741435Z.csv` (Fahrten 45–96, 14.–29.10.; **34 Starts und 22 Abstellvorgänge**, die Schwelle 5/3 war mit den Alltagsfahrten längst erreicht): die Fahrten durch eine **Kopie des echten `VoltageTrendTracker`** gespielt (Wegwerf-Test, wieder gelöscht, 0 Abweichungen gegen den echten Tracker; Uhr = Zeitstempel der CSV, Tracker der heutigen Version).

<!-- ursprünglich Zeile 1149 -->
Zeit bis die Anzeige dauerhaft richtig ist (Median / Mittel / Maximum): heute 0 / 4,2 / 15,4 s · **A (Median) 0 / 2,5 / 12,7 s** · B (erste Probe nach dem Start weglassen) 1,3 / 3,5 / 15,4 s mit einer Lücke je Start · C (unter 9 V ignorieren) 0 / 3,9 / 15,4 s (fängt die 10–11-V-Fälle nicht) · A+C 2,4 · A+B 2,7 mit Lücken. Falsch nach 5 s: heute 11 von 32, A 5, B 6, C 10; nach 10 s: 3 / 2 / 3 / 3. Der Rest bei A ist physikalisch (Fahrten 62 und 78: die Rohspannung selbst liegt 8–12 s bei 12,7–13,3 V).

<!-- ursprünglich Zeile 1149 -->
**Abstellen:** 0 Lücken in 22 Fällen, die Anzeige liegt 0,1–0,3 V am Rohwert; die „18 s nach dem Abstellen“ sind mit dem heutigen Tracker **nicht reproduzierbar** (ungeklärt, aber kein Befund mehr). **Tests:** `VoltageTrendTrackerTest` (32, zwei neu: gerade Probenzahl, nachgestellter Start mit drei Anlasser-Zyklen; drei umgeschrieben), Mutationsproben 6 von 6 erkannt (zurück zum Mittel, oberer/unterer mittlerer Wert, nicht sortieren, Fenster 20 s, falscher Index). **Grenzen:** ein Motorrad im Herbst, 32 Starts, alle mit Zielzustand „lädt“ (kein Fall mit Heizgriffen oder Lüfter direkt nach dem Start); Wiedergabe ohne die echte Ereignisreihenfolge der App; am Fahrzeug mit der Release-App nicht gesehen.

<!-- ursprünglich Zeile 1150 -->
- **Gemessen und gesehen (2026-10-19, Pixel 8 Pro, API 37):** die Geräte-Tests (`VoltageGaugeDeviceTest`, 19) lesen die Zeichnung als Bildpunkte: Balken 16 dp breit, 12 dp vom linken Rand (4 + 8), oben und unten 12 dp Luft, Beschriftung und Wert rechts davon in 224 × 170, 250 × 200, 180 × 170 dp und bei Schriftskala 1,3; die Füllung stimmt auf ±2 Bildpunkte mit der Rechnung überein (Oberkante bei 13,6 V, Unterkante bei 12,3 V), die Farben je Zustand, die Nulllinie bei 42,5 % und über der Füllung. Die gerenderten Vorschauen (Hell und Dunkel, vier Kacheln: 13,6 / 13,0 / 12,3 V und ohne Verbindung) habe ich als Bildschirmfoto gesehen. **Mutationen:** 16 JVM- und 8 Geräte-Mutationen (u. a. Einschwingzeit, GPS-Zwischenupdate, Fenster, Hysterese, Reset an jeder der vier Stellen, Breite, Abstand, Füllung von unten, Nulllinie, Balken auf jeder Kachel, Zustand ohne Verbindung, Wort in der Beschreibung) wurden alle erkannt; eine überlebte zuerst und schärfte die Tests (der Zweig „Idle während einer Wiederverbindung“ hat einen eigenen Test), eine Reset-Mutation wäre ohne die Schärfung des Reset-Tests (neue Sitzung folgt sofort) vom 12-s-Halten des Motor-Tors verdeckt worden.

<!-- ursprünglich Zeile 1151 -->
**Praxisprüfung (Angabe des Nutzers, 2026-10-26): der Spannungsbalken ist als erledigt gemeldet — keine Einzelheiten, keine Messwerte, von Claude nicht gesehen. Das betrifft nicht die Optimierung beim Start und Abstellen, die weiter auf Testfahrten wartet (Backlog).** **Am Fahrzeug nichts geprüft:** der ECU-Simulator liefert keine Lüfter- oder Heizgriff-Einbrüche, Zustand und Glättung sind nur gegen eingespielte Werte getestet.

<!-- ursprünglich Zeile 1151 -->
Sommer, Gelände und Stau fehlen in den Daten. Die Ablesbarkeit des Balkens am Motorrad (Breite, Farbe in Sonne, Rot im Normalbetrieb im Stand) prüft der Nutzer auf der Fahrt.

<!-- ursprünglich Zeile 1152 -->
- **Test-Fallen:** (1) `setContent` darf je Geräte-Test nur einmal laufen — eine Schleife über mehrere Zustände wird zu einem Test je Zustand. (2) Ein Test für das Zurücksetzen eines Trackers muss die neue Sitzung **sofort** folgen lassen: das `EngineGate` hält die letzte Drehzahl 12 s, nach längerer Pause verfiele es ohnehin und der fehlende Reset bliebe unentdeckt. (3) Ein Verbindungsereignis löst der ViewModel-Test über den Rückruf aus, den das ViewModel beim Koordinator anmeldet (`every { coordinator.start(any(), any()) } answers { … }`). (4) Zustandsgrenzen mit Float-Literalen testen und im Tracker in Double mitteln, sonst entscheidet das Rauschen der Summe über 13,3 V.

### Logbuch (Phase 1 released als 1.42.0, versionCode 134; Phase 2 und 3 als 1.43.0, versionCode 137; Idee F6, Auftrag des Nutzers 2026-10-20 — Phase 1: Erfassen, Liste, Sicherung; Phase 2: Auswertung; Phase 3: Erinnerungen, s. „Logbuch, Phase 2“ und „Logbuch, Phase 3“ unten)

<!-- ursprünglich Zeile 1163 -->
(bei der Abnahme gesehen)

<!-- ursprünglich Zeile 1163 -->
**Test-Falle:** passt die ganze Liste auf den Schirm, scrollt Compose von selbst zurück und der Fehler zeigt sich nicht — die zwei Tests legen 30 Einträge an.

<!-- ursprünglich Zeile 1166 -->
(mir ist das beim ersten Wurf misslungen, echte Zeilen standen in zwei Testdateien, sie sind ersetzt)

<!-- ursprünglich Zeile 1168 -->
- **Fund im vollen Geräte-Lauf (2026-10-25):** das Testgerät stand im **Querformat**, zwei Tests der Eintragsseite scheiterten — der Fehler am Kilometerfeld lag nach „Speichern“ oberhalb des Sichtbaren; das war ein Fehler der **App**, nicht des Tests (behoben durch das Scrollen zum ersten Fehler). **Ein voller Geräte-Lauf kann in jeder Ausrichtung laufen** — Tests, die vom Platz abhängen, erzwingen sie (`requestedOrientation`, `@After` setzt zurück).

<!-- ursprünglich Zeile 1169 -->
- **Gesehen (Abnahme 2026-10-25, Debug-App am Pixel 8 Pro, echter Dateidialog, nie ein Fahrzeug):** die Dateien des Nutzers ergaben 74 Tankungen, 22 Öl, 6 Kühlflüssigkeit (102 Einträge, zwei Hinweise); erneuter Import „Nichts zu importieren“; eine um je einen Wert ergänzte Kopie „2 neue Einträge“; Export per „Speichern“ im Systemdialog (104 Einträge, älteste zuerst) und Import der Exportdatei nach dem Löschen der App-Daten. Die vier Segmente passen bei 448 dp Breite; bei 360 dp und Schriftskala ab etwa 115 % brechen sie in zwei Zeilen um (`TripsAndFaultsScreenTest`).

<!-- ursprünglich Zeile 1170 -->
- **Grenzen / nicht belegt:** „Teilen“ und der Abbruch im Dateidialog nie gestartet; die Release-App wurde nicht für das Logbuch benutzt (der Smoke-Test prüft nur das Segment und den Knopf „Eintrag“); der Kilometerstand ist Handeingabe und wird nur gegen die anderen Einträge geprüft; Teiltankungen im Altbestand gelten als voll und verzerren einzelne Intervalle; eine Geräte-Test-Flanke bei der Tankanzeige war einmal instabil (Ursache ungeklärt, das `FuelRepository` wird im Test jetzt erst nach dem Schreiben der Reichweite angelegt). Nach jedem Import nachsehen, ob die Hinweise echte Widersprüche in den Daten sind.

<!-- ursprünglich Zeile 1171 -->
- **Test-Fallen:** (1) `setContent` darf je Geräte-Test nur einmal laufen. (2) Ein `WhileSubscribed`-Fluss braucht im JVM-Test `backgroundScope.launch` (ein einfaches `launch` im `runTest` hängt 600 s). (3) Hilt-Geräte-Tests brauchen `@BindValue ObdRepository = idleObdRepository()`. (4) `hasVisualOverflow` ist unzuverlässig, `lineCount` messen. (5) mockk: `coEvery { repo.get(any()) }` außerhalb des `mockk { }`-Builders stubben. (6) Modifier-Reihenfolge für 56 dp: `padding` **vor** `heightIn`. (7) Ein künstlich niedriges Fenster (`Box(Modifier.height(320.dp))`) ersetzt das Querformat **nicht** (`imePadding` füllt es, `performScrollTo` kommt nie ans Ziel, der Lauf hängt) — Ausrichtung mit `requestedOrientation` erzwingen. (8) uiautomator zeigt einen `ExtendedFloatingActionButton` mit der **Beschreibung seines Symbols** (`logbook_cd_add`), nicht mit dem Text. (9) Lint: `NonObservableLocale` bei `LocalConfiguration.current.locales[0] ?: Locale.getDefault()` — `LocalLocale.current.platformLocale` nehmen; `PluralsCandidate` bei „%d weitere“ als String. (10) Nach einer Tastaturaktion (Done, `closeSoftKeyboard`) die Tastatur ausdrücklich ausblenden und auf den ganz sichtbaren Knoten warten (`LogEntryScreenDeviceTest.assertDisplayedWithoutKeyboard`): `waitForIdle` wartet nicht auf die Tastatur-Animation.

### Logbuch, Phase 2: Auswertung (released als 1.43.0, versionCode 137; Auftrag des Nutzers 2026-10-25 „bitte jetzt Phase 2 und drei umsetzen“)

<!-- ursprünglich Zeile 1177 -->
(der ist verzerrt: beim Altbestand 7,92 gegen 7,70)

<!-- ursprünglich Zeile 1182 -->
(JVM-getestet), die Zeichnung wird im Geräte-Test als Bildpunkte gelesen

<!-- ursprünglich Zeile 1183 -->
- **Gerechnet gegen die echten Daten des Nutzers (2026-10-25, lokal per Wegwerf-Test, der die Importdatei las und nur Kennzahlen schrieb; nichts davon im Repository):** 102 Zeilen ohne Fehler; 74 Tankungen → 73 Intervalle, 14 446 km, 1111,9 l → **Ø 7,70 l/100 km**, bester Wert 3,84, schlechtester 10,79; Öl 22 Einträge → 21 Intervalle, **Ø 361 ml/1000 km**; Kühlflüssigkeit 6 Einträge → 5 Intervalle, **Ø 25,5 ml/1000 km** (260 ml auf 10 190 km) — dieselben Zahlen, die der Entwurf als Abnahme nannte. **Nicht erneut verglichen:** die 73 Einzelwerte gegen die Spalte „Verbrauch“ der Tankprotokoll-Quelle (das war die Abnahme der Planung; die Quelle habe ich diesmal nicht gelesen — bester und schlechtester Wert stimmen mit den dort genannten Grenzen überein).

<!-- ursprünglich Zeile 1184 -->
- **Gesehen am Gerät (Pixel 8 Pro, Querformat, gerenderte Vorschauen und Geräte-Tests):** die Karten standen zuerst **abgeschnitten** (`IntrinsicSize.Min` in der breiten Reihe plus automatisch verkleinerte Zahl ließ den Inhalt anstoßen) — behoben, die Karten haben ihre natürliche Höhe; die Vorschau der Auswertung steht jetzt allein (`PreviewLogbookStatsCards…`) neben der der Übersicht. Am Hochformat und am Fahrzeug nichts gesehen.

<!-- ursprünglich Zeile 1185 -->
; die **Ablesbarkeit des Diagramms und der Übersicht am Motorrad** ist nicht geprüft (es ist eine Seite für den Stand, nicht für die Fahrt)

<!-- ursprünglich Zeile 1186 -->
- **Test-Fallen:** (1) Eine `LazyColumn` komponiert nur sichtbare Elemente — Tests für Karten, Intervalle und Hinweise unterhalb brauchen `performScrollToNode`/die Scroll-Helfer der Testklasse. (2) `assertHeightIsAtLeast` sieht die sichtbare Fläche, die Trefferfläche eines Knopfes im Dialog misst `touchBoundsInRoot` (`ui/TouchBounds.kt`). (3) Ein Bild eines Knotens ohne eigenen Hintergrund liest sich als transparentes Schwarz — für Bildpunkt-Tests einen deckenden Hintergrund setzen. (4) `IntrinsicSize.Min` und `TextAutoSize` vertragen sich nicht (der Text schrumpft gegen die Mindesthöhe und schneidet ab).

### Logbuch, Phase 3: Erinnerungen — Wartungsintervalle und „fällig in N km“ (released als 1.43.0, versionCode 137; dieselbe Bestellung wie Phase 2)

<!-- ursprünglich Zeile 1192 -->
; `FakeAppPreferences` und `FakeAppPreferencesTest` ziehen mit

<!-- ursprünglich Zeile 1196 -->
**Nicht gemessen:** die GPS-Genauigkeit der Strecke gegen den Tacho für diese Rechnung (die Tankanzeige hat eine Angabe des Nutzers dazu, s. dort, keine Zahl); die Schätzung ist **nur gegen eingespielte Werte getestet**, nie am Fahrzeug (die Anzeige „fällig in N km“ erscheint nach Angabe des Nutzers vom 2026-11-03 am echten Gerät, s. „Release 1.43.0“; ihre Genauigkeit ist damit nicht belegt).

<!-- ursprünglich Zeile 1200 -->
; der Plan hatte „ganzer Teil abgelehnt“ angenommen, geprüft ist das echte Verhalten

<!-- ursprünglich Zeile 1202 -->
nur gegen **eingespielte Daten** getestet (JVM-Regeln mit festem Datum, Geräte-Tests im echten Logbuch), **am Motorrad und auf einer Fahrt nichts gesehen**;

<!-- ursprünglich Zeile 1202 -->
**die spanischen Texte sind die Übersetzung des Umsetzers, nicht gegengelesen**;

<!-- ursprünglich Zeile 1202 -->
**Was der Test belegt** (`MaintenanceTimeUiDeviceTest`, Pixel 8 Pro, Debug): im **Querformat ohne Tastatur** liegen beide Felder, der Hilfe- bzw. Fehlertext und „Speichern“ im sichtbaren Teil, und der scrollende Text hat keinen Rest zum Scrollen (`VerticalScrollAxisRange.maxValue` 0); im Hochformat stehen die Felder untereinander und es scrollt ebenfalls nichts. **Nicht geprüft:** bei geöffneter Bildschirmtastatur (dort scrollt der Text des Dialogs weiter, gewollt), bei Schriftskala 1,3 im Querformat (getestet ist nur, dass sich die Felder dort nicht überlappen, nicht dass nichts scrollt), die Kombination Hochformat und Systemtastatur und von Hand mit der Systemtastatur. Die Zahl der Geräte-Tests (1480) wurde **nur im Querformat** gemessen, das Hochformat der Suite lief nie, und nach dieser Korrektur lief die volle Suite nicht erneut (die Zahl enthält die zwei neuen Tests des Dialogs nicht).

<!-- ursprünglich Zeile 1203 -->
, damit jetzt **32** Einträge

<!-- ursprünglich Zeile 1210 -->
- **Tests:** JVM `MaintenanceReminderTest` (28, mit `skip` und der Textform der Marken), `MaintenanceReminderRunnerTest` (16), `MaintenanceNotifierTest` (8), `MaintenanceReminderSchedulerTest` (10: Planung, Fehler des Planers, endender Fluss, Fehler im Lauf des Workers), `MaintenanceReminderSettingsViewModelTest` (3), `MaintenanceReminderSettingsLogicTest` (3), `MaintenancePreferencesTest` (+5, beide Schlüssel in beide Richtungen), Katalog- und Paket-Tests auf 47 nachgezogen; Gerät `MaintenanceNotifierDeviceTest` (9: Kanal, Id, Titel, Text, Text nur Kilometer gegen nur Zeit, Abräumen), `MaintenanceReminderSettingsDeviceTest` (6: Schalter, Hinweiszeile), `MaintenanceReminderWorkerDeviceTest` (6: Planung über den **echten** WorkManager — eine Arbeit, 24 h, KEEP, Abbruch —, der Lauf über den Einstiegspunkt mit der echten Datenbank und Benachrichtigung, der Worker als einmalige Arbeit); Mutationsproben am Lauf: ohne `skip` 3 Tests rot, ohne die Sperr-Prüfung 1 Test rot. Lauf am 2026-12-13 (Stand der letzten Nachbesserung): JVM 4893 Tests, 0 Fehler (frisches XML; vorher 4841); Lint Debug und Release je 0 Fehler, 10 Hinweise; Geräte-Klassen einzeln (Pixel 8 Pro, Querformat): die drei neuen 9/6/6 (Notifier/Einstellungen/Worker), `SettingsHostDeviceTest` 22, `SettingsSearchDeviceTest` 34, `SettingsScreenDeviceTest` 26, alle ohne Fehler; danach lief die **volle Geräte-Suite** auf `79502262` einschließlich dieser Klassen: 1503 Tests, 0 Fehler, 1 übersprungen (`FollowRideSimulationDeviceTest.ride`), nur im Querformat (Hochformat nicht gelaufen).

<!-- ursprünglich Zeile 1211 -->
**auf einer Fahrt und am Motorrad nie gesehen**;

<!-- ursprünglich Zeile 1211 -->
**Ton und Gefühl der Benachrichtigung am Gerät nicht beobachtet** (nur Inhalt und Kanal per Test gelesen);

<!-- ursprünglich Zeile 1211 -->
**die spanischen Texte sind meine Übersetzung, nicht gegengelesen**;

<!-- ursprünglich Zeile 1211 -->
die Release-Variante (R8) mit dem Worker wurde nicht gebaut oder gestartet;

<!-- ursprünglich Zeile 1211 -->
**Die Planung wurde am Gerät von Hand mit `dumpsys jobscheduler` gesehen** (Debug-App, Pixel 8 Pro, 2026-12-13, die Oberfläche war wegen der Bildschirmsperre nicht bedienbar, der Schalter wurde deshalb über die DataStore-Datei auf an gesetzt — ein Behelf, kein Weg des Nutzers): ohne Schalter kein Job; mit Schalter an erschien nach dem Start ein Job `#MaintenanceReminderWorker#` unter `androidx.work.systemjobscheduler` mit der Ausführungszeit „frühestens in rund 23 h 59 min“ (passt zu 24 Stunden) und einem ersten Lauf von rund 1,4 s direkt nach dem Planen (ohne fällige Wartung, keine Meldung erwartet und keine gesehen); nach dem Zurücksetzen auf aus und einem Neustart war der Job aus der Liste verschwunden (nur die Verlaufszeilen START/STOP blieben). Die Debug-Daten wurden danach mit `pm clear` gelöscht. **`PreviewsRenderDeviceTest` lief in dieser Arbeit nicht:** das Telefon war inzwischen gesperrt (die Sperre wird nie umgangen); an den Vorschauen wurde nichts geändert.

<!-- ursprünglich Zeile 1214 -->
Getestet mit einem werfenden Planer und einem endenden Fluss (JVM, virtuelle Zeit).

<!-- ursprünglich Zeile 1216 -->
- **Test-Fallen:** (1) Ein `FuelDistanceSink` kennt jetzt zwei Abnehmer — ein Test, der nur das `FuelRepository` prüft, übersieht den zweiten (`FuelDistanceTrackerTest` hält den Fan-out fest). (2) Der Anker ist der höchste Stand **der sichtbaren Einträge** — beim Löschen im Rückgängig-Fenster springt der Zähler schon beim Ausblenden auf den neuen Anker und beim „Rückgängig“ zurück; ein Test mit einem frisch gelöschten höchsten Eintrag muss das berücksichtigen. (3) Intervall-Zeilen, Zellen und Hinweise liegen in der `LazyColumn` unter Abschnitten und brauchen `scrollToRow`-artige Helfer, sonst findet der Test sie nicht.

### Animation-Disziplin

<!-- ursprünglich Zeile 1222 -->
Das ersetzt die Entscheidung vom 2026-10-12 (UID-10: kein eigener Übergang, der Standard von `NavHost`, Überblendung 700 ms, am Bytecode von navigation-compose 2.10.2 nachgelesen, nie am Gerät gemessen).

<!-- ursprünglich Zeile 1224 -->
**Tests:** JVM `NavTransitionsTest` (7: gleicher Reiter, verschiedene Reiter, Zurück im selben Reiter, Zurück über Reiter, unbekannte Routen, jeder `Screen` hat eine Art, Dauern 220/150), Gerät `NavTransitionsDeviceTest` (5, mit angehaltener Uhr gemessen).

<!-- ursprünglich Zeile 1225 -->
**Nicht gemessen / nicht gesehen:** am Telefon **nie von Auge angesehen**, nur mit angehaltener Uhr gemessen; die Wirkung von „Animationen entfernen“ in den Entwickleroptionen und die **Vorhersage-Zurück-Geste (Android 14+)** sind nicht geprüft; am Motorrad nicht erprobt; Ruckeln auf schwächeren Geräten unbekannt.

## Code-Konventionen

<!-- ursprünglich Zeile 1327 -->
**Korrektur (2026-10-04):** Diese Zeile behauptete früher, ein `applicationScope` sei bereits in `AppModule` definiert — er existierte nicht (nur `ObdForegroundService.scope`); er wurde mit dem Lösch-Vertrag (v1.20.0) tatsächlich angelegt.

### APK als GitHub-Release (Backlog C; `--publish` gebaut und **1.45.1 veröffentlicht am 2026-11-08**)

<!-- ursprünglich Zeile 1348 -->
— **gegen den vorhandenen Tag `v1.45.0` gelaufen** (Tag lokal und bei origin gleich, Revision, Prüfsumme und Zertifikat stimmen, Text korrekt; `gh release list` danach leer)

<!-- ursprünglich Zeile 1349 -->
- **Erster echter Aufruf (1.45.1, 2026-11-08):** `gh release create … --verify-tag … --latest` und das Rücklesen liefen ohne Fehler (Einzelheiten im Punkt „Veröffentlichung von 1.45.1“); die Optionen standen vorher in `gh release create --help` der installierten Version (2.103.3).

<!-- ursprünglich Zeile 1350 -->
- **Migration der Release-App auf 1.45.1 (2026-11-08, Plan C2 bis C4):** erst `scripts/release.sh` **ohne** `--install` (Tests, Build, APK gegen den Pin gehalten: Zertifikat `CN=adv990de`, SHA-256 `3af5a6af…dd080fe` entspricht; JVM 3571 Tests, 0 Fehler aus frischem XML), damit ein falscher Pin vor dem Löschen auffällt; … *(Rest wörtlich in `docs/claude-history/lange-absaetze.md`, Nr. 19)*

<!-- ursprünglich Zeile 1351 -->
- **Veröffentlichung von 1.45.1 (2026-11-08, Plan D; Auftrag des Nutzers „Ja, bitte 1-3 umsetzen“ = pushen, Trockenlauf, veröffentlichen):** **Vor dem Push gefunden:** meine Doku des Schlüsselwechsels hatte an vier Stellen in `CLAUDE.md` die Firmenbezeichnungen des alten Schlüssels und des alten Pakets ausgeschrieben (Schlüsselname, Organisation im alten Zertifikat, alter Paketname) … *(Rest wörtlich in `docs/claude-history/lange-absaetze.md`, Nr. 20)*

<!-- ursprünglich Zeile 1352 -->
- **README „Herunterladen“ und `--publish` in der Doku (2026-11-08, Plan E; Auftrag „alles committen, pushen und releasen, Doku prüfen und ggf. aktualisieren“):** alle drei READMEs haben den Abschnitt (die Kurzfassung als eigener Absatz in beiden Sprachen mit Link auf die Seite der neuesten Version und auf `#download` bzw. … *(Rest wörtlich in `docs/claude-history/lange-absaetze.md`, Nr. 21)*

<!-- ursprünglich Zeile 1353 -->
**Offen (Plan B bis E):** B (Nutzer: Sicherungsweg am Telefon proben — **vom Nutzer als erledigt gemeldet, 2026-11-08 („1. ist erledigt“), ohne Einzelheiten: nicht bekannt, ob nur Speichern und Teilen oder auch das Einlesen nach dem Löschen der App-Daten probiert wurde, von Claude nicht gesehen** —, Schlüssel erzeugen — **erledigt, Fingerabdruck am 2026-11-08 genannt** (Schlüsseldatei existierte beim ersten `keytool`-Aufruf schon: „alias already exists“, ob Fall A oder B, hat der Nutzer nicht gesagt) —, Zweitkopie — **vom Nutzer als angelegt gemeldet, ohne Einzelheiten**), C (**erledigt:** Pin und Version 1.45.1 / 160, Migration der Release-App, Smoke-Test ALL PASS), D (**erledigt:** gepusht, veröffentlicht und der stabile Link geprüft, s. voriger Punkt), E (**erledigt**, s. voriger Punkt).

<!-- ursprünglich Zeile 1353 -->
(Die zwei Lücken des Imports — kein App-Log-Eintrag bei einer nicht lesbaren Datei, jede `IllegalArgumentException` als „nicht erkannt“ — sind mit 1.45.2 behoben, s. unten.)

### Export-Hinweis und höhere Import-Grenze (2026-11-12, Auftrag des Nutzers; released als 1.45.4)

<!-- ursprünglich Zeile 1364 -->
(2026-11-12, Pixel 8 Pro, Android 17, Debug-Build, Heap-Grenze 256 MiB laut `dalvik.vm.heapgrowthlimit`, Wegwerf-Test, nicht im Repository; erzeugte Dateien mit 47 bis 50 Byte je Zeile, 7 PIDs, Fahrten zu 3700 Zeilen; echter Leser `readTripCsv` + `planTripImport` + `SessionRepository.importTrips` gegen eine Datei-Datenbank)

<!-- ursprünglich Zeile 1364 -->
(1,5 / 3 / 4 / 4,5 / 6 Millionen Zeilen: 23,4 / 46,7 / 62,3 / 70,1 / 93,4 MiB)

<!-- ursprünglich Zeile 1364 -->
— belegt durch den Ballast-Versuch: 4 Millionen Zeilen ließen sich lesen und schreiben mit 0, 64 und 96 MiB zusätzlich belegtem Heap (viele Fahrten und eine einzige Fahrt), eine einzige Fahrt auch mit 128 MiB; **viele Fahrten mit 128 MiB brachen beim Lesen mit `OutOfMemoryError` ab.** Die Release-App selbst belegte dabei 28,8 MiB Java-Heap (`dumpsys meminfo`, im Hintergrund). 6 Millionen Zeilen ohne Ballast liefen durch. **Zeiten (Debug-Build):** Lesen 10,8 s je 1,5 Millionen Zeilen (27 bis 28 s bei 4 Millionen), Schreiben 18,9 s je 1,5 Millionen (47 bis 51 s bei 4 Millionen, in **einer** Transaktion: eine laufende Aufzeichnung wartet so lange); Datenbank rund 96 Byte je Zeile (358 bis 390 MiB bei 4 Millionen). Die gemessene „Spitze“ des belegten Heaps (rund 250 MiB in jedem Lauf) ist Müll des Lesens vor der nächsten Bereinigung und sagt nichts über den Bedarf — deshalb der Ballast-Versuch

<!-- ursprünglich Zeile 1365 -->
- **Grenzen / nicht belegt:** gemessen auf **einem** Gerät mit erzeugten Dateien, nicht mit einer echten Datei dieser Größe (die echte hat 224 774 Zeilen) und nicht mit dem Release-Build; die Rechnung für kleinere Heaps (Heap ÷ 64 Byte) ist aus der einen Messung abgeleitet, auf keinem Gerät mit kleinem Heap geprüft; der Weg über ein Paket (ZIP) ist nicht eigens gemessen (derselbe Leser auf dem ZIP-Strom); der Export einer Datei mit Millionen Zeilen ist nicht gemessen (er schreibt im Strom); die Zählabfrage läuft über den Index der Messwerte und ist bei Millionen Zeilen nicht gestoppt; die Warnung zählt Zeilen, nicht Bytes (bei ungewöhnlich langen Zeilen könnte die Dateigröße zuerst greifen); die Hinweise habe ich am Gerät nur über die Geräte-Tests und die gerenderten Vorschauen belegt, nicht mit echten Daten gesehen (dafür bräuchte es über 3,2 Millionen Messwerte). **Nicht gebaut:** das Kürzen jeder Fahrt gleich nach ihrem Ende (halbierte die Spitze im Normalfall, nicht im Fall „eine einzige Fahrt“).

## Build & Test (lokal)

<!-- ursprünglich Zeile 1386 -->
, aufgenommen mit `adb exec-out screencap` von der **Debug-App** (`de.adv990de.obd2.debug`, frische Installation mit eigener, leerer Datenbank) auf dem Pixel 8 Pro: Cockpit-Schema **Orange** (Wunsch des Nutzers; ein erster Satz in Blau wurde verworfen und ersetzt), Reichweite 280 km, vierte Kachel = Bordspannung, Werte vom **ECU-Simulator „OBD Sim“** (der auf dem Telefon gekoppelte echte Adapter wurde nicht angefasst), das Logbuch aus einer **erfundenen** CSV (30 Zeilen: 17 Tankungen, Öl, Kühlflüssigkeit, Kettenpflege, Service, Reifen mit dem Fabrikat „Muster Tour“; nur im Scratchpad und kurz im Downloads-Ordner des Telefons, von dort wieder gelöscht) über den echten Import

<!-- ursprünglich Zeile 1386 -->
Der Dateidialog war beim Import sichtbar, ist aber in **keinem** Bild.

<!-- ursprünglich Zeile 1386 -->
nur Querformat, nur das Schema Orange (die anderen Schemata, Hochformat und das helle Standard-Schema sind nicht abgebildet), nichts am Fahrzeug; der Gang zeigt „–“ (der Simulator hat kein GPS); „Fehlercodes“ fehlt, weil der Simulator keine meldet;

<!-- ursprünglich Zeile 1386 -->
am 2026-12-13 für den Kopf von Phase 5 neu aufgenommen, davor am 2026-12-12 für das Aussehen von Phase 2, davor am 2026-12-11 für die Navigationsleiste mit fünf Punkten; Aufnahme je Sprache: Debug-App, Sicherungspaket mit erfundenen Daten, Dateidialog zum Einlesen, Karte als Datei, Dashboard als Bild aus einer Serie mit dem Simulator bei steigender Drehzahl um 6 000, Nachfahren und Roadbook aus `FollowRideSimulationDeviceTest`; der spanische Roadbook-Bildschirm ist pixelgleich zum vorigen;

<!-- ursprünglich Zeile 1386 -->
Der Satz im Abschnitt „Geheimnis-Scan“, in der Historie lägen keine Bilder, galt für den Stand dieses Scans (vor diesen Bildern).

### Testabdeckung (auf Abruf, seit 2026-10-26)

<!-- ursprünglich Zeile 1394 -->
(geprüfte Abhängigkeiten, 45 Zeilen; geschrieben mit `--write-verification-metadata sha256` bei einem Lauf mit `-PcoverageReport`, **ohne** `--refresh-dependencies`: die Artefakte waren neu, es gab nichts Zwischengespeichertes, dem Eltern-POMs fehlen konnten — vergleiche die Ausnahme bei Paging 3.5.3)

<!-- ursprünglich Zeile 1396 -->
- **Verbesserungsrunde (2026-10-26, Auftrag „bitte die Testabdeckung in der App verbessern soweit möglich und sinnvoll“):** ergänzt wurden **Abbruch-Pfade** (ein Abbruch darf nie als Fehlermeldung beim Nutzer landen: Verlauf-, Logbuch- und Koordinator-Pfade, Wetter-Abruf; `catch (e: CancellationException) { throw e }` stand 13-mal ungetestet da), die **Rückmeldung des Speicherns** aller drei Exporte (Snackbar „gespeichert“, „nichts zu exportieren“, Fehler mit Ursache; der Systemdialog bleibt unbedienbar, sein Ergebnis ist der Aufruf `saveExportTo`/`saveAllTo` am ViewModel der Activity (`saveAllTo` gibt es inzwischen nicht mehr, s. `DataTransferViewModel.saveTo`), mit einer echten `file:`-Uri als Ziel), der echte **`AppNavHost`** (jede Route öffnet ihren Bildschirm, ein neuer `Screen` ist ein Compilerfehler im Test), die **Getriebe-Einstellungen** (`GearSettingsScreen`: Speichern je Feld, Grenzen, Gang abschalten, Warnung, Zurück), **Beenden bestätigen** (mit einem Kontext, der keine Activity ist, damit `finishAffinity()` die Test-Activity nicht trifft), die **Vorlese-Beschreibung der Gelände-Kachel** und das **Layout der Auswertungs-Karten** (nebeneinander ab 600 dp). Dazu eine Korrektur: der Abbruch-Test von `LogbookExporterTest` bestand aus dem falschen Grund (der Abbruch kam beim Filtern der Liste, bevor es eine Datei gab); jetzt bricht ein Eintrag mitten im Schreiben ab. Jede neue Prüfung wurde mit Mutationsproben abgesichert: JVM 13 von 13 erkannt; Gerät 9 von 9 bei Speichern-Rückmeldung, Gelände-Kachel, Beenden und Karten-Layout sowie 8 von 9 bei Navigation und Getriebe-Einstellungen — die eine überlebende Probe (Sekundärübersetzung an die Primär-Funktion gehängt) zeigte, dass der Test nur den Radumfang prüfte; nach Tests für beide Übersetzungen und die Gang-Zuordnung wurde sie und eine verschobene Gang-Zuordnung erkannt.

<!-- ursprünglich Zeile 1397 -->
- **Was bewusst ungetestet bleibt** (nicht möglich oder nicht sinnvoll, Stand 2026-10-26): (1) **Systemdialoge**: Dateidialog zum Speichern, Berechtigungsdialoge (Bluetooth- und Benachrichtigungs-Aufforderung, GPS- und Wetter-Berechtigung in den Einstellungen und im Dashboard), `startActivity` zu den App-Einstellungen samt `ActivityNotFoundException`-Zweig. (2) **`MainActivity`**: `rememberSplashThemeFor` setzt das Splash-Theme app-weit im System (ein Test würde die echte Debug-App ändern), `finishAffinity()` beendet die Test-Activity; die reinen Teile (`resolveColorScheme`, `shouldEndSessionOnDestroy`, Helligkeit) sind getestet. (3) **`Obd2Application`**: im Geräte-Test läuft `HiltTestApplication`, nicht sie; **`di/AppModule`**: dort ersetzt `TestAppModule`, und der echte baut die Datenbank `obd2_db` der Debug-App. (4) **`ObdForegroundService`** ist getestet (`ObdForegroundServiceDeviceTest` durchläuft Start, Stopp, Typ, Ablehnung), der Bericht zählt ihn aber zu niedrig (Hilt ändert den Bytecode, er steht im Abschnitt „nicht zugeordnet“) — das ist ein Messartefakt, keine Lücke. (5) **Sentry-Adapter** (`CrashReportingController.start/stop/isActive`: statische SDK-Aufrufe; die Entscheidung davor läuft über die Naht und ist getestet). (6) **Totcode und Zählartefakte**: `return@callbackFlow` hinter `awaitClose` (nie erreicht), schließende Klammern, Standardwerte von Parametern, `@Preview`-Funktionen (`PreviewsRenderDeviceTest` komponiert sie, ihre Lambdas tun nichts). (7) **Private Absicherung gegen Programmierfehler** im Simulator (`require` in `buildBitmap`).

<!-- ursprünglich Zeile 1398 -->
- **Test-Fallen:** (1) `connectedDebugAndroidTest` deinstalliert die Debug-App danach, wie immer. (2) Das Skript löscht die Messdaten früherer Läufe (`outputs/unit_test_code_coverage`, `outputs/code_coverage`, `reports/jacoco`) vor jedem Lauf — sonst zählte ein Bericht alte Läufe mit. (3) Ein Abbruch (rote Tests, Gerät weg) liefert **keinen** Stand; `docs/qa/coverage.md` bleibt unberührt (das Skript schreibt erst, wenn alles gerechnet ist). (4) Die Tests laufen unter dem Agenten bzw. der Instrumentierung unverändert grün: bei der ersten vollständigen Messung am 2026-10-26 alle 2901 JVM-Tests und alle 788 Geräte-Tests, Gesamtdauer 16:37 min (Gradle, Pixel 8 Pro). (5) Der erste Versuch einer Messung mit Geräte-Tests brach nach gut einer Minute ab, weil das Telefon aus adb verschwand (`device not found`, es war getrennt worden; nicht die Instrumentierung); ein zweiter Versuch scheiterte vorher an einem Docs-Test, weil der neue Abschnitt hinter „Teststufen“ stand und `TestLevelsDocsTest` jede dort genannte Testklasse verlangt, bevor es sie gab — der Abschnitt steht deshalb **vor** „Teststufen“. (6) Henne und Ei beim ersten Lauf: `CoverageSetupTest` verlangt `docs/qa/coverage.md`, das erst `coverage.sh` schreibt — der Test kam deshalb erst nach der ersten Messung ins Repository; seither gibt es immer einen Stand, und ein Lauf überschreibt ihn erst am Ende. (7) **Mutationsproben an Dateien, die ein Test erst zur Laufzeit liest** (`CoverageSetupTest` liest `app/build.gradle.kts`, `scripts/coverage.sh` und `docs/qa/coverage.md`; ebenso die übrigen Docs-Tests) brauchen `./gradlew … --rerun`: Gradle kennt diese Eingabe nicht und überspringt die Test-Aufgabe sonst als `UP-TO-DATE` — die Probe sähe wie ein „Überlebender“ aus (mir am 2026-10-26 passiert: fünf Proben schienen zu überleben, mit `--rerun` wurden alle erkannt). Eine **Erkennung** ist nie ein solcher Fehlalarm (ein roter Test ist ein roter Test). (8) Ein Test, der Ausnahmen in einer Liste prüft, muss die **Liste** lesen, nicht den ganzen Text: dieselben Wörter (`BuildConfig`, `Hilt`) stehen auch in Kommentaren, eine entfernte Ausnahme blieb sonst unbemerkt (erste Fassung von `CoverageSetupTest`). (9) **Ein Test, der einen Knopf am Ende eines scrollbaren Formulars mit `assertIsDisplayed` prüft, ist ausrichtungsabhängig:** `AppNavHostDeviceTest` prüfte den Knopf „Speichern“ der Eintragsseite (`logbook_save`) ohne zu scrollen — grün im Hochformat, im Querformat (448 dp hoch, so steht das Testgerät, wenn der Nutzer es dreht) liegt er unter dem Rand (am 2026-10-30 zwei rote Tests im vollen Lauf, auch auf dem unveränderten `HEAD`; Diagnose: `orientation=2`, Knopf `Rect(0,0,0,0)`); jetzt `performScrollTo().assertIsDisplayed()`. Vor einem Geräte-Lauf die Ausrichtung des Telefons ansehen.
