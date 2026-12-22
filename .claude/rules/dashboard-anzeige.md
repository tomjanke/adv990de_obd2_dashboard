---
paths:
  - "app/src/**/DashboardScreen*"
  - "app/src/**/DashboardViewModel*"
  - "app/src/**/Sparkline*"
  - "app/src/**/StartupSeed*"
  - "app/src/**/Splash*"
  - "app/src/**/SystemBars*"
  - "app/src/**/AmbientBrightness*"
  - "app/src/**/AmbientLightSensor*"
  - "app/src/**/MainActivity*"
  - "app/src/main/res/values*/splash*.xml"
  - "scripts/smoke.py"
---

# Regeln: Dashboard-Anzeige, Start, Statusleiste, Helligkeit

### Anzeige-Details (seit v1.24.6)

- **Sparkline:** Ein Punkt je PID nur für einen NEUEN Messwert (`shouldAppendSparklineSample`: neuerer Zeitstempel, mind. `SPARKLINE_MIN_INTERVAL_MS` = 800 ms; ein Zeitstempel vor dem letzten gilt als neu).
  Die GPS-Zwischenupdates wiederholen die letzten OBD-Werte — ohne diese Regel entstanden Duplikate (Treppenkurve, Fenster ~12 s).
- **Dynamische Drehzahl-Schwelle:** `engineTempC` hält die letzte Temperatur, wenn ein Zyklus keine liefert (`rpmThresholdTempScale(null)` fiele auf den Kaltwert); `applyStale()` setzt sie auf null. Die Bänder (`< 50 °C` → 0,50 · `< 70` → 0,75 · `< 85` → 0,90 · sonst 1,00) sind seit v1.25.0 **lückenlos** (`<`-Grenzen statt Float-Bereichen `..49.9f`/`50f..69.9f`, deren Zwischenwerte 49,95/69,95/84,95 in den 1,00-Zweig fielen); NaN gilt als „kein plausibler Wert“ (0,50). Die Blink-Schleife der `RpmBar` läuft nur noch, **solange geblinkt wird** (vorher weckte ein `delay(50)` sie dauerhaft mit 20 Hz).
- **Getriebe-Eingaben:** Grenzen in `GearLimits` (Radumfang 1000–4000 mm, Primär 0,5–10, Sekundär 0,5–15, Gang 0,2–8); `parseGearValue` lehnt „2.096“ bei einem Radumfang ab statt zu raten.
  **Gang-Übersetzung `0` = Gang aus** (`determineGear` und `closeGearPairs` überspringen jeden Wert ≤ 0 — auch einen negativen Altwert aus einer Version ohne Eingabegrenzen, dessen Abweichung `|a − t| / t` sonst negativ und damit „die kleinste“ wäre). Das `GearSettingsViewModel` verwirft unplausible Werte zusätzlich (App-Log WARN).
- **Kachelwert:** `LiveValueText(minFontSize)` schrumpft den Text per `TextAutoSize.StepBased`, bis er passt (Kachel: bis `MIN_VALUE_FONT_SIZE` = 20 sp); die Einheit wird zuerst gemessen
  (`weight(1f, fill = false)` am Wert) und behält ihren Platz. Nie wieder ein still abgeschnittener Wert.

### Start ohne Blitz (seit v1.24.9)

Theme und Kachel-Belegung kommen asynchron aus dem DataStore, und die Einstellung wird erst während der ersten Komposition abonniert: das erste Bild zeigte kurz das Standard-Theme bzw. leere Kacheln. **`seedBlocking(default, timeoutMs, source)`**
(`data/StartupSeed.kt`) liest den ersten Wert einmal synchron (Obergrenze 250 ms, bei leerer/werfender/hängender Flow gilt der Standard) — als **Startwert**, nicht als Quelle der Wahrheit.
Genutzt in `MainActivity.onCreate` (Theme → `collectAsState(initial = …)`) und im `DashboardViewModel` (Slot-Belegung → Startwert von `slotPids` und `placeholderReadings`). Eine neue Einstellung, die das erste Bild bestimmt, wird genauso geseedet. Das Fenster VOR dem ersten Frame (System-Splash) regelt seit v1.24.10 der nächste Abschnitt.

### Statusleiste und System-Splash (seit v1.24.10)

- **Die Symbole der Statusleiste folgen dem Farbschema der App, nicht dem Systemmodus.** `AppTheme` ruft `StatusBarIconsEffect(colorScheme)` (`ui/theme/SystemBars.kt`): `useDarkStatusBarIcons` = Leuchtdichte des Schema-Hintergrunds > 0,5, gesetzt über
  `WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars` (`true` heißt dunkle Symbole). Vorher kam die Farbe vom `DayNight`-Theme: helles System + Cockpit-Schema (fast schwarz) ergab dunkle Symbole auf Schwarz, dunkles System + helles
  Standard-Schema weiße auf Hell. **Nur ab API 35** (`controlsStatusBarIcons`, `EDGE_TO_EDGE_ENFORCED_SDK`): erst dort ist die Leiste durchsichtig und die App zeichnet dahinter (targetSdk 36 erzwingt es);
  davor hat sie eine eigene, undurchsichtige Theme-Farbe, und erzwungene Symbole könnten dort dunkel auf Schwarz werden — **auf API ≤ 34 nicht geprüft** (kein Emulator unter API 37 installiert; ein Test auf älteren Android-Versionen ist nach Entscheidung des Nutzers vom 2026-10-12 nicht notwendig). Die Navigationsleiste fasst die App nicht an (ihr Griff passt sich ab Android 10 selbst an).
- **Der System-Splash (Android 12+) zeigt die Hintergrundfarbe der App statt des Theme-Graus.** Er entsteht vor jedem App-Code und liest nur Ressourcen. Zwei Ebenen: (1) **statisch** — `res/values/splash_colors.xml` (+ `values-night/`),
  `Theme.OBD2Monitor` setzt `android:windowBackground` auf `@color/splash_background_system` (hell am Tag `#FEF7FF`, dunkel `#141218` = Hintergrund des Default-Schemas; der Splash nimmt `windowBackground`, wenn es eine einzelne Farbe ist; vor Android 12 ist es das, was vor dem ersten Frame steht);
  (2) **je Farbschema** — `Theme.OBD2Monitor.Splash.{Light,Dark,Blue,Amber,Green}` malen die Hintergrundfarbe des jeweiligen Schemas, `MainActivity` setzt das passende per `Activity.splashScreen.setSplashScreenTheme(splashThemeRes(theme))` (`ui/theme/SplashTheme.kt`, ab API 31) bei jedem Start und jeder Änderung des Farbschemas
  — **für den NÄCHSTEN Start** (das System persistiert es app-weit); „wie das System“ und Unbekanntes setzen es zurück (`Resources.ID_NULL`), dann gilt das Manifest-Theme mit den `-night`-Ressourcen. **Die Namen der Splash-Themes persistiert das System — nie umbenennen** (Javadoc: sonst werden sie nach einem Update nicht gefunden); `SplashThemeTest` hält die Namen fest
  und dass jede Splash-Farbe die `background`-Farbe des echten Schemas ist (Kotlin-Schema und XML können nicht auseinanderlaufen).

### Helligkeit: voll am Tag, gedimmt bei Dämmerung und Nacht (2026-11-18, Auftrag des Nutzers; Entscheidungen des Nutzers: Schalter standardmäßig **an**, **drei** Stufen)

Anlass: die App stellte seit 1.17.x (2026-09-28, für Sonnenlicht) die Fensterhelligkeit in `onResume` auf 100 %; im Dunkeln spiegelte sich das Telefon im Visier. Jetzt senkt der **Lichtsensor** des Telefons die Helligkeit — ohne Berechtigung, kein `WRITE_SETTINGS` (weiter nur das Fenster-Attribut `screenBrightness`, nur im Vordergrund, `onPause` gibt es frei).
- **Stufen** (`BrightnessLevel`, `ui/theme/AmbientBrightness.kt`): **DAY 1,0 · DUSK 0,5 · NIGHT 0,1** (Werte für `screenBrightness`; 0,1 ist meine Wahl, der Systemwert des Pixels liegt bei dunkler Umgebung um 0,09 bis 0,1 (`dumpsys display`: `brightnessDefault` 0,087), die Nacht liegt damit auf dem Niveau der Systemhelligkeit). **Die Zahlen und Schwellen sind meine Schätzung, nicht gemessen** — Konstanten in `AmbientBrightness`: Tag ab **1 200 lx**, zurück unter **800 lx**; Nacht unter **30 lx**, zurück ab **50 lx** (Hysterese gegen Flackern an der Grenze); ein Sprung über eine ganze Stufe ist erlaubt (Tunnel am Mittag). Größenordnung: bedeckter Tag ab etwa 1 000 lx, Dämmerung zehn bis einige hundert, Nacht mit Straßenlampen unter 50 (aus dem Gedächtnis, nicht nachgeschlagen, nicht an diesem Telefon gemessen). Der Sensor sitzt am Lenker womöglich hinter dem Visier oder verdeckt: das kann die Werte verfälschen.
- **Glättung** (`AmbientBrightnessTracker`, rein, JVM-getestet): der Sensor meldet nur **bei Änderung**; deshalb gilt der letzte Wert als gehalten und wird **einmal je Sekunde** (`TICK_MS`) in ein Fenster der letzten fünf Werte geschrieben, die Stufe folgt dem **Median** (ein Lichtblitz kippt sie nicht, ein echter Wechsel braucht rund drei Sekunden). **Der erste Wert gilt sofort** (kein Warten nach dem Start). Ungültige Werte (NaN, unendlich, negativ) sind keine Messung. Ohne Sensorwerte oder ohne Sensor (`AmbientLightSensor.isAvailable`) bleibt es bei **DAY** (volle Helligkeit, wie bis 1.46.0).
- **Verdrahtung:** `ambientBrightness(enabled, lux)` (Fluss, nur ein **Wechsel der Stufe** wird gemeldet) in `MainActivity` unter `repeatOnLifecycle(RESUMED)`: der Sensor ist nur angemeldet, solange die App im Vordergrund steht **und** die Einstellung an ist; aus heißt sofort DAY. `onResume` setzt die zuletzt gewählte Stufe (`brightnessLevel`), damit die App nicht erst voll hell aufblitzt; **beim Kaltstart im Dunkeln ist das DAY bis zum ersten Sensorwert** (rund eine Zehntelsekunde, nicht gemessen). `brightnessOverrideFor(resumed, level = DAY)` bleibt die eine Stelle für den Wert.
- **Einstellung:** `dim_in_dark` (Boolean, Standard **an**; **Schlüsselname ist persistierter Zustand, nie umbenennen**), Einstellungen → Dashboard & Anzeige → „Bei Dunkelheit dimmen“ (`DisplaySettingsViewModel.dimInDark`/`setDimInDark`, Test-Tag `DIM_IN_DARK_SWITCH_TEST_TAG`), in `SettingsCatalog` (Gruppe Anzeige) und `SettingsTransfer`: geht im Paket mit.
- **Belege fürs Abstimmen:** jeder Stufenwechsel schreibt eine INFO-Zeile in den App-Log, z. B. `Brightness level DAY -> DUSK (median 85 lx)` bzw. `… (dimming off)` (`brightnessLogMessage`). Daran stellt man die Schwellen nach einer Fahrt in der Dämmerung nach.
- Tests, Läufe und Mutationsproben dieses Abschnitts: `docs/claude-history/tests-und-laeufe.md` (wörtlich).
- Die Einstellung zeigt sich auch auf Geräten ohne Lichtsensor (dort ohne Wirkung).

### Anzeige-Fixes (seit v1.24.12)

- **Sparkline gehört zu einer Verbindung (UID-16):** `DashboardViewModel.clearSparklines()` leert Puffer **und** Zeitmarken bei Idle, Verbindungsverlust (`startReconnecting`) und Sitzungsfehler — vorher hängte der erste Punkt nach einem Reconnect
  an die Kurve von vorher. Die Zeitmarke geht mit, sonst verschluckt der 800-ms-Mindestabstand den ersten neuen Punkt. Bei „veraltet“ (Stale) bleibt die Kurve (die Verbindung steht).
- **„Beenden“ läuft immer zu Ende (UID-20):** `ObdServiceController.endSessionSafely()` fängt jeden Fehler beim Trennen (App-Log WARN), reicht nur die Abbruch-Ausnahme weiter und stoppt den Dienst auch bei Fehlschlag; `ExitAppViewModel.exitApp()` und
  `endSessionInBackground()` nutzen sie.
- **`useGpsSpeed` mit `distinctUntilChanged` (DAT-13):** `ReadingsPipeline` startet den Standort-Listener per `flatMapLatest` auf diesem Flow neu — jeder DataStore-Schreibvorgang (u. a. `persistDevice` bei jedem manuellen Verbinden) tat das vorher mit unverändertem Wert.
  Die übrigen Einstellungs-Flows, die nur Anzeige speisen, sind `StateFlow`s (fassen gleiche Werte selbst zusammen) und blieben unverändert.
- **Standort-Hardware ist optional:** `uses-feature android.hardware.location` und `….gps` mit `required="false"` — die Standort-Berechtigungen deklarieren sie sonst implizit als Pflicht (`aapt2 dump badging`: `uses-implied-feature`).
- **Smoke-Test im Repo:** `scripts/smoke.py <versionName> <versionCode>` (uiautomator, Gerät entsperrt; `SmokeScriptTest` hält ihn vorhanden, übersetzbar und im Release-Ablauf genannt). **`--simulator` (seit 2026-10-12):** prüft zusätzlich den Datenfluss gegen „OBD Sim“ des Debug-Builds (Paket `de.adv990de.obd2.debug`, `BLUETOOTH_CONNECT`/`POST_NOTIFICATIONS` erteilt): Verbinden in der Simulator-Zeile der Einstellungen, Dashboard mit Verbindungspunkt „verbunden“ + Drehzahl als Zahl und ohne Band (Vorschau/warte/veraltet), „Trennen“, danach 10 s lang kein Reconnect. Die Entscheidungen sind reine Funktionen in `smoke.py` mit eigenen Python-Tests (`scripts/test_smoke.py`, vom JVM-Test `SmokeScriptTest` ausgeführt); `row_button` nimmt nie die Schaltfläche einer Nachbarzeile. Gegen den Simulator, **nie gegen ein Fahrzeug**; im Release-Build gibt es keinen Simulator (`--simulator` verweigert dort).
  **Orientierungsfest (seit 2026-10-15, Auftrag des Nutzers):** Bis dahin scheiterten im Querformat die drei App-Info-Zeilen, weil die Wischpunkte aus `wm size` kamen — das meldet **immer die Hochformat-Größe** (1008×2244), auch wenn das Gerät quer steht. Jetzt
  kommt die Größe des **aktuellen** Bildschirms aus dem uiautomator-Baum (`screen_size_from_nodes`: grösste Ausdehnung der Knoten), die beiden Wischbahnen (`scroll_points`: schnell, dann fein) liegen als Bruchteile der Höhe zwischen 0,30 und 0,70 — also auf der Liste, denn die App-Leiste endet bei rund 0,21 und das Hauptmenü beginnt bei rund 0,80 (Querformat gemessen) — und `scroll_stalled` bricht die Suche ab, sobald sich nach einem Wischen nichts mehr bewegt (Ende der Liste oder wirkungsloses Wischen) statt weiterer 40 Schritte (je rund 4 s). Das Tippen war schon vorher per Text. `find_text` ersetzt die Suche in `tap_text`, damit die Schleife nicht doppelt dumpt. Alles reine Funktionen mit Python-Tests (`scripts/test_smoke.py`, beide Ausrichtungen, darunter der Fehlerfall „Hochformat-Größe auf quer stehendem Gerät“).
- **Entschieden am 2026-10-12 (`<intern>/qa/2026-10-12-decisions.md`):** UID-21 (RPM-Skala fest 10 000 — die Blinkgrenze lässt sich nur bis 10 000 einstellen) **bleibt**, keine neue Einstellung; der Tacho-Sweep (`DashboardScreen`, `shouldStartRpmDemoSweep`) läuft
  **nur einmal je App-Start** (umgesetzt in v1.24.13, s. „Tacho-Sweep“ unten); Polling und Aufzeichnung **bleiben im ViewModel** („Wegwischen heißt fertig“, s. „Sitzung und Vordergrunddienst“; am 2026-10-16 bestätigt, Protokoll Punkt 45).
- **Produktentscheidungen, zweite Runde (2026-10-12, `<intern>/qa/2026-10-12-decisions.md`, Punkte 9–13):** die Beschreibungen der Fehlercodes werden übersetzt (s. „Fehlercode-Texte“); „imperial“ bleibt bei km/h → mph und °C → °F; die Ganganzeige bleibt bei **einem** Satz Getriebedaten;
  die Toleranzen 4 % / 6 % und die Eingabeart der Übersetzungen blieben ohne Präferenz und sind **unverändert** (Toleranzen: drei Fahrten am 2026-10-13 ausgewertet, `<intern>/qa/2026-10-13-gear-tolerances.md` — die Daten tragen keine Änderung von 4 % / 6 %, aber eine Verschiebung der Ist-Übersetzung um +2,5…5,6 % (Radumfang ~2008 statt 2096 mm; der Nutzer hat 2060 mm gemessen, damit bleiben +1,1…2,9 % Rest) und das Paar 5./6. Gang ist unbelegt; Entscheidung steht aus; **Eingabeart: Bruch im Feld wie `42/16` nicht umsetzen** — Nutzer, 2026-10-12 „niedrigste Priorität“, am 2026-10-16 **endgültig entschieden und aus dem Backlog genommen** (Protokoll Punkt 44: kleiner Nutzen, die Dezimal-Zifferntastatur hat meist kein `/`, und ein verdrehter Bruch wie `35/67` läge mit 0,52 noch im erlaubten Bereich und bliebe ohne Fehlermeldung; die neun Dezimalfelder bleiben).
- **PRO-11 ist umgesetzt** (v1.25.1, s. „Verbindungs-Entscheidungen gehören unter den Lock“): Lesepfade trennen nur die Verbindung, auf der sie lasen. Das bewusste „ein Zeitlimit bei Fehlercodes/Freeze-Frame trennt“ bleibt.
