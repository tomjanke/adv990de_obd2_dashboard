---
paths:
  - "app/src/test/**"
  - "app/src/androidTest/**"
  - "scripts/freeze_check.py"
---

# Regeln: Test-Infrastruktur

### Test-Infrastruktur: Produktion statt Nachbau (seit v1.24.5)

- **Datenbank:** Version, Migrationen und Builder stehen einmal — `APP_DATABASE_VERSION`, `ALL_MIGRATIONS`, `appDatabaseBuilder(context, name)` (`data/db/AppDatabase.kt`).
  `AppModule` und die Instrumentation-Tests nutzen sie, nie eine handgeschriebene Liste. Eine neue Datenbankversion braucht ihre Migration **in `ALL_MIGRATIONS`**
  (`AppDatabaseMigrationsTest` prüft die lückenlose Kette auf dem JVM). Foreign Keys schaltet Rooms generierter `onOpen` ein — **kein** eigener PRAGMA-Callback
  (`AppDatabaseBootstrapTest` weist es am Gerät nach); Tests bauen keinen Callback nach.
- **Instrumentation-DataStore:** `TestAppModule` gibt jedem Test einen **eigenen** DataStore (Temp-Datei, produktiver Korruptions-Handler). Tests starten bei den
  Standardwerten und hinterlassen nichts; die Einstellungen der Debug-App auf dem Gerät bleiben unberührt. Nie wieder `ctx.dataStore` in einem Test-Modul.
- **Attrappen stehen einmal (TST-17, seit v1.25.2):** JVM: `fakeAppPreferences(…)` (`app/src/test/java/de/adv990de/obd2/FakeAppPreferences.kt`) — jeder Lese-Flow mit den Standardwerten der echten Klasse, ein Test nennt nur, was für ihn zählt (Parameter heißen wie die Properties);
  `FakeAppPreferencesTest` vergleicht jeden Flow der echten `AppPreferences` (per Reflexion) mit der Attrappe, ein neuer Flow macht ihn rot, bis die Attrappe ihn kennt. `fakeObdRepository { … }` (`FakeObdRepository.kt`) — streng, mit den Stubs jeder Sitzung
  (nicht verbunden, keine PIDs, keine FIN, keine Codes); `configure` überschreibt (ein späteres `every` gewinnt), darin heißt der Bezug `this@fakeObdRepository`. Gerät: `idleObdRepository { … }` (`androidTest/…/IdleObdRepository.kt`, relaxed) ersetzt den Inhalt des
  `@BindValue`-Blocks. **`@BindValue` selbst bleibt in jeder Klasse** — Hilt erlaubt ein Überschreiben nur dort, kein Basistyp und kein Modul kann es übernehmen. Neue Tests nehmen diese Fabriken, keine eigene `makePrefs`/`mockk<ObdRepository> { … }`-Kopie.
- **Benachrichtigungskanal:** `createObdNotificationChannel(context)` (`ObdForegroundService.kt`) — die Application und der Service-Test benutzen dieselbe Funktion.
- **Projektverzeichnis in Tests:** `projectRoot` (`app/src/test/java/de/adv990de/obd2/ProjectRoot.kt`, `internal`, lazy) — eine Stelle für alle Tests, die Quelltext, Doku oder Skripte lesen (`import de.adv990de.obd2.projectRoot`).
- **Simulator einfrieren (Testhilfe, seit 1.41.1):** `SimulatedEcuDispatcher(clockMs, freezeAtMs)` — ab `freezeAtMs` antwortet der Simulator weiter, aber mit demselben Wert (Drehzahl zu diesem Zeitpunkt samt allem Abgeleiteten, Kühlmittel 79 °C, Spannung 13,7 V), auch eine **neue** Verbindung danach (ein Neuverbinden heilt es nicht). Vorgabe aus. Im Debug-Build setzt `SimulatorFreeze` den Zeitpunkt aus `./gradlew assembleDebug -PsimFreezeAfterSeconds=N` (N Sekunden nach der ersten Simulator-Verbindung des Prozesses; `BuildConfig.SIM_FREEZE_AFTER_SECONDS`, Standard 0 = aus, im Release-Block nicht gesetzt — `SimulatorFreezeSourceTest`); `scripts/freeze_check.py` (mit Python-Tests, `FreezeCheckScriptTest`) liest dann das Dashboard am Gerät und prüft die Reihenfolge Werte → „verbinde neu“ → „Werte eingefroren“ ohne Zahlen. Ein so gebauter Debug-Build friert immer ein, solange er installiert ist (`connectedDebugAndroidTest` deinstalliert ihn); ohne die Property friert der Simulator nie ein.
- **Simulator-Uhr:** `SimulatedEcuDispatcher(clockMs)` nimmt die Uhr als Parameter (Standard: Wanduhr). Tests prüfen die Kurven an festen Zeitpunkten (`FakeClock` in `SimulatedEcuDispatcherTest`, Beginn bei einem Vielfachen der 20-s-Periode) — nie wieder mit `Thread.sleep` auf „irgendeine“ Änderung warten.
- **Wetter-Uhr:** `timeSourceFrom(readNanos)` (`WeatherViewModel.kt`) baut die `TimeSource` auf einer vorgegebenen Uhr; `TimeSourceFromTest` hält fest, dass nur diese Uhr gelesen wird (eine eingefrorene Uhr lässt keine Zeit vergehen, auch wenn die JVM-Zeit läuft) und dass ein Sprung von
  Stunden ankommt. Die echte Verdrahtung `elapsedRealtimeSource` (`SystemClock.elapsedRealtimeNanos()`, zählt Tiefschlaf mit) prüft `ElapsedRealtimeSourceDeviceTest` auf dem Gerät.
- **Locale:** Die JVM-Tests laufen unter `de_DE` (`app/build.gradle.kts`). Eine Anzeigeformatierung wird mit `withDefaultLocale(Locale.US)`/`(Locale.GERMANY)` getestet,
  beide Schreibweisen, exakt statt `contains`.
- **`ElmController`:** Das Lese-Zeitlimit ist ein Konstruktor-Parameter (`readTimeoutMs`, Standard 5 s) — Timeout-Tests nehmen 100 ms (echte Zeit; `withTimeout` in
  `Dispatchers.IO` kennt die virtuelle Uhr nicht). Ein IO-Fehler **nach** dem Abbruch ist der eigene Interrupt und wird zu Timeout bzw. Abbruch, nie zu `ConnectionLost`
  (Kotlin stuft eine echte Ausnahme über die Abbruchursache — sonst überstimmt `InterruptedIOException` das Zeitlimit). Die Discovery sucht `41 <Bereich>` irgendwo in der
  Antwort (`rangeDataBytes`, `data/PidDiscovery.kt`), weil der ELM327 „SEARCHING...“ / „BUS INIT: OK“ davorstellt.
