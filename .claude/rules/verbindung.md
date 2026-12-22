---
paths:
  - "app/src/**/ObdRepository*"
  - "app/src/**/LivePoller*"
  - "app/src/**/DiagnosticReads*"
  - "app/src/**/obd/**"
  - "app/src/**/bluetooth/**"
  - "app/src/**/ObdForegroundService*"
  - "app/src/**/ObdServiceController*"
  - "app/src/**/ForegroundDemand*"
  - "app/src/**/ConnectionCoordinator*"
  - "app/src/**/DriveDetection*"
  - "app/src/**/ReadingsPipeline*"
---

# Regeln: Verbindung, Zeitlimits, Sitzung und Dienst, Fahrbetrieb, Bluetooth

### Verbindungs-Entscheidungen gehören unter den Lock (seit v1.24.2)

- **„Schon verbunden?“ wird im Repository unter `connectMutex` entschieden, nie vorher.** `ObdRepository.reconnect()` und
  `connectIfDisconnected(device)` tun nichts, wenn bei Erhalt des Locks eine Verbindung steht; sonst schlösse `connectLocked()` (es
  schließt als Erstes jede bestehende Verbindung) eine frisch hergestellte manuelle Verbindung wieder. Die Pfade des
  `ConnectionCoordinator` (Auto-Connect, Reconnect-Schleife) nutzen nur diese beiden; das manuelle `connect()` aus den Einstellungen
  bleibt unbedingt. Ein Test, der „reconnect baut eine neue Verbindung“ prüft, muss vorher `disconnect()` rufen (so wie es
  Link-Verlust und Watchdog tun, bevor sie melden).
- **Ein Lesepfad trennt nur die Verbindung, auf der er las (PRO-11, seit v1.25.1).** `disconnectIfCurrent(controller)` (privat, `ObdRepository`) tut nichts, wenn `elm` inzwischen ein anderer Controller ist; die Lesepfade (`livePids`: Link-Verlust, 5× BusInit, Watchdog; `DiagnosticReads`: Zeitlimit und Link-Verlust bei Fehlercodes und Freeze-Frame)
  rufen es mit dem Controller, über den sie lasen. Grund: „Verbinden“ zu einem anderen Adapter schließt die alte Verbindung (`connectLocked`) — das blockierte Lesen auf ihr scheitert, will trennen und steht hinter dem Lock; bis es ihn bekam, stand die neue Verbindung, und ein unbedingtes `disconnect()` hätte sie
  wieder eingerissen (Verlust-Meldung, Reconnect). Deshalb setzt `connectLocked` beim Ersetzen **den ganzen Zustand** zurück (`resetLocked()`: Verbindungsstatus, Fahrterkennung, unterstützte PIDs, letzte Werte), denn der alte Leser räumt nicht mehr hinterher auf. Das WUNSCH-Trennen (`disconnect()`, `disconnectByUser()`) bleibt bedingungslos.
- **Nutzer-Trennen ≠ Verbindungsverlust.** `disconnectByUser()` (Benachrichtigung „Trennen“, Einstellungen, „Beenden“) erhöht
  `userDisconnectCount` VOR dem Warten auf den Lock und trennt dann; das interne `disconnect()` (Link-Verlust, Watchdog, Lesefehler)
  zählt nicht. Wer wiederverbindet oder einen Verlust meldet, merkt sich den Zählerstand und vergleicht: Der Reconnect-Trigger trägt den
  Stand zum Zeitpunkt der Aufforderung, `ReadingsPipeline.runSession` den vom Sitzungsbeginn. Ein geänderter Stand heißt „gewollt
  getrennt“ → kein Reconnect, `ConnectionEvent.Aborted` (Dashboard: sauber getrennt, kein Fehler). Neue Stellen, die den Adapter auf
  Wunsch des Nutzers trennen, müssen `disconnectByUser()` rufen — sonst kommt die Verbindung von selbst zurück.
- **Best-effort heißt nicht „alles schlucken“.** `catch (e: Exception)` um Nebensächliches (PID-Discovery beim Verbinden) muss
  `CancellationException` und `ObdException.ConnectionLost` weiterreichen: das erste macht aus einem abgebrochenen Aufrufer einen
  „verbundenen“, das zweite aus einem toten Link.

### Fahrbetrieb: „fährt“, „frisch“ und „veraltet“ (seit v1.24.3)

- **Fahrterkennung = Hysterese** (`ui/dashboard/DriveDetection.kt`, `isMoving`, rein): „fährt“ ab `MOVING_ENTER_KMH` = 5 km/h, „steht“
  erst unter `MOVING_LEAVE_KMH` = 3 km/h; null/NaN/unendlich/negativ = „steht“. Der Zustand lebt als `moving` in `ReadingsPipeline`
  (zu Sitzungsbeginn „steht“); `ObdRepository.setMoving` bekommt nur das Ergebnis. Nie wieder `speed > 0` — GPS-Rauschen im Stand
  schaltete Hauptmenü, Statuszeile und Wetter-Abruf um.
- **Eine Sitzung beginnt leer.** `ReadingsPipeline.events()` ruft beim Start jeder verbundenen Sitzung `resetSession()` (per `onStart`
  auf dem gemergten Fluss): `lastObdReadings`, Zykluszähler, „veraltet“-Marke, Fahrterkennung. Sonst führte der erste GPS-Zwischenwert
  nach einem Reconnect die Werte der vorigen Verbindung neu zusammen.
- **„Veraltet“ (`SessionEvent.Stale`, `DashboardUiState.isStale`).** Kommt `OBD_STALE_AFTER_MS` = 10 s lang kein Zyklus mit Messwert
  (Zähler `obdCycles`, nicht der Vergleich der Listen: ein StateFlow fasst gleiche Werte zusammen), meldet die Pipeline Stale — nur
  solange die Quelle läuft (`sessionRunning`; eine beendete meldet sich auf ihrem eigenen Weg). Wirkung: Fahrterkennung „steht“,
  `gpsRefresh` führt nichts mehr neu zusammen (`obdStale`), das ViewModel leert Readings/Drehzahl/Geschwindigkeit/Gang und setzt
  `isStale`. **Wichtig:** die Marke ist ein eigener Zustand, nicht `lastObdReadings = null` — ein Rückschreiben in den StateFlow, auf dem
  `flatMapLatest` sitzt, bräche die eigene Coroutine ab (dieselbe Reentrancy-Falle wie bei `connectionLostSignal`).
  **Seit 1.41.1 hat „veraltet“ eine Ursache** (`DashboardUiState.valuesLost`: `ValuesLostCause.SILENT` = 10 s ohne Zyklus, `FROZEN` = die Werte werden zurückgehalten, s. „Fehlende Werte laut anzeigen“), und die GPS-Geschwindigkeit läuft in diesem Zustand weiter
  (`SessionEvent.GpsSpeed`, `DashboardUiState.gpsSpeedKmh`).
- **Dashboard-Phasen (seit v1.24.4, `ui/dashboard/DashboardPhase.kt`).** `dashboardPhase(isConnected, awaitingFirstValues, isStale)` →
  **Offline** (kein Link: Vorschau-Belegung, Band „Vorschau · nicht verbunden“ ggf. mit Grund) · **Waiting** (Link steht, noch kein Wert:
  Band „Verbunden · warte auf Werte“) · **Live** (Werte fließen — auch wenn keiner zu einem Slot gehört) · **Stale** (lautes Band „Werte eingefroren“ bzw. „Keine aktuellen
  Werte“, seit 1.41.1, s. „Fehlende Werte laut anzeigen“). Nur Live zeigt Zahlen — mit einer Ausnahme: in Stale zeigt die Geschwindigkeits-Kachel die GPS-Geschwindigkeit; sonst `placeholderReadings` mit „--“, `RpmBar(isLive = false)` (kein Alarmrot/Blinken). **Es gibt keinen
  Vollbild-Spinner** (B23): in Live ohne Slot-Wert zeigt jede Kachel ihren Hinweis (`slotPlaceholderRes`) und bleibt per Long-Press bedienbar.
  Der Verbindungs-Punkt hängt am Verbindungsstatus. **„Link steht“ kommt aus `obdRepository.isConnectedFlow`** (`DashboardViewModel.onLinkUp`,
  setzt `isConnected` + `awaitingFirstValues`), nicht erst aus dem ersten `Values`-Ereignis (B24); die Stale-Frist startet mit der Sitzung.

### Verbindungsaufbau: begrenzt und abbrechbar (seit v1.24.6)

- **`ObdRepository.connectLocked` läuft unter einer Obergrenze** (`connectTimeoutMs`, 60 s, `internal var` als Test-Naht): `withConnectDeadline` führt Verbinden, `initialize()`
  und die Discovery aus und lässt einen Wächter die Verbindung **schließen** — bei Fristablauf (Fehler wird `ObdException.Timeout("connect")`), bei Abbruch des Aufrufers
  (sonst bliebe ein blockierendes `connect()` hängen) und über `disconnectByUser()` (`connecting?.close()` VOR dem Warten auf den Lock). `close()` ist der einzige Weg, einen
  blockierenden Socket-Aufruf zu beenden; **`ObdConnection.close()` muss deshalb auch während `connect()` wirken und darf nie werfen.** `ClassicBtConnection` merkt den
  Socket VOR `connect()`, schließt ihn bei Fehlschlag/Abbruch und schluckt `IOException` beim Schließen.
- **Nicht angefasst:** der Lese-Hänger im laufenden Betrieb auf Classic. Ein Schließen nach dem 5-s-Lesezeitlimit würde eine langsame K-Line-Protokollsuche abbrechen, die heute nur
  funktioniert, weil das Lesen dort nicht unterbrechbar ist — erst nach einem Test mit Adapter.
- **Fehlercodes: nur eine positive Antwort ist eine Aussage** (`DtcParser`, A9 Teil 1): `43 00` = „keine Codes“; NO DATA → `ObdException.NoData` (DtcViewModel: „Keine Antwort vom Steuergerät“),
  Busfehler → `BusInit`, alles andere → `UnknownResponse`; Banner („SEARCHING...“, „BUS INIT: OK“) werden ignoriert. Modus 07 ist optional: NO DATA dort wird in `ObdRepository.readDtcs`
  toleriert, ein Busfehler nicht. Der ECU-Simulator antwortet wie ein gesundes Steuergerät (`03` → `43 00`, `07` → `47 00`). Offen bleibt Teil 2 (CAN-Anzahl-Byte, Mehrframe) — braucht ein Roh-Log. **Am Motorrad gemessen (App-Log vom 2026-10-20, Adapter MWT_OBD2, 8 Verbindungen vom 19. bis 20.10.):** das Auslesen beim Verbinden (Modus 03) scheiterte **jedes Mal** mit `UnknownResponse` und **leerem Rohtext** — `UnknownResponse` trägt den Text, den `ElmController.buildResult` liefert (Leerzeilen und Whitespace sind schon herausgefiltert, ein Banner wie „SEARCHING...“ stünde darin), leer heißt also: der Adapter schickte nur Leerzeilen vor dem Prompt. Es ist weder ein Banner noch NO DATA. Folgen: Modus 07 wird dann nie gefragt (`readBothModes` wirft schon bei 03), Fahrten tragen nie Fehlercodes („nicht erfasst“), der Fehler-Alarm hat keine Basis vom Verbinden, A9 Teil 2 ist an diesem Motorrad nicht prüfbar. **Ursache offen:** das Steuergerät kennt Modus 03 vielleicht nicht (Motorrad-Steuergeräte tun das oft nicht), der Adapter beantwortet das dann leer statt mit NO DATA — das ist eine Vermutung, am Adapter nicht geprüft. **Befund (App-Logs des Nutzers vom 2026-10-26, Zündung an, Motor aus, Adapter MWT_OBD2):** **Adapter:** `ATDP`, `ATDPN`, `AT@1`, `ATRV` und `ATIGN` antworteten nur „OK“, `ATI` mit „ELM327 v1.0“ (und angehängtem „OK“): der Adapter quittiert Befehle, die er nicht kennt, mit „OK“ (sehr alte Firmware-Kennung oder ein Nachbau, nicht belegt). Protokoll, Adapterspannung und Zündungspegel sind damit **nicht abfragbar**. **Steuergerät:** `0100` lieferte `41 00 BE 3E B0 00` (PIDs 01, 03–07, 0B–0F, 11, 13, 14), `0105` lieferte `41 05 36` (Kühlmittel 14 °C bei kaltem Motor: Modus 01 liefert plausible Werte), `0101` = NO DATA (obwohl `0100` den PID 01 als unterstützt meldet), `0900`, `07` und `0A` = NO DATA, **`03` = leer**. Das Steuergerät antwortet über diesen Adapter also nur auf Modus 01, und dort nicht auf alles, was es meldet. Das Auslesen scheiterte bei **allen 21 Verbindungen vom 19. bis 26.10.** mit leerem Rohtext. **Folge:** Fehlercodes sind mit diesem Adapter an diesem Motorrad über die Standard-Modi nicht lesbar; Fahrten tragen weiter „nicht erfasst“; die Fehlerwache liest jede Minute weich (`null`) und stört nichts, der Schalter „Fehler unterwegs melden“ spart die Abfrage. Die Adapterspannung `ATRV` in der Diagnose bei eingefrorenen Werten (1.40.0) liefert an diesem Adapter nur „OK“.
- **Adapter-Init:** `ATS1` (Leerzeichen AN), nicht `ATS0` — alle Parser splitten an Leerzeichen.

### Sitzung und Vordergrunddienst (seit v1.24.7)

- **Seit F8 Task 5 (2026-11-18): der Dienst gehört zwei Verbrauchern, `ForegroundDemand(obd, track)`** (`ForegroundDemand.kt`): `ObdServiceController` ist jetzt **`@Singleton`** (die Bedarfe leben nur im Speicher, unter einem `Mutex`), `setObd(on)`/`setTrack(on)` schicken bei Bedarf den Start-Intent neu (erneuert Typ und Benachrichtigung) oder stoppen den Dienst, wenn beide aus sind; `start()` = `setObd(true)`, `stop()` = `setObd(false)`. Typ: `connectedDevice` bei OBD, `location` bei Aufzeichnung oder (OBD + GPS-Einstellung + Standort); Benachrichtigung OBD / TRACK / BOTH. `endSession()` beendet nur den OBD-Teil, eine laufende Aufzeichnung hält den Dienst (auch nach Wegwischen: `onTaskRemoved` beendet nur die OBD-Sitzung). Die folgenden Sätze zu Start/Stopp beschreiben den Stand davor, soweit sie nur OBD nennen.
- **Eine Stelle für den Dienst: `ObdServiceController`** (`de.adv990de.obd2`, `@Inject`, ohne Scope). `start()` fordert den Vordergrunddienst an (inkl. Dienst-Typ-Entscheidung
  `shouldIncludeLocationServiceType`), `stop()` beendet ihn, `endSession()` trennt als **Nutzer-Trennung** und stoppt den Dienst (die Trennung läuft in `NonCancellable`
  zu Ende, der Dienst wird auch bei Fehlschlag gestoppt), `endSessionInBackground()` ist dasselbe für Aufrufer ohne eigene Coroutine (im `@ApplicationScope`, wirft nie → App-Log).
  **Niemand sonst** ruft `startForegroundService`/`stopService` oder paart `disconnectByUser()` mit einem Dienst-Stopp — vorher standen Start zweimal (Koordinator,
  `SettingsViewModel`) und Stopp dreimal nebeneinander. Neue Stellen nehmen den Controller.
- **Ein abgelehnter Dienst-Start ist kein Verbindungsfehler (B4).** `catchingForegroundStart { … }` fängt genau `IllegalStateException` (ab API 31 die Oberklasse von
  `ForegroundServiceStartNotAllowedException`, ohne die API-31-Klasse zu referenzieren) und `SecurityException` (dem Typ fehlt eine Berechtigung) — alles andere läuft durch, das
  wäre ein Programmfehler.
  Jetzt steht die Verbindung, das App-Log sagt „Foreground service could not be started: …“, die App läuft weiter (nur ohne Schutz vor dem Beenden im Hintergrund). Dasselbe
  Fangnetz sitzt um `startForeground()` **im** Dienst (`onStartCommand`): eine `SecurityException` dort beendete vorher den Prozess; jetzt → `onServiceStartFailed`, `stopSelf()`.
- **Vertrag: die Sitzung (Verbindung + Dienst + Benachrichtigung) lebt genau so lange, wie etwas die Messwerte verbraucht (B1).** Polling und Aufzeichnung leben im
  `viewModelScope` des Dashboards; der Dienst hält nur den Prozess am Leben und besitzt keine Arbeit. Endet die Activity wirklich — `MainActivity.onDestroy` mit
  `shouldEndSessionOnDestroy(isChangingConfigurations)` (= `!isChangingConfigurations`, exakt die Bedingung, unter der `ComponentActivity` den `ViewModelStore` leert: Wegwischen,
  „Aktivitäten nicht behalten“, Zurück am Root auf API ≤ 30) — oder wird die Aufgabe weggewischt (`ObdForegroundService.onTaskRemoved`), beendet das die Sitzung, statt
  eine Verbindung und die Benachrichtigung „Fahrzeugdaten werden aufgezeichnet“ stehen zu lassen, obwohl nichts mehr aufzeichnet. Beides ist idempotent (doppeltes Trennen/Stoppen
  schadet nicht). **Zurück am Root ab API 31 beendet NICHT:** die Aufgabe geht in den Hintergrund, die Activity lebt, der Dienst trägt den Prozess — Aufzeichnung läuft weiter (gewollt).
  Das Antippen der Benachrichtigung öffnet die App (`openAppIntent`: `NEW_TASK | CLEAR_TOP | SINGLE_TOP` → die laufende `MainActivity` kommt nach vorn, keine zweite Instanz mit leerem ViewModel).
  **Bewusst nicht gebaut:** Polling/Aufzeichnung in den Dienst zu verlegen, damit sie das Wegwischen überleben — das wäre ein großer Umbau und eine Produktentscheidung („Wegwischen heißt fertig“ ist die jetzige). **Endgültig entschieden am 2026-10-16 und aus dem Backlog genommen** (Protokoll Punkt 45; Nutzer: bisher keine Fahrtdaten durch Wegwischen verloren). Erst ein tatsächlich verlorener Fahrtverlauf wäre ein Grund, es neu aufzugreifen.
- **Der Dienst-Typ folgt der Einstellung auch bei stehender Verbindung (seit v1.25.0).** Der Typ (`connectedDevice`, mit GPS-Geschwindigkeit und erteiltem Standort zusätzlich `location`) wurde nur beim Start gewählt; schaltete der Nutzer GPS-Geschwindigkeit ein oder erteilte den Standort, während
  die Verbindung stand, behielt der Dienst den alten Typ bis zur nächsten Verbindung. `ObdServiceController.refreshServiceType()` ruft `start()` erneut, wenn `shouldRefreshServiceType(laufender Typ, gewünschter Typ, Modus)` es verlangt: nur ein **laufender** Dienst (`ObdForegroundService.runningIncludesLocation != null` — gesetzt nach
  angenommenem `startForeground()`, geleert in `onDestroy`), nur ab API 34 (davor gilt der Manifest-Typ), nie von selbst für einen nicht laufenden. Auslöser: die Einstellung (`keepServiceTypeCurrent`, aus `Obd2Application`, nur bei geändertem Wert) und `MainActivity.onResume` (die Berechtigung hat keinen Flow und ändert sich ausserhalb der App).
  **Eine abgelehnte Aufwertung beendet einen laufenden Dienst nicht** (er läuft mit dem alten Typ weiter, WARN im App-Log); nur eine abgelehnte erste Anforderung ruft `stopSelf()`.

### Bluetooth: nur klassisch, nur gekoppelt (seit v1.24.9)

- **BLE gibt es nicht.** Die Geräteliste (`BluetoothDeviceScanner.bondedDevices`) bot nie BLE-Adapter an: `scanBle()` hatte keinen Aufrufer, `BleConnection` (286 Zeilen), der BLE-Zweig der `ConnectionFactory` und `BtType.BLE` waren toter Code
  (~370 Zeilen) und wurden entfernt. `BtType` = `CLASSIC | SIMULATOR`. Ein früher gespeichertes Gerät mit dem Typ „BLE“ wird von `AppPreferences.lastDevice` als unbekannt gelesen (kein Auto-Connect).
- **Berechtigungen sind das, was Verbinden braucht:** ab API 31 nur `BLUETOOTH_CONNECT`, bis API 30 nur `BLUETOOTH` (`requiredPermissions` in `ui/permission/Permissions.kt`; die Datei hieß bis zur Demo-Arbeit `PermissionGate.kt`, das globale Tor gibt es nicht mehr, s. „Demo-Modus und Einführung“). `BLUETOOTH_SCAN`, `BLUETOOTH_ADMIN` und der Pflicht-Standort bis API 30
  gehörten nur zum BLE-Scan — wer auf Android ≤ 11 Standort ablehnte, war grundlos ausgesperrt. `BluetoothScopeSourceTest` hält BLE-Code, diese Berechtigungen im Manifest und das README-Versprechen draußen.

### Zeitlimit-Richtlinie und Altbytes (seit v1.25.0, PRO-13)

- **Ein Zeitlimit lässt den Datenstrom in unbekanntem Zustand:** die Antwort kann später eintreffen und würde beim nächsten Befehl für dessen Antwort gehalten (der ELM327 kennt keine Antwort-Kennung), jede weitere wäre um eins verschoben. Die Richtlinie je Lesepfad steht **einmal**, als KDoc an
  `ObdRepository`: Live-Abfrage überspringt den PID (Watchdog), **Fehlercodes und Freeze-Frame** brechen beim ersten Zeitlimit ab, **trennen** und reichen es weiter, die **FIN** trennt bewusst nicht (die Pipeline fragt sie bei jedem Verbinden — ein Motorrad, das auf Modus 09 schweigt, geriete in
  eine Schleife aus Verbinden, Zeitlimit, Trennen). Ein neuer Lesepfad entscheidet sich für eine der fünf Formen und schreibt sie in diese KDoc. **Die fünfte Form (Verbindungsbericht, s. dort): überspringen, nie trennen** (`ConnectionReportReads`): jedes Zeitlimit ist eine Zeile des Berichts, nur ein verlorener Link trennt.
  **Die vierte Form (seit 1.36.0, Alarme): Fehlercodes unterwegs — überspringen, nie trennen** (`DiagnosticReads.readDtcsOrSkip`, `ObdRepository.readDtcsOrSkip`, die Fehlerwache der `ReadingsPipeline` jede Minute): dieselben Befehle wie `readDtcs` (Modus 03, dann 07 mit der NO-DATA-Toleranz), aber ein Zeitlimit — auch NO DATA, Busfehler und Unverständliches bei Modus 03 — ergibt `null` („keine Aussage“, **nie** „keine Codes“, das wäre eine leere Liste) und trennt **nicht**: das Nachlesen ist nur eine Zusatzauskunft und darf die laufende Fahrt nicht kosten; die verspätete Antwort verwirft der nächste Befehl als Altbyte (`ElmController.discardStaleInput`), **sofern sie bis dahin eingetroffen ist** — trifft sie erst nach dem Absenden ein, kann die Antwort des nächsten PID verschoben sein (ein übersprungener PID, den der Watchdog zählt; Protokollgrenze), die Befehle sind durch den Mutex des Controllers einzeln serialisiert, ein Auslesen verschränkt sich höchstens zwischen zwei PID-Befehlen. Nur eine **verlorene Verbindung** (`ConnectionLost`) trennt wie überall (`onLinkBroken`, PRO-11) und wird weitergereicht — die Fehlerwache löst dann denselben Reconnect-Weg aus wie das Auslesen beim Verbinden (`connectionLostSignal.tryEmit`, nicht nach einem Nutzer-Trennen).
- **`ElmController.sendCommand` verwirft vor jedem Befehl Altbytes** (`discardStaleInput`): den Rest des eigenen Lesepuffers hinter dem letzten Prompt und alles, was `available()` meldet — der ELM327 antwortet nur auf Befehle, was schon da ist, gehört zu einem früheren. Ein Fehler beim Fragen nach `available()` wird dort
  nicht gemeldet (der folgende Schreibzugriff tut es als `ConnectionLost`). **Grenze:** Bytes, die erst NACH dem Absenden eintreffen, erwischt das nicht (Protokollgrenze); dort fängt die Auswertung das Echo des PID-Bytes ab.
- **Ende des Datenstroms vor dem Prompt ist ein Verbindungsverlust (seit v1.27.0, targetSdk 37):** `ElmController.readResponse` wirft `ConnectionLost`, sobald `read()` -1 liefert — **auch wenn schon ein Teil der Antwort da war**. Ab Android 17 und `targetSdk` 37 liefert `read()` auf einem RFCOMM-Socket beim Abriss der Verbindung -1 statt einer
  `IOException` (BluetoothSocket-Änderung für Ziel 37). Eine Antwort endet mit `>`; das Ende des Datenstroms davor ist nie eine Antwort.
