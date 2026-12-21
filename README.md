# OBD Dashboard

English first, deutsch darunter, español al final. · Detailed documentation / Ausführliche Dokumentation: [English](docs/README.en.md) · [Deutsch](docs/README.de.md) (no Spanish version / keine spanische Fassung)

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
- **Without an adapter:** the welcome screen (once on a fresh install; later under Settings → Info & maintenance → Introduction) offers "Look at the demo": the dashboard with **simulated values**, nothing recorded or saved, not from a vehicle. Logbook, tracks, following a track and the GPS tiles (speed, terrain) work without an adapter too. Bluetooth is only asked for when you connect, and the **Pairing help** walks you through pairing an adapter
- Available in English, German and Spanish; Android 8.0 or newer

**Good to know**

- **Read-only:** the app never writes to the vehicle (OBD2 modes 01, 02, 03, 07, 09) — no clearing of fault codes, no coding.
- **A one-person project,** developed and tried on **one** KTM 990 Adventure with **one** adapter (MWT_OBD2); other vehicles and adapters are untested (the **connection report** in Vehicle → Info shows what yours answer: [compatibility](docs/compatibility.md)). Adapters that only speak BLE do not work.
- **Written with AI assistance:** most of the code, the tests and the documentation were written with Claude (Anthropic) in Claude Code. The requirements, the decisions and the testing on the motorcycle are mine. Automated tests and the AI's own checks are no substitute for an independent review of the code.
- **Do not operate it while riding or driving.** Gear, fuel gauge, range, the oil-temperature strip and the maintenance due-dates are estimates, not measurements.
- **No warranty** (Apache License 2.0), use at your own risk. Not affiliated with ELM Electronics, KTM or any other vehicle manufacturer.
- **Privacy:** drives, tracks (positions), logbook and settings stay on the device unless you export them. The network is used only for the optional outside temperature (rounded location sent to Open-Meteo) and for the maps of your tracks (only if you switch it on in the settings, off by default: the numbers of the tiles a track touches go to Protomaps, only on Wi-Fi); no automatic crash reports (a crash is only stored on the device as a text report, which you can read and share yourself; Sentry exists only in a build with a key).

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
- **Ohne Adapter:** der Willkommensbildschirm (einmal bei einer Neuinstallation; später unter Einstellungen → Info & Wartung → Einführung) bietet „Demo ansehen“: das Dashboard mit **simulierten Werten**, nichts wird aufgezeichnet oder gespeichert, nicht von einem Fahrzeug. Logbuch, Tracks, Nachfahren und die GPS-Kacheln (Geschwindigkeit, Gelände) funktionieren auch ohne Adapter. Bluetooth wird erst beim Verbinden gefragt, und die **Koppelhilfe** führt dich durch das Koppeln eines Adapters
- Auf Englisch, Deutsch und Spanisch; ab Android 8.0

**Gut zu wissen**

- **Rein lesend:** Die App schreibt nie ins Fahrzeug (OBD2-Modi 01, 02, 03, 07, 09) — kein Löschen von Fehlern, keine Codierung.
- **Ein Ein-Personen-Projekt,** entwickelt und erprobt an **einer** KTM 990 Adventure mit **einem** Adapter (MWT_OBD2); andere Fahrzeuge und Adapter sind nicht getestet (der **Verbindungsbericht** unter Fahrzeug → Info zeigt, was deine antworten: [Kompatibilität](docs/compatibility.md)). Adapter, die nur BLE sprechen, funktionieren nicht.
- **Mit KI-Hilfe entstanden:** Der Großteil des Codes, der Tests und der Dokumentation wurde mit Claude (Anthropic) in Claude Code geschrieben. Die Anforderungen, die Entscheidungen und die Erprobung am Motorrad stammen von mir. Automatische Tests und die Prüfungen der KI ersetzen keine unabhängige Durchsicht des Codes.
- **Nicht während der Fahrt bedienen.** Gang, Tankanzeige, Reichweite, die Öltemperatur-Leiste und die Wartungsfälligkeit sind Schätzungen, keine Messwerte.
- **Keine Gewähr** (Apache License 2.0), Nutzung auf eigene Verantwortung. Keine Verbindung zu ELM Electronics, KTM oder einem anderen Fahrzeughersteller.
- **Datenschutz:** Fahrten, Tracks (Positionen), Logbuch und Einstellungen bleiben auf dem Gerät, bis du sie exportierst. Das Netz nutzt die App nur für die optionale Außentemperatur (gerundeter Standort an Open-Meteo) und für die Karten deiner Tracks (nur wenn du es in den Einstellungen einschaltest, Standard aus: die Nummern der Kacheln, die ein Track berührt, gehen an Protomaps, nur im WLAN); keine automatischen Absturzberichte (ein Absturz wird nur als Textbericht auf dem Gerät gespeichert, den du selbst lesen und teilen kannst; Sentry gibt es nur in einem Build mit Schlüssel).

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

## Español

*Esta parte es una traducción mía de la versión corta; no la ha revisado ninguna persona de lengua materna. La documentación detallada solo existe en inglés y alemán.*

**OBD Dashboard** es una app de Android que muestra **datos de marcha y OBD** en directo como un panel en el teléfono. La escribí sobre todo para mi **KTM 990 Adventure** (de ahí el nombre del repositorio): los datos OBD llegan a través de un adaptador OBD2 compatible con ELM327 con **Bluetooth clásico (SPP)**; los datos de marcha (velocidad, altitud, pendiente, rumbo) vienen del GPS y del sensor de presión del teléfono. Quizá funcione con otros vehículos con OBD2 estándar, pero solo la he probado con esta moto.

![Panel en directo](docs/images/es/dashboard.png)

| | | |
|---|---|---|
| [![Detalles de un viaje con un código de avería y valores mín./máx.](docs/images/es/drives.png)](docs/images/es/drives.png) | [![Bitácora con mantenimiento según los kilómetros](docs/images/es/logbook.png)](docs/images/es/logbook.png) | [![Consumo](docs/images/es/fuel-consumption.png)](docs/images/es/fuel-consumption.png) |
| [![Una ruta en el mapa](docs/images/es/tracks.png)](docs/images/es/tracks.png) | [![Seguir una ruta](docs/images/es/follow.png)](docs/images/es/follow.png) | [![Roadbook en el panel](docs/images/es/hud.png)](docs/images/es/hud.png) |

App de depuración en un Pixel 8 Pro, en horizontal. **Los valores vienen del simulador de ECU integrado, de entradas de bitácora inventadas y de rutas inventadas, no de un vehículo.** Datos del mapa © colaboradores de OpenStreetMap.

**Qué hace**

- Panel en directo con mosaicos configurables (revoluciones, velocidad, temperaturas, voltaje), indicador virtual de marcha y de combustible, y datos de marcha del teléfono (velocidad GPS, altitud, pendiente, rumbo)
- Lee códigos de avería (DTC) con descripción y guarda un historial local
- Graba los viajes en el dispositivo, con exportación e importación en CSV
- Graba rutas (importación y exportación GPX, puntos de referencia en el mapa, exportación de una sola ruta desde la lista), sigue una ruta con un aviso de roadbook para el próximo giro y la dibuja en un mapa que la app descarga de Protomaps (datos de OpenStreetMap) solo con Wi-Fi, cuando activas «Cargar mapas de los tracks» en los ajustes (por defecto: desactivado)
- Bitácora de mantenimiento con análisis del consumo y avisos «vence en N km»
- Alarmas de voltaje, temperatura del refrigerante y códigos de avería nuevos
- **Sin adaptador:** la pantalla de bienvenida (una vez en una instalación nueva; después en Ajustes → Información y mantenimiento → Introducción) ofrece «Ver la demo»: el panel con **valores simulados**, sin grabar ni guardar nada, no de un vehículo. La bitácora, las rutas, seguir una ruta y los mosaicos de GPS (velocidad, terreno) funcionan también sin adaptador. Bluetooth solo se pide al conectar, y la **Ayuda de emparejamiento** te guía para emparejar un adaptador
- En inglés, alemán y español; a partir de Android 8.0

**Conviene saber**

- **Solo lectura:** la app nunca escribe en el vehículo (modos OBD2 01, 02, 03, 07, 09): no borra averías ni codifica nada.
- **Un proyecto de una sola persona,** desarrollado y probado con **una** KTM 990 Adventure y **un** adaptador (MWT_OBD2); otros vehículos y adaptadores no están probados (el **informe de conexión** en Vehículo → Info muestra lo que responden los tuyos: [compatibilidad](docs/compatibility.md)). Los adaptadores que solo hablan BLE no funcionan.
- **Creado con ayuda de IA:** la mayor parte del código, de las pruebas y de la documentación se escribió con Claude (Anthropic) en Claude Code. Los requisitos, las decisiones y las pruebas en la moto son míos. Las pruebas automáticas y las comprobaciones de la IA no sustituyen una revisión independiente del código.
- **No usarla mientras se conduce.** La marcha, el combustible, la autonomía, la barra de temperatura del aceite y los vencimientos de mantenimiento son estimaciones, no mediciones.
- **Sin garantía** (Apache License 2.0), uso bajo tu propia responsabilidad. Sin relación con ELM Electronics, KTM ni ningún otro fabricante de vehículos.
- **Privacidad:** los viajes, las rutas (posiciones), la bitácora y los ajustes se quedan en el dispositivo mientras no los exportes. La app usa la red solo para la temperatura exterior opcional (ubicación redondeada enviada a Open-Meteo) y para los mapas de tus rutas (solo si lo activas en los ajustes, por defecto desactivado: los números de los mosaicos que toca una ruta van a Protomaps, solo con Wi-Fi); no envía ningún informe de fallos automático (un fallo solo se guarda en el dispositivo como informe de texto que puedes leer y compartir tú mismo; Sentry solo existe en una compilación con clave).

**Descargar**

El APK se publica como [GitHub release](https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest): `OBD-Dashboard.apk` con un archivo de suma de comprobación. Cómo instalarlo y comprobarlo: [README detallado (inglés)](docs/README.en.md#download).

**Compilar**

```bash
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # pruebas JVM, sin dispositivo
```

Se necesita JDK 21 (JetBrains) y el SDK de Android con la plataforma 37; detalles en el [README detallado (inglés)](docs/README.en.md#build--run).

**Más**

- [README detallado (inglés)](docs/README.en.md) · [Notas de la versión](RELEASE_NOTES.md) (en inglés)
- [Contribuir](CONTRIBUTING.md): los issues son bienvenidos, los pull requests solo tras acordarlo en un issue · [Seguridad](SECURITY.md) · [Código de conducta](CODE_OF_CONDUCT.md)
- Licencia: Apache License 2.0, véanse [`LICENSE`](LICENSE) y [`NOTICE`](NOTICE). Los nombres de terceros se usan solo de forma descriptiva.
