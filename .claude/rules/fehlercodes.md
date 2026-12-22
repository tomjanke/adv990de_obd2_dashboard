---
paths:
  - "app/src/**/Dtc*"
  - "app/src/**/ui/dtc/**"
  - "app/src/**/data/DtcHistory*"
---

# Regeln: Fehlercodes und Fehlerhistorie

### Fehlerhistorie: Randfälle (seit v1.24.9)

- **Eine Live-Liste gehört zu EINER Verbindung:** `DtcViewModel` setzt `liveCodes` zurück, sobald `isConnected` falsch wird.
- **Überlappende Auslesevorgänge:** ein Generationszähler (wie `FreezeFrameViewModel`) — nur das jüngste Lesen schreibt Liste, Zustand und Fehler; ein spätes altes Ergebnis überschreibt nichts. Ein überholtes Lesen wird **trotzdem aufgezeichnet** (es war eine echte Beobachtung).
- **Bewusst so gelassen:** (1) Geht die Geräteuhr zurück, bewegt sich `lastSeen` nicht mehr (Schutz `lastSeen < now`, der auch das Flag vor unsortierten Schreibzugriffen schützt; Alternativen würden diesen Schutz aufgeben). (2) Obergrenze 200 Codes: ein Adapter mit Phantomcodes verdrängt die ältesten.
  (3) Ein Code, der im Undo-Fenster erneut gelesen wird, wird beim Commit mitgelöscht (s. „Lokale Fehlerhistorie“).

### Fehlercode-Texte (seit v1.25.1, Entscheidung 2026-10-12)

- **Die Beschreibung eines Fehlercodes ist eine String-Ressource**, kein Text im Code: `dtcDescriptionRes(code)` (`obd/DtcDescriptions.kt`, rein) liefert `R.string.dtc_pXXXX` für die 37 bekannten SAE-J2012-Codes, sonst `R.string.dtc_unknown`. `DtcEntry` und `DtcHistoryEntry` tragen **nur den Code**; die Oberfläche löst
  den Text bei der Anzeige auf (`stringResource(dtcDescriptionRes(code))`). Das App-Log nennt die Codes, nicht die Texte.
- **Die deutschen Texte sind eine eigene Übersetzung** der SAE-Namen, kein amtlicher Wortlaut; der Code steht immer daneben. Ein neuer Code: Eintrag in der `when`-Liste **und** je ein String in `values/`, `values-de/` und `values-es/` — `DtcDescriptionTest` hält Liste, Ressourcen und beide Sprachen zusammen (gleiche Namen, deutscher Text nicht leer und nicht der englische).
- **Bewusst nicht gebaut:** mehr als diese Auswahl an Codes (es gibt tausende; alles andere zeigt „Unbekannter Fehlercode“ plus den Code).

### Lokale Fehlerhistorie (seit 2026-10-04, v1.23.0)

Die App merkt sich, welche Fehlercodes (DTCs) das Fahrzeug gemeldet hat — auch nachdem es sie nicht mehr meldet und offline.
**Rein lokal; das Fahrzeug bleibt rein lesend:** Quelle sind die bestehenden Modus-03/07-Lesezugriffe, „Historie löschen“ löscht nur die
lokale Aufzeichnung, nie den Fehlerspeicher des Fahrzeugs (kein Modus 04).
- **Datenmodell:** Room-Tabelle `dtc_history` (eingeführt mit Datenbank **v3**; seit v1.25.0 **v4**, s. „Herkunft eines Messwerts“; seit 1.33.0 **v5**, s. „Fehlercodes je Fahrt“), eine Zeile je Code: `code` (PK), `firstSeen` (nie überschrieben), `lastSeen`
  (nur vorwärts), `lastWasPending`. Die Beschreibung wird zur Anzeige per `dtcDescriptionRes(code)` (öffentlich, rein, eine String-Ressource)
  aufgelöst, nicht gespeichert — `DtcEntry` und `DtcHistoryEntry` tragen nur den Code. `MIGRATION_2_3` ist von Hand geschrieben, `app/schemas/…/3.json` liegt im Repo,
  Es ist **kein destruktiver Fallback**
  konfiguriert: ein falsches SQL würde jeden Update-Nutzer beim ersten Öffnen crashen. Ein Rückweg auf ältere APKs ist voraussichtlich nur mit
  gelöschten App-Daten möglich (kein Downgrade-Pfad, nicht ausprobiert).
- **Kein UPSERT:** SQLite auf API 26 ist 3.18, `ON CONFLICT DO UPDATE` gibt es erst ab 3.24 → `DtcHistoryDao.recordSeen` = `INSERT OR IGNORE` +
  `UPDATE … WHERE lastSeen < :now` in einer `@Transaction` (deshalb eine abstrakte DAO-Klasse). Ein Code, der in einem Auslesen als bestätigt UND als
  ausstehend vorkommt, zählt als bestätigt.
- **Aufzeichnung ist „best effort“:** `DtcHistoryRepository.record()` fängt Datenbankfehler (App-Log-WARN) und wirft sie nie (nur
  `CancellationException`); Obergrenze 200 Codes (das älteste `lastSeen` fliegt raus — schützt vor Phantomcodes eines defekten Adapters). Zwei
  Stellen, beide nur nach erfolgreichem Lesen: `ReadingsPipeline.runSession` (passiv bei jedem Verbinden, zusätzlich per try/catch abgesichert, weil
  eine Ausnahme dort die ganze Sitzung kosten würde) und `DtcViewModel.refresh()` (Seite öffnen, Pull-to-Refresh). Bewusst **nicht** in
  `ObdRepository.readDtcs()`: Persistenz gehört nicht in die Protokollschicht.
- **DTC-Seite:** Umschalter „Aktuell | Historie“ (Segmente ≥ 56 dp; seit 1.54.0 zwei der vier Bereiche „Aktuell · Historie · Logbuch · Info“ im Reiter „Fahrzeug“, s. „Menüpunkt „Fahrzeug““; 1.33.0 bis 1.53.x lagen sie im Reiter „Fahrten“). „Aktuell“ = Live-Liste; **ohne Verbindung wird nichts gelesen** und die Seite sagt
  „Nicht verbunden“ — `readDtcs()` liefert dann `emptyList()`, was als „Keine Fehlercodes vorhanden“ ein falscher Entwarnungs-Hinweis wäre. „Historie“ =
  Code · Beschreibung · „Erstmals … · Zuletzt …“; Badge „Aktiv“ nur, wenn der Code im letzten erfolgreichen Auslesen stand UND die Verbindung steht
  (nach Abbruch oder fehlgeschlagenem Lesen nie), „Ausstehend“, wenn er zuletzt nur als pending gesehen wurde. Löschen nach dem Lösch-Vertrag
  (`UndoableDeletion<String>`, Schlüssel = Code): Papierkorb oder Swipe je Zeile ohne Dialog; „Historie löschen“ (Top-Bar, nur in der Historie-Ansicht)
  mit Dialog. Ein Code, der im Undo-Fenster erneut gelesen wird, wird beim Commit mitgelöscht und kommt beim nächsten Auslesen zurück — gewollt.
- **Nicht in v1:** Zähler/Episoden, Fahrzeugtrennung (VIN), Export. **Die Verknüpfung mit Fahrten gibt es seit 1.33.0** (nächster Abschnitt) — als eigene Angabe je Fahrt, nicht über diese Tabelle.
