# OBD Dashboard

English first, deutsch darunter. · Detailed documentation / Ausführliche Dokumentation: [English](docs/README.en.md) · [Deutsch](docs/README.de.md)

## English

**OBD Dashboard** is an Android app that shows **ride and OBD data** live as a dashboard on the phone. I wrote it first of all for my **KTM 990 Adventure** (hence the repository name): the OBD data come through an ELM327-compatible OBD2 adapter over **classic Bluetooth (SPP)**, the ride data (speed, altitude, gradient, heading) from the phone's GPS and pressure sensor. It may work with other vehicles that offer standard OBD2, but I have only tried it on that one motorcycle.

![Live dashboard](docs/images/en/dashboard.png)

| | | |
|---|---|---|
| [![Drive details with a fault code and min/max values](docs/images/en/drives.png)](docs/images/en/drives.png) | [![Logbook with maintenance due in kilometres](docs/images/en/logbook.png)](docs/images/en/logbook.png) | [![Fuel consumption](docs/images/en/fuel-consumption.png)](docs/images/en/fuel-consumption.png) |
| [![A track on a map](docs/images/en/tracks.png)](docs/images/en/tracks.png) | [![Following a track](docs/images/en/follow.png)](docs/images/en/follow.png) | [![Roadbook on the dashboard](docs/images/en/hud.png)](docs/images/en/hud.png) |

Debug build on a Pixel 8 Pro, landscape. **The values come from the built-in ECU simulator, from invented logbook entries and from invented tracks — not from a vehicle.** Map data © OpenStreetMap contributors.

**What it does**

- Live dashboard with configurable tiles (RPM, speed, temperatures, voltage), a virtual gear indicator and a virtual fuel gauge, next to ride data from the phone (GPS speed, altitude, gradient, heading)
- Reads fault codes (DTCs) with descriptions and keeps a local fault history
- Records drives on the device, with CSV export and import
- Records tracks (GPX import and export, waypoints as points on the map, export of a single track from the list), follows a track with a roadbook hint for the next turn, and draws them on a map that the app loads from Protomaps (OpenStreetMap data) on Wi-Fi once you switch on "Load track maps" in the settings (off by default)
- Maintenance logbook with consumption analysis and "due in N km" reminders
- Alarms for voltage, coolant temperature and new fault codes
- Available in English, German and Spanish; Android 8.0 or newer

**Good to know**

- **Read-only:** the app never writes to the vehicle (OBD2 modes 01, 02, 03, 07, 09) — no clearing of fault codes, no coding.
- **A one-person project,** developed and tried on **one** KTM 990 Adventure with **one** adapter (MWT_OBD2); other vehicles and adapters are untested. Adapters that only speak BLE do not work.
- **Written with AI assistance:** most of the code, the tests and the documentation were written with Claude (Anthropic) in Claude Code. The requirements, the decisions and the testing on the motorcycle are mine. Automated tests and the AI's own checks are no substitute for an independent review of the code.
- **Do not operate it while riding or driving.** Gear, fuel gauge, range, the oil-temperature strip and the maintenance due-dates are estimates, not measurements.
- **No warranty** (Apache License 2.0), use at your own risk. Not affiliated with ELM Electronics, KTM or any other vehicle manufacturer.
- **Privacy:** drives, tracks (positions), logbook and settings stay on the device unless you export them. The network is used only for the optional outside temperature (rounded location sent to Open-Meteo) and for the maps of your tracks (only if you switch it on in the settings, off by default: the numbers of the tiles a track touches go to Protomaps, only on Wi-Fi); no crash reports unless the app was built with a Sentry key.

**Download**

The APK is published as a [GitHub release](https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest): `OBD-Dashboard.apk` with a checksum file. How to install and check it: [detailed README](docs/README.en.md#download).

**Build**

```bash
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JVM tests, no device needed
```

You need JDK 21 (JetBrains) and the Android SDK with platform 37 — details in the [detailed README](docs/README.en.md#build--run).

**More**

- [Detailed README (English)](docs/README.en.md) · [Release notes](RELEASE_NOTES.md)
- [Contributing](CONTRIBUTING.md): issues are welcome, pull requests only after agreement in an issue · [Security](SECURITY.md) · [Code of Conduct](CODE_OF_CONDUCT.md)
- License: Apache License 2.0 — [`LICENSE`](LICENSE), [`NOTICE`](NOTICE). Third-party names are used descriptively only.

## Deutsch

**OBD Dashboard** ist eine Android-App, die **Fahrt- und OBD-Daten** live als Dashboard auf dem Handy zeigt. Ich habe sie in erster Linie für meine **KTM 990 Adventure** geschrieben (daher der Name des Repositorys): Die OBD-Daten kommen über einen ELM327-kompatiblen OBD2-Adapter mit **klassischem Bluetooth (SPP)**, die Fahrtdaten (Geschwindigkeit, Höhe, Steigung, Peilung) vom GPS und Drucksensor des Handys. Sie läuft vielleicht an anderen Fahrzeugen mit Standard-OBD2, ich habe sie aber nur an diesem einen Motorrad ausprobiert.

![Live-Dashboard](docs/images/de/dashboard.png)

| | | |
|---|---|---|
| [![Fahrt-Details mit Fehlercode und Min/Max-Werten](docs/images/de/drives.png)](docs/images/de/drives.png) | [![Logbuch mit Wartung nach Kilometern fällig](docs/images/de/logbook.png)](docs/images/de/logbook.png) | [![Verbrauch](docs/images/de/fuel-consumption.png)](docs/images/de/fuel-consumption.png) |
| [![Ein Track auf der Karte](docs/images/de/tracks.png)](docs/images/de/tracks.png) | [![Nachfahren](docs/images/de/follow.png)](docs/images/de/follow.png) | [![Roadbook im Dashboard](docs/images/de/hud.png)](docs/images/de/hud.png) |

Debug-App auf einem Pixel 8 Pro, Querformat. **Die Werte kommen vom eingebauten ECU-Simulator, aus erfundenen Logbuch-Einträgen und erfundenen Tracks — nicht von einem Fahrzeug.** Kartendaten © OpenStreetMap-Mitwirkende.

**Was sie kann**

- Live-Dashboard mit frei belegbaren Kacheln (Drehzahl, Geschwindigkeit, Temperaturen, Spannung), virtueller Gang- und Tankanzeige, dazu Fahrtdaten vom Handy (GPS-Geschwindigkeit, Höhe, Steigung, Peilung)
- Liest Fehlercodes (DTCs) mit Beschreibung und führt eine lokale Fehlerhistorie
- Zeichnet Fahrten auf dem Gerät auf, mit CSV-Export und -Import
- Zeichnet Tracks auf (GPX-Import und -Export, Wegpunkte als Punkte auf der Karte, Export eines einzelnen Tracks aus der Liste), fährt einen Track mit Roadbook-Hinweis zur nächsten Richtungsänderung nach und zeigt sie auf einer Karte, die die App im WLAN von Protomaps lädt (OpenStreetMap-Daten), sobald du „Karten der Tracks laden“ in den Einstellungen einschaltest (Standard: aus)
- Wartungslogbuch mit Verbrauchsauswertung und Erinnerungen „fällig in N km“
- Alarme für Spannung, Kühlmitteltemperatur und neue Fehlercodes
- Auf Englisch, Deutsch und Spanisch; ab Android 8.0

**Gut zu wissen**

- **Rein lesend:** Die App schreibt nie ins Fahrzeug (OBD2-Modi 01, 02, 03, 07, 09) — kein Löschen von Fehlern, keine Codierung.
- **Ein Ein-Personen-Projekt,** entwickelt und erprobt an **einer** KTM 990 Adventure mit **einem** Adapter (MWT_OBD2); andere Fahrzeuge und Adapter sind nicht getestet. Adapter, die nur BLE sprechen, funktionieren nicht.
- **Mit KI-Hilfe entstanden:** Der Großteil des Codes, der Tests und der Dokumentation wurde mit Claude (Anthropic) in Claude Code geschrieben. Die Anforderungen, die Entscheidungen und die Erprobung am Motorrad stammen von mir. Automatische Tests und die Prüfungen der KI ersetzen keine unabhängige Durchsicht des Codes.
- **Nicht während der Fahrt bedienen.** Gang, Tankanzeige, Reichweite, die Öltemperatur-Leiste und die Wartungsfälligkeit sind Schätzungen, keine Messwerte.
- **Keine Gewähr** (Apache License 2.0), Nutzung auf eigene Verantwortung. Keine Verbindung zu ELM Electronics, KTM oder einem anderen Fahrzeughersteller.
- **Datenschutz:** Fahrten, Tracks (Positionen), Logbuch und Einstellungen bleiben auf dem Gerät, bis Sie sie exportieren. Das Netz nutzt die App nur für die optionale Außentemperatur (gerundeter Standort an Open-Meteo) und für die Karten deiner Tracks (nur wenn du es in den Einstellungen einschaltest, Standard aus: die Nummern der Kacheln, die ein Track berührt, gehen an Protomaps, nur im WLAN); keine Absturzberichte, wenn die App nicht mit einem Sentry-Schlüssel gebaut wurde.

**Herunterladen**

Die APK gibt es als [GitHub-Release](https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest): `OBD-Dashboard.apk` mit einer Prüfsummen-Datei. Wie man sie installiert und prüft: [ausführliches README](docs/README.de.md#herunterladen).

**Bauen**

```bash
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JVM-Tests, kein Gerät nötig
```

Gebraucht werden JDK 21 (JetBrains) und das Android SDK mit der Plattform 37 — Einzelheiten im [ausführlichen README](docs/README.de.md#build--run).

**Mehr**

- [Ausführliches README (Deutsch)](docs/README.de.md) · [Release Notes](RELEASE_NOTES.md)
- [Mitwirken](CONTRIBUTING.md): Issues sind willkommen, Pull Requests nur nach Absprache im Issue · [Sicherheit](SECURITY.md) · [Verhaltenskodex](CODE_OF_CONDUCT.md)
- Lizenz: Apache License 2.0 — [`LICENSE`](LICENSE), [`NOTICE`](NOTICE). Die Namen Dritter stehen nur beschreibend im Text.
