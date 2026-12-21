# OBD Dashboard

Detailed version in English · [Deutsche Fassung](README.de.md) · [Short version / Kurzfassung](../README.md)

**OBD Dashboard** is an Android app that shows **ride and OBD data** live as a dashboard. I wrote it first of all for my **KTM 990 Adventure** (hence the repository name `adv990de_obd2_dashboard`). The OBD data come through an OBD2 adapter (ELM327 over classic Bluetooth), the ride data (speed, altitude, gradient, heading) from the phone's GPS and pressure sensor. It reads live sensor data, shows fault codes (DTCs), stores drive sessions locally and visualises configurable dashboards in Jetpack Compose.

> Current version: **1.60.0** (versionCode 200) · minSdk **26** (Android 8.0) · targetSdk **37** (Android 17) · compileSdk **37.1**

---

## At a glance

- **What:** live dashboard for ride and OBD data, developed for my **KTM 990 Adventure**: RPM, speed, temperatures and voltage as tiles, reading fault codes, storing drives and a maintenance logbook locally, virtual gear and fuel gauges.
- **Read-only:** the app only reads (OBD2 modes 01, 02, 03, 07, 09) and never writes to the vehicle — no clearing of fault codes, no coding.
- **Hardware:** Android 8.0 or newer and an ELM327-compatible adapter with **classic Bluetooth (SPP)**. Adapters that only speak BLE do not work. No adapter at hand? The **demo** (simulated values), the logbook, the tracks and the GPS tiles work without one.
- **Status:** a one-person project. Developed and used in practice on **one KTM 990 Adventure** with **one** adapter (MWT_OBD2); other vehicles and adapters are untested. The device tests run on a Pixel 8 Pro (Android 17); older Android versions have not been tried on a device.
- **Written with AI assistance:** most of the code, the tests and the documentation were written with Claude (Anthropic) in Claude Code (the commit trailers "Co-Authored-By" show it too). The requirements, the decisions and the testing on the motorcycle are mine. Automated tests and the AI's own checks are no substitute for an independent review of the code.
- **Do not operate it while riding or driving.** Settings, logbook and history are meant for standstill; the dashboard is built to be read, not to be operated.
- **The displays are not measuring instruments:** gear, fuel gauge and range, the "oil temperature" strip and the maintenance due-dates are estimates derived from other values (RPM, GPS distance, coolant, logbook). The speedometer, the reserve light and the manufacturer's service schedule take precedence.
- **No warranty:** licensed under the Apache License 2.0 (see "License"), use at your own risk. The app is not affiliated with ELM Electronics, KTM or any other vehicle manufacturer; "ELM327" only names the adapter type here.
- **Privacy:** drives, tracks (positions), logbook and settings stay on the device until you export or share them yourself. The network is used only for the optional outside temperature (rounded location sent to Open-Meteo) and for the **maps of the tracks** (the numbers of the tiles a track touches, sent to Protomaps; only after you switch it on, off by default); both are described under "Permissions"; the app sends no automatic crash reports (a crash is stored on the device as a text report that you can read and share yourself; Sentry exists only in a build with a key).

## Download

The finished APK is published as a **GitHub release**: [latest version](https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest). The files have the same names in every version, so these two links stay stable and always point to the newest one:

```text
https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest/download/OBD-Dashboard.apk
https://github.com/tomjanke/adv990de_obd2_dashboard/releases/latest/download/OBD-Dashboard.apk.sha256
```

- **Install:** open `OBD-Dashboard.apk` on the phone; Android asks once whether to allow installing from this source. The app does not update itself: to update, download the newer release and install it over the old one (that works as long as the signing key stays the same). The requirements are under "At a glance".
- **Check the download** (both files in the same folder):

```bash
shasum -a 256 -c OBD-Dashboard.apk.sha256
```

- **Signature:** the APK is signed with a key whose certificate carries only `CN=adv990de`. The SHA-256 fingerprint of the certificate is `3af5a6af749022a94dd56820fa25cd31eed44e19636177e1a82a4f907dd080fe`; the same value is in `scripts/release-cert.sha256`. You can check it with `apksigner verify --print-certs OBD-Dashboard.apk` (build tools of the Android SDK).
- **Tried** only on a Pixel 8 Pro (Android 17). What changes with each version is in the [release notes](../RELEASE_NOTES.md).

## Screenshots

Taken with the debug build on a Pixel 8 Pro in landscape (orange cockpit scheme). **The values come from the built-in ECU simulator "OBD Sim" and from invented logbook entries — not from a vehicle.** The gear shows "–" because the simulator has no GPS; the pictures of the track, following and the roadbook come from a staged ride over an invented track.

![Live dashboard: RPM as a number and bar, simulated oil-temperature strip, four tiles with trend, charge/discharge bar of the on-board voltage, fuel gauge with range](images/en/dashboard.png)

![Details of a recorded drive: the fault code at the start of the drive and the minimum and maximum of coolant temperature and on-board voltage](images/en/drives.png)

![Logbook: maintenance overview with the distance since the last entry and, once an interval is set, the kilometres until it is due](images/en/logbook.png)

![Fuel consumption analysis from the logbook: one bar per refuelling interval and the average](images/en/fuel-consumption.png)

![A track on a map background (invented track, map data © OpenStreetMap contributors): distance, duration, ascent, descent, points, zoom and pan buttons](images/en/tracks.png)

![Following a track: own position on the map, distance to the track, distance covered and remaining, direction choice forward or backward, with the next turn shown at the top](images/en/follow.png)

![Dashboard while following: the roadbook with arrow, distance and progress bar to the next turn and a small map beside it](images/en/hud.png)

---

## Features

**Dashboard**
- **Live tiles:** four freely selectable tiles (RPM, speed, coolant temperature, engine load, fuel level, battery voltage and more) with large numbers and trend lines. The app asks the control unit which values it supports and offers only those; a long press on a tile changes it.
- **RPM bar:** 50 segments with a shift light that blinks above a threshold you set (optionally scaled with the engine temperature), the RPM as digits in the bar, and the **engaged gear** worked out from RPM and speed (you enter the wheel size and gear ratios once; "N" when standing with the engine running).
- **Oil strip:** a simulated oil-temperature strip, red while the engine is cold, yellow while it warms up, green after ten minutes above the threshold.
- **Fuel gauge:** a virtual gauge in the header. It counts the GPS distance since your last fill-up against your range (entered by hand, or learned from the logbook once you have entered the tank capacity) and shows ten segments, the remaining kilometres and a reserve mark. A long press resets it. It is **not** a fuel measurement.
- **Voltage tile with charge bar:** a vertical bar shows whether the battery is charging, barely charging or discharging.
- **Terrain tile:** altitude, gradient and heading from the phone's barometer and GPS; it works without an adapter.
- **How good are the estimates?** The fuel-gauge range learned from the logbook is accurate to roughly ±20 % (one motorcycle, last three fill-up intervals); the reserve (a setting) shows a red mark and turns the number red. In the terrain tile the altitude is "–" until the barometer has been calibrated with the GPS height, the gradient needs at least 100 m of driving and is not shown below 10 km/h, and the heading follows the GPS course above 8 km/h and is held for 30 seconds. Treat all of it as a guide; the speedometer, the reserve light and the manufacturer's schedule take precedence.
- **Speed from GPS** as a fallback when the vehicle reports no speed (the normal case on motorcycles); it keeps running with the screen off.
- **Alarms** for low voltage, hot coolant and a new fault code, as a band over the tiles and as a system notification; the thresholds are selectable, all three are on by default. Voltage notice below 12.3, 12.5 or 12.8 V (default 12.5) and warning below 11.8, 12.0 or 12.2 V (default 12.2), judged only with the engine running; coolant notice from 92, 95 or 98 °C (default 95) and warning from 100, 105 or 110 °C (default 100). A new fault code counts only after two consecutive readings, and the band can be dismissed with a tap.
- **Honest about missing data:** if no current values arrive or they are frozen, a yellow band says so instead of showing old numbers; frozen values trigger a reconnect once.
- **While riding** the main menu can give way to a status row with date, time and outside temperature (optional).
- **Look:** three dark cockpit colour schemes (blue, amber, green) plus a default scheme in light, dark or system; digits in IBM Plex Mono. The screen is dimmed by the light sensor at dusk and at night (can be switched off).

**Vehicle** (read-only: the app never clears or writes anything)
- **Fault codes** (DTCs) with descriptions in three languages, a local history of codes seen earlier, **freeze frame** data and **vehicle info** (VIN and more), all in the "Vehicle" tab. The page says "No fault codes" only after the control unit has answered positively; no answer or a bus error is reported as such, with "Try again". Deleting the history only deletes the app's own copy; the vehicle's fault memory is never touched.
- **Connection report** *(since 1.59.0)*: one tap in Vehicle → Info lists what your adapter and your vehicle answer, as text you read and then copy or share. It sends only read-only commands, leaves out the VIN value and fault codes, and passes no verdict; see [`docs/compatibility.md`](compatibility.md).
- **Preview mode:** without an adapter or a connection the dashboard shows a clearly marked preview (with the reason and the reconnect attempt) instead of invented values. With "Speed from GPS" switched on, the speed tile and the terrain tile show real values from the phone even then; the other tiles say "Connect an adapter".
- **Demo:** "Look at the demo" (on the welcome screen, or the row "Demo (simulated values)" in Settings → Connection, in every build) shows the dashboard with **simulated values** and a yellow band "Demo · simulated values" with a button to end it. The values come from the built-in ECU simulator, **not from a vehicle**. The demo saves nothing: no drive, no fault history, no counters, no notification, no foreground service. Pages that would read from the vehicle (fault codes, vehicle info, freeze frame, connection report) say "Not available in the demo". It starts only while nothing is connected, never reconnects by itself and is never remembered.
- **Logbook** and **maintenance** — see below.

**Logbook**
- Record **fuel, oil and coolant top-ups, chain care, service, tyre changes and chain-kit changes** with date and mileage (typed in by hand); fuel entries also take litres, an optional price and "filled up". Entries can be filtered, edited and deleted with undo.
- **Consumption** is worked out from full-to-full fill-ups: average, best, worst and a bar chart, optionally for only the last 6 months, 1 year or 2 years. Oil and coolant get their consumption per 1000 km.
- **Maintenance:** for each kind you see the kilometres since the last entry and the average distance between entries. If you set an interval (in kilometres, in months, or both), the logbook shows when the next one is due — yellow when soon, red when overdue. The current mileage is estimated from the highest logbook entry plus the kilometres counted by GPS; it is marked as approximate. There are no preset intervals.
- **Reminder:** optionally the app sends a system notification when a maintenance becomes due soon or overdue (off by default; it needs the notification permission; a daily check runs in the background and only uses data on the phone).
- A new full-tank entry can set the fuel gauge to full; a partial fill-up can raise it.
- Export and import as CSV, and part of the backup file.

**Drives and tracks**
- **Drives:** every ride is recorded locally (values, speed, gear, oil-strip colour); the list marks drives with fault codes, the details show the codes at the start and the minimum and maximum of coolant temperature and voltage. Export and import as CSV (one drive or all). Drives older than 90 days are deleted automatically.
- **Managing drives:** delete one drive with the bin or by swiping (undo for ten seconds), or all finished drives at once; the running recording is protected. The share symbol of a drive and the export symbol of the header write one drive or all drives as a CSV (share or save); the upload symbol reads such a file again, with a preview first: every row is checked and rejected rows are named, drives that overlap existing ones are skipped, and nothing is written unless it all goes in. The export page warns when the drives approach the number of rows the import accepts (up to 4 million, fewer on phones with little memory).
- **Tracks:** record a route (it works without an adapter and keeps running with the screen off) and view it as a line, or save it as a GPX file, import GPX files (waypoints appear as points) and export single tracks. If you switch on "Load track maps" in the settings (off by default), the app loads the map of each track on Wi-Fi and draws it behind the line (map data from Protomaps, based on OpenStreetMap).
- **Track details:** a track shows distance, duration, ascent, descent, number of points and start time, with buttons to zoom and pan. The map of a track is a small extract of the world map kept in the app's own storage, so it works offline afterwards; a button loads or updates it by hand (after a confirmation), and the automatic download can be switched off at any time. An unfinished recording is recovered at the next start.
- **Follow a track:** your position, the distance to the track and the progress are shown, forward or in reverse, and the status line says whether you are on the track, off it or at the destination. The dashboard can show a small **roadbook** with an arrow, the distance and a progress bar to the next turn, a small map and the street name from the map. Following keeps running while the app is in the background.
- Tracks are the second section of the "Drives" tab; the recording button sits in the dashboard header. Everything stays on the phone until you share it.

**Data and settings**
- **Welcome screen and pairing help:** a fresh installation starts with a welcome screen with three ways ("I have an adapter", "Look at the demo", "Only logbook and tracks") and "Skip"; it appears once and never by itself after an update from an older version. You can repeat it under Settings → Info & maintenance → Introduction. The **Pairing help** (also in Settings → Connection and from the empty device list) explains in five steps how to pair an adapter and what the app cannot do (classic Bluetooth only, not every motorcycle has standard OBD2). The tip about the usual default PINs is general knowledge, not checked with the MWT_OBD2.
- **Back up and restore:** one page saves drives, logbook, settings, counters, fault history and tracks in one file (or a single CSV) and restores them on another phone, with a preview first. The preview shows what the file contains and what would be added; each part is read separately (an unreadable part does not stop the others), existing drives and logbook entries are never overwritten, the fault history is merged, settings are applied only if they are valid, and the counters (fuel gauge, mileage estimate) are restored only if they fit the logbook. The app backs nothing up by itself (Android's own backup is off): if the app's data is deleted, only a package you saved brings it back.
- **Settings** in six categories (two columns on a wide screen, list and detail on a narrow one) with a search; the main menu has five items: Live, Drives, Vehicle, More, Exit.
- **Languages:** English, German and Spanish, following the system language.
- **Foreground service** keeps the connection while the app is in the background; the **ECU simulator** "OBD Sim" in the debug build lets you try everything without a vehicle (it records drives like a real adapter; the demo in every build records nothing).
- **App logs** (kept 30 days, at most 1000 entries) can be viewed and exported. **Crash reports** are stored on the device as text after a crash (the last 5, 30 days) and can be viewed, copied, shared or deleted; nothing is sent unless you share it. Sentry exists only in a build with a key and can then be switched off.

---
## Hardware requirements

- Android device with **Bluetooth Classic**, from Android 8.0 (the manifest requires the Bluetooth hardware: `uses-feature android.hardware.bluetooth`, `required="true"`; location hardware is optional, `required="false"`)
- **ELM327-compatible OBD2 adapter with classic Bluetooth (SPP)** — used in practice with an MWT_OBD2 on the KTM 990 Adventure; **BLE-only adapters** (e.g. Vgate iCar Pro BLE, OBDLink CX in BLE mode) do not work
- Vehicle with an OBD2 socket (mandatory from about model year 2001 in the EU, about 1996 in the US)
- Other vehicles and adapters are **not tested**. The connection report helps you narrow down what yours answer; reports of others are collected in [`docs/compatibility.md`](compatibility.md).

---

## Build & Run

### Prerequisites
- JDK **21** from JetBrains (the daemon JVM criteria in `gradle/gradle-daemon-jvm.properties`; Android Studio ships the JetBrains Runtime, `~/.gradle/jdks` is found as well). Gradle does **not** download a JDK — see "Checksums"
- **Android SDK** with platform 37.1 (`compileSdk 37.1`). Android Studio creates the file `local.properties` with `sdk.dir` itself when the project is opened (it is in the `.gitignore`); on the command line set the environment variable `ANDROID_HOME` to the SDK instead. If the platform is missing, install it with the SDK Manager of Android Studio.
- Android Studio Ladybug or newer (for Compose Preview / Layout Inspector)
- Optional: ADB in the `PATH` for command-line installation

### Build
```bash
./gradlew assembleDebug
```
The APK is then at `app/build/outputs/apk/debug/app-debug.apk`. The debug build is enough for trying out and developing; `./gradlew assembleRelease` without your own signing key produces an **unsigned** APK that cannot be installed (see "Release build").

The JVM tests need no device:
```bash
./gradlew testDebugUnitTest
```
### Install on a device
```bash
./gradlew installDebug
```
Prerequisite: USB debugging enabled, device connected (`adb devices`).

### Checksums (supply chain)
The Gradle distribution is pinned by `distributionSha256Sum` (`gradle/wrapper/gradle-wrapper.properties`), dependencies and plugins by
`gradle/verification-metadata.xml` (SHA-256, 998 components): if an artifact does not match or is missing, the build fails. **A new or updated
dependency → rewrite the metadata** — the command and the pitfall (`--refresh-dependencies`) are in [`CLAUDE.md`](../CLAUDE.md). Gradle never downloads the JDK on its own (`org.gradle.java.installations.auto-download=false` in `gradle.properties`): there is no checksum for toolchains, and an unnoticed
downloaded JDK would be an unchecked program in the build. If it is missing, the build fails with "No matching toolchains found"; then install it yourself once or deliberately fetch it with
`./gradlew -Porg.gradle.java.installations.auto-download=true help`.

### Debug and release build side by side

The debug build carries `applicationIdSuffix = ".debug"` and is called **OBD Dashboard Debug** in the launcher, so both variants can be installed side by side, each with its own data. The launcher icons differ (release: navy blue, debug: amber). The virtual device "OBD Sim" (the ECU simulator) appears in the device list only in the debug build; whoever wants to test without a vehicle uses it.

---

## Release build

The release build is signed with a local keystore. Key and passwords are **not stored in the repository** but come through environment variables or `~/.gradle/gradle.properties`:

```properties
# ~/.gradle/gradle.properties (NOT in the project folder!)
KEYSTORE_PASSWORD=<your-keystore-password>
KEY_ALIAS=<alias>
KEY_PASSWORD=<key-password>
SENTRY_DSN=<optional-sentry-dsn>
```

By default the keystore is `keystore.jks` in the project root (excluded by `.gitignore`). **Better outside the project tree**
(e.g. `~/.android-keys/<name>.jks`, folder mode 700, file mode 600): then set `KEYSTORE_FILE=~/.android-keys/<name>.jks` in
`~/.gradle/gradle.properties` or as an environment variable (`~/` is resolved). If `KEYSTORE_FILE` points nowhere, **the
release build aborts** (instead of silently building an unsigned APK); with no setting at all and no `keystore.jks` an unsigned APK is built as before.
`scripts/release.sh` refuses the release if the keystore or `~/.gradle/gradle.properties` are readable by other users (`chmod 600`), and
checks that the APK is signed with the certificate from `scripts/release-cert.sha256` (public SHA-256 fingerprint, no secret) — a
wrong key would produce an update that cannot be installed over the installed app. If the key changes on purpose (never without need:
users would have to reinstall), change the fingerprint there as well.

Build the release:
```bash
./gradlew assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

### Release order

1. Raise `appVersionCode` and `appVersionName` in `app/build.gradle.kts` and commit:
   ```bash
   git commit -am "release: 1.9.0 (versionCode 32)"
   ```
2. Build the release: `./gradlew assembleRelease`
3. Install the APK on the device and check it briefly.
4. Tag the release commit and push both:
   ```bash
   git tag -a v1.9.0 -m "Release 1.9.0 (versionCode 32)"
   git push origin main v1.9.0
   ```
5. Record the changes in `RELEASE_NOTES.md`.

**Tag convention:** annotated tags in the format `vMAJOR.MINOR.PATCH`, set on the release commit (that is, the commit the delivered APK was built from). The tags for 1.0 to 1.7.0 were reconstructed from the history afterwards on 21.09.2026; `v1.0` sits on the last commit before the 1.0.1 bump because it has no bump commit of its own.

---

## Tests

```bash
# JVM unit tests (4993 tests, < 30 seconds)
./gradlew :app:testDebugUnitTest

# Instrumented tests (need a device/emulator)
./gradlew :app:connectedDebugAndroidTest
```

| Test layer | Frameworks | Count |
|---|---|---|
| JVM unit tests | JUnit 4 + MockK + kotlinx-coroutines-test | 4993 |
| Compose UI tests | androidx.compose.ui.test + Espresso 3.7.0 + Hilt (`HiltTestRunner`) | 1530 *(measured on 2026-12-20 at HEAD 14542a56 in portrait and at 02705645 in landscape, 1 skipped each)* |
| Room integration tests | Room in-memory + `androidx.test.ext.junit` + `MigrationTestHelper` | 84 (AppLogDao, SensorReadingDao, SessionDao, DtcHistoryDao, VehicleLogDao, AppDatabase migration 1→2→3→4→5→6, database bootstrap with foreign keys, SessionRepository, drive import) |
| End-to-end through the ECU simulator | real `ObdRepository` + `SimulatorObdConnection` | 7 (session, discovery, reading stream, dashboard) |
| Service tests | `HiltAndroidRule` + `GrantPermissionRule` | 10 (ObdForegroundService, notification channel, end of session, remembered service type) |
| Test infrastructure | `HiltAndroidRule` | 2 (own DataStore per test) |
| Previews | `runAndroidComposeUiTest` | 1 (each of the 109 `@Preview` functions is composed on the device and must draw something) |
| Device test of the weather clock | `AndroidJUnit4` | 2 (`elapsedRealtimeSource` against `SystemClock.elapsedRealtimeNanos()`) |

**Test coverage:** the measured line coverage per package is in [`docs/qa/coverage.md`](qa/coverage.md) (with date and version of the measurement). It is re-measured **on demand**, not with every build or release:

```bash
scripts/coverage.sh              # JVM and device tests (about 17 minutes, phone awake and unlocked) — writes docs/qa/coverage.md
scripts/coverage.sh --jvm-only   # JVM tests only (a few minutes, only a lower bound) — writes nothing there
```

Without `-PcoverageReport` nothing changes in the build; the number says which lines a test runs through, not whether it checks them.

---

## Module structure

Single-module app (`app/`), packages under `app/src/main/java/de/adv990de/obd2/`:

```
app/src/main/java/de/adv990de/obd2/
├── bluetooth/       # classic Bluetooth connection, ECU simulator, device list
├── obd/             # ELM327 controller, PID registry and parsers, fault codes
├── data/            # repositories (OBD, drives, settings), Room database
├── ui/              # Compose screens and view models (dashboard, vehicle, trips, tracks, settings, ...)
├── map/ track/      # track maps (PMTiles), recording, GPX, following a track
├── logbook/         # logbook rules: validation, consumption, maintenance, odometer estimate
├── alarm/ terrain/  # alarm rules and notifications; terrain estimators
├── transfer/        # back up and restore: package format, parts
├── location/ weather/
├── di/              # Hilt modules
└── crash/           # local crash reports and the crash reporter (Sentry wrapper)
```

---

## Architecture highlights

### `ObdRepository` as a singleton
The central repository is a Hilt `@Singleton`; the foreground service and all view models share it, no service binding needed.

### Foreground service keeps the connection
`ObdForegroundService` runs with a persistent notification (tapping it opens the app, "Disconnect" ends the session), so the connection survives when the app goes to the background. Swiping the app away ends the session.

### Room with foreign keys
SQLite does not enforce foreign keys by default; Room switches them on, which `ON DELETE CASCADE` relies on.

### PID discovery before live polling
Before live polling the app asks the control unit which PIDs it answers; the dashboard filters the tiles against this set. RPM and coolant temperature are always queried.

### Wake lock only where needed
The screen is kept on only while the dashboard is visible (`FLAG_KEEP_SCREEN_ON`), and released when it is left.

### Display brightness in the foreground: full by day, dimmed at dusk and at night
`MainActivity` sets the window attribute `screenBrightness` (no system setting, so no `WRITE_SETTINGS` permission), only while the app is in the foreground. The light sensor picks one of three levels with a hysteresis and a median over a few seconds, so a flash of light does not flip it; without a sensor, or with the setting off, the app stays at full brightness. Each change of level is written to the app log.

### Live-value typography
Changing values (RPM, speed, temperature, voltage, VIN) are set in **IBM Plex Mono** with the OpenType feature `tnum`, so digits keep a constant width and do not jump on update. The canonical composable is `LiveValueText`.

### Dashboard tiles & status signals
Sensor tiles use `LiveValueTile`: a label at the top left, value and unit at the bottom right, an optional trend line and a 4 dp status side bar (ok, warning, critical). Colours always come from the colour scheme or from the shared status colours, never from fixed values in a screen.

---
## Release procedure

`scripts/release.sh` records the procedure: **first bump the version and commit, then build**, so the revision embedded in the APK is the one of the tag. The script

1. checks beforehand: clean working tree, the version in both detailed READMEs and in the top release-notes entry equals `app/build.gradle.kts`, the tag does not exist yet, keystore and `~/.gradle/gradle.properties` are readable only by the owner;
2. runs the JVM tests and builds `assembleRelease`;
3. checks that the embedded revision is **HEAD**, the signature and the certificate fingerprint;
4. archives the mapping file, the APK checksum and the revision outside the repository;
5. with `--install` installs the APK on the connected device.

`scripts/release.sh --check` only does the pre-check. The **smoke test** on an unlocked device is `python3 -u scripts/smoke.py <versionName> <versionCode>` (start, tabs, exit dialog, app info with version, logcat without a crash; no real adapter); with `--simulator` (debug build) it also checks the data flow against the ECU simulator. Tagging and pushing stay manual: `git tag -a vX.Y.Z -m "Release X.Y.Z (versionCode N)" && git push origin main vX.Y.Z`.

**Publishing** (public, not recallable) is a separate step after tag, push and smoke test; the `gh` CLI must be logged in:

```bash
scripts/release.sh --publish --dry-run
RELEASE_PUBLISH_CONFIRM=X.Y.Z scripts/release.sh --publish
```

`--publish` builds nothing: it takes the APK of the last run, checks that tag, embedded revision, checksum and certificate agree, and creates the GitHub release with the fixed file names `OBD-Dashboard.apk` and `OBD-Dashboard.apk.sha256` and a read-back check. Details and the reasons behind each check are in [`CLAUDE.md`](../CLAUDE.md).

---
## Permissions

The manifest declares the following permissions. **At runtime** the app asks for nothing at start and works without the Bluetooth permission (demo, logbook, tracks, settings; only connecting to an adapter needs it).
Bluetooth, together with notifications, is asked for when you connect to an adapter (a prompt in Settings → Connection and in the pairing help; without the permission no device is listed; once it is granted, tapping a device connects, asking only for the notifications if they are still open); notifications are also asked for when you switch on the maintenance reminder; location only when the respective setting is switched on.
The others are "normal" permissions without a dialog.

| Permission | API range | Purpose |
|---|---|---|
| `BLUETOOTH_CONNECT` | 31+ | Connect to a paired adapter (no `BLUETOOTH_SCAN` since 1.24.9: the app does not scan) |
| `BLUETOOTH` | ≤30 | Legacy Bluetooth (`BLUETOOTH_ADMIN` went away with the BLE scan) |
| `ACCESS_FINE_LOCATION` | all | Source of the speed (opt-in, only asked for when switched on), location for the outside temperature and for recording tracks (there FINE is required, asked for when a recording starts); Bluetooth needs no location |
| `ACCESS_COARSE_LOCATION` | all | asked for together with FINE (Android 12+ lets the user choose between precise and approximate); alone it is enough for the outside temperature |
| `POST_NOTIFICATIONS` | 33+ | Foreground service notification, alarm notifications and the optional maintenance reminder (optional: without it the service runs and the dashboard shows the alarms, only the notifications are missing, and the maintenance reminder cannot show anything; the settings point this out) |
| `FOREGROUND_SERVICE` | all | Foreground service (normal permission, no dialog) |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | 34+ | Service type required from Android 14 (normal permission) |
| `FOREGROUND_SERVICE_LOCATION` | 34+ | Service type `location`: keeps the GPS speed running while the adapter is connected, with the screen off or another app in front — **without** background location ("Allow all the time"), which the app does not declare (normal permission; the type is requested when "Speed from GPS" is on and a location is granted, and during a track recording, also without an adapter) |
| `INTERNET` | all | the weather query (Open-Meteo) and the maps of the tracks (Protomaps), both normal permission; Sentry stays inactive without a DSN |
| `ACCESS_NETWORK_STATE` | all | only reads whether the network is "not metered" (Wi-Fi) and validated, so maps load only there (normal permission, no dialog) |
| `WAKE_LOCK` | all | added by the WorkManager library (since the maintenance reminder): keeps the device awake for the moment the daily check runs (normal permission, no dialog) |
| `RECEIVE_BOOT_COMPLETED` | all | added by the WorkManager library: lets it plan its jobs again after a restart (normal permission, no dialog) |

**WorkManager** (for the maintenance reminder) brings the two permissions `WAKE_LOCK` and `RECEIVE_BOOT_COMPLETED` and a few components through the manifest merge; only the system can bind its job service.

**Outside temperature:** a precise or approximate location is enough. Only while the status row is visible (vehicle moving, setting on, app in the foreground) the app sends the coordinates, rounded to two decimal places, to Open-Meteo (`api.open-meteo.com`), about once a minute; the request carries only the app name and version, and the response is read up to a small fixed limit. A cached location counts only if it is at most 10 minutes old, otherwise the app requests a fresh fix; without a location only the temperature is missing.

**Track maps:** only after you switch on "Load track maps" (default: off) and only on an unmetered network the app asks `build.protomaps.com` (Protomaps) for the tiles a track touches. From the tile numbers the provider can tell roughly where the track lies (a few kilometres accurate) and sees the phone's IP address; no coordinates, names or identifiers leave the device. The list of daily builds comes from `build-metadata.protomaps.dev`. Until you switch it on, nothing goes to Protomaps unless you load the map of a track yourself (button, after a confirmation).

---
## Configuration

### Sentry (optional)
If `SENTRY_DSN` is set at build time (environment variable or Gradle property), the app can send error reports to Sentry. **Without a DSN Sentry is not active** — no network traffic, not even a switch in the app; the published releases are built this way. With a DSN, Sentry starts only after the setting "Send crash reports" (Info & maintenance, default on) has been read, and the setting starts and stops it at once. App info shows whether crash reports are on, off or not included. A crash in the first milliseconds after the process start, before the setting is read, is not reported.

### CSV export of a drive
An export writes `session_<drive>_<UTC time>.csv` (a new file every time) with the columns `timestamp` (milliseconds since 1970), `pid` (e.g. `010C`), `value` (metric, point as decimal separator), `name` (stable English PID name), `source` (`ECU`, `GPS` or `DERIVED` = calculated by the app; empty for old drives) and `session` (the drive ID). The shown gear is stored as PID `GEAR` (`1`–`6` = gear, `0` = "N", `-1` = not determinable) and the colour of the oil strip as PID `OIL_BAR` (`0` red, `1` yellow, `2` green, `-1` grey); both are the displayed values, not a second calculation. The export symbol in the "Drives" section writes all finished drives in one file (`session_all_<UTC time>.csv`); the upload symbol reads such a file again (checked row by row, shown in a preview before anything is written, all or nothing). Known limit: Excel turns the column `pid` into numbers (`0105` → 105); the column `name` identifies the value anyway. The voltage is that of the control unit, not of the battery terminal.

### User settings
Persisted with Jetpack DataStore, in six categories with a search:
- **Connection:** paired device (auto-connect to the last one), reconnect on frozen values (watchdog, 10 to 120 s), reconnect base delay (3, 10 or 30 s)
- **Dashboard & display:** colour scheme, units, dimming in the dark, status row instead of the main menu while riding, speed from GPS, RPM blink threshold, gearbox (wheel circumference and gear ratios, with plausible limits)
- **Alarms:** voltage, coolant and fault-code alarm with two selectable thresholds each
- **Recording:** "Only save sessions with DTCs"
- **Vehicle & Fuel:** range, tank capacity and reserve for the fuel gauge, maintenance intervals and the optional reminder
- **Info & maintenance:** back up and restore, crash reports (the local ones; the switch for Sentry only in a build with a key), app logs, app info and open-source licences

**The two connection times:** the watchdog (10, 20, 30, 60 or 120 s, default 20 s) forces a reconnect when the adapter has delivered no usable reading for that long; plain NO DATA (for example ignition off) never triggers it. The same time applies to frozen values. After a lost link the app tries up to five times, each wait doubling the base delay (the settings show the resulting waits). "Moving" means from 5 km/h until the speed falls below 3 km/h, so GPS noise at standstill does not switch the main menu.

**Location:** if the permission is missing, a note with a button to the app settings appears under the GPS switch and under "Hide navigation bar while driving"; once granted there, GPS speed starts without a restart. The location prompt for the outside temperature appears at most once per installation.

A damaged settings file does not crash the app: it starts with the default values. If you disconnect yourself ("Disconnect", "Exit"), the app does not reconnect on its own; only a lost link triggers reconnect attempts.

---
## Localization

- German (`values-de/`)
- Spanish (`values-es/`)
- English (`values/`) — default language and fallback for every other language

**Which language the app shows is determined solely by the system language of the device** (Android chooses `values-de/`, `values-es/` or `values/`; there is no language choice in the app). Date, time and numbers also follow the device language, independent of the texts.

**Deliberately not translated:** the messages in the app log (English, also in the export), the technical message of an unknown exception (text of the system), the column headers and PID names of the CSV files and the unit abbreviations.

The Spanish texts were translated by Claude (2026-11-02); they have not been proofread by a native speaker. `StringResourcesParityTest` keeps all languages equally complete: the same texts and plural forms, the same placeholders, nothing untranslated (exceptions are in the list of the test).

**The READMEs** exist as a short version (`README.md`, English and German in one file) and as detailed versions in English (`docs/README.en.md`) and German (`docs/README.de.md`).

All UI strings are resolved through `stringResource()`. View models use the `UiText` sealed class so that texts stay testable (no direct `Context` access).

---

## Tech stack

| Area | Library / version |
|---|---|
| Language | Kotlin 2.4.21 |
| Build | Android Gradle Plugin 9.5.3 (built-in Kotlin) · Gradle 9.9.3 · KSP 2.3.13 |
| UI | Jetpack Compose (BOM 2026.11.01, Compose 1.13.x) · Material 3 (1.5.0) · Material Icons 1.7.8 (explicit) |
| Typography | Space Grotesk (UI text) · IBM Plex Mono (live values, tabular numerals) |
| Navigation | androidx.navigation:navigation-compose 2.10.2 |
| DI | Hilt 2.60.1 |
| Persistence | Room 2.8.5 (with Paging 3 integration) · DataStore Preferences 1.3.0 |
| Coroutines | kotlinx-coroutines 1.11.0 |
| Lifecycle | androidx.lifecycle 2.11.1 |
| Crash reporting | Sentry Android 8.66.0 |
| Tests | JUnit 4 · MockK 1.14.12 · Compose UI Test · Room Testing · Hilt Testing |

---

## Contributing and security

Report bugs and suggest ideas as an issue (GitHub offers a form for each); **pull requests only after agreement in an issue** — rules in [`CONTRIBUTING.md`](../CONTRIBUTING.md), conduct in [`CODE_OF_CONDUCT.md`](../CODE_OF_CONDUCT.md). Do **not** report security problems in public but privately through GitHub ("Report a vulnerability", "Security" tab) — see [`SECURITY.md`](../SECURITY.md).

The JVM tests run on every push to `main` and every pull request in GitHub Actions (`.github/workflows/jvm-tests.yml`; the device tests need a phone and do not run there).

## License

The source code is under the **Apache License 2.0** (`LICENSE`, copyright 2026 adv990de, `NOTICE`). The delivered libraries, the two fonts (Space Grotesk, IBM Plex Mono: SIL Open Font License 1.1) and the weather data of Open-Meteo (CC BY 4.0) keep their own licences; the texts are in `docs/licenses/`, the app shows them under App Info → "Open-source licenses". The seven symbols in `AppIcons.kt` come from the Material Icons (Apache License 2.0, Google). The oil can (`ic_oil_can.xml`) is drawn by hand, after the public-domain oil-pressure symbol "Kontrollleuchte Oeldruck.svg" (Wikimedia Commons, author chris828).

## Names and trademarks

Third-party names appear in the text only descriptively: **ELM327** is a product name of the company ELM Electronics and names the type of adapter here; **OBDLink**, **Vgate** and **MWT_OBD2** are names of adapters as examples or the Bluetooth name of the adapter the app was developed with; **KTM** and **990 Adventure** name the motorcycle manufacturer and the motorcycle the app was developed on; **Android**, **Pixel** and the **Material** building blocks belong to Google; **Open-Meteo** and **Sentry** are services or libraries of third parties. **DMD²** (Thork Racing) was the inspiration for the look of the dashboard — no source code, images or fonts come from there. The app is not affiliated with these companies or products.

## Release history

See [`RELEASE_NOTES.md`](../RELEASE_NOTES.md) — chronological changes since version 1.0.

---

## Directory conventions

| Path | Content |
|---|---|
| `README.md`, `docs/README.en.md`, `docs/README.de.md` | The short version (English and German) and the detailed versions in English and German; the two detailed ones have the same structure (`ReadmeParityTest`), the version is only stated there |
| `app/src/main/` | Production code |
| `app/src/test/` | JVM unit tests (4993) |
| `app/src/androidTest/` | Instrumented tests (1530, measured in portrait and in landscape; Hilt + Compose + Room) |
| `app/schemas/` | **In the repo** — Room schema exports for migration tests |
| `docs/qa/` | The measured test coverage (`coverage.md`) and the battery baseline for F12 (`2026-10-19-battery-baseline.md`; the recurring, tested script is under `scripts/battery_baseline.py`) — the recorded drives (CSV) are not in the repo |
| *(not in the repository)* | Plans, specifications, QA report, decision log and evaluations of recorded drives with their analysis scripts are in a private folder next to the repository (in references `<intern>`); the folders `plans/` and `superpowers/` under `docs/` are in the `.gitignore` so that plans created there do not end up in the repository by accident |
| `docs/ideas/` | Feature ideas (not a backlog, nothing decided) |
| `docs/images/de/`, `docs/images/en/` | The screenshots for the READMEs and the website, seven per language (debug app in that language, ECU simulator, invented drives, logbook data and tracks, status bar cut off) |
| `.github/` | Workflow for the JVM tests (`workflows/jvm-tests.yml`, actions on fixed commit SHAs), Dependabot only for these actions (`dependabot.yml`), forms for bug reports and ideas (`ISSUE_TEMPLATE/`) and the template for pull requests (`pull_request_template.md`) |
| `SECURITY.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md` | Security reports, rules for bug reports and pull requests, rules of conduct |
| `gradle/libs.versions.toml` | Version catalogue (single source of truth for dependencies) |

---

## Known limitations

- **No iOS port** planned.
- **CAN bus directly** is not supported — only OBD2 PIDs (modes 01, 02, 03, 07, 09) — the app only reads and never writes to the vehicle (no mode 04).
- **Multi-frame responses** (mode 09 VIN, lengthy DTC lists) are read, but the ELM327 adapters have to support the `AT CAF1` mode.
- **Classic Bluetooth (SPP) only:** an adapter that speaks only BLE cannot be used. A BLE device saved earlier is treated as unknown at start (no auto-connect, choose the device once again).
