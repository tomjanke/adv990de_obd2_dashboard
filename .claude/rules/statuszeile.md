---
paths:
  - "app/src/**/AmbientStatusRow*"
  - "app/src/**/BottomNav*"
  - "app/src/**/ui/weather/**"
  - "app/src/**/weather/**"
  - "app/src/**/Weather*"
  - "app/src/**/LocationFreshness*"
  - "app/src/**/AndroidCurrentLocationProvider*"
  - "app/src/**/DashboardHeaderFormat*"
---

# Regeln: Ambient-Statuszeile, Wetter-Uhr, Standort-Cache

### Ambient-Statuszeile (statt Hauptmenü während der Fahrt, seit 2026-09-27)

Ist `hideNavOnDrive` an und das Fahrzeug in Bewegung (`DriveStateViewModel.isNavHidden`; „in Bewegung“ = Hysterese 5/3 km/h, s. „Fahrbetrieb: fährt, frisch und veraltet“), tauscht
`BottomNav` die `NavigationBar` per `AnimatedContent` gegen `AmbientStatusRow`
(`ui/components/AmbientStatusRow.kt`) — auf **jedem** Screen, weil `BottomNav` in der einen
app-weiten `Scaffold` sitzt (User-bestätigt). Verbindlich:
- **Gleiche Geometrie und Fläche wie die Leiste:** Trennlinie, 64 dp `surface`,
  `navigationBarsPadding()` außerhalb der Fläche — kein Höhen- oder Farbsprung beim Wechsel (s.
  M3-Abweichung „Hintergrund der Navigationsleiste" oben).
- **Inhalt:** Datum/Uhrzeit links (`formatDashboardHeader`, tickt genau zum Minutenwechsel),
  Außentemperatur rechts (`formatOutsideTemperature`: `convertUnit` wie `SensorCard`, also °F bei
  imperialen Einheiten; NaN/∞ → weggelassen). Beides `LiveValueText` in `titleLarge.asLiveValue()`
  (~26sp effektiv), Farbe `onSurfaceVariant` — die Zeile ersetzt Chrome, sie ist kein primärer
  Live-Wert wie eine Sensor-Kachel (`ValueTileStyle`, ~53sp), bleibt aber klar größer als jedes
  Label.
  Design-Prinzip 1
  (Glanceability) gilt für alles Sichtbare während der Fahrt, nicht nur für Kachel-Werte.
- **Kein Öl-Timer in der Zeile (seit 1.32.9, Nutzerwunsch 2026-10-16: „Dann könnte die Timeranzeige in der Statuszeile wieder entfallen“):** die Zeile zeigt wieder nur Datum/Uhrzeit links und Außentemperatur rechts (`SpaceBetween`, wie vor 1.31.0). Damit entfällt auch die **kompakte Kopfzeile im Hochformat** (nur Uhrzeit statt Datum), die nur wegen des Timers in der Mitte nötig war: im Hochformat steht wieder das volle Datum. **Gerechnet, nicht gemessen:** die Zeile braucht rund 386 dp Breite (mit „−10 °C“ oder „104 °F“, einem Zeichen mehr, rund 402 dp) — auf einem 360-dp-Gerät passt sie nicht nebeneinander, auf dem Pixel 8 Pro reicht sie bis etwa Schriftskala 1,18 (unter der Annahme, dass die Schrift linear mit der Systemschrift wächst). **Entscheidung des Nutzers (2026-10-16):** die Breite des eigenen Geräts reicht, das Datum schrumpft nicht; der Nutzer verwendet die App hauptsächlich im Querformat. **Am echten Bildschirm nicht gesehen:** der Simulator schaltet die Fahrterkennung ab (`ObdRepository.setMoving` kehrt für `BtType.SIMULATOR` sofort zurück), die Menüleiste wird dort nie durch die Zeile ersetzt. Erhalten bleiben `oilBarGreenInMillis` (Restzeit, reine Funktion in `OilTemperatureBar.kt`), `OilBarTracker.greenInMillis()` und `formatOilTimer`: sie speisen jetzt den Streifen und dessen Beschreibung. Die Entscheidung ist einzeln rückgängig zu machen: der Timer kam mit dem Commit `9ed34b9` („show the oil warm-up timer in the ambient status row“).
- **Anzeige-Persistenz wie beim Gang:** Ein fehlgeschlagener Abruf leert die Temperatur nicht;
  `holdOutsideTemp()` (`ui/weather/OutsideTemperatureHold.kt`, reine Funktion) hält den letzten
  guten Wert 30 Minuten (`OUTSIDE_TEMP_HOLD`, User-Entscheidung), gemessen auf einer
  `kotlin.time.TimeSource` (Tests: `testTimeSource`). **Korrektur (2026-09-27):** Production nutzt
  dafür **nicht** `TimeSource.Monotonic` wie der OBD-Watchdog — eine frühere Version dieser Datei
  behauptete das fälschlich „für Konsistenz". `TimeSource.Monotonic` ist `System.nanoTime()`, das
  laut Androids `SystemClock`-Doku im Tiefschlaf pausiert; `WeatherViewModel` ist Activity-gebunden
  und überlebt genau solche Pausen (Handy gesperrt in der Tasche), sodass ein gehaltener Wert die
  30-Minuten-Grenze auf dieser Uhr weit überdauern könnte. Stattdessen
  `WeatherViewModel.elapsedRealtimeSource`, gestützt auf `SystemClock.elapsedRealtimeNanos()` —
  dieselbe Begründung wie der Öl-Balken-Timer oben ("elapsedRealtime zählt Tiefschlaf mit"), nicht
  die des OBD-Watchdogs (dessen `TimeSource.Monotonic` für seinen eigenen Anwendungsfall — Lücken
  nur während aktiven Pollings, nie über ein hintergrundgeschicktes Activity/App hinweg — weiterhin
  richtig ist).
- **Abruf nur bei sichtbarer Zeile:** `WeatherViewModel.outsideTempC` ist ein kalter
  `WhileSubscribed(5_000)`-Flow; `BottomNav` sammelt ihn ausschließlich im Zweig der Zeile, per
  `collectAsStateWithLifecycle`. Kein Abruf bei sichtbarem Hauptmenü oder im Hintergrund.
- **Standort:** FINE oder COARSE genügt; angefragt beim Einschalten von `hideNavOnDrive`, ohne den
  Schalter davon abhängig zu machen. **Seit 2026-09-27 zusätzlich per Catch-up:**
  `LaunchedEffect(hideNavOnDrive)` in `SettingsScreen.kt` fragt dieselbe Berechtigung auch bei
  jeder frischen Komposition der Settings an, wenn der Schalter schon aus einer früheren Version
  an ist (der Wert kommt asynchron aus dem DataStore, exakt dasselbe Muster wie `useGpsSpeed`/
  Hintergrund-Standort-Eskalation oben). Einziger Aufrufpunkt ist dieser Effect —
  `onCheckedChange` ruft die Berechtigung nicht mehr direkt an, sonst würde ein Toggle-auf-an sie
  zusammen mit dem Effect doppelt auslösen. **Einmal-Guard (Korrektur 2026-09-27, derselbe Tag):**
  Ohne persistierten Zustand hätte dieser Effect bei JEDEM Settings-Besuch/jeder Rotation erneut
  gefragt, solange der Schalter an und die Berechtigung noch verweigert war — er läuft ja bei
  jeder frischen Komposition mit `hideNavOnDrive == true` neu, nicht nur beim Toggle.
  `AppPreferences.weatherLocationPrompted` (neuer DataStore-Key, exakt dasselbe Schema wie
  `backgroundLocationPrompted`) wird deshalb vor dem `launch()` gesetzt und vorher geprüft
  (`shouldRequestLocationForWeather`s neuer `alreadyPrompted`-Parameter, gleiche Kurzschluss-Form
  wie `shouldEscalateToBackgroundLocation`) — der System-Dialog erscheint damit höchstens einmal
  pro Installation. Koordinaten verlassen das Gerät nur auf 2 Nachkommastellen gerundet
  (Open-Meteo). Namensnennung (CC BY 4.0) UND ein zweiter Link auf den Lizenztext selbst
  (`creativecommons.org/licenses/by/4.0/`) — beide als echte, separate Links in `AppInfoScreen`.
  **Korrektur (2026-09-28, Feldbericht nach Release v1.17.0):** `AndroidCurrentLocationProvider`
  rief urspruenglich nur `LocationManager.getLastKnownLocation()` auf — ein rein gecachter,
  NIEMALS aktiv angeforderter Wert. Ohne kuerzlich von irgendeiner anderen Stelle (z. B.
  "Geschwindigkeit per GPS", die einzige andere aktive Standortanfrage im Projekt, standardmaessig
  AUS) angefragten Fix blieb der Cache leer und die Aussentemperatur erschien nie, obwohl
  Berechtigung und API-Abruf funktionierten. Jetzt: Cache zuerst (unveraendert, schnell), bei
  leerem Cache je Provider (GPS dann Netzwerk) EIN aktiver `requestSingleUpdate()`-Fix mit
  15s-Timeout und `removeUpdates()`-Aufraeumung bei Abbruch.

### Standort-Cache mit Altersprüfung (seit v1.24.9)

`AndroidCurrentLocationProvider.lastKnownLocation()` nimmt den **jüngsten** gecachten Fix (GPS oder Netzwerk), sofern er höchstens `CACHED_FIX_MAX_AGE_MS` = 10 min alt ist (`freshestFix`, reine Funktion in `location/LocationFreshness.kt`; Alter über `elapsedRealtimeNanos`,
die monotone Uhr; negatives Alter = ungültig). Sonst ein aktiver Fix (GPS, dann Netzwerk, je 15 s); **scheitert auch der, gibt es keinen Standort** — lieber keine Außentemperatur als eine für die falsche Gegend (vorher zählte jeder gecachte Fix, der GPS-Cache schlug einen
frischen Netzwerk-Fix, und der Cache friert ein, solange keine App einen Standort anfordert). Das Halten des letzten guten Werts (30 min, `holdOutsideTemp`) bleibt davon unberührt.
