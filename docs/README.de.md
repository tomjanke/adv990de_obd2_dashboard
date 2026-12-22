# OBD Dashboard

Ausführliche Fassung auf Deutsch · [English version](README.en.md) · [Kurzfassung / Short version](../README.md)

**OBD Dashboard** ist eine Android-App, die **Fahrt- und OBD-Daten** live als Dashboard zeigt. Ich habe sie in erster Linie für meine **KTM 990 Adventure** geschrieben (daher der Repository-Name `adv990de_obd2_dashboard`). Die OBD-Daten kommen über einen OBD2-Adapter (ELM327 über klassisches Bluetooth), die Fahrtdaten (Geschwindigkeit, Höhe, Steigung, Peilung) vom GPS und Drucksensor des Handys. Sie liest Live-Sensordaten, zeigt Fehlercodes (DTCs), speichert Fahrt-Sessions lokal und visualisiert konfigurierbare Dashboards in Jetpack Compose.

> Aktuelle Version: **1.61.0** (versionCode 201) · minSdk **26** (Android 8.0) · targetSdk **37** (Android 17) · compileSdk **37.1**

---

## Auf einen Blick

- **Was:** Live-Dashboard für Fahrt- und OBD-Daten, entwickelt für meine **KTM 990 Adventure**: Drehzahl, Geschwindigkeit, Temperaturen und Spannung als Kacheln, Fehlercodes lesen, Fahrten und ein Wartungslogbuch lokal speichern, virtuelle Gang- und Tankanzeige.
- **Rein lesend:** Die App liest nur (OBD2-Modi 01, 02, 03, 07, 09) und schreibt nie ins Fahrzeug — kein Löschen von Fehlern, keine Codierung.
- **Hardware:** Android 8.0 oder neuer und ein ELM327-kompatibler Adapter mit **klassischem Bluetooth (SPP)**. Adapter, die nur BLE sprechen, funktionieren nicht. Kein Adapter zur Hand? Die **Demo** (simulierte Werte), das Logbuch, die Tracks und die GPS-Kacheln funktionieren auch ohne.
- **Stand:** Ein-Personen-Projekt. Entwickelt und im Betrieb erprobt an **einer KTM 990 Adventure** mit **einem** Adapter (MWT_OBD2); andere Fahrzeuge und Adapter sind nicht getestet. Die Geräte-Tests laufen auf einem Pixel 8 Pro (Android 17); ältere Android-Versionen sind nicht am Gerät geprüft.
- **Mit KI-Hilfe entstanden:** Der Großteil des Codes, der Tests und der Dokumentation wurde mit Claude (Anthropic) in Claude Code geschrieben (die Commit-Zeilen „Co-Authored-By“ zeigen es ebenfalls). Die Anforderungen, die Entscheidungen und die Erprobung am Motorrad stammen von mir. Automatische Tests und die Prüfungen der KI ersetzen keine unabhängige Durchsicht des Codes.
- **Nicht während der Fahrt bedienen.** Einstellungen, Logbuch und Verlauf sind für den Stillstand gedacht; das Dashboard ist zum Ablesen gebaut, nicht zum Bedienen.
- **Die Anzeigen sind keine Messgeräte:** Gang, Tankanzeige und Reichweite, die „Öltemperatur“-Leiste und die Wartungsfälligkeit sind Schätzungen, aus anderen Werten errechnet (Drehzahl, GPS-Strecke, Kühlmittel, Logbuch). Es gelten der Tacho, die Reservelampe und die Wartungsvorgaben des Herstellers.
- **Keine Gewähr:** Lizenz Apache 2.0 (s. „Lizenz“), Nutzung auf eigene Verantwortung. Die App steht in keiner Verbindung zu ELM Electronics, KTM oder einem anderen Fahrzeughersteller; „ELM327“ nennt hier nur die Art des Adapters.
- **Datenschutz:** Fahrten, Tracks (Positionen), Logbuch und Einstellungen bleiben auf dem Gerät, bis du sie selbst exportierst oder teilst. Das Netz nutzt die App nur für die optionale Außentemperatur (gerundeter Standort an Open-Meteo) und für die **Karten der Tracks** (die Nummern der Kacheln, die ein Track berührt, an Protomaps; erst nachdem du es einschaltest, Standard aus); beides s. „Berechtigungen“; die App sendet keine automatischen Absturzberichte (ein Absturz wird als Textbericht auf dem Gerät gespeichert, den du selbst lesen und teilen kannst; Sentry gibt es nur in einem Build mit Schlüssel).

## Herunterladen

Die fertige APK gibt es als **GitHub-Release**: [neueste Version](https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest). Die Dateien heißen bei jeder Version gleich, deshalb bleiben diese beiden Links stabil und zeigen immer auf die neueste:

```text
https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest/download/OBD-Dashboard.apk
https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest/download/OBD-Dashboard.apk.sha256
```

- **Installieren:** `OBD-Dashboard.apk` auf dem Telefon öffnen; Android fragt einmal, ob die Installation aus dieser Quelle erlaubt sein soll. Die App aktualisiert sich nicht selbst: für ein Update das neuere Release laden und darüber installieren (das geht, solange der Signaturschlüssel derselbe bleibt). Die Voraussetzungen stehen unter „Auf einen Blick“.
- **Download prüfen** (beide Dateien im selben Ordner):

```bash
shasum -a 256 -c OBD-Dashboard.apk.sha256
```

- **Signatur:** Die APK ist mit einem Schlüssel signiert, dessen Zertifikat nur `CN=adv990de` trägt. Der SHA-256-Fingerabdruck des Zertifikats ist `3af5a6af749022a94dd56820fa25cd31eed44e19636177e1a82a4f907dd080fe`; derselbe Wert steht in `scripts/release-cert.sha256`. Prüfen lässt er sich mit `apksigner verify --print-certs OBD-Dashboard.apk` (Build-Tools des Android SDK).
- **Erprobt** ist die App nur auf einem Pixel 8 Pro (Android 17). Was sich mit jeder Version ändert, steht in den [Release Notes](../RELEASE_NOTES.md).

## Screenshots

Aufgenommen mit der Debug-App auf einem Pixel 8 Pro im Querformat (Cockpit-Schema Orange). **Die Werte kommen vom eingebauten ECU-Simulator „OBD Sim“ und aus erfundenen Logbuch-Einträgen — nicht von einem Fahrzeug.** Der Gang zeigt „–“, weil der Simulator kein GPS hat; die Bilder von Track, Nachfahren und Roadbook stammen aus einer gestellten Fahrt über einen erfundenen Track.

![Live-Dashboard: Drehzahl als Zahl und Balken, simulierte Öltemperatur-Leiste, vier Kacheln mit Verlauf, Lade-/Entlade-Balken der Bordspannung, Tankanzeige mit Reichweite](images/de/dashboard.png)

![Details einer aufgezeichneten Fahrt: der Fehlercode zu Beginn der Fahrt und Minimum und Maximum von Kühlmitteltemperatur und Bordspannung](images/de/drives.png)

![Logbuch: Übersicht der Wartung mit dem Abstand seit dem letzten Eintrag und, bei festgelegtem Intervall, den Kilometern bis zur Fälligkeit](images/de/logbook.png)

![Auswertung des Verbrauchs aus dem Logbuch: ein Balken je Tankintervall und der Durchschnitt](images/de/fuel-consumption.png)

![Ein Track mit Kartenhintergrund (erfundener Track, Kartendaten © OpenStreetMap-Mitwirkende): Strecke, Dauer, Anstieg, Abstieg, Punkte, Zoom- und Verschiebeknöpfe](images/de/tracks.png)

![Nachfahren eines Tracks: eigene Position auf der Karte, Abstand zum Track, Zurückgelegtes und Rest, Richtungswahl Vorwärts oder Rückwärts, oben die Anzeige der nächsten Richtungsänderung](images/de/follow.png)

![Dashboard beim Nachfahren: das Roadbook mit Pfeil, Entfernung und Fortschrittsbalken zur nächsten Richtungsänderung und einer kleinen Karte darüber](images/de/hud.png)

---

## Funktionen

**Dashboard**
- **Live-Kacheln:** vier frei wählbare Kacheln (Drehzahl, Geschwindigkeit, Kühlmitteltemperatur, Motorlast, Kraftstoffstand, Bordspannung u. a.) mit großen Zahlen und Trendlinie. Die App fragt das Steuergerät, welche Werte es unterstützt, und bietet nur diese an; ein langer Druck auf eine Kachel ändert sie.
- **Drehzahlbalken:** 50 Segmente mit Schaltblitz, der ab einer einstellbaren Grenze blinkt (wahlweise nach der Motortemperatur skaliert), die Drehzahl als Ziffern im Balken und der **eingelegte Gang**, aus Drehzahl und Geschwindigkeit errechnet (Radumfang und Übersetzungen gibt man einmal ein; „N“ bei stehendem Fahrzeug und laufendem Motor).
- **Ölstreifen:** ein simulierter Öltemperatur-Streifen, rot bei kaltem Motor, gelb beim Warmlaufen, grün nach zehn Minuten über der Schwelle.
- **Tankanzeige:** eine virtuelle Anzeige im Kopf. Sie zählt die GPS-Strecke seit der letzten Tankung gegen deine Reichweite (von Hand eingegeben oder aus dem Logbuch gelernt, sobald der Tankinhalt hinterlegt ist) und zeigt zehn Segmente, die Restkilometer und eine Reserve-Marke. Ein langer Druck setzt sie zurück. Sie ist **keine** Kraftstoffmessung.
- **Spannungs-Kachel mit Ladebalken:** ein senkrechter Balken zeigt, ob die Batterie lädt, kaum lädt oder entladen wird.
- **Gelände-Kachel:** Höhe, Steigung und Peilung aus Barometer und GPS des Telefons; sie funktioniert auch ohne Adapter.
- **Wie gut sind die Schätzungen?** Die aus dem Logbuch gelernte Reichweite der Tankanzeige ist auf etwa ±20 % genau (ein Motorrad, letzte drei Tankintervalle); die Reserve (eine Einstellung) zeigt eine rote Marke und färbt die Zahl rot. In der Gelände-Kachel steht die Höhe auf „–“, bis das Barometer mit der GPS-Höhe kalibriert ist, die Steigung braucht mindestens 100 m Fahrstrecke und wird unter 10 km/h nicht angezeigt, und die Peilung folgt dem GPS-Kurs ab 8 km/h und wird 30 Sekunden gehalten. Verstehe das alles als Anhaltspunkt; Tacho, Reservelampe und der Wartungsplan des Herstellers gehen vor.
- **Geschwindigkeit per GPS** als Ersatz, wenn das Fahrzeug keine Geschwindigkeit meldet (bei Motorrädern der Normalfall); sie läuft auch bei ausgeschaltetem Bildschirm weiter.
- **Alarme** bei niedriger Spannung, heißem Kühlmittel und einem neuen Fehlercode, als Band über den Kacheln und als Systembenachrichtigung; die Schwellen sind wählbar, alle drei Alarme sind standardmäßig an. Spannungshinweis unter 12,3, 12,5 oder 12,8 V (Standard 12,5) und Warnung unter 11,8, 12,0 oder 12,2 V (Standard 12,2), nur bei laufendem Motor beurteilt; Kühlmittelhinweis ab 92, 95 oder 98 °C (Standard 95) und Warnung ab 100, 105 oder 110 °C (Standard 100). Ein neuer Fehlercode zählt erst nach zwei aufeinanderfolgenden Auslesungen, und das Band lässt sich mit einem Tipp quittieren.
- **Ehrlich bei fehlenden Daten:** kommen keine aktuellen Werte oder sind sie eingefroren, sagt das ein gelbes Band, statt alte Zahlen zu zeigen; eingefrorene Werte lösen einmal ein Neuverbinden aus.
- **Während der Fahrt** kann das Hauptmenü einer Statuszeile mit Datum, Uhrzeit und Außentemperatur weichen (wahlweise).
- **Aussehen:** drei dunkle Cockpit-Farbschemata (Blau, Amber, Grün) und ein Standard-Schema in Hell, Dunkel oder wie das System; Ziffern in IBM Plex Mono. Der Bildschirm wird in der Dämmerung und nachts per Lichtsensor gedimmt (abschaltbar).

**Fahrzeug** (nur lesend: die App löscht oder schreibt nie etwas ins Fahrzeug)
- **Fehlercodes** (DTCs) mit Beschreibung in drei Sprachen, eine lokale Historie früher gesehener Codes, **Freeze-Frame**-Daten und **Fahrzeuginfo** (FIN u. a.), alles im Reiter „Fahrzeug“. Die Seite sagt „Keine Fehlercodes“ nur, wenn das Steuergerät positiv geantwortet hat; fehlt die Antwort oder meldet der Adapter einen Busfehler, steht das so da, mit „Erneut versuchen“. Das Löschen der Historie löscht nur die eigene Kopie der App; der Fehlerspeicher des Fahrzeugs wird nie angefasst.
- **Verbindungsbericht** *(seit 1.59.0)*: ein Tipp in Fahrzeug → Info listet als Text auf, was dein Adapter und dein Fahrzeug antworten; du liest ihn und kopierst oder teilst ihn dann. Er sendet nur lesende Befehle, lässt den Wert der FIN und die Fehlercodes weg und fällt kein Urteil; siehe [`docs/compatibility.md`](compatibility.md).
- **Vorschau-Modus:** ohne Adapter oder Verbindung zeigt das Dashboard eine deutlich gekennzeichnete Vorschau (mit Grund und Verbindungsversuch) statt erfundener Werte. Ist „Geschwindigkeit per GPS“ eingeschaltet, zeigen die Geschwindigkeits- und die Gelände-Kachel auch dann echte Werte vom Handy; die übrigen Kacheln sagen „Mit Adapter verbinden“.
- **Demo:** „Demo ansehen“ (auf dem Willkommensbildschirm, oder die Zeile „Demo (simulierte Werte)“ unter Einstellungen → Verbindung, in jedem Build) zeigt das Dashboard mit **simulierten Werten** und einem gelben Band „Demo · simulierte Werte“ mit einem Knopf zum Beenden. Die Werte stammen vom eingebauten ECU-Simulator, **nicht von einem Fahrzeug**. Die Demo speichert nichts: keine Fahrt, keine Fehlerhistorie, keine Zähler, keine Benachrichtigung, keinen Vordergrunddienst. Seiten, die vom Fahrzeug lesen würden (Fehlercodes, Fahrzeug-Info, Freeze Frame, Verbindungsbericht), sagen „In der Demo nicht verfügbar“. Sie startet nur, solange nichts verbunden ist, verbindet nie von selbst neu und wird nie gemerkt.
- **Logbuch** und **Wartung** — siehe unten.

**Logbuch**
- Erfasse **Tanken, Öl und Kühlflüssigkeit nachfüllen, Kettenpflege, Service, Reifenwechsel und Kettenkit-Wechsel** mit Datum und Kilometerstand (von Hand eingegeben); Tankungen nehmen zusätzlich Liter, einen optionalen Preis und „voll getankt“ auf. Einträge lassen sich filtern, bearbeiten und mit Rückgängig löschen.
- Der **Verbrauch** wird aus Voll-zu-Voll-Tankungen berechnet: Durchschnitt, bester und schlechtester Wert und ein Balkendiagramm, wahlweise nur für die letzten 6 Monate, 1 Jahr oder 2 Jahre. Öl und Kühlflüssigkeit bekommen ihren Verbrauch je 1000 km.
- **Wartung:** je Art siehst du die Kilometer seit dem letzten Eintrag und den mittleren Abstand. Legst du ein Intervall fest (in Kilometern, in Monaten oder beides), zeigt das Logbuch, wann die nächste Wartung fällig ist — gelb bei „bald“, rot bei überfällig. Der aktuelle Kilometerstand wird aus dem höchsten Logbuch-Eintrag plus den per GPS gezählten Kilometern geschätzt und als „ca.“ gekennzeichnet. Es gibt keine vorbelegten Intervalle.
- **Erinnerung:** wahlweise sendet die App eine Systembenachrichtigung, wenn eine Wartung bald fällig oder überfällig wird (standardmäßig aus; sie braucht die Berechtigung für Benachrichtigungen; eine tägliche Prüfung läuft im Hintergrund und nutzt nur Daten auf dem Telefon).
- Eine neue volle Tankung kann die Tankanzeige auf voll setzen, eine Teiltankung sie anheben.
- Export und Import als CSV; das Logbuch ist auch Teil der Sicherungsdatei.

**Fahrten und Tracks**
- **Fahrten:** jede Fahrt wird lokal aufgezeichnet (Werte, Geschwindigkeit, Gang, Farbe des Ölstreifens); die Liste markiert Fahrten mit Fehlercodes, die Details zeigen die Codes zu Beginn und Minimum und Maximum von Kühlmitteltemperatur und Spannung. Export und Import als CSV (eine Fahrt oder alle). Fahrten, die älter als 90 Tage sind, werden automatisch gelöscht.
- **Fahrten verwalten:** eine Fahrt mit dem Papierkorb oder per Wischen löschen (zehn Sekunden Rückgängig) oder alle abgeschlossenen Fahrten auf einmal; die laufende Aufzeichnung ist geschützt. Das Teilen-Symbol einer Fahrt und das Export-Symbol der Kopfleiste schreiben eine Fahrt oder alle Fahrten als CSV (teilen oder speichern); das Upload-Symbol liest so eine Datei wieder ein, vorher mit Vorschau: jede Zeile wird geprüft und abgelehnte Zeilen werden genannt, Fahrten, die sich mit vorhandenen überschneiden, werden übersprungen, und es wird nichts geschrieben, wenn nicht alles hineingeht. Die Exportseite warnt, wenn die Fahrten sich der Zeilenzahl nähern, die der Import annimmt (bis zu 4 Millionen, auf Telefonen mit wenig Speicher weniger).
- **Tracks:** eine Route aufzeichnen (geht ohne Adapter und läuft bei ausgeschaltetem Bildschirm weiter) und als Linie ansehen, als GPX-Datei speichern, GPX-Dateien importieren (Wegpunkte erscheinen als Punkte) und einzelne Tracks exportieren. Schaltest du in den Einstellungen „Karten der Tracks laden“ ein (standardmäßig aus), lädt die App die Karte jedes Tracks im WLAN und zeichnet sie hinter die Linie (Kartendaten von Protomaps, auf Basis von OpenStreetMap).
- **Track-Details:** ein Track zeigt Strecke, Dauer, Aufstieg, Abstieg, Zahl der Punkte und Startzeit, mit Knöpfen zum Zoomen und Verschieben. Die Karte eines Tracks ist ein kleiner Ausschnitt der Weltkarte im eigenen Speicher der App und funktioniert danach offline; ein Knopf lädt oder aktualisiert sie von Hand (nach einer Rückfrage), und der automatische Download lässt sich jederzeit abschalten. Eine unfertige Aufzeichnung wird beim nächsten Start wiederhergestellt.
- **Track nachfahren:** Deine Position, der Abstand zum Track und der Fortschritt werden angezeigt, vorwärts oder rückwärts, und die Statuszeile sagt, ob du auf dem Track, abseits davon oder am Ziel sind. Im Dashboard kann ein kleines **Roadbook** mit Pfeil, Entfernung und Fortschrittsbalken bis zur nächsten Abzweigung, einer kleinen Karte und dem Straßennamen aus der Karte erscheinen. Das Nachfahren läuft auch weiter, wenn die App im Hintergrund ist.
- Tracks sind der zweite Bereich des Reiters „Fahrten“; der Aufnahmeknopf sitzt im Kopf des Dashboards. Alles bleibt auf dem Telefon, bis du es teilst.

**Daten und Einstellungen**
- **Willkommensbildschirm und Koppelhilfe:** eine Neuinstallation beginnt mit einem Willkommensbildschirm mit drei Wegen („Ich habe einen Adapter“, „Demo ansehen“, „Nur Logbuch und Tracks“) und „Überspringen“; er erscheint einmal und nach einem Update von einer älteren Version nie von selbst. Wiederholen lässt er sich unter Einstellungen → Info & Wartung → Einführung. Die **Koppelhilfe** (auch unter Einstellungen → Verbindung und aus der leeren Geräteliste) erklärt in fünf Schritten, wie man einen Adapter koppelt, und was die App nicht kann (nur klassisches Bluetooth, nicht jedes Motorrad hat Standard-OBD2). Der Hinweis auf die üblichen Standard-PINs ist allgemeines Wissen, nicht am MWT_OBD2 geprüft.
- **Daten sichern und wiederherstellen:** eine Seite speichert Fahrten, Logbuch, Einstellungen, Zähler, Fehlerhistorie und Tracks in einer Datei (oder einer einzelnen CSV) und stellt sie auf einem anderen Telefon wieder her, vorher mit Vorschau. Die Vorschau zeigt, was die Datei enthält und was hinzukäme; jeder Teil wird einzeln gelesen (ein unlesbarer Teil hält die anderen nicht auf), vorhandene Fahrten und Logbuch-Einträge werden nie überschrieben, die Fehlerhistorie wird zusammengeführt, Einstellungen werden nur übernommen, wenn sie gültig sind, und die Zähler (Tankanzeige, Kilometerschätzung) werden nur wiederhergestellt, wenn sie zum Logbuch passen. Die App sichert nichts von selbst (Androids eigene Sicherung ist aus): werden die Daten der App gelöscht, bringt sie nur ein gespeichertes Paket zurück.
- **Einstellungen** in sechs Kategorien (zwei Spalten auf breitem Bildschirm, Liste und Detail auf schmalem) mit Suche; das Hauptmenü hat fünf Punkte: Live, Fahrten, Fahrzeug, Mehr, Beenden.
- **Sprachen:** Englisch, Deutsch und Spanisch, nach der Systemsprache.
- Der **Vordergrunddienst** hält die Verbindung im Hintergrund; der **ECU-Simulator** „OBD Sim“ im Debug-Build erlaubt, alles ohne Fahrzeug auszuprobieren (er zeichnet Fahrten wie ein echter Adapter auf; die Demo in jedem Build zeichnet nichts auf).
- Die **App-Logs** (30 Tage, höchstens 1000 Einträge) lassen sich ansehen und exportieren. **Absturzberichte** werden nach einem Absturz als Text auf dem Gerät gespeichert (die letzten 5, 30 Tage) und lassen sich ansehen, kopieren, teilen oder löschen; es wird nichts gesendet, solange du sie nicht teilst. Sentry gibt es nur in einem Build mit Schlüssel und lässt sich dann abschalten.

---
## Hardware-Voraussetzungen

- Android-Gerät mit **Bluetooth Classic**, ab Android 8.0 (das Manifest verlangt die Bluetooth-Hardware: `uses-feature android.hardware.bluetooth`, `required="true"`; Standort-Hardware ist optional, `required="false"`)
- **ELM327-kompatibler OBD2-Adapter mit klassischem Bluetooth (SPP)** — im Betrieb mit einem MWT_OBD2 an der KTM 990 Adventure; **BLE-only-Adapter** (z. B. Vgate iCar Pro BLE, OBDLink CX im BLE-Modus) funktionieren nicht
- Fahrzeug mit OBD2-Buchse (ab Bj. ~2001 in EU, ~1996 in US verpflichtend)
- Andere Fahrzeuge und Adapter sind **nicht getestet**. Der Verbindungsbericht hilft dir einzugrenzen, was deine antworten; Berichte anderer werden in [`docs/compatibility.md`](compatibility.md) gesammelt.

---

## Build & Run

### Voraussetzungen
- JDK **21** von JetBrains (die Daemon-JVM-Kriterien in `gradle/gradle-daemon-jvm.properties`; Android Studio bringt die JetBrains Runtime mit, auch `~/.gradle/jdks` wird gefunden). Gradle lädt **kein** JDK nach — s. „Prüfsummen“
- **Android SDK** mit der Plattform 37.1 (`compileSdk 37.1`). Android Studio legt die Datei `local.properties` mit `sdk.dir` beim Öffnen des Projekts selbst an (sie steht in der `.gitignore`); auf der Kommandozeile stattdessen die Umgebungsvariable `ANDROID_HOME` auf das SDK setzen. Fehlt die Plattform, installiert man sie mit dem SDK Manager von Android Studio.
- Android Studio Ladybug oder neuer (für Compose Preview / Layout Inspector)
- Optional: ADB im `PATH` für Command-Line-Installation

### Build
```bash
./gradlew assembleDebug
```
Das APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`. Zum Ausprobieren und Entwickeln genügt der Debug-Build; `./gradlew assembleRelease` ohne eigenen Signaturschlüssel liefert ein **nicht signiertes** APK, das sich nicht installieren lässt (s. „Release-Build“).

Die JVM-Tests brauchen kein Gerät:
```bash
./gradlew testDebugUnitTest
```
### Auf Gerät installieren
```bash
./gradlew installDebug
```
Voraussetzung: USB-Debugging aktiviert, Gerät verbunden (`adb devices`).

### Prüfsummen (Lieferkette)
Die Gradle-Distribution ist per `distributionSha256Sum` (`gradle/wrapper/gradle-wrapper.properties`) festgelegt, Abhängigkeiten und Plugins per
`gradle/verification-metadata.xml` (SHA-256, 998 Komponenten): passt ein Artefakt nicht oder fehlt es, bricht der Build ab. **Neue oder aktualisierte
Abhängigkeit → Metadaten neu schreiben** — Befehl und Fallstrick (`--refresh-dependencies`) stehen in der [`CLAUDE.md`](../CLAUDE.md). Das JDK lädt Gradle nie von selbst herunter (`org.gradle.java.installations.auto-download=false` in `gradle.properties`): für Toolchains gibt es keine Prüfsumme, und ein unbemerkt
nachgeladenes JDK wäre ein ungeprüftes Programm im Build. Fehlt es, bricht der Build mit „No matching toolchains found“ ab; dann einmal selbst installieren oder bewusst per
`./gradlew -Porg.gradle.java.installations.auto-download=true help` nachladen.

### Debug- und Release-Build parallel

Der Debug-Build trägt `applicationIdSuffix = ".debug"` und heißt im Launcher **OBD Dashboard Debug**, beide Varianten lassen sich also nebeneinander installieren, jede mit eigenen Daten. Die Launcher-Symbole unterscheiden sich (Release: Marineblau, Debug: Amber). Das virtuelle Gerät „OBD Sim“ (der ECU-Simulator) erscheint nur im Debug-Build in der Geräteliste; wer ohne Fahrzeug testen will, nimmt ihn.

---

## Release-Build

Der Release-Build wird über einen lokalen Keystore signiert. Schlüssel und Passwörter werden **nicht im Repository abgelegt**, sondern über Environment-Variablen oder `~/.gradle/gradle.properties`:

```properties
# ~/.gradle/gradle.properties (NICHT im Projekt-Ordner!)
KEYSTORE_PASSWORD=<dein-keystore-passwort>
KEY_ALIAS=<alias>
KEY_PASSWORD=<key-passwort>
SENTRY_DSN=<optional-sentry-dsn>
```

Der Keystore liegt standardmäßig als `keystore.jks` im Projekt-Root (per `.gitignore` ausgeschlossen). **Besser außerhalb des Projektbaums**
(z. B. `~/.android-keys/<name>.jks`, Ordner Modus 700, Datei Modus 600): dann `KEYSTORE_FILE=~/.android-keys/<name>.jks` in
`~/.gradle/gradle.properties` oder als Umgebungsvariable setzen (`~/` wird aufgelöst). Zeigt `KEYSTORE_FILE` ins Leere, **bricht der
Release-Build ab** (statt still ein unsigniertes APK zu bauen); ohne jede Angabe und ohne `keystore.jks` entsteht wie bisher ein unsigniertes APK.
`scripts/release.sh` verweigert den Release, wenn Keystore oder `~/.gradle/gradle.properties` für andere Benutzer lesbar sind (`chmod 600`), und
prüft, dass das APK mit dem Zertifikat aus `scripts/release-cert.sha256` signiert ist (öffentlicher SHA-256-Fingerabdruck, kein Geheimnis) — ein
falscher Schlüssel ergäbe ein Update, das sich nicht über die installierte App einspielen lässt. Wechselt der Schlüssel absichtlich (nie ohne Not:
Nutzer müssten neu installieren), den Fingerabdruck dort mit-ändern.

Release bauen:
```bash
./gradlew assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

### Release-Reihenfolge

1. `appVersionCode` und `appVersionName` in `app/build.gradle.kts` erhöhen und committen:
   ```bash
   git commit -am "release: 1.9.0 (versionCode 32)"
   ```
2. Release bauen: `./gradlew assembleRelease`
3. APK auf dem Gerät installieren und kurz gegenprüfen.
4. Den Release-Commit taggen und beides pushen:
   ```bash
   git tag -a v1.9.0 -m "Release 1.9.0 (versionCode 32)"
   git push origin main v1.9.0
   ```
5. Änderungen in `RELEASE_NOTES.md` festhalten.

**Tag-Konvention:** annotierte Tags im Format `vMAJOR.MINOR.PATCH`, gesetzt auf den Release-Commit (also den Commit, aus dem das ausgelieferte APK gebaut wurde). Die Tags für 1.0 bis 1.7.0 wurden am 21.09.2026 nachträglich aus der Historie rekonstruiert; `v1.0` sitzt mangels eigenem Bump-Commit auf dem letzten Commit vor dem 1.0.1-Bump.

---

## Tests

```bash
# JVM Unit Tests (5245 Tests, < 30 Sekunden)
./gradlew :app:testDebugUnitTest

# Instrumented Tests (benötigen Gerät/Emulator)
./gradlew :app:connectedDebugAndroidTest
```

| Test-Layer | Frameworks | Anzahl |
|---|---|---|
| JVM Unit Tests | JUnit 4 + MockK + kotlinx-coroutines-test | 5245 |
| Compose UI Tests | androidx.compose.ui.test + Espresso 3.7.0 + Hilt (`HiltTestRunner`) | 1599 *(gemessen am 2026-12-22 bei HEAD 90ab871b im Hochformat und bei 81759319 im Querformat, je 2 übersprungen)* |
| Room Integration Tests | Room in-memory + `androidx.test.ext.junit` + `MigrationTestHelper` | 84 (AppLogDao, SensorReadingDao, SessionDao, DtcHistoryDao, VehicleLogDao, AppDatabase-Migration 1→2→3→4→5→6, Datenbank-Bootstrap mit Foreign Keys, SessionRepository, Fahrten-Import) |
| End-to-End über den ECU-Simulator | echtes `ObdRepository` + `SimulatorObdConnection` | 7 (Session, Discovery, Messwert-Strom, Dashboard) |
| Service Tests | `HiltAndroidRule` + `GrantPermissionRule` | 10 (ObdForegroundService, Benachrichtigungskanal, Sitzungsende, gemerkter Dienst-Typ) |
| Test-Infrastruktur | `HiltAndroidRule` | 2 (eigener DataStore je Test) |
| Vorschauen | `runAndroidComposeUiTest` | 1 (jede der 109 `@Preview`-Funktionen wird auf dem Gerät komponiert und muss etwas zeichnen) |
| Geräte-Test der Wetter-Uhr | `AndroidJUnit4` | 2 (`elapsedRealtimeSource` gegen `SystemClock.elapsedRealtimeNanos()`) |

**Testabdeckung:** die gemessene Zeilenabdeckung je Paket steht in [`docs/qa/coverage.md`](qa/coverage.md) (mit Datum und Version der Messung). Sie wird **auf Abruf** neu gemessen, nicht bei jedem Build oder Release:

```bash
scripts/coverage.sh              # JVM- und Geräte-Tests (rund 17 Minuten, Telefon wach und entsperrt) — schreibt docs/qa/coverage.md
scripts/coverage.sh --jvm-only   # nur JVM-Tests (wenige Minuten, nur eine Untergrenze) — schreibt dorthin nichts
```

Ohne `-PcoverageReport` ändert sich am Build nichts; die Zahl sagt, welche Zeilen ein Test durchläuft, nicht, ob er sie prüft.

---

## Modulstruktur

Single-Module-App (`app/`), Pakete unter `app/src/main/java/de/adv990de/obd2/`:

```
app/src/main/java/de/adv990de/obd2/
├── bluetooth/       # klassische Bluetooth-Verbindung, ECU-Simulator, Geräteliste
├── obd/             # ELM327-Controller, PID-Register und Parser, Fehlercodes
├── data/            # Repositories (OBD, Fahrten, Einstellungen), Room-Datenbank
├── ui/              # Compose-Bildschirme und ViewModels (Dashboard, Fahrzeug, Fahrten, Tracks, Einstellungen, ...)
├── map/ track/      # Karten der Tracks (PMTiles), Aufzeichnung, GPX, Nachfahren
├── logbook/         # Logbuch-Regeln: Prüfung, Verbrauch, Wartung, Kilometerstand-Schätzung
├── alarm/ terrain/  # Alarm-Regeln und Benachrichtigungen; Gelände-Schätzer
├── transfer/        # Sichern und Wiederherstellen: Paketformat, Teile
├── location/ weather/
├── di/              # Hilt-Module
└── crash/           # lokale Absturzberichte und Crash-Reporter (Sentry-Hülle)
```

---

## Architektur-Highlights

### `ObdRepository` als Singleton
Das zentrale Repository ist ein Hilt-`@Singleton`; Vordergrunddienst und alle ViewModels teilen es, ein Service-Binding ist nicht nötig.

### Foreground Service hält Verbindung
`ObdForegroundService` läuft mit einer dauerhaften Benachrichtigung (Antippen öffnet die App, „Trennen“ beendet die Sitzung), damit die Verbindung im Hintergrund bestehen bleibt. Wird die App weggewischt, endet die Sitzung.

### Room mit Foreign Keys
SQLite erzwingt Fremdschlüssel nicht von selbst; Room schaltet sie ein, worauf `ON DELETE CASCADE` angewiesen ist.

### PID-Discovery vor Live-Polling
Vor dem Live-Polling fragt die App das Steuergerät, welche PIDs es beantwortet; das Dashboard filtert die Kacheln gegen diese Menge. Drehzahl und Kühlmitteltemperatur werden immer abgefragt.

### Wake-Lock nur wo nötig
Der Bildschirm bleibt nur an, solange das Dashboard sichtbar ist (`FLAG_KEEP_SCREEN_ON`), und wird beim Verlassen freigegeben.

### Displayhelligkeit im Vordergrund: voll am Tag, gedimmt bei Dämmerung und Nacht
`MainActivity` setzt das Fensterattribut `screenBrightness` (keine Systemeinstellung, also keine Berechtigung `WRITE_SETTINGS`), nur solange die App im Vordergrund ist. Der Lichtsensor wählt mit einer Hysterese und einem Median über einige Sekunden eine von drei Stufen, damit ein Lichtblitz sie nicht umkippt; ohne Sensor oder bei ausgeschalteter Einstellung bleibt die App bei voller Helligkeit. Jeder Stufenwechsel steht im App-Log.

### Live-Wert-Typografie
Sich ändernde Werte (Drehzahl, Geschwindigkeit, Temperatur, Spannung, FIN) stehen in **IBM Plex Mono** mit dem OpenType-Merkmal `tnum`, damit die Ziffern gleich breit bleiben und beim Aktualisieren nicht springen. Das maßgebliche Composable ist `LiveValueText`.

### Dashboard-Tiles & Status-Signale
Sensor-Kacheln nutzen `LiveValueTile`: Beschriftung oben links, Wert und Einheit unten rechts, eine optionale Trendlinie und eine 4 dp breite Status-Seitenleiste (ok, Warnung, kritisch). Farben kommen immer aus dem Farbschema oder aus den gemeinsamen Statusfarben, nie als feste Werte in einem Bildschirm.

---
## Release-Ablauf

`scripts/release.sh` hält den Ablauf fest: **erst die Version bumpen und committen, dann bauen**, damit die im APK eingebettete Revision die des Tags ist. Das Skript

1. prüft vorab: sauberer Arbeitsbaum, die Version in beiden ausführlichen READMEs und im obersten Eintrag der Release Notes gleich `app/build.gradle.kts`, der Tag existiert noch nicht, Keystore und `~/.gradle/gradle.properties` sind nur für den Besitzer lesbar;
2. führt die JVM-Tests aus und baut `assembleRelease`;
3. prüft, dass die eingebettete Revision **HEAD** ist, die Signatur und den Fingerabdruck des Zertifikats;
4. archiviert die Mapping-Datei, die APK-Prüfsumme und die Revision außerhalb des Repositorys;
5. installiert mit `--install` die APK auf dem angeschlossenen Gerät.

`scripts/release.sh --check` macht nur die Vorprüfung. Der **Smoke-Test** auf dem entsperrten Gerät ist `python3 -u scripts/smoke.py <versionName> <versionCode>` (Start, Reiter, Beenden-Dialog, App-Info mit Version, Logcat ohne Absturz; kein echter Adapter); mit `--simulator` (Debug-Build) prüft er zusätzlich den Datenfluss gegen den ECU-Simulator. Taggen und Pushen bleiben Handarbeit: `git tag -a vX.Y.Z -m "Release X.Y.Z (versionCode N)" && git push origin main vX.Y.Z`.

**Veröffentlichen** (öffentlich, nicht zurückholbar) ist ein eigener Schritt nach Tag, Push und Smoke-Test; die `gh`-CLI muss angemeldet sein:

```bash
scripts/release.sh --publish --dry-run
RELEASE_PUBLISH_CONFIRM=X.Y.Z scripts/release.sh --publish
```

`--publish` baut nichts: es nimmt die APK des letzten Laufs, prüft, dass Tag, eingebettete Revision, Prüfsumme und Zertifikat übereinstimmen, und legt das GitHub-Release mit den festen Dateinamen `OBD-Dashboard.apk` und `OBD-Dashboard.apk.sha256` und einer Rücklese-Prüfung an. Einzelheiten und die Gründe jeder Prüfung stehen in [`CLAUDE.md`](../CLAUDE.md).

---
## Berechtigungen

Das Manifest deklariert die folgenden Berechtigungen. **Zur Laufzeit** fragt die App beim Start nichts und arbeitet auch ohne die Bluetooth-Berechtigung (Demo, Logbuch, Tracks, Einstellungen; nur das Verbinden mit einem Adapter braucht sie).
Bluetooth wird zusammen mit den Benachrichtigungen beim Verbinden mit einem Adapter gefragt (eine Aufforderung unter Einstellungen → Verbindung und in der Koppelhilfe; ohne die Berechtigung steht kein Gerät in der Liste; ist sie erteilt, verbindet das Antippen eines Geräts und fragt höchstens noch die Benachrichtigungen, falls sie offen sind); Benachrichtigungen werden außerdem beim Einschalten der Wartungserinnerung gefragt; Standort erst beim Einschalten der jeweiligen Einstellung.
Die übrigen sind „normale“ Berechtigungen ohne Dialog.

| Permission | API-Range | Zweck |
|---|---|---|
| `BLUETOOTH_CONNECT` | 31+ | Verbindung zu einem gekoppelten Adapter herstellen (kein `BLUETOOTH_SCAN` seit 1.24.9: die App sucht nicht) |
| `BLUETOOTH` | ≤30 | Legacy-Bluetooth (`BLUETOOTH_ADMIN` entfiel mit dem BLE-Scan) |
| `ACCESS_FINE_LOCATION` | alle | Quelle der Geschwindigkeit (opt-in, wird erst beim Einschalten angefragt), Standort für die Außentemperatur und die Aufzeichnung von Tracks (dort ist FINE Pflicht, angefragt beim Start der Aufzeichnung); für Bluetooth wird kein Standort gebraucht |
| `ACCESS_COARSE_LOCATION` | alle | zusammen mit FINE angefragt (Android 12+ lässt den Nutzer zwischen genau und ungefähr wählen); genügt allein für die Außentemperatur |
| `POST_NOTIFICATIONS` | 33+ | Foreground-Service-Notification, Alarm-Benachrichtigungen und die freiwillige Wartungserinnerung (optional: ohne sie läuft der Dienst und zeigt das Dashboard die Alarme, nur die Benachrichtigungen fehlen, und die Wartungserinnerung kann nichts anzeigen; die Einstellungen weisen darauf hin) |
| `FOREGROUND_SERVICE` | alle | Foreground Service (normale Berechtigung, kein Dialog) |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 34+ | Service-Type-Required ab Android 14 (normale Berechtigung) |
| `FOREGROUND_SERVICE_LOCATION` | 34+ | Service-Typ `location`: hält die GPS-Geschwindigkeit am Laufen, solange der Adapter verbunden ist, auch bei ausgeschaltetem Bildschirm oder einer anderen App davor — **ohne** den Hintergrund-Standort („Immer zulassen“), den die App nicht deklariert (normale Berechtigung; der Typ wird angefordert, wenn „Geschwindigkeit per GPS“ an und ein Standort erteilt ist, und während einer Track-Aufzeichnung, auch ohne Adapter) |
| `INTERNET` | alle | die Wetterabfrage (Open-Meteo) und die Karten der Tracks (Protomaps), beides normale Berechtigung; Sentry bleibt ohne DSN inaktiv |
| `ACCESS_NETWORK_STATE` | alle | liest nur, ob das Netz „nicht getaktet“ (WLAN) und geprüft ist, damit Karten nur dort geladen werden (normale Berechtigung, kein Dialog) |
| `WAKE_LOCK` | alle | von der Bibliothek WorkManager (seit der Wartungserinnerung) hinzugefügt: hält das Gerät für den Moment wach, in dem die tägliche Prüfung läuft (normale Berechtigung, kein Dialog) |
| `RECEIVE_BOOT_COMPLETED` | alle | von der Bibliothek WorkManager hinzugefügt: erlaubt ihr, ihre Aufträge nach einem Neustart wieder einzuplanen (normale Berechtigung, kein Dialog) |

**WorkManager** (für die Wartungserinnerung) bringt die zwei Berechtigungen `WAKE_LOCK` und `RECEIVE_BOOT_COMPLETED` und einige Komponenten über den Manifest-Merge mit; seinen Job-Dienst kann nur das System binden.

**Außentemperatur:** ein genauer oder ungefährer Standort genügt. Nur solange die Statuszeile sichtbar ist (Fahrzeug in Bewegung, Einstellung an, App im Vordergrund) sendet die App die Koordinaten, auf zwei Nachkommastellen gerundet, etwa einmal pro Minute an Open-Meteo (`api.open-meteo.com`); die Anfrage trägt nur App-Name und Version, die Antwort wird nur bis zu einer kleinen festen Grenze gelesen. Ein zwischengespeicherter Standort zählt nur, wenn er höchstens 10 Minuten alt ist, sonst fordert die App einen frischen an; ohne Standort fehlt nur die Temperatur.

**Karten der Tracks:** erst nachdem du „Karten der Tracks laden“ einschaltest (Standard: aus) und nur in einem nicht getakteten Netz fragt die App `build.protomaps.com` (Protomaps) nach den Kacheln, die ein Track berührt. Aus den Kachelnummern kann der Anbieter ungefähr erkennen, wo der Track liegt (auf einige Kilometer genau), und sieht die IP-Adresse des Telefons; Koordinaten, Namen oder Kennungen verlassen das Gerät nicht. Die Liste der Tages-Builds kommt von `build-metadata.protomaps.dev`. Solange du es nicht einschaltest, geht nichts an Protomaps, es sei denn, du lädst die Karte eines Tracks selbst (Knopf, nach einer Rückfrage).

---
## Konfiguration

### Sentry (optional)
Ist beim Bauen `SENTRY_DSN` gesetzt (Umgebungsvariable oder Gradle-Property), kann die App Fehlerberichte an Sentry senden. **Ohne DSN ist Sentry nicht aktiv** — kein Netzwerkverkehr, nicht einmal ein Schalter in der App; die veröffentlichten Releases sind so gebaut. Mit DSN startet Sentry erst, nachdem die Einstellung „Absturzberichte senden“ (Info & Wartung, Standard an) gelesen wurde, und die Einstellung startet und stoppt es sofort. Die App-Info zeigt, ob Absturzberichte an, aus oder nicht enthalten sind. Ein Absturz in den ersten Millisekunden nach dem Prozessstart, bevor die Einstellung gelesen ist, wird nicht gemeldet.

### CSV-Export einer Fahrt
Ein Export schreibt `session_<Fahrt>_<UTC-Zeit>.csv` (jedes Mal eine neue Datei) mit den Spalten `timestamp` (Millisekunden seit 1970), `pid` (z. B. `010C`), `value` (metrisch, Punkt als Dezimaltrenner), `name` (stabiler englischer PID-Name), `source` (`ECU`, `GPS` oder `DERIVED` = von der App berechnet; bei alten Fahrten leer) und `session` (die Fahrt-ID). Der angezeigte Gang steht als PID `GEAR` (`1`–`6` = Gang, `0` = „N“, `-1` = nicht bestimmbar) und die Farbe des Ölstreifens als PID `OIL_BAR` (`0` rot, `1` gelb, `2` grün, `-1` grau); beides sind die angezeigten Werte, keine zweite Berechnung. Das Export-Symbol im Bereich „Fahrten“ schreibt alle abgeschlossenen Fahrten in eine Datei (`session_all_<UTC-Zeit>.csv`); das Upload-Symbol liest so eine Datei wieder ein (Zeile für Zeile geprüft, vor dem Schreiben in einer Vorschau gezeigt, ganz oder gar nicht). Bekannte Grenze: Excel macht aus der Spalte `pid` Zahlen (`0105` → 105); die Spalte `name` benennt den Wert trotzdem. Die Spannung ist die des Steuergeräts, nicht die der Batterieklemme.

### Benutzerseitige Einstellungen
Mit Jetpack DataStore gespeichert, in sechs Kategorien mit Suche:
- **Verbindung:** gekoppeltes Gerät (Auto-Connect zum letzten), Neuverbinden bei eingefrorenen Werten (Watchdog, 10 bis 120 s), Basisverzögerung beim Neuverbinden (3, 10 oder 30 s)
- **Dashboard & Anzeige:** Farbschema, Einheiten, Dimmen bei Dunkelheit, Statuszeile statt Hauptmenü während der Fahrt, Geschwindigkeit per GPS, Drehzahl-Blinkgrenze, Getriebe (Radumfang und Übersetzungen, mit plausiblen Grenzen)
- **Alarme:** Spannungs-, Kühlmittel- und Fehlercode-Alarm mit je zwei wählbaren Schwellen
- **Aufzeichnung:** „Nur Fahrten mit DTCs speichern“
- **Fahrzeug & Tank:** Reichweite, Tankinhalt und Reserve für die Tankanzeige, Wartungsintervalle und die optionale Erinnerung
- **Info & Wartung:** Daten sichern und wiederherstellen, Absturzberichte (die lokalen; der Schalter für Sentry nur in einem Build mit Schlüssel), App-Logs, App-Info und Open-Source-Lizenzen

**Die beiden Verbindungszeiten:** der Watchdog (10, 20, 30, 60 oder 120 s, Standard 20 s) erzwingt ein Neuverbinden, wenn der Adapter so lange keinen brauchbaren Messwert geliefert hat; ein einfaches NO DATA (z. B. Zündung aus) löst ihn nie aus. Dieselbe Zeit gilt für eingefrorene Werte. Nach einer verlorenen Verbindung versucht die App bis zu fünfmal, wobei jede Wartezeit die Basisverzögerung verdoppelt (die Einstellungen zeigen die Wartezeiten). „In Bewegung“ heißt: ab 5 km/h, bis die Geschwindigkeit unter 3 km/h fällt, damit GPS-Rauschen im Stand das Hauptmenü nicht umschaltet.

**Standort:** fehlt die Berechtigung, erscheint unter dem GPS-Schalter und unter „Navigationsleiste beim Fahren ausblenden“ ein Hinweis mit einem Knopf zu den App-Einstellungen; ist sie dort erteilt, startet die GPS-Geschwindigkeit ohne Neustart. Die Standortfrage für die Außentemperatur erscheint höchstens einmal je Installation.

Eine beschädigte Einstellungsdatei bringt die App nicht zum Absturz: sie startet mit den Standardwerten. Trennt der Nutzer selbst („Trennen“, „Beenden“), verbindet die App nicht von allein neu; nur eine verlorene Verbindung löst Neuverbindungsversuche aus.

---
## Lokalisierung

- Deutsch (`values-de/`)
- Spanisch (`values-es/`)
- Englisch (`values/`) — Standardsprache und Fallback für jede andere Sprache

**Welche Sprache die App zeigt, bestimmt allein die Systemsprache des Geräts** (Android wählt `values-de/`, `values-es/` oder `values/`; es gibt keine Sprachauswahl in der App). Datum, Uhrzeit und Zahlen folgen ebenfalls der Gerätesprache, unabhängig von den Texten.

**Bewusst nicht übersetzt:** die Meldungen im App-Log (englisch, auch im Export), die technische Meldung einer unbekannten Ausnahme (Text des Systems), die Spaltenköpfe und PID-Namen der CSV-Dateien und die Einheitenkürzel.

Die spanischen Texte hat Claude übersetzt (2026-11-02); sie sind nicht von einer muttersprachlichen Person gegengelesen. `StringResourcesParityTest` hält alle Sprachen gleich vollständig: dieselben Texte und Mengenformen, dieselben Platzhalter, nichts Unübersetztes (Ausnahmen stehen in der Liste des Tests).

**Die READMEs** gibt es als Kurzfassung (`README.md`, Englisch und Deutsch in einer Datei) und als ausführliche Fassungen auf Englisch (`docs/README.en.md`) und Deutsch (`docs/README.de.md`).

Alle UI-Strings werden über `stringResource()` resolved. ViewModels nutzen die `UiText`-Sealed-Klasse, damit Texte testbar bleiben (kein direkter `Context`-Zugriff).

---

## Tech-Stack

| Bereich | Bibliothek / Version |
|---|---|
| Sprache | Kotlin 2.4.21 |
| Build | Android Gradle Plugin 9.5.3 (built-in Kotlin) · Gradle 9.9.3 · KSP 2.3.13 |
| UI | Jetpack Compose (BOM 2026.11.01, Compose 1.13.x) · Material 3 (1.5.0) · Material Icons 1.7.8 (explizit) |
| Typografie | Space Grotesk (UI-Text) · IBM Plex Mono (Live-Werte, tabular numerals) |
| Navigation | androidx.navigation:navigation-compose 2.10.2 |
| DI | Hilt 2.60.1 |
| Persistenz | Room 2.8.5 (mit Paging-3-Integration) · DataStore Preferences 1.3.0 |
| Coroutines | kotlinx-coroutines 1.11.0 |
| Lifecycle | androidx.lifecycle 2.11.1 |
| Crash-Reporting | Sentry Android 8.66.0 |
| Tests | JUnit 4 · MockK 1.14.12 · Compose UI Test · Room Testing · Hilt Testing |

---

## Mitwirken und Sicherheit

Fehler melden und Ideen vorschlagen: als Issue (GitHub bietet je ein Formular an); **Pull Requests nur nach Absprache im Issue** — Regeln in [`CONTRIBUTING.md`](../CONTRIBUTING.md), Umgangsregeln im [`CODE_OF_CONDUCT.md`](../CODE_OF_CONDUCT.md). Sicherheitslücken **nicht** öffentlich melden, sondern privat über GitHub („Report a vulnerability“, Reiter „Security“) — s. [`SECURITY.md`](../SECURITY.md).

Die JVM-Tests laufen bei jedem Push auf `main` und jedem Pull Request in GitHub Actions (`.github/workflows/jvm-tests.yml`; die Geräte-Tests brauchen ein Telefon und laufen dort nicht).

## Lizenz

Der Quelltext steht unter der **Apache License 2.0** (`LICENSE`, Copyright 2026 adv990de, `NOTICE`). Die ausgelieferten Bibliotheken, die beiden Schriften (Space Grotesk, IBM Plex Mono: SIL Open Font License 1.1) und die Wetterdaten von Open-Meteo (CC BY 4.0) behalten ihre eigenen Lizenzen; die Texte liegen in `docs/licenses/`, die App zeigt sie unter App-Info → „Open-Source-Lizenzen“. Die sieben Symbole in `AppIcons.kt` stammen aus den Material Icons (Apache License 2.0, Google). Die Ölkanne (`ic_oil_can.xml`) ist selbst gezeichnet, nach dem gemeinfreien Öldruck-Symbol „Kontrollleuchte Oeldruck.svg“ (Wikimedia Commons, Urheber chris828).

## Namen und Marken

Die Namen Dritter stehen nur beschreibend im Text: **ELM327** ist eine Produktbezeichnung der Firma ELM Electronics und nennt hier die Art des Adapters; **OBDLink**, **Vgate** und **MWT_OBD2** sind Namen von Adaptern als Beispiele bzw. der Bluetooth-Name des Adapters, an dem die App entwickelt wurde; **KTM** und **990 Adventure** nennen den Motorradhersteller und das Motorrad, an dem die App entwickelt wurde; **Android**, **Pixel** und die **Material**-Bausteine gehören Google; **Open-Meteo** und **Sentry** sind Dienste bzw. Bibliotheken Dritter. **DMD²** (Thork Racing) war die Anregung für die Optik des Dashboards — es stammen kein Quelltext, keine Bilder und keine Schriften von dort. Die App steht in keiner Verbindung zu diesen Firmen oder Produkten.

## Release-Historie

Siehe [`RELEASE_NOTES.md`](../RELEASE_NOTES.md) — chronologische Änderungen seit Version 1.0.

---

## Verzeichnis-Konventionen

| Pfad | Inhalt |
|---|---|
| `README.md`, `docs/README.en.md`, `docs/README.de.md` | Die Kurzfassung (Englisch und Deutsch) und die ausführlichen Fassungen auf Englisch und Deutsch; die beiden ausführlichen haben dieselbe Gliederung (`ReadmeParityTest`), die Version steht nur dort |
| `app/src/main/` | Produktiv-Code |
| `app/src/test/` | JVM-Unit-Tests (5245) |
| `app/src/androidTest/` | Instrumented Tests (1599, gemessen im Hoch- und im Querformat; Hilt + Compose + Room) |
| `app/schemas/` | **Im Repo** — Room-Schema-Exports für Migrationstests |
| `docs/qa/` | Die gemessene Testabdeckung (`coverage.md`) und die Batterie-Basis für F12 (`2026-10-19-battery-baseline.md`; das wiederkehrende, getestete Skript liegt unter `scripts/battery_baseline.py`) — die aufgezeichneten Fahrten (CSV) liegen nicht im Repo |
| *(nicht im Repository)* | Pläne, Spezifikationen, QS-Bericht, Entscheidungsprotokoll und Auswertungen aufgezeichneter Fahrten samt Analyse-Skripten liegen in einem privaten Ordner neben dem Repository (in Verweisen `<intern>`); die Ordner `plans/` und `superpowers/` unter `docs/` stehen in der `.gitignore`, damit dort neu angelegte Pläne nicht versehentlich im Repository landen |
| `docs/ideas/` | Funktionsideen (kein Backlog, nichts beschlossen) |
| `docs/images/de/`, `docs/images/en/` | Die Screenshots für die READMEs und die Website, je Sprache sieben Bilder (Debug-App in der jeweiligen Sprache, ECU-Simulator, erfundene Fahrten, Logbuch-Daten und Tracks, Statusleiste abgeschnitten) |
| `.github/` | Workflow für die JVM-Tests (`workflows/jvm-tests.yml`, Aktionen auf festen Commit-SHAs), Dependabot nur für diese Aktionen (`dependabot.yml`), Formulare für Fehlerberichte und Ideen (`ISSUE_TEMPLATE/`) und die Vorlage für Pull Requests (`pull_request_template.md`) |
| `SECURITY.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md` | Sicherheitsmeldungen, Regeln für Fehlerberichte und Pull Requests, Umgangsregeln |
| `gradle/libs.versions.toml` | Version-Catalog (Single Source of Truth für Dependencies) |

---

## Bekannte Einschränkungen

- **Kein iOS-Port** geplant.
- **CAN-Bus direkt** wird nicht unterstützt — nur OBD2-PIDs (Mode 01, 02, 03, 07, 09) — die App liest nur und schreibt nie ins Fahrzeug (kein Mode 04).
- **Multi-Frame-Antworten** (Mode 09 VIN, langwierige DTC-Listen) werden gelesen, aber die ELM327-Adapter müssen den `AT CAF1`-Modus unterstützen.
- **Nur klassisches Bluetooth (SPP):** Ein Adapter, der ausschließlich BLE spricht, lässt sich nicht verwenden. Ein früher gespeichertes BLE-Gerät wird beim Start als unbekannt behandelt (kein Auto-Connect, das Gerät einmal neu wählen).
