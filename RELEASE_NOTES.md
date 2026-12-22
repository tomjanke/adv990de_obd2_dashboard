# Release Notes — OBD Dashboard

## Version 1.61.0 (versionCode 201)

**Changed: the app can now be tried and used without an OBD adapter. There is a demo with simulated values, a welcome screen on a fresh install, a pairing help, and Bluetooth is only asked for where it is needed. Nothing new is sent anywhere, no new permission, no data or setting changes.**

### What changes

- **Demo.** "Look at the demo" on the welcome screen, or **Settings → Connection**, starts a simulated adapter. The dashboard says "Demo · simulated values" and has an "End demo" button. A demo records **nothing**: no drives, no fault history, no alarms, no fuel or distance counting, no background service or notification. It only starts when nothing else is connected, and choosing a real adapter ends it. In **Vehicle**, current fault codes, vehicle info and freeze frame say "Not available in the demo" instead of showing simulated results.
- **Welcome screen** on a fresh install only (not after an update): "I have an adapter", "Look at the demo", "Only logbook and tracks", or "Skip". You can open it again under **Settings → Info & maintenance → Introduction**.
- **Pairing help** (Settings → Connection): five steps from plugging in the adapter to the first values, with a button to the Android Bluetooth settings, and the limits (classic Bluetooth only, tried on one bike with one adapter).
- **No permission gate at start.** The app opens without asking for Bluetooth. It is asked in Settings → Connection or in the pairing help, together with notifications; the maintenance reminder switch asks for notifications when you turn it on. If you refused it, the way to the app settings is shown.
- **Without an adapter** the dashboard shows the GPS speed and the terrain tile if "GPS speed" is on and location is allowed; the other tiles say what is missing.
- **Unchanged:** recording with a real adapter, existing data, database (no migration), the backup package (format 1), package ID and signing key (an update from 1.60.0 is possible), no new permission, no new network use, the vehicle stays strictly read-only.
- **Not verified:** covered by automated tests (JVM 5245 tests; the device suite of 1599 tests ran on a Pixel 8 Pro, 2 skipped, the last run in landscape, portrait only before the final fixes). The demo and the welcome screen were looked at on the phone with the debug build in portrait. **Never seen on the motorcycle.** Not tried by hand: the pairing help pages, granting the Bluetooth permission in the system dialog, a real adapter after this change, and an update on a phone where Bluetooth had been refused. The new English, German and Spanish wording is not proofread.

---

## Version 1.60.0 (versionCode 200)

**Changed: after a crash the app now keeps a short text report on the phone, shows a notice at the next start and lets you read, copy, share or delete it. Nothing is sent anywhere by the app; no new permission, no new network use, no data or setting changes.**

### What changes

- **Local crash reports.** A crash handler writes a text report (app version, Android level, phone make and model, UTC time, process age, thread and the technical stack trace) into the app's private storage, then hands the crash on to the system as before. At most the **last 5** reports are kept for **30 days**, each at most 32 KB.
- **Notice and page.** At the next start a snackbar says the app ended unexpectedly, with "View report". **Settings → Info & maintenance → Crash reports** lists the reports ("New" until you have seen them) and opens one as plain text. You can **share** (a text, no file), **copy**, open the **issue form** (the text is copied first, it is never put into the address), delete one report, or delete all (with Undo for 10 seconds, like the other lists).
- **What is in a report.** The stack trace (an error message can carry foreign text such as file paths or device names) and, added when you open it, the **app log lines of the ten minutes before the crash** (at most 30). Those technical lines can contain the name of your adapter, alarm values, fault codes and the names of files you imported. **No** trips, tracks, positions or logbook entries are added. The page says so; read the text before you share it. An issue on GitHub is public.
- **Nothing automatic.** The report leaves the phone only if you share or copy it. The optional Sentry reporting (only in a build with a key, with its own switch) is unchanged and separate.
- **Website and privacy policy** (published together with this release) describe the local reports.
- **Unchanged:** recording, existing data, database v8 (no migration), backup package (format 1), package ID and signing key (an update from 1.59.0 is possible), no new permission, no new network use, the vehicle stays strictly read-only.
- **Not verified:** covered by automated tests (JVM 4993 tests; the device suite of 1530 tests ran on a Pixel 8 Pro) and the whole path (crash, notice, page, copy) was seen once on the phone with the debug crash trigger, **but never after a real crash on a ride**. Not looked at on the phone: the share sheet, the issue form, delete with Undo, the log excerpt with real lines. A crash in the first milliseconds before the handler is installed, or one caused by a full storage, produces no report. If two crashes follow each other at once, the first report can be lost. The German and Spanish texts are the project owner's own translation, not proofread.

---

## Version 1.59.0 (versionCode 199)

**Changed: a new "Connection report" in Vehicle → Info shows, as text you read and then copy or share, what your adapter and your vehicle answer to a fixed set of read-only commands. Nothing is written to the vehicle, nothing is sent anywhere by the app, no new permission, no data or setting changes.**

### What changes

- **Connection report.** In **Vehicle → Info**, below the VIN, the button "Create connection report" sends ten fixed read-only commands (`ATI`, `ATDPN`, `ATRV`, `0100`, `0120`, `0140`, `010C`, `0105`, `03`, `0902`) and shows the result as plain text: app version, Android level, phone make and model, adapter name, the answer at connect time, the supported-PID ranges, two sample values, the number of stored fault codes and whether the VIN could be read. Every line says `ok`, `no data`, `empty`, `timeout` or `unreadable`; the report passes no verdict ("compatible" does not exist).
- **What it leaves out.** The VIN value, the fault codes themselves (only their number), the MAC address, your position, and all trip and logbook data. You read the text before you share it; it leaves the phone only through "Share" (a text, no file) or "Copy". The button is off without a connection.
- **Read-only and gentle.** No mode 04, no `ATZ`, no setting commands. A timeout becomes a line of the report and does **not** disconnect, so the live display keeps running; only a lost link ends the report (there is no partial report). A report is discarded when the connection changes.
- **Compatibility page and issue form.** New `docs/compatibility.md` (English and German) explains how to create a report and lists what is known so far (one entry: a KTM 990 Adventure with an MWT_OBD2, from the project owner's own measurement of 2026-10-26), and a new issue form "Compatibility report" lets you send a report. Issues are public: read the text first.
- **Unchanged:** recording, existing data, settings, the backup package (format 1), database v8 (no migration), package ID and signing key (an update from 1.58.0 is possible), no new permission, no new network use, the vehicle stays strictly read-only.
- **Not verified:** covered by automated tests (JVM 4934 tests; the device suite of 1513 tests ran in landscape on a Pixel 8 Pro, the portrait suite did not run) and seen on a phone against the built-in simulator "OBD Sim", but **never checked at a vehicle or with another adapter**. The "stored codes" number does not handle the count byte of CAN answers and can be wrong on CAN vehicles. Portrait, the light default scheme, the share sheet and copying were not looked at on the phone. The Spanish texts are the project owner's own translation, not proofread.

---

## Version 1.58.0 (versionCode 198)

**Changed: maintenance can now also be tracked by time (an optional interval in months per kind of maintenance) and an optional, off-by-default reminder notification tells you when a kind becomes "soon" or "overdue". Recording and data are unchanged; the app now includes AndroidX WorkManager, which adds two normal permissions.**

### What changes

- **Maintenance by time.** Each kind of maintenance (chain care small/large, service small/large, tyre change, chain-kit change) can get an optional interval in **months** (1 to 120, no preset values) next to the kilometres. The basis is the **newest entry** of that kind. The logbook overview shows "due on <date>" or "overdue since N days", and the **worse of kilometres and time** decides the colour. The interval dialog has two fields (side by side in landscape, stacked in portrait). The month intervals travel in the backup package (47 exported settings now, package format 1 unchanged). There is no "brake fluid" kind.
- **Maintenance reminder (optional, off by default).** A switch in Settings → Vehicle & fuel starts a daily background check (AndroidX WorkManager, about every 24 hours, started by Android). It posts **one notification per kind of maintenance** when that kind becomes "soon" or "overdue" (by kilometres or time, the worse stage counts) — only when the stage changes, not as a daily repeat. If notifications are blocked, nothing is posted, the settings row says so, and the reminder is not lost (it is sent once notifications are allowed). The dashboard shows nothing (no band). The notification permission is requested at app start as before.
- **WorkManager.** The new dependency adds the normal permissions `WAKE_LOCK` and `RECEIVE_BOOT_COMPLETED` (no dialog) and a few components (a job service only the system can bind, a diagnostics receiver that needs the DUMP permission, an initializer and not-exported parts); see the permissions table in the detailed README. Each daily run starts the app process in the background, so a map download of a track that begins at the same moment can be cut off.
- **Unchanged:** recording, existing data, database v8 (no migration), package ID and signing key (an update from 1.57.0 is possible), no new network use, the vehicle stays strictly read-only.
- **Not verified:** covered by automated tests (JVM 4893 tests; the device suite of 1503 tests ran in landscape only, the portrait suite did not run) and seen on a phone with invented data, but **not checked on a ride**. How the notification sounds and feels was not observed. Manufacturer battery saving (Doze) may delay or prevent the daily check; this was not measured. The current odometer is an estimate that only counts while the app is connected with "Speed from GPS" on, so a kilometre reminder can come late. The Spanish texts are an unproofread translation.

---

## Version 1.57.0 (versionCode 197)

**Changed: the dashboard header is redesigned ("Cockpit Pro"). The RPM band, gear box, track and Bluetooth symbols and one line with the oil strip and the fuel gauge now form the top of the dashboard; the fuel row at the bottom is gone and the tiles are taller. No data, setting or permission changes.**

### What changes

- **Header.** 88 dp high with a hairline below. The RPM band (40 dp) and, to its right, the gear box (now 40 × 68 dp with a 1 dp outline) and two status symbols, each in a 56 dp area: the **track symbol** (the new double-curve route symbol: grey = idle, red with a dot = recording, green with a triangle = following; recording wins over following) and the **Bluetooth symbol** (dot: green connected, yellow pulsing while connecting, red on error). The Bluetooth symbol is tappable (opens the settings) only while not connected, so a mis-tap while riding does nothing. In portrait the order is band, track, Bluetooth, gear box.
- **One line under the band.** On the left the simulated oil-temperature strip, on the right the fuel gauge, in two equal halves with a thin divider. Without a stored range the oil strip takes the whole line. The remaining range, the pump symbol and the unit now stand on the bottom edge of the bar.
- **Fuel row removed.** The 40 dp fuel row at the very bottom of the dashboard no longer exists (this reverses the placement decision of 2026-10-15). A long press on the right half of the line still resets the gauge after a confirmation; that touch area is lower than the usual 56 dp (about 390 × 37 dp landscape, 177 × 31 dp portrait) and is a documented exception.
- **Taller tiles.** Up to 243 dp in landscape (was 200) and 240 dp in portrait (was 170); they are still upper limits and shrink on small windows. The space under the tiles stays empty. With the "Preview · not connected" band the landscape tiles on a Pixel 8 Pro are about 212 dp high.
- **Bottom bar.** The "Drives" tab now uses the same double-curve symbol.
- **Fix.** The reserve mark of the fuel gauge could crash the app when the bar was narrower than the mark (narrow windows); fixed. The status dot no longer mirrors in right-to-left layouts.
- **Unchanged:** all data, settings, recording, the backup package (format 1), no new permission, no new network use, package ID and signing key (an update from 1.56.0 is possible), database v8.
- **Not verified:** covered by automated tests (JVM, and on the phone in portrait and landscape, positions and sizes read as pixels) and seen on the phone with the simulator, but **not checked on a ride, in sunlight or with gloves**. How readable the split line and the narrow fuel bar are (in portrait the bar is only about 69 dp wide, its segments about 6 dp) is for the project owner to judge on a ride. The recording, following and Bluetooth badges and the alarm banner over the new header were not looked at on the phone. The corner clearance (21 dp) was measured on one device.

---

## Version 1.56.0 (versionCode 196)

**Changed: the look of the shared controls. Square shapes, hairlines in the outline colour, a line instead of a pill in the bottom bar, no check mark in a selected segment. Function, measurement and data are unchanged.**

### What changes

- **Square.** Chips, the "Entry" button, cards, menus, the snackbar, the bottom sheet and the date picker lose their rounded corners (one theme setting). Switches, icon buttons and badges stay round; the "Entry" button keeps its fill.
- **Hairlines everywhere in the outline colour.** Top bars, the line above the bottom bar and above the status row, list dividers on all pages, chips, segments and dialogs use the stronger `outline` colour (1 dp). The quieter colour remains only the gap between the dashboard tiles (and the roadbook HUD frame until the dashboard redesign).
- **Bottom bar.** The selected item is marked by a 3 dp line in the primary colour on top instead of a pill behind the icon; "Exit" never gets one. Height and colours of the bar and the status row are unchanged.
- **Segments.** Selected and unselected segments differ by their fill only, no check mark any more (all segment rows: tabs' section switchers, the settings choices, the colour scheme picker, backup, follow direction). In the light default scheme the fill contrast is low (about 1.2 to 1), in the cockpit schemes at least 1.5 to 1.
- **Dialogs.** All 16 dialogs are square with a 1 dp outline border, and a long text scrolls instead of being cut off (the session details already did).
- **Unchanged:** all data, settings, recording and the backup package (format 1), no new permission, no new network use, no new setting or string, package ID and signing key (an update from 1.55.0 is possible), database v8. The dashboard arrangement is untouched (next redesign phase).
- **Not verified:** covered by automated tests (JVM, and on the phone in portrait and landscape, shapes and lines read as pixels), but **not checked on a ride**. Whether the selected segment is easy enough to see without the check mark in sunlight, especially in the light default scheme, is for the project owner to judge. Bottom sheet, menus, snackbar and date picker only follow the new shapes and were not looked at one by one. The pictures in the READMEs and on the website still show the old look (round dialogs, the pill) until the dashboard redesign.

---

## Version 1.55.0 (versionCode 195)

**Changed: the settings page is reorganised into categories with a search, and the app now slides and fades between screens. No new setting, nothing is removed, no data changes.**

### What changes

- **Settings in categories.** The long flat page is now a list of six categories (Connection, Dashboard & display, Alarms, Recording, Vehicle & fuel, Info & maintenance), each with a short status line (for example "Connected: <adapter>", "3 of 3 on", "Range 280 km", "Version 1.55.0"). On a narrow screen you tap a category to open its settings and go back with the arrow; from a window width of 600 dp (the phone in landscape) the list stays on the left and the selected category's settings are on the right. Every setting is where it was, only grouped.
- **Search.** A magnifier in the settings top bar opens a search over all settings (title, description and category, accents and "ß" ignored). Tapping a result opens its category, scrolls to the row and marks it for two seconds.
- **Transitions.** Opening a sub-page slides it in from the edge in 220 ms (and back out on return); switching between the bottom-bar tabs cross-fades in 150 ms. In the narrow settings layout the switch from the category list to a category slides the same way. Live values keep their 180 ms update animation. No spring or bounce anywhere.
- **Unchanged:** all data, other settings, recording, the backup package (format 1), no new permission, no new network use, package ID and signing key (an update from 1.54.1 is possible), database v8.
- **Not verified:** all of this is covered by automated tests (JVM and on the phone, in portrait and landscape), but **not checked on a ride**. The transitions were measured with a paused clock and **never watched by eye**; behaviour with "remove animations" (developer options) and with the predictive back gesture (Android 14+) was not checked. The search was tested with injected text, not the system keyboard; in landscape the keyboard may cover part of the result list. The Spanish texts are an unreviewed translation. Whether the status lines and the two-column layout read well in the sun is for the project owner to judge.

---

## Version 1.54.1 (versionCode 194)

**Small follow-up to 1.54.0: the "History" section of the "Vehicle" tab no longer reads fault codes from the vehicle when you open it. Nothing else in the app changes.**

### What changes

- **"History" reads nothing from the vehicle.** In 1.54.0 (and in every version since 1.33.0) opening "History" also ran the fault-code read, although it shows only data stored on the phone. Now only **"Current"** and **"Info"** read from the vehicle when you open them (and only with a connection); "History" and "Logbook" read nothing. The vehicle stays strictly read-only.
- **What you will notice:** the "Active" badge in "History" appears once "Current" has read the fault codes on this connection (before, opening "History" alone did that). Switching back from "History" to "Current" reads again, so the list is fresh when you look at it.
- **Screenshots and website:** the pictures in the READMEs and on the website (German, English, Spanish, seven each) are retaken with the new five-item bar, and the website texts name the new places (fault codes in the "Vehicle" tab, backup under "More"). These are documentation changes, not part of the app.
- **Tests only:** the nav-label tests now measure each label against its cell and the bar (at 360 dp in English, German and Spanish, and at font scale 1.3: all five labels stay on one line), and a new test pins that "History" reads nothing.
- **Unchanged:** all data, settings, recording and the backup package (format 1), no new permission, no new network use, package ID and signing key (an update from 1.54.0 is possible), database v8.
- **Not verified:** the change is covered by automated tests only, **not checked on a ride**; the five-item bar and the 12 sp labels have been seen on the phone only in the retaken screenshots, whether they read well on the motorcycle is for the project owner to judge.

---

## Version 1.54.0 (versionCode 193)

**Changed: the navigation is reorganised. The bottom bar now has five items (Live, Drives, Vehicle, More, Exit); fault codes, the logbook and the vehicle info moved into a new "Vehicle" tab, and tracks became a section of "Drives". No new feature, nothing is removed.**

### What changes

- **New bar:** Live · Drives · Vehicle · More · Exit. "Exit" stays the rightmost item and still asks before it closes the app. The bar keeps its 64 dp height; its labels are now 12 sp (they were 10 sp), because "Settings" is no longer in the bar.
- **New "Vehicle" tab** with four sections under one switcher: **Current · History · Logbook · Info**.
  - **Current / History:** the fault-code views, as before (the freeze frame stays their sub-page).
  - **Logbook:** the logbook with its overview, analysis and maintenance reminders, moved here from "Drives".
  - **Info:** the vehicle info (VIN), moved here from Settings → Vehicle; the row "Vehicle info" in Settings is gone.
  - **Start section:** the section you used last; on the first visit the logbook, which reads nothing from the vehicle. "Current", "History" and "Info" read from the vehicle when you open them (the read of "History" feeds the "Active" badge), as before, and only with a connection.
- **"Drives" now has two sections:** **Drives · Tracks.** The track list is the second section (it has no back arrow); the place icon in the top bar of the drive list that used to open it is gone. Track detail and following a track remain sub-pages of "Drives".
- **"Settings" is now called "More"** in the bar (new icon: three dots). The page itself is still titled "Settings". The settings group "Vehicle" is renamed **"Vehicle & Fuel"** (it holds range, tank capacity, reserve and maintenance intervals) so that no name appears twice in the app.
- **Unchanged:** all data, settings, recording and the backup package (format 1) are untouched, no new permission, no new network use, package ID and signing key (an update from 1.53.1 is possible), database v8, the vehicle stays strictly read-only.
- **Not verified:** the new structure is covered by automated tests only, **not checked on a ride**; whether the 12 sp labels read well on the motorcycle is for the project owner to judge. The screenshots in the READMEs and on the website still show the old arrangement until they are replaced.

---

## Version 1.53.1 (versionCode 192)

**Hardening: importing a backup package or a settings file can no longer crash the app through deeply nested or specially written JSON. No new feature.**

### What changes

- **What was wrong:** before a JSON file from a backup package is read, the app counts how deeply it is nested, because Android's JSON parser recurses without a limit and a very deep file ends the app with a stack overflow that nothing can catch. That counter could be fooled: Android's parser is lenient (comments, single-quoted strings, unquoted words), and a crafted file such as `[x",[[[` is read differently by the parser than by the counter, so the nesting was not counted.
- **The fix:** outside of strings the counter now accepts only what real JSON uses (`{ } [ ] , :`, blanks, line breaks, digits, letters of `true`/`false`/`null` and number signs) and rejects the file at anything else, instead of copying the parser's leniency. Valid JSON always passes. A rejected file is shown as "could not be read", like any other damaged part; the other parts of the package are not affected.
- **Where it applies:** the settings, counters, manifest and fault history of a backup package, and the weather response.
- **Tests:** JVM 4699 tests (fresh, 0 failures), device suite in full 1315 tests on the Pixel 8 Pro (0 failures, 1 skipped), lint debug and release without errors (one hint: a newer Compose BOM, 2026.12.00, is available; not taken).
- **Not verified:** with a real backup from another phone, and on a ride; the new check is covered by JVM tests only.
- **Unchanged:** package ID and signing key (an update from 1.53.0 is possible), database v8, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---

## Version 1.53.0 (versionCode 191)

**New: the name of the road you are on is shown while you follow a track — on the follow page, in the road book on the dashboard and, if it fits on one line, in the status row.**

### What changes

- **Where it stands:** the road number as a sign ("B 8") and the name next to it.
  - **Follow page:** the first line of the control block. The place is reserved as soon as the track has a map; without a name it shows "–".
  - **Road book (dashboard):** left under the arrow and the distance, full version only. It does **not** make the road book taller and is not part of its screen-reader description (every change of road would otherwise be announced).
  - **Status row:** **only if it stays on one line**, "Hanauer Landstraße · 12.4 km" replaces "On track · 12.4 km"; otherwise the track status stays as before. "Off track", "Destination reached" and "Waiting for GPS" never show a road.
- **Off the track** (more than 30 m away) the name disappears at once.
- **Where the names come from:** the track's own map file (the Protomaps `roads` layer), so no network and no new permission. For every 25 m section of the track the app looks for the nearest named road within 30 m whose direction deviates at most 35° from the track's (both directions count), remembers the answer and calculates the next 2000 m ahead. A new name counts after two fixes in a row; without a hit the last name stays for 10 s. Rail lines (they carry names in the data too), service lanes, footways and paths are not used.
- **Checked with real tiles:** an invented 13 km route near Frankfurt (211 tiles, 7 MB, loaded through the app's own download): on zoom 14 and 15 nearly all residential, main and minor roads carry a name (1813 of 1832 residential roads), about a third of the service lanes. That holds for one area and one build.
- **Tests:** JVM 4693 tests (fresh, 0 failures), device suite in full 1315 tests on the Pixel 8 Pro in portrait (0 failures), lint debug and release without findings. 33 mutation probes against index, search, cache, sections, stability and session: seven survived at first and led to sharper tests, one stays equivalent.
- **Not verified:** never with a real GPS fix, never on a ride, never with the owner's own tracks; the device tests ran in portrait only. The limits (30 m, 35°, 25 m, two fixes, 10 s) are estimates. Roads of the same direction side by side (carriageways) can win wrongly, unnamed ways show "–", and the names are those of the map (OpenStreetMap, local language), not of the road sign. The new texts are not proofread; the Spanish ones are my translation.
- **Unchanged:** package ID and signing key (an update from 1.52.3 is possible), database v8, package format of the backup (format 1), no new network use, no new permission, the position is neither stored nor logged, the vehicle stays strictly read-only.

---

## Version 1.52.3 (versionCode 190)

**Maintenance: the build tools and several libraries are updated. No new feature; the app should look and behave as before, but the Material 3 update (1.4.0 to 1.5.0) has not been compared screen by screen.**

### What changes

- **Build tools:** Gradle 9.8.2 to 9.9.3 (checksum confirmed from two official sources) and Android Gradle Plugin 9.5.0 to 9.5.3.
- **Compose:** the Compose BOM 2026.09.00 to 2026.11.01, which brings Compose 1.12 to 1.13 and **Material 3 1.4.0 to 1.5.0**. Compose 1.13 needs compileSdk 37.1 (before: 37); the build now uses it, the target SDK stays 37.
- **Libraries:** lifecycle 2.11.0 to 2.11.1, Sentry 8.62.0 to 8.66.0 (crash reports are still not active in the published versions, there is no access key built in), kotlinx-serialization 1.12.0 to 1.13.0, and the test library MockK 1.14.11 to 1.14.12.
- **Warnings:** Material 3 1.5.0 marks the old forms of `ListItem`, `Slider` and `rememberModalBottomSheetState` as deprecated. That adds 40 compiler warnings (54 instead of 14), no errors; the code was not changed for it.
- **Checked:** JVM 4630 tests (fresh, 0 failures), device suite in full 1290 tests on the Pixel 8 Pro in portrait (0 failures, 1 skipped: the simulated ride), lint debug and release without findings.
- **Not verified:** whether Material 3 1.5.0 draws anything differently from 1.4.0 (the device tests read pixels, sizes and touch targets, but not every screen; I looked at nothing by hand); Kotlin 2.4.21 is officially approved only up to Gradle 9.7.0 and AGP 9.3.1, the build runs without a toolchain warning.
- **Unchanged:** package ID and signing key (an update from 1.52.2 is possible), database v8, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---

## Version 1.52.2 (versionCode 189)

**Documentation only: the short README now has a Spanish part, and the release notes of the published versions are in English. The app itself does not change.**

### What changes

- **Spanish README (short version):** `README.md` gets a third part "Español" after the German one, with the same seven screenshots (dashboard, drive details, logbook, consumption, track with map, following, roadbook display) in `docs/images/es`. It says that it is my translation, not proofread by a native speaker, and that the detailed READMEs exist only in English and German.
- **English release notes:** `RELEASE_NOTES.md` and the texts of the GitHub releases are written in English from now on. The 29 entries from 1.45.1 to 1.52.1 were translated (my translation from the German, not proofread; "the user" became "the project owner"); the older entries up to 1.45.0 stay German. The GitHub texts of those 29 releases were replaced; tags, APKs and checksums are unchanged.
- **Tests:** a new test holds the Spanish part together (warnings, AI notice, links, images, KTM 990 Adventure); the tests that split the short README by language now stop the German part before the Spanish one. Three mutation probes against the new test were detected.
- **Checked:** JVM 4630 tests (fresh, 0 failures). Not run for this version: the device suite and lint (no code changed since 1.52.1, where the device suite ran with 1290 tests and lint reported 0 errors).
- **Also seen by hand on the Pixel (debug app, real Protomaps source, invented track), no change needed:** loading a map by hand, switching Wi-Fi off in the middle of a download and on again (the download starts over and finishes with 7.0 MB), and "Update map" with a Wi-Fi loss (the old map file stays unchanged and in use). A Wi-Fi with a captive portal counts as not validated, so the app waits and sends nothing.
- **Not verified:** a metered network (mobile data) was not tried; the Spanish texts are not proofread.
- **Unchanged:** package ID and signing key (an update from 1.52.1 is possible), database v8, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---

## Version 1.52.1 (versionCode 188)

**"Load track maps" is now off by default: the app no longer sends anything to Protomaps until you switch it on yourself.**

### What changes

- **Default off (before on):** if you never touched the switch (Settings → Dashboard & display), it is **off** after the update. New tracks then appear without a map ("Loading maps is off"); the button **"Load map"** in the track view loads the map of one track by hand, after a confirmation that names what goes to Protomaps. Maps already stored stay and are drawn. If you have operated the switch before, you keep your value.
- **Switching on is the consent:** the description below the switch now says "Off (default)", that on switching on the numbers of the map tiles of your tracks (roughly the area) go to Protomaps, and that switching on also loads the maps of **all** tracks without a map afterwards — **this can be several GB** (Wi-Fi only, there is no size in advance). There is no additional confirmation when switching on.
- **Website privacy policy (1.9.1):** the legal basis for the maps (section 5.2) is again **consent** by switching on (Art. 6(1)(a) GDPR) with withdrawal via the switch, instead of "legitimate interest"; the tracks row and the feature list say "off by default". **The wording is my draft, not legal advice; the project owner proofread section 5.2 ("fine"), Spanish is my translation.**
- **Test:** a logbook test (`LogbookScreenDeviceTest`) failed in landscape because the tap on the trash can of the bottom row hit the "Entry" button; the test now scrolls the list to the end (the same bug as in 1.51.0 in a neighbouring test). The app was not affected.
- **Checked:** JVM 4629 tests (fresh, 0 failures), device suite in full 1290 tests in landscape (1289 green, 1 skipped: the simulated ride; one red logbook test, see above, afterwards the class 39 of 39 green — **no second full device run**), lint debug and release 0 errors (9 notices about newer versions). The two tests that pinned the old default were red before the change.
- **Not verified:** the switch with the release app by hand and the Wi-Fi change with a real source; the legal basis has not been checked legally; Protomaps' terms of use remain unclarified (the support reply is outstanding).
- **Unchanged:** package ID and signing key (an update from 1.52.0 is possible), database v8, package format of the backup (format 1), 40 settings in the package, the vehicle stays strictly read-only.

---
## Version 1.52.0 (versionCode 187)

**New switch "Load track maps" (Settings → Dashboard & display, default on): off means that nothing goes to Protomaps any more.**

### What changes

- **The switch:** on = as before, every finished track gets its map by itself, on Wi-Fi only. Off = the app schedules nothing any more, neither on import nor on recording nor at start; tracks appear without a map. The state of a track without a map is then "Loading maps is off".
- **Loading by hand:** in the track view, with the switch off, there is the button **"Load map"**. It asks beforehand and names what goes to Protomaps (the numbers of the map tiles, roughly the area); the size is not known in advance. The confirmation of **"Update map"** now says this too.
- **When switching off:** existing maps stay and are drawn (storage is not freed, deleting works by deleting the track). Downloads scheduled by the app itself (waiting or running) are cancelled, the temporary file disappears; a download that you started yourself keeps running. Failed attempts are not retried at the next Wi-Fi while the switch is off.
- **When switching on:** all tracks without a map are loaded afterwards (on Wi-Fi only; with many long tracks this can be several GB, there is no size in advance).
- **At start:** the app reads the switch before it schedules any track; no download ever starts before the read.
- **Backup package:** the setting (`track_maps_enabled`) goes along (40 settings); an older package without it leaves the value unchanged.
- **Website privacy policy (1.9.0):** the legal basis is now "legitimate interest" with objection via the switch instead of "consent without a switch" — a switch that is on by default is not consent. **The wording is my draft, not legal advice, not proofread by the project owner; Spanish is my translation.**
- **Checked:** JVM 4629 tests (fresh, 0 failures), device suite in full 1290 tests (0 failures, 1 skipped: the simulated ride), lint debug and release 0 errors (9 notices about newer versions); 14 mutation probes on the downloader, all detected except one that cannot be tested (a race of milliseconds between cancelling and starting the job). An existing test of the downloader ("an update is not scheduled twice") was rarely unstable because `update` runs in its own coroutine; it now waits until all calls have arrived.
- **Not verified:** switch and cancelling never seen with a real Wi-Fi change and never by hand with a real source (stand-ins and device tests); the legal basis has not been checked legally; Protomaps' terms of use remain unclarified (the switch only limits the amount).
- **Unchanged:** package ID and signing key (an update from 1.51.0 is possible), database v8, package format of the backup (format 1), the vehicle stays strictly read-only.

---
## Version 1.51.0 (versionCode 186)

**Every track gets its map by itself (on Wi-Fi only), the track view shows its size and can update it, and the analysis in the logbook can be restricted to 6 months, 1 year or 2 years.**

### What changes

- **A map per track, without a setting:** as soon as a finished track exists (import, end of recording, at start for tracks without a map), the app downloads its map from the daily build of the Protomaps basemap (vector tiles with OpenStreetMap data) — **only on an unmetered network (Wi-Fi)**, one track after the other; without Wi-Fi it waits, and the track view says so. The map contains the area of the track view (rectangle plus 30 % per side, at least 3 km) up to zoom 12 and a corridor of ±1.5 km around the line at zoom 13 to 15; it is stored as a file in app storage (`track_<id>.pmtiles`), deleted with the track, and drawing uses **only this file** (no reloading when zooming or panning; outside what has been loaded the map becomes coarser or empty). **The "Map" setting and importing a map file are removed;** a file imported earlier is deleted at start. The map also appears behind the line of the mini map in the roadbook HUD.
- **New on the network:** for the first time, information derived from a track (the **numbers of the tiles touched**, i.e. roughly the area, never the points, names or times) goes to a third party (`build.protomaps.com`, via Cloudflare); the request carries only "OBDDashboard/version" as identifier. New permission `ACCESS_NETWORK_STATE` (normal, no dialog): it only reads whether the network is "unmetered". There is **no switch** for this; the privacy policy and the READMEs state it.
- **Map data in the track view:** the new block shows the **size** of the map on the device and the button **"Update map"**: after a confirmation and only on Wi-Fi the app reloads the map from the latest state; the existing map stays in use until the new one is finished and checked, and on an error (including loss of the network) it stays unchanged. After an error that can go away, "Load map" appears there.
- **Time range of the analysis in the logbook:** three chips under "Analysis" and on the detail pages restrict cards, chart and figures (including the average) for fuel, oil and coolant to the last **6 months, 1 year or 2 years**; nothing selected means all values, a tap on the selected chip clears the choice. The intervals that were **completed** within the period count (the reference entry before it may be older). The choice applies to the logbook and the detail pages together and **only until the app ends**; the maintenance overview, the list and the consumption on the rows are not affected.
- **Checked:** JVM 4608 tests (fresh, 0 failures), device suite in full 1288 tests (one logbook list test failed in the full run — a quirk of the test, the tap hit the "Entry" button; fixed, the class then 39 of 39 green, no second full run), lint (debug and release) without errors; mutation probes on both functions and on the download, all detected except one equivalent.
- **Not verified:** updating against the real source and loss of Wi-Fi in the middle of an update were not seen by hand on the phone (only tested with stand-ins); the map never on a ride; the sizes per track measured only for a few tracks (with many long tracks several GB add up); the source can disappear or the request can be prohibited (Protomaps' terms of use for third-party apps are not clarified, an enquiry has been sent, an answer is missing) — then the views show tracks without a map; an update can load the same map again if the state of the source has not changed.
- **Unchanged:** package ID and signing key (an update from 1.50.1 is possible), database v8, package format of the backup (format 1; the map files are not in it), the vehicle stays strictly read-only.

---
## Version 1.50.1 (versionCode 185)

**Waypoints can be shown and hidden on the map, and their names also appear for tracks with many waypoints as soon as you zoom in.**

### What changes

- **Switch for the waypoints:** in the bottom-right corner of the map control panel (next to "Down") a 56 dp button hides the diamonds **and** their names and shows them again. It appears on the view of a track and on the following map, but only for a track with waypoints. The choice survives a rotation, **not** closing the page: the next time it is opened the waypoints are back.
- **Names by waypoints in view:** up to 1.50.0 names were only shown if the whole track had at most 40 waypoints; with more, the map showed only diamonds, even when zoomed in far (in a test file with 58 waypoints in one track's map area they were missing, with tracks of 36 and 7 they were shown). Now the limit of 40 counts only the waypoints that are **in view**: zoomed in the names appear, in an overview with more than 40 in view they stay diamonds.
- **Checked:** JVM 4501 tests (fresh, 0 failures), device suite in full 1273 tests (one logbook test failed once in the full run and was green twice individually, cause not found), lint (debug and release) without errors; four mutation probes on the switch and on the name rule, all detected.
- **Not verified:** never seen with the project owner's real file; with 36 to 40 waypoints in view names can overlap (no collision avoidance); the choice is not stored permanently.
- **Unchanged:** package ID and signing key (an update from 1.50.0 is possible), database v8, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.50.0 (versionCode 184)

**A single track can be exported from the track list, and the waypoints of a GPX file appear as points on the map.**

### What changes

- **Single export in the track list:** every row has, between "Rename" and "Delete", the icon "Export track" (arrow down) with the menu "Save as GPX" and "Share as GPX" — **exactly this one track**, not all. The icon is disabled while an export is running or the track has no points. All tracks at once are still only available as the "Tracks" part of the backup package.
- **Waypoints from GPX files:** when importing, a `wpt` of the file belongs to every track in whose **map area** it lies (the track's rectangle plus a margin of at least 500 m, for large tracks a tenth of the longer side). A waypoint outside every area is not taken over; the preview shows both numbers. The waypoints are stored with the track (new table, **database version 8**) and deleted with it.
- **Display:** in the view of a track and on the following page the map draws the waypoints as **diamonds**; with at most 40 waypoints the name is shown next to them. The roadbook HUD does not show them, and they change neither the line nor the following.
- **GPX export and backup package:** exporting a track writes its waypoints (`wpt`) before the track segment; in the package (`tracks.gpx`) every waypoint appears once before all segments, and on import the map area assigns them again.
- **Checked:** JVM 4501 tests (fresh, 0 failures), device suite in full 1268 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors; 39 mutation probes on the new logic (two equivalent, one that survived at first led to two additional tests).
- **Not verified:** never imported a GPX file with waypoints from third-party software (Garmin, Komoot) and never seen on a ride; the 500 m, the tenth, the diamond size and the limits 40 (names) and 2000 (drawn) are estimates; menu, file dialog and share sheet were not operated by hand (tests with stand-ins).
- **Important when going back:** an update from 1.49.8 is possible (same key, the data stays); the database is raised to version 8, **an older APK can no longer open it afterwards**. No new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.8 (versionCode 183)

**After the app is exited, a newly started app no longer continues the old track, and two bugs are fixed: an endless loading spinner on the map page and a crash when importing a map file.**

### What changes

- **Following ends with the app:** the following session lived only in memory, but for as long as the process; Android often keeps it alive for a while after "Exit" or swiping away, and a newly started app then showed the green play button, the track and the roadbook hint field again. Now the session ends when the activity really ends (not on a rotation) and on "Exit" in the main menu, i.e. under the same conditions as the OBD session. "Disconnect" in Settings or in the notification only disconnects the adapter; a running following stays.
- **Map page of following:** if following was ended on the dashboard while the map page was still in the saved history of the "Drives" tab, an endless loading spinner remained there. Now the page closes.
- **Importing a map file:** if the chosen source throws a runtime exception when opened or read (e.g. a denied permission), the file counts as unreadable instead of ending the app; a half-copied file is not left behind.
- **Checked:** JVM 4452 tests (fresh, 0 failures), device suite in full 1232 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors; mutation probes on the new wiring (three detected, one probe that was built too weakly was replaced by a better one and detected).
- **Not verified:** not reproduced on the device that the process lives on after "Exit"; the failure path is derived from the code, the activity's wiring is only covered by a source-code test (the activity cannot be started in a test). The other two bugs come from a review and have not been triggered on the device.
- **Unchanged:** package ID and signing key (an update from 1.49.7 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.7 (versionCode 182)

**A read error of the settings no longer lets the counters fall back to "nothing stored", and the README images show the current state.**

### What changes

- **Fuel counter and the logbook's kilometre counter:** if reading the stored settings fails (a file error), the counter used to count as "nothing stored" (0 or no counter); the next write would have replaced the real value with the small new one. Now the counter then counts as "not loaded": nothing is written, the kilometres in the meantime are counted along, and the app reads again every 30 seconds. All other settings still read as default values on an error.
- **README images:** seven images (dashboard, drives, logbook, consumption, tracks with map, following, roadbook display) with invented data; the following and roadbook views are still images of a staged ride, not a real GPS position.
- **Tests:** new tests for the counter errors and for the values of the roadbook hint (lead time, dwell time, opacity, path, merging, chord, window); mutation probes on the values, one equivalent change remains.
- **Checked:** JVM 4441 tests (fresh, 0 failures), device suite in full 1230 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors.
- **Not verified:** the read error cannot be forced on the device, the path is only covered by JVM tests with a throwing stand-in; there is no log line for it; the values of the roadbook hint are still estimates, not tuned on a ride.
- **Unchanged:** package ID and signing key (an update from 1.49.6 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.6 (versionCode 181)

**A stored track name is no longer silently cut off in the track list.**

### What changes

- **Track list:** a name such as "2026-11-19 19:52 work2home" did not fit on one line in portrait; the row was limited to one line, and Compose wrapped at the space and dropped the rest without an ellipsis (only "2026-11-19 19:52" stayed visible, the edit dialog showed the full name). Now the name may take two lines and ends with "…" if needed.
- **Title of the track view and the following page:** the same pattern; the name is on one line there and ends with "…" if needed.
- **Checked:** three new device tests read the text layout (all red before the fix), JVM 4429 tests (fresh, 0 failures), device suite in full 1230 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors.
- **Not verified:** no mutation probes; I did not see the fix in the release app (the smoke test does not check the list).
- **Unchanged:** package ID and signing key (an update from 1.49.5 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.5 (versionCode 180)

**After an unexpected polling error the app ends the session cleanly, instead of doing nothing with the connection up and the service running.**

### What changes

- **End the session cleanly:** if polling fails with an unexpected error (a safety net for programming errors; no trigger in production code is known), the app disconnects the adapter itself and ends the foreground service's need for the OBD session. Before, the Bluetooth link stayed up, the notification said "recording", but nothing was reading and nothing reconnected until you disconnected and connected by hand. A running track recording keeps the service alive.
- **No reconnecting:** an error that occurs every time would otherwise end in a loop of connecting and failing (a new drive each round). The error text stays on the dashboard; the app log names the event. Afterwards you connect by hand as after any error.
- **Checked:** JVM 4429 tests (fresh, 0 failures), device suite in full 1227 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors; three mutation probes on the new logic detected.
- **Not verified:** never triggered on the device, because the error cannot be reached in production code; the path is only covered by JVM tests with a stand-in for the pipeline.
- **Unchanged:** package ID and signing key (an update from 1.49.4 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.4 (versionCode 179)

**The roadbook while following appears earlier, goes at the apex and also shows slighter changes of direction; a renamed track shows its new name immediately; the map dialog shows the attribution in landscape.**

### What changes

- **HUD earlier:** the display appears earlier before a change of direction — lead time 12 → 18 s, minimum distance 150 → 200 m, maximum distance 800 → 1000 m (at 80 km/h about 400 instead of 267 m).
- **HUD goes at the apex:** before, it stayed with "0 m" until 15 m behind the end of the bend; now it disappears as soon as the distance reaches 0 m; if the next change of direction is within reach, it takes over immediately.
- **Slighter changes of direction too:** detection starts at 30° instead of 40°; the sensitivity levels are 90° ("Sharp only"), **40°** ("Default", before 60°) and **30°** ("Slight too", before 40°). This also applies to everyone who never changed the setting. On country roads with many slight bends the display now triggers more often; "Sharp only" remains as the counter-measure. **The numbers are estimates after one ride, not tuned on further rides.**
- **Renamed tracks visible immediately:** the following session read the name only at start and kept it until the app was restarted (map page and the "End following" dialog showed the old name). Now the name follows the database; position tracking and the HUD do not start over because of a rename.
- **Map dialog in landscape (bug since 1.49.0):** the attribution "© OpenStreetMap contributors" was cut off in the map file dialog at low height (the text did not scroll). The content now scrolls.
- **Device tests:** a watchdog aborts a hanging test after 300 s with a thread dump; a test that hung in full runs is split per orientation (tests only, no change to the app).
- **Checked:** JVM 4424 tests (fresh, 0 failures), device suite in full 1227 tests (0 failures, 1 skipped: the simulated ride), lint (debug and release) without errors; the rename tests were red against the old state.
- **Not verified:** never seen on a ride with the new values, no mutation run for the new values; whether 18 s lead time and 30°/40° fit will be shown by a ride.
- **Unchanged:** package ID and signing key (an update from 1.49.3 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---
## Version 1.49.3 (versionCode 178)

**New: the roadbook HUD's mini map shows the map.**

### What changes

- **Map behind the line:** while a track is being followed, the roadbook's mini map on the dashboard (full version; the small one on the following page has no mini map) draws the tiles of the imported map file behind its line: forest, meadow, water and roads, muted (no ways and farmland), on the HUD background. Tiles and line coincide exactly, the map rotates with the heading and glides like the line from one fix to the next. Without an imported map the HUD looks as before; the tile cache only exists while a track is being followed.
- **Frame times measured** (debug build, Pixel 8 Pro, landscape, simulated ride over the real Frankfurt file, about 14,000 frames): median 8 instead of 6 ms, 99th percentile 22 instead of 21 ms, janky frames 0.78 % instead of 0.80 %. A per-tile cache is not needed for this.
- **Checked:** JVM 4419 tests (6 new), device tests (2 new); 9 mutation probes, all detected. The full device suite did not run through in one piece: one test hung in the big run (the same as with 1.49.2, green individually, cause open), another was red once (green individually).
- **Not verified:** never seen in the release build and never on a ride, no real GPS; the roads are thin and dark in the HUD palette — whether they are legible on the handlebars will be shown by a ride.
- **Unchanged:** package ID and signing key (an update from 1.49.2 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only. Downloading tiles per track still does not exist.

---

## Version 1.49.2 (versionCode 177)

**New: a status line while following — in the middle of the status row while riding.**

### What changes

- **Status line in the middle:** when the main menu is replaced by the status row while riding (setting "Hide navigation bar while driving" on, in motion) and a track is being followed, it shows **between date/time and temperature** how things stand with the track — even when no roadbook HUD is visible at the moment: "On the track · 12.4 km" (remainder to the finish, below 1 km in metres rounded to 5 m), "Off track · 85 m" (distance to the track, in the warning colour), "Finish reached" (less than 20 m remaining), "Track: waiting for GPS" or "Track: no location". Reason: a ride where following was started only after a few hundred metres and the HUD did not appear — the HUD only appears when a change of direction is within reach, and otherwise there was no feedback at all on whether following was running.
- **Thresholds:** "On the track" applies up to 20 m distance and only ends above 30 m; whoever is off the track is back on it only at 20 m or less. The dead zone prevents flicker, because a GPS fix varies by 5 to 15 m (10 m would have switched at every fix). **The numbers are estimates, not tuned on rides.**
- **Landscape only:** the line appears from a width of 720 dp. In portrait (448 dp) only about 62 dp remain free next to date and temperature, so the display is omitted there.
- **Privacy unchanged:** the position is only read for this while the line is visible (positioning for the following session only runs while the app is visible), and is neither stored nor logged (a source-code test ensures the status line logs nothing).
- **Texts** in German, English and Spanish (Spanish is my translation, not proofread).
- **Checked:** JVM 4413 tests (33 new), device suite in full, lint without errors; 21 mutation probes on rule, formatting, ViewModel, row and wiring, all detected (two only after sharpening the tests for large system font and ellipsis).
- **Not verified:** never seen on a ride and with no real GPS fix; I only saw the line as a rendered preview and in device tests (with a forced width), not in landscape on the device; whether 20 and 30 m fit will be shown by a ride.
- **Unchanged:** package ID and signing key (an update from 1.49.1 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---

## Version 1.49.1 (versionCode 176)

**Fixed: the map did not appear in the view of a track; plus two bugs that only a real map file revealed.**

### What changes

- **The track view shows the map:** in 1.49.0 the view fetched the map but never passed it on to the drawing — only the following page showed it. The device tests of the parts were green; the bug only showed when looking at it on the Pixel with a real map. New: a source-code test that pins the hand-over from the page to the drawing (both pages), and a device test on the view.
- **Importing the first time:** the check for free space ran before the map folder existed, and `File.usableSpace` then reports 0 — the first import of any file failed with "Not enough space". The folder is now created beforehand (new test with the real value).
- **Rivers and living streets:** in a real Protomaps file the kind of a watercourse is in `kind` (not `kind_detail`, as the documentation suggested): rivers and canals were not drawn; living streets (`other`/`living_street`) were missing. Both are now drawn.
- **Seen and measured with a real file:** an excerpt of the Protomaps daily build of 21 Nov 2026 (Frankfurt area, 32 MB, 1687 tiles, levels 0 to 15) is read and drawn (forest, water, ways; light and dark; from the overview down to a 50 m scale). Frame times in the **debug** variant on the Pixel 8 Pro while panning the view (`dumpsys gfxinfo`, about 730 frames): **with map** 3.2 % janky frames, median 12 ms, 90th percentile 18 ms, 99th percentile 23 ms (GPU 5/9/14 ms); **without map** 0.3 %, median 9 ms, 99th percentile 14 ms (GPU 3/4/4 ms). So the map costs about 3 ms at the median and about 9 ms in the worst percent while panning; not measured in the release variant or on a ride.
- **Checked:** JVM 4380 tests, device suite in full, lint without errors.
- **Unchanged:** package ID and signing key (an update from 1.49.0 is possible), database v7, package format of the backup (format 1), no new network use, no new permission, the vehicle stays strictly read-only.

---

## Version 1.49.0 (versionCode 175)

**New: a map behind the track — from a file on the phone.**

### What changes

- **Importing a map file:** Settings → "Map" group → "Map file". The app reads a **PMTiles file** (version 3, vector tiles in the schema of the Protomaps basemap, OpenStreetMap data; tiles uncompressed or gzip; at most 8 GiB). It is copied into app storage and checked; a wrong or broken file leaves the existing map in place and names the reason. The row shows name, extent, zoom levels and size, "Choose another file" and "Remove" (with confirmation). **Nothing is downloaded, the app uses no network for this.**
- **Map layer:** the view of a track and the following page draw **behind the line** forest, meadow, farmland, scrub, water and ways (roads by class, tracks, paths, railway); buildings, names and borders are not drawn. The colours are derived from the colour scheme (contrast to the background, the line stays the clearest shape). Zoom, panning and "Heading up" apply to the map as well. If the track lies outside the file, it says "The map does not cover this track", otherwise "© OpenStreetMap contributors".
- **Without a file** the views draw as before. The map file is **not** in the backup package.
- **Checked:** JVM 4374 tests, device suite in full 1201 tests (Pixel 8 Pro, portrait; one test depended on landscape, fixed in the test), lint without errors. The map has been drawn **only against a small invented test file** (forest, water and road read as pixels), the building blocks (PMTiles reader, tile decoder, style) with mutation probes.
- **Not verified:** never with a real map file and never on a ride; drawing time has not been measured on the Pixel; colours and contrast targets are estimates; the layer names come from the documentation of the Protomaps maps, not from a checked file.
- **Not there yet:** the map in the dashboard's HUD and downloading tiles per track.
- **Unchanged:** package ID and signing key (an update from 1.48.2 is possible), database v7, package format of the backup (format 1), no new network use and no new permission, the vehicle stays strictly read-only.

---

## Version 1.48.2 (versionCode 174)

**Improved: The roadbook HUD is twice as high and 30 % wider in landscape; arrow, map and text grow with it.**

### What changes

- **Larger:** in landscape 624 dp wide (before 480) and as high as the area above the main menu allows (about 220 dp, before 120); in portrait about 212 dp high (before 106), where it stays across the full width. The arrow is 128 dp (before 72), the map in landscape 240 × 222 dp (before 160 × 102), in portrait 150 × 194 dp.
- **Text and map grow with it:** the distance is shown at 44 sp (landscape; before 24 sp) and shrinks for long values such as "1.2 km", the "then …" line is larger, lines, apex and position arrow of the map are correspondingly thicker.
- **Price:** while the HUD is shown, in landscape it covers the whole upper area with the tile values and the fuel row, in portrait the upper tile row. It only appears briefly before a change of direction. The labels of empty tiles may show faintly through the semi-transparent surface (92 %).
- **Checked:** JVM 4178 tests, device suite 1188 tests in full (Pixel 8 Pro, landscape), one run of which had an error in a settings test (space in landscape, fixed in the test, class 23/23). New test: distance, "then …" and map stay apart in the wide HUD and are not cut off.
- **Not seen:** never with a real GPS fix and never on a ride.
- **Unchanged:** package ID and signing key (an update from 1.48.1 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.48.1 (versionCode 173)

**Improved: The roadbook HUD is larger, the map shows the route ahead, and fading in and out is smooth.**

### What changes

- **Larger:** in portrait about 106 dp high (map 144 × 88 dp, arrow 64 dp), in landscape about 120 dp (map 160 × 102 dp, arrow 72 dp, 480 dp wide). It thus reaches just into the value row of the upper tiles, the digits stay free (calculated, not measured on the real landscape tile with the fuel row).
- **Map excerpt cropped to the route:** the scale is chosen so that the whole route ahead including the apex of the bend and 20 m behind you fit; the route is drawn about 1.5 times larger than before. **Your position is always in view**, with a margin: bottom left before a right bend, bottom right before a left bend, centred on the straight.
- **Smooth fading in and out:** fading in about 0.6 s with a gentle ease-out, fading out about 0.9 s, the next change of direction is cross-faded. Opacity, bar and the map glide from one GPS fix to the next instead of jumping every second (the map runs about 1 s behind the fix).
- **Checked:** JVM 4178 tests, device suite 1187 tests (Pixel 8 Pro; in the full run seven tests were red, four of them because of an error in the test in landscape, now fixed and green individually; a second full run did not take place), lint without errors. The smoothing was measured on a recording from the Pixel (fading in before about 0.15 s with jumps every second, now about 0.56 s continuous).
- **Not seen:** never with a real GPS fix and never on a ride; while it is shown, the HUD covers a larger part of the upper tile row than before.
- **Unchanged:** package ID and signing key (an update from 1.48.0 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.48.0 (versionCode 172)

**New: following as a session with a roadbook display and auto-zoom.** You start following on a track's page and then switch to the dashboard: there the record button shows the following as a **green circle with a small play triangle**, and shortly before a significant change of direction a discreet **roadbook display** fades in.

### What changes

- **Following is a session, in memory only** (ending the process ends it): it survives the switch from the map page to the dashboard. The dashboard gets **no additional button, no map and no track functions** — only the green button. A tap on it opens a dialog with "Open map" and "End following"; a tap outside closes it. When a second track is started, the app asks whether the running one should be replaced. **Recording and following do not run at the same time** (a notice says so in both places).
- **Roadbook display:** before a significant change of direction of the line, the **distance in metres and as a bar**, an **arrow** with type and direction ("Right", "Sharp left", "Hairpin" …), an **excerpt of the track** as a mini map (heading up, position at the bottom, apex marked) and, if the next change follows closely, a line "Then …" appear above the tile grid (landscape: 380 dp wide, portrait: across the width; about 88 dp high). The threshold at which it fades in grows with speed (12 seconds of lead time, 150 to 800 m); the display fades in gently (200 ms) and out (500 ms) and disappears when the change has been passed. **At the finish** it says "Finish"; the session remains until it is ended. If an **alarm** is active, the alarm banner takes precedence and the roadbook is gone. The following page has a compact version without the mini map.
- **Ending in the header:** on the following page there is an "End" action at the top right (in addition to the button at the bottom); on the dashboard the green button with its dialog ("Open map | End following") ends the session.
- **No route guidance:** the app only knows the shape of the line. A bend and a junction cannot be told apart, and a route with many hairpins often triggers it. No sound, no announcement.
- **Settings (Dashboard & display):** "Roadbook while following" (default on) and "Sensitivity" with three levels — **Sharp only (90°)**, **Default (60°)**, **Slight too (40°)**. Both go into the backup package (now 39 settings).
- **Auto-zoom in both map views:** the map on the following page zooms with the speed — close when slow, wide when fast (span 150 to 1500 m, smoothed, dead band 15 %, animation 600 ms). This applies in **"Heading up"** and in **"North up"**; panning or zooming yourself switches off the following in "North up", a double tap and the middle button bring it back.
- **Positioning only while the app is visible:** the position is only read while the dashboard or the following page is visible (one fix per second, five seconds of overrun); there is **no following in the background** and no foreground service for it. The progress on the line is kept. The position is neither stored nor logged.
- **Checked:** JVM 4174 tests, device suite 1184 tests (Pixel 8 Pro, landscape) and lint without errors; the thresholds for the changes of direction were tuned on three real GPX files of the project owner (the files are not in the repository), the rest is tested with injected fixes.
- **Not seen:** never with a real GPS fix and never on a ride; the thresholds (detection, fade-in threshold, zoom curve) are estimates; while it is shown, the HUD covers the top roughly 100 dp of the tile grid (labels, upper edge of the graphs); the battery consumption of one fix per second with the dashboard visible has not been measured; Spanish texts are my translation.
- **Unchanged:** package ID and signing key (an update from 1.47.2 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.47.2 (versionCode 171)

**Improved: The map while following shows your position in colour, can be oriented in the direction of travel, and two display bugs are fixed.**

### What changes

- **Heading up:** on the following page an additional button (bottom left of the control panel) switches the map. The map rotates so that the **direction of the track at your position** points up; your position sits at the bottom centre (in the view: 65 % of the height), so more of the route ahead is visible. One finger pans the map — and with it your position, which can never be pushed out of view —, two fingers zoom around the fingers, the middle button and a double tap bring the position back. The north arrow rotates with it. A second tap on the button returns to the fitted view with north up; without a position it stays north up. The rotation takes 350 ms and takes the shorter way.
- **Panning with one finger:** in the north-up view the strict rule "the track stays inside the frame" still applies (wish from 1.47.1) — one finger pans only where the track extends beyond the window in that direction; with "fitted" nothing moves. The free view is in "Heading up".
- **Your position in colour:** arrow, dashed distance line and foot point are blue (with a white ring) and are therefore no longer confused with the finish marker.
- **The distance text no longer hides the line:** it sits next to the line, preferably above it, and switches sides or moves if it would otherwise stick out of the view.
- **"Forward" instead of "As recorded":** the wording was not legible in the button (English "Forward", Spanish "Adelante"); the selection segments no longer show a check mark, and the text shrinks instead of being cut off.
- **Map buttons as icons:** "Fit" (German "Anpassen") broke to "Anpasse" in the button; all buttons are now icons with a description for TalkBack.
- **Checked:** JVM 4098 tests, device suite 1128 tests (Pixel 8 Pro, portrait) and lint without errors; the drawing is read as pixels (arrow, direction, distance text, north arrow, panning, double tap). **Mutation probes:** 18 changes, 4 of them not detected at first (anchor position of the position, behaviour without a position, distance of the text, check mark in the segment) — all detected after additional tests.
- **Not seen:** never with a real GPS fix and never on a ride; the map was not operated by hand on the phone (device tests with injected gestures and rendered previews); the rotation follows the **direction of the track**, not the GPS course (with loops and return paths it may follow the wrong half at one point); the control buttons (168 dp) can cover the position or the track even more; the run was done in portrait only (the project owner rotates the phone); Spanish texts are my translation.
- **Unchanged:** package ID and signing key (an update from 1.47.1 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only, the position is neither stored nor logged.

---

## Version 1.47.1 (versionCode 170)

**Improved: The map while following can be zoomed, the track stays inside the frame, and a line shows the distance to the track.** In addition, "Reverse" is now drawn correctly.

### What changes

- **Zooming with two fingers:** the map (track view and following) zooms around the midpoint of the two fingers; dragging with one finger pans, a double tap fits the view again, the buttons stay. A rotation of the fingers is ignored, north stays up.
- **The track stays inside the frame:** neither zooming nor panning pushes it out of view; zooming out only goes as far as "fitted", and the drawing is clipped at the edge of the map. If the visible area is larger than the track in one direction, the track is centred there — so the point under the fingers stays in place only in the direction where there is still room.
- **Distance to the track on the map while following:** a dashed line leads from the nearest point on the track to your position (the arrow pointing in the direction of the track), with the distance next to it; if you are outside the view, the arrow sits at the edge. Below about 28 dp of distance no line is drawn. The line leads to the **nearest point of the track**; with loops and return paths this can be a different part than the one you are riding on.
- **"Reverse" is drawn correctly:** the line runs in the chosen direction, start and finish markers swap places.
- **Checked:** JVM 4076 tests, device suite 1108 tests (Pixel 8 Pro) and lint without errors; the drawing is read as pixels (foot point, line, distance text, clipping, zoom around the fingers) and covered by mutation probes: of 30 changes, 22 were detected immediately, the other 8 only after additional tests and then all.
- **Not seen:** never with a real GPS fix and never on a ride; the map was not operated by hand on the phone (only device tests with injected gestures and rendered previews); the control buttons at the bottom right can cover the start, the finish or your own position; the distance label sits at the middle of the line and partly covers it at short distances; Spanish texts unchanged (my translation).
- **Unchanged:** package ID and signing key (an update from 1.47.0 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only, the position is neither stored nor logged.

---

## Version 1.47.0 (versionCode 169)

**New: tracks can be imported, followed and taken along in the backup package.** This completes the "Tracks" feature set (F8), except for a map background.

### What changes

- **Importing GPX:** the "Import" icon in the top bar of the track list opens the "Back up and restore" page in import mode. A GPX file (or `tracks.gpx` in a package) is imported with a **preview and a checkbox per track segment**: name, distance, points, segments without time, skipped points. **Duplicates** (same name, same number of points, same first and last point) are only counted and can never be selected; "Select all" and "Select none" appear from two new segments. Nothing is written until "Import", all or nothing. Waypoints are read but not taken over.
- **Following:** in the view of a track, "Follow this track" opens a page with the map and your **own position**, the **distance to the track**, the distance covered and the remainder, a progress bar and the choice "As recorded | Reverse". **No route guidance:** no sound, no announcement, no warning when you deviate — the app only shows where you are. The position is used only on this page and is neither stored nor logged; the screen stays on while the page is visible.
- **Tracks in the backup package:** on the "Back up and restore" page there is the part **Tracks** (`tracks.gpx`, one `<trk>` per finished track, oldest first). It is **never preselected** and only in the package, not as CSV. **The file contains your routes** — a note says so; whoever receives the package knows your routes.
- **Checked:** JVM 4054 tests, device suite 1092 tests (Pixel 8 Pro) and lint without errors, mutation probes on the core, ViewModels, exporter and user interface (the rows of selection, following and export are each covered by probes).
- **Not seen:** never with a real GPS fix and never on a ride; the assignment for loops, return paths and GPS jumps rests on estimated values, not on real routes; no GPX file from a third-party app (Garmin, Komoot, map app) imported and no file of this app opened there; file dialog and share sheet not operated by hand; the battery consumption of one position fix per second while following has not been measured; for very many or very long tracks the export gives no notice (the import rejects more than 64 MiB or 2 million points). The Spanish texts are my translation, not proofread.
- **Not there yet:** map background.
- **Unchanged:** package ID and signing key (an update from 1.46.3 is possible), database v7, package format of the backup (format 1; one new entry `tracks.gpx`, older apps ignore it), the vehicle stays strictly read-only.

---

## Version 1.46.3 (versionCode 168)

**Changed: The night level of the brightness is darker.** On a ride in the dark (log: 21 lx) the night level at 20 % was still too bright, although the glare was "much better" than before. The night level is now 10 %.

### What changes

- **Night level:** 10 % instead of 20 % (window value 0.1 instead of 0.2). Day (100 %) and dusk (50 %), the thresholds (day from 1,200 lx, night below 30 lx), the smoothing and the "Dim in the dark" switch stay.
- **Why 10 %:** the system value of the Pixel in a dark environment is about 0.09 to 0.1 — so the night level roughly matches what the phone would choose by itself in the dark. This is my choice, not measured; if it is still too bright or too dark, it is a single constant.
- **Checked:** JVM 3932 tests (device suite and lint not repeated: only a constant changes, together with tests and docs).
- **Not seen:** how 10 % feels on a ride and whether the display stays readable against backlight (street lamps).
- **Unchanged:** package ID and signing key (an update from 1.46.2 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.46.2 (versionCode 167)

**New: A track can be saved or shared as a GPX file.** In the view of a track, the top bar has "Save as GPX" and "Share as GPX". This lets a recorded route be taken to a map app or another device.

### What changes

- **Saving and sharing:** "Save" opens the system's file dialog, "Share" the share sheet. The file is named `track_<name>_<time>.gpx` (GPX 1.1, one track segment with time and elevation where known, without speed). The name is never a path: special characters become underscores, at most 40 characters.
- **The file contains your routes:** every point of the track including its time. Whoever receives it knows the route; a note below the figures says so. The app sends nothing by itself.
- **Only with points:** a track without points does not have the buttons. A running recording is exported with the points up to now.
- **Written safely:** the file is first created in the cache and is only released on success; an error leaves no half-written file. Exports in the cache are removed after one day.
- **Checked:** JVM 3932 tests, device suite 1038 tests (Pixel 8 Pro), lint without errors, mutation probes on the naming logic, exporter, ViewModel and screen. On the Pixel the file is written with a real database and a real FileProvider and read back with the system's parser.
- **Not seen:** the system's file dialog and share sheet by hand; the file in a third-party app (map app, Garmin, Komoot); a real track recorded on the road (only invented coordinates); very long tracks with hundreds of thousands of points. The Spanish texts are my translation.
- **Not there yet:** GPX import, tracks in the backup package, following a track, map background.
- **Unchanged:** package ID and signing key (an update from 1.46.1 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.46.1 (versionCode 166)

**New: The brightness drops at dusk and at night.** Until now the screen in the app was always at full brightness; in the dark the phone reflected in the visor. Now the phone's light sensor picks one of three levels.

### What changes

- **Three levels:** day 100 %, dusk 50 %, night 20 %. The level changes with hysteresis (day from 1,200 lx, back to dusk below 800 lx; night below 30 lx, back to dusk from 50 lx) and follows the median of the last five seconds: a short flash of light does not tip it, a real change takes about three seconds.
- **Setting:** Settings → Dashboard & display → "Dim in the dark", **on by default**. Off means full brightness always, as before. The setting goes into the backup package (now 37 settings).
- **No permission:** the light sensor needs none; the app still only changes the brightness of its own window while it is in the foreground. Without a light sensor it stays at full brightness.
- **Log for tuning:** every level change is in the app log with the measured lux value (`Brightness level DAY -> DUSK (median 85 lx)`).
- **Checked:** JVM 3901 tests, device suite 1025 tests (Pixel 8 Pro; on the first full run 22 `BottomNavTest` were red because of a missing stub line in the test, afterwards the class alone was green, no second full run), lint without errors, mutation probes on the logic and on the switch. Seen on the Pixel: in room light the app requests 50 %, on the home screen the system value applies.
- **Not seen:** the night level (no dark room), the brightness actually emitted (only the requested one was read), the effect on the motorcycle and in the visor. **The thresholds and the values 0.5 and 0.2 are estimates, not measured**; on the handlebars the sensor may be distorted by the visor. On a cold start in the dark the display briefly stays at 100 % until the first sensor value arrives. The Spanish texts are my translation.
- **Unchanged:** package ID and signing key (an update from 1.46.0 is possible), database v7, package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.46.0 (versionCode 165)

**New: tracks. The app records routes and shows them as a line.** The "Tracks" icon in the top bar of "Drives" opens the list; a record button on the dashboard and a button in the list start and end the recording. This is a first version: a route can be recorded, viewed, renamed and deleted, but not yet exported.

### What changes

- **Recording:** Recording also runs without an adapter and after the app has been swiped away, in the shared foreground service (type `location`, notification with "End track"). It needs precise location; if it is missing, the list shows a notice with a button to the app settings. Ending asks for confirmation first. The app still declares no background location.
- **Which points are stored:** only points with an accuracy of up to 30 m and while moving (from 2 km/h), with a minimum distance (5 m, after 10 s 2 m). The numbers are my choice and have not been measured on the vehicle.
- **List and view:** per track name, distance and duration. The view draws the route as a line **without a map background**, with start and finish markers, scale and north arrow. Zoom, panning and "Fit" work through buttons (56 dp); dragging and double tap are only additional. At most 2000 points are drawn; distance and bounds are computed from all of them.
- **Managing:** rename; delete with a 10-second "Undo" (the running recording cannot be deleted). **Tracks are never deleted automatically**, unlike drives after 90 days.
- **Database v7:** two new tables for tracks and points; existing data stays (migration written by hand, tested). No way back to older APKs without clearing the app data (as since v3).
- **Privacy:** Positions stay on the device. They are not in the app log and are not transmitted; they also do not go into the backup package (not built yet).
- **Not there yet:** GPX export and import, including tracks in the backup package, following a track (own position on the track), map background. The building blocks for GPX (reader and writer) are in the code, the user interface is still missing.
- **Checked:** JVM 3876 tests, device suite 1020 tests (Pixel 8 Pro), lint without errors; the pure parts with mutation probes.
- **Not seen:** the user interface by hand on the device, never a real GPS fix, never a drive with recording on the motorcycle; battery consumption of a long recording and the behaviour of the service with the screen off have not been measured. The Spanish texts are my translation and have not been proofread.
- **Unchanged:** package ID and signing key (an update from 1.45.5 is possible), package format of the backup (format 1), the vehicle stays strictly read-only.

---

## Version 1.45.5 (versionCode 164)

**Quality review: nine bugs fixed, most of them rare or only visible in landscape.** Reason was a review of the code from 13 to 15 November; there are no new features. Only bugs that can be shown as a flow in the code or seen failing in a test are fixed.

### What changes

- **Double tap while navigating:** A second tap on a row in Settings, App info or the logbook opened the subpage twice; a second tap on the back arrow went back two levels (from a Settings subpage to the dashboard). Now every tap opens the page once, and the arrow closes only its own page. Confirmed on the Pixel 8 Pro: two new tests were red before.
- **Logbook:** A second tap on "Save" (or the "Done" key) created the same entry twice while the page was still fading out. After a successful save no further tap counts.
- **Freeze frame:** The page could not be scrolled; in landscape the rest of the list was cut off. Without effect on the motorcycle the app has been tried on (the control unit only answers mode 01); other vehicles report more values.
- **Connection:** If the user disconnected during an auto-connect, the error path still started up to five connection attempts. A timeout of the caller was also reported as "adapter does not respond".
- **"No current values" display:** If a cycle arrived exactly at the end of the 10-second period, it was still reported as stale. And after a session error with the connection still up, every GPS fix merged the last values again as current.
- **Counters:** The fuel counter and the logbook's kilometre counter could, in very rare cases (read error at start, two logbook reports within the first milliseconds), overwrite a stored value or stop writing the distance since a reset in a throttled way.
- **Reviewed without findings:** most of the app, including alarms, pipeline, database, navigation, settings and the backup page. The list is in `CLAUDE.md`.
- **Not measured:** none of the bugs on the vehicle; several are derived and have not been reproduced (the reasons are in `CLAUDE.md`). Open and unchanged: fault codes from multi-line responses, a read error of the settings looks like "nothing stored" to the counters, and the tank-capacity dialog for languages with non-Latin digits.
- **Unchanged:** recording, database (stays at **v6**), package format (stays format 1), permissions, package ID and signing key (an update from 1.45.4 is possible). The vehicle stays strictly read-only.

---

## Version 1.45.4 (versionCode 163)

**The export page warns before the drives become too large to be imported again, and the import accepts more.** Reason: the drives export had no limit while the import did — the app could have written a backup that it can no longer read itself.

### What changes

- **A notice in two stages:** If drives are selected, the export page shows a yellow early warning with the percentage from 80 % of the import limit. If the drives are above the limit, a red warning appears: the app cannot import the drives of this file again, but the other parts of the backup it can. Exporting remains possible in both cases.
- **Higher import limit:** 4 million readings instead of 1.5 million. The file limits move with it: drives CSV 256 MiB (before 96), package in total 320 MiB (before 128).
- **The limit depends on the device:** It is the app memory of the device divided by 64 bytes per reading, at most 4 million. On the Pixel 8 Pro the full 4 million apply, on a device with half as much app memory a little over 2 million. A file that is too large is therefore rejected instead of ending the app; a backup from a large device can consequently be rejected as "too many rows" on a smaller one.
- **Measured, not estimated:** On the Pixel 8 Pro (debug build, generated files) a reading that has been read occupies 15.6 bytes, at the peak about twice that. 4 million readings could be read and written, even with 96 MiB of memory otherwise occupied; reading about 28 s, writing about 50 s (a running recording waits that long). Not measured: a real file of this size, the release build and a device with less memory.
- **More robust against crafted files:** The manifest of a package and the weather service's response are checked for excessive nesting before they are read (as settings and counters already were). Such a file could have ended the app; the crash has not been reproduced.
- **Unchanged:** recording, database (stays at **v6**), permissions, package format (stays format 1), package ID and signing key (an update from 1.45.3 is possible). The vehicle stays strictly read-only.

---

## Version 1.45.3 (versionCode 162)

**No more "Allow all the time".** The app no longer asks for background location. GPS speed keeps running as long as the adapter is connected.

### What changes

- **Permission removed:** `ACCESS_BACKGROUND_LOCATION` is no longer in the manifest, and after switching on "Speed from GPS" the app only asks for precise location. An "Allow all the time" permission granted earlier no longer has any effect.
- **GPS with the display off or another app in front:** The foreground service gets the type "location" as soon as "Speed from GPS" is on and a location permission (precise or approximate) is granted. The system then keeps delivering location data even when the app is no longer visible — checked on a Pixel 8 Pro: after "Home" the location subscription stayed active, with a service without this type it became inactive.
- **Setting text:** "Speed from GPS" now says that the speed keeps running as long as the adapter is connected, even with the screen off or another app in front (English, German, Spanish).
- **Not checked:** display off (the phone could not be locked for this) and restarting the service from the background if it had ended before. If a start fails, the connection stays up and the app log names the reason.
- **Unchanged:** features, recording, database (stays at **v6**), package ID and signing key (an update from 1.45.2 is possible). The vehicle stays strictly read-only.

---

## Version 1.45.2 (versionCode 161)

**When importing a file, the app now shows which file it was and why it failed.** Reason: a "The file was not recognised" message could not be investigated, because neither the file name nor the cause was recorded anywhere.

### What changes

- **File name in the error message:** If importing fails, the name of the chosen file ("File: …") is shown above the reason. A wrongly chosen file (another folder, a similar name) is noticed immediately. The app does not name the folder: the system dialog does not hand out a reliable path.
- **Cause in the app log:** An error while checking or writing is now logged as a WARN line in the app log ("Import check failed for 'name.zip': …" with class and message). Until now an unreadable file left no trace there; only parts that failed while writing were logged.
- **"Not recognised" only for unknown files:** Every other read error (a quotation mark that is never closed, too many logbook rows, a bug in the program) now says "The file could not be read". Before, a program error also appeared as "not recognised" and sent people down the wrong track.
- **Unchanged:** features, recording, database (stays at **v6**), permissions, package ID and signing key (an update from 1.45.1 is possible). The vehicle stays strictly read-only.

---

## Version 1.45.1 (versionCode 160)

**New signing key.** Functionally this version is identical to 1.45.0; only the key the APK is signed with has changed.

### What changes

- **New key without a name:** The APK is signed with a new key whose certificate carries only `CN=adv990de` (no company name, no person). The fingerprint is public in `scripts/release-cert.sha256` and in the installation block of the GitHub release.
- **An update from 1.45.0 is not possible:** Android only installs an update signed with the same key, even with the same package ID. If you installed 1.45.0 with the old key, proceed like this: in the old app use **"Back up and restore" → save a package** and keep the file outside the phone, **uninstall** the app, install 1.45.1, grant the permissions (Bluetooth, notifications) again, then **import** the package. The package carries drives, logbook, settings, counters and fault history. **Not included:** the paired adapter (choose it again), permissions and the crash-report switch.
- **From this version on the key stays:** later versions are signed with the same key and can be installed over 1.45.1.
- **Release script:** `scripts/release.sh --publish` creates the GitHub release (fixed file names `OBD-Dashboard.apk` and `OBD-Dashboard.apk.sha256`, checksum and certificate in the text); `--publish --dry-run` checks everything without creating anything. A release is only published after the version has been confirmed explicitly.
- **Unchanged:** features, recording, database (stays at **v6**), permissions and the package ID. The vehicle stays strictly read-only.

---

## Version 1.45.0 (versionCode 159)

**Daten sichern und wiederherstellen:** eine Seite statt fünf Dialogen, die jetzt auch Einstellungen, Zähler, Fehlerhistorie sowie FIN und Fehlercodes je Fahrt mitnimmt.

### Was sich ändert

- **Neue Seite:** Einstellungen → Info & Wartung → „Daten sichern und wiederherstellen“, mit dem Umschalter Exportieren · Importieren. Die Export- und Import-Symbole in Fahrten, Logbuch und App-Logs bleiben als Abkürzungen (sie öffnen dieselbe Seite mit vorgewählter Art); die fünf bisherigen Export- und Import-Dialoge entfallen.
- **Paket (ZIP) mit bis zu sechs Teilen:** Fahrten, Logbuch, Einstellungen, Zähler, Fehlerhistorie und App-Log (der App-Log nur beim Export). Wer nur eine Art von Fahrten, Logbuch oder App-Log wählt, kann stattdessen die einzelne CSV speichern — dieselbe Datei wie bisher, weiter für Excel gedacht. Alle bisherigen Export-Dateien bleiben einlesbar.
- **FIN und Fehlercodes je Fahrt** gehen im Paket mit (`trips_meta.csv`); die CSV trägt sie weiterhin nicht. **Die FIN ist personenbezogen** — die Datei nicht weitergeben. Fahrten, die schon in der App sind, bekommen sie nachträglich nicht.
- **Einstellungen:** 36 Einstellungen gehen mit (Farbschema, Einheiten, Kachelbelegung, Alarme, Reichweite, Tankinhalt, Reserve, Wartungsintervalle, Getriebe u. a.). **Nicht dabei:** der gekoppelte Adapter, der Absturzbericht-Schalter, die „schon gefragt“-Merker und Berechtigungen. Jeder Wert wird streng geprüft (nichts wird gerundet oder geraten); schlägt das Schreiben fehl, werden die berührten Einstellungen zurückgesetzt.
- **Zähler:** die Tankanzeige und der geschätzte Kilometerstand des Logbuchs. Der Kilometerzähler des Logbuchs gilt nur, wenn sein Anker zum höchsten Logbuch-Stand nach dem Import passt.
- **Fehlerhistorie** wird zusammengeführt: der früheste Erstfund bleibt, höchstens 200 Codes.
- **Vorschau vor dem Schreiben,** je Teil mit Kästchen; jeder Teil wird ganz oder gar nicht geschrieben, ein gescheiterter Teil stoppt die anderen nicht. Die Fehlertexte nennen keine Grenzzahlen; die Ursache steht im App-Log.
- **Hinweise im Export:** die App sichert nichts von selbst (App-Daten löschen vernichtet Fahrten, Logbuch und Einstellungen — die Datei außerhalb des Telefons aufbewahren); die laufende Aufzeichnung ist nicht dabei; der App-Log enthält den Namen des Adapters.
- **Rückgängig-Fenster:** ein Eintrag, der vor weniger als 10 Sekunden gelöscht wurde, kann im Export noch stehen.
- **Sprachen:** alle neuen Texte in Deutsch, Englisch und Spanisch (die spanischen von Claude übersetzt, nicht muttersprachlich gegengelesen).
- **Unverändert:** Aufzeichnung, Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Gut zu wissen

Die Systemdialoge zum Speichern, Öffnen und Teilen sind nicht am Gerät durchgespielt (sie lassen sich im Test nicht bedienen); die Obergrenzen für Paketgrößen sind nicht gemessen; ein echter Umzug von einer Installation auf eine andere ist nur als Rundlauf im Test belegt.

---

## Version 1.44.20 (versionCode 158)

Fahrten lassen sich jetzt **aus einer Export-Datei importieren**, zum Beispiel beim Umzug von einer anderen Installation.

### Was sich ändert

- **Fahrten importieren:** In „Fahrten“ steht neben dem Export-Symbol ein Upload-Symbol (immer aktiv, auch ohne Fahrten). Es öffnet den Dateidialog des Systems. Gelesen wird die Datei, die der Export schreibt (`session_all_<Zeit>.csv`, auch der Export einer einzelnen Fahrt und die älteren Fassungen ohne die Spalten `source` oder `session`).
- **Vorschau vor dem Schreiben:** Der Dialog nennt die neuen Fahrten, die Zahl der Messwerte und den Zeitraum, dazu schon vorhandene Fahrten, zu alte Fahrten und abgelehnte Zeilen mit Zeile und Spalte. Erst „Importieren“ schreibt, und zwar alles oder nichts in einer Transaktion.
- **Ein zweiter Import ändert nichts:** Eine Fahrt der Datei gilt als schon vorhanden, wenn ihre Zeit die einer vorhandenen Fahrt (oder einer früheren der Datei) berührt. Eine ergänzte Datei bringt nur die neuen Fahrten.
- **Aufbewahrung:** Fahrten, die älter als 90 Tage sind, nimmt der Import nicht an, weil die App sie beim nächsten Start wieder löschen würde; die Vorschau sagt es.
- **Was nicht mitkommt:** Die Datei enthält weder FIN noch Fehlercodes — importierte Fahrten zeigen sie als „nicht erfasst“. Einstellungen, Tankzähler und Logbuch gehören nicht zum Fahrten-Export (das Logbuch hat seinen eigenen Export und Import).
- **Robust gegen falsche Dateien:** Dateien über 96 MB, mit mehr als 1,5 Millionen Zeilen, mit einem unendlich langen Feld oder ohne die Spalten des Exports werden mit einem klaren Grund abgelehnt, ohne die App zu beenden. Jede Zeile wird geprüft (Zeitstempel, PID, endlicher Wert, Herkunft).
- **Logbuch-Import:** Er nutzt jetzt denselben Leser wie der Fahrten-Import (gleiches Verhalten, dieselben Tests).
- **Sprachen:** Alle neuen Texte gibt es in Deutsch, Englisch und Spanisch (die spanischen von Claude übersetzt, nicht muttersprachlich gegengelesen).
- **Unverändert:** Aufzeichnung, Datenbank (bleibt **v6**), gespeicherte Einstellungen, Berechtigungen. Das Fahrzeug bleibt rein lesend.

---

## Version 1.44.19 (versionCode 157)

Die App heißt jetzt **OBD Dashboard**.

### Was sich ändert

- **Neuer Name:** In der App-Info steht „OBD Dashboard“ statt „Bike OBD2 Monitor“, im Launcher „OBD Dashboard“ statt „BOM“; die Debug-Variante heißt „OBD Dashboard Debug“ (vorher „BOM Debug“). Der Name ist in Deutsch, Englisch und Spanisch gleich.
- **Wofür die App da ist:** ein Dashboard, das Fahrt- und OBD-Daten zeigt, in erster Linie für die KTM 990 Adventure des Entwicklers geschrieben. Erprobt ist sie nur an diesem einen Motorrad mit einem Adapter (MWT_OBD2); an anderen Fahrzeugen läuft sie vielleicht. Die READMEs und der About-Text des Repositorys sagen das jetzt.
- **Bauen unter Linux und Windows:** Die Prüfsummen der Android-Werkzeuge `aapt2` für Linux und Windows sind ergänzt. Vorher scheiterte der Bau auf anderen Systemen als macOS an der Abhängigkeitsprüfung.
- **Unverändert:** Funktionen, Aufzeichnung, Datenbank (bleibt **v6**), gespeicherte Einstellungen, Berechtigungen und die Paketkennung (ein Update behält alle Daten). Das Fahrzeug bleibt rein lesend. Interne Kennungen wie die Theme-Namen heißen weiter wie vorher.

---

## Version 1.44.18 (versionCode 156)

Die App gibt es jetzt **auch auf Spanisch**.

### Was sich ändert

- **Spanisch:** Alle Texte der App sind ins Spanische übersetzt (508 Texte und 18 Mengenformen, dazu die Beschreibungen der 37 häufigen Fehlercodes). Die Übersetzung stammt von Claude und ist **nicht von einer muttersprachlichen Person gegengelesen**; Hinweise auf unpassende Wörter sind willkommen.
- **Welche Sprache erscheint:** Wie bisher allein die Systemsprache des Geräts. Deutsch bleibt Deutsch, Spanisch wird Spanisch, jede andere Sprache zeigt Englisch. Eine Sprachauswahl in der App gibt es nicht.
- **Nicht übersetzt, mit Absicht:** die Meldungen im App-Log (englisch, auch im Export), technische Fehlertexte des Systems und die Spaltenköpfe der CSV-Dateien.
- **Neuer Test:** Er hält alle Sprachen gleich vollständig (dieselben Texte, dieselben Platzhalter, nichts Unübersetztes) und schlägt an, sobald eine Sprache etwas verliert oder eine neue ohne Eintrag dazukommt.
- **Unverändert:** Funktionen, Aufzeichnung, Datenbank (bleibt **v6**), gespeicherte Einstellungen, Berechtigungen. Das Fahrzeug bleibt rein lesend.

---

## Version 1.44.17 (versionCode 155)

Eine **Aufräum-Version** ohne neue Funktion: Bibliotheken und Bauwerkzeuge sind auf dem neuesten stabilen Stand.

### Was sich ändert

- **Bauwerkzeuge:** Gradle 9.6.1 → 9.8.2 und das Android-Gradle-Plugin 9.4.1 → 9.5.0. Die Prüfsumme der Gradle-Distribution ist aus zwei Quellen bestätigt. Lint meldet keine Hinweise mehr.
- **Bibliotheken:** DataStore (Einstellungen) 1.2.1 → 1.3.0, Sentry (Absturzberichte, in den ausgelieferten Versionen ohne eingebauten Zugang nicht aktiv) 8.60.0 → 8.62.0, kotlinx-serialization 1.11.0 → 1.12.0 und das Hilfswerkzeug KSP 2.3.11 → 2.3.13. Die Release Notes dieser Versionen enthalten nichts, was die App betrifft.
- **Weiterhin aktuell:** Kotlin, Compose, Hilt, Room und alle übrigen Bibliotheken sind schon die neuesten stabilen Versionen.
- **Unverändert:** Anzeige, Aufzeichnung, Datenbank (bleibt **v6**), gespeicherte Einstellungen, Berechtigungen. Das Fahrzeug bleibt rein lesend.

---

## Version 1.44.16 (versionCode 154)

Das **App-Log** zeigt jetzt bei eingefrorenen Werten, ob **andere Werte des Steuergeräts noch leben**.

### Was sich ändert

- **Eine Probe, wenn eingefrorene Werte erkannt werden:** Bevor die App neu verbindet, liest sie einmalig drei Werte, die sie sonst nie abfragt (Motorlast, Drosselklappe, Saugrohrdruck), und zwar zweimal im Abstand von einer Sekunde. Im App-Log steht danach zu jedem, ob er sich bewegt hat, zum Beispiel „probe: 0104=41 04 2A -> 41 04 2B (moved)“. Bewegt er sich, antwortet das Steuergerät hinter diesen Werten lebendig, während die angezeigten stehen — das ist ein starker Hinweis. Bleibt er gleich, ist das nur ein schwacher Hinweis. Eine Antwort wie „NO DATA“ zählt nie als „gleich“, sondern steht als „unclear“.
- **Kaum Verzögerung:** Die Probe dauert bei gesundem Adapter rund zwei Sekunden und höchstens vier. Antwortet der Adapter nicht einmal auf die Spannungsabfrage, entfällt sie. Es sind dieselben Lesebefehle wie bei jedem Abfragezyklus; das Fahrzeug bleibt rein lesend.
- **Nur für die Ursachensuche:** Die Zeile erscheint erst beim nächsten Einfrieren. An Anzeige und Aufzeichnung ändert sich nichts.
- **Unverändert:** Anzeige, Aufzeichnung, Datenbank (bleibt **v6**), Berechtigungen, gespeicherte Einstellungen.

---

## Version 1.44.15 (versionCode 153)

Wieder eine **Aufräum-Version** ohne neue Funktion: ein schlankeres Entwicklungspaket und weniger doppelte Arbeit im Hintergrund.

### Was sich ändert

- **Das große Icon-Paket ist raus:** Die App benutzte sieben von rund 10 700 Symbolen des Sammelpakets. Diese sieben (Download, Upload, Buch, Ein/Aus, Zapfsäule, Kalender, „öffnen“) stehen jetzt unverändert im Quelltext. Sie sehen genauso aus wie vorher. Das Debug-Paket schrumpft um gut ein Viertel (24,6 auf 17,9 MB); das ausgelieferte Release-Paket war schon vorher so klein (3,5 MB) und bleibt gleich.
- **Weniger doppelte Arbeit:** Die Reichweite der Tankanzeige fragt das Logbuch nur noch einmal ab und rechnet den Verbrauch nur einmal; die kleinen Verlaufskurven der Kacheln kopieren bei GPS-Aktualisierungen nichts mehr. Das Wiederverbinden nach einem Abriss beim Auslesen der Fehlercodes steht an einer Stelle statt zwei (gleiche Meldungen im App-Log).
- **Unverändert:** Anzeige, Aufzeichnung, Format und Namen der CSV-Dateien, die gespeicherten Einstellungen, Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.

---

## Version 1.44.14 (versionCode 152)

Eine **Aufräum-Version** ohne neue Funktion: der Quelltext ist bereinigt, und ein stiller Fehler beim Beenden einer Fahrt wird jetzt gemeldet.

### Was sich ändert

- **Ein fehlgeschlagenes Beenden einer Fahrt steht jetzt im App-Log:** Schlug beim Schließen einer Fahrt das Schreiben in die Datenbank fehl, wurde das bisher still verschluckt, die Fahrt blieb ohne Ende. Jetzt steht einmal je Fahrt eine Warnung im App-Log (und im Absturzbericht, wenn er eingebaut und eingeschaltet ist). Anzeige und Aufzeichnung laufen wie vorher weiter.
- **Intern aufgeräumt:** toter Code entfernt (nicht mehr benutzte Zugriffe auf Fahrten und Messwerte, ein Hilfsformat der Kacheln), die Einstellungen von Tankanzeige und Getriebe stehen in eigenen Klassen, und die drei CSV-Exporte (Fahrten, App-Log, Logbuch) nutzen einen gemeinsamen Schreibweg und eine gemeinsame Rückmeldung (Teilen, Speichern, Fehler, „nichts zu exportieren“).
- **Unverändert:** Anzeige, Aufzeichnung, Format und Namen der CSV-Dateien, die gespeicherten Einstellungen, Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.

---

## Version 1.44.13 (versionCode 151)

Die **Drehzahl steht jetzt als Zahl im Drehzahlbalken.**

### Was sich ändert

- **Die Drehzahl als Ziffern, links im Balken:** ganze Umdrehungen wie die Drehzahl-Kachel (zum Beispiel „2844“), in der Schrift der Statuszeile (Plex Mono, rund 26 sp), hell auf einem dunklen Fenster. So lesen sie sich in jedem Farbschema gut, auch auf dem roten Balken ab der Blinkgrenze.
- **Was das Fenster kostet:** Es verdeckt in der Mitte die ersten Segmente (im Querformat rund vier, also bis etwa 800 Umdrehungen, im Hochformat rund zehn, bis etwa 2000); oben und unten bleibt ein Streifen des Balkens sichtbar. Beim Blinken bleibt das Fenster stehen.
- **Keine erfundene Drehzahl:** Ohne Verbindung, bei „Keine aktuellen Werte“ und während der Start-Animation (auch mit Verbindung) steht keine Zahl da — die Animation zeigt eine Bewegung, keine Drehzahl.
- **Unverändert:** Segmente, Farben, Blinken, Gang-Box, Ölstreifen, Aufzeichnung, Datenbank (bleibt **v6**), Berechtigungen. TalkBack sagt die Drehzahl wie bisher an (auf 100 gerundet).

---

## Version 1.44.12 (versionCode 150)

Das **App-Log** zeigt jetzt, **wie der Adapter beim Verbinden auf den Reset antwortet**.

### Was sich ändert

- **Eine Auskunft mehr beim Verbinden:** Statt „Connected to MWT_OBD2“ steht im App-Log jetzt zum Beispiel „Connected to MWT_OBD2 (ATZ: 'ELM327 v1.0', 940 ms)“: die Antwort des Adapters auf den Reset und wie lange er dafür brauchte. Das hilft bei der Suche nach der Ursache eingefrorener Werte: ob der Adapter wirklich neu startet oder den Reset nur quittiert. Es ist ein Hinweis, kein Beweis.
- **Nichts Neues am Adapter oder am Fahrzeug:** Der Reset wird schon immer bei jedem Verbinden gesendet; es kommt kein Befehl hinzu. Das Fahrzeug bleibt rein lesend.
- **Unverändert:** Anzeige, Aufzeichnung, Datenbank (bleibt **v6**), Berechtigungen.

## Version 1.44.11 (versionCode 149)

Die **Start-Animation** des Drehzahlbalkens blinkt jetzt **in jedem Fall** rot, auch ohne Verbindung.

### Was sich ändert

- **Rot und Blinken ab deiner Blinkgrenze, immer:** Der Sweep beim App-Start färbt die Anzeige ab der eingestellten Blinkgrenze rot und lässt sie blinken, ist keine gesetzt (0), ab 7 000 rpm. Das gilt auch, wenn die App nicht mit dem Adapter verbunden ist (vorher blinkte der Sweep nur mit Verbindung). Die dynamische Skalierung nach Motortemperatur gilt dort nicht (seit 1.44.10).
- **Ohne Verbindung keine falsche Drehzahl:** TalkBack sagt weiter „Drehzahl nicht verfügbar“, Gang-Box und Ölstreifen bleiben grau bzw. leer. Ein nicht verbundener Balken außerhalb der Animation färbt sich weiter nicht rot und blinkt nicht.
- **Unverändert:** Der Sweep läuft einmal je App-Start und nur, wenn die echte Drehzahl beim Start noch 0 ist. Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.
- **Nur Tests:** Ein Test der Eintragsseite im Logbuch prüft den Knopf „Speichern“ jetzt erst nach dem Scrollen; er scheiterte im Querformat.

## Version 1.44.10 (versionCode 148)

Die **Start-Animation** des Drehzahlbalkens richtet sich jetzt nur noch nach deiner **Blinkgrenze**.

### Was sich ändert

- **Nur die eingestellte Grenze:** Der Sweep beim App-Start blinkt ab der Blinkgrenze aus den Einstellungen, ist keine gesetzt (0), ab 7 000 rpm. Die **dynamische Skalierung nach Motortemperatur gilt dort nicht mehr** (vorher blinkte der Sweep bei kaltem Motor und eingeschalteter Skalierung schon bei der Hälfte der Grenze).
- **Echte Drehzahl unverändert:** Grenze, mit eingeschalteter Skalierung mal Temperaturfaktor, 0 = kein Blinken. Kommt die echte Drehzahl mitten im Sweep, gilt für sie sofort diese Regel (vorher hing bei Grenze 0 der 7 000-rpm-Fallback noch kurz an ihr).
- **Unverändert:** Rot und Blinken zeigt der Sweep nur, wenn die Verbindung steht und die Drehzahl 0 ist; ohne Verbindung bleibt es die einfarbige Füllung. Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.

## Version 1.44.9 (versionCode 147)

Der **Spannungsbalken** glättet jetzt mit dem **Median** statt mit dem Mittel. Nach dem Motorstart steht er damit schneller auf der richtigen Farbe.

### Was sich ändert

- **Median statt Mittel im 10-s-Fenster:** Bei gerader Probenzahl ist es der Mittelwert der beiden mittleren Werte. Das Fenster, die Regel „die erste Probe nach einem Wechsel zeigt sofort etwas“, die Hysterese, die Alarme, Min/Max je Fahrt und die Aufzeichnung bleiben unverändert.
- **Warum:** Nach dem Start hält das Steuergerät den Anlasser-Wert (6,8 bis 12,3 V) mehrere Zyklen lang, bis rund 4 s. Im Mittel zog er den Balken bis zu 15 s unter die richtige Farbe. Der Median kippt, sobald mehr als die Hälfte der Proben gut ist.
- **Unverändert:** Datenbank (bleibt **v6**), Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Was die Auswertung zeigte

- Datenbasis: dein Fahrten-Export vom 29.10. (Fahrten 45 bis 96): **34 Starts und 22 Abstellvorgänge**, durch eine Kopie des echten Trackers gespielt.
- **Zeit bis die Farbe dauerhaft stimmt** (Mittel / Maximum): bisher 4,2 s / 15,4 s, mit Median **2,5 s / 12,7 s**. Nach 5 s war die Farbe bisher bei 11 von 32 Starts falsch, jetzt bei 5.
- Der Rest ist physikalisch: bei zwei Starts liegt die Rohspannung selbst 8 bis 12 s bei 12,7 bis 13,3 V.
- **Verworfen:** die erste Probe nach dem Start weglassen (bringt Lücken ohne Gewinn) und Werte unter 9 V ignorieren (fängt die Fälle bei 10 bis 11 V nicht).
- **Abstellen:** keine Lücken in 22 Fällen. Die „18 s nach dem Abstellen“ lassen sich mit dem heutigen Tracker nicht nachstellen.

### Grenzen

- **Ein Motorrad, Herbst, 32 Starts, alle mit dem Zielzustand „lädt“.** Ein Fall mit Heizgriffen oder Lüfter direkt nach dem Start fehlt. Die Wiedergabe lief ohne die echte Ereignisreihenfolge der App.
- **Am Fahrzeug nichts geprüft.** Ob der Balken nach dem Start spürbar schneller stimmt, zeigt erst die nächste Fahrt.
- **Tests:** 2953 JVM-Tests (2 neu), Lint (Debug und Release) 0 Fehler und 5 Hinweise auf neuere Versionen, 6 Mutationen, alle erkannt. Geräte-Tests nicht gelaufen: geändert ist nur die Rechnung im Tracker, keine Oberfläche, Ressource, Datenbank oder Hilt-Bindung.

## Version 1.44.8 (versionCode 146)

Die **Reichweite aus dem Logbuch** rechnet jetzt mit den **letzten 3** statt den letzten 10 Voll-zu-Voll-Intervallen. Das war deine Entscheidung nach einer Nachrechnung an deinen Logbuch-Daten.

### Was sich ändert

- **Fenster 3 statt 10:** Der Verbrauch ist `Σ Liter ÷ Σ km` der jüngsten drei Intervalle (Teiltankungen zählen weiter in das Intervall, das sie schließt). Mit genau drei Intervallen gehen alle drei ein; mit weniger gilt wie bisher die manuelle Reichweite.
- **Gilt auch für die Teilbetankung:** Die Rückfrage „Tankanzeige anheben?“ rechnet die Liter mit demselben Verbrauch in Kilometer um.
- **Die Reichweite springt nach einer Tankung stärker** (in deinen Daten im Schnitt um rund 10 % statt rund 3 %), folgt dafür dem jüngsten Verbrauch enger.
- **Unverändert:** Tankinhalt und manuelle Reichweite, die Segmente, die Reserve, die Datenbank (bleibt **v6**), die Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Was die Nachrechnung zeigte

- Datenbasis: dein Logbuch mit 73 Intervallen, je Fenster dieselben 63 Vorhersagen des nächsten Intervalls.
- **Mittlere Abweichung** bei Fenster 1 / 3 / 5 / 10: 17,5 / 20,1 / 19,7 / 19,6 % — praktisch gleich. **Typische Abweichung (Median)** 8,9 / 12,0 / 15,5 / 17,2 %: mit kurzem Fenster kleiner. Die schlechten Fälle (75. Perzentil 23 bis 28 %) sind bei allen Fenstern gleich.
- Die Aussage vom 25.10. („unabhängig von der Fenstergröße“) galt nur für das Mittel.

### Grenzen

- **Ein Motorrad, eine Datei, kein Beweis.** Die Reichweite ist weiter auf etwa ±20 % genau; die Reservelampe des Motorrads bleibt maßgeblich.
- **Am Fahrzeug nichts geprüft.**
- **Tests:** 2951 JVM-Tests (3 neu), Lint (Debug und Release) 0 Fehler und 5 Hinweise auf neuere Versionen (Gradle, AGP 9.5.0, DataStore, Sentry, kotlinx-serialization), 5 Mutationen, alle erkannt. Geräte-Tests nicht gelaufen: geändert ist nur Logik der Rechnung, keine Oberfläche, Ressource, Datenbank oder Hilt-Bindung.

## Version 1.44.7 (versionCode 145)

Eingefrorene Werte werden nach dem Neuverbinden **sofort** wieder zurückgehalten und **früher** erkannt. Anlass war die Fahrt vom 28.10.

### Was sich ändert

- **Nach dem Neuverbinden läuft nichts Altes mehr als „aktuell“ durch.** Bisher begann jede neue Sitzung ohne Sperre: Nach einem Neuverbinden — von der App oder von dir von Hand — liefen die ersten 20 Zyklen (rund 30 s) mit den eingefrorenen Werten ohne Band durch. Am 28.10. waren das 14 Zyklen mit genau 4467 U/min, 89 °C und 13,3 V bei 0 km/h, die wie „wieder aktuelle Werte“ aussahen. Jetzt merkt sich die App die eingefrorenen Werte und vergleicht schon den ersten Zyklus nach dem Neuverbinden damit: dieselben Werte → sofort „Werte eingefroren“ (Band, Log-Zeile, Marker in der Fahrt), ein bewegter Wert → die Werte erscheinen sofort wieder.
- **Früher erkannt:** 12 statt 20 identische Zyklen. Mit der Standard-Zeitgrenze von 20 s wird das Einfrieren nach rund 20 s statt rund 30 s erkannt (die Zeit entscheidet meist; schneller ginge nur mit einer kürzeren Einstellung „Reconnect bei eingefrorenen Werten“). In den 31 gesunden Sitzungen blieben alle Werte höchstens 8 Zyklen (10,2 s) gleich.
- **Unverändert:** einmal je Fall neu verbinden, dann zurückhalten; die Datenbank (bleibt **v6**), die Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Was die Fahrt vom 28.10. zeigte

- Das Einfrieren begann 896 s nach Beginn der Sitzung beim Anfahren. Die App erkannte es nach 30 s, verband neu (3 s), und schon der erste Zyklus danach hatte dieselben Werte; die Sperre dauerte 583 s, rund 10 Minuten ohne Drehzahl, Kühlmittel und Spannung. Dein Trennen und Verbinden am Ende änderte nichts: auch die 14 Zyklen danach standen auf 4467 U/min.
- **Das Neuverbinden half in keinem von vier Fällen** (24.10. und 28.10., je automatisch und von Hand). Damit ist Bluetooth als Ursache ausgeschlossen; der Fehler sitzt im Adapter oder im Steuergerät. Welches von beiden, kann die App nicht unterscheiden.

### Grenzen

- **Am Fahrzeug nichts geprüft; die Ursache bleibt offen.** Versuch beim nächsten Einfrieren, nur sicher geparkt und bei laufendem Motor: den Adapter 5 s aus der OBD-Buchse ziehen und wieder stecken. Heilt das, liegt es am Adapter, sonst am Steuergerät.
- **Die Zyklen zwischen Einfrieren und Erkennung** (rund 20 s) stehen weiter als normale Zeilen in der Fahrt; der Marker steht erst am Beginn der Sperre.
- **Zufall beim Heilen:** deckt sich der erste Zyklus eines wirklich geheilten Stroms in allen Werten mit den eingefrorenen, bleibt er bis zum ersten bewegten Zyklus zurückgehalten (am Leerlauf-Plateau bis rund 10 s).
- **Tests:** 2948 JVM-Tests (23 neu), Lint 0 Fehler, 13 Mutationen, alle erkannt. Geräte-Tests nicht gelaufen: geändert ist nur Logik im Wächter, keine Oberfläche, Ressource, Datenbank oder Hilt-Bindung.

## Version 1.44.6 (versionCode 144)

Die **einmalige Diagnose** beim Auslesen der Fehlercodes ist **wieder entfernt**. Sie hat ihre Frage beantwortet und würde jetzt nur bei jedem Start Befehle kosten.

### Was sich ändert

- **Keine Diagnose-Zeile mehr im App-Log** und keine zusätzlichen Befehle beim ersten Verbinden nach dem Start. Code und Tests stehen wieder auf dem Stand von 1.44.3; sonst ändert sich nichts. Die Datenbank bleibt **v6**, keine neue Berechtigung, das Fahrzeug bleibt rein lesend.

### Was die beiden Runden ergaben (App-Logs vom 26.10., Zündung an, Motor aus)

- **Der Adapter** antwortet auf Befehle, die er nicht kennt, mit „OK“ (`ATDP`, `ATDPN`, `AT@1`, `ATRV`, `ATIGN`), `ATI` meldet „ELM327 v1.0“. Protokoll, Adapterspannung und Zündungspegel sind damit nicht abfragbar; Kopfzeilen und ein längeres Zeitlimit hatten keine erkennbare Wirkung.
- **Das Steuergerät** antwortet über diesen Adapter nur auf Modus 01: `0100` und `0105` (Kühlmittel) kommen, `0101`, `0900`, `07` und `0A` geben NO DATA, und `03` bleibt **leer** — mit normalem Zeitlimit, mit langem und mit Kopfzeilen gleich.
- **Folge:** Fehlercodes sind mit diesem Adapter an diesem Motorrad über die Standard-Modi nicht lesbar. Fahrten tragen weiter „nicht erfasst“, und der Fehler-Alarm unterwegs bleibt ohne Wirkung. Mit dem Schalter „Fehler unterwegs melden“ aus sparst du die Abfrage jede Minute.

### Grenzen

- **Nicht belegt:** ob ein anderer Adapter (der Protokoll und rohe Antworten zeigt) daran etwas ändert und ob Adapter oder Steuergerät die Ursache sind. Dass beide nicht voll standardkonform sind, ist deine Vermutung; die Daten widersprechen ihr nicht, belegen aber nicht, welcher von beiden. Ein anderer Adapter ist nicht bestellt.
- **Nebenbefund:** Die Adapterspannung (`ATRV`) in der Diagnose bei eingefrorenen Werten (seit 1.40.0) liefert an diesem Adapter nur „OK“.
- **Am Fahrzeug nichts Neues geprüft.**
- **Tests:** 2901 JVM-Tests (wie vor 1.44.4), Lint 0 Fehler. Geräte-Tests nicht gelaufen: die Quelltexte der Diagnose stehen wieder exakt auf dem Stand von 1.44.3, für den der letzte volle Geräte-Lauf (788 Tests) lief; die Tests der Diagnose entfallen mit ihr.

## Version 1.44.5 (versionCode 143)

Die einmalige **Diagnose beim Auslesen der Fehlercodes** hat eine **zweite Runde**, weil die erste an deinem Motorrad zeigte, dass Adapter oder Steuergerät nicht voll standardkonform antworten.

### Was die erste Runde zeigte (App-Log vom 26.10.)

- Der Adapter antwortet auf `ATDP` und `ATDPN` nur mit „OK“, das Protokoll bleibt damit unbekannt.
- Das Steuergerät beantwortet `0100`, gibt aber auf `0101`, `07` und `0A` NO DATA zurück, und auf `03` kommt ein **leerer** Text.
- Das Auslesen scheiterte in allen 21 Verbindungen vom 19. bis 26.10. gleich. Fehlercodes sind an diesem Motorrad über die Standard-Modi bisher nicht lesbar.

### Was sich ändert

- **Neue Befehle in der Diagnose-Zeile** (weiter eine INFO-Zeile, einmal je App-Start, nur nach einem fehlgeschlagenen Auslesen):
  - **Adapter:** `ATI` (Version), `AT@1` (Beschreibung), `ATRV` (Spannung am Adapter), `ATIGN` (Zündungspegel).
  - **Kontrolle:** `0100`, `0105` (Kühlmittel), `0101`, `03`, `0900` (unterstützte Infotypen von Modus 09).
  - **Langes Zeitlimit** (`ATSTFF`, rund 1 s statt 0,2 s): `0101`, `03`, `07`. Antwortet das Steuergerät nur langsam?
  - **Kopfzeilen an** (`ATH1`): `0100`, `03`. Die rohen Frames zeigen das Protokoll und ob auf `03` überhaupt etwas kommt.
  - Entfallen sind `ATDP`, `ATDPN` und `0A`.
- **Rein lesend.** Befehle an den Adapter fragen nur ab oder ändern eine Einstellung seiner Antworten; die übrigen sind Lesemodi. Nie Modus 04, nie ein Reset oder Protokollwechsel. Das Fahrzeug bleibt strikt lesend, die Datenbank bleibt **v6**, keine neue Berechtigung.
- **Der Adapter wird aufgeräumt.** Zeitlimit und Kopfzeilen werden zurückgestellt (`ATST32`, `ATH0`) — in der Liste selbst und nach **jedem** vorzeitigen Ende (Zeitlimit, Fehler, Abbruch). Bliebe `ATH1` stehen, könnte kein Parser die Sitzung mehr lesen. Gelingt das Zurückstellen nicht, trennt die Diagnose, und der Neuaufbau initialisiert den Adapter neu. Auf einer verlorenen Verbindung wird nichts mehr gesendet.
- **Sie kann die Sitzung nie beenden.** Ein Zeitlimit beendet die Diagnose und trennt nicht; ein unerwarteter Fehler steht als WARN im Log.

### So wertest du es aus

App **komplett beenden und neu starten** (die Diagnose läuft nur beim ersten Verbinden nach einem Start), mit dem Motorrad verbinden (Zündung an, Motor erst nach den ersten Werten starten), danach unter App-Logs → Export die Datei speichern, **bevor das Log gelöscht wird**. Die Zeile „Fault-code diagnostics“ ist die Auswertungsgrundlage.

### Grenzen

- **Preis:** Die Diagnose dauert geschätzt **4 bis 8 Sekunden** (nicht gemessen), einmal je App-Start. In dieser Zeit laufen die Live-Werte noch nicht.
- **Nicht belegt, ob sie etwas Brauchbares liefert.** Sie behebt nichts und sammelt Material. Dass Adapter und Steuergerät nicht standardkonform sind, ist deine Vermutung und passt zum ersten Befund, bewiesen ist es nicht.
- **Am Fahrzeug nichts geprüft.** Der Simulator antwortet auf Modus 03 wie ein gesundes Steuergerät, die Diagnose läuft dort nie.
- **Tests:** 2925 JVM-Tests (8 neue), Lint 0 Fehler, 16 Mutationen, alle erkannt. Geräte-Tests nicht gelaufen: keine Änderung an Oberfläche, Ressourcen, Datenbank oder Hilt.

## Version 1.44.4 (versionCode 142)

Die App schreibt **einmal je App-Start** die rohen Antworten von Adapter und Steuergerät ins App-Log, wenn das **Auslesen der Fehlercodes beim Verbinden ohne Antwort bleibt**. Es ist Material für die Auswertung, kein Fix: an deinem Motorrad liefert Modus 03 bisher bei jeder Verbindung einen leeren Text, und das Log sagte nicht, warum.

### Was sich ändert

- **Eine neue Zeile im App-Log** (Stufe INFO), nur nach einem fehlgeschlagenen Auslesen und nur beim ersten Verbinden nach dem App-Start: `Fault-code diagnostics: ATDP='…' ATDPN='…' 0101='…' 0100='…' 03='…' 07='…' 0A='…'`.
  - `ATDP` und `ATDPN` nennen das Protokoll, das der Adapter gewählt hat.
  - `0100` zeigt, ob das Steuergerät überhaupt auf Modus 01 antwortet.
  - `0101` nennt nach meiner Lesart des Standards (am Gerät ungeprüft), ob die Motorkontrollleuchte an ist und wie viele Codes gespeichert sind.
  - `03`, `07` und `0A` zeigen, was auf die Fehlercode-Abfragen tatsächlich zurückkommt. Eine leere Antwort steht als `''`, Antworten über 200 Zeichen sind gekürzt.
- **Rein lesend.** Zwei Befehle gehen nur an den Adapter, die übrigen sind Lesemodi; nie Modus 04 (Fehlerspeicher löschen). Das Fahrzeug bleibt strikt lesend, die Datenbank bleibt **v6**, keine neue Berechtigung.
- **Sie kann die Sitzung nie beenden.** Ein Zeitlimit beendet die Diagnose und trennt nicht; nur ein gerissener Link löst den Neuaufbau aus, wie beim Auslesen selbst. Ein unerwarteter Fehler der Diagnose steht als WARN im Log.

### So wertest du es aus

App starten, mit dem Motorrad verbinden (Zündung an), danach unter App-Logs → Export die Datei speichern, **bevor das Log gelöscht wird**. Die Zeile „Fault-code diagnostics“ ist die Auswertungsgrundlage.

### Grenzen

- **Nicht belegt, was das Steuergerät antwortet** — das zeigt erst die Zeile; die Diagnose behebt nichts. Dass Modus 03 am Motorrad leer bleibt, weil das Steuergerät ihn nicht kennt, ist weiter nur eine Vermutung.
- **Preis:** ein paar Befehle mehr beim ersten Verbinden nach dem Start, nur wenn das Auslesen ohnehin fehlschlägt (bei deinem Motorrad bisher jedes Mal).
- **Am Fahrzeug nichts geprüft.**
- **Tests:** 2917 JVM-Tests (16 neue), Lint 0 Fehler, 13 Mutationen, alle erkannt. Geräte-Tests nicht gelaufen: es gibt keine Änderung an Oberfläche, Ressourcen, Datenbank oder Hilt.

## Version 1.44.3 (versionCode 141)

Die **Reserve-Marke** der Tankanzeige ist jetzt ein **roter Strich**, 4 dp breit und so hoch wie der Balken.

### Was sich ändert

- **Roter Strich statt weißer Marke.** Vorher war die Marke weiß, 2 dp breit und 24 dp hoch (4 dp über und unter dem Balken). Jetzt hat sie die Farbe der roten Stufe, ist **4 dp breit** und genau **16 dp hoch wie der Balken**: sie ragt nicht mehr über die Segmente.
- **Breite wie der Streifen zwischen den Kacheln.** Am echten Dashboard gemessen sind das 9 Pixel (4 dp bei 2,25 px/dp), der Streifen am linken Rand jeder Kachel. Die 1-dp-Linie zwischen den Kacheln daneben ist nicht gemeint.
- **Unverändert:** wo die Marke steht (Reserve ÷ Reichweite von links), die Zahl, die rot wird, sobald der Rest die Reserve erreicht, Segmente und Farbstufen; die Datenbank bleibt **v6**, keine neue Berechtigung, das Fahrzeug bleibt rein lesend.

### Meine Auslegung

- „Breite der Kachel-Trennung“ habe ich nach dem ersten Vorabbild (1 dp) und deiner Korrektur als den **4-dp-Streifen** der Kachel gelesen; die Zeichnung hast du an einer echten Aufnahme deines Dashboards bestätigt, nicht am gerenderten Ergebnis.

### Grenzen

- **Auf einem roten Segment ist der Strich nicht zu sehen.** Die Marke liegt im Segment ⌊10 · Reserve ÷ Reichweite⌋ + 1 von links. Ist die Reserve kleiner als 20 % der Reichweite (z. B. 40 km bei 260 km), leuchtet dieses Segment rot, sobald nur noch zwei leuchten: dann verschwindet der Strich genau dann, wenn der Rest die Reserve unterschreitet, und taucht wieder auf, wenn das Segment ausgeht. Bei einer Reserve ab 20 % der Reichweite (bei dir etwa 23 %) ist er nie verdeckt. Abhilfe, falls es stört: ein schmaler Rand in der Hintergrundfarbe oder eine andere Farbe (nicht gebaut).
- **Am Fahrzeug nichts geprüft.** Gerendert gesehen auf dem Pixel 8 Pro (Debug-App, Querformat).
- **Tests:** 2901 JVM-Tests, 788 Gerätetests (einer mehr: Farbe der Marke); Breite, Höhe, Farbe und Lage der Marke werden als Bildpunkte gelesen; 6 Mutationen, alle erkannt.

## Version 1.44.2 (versionCode 140)

Die Restreichweite in der Tankzeile ändert sich jetzt **in Schritten von 1 km** statt von 5 km.

### Was sich ändert

- **Schrittweite 1 km.** Die Zahl wird auf ganze Kilometer **abgerundet** („187,9“ wird „187“), vorher auf 5 km („187“ wurde „185“). Bei 80 km/h ändert sie sich damit etwa alle 45 Sekunden statt alle 3,5 Minuten, und du siehst, dass die App mitzählt. Unter 1 km zeigt sie 0, wie bisher nie eine negative oder erfundene Zahl.
- **Unverändert:** die Zeile, die Grundlinie, die Größe der Zahl, die Reserve-Marke und die Segmente; das Fahrzeug bleibt rein lesend, die Datenbank bleibt **v6**, keine neue Berechtigung.

### Meine Auslegung

- Es bleibt beim **Abrunden** (zur sicheren Seite); gerundet wird nicht.
- Die Schrittweite ist fest eingebaut, keine Einstellung.

### Grenzen

- **Die feinere Zahl ist nicht genauer.** Die Reichweite bleibt eine Schätzung (aus dem Logbuch auf etwa ±20 %); gezählt werden nur per GPS gefahrene Kilometer bei verbundener Sitzung und eingeschalteter „Geschwindigkeit per GPS“. Fehlen GPS-Meldungen, steht die Zahl zu hoch — das ändert die Schrittweite nicht.
- **Am Fahrzeug nichts geprüft.**
- **Tests:** 2901 JVM-Tests, 787 Gerätetests; 6 Mutationen an der Rundung, alle erkannt.

## Version 1.44.1 (versionCode 139)

Die Zahl in der Tankzeile ist größer, und **Symbol, Zahl und „km“ stehen auf einer Grundlinie**.

### Was sich ändert

- **Eine Grundlinie.** In 1.44.0 war die Zahl in der Zeile zentriert: ihre Ziffern standen rund 2,2 dp höher als „km“ und der Fuß des Tankstellen-Symbols. Jetzt stehen die Unterkanten von Symbol, Zahl und Einheit auf einer Höhe (11 dp über dem Zeilenrand); der Balken bleibt in der Mitte der Zeile. Gemessen am gerenderten Bild (Unterkante der Tinte, Pixel 8 Pro, Schriftskala 1,0): Symbol 66 px, „km“ 66 px, Ziffern 67 px (ein Pixel Überschwingen der runden Ziffern); vorher 66 / 66 / 61.
- **Die Zahl ist größer:** 1,25-mal so groß wie vorher. Drei Ziffern und „km“ passen weiter in die 64-dp-Box, ohne zu schrumpfen; vier Ziffern oder eine große Systemschrift verkleinern die Zahl wie bisher, statt sie abzuschneiden.
- **Unverändert:** die Zeile ist 40 dp hoch, der Balken beginnt bei 116 dp, die Datenbank bleibt **v6**, keine neue Berechtigung, das Fahrzeug bleibt rein lesend.

### Meine Auslegung

- „Die Zahl könnte etwas höher werden“ habe ich als **größer** gelesen und dir zwei Vorabbilder gezeigt (A: Ziffern nur nach unten auf die Grundlinie, B: zusätzlich 25 % größer); du hast **B** gewählt. Die Vorabbilder waren aus dem alten Bild zusammengesetzt, nicht gerendert; erst die Umsetzung ist am Gerät gerendert.

### Grenzen

- **Am Fahrzeug nichts geprüft.** Gesehen habe ich nur die gerenderten Vorschauen (Schriftskala 1,0), nicht das echte Dashboard und nicht das Querformat; die Ablesbarkeit der größeren Zahl während der Fahrt prüfst du.
- **Tests:** 2901 JVM-Tests, 787 Gerätetests (drei mehr: gemeinsame Grundlinie bei Schriftskala 1,0 und 1,3 aus den Bildpunkten, Zahlengröße); 7 Mutationen am Layout, sechs erkannt — die siebte (Zeilenhöhe der Zahl) änderte nichts und wurde entfernt.

## Version 1.44.0 (versionCode 138)

Neu in der Tankanzeige: die **Restreichweite als Zahl**, eine **Reserve-Marke**, die **Reichweite aus dem Logbuch** und die Rückfrage **„Tankanzeige anheben?“** nach einer Teiltankung.

### Was sich ändert

- **Die Zahl.** Links neben dem Balken der Tankzeile steht jetzt die Restreichweite in Kilometern, **auf 5 km abgerundet** („187“ wird „185“): sie ist eine Schätzung, und abwärts rundet zur sicheren Seite. Bei sehr großer Systemschrift wird die Zahl kleiner statt abgeschnitten. Die Zeile bleibt 40 dp hoch, das Tankstellen-Symbol steht unverändert am linken Rand.
- **Die Reserve.** Neue Einstellung **Einstellungen → Fahrzeug → „Reserve“** (5 bis 500 km Restreichweite, leer = aus). Sie erscheint als **Marke im Balken**; steht der Rest bei oder unter der Reserve, wird die **Zahl rot**. Die Segmente, ihre Farbstufen und das Blinken bleiben, wie du sie am 15.10. festgelegt hast. Es gibt **keinen Alarm und keinen Ton**.
- **Reichweite aus dem Logbuch.** Neue Einstellung **„Tankinhalt“** (3,0 bis 60,0 Liter, leer = nicht festgelegt). Mit Tankinhalt und **mindestens drei Voll-zu-Voll-Intervallen** im Logbuch berechnet die App die Reichweite bei vollem Tank selbst: **Tankinhalt ÷ Verbrauch × 100**, der Verbrauch ist Summe der Liter durch Summe der Kilometer der **letzten zehn Intervalle**. Sonst gilt wie bisher die eingegebene Reichweite — einen Schalter gibt es nicht, wer die eigene Zahl will, löscht den Tankinhalt. Die Zeile „Reichweite bei vollem Tank“ nennt in der Zusammenfassung die berechnete Reichweite samt Durchschnittsverbrauch und die eingegebene als Rückfall. Das Logbuch wird dafür nur gelesen, solange ein Tankinhalt hinterlegt ist.
- **Teilbetankung.** Speicherst du im Logbuch eine **neue Teiltankung von heute** und kennt die App deinen Verbrauch (drei Intervalle), fragt sie: **„Tankanzeige anheben?“** — mit den getankten Litern und der Strecke, die sie bei deinem Verbrauch ergeben. „Ja“ hebt die Anzeige um diese Strecke an (höchstens bis „voll“), „Nein“ lässt sie. Eine volle Tankung behält ihre Rückfrage „auf voll setzen“.
- **Der Balken ist schmaler.** Die Zahl braucht Platz: im Hochformat (448 dp) ist der Balken statt 392 dp jetzt 320 dp breit, jedes der zehn Segmente rund 30,7 statt 37,9 dp.
- **Unverändert:** das Fahrzeug bleibt rein lesend, die Datenbank bleibt **v6**, keine neue Berechtigung. Neue Einstellungen im DataStore: `fuel_reserve_km`, `fuel_tank_capacity_dl`, `fuel_range_learned_km` (nur ein Cache fürs erste Bild, nie ein Eingang der Rechnung).

### Meine Auslegung

- Das **Fenster von zehn Intervallen** folgt deinen Daten: ein kürzeres Fenster sagt das nächste Intervall nicht besser voraus, schwankt aber deutlich mehr.
- Die Reserve gilt in **km Restreichweite** (nicht in Litern): sie funktioniert auch ohne Tankinhalt und ohne Logbuch.
- Die **Gutschrift** der Teilbetankung wird auf ganze Kilometer gerundet; unter einem Kilometer fragt die App nicht.

### Grenzen

- **Die berechnete Reichweite ist auf etwa ±20 % genau** (in deinen Daten: mittlerer Fehler 17 bis 20 %, unabhängig von der Fenstergröße). Die abgerundete Zahl ist ein Anhaltspunkt, die Reservelampe des Motorrads bleibt maßgeblich.
- Der Zähler zählt weiter **nur bei verbundener Sitzung mit eingeschalteter „Geschwindigkeit per GPS“**: fährst du ohne die App, steht der Rest zu hoch.
- Der **Tankinhalt ist ein Wert, den nur du kennst** (kein Fahrzeug liefert ihn): ein falscher Wert macht die Reichweite um denselben Faktor falsch.
- Alle Tankungen im **Altbestand gelten als „voll“**; ob du Teilbetankungen machst, lässt sich aus den Daten nicht ablesen.
- **Am Fahrzeug nichts geprüft.** Die Ablesbarkeit der Zahl und der Marke während der Fahrt (Querformat, Sonne) prüfst du.

## Version 1.43.0 (versionCode 137)

Neu im Logbuch: eine **Auswertung** (Verbrauch mit Diagramm, Wartungsabstände) und **Erinnerungen** („fällig in N km“) für Wartungsintervalle, die du selbst festlegst.

### Was sich ändert

- **Auswertung über der Liste.** Das Logbuch zeigt jetzt oben eine **Übersicht** der Wartung (Kettenpflege klein/groß, Service klein/groß, Reifenwechsel, Kettenkit-Wechsel: „vor N km“, Datum und Stand des letzten Eintrags, bei Reifen das Fabrikat, der mittlere Abstand) und die **Auswertung** mit je einer Karte für **Tanken**, **Öl** und **Kühlflüssigkeit**: der Durchschnitt als große Zahl (l/100 km bzw. ml/1000 km), ein Mini-Diagramm und „n Intervalle · zuletzt …“. Der **Filter** bestimmt, was oben steht: „Alle“ zeigt die Übersicht und alle drei Karten, Tanken, Öl und Kühlflüssigkeit nur die eigene Karte, Wartung die Übersicht.
- **Verbrauch je Eintrag.** Jede Zeile, die ein Verbrauchsintervall abschließt, zeigt den Wert („7,4 l/100 km“, „100 ml/1000 km“).
- **Detailseite je Karte.** Ein Tipp auf eine Karte öffnet das große **Balkendiagramm** (die letzten 24 Intervalle, der jüngste rechts, der Durchschnitt als gestrichelte Linie), die **Kennzahlen** (Durchschnitt, letzter, bester und schlechtester Wert; bei Tanken Summe der Liter, mittlere Strecke, Ø Preis je Liter, Kosten je 100 km), die **Intervalle** (jüngste zuerst) und Hinweise zur Rechnung.
- **So wird gerechnet.** Tanken **Voll-zu-Voll**: ein Intervall endet bei jeder vollen Tankung mit einer vollen Vorgängerin, Teiltankungen dazwischen zählen mit. Der **Durchschnitt ist die Summe der Liter durch die Summe der Kilometer** (nicht der Mittelwert der Einzelwerte: der ist verzerrt). Öl und Kühlflüssigkeit je Art zwischen zwei Einträgen derselben Art, mit der Menge des späteren Eintrags. Ein gelöschter Eintrag verschwindet sofort auch aus der Auswertung, „Rückgängig“ bringt ihn zurück.
- **Wartungsintervalle (Erinnerungen).** In **Einstellungen → Fahrzeug → „Wartungsintervalle“** legst du je Wartungsart fest, nach wie vielen Kilometern sie fällig ist (50 bis 100 000 km, leer löscht das Intervall); derselbe Dialog öffnet sich mit einem Tipp auf eine Zelle der Übersicht. **Es gibt keine vorbelegten Werte** — ohne Intervall steht „Intervall festlegen“. Mit Intervall zeigt die Zelle **„fällig in N km“** ab dem letzten Eintrag der Art, **gelb im letzten Zehntel** des Intervalls, **rot ab der Fälligkeit** („jetzt fällig“, „überfällig seit N km“); der Text sagt es auch ohne Farbe.
- **Geschätzter Kilometerstand („ca.“).** Die App kennt deinen Tacho nicht. Für „fällig in“ rechnet sie mit dem **höchsten Stand im Logbuch plus den per GPS gezählten Kilometern seit genau diesem Eintrag** (dieselben Kilometer wie bei der Tankanzeige) und kennzeichnet das mit „ca.“; die Zeile unter der Übersicht nennt die Rechnung. Ein neuer Eintrag mit dem echten Tachostand setzt den Zähler neu.
- **Nur im Logbuch.** Fälligkeit erscheint **nicht** im Dashboard und löst **keine** Benachrichtigung aus (so hast du es entschieden).
- **Unverändert:** das Fahrzeug bleibt rein lesend, die Datenbank bleibt **v6** (die Auswertung rechnet aus den vorhandenen Einträgen), keine neue Berechtigung. Die Intervalle und der GPS-Zähler stehen im DataStore, nicht in der Datenbank.

### Meine Auslegung

- **„Bald fällig“ = das letzte Zehntel des Intervalls (mindestens 1 km)** ist meine Darstellungswahl, kein Wert von dir; er lässt sich an einer Stelle ändern.
- Die Übersicht rechnet „fällig in“ und „vor N km“ gegen den **geschätzten** Stand, die Prüfregeln beim Speichern und der Hinweis „Letzter Stand“ bleiben beim Stand der Einträge. Ein zu niedriger Schätzwert ersetzt nie einen höheren Stand aus dem Logbuch.

### Grenzen

- **Die Schätzung ist meist zu niedrig.** Gezählt wird nur bei **verbundener Sitzung und eingeschalteter „Geschwindigkeit per GPS“** (wie bei der Tankanzeige). Fährst du ohne OBD-Verbindung, fehlen diese Kilometer, und „fällig in N km“ ist zu optimistisch. Ein neuer Eintrag mit dem echten Tachostand korrigiert das. Die Schätzung ist nur gegen eingespielte Werte getestet, nie am Fahrzeug, und die GPS-Genauigkeit der Strecke ist für diese Rechnung nicht gemessen.
- **Nur nach Kilometern.** Eine Wartung nach Zeit (etwa Reifen alle zwei Jahre) kennt das Logbuch nicht.
- **Öl und Kühlflüssigkeit:** die App kennt keine Wechsel — ein Intervall über einen Wechsel ist zu niedrig; die Einzelwerte streuen stark (50-ml-Schritte, Ablesung nach Augenmaß), maßgeblich ist der Durchschnitt. Wechselst du Reifen vorne und hinten getrennt, zeigt die Übersicht nur den letzten Eintrag der Art.
- **Tanken:** Teiltankungen im Altbestand gelten als voll und verzerren einzelne Intervalle; der Kilometerstand bleibt Handeingabe, ein falscher Stand verfälscht sein Intervall.
- **Am Fahrzeug nichts geprüft.** Gerendert und im Gerätetest gesehen (Pixel 8 Pro, Querformat); die Ablesbarkeit am Motorrad und im Hochformat ist nicht geprüft. In der ersten Fassung waren die Karten im Querformat abgeschnitten — das ist behoben.
- **Tests:** 2777 JVM-Tests (155 mehr), 737 Gerätetests; 110 Mutationsproben (60 an der Auswertung, 50 an den Erinnerungen), alle nicht gleichwertigen erkannt; ein gleichwertiger Mutant bleibt dokumentiert.

## Version 1.42.2 (versionCode 136)

Aufgeräumt, nichts Sichtbares: **`DashboardViewModel` und `ReadingsPipeline` sind in kleinere Einheiten zerlegt**, die App verhält sich wie in 1.42.1.

### Was sich ändert

- **Für dich: nichts.** Kein Bildschirm, keine Einstellung, keine Daten und kein Verhalten ändern sich. Das Fahrzeug bleibt rein lesend.
- **Im Code:** die Zustandsübergänge des Dashboards (Verbindung steht, Werte eingefroren oder veraltet, Verbindungsverlust, Wiederverbindung) sind jetzt reine Funktionen in `DashboardStateTransitions`, die Strecke der Tankanzeige ist der `FuelDistanceTracker`, die Auswahlliste der Kacheln und die Getriebedaten haben eigene Dateien (`AvailablePids`, `GearRatiosFlow`). Aus der Pipeline der Messwerte sind die GPS-Geschwindigkeit (`GpsSpeedFlow`), der Zustand der Fahrzeugwerte mit seiner Log-Zeile und Marker-Zeile (`ValuesStateReporter`) und die einmal je Sitzung gelesenen Einstellungen (`SessionPlan`) herausgezogen. `DashboardViewModel` hat danach 387 statt 530 Zeilen, `ReadingsPipeline` 453 statt 512.
- **Eine technische Kleinigkeit:** das ViewModel schreibt den Zustand jetzt atomar (`update` statt `value = value.copy(…)`); das Ergebnis ist dasselbe.
- **Nicht angefasst:** `ReadingsPipeline` bleibt die einzige Datei über 400 Zeilen. Der Rest hängt am gemeinsamen Zustand der Sitzung und an den dokumentierten Reentrancy-Fallen; ihn herauszuziehen wäre ein größerer Umbau und ist bewusst nicht Teil dieses Releases (Entscheidung des Nutzers: erstmal so lassen).
- **Tests:** 62 neue Tests (davon zwei in der Pipeline für Lücken, die die Mutationsproben aufdeckten); 72 Mutationsproben, alle erkannt.

## Version 1.42.1 (versionCode 135)

Aufgeräumt, nichts Sichtbares: **vier große Quelltext-Dateien sind aufgeteilt**, die App verhält sich wie in 1.42.0.

### Was sich ändert

- **Für dich: nichts.** Kein Bildschirm, keine Einstellung, keine Daten und kein Verhalten ändern sich. Das Fahrzeug bleibt rein lesend.
- **Im Code:** die Eintragsseite des Logbuchs (Datumsfeld und die zwei Rückfragen), der Öl-Streifen, das Bluetooth-Symbol mit dem Verbindungs-Punkt und das Kachelraster des Dashboards sowie die Abfrageschleife der Live-Werte stehen jetzt in eigenen Dateien (`LogEntryDialogs`, `OilTemperatureBarStrip`, `ConnectionIndicator`, `DashboardSlotGrid`, `LivePoller`). Das Kachelraster ist dabei nur noch einmal geschrieben statt je Ausrichtung. Dazu acht neue Tests für die Abfrageschleife und vier Vorschauen.
- **Nicht angefasst:** `DashboardViewModel` und `ReadingsPipeline` (beide noch über 400 Zeilen, die Aufteilung hängt an gemeinsamem Zustand und bleibt eine eigene Entscheidung).

## Version 1.42.0 (versionCode 134)

Neu: ein **Logbuch** für Tanken, Öl, Kühlflüssigkeit und Wartung, mit Export und Import.

### Was sich ändert

- **Viertes Segment „Logbuch“** unter „Fahrten“ (Fahrten · Aktuell · Historie · Logbuch). Neun Arten von Einträgen: **Tanken** (Liter, „voll getankt“, optional die Kosten), **Öl nachfüllen** und **Kühlflüssigkeit nachfüllen** (Menge in ml), **Kettenpflege** und **Service** (je klein oder groß), **Reifenwechsel** (mit Fabrikat) und **Kettenkit-Wechsel**. Jeder Eintrag hat ein **Datum** und den **Kilometerstand**, den du vom Tacho eintippst (die App kennt keinen), dazu eine Notiz.
- **Liste und Eintrag.** Die neuesten Einträge stehen oben; ein Filter trennt Tanken, Öl, Kühlflüssigkeit und Wartung. Ein Tipp auf die Zeile öffnet den Eintrag, der Knopf „Eintrag“ legt einen neuen an, **Löschen** geht wie im Fahrtenverlauf mit Papierkorb oder Wischen und „Rückgängig“. Die Eintragsseite ist eine eigene Seite (kein Dialog), im Querformat verdeckt die Tastatur so nichts.
- **Fehler sind sichtbar.** Tippst du auf „Speichern“ und ein Feld stimmt nicht, springt die Seite zum obersten Feld mit Fehler — im Querformat steht der Knopf unten und der Fehler oben, ohne das sähe „Speichern“ nach nichts aus.
- **Prüfregeln gegen Tippfehler.** Unmögliche Werte (Stand, Menge, Datum in der Zukunft, Kosten, Fabrikat beim Reifenwechsel) sperren das Speichern. Auffälliges fragt nach („Trotzdem speichern?“): ein Stand, der zum Datum nicht passt, ein Preis je Liter außerhalb 0,50 bis 5,00 € oder ein Verbrauch unter 2 oder über 20 l/100 km.
- **Tankanzeige.** Speicherst du eine neue **volle** Tankung mit dem Datum von heute und hast eine Tankanzeige eingerichtet, fragt die App, ob sie auf voll gesetzt werden soll. Beim Bearbeiten, bei einem anderen Datum und beim Import fragt sie nie.
- **Export und Import als CSV.** Das Download-Symbol speichert das Logbuch im Dateidialog oder teilt es, das Upload-Symbol liest eine Datei wieder ein: erst eine **Vorschau** (neue Einträge, schon vorhandene, abgelehnte Zeilen mit Grund, Hinweise), dann nach „Importieren“ **alles oder nichts**. Schon vorhandene Einträge (gleiche Art, Datum, Stand, Menge, Fabrikat) werden übersprungen — ein erneuter Import ändert nichts, und eine **ergänzte** Datei bringt nur die neuen Zeilen.
- **Ein Konverter für Altbestand:** `scripts/logbook_convert.py` wandelt ein Tankprotokoll (CSV) und eine Öl-Liste (Text) in das Importformat um; unplausible Kosten (ein fehlendes Komma) korrigiert er und meldet es, eine Zeile ohne Datum bricht ab, bis du ein Datum dafür angibst.
- **Unverändert:** das Fahrzeug bleibt rein lesend (das Logbuch liest nichts vom Steuergerät), die Berechtigungen, alle übrigen Bereiche. Die Datenbank wird **v6** (eine neue Tabelle; Fahrten, Messwerte, Fehlerhistorie und Logs bleiben unberührt; die automatische Aufbewahrung fasst das Logbuch nie an).

### Meine Auslegung

- Reifenwechsel und Kettenkit-Wechsel haben **keine Kosten**, und „vorne/hinten“ steht im Fabrikat oder in der Notiz (kein eigenes Feld); das Fabrikat ist beim Reifenwechsel Pflicht. Der Filter „Wartung“ fasst Kettenpflege, Service, Reifen und Kettenkit zusammen. Eingabe und Anzeige sind in km und Litern auch bei „imperial“, die Währung ist fest €.
- Liter nimmt die App mit bis zu drei Nachkommastellen (Komma oder Punkt), Kosten in Euro mit bis zu zwei; gespeichert wird in ganzen ml und Cent, ohne Fließkomma.

### Grenzen

- **Der Export ist die einzige Sicherung.** Die App legt kein Backup an (`allowBackup` ist aus): wer die App-Daten löscht oder die App deinstalliert, verliert das Logbuch. Sichere die Datei an einem Ort außerhalb des Telefons.
- **Eine Auswertung** (Verbrauch, Diagramm, „km seit der letzten Kettenpflege“) und **Erinnerungen** gibt es noch nicht.
- Beim Import gilt als gleich: Art, Datum, Stand, Menge und Fabrikat. Änderst du in einer Quelldatei die Menge, den Stand oder das Datum einer alten Zeile, kommt sie als **zweiter** Eintrag; geänderte Kosten oder eine geänderte Notiz werden ignoriert (der alte Eintrag bleibt).
- Am Gerät durchgespielt (Pixel 8 Pro, Debug-App, echter Dateidialog): Import von 102 Einträgen, erneuter Import, ein ergänzter Import (2 neue), Export, Löschen der App-Daten und Import der Exportdatei (104). **Nicht gestartet:** „Teilen“ und der Abbruch im Dateidialog.
- Bei 360 dp Breite und einer Systemschrift ab etwa 115 % brechen die vier Segmente in zwei Zeilen um.
- Der Kilometerstand ist Handeingabe: die App prüft ihn nur gegen die anderen Einträge.

## Version 1.41.1 (versionCode 133)

Die App sagt jetzt laut, wenn keine Fahrzeugwerte ankommen, und führt die GPS-Geschwindigkeit dann weiter.

### Was sich ändert

- **Ein lautes Band statt des kleinen Hinweises.** Bei „Werte eingefroren“, „Keine aktuellen Werte“ und „Werte eingefroren · verbinde neu 1/5“ steht oben ein **gelbes Band in großer Schrift** (mindestens 56 dp hoch, im Querformat einzeilig) mit Warnsymbol. Es sagt nur, was belegt ist; die Ursache (Adapter oder Steuergerät) steht nicht darin. „Nicht verbunden“ und „warte auf Werte“ behalten das schmale Band.
- **„Eingefroren“ meldet sich sofort.** Bisher kam das Band erst 10 s nach dem Beginn der Sperre. Jetzt steht es ab dem ersten zurückgehaltenen Zyklus.
- **Die GPS-Geschwindigkeit läuft weiter.** In diesen Zuständen zeigt die Geschwindigkeits-Kachel die GPS-Geschwindigkeit (beschriftet „Geschw. (GPS)“); alle anderen Kacheln und der Drehzahlbalken bleiben „--“. Die Tankanzeige zählt die Kilometer weiter (die Fahrt vom 24.10. verlor in acht Minuten ohne Werte rund 13 km).
- **Aufgezeichnet wird sie auch.** In der Sperre schreibt jeder zurückgehaltene Zyklus die GPS-Geschwindigkeit in die Fahrt, bei „Keine aktuellen Werte“ jede GPS-Änderung. Die ersten 10 s ohne Zyklus (noch nicht „veraltet“) bleiben ohne GPS-Zeile.
- **Der Zustand steht im Log und in der Fahrt.** Bei jedem Wechsel eine Zeile im App-Log (Beginn der Sperre mit dem zurückgehaltenen Zyklus, Ende, „keine aktuellen Werte“) und eine Zeile `VALUES_STATE` in der Fahrt (0 = Werte da, 1 = eingefroren, 2 = keine aktuellen Werte). So lässt sich der nächste Fall belegen. Wer die CSV auswertet: es gibt jetzt Zyklen ohne Fahrzeugwerte, nur mit der GPS-Geschwindigkeit.
- **Unverändert:** die Erkennung (20 Zyklen und die eingestellte Zeit, einmal neu verbinden, dann zurückhalten), die Datenbank (bleibt v5), die Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Meine Auslegung

- Du hast „Punkte 1–3 bzw. 1–4“ umzusetzen gesagt. Ich habe alle vier offenen Entscheidungen nach meiner Empfehlung gesetzt: gelb statt rot, Zustandszeile in der Fahrt, GPS-Anzeige nur bei „veraltet“, Tankzähler zählt weiter. Zur Bandhöhe hast du „wie das Alarmband“ gesagt; es bleibt bei 56 dp (das Alarmband hat 72 dp), weil das Band im Querformat sonst Kachelhöhe kostet.

### Grenzen

- **Am Fahrzeug nichts geprüft.** Die Ursache des Einfrierens ist weiter unbekannt, ebenso, ob ein Neuverbinden von Hand es heilt. Geprüft ist die Anzeige am Gerät gegen den eingebauten Simulator (er friert auf Wunsch ein) und mit Tests.
- **Die rund 60 s vor der Sperre bleiben ohne Signal:** erkannt wird weiter erst nach 20 Zyklen und dem Neuverbinden. Früher zu erkennen wäre eine eigene Entscheidung.
- Im Querformat am echten Dashboard (mit Tankzeile) ist die Kachelhöhe mit dem Band nicht gemessen; gerechnet bleibt sie knapp über den 120 dp.
- Das Band hat keinen Ton und keine Benachrichtigung und ist nicht anklickbar.

## Version 1.41.0 (versionCode 132)

Der App-Log lässt sich jetzt exportieren, so wie alle Fahrten.

### Was sich ändert

- **Logs exportieren.** In den App-Logs steht links vom Papierkorb ein Download-Symbol. Es öffnet einen Dialog mit **Speichern** (Dateidialog des Systems, z. B. Downloads), **Teilen** (Teilen-Menü) und Abbrechen. Das Ergebnis ist **eine CSV-Datei** `applog_<Zeit>.csv` mit den Spalten `timestamp,level,message` (Zeit in Millisekunden UTC wie bei den Fahrten, älteste Zeile zuerst). Das Symbol ist ausgegraut, solange keine Zeile sichtbar ist.
- **Exportiert wird, was du siehst.** Hast du „Alle löschen“ gedrückt und das Rückgängig-Fenster ist noch offen, bleiben die ausgeblendeten Zeilen aus der Datei; Zeilen, die danach entstanden sind, sind dabei.
- **Der Dialog warnt:** die Datei enthält den Namen deines Adapters und Fehlermeldungen (seit 1.40.0 bei eingefrorenen Werten auch die rohen Antworten des Steuergeräts). Sie verlässt das Gerät nur, wenn du sie teilst.
- **Unverändert:** das Löschen mit Rückfrage und Rückgängig, die Aufbewahrung (30 Tage, höchstens 1000 Zeilen, einmal je App-Start), die Datenbank (bleibt v5), die Berechtigungen. Das Fahrzeug bleibt rein lesend.
- **Aufgeräumt:** der Dialog „Alle Fahrten exportieren“, das Teilen-Menü und das Kopieren in die gewählte Datei sind jetzt gemeinsame Bausteine für Fahrten und Log; das Aufräumen alter Exporte (älter als ein Tag) trifft beide Dateiarten.

### Meine Auslegung des Wunsches

- Du hast „analog zu den Fahrten“ gesagt. Spalten, Dateiname und der Hinweis im Dialog sind meine Wahl; eine lesbare Zeitspalte gibt es nicht (die Zeit ist in Millisekunden wie in der Fahrten-CSV).

### Grenzen

- **Der Dateidialog und das Teilen-Menü des Systems lassen sich im Test nicht bedienen.** Belegt ist das Schreiben in eine Datei und was der Bildschirm vom Export verlangt, nicht der echte Weg durch die Systemdialoge.
- Die Aufbewahrung bleibt: wer ein auffälliges Log braucht, exportiert es **vor** dem Löschen und vor dem Ablauf der 30 Tage. In einer sehr langen Sitzung kann die Datei mehr Zeilen enthalten, als der Dialog nennt (er nennt die sichtbaren, höchstens 1000).

## Version 1.40.0 (versionCode 131)

Die App erkennt jetzt, wenn das Fahrzeug weiter antwortet, aber nichts mehr ändert.

### Was sich ändert

- **Eingefrorene Werte werden erkannt.** Auf zwei Fahrten (16.10. und 20.10.) standen Drehzahl, Kühlmittel und Spannung 8 bzw. 15 Minuten auf demselben Wert, während die GPS-Geschwindigkeit weiterlief. Es gab kein Band, der Verbindungspunkt blieb grün. Jetzt gilt der Strom als eingefroren, wenn bei laufendem Motor (ab 500 rpm) **jeder** abgefragte Wert seit mindestens 20 Zyklen **und** seit der Zeit der Einstellung „Reconnect bei eingefrorenen Werten“ (Standard 20 s) unverändert ist. In deinen 15 aufgezeichneten Fahrten standen die Werte höchstens 5 Zyklen (rund 6 s) am Stück gleich.
- **Einmal neu verbinden, dann zurückhalten.** Die App verbindet bei einem eingefrorenen Strom einmal neu. Ist es danach wieder dasselbe, bleibt die Verbindung stehen und die App zeigt „Keine aktuellen Werte“, statt Zahlen, die niemand mehr misst; bewegt sich ein Wert, kommen die Zahlen zurück. Eine Schleife aus Neuverbinden und Warten gibt es nicht (sie legte jedes Mal eine neue Fahrt an).
- **Diagnose im App-Log.** Beim Neuverbinden steht der Grund im Log („values frozen: unchanged for 20 cycles / 28 s“) samt den rohen Antworten des letzten Zyklus und `ATRV`, der Spannung, die der **Adapter** selbst misst. So lässt sich Adapter von Steuergerät unterscheiden. `ATRV` ist ein Befehl an den Adapter, an das Fahrzeug geht nichts.
- **Die Beschreibung der Watchdog-Einstellung** nennt jetzt auch „unveränderte Werte“ (Deutsch und Englisch).
- **Unverändert:** Anzeige, Aufzeichnung, Alarme, Datenbank (bleibt v5), Berechtigungen. Das Fahrzeug bleibt rein lesend.

### Grenzen

- **Am Fahrzeug nichts geprüft; die Ursache des Einfrierens ist unbekannt** (Adapter, Steuergerät oder Bluetooth). Ob ein Neuverbinden es heilt, ist offen. Liegt es am Steuergerät, endet die App nach dem Neuverbinden bei „Keine aktuellen Werte“.
- **Verzögerung:** erkannt wird nach rund 30 s (20 Zyklen bei 1,5 s Takt). Bis dahin und nach dem Neuverbinden noch einmal so lange laufen die eingefrorenen Werte weiter durch.
- **Falsch-positiv-Risiko:** ein Fahrzeug, dessen Werte bei laufendem Motor wirklich 20 Zyklen und die eingestellte Zeit identisch sind, würde einmal neu verbunden und dann als „Keine aktuellen Werte“ gezeigt, bis sich ein Wert bewegt. Bei deinem Motorrad kam das in 15 Fahrten nie vor.
- Jedes Neuverbinden legt eine neue Fahrt an (wie beim Watchdog).
- **Aus dem App-Log der Fahrt vom 20.10.:** die Fahrt begann nach zwei fehlgeschlagenen Verbindungsversuchen und einem unlesbaren Auslesen der Fehlercodes; zum Einfrieren steht keine Zeile im Log. Ob der holprige Start mit dem Einfrieren zusammenhängt, ist offen.
- **Dein Versuch bei der nächsten Fahrt:** friert es wieder ein, im Stand „Trennen“ und „Verbinden“ drücken und notieren, ob die Werte zurückkommen; danach den Log-Eintrag lesen.

## Version 1.39.1 (versionCode 130)

Der Lade-/Entlade-Balken hat beim Start und beim Abstellen keine Lücke mehr.

### Was sich ändert

- **Kein leerer Balken mehr beim Wechsel Motor an/aus.** Bisher war der Balken nach dem Start rund 18 s leer (15 s Einschwingzeit, dann drei Proben) und nach dem Abstellen mit Zündung an, bis drei neue Proben da waren. Jetzt zeigt er ab der **ersten** Probe des neuen Zustands etwas; bis drei Proben da sind, ist der Wert das Mittel seit dem Wechsel, danach gilt wieder das 10-s-Fenster.
- **Das Fenster beginnt bei jedem Wechsel weiterhin neu:** die Zündung-an-Werte (rund 12 V) gelangen nicht in den laufenden Balken, die 13,6 V des laufenden Motors nicht in den Stand nach dem Abstellen.
- **Die Einschwingzeit von 15 s entfällt für die Anzeige.** Für Alarme und Min/Max je Fahrt gilt sie unverändert.
- **Nach dem ersten Verbinden mit stehendem Motor** braucht der Balken wie bisher drei Proben; ein Verbinden bei laufendem Motor zählt als Wechsel, der Balken steht dort ab der ersten Probe.
- **Unverändert:** die Alarme, Min/Max je Fahrt, die Aufzeichnung der Fahrt und TalkBack. Keine neue Abfrage, keine neue Berechtigung, keine Datenbankänderung.

### Meine Auslegung des Wunsches

- Du hast gefragt, ob sich die Lücke beheben lässt, **nur für die Anzeige**. Ich habe den letzten Wert zu halten verworfen (nach dem Start stünde rot bei laufendem Motor, nach dem Abstellen grün bei Stillstand — falsch) und zeige stattdessen die erste echte Probe sofort.

### Grenzen

- **Am Fahrzeug nichts geprüft.** Nach dem Start steht zuerst der echte, noch niedrige Wert (die Lichtmaschine läuft hoch, ein Rest des Anlasser-Einbruchs kann kurz sichtbar sein), und die ersten Werte bleiben bis zu 10 s im Mittel: der Balken klettert über einige Sekunden nach Grün. Wie schnell das am Motorrad geht, ist nicht gemessen; der Simulator hält die Spannung konstant bei 14,2 V und kann weder Start noch Stopp nachspielen.
- **Beim Abstellen** erklärt meine Rechnung nur 3 bis 5 s Lücke, nicht die gemeldeten 18 s. Vermutung ohne Messung: das Steuergerät antwortet bei „Zündung an“ ohne Motor nicht auf die Drehzahl, das Motor-Tor hält sie 12 s, die Zyklen laufen langsam. Die Änderung beseitigt die Lücke in beiden Fällen. **Nicht geändert** ist, wann „Motor aus“ erkannt wird (es dient auch den Alarmen): fehlt die Drehzahl, zeigt der Balken bis zu 12 s weiter den Lauf-Stand.

## Version 1.39.0 (versionCode 129)

Der Lade-/Entlade-Balken zeigt die Spannung jetzt schon vor dem Start des Motors.

### Was sich ändert

- **Vor dem Start (App verbunden, Motor noch aus)** zeigt der Balken in der Spannungs-Kachel schon die Spannung: dieselbe Lage, dieselben Grenzen, Farben, Glättung und Hysterese wie bei laufendem Motor. Typisch ist „Zündung an“ mit rund 11,9 V, also rot unter der Nulllinie. Der Balken erscheint rund 3 bis 5 s nach dem ersten Wert, ohne die 15 s Wartezeit.
- **Bei laufendem Motor bleibt alles wie vorher.** Beim Start (und beim Abstellen) wird die Glättung geleert, damit die Werte des einen Zustands nicht in den Balken des anderen gelangen. Nach dem Start ist der Balken deshalb leer, bis die Einschwingzeit vorbei ist und drei Proben da sind (rund 18 s) — das war schon so, fällt jetzt nur auf, weil er davor etwas zeigt.
- **TalkBack:** vor dem Start liest es nur die Zahl, ohne „lädt“, „lädt kaum“ oder „entlädt“; bei laufendem Motor wie bisher mit dem Zustandswort.
- **Unverändert:** die Alarme, Min/Max je Fahrt und die Aufzeichnung der Fahrt (sie schreibt die Spannung wie bisher ab dem Verbinden; der Zustand des Balkens wird nie aufgezeichnet). Keine neue Abfrage, keine neue Berechtigung, keine Datenbankänderung.

### Meine Auslegung des Wunsches

- Du hast gewünscht, **nur** im Balken schon vor dem Start die Spannung zu sehen, ohne Protokollierung. Ich habe „Protokollierung“ so gelesen: Alarme, Min/Max je Fahrt und Aufzeichnung bleiben, wie sie sind.
- Das Zustandswort für TalkBack entfällt vor dem Start: „lädt kaum“ bei 12,9 V und stehendem Motor wäre falsch, es lädt nichts.

### Grenzen

- **Am Fahrzeug nichts geprüft.** Dass das Steuergerät bei „Zündung an“ 0 rpm meldet (der Balken gilt dann als „Motor aus“), ist angenommen. Wie sich der Balken beim Anlassen verhält, zeigt erst eine Fahrt: beim Orgeln unter 500 rpm zählt der Motor noch als aus, der Anlasser-Einbruch kann das 10-s-Mittel kurz nach unten ziehen.
- Rot vor dem Start ist normal (die Batterie versorgt bei „Zündung an“ die Verbraucher; in den Fahrten 11,5 bis 12,3 V).

## Version 1.38.0 (versionCode 128)

Der Detail-Dialog einer Fahrt zeigt jetzt den kleinsten und größten Wert von Kühlmittel und Spannung (Idee F11).

### Was sich ändert

- **Neuer Block „Messwerte der Fahrt“** im Detail-Dialog (Tipp auf eine Fahrt unter „Fahrten“), hinter den Fehlercodes: zwei Zeilen, **Kühlmittel** und **Bordspannung**, unter den Spalten **Min** und **Max**. Eine Zahl je Feld, kein Diagramm. Fehlt ein Wert, steht „–“, nie 0.
- **Aus den vorhandenen Messwerten gerechnet:** keine neue Aufzeichnung, keine Datenbankänderung, keine Berechtigung. Es gilt auch für ältere Fahrten, soweit sie den Wert aufgezeichnet haben.
- **Einheiten wie in den Kacheln:** Volt mit einer Nachkommastelle, das Kühlmittel in ganzen Grad, bei imperialen Einheiten in °F.
- **Ein Lesefehler wird als solcher gemeldet** („Die Messwerte konnten nicht gelesen werden.“), er sieht nie wie „nichts aufgezeichnet“ aus.
- **TalkBack** liest jede Zeile als einen Satz („Kühlmittel: kleinster Wert 20 °C, größter Wert 79 °C“, bzw. „… nicht erfasst“).

### Meine Auslegung des Wunsches

- Du hast „Kühlmittel min und max und Spannung min und max“ bestellt. **Die Spannung zählt nur bei laufendem Motor, ab 15 s nach dem Start** (dieselbe Regel wie bei den Alarmen und dem Lade-/Entlade-Balken). Über alle Zeilen wäre das Minimum fast immer der Anlasser-Einbruch (bis 7,8 V gesehen) oder die Spannung bei „Zündung an“ (Median 11,9 V), und die Wirkung von Heizgriffen und Lüfter (11,6 bis 12,8 V) läge nie vorn. Ein Hinweis unter der Tabelle nennt die Regel. Das Kühlmittel zählt ungefiltert, sein Minimum ist die Starttemperatur.
- Der Block steht **hinter** den Fehlercodes (die Codes stehen oben, im Querformat ist die Höhe knapp); bei einer Fahrt mit Codes liegt er unter dem Rand und ist durch Scrollen erreichbar.

### Grenzen

- **Am Fahrzeug nichts geprüft.** Am Gerät im Querformat mit einer Fahrt vom ECU-Simulator gesehen (der hält die Spannung konstant: ein Unterschied zwischen Min und Max der Spannung ist damit nicht belegt, ebenso wenig Lüfter- oder Heizgriff-Einbrüche). Nicht gesehen: der Dialog im Hochformat und mit Fehlercodes.
- Die Spannung steht erst seit 1.36.0 auch ohne Spannungs-Kachel in der Fahrt (Alarm an: jeder 4. Zyklus); ältere Fahrten zeigen bei der Spannung oft „–“. Die Spannung ist die des Steuergeräts, nicht der Klemme.
- Eine laufende Aufzeichnung zeigt den Stand beim Öffnen des Dialogs, ohne Live-Update.

## Version 1.37.0 (versionCode 127)

Die Spannungs-Kachel zeigt jetzt links einen Lade-/Entlade-Balken: man sieht im Stand mit Lüfter und Heizgriffen, wohin die Batterie läuft (Idee F3).

### Was sich ändert

- **Neuer Balken in der Spannungs-Kachel** (jede Kachel mit der Steuergerätespannung): senkrecht, 16 dp breit wie der Tankbalken, links neben dem Inhalt, Skala 11–15 V mit einer Nulllinie bei 12,7 V. Er füllt von der Nulllinie bis zur über 10 s geglätteten Spannung: nach oben **grün** ab 13,3 V („lädt“), **gelb** von 12,7 bis unter 13,3 V („lädt kaum“), nach unten **rot** unter 12,7 V („entlädt“). Die Zahl in der Kachel bleibt der aktuelle Messwert.
- **Nur bei laufendem Motor:** „lädt“ und „entlädt“ sind Aussagen über die Lichtmaschine. Ohne laufenden Motor und in den ersten 15 s nach dem Start (Anlasser-Einbruch) zeigt der Balken nur Spur und Nulllinie; ohne Verbindung ist die Linie gedämpft. Eine Hysterese von 0,1 V verhindert, dass die Farbe an einer Grenze flackert.
- **TalkBack** liest das Zustandswort hinter dem Wert („Steuergerätespannung: 13,6 V, lädt“), ohne Zustand wie bisher.
- **Die Kachel rückt um 24 dp:** Beschriftung, Sparkline und Wert beginnen weiter rechts (der Wert schrumpft bei Bedarf wie bisher). Die 4-dp-Statusleiste links bleibt, wie sie war.
- Keine neue Abfrage, keine neue Berechtigung, keine Datenbankänderung; die Spannungs-Alarme bleiben unverändert und unabhängig vom Balken.

### Meine Auslegung des Wunsches

- Du hast Balken, Skala, Nulllage und Farbgrenzen vorgegeben. Ich habe angekündigt und umgesetzt: Füllung von der Nulllinie (nicht von unten), die ganze Füllung in der Zustandsfarbe (wie die Tankanzeige), stufenlos, Glättung 10 s, nur bei laufendem Motor, Balken innerhalb der 12 dp Innenrand und 8 dp hinter der Statusleiste. Die „Lüfter läuft“-Anzeige ist nicht gebaut.
- **Rot im Normalbetrieb:** im Stand mit Lüfter (Median 12,3 V bei 90 °C) ist der Balken rot, obwohl alles normal ist. Rot heißt hier „Batterie wird entladen“, nicht „Gefahr“. Das ist eine dritte dokumentierte Farb-Ausnahme (wie Tankanzeige und Ölbalken).

### Grenzen

- **Am Fahrzeug nichts geprüft.** Die Grenzen 13,3 V und 12,7 V stammen aus neun kühlen Fahrten und der Faustregel für die Ruhespannung einer vollen 12-V-Batterie (12,6–12,8 V, für dieses Motorrad nicht gemessen); die Spannung ist die des Steuergeräts, nicht der Klemme. Die Grenze „lädt kaum“/„entlädt“ ist die am wenigsten abgesicherte (Gegenprobe: ein Multimeter an der Batterie). Sommer, Gelände und Stau fehlen in den Daten.
- Die Ablesbarkeit am Motorrad (Breite, Farbe in Sonne) prüfst du auf der Fahrt. Der Zustand wird nicht aufgezeichnet.
- Ohne Spannungs-Kachel gibt es keinen Balken.

## Version 1.36.1 (versionCode 126)

Aufräum-Runde nach dem Alarm-Release: ein Alarm überlebt eine kurze „veraltet“-Phase, die Fehlerwache gibt nicht mehr auf, das Alarmband ist für Screenreader ruhiger und das rote Warnsymbol auf hellen Flächen besser zu sehen.

### Was sich ändert

- **„Veraltet“ beendet die Zahlen-Alarme erst nach 20 s Schonfrist.** Ein Zyklus, in dem zwei Abfragen ins Zeitlimit laufen (rund 10,5 s), löst „veraltet“ aus. Bisher löschte das Alarm, Quittierung und Einschwingzeit sofort und ließ denselben Alarm nach seiner Dauer erneut klingeln. Jetzt bleibt er bestehen, wenn die Werte innerhalb von 20 s zurückkommen (30 s ohne Werte insgesamt). Bleiben sie weg (Zündung aus), endet der Alarm wie bisher, nur später. **Während der Frist zeigt das Band keine Zahl** (die Kacheln zeigen „--“, eine bis zu 30 s alte Zahl wäre falsch), sondern nur die Art („Kühlmittel heiß“); Fehlercodes bleiben stehen.
- **Die Fehlerwache gibt nicht mehr auf.** Scheiterte das Nachlesen mit einem Verbindungsverlust, obwohl die Verbindung noch stand (ersetzt durch eine neue), beendete das die Wache für den Rest der Sitzung. Jetzt liest sie in der nächsten Minute weiter.
- **Der Tankzähler wird beim Beenden immer gespeichert,** auch wenn das Zurücknehmen der Alarm-Benachrichtigungen scheitert.
- **TalkBack:** die Beschreibung des Alarmbands nennt Stufe und Art, nicht mehr die Live-Zahl („Warnung: Kühlmittel heiß. Zum Quittieren tippen.“). Vorher wechselte sie mit jedem Messwert.
- **Das rote Warnsymbol im Band** hat auf hellen Flächen mehr Kontrast (4,29:1 statt 2,49:1 im hellen Standard-Schema; auf allen Schemata und Stufen mindestens 3:1, aus den gerenderten Bildpunkten gelesen).
- **Intern:** die Fehlerwache (`FaultWatch`), die Alarm-Einstellungen (`AlarmPreferences`), die Gelände-Rechnung und die Schonfrist stehen in eigenen Dateien; `ReadingsPipeline` hat 393 statt 490 Zeilen, `AppPreferences` 399 statt 461, `DashboardViewModel` 475 statt 490 (**bleibt über 400**). `ThresholdAlarm` ignoriert nicht endliche Proben, bevor es die letzte Zahl merkt (über den Tracker bisher nicht erreichbar); die Schalter-Standards der Alarme stehen nur noch einmal.

### Meine Auslegung des Wunsches

- „Alle Punkte unter ‚Kleine Reste aus den Alarmen‘ bearbeiten“, dann „ja“ zum Release. Die Entwurfsfrage zu „veraltet“ war offen und ich habe sie entschieden: Schonfrist von 20 s (eine Konstante, einzeln rückgängig zu machen).
- **Folge, ausdrücklich:** eine Lücke ohne Werte bis 30 s unterbricht den Lauf der Regeln nicht mehr (vorher setzte „veraltet“ sie nach 10 s zurück): 101 °C Kühlmittel bei t = 0, „veraltet“, dann 101 °C bei t = 25 s löst die Warnung mit dem zweiten Zyklus aus. Das ist die 30-s-Lücke der Regeln, jetzt auch mit „veraltet“ dazwischen; ein Test hält es fest. Bei ausgeschalteter Zündung steht ein Zahlen-Alarm 30 statt 10 s nach dem letzten Zyklus im Band.

### Grenzen

- **Am Fahrzeug nichts geprüft;** die Schonfrist ist nur gegen eingespielte Ereignisse getestet, nicht mit einem Adapter, der zwei Zeitlimits in einem Zyklus liefert.
- **TalkBack nicht geprüft:** der sichtbare Text im Band (mit der Zahl) wechselt weiter mit jedem Messwert, und Compose meldet solche Änderungen in einer Live-Region. Ob TalkBack trotz gleicher Beschreibung neu ansagt, ist nicht am Gerät geprüft (ein TalkBack-Audit gab es nie). Abhilfe wäre `clearAndSetSemantics` am Band, mit Umbau der Text-Tests.
- Das Alarmband überlagert weiter die oberen 72 dp der Kacheln (unverändert gegenüber 1.36.0).
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 2100 JVM-Tests (davon 65 Doku-Tests) und 540 Instrumentation-Tests, alle grün; 87 Vorschauen; Lint 0 Fehler, 1 bekannte Warnung. Netto 19 JVM- und 7 Geräte-Tests mehr gegenüber 1.36.0.
- **Verfahren:** Test zuerst, wo es ging; ein unabhängiges Review (opus) fand nur kleine Punkte, alle übernommen (u. a. die Zahl im Band während der Frist, die erste Frist bei einem zweiten „veraltet“, ein unabbrechbares Ende). Mutationsproben: Schonfrist sofort beenden, Abbruch durch den nächsten Zyklus entfernen, die drei `cancel()`-Aufrufe entfernen (anfangs überlebte diese Mutation; der Test zählt jetzt die Aufrufe von `onSessionEnded`), die erste Frist ersetzen, die Basis-Kandidaten-Logik des Fehlerwächters — alle rot.

## Version 1.36.0 (versionCode 125)

Drei **Alarme** unterwegs — Spannung, Kühlmittel und neue Fehlercodes — mit einem Alarmband im Dashboard und einer Systembenachrichtigung. Die Gelände-Kachel zeichnet ihre Steigungslinie jetzt so dick wie die übrigen Sparklines.

### Was sich ändert

- **Spannung:** Warnung (rot) bei unter 12,2 V für mindestens 10 s, Hinweis (gelb) bei unter 12,5 V für mindestens 20 s, dazu ein fester Hinweis „Entladung“ bei unter 13,0 V für mindestens 3 min. Die Spannung (`0142`) wird bei eingeschaltetem Alarm alle 4 Zyklen zusätzlich abgefragt und steht dann auch in der Fahrtaufzeichnung und im CSV, auch ohne Kachel.
- **Kühlmittel:** Warnung ab 100 °C für mindestens 5 s, Hinweis ab 95 °C für mindestens 10 s.
- **Neuer Fehlercode unterwegs:** die App liest Modus 03/07 alle 60 s nach (nach einer Änderung schon nach 10 s). Ein neuer Code zählt erst, wenn er in zwei Auslesungen hintereinander auftaucht; ein bestätigter Code ist eine Warnung, ein nur ausstehender ein Hinweis. Jedes erfolgreiche Auslesen geht auch in die Fehlerhistorie.
- **Ein Wert allein alarmiert nie:** er muss anhalten, und nur bei laufendem Motor (ab 500 rpm; die Spannung zählt erst 15 s nach dem Start). Ein einzelner Ausreißer setzt den Lauf nicht zurück. Ein Alarm endet, wenn der Wert 5 s lang ununterbrochen jenseits des Rückkehr-Abstands liegt (0,2 V bzw. 3 °C), auch wenn gar keine Werte mehr kommen.
- **Alarmband im Dashboard:** eine volle Zeile, die die obere Kante der Kacheln **überlagert**, mindestens 72 dp hoch, mit größerer Schrift; nichts verschiebt sich. Es zeigt immer nur den wichtigsten Alarm, weitere stehen als „+N“ daneben. **Ein Tipp quittiert:** ein Fehlercode-Alarm endet damit, ein Spannungs- oder Kühlmittel-Alarm bleibt aktiv, aber verborgen, und kommt bei höherer Stufe oder nach Erlöschen und Wiederkehr zurück. Kein Blinken.
- **Systembenachrichtigung** (Kanal „Alarme“, hohe Wichtigkeit, Warndreieck-Symbol): Ton und Vibration nach Systemeinstellung, auch auf anderen Seiten und bei gesperrtem Bildschirm; Antippen öffnet die App. Ein Fehlercode-Alarm bleibt stehen, bis er quittiert wird (auch nach dem Ende der Sitzung, solange die App geöffnet bleibt).
- **Einstellungen → Alarme:** drei Schalter (nach dem Update alle an) und je Alarm zwei wählbare Schwellen (Spannung 11,8/12,0/12,2 V und 12,3/12,5/12,8 V; Kühlmittel 100/105/110 °C und 92/95/98 °C). Eine Zeile weist darauf hin, wenn Benachrichtigungen gesperrt sind.
- **App-Log:** WARN „Alarm raised: …“ beim Auslösen, INFO „Alarm cleared: …“ beim Erlöschen.
- **Gelände-Kachel:** die Steigungslinie ist jetzt 4 dp stark mit 4 dp Endpunkt (vorher 3 dp / 3,5 dp), wie die Sparklines.

### Meine Auslegung des Wunsches

- Auf „F1 und F4 konzeptionieren, planen und umsetzen“ hast du entschieden: Alarmform **Band + Systembenachrichtigung**, **Schwellen wählbar**, Spannung **nur jeden 4. Zyklus**, Standard **an**; das Band **überlagert** die Kacheln (statt eine Zeile einzuschieben), **72 dp** mit größerer Schrift; Warndreieck als Symbol der Benachrichtigung; die Einblendung der Benachrichtigung bleibt, wie gebaut.
- **Von mir entschieden, nicht gefragt:** F2 (Lüfter-Ausfall) ist nicht dabei; das Band blinkt nicht; es zeigt nur einen Alarm mit „+N“; die Kühlmittel-Schwellen sind auch bei imperialen Einheiten in °C; die Dauern beim Kühlmittel (5 s und 10 s) sind meine Wahl (keine Daten); ein Fehlercode-Alarm erlischt nur durch Quittieren; der Hinweis auf gesperrte Benachrichtigungen entfällt, wenn alle drei Alarme aus sind.

### Grenzen

- **Am Fahrzeug nichts geprüft, kein echter Alarm wurde unterwegs ausgelöst:** der ECU-Simulator meldet nie Fehlercodes und löst die anderen Alarme nicht aus.
- **Die Schwellen stammen aus 9 kühlen Fahrten** (Maximum Kühlmittel 90 °C; ein Spannungshinweis in 1 von 9 Fahrten); Sommer, Gelände und Stau fehlen. **Mit Heizgriffen kann der Spannungshinweis auslösen.**
- **Ton am Lenker:** vermutlich schwer zu hören (Einschätzung, nicht gemessen); das Band ist die Hauptanzeige. Die Einblendung der Benachrichtigung verdeckt kurz Drehzahlbalken und Ganganzeige.
- **Das Band verdeckt, solange es steht, die oberen 72 dp der Kacheln:** die Beschriftungen, im Hochformat fast die ganze Sparkline der oberen Reihe, im Querformat am Gerät (rund 180 dp Kachelhöhe) rund 13 dp vom oberen Sparkline-Rand (gerechnet, nicht am echten Dashboard nachgemessen). Der Wert jeder Kachel bleibt sichtbar. Zwei Fehlercodes werden bei 360 dp Breite und Schriftskala 1,3 mit „…“ gekürzt.
- **Mehrere Fehlercodes (A9 Teil 2) bleiben offen:** bei mehr Codes, als ein Frame fasst, kann die Antwort falsch gelesen werden; das Entprellen mildert es, behebt es nicht. Ein Code, den das Steuergerät später löscht, lässt den Alarm stehen, bis er quittiert wird.
- Ein Zyklus, in dem zwei PIDs ins Zeitlimit laufen (rund 10,5 s), löst „veraltet“ aus und löscht Zahlen-Alarme samt Quittierung; kommen die Werte wieder, klingelt derselbe Alarm nach seiner Dauer erneut (Entwurfsfrage, dokumentiert).
- TalkBack sagt das Band bei jeder Änderung der Zahl neu an (kein TalkBack-Audit); das rote Warnsymbol hat im hellen Standard-Schema nur 2,49:1 Kontrast; ein stummgeschalteter Alarm-Kanal wird nicht erkannt.
- Nicht gemessen: der Mehraufwand der Spannungsabfrage am Takt (Schätzung 0,15–0,3 s je 4. Zyklus) und die Dauer des Fehlercode-Auslesens am Motorrad.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 2081 JVM-Tests (davon 65 Doku-Tests) und 533 Instrumentation-Tests, alle grün; 87 Vorschauen; Lint 0 Fehler, 1 bekannte Warnung. Netto 261 JVM- und 89 Geräte-Tests mehr gegenüber 1.35.1.
- **Verfahren:** Subagenten-gestützt (je Aufgabe Implementierer, Review, Fix-Runde) und ein Schluss-Review; es fand zwei wichtige Fehler, beide behoben: die Haltezeit der Drehzahl (5 s) entsprach dem Lese-Zeitlimit, ein einzelnes Zeitlimit löschte laufende Zahlen-Alarme samt Quittierung und löste sie neu aus (jetzt 12 s); und nach „veraltet“ ging die Basis der Fehlerwache verloren. In mehreren Aufgaben überlebten Mutationen zunächst und schärften die Tests; beide Mutationen der Linienstärke wurden erkannt.

## Version 1.35.1 (versionCode 124)

Die Kachel **„Gelände“** zeigt ihre Werte jetzt auch ohne Verbindung zum Fahrzeug, und die Einstellung „Geschwindigkeit per GPS“ nennt sie.

### Was sich ändert

- **Ohne Verbindung zeigt die Kachel ihre Werte.** In 1.35.0 rechnete sie nur bei stehender Verbindung und zeigte sonst „--“. Höhe, Steigung und Peilung kommen aber vom Telefon (Drucksensor und GPS). Jetzt rechnet die Kachel, sobald ein Slot „Gelände“ trägt und der GPS-Schalter an ist — auch im Zustand „Vorschau · nicht verbunden“. Bis zum ersten GPS-Fix nennt der Slot den Grund („Warte auf GPS-Signal“, „GPS-Geschwindigkeit in den Einstellungen einschalten“ oder die fehlende Berechtigung). Das Band „Vorschau · nicht verbunden“ bleibt und gilt dann nur für die Fahrzeug-Kacheln.
- **Der Hinweistext von „Geschwindigkeit per GPS“ nennt die Kachel** (Deutsch und Englisch): „Auch die Kachel „Gelände“ (Höhe, Steigung, Peilung) braucht diese Einstellung.“

### Meine Auslegung des Wunsches

- „Es könnte doch sofort und immer etwas angezeigt werden“ = die Kachel hängt nicht mehr an der Verbindung zum Fahrzeug, aber weiter am GPS-Schalter (ohne ihn gibt es keine Standortabfrage).
- **Von mir entschieden, nicht gefragt:** die Werte stehen in einem eigenen Zustand im ViewModel und nicht mehr im Dashboard-Zustand, den jedes Verbindungsereignis zurücksetzt; gerechnet wird nur, solange das Dashboard zu sehen ist — fünf Sekunden nach dem Verlassen (anderer Reiter, App im Hintergrund) halten GPS und Drucksensor an, beim Zurückkommen beginnt die Kalibrierung neu und der Graph startet leer.
- **Preis:** auf dem Dashboard ohne Verbindung laufen GPS (1 Hz) und Drucksensor, solange die Kachel gewählt ist. Der Bildschirm bleibt dort ohnehin an.

### Grenzen

- **Wie in 1.35.0:** am Motorrad nicht geprüft, und ein echter GPS-Fix wurde nie erzeugt. Rauschen und Drift des Barometers, die GPS-Höhe unter Bäumen und in Tälern und die Ablesbarkeit während der Fahrt sind nicht gemessen.
- Die Kachel selbst wurde mit der Release-App nicht gewählt oder gesehen; der Smoke-Test wählt sie nicht. Belegt sind die Geräte-Tests im echten Dashboard (mit und ohne Verbindung, mit und ohne GPS-Schalter) mit einer Attrappe für die Eingaben.
- Der Text-Test für die Einstellung entstand nach den Strings, nicht davor; eine Mutationsprobe schlug an (mit `cleanTest`, sonst überspringt Gradle den Test).
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 1820 JVM-Tests (davon 65 Doku-Tests) und 444 Instrumentation-Tests, alle grün; 83 Vorschauen; Lint 0 Fehler, 1 bekannte Warnung. Netto 6 JVM- und 1 Geräte-Test mehr gegenüber 1.35.0 (Differenz der Gesamtzahlen; neu geschrieben wurden die ViewModel-Tests der Kachel, der Text-Test der Einstellung und die Geräte-Tests des Slots im echten Dashboard ohne Verbindung).

## Version 1.35.0 (versionCode 123)

Neue wählbare Kachel **„Gelände“**: Höhe, Steigung und Peilung in einer Kachel, aus Drucksensor und GPS des Telefons.

### Die Kachel

- **Höhe** als große Zahl (Meter, bei imperialen Einheiten Fuß). Sie kommt aus dem Drucksensor, kalibriert gegen die GPS-Höhe; ohne Drucksensor zeigt die Kachel die geglättete GPS-Höhe. Bis die erste brauchbare GPS-Probe da ist (Vertikalgenauigkeit höchstens 20 m), steht dort „--“ statt einer ungeprüften Zahl.
- **Steigung** als Graph der letzten 1000 m Fahrstrecke (ein Punkt je 25 m) mit Nulllinie; daneben der aktuelle Wert („+4 %“). Die Skala ist fest und symmetrisch um null (±10 %, bei steilerem Verlauf größer), Rauschen auf der Ebene bleibt eine flache Linie. Die Steigung gilt ab 10 km/h und nach mindestens 100 m Strecke.
- **Peilung** als Windrose: Nord bleibt oben, die Nadel zeigt die Fahrtrichtung, darunter Himmelsrichtung und Grad („NO 45°“). Es ist der **GPS-Kurs über Grund**, kein Kompass; er gilt ab 8 km/h, darunter bleibt die letzte Peilung 30 s stehen.
- **Wählen:** Long-Press auf eine Kachel → „Gelände“ in der Slot-Auswahl. Die Kachel braucht den GPS-Schalter („Geschwindigkeit per GPS“) und fragt die Standortberechtigung nicht selbst an. Ohne Werte nennt der Slot den Grund: GPS-Schalter aus, Berechtigung fehlt oder wartet auf GPS-Signal.
- **Rechnet nur, wenn man sie sieht:** GPS-Listener (1 Hz) und Drucksensor laufen nur, solange ein Slot „Gelände“ trägt, der GPS-Schalter an ist und die Verbindung steht. Gang- und Tankanzeige sind unberührt (eigener Listener, `GpsSpeedSource` ist nicht umgebaut).
- **Nicht aufgezeichnet:** die Werte erscheinen nicht in der Fahrt und nicht im CSV-Export; die Datenbank bleibt Version 5.

### Meine Auslegung des Wunsches

- „Höhe als Hauptwert, Steigung als Graph und Peilung als Windrose“, eine Kachel (Idee F7 aus der Liste der Funktionsideen).
- **Von mir entschieden, nicht gefragt:** der Graph läuft über die Fahrstrecke (1000 m), nicht über die Zeit; die Rose steht mit Nord oben fest, die Nadel dreht sich; ein eigener Standort-Listener statt des Umbaus der Geschwindigkeitsquelle; das Band mit dem Graphen ist 44 statt 48 dp hoch (sonst schrumpfte der Peilungstext); der Rahmen der Kachel ist aus der Wert-Kachel herausgezogen und wird geteilt.

### Grenzen

- **Am Motorrad nicht geprüft, und ein echter GPS-Fix wurde nie erzeugt** (im Testraum gibt es keinen): Höhe, Steigung und Peilung sind nur gegen eingespielte Fixe getestet. Rauschen und Drift des Barometers am Motorrad, die GPS-Höhe unter Bäumen und in Tälern und die Ablesbarkeit während der Fahrt sind nicht gemessen.
- Gemessen am Gerät: der Drucksensor (ICP20100) ist da und liefert einen plausiblen Druck; Layout in vier Kachelgrößen und bei Schriftskala 1,3, Nadelrichtung in vier Richtungen (als Bildpunkte gelesen), gerenderte Vorschau angesehen.
- Höhe über dem Meeresniveau gibt es ab Android 14; davor wäre es die Höhe über dem Ellipsoid (mehrere Dutzend Meter daneben) — auf dem Testgerät nicht relevant, nicht geprüft.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 1814 JVM-Tests (davon 65 Doku-Tests) und 443 Instrumentation-Tests, alle grün; 83 Vorschauen; Lint 0 Fehler, 1 bekannte Warnung. Netto 122 JVM- und 21 Geräte-Tests mehr (Messlogik, Sensor-Anbindung, ViewModel, Kachel-Logik; Kachel-Layout, Nadelrichtung, Slot im echten Dashboard, echter Drucksensor).
- **Verfahren:** die Sensor-Anbindung schrieb ich versehentlich vor den Tests; statt Rot-zuerst gab es sechs Mutationsproben, alle rot. Ein Layout-Test ließ zuerst eine Mutation überleben (Rose 140 dp: ein zusammengedrückter Text hat ein leeres Rechteck, das nie „überlappt“) und wurde geschärft.

## Version 1.34.0 (versionCode 122)

Alle Fahrten lassen sich in **einer** CSV-Datei exportieren — wahlweise über das Teilen-Menü oder direkt auf dem Gerät gespeichert.

### Export

- **Alle Fahrten in einer Datei.** Im Bereich „Fahrten“ sitzt links vom Papierkorb ein Export-Symbol. Es öffnet den Dialog „Alle Fahrten exportieren“ („n Fahrten als eine CSV-Datei. Die laufende Aufzeichnung ist nicht dabei.“) mit den Knöpfen Abbrechen, **Speichern** und **Teilen** (je mindestens 56 dp hoch). Das Symbol ist wie der Papierkorb nur aktiv, wenn es mindestens eine abgeschlossene, sichtbare Fahrt gibt.
- **Teilen oder Speichern.** „Teilen“ öffnet das Teilen-Menü wie bisher. „Speichern“ öffnet den Dateidialog des Systems: Ort und Name wählst du selbst (vorgeschlagen wird `session_all_<UTC-Zeit>.csv`), die Datei liegt dann lokal auf dem Gerät, ohne Cloud-Umweg.
- **Welche Fahrten:** alle abgeschlossenen, die du noch siehst — nicht die laufende Aufzeichnung und nicht die Fahrten im Rückgängig-Fenster nach einem Löschen. Die älteste steht zuerst, die Datei hat **eine** Kopfzeile.
- **Neue Spalte `session` (die Fahrt-ID), hinten angehängt, in beiden Exporten** — auch beim Export einer einzelnen Fahrt: gleiches Format, Dateien lassen sich zusammenführen. Die Spalten sind jetzt `timestamp,pid,value,name,source,session`; die ersten fünf sind unverändert (ein Parser, der nach Position liest, läuft weiter). Dateien, die vor 1.34.0 exportiert wurden, haben die Spalte nicht.
- **Sicherheit beim Speichern:** die App schreibt zuerst eine vollständige Datei in den Cache und kopiert sie erst dann ins gewählte Ziel. Ein Lesefehler lässt am Ziel keine halbe Datei zurück; die Cache-Datei wird immer entfernt. Ein Ziel, das sich nicht beschreiben lässt, ergibt eine Fehlermeldung. Sind zwischen Dialog und Tipp alle Fahrten verschwunden, sagt eine Meldung „Keine abgeschlossene Fahrt zum Exportieren.“; nach dem Speichern steht „n Fahrten gespeichert“.
- **Größe:** etwa 0,7 MB je Stunde Fahrt (gemessen an 9 Fahrten mit 141 min = 1,6 MB). Große Dateien nehmen nicht alle Teilen-Ziele an (E-Mail-Anhänge sind oft auf 25 MB begrenzt) — dann „Speichern“.

### Meine Auslegung des Wunsches

- „Fahrtaufzeichnungen einfacher exportieren, zum Beispiel alle Fahrten in einer CSV“ = ein Knopf für alle abgeschlossenen Fahrten plus lokales Speichern. Spalte in beiden Exporten und „Speichern“ zusätzlich zu „Teilen“ hast du so entschieden.
- **Von mir entschieden, nicht gefragt:** die Versionsnummer (neue Funktion, 1.34.0); „Speichern“ gibt es nur im Dialog „Alle Fahrten“ — der Teilen-Knopf in der Zeile einer Fahrt bleibt unverändert und hat kein „Speichern“.
- Nicht gebaut: Mehrfachauswahl einzelner Fahrten, Zeitraum-Filter, ZIP, Speichern je Fahrt.

### Grenzen

- **„Speichern“ am echten Dateidialog ausprobiert (nach dem Release-Build, Release-App auf dem Pixel 8 Pro, 2026-10-18):** Export-Symbol → Dialog „8 Fahrten als eine CSV-Datei“ → Speichern → der Dateidialog des Systems öffnet in Downloads mit dem vorgeschlagenen Namen → Speichern → Meldung „8 Fahrten gespeichert“. Die Datei (1,6 MB, 37 580 Datenzeilen) hat die Kopfzeile mit `session`, die acht Fahrten zusammenhängend und aufsteigend, und die Zeilenzahl je Fahrt stimmt mit den früheren Einzel-Exporten überein; die Testdatei wurde danach gelöscht. **Nicht ausprobiert:** „Teilen“ mit dem neuen Export (das Teilen-Menü lässt sich im Geräte-Test nicht bedienen und wurde am Gerät nicht gestartet) und der Abbruch im Dateidialog. Der Systemdialog bleibt im Geräte-Test unerreichbar; getestet sind dort das Schreiben ins Ziel (mit einer Datei-Adresse als Stellvertreter), das ViewModel und der Dialog.
- **Schönheitsfehler:** im Querformat steht „Abbrechen“ im Dialog in einer zweiten Reihe unter „Speichern“ und „Teilen“ (das Dialogfenster ist schmal); bedienbar, aber nicht ideal.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 1692 JVM-Tests (davon 65 Doku-Tests) und 422 Instrumentation-Tests, alle grün. Netto 24 JVM-Tests mehr (Spalten, Dateinamen und Aufräumen; Repository: mehrere Fahrten, Reihenfolge, leere Liste, Fehlerfälle, Speichern; ViewModel: Dialog, Teilen, Speichern, nichts zu exportieren, Fehler, ausgeblendete und laufende Fahrt) und 7 Geräte-Tests mehr (echte Datenbank: eine Datei mit mehreren Fahrten und Speichern in eine Zieldatei; Bildschirm: Knopf aktiv und inaktiv, Dialog mit Anzahl und 56-dp-Knöpfen, Abbrechen, Teilen ruft den Export einmal mit beiden Fahrten auf und zeigt einen Fehler als Meldung), dazu 2 Vorschauen (81). Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).
- **Unterwegs:** ein Geräte-Test von mir gab einen Boolean statt `void` zurück, JUnit lehnte die ganze Klasse ab — behoben. Ein erster Lauf der Geräte-Suite brach nach 205 Tests ab, weil das Gerät die USB-Verbindung verlor; der Wiederholungslauf war vollständig.

## Version 1.33.1 (versionCode 121)

Die Ölkanne vor dem Ölstreifen ist jetzt eine Kontur nach dem Öldruck-Symbol statt einer gefüllten Silhouette.

### Anzeige

- **Form:** hohler Körper, hohler schräger Griff, T-Deckelknopf, langer Ausguss nach rechts oben und ein Tropfen darunter — die Kontur des Öldruck-Symbols (ISO 7000). Vorlage: `Kontrollleuchte_Oeldruck.svg` von Wikimedia Commons (Urheber chris828, gemeinfrei); die Koordinaten sind auf eine Nachkommastelle gerundet und auf die Zeichnung zugeschnitten (ein Pfad mit zwei Aussparungen).
- **Größe:** wie bisher 16 dp hoch, aber **40,5 statt 24 dp breit** (das Original hat etwa 2,4 : 1). Folge: der Ölstreifen beginnt bei rund 59,5 statt 43 dp und ist **16,5 dp kürzer**, im Querformat etwa 2 %, im Hochformat etwa 5 %. Unverändert: die sichtbare Kante 12 dp vom Rand (wie das Tankstellen-Symbol), 8 dp Abstand zum Streifen, die Farbe (`onSurfaceVariant`, nur der Streifen trägt die Farbe).

### Meine Auslegung des Wunsches

- „Optimieren analog zu“ = die Form des Referenz-Symbols übernehmen (Kontur, hohl) und sein Seitenverhältnis beibehalten, statt es auf die alte Breite zu stauchen. Die Form hast du nach dem Vergleich bestätigt („Form passt so“).
- Die Versionsnummer (Patch 1.33.1) habe ich gewählt: reine Darstellungsänderung, keine Funktion und keine Daten.

### Grenzen

- **Die neue Kanne habe ich nur im Hochformat am Gerät gesehen** (Bildschirmfoto der Debug-App im Vorschau-Zustand ohne Verbindung), nicht im Querformat und nicht im Release-Build.
- **Ablesbarkeit am Motorrad ungeprüft:** die Linien sind rund 2,4 dp stark, die Kanne ist als Kontur heller-auf-dunkel feiner als die frühere Fläche.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft.

### Tests

- 1668 JVM-Tests (davon 65 Doku-Tests) und 415 Instrumentation-Tests, alle grün; die Geräte-Suite lief im Hochformat. Neu: zwei Geräte-Tests in `DashboardLeftEdgeAlignmentDeviceTest` — die Kanne ist eine Kontur (Tintenanteil 0,15 bis 0,40; die frühere Silhouette maß 0,4527, vorher rot) und die Zeichnung füllt ihre Box mit 1 dp Rand links. Gegenprobe: mit aufgefüllten Aussparungen meldet der Test 0,5317 und scheitert; der Anteil der echten Kontur ist aus den Pfaden zu 0,33 gerechnet (die Rechnung stimmte beim aufgefüllten Icon auf 1 % mit der Messung überein). Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).

## Version 1.33.0 (versionCode 120)

Fahrten zeigen jetzt, ob das Fahrzeug bei ihrem Beginn Fehlercodes meldete, und „DTCs“ und „Verlauf“ sind ein gemeinsamer Menüpunkt „Fahrten“. Das Hauptmenü hat damit vier statt fünf Punkte: Live, Fahrten, Einstellungen, Beenden.

### Fehlercodes je Fahrt

- **Eine Fahrt merkt sich die Fehlercodes, die das Fahrzeug bei ihrem Beginn meldete.** Es ist dasselbe Auslesen, das die App beim Verbinden ohnehin macht (für die Fehlerhistorie und für „Nur Fahrten mit DTCs speichern“); das Ergebnis geht im selben Schreibvorgang in die Fahrt, ohne zweiten Schritt. „Nur Fahrten mit DTCs speichern“ ist unverändert.
- **Fahrtenliste:** eine Fahrt mit Codes trägt unter der FIN ein Zeichen „N Fehler“ — **rot**, sobald ein bestätigter Code dabei ist, **gelb**, wenn nur ausstehende (Modus 07) dabei sind; dieselben Farben wie die Log-Zeichen mit gleicher Bedeutung. Fahrten ohne Codes und „nicht erfasste“ Fahrten haben kein Zeichen.
- **Details:** ein Tipp auf die Zeile öffnet einen Dialog (kein eigener Bildschirm): Beginn als Titel, Ende und FIN in einer Zeile (ohne FIN: „… · FIN unbekannt“, nicht „FIN: FIN unbekannt“), darunter die Codes mit Beschreibung (dieselbe Zeile wie auf der Fehlercode-Seite). Drei Zustände: die Codes · „Das Fahrzeug meldete keine Fehlercodes.“ · „Für diese Fahrt nicht erfasst.“ Teilen und Löschen bleiben eigene Knöpfe der Zeile.
- **„Nicht erfasst“ ist nicht „keine Fehler“:** ältere Fahrten (vor 1.33.0) und Fahrten, bei denen das Auslesen scheiterte, werden nicht als fehlerfrei gezeigt — das wäre eine Entwarnung, die das Fahrzeug nie gegeben hat. Ältere Fahrten werden **nicht nachträglich zugeordnet**: der Zeitstempel in der Fehlerhistorie wandert nur vorwärts, eine Zuordnung über Zeitfenster markierte Fahrten dazwischen fälschlich.
- **Datenbank v5:** neue Spalte `sessions.dtcCodes` (Text; `NULL` = nicht erfasst, leerer Text = keine Codes), von Hand geschriebene Migration `4 → 5`, gegen das exportierte Schema geprüft, bestehende Fahrten bleiben erhalten. Format der Spalte: `P0301,P0420?` (ein Fragezeichen markiert einen ausstehenden Code). Kein Rückweg: ein APK bis 1.32.9 kann eine v5-Datenbank nicht öffnen (wie bei v3 und v4).

### Menüpunkt „Fahrten“

- **Ein Punkt statt zwei:** „Fahrten“ (englisch „Drives“) ersetzt „DTCs“ und „Verlauf“. Darin ein **dreiteiliger Umschalter „Fahrten | Aktuell | Historie“** (Segmente mindestens 56 dp hoch); „Aktuell“ und „Historie“ sind die unveränderten Ansichten der Fehlercode-Seite, „Fahrten“ der Fahrtenverlauf. Der Freeze Frame bleibt Unterseite und gehört zu diesem Reiter. Der gewählte Bereich überlebt eine Drehung und die Rückkehr aus dem Freeze Frame; Start ist „Fahrten“.
- **Ein Wechsel zwischen „Aktuell“ und „Historie“ liest das Fahrzeug nicht neu** (die Fehlercode-Seite wird nicht neu aufgebaut).
- **Löschen und Rückgängig** verhalten sich wie beim Reiterwechsel von bisher: eine offene Löschung läuft bis zum Ende ihres 10-s-Fensters weiter, auch wenn der Bereich gewechselt wird.
- Mit vier statt fünf Spalten hat jedes Label mehr Breite (die 10 sp bleiben). Der Preis: die Fahrtenliste verliert gegenüber dem alten „Verlauf“ die Höhe der Umschalter-Zeile.

### Behoben

- **Ein Wischen auf einer nicht löschbaren Zeile ist kein Tipp mehr.** Compose kennt für Klicks keine Toleranz: eine Wischbewegung, die niemand aufnimmt und in der Zeile endet, zählt als Tipp. Auf der laufenden Aufzeichnung (nicht löschbar) öffnete ein misslungenes Wischen deshalb die Details. `SwipeToDeleteRow` nimmt die Wischbewegung jetzt immer auf (die Zeile bewegt sich nicht und löscht nichts, ein echter Tipp klickt weiter).

### Meine Auslegung des Auftrags

- **Ein Release statt zwei:** Menü und Fehlercodes je Fahrt erscheinen zusammen als 1.33.0. Der Umfang ist A (Fehlercodes je Fahrt) und B (ein Menüpunkt); die Messwert-Diagramme je Fahrt (C) sind auf Wunsch des Nutzers **nicht** gebaut.
- Englisches Label „Drives“ (die englischen Texte der App sagen „drive“, nicht „trip“); die Details als Dialog statt als eigene Seite; ein einziger dreiteiliger Umschalter statt zweier verschachtelter (im Querformat ist die Höhe knapp).

### Grenzen

- **Am Fahrzeug nicht geprüft:** der ECU-Simulator meldet nie Fehlercodes. Zeichen, Farben und Dialog sind mit eingetragenen Fahrten geprüft (Geräte-Tests, Bildschirmfotos), nicht mit einer Fahrt, deren Fahrzeug einen echten Code meldete.
- **Ein Code, der erst mitten in der Fahrt auftritt, wird nicht erfasst:** ihn zu erkennen hieße, Modus 03 laufend abzufragen (längere Zykluszeit). Erfasst ist der Stand bei Fahrtbeginn.
- **Der Dialog ist nur im Querformat am Gerät gesehen** (Pixel 8 Pro); das Hochformat ist gerechnet (Mindestbreite 400 dp, in schmalen Fenstern der verfügbare Platz abzüglich 96 dp: `detailContentMinWidth`, JVM-getestet), nicht gesehen. Ein Geräte-Test misst die Dialogbreite in jeder Ausrichtung, lief aber nur im Querformat. Ebenso das Menü mit den vier Spalten nur im Querformat.
- **Lint:** die Breite des Dialogs las zuerst `Configuration.screenWidthDp` (neue Warnung `ConfigurationScreenWidthHeight`); jetzt `LocalWindowInfo.containerSize` im Aufrufer. Ergebnis: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert) — wie bei 1.32.9.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1667 JVM-Tests (davon 64 Doku-Tests) und 413 Instrumentation-Tests, alle grün. Gegenüber 1.32.9 netto 40 JVM-Tests mehr (Breite des Dialogs, Codec der Fehlercodes, Zeichen-Entscheidung, Aufzeichnung durch Repository, Recorder und Pipeline in allen drei Zuständen, Menü und Reiter-Zuordnung, Bereiche des Umschalters) und netto 24 Geräte-Tests mehr (Dialogbreite in der Ausrichtung des Geräts, Fahrt ohne FIN im Dialog, Migration 4 → 5 mit alten Zeilen und allen drei Zuständen über das DAO, Fahrtenliste mit Zeichen/Details/Zuständen/Zielgröße/Wiederherstellung, Wischen ist nie ein Tipp, vier Menüpunkte, Umschalter samt genau einem Auslesen über mehrere Wechsel). Probe der Migration: ein falscher Spaltenname lässt alle 4→5-Tests scheitern (Room prüft das Schema); das Wischen war vor der Korrektur rot („a swipe is not a tap“). Die Zahlen stammen aus vollen Läufen (JVM frisch nach `cleanTestDebugUnitTest`, Geräte-Suite 413 von 413).
- Vorschauen: 79 (vorher 74): neu die Fahrtenzeile mit Fehlern, der Detail-Dialog und der Umschalter, je in beiden Flächen; entfallen ist die Vorschau des alten Umschalters der Fehlercode-Seite. Alle 79 werden auf dem Gerät gerendert (`PREVIEW_COUNT`).

## Version 1.32.9 (versionCode 119)

Der Öl-Timer steht jetzt im Ölstreifen selbst: der gelbe Balken färbt sich während der Timerphase von links nach rechts grün. Der Text „Öl: m:ss“ in der Statuszeile entfällt.

### Anzeige

- **Timerphase als Farbwechsel des Streifens.** Solange der Grün-Timer wirklich läuft, färbt sich der gelbe Ölstreifen anteilig von links nach rechts grün: grüner Anteil = `1 − Restzeit / 10 Minuten` (bei der Hälfte der Zeit ist die linke Hälfte grün). Mit der Restzeit 0 ist der Streifen ganz grün, genau dann wechselt auch die Farbe auf Grün. **Nur wenn der Timer wirklich läuft:** nicht verbunden, nicht gelb (Rot, Grün und Grau zeigen ihre eigene Farbe) oder Timer nicht gestartet bzw. verfallen (ein Balken zwischen 75 und 80 °C, der noch nie über 80 °C war, bleibt ganz gelb) → kein Grün. Ein Reset (≤ 75 °C, Einbruch von 120 s, Lücke über 60 s) nimmt den grünen Anteil mit zurück; ein kürzerer Einbruch und die Haltezone 79–80 °C lassen ihn weiterlaufen. Nicht animiert: der Anteil springt etwa jede Sekunde, im Querformat um rund 1,5 dp, im Hochformat um rund 0,5 dp.
- **TalkBack:** solange der Anteil über 0 liegt, nennt die Beschreibung des Streifens die Restzeit („Wahrscheinliche Öltemperatur: wird warm, noch 6:12, bis der Balken grün wird“); sonst die Beschreibung der Farbe.
- **Kein Öl-Timer mehr in der Statuszeile.** Die Zeile zeigt wieder nur Datum/Uhrzeit links und die Außentemperatur rechts (Stand vor 1.31.0). Folgen: die Restzeit ist nur noch im **Dashboard** zu sehen, nicht mehr auf den anderen Seiten während der Fahrt; und die kompakte Kopfzeile im Hochformat (nur Uhrzeit statt Datum), die nur wegen des Timers in der Mitte nötig war, entfällt — im Hochformat steht wieder das volle Datum.
  Entfernt: `OilWarmupState`, `DriveStateViewModel.oilGreenInMillis`, `AmbientHeaderLayout.kt` (`ambientOilText`, `ambientUsesCompactHeader`), `formatDashboardTime`, die Strings `ambient_oil_label` und `ambient_oil_desc` und die Tests des Texts. Erhalten bleiben `oilBarGreenInMillis`, `OilBarTracker.greenInMillis()` und `formatOilTimer`, die jetzt den Streifen speisen. Das Entfernen ist ein eigener Commit (`a9071c9`) und lässt sich einzeln zurücknehmen; der Timer-Text kam mit `9ed34b9`.
- **Meine Auslegung des Wunsches:** „NUR wenn der Timer wirklich läuft“ = verbunden, gelb und Restzeit unter der vollen Dauer; „Timeranzeige in der Statuszeile könnte entfallen“ = entfernen und die Zeile auf den alten Stand zurücksetzen, nicht nur anbieten.

### Grenzen

- **Der Streifen mit laufendem Timer ist nur in gerenderten Vorschauen gesehen** (die Geräte-Tests lesen den Übergang als Bildpunkte), nicht im echten Dashboard — der Timer braucht zehn echte Minuten oberhalb von 80 °C.
- **Hochformat nicht angesehen:** weder der Streifen noch die Statuszeile mit dem wieder vollen Datum. Passt das Datum dort nicht neben die Temperatur, ist das der Zustand von 1.17.x bis 1.30.0.
- Ablesbarkeit des Fortschritts am Motorrad während der Fahrt ungeprüft; nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1627 JVM-Tests und 389 Instrumentation-Tests. Neu: 10 JVM-Tests (`oilBarGreenShare`, Restzeit im UI-State: Start, Reset, GPS-Zwischenupdate, Verbindungsverlust) und 7 Geräte-Tests in `RpmBarTest` (Übergang bei der Hälfte, wächst von links nach rechts, kein Grün ohne laufenden Timer, Rot/Grün/Grau unverändert, Beschreibung) — vor der Umsetzung rot, der Streifen blieb ganz gelb. Entfallen: die Tests des Statuszeilen-Texts. Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).
- **Lint-Falle:** der `modifier` muss der erste optionale Parameter bleiben (`ModifierParameter`); `greenInMillis` steht deshalb nach `modifier`.

## Version 1.32.8 (versionCode 118)

Die Farbe der Tankanzeige hängt an der Zahl leuchtender Segmente und wechselt genau dann, wenn ein Segment erlischt.

### Anzeige

- **Farbe an die Segmentzahl gekoppelt:** 5–10 leuchtende Segmente grün, 3–4 gelb, 2 rot, 1 rot blinkend. Die Farbe gilt für die ganze Anzeige (nicht je Segmentposition): das erlöschende Segment wird grau, die übrigen nehmen sofort die Farbe der neuen Stufe an. Vorher galten Prozentschwellen (≥ 40 % grün, ≥ 20 % gelb, ≥ 5 % rot, darunter blinkend), die Farbe wechselte also mitten in einem Segment.
- **Folgen für die Grenzen:** in Prozent des Rests grün über 40 %, gelb über 20 % bis 40 %, rot über 10 % bis 20 %, blinkend bei **höchstens 10 %** (vorher unter 5 %). Genau 40 % sind jetzt gelb (vorher grün), genau 20 % rot (vorher gelb), genau 10 % blinkend. Bei 300 km Reichweite blinkt das letzte Segment also ab 30 km Rest statt ab 15 km.
- **Meine Auslegung der Vorgabe** („1 Segment rot blinkt, 2 Segmente rot, 4 Segmente gelb, der Rest grün“): die Liste als Obergrenzen — 3 und 4 Segmente gelb, die 3 wurde nicht genannt — und die Farbe für die ganze Anzeige. Die Gegenlesart (feste Farbe je Segmentposition: Segment 1–2 rot, 3–4 gelb, 5–10 grün) wurde verworfen, weil bei 4 verbleibenden Segmenten dann 2 rot und 2 gelb wären, nicht „4 Segmente gelb“.

### Grenzen

- **Hochformat nicht angesehen;** am Gerät nur das Standard-Dunkelschema und der Zustand ohne Verbindung gesehen. Die vier Stufen (5 grün, 4 gelb, 2 rot, 1 rot blinkend) sind am Bildschirmfoto im Querformat gemessen (`#22C55E`, `#EAB308`, `#EF4444`); das einzelne Segment wurde in der „an“-Phase des Blinkens erfasst, der Blinktakt selbst ist per Geräte-Test belegt.
- Ob sich die gröbere Farbstufung am Motorrad während der Fahrt gut ablesen lässt, und die Genauigkeit der GPS-Strecke gegen den Tageskilometerzähler sind ungeprüft.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1632 JVM-Tests (+2) und 392 Instrumentation-Tests (+1). `FuelGaugeTest` prüft jede Grenze (`fuelLevelForSegments`, Stufe je Segmentzahl, Farbe ändert sich nur dort, wo ein Segment erlischt), `FuelGaugeRowDeviceTest` liest den Farbwechsel genau beim Erlöschen aus dem gerenderten Bild (vorher rot: bei genau 40 % noch grün, bei 10 % kein Blinken). Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).
- Mutationen erkannt: grün ab 4 statt 5 Segmenten, gelb ab 2 statt 3, rot ab 1 statt 2.
- **Test-Falle:** bei angehaltener Uhr (`mainClock.autoAdvance = false`) braucht ein neuer Zustand einen Frame (`advanceTimeByFrame()`), sonst misst der Test den alten.

## Version 1.32.7 (versionCode 117)

Die Tankanzeige besteht aus zehn Segmenten und sinkt segmentweise statt stufenlos.

### Anzeige

- **Zehn Segmente.** Jedes Segment steht für ein Zehntel der Reichweite bei vollem Tank. Die Zahl leuchtender Segmente ist `ceil(Anteil × 10)` — wie beim Drehzahlbalken (`ceil(rpm / 200)`): ein Segment bleibt an, solange noch etwas von seinem Zehntel übrig ist. Das erste geht erst aus, wenn ein Zehntel der Reichweite gefahren ist (90 % = 9 Segmente, 90,1 % noch 10), das letzte erst bei leerem Tank. Aufgerundet, damit die rot blinkende Stufe unter 5 % immer ein Segment zum Blinken hat.
- **Lücke wie beim Drehzahlbalken.** Der Abstand zwischen den Segmenten ist 1,5 dp, dieselbe Konstante (`SEGMENT_GAP`) und dieselbe Breitenformel (`segmentWidthPx`) wie bei den 50 Drehzahl-Segmenten, neue Datei `ui/components/SegmentedBar.kt`. Gemessen am Bildschirmfoto (Pixel 8 Pro, Querformat, 2,25 px/dp): Tank-Lücke 3,37 px, Drehzahl-Lücke 3,38 px, beides 1,50 dp.
- **Farbe und Blinken unverändert:** alle leuchtenden Segmente haben eine gemeinsame Ampelfarbe aus dem echten Anteil (≥ 40 % grün, ≥ 20 % gelb, ≥ 5 % rot, darunter rot blinkend). Bei 39 % stehen also 4 gelbe Segmente, bei 41 % 5 grüne. Jedes Segment ist ein einziges deckendes Rechteck, damit die Kanten saubere Mischungen sind (zwei übereinanderliegende Rechtecke ließen an der Kante einen grauen Saum); die abgeblendete Blinkphase wird vorab über das unbeleuchtete Segment gemischt.

### Entscheidungen

- **Aufrunden statt abrunden und eine Farbe für alle leuchtenden Segmente** habe ich entschieden (Nutzer ließ beides offen): abgerundet wäre die blinkende Stufe unter 10 % leer; eine Farbe je Segmentposition (Segment 1–2 immer rot usw.) hätte die dokumentierten Stufen „≥ 40 % grün“ verändert.

### Grenzen

- **Hochformat nicht angesehen** (die Segmente sind dort rechnerisch ≈ 39 dp breit); am Gerät nur das Standard-Dunkelschema und der Zustand ohne Verbindung gesehen (6 grüne Segmente bei 59 %, 3 gelbe bei 27 %).
- Ablesbarkeit der Segmentstufen am Motorrad während der Fahrt ungeprüft; die Genauigkeit der GPS-Strecke der Tankanzeige gegen den Tageskilometerzähler ebenfalls.
- Bei exakt leerem Tank leuchtet kein Segment, es gibt also nichts zum Blinken — wie vorher beim leeren Balken.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1630 JVM-Tests (+15: `FuelGaugeTest`, `SegmentedBarTest`, `FuelGaugePlacementSourceTest`) und 391 Instrumentation-Tests (+4: `FuelGaugeRowDeviceTest` liest Segmente, Lücken und Kantenpunkte als Bildpunkte). Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).
- **Float-Rauschen an den Segmentgrenzen:** bei Reichweite 51 km und 40,8 km gefahren (genau 2 Zehntel Rest) ergibt `Anteil × 10` in Float `2,0000002`, ohne Toleranz leuchtete ein Segment zu viel. `fuelLitSegments` enthält deshalb eine Toleranz von 1e-4 Segmenten; der Test läuft über alle Reichweiten von 50 bis 1000 km und ist ohne die Toleranz rot.
- Mutationen erkannt: abrunden statt aufrunden, Toleranz 0, 9 statt 10 Segmente, doppelte Lücke, ein Segment zu viel, zwei übereinanderliegende Rechtecke je Segment.

## Version 1.32.6 (versionCode 116)

Etwas mehr Luft zwischen den Drehzahl-Segmenten und dem Ölstreifen.

### Anzeige

- **Abstand Segmente → Ölstreifen: 6 dp statt 4 dp.** Ölkanne und Ölstreifen stehen jetzt **unten bündig** in ihrer 20-dp-Zeile (vorher zentriert). Die sichtbare Lücke ist damit 2 dp Abstand plus 4 dp Luft über dem Streifen = 6 dp. Die Segmente bleiben 40 dp hoch, die Zeilenhöhe 78 dp und die Ölzeile 20 dp; der Streifen steht dafür 2 dp tiefer (8 statt 10 dp über dem Unterrand der Drehzahlzeile). Gemessen am Bildschirmfoto im Querformat (Pixel 8 Pro, 2,25 px/dp): Lücke 10 px (4,4 dp) → 14 px (6,2 dp), Segmente 40,0 dp, Streifen 16,0 dp.
  Auslegung des Wunsches („etwa 2px mehr“): 2 **dp** mehr. 2 px als Absolutwert wären kleiner als die bisherigen 4 dp.

### Geprüft (Nachtrag zu 1.32.5)

- **Display-Ecken im Querformat:** gemessen (Debug-App, Bildschirmfoto 2244 × 1008 px, Rundung 68 px): in den vier Eckquadraten von 68 × 68 px liegt kein einziger Bildpunkt, der sich vom Hintergrund abhebt. Die oberste Tinte in den linken 68 Spalten (die bündigen Segmente) liegt bei y = 81 px, also 13 px unter dem Ende der Rundung. Damit ist die Grenze „im Querformat nicht gemessen“ aus 1.32.5 erledigt; der Eintrag dort bleibt als Geschichte unverändert.

### Grenzen

- Hochformat: die neue Lücke ist dort **nicht angesehen** (gleiche Geometrie, nur im Querformat gemessen).
- Weiterhin ungeprüft: Ablesbarkeit der 40-dp-Drehzahl-Segmente am Motorrad während einer Fahrt; die Genauigkeit der GPS-Strecke der Tankanzeige gegen den Tageskilometerzähler.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1615 JVM-Tests und 387 Instrumentation-Tests (Anzahl unverändert; `RpmBarTest.oilRow_adds_up_toTheColumn_segments_gap_row_is_62dp` erwartet jetzt 6 dp Lücke und den bündigen Abschluss, vorher rot: 10 statt 13,5 px), 31 Python-Tests. Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).

## Version 1.32.5 (versionCode 115)

Der Tankbalken endet 12 dp vor dem rechten Rand; dazu die offenen Prüfungen aus 1.32.3 und 1.32.4 (Hochformat, Paging-Prüfsummen).

### Anzeige

- **Tankzeile: rechter Rand 12 dp.** Der Balken endet jetzt 12 dp vor dem Bildschirmrand (vorher 16 dp) — so weit wie das Tankstellen-Symbol links sichtbar vom Rand steht (8 dp Zeilenrand + 4 dp Eigenrand des Symbols). Der Balken wird dadurch 4 dp länger. Neue Konstante `FUEL_ROW_END_PADDING` statt der festen 16 dp im Code.

### Geprüft (Nachträge zu 1.32.3 und 1.32.4)

- **Hochformat:** `scripts/smoke.py` lief am Pixel 8 Pro im Hochformat **ALL PASS** (Release 1.32.4; bisher nur im Querformat und über die Python-Tests). Die Ränder der Debug-App sind am Bildschirmfoto gemessen: Segmente 0 dp, Kachel 0 dp, Ölkanne 12,0 dp, Tankstellen-Symbol 12,0 dp, Tankbalken endet 12,0 dp vor dem rechten Rand. Die komplette Geräte-Suite (387 Tests) lief im Hochformat grün, darunter der Pixel-Test der Ränder.
- **Display-Ecken:** die Rundung beträgt laut `dumpsys window` 68 px (≈ 30 dp). Im Hochformat liegt kein Inhalt im Eckbereich (Segmente ab y ≈ 131 px, Tankzeile endet bei 2044 px, die untere Rundung beginnt bei 2176 px).
- **Paging-Prüfsummen (3.5.3 aus 1.32.4):** mit `--refresh-dependencies` frisch aufgelöst (Download vom Nutzer freigegeben): der volle Schreibbefehl lief durch und ließ `gradle/verification-metadata.xml` unverändert (1005 Komponenten), ein normaler Build mit `--refresh-dependencies` lief gegen die vorhandenen Hashes durch. Die ohne frisches Auflösen geschriebenen Einträge waren vollständig und richtig.

### Grenzen

- Die abgerundeten Ecken sind im **Querformat** nicht gemessen (das Pixel stand aufrecht); die Segmente laufen dort bis an die Kante.
- Weiterhin ungeprüft: Ablesbarkeit der um 8 dp niedrigeren Drehzahl-Segmente (1.32.2) am Motorrad während einer Fahrt; die Genauigkeit der GPS-Strecke der Tankanzeige gegen den Tageskilometerzähler.
- Nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht am Fahrzeug.

### Tests

- 1615 JVM-Tests und 387 Instrumentation-Tests (unverändert; ein Test heißt jetzt `theBarEndsAt12DpFromTheRightEdge_andTheLeftMarginIsOnly8Dp` und erwartet 12 statt 16 dp, vorher rot: 36 statt 27 px), 31 Python-Tests. Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert).

## Version 1.32.4 (versionCode 114)

Paging-Update und ein orientierungsfester Smoke-Test; an der Anzeige ändert sich nichts.

### Bibliothek

- **Paging 3.5.2 → 3.5.3** (`paging-runtime-ktx`, `paging-compose` und deren Basis). 3.5.3 vom 12.10.2026 ist die aktuelle stabile Version (Quelle: developer.android.com/jetpack/androidx/releases/paging, Abfrage 15.10.2026). Die Änderungen sind reine Fehlerkorrekturen — kein `IllegalArgumentException` in `ItemSnapshotListFlow` bei `RemoteMediator`, `maxSize` lässt nicht unter zwei Seiten fallen, `Pager.append()` vor dem ersten Refresh wirft nicht mehr.
  **Keine davon betrifft die App:** die Verlaufsliste nutzt `Pager(PagingConfig(pageSize = 20, …))` ohne `maxSize`, `RemoteMediator`, `ItemSnapshotList` und `Pager.append()`. Es ist Pflege ohne funktionalen Gewinn; Lint meldet dafür zwei Warnungen weniger.
- **Prüfsummen:** sieben neue Komponenten in `gradle/verification-metadata.xml` (19 Dateien, 945 KiB aus Google Maven), geschrieben **ohne** `--refresh-dependencies` — die 3.5.3-POMs haben keine Eltern-POM, gegenüber 3.5.2 ändern sich nur die internen Paging-Verweise (externe Abhängigkeiten gleich, verglichen). Mit einem frischen Auflösen aller Abhängigkeiten **nicht** nachgeprüft.

### Werkzeuge

- **`scripts/smoke.py` läuft im Hoch- wie im Querformat.** Bisher scheiterten im Querformat die drei App-Info-Zeilen: die Wischpunkte kamen aus `wm size`, das **immer die Hochformat-Größe** meldet; sie lagen auf einem quer stehenden Gerät außerhalb des Bildschirms, die Liste scrollte nie. Jetzt kommt die Größe des aktuellen Bildschirms aus dem uiautomator-Baum, und die Suche bricht ab, sobald sich nach einem Wischen nichts mehr bewegt (statt 40 Schritte à rund 4 s).

### Grenzen

- Paging nur auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen.
- Der echte Smoke-Lauf mit dem neuen Skript ging im **Querformat**; im Hochformat prüfen es nur die Python-Tests (beide Ausrichtungen), nicht ein Lauf am Gerät.

### Tests

- 1615 JVM-Tests und 387 Instrumentation-Tests (unverändert, darunter 21 Verlauf-Tests), dazu 31 Python-Tests des Smoke-Skripts (+13, vom JVM-Test `SmokeScriptTest` ausgeführt). Lint: 0 Fehler, 1 Warnung (Gradle 9.8.1, bewusst ignoriert). Auf dem Pixel 8 Pro geprüft, nicht am Fahrzeug.

## Version 1.32.3 (versionCode 113)

Der Drehzahlbalken steht bündig am linken Rand, Ölkanne und Tankstellen-Symbol sitzen näher am Rand.

### Anzeige

- **Drehzahl-Segmente bündig links:** Die Segmente beginnen jetzt am Bildschirmrand (0 dp) wie die Kacheln — vorher 8 dp Rand, seit der ersten Version des Balkens. Rechts, oben und unten bleiben 8 dp (rechts stehen Gang-Box und Bluetooth-Symbol).
- **Ölkanne und Tankstellen-Symbol 12 dp vom linken Rand:** Beide stehen an derselben **sichtbaren** Kante, vorher 20 dp. Die Tankzeile hat dafür links 8 dp Rand statt 16 (das Material-Symbol bringt 4 dp Eigenrand mit); rechts endet der Balken weiter 16 dp vor dem Rand. Der Rand der Ölkanne wird aus dem der Tankzeile abgeleitet (plus 3 dp, weil die selbstgezeichnete Kanne nur 1 dp Eigenrand hat) — beide verschieben sich künftig gemeinsam.
- Das Tankstellen-Symbol selbst, die Höhe der Tankzeile (40 dp) und die Höhe der Drehzahlzeile (78 dp) sind unverändert.

### Grenzen

- Gemessen am Pixel 8 Pro im Querformat (Bildschirmfoto: Segmente 0 dp, Kachel 0 dp, Kanne 12,0 dp, Tankstellen-Symbol 12,0 dp); das **Hochformat** wurde nicht angesehen, ebenso nicht die abgerundeten Display-Ecken (die Segmente laufen jetzt bis an die Kante, die Zeile liegt unter der Statusleiste).
- Die Tankzeile ist links jetzt enger (12 dp sichtbar) als rechts (16 dp).
- Weiterhin ungeprüft: Ablesbarkeit der um 8 dp niedrigeren Drehzahl-Segmente (1.32.2) am Motorrad während einer Fahrt.

### Tests

- 1615 JVM-Tests (unverändert), 387 Instrumentation-Tests (+6): neu `DashboardLeftEdgeAlignmentDeviceTest` (misst die sichtbaren Kanten von Ölkanne und Tankstellen-Symbol als Bildpunkte gegen die echte Tankzeile — der erste Bildpunkt-Test im Projekt, mit Begründung), +3 in `RpmBarTest` (Segmente bündig, Kanne 11 dp, rechter Rand 8 dp), +1 in `FuelGaugeRowDeviceTest` (Rand links 8 dp, rechts 16 dp). Mutationen erkannt (Kanne ohne die 3 dp Ausgleich: 3 dp neben dem Symbol; naiv 16 dp). Lint: 0 Fehler, 3 Warnungen. Auf dem Pixel 8 Pro geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.32.2 (versionCode 112)

Der Öl-Streifen unter den Drehzahl-Segmenten ist so hoch wie der Tankbalken und hat eine Ölkanne davor.

### Anzeige

- **Ölstreifen 16 dp hoch:** wie der Balken der Tankanzeige (vorher 12 dp). Farblogik, Timer und Aufzeichnung des Ölbalkens sind unverändert.
- **Ölkanne davor:** links vor dem Streifen steht eine Ölkanne, 16 dp hoch, in `onSurfaceVariant` — wie die Zapfsäule in der Tankzeile; sie macht klar, was der Streifen ist. Die Kanne ist **selbst gezeichnet** (`ic_oil_can`), weil die Material-Icons nur ein Ölfass und einen Tropfen haben. Nur der Streifen trägt die Farbe, die Kanne bleibt neutral.
- **Drehzahl-Segmente niedriger:** Die Segmentspalte ist jetzt 40 dp Segmente, 2 dp Lücke und 20 dp Öl-Zeile (Kanne, 8 dp Abstand, Streifen) statt 48 / 2 / 12. Die Zeilenhöhe von 78 dp und die Gang-Box bleiben unverändert; die Segmente behalten die volle Breite. Der Streifen endet an der rechten Kante der Segmente und beginnt rechts von der Kanne (rund 32 dp eingerückt).

### Grenzen

- Ob die um 8 dp niedrigeren Drehzahl-Segmente am Motorrad während einer Fahrt noch gut ablesbar sind, ist **nicht geprüft**.
- Die Kanne ist eine eigene Zeichnung. Gesehen auf dem Pixel 8 Pro (Android 17) im Querformat in der echten App und in den Vorschau-Bildern; das Zusammenspiel mit der Tankzeile im Querformat wurde nicht angesehen (die Debug-App hatte keine Reichweite hinterlegt).

### Tests

- 1615 JVM-Tests (unverändert), 381 Instrumentation-Tests (+7 in `RpmBarTest`: Höhe von Zeile, Streifen und Segmenten, Summe der Höhen, Kanne links vom Streifen, rechte Kante des Streifens, Kanne in allen Öl-Zuständen); 76 Vorschauen (+1, die Kanne). 5 Mutationen am Gerät erkannt (Streifen 12 dp, Abstand 4 dp, Zeile 16 dp, Kanne ohne Kennung, Segmente fest 48 dp). Lint: 0 Fehler, 3 Warnungen. Auf dem Pixel 8 Pro geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.32.1 (versionCode 111)

Die Tankanzeige steht jetzt nur noch im Dashboard und hat weniger Abstand um den Balken.

### Anzeige

- **Nur im Dashboard:** Die Tankzeile steht ganz unten im Dashboard, direkt über dem Hauptmenü bzw. der Statuszeile — nicht mehr auf jeder Seite (1.32.0 zeigte sie in der Navigation auf allen Screens). Auf Verlauf, Fehlercodes und Einstellungen erscheint sie nicht. Ein Quelltext-Test (`FuelGaugePlacementSourceTest`) hält fest, dass nur `DashboardScreen` sie aufruft.
- **Weniger Abstand:** Die Zeile ist **40 dp** hoch statt 56 dp; der Balken (16 dp) hat damit 12 dp Luft oben und unten statt 20 dp. Das liegt unter der 56-dp-Regel für Touch-Ziele — eine bewusste, in CLAUDE.md dokumentierte Ausnahme (Ihr Wunsch); die Zeile bleibt über die ganze Breite berührbar, der lange Druck ist durch die Rückfrage abgesichert.
- **Kacheln:** Im **Hochformat** unverändert 170 dp. Im **Querformat schrumpft die Kachelreihe** auf dem Pixel 8 Pro von 200 auf etwa **180 dp** (gemessen, ≈ 406 statt 450 px): die 200 dp sind eine Obergrenze, die Reihe nimmt die verfügbare Höhe. Das haben Sie so akzeptiert; eine flachere Zeile oder eine andere Platzierung im Querformat wurden verworfen.

### Einstellung

- **Die Taste „Fertig“ der Tastatur speichert die Reichweite**, wenn die Eingabe gültig ist (leer löscht sie, eine ungültige Zahl speichert nichts). Im Querformat verdeckt die Tastatur die Schaltflächen des Dialogs; am Gerät gesehen.

### Korrektur zu 1.32.0

- Die Release-Notes von 1.32.0 nannten für den Platz im Querformat „≈ 390 von ≈ 510 dp“. Das war **falsch gerechnet** (falsche Bildschirmdichte): das Display ist im Querformat 448 dp hoch, nicht 510. Die Messung am Gerät steht oben.

### Grenzen

- Unverändert: ein Streckenzähler, keine Kraftstoffmessung; kein Erkennen des Tankens, kein Verbrauch; gezählt wird nur bei verbundener Sitzung und eingeschalteter „Geschwindigkeit per GPS“; die Genauigkeit der GPS-Strecke ist nicht gemessen; nicht während einer Fahrt geprüft.
- Das Querformat wurde diesmal am Gerät gesehen (Pixel 8 Pro: Zeile, Dialog, Höhe der Kachelreihe), das Hochformat ebenfalls.

### Tests

- 1615 JVM-Tests (+2), 374 Instrumentation-Tests (+1: Tankzeile im Dashboard statt in der Navigation, Fertig-Taste, Höhe und Abstand der Zeile, keine Tankzeile auf der Einstellungsseite). Lint: 0 Fehler, 3 Warnungen. Auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.32.0 (versionCode 110)

Neu: eine virtuelle Tankanzeige — ein Balken, der die seit dem Tanken gefahrene GPS-Strecke gegen die Reichweite bei vollem Tank zählt.

### Anzeige

- **Neu: Tankanzeige über dem Hauptmenü bzw. der Statuszeile**, in voller Breite und auf jedem Screen, links ein Tankstellen-Symbol. Der Balken füllt sich von links mit dem Anteil der Restreichweite: **ab 40 % grün, ab 20 % gelb, ab 5 % rot, darunter rot blinkend** (500 ms an, 500 ms aus). Die Grenzen sind Untergrenzen („39 %“ heißt unter 40). Die Zeile ist 56 dp hoch (Trefferfläche für Handschuhe); die Kacheln behalten ihre Höhe (170 dp Hochformat, 200 dp Querformat).
- **Zurücksetzen nach dem Tanken:** ein langer Druck auf Symbol oder Balken (der Standard-Long-Press des Systems, ca. 0,4 s) öffnet eine Rückfrage; bestätigt, springt die Anzeige auf die volle Reichweite. Ein einfacher Tipp tut nichts. Für TalkBack beschreibt die Zeile den Stand („Tankanzeige: noch etwa 220 km (69 %)“) und nennt den langen Druck „Tankanzeige zurücksetzen“.
- Die Farben sind die Ampel (`TrafficLightGreen`, `Warning`, `Critical`) mit der üblichen Bedeutung (voll = grün) — eine weitere dokumentierte Ausnahme neben Bluetooth-Punkt, Ölbalken und „N“.

### Einstellung

- **Neu: „Reichweite bei vollem Tank“** in der Gruppe „Fahrzeug“ — ganze Kilometer von **50 bis 1000**; ein leeres Feld löscht den Wert. **Ohne Reichweite gibt es die Tankanzeige nicht**, bestehende Installationen sehen keine Änderung. Eingabe und Anzeige in km, auch bei imperialen Einheiten.

### So wird gezählt

- Die Strecke ist das **Integral der GPS-Geschwindigkeit** über die Zeit (`DistanceIntegrator`). Gezählt wird nur, was belegt ist: eine Lücke zwischen zwei Messungen von mehr als 10 s, eine unbekannte oder unplausible Geschwindigkeit (null, NaN, negativ, über 250 km/h) zählt nichts; unter 2 km/h gilt als Stillstand (GPS-Rauschen). Ein Verbindungsverlust beendet das Intervall.
- Der Zähler gehört der ganzen App (`FuelRepository`, DataStore-Schlüssel `fuel_km_since_fill` und `fuel_range_full_km`, die Namen sind persistierter Zustand). Er wird gedrosselt gespeichert (ab 0,2 km Zuwachs, beim Zurücksetzen sofort, am Sitzungsende); ein Prozess-Kill verliert höchstens 0,2 km. Ein noch nicht gelesener Zähler wird nie überschrieben.

### Grenzen

- **Es ist ein Streckenzähler, keine Kraftstoffmessung.** Die App erkennt das Tanken nicht (Sie setzen per Zurücksetzen auf „voll“, Teilbefüllungen gibt es nicht) und kennt den Verbrauch nicht — Autobahn oder Stadt verschiebt die echte Restreichweite gegen die angezeigte.
- **Gezählt wird nur bei verbundener Sitzung und eingeschalteter „Geschwindigkeit per GPS“** (dieselbe Quelle wie die Ganganzeige). Ohne OBD-Verbindung, bei beendeter App oder abgeschalteter GPS-Einstellung steht der Zähler still.
- Die Genauigkeit der GPS-Strecke ist **nicht gemessen** (am besten bei der ersten Fahrt gegen den Tageskilometerzähler vergleichen). Der Platz im Querformat ist nur gerechnet (≈ 390 von ≈ 510 dp auf dem Pixel 8 Pro), nicht am Gerät gemessen; auf kleineren Telefonen schrumpft die Kachelreihe im Querformat wie bisher auf die verfügbare Höhe.
- Nur auf dem Pixel 8 Pro im Hochformat am Gerät gesehen (Zeile, Tipp ohne Wirkung, langer Druck öffnet die Rückfrage), nicht während einer Fahrt.

### Tests

- 1613 JVM-Tests (+78), 373 Instrumentation-Tests (+35: Tankzeile mit Farben aus dem gerenderten Bild, Blinken bei angehaltener Uhr, Long-Press und Trefferfläche, Zeile in der Navigation samt Rückfrage, Höhe von Hauptmenü und Statuszeile auch mit sichtbarer Tankzeile, Eingabedialog der Reichweite). 17 gezielte Mutationen (Stufengrenzen, Streckenrechnung, Speicherung, Dashboard-Anbindung, Eingabeprüfung) wurden von den Tests erkannt. Lint: 0 Fehler, 3 Warnungen.
- Auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.31.0 (versionCode 109)

Der laufende Timer des Ölbalkens steht jetzt in der Statuszeile während der Fahrt.

### Anzeige

- **Neu: „Öl: 6:12“ in der Mitte der Statuszeile** (englisch „Oil: 6:12“) — die Restzeit, bis der Ölbalken grün wird. Die Zeile erscheint wie bisher nur, wenn „Navigationsleiste beim Fahren ausblenden“ an ist und das Fahrzeug fährt.
- **Wann der Timer läuft:** Er beginnt beim ersten Kühlmittelwert **über 80 °C** (nicht bei 75 oder 76 °C; dort wird der Balken nur gelb) und zählt 10 Minuten herunter. Ein kurzer Einbruch hält ihn nicht an; er wird erst zurückgesetzt, wenn die Temperatur auf höchstens 75 °C fällt, ein Einbruch auf höchstens 78 °C 120 s dauert oder mehr als 60 s kein Messwert kam. „0:00“ steht genau dann da, wenn der Balken grün wird.
- **Solange der Timer nicht läuft, steht die Startzeit da:** „Öl: 10:00“ — vor dem ersten Wert über 80 °C und nach jedem Zurücksetzen.
- **Im Hochformat zeigt die Zeile nur die Uhrzeit statt des vollen Datums.** Datum, Timer und Temperatur passen in dieser Schriftgröße nicht nebeneinander (das volle Datum braucht rund 265–280 dp, ein Pixel 8 Pro hat im Hochformat etwa 380 dp). Der Timer steht exakt in der Mitte. Im Querformat bleibt das volle Datum.
- Der Wert kommt vom Dashboard über einen kleinen gemeinsamen Zustand (`OilWarmupState`) zur Navigation und läuft auch zwischen zwei Messwerten weiter. Die Aufzeichnung ist unverändert (die Balkenfarbe steht seit 1.30.0 als `OIL_BAR` im CSV).

### Grenzen

- Nur mit Tests und Vorschau-Bildern auf dem Pixel 8 Pro geprüft, nicht während einer Fahrt und nicht im Querformat am Gerät (das volle Datum dort ist per Test mit einer breiten Zeile belegt).
- Die Restzeit überlebt keinen Neustart der App bis zum ersten Messzyklus (der Timer selbst schon).
- Die Anzeige liest die Kühlmitteltemperatur, nicht eine gemessene Öltemperatur; das Öl ist wie beim Balken simuliert.

### Tests

- 1535 JVM-Tests (+31), 337 Instrumentation-Tests (+10: Statuszeile in festen Breiten, Timer in der Navigation). Neun gezielte Mutationen (z. B. Restzeit ohne Lückenlimit, aufwärts statt abwärts zählen, nie veröffentlicht, abgerundet statt aufgerundet, falscher Vergleich bei der Breite) werden von den neuen Tests erkannt. Lint: 0 Fehler, 3 Warnungen (neuere Gradle-Version 9.8.1, bewusst nicht genommen; `paging` 3.5.3 ist neu erschienen).
- Auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.30.0 (versionCode 108)

Die Farbe des Ölbalkens steht jetzt auch in der Fahrtaufzeichnung und im CSV-Export — neben dem Gang.

### Aufzeichnung

- **Neu: die angezeigte Farbe des Ölbalkens je Messzyklus.** Eine Zeile mit der PID `OIL_BAR` (Name `Oil bar`, Herkunft `DERIVED`): `0` = rot, `1` = gelb, `2` = grün, `-1` = grau (noch kein Kühlmittelwert eingetroffen). Grau steht bewusst als eigene Zeile, damit „Balken grau“ von „kein Zyklus“ zu unterscheiden ist.
- **Es ist die Anzeige, keine zweite Berechnung:** Grün-Hysterese, Entprellen von 120 s und das Halten der Farbe bei einem fehlenden Kühlmittelwert gelten wie am Balken. So bleibt eine Fahrt auswertbar, auch wenn sich die Schwellen der App später ändern, und auch nach einem Schnell-Reconnect, bei dem der Timer der vorigen Fahrt weiterlief.
- **CSV:** Die Spalten bleiben `timestamp,pid,value,name,source`. Auswertungen, die nach `010C`/`010D`/`0105` filtern, laufen unverändert weiter; die Gang-Zeilen `GEAR` bleiben wie in 1.29.0.
- **Keine Datenbank-Migration** (PID und Herkunft sind Text). `OIL_BAR` steht nicht in der PID-Liste der App: Es wird nie abgefragt und nie als Kachel angeboten.
- Intern: Gang- und Balkenzeile eines Zyklus gehen in einem Aufruf an die Aufzeichnung (ein Schreibvorgang statt zwei).

### Grenzen

- Frühere Fahrten haben keine Farbe. Der Timerstand (wie lange das Kühlmittel schon über 80 °C ist) wird nicht mitgeschrieben; er folgt aus der Kühlmittelreihe.
- Die Zeilen eines Zyklus stehen in der Datei nicht zwingend direkt hinter ihm — nach Zeitstempel sortieren. Ein Wert, der erst nach dem Ende der Sitzung ankommt, wird verworfen. Pro Zyklus kommt eine Zeile hinzu.
- Am Fahrzeug nicht erprobt: nur per Tests und Fakes geprüft. (Dass der Balken in der Praxis grün wird, auch bei kurzzeitig fallender Temperatur, hat der Nutzer nach zwei Testfahrten bestätigt — ohne Aufzeichnung.)

### Tests

- 1504 JVM-Tests (+15), 327 Instrumentation-Tests (+1: die Farbe im CSV-Export gegen eine echte Datenbank). Neun gezielte Mutationen (z. B. Balken immer „grau“, Aufzeichnung bei jedem Ereignis, Rot als Gelb, falsche Herkunft, nur der erste Wert geschrieben) werden von den neuen Tests erkannt. Lint: 0 Fehler, 3 Warnungen (neuere Gradle-Version 9.8.1, bewusst nicht genommen; `paging` 3.5.3 ist neu erschienen).
- Auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.29.0 (versionCode 107)

Der Gang, den die Gang-Box zeigt, steht jetzt auch in der Fahrtaufzeichnung und im CSV-Export.

### Aufzeichnung

- **Neu: der angezeigte Gang je Messzyklus.** Eine Zeile mit der PID `GEAR` (Name `Gear`, Herkunft `DERIVED` = von der App berechnet): `1`–`6` ist der Gang, `0` ist „N“, `-1` heißt „nicht bestimmbar“ („–“ in der Gang-Box). „–“ steht bewusst als eigene Zeile, damit „Gang unbekannt“ von „kein Zyklus“ zu unterscheiden ist.
- **Es ist die Anzeige, keine zweite Berechnung:** Hysterese, Halten des Gangs, „N“ und die GPS-Gegenprobe gelten wie in der Gang-Box. Aufgezeichnet wird je OBD-Zyklus, nicht bei jedem GPS-Update dazwischen; der Zeitstempel ist der des Zyklus.
- **CSV:** Die Spalten bleiben `timestamp,pid,value,name,source`. Neu in `source`: `DERIVED`. Ihre Auswertungsskripte, die nach `010C`/`010D`/`0105` filtern, laufen unverändert weiter.
- **Keine Datenbank-Migration** (PID und Herkunft sind Text). `GEAR` steht nicht in der PID-Liste der App: Es wird nie abgefragt und nie als Kachel angeboten.

### Grenzen

- Frühere Fahrten haben keinen Gang. Radumfang und Übersetzungen der Fahrtzeit werden nicht mitgespeichert; der Gang gilt für die Einstellungen von damals.
- Die Gang-Zeile eines Zyklus steht in der Datei nicht zwingend direkt hinter ihm (das Dashboard schreibt sie aus einer eigenen Coroutine) — nach Zeitstempel sortieren. Ein Gang, der erst nach dem Ende der Sitzung ankommt, wird verworfen.
- „N“ heißt „steht, Motor läuft“, auch bei gezogener Kupplung. Pro Zyklus kommt eine Zeile hinzu.
- Am Fahrzeug nicht erprobt: nur per Tests und Fakes geprüft.

### Tests

- 1489 JVM-Tests (+25), 326 Instrumentation-Tests (+1: der Gang im CSV-Export gegen eine echte Datenbank). Neun gezielte Mutationen (z. B. Aufzeichnung bei jedem Ereignis, „-1“ als „0“, falscher Zeitstempel) werden von den neuen Tests erkannt. Lint: 0 Fehler, 3 Warnungen (neuere Gradle-Version 9.8.1, bewusst nicht genommen; `paging` 3.5.3 ist neu erschienen und kommt mit der nächsten Bibliotheksrunde).
- Auf dem Pixel 8 Pro (Android 17) geprüft, nicht auf älteren Android-Versionen und nicht am Fahrzeug.

## Version 1.28.0 (versionCode 106)

Die Aufzeichnung ist einfacher: Gespeichert wird, was die App abfragt, und die Geschwindigkeit ist immer dabei. Zwei Einstellungen, die verwirrten und bei Fahrzeugen ohne Geschwindigkeit sogar schadeten, sind entfernt.

### Aufzeichnung

- **Gespeichert wird alles, was die App abfragt:** die Werte der Kacheln, immer Drehzahl und Kühlmittel und bei eingeschalteter dynamischer Drehzahl-Schwelle die Öltemperatur. Es gibt keinen weiteren Filter. Mehr Werte in einer Fahrt bekommt man, indem man sie als Kachel belegt.
- **Die Geschwindigkeit ist immer in der Fahrt.** Meldet das Steuergerät die Geschwindigkeit, wird sie jetzt auch ohne Kachel abgefragt. Meldet es sie nicht (bei Motorrädern oft: sie liegt im ABS-Steuergerät, nicht auf dem OBD2-Bus), kommt die GPS-Geschwindigkeit, solange „Geschwindigkeit per GPS“ an ist. Ohne Liste vom Steuergerät wird sie nicht von sich aus abgefragt, dann gilt wie bisher nur die Kachel.
- **Entfernt: „Nur vom Fahrzeug gemeldete Werte speichern“.** Der Schalter verwarf bei Fahrzeugen, die keine Geschwindigkeit melden, die GPS-Geschwindigkeit aus der Fahrt und war sonst fast wirkungslos, weil nicht gemeldete Werte gar nicht erst abgefragt werden.
- **Entfernt: die Liste „Aufzeichnung filtern“ (vorher „Aufgezeichnete PIDs“) samt Bildschirm.** Ein Haken bei einem Wert ohne Kachel bewirkte nie etwas, und alle 19 Zeilen standen angehakt da. Wer früher Werte abgewählt hatte, sieht sie jetzt wieder aufgezeichnet, sofern sie abgefragt werden. Die alten Einstellungswerte bleiben ungelesen im Gerät liegen.
- **Unverändert:** „Nur Fahrten mit DTCs speichern“ und die Auswahl der Kacheln. Sie bot schon nur Werte, die das Steuergerät als unterstützt meldet (die Geschwindigkeit bleibt bei eingeschaltetem GPS wählbar; ohne Verbindung oder ohne Liste stehen alle zur Wahl).

### Tests

- 1464 JVM-Tests (−26: die Tests der entfernten Einstellungen und des Bildschirms fielen weg; neu sind 5, darunter zwei, die ohne die Geschwindigkeits-Regel rot werden), 325 Instrumentation-Tests (−7 mit dem Bildschirm). Lint: 0 Fehler, 1 Warnung (neuere Gradle-Version 9.8.1, bewusst nicht genommen).
- Auf dem Pixel 8 Pro (Android 17) geprüft. **Grenzen:** Ein Geräte-Gesamtlauf hatte einen Fehlschlag (`PreviewsRenderDeviceTest`, „No compose hierarchies found“, ungewöhnlich langer Lauf); einzeln und in einem zweiten Gesamtlauf war er grün, die Ursache ist nicht geklärt. Die Einstellungsseite wurde nicht per Bildschirmfoto angesehen, und das Verhalten an einem echten Fahrzeug ist nicht getestet, nur per Fakes.

## Version 1.27.3 (versionCode 105)

Die Texte der Aufzeichnungs-Einstellungen sagen jetzt, was die Aufzeichnung tatsächlich tut. Am Verhalten ändert sich nichts.

### Einstellungen

- **„Aufgezeichnete PIDs“ heißt jetzt „Aufzeichnung filtern“.** Die Auswahl ist nur ein Filter über das, was die App ohnehin misst: die Werte der Kacheln, immer Drehzahl und Kühlmittel, bei eingeschalteter dynamischer Drehzahl-Schwelle auch die Öltemperatur. Ein Haken bei einem Wert ohne Kachel bewirkte nie etwas, der alte Name und die alte Unterzeile („Welche Messwerte in der Fahrt-Historie gespeichert werden“) ließen das aber so aussehen. Oben im Bildschirm steht jetzt ein Hinweis; wer mehr Werte in einer Fahrt braucht, belegt sie als Kachel.
- **„Nur ECU-bestätigte PIDs aufzeichnen“ heißt jetzt „Nur vom Fahrzeug gemeldete Werte speichern“.** Die Unterzeile nennt, was der Schalter tut: Werte, die das Steuergerät beim Verbinden nicht als unterstützt gemeldet hat, werden verworfen. Der Schalter wirkt nur, wenn diese Abfrage ein Ergebnis hatte.
- **Gut zu wissen:** Der Schalter verwirft auch die GPS-Geschwindigkeit, wenn das Steuergerät die Geschwindigkeit nicht meldet (sie trägt dieselbe PID-Kennung `010D`). Das war schon vorher so und ist nicht geändert worden; die Unterzeile sagt es jetzt. Bei einem Fahrzeug, dessen Geschwindigkeit nur per GPS kommt, sollte der Schalter aus bleiben.

### Tests

- 1490 JVM-Tests, 332 Instrumentation-Tests (+1: der Hinweis oben im Bildschirm). Lint: 0 Fehler, 1 Warnung (neuere Gradle-Version 9.8.1, bewusst nicht genommen).
- Auf dem Pixel 8 Pro (Android 17) geprüft. **Grenzen:** Der neue Hinweis ist per Test belegt (er wird angezeigt), das Aussehen nicht per Bildschirmfoto; ein Test für das Verwerfen der GPS-Geschwindigkeit durch den Schalter fehlt weiterhin.

## Version 1.27.2 (versionCode 104)

Die Öltemperatur-Leiste wird in der Aufwärmphase auch dann grün, wenn die Kühlmitteltemperatur zwischendurch kurz zurückfällt.

### Anzeige

- Vorher setzte jeder Rückfall auf 78 °C oder tiefer den Grün-Timer sofort zurück. In der Aufwärmphase hängt das Kühlmittel aber bei 78–80 °C (Thermostat) und bricht bei Last immer wieder auf 76–78 °C ein; in zwei aufgezeichneten Fahrten (Start bei 6 und 16 °C) erschien deshalb nie Grün.
- Jetzt setzt ein Rückfall den Timer erst zurück, wenn er **120 Sekunden ununterbrochen** anhält. Ein Wert bei 79–80 °C oder darüber beendet den Rückfall, die Zählung beginnt danach neu. Bei 75 °C oder tiefer (Rot) wird weiterhin sofort zurückgesetzt. Ein bereits grüner Balken bleibt bei kurzen Rückfällen grün und fällt erst nach 120 Sekunden unter 78 °C auf Gelb zurück.
- Unverändert: Grün gilt weiter erst nach 10 Minuten über 80 °C; Farben, Schwellen 75 und 80 °C und das Lücken-Limit von 60 Sekunden sind gleich geblieben.
- Die 120 Sekunden stammen aus den zwei Fahrten: die längsten Rückfälle unter 78 °C dauerten 74 und 84 Sekunden. Mit der echten Logik nachgespielt, erscheint Grün damit genau 10 Minuten nach dem ersten Wert über 80 °C; ein sofortiger Reset (auch bei 77 °C) und ein Entprellen von 60 Sekunden hätten in beiden Fahrten nie Grün gezeigt.
- Neuer gespeicherter Zustand `oilBarBelowResetSinceMillis` (Beginn des Rückfalls); ein Zustand aus einer älteren Version ohne ihn wird wie „kein Rückfall“ gelesen.

### Tests

- 1490 JVM-Tests (+12, darunter ein Regressionstest, der beide Fahrten durchspielt), 331 Instrumentation-Tests. Lint: 0 Fehler, 1 Warnung (neuere Gradle-Version 9.8.1, bewusst nicht genommen).
- Auf dem Pixel 8 Pro (Android 17) geprüft, Smoke-Test mit dem ECU-Simulator bestanden. **Grenzen:** nur zwei Fahrten bei kühler Witterung als Grundlage; Rückfälle nach dem Grünwerden sind in den Daten nicht enthalten; eine eigene Aufwärmphase am Motorrad ist nicht geprüft.

## Version 1.27.1 (versionCode 103)

Reine Aufräumarbeit im Build; an der App ändert sich nichts.

### Build

- Die Lizenztexte (`docs/licenses`) werden jetzt mit `assets.directories.add(…)` statt mit dem veralteten `assets.srcDir(…)` ins APK gepackt. Der Build meldet die Veraltet-Warnung nicht mehr. Die vier Lizenztexte stehen mit denselben Größen im APK wie vorher (aus dem APK-Inhalt verglichen); der Geräte-Test der Lizenzseite liest sie aus dem echten APK.
- Gradle 9.7/9.8 und AGP 9.5 bleiben zurückgestellt: Das jüngste stabile Kotlin ist weiter 2.4.21 (2.5.0 gibt es nur als Beta), dessen Tabelle Gradle bis 9.7.0 und AGP bis 9.3.1 nennt; AGP 9.5 gibt es nur als Alpha (`9.5.0-alpha09`). Abfrage am 2026-10-12.

### Tests

- 1475 JVM-Tests, 332 Instrumentation-Tests (1 Annahme-Test läuft nur vor Android 15). Lint: 0 Fehler, 1 Warnung (neuere Gradle-Version 9.8.1, bewusst nicht genommen).
- Auf dem Pixel 8 Pro (Android 17) geprüft. Weiter ungeprüft: Außentemperatur mit Ziel 37 auf einem Gerät mit Internet, der Verbindungsabriss am echten Adapter, Android ≤ 14.

## Version 1.27.0 (versionCode 102)

Die App zielt jetzt auf Android 17 (targetSdk 37). Dabei ist eine Lücke bei der Erkennung eines abgerissenen Bluetooth-Adapters geschlossen worden.

### Verbindung

- Ab Android 17 und targetSdk 37 meldet ein abgerissener Bluetooth-Socket das Ende der Verbindung mit „-1“ statt mit einer Fehlermeldung. Kam davor schon ein Teil der Antwort vom Adapter an, wurde diese halbe Antwort bisher als Ergebnis behandelt, und der Abriss fiel erst beim nächsten Befehl auf. Jetzt gilt: Endet der Datenstrom, bevor die Antwort mit dem Prompt `>` abgeschlossen ist, ist die Verbindung verloren — die Wiederverbindung greift sofort. Zwei neue Tests halten das fest.
- Am echten Adapter ist das nicht geprüft; der Test bildet das „-1“ nach.

### Zielplattform

- targetSdk 36 → **37**. Die Änderungen von Android 17 für Apps mit Ziel 37 sind gegen den Quelltext geprüft: außer dem Bluetooth-Verhalten betrifft keine die App (keine Hintergrund-Activity-Starts, kein LAN-Verkehr, kein Hintergrund-Audio, keine Widgets, kein Klartext-Verkehr, keine feste Bildschirmausrichtung im Manifest). Ein Test hält jetzt README und CLAUDE.md gleich der Einstellung im Build.
- Certificate Transparency ist ab Ziel 37 standardmäßig aktiv. Das Zertifikat des Wetterdienstes trägt eingebettete Nachweise mehrerer Logs. **Ein Abruf der Außentemperatur auf dem Gerät war nicht möglich** (das WLAN des Testgeräts hat keinen Internetzugang) und ist ungeprüft.

### Tests

- 1475 JVM-Tests (+3), 332 Instrumentation-Tests (1 Annahme-Test läuft nur vor Android 15). Lint: 0 Fehler, 1 Warnung (neuere Gradle-Version 9.8.1, bewusst nicht genommen); die Warnung zur Ziel-API ist weg.
- Auf dem Pixel 8 Pro (Android 17) geprüft; ältere Android-Versionen (≤ 14) und das Verhalten am Fahrzeug bleiben ungeprüft wie bisher.

## Version 1.26.0 (versionCode 101)

Das Toolchain-Release: neuer Build-Unterbau und der aktuelle Compose-Stand. An dem, was du in der App bedienst, ändert sich nichts.

### Toolchain

- Gradle 9.5.0 → **9.6.1**, Android Gradle Plugin 9.3.0 → **9.4.1**, compileSdk 36 → **37** (targetSdk bleibt 36: der Wechsel bringt Verhaltensänderungen und ist eine eigene Entscheidung).
- Compose-BOM 2026.05.00 → **2026.09.00** (Compose 1.12.1; Material3 bleibt bei 1.4.0), navigation-compose 2.9.8 → 2.10.2, lifecycle 2.10.0 → 2.11.0, core-ktx 1.18.0 → 1.19.1, hilt-navigation-compose 1.3.0 → 1.4.0.
- Gradle 9.6.1 und nicht neuer: AGP 9.4 verlangt mindestens 9.6.0, Kotlin 2.4.21 ist offiziell nur bis Gradle 9.7.0 freigegeben. AGP 9.4 liegt über der Liste von Kotlin 2.4.21 (bis AGP 9.3.1); der Build läuft ohne Warnung und alle Tests sind grün.
- Die Prüfsumme der Gradle-Distribution stammt aus zwei offiziellen Quellen, die übereinstimmen; die Prüfsummen der Abhängigkeiten (`gradle/verification-metadata.xml`, 998 Komponenten) sind mit `--refresh-dependencies` neu geschrieben.

### Tests

- 1472 JVM-Tests, 332 Instrumentation-Tests (1 Annahme-Test läuft nur vor Android 15 und wird auf dem Pixel nicht ausgeführt). Lint: 0 Fehler, 2 Warnungen (Ziel-API 36 statt 37, neuere Gradle-Version 9.8.1 bewusst nicht genommen).
- Alle 63 Vorschauen rendern auf dem Gerät; die geprüften Bilder (Kacheln, Drehzahlbalken, Einstellungszeilen, Auswahlsegmente) sehen unverändert aus, eines ist Byte für Byte gleich dem des Vorgängers.
- Neu mit AGP 9.4: das Testprotokoll führt den Annahme-Test als „failure“ statt „skipped“ (Gradle wertet ihn weiter als bestanden).
- Auf dem Pixel 8 Pro (Android 17) geprüft; ältere Android-Versionen (≤ 14) und das Verhalten am Fahrzeug bleiben ungeprüft wie bisher.

### Bewusst nicht Teil dieses Releases

- targetSdk 37, Gradle 9.7/9.8 und AGP 9.5: warten auf eine Kotlin-Version, die sie freigibt bzw. auf eine eigene Entscheidung.

## Version 1.25.3 (versionCode 100)

Sieben weitere Bibliotheken und Kotlin sind aktualisiert; an der App selbst ändert sich nichts, was du bedienst.

### Bibliotheken

- Aktualisiert: Kotlin 2.4.10 → 2.4.21, kotlinx-coroutines 1.9.0 → 1.11.0, kotlinx-serialization 1.8.1 → 1.11.0, Sentry 8.29.0 → 8.60.0 (ohne eingebauten DSN weiter nicht aktiv), Testbibliotheken MockK 1.13.12 → 1.14.11 und androidx.test runner 1.7.0 / ext-junit 1.3.0 / rules 1.7.0. Die Prüfsummen (`gradle/verification-metadata.xml`, 855 Komponenten) sind mit `--refresh-dependencies` neu geschrieben.
- Der Kotlin-Pin im Root-Build stand zweimal (Version-Catalog und `buildscript`-Block); ein neuer Test hält beide gleich. Beim Anheben fiel auf, dass der Pin nachhinkte, weil Gradle still die höhere Version nimmt.
- Eine Aussage der Backlog-Liste war falsch: Kotlin ließ sich sehr wohl losgelöst vom Toolchain-Release anheben (AGP 9.3, KSP 2.3.11 und Hilt 2.60.1 verlangten nichts weiter).
- Weiter zurückgestellt, weil sie compileSdk 37 brauchen: Compose-BOM 2026.09, navigation-compose 2.10.x, lifecycle 2.11.0, core-ktx 1.19.x, hilt-navigation-compose 1.4.0, dazu AGP 9.4 und Gradle 9.6 (Toolchain-Release nach der Testfahrt).

### Tests

- 1472 JVM-Tests (+1: Kotlin-Pin), 332 Instrumentation-Tests (1 übersprungen wie bisher), Lint 0 Fehler / 10 Warnungen (nur die Toolchain-Punkte).
- Auf dem Pixel 8 Pro (Android 17) geprüft; die älteren Android-Versionen (≤ 14) bleiben ungeprüft wie bisher, ebenso das Verhalten am Fahrzeug.

## Version 1.25.2 (versionCode 99)

Die Aufzeichnungsauswahl vergisst keinen später ergänzten PID mehr, jede Vorschau wird auf dem Gerät gerendert, die Testhilfen stehen nur noch einmal da, und acht Bibliotheken sind aktualisiert.

### Aufzeichnung

- Die Auswahl der aufgezeichneten PIDs speichert jetzt, was du **abgewählt** hast, nicht, was du behalten willst. Eine gespeicherte Positivliste ließ jeden PID aus, den es beim Speichern noch nicht gab — wer einmal einen Haken entfernt hatte, zeichnete später ergänzte PIDs nie auf, ohne es zu merken.
- Deine bisherige Auswahl bleibt unverändert: der alte Eintrag wird weiter gelesen (was darin fehlt, gilt als abgewählt) und beim ersten Ändern abgelöst. Es gibt heute keinen neuen PID; die Änderung wirkt erst, wenn einer dazukommt.

### Vorschauen

- Jede der 63 `@Preview`-Funktionen wird auf dem Gerät komponiert und muss etwas zeichnen (`PreviewsRenderDeviceTest`); eine Prüfung im JVM-Test hält fest, dass jede Vorschau die gefundene Form hat und die Zahl stimmt. Beide Prüfungen sind per Mutation geprüft (eine werfende und eine leere Vorschau werden erkannt).
- Das Rendern zeigte zwei falsche Vorschauen: die Kachel füllte das ganze Fenster und verdrängte die zweite Kachel und das Vorschau-Band, und die Einstellungszeilen hatten keinen Seitenrand. Beide sind behoben. Sieben Hilfs-Composables, die nur so hießen wie Vorschauen, heißen jetzt `…PreviewContent`.

### Tests

- TST-17: `fakeAppPreferences` ersetzt sieben `makePrefs` und vier Inline-Mocks (ein Test vergleicht jeden Flow mit der echten Klasse), `fakeObdRepository` ersetzt 60 Stub-Blöcke (`DashboardViewModelTest` 3078 → 2666 Zeilen), `idleObdRepository` ersetzt den gleichen Inhalt in 35 Instrumentation-Klassen (`@BindValue` bleibt je Klasse, Hilt lässt kein Überschreiben zu).
- 1471 JVM-Tests (+15), 332 Instrumentation-Tests (+1, 1 übersprungen wie bisher).

### Bibliotheken

- Aktualisiert: navigation-compose 2.8.5 → 2.9.8, lifecycle 2.8.7 → 2.10.0, datastore 1.1.1 → 1.2.1, appcompat 1.7.0 → 1.8.0, paging 3.3.4 → 3.5.2, core-ktx 1.15.0 → 1.18.0, activity-compose 1.9.3 → 1.13.0, hilt-navigation-compose 1.2.0 → 1.3.0 (`hiltViewModel` wechselte das Paket). Die Prüfsummen (`gradle/verification-metadata.xml`, 789 Komponenten) sind mit `--refresh-dependencies` neu geschrieben.
- **Nicht möglich unter compileSdk 36:** navigation-compose 2.10.x, lifecycle 2.11.0, core-ktx 1.19.x, hilt-navigation-compose 1.4.0 — sie warten mit dem Compose-BOM auf das Toolchain-Release (compileSdk 37, AGP 9.4, Gradle 9.6). Nicht Teil der Freigabe: androidx.test, Sentry, coroutines, mockk, kotlinx-serialization, Kotlin.
- Auf dem Pixel 8 Pro (Android 17) geprüft; die älteren Android-Versionen (≤ 14) bleiben ungeprüft wie bisher.

### Nicht Teil dieses Releases

- Am Fahrzeug: A8, A9 Teil 2, Lese-Hänger auf Classic, Dienst-Typ im Betrieb, Verwerfen von Altbytes, PRO-11 im echten Wechsel zwischen zwei Adaptern.
- Compose-BOM 2026.09 und die vier oben genannten Bibliotheken (Toolchain-Release nach der Testfahrt).

## Version 1.25.1 (versionCode 98)

Fehlercode-Texte in beiden Sprachen, eine Verbindung, die ein alter Leser nicht mehr einreißt, und die letzten großen Dateien aufgeteilt.

### Fehlercode-Texte in deiner Sprache

- Die Beschreibung der 37 bekannten Fehlercodes und der Platzhalter „Unbekannter Fehlercode“ kommen jetzt aus den String-Ressourcen: **deutsch** in `values-de/`, englisch in `values/`. Vorher standen sie fest englisch im Code.
- Die deutschen Texte sind eine **eigene Übersetzung** der SAE-J2012-Namen, kein amtlicher Wortlaut; der Code steht immer daneben.
- `DtcEntry` und `DtcHistoryEntry` tragen nur noch den Code, die Beschreibung folgt daraus (`dtcDescriptionRes`). Das App-Log nennt die Codes (ausstehende markiert), nicht mehr den Text.

### Ein alter Leser reißt keine neue Verbindung mehr ein (PRO-11)

- „Verbinden“ zu einem anderen Adapter schließt die alte Verbindung. Das blockierte Lesen auf ihr scheitert, will trennen und wartet hinter dem Lock; bis es ihn bekam, stand die neue Verbindung — und das bedingungslose `disconnect()` riss sie wieder ein (Verlust-Meldung, Wiederverbindung).
- Die Lesepfade (Live-Abfrage bei Link-Verlust, fünfmal BusInit und Watchdog; Fehlercodes und Freeze-Frame bei Zeitlimit und Link-Verlust) trennen jetzt nur noch, wenn sie noch auf der **aktuellen** Verbindung lasen (`disconnectIfCurrent`). Das Trennen auf Wunsch des Nutzers bleibt bedingungslos, ebenso „ein Zeitlimit bei Fehlercodes/Freeze-Frame trennt“.
- Beim Ersetzen einer Verbindung wird deren ganzer Zustand zurückgesetzt (Verbindungsstatus, Fahrterkennung, unterstützte PIDs, letzte Werte) — der alte Leser räumt nicht mehr hinterher auf.
- **Am Fahrzeug nicht geprüft**; die Lage ist mit Test-Verbindungen nachgestellt (drei Tests rot vor dem Fix, beide Schutzmechanismen per Mutation geprüft).

### Aufräumen

- **Keine Datei mehr über 400 Zeilen:** `ObdRepository` (450 → 391, die einmaligen Lesepfade in `DiagnosticReads`), `ReadingsPipeline` (445 → 378, `SessionRecorder` und die reine Funktion `selectPids`), `DashboardViewModel` (483 → 367, `SparklineBuffer`, `OilBarTracker`, `GearTracker`). Die Begründungen wanderten als KDoc mit; die Schlüssel des gespeicherten Öl-Balken-Zustands sind unverändert.
- In `selectPids` konnte der Rückfall auf die Standard-PIDs seit der Pflicht-Abfrage von Drehzahl und Kühlmittel nie greifen; er ist entfernt.

### Tests

- Der ECU-Simulator bekommt eine injizierbare Uhr: Die Kurven (Drehzahlwelle, Kühlmittelrampe, Last/Drossel/Ansaugdruck/Luftmasse an den Rändern) sind an festen Zeitpunkten geprüft statt per `Thread.sleep`. Der Geräte-Test der Geschwindigkeits-Kachel verlangt eine Zahl aus 0–120 km/h, die sich bewegt (vorher nur das Label).
- Überlebende Mutanten festgenagelt: BusInit-Schwelle genau 5, Init-Reihenfolge `ATZ … ATSP0` als ganzer String, SPP-UUID, Kanten der Statusschwellen und des Öl-Balkens (15 Mutationen, alle erkannt). Ein Geräte-Test ohne Prüfung prüft jetzt das Warte-Band; vier veraltete Testkommentare sind korrigiert.
- 1456 JVM-Tests (+69), 331 Instrumentation-Tests (±0; ein Geräte-Test ersetzt, einer neu gefasst; 1 übersprungen wie bisher). Neu: `DiagnosticReads` (über `ObdRepositoryTest`), `SessionRecorderTest`, `PidSelectionTest`, `SparklineBufferTest`, `OilBarTrackerTest`, `GearTrackerTest`; `DtcDescriptionTest` prüft Liste, Ressourcen und beide Sprachen. Der Kompilierlauf der Tests bleibt ohne Warnung.

### Entschieden, nicht umgesetzt (2026-10-12)

- „Imperial“ bleibt bei km/h → mph und °C → °F; die Ganganzeige bleibt bei einem Satz Getriebedaten; die Toleranzen 4 % / 6 % und die Eingabeart der Übersetzungen bleiben unverändert (Toleranzen: Auswertung der Testfahrt abwarten).

### Nicht Teil dieses Releases

- Am Fahrzeug: A8, A9 Teil 2, Lese-Hänger auf Classic, Dienst-Typ im Betrieb, Verwerfen von Altbytes, PRO-11 im echten Wechsel zwischen zwei Adaptern.
- Duplikate in Testhilfen (TST-17).

## Version 1.25.0 (versionCode 97)

Der Rest des QS-Backlogs, der kein Fahrzeug braucht: zwei Funktionen (Herkunft der Geschwindigkeit in der Aufzeichnung, Dienst-Typ bei laufender Verbindung), verspätete Adapterantworten, Drehung und Lebenszyklus der Oberfläche sowie Pflege (Vorschauen, große Dateien, Testklassen, JDK).

### Herkunft der Geschwindigkeit in Aufzeichnung und CSV

- Die GPS-Geschwindigkeit trägt dieselbe PID-ID wie die des Fahrzeugs (`010D`), damit sie in den Geschwindigkeits-Slot fällt. In einer Aufzeichnung war deshalb nicht mehr zu erkennen, welche Quelle ein Wert hatte — für die Auswertung der Testfahrt (Gang-Toleranzen, ECU gegen GPS) entscheidend.
- Neu: `SensorValue.source` (`ECU` oder `GPS`), gespeichert in `sensor_readings.source` (**Datenbank v4**, `MIGRATION_3_4`, nullable und ohne Vorgabewert). **Bereits aufgezeichnete Fahrten bleiben „unbekannt“** (leeres Feld) — ihre Herkunft kennt niemand, `ECU` zu raten wäre eine Behauptung.
- Der CSV-Export hat eine **fünfte Spalte `source`**; die ersten vier Spalten sind unverändert.
- **Rückweg:** eine Datenbank v4 kann ein APK ≤ 1.24.x nicht öffnen (kein Downgrade-Pfad, wie schon seit v1.23.0) — nur mit gelöschten App-Daten.

### Dienst-Typ bei laufender Verbindung

- Der Typ des Vordergrunddienstes (`connectedDevice`, mit GPS-Geschwindigkeit und „Immer“ zusätzlich `location`) wurde nur beim Start gewählt. Schaltete man GPS-Geschwindigkeit ein oder erteilte „Immer“, während die Verbindung stand, behielt der Dienst den alten Typ bis zur nächsten Verbindung.
- Jetzt gleicht `refreshServiceType()` den Typ eines **laufenden** Dienstes ab — bei einer Änderung der Einstellung und beim Zurückkehren in die App. Nur ab Android 14 (davor gilt der Typ aus dem Manifest), nie für einen nicht laufenden Dienst, und eine abgelehnte Aufwertung beendet den laufenden Dienst nicht.
- **Am Fahrzeug nicht geprüft.** Abgesichert sind die Entscheidung (JVM) und das Merken des Typs im Dienst (Gerät).

### Verspätete Adapterantworten und Zeitlimits (PRO-13)

- Der ELM327 kennt keine Antwort-Kennung: Die verspätete Antwort eines Befehls, der ins Zeitlimit lief, wurde für die Antwort auf den **nächsten** gehalten, und jede weitere war um eins verschoben. `ElmController` verwirft jetzt vor jedem Befehl, was ungelesen im Puffer und im Eingang liegt. Bytes, die erst nach dem Absenden eintreffen, erwischt das nicht (Grenze des Protokolls).
- **Freeze-Frame** bricht beim ersten Zeitlimit ab, trennt und meldet den Fehler (wie die Fehlercodes). Vorher lief die Schleife mit allen rund 40 PIDs weiter — bei einem stillen Adapter 40 × 5 s — und meldete am Ende „keine Daten“, obwohl der Adapter nie geantwortet hatte.
- Die **FIN trennt bewusst nicht**: Die Sitzung fragt sie bei jedem Verbinden, und ein Motorrad, das auf Modus 09 schweigt, geriete sonst in eine Schleife aus Verbinden, Zeitlimit und Trennen.
- Die Richtlinie je Lesepfad steht einmal als KDoc an `ObdRepository`. **Am Fahrzeug nicht geprüft**; ein absichtlich eingebauter Fehler (ohne das Verwerfen) lässt zwei Tests scheitern.

### Drehung und Lebenszyklus

- **Eingaben und Dialoge überleben eine Drehung:** die Slot-Auswahl, der Beenden-Dialog und die Getriebe-Eingabefelder (auch halb getippte oder ungültige Eingaben) waren `remember` und verschwanden mit der Activity. Jetzt `rememberSaveable`. Die Berechtigungsprüfung bleibt bewusst `remember`: sie ist eine Momentaufnahme des Systems und wird bei jedem Zurückkehren neu gelesen.
- **Alle 62 `collectAsState` sind `collectAsStateWithLifecycle`:** die Oberfläche sammelt nur noch zwischen Start und Stopp der Activity. Das ist zulässig, weil kein ViewModel für seine Arbeit auf einen Sammler der Oberfläche angewiesen ist — Polling und Aufzeichnung laufen im `viewModelScope` bzw. im Anwendungs-Scope. Ein Test hält die Regel fest.
- Die **Drehung selbst** wurde nicht am Gerät ausgeführt (der Nutzer dreht physisch); nachgestellt ist die Wiederherstellung des Zustands.

### Kleinere Korrekturen

- **Drehzahl-Schwelle nach Motortemperatur (UID-22):** die Bänder hatten Lücken (49,95 / 69,95 / 84,95 °C fielen auf den vollen Faktor 1,00). Jetzt lückenlos; NaN gilt als „kein Wert“ (0,50). Die Temperaturen kommen als ganze Grad vom Steuergerät, im Betrieb war das nicht erreichbar.
- **`RpmBar`:** die Blink-Schleife läuft nur noch, solange geblinkt wird (vorher weckte ein `delay(50)` die Coroutine dauerhaft mit 20 Hz).
- **Datum und Uhrzeit** in Verlauf, Fehlerhistorie und App-Logs folgen der Sprache des Geräts (`ui/DateTimeFormats.kt`); vorher drei feste Muster `dd.MM.yyyy …`, eines beim Laden der Klasse gebaut (eine Sprachänderung erreichte es nie). Die Verlaufszeile zeigt jetzt „12.10.2026, 14:30“ (mit Komma).
- Ein Bluetooth-Gerät ohne Namen heißt in der Liste „Unbenanntes Gerät“ bzw. „Unnamed device“ statt fest „Unknown“.
- Der reguläre Ausdruck der Parser wird einmal gebaut statt bei jeder Antwort; die KDoc von `DtcDescriptions` nennt keine driftende Zahl mehr; `ObdResult.kt` (toter Code) ist entfernt.

### Pflege

- **`@Preview`** für die zustandslosen Bausteine (Sparkline, Fehlercode-Zeilen, Fahrtzeile, Log-Zeile, Geräte-Zeile, Berechtigungsseite, Kachel/Band, Farbschema-Auswahl). Ein Test verlangt für jede Datei mit Composables eine Vorschau oder eine Ausnahme mit Begründung (ViewModel-gebundene Screens, reine Effekte).
- **Große Dateien:** `DashboardComponents` (692 Zeilen), `SettingsScreen` (558), `SettingsComponents` (423) sind aufgeteilt (reine Verschiebungen im selben Paket, Zeile für Zeile geprüft); `SessionEvent`, `DashboardUiState` und die PID-Erkennung haben eigene Dateien. **Drei Dateien bleiben über 400 Zeilen** (`DashboardViewModel` 483, `ObdRepository` 450, `ReadingsPipeline` 445) — je eine Klasse; weiteres Teilen hieße Logik umbauen.
- **Testklassen:** sieben Klassen hießen auf dem JVM und auf dem Gerät gleich; die Geräte-Klassen enden jetzt auf `DeviceTest`, ein Test hält die Namen auseinander.
- **Pläne und Spezifikationen** umgesetzter Funktionen (11 + 3) liegen in `<intern>/superpowers/archive/` (nichts gelöscht).
- **JDK:** Gradle lädt kein JDK mehr von selbst (`org.gradle.java.installations.auto-download=false`) — für Toolchain-Downloads gibt es keine Prüfsumme. Fehlt das JDK 21 (JetBrains), bricht der Build mit Gradles Meldung ab; das vorhandene unter `~/.gradle/jdks` wird gefunden. Dass ein fehlendes JDK wirklich abbricht, wurde nicht nachgestellt (der Gegenversuch hätte einen Download ausgelöst).

### Tests

- 1387 JVM-Tests (+38), 331 Instrumentation-Tests (+10, 1 übersprungen wie bisher).
- Neu u. a.: `DateTimeFormatsTest`, `CodeHygieneSourceTest`; erweitert `ObdServiceControllerTest`, `ElmControllerTest` (Adapter-Fake, der erst auf einen Befehl antwortet), `ObdRepositoryTest`, `SessionRepositoryTest`, `SpeedSourceTest`, `ReadingsPipelineTest`, `DashboardComponentsTest`; Gerät: Migration 3→4, Dienst-Typ, Wiederherstellung nach Drehung.
- Der Kompilierlauf der Tests bleibt ohne Warnung (eine neue, ein Testname mit Anführungszeichen, wurde behoben); Lint (Debug, offline) 0 Fehler / 9 Warnungen, unverändert. Fünf absichtlich eingebaute Fehler (Temperaturband, Herkunft GPS, Schreiben der Herkunft, Dienst-Typ-Entscheidung, Datumsformat) wurden von jeweils mindestens einem Test erkannt.

### Nicht Teil dieses Releases

- Entscheidungen des Nutzers stehen aus: englische DTC-Beschreibungen (Übersetzung), weitere Einheiten bei „imperial“, Ganganzeige (Profile, Kalibrierung, Zähnezahl).
- Am Fahrzeug: A8, A9 Teil 2, Lese-Hänger auf Classic, der Dienst-Typ im laufenden Betrieb, das Verwerfen von Altbytes.

## Version 1.24.14 (versionCode 96)

Zwei kleine Fehler aus dem QS-Backlog (Reiter-Tipp auf einer Unterseite, veralteter Fehlertext in den Einstellungen) und Aufräumen der Tests.

### Erneuter Tipp auf den hervorgehobenen Reiter führt zur Startseite

- Auf einer Unterseite (App-Info, Getriebe, App-Logs, Freeze-Frame …) ist ihr Reiter hervorgehoben — ein erneuter Tipp darauf **tat nichts**: `navigate(…, restoreState = true)` stellte genau den Stapel wieder her, den der Tipp gerade gesichert hatte. Am Pixel mit der App-Info nachgestellt.
- Jetzt entscheidet die reine Funktion `bottomNavAction(currentRoute, tappedTab)`: auf der Startseite des Reiters passiert nichts, auf einer seiner Unterseiten geht es zur Startseite des Reiters, bei einem anderen Reiter wird wie bisher gewechselt (Zustand sichern/wiederherstellen). Liegt die Startseite nicht auf dem Stapel, wird wie ein Wechsel navigiert.
- Abgesichert durch 5 JVM-Tests der Entscheidung und 3 Geräte-Tests in `BottomNavTest`; auf dem Gerät mit dem alten Verhalten nachgewiesen (beide Re-Tap-Tests schlugen fehl).

### Fehlertext in den Einstellungen bleibt nicht mehr stehen

- `SettingsViewModel.error` hat zwei Ursachen: ein Fehler beim Laden der Geräteliste (fehlende Bluetooth-Berechtigung) und ein fehlgeschlagener Verbindungsversuch. Beide blieben stehen, auch wenn die Ursache längst weg war.
- Der Listenfehler endet mit dem nächsten **erfolgreichen** Laden der Liste. Der Verbindungsfehler endet, sobald eine Verbindung steht — **auf jedem Weg**, auch bei der Wiederverbindung des Dashboards, die `connect()` dieser Seite gar nicht durchläuft. Keiner räumt den anderen ab; ein neuer Verbindungsversuch ersetzt beides.
- 4 neue JVM-Tests (alle Mutationen der Fehlertext-Logik erkannt).

### Tests

- Die Sleep-sichere Uhr der Außentemperatur-Haltefrist (`SystemClock.elapsedRealtimeNanos()`) war ungetestet. Neu: `timeSourceFrom(readNanos)` (4 JVM-Tests: nur die gelieferte Uhr wird gelesen, ein Sprung von Stunden kommt an) und `ElapsedRealtimeSourceDeviceTest` (2 Geräte-Tests gegen die echte Uhr). Ein echter Tiefschlaf lässt sich im Test nicht herbeiführen.
- **Test-Compilerwarnungen 10 → 0:** zehn Kopien der `projectRoot`-Suche wurden durch eine gemeinsame, getestete `projectRoot` ersetzt (neun davon trugen eine Warnung, weil `System.getProperty` nullable ist), dazu ein unbenutzter Ausdruck in `CrashReportingSettingsViewModelTest`.
- 1349 JVM-Tests (+15), 321 Instrumentation-Tests (+5, 1 übersprungen wie bisher).

### Nicht Teil dieses Releases

Aus der Fehlerliste bewusst nicht angefasst: die 62 `collectAsState`-Aufrufe, fehlende `@Preview`s, `ObdResult.kt` (toter Code), englische DTC-Texte — Pflege bzw. Produktentscheidungen, keine Fehler.

## Version 1.24.13 (versionCode 95)

Der Tacho-Sweep läuft nur noch einmal je App-Start. Dazu die Entscheidungen vom 2026-10-12 (Doku) und eine verschärfte Freigabeliste der Entwicklungssitzung (nicht Teil der App).

### Tacho-Sweep: einmal je App-Start

- Die Demo-Animation des Drehzahlbalkens (0 → 10 000 → 0 rpm, rund 6,7 s) lief bei **jedem** Betreten des Dashboards ohne Drehzahl — nach jedem Tabwechsel, bei jeder Rückkehr aus den Einstellungen und bei jeder Drehung des Geräts. Jetzt läuft sie **einmal je App-Start**.
- `DashboardViewModel.consumeDemoSweepOffer()` liefert `true` nur beim ersten Aufruf. `DashboardScreen` verknüpft es mit `shouldStartRpmDemoSweep` (Drehzahl nach 400 ms noch 0?). Beide Fragen sind getrennt und einzeln getestet.
- „App-Start“ ist die Lebensdauer des `DashboardViewModel`: Tabwechsel und Drehung spielen nichts neu ab; Wegwischen und Neustart spielen den Sweep ab. Ein Systemkill mit Wiederherstellung zählt als neuer Start (das Feld liegt bewusst nicht im `SavedStateHandle`).
- Das Angebot ist mit der **ersten Prüfung** verbraucht, nicht erst mit dem Abspielen: lag beim Start schon eine echte Drehzahl an, wird der Sweep nicht später mitten in der Sitzung nachgeholt.
- **Folge:** Ohne gesetzte Blinkgrenze zeigt der Sweep die Schaltblitz-Vorschau über 7 000 rpm — sie erscheint nur noch beim Start.
- **Nicht am Gerät geprüft:** die Drehung des Geräts (wird vom Nutzer physisch gedreht).

### Entscheidungen und Doku

- Neues Entscheidungsprotokoll `<intern>/qa/2026-10-12-decisions.md`: Navigationsübergänge bleiben beim Standard von `NavHost` (CLAUDE.md nennt ihn jetzt als Vorgabe, die 220-ms-Forderung entfällt, UID-10), die Drehzahlskala bleibt bei 10 000 (UID-21), Polling und Aufzeichnung bleiben im ViewModel, Compose-BOM 2026.09 erst nach der Testfahrt, die Seriennummer des Testgeräts wird erst vor einer Veröffentlichung des Repositorys aus der Historie getilgt, die Keystore-Zweitkopie legt der Nutzer selbst an.
- Die Freigabeliste der Claude-Sitzung (`.claude/settings.local.json`, git-ignoriert, nicht Teil der App) wurde verschärft: 116 → 106 Einträge, `git push` nur noch auf `origin main` und Tags, Deny-Regeln für den Keystore-Ordner und `gradle.properties`. Beschreibung und Grenzen in der CLAUDE.md.

### Tests

1334 JVM-Unit-Tests (+3: einmaliges Angebot, neues ViewModel bekommt es wieder, Verbindungswechsel setzen es nicht zurück; zwei Mutationen erkannt).

## Version 1.24.12 (versionCode 94)

Kleine Anzeige-Fixes aus dem QS-Bericht (UID-15, UID-16, UID-19, UID-20, DAT-13) und das Verbindungsversuch-Band aus dem Backlog; dazu zwei Kleinigkeiten (Standort-Hardware optional, Smoke-Test im Repo).

### Vorschau-Band nennt den Verbindungsversuch

- Während einer Wiederverbindung steht im Band jetzt **„Vorschau · Verbindungsversuch 2/5“** statt nur „Vorschau · nicht verbunden“ — bis zu 93 s lang (3 · 6 · 12 · 24 · 48 s Wartezeit) war nicht zu sehen, dass die App noch versucht. Beim Auto-Connect beim Start (und im kurzen Moment zwischen Verlust und erstem Versuch) steht **„Vorschau · verbinde …“**. Die Entscheidung trifft die reine Funktion `previewBannerLabel`; `DashboardUiState.reconnectAttempt` wurde schon vorher gesetzt, aber von keiner Oberfläche gelesen.
- Der Koordinator meldet einen Versuch, bevor seine Wartezeit beginnt: „1/5“ steht also auch während der ersten Wartezeit (wie die Zeile „Reconnect attempt 1/5“ im App-Log).
- **Nicht gebaut:** „nächster Versuch in X s“ — bräuchte ein neues Ereignis mit der Wartezeit.

### Slot-Picker nach dem angezeigten Namen sortiert (UID-15)

Die Liste war nach dem **englischen** PID-Namen sortiert, angezeigt wird der übersetzte — auf einem deutschen Gerät wirkte sie ungeordnet. Jetzt sortiert `sortByDisplayLabel` nach dem Namen, den man liest (`Collator` der Gerätesprache: „Ö“ bei „O“, Groß-/Kleinschreibung egal, stabil).

### Sparkline gehört zu einer Verbindung (UID-16)

Nach einem Verbindungsverlust hängte der erste neue Punkt an die Kurve von vorher, als gäbe es keine Lücke. Puffer **und** Zeitmarken werden jetzt bei Trennung, Verlust und Sitzungsfehler geleert (die Zeitmarke, damit der 800-ms-Mindestabstand den ersten Punkt der neuen Verbindung nicht verschluckt).

### „N“ mit GPS-Gegenprobe (UID-19)

Meldet die ECU konstant 0 km/h (ein hängendes Geschwindigkeits-PID), stand „N“ die ganze Fahrt. Jetzt hebt das GPS „N“ auf, wenn der Widerspruch **ECU steht (< 4 km/h) / GPS fährt (≥ 8 km/h)** **5 Sekunden ununterbrochen** besteht (`standstillConflictSince`, `gpsVetoesNeutral`); der Gang kommt dann wieder aus dem GPS. **Bewusst nicht sofort:** Beim Anhalten meldet die ECU sofort 0, das GPS hinkt ein bis zwei Sekunden nach — das ist der Normalfall und darf „N“ nicht verzögern (ein erster Entwurf mit sofortigem Veto brach den Test `neutral wins over a gear that GPS still reports` und wurde verworfen). Die Frist läuft auf der monotonen Uhr des ViewModels und beginnt mit jeder Verbindung neu.

### „Beenden“ läuft immer zu Ende (UID-20)

`ObdServiceController.endSessionSafely()` fängt jeden Fehler beim Trennen (App-Log WARN), reicht nur die Abbruch-Ausnahme weiter und stoppt den Dienst auch dann. Vorher beendete eine Ausnahme aus dem Trennen die Coroutine in der Komposition (Prozess-Absturz), und `finishAffinity()` lief nie.

### Weitere

- **`useGpsSpeed` mit `distinctUntilChanged` (DAT-13):** Jeder DataStore-Schreibvorgang (u. a. `persistDevice` bei jedem manuellen Verbinden) startete den Standort-Listener neu, obwohl sich der Schalter nicht geändert hatte.
- **Standort-Hardware optional:** `uses-feature android.hardware.location` und `….gps` mit `required="false"` — die Standort-Berechtigungen deklarierten sie sonst implizit als Pflicht (aufgefallen beim `aapt2`-Dump von 1.24.11).
- **Smoke-Test im Repo:** `scripts/smoke.py <versionName> <versionCode>` (uiautomator, Gerät entsperrt: Start, Reiter, Beenden-Dialog, App-Info mit Version und Build, Logcat). Er lag bis 1.24.11 nur im Scratchpad einer Sitzung und ging verloren; `SmokeScriptTest` hält ihn vorhanden, übersetzbar und im Release-Ablauf genannt. Er prüft weder Messwerte noch die Fahrzeugverbindung.

### Bewusst nicht umgesetzt

- **UID-21 (RPM-Skala fest 10 000):** Die Blinkgrenze lässt sich nur bis 10 000 einstellen; eine größere Skala wäre eine neue Einstellung (Produktentscheidung).
- **Tacho-Sweep nur einmal je Start:** Produktentscheidung.
- **PRO-11 (`disconnect()` unbedingt):** Der Einzelbefund ist im Bericht nur ein Stichwort, es ist die Protokollschicht — ohne Adapter nicht prüfbar.

### Tests

- **1331 JVM-Unit-Tests** (vorher 1297, +34) und **316 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 312, +4; einer auf diesem Gerät übersprungen), 0 Fehler; Lint 0 Fehler / 26 Warnungen (unverändert)
- **Neue Tests:** `PreviewBannerLabelTest`, `SlotPickerOrderTest`, `SmokeScriptTest` (JVM); je Punkt Tests in `GearIndicatorTest`, `DashboardViewModelTest`, `ObdServiceControllerTest`, `ExitAppViewModelTest`, `AppPreferencesTest`, `BluetoothScopeSourceTest`; Gerät: `PreviewBannerTest` (+2), `SlotPickerSheetTest` (+1), `DashboardScreenTest` (+1).
- **Mutationsprüfung:** neun gezielte Eingriffe (Versuchsnummer ab 2 statt 1, Picker unsortiert, Puffer nicht geleert, Zeitmarke nicht geleert, Grenze 5 s auf `>`, Widerspruchsbeginn nicht gehalten, `endSessionSafely` ohne Fangnetz, `distinctUntilChanged` entfernt, Standort `required="true"`) — **alle erkannt**.
- **Am Gerät nicht prüfbar:** das Band mit echten Versuchsnummern (in der Testanordnung bleibt `isConnectedFlow` absichtlich wahr, die Schleife meldet keinen Versuch — dort ist „verbinde …“ geprüft, die Nummer über Compose- und JVM-Tests), „N“ mit konstant 0 km/h (braucht ein Fahrzeug).

## Version 1.24.11 (versionCode 93)

Drei kleine Härtungen aus dem QS-Bericht: Wetter-Client (SEC-9), `.idea` im Git (SEC-11) und `uses-feature` für Bluetooth (DAT-17). Keine sichtbare Änderung in der App.

### Wetter-Client gegenüber dem Dritten begrenzt (SEC-9)

- **`User-Agent`:** Die Anfrage an Open-Meteo nennt jetzt die App (`OBD2Monitor/<Version>`, sonst nichts — keine Geräte- oder Nutzerkennung, kein Standort) und `Accept: application/json`. Vorher stand dort der JVM-Standard „Dalvik/…“, der bei Auffälligkeiten keinen Ansprechpartner nennt.
- **Antwort begrenzt:** Gelesen werden höchstens 16 KiB (Bytes nach dem Entpacken; die echte Antwort hat rund 400 Byte). Ein größeres `Content-Length` wird gar nicht erst geöffnet, eine größere Antwort ergibt `null` wie jeder andere Fehler (dann gilt das Halten des letzten Werts für 30 Minuten). Ein fehlerhafter oder bösartiger Server kostet die App damit weder Speicher noch Daten. `readBounded` liest nie mehr als Grenze + 1 Byte.

### Nichts Persönliches im Git (SEC-11)

- 13 `.idea`-Dateien waren getrackt, darunter `deploymentTargetSelector.xml` mit der Seriennummer eines Testgeräts. Sie sind aus dem Index genommen (auf der Platte bleiben sie, Android Studio läuft unverändert weiter), die `.gitignore` ignoriert `.idea/` jetzt ganz — die alten Einzel-Einträge wirkten nicht, weil Ignorieren nur Dateien betrifft, die nicht im Index stehen.
- **`RepositoryHygieneTest`** hält das fest: Eintrag in der `.gitignore`, keine getrackte IDE-Datei, keine `serial=…` in getrackten Dateien.
- **Grenze:** Die Seriennummer steht weiter in der Git-Historie (Commits ab Februar 2026). Sie zu entfernen hieße `git filter-repo` und alle SHAs und Tags neu zu schreiben — nicht getan; das Repository ist privat. Die Codestil-Einstellungen des Projekts (`.idea/codeStyles`) kommen damit nicht mehr aus dem Repository, ein frisches Klonen fängt mit den Studio-Standards an.

### `uses-feature` Bluetooth (DAT-17)

- Das Manifest deklariert `android.hardware.bluetooth` als `required="true"`. Ohne Bluetooth liefert `getSystemService(BLUETOOTH_SERVICE)` null, und `AppModule.provideBluetoothAdapter` wirft beim Aufbau des Hilt-Graphen — die App ist dort nutzlos. Geräte ohne Bluetooth kommen damit nicht mehr über Stores und Installer.
- **Grenze:** Ein von Hand (adb) installiertes Exemplar auf einem Gerät ohne Bluetooth stürzt weiter beim Start ab; ein nullbarer Adapter durch drei Verbraucher wäre mehr Code als Nutzen.

### Tests

- **1297 JVM-Unit-Tests** (vorher 1284, +13) und **312 Instrumentation-Tests auf dem Pixel 8 Pro** (unverändert, einer auf diesem Gerät übersprungen), 0 Fehler; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Neue Tests:** neun in `OpenMeteoApiTest` (User-Agent und Accept, Standard-Agent, `weatherUserAgent`, Grenze genau/ein Byte darüber, endlose Antwort, `Content-Length`, Mehrbyte-Zeichen, `readBounded`), eine in `BluetoothScopeSourceTest` (Feature `required="true"`), drei in `RepositoryHygieneTest`.
- **Mutationsprüfung:** fünf gezielte Eingriffe (User-Agent entfernt, `Content-Length`-Prüfung entfernt, Grenze um eins verschoben, `required="false"`, `.idea/` aus der `.gitignore` bzw. eine IDE-Datei wieder getrackt) — **alle erkannt**.

## Version 1.24.10 (versionCode 92)

Statusleisten-Symbole und System-Splash passen zum Farbschema der App (zwei Punkte aus dem Backlog: „Statusleisten-Symbole folgen dem Systemthema“ und „Hintergrundfarbe des System-Splash“).

### Statusleiste: Symbole passend zum App-Hintergrund

Ab Android 15 zeichnet die App hinter die durchsichtige Statusleiste, die Farbe der Symbole (Uhr, Akku, Benachrichtigungen) kam aber vom `DayNight`-Theme, also aus dem **Systemmodus**: helles System + Cockpit-Schema (fast schwarz) ergab dunkle Symbole auf Schwarz, dunkles System + helles Standard-Schema weiße auf Hell.
- **`AppTheme`** setzt die Symbolfarbe jetzt aus dem Hintergrund des Farbschemas (`useDarkStatusBarIcons`: Leuchtdichte > 0,5 → dunkle Symbole), über `isAppearanceLightStatusBars`. Die drei Cockpit-Schemata haben damit in jedem Systemmodus helle Symbole.
- **Am Pixel nachgestellt und behoben:** „Standard + Hell“ bei dunklem System zeigt jetzt dunkle Symbole auf hellem Grund (Screenshot geprüft).
- **Nur ab Android 15** (`controlsStatusBarIcons`, API 35): davor hat die Statusleiste eine eigene undurchsichtige Farbe aus dem Theme, und erzwungene Symbole könnten dort dunkel auf Schwarz werden. Die Navigationsleiste ist unberührt.

### System-Splash in der Farbe der App

Der Splash von Android 12+ (App-Icon auf einer Fläche) entsteht vor jedem App-Code und liest nur Ressourcen; seine Fläche kam aus dem `DayNight`-Theme — im dunklen System das neutrale Grau `#303030` (gemessen), danach der Wechsel auf das Cockpit-Schwarz.
- **Statisch:** `Theme.OBD2Monitor` malt sein Fenster in `splash_background_system` — hell `#FEF7FF`, mit `-night` dunkel `#141218`, exakt die Hintergrundfarben des Standard-Schemas. Das gilt auch für den ersten Start und als das, was Android < 12 vor dem ersten Frame zeigt.
- **Je Farbschema:** fünf Splash-Themes (`Light`, `Dark`, `Blue`, `Amber`, `Green`); `MainActivity` setzt das passende per `SplashScreen.setSplashScreenTheme` bei jedem Start und jeder Änderung — **wirksam ab dem nächsten Start** (das System persistiert es). „Wie das System“ setzt es zurück.
- **Am Pixel gemessen** (Start mit `am start -D` angehalten, damit der Splash stehen bleibt; abgedunkelt vom Systemdialog, daher Verhältnisse): Standard dunkel → die Splash-Fläche trägt den Ton von `#141218` (vorher neutral grau), Orange → `#060401` (≙ `#110A02`), „Hell“ → hell. Gemeinsam mit dem App-Hintergrund ergibt sich beim Start kein Farbsprung mehr.
- **`SplashThemeTest`** hält die Splash-Farben und die Hintergrundfarben der Kotlin-Schemata zusammen (XML und Schema können nicht auseinanderlaufen), die Zuordnung Schema → Theme und die Theme-Namen. **Die Namen persistiert das System — nie umbenennen.**

### Tests

- **1284 JVM-Unit-Tests** (vorher 1269, +15) und **312 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 307, +5, davon einer auf diesem Gerät übersprungen, s. Grenzen), 0 Fehler, 1 übersprungen; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Mutationsprüfung:** 11 gezielte Eingriffe (9 mit JVM-Tests, 2 mit Gerätetests: Statusleisten-Effekt entfernt, Symbolfarbe invertiert; JVM u. a. Schwelle, Hintergrund statt Primärfarbe, API-Grenzen, Zuordnung, Resource-Farben, `-night`-Override, `windowBackground`) — **alle erkannt**.
- **Neue Tests:** `SystemBarsTest`, `SplashThemeTest` (JVM); `StatusBarIconsTest` (Gerät: helles Schema → dunkle Symbole und umgekehrt, Laufzeitwechsel, Cockpit-Schema in jedem Systemmodus).

### Bekannte Grenzen

- **Android ≤ 14 nicht am Gerät geprüft** (das Testgerät läuft auf API 37, kein Emulator installiert): die Statusleisten-Logik ist dort bewusst abgeschaltet; der statische Splash-/Fensterhintergrund und das Theme gelten dort ohne Prüfung am Gerät.
- **Ein Gerätetest ist übersprungen** (`beforeAndroid15TheAppLeavesTheIconsToTheSystem`): er läuft nur unter API < 35.
- **Wirksam ab dem nächsten Start:** Nach dem Wechsel des Farbschemas zeigt der nächste Start den passenden Splash; der allererste Start nach der Installation zeigt den Hell/Dunkel-Standard des Systems.
- **Liegt die App noch in der Übersicht der zuletzt benutzten Apps,** zeigt Android beim Start deren letztes Bild statt des Splash — dann spielt die Splash-Farbe keine Rolle.
- **Der Splash steht nur wenige Millisekunden** (Release: 153–170 ms bis zur Anzeige, gemessen); die Änderung betrifft den Farbsprung, nicht die Dauer. Einen Splash-Screen mit eigener Dauer gibt es bewusst nicht.

## Version 1.24.9 (versionCode 91)

Aufräumen, Start, Standort, Lieferkette, Lizenzen, Farben (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`: sieben C-Punkte — PRO-8/SCR-05/LIF-06, UID-12/LIF-21, SEC-5, SEC-7, DAT-12/14/16/18, SEC-10/SCR-24, Farbrollen).

### Toter BLE-Code entfernt (PRO-8/SCR-05/LIF-06)

- **Die Geräteliste hat nie BLE-Adapter angeboten:** `BluetoothDeviceScanner.scanBle()` hatte keinen Aufrufer, `bondedDevices` liefert nur Classic-Geräte. Entfernt wurden `BleConnection` (286 Zeilen) samt Test, der BLE-Zweig der `ConnectionFactory`, `BtType.BLE`, `scanBle()` und `hasScan()` — zusammen rund 370 Zeilen. `BtType` = `CLASSIC | SIMULATOR`. Die README warb trotzdem mit BLE-Adaptern; korrigiert.
- **Weniger Berechtigungen, weniger Aussperrung:** `BLUETOOTH_SCAN` und `BLUETOOTH_ADMIN` entfallen, und auf Android 8–11 (API ≤ 30) verlangte das Berechtigungs-Tor **Standort** — nur für den BLE-Scan, den es nie gab. Wer dort Standort ablehnte, kam nicht in die App. Jetzt: ab API 31 nur `BLUETOOTH_CONNECT`, bis API 30 nur `BLUETOOTH`. Gelesen am Code: `ClassicBtConnection` ruft kein `cancelDiscovery()`, braucht also kein SCAN.
- **`BluetoothScopeSourceTest`** hält BLE-Code, die entfallenen Berechtigungen im Manifest und das README-Versprechen draußen.

### Start ohne Blitz (UID-12/LIF-21)

Theme und Kachel-Belegung kamen asynchron aus dem DataStore; die Einstellung wurde erst während der ersten Komposition abonniert, das erste Bild zeigte kurz das Standard-Theme bzw. leere Kacheln.
- **`seedBlocking`** (`data/StartupSeed.kt`) liest den ersten Wert einmal synchron — als **Startwert**, nicht als Quelle der Wahrheit (Obergrenze 250 ms, bei Fehler/Hänger gilt der Standard). Am Pixel gemessen: ~3 ms für den ersten Zugriff beim Kaltstart. Genutzt in `MainActivity` (Theme) und `DashboardViewModel` (Slot-Belegung).
- **Am Gerät geprüft:** Farbschema Orange gewählt, App beendet, kalt gestartet — ein temporäres Log in der ersten Komposition zeigte bereits `theme=amber` (mit dem Standard-Theme als Startwert hätte dort `system` gestanden); der erste Frame danach war ohne Zwischenschritt im Cockpit-Orange. Das Prüf-Log ist wieder entfernt.

### Standort mit Altersprüfung (SEC-5)

`AndroidCurrentLocationProvider` nahm jeden gecachten Fix — und der GPS-Cache schlug einen frischeren Netzwerk-Fix; der Cache friert ein, solange keine App einen Standort anfordert. Die Außentemperatur konnte so für die falsche Gegend gelten. Jetzt: der **jüngste** Cache-Fix, wenn er höchstens 10 Minuten alt ist (`freshestFix`, monotone Uhr `elapsedRealtimeNanos`; negatives Alter = ungültig), sonst ein aktiver Fix (GPS, dann Netzwerk, je 15 s), sonst **kein Standort** — lieber keine Außentemperatur als eine falsche. Der zuletzt gute Wert bleibt wie bisher 30 Minuten stehen.

### Gradle-Prüfsummen (SEC-7)

- `distributionSha256Sum` für Gradle 9.5.0 (von services.gradle.org und der Prüfsummen-Seite von gradle.org bestätigt und selbst gehasht).
- `gradle/verification-metadata.xml` mit SHA-256 für **711 Komponenten** (Abhängigkeiten und Plugins): Gradle bricht ab, wenn ein Artefakt nicht passt oder fehlt. Geprüft mit einem Build mit `--refresh-dependencies` (alle Downloads frisch gegen die Hashes). Der erste Schreiblauf ohne `--refresh-dependencies` hatte einen Eintrag vergessen (`guava-parent`) — der Weg zum Neuschreiben steht deshalb mit diesem Schalter in der CLAUDE.md.
- **`BuildIntegrityTest`** hält Summe, Verifikation und die Abdeckung jeder direkten Abhängigkeit fest.

### Fehlerhistorie: Randfälle (DAT-12/14/16/18, soweit belegbar)

- **„Aktiv“ gilt je Verbindung:** `DtcViewModel` setzt die Live-Liste zurück, sobald die Verbindung fällt. Vorher galt nach Trennen und Wiederverbinden ohne offene Seite die alte Liste wieder als „Aktiv“.
- **Überlappende Auslesevorgänge:** Generationszähler (wie im Freeze-Frame-ViewModel) — ein spätes altes Ergebnis überschreibt weder Liste noch Zustand noch Fehler; es wird trotzdem aufgezeichnet (es war eine echte Beobachtung).
- Die Einzelbefunde DAT-12/14/16/18 stehen im Bericht nur als Stichwort; was sich am Code belegen ließ, ist gemacht, „ungenutzte DAO-Methoden“ gibt es nicht mehr.

### Lizenzseite in der App (SEC-10/SCR-24)

App-Info → „Open-Source-Lizenzen“: jede ausgelieferte Komponente mit Namen, Zweck und Lizenz, dazu der Volltext. Der Katalog ist von Hand gepflegt, **abgeleitet aus dem, was im Release-APK landet** (R8-Mapping gelesen: AndroidX, Kotlin/Coroutines, Okio, Dagger/Hilt, Sentry; dazu zwei Schriften). Die Texte (Apache 2.0 von apache.org, MIT von Sentry mit **beiden** Copyright-Zeilen des Originals, 2× OFL) liegen in `docs/licenses/` und sind zugleich die Assets der App — eine Quelle für Repo und APK. `LicenseCatalogTest` zwingt jede neue direkte Abhängigkeit zu einem Eintrag.

### Cockpit-Farbrollen (letzte Lücke)

Die drei Cockpit-Schemata definierten `primaryContainer`, `tertiaryContainer`, `errorContainer`, ihre `on…`-Rollen und `outlineVariant` nicht — M3-Violett schimmerte durch (Log-Chips, Löschen-Hintergrund, Kachel-Trennlinien). Jetzt aus der eigenen Palette abgeleitet (Surface zu 28 % Richtung `primary`/`tertiary`/Critical, `outlineVariant` zu 50 % Richtung `outline`); `ColorSchemesTest` prüft Regel, Kontrast (Text ≥ 7:1) und Farbton. **Der WARN-Chip der App-Logs ist gelb** (`StatusColors.container(Warning, surface)`), nicht `tertiaryContainer`: im blauen und grünen Schema liegt es 1–2° im Farbton neben `primaryContainer`, INFO und WARN wären nicht zu unterscheiden gewesen.

### Tests

- **1269 JVM-Unit-Tests** (vorher 1248, +21) und **307 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 301, +6), alle grün; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Mutationsprüfung:** 29 gezielte Eingriffe (27 mit JVM-Tests: Standort-Alter, Verbindungswechsel, Generationszähler, Startwerte, Farbrollen, Berechtigungen, Manifest, Lizenzkatalog, Eltern-Tab, Prüfsumme; 2 mit Gerätetests: Lizenztexte aus den Assets laden, Navigation zur Lizenzseite) — **alle erkannt**. Einer lief zuerst ins Leere (ein Timeout-Eingriff hing den Test statt ihn rot zu färben); der Test hat jetzt selbst ein Zeitlimit.
- **Neue Tests u. a.:** `StartupSeedTest`, `LocationFreshnessTest`, `BuildIntegrityTest`, `BluetoothScopeSourceTest`, `LicenseCatalogTest`, `LogLevelColorsTest` (JVM); `LicensesScreenTest` (Gerät, liest die Texte aus dem echten APK); erweitert u. a. `ColorSchemesTest`, `StatusColorsTest`, `DtcViewModelTest`, `DashboardViewModelTest`, `AppPreferencesTest`, `AndroidCurrentLocationProviderTest`, `ParentTabTest`, `UiRulesSourceTest`, `PermissionGateTest`, `ConnectionFactoryTest`, `AppInfoScreenTest`. Entfallen: `BleConnectionTest` (mit dem Code).

### Bekannte Grenzen

- **Android 8–11 (API ≤ 30) nicht am Gerät geprüft:** das Testgerät läuft auf API 37. Die Berechtigungs-Entscheidung ist per JVM-Test abgesichert, der Ablauf dort nicht.
- **Ein früher gespeichertes BLE-Gerät** wird als unbekannt gelesen: kein Auto-Connect, das Gerät einmal neu wählen. Da die Liste nie BLE-Adapter anbot, dürfte das niemanden treffen.
- **Das Fenster vor dem ersten Frame** (System-Splash auf Android 12+, Hintergrund aus dem Systemmodus) bleibt unverändert; dort ist ein heller oder dunkler Moment weiter möglich. Die Startwerte betreffen nur, was die App selbst zeichnet.
- **Das JDK holt der foojay-Resolver** — Gradle kennt für Toolchain-Downloads keine Prüfsumme. Abhängigkeiten und Distribution sind geprüft, das JDK nicht.
- **Der Lizenzkatalog ist von Hand gepflegt:** der Test erzwingt Einträge für direkte Abhängigkeiten; was eine direkte Abhängigkeit transitiv mitbringt, steht nur, wenn jemand es einträgt (Stand: aus dem R8-Mapping dieses Release abgeleitet).
- **Neue oder aktualisierte Abhängigkeiten** brechen den Build, bis `verification-metadata.xml` neu geschrieben ist (Befehl in der CLAUDE.md).

## Version 1.24.8 (versionCode 90)

Touch-Ziele, Barrierefreiheit, CSV-Export und Sentry (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`: B33 und die kleineren C-Punkte UID-11/13/14/17, SCR-17/18, DAT-06/07/09, SEC-10).

### Touch-Ziele mindestens 56 dp — für alle Material-Komponenten (UID-11/SCR-17)

Gemessen lagen Button, TextButton und IconButton bei **48 dp Touch-Fläche** (sichtbar 40 dp): Exit-Dialog, Bluetooth-Knopf und Verbinden/Trennen. Die Handschuh-Regel (Design-Prinzip 4) verlangt 56 dp.
- **`AppTheme`** (neu, `MainActivity` nutzt es statt eines nackten `MaterialTheme`) setzt zwei Werte: die **Trefferfläche** (`ViewConfiguration.minimumTouchTargetSize`) und den **Platz im Layout** (`LocalMinimumInteractiveComponentSize`) auf 56 dp. Nur den zweiten anzuheben, ändert die Trefferfläche nicht (gemessen) — daher beide. Die Regel gilt damit auch für künftige Komponenten.
- **Dialoge und Sheets erben sie nicht** (eigenes Fenster, eigene `ViewConfiguration`; der Exit-Dialog maß dort weiter 48 dp). `ProvideMinTouchTarget { … }` setzt sie in den Slots erneut; `UiRulesSourceTest` erzwingt das für jede Datei, die `AlertDialog`/`ModalBottomSheet`/Menü/`Popup` benutzt.
- Optisch ändert sich fast nichts (Screenshots am Pixel, Hoch- und Querformat geprüft): die Flächen wachsen unsichtbar, Buttons behalten ihre Gestalt.

### Barrierefreiheit (UID-13/SCR-18)

- **Long-Press auf eine Kachel hat eine Bezeichnung** („Messwert ändern“ / „Change sensor“) — gefüllte Kachel und leerer Slot. Es ist die einzige Geste, die einen Slot belegt; TalkBack sagte nur „Doppeltippen und halten“.
- **Aufzeichnungs-Auswahl:** Die Zeile ist ein Kontrollkästchen (`toggleable`, `Role.Checkbox`) mit Zustand. Vorher meldete TalkBack ihn nicht.
- **Slider der Drehzahl-Blinkgrenze:** trägt Beschreibung und Zustandstext („6000 rpm“ bzw. „Deaktiviert“). Vorher: „Schieberegler, 60 Prozent“.
- **Drehzahlbalken:** war ein nacktes Canvas, für TalkBack unsichtbar. Jetzt „Drehzahl 2800 rpm“ — auf 100 gerundet, damit die 20-Hz-Demobewegung nicht zum Dauersprechen führt; ohne Verbindung „Drehzahl nicht verfügbar“.

### CSV-Export (DAT-06/07/09, PID-Spalte)

- **Jeder Export eine eigene Datei** (`session_<Fahrt>_<UTC-Zeit auf die Millisekunde>.csv`, atomar angelegt). Vorher löschte ein zweiter Export derselben Fahrt die Datei unter einer noch laufenden Weitergabe.
- **Aufräumen:** Exporte älter als 24 h löscht jeder Export vorab und die Aufbewahrung einmal je App-Start. Vorher wurden sie nie gelöscht. Ein fehlgeschlagener Export hinterlässt keine halbe Datei.
- **Konstanter Speicher:** `ORDER BY id` statt `ORDER BY timestamp` — der Index auf `sessionId` liefert die Einfügereihenfolge ohne Sortierlauf (am Gerät per `EXPLAIN QUERY PLAN` belegt: kein „TEMP B-TREE“). Vorher musste SQLite alle Zeilen einer Fahrt lesen und sortieren, bevor die erste geschrieben wurde, entgegen der Doku. Die Reihenfolge ist die der Aufzeichnung.
- **Neue Spalte `name`** (stabiler englischer PID-Name) **hinten**: `timestamp,pid,value,name`. Excel macht aus `0105` beim Doppelklick-Öffnen die Zahl 105; Anführungszeichen verhindern das nicht — die Spalte identifiziert den Wert trotzdem. Die ersten drei Spalten sind unverändert, Auswertungen nach Position laufen weiter. Felder gehen durch RFC-4180-Quoting.

### B33 — Sentry zur Laufzeit abschaltbar, APK halb so groß

- **Ohne DSN im Build ist Sentry nicht aktiv und es gibt keinen Schalter** — so sind Ihre Releases gebaut. **Mit DSN** startet Sentry nicht mehr von selbst (`io.sentry.auto-init=false`), sondern erst, nachdem die Einstellung gelesen ist; **„Absturzberichte senden“** (Info & Wartung, Standard an) startet und stoppt es sofort. Die App-Info zeigt den Stand (an / aus / in dieser Version nicht enthalten).
- **Warum kein Auto-Init:** Mit ihm könnte ein Absturz in den ersten Millisekunden gegen die Einstellung des Nutzers gemeldet werden. **Der Preis, ehrlich:** Ein Absturz in den ersten Millisekunden nach dem Prozessstart, bevor die Einstellung gelesen ist, wird nicht gemeldet.
- **`sentry-android-core` statt `sentry-android`:** das Sammelpaket zog den Native-Handler (`libsentry.so`, `libsentry-android.so`, in drei Architekturen) und Replay nach; die App hat keinen eigenen Native-Code. **Das Release-APK wird dadurch von 5,73 auf 2,92 MB kleiner** (R8 läuft, kein Fehler).
- README korrigiert: „optional, deaktivierbar“ war ungenau.
- **Nebenbei (SEC-10):** Der Lizenztext der Schrift **Space Grotesk** fehlte (nur der von IBM Plex Mono lag in `docs/licenses/`); Urheberrechtsvermerk aus den Schriftdateien selbst gelesen. Sentry ist jetzt in der App-Info offengelegt.

### Kleinigkeiten

- **„-0“ (UID-14):** `"%.0f".format(-0.4f)` zeigte „-0“. Eine Funktion (`formatSensorNumber`) für Kachel, Slot-Auswahl und Aufzeichnungs-Liste; ein negativer Wert, der auf 0 rundet, zeigt kein Vorzeichen.
- **Doppeltes Gelb (UID-17):** `Color(0xFFEAB308)` im Verbindungs-Punkt ist jetzt `StatusColors.Warning`.

### Tests

- **1248 JVM-Unit-Tests** (vorher 1197, +51) und **301 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 282, +19), alle grün; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Mutationsprüfung:** 33 gezielte Eingriffe (23 mit JVM-Tests, 10 mit Gerätetests: Touch-Fläche, Dialog-Regel, Long-Press-Bezeichnungen, Kontrollkästchen-Rolle, Slider-Zustand, Balken-Beschreibung, Schalter, Statuszeile) — **alle von mindestens einem Test erkannt**.
- **Die Touch-Tests messen die Touch-Fläche** (`touchBoundsInRoot`), nicht die sichtbare: `assertHeightIsAtLeast` meldete für einen IconButton 40 dp, obwohl sein Touch-Ziel 48 dp war — der Test war zunächst rot mit den echten Ausgangswerten (48 dp), dann grün mit `AppTheme`; der erste Versuch, nur den Material-Wert anzuheben, blieb rot (das ist die Messung hinter der Zwei-Werte-Regel).
- **Neue Tests u. a.:** `CsvExportTest`, `SensorNumberFormatTest`, `CrashReportingControllerTest`, `CrashReportingSettingsViewModelTest`, `CrashReportingConfigTest`, `LicenseFilesTest`, `UiRulesSourceTest` (JVM); `TouchTargetTest`, `SlotA11yTest` (Gerät); erweitert u. a. `SessionRepositoryTest`, `SessionRepositoryDeviceTest` (Abfrageplan, Aufzeichnungsreihenfolge), `AppPreferencesTest`, `DataRetentionTest`, `SettingsScreenTest`, `AppInfoScreenTest`, `RpmBarTest`, `RpmThresholdSectionTest`, `LoggingConfigScreenTest`, `LiveValueTileTest`.
- **Optik am Pixel geprüft** (Querformat; Dashboard, Einstellungen, Exit-Dialog): keine sichtbare Änderung, die Flächen wachsen unsichtbar.

### Bekannte Grenzen

- Das APK trägt die Lizenztexte der Schriften nicht als eigene Seite (Hinweis und Lizenz stehen in der Namenstabelle der Schriftdateien, der lesbare Text in `docs/licenses/`); eine Lizenzseite in der App ist nicht gebaut.
- Excel zeigt `0105` in der Spalte `pid` weiter als Zahl (die Spalte `name` identifiziert den Wert trotzdem).
- Mit gesetztem DSN und eingeschaltetem Schalter ist die Sentry-Übertragung selbst auf dem Gerät nicht geprüft (Ihre Builds haben keinen DSN); geprüft sind Controller-Logik, Schalter, Statuszeile und dass die App ohne DSN nichts startet.
- Die Touch-Flächen sind gemessen (Test), nicht mit Handschuh erprobt.

## Version 1.24.7 (versionCode 89)

Sitzung und Vordergrunddienst, Release-Signatur (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B1, B4, B31).

### Die Sitzung endet, wenn nichts mehr aufzeichnet (B1)

Polling und Aufzeichnung laufen im ViewModel des Dashboards; der Vordergrunddienst hält nur den Prozess am Leben und besitzt keine Arbeit. Wurde die App aus der
Übersicht gewischt, endete die Aufzeichnung — **Verbindung und die Benachrichtigung „Fahrzeugdaten werden aufgezeichnet“ blieben aber stehen**, obwohl nichts mehr aufzeichnete.
Jetzt gilt: Die Sitzung (Verbindung + Dienst + Benachrichtigung) lebt genau so lange, wie etwas die Messwerte verbraucht.

- **Wegwischen** (`ObdForegroundService.onTaskRemoved`) und **jedes echte Beenden der Activity** (`MainActivity.onDestroy`, wenn sie nicht nur für eine Drehung/einen Themenwechsel neu erzeugt wird:
  „Aktivitäten nicht behalten“, Zurück am Root auf API ≤ 30) trennen den Adapter und beenden den Dienst — wie „Beenden“. Beides ist idempotent.
- **Zurück am Root ab API 31 beendet nichts:** Die App geht in den Hintergrund, der Dienst trägt den Prozess, die Aufzeichnung läuft weiter (so war es gedacht).
- **Antippen der Benachrichtigung öffnet jetzt die App** (vorher geschah nichts); eine laufende Activity kommt nach vorn, es entsteht keine zweite mit leerem ViewModel.
- **Eine Stelle für den Dienst:** `ObdServiceController` ersetzt zwei Kopien des Starts (Koordinator, Einstellungen) und drei des Stopps/Trennens (Beenden, Einstellungen, Dienst-Aktion „Trennen“).
- **Produktentscheidung, die ich getroffen habe:** Wegwischen heißt „fertig“. Die Alternative — Polling und Aufzeichnung in den Dienst zu verlegen, damit sie das Wegwischen überleben — ist ein großer Umbau, den niemand verlangt hat; sie ist nicht gebaut.

### Ein abgelehnter Dienst-Start ist kein Verbindungsfehler (B4)

`startForegroundService()` kann ab API 31 im Hintergrund eine Ausnahme werfen (`ForegroundServiceStartNotAllowedException`); ein fehlendes Recht für den Dienst-Typ wirft `SecurityException`.
Der Aufruf lag im selben `try` wie der Verbindungsaufbau: Eine **stehende** Verbindung wurde als „Reconnect-Versuch fehlgeschlagen“ geloggt und `Connected` blieb aus; im Dienst selbst beendete
eine `SecurityException` aus `startForeground()` den ganzen Prozess. Jetzt steht die Verbindung, das App-Log sagt „Foreground service could not be started: …“, die App läuft weiter (nur ohne
Schutz davor, im Hintergrund beendet zu werden). Gefangen werden genau diese beiden Ausnahmetypen — jeder andere Fehler läuft durch.

### Geheimnisse und Release-Signatur (B31)

- **Keystore und `~/.gradle/gradle.properties` waren für alle Benutzer lesbar** (Modus 644). Jetzt Modus 600; der Keystore liegt außerhalb des Projektbaums (`~/.android-keys/<name>.jks`, Ordner 700) —
  Prüfsumme vor und nach dem Verschieben identisch, Signaturzertifikat unverändert (derselbe Fingerabdruck wie in jedem bisherigen Release).
- **`KEYSTORE_FILE`** (Property oder Umgebung, `~/` erlaubt) legt den Ort fest; ohne Angabe gilt wie bisher `keystore.jks` im Projekt. **Zeigt der Pfad ins Leere, bricht der Release-Build ab**
  (vorher: still ein unsigniertes APK). Debug-Builds sind unberührt.
- **`scripts/release.sh` verweigert** den Release, wenn Keystore oder Gradle-Properties für andere zugänglich sind, wenn `apksigner` fehlt, oder wenn das APK nicht mit dem Zertifikat aus
  `scripts/release-cert.sha256` signiert ist (öffentlicher Fingerabdruck) — ein falscher Schlüssel ergäbe ein Update, das sich nicht über die installierte App einspielen lässt.
- **Bewusst nicht angefasst:** die Freigabeliste der Claude-Sitzung (`.claude/settings.local.json`: u. a. `cat`, `curl`, `git push`, `keytool`, `apksigner sign` ohne Rückfrage). Berechtigungen sind Ihre Entscheidung;
  ein Vorschlag steht in der Zusammenfassung des Releases. Die Datei ist git-ignoriert und nicht Teil des Releases.

### Tests

- **1197 JVM-Unit-Tests** (vorher 1167, +30) und **282 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 280, +2: Benachrichtigung hat ein `contentIntent`, `openAppIntent` zeigt auf `MainActivity` mit den richtigen Flags), alle grün; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Mutationsprüfung:** 19 gezielte Eingriffe in den neuen Code (Fangnetz, Sitzung beenden, Rechte- und Zertifikatsprüfung, Keystore-Konfiguration) — **alle von mindestens einem Test erkannt**. Ein Eingriff ließ sich zunächst nicht kompilieren; zugleich zeigte er, dass „im Hintergrund“ nicht geprüft wurde (der Test hätte auch einen blockierenden Aufruf akzeptiert) — der Test prüft jetzt, dass der Aufruf zurückkehrt, ohne selbst zu trennen.
- **Echte Ausführung der Release-Prüfungen:** `ReleaseScriptLibTest` führt `scripts/release-lib.sh` mit `bash` und temporären Dateien aus (Modus 644/640/600, Zertifikat gleich/anders/keines, Gradle-Property aus Umgebung/Datei, `~`-Auflösung) — kein Text-Vergleich.
- **Geräteprüfung B1 (Pixel 8 Pro, Debug-Build mit ECU-Simulator, dieselbe Geste vorher und nachher):** Alter Stand v1.24.6 — nach dem Wegwischen verschwindet der Task, **Dienst, Benachrichtigung und Prozess laufen weiter** (der Befund, bestätigt). Neuer Stand — Dienst beendet, Benachrichtigung weg, Prozess beendet. „Home“ lässt die Sitzung wie gewollt weiterlaufen. Das `contentIntent` der Benachrichtigung ist beim neuen Stand vorhanden, beim alten nicht.

### Bekannte Grenzen

- **Das Fangnetz um `startForeground()` ist auf dem Gerät nicht ausgelöst worden:** Die Ablehnung lässt sich nicht erzwingen, ohne eine Berechtigung zu entziehen (das beendet den Testprozess). Abgesichert ist die Entscheidung
  (`catchingForegroundStart`: welche Ausnahmen, welche nicht) und die Verdrahtung im Koordinator/in den Einstellungen per JVM-Test; der Aufruf im Dienst selbst ist ein Framework-Aufruf.
- `onTaskRemoved` und `MainActivity.onDestroy` sind Framework-Methoden: JVM-getestet ist die Entscheidung (`shouldEndSessionOnDestroy`) und das Verhalten des Controllers; die Verdrahtung wurde von Hand am Pixel mit dem ECU-Simulator des Debug-Builds geprüft (s. oben).
- Wie sich verschiedene Hersteller beim Wegwischen verhalten (manche beenden den Prozess ohnehin sofort), ist nicht geprüft.

## Version 1.24.6 (versionCode 88)

Verbindungs-Robustheit, ehrliche Fehlercode-Seite und Kosmetik (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B6 (Verbindungsaufbau), B7, B9, A9 (Teil 1), B22, B26, B27, B28, B30).

### Verbindungsaufbau: begrenzt, abbrechbar, ohne Leck (B6, B7)

- **Ein hängender Verbindungsaufbau hielt „Beenden“ und „Trennen“ fest.** `BluetoothSocket.connect()` blockiert den Thread (auf einer schlechten Strecke
  rund 12 s) und lässt sich nur durch `close()` von außen abbrechen; `connect()` + Initialisierung + PID-Discovery liefen ohne Zeitgrenze unter dem
  Verbindungs-Lock. Jetzt gilt eine **Obergrenze von 60 s** für den ganzen Aufbau, und ein Wächter schließt die Verbindung in drei Fällen: Frist abgelaufen
  (Fehler „Adapter antwortet nicht“), Aufrufer abgebrochen, und **„Trennen“/„Beenden“ durch den Nutzer** — das bricht einen laufenden Aufbau sofort ab, statt dahinter zu
  warten. Die 60 s sind absichtlich großzügig: Die Protokollsuche des ELM327 dauert bei einem K-Line-Motorrad einige Sekunden; die Grenze beendet nur ein ENDLOSES
  Hängen.
- **`ClassicBtConnection` (B7):** Der Socket wurde erst nach einem erfolgreichen `connect()` gemerkt — `close()` fand beim Verbinden nichts, und bei einem Fehlschlag
  blieb der Socket offen (Deskriptor-Leck bis zur Garbage Collection, bis zu fünf je Ausfall der Wiederverbindungs-Schleife). Jetzt ist er vor `connect()` bekannt,
  wird bei Fehlschlag und Abbruch geschlossen, und `close()` wirft nie (auch nicht bei einem schon geschlossenen Socket).
- **Bewusst NICHT geändert:** der Lese-Hänger im laufenden Betrieb auf klassischem Bluetooth (die zweite Hälfte von B6). Ein Schließen nach 5 s würde eine langsame
  K-Line-Protokollsuche (über 5 s) abbrechen, die heute nur funktioniert, weil das Lesen dort nicht unterbrechbar ist — das braucht einen Test mit dem Adapter.

### Fehlercode-Seite: „Keine Antwort“ ist keine Entwarnung (A9, Teil 1)

Der Parser lieferte für **jede** Antwort, die nicht mit `43`/`47` begann, eine leere Liste — NO DATA, UNABLE TO CONNECT, CAN ERROR, „?“ — und die Seite zeigte den
grünen Haken „Keine Fehlercodes vorhanden“. Jetzt gilt nur eine **positive** Antwort (`43 00` = „keine Codes“) als Aussage des Steuergeräts:

- **NO DATA** → Meldung „Keine Antwort vom Steuergerät — ob Fehlercodes gespeichert sind, lässt sich so nicht sagen.“ mit „Erneut versuchen“; nichts landet in der Historie.
- **Busfehler des Adapters** (UNABLE TO CONNECT, CAN ERROR, BUS ERROR, BUS BUSY, FB ERROR, BUS INIT-Fehler) und **Unverständliches** → eine Fehlermeldung.
- **Modus 07 (ausstehende Codes) ist optional:** NO DATA dort wird toleriert (viele Steuergeräte schweigen, wenn nichts ansteht) — die bestätigten Codes werden trotzdem gezeigt.
  Ein Busfehler im selben Zug bleibt ein Fehler.
- Die Meldungen „SEARCHING...“/„BUS INIT: OK“ vor einer Antwort werden ignoriert. Jede gescheiterte Fehlercode-Abfrage steht mit dem Adaptertext im App-Log
  (`Fault-code read failed: …`) — genau das Material, das für Teil 2 gebraucht wird.
- **Risiko, ehrlich:** Antwortet Ihr Motorrad auf Modus 03 mit NO DATA, wenn nichts gespeichert ist (nicht normgemäß, aber bei manchen Steuergeräten üblich), sehen Sie
  jetzt „Keine Antwort“ statt des grünen Hakens. Das ist die ehrliche Aussage; das App-Log zeigt dann den Adaptertext, und Teil 2 (CAN-Count-Byte, Mehrframe) wird mit
  einem Roh-Log abschließend geklärt. Der ECU-Simulator im Debug-Build antwortet jetzt wie ein gesundes Steuergerät (`43 00`, `47 00`).

### Der Adapter liefert Leerzeichen (B9)

Die Initialisierung sendete `ATS0` („Leerzeichen aus“), aber **alle** Parser splitten an Leerzeichen — ein Adapter, der den Befehl befolgt, antwortet `410C1AF8`, und keine
PID-Antwort wäre lesbar. Jetzt wird `ATS1` gesendet (die Voreinstellung nach `ATZ`, explizit). Die Kommentare, die das Gegenteil behaupteten, sind korrigiert. Bei Ihrem
Adapter ändert sich nichts Sichtbares (er lieferte ohnehin Leerzeichen).

### Kosmetik und Randfälle (B22, B26, B27, B28, B30)

- **B22 — Getriebe-Eingaben:** Plausible Grenzen (Radumfang 1000–4000 mm, Primärübersetzung 0,5–10, Sekundär 0,5–15, Gang 0,2–8). „2.096“ (gemeint: 2096 mm) wurde als
  2,096 mm gespeichert, und die Ganganzeige blieb ohne Hinweis für immer „–“; jetzt zeigt das Feld „Erlaubt: 1000 bis 4000“ und speichert nichts. **`0` schaltet einen Gang ab**
  (ein 5-Gang-Getriebe hat keinen sechsten); die Gangerkennung überspringt ihn. Das ViewModel verwirft unplausible Werte zusätzlich und protokolliert sie.
- **B26 — dynamische Drehzahl-Schwelle:** Fehlte in einem Zyklus die Temperatur, fiel die Schwelle für diesen Zyklus auf den Kaltwert (ein falscher Schaltblitz).
  Jetzt gilt die letzte Temperatur, bis eine neue kommt oder das Steuergerät schweigt.
- **B27 — abgeschnittene Kachelwerte:** „11500“ wurde bei großer Systemschrift oder schmalem Display still zu „1150“. Der Wert **schrumpft** jetzt (bis 20 sp), bis er passt;
  die Einheit behält ihren Platz.
- **B28 — Warn-Gelb auf hellem Hintergrund:** Das kräftige Gelb hatte auf der hellen Fläche des Default-Schemas nur 1,87:1. Dort gilt ein dunkleres Gelb (`#A16207`, ≥ 4,5:1);
  auf den dunklen Cockpit-Schemata bleibt alles unverändert (`StatusColors.warningOn(surface)`).
- **B30 — Sparkline:** Jeder GPS-Fix wiederholte die letzten OBD-Werte und füllte den Puffer mit Duplikaten (Treppenkurve, Fenster ~12 s statt ~60 s). Ein Punkt entsteht
  jetzt nur für einen **neuen** Messwert, frühestens 800 ms nach dem letzten desselben PIDs.

### Tests

- **1167 JVM-Unit-Tests** (vorher 1099, +68) und **280 Instrumentation-Tests auf dem Pixel 8 Pro** (vorher 277, +3: Kachelwert schrumpft statt abgeschnitten zu werden), alle grün; Lint 0 Fehler / 26 Warnungen (unverändert).
- **Mutationsprüfung:** 27 gezielte Eingriffe in den neuen Code (Wächter, Abbruchwege, Socket-Verwaltung, Parser-Zweige, Anzeige-Regeln) — **alle von mindestens einem Test erkannt**. Zwei überlebten zunächst (die Überspringen-Regel in der Gangerkennung war für den Wert 0 überflüssig, schützt aber vor negativen Altwerten) — dafür kamen zwei Tests dazu. Ein dritter Befund betraf die Tests selbst: Eine blockierende Test-Verbindung ohne Zeitgrenze hängte bei fehlendem `close()` den ganzen Testlauf auf, statt rot zu werden; sie wartet jetzt höchstens 5 s und prüft, dass `close()` sie freigegeben hat.
- Neue Test-Dateien: `SparklineSamplingTest`, `StatusColorsTest`; erweitert u. a. `ClassicBtConnectionTest`, `ObdRepositoryTest`, `DtcParserTest`, `ElmControllerTest`, `DashboardViewModelTest`, `GearSettings*Test`, `GearIndicatorTest`.

### Bekannte Grenzen

- Das 60-s-Zeitlimit des Verbindungsaufbaus ist eine begründete Annahme, nicht am Adapter gemessen; ob `BluetoothSocket.close()` auf Ihrem Telefon ein blockiertes
  `connect()` freigibt, bestätigt erst ein Lauf mit Adapter (die Android-Dokumentation sagt ja).
- A9 Teil 2 (Anzahl-Byte nach `43` auf CAN, Mehrframe-Antworten) und A8 (Frame-Byte bei Freeze-Frame) brauchen ein Roh-Log Ihres Motorrads.
- Die drei Schwellen der Sparkline und des Warn-Gelbs sind Annahmen, keine Fahrzeugmessungen.

## Version 1.24.5 (versionCode 87)

Tests, Release-Ablauf und Doku aufgeräumt (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B32, B34, B35, B36, B37, B38, B39) — und zwei
Fehler im Verbindungs-Code, die dabei zutage kamen (B8 und eine falsche Timeout-Einstufung).

### Zwei Fehler, die die neuen Tests aufdeckten

- **Die Fahrzeug-Discovery verlor den Bereich 01–20 (B8).** Der erste OBD-Befehl nach `ATSP0` löst beim ELM327 die Protokollsuche aus; der
  Adapter stellt dann „SEARCHING...“ (bei ISO/KWP auch „BUS INIT: OK“) **vor** die Antwort `41 00 …`. Die Auswertung verlangte „41“ als allererstes
  Token — mit dem Banner ging der ganze Bereich verloren, `supportedPids` enthielt dann u. a. weder Geschwindigkeit noch Last noch Drossel. Jetzt
  wird der erste Eintrag `41 <Bereich>` gesucht; das schließt zugleich eine verspätet eintreffende Antwort auf einen anderen Bereich aus, und zu kurze
  Antworten ergeben `null` statt geratener Bytes. *Nicht an einem echten Adapter geprüft* (Grundlage: das ELM327-Datenblatt).
- **Ein stiller, aber unterbrechbarer Adapter meldete `ConnectionLost` statt `Timeout`.** Läuft das Lese-Zeitlimit ab, unterbricht Kotlin den
  blockierenden Lesevorgang; ein unterbrechbarer Eingang (die BLE-Pipe, der Simulator) wirft dann eine `InterruptedIOException`, die als
  „Verbindung verloren“ gemeldet wurde — und eine echte Ausnahme schlägt bei Kotlin die Abbruchursache. Folge: Statt des toleranten Timeout-Wegs
  (Messwert überspringen, Watchdog entscheidet) kam sofort Trennen und Reconnect. Ebenso meldete ein **von außen abgebrochener** Lesevorgang
  (Kachel-Wechsel, Trennen) `ConnectionLost` und konnte so einen überflüssigen Reconnect anstoßen. Jetzt ist ein IO-Fehler nach dem Abbruch unser
  eigener Interrupt und wird zu Timeout bzw. sauberem Abbruch. (Die klassische Bluetooth-Verbindung (RFCOMM) ist nicht betroffen: dort lässt sich
  das Lesen gar nicht unterbrechen, B6.)

### Tests

- **Locale (B35).** Zwei Tests hingen an der Standard-Locale der Maschine (`.contains(".")`, `"14.2 (V)"`) und waren unter `de_DE` rot. Sie pinnen die
  Locale jetzt (`withDefaultLocale`), prüfen exakt und decken Punkt **und** Komma ab. Die JVM-Tests laufen künftig unter `de_DE`, damit eine versteckte
  Abhängigkeit sofort auffällt.
- **Produktions-Bootstrap statt Nachbauten (B36).** Datenbankversion und Migrationsliste stehen einmal (`APP_DATABASE_VERSION`, `ALL_MIGRATIONS`,
  `appDatabaseBuilder`), `AppModule` und die Tests benutzen sie; ein JVM-Test prüft, dass die Kette lückenlos von 1 bis zur aktuellen Version reicht — wer eine
  Version anhebt oder eine Migration nicht einträgt, scheitert vor dem Release statt beim Update eines Nutzers. Der **Foreign-Key-Callback in `AppModule`
  war überflüssig** (Rooms generierter `onOpen` setzt `PRAGMA foreign_keys = ON` selbst) — am Gerät über den Produktions-Builder nachgewiesen
  (`AppDatabaseBootstrapTest`: Pragma, Cascade, abgelehnter Verstoß) und entfernt; die nachgebauten Callbacks in den DAO-Tests ebenfalls. Der
  Benachrichtigungskanal entsteht in `createObdNotificationChannel`, das `Obd2Application` **und** der Service-Test benutzen.
- **Eigener DataStore je Instrumentation-Test (B37).** Alle Tests teilten den echten `app_prefs` der Debug-App: reihenfolgeabhängig, und sie überschrieben
  die Entwicklereinstellungen auf dem Gerät. Jetzt hat jeder Test einen frischen Speicher in einer Temp-Datei (`TestDataStoreIsolationTest` beweist es mit
  zwei spiegelbildlichen Tests).
- **Timeout und „SEARCHING...“ (B38).** Das Lese-Zeitlimit des `ElmController` ist ein Konstruktor-Parameter (Standard unverändert 5 s) und damit testbar
  (100 ms); neu: Timeout-Abbildung, Abbruch von außen, die „SEARCHING...“- und „BUS INIT“-Fixtures bis in die Discovery.
- **B34** (Test für einen werfenden `writeReadings`) war seit 1.24.0 erledigt (`ReadingsPipelineTest`) und ist nur abgehakt.

### Release-Ablauf (B32) und Doku (B39)

- **`scripts/release.sh`** hält den Ablauf fest: sauberer Arbeitsbaum (der Version-Bump muss **committet** sein, bevor gebaut wird), README und Release-Notes
  nennen die Version, Tag noch frei → Unit-Tests → `assembleRelease` → eingebettete Revision == HEAD → Signatur → `mapping.txt` (45 MB) und Prüfsumme
  außerhalb des Repos archivieren → optional `--install`. Taggen und Pushen bleiben Handarbeit.
- **`ReleaseDocsConsistencyTest`** hält Version und versionCode in `build.gradle.kts`, README und `RELEASE_NOTES.md` zusammen (die README nannte bis zur QS 1.17.7).
- **Doku an den Ist-Stand:** README-Berechtigungstabelle vollständig (Hintergrund-Standort, `FOREGROUND_SERVICE*`, `INTERNET`; was zur Laufzeit angefragt
  wird und was nicht), Einstellungsliste führt die tatsächlich vorhandenen Einstellungen statt „Aufzeichnungs-Modus“ und „Log-Verbosity“, die es nicht gibt;
  CLAUDE.md beschreibt das Dashboard-Raster (feste `Row`/`Column` mit 1-dp-Trennlinien, kein `LazyVerticalGrid`) und die Screen-Übergänge (Standard-Überblendung
  statt der dokumentierten 220-ms-Slide-Vorgabe, die offen bleibt) wahrheitsgemäß.

### Zahlen

+19 JVM-Tests (1099 insgesamt) und +6 Instrumentation-Tests (277 insgesamt: Datenbank-Bootstrap 3, DataStore-Isolation 2, Benachrichtigungskanal 1). Neun bewusst eingebaute Fehler wurden erkannt; einer überlebte zunächst (das gekürzte Discovery-Fixture lieferte
zufällig nur unbekannte PIDs) und bekam ein Fixture, dessen Teilbytes sonst RPM und Speed ergäben.

### Bekannte Grenzen

- B8 ist am echten Adapter nicht bestätigt (nur per Fixture nach Datenblatt).
- Die Zeitlimit-Korrektur wirkt nur dort, wo das Lesen unterbrechbar ist; der Kern von B6 (nicht unterbrechbarer RFCOMM-Lesevorgang, Verbindungsaufbau ohne
  Zeitlimit) bleibt offen.
- Das Release-Skript ist nicht automatisch ausgeführt getestet (nur Syntax-Test und die Vorprüfung); der erste echte Lauf ist dieser Release.

## Version 1.24.4 (versionCode 86)

Dashboard-Zustände und sichtbare Berechtigungen (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B10, B20, B21, B23, B24).

### „Verbunden“ heißt verbunden — sofort (B24)

Nach einem erfolgreichen Verbinden zeigte das Dashboard 2–10 s lang „Vorschau · nicht verbunden“ und einen roten/gelben Punkt, weil
der Zustand „verbunden“ erst mit dem ersten Messwert kam (vorher liest die Sitzung FIN und Fehlercodes). Jetzt gilt der Link, sobald das
Repository ihn meldet: der Punkt wird grün, das Band sagt **„Verbunden · warte auf Werte“**, die Kacheln zeigen „--“. Kommt auch nach
10 s kein Wert (Steuergerät schweigt von Anfang an, z. B. Zündung aus), endet das bei „Keine aktuellen Werte“ statt bei ewigem
„warte“ — die Frist aus 1.24.3 startet jetzt mit der Sitzung.

### Kein Vollbild-Spinner mehr (B23)

Der Spinner („verbunden, aber keine Werte für die Slots“) verdeckte die Kacheln. Belegten alle vier Slots PIDs, die das Fahrzeug nicht
liefert, blieb er für immer stehen — der Slot-Picker war unerreichbar. Er ist entfernt. Das Dashboard kennt jetzt vier Zustände
(`dashboardPhase`: Offline · Warte · Live · Veraltet), die Kacheln, Drehzahlbalken und Band gemeinsam steuern. Fließen Werte, aber
keiner passt zu einem Slot, ist das **Live**: jede Kachel zeigt ihren Hinweis („Vom Fahrzeug nicht unterstützt“) und lässt sich per
Long-Press neu belegen.

### Fehlende Standortberechtigung wird gesagt (B10, B21)

- **GPS-Schalter AN, Berechtigung weg** (in den Systemeinstellungen entzogen, „Nur dieses Mal“ abgelaufen): GPS lieferte still nichts. Jetzt
  steht unter dem Schalter **„Standortberechtigung fehlt …“** mit dem Knopf **„In den App-Einstellungen erteilen“**; die Geschwindigkeits-Kachel
  sagt „Standortberechtigung fehlt“ statt endlos „Warte auf GPS-Signal“.
- **„Ungefähr“ oder „Ablehnen“ im System-Dialog:** Der Schalter blieb still aus. Jetzt erscheint derselbe Hinweis (die Geschwindigkeit
  braucht den genauen Standort).
- **Außentemperatur ohne Standort:** Die Berechtigung wird nur einmal angefragt; wer „Nicht erlauben“ wählte, sah nie, warum die
  Temperatur fehlt. Unter „Navigationsleiste beim Fahren ausblenden“ steht jetzt der Grund samt Knopf (genau oder ungefähr genügt).
- Der Stand wird bei jedem Zurückkehren in die App neu gelesen (`LocationPermissionState`, `ON_RESUME`).
- **Nachträglich erteilt = sofort aktiv:** `GpsSpeedSource` prüfte die Berechtigung nur beim Start des Flusses; wer sie später erteilte,
  bekam GPS-Speed erst nach einem Neustart. Jetzt wird alle 2 s neu geprüft, solange sie fehlt.

### Fehlercodes: „Erneut versuchen“ und Pull-to-Refresh im Fehler- und Leerzustand (B20)

Im Fehlerzustand gab es nur den Text, im Leerzustand („Keine Fehlercodes“) ließ sich die Seite nicht herunterziehen, weil
`PullToRefreshBox` nur über einen scrollbaren Nachfahren erkennt, dass gezogen wird. Beide Zustände liegen jetzt in einem scrollbaren
Container; der Fehlerzustand hat einen 56-dp-Knopf „Erneut versuchen“.

### Tests

+27 JVM-Tests (Dashboard-Zustand, Hinweis-Entscheidungen, Platzhalter, GPS-Nachprüfung, Link-Hoch/Warten im ViewModel, Stale ab Sitzungsbeginn)
und +6 Instrumentation-Tests (Warte-Band, kein Spinner bei Werten ohne Slot, DTC-Wiederholen und -Ziehen, Hinweiszeile). Dreizehn bewusst
eingebaute Fehler wurden erkannt; einer überlebte zunächst (das Rücksetzen von „warte“ im Reconnect-Zweig) und bekam einen Test. Der erste Lauf der Instrumentation-Tests deckte eine Regression auf, die kein JVM-Test sah: `startReconnecting()` ließ `isConnected` wahr (aus `onLinkUp`), solange `isConnectedFlow` nicht gekippt war — das Dashboard zeigte „verbunden“ statt „verbindet“. Ein gemeldeter Verbindungsverlust setzt jetzt selbst `isConnected = false` (mit eigenem Test). Ein
bestehender Test (GPS-Berechtigung fehlt: „nichts registrieren“) musste von `advanceUntilIdle()` auf `advanceTimeBy` umgestellt werden,
weil die Nachprüfung endlos weiterläuft.

### Bekannte Grenzen

- Die Hinweiszeilen sind am Gerät nicht mit einer echten Berechtigungsänderung durchgespielt (das lässt sich im Instrumentation-Test
  nicht ohne die Systemeinstellungen nachstellen); abgedeckt sind die Entscheidungsfunktionen und die Zeile selbst.
- Wird die Berechtigung WÄHREND laufender Updates entzogen („Nur dieses Mal“ läuft ab), werden die Updates nicht neu registriert; die
  Geschwindigkeit fällt nach 2 s auf „unbekannt“, und der Hinweis erscheint beim nächsten Zurückkehren in die App.

## Version 1.24.3 (versionCode 85)

Verlässlichere Anzeige im Fahrbetrieb (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B11, B12, B29).

### Das Hauptmenü flackert im Stand nicht mehr (B11)

Die Fahrterkennung lautete „Geschwindigkeit > 0“. Das Rauschen eines GPS-Empfängers im Stand reicht dafür: Hauptmenü und
Statuszeile schalteten an der Ampel hin und her, und der Wetter-Abruf lief an. Jetzt gilt eine Hysterese
(`isMoving`): Eine **Fahrt beginnt ab 5 km/h** und **endet erst unter 3 km/h**; dazwischen entscheidet der bisherige Zustand. Im
Stau (6 → 4 km/h) bleibt es Fahrt, ein einzelner Zacken im Stand startet keine. Eine fehlende oder unplausible Geschwindigkeit
gilt weiter als „steht“ — die Leiste bleibt nie dauerhaft ausgeblendet. **Verhaltensänderung:** Bei 1–4 km/h (Rangieren) bleibt das
Hauptmenü jetzt sichtbar. Die Schwellen sind Konstanten (`MOVING_ENTER_KMH`, `MOVING_LEAVE_KMH`).

### Nach einem Reconnect erscheinen keine alten Werte mehr (B12)

Der Zwischenspeicher der letzten OBD-Werte wurde nie geleert. Kam nach einem Wiederverbinden ein GPS-Update, bevor der erste
echte Zyklus eintraf, führte die App die **alten** Werte der vorigen Verbindung neu zusammen und zeigte sie als live. Jede neue
Sitzung beginnt jetzt leer (auch die Fahrterkennung beginnt bei „steht“).

### Schweigt das Steuergerät, gelten die Werte als veraltet (B29)

Antwortet das Steuergerät bei bestehender Adapterverbindung nicht mehr (typisch: Zündung aus — der Watchdog toleriert reines NO
DATA bewusst), blieben die zuletzt gelesenen Werte als „live“ stehen, und die Fahrterkennung konnte dauerhaft auf „fährt“
hängen bleiben. Kam in der Zwischenzeit ein GPS-Update, wurden die alten Werte sogar mit der frischen GPS-Geschwindigkeit
vermischt. Jetzt meldet die Pipeline nach **10 s ohne Zyklus mit Messwert** `SessionEvent.Stale`:

- Kacheln zeigen „--“, der Drehzahlbalken ist leer, die Ganganzeige „–“; das Band über den Kacheln sagt **„Keine aktuellen Werte“**
  (der Verbindungs-Punkt bleibt — der Adapter ist ja da). Ein Vollbild-Spinner erscheint dabei nicht.
- Die Fahrterkennung geht auf „steht“, und GPS-Updates führen die alten Werte nicht mehr neu zusammen.
- Der nächste echte Zyklus hebt den Zustand sofort auf und startet die Frist neu.

Die Meldung gilt nur, solange die Messwert-Quelle läuft: Eine beendete Quelle (Verbindungsverlust, Fehler) meldet das auf ihrem
eigenen Weg, und `isStale` endet mit der Verbindung.

### Tests

+19 JVM-Tests und +2 Instrumentation-Tests (ein Ende-zu-Ende-Test mit echter 10-s-Wartezeit: Kacheln werden „--“, Band erscheint,
kein Spinner). Neunzehn bewusst eingebaute Fehler (Wächter entfernt) wurden erkannt; drei überlebten zunächst (Zurücksetzen der
Hysterese beim Sitzungsstart, Aufheben des „veraltet“-Zustands durch einen frischen Zyklus, Rücksetzen von `isStale` im
Reconnect-Zweig) und bekamen je einen Test. Ein bestehender Test („GPS-Wiederholungen schalten den Grün-Timer nicht weiter“) prüfte
den Mechanismus über genau die unbegrenzten Wiederholungen, die B29 jetzt beendet; er speist sie nun direkt ein und behält so die
zweite Verteidigung im ViewModel unter Test.

### Bekannte Grenzen

- Die Schwellen 5/3 km/h und die 10 s sind begründete Annahmen, nicht an einem Fahrzeug gemessen.
- Fährt das Fahrzeug bei „steht“-Meldung der Pipeline weiter (z. B. Zündung aus im Rollen), zeigt das Hauptmenü wieder — gewollt.

## Version 1.24.2 (versionCode 84)

Stabilität der Verbindung (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B2, B3, B5).

### „Trennen“ bleibt getrennt

Bisher kannte die App keinen Unterschied zwischen „Verbindung verloren“ und „Nutzer hat getrennt“. Wer während einer
laufenden Wiederverbindung (bis zu 48 s Wartezeit pro Versuch) in der Benachrichtigung auf **Trennen** tippte, bekam die
Verbindung beim nächsten Versuch zurück — samt neu gestartetem Dienst und Benachrichtigung. Jetzt zählt das Repository
Nutzer-Trennungen (`userDisconnectCount`; „Trennen“ in der Benachrichtigung, in den Einstellungen und „Beenden“ rufen
`disconnectByUser()`), und die Wiederverbindung bricht ab:

- **sofort**, wenn sie gerade wartet (die Wartezeit endet vorzeitig),
- vor jedem Versuch,
- und nach einem Versuch, der währenddessen fertig wurde — dann wird weder der Dienst gestartet noch „verbunden“ gemeldet.

Das Dashboard geht dabei sauber auf „getrennt“, ohne Spinner und ohne den Fehler eines früheren Versuchs. Auch ein Lesefehler, der
nur **durch** das Trennen entsteht (der Socket wird geschlossen, ein laufendes Lesen scheitert), löst keinen Reconnect mehr aus —
weder beim Messen noch beim Auslesen der Fehlercodes. Eine Trennung **vor** einer späteren Aufforderung unterdrückt diese nicht:
reißt die Verbindung später wirklich ab, wird weiterhin wiederverbunden.

### Ein Reconnect reißt keine frische Verbindung mehr ab

Die Wiederverbindung prüfte „schon verbunden?“ außerhalb der Sperre des Repositories. Wurde in diesem Fenster (so lang wie ein
laufendes manuelles Verbinden) eine Verbindung hergestellt, schloss der wartende automatische Versuch sie sofort wieder und
baute neu auf. Die Prüfung läuft jetzt innerhalb der Sperre: `reconnect()` tut nichts, wenn schon verbunden ist, und der
Auto-Connect beim Start sowie die Schleife nach einem Kaltstart nutzen das neue `connectIfDisconnected()`. Das manuelle
„Verbinden“ bleibt bewusst unbedingt — der Nutzer darf den Adapter wechseln.

### Ein abgebrochener oder toter Verbindungsaufbau gilt nicht mehr als „verbunden“

Die Suche nach den vom Steuergerät unterstützten Messwerten verschluckte **jede** Ausnahme. Wurde der Aufrufer dabei abgebrochen
(z. B. Antippen von „Trennen“ oder Verlassen der App während des Verbindens), kam `connect()` trotzdem „verbunden“ zurück. Riss
der Link währenddessen ab, galt eine bereits tote Verbindung als aufgebaut. Abbruch und `ConnectionLost` werden jetzt
weitergereicht; die Verbindung wird dabei geschlossen. Alles andere (stille Bereiche, unbekannte Antworten) bleibt tolerant.

### Tests

+19 JVM-Tests; die Instrumentation-Tests bleiben bei 263 (`ObdForegroundServiceTest` und die Stubs der übrigen wurden auf die neue Repository-API angepasst). Achtzehn bewusst eingebaute Fehler (Wächter entfernt) wurden jeweils von einem
Test erkannt; einer überlebte zunächst (die Rundenanfangs-Prüfung, redundant zur Schleifenprüfung außer im „kein Gerät“-Fall) und
bekam daraufhin einen eigenen Test. Zwei bestehende Tests, die das alte Verhalten festschrieben, wurden angepasst: „reconnect
schließt die erste Verbindung“ (jetzt: nach einem verlorenen Link) und die Auto-Connect-Tests (jetzt `connectIfDisconnected`).

### Bekannte Grenzen

- Ein Nutzer-Trennen, das **genau zwischen** der Prüfung nach einem erfolgreichen Versuch und dem Dienst-Start eintrifft, kann den Dienst
  kurz neu starten (Mikrosekunden-Fenster); die darauf folgende Trennung beendet ihn wieder.
- Ein Verbindungsaufbau hat weiterhin kein Zeitlimit (B6 im Backlog): „Trennen“ wartet, bis ein laufender Versuch endet.

## Version 1.24.1 (versionCode 83)

Ehrlichere Fehleranzeige und Schutz vor einer Absturzschleife (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B15, B18, B19, B25).

### Keine falsche Entwarnung mehr

- **Fehlermeldung ohne Text.** Die Fehlercode-Seite und die Verbindungsfehler in den Einstellungen speicherten nur `e.message`.
  Hatte eine Ausnahme keine Meldung (`null`), sah die Oberfläche das als „kein Fehler“ — die Seite zeigte dann das grüne
  „Keine Fehlercodes vorhanden“, obwohl das Lesen gescheitert war. Alle Fehlerzustände (Fehlercodes, Freeze-Frame, FIN,
  Verbindung in den Einstellungen) laufen jetzt über den `ObdErrorMapper`, der **immer** einen Text liefert.
- **Lokalisierte Gründe.** Bekannte Ursachen erscheinen in der Sprache der App statt als englischer Roh-Text. Neu:
  „Verbindung zum Adapter fehlgeschlagen.“ und „Adapter nicht gefunden. Ist er gekoppelt und eingeschaltet?“. Unbekannte
  Ausnahmen zeigen weiter ihre technische Meldung (oder den Klassennamen) — fürs Fehlersuchen am Fahrzeug nützlicher als ein
  nichtssagendes „Unbekannter Fehler“.
- **Freeze-Frame und FIN ohne Verbindung.** Beide Seiten sagten „nicht verfügbar“, als hätte das Fahrzeug nichts geliefert;
  es war aber gar nicht gefragt worden. Jetzt steht dort „Nicht verbunden“, und es wird nichts gelesen. Die Seiten laden
  **von selbst**, sobald die Verbindung steht (vorher half nur das erneute Öffnen), und leeren sich beim Abbruch. Ein Lesevorgang,
  der erst nach dem Abbruch fertig wird, überschreibt nichts mehr.

### Der Grund eines Verbindungsfehlers ist sichtbar

Bisher war der rote Punkt am Bluetooth-Symbol das einzige Zeichen, dass etwas schiefging — nicht, **was**. Das Dashboard-Band
„Vorschau · nicht verbunden“ nennt jetzt den Grund darunter (z. B. „Verbindung dauerhaft verloren.“, „Bluetooth ist
deaktiviert.“, „Adapter antwortet nicht.“). Läuft gerade ein neuer Verbindungsversuch, bleibt das Band neutral, damit es nicht
dem pulsierenden Punkt widerspricht. Zusätzlich schreibt die App jeden fehlgeschlagenen Reconnect-Versuch mit seiner
Ursache ins App-Log (bisher nur das Endergebnis).

### Beschädigte Einstellungsdatei führt nicht mehr zur Absturzschleife

Wäre die Einstellungsdatei (DataStore) beschädigt, hätte schon das Lesen des Farbschemas beim Start eine Ausnahme geworfen —
bei **jedem** Start, bis die App-Daten gelöscht werden. Jetzt wird eine beschädigte Datei durch leere Einstellungen ersetzt
(alle Standardwerte), und ein E/A-Fehler beim Lesen liefert ebenfalls die Standardwerte. Die Einstellungen gehen in diesem
Fall verloren; das ist der kleinere Schaden. (Auslöser sind in der Praxis extrem selten: das Schreiben ist atomar.)

### Tests

+32 JVM-Tests und +11 Instrumentation-Tests. Elf bewusst eingebaute Fehler (Wächter entfernt) wurden jeweils von einem Test
erkannt. Die Verdrahtung des Handlers im echten `Context.dataStore` (eine Zeile) lässt sich nicht ohne die echte
Einstellungsdatei testen und ist daher nur durch den Test des Handlers selbst abgedeckt.

## Version 1.24.0 (versionCode 82)

Robustheit der Aufzeichnung und automatische Aufbewahrung (QS-Bericht `<intern>/qa/2026-10-04-qa-report.md`, Befunde B13, B14, B16, B17).

### Die Live-Anzeige überlebt Datenbankfehler

Bisher beendete **jeder** Datenbankfehler beim Anlegen der Fahrt oder beim Schreiben der Messwerte (Speicher voll, Datenbank
gesperrt) die gesamte Anzeige mit einer Fehlermeldung — obwohl das Aufzeichnen nur Beiwerk ist. Jetzt läuft die Messung
weiter; der Fehler wird einmal je Sitzung im App-Log vermerkt („Recording failed …“) und an den Crash-Reporter gemeldet, nicht
bei jedem Zyklus (ein Fehler mit 2 Hz würde sonst das ebenfalls betroffene Log fluten). Auch `AppLogRepository.log()` wirft
nicht mehr in den Aufrufer: eine Protokollzeile konnte über Verbindungs-, Wetter- und Messpfade den ganzen Prozess beenden.

### Keine Geisterfahrten mehr

- **Abbruch beim Anlegen einer Fahrt.** Wurde die Verbindung genau dann getrennt (oder eine Kachel umbelegt), während die
  Fahrt angelegt wurde, ging die Fahrt-Id verloren: eine leere Fahrt blieb für immer als „aktiv“ geschützt und
  unlöschbar. Das Anlegen ist jetzt abbruchsicher; wird der Aufrufer währenddessen abgebrochen, verwirft die App die leere
  Fahrt wieder, und ein bereits abgebrochener Aufrufer legt gar keine an.
- **„Nur Fahrten mit DTCs speichern“.** Meldet das Fahrzeug keine Fehlercodes, wurde die Fahrt trotzdem angelegt,
  aufgezeichnet und erst am Ende verworfen. Jetzt entsteht sie gar nicht — keine unnötige Schreiblast, und ein App-Absturz
  mittendrin hinterlässt keine DTC-freie Fahrt entgegen der Einstellung.

### Aufbewahrung beim App-Start — Verhaltensänderung

Das Löschen alter Daten lief bisher nur, wenn man **Verlauf** bzw. **App-Logs** öffnete. Es läuft jetzt **einmal bei jedem
App-Start**, im Hintergrund:

- Fahrten, die älter als **90 Tage** sind, werden gelöscht (in kleinen Blöcken; eine laufende Fahrt wird nie angefasst).
- App-Log-Zeilen älter als **30 Tage** werden gelöscht, und das Log wird auf die neuesten **1000 Zeilen** begrenzt — das war
  bisher nur das Anzeige-Limit, die Tabelle wuchs weiter.

Das geschieht **ohne Rückfrage und ohne „Rückgängig“**. Wer Fahrten länger als 90 Tage braucht, exportiert sie vorher als CSV
(Verlauf → Teilen). Gelöscht wird nur lokal, nie im Fahrzeug. Ein Fehler in einem Schritt stoppt die anderen nicht und steht
im App-Log. Die Fristen stehen jetzt in der README.

### Tests

16 neue JVM-Tests (Aufbewahrung, Abbruchsicherheit von `startSession`, Aufzeichnungsfehler in der Pipeline, `log()`) und 3 neue
Datenbank-Tests auf dem Gerät. Sechs bewusst eingebaute Fehler (Wächter entfernt) wurden jeweils von einem Test erkannt.

### Bekannte Grenze

Der Altersschnitt hängt an der Geräteuhr: stellt man sie weit vor, löscht der nächste Start entsprechend viele Fahrten.

## Version 1.23.2 (versionCode 81)

Weitere Fehlerbehebungen aus der Qualitätssicherung (Bericht: `<intern>/qa/2026-10-04-qa-report.md`, Befunde A4–A6).

### Behoben

- **Verbindungsabbruch beim Auslesen der Fehlercodes wurde still verschluckt.** Antwortet das Steuergerät auf
  `03`/`07` nicht rechtzeitig, trennt die App den Adapter bewusst (ein später Rest der Antwort würde sonst den
  nächsten Befehl verfälschen). Danach zeigte das Dashboard „getrennt“, aber es folgte **kein** neuer Verbindungs-
  versuch — nur ein Verbindungsverlust beim Messen löste ihn aus. Das Auslesen läuft bei jedem Verbinden **und bei
  jedem Wechsel einer Kachel**; ein langsames Steuergerät konnte die Verbindung also schon beim Umbelegen kappen.
  Jetzt stößt die Pipeline in diesem Fall den Reconnect an, beendet die Sitzung sauber und schreibt die Warnung ins
  App-Log (auch wenn die Sitzung gerade abgebrochen wird). Ein Lesefehler bei bestehender Verbindung ändert nichts.
  Außerdem trennt `readDtcs()` jetzt auch bei einem Verbindungsverlust (wie das Messen und Freeze-Frame) und lässt
  keinen toten Adapter als „verbunden“ stehen.
- **Schreibfehler am Adapter umgingen den Reconnect.** Schloss der Adapter (oder das Funkmodul) die Verbindung,
  während die App pausierte, scheiterte der nächste Schreibzugriff mit einer rohen `IOException`: kein
  Reconnect, die Anzeige blieb „verbunden“, die Sitzung endete mit einer Fehlermeldung im Klartext. Ein
  Schreib- oder Flush-Fehler gilt jetzt wie ein Lesefehler als Verbindungsverlust.
- **Die Fahrgestellnummer war der rohe Adaptertext.** Die Antwort auf Modus 09 wurde unverändert als „FIN“
  gespeichert und angezeigt — ein Hexdump (`49 02 01 57 …`) oder bei Fahrzeugen ohne Modus 09 (viele Motorräder)
  „NO DATA“; so stand es in jeder Fahrt des Verlaufs. Neu dekodiert ein `VinDecoder` die Antwort: CAN mit mehreren
  Frames (Längenzeile, `0:`/`1:`/`2:`), K-Line/J1850 mit Kopf und Auffüllung je Zeile, ohne Leerzeichen, mit
  vorangestelltem „SEARCHING...“ oder „BUS INIT: OK“, in Kleinbuchstaben und doppelt von zwei Steuergeräten. Ergibt
  die Antwort keine 17 Zeichen (oder ist sie ein Fehlertext), ist die FIN unbekannt — nie mehr ein Hexdump.
  Bereits gespeicherte Fahrten behalten ihren Rohwert in der Datenbank (keine Migration); der Verlauf zeigt für sie
  „FIN unbekannt“, nur echte FINs werden angezeigt.

### Tests

24 neue JVM-Tests (VinDecoder mit den realen Antwortformen, Schreib-/Flush-Fehler, Verbindungsverlust in
`readDtcs()`, Reconnect-Signal und Log der Pipeline) und 1 neuer Instrumentation-Test (Verlauf mit altem Rohwert).
Die bisherigen Verlaufs-Tests nutzen jetzt gültige 17-stellige FINs.

### Bekannte Grenzen

Die Dekodierung ist gegen die in ISO 15765-4/SAE J1979 beschriebenen Antwortformen getestet, **nicht** gegen einen
echten Adapter — ob Ihr Fahrzeug eine FIN liefert, zeigt erst eine Fahrt (viele Motorräder kennen Modus 09 nicht;
dann bleibt „Kein VIN verfügbar“, ohne Fehler). Offen bleiben u. a. der Freeze-Frame-Frame-Byte und das
Anzahl-Byte der Fehlercodes auf CAN (beides braucht eine echte Antwort) — siehe Backlog im QS-Bericht.

## Version 1.23.1 (versionCode 80)

Fehlerbehebungen aus der Qualitätssicherung über den gesamten Code (Bericht: `<intern>/qa/2026-10-04-qa-report.md`).

### Behoben

- **Absturz auf der DTC-Seite.** Steht ein Fehlercode im Auslesen sowohl als bestätigt (Modus 03) als auch als
  ausstehend (Modus 07) — typisch für einen bleibenden Fehler — oder melden zwei Steuergeräte denselben Code, stürzte
  die Seite „Aktuell" ab (doppelter Listen-Schlüssel). Jetzt steht jeder Code genau einmal da; bestätigt gewinnt
  vor ausstehend.
- **Freeze-Frame-Seite zeigte nur einen Fehler.** Bei Werten mit der Einheit „%“ (Motorlast, Gaspedal, Kraftstoff-
  Trims, Tankfüllung) wurde die Einheit als Formatzeichen gelesen und das Auslesen brach ab — samt der Werte, die
  davor gelesen waren. Die Einheit wird jetzt getrennt angehängt.
- **Dauerhafte Sperre durch die Benachrichtigungs-Berechtigung (Android 13+).** Lehnte man „Benachrichtigungen"
  zweimal ab, blieb die App für immer auf dem Berechtigungs-Bildschirm: Android zeigt den Dialog dann nicht mehr,
  und die App bot keinen anderen Weg. Jetzt sperren nur noch die Bluetooth-Berechtigungen; die Benachrichtigung wird
  weiter mit angefragt, blockiert aber nichts (der Vordergrunddienst läuft auch ohne sie, nur seine Anzeige fehlt).
  Der Bildschirm hat außerdem einen Knopf **„App-Einstellungen öffnen"** und einen Hinweis dazu; beide Knöpfe sind
  56 dp hoch, der Inhalt scrollt im Querformat und bei großer Schrift.

### Tests

17 Prüfungen in fünf Instrumentation-Testklassen (`ThemePickerItemTest`, `LiveValueTileTest`, `DashboardScreenTest`,
`SlotPickerSheetTest`, `BottomNavTest`) nutzten Kotlins `assert()` — das ist auf Android wirkungslos
(`Class.desiredAssertionStatus()` liefert dort immer `false`), die Prüfungen liefen nie. Sie sind jetzt
JUnit-Assertions; eine bewusst umgedrehte Erwartung schlägt auf dem Gerät nun fehl. Neu: Tests für das
Zusammenführen der Codes, die „%"-Einheit, die Aufteilung Pflicht/optional der Berechtigungen und den
Sperrbildschirm samt Einstellungs-Intent.

### Nicht Teil dieses Releases

Aus dem Bericht bleiben u. a. die rohe FIN-Anzeige (Modus 09), der stille Verbindungsabbruch nach einem Zeitüberlauf
beim Auslesen der Fehlercodes und der Schreibfehler am Adapter offen — sie stehen als Backlog im Bericht.
Befunde, die ein echtes Fahrzeug brauchen (Frame-Byte der Freeze-Frame-Antwort, Anzahl-Byte der Fehlercodes auf
CAN), sind nicht angefasst.

## Version 1.23.0 (versionCode 79)

### Lokale Fehlerhistorie

Die App merkt sich jetzt, welche Fehlercodes (DTCs) das Fahrzeug gemeldet hat und wann — auch nachdem es
sie nicht mehr meldet und ohne Verbindung. Auf der DTC-Seite wechselst du mit **Aktuell | Historie**:
„Aktuell" ist die Live-Liste wie bisher, „Historie" listet alle aufgezeichneten Codes mit Beschreibung,
„Erstmals … · Zuletzt …" und den Markierungen „Aktiv" (der Code stand im letzten erfolgreichen Auslesen,
bei bestehender Verbindung) und „Ausstehend" (zuletzt nur als pending gesehen). Aufgezeichnet wird passiv
bei jedem Verbinden sowie beim Öffnen und Aktualisieren der DTC-Seite; die Historie hält höchstens 200
Codes (das älteste fliegt raus — Schutz vor Phantomcodes eines defekten Adapters).

Löschen wie im Verlauf: Papierkorb oder Wischen pro Eintrag ohne Rückfrage (10 Sekunden „Rückgängig"),
„Historie löschen" in der Kopfzeile mit Rückfrage. Gelöscht wird ausschließlich die lokale Aufzeichnung —
die App löscht nie den Fehlerspeicher im Fahrzeug und schreibt nie ins Fahrzeug. Ein Code, der im
Rückgängig-Fenster erneut gelesen wird, wird mitgelöscht und erscheint beim nächsten Auslesen wieder.

### „Nicht verbunden" statt falscher Entwarnung

Ohne Verbindung zeigte die DTC-Seite „Keine Fehlercodes vorhanden." — obwohl das Fahrzeug gar nicht
gefragt wurde. Jetzt steht dort „Nicht verbunden"; es wird nichts gelesen und nichts aufgezeichnet. Beim
Verbinden liest die Seite automatisch neu, beim Trennen räumt sie die veraltete Liste weg.

### Wichtig: Datenbank-Update

Dieses Update erweitert die Datenbank (Version 2 → 3, eine neue Tabelle `dtc_history`). Das geschieht
automatisch beim ersten Start; bestehende Fahrten, Messwerte und Logs bleiben erhalten (per Migrationstest
auf dem Gerät geprüft, auch die Kette von Version 1 aus). Es ist kein destruktiver Fallback eingerichtet:
Schlüge die Migration fehl, stürzte die App beim Start ab — die Daten blieben dabei unberührt (Room
migriert in einer Transaktion). Ein Zurück auf eine ältere App-Version ist nach dem Update voraussichtlich
nur mit gelöschten App-Daten möglich (nicht ausprobiert).

### Unter der Haube

`DtcHistoryDao` schreibt per `INSERT OR IGNORE` plus abgesichertem `UPDATE` in einer Transaktion — SQLite
auf API 26 ist Version 3.18, `UPSERT` gibt es erst ab 3.24. `DtcHistoryRepository.record()` ist „best
effort" (Fehler landen im App-Log, nie in der Pipeline). Die Beschreibung wird zur Anzeige per
`dtcDescription(code)` aufgelöst (aus dem `DtcParser` herausgezogen), nicht gespeichert. Die README
behauptete „DTC-Lesen & Löschen"; die App hat nie im Fahrzeug gelöscht — korrigiert.

### Tests

936 Unit-Tests (+41) und 244 Instrumentation-Tests (+23), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen; 0 Kotlin-Warnungen. Zwölf Mutationsprüfungen an der neuen Logik werden alle erkannt (eine
zeigte zunächst eine Testlücke, die geschlossen wurde). Nicht geprüft: ein echtes Fahrzeug (kein
bestromter Adapter) — das Aufzeichnen beim Verbinden ist nur mit Mocks getestet.

---

## Version 1.22.0 (versionCode 78)

### Verlauf: Löschen mit „Rückgängig", Wischen, laufende Fahrt geschützt

Fahrten im Verlauf lassen sich jetzt so löschen wie die App-Logs: Papierkorb **oder** Wischen nach links
löscht eine Fahrt ohne Rückfrage, eine Meldung „Fahrt gelöscht" bietet 10 Sekunden lang „Rückgängig" an.
Erst danach — oder sobald du die Seite verlässt — wird wirklich gelöscht. Neu ist „Alle löschen" in der
Kopfzeile: mit Rückfrage und ebenfalls mit „Rückgängig". Der Papierkorb bleibt immer sichtbar (56 dp,
handschuhtauglich), das Wischen ist nur ein Zusatz; es löst ab der halben Zeilenbreite oder bei
schnellem Schwung aus (Material-3-Verhalten, nicht einstellbar) — dafür gibt es das „Rückgängig".

Die Fahrt, die gerade aufgezeichnet wird, ist geschützt: Sie zeigt „Aufzeichnung läuft" statt des
Papierkorbs, lässt sich nicht wischen und bleibt bei „Alle löschen" erhalten. Bisher ließ sie sich
löschen — die nächste Speicherung scheiterte dann am Fremdschlüssel, und das Dashboard fiel auf „nicht
verbunden" zurück.

Gelöscht wird ausschließlich lokal — die App schreibt weiterhin nie ins Fahrzeug.

### Fahrten werden sauber beendet

Beim Trennen der Verbindung (und bei Slot-Wechsel oder App-Ende) lief der Abschluss der Fahrt in einer
bereits abgebrochenen Coroutine und wurde sofort abgewiesen: Die Fahrt bekam nie eine Endzeit, und „Nur
Fahrten mit DTCs speichern" konnte Fahrten ohne Fehlercodes in diesem Fall nicht verwerfen. Das stützt
sich auf Code-Analyse und einen Test, der vorher fehlschlug — im Feld habe ich es nicht beobachtet. Jetzt
läuft der Abschluss abbruchsicher durch; bereits gespeicherte Fahrten ändern sich nicht.

### Unter der Haube

`SwipeToDeleteRow` (Material3 `SwipeToDismissBox`, nur zum Zeilenende, Auslösung über `onDismiss`, nicht
über das deprecatete `confirmValueChange`), `HistoryViewModel` auf `UndoableDeletion` (die „Alle
löschen"-Menge ist der Schnappschuss der abgeschlossenen Fahrten beim Bestätigen — eine Fahrt, die im
Rückgängig-Fenster endet, wird nicht mitgerissen), `SessionRepository` mit `activeSessionId`,
`deleteSessions` (in Blöcken à 50 wegen SQLites 999-Variablen-Grenze auf API 26) und `discardSession`.

### Tests

895 Unit-Tests (+23) und 221 Instrumentation-Tests (+20), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen; 0 Kotlin-Warnungen. Sieben Mutationsprüfungen an der Kernlogik werden alle erkannt. Zwei
ältere Tests waren von der Geräteausrichtung abhängig (quer liegendes Telefon) und sind korrigiert.

---

## Version 1.21.0 (versionCode 77)

### Einstellungen: eine gruppierte Seite — „Dashboard konfigurieren" ist aufgegangen

Die Einstellungen sind jetzt eine einzige Seite in fünf Gruppen: **Verbindung**, **Dashboard & Anzeige**,
**Aufzeichnung**, **Fahrzeug** und **Info & Wartung**. Die eigene Seite „Dashboard konfigurieren" (ein
Regler und ein Schalter) gibt es nicht mehr: Drehzahl-Blinkgrenze und der dynamische Modus stehen jetzt
in „Dashboard & Anzeige", direkt bei Farbschema, Einheiten und Ganganzeige.

Die Unterseiten (Getriebe, Aufgezeichnete PIDs, Fahrzeuginfo, App-Logs, App-Info) öffnen sich über Zeilen
mit Kurzbeschreibung und Pfeil statt über nackte Textknöpfe. Jeder Schalter lässt sich über die ganze
Zeile bedienen, nicht nur über den kleinen Schieber; jede Zeile ist mindestens 64 dp hoch. Auf allen
Unterseiten bleibt der Haupt-Tab im Menü markiert (Einstellungen bzw. DTC). Die Segmente der
Farbschema- und Helligkeitswahl waren nur 40 dp hoch und sind jetzt 56 dp (handschuhtauglich).

### Cockpit-Farben vollständiger

Die drei Cockpit-Farbschemata (Blau, Orange, Grün) definierten mehrere Farbrollen nicht, die
Material-3-Komponenten benutzen — dort erschien M3-Violett bzw. -Grau (gewähltes Segment, Menü-Indikator,
Dialog, „Rückgängig"-Meldung). Jetzt tragen sie die Töne des jeweiligen Schemas; Kontrast und Farbton sind
per Test abgesichert, auf dem Gerät in Orange, Blau und Hell geprüft. Noch nicht angepasst: die
Log-Stufen-Chips in den App-Logs und die feinen Linien zwischen den Dashboard-Kacheln — sie zeigen weiter
die M3-Standardfarben und folgen separat.

### Unter der Haube

`parentTab(route)` bestimmt für jede Unterseite den markierten Tab; `SettingsGroupHeader`,
`SettingsLinkRow` und `SettingsSwitchRow` ersetzen die wiederholten `ListItem`-Blöcke.
`RpmThresholdSection` ist nach `ui/settings/` umgezogen und wird vom `DisplaySettingsViewModel`
gespeist; `DashboardConfigScreen` und -`ViewModel` sind entfernt (samt der ungenutzten
`isConnected`-Eigenschaft). Die drei doppelten Zurück-Beschreibungen sind eine (`nav_back_desc`), die
App-Logs hatten bisher keine.

### Tests

872 Unit-Tests (+10) und 201 Instrumentation-Tests (+13), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen.

---

## Version 1.20.0 (versionCode 76)

### App-Logs: Löschen mit Rückfrage und „Rückgängig"

Das Papierkorb-Symbol in den App-Logs löschte bisher sofort und ohne Rückfrage. Jetzt fragt zuerst ein
Dialog nach („Alle Logs löschen?"). Nach dem Bestätigen verschwinden die Einträge sofort, und eine
Meldung „Logs gelöscht" bietet 10 Sekunden lang „Rückgängig" an. Erst danach — oder sobald du die Seite
verlässt — wird wirklich gelöscht. Neue Log-Zeilen, die in dieser Zeit entstehen, bleiben erhalten. Das
Symbol ist jetzt 56 dp groß (handschuhtauglich) und ausgegraut, solange nichts zu löschen da ist; die
leere Seite zeigt ein Symbol statt nur Text.

Gelöscht wird dabei ausschließlich lokal — die App schreibt weiterhin nie ins Fahrzeug.

### Unter der Haube

Die App-Logs sind der erste Anwender eines gemeinsamen Lösch-Bausteins; Verlauf und Fehlerhistorie
folgen. `UndoableDeletion` besitzt die eine Uhr (ausblenden, nach dem Fenster endgültig löschen,
rückgängig machen; nur der jeweils letzte Löschvorgang ist rückgängig-bar), die Snackbar zeigt nur
seinen Zustand — so laufen Meldung und echtes Löschen nie auseinander. Dazu kommen
`ConfirmDeleteDialog`, `EmptyState` und der `@ApplicationScope`, die app-weite Coroutine-Scope, die die
Projektdoku bisher als vorhanden beschrieb, die es aber nie gab. Ein Test am echten Datenbankfall zeigte,
dass gelöschte Zeilen nach dem Löschen kurz zurückflackern könnten (Room meldet Änderungen asynchron);
der Baustein hält sie deshalb noch 300 ms verborgen.

### Tests

862 Unit-Tests (+24) und 188 Instrumentation-Tests (+18), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen.

---

## Version 1.19.0 (versionCode 75)

### Verbindungs-Einstellungen als feste Auswahl

„Reconnect bei eingefrorenen Werten" und „Reconnect-Basisverzögerung" sind keine Zahlenfelder mehr,
sondern eine Auswahl aus festen Werten: 10 / 20 / 30 / 60 / 120 s bzw. 3 / 10 / 30 s. Die Segmente sind
56 dp hoch (handschuhtauglich), zeigen nur die Zahl und werden von Screenreadern als „20 Sekunden"
vorgelesen; bei großer Systemschrift bleiben die Zahlen auch auf schmalen Telefonen lesbar. Ein Vertippen
kann keinen unbrauchbaren Wert mehr erzeugen, und alle Optionen sind auf einen Blick sichtbar.

Unter der Basisverzögerung steht jetzt, was die Wahl bedeutet: die Wartezeiten vor den fünf
Reconnect-Versuchen, z. B. „Wartezeiten: 3 · 6 · 12 · 24 · 48 s (insgesamt 1:33 min)". Bei 30 s sind es
zusammen 15:30 min — das war aus dem alten Zahlenfeld nicht ablesbar.

Wichtig: Ein früher frei eingegebener Wert, der nicht in der Auswahl steht, gilt jetzt als der
nächstliegende Auswahlwert (bei Gleichstand der größere): 45 s wirkt als 60 s, 5 s als 3 s. Die Umdeutung
geschieht nur beim Lesen — gespeichert wird nichts um, eine Migration gibt es nicht. Wer die
Standardwerte (20 s und 3 s) nutzt, merkt keinen Unterschied.

### Tests

838 Unit-Tests (+18) und 170 Instrumentation-Tests (+10), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen. Beim Bau haben die Tests zwei Fehler im ersten Entwurf gefunden — Segmente nur 40 statt
56 dp hoch, und „120" lief bei Systemschrift 1,3 auf einem 320-dp-Telefon über — beide vor dem Release
behoben.

---

## Version 1.18.1 (versionCode 74)

### Slot-Picker öffnet in voller Höhe

Der Slot-Picker (Long-Press auf eine Kachel) öffnet jetzt immer in voller Höhe. Das halbhohe
Standardverhalten zeigte im Querformat anfangs nur etwa 3 Zeilen, im Hochformat etwa 8 — der Rest war
erst nach Hochziehen des Sheets erreichbar. Jetzt sind im Querformat 6 und im Hochformat rund 15 Zeilen
sofort sichtbar (Pixel 8 Pro, volle PID-Liste). Der Preis: die Kachel hinter dem Sheet bleibt nicht mehr
sichtbar. Geschlossen wird wie bisher per Wegwischen nach unten oder Tippen neben das Sheet.

### Build-Wartung (ohne Auswirkung auf die App)

Alle Kotlin-Warnungen beseitigt (Build-Skript, Unit-Tests, Instrumentation-Tests): die Room-Schema-Assets
nutzen die AGP-9-Schreibweise, die Compose-Tests die aktuelle v2-Test-Rule, die bewusst verwendete
`requestSingleUpdate`-API ist im Test passend unterdrückt. Das Release-Artefakt ist davon inhaltlich
unverändert.

### Tests

820 Unit-Tests unverändert, 160 Instrumentation-Tests (+1: neuer Querformat-Test für das volle Sheet),
alle grün; Lint unverändert bei 0 Fehlern, 26 Warnungen.

---

## Version 1.18.0 (versionCode 73)

### Neu: Leerlauf als grünes „N"

Steht das Fahrzeug und läuft der Motor, zeigt die Ganganzeige neben dem Drehzahlbalken jetzt ein
grünes „N" statt des „–" — wie die Leerlauf-Kontrollleuchte am Motorrad. Erkannt wird das aus
Stillstand (unter 2 km/h, bevorzugt die Fahrzeuggeschwindigkeit, GPS als Ersatz) und laufendem Motor
(ab 500 U/min). Ein angezeigtes „N" bleibt bis 4 km/h stehen, damit es nicht flackert; beim Anfahren
wird daraus „–", ab 8 km/h wieder der Gang.

Wichtig: Das Motorrad meldet keinen Leerlaufschalter. „N" bedeutet deshalb „steht, Motor läuft", also
Leerlauf **oder** gezogene Kupplung (an der Ampel nicht zu unterscheiden). Leerlauf im Rollen wird
nicht erkannt. Ohne Verbindung bleibt die Anzeige „–".

Das Grün ist in allen Farbschemata das feste Grün von Bluetooth-Punkt und Öl-Balken. Auf den dunklen
Cockpit-Schemata ist es besonders kontrastreich, im hellen Standard-Schema ebenfalls klar lesbar.

### Tests

820 Unit-Tests (+22) und 159 Instrumentation-Tests (+4), alle grün; Lint unverändert bei 0 Fehlern,
26 Warnungen. Die neue Logik ist zusätzlich durch gezielte Fehlerinjektion abgesichert: sieben
absichtlich eingebaute Fehler wurden jeweils von den dafür vorgesehenen Tests erkannt.

---

## Version 1.17.10 (versionCode 72)

### Kleinere APK und Aufräumarbeiten

- Die Release-APK ist durch Ressourcen-Shrinking rund 0,5 MB kleiner (6,2 → 5,7 MB, −8 %). Entfernt
  werden nur ungenutzte Bibliotheks-Ressourcen, keine eigenen der App.
- Interne Aufräumarbeiten ohne sichtbare Änderung: eine Compiler-Warnung im Vordergrunddienst
  behoben, der Launcher-Icon-Ordner verzichtet auf den überflüssigen `-v26`-Qualifier (minSdk ist
  26), zwei Lint-Fehlalarme bei den Gang-Texten gezielt unterdrückt (Lint-Warnungen 30 → 26).

### Test-Infrastruktur

Der seit v1.17.8 ignorierte Instrumentationstest für den Slot-Picker läuft wieder. Die Ursache war
nicht das vermutete Popup-Fenster-Problem, sondern ein nur halb ausgeklapptes Bottom Sheet: Zeilen
unterhalb der halben Höhe waren zwar komponiert, lagen aber außerhalb des Bildschirms. Der Test
klappt das Sheet jetzt vor dem Scrollen auf.

### Tests

798 Unit-Tests unverändert (0 Fehler), 155 Instrumentation-Tests alle grün (zuvor 154 + 1
ignoriert), Lint 0 Fehler, 26 Warnungen (zuvor 30).

---

## Version 1.17.9 (versionCode 71)

### Code-Cleanup

Die Einstellungsfelder „OBD-Watchdog-Timeout" und „Reconnect-Basisverzögerung" waren jeweils mit
identischem Code für Zwischenspeicher, Validierung und Anzeige nachgebaut. Jetzt teilen sich beide
eine gemeinsame Komponente — keine sichtbare Änderung, nur intern weniger Duplikation.

### Tests

798 Unit-Tests unverändert (0 Fehler), 155 Instrumentation-Tests unverändert (154 grün + 1 bewusst
markiert, s. v1.17.8), Lint unverändert bei 0 Fehlern, 30 Warnungen.

---

## Version 1.17.8 (versionCode 70)

### Backlog-Cleanup: fünf kleine UI/Code-Punkte

- Fehlende `@Preview` für `RpmThresholdSection` (Dashboard-Konfiguration) ergänzt.
- Kachel-Taps (`LiveValueTile`) zeigen jetzt einen Ripple-Effekt in der Akzentfarbe der Kachel statt
  keiner sichtbaren Rückmeldung.
- Sparklines mit nahezu flachem Werteverlauf spreizen die Skala minimal, statt als einzelner Strich
  am Kachelrand zu kleben.
- Interner Code-Aufräum bei den drei Cockpit-Farbschemata (keine sichtbare Änderung).
- Neues Einstellungsfeld **„Reconnect-Basisverzögerung"**: die Wartezeit vor dem ersten
  Wiederverbindungsversuch ist jetzt einstellbar (Standard weiterhin 3 s, jeder weitere Versuch
  verdoppelt sie wie bisher).

### Test-Infrastruktur

Bei der Umsetzung eine eigene Regression gefunden und behoben: das neue Einstellungsfeld hatte zwei
darunterliegende Schalter aus dem sichtbaren Bereich verdrängt. Zusätzlich zwei vorbestehende,
von dieser Änderung unabhängige Testfehler untersucht (per Vergleich gegen den unveränderten
vorherigen Stand bestätigt) — einer davon behoben (fehlendes Scrollen zu einer Listenzeile
außerhalb des initial sichtbaren Bereichs), der zweite tiefergehend analysiert (ein Compose/
Material3-Testartefakt bei Bottom Sheets) und bewusst als bekannt markiert statt weiter verzögert.

### Tests

798 Unit- (+10) und 155 Instrumentation-Tests (154 grün + 1 bewusst markiert, s.o.), Lint
unverändert bei 0 Fehlern, 30 Warnungen.

---

## Version 1.17.7 (versionCode 69)

### Neues App-Icon

Das generische Tacho-Symbol auf Teal weicht einem eigenen Drehzahl-Bogen (Blau→Orange, Nadel,
Zentrums-Punkt) auf Navy — angelehnt an den echten RPM-Balken im Dashboard. Die Debug-Version
bleibt zur Unterscheidung bei Amber.

### Tests

788 Unit- und 155 Instrumentation-Tests unverändert grün, Lint unverändert bei 0 Fehlern,
30 Warnungen.

---

## Version 1.17.6 (versionCode 68)

### Bildschirm sperrte sich im Dashboard ohne Verbindung

Der Bildschirm blieb bisher nur an, solange eine aktive Verbindung zum OBD2-Adapter bestand — ohne
Verbindung griff nach der eingestellten Zeit die normale Bildschirmsperre, auch wenn das Dashboard
sichtbar war. Bleibt jetzt an, solange das Dashboard offen ist, unabhängig vom Verbindungsstatus.
Andere Screens (Einstellungen, Verlauf, DTCs) sperren weiterhin normal.

### Tests

788 Unit- und 155 Instrumentation-Tests grün, Lint unverändert bei 0 Fehlern, 30 Warnungen.

---

## Version 1.17.5 (versionCode 67)

### Neuer Beenden-Button im Hauptmenü

Rechts neben „Einstellungen" gibt es jetzt einen fünften Menüpunkt zum vollständigen Beenden der
App: Verbindung zum OBD2-Adapter trennen, Hintergrunddienst stoppen, App schließen — mit
Sicherheitsabfrage, damit ein versehentlicher Treffer mit Handschuhen auf holpriger Strecke nicht
gleich die App beendet.

### Tests

788 Unit- und 155 Instrumentation-Tests grün (vorher 786 / 152). Lint unverändert bei 0 Fehlern,
30 Warnungen.

---

## Version 1.17.4 (versionCode 66)

Zwei kleine Robustheits-Fixes, gefunden bei einem routinemäßigen Code-Sweep — kein Feldbug.

### Möglicher Absturz bei fehlendem Netzwerk-Standortanbieter

Auf Geräten ohne registrierten Netzwerk-Standortanbieter (z. B. ohne Google Play Services) konnte
die aktive Standortanfrage für die Außentemperatur eine unbehandelte Exception auslösen — bei
jedem 60-Sekunden-Poll, sobald die Ambient-Statuszeile sichtbar ist. Jetzt abgefangen, wie der
bereits behandelte Berechtigungsfall.

### Öl-Temperatur-Balken vergaß seinen Aufwärm-Fortschritt bei Activity-Neustart

Erzeugte das System die App-Activity neu, während Verbindung und Prozess weiterliefen (z. B. durch
aggressives Speicher-Management mancher Hersteller, oder die Entwickleroption "Nicht im
Hintergrund behalten"), setzte sich der Grün-Zähler des Öl-Temperatur-Balkens unbemerkt zurück.
Der Fortschritt übersteht das jetzt.

### Tests

786 Unit-Tests grün (vorher 784), Lint unverändert bei 0 Fehlern, 30 Warnungen.

---

## Version 1.17.3 (versionCode 65)

Schließt den letzten offenen Punkt aus dem OBD-Watchdog-Fix (v1.17.0): ein
StateFlow-Reentrancy-Risiko im Reconnect-Pfad.

### Reconnect-Trigger konnte unter seltenen Timing-Bedingungen verloren gehen

Beim Verbindungsabbruch setzt die App intern zuerst einen Status-Wert auf
"nicht verbunden" und meldet den Abbruch danach an die UI weiter, die daraufhin
den Reconnect anstößt. Auf manchen Geräten/Android-Versionen konnte dieser
Status-Wechsel die Meldung selbst noch abbrechen, bevor sie ankam — der
Reconnect-Versuch wäre dann stillschweigend ausgeblieben. Behoben durch einen
unabhängigen, gegen genau dieses Timing abgesicherten Signalweg.

784 JVM-Tests grün (unverändert in der Anzahl, ein neuer Test für genau diese
Race-Bedingung ersetzt keinen bestehenden), Lint unverändert 0 Fehler/30
Warnungen. Der Fix ist JVM-verifiziert; eine Verifikation gegen den realen
Bluetooth-Adapter bei einem echten Verbindungsabbruch steht noch aus (Adapter
war zum Zeitpunkt des Release nicht erreichbar).

---

## Version 1.17.2 (versionCode 64)

Zwei kleine, unabhängige UX-Anpassungen auf Nutzerwunsch.

### Kräftigeres Warngelb

Die Warnfarbe (Öl-Balken „wärmt sich auf", Kachel-Warnstatus, schwaches BLE-Signal, u. a.) ist jetzt
ein kräftiges Gelb (Tailwind Yellow 500, `#EAB308`) statt des vorherigen, etwas gedeckteren Amber
(`#F59E0B`) — besser lesbar bei Sonnenlicht.

### Volle Displayhelligkeit im Vordergrund

Die App setzt die Bildschirmhelligkeit jetzt automatisch auf 100 %, solange sie im Vordergrund ist,
und gibt beim Verlassen sofort wieder die System-Helligkeit frei — reines Fenster-Attribut, keine
zusätzliche Berechtigung nötig. Hilft bei direkter Sonneneinstrahlung auf dem Motorrad.

### Tests

783 Unit- und 152 Instrumentation-Tests grün (vorher 781 / 152). Lint unverändert bei 0 Fehlern,
30 Warnungen.

---

## Version 1.17.1 (versionCode 63)

Feldbug-Fix, einen Tag nach 1.17.0 gefunden: die neue Statuszeile mit Datum/Uhrzeit und
Außentemperatur zeigte auf echter Hardware nie eine Temperatur an, und der Text war beim Fahren
zu klein zum Lesen.

### Außentemperatur erschien nie

Ursache war `LocationManager.getLastKnownLocation()`: liefert ausschließlich einen bereits
gecachten Standort und fordert selbst nie aktiv einen neuen Fix an. Ohne eine andere App/Funktion,
die kürzlich einen Standort angefragt hatte (z. B. „Geschwindigkeit per GPS", standardmäßig aus),
blieb der Cache leer — die Berechtigung war erteilt und der Open-Meteo-Abruf funktionierte, nur
kam nie eine Koordinate an. Jetzt: Cache zuerst (unverändert schnell), bei leerem Cache je Provider
(GPS dann Netzwerk) ein aktiver `requestSingleUpdate()`-Fix mit 15-Sekunden-Timeout.

### Statuszeile beim Fahren unlesbar klein

Die Schriftgröße war bewusst auf die kleinste Textrolle im System gesetzt worden („sekundäre
Information, kein Live-Wert"). Auf echter Fahrt unlesbar. Jetzt deutlich größer (`titleLarge` statt
`labelSmall`, ca. 26sp statt 13sp effektiv) — weiterhin klar kleiner als die Sensor-Kacheln, aber
auf einen Blick lesbar.

### Tests

781 Unit- und 152 Instrumentation-Tests grün (vorher 778 / 152). Lint unverändert bei 0 Fehlern,
30 Warnungen.

---

## Version 1.17.0 (versionCode 62)

Bündelt drei fertige, unabhängig voneinander entwickelte Arbeitsblöcke: einen Zuverlässigkeits-Fix
und zwei neue Features.

### OBD-Watchdog: erzwungener Reconnect bei eingefrorenen Werten

Nach einer längeren Fahrt konnten die Live-Sensorwerte einfrieren, ohne dass die App das bemerkte
(GPS-Geschwindigkeit lief unbeeinflusst weiter, der Verbindungsstatus zeigte weiter „verbunden" —
nur ein Neustart half). Ursache war eine fehlende Eskalation bei wiederholten PID-Timeouts. Ein
neuer, in den Einstellungen konfigurierbarer Watchdog (Standard 20 s, mindestens 10 s) erzwingt
jetzt einen Reconnect, sobald der Adapter zu lange gar nicht oder nur unverwertbar antwortet; reines
NO DATA (z. B. Zündung aus) löst ihn nie aus.

### Simulierte Öltemperatur-Leiste

Ein schmaler Farbstreifen direkt unter der Drehzahl-Anzeige schätzt aus der Kühlmitteltemperatur
ab, ob das Motoröl wahrscheinlich noch kalt ist (Rot, ≤ 75 °C), sich aufwärmt (Gelb) oder
Betriebstemperatur erreicht hat (Grün: seit 10 Minuten ununterbrochen über 80 °C, mit Hysterese
gegen Thermostat-Pendeln zwischen 78–80 °C). Grau ohne Verbindung oder vor dem ersten Messwert.

### Datum, Uhrzeit und Außentemperatur während der Fahrt

Ist „Navigationsleiste beim Fahren ausblenden" an und das Fahrzeug in Bewegung, ersetzt eine
Statuszeile mit Datum/Uhrzeit und der Außentemperatur am aktuellen Standort das Hauptmenü — auf
jedem Screen, in exakt dessen Höhe. Temperaturquelle ist [Open-Meteo](https://open-meteo.com/)
(kostenlos, kein API-Key; Namensnennung und Lizenztext CC BY 4.0 je als eigener Link unter
App-Info), abgefragt einmal pro Minute und nur solange die Zeile sichtbar ist. Ein fehlgeschlagener
Abruf lässt den letzten Wert bis zu 30 Minuten stehen, statt die Anzeige sofort zu leeren.
Standortberechtigung (genau oder ungefähr) wird beim Einschalten des Schalters separat angefragt,
höchstens einmal pro Installation. Details: s. README, Abschnitt „Berechtigungen".

### Tests

778 Unit- und 152 Instrumentation-Tests grün (vorher 653 / 137).

---

## Version 1.16.15 (versionCode 61)

### Ganganzeige jetzt so groß wie die Kachel-Werte

Die Gang-Ziffer neben dem Drehzahlbalken ist jetzt optisch exakt genauso groß wie die
Sensorwerte in den Dashboard-Kacheln. Dafür wurde die Zeile des Drehzahlbalkens leicht höher
(72dp → 78dp) und die Ziffer-Box etwas breiter (32dp → 40dp).

### Tests

653 Unit- und 137 Instrumentation-Tests grün (unverändert).

---

## Version 1.16.14 (versionCode 60)

Bündelt alle Änderungen seit v1.16.13: ein sichtbarer UI-Fix plus zwei weitere interne
Test-Updates.

---

### Ganganzeige vergrößert

Die Gang-Ziffer neben dem Drehzahlbalken ist jetzt deutlich größer (45sp statt 40sp) — so groß wie
es die feste Anzeige-Box neben dem Balken zulässt, ohne den Balken selbst zu verändern.

### Weitere 29 Testabdeckungs-Lücken geschlossen

Nach v1.16.13 fand ein erneuter Vollsweep noch 6 komplett ungetestete und 23 teilgetestete
Dateien — alle einzeln geschlossen. Keine sichtbaren Verhaltensänderungen für Nutzer.

### Tests

653 Unit- und 137 Instrumentation-Tests grün (vorher 606 / 75).

---

## Version 1.16.13 (versionCode 59)

Wieder ein reines internes Test-Update — keine sichtbaren Änderungen für Nutzer.

---

### 24 Teillücken der Testabdeckung geschlossen

Nach dem letzten Sweep (v1.16.12) blieben 24 Dateien mit nur teilweiser Testabdeckung übrig —
alle einzeln, nacheinander bearbeitet: DTC-/PID-Parser-Fehlerfälle, Bluetooth-Verbindungsaufbau
(inkl. aller SecurityException-Pfade), Geräte-Scan, App-Logs, Einstellungen-Persistenz,
OBD-Repository-Lesepfade, CSV-Export, Standortberechtigungen, GPS-Geschwindigkeitsanbieter,
Drehzahlbalken-Schwellwertskalierung, Motortemperatur-Ableitung, PID-Auswahl-Logik,
Hintergrund-Standort-Eskalation, Fehlercode-Anzeige, Freeze-Frame-Anzeige, Lösch-Bestätigung im
Verlauf, Kachel-Statusfarben samt Long-Press (neues Testmuster für diese Geste), Sektions-Label
und der Vordergrunddienst-Fallback für ältere Android-Versionen.

### Tests

606 Unit- und 75 Instrumentation-Tests grün (vorher 483 / 59).

---

## Version 1.16.12 (versionCode 58)

Großes internes Test-Update — keine sichtbaren Änderungen für Nutzer, mit einer Ausnahme: einer
Doku-Korrektur, die kein Nutzerverhalten betrifft.

---

### Elf Testabdeckungs-Lücken geschlossen

Getriebe-Migration, Berechtigungsanfragen, Theme-Auswahl, Drehzahlbalken-Logik, Getriebe-
Einstellungen, Fahrt-Historie, Fahrzeug-Info, Logging-Konfiguration, Dashboard-Konfiguration,
App-Logs und die Theme-Auswahl haben jetzt automatisierte Tests. Dabei wurde ein echter Fehler im
Testaufbau selbst gefunden und behoben (ein zu alter Testdaten-Zeitstempel, der von der eigenen
90-Tage-Aufräumlogik sofort wieder gelöscht wurde) — kein Fehler in der App selbst.

### Doku-Korrektur: Dark Mode

„Dark Mode ist die einzige Realität" galt schon immer nur für die drei Cockpit-Farbschemata
(Blau/Amber/Grün) — das Default-Farbschema bietet weiterhin bewusst Hell/Dunkel/System zur Wahl.

### Tests

483 Unit- und 59 Instrumentation-Tests grün.

---

## Version 1.16.11 (versionCode 57)

Internes Test-Update — keine sichtbaren Änderungen für Nutzer.

---

### Testabdeckung für den Verbindungs-Dot ergänzt

Die Farblogik des Verbindungs-Status-Punkts ist jetzt vollständig durch Tests abgesichert.

### Tests

432 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.10 (versionCode 56)

Feinjustierung: Verbindungs-Dot sitzt jetzt direkt am Bluetooth-Symbol.

---

### Tests

426 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.9 (versionCode 55)

Feinjustierung: Verbindungs-Dot sitzt jetzt noch näher am Bluetooth-Symbol.

---

### Tests

426 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.8 (versionCode 54)

Verbindungs-Status-Punkt: klassische Ampelfarben und etwas mehr Abstand zur Ganganzeige.

---

### Verbindungs-Dot in Rot/Gelb/Grün

Der Punkt neben dem Bluetooth-Symbol zeigt den Verbindungsstatus jetzt in klassischer
Ampel-Farbgebung: Grün für verbunden, Gelb für „verbindet", Rot für einen Fehler. Der Punkt sitzt
außerdem etwas weiter von der Gang-Ziffer und näher am Bluetooth-Symbol.

### Tests

426 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.7 (versionCode 53)

Ganganzeige: weniger Wegspringen auf „–" beim Fahren, basierend auf Rückmeldung aus einer
Testfahrt.

---

### Ganganzeige hält den letzten Gang bei kurzen Aussetzern

Kupplung ziehen oder das Gas wegnehmen entkoppelt kurz die Motordrehzahl von der
Geschwindigkeit — die Ganganzeige sprang dabei bisher sofort auf „–" und musste sich danach
langsamer neu einpendeln, was sich auch beim Anfahren als Verzögerung bemerkbar machte. Die
Anzeige hält jetzt den zuletzt erkannten Gang, solange das Fahrzeug erkennbar weiterrollt, und
zeigt „–" erst wieder bei echtem Stillstand oder fehlendem GPS-Signal.

### Tests

422 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.6 (versionCode 52)

Fehlerbehebung: Die Ganganzeige nutzte bislang teilweise die Fahrzeug-Geschwindigkeit statt GPS.

---

### Ganganzeige nutzt jetzt ausschließlich GPS-Geschwindigkeit

Meldete das Fahrzeug selbst eine Geschwindigkeit über OBD2, hatte diese bisher Vorrang vor der
GPS-Geschwindigkeit — auch für die virtuelle Ganganzeige. Das widersprach der ursprünglichen
Design-Entscheidung: Die Ganganzeige soll ausschließlich auf GPS beruhen, da ihre
Toleranzschwellen (u. a. die Mindestgeschwindigkeit) auf die Eigenheiten von GPS-Messungen
abgestimmt sind. Die Ganganzeige verwendet jetzt in jedem Fall die GPS-Geschwindigkeit; liegt kein
GPS-Fix vor, bleibt der Gang „–“, unabhängig davon, ob das Fahrzeug selbst eine Geschwindigkeit
meldet. Die normale Geschwindigkeitsanzeige und Aufzeichnung sind von dieser Änderung nicht
betroffen — dort hat die Fahrzeug-Geschwindigkeit weiterhin bewusst Vorrang.

### Tests

414 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.5 (versionCode 51)

Robustheits- und Barrierefreiheits-Verbesserungen an der Ganganzeige und den Getriebe-Einstellungen.

---

### Warnung bei zu eng beieinanderliegenden Gangübersetzungen

Die Getriebe-Einstellungen zeigen jetzt einen Hinweis, wenn zwei eingetragene Gänge so nah
beieinander liegen, dass die Ganganzeige nicht mehr zuverlässig zwischen ihnen unterscheiden kann.
Die Werte bleiben trotzdem speicherbar — der Hinweis ist informativ, keine Sperre.

### Ganganzeige: Barrierefreiheit und Robustheit

Die Gang-Ziffer neben dem Drehzahlbalken hat jetzt eine Sprachausgabe-Beschreibung für TalkBack und
bleibt bei aktivierter Bedienungshilfe „Große Schrift" lesbar, statt in ihrer Box abgeschnitten zu
werden.

### Kleinere Robustheits-Fixes

Die Getriebe-Einstellungen lehnen jetzt auch „Infinity“ und „NaN“ als Eingabe ab. Ein
fehlgeschlagenes Speichern einer Getriebe-Einstellung stürzt die App nicht mehr ab, sondern wird
protokolliert.

### Tests

412 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.4 (versionCode 50)

Internes Code-Cleanup — keine sichtbaren Änderungen für Nutzer.

---

### Ungenutzte Composables entfernt, Lint-Funde behoben

`ActionButton` und `HairlineDivider` waren seit Monaten ohne eine einzige Verwendung im Code und
wurden entfernt. `SectionLabel` hatte ebenfalls keine Verwendung, ersetzt jetzt aber den
1:1-duplizierten Überschriften-Text über der Dashboard-Vorschau. Außerdem zwei
Lint-Hinweise (`ModifierParameter`) behoben, die eine falsche Reihenfolge von Compose-Parametern
bemängelten.

### Tests

406 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.3 (versionCode 49)

Testabdeckung und Vorschau-Bilder für die Getriebe-Einstellungen ergänzt — keine sichtbaren
Änderungen für Nutzer.

---

### Grenzwert-Tests für die Ganganzeige

Drei neue Tests für `determineGear()` decken die exakten Schwellwerte ab: die 8,0-km/h-Mindest-
geschwindigkeit sowie die 4%- und 6%-Toleranzgrenzen beim Ein- und Ausrasten eines Gangs.

### `@Preview` für die Getriebe-Einstellungen

Das Eingabefeld für Radumfang/Übersetzungen hat jetzt eine Vorschau für den gültigen und den
fehlerhaften Eingabezustand.

### Tests

406 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.2 (versionCode 48)

Ein verlorenes GPS-Signal zeigt nicht mehr dauerhaft die letzte bekannte Geschwindigkeit.

---

### GPS-Fix verfällt nach 2 Sekunden ohne Update

Verlor das Gerät den GPS-Empfang — etwa im Tunnel oder in der Tiefgarage — blieb die zuletzt
gemessene Geschwindigkeit unbegrenzt lange stehen, weil das Betriebssystem in diesem Fall weder
einen neuen Fix noch ein „Anbieter deaktiviert"-Signal liefert. Zusammen mit der virtuellen
Ganganzeige aus 1.16.0 konnte das im Stand einen falschen, aber überzeugend wirkenden Gang zeigen.
Jeder echte GPS-Fix startet jetzt einen 2-Sekunden-Timer neu; bleibt der nächste Fix aus, gilt die
Geschwindigkeit als unbekannt — genau wie bei fehlendem oder unplausiblem Signal.

### Tests

403 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.1 (versionCode 47)

Der Verbindungs-Status-Punkt zeigt jetzt auch einen eigenen Fehler-Zustand.

---

### StatusDot mit Failed-Zustand

Bisher kannte der pulsierende Status-Punkt neben dem Bluetooth-Symbol nur „verbunden" (grün
getönt) und „verbindet neu" (pulsierend). Ist die Verbindung endgültig gescheitert — kein Gerät
konfiguriert, Bluetooth deaktiviert, oder alle Wiederverbindungs-Versuche erschöpft — sah das
optisch identisch zu „noch nie verbunden" aus: kein Punkt, nur das nackte Bluetooth-Symbol. Jetzt
erscheint in diesem Fall ein roter Punkt, sodass ein stiller Verbindungsabbruch während der Fahrt
nicht mehr unbemerkt bleiben kann.

### Tests

401 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.16.0 (versionCode 46)

Neu: eine virtuelle Ganganzeige neben dem Drehzahlbalken.

---

### Virtuelle Ganganzeige

Das bisherige „rpm"-Textfeld rechts neben dem großen Drehzahl-Segmentbalken zeigt jetzt den
aktuell eingelegten Gang (1–6, oder „–" wenn nicht eindeutig bestimmbar) — errechnet aus
Motordrehzahl und GPS-Geschwindigkeit. Radumfang, Primär-/Sekundärübersetzung und die sechs
Getriebestufen sind in einem neuen Settings-Bereich „Getriebe" hinterlegt und editierbar (Defaults
passend zu einem 150/70-18-Hinterreifen und einem typischen 6-Gang-Motorradgetriebe).

Damit die Anzeige nicht an nah beieinanderliegenden Übersetzungen flackert, rastet ein Gang erst
bei deutlicher Übereinstimmung ein, bleibt danach aber stehen, solange er selbst noch plausibel
ist — unabhängig davon, ob ein Nachbar-Gang gerade knapp näher läge. Unterhalb von 8 km/h zeigt
die Anzeige bewusst „–", da GPS-Geschwindigkeit dort zu ungenau ist.

### Tests

397 Unit- und 42 Instrumentation-Tests grün.

---

## Version 1.15.2 (versionCode 45)

Die GPS-Geschwindigkeit aus 1.15.1 aktualisiert die Anzeige jetzt wirklich alle 200 ms — nicht
erst beim naechsten OBD-Zyklus.

---

### GPS-Wert wurde erst beim naechsten OBD-Zyklus sichtbar

Das gesenkte GPS-Intervall aus 1.15.1 (200 ms statt 1000 ms) kam bei der Anzeige nicht wie
erwartet an: `ReadingsPipeline` las die GPS-Geschwindigkeit nur als Momentaufnahme (`.value`)
innerhalb der OBD-Abfrage-Kette — ein neuer GPS-Fix zwischen zwei OBD-Zyklen (500 ms+) wurde
schlicht uebersprungen, bis der naechste OBD-Zyklus lief.

Die Aufzeichnung und das Sitzungsende bleiben unveraendert exklusiv am OBD-Takt haengen; ein
zweiter, unabhaengiger Strom aktualisiert nur die Anzeige, sobald ein neuer GPS-Fix eintrifft.
Ein GPS-Update loest dadurch nie zusaetzliche Aufzeichnungs-Zeilen aus und veraendert das
Sitzungsverhalten (Start, Ende, Fehlerbehandlung) nicht.

### Tests

368 Unit- und 40 Instrumentation-Tests gruen. Lint unveraendert bei 29 Warnungen.

---

## Version 1.15.1 (versionCode 44)

Drei Feinschliff-Fixes am Dashboard: schnellere GPS-Geschwindigkeit, ruhigere Sparklines,
mehr genutzter Platz im Querformat.

---

### GPS-Geschwindigkeit reagiert schneller

Die Geschwindigkeitsanzeige lief spürbar der echten Tachoanzeige hinterher. Ursache:
`AndroidLocationSpeedProvider` forderte Standort-Updates nur alle 1000 ms an. Das Intervall ist
jetzt 200 ms — die Anzeige folgt Beschleunigen/Bremsen deutlich direkter.

### Sparklines geglättet

Die Trendlinien in den Dashboard-Kacheln, besonders bei der Bordspannung, wirkten unruhig und
kaum lesbar. `Sparkline` glättet die Punkte jetzt vor der Darstellung über einen zentrierten
gleitenden Mittelwert (Fenstergröße 3, an den Rändern mit weniger Nachbarn). Die Skalierung
(Min/Max) rechnet auf den geglätteten Werten, nicht auf den Rohwerten.

### Mehr Platz im Querformat genutzt

Im Querformat blieb unterhalb der Sensor-Kacheln viel ungenutzter Raum, besonders bei
ausgeblendetem Hauptmenü während der Fahrt. Die Kachelhöhe im Querformat ist jetzt 200 dp statt
160 dp; auf kürzeren Bildschirmen schrumpft die Reihe weiterhin auf die verfügbare Höhe, genau
wie zuvor bei 160 dp.

### Tests

367 Unit- und 40 Instrumentation-Tests grün. Lint unverändert bei 29 Warnungen.

---

## Version 1.15.0 (versionCode 43)

Zwei Ergänzungen: das Dashboard zeigt jetzt einen pulsierenden Status-Punkt während des
Wiederverbindens, und die GPS-Geschwindigkeit läuft mit erteilter Berechtigung auch weiter,
wenn die App im Hintergrund ist.

---

### Connecting-Status auf dem Dashboard

`DashboardUiState.isReconnecting` wurde bisher berechnet, aber nirgends angezeigt — der
Status-Punkt neben dem Bluetooth-Symbol zeigte nur „verbunden" oder gar nichts. Jetzt pulsiert
er, solange die App eine gespeicherte Verbindung neu aufbaut (Kaltstart-Autoconnect oder die
Wiederverbindungs-Schleife nach einem Verbindungsabbruch) — das Symbol bleibt währenddessen
antippbar, man kann jederzeit zu den Einstellungen springen.

### GPS-Geschwindigkeit im Hintergrund

Bisher lieferte GPS nur Geschwindigkeit, solange das Dashboard sichtbar war — Android liefert
Standort-Updates an eine Komponente ohne sichtbare Activity nur, wenn
`ACCESS_BACKGROUND_LOCATION` erteilt ist und ein laufender Foreground Service den Typ `location`
anfordert. Beides ist jetzt der Fall: Der bestehende Foreground Service fordert den
zusätzlichen Typ an, wenn die Berechtigung vorliegt, und die Einstellungen eskalieren nach der
Fine/Coarse-Freigabe automatisch zur Hintergrund-Berechtigung (ein zweiter System-Dialog, den
Android getrennt von der ersten Anfrage verlangt). Lehnt der Nutzer ab, bleibt GPS-Geschwindigkeit
im Vordergrund weiter nutzbar; das automatische Nachfragen passiert nur einmal, nicht bei jedem
Besuch der Einstellungen.

Das galt anfangs nicht für jeden Verbindungsweg: Der manuelle „Verbinden"-Tap in den
Einstellungen startete den Foreground Service über eine eigene Codestelle, die den neuen
Berechtigungs-Typ zunächst nicht kannte — GPS im Hintergrund hätte für die meisten Verbindungen
gar nicht gegriffen. Beide Codestellen fragen jetzt dieselbe Entscheidung ab.

### Tests

361 Unit- und 40 Instrumentation-Tests grün. Lint unverändert bei 29 Warnungen.

---

## Version 1.14.1 (versionCode 42)

Die Freeze-Frame-Ansicht zeigt jetzt lokalisierte PID-Namen statt der englischen Bezeichner.

---

### Der Fehler

Seit 1.9.0 galt: `PidDefinition.name` ist der stabile, sprachunabhängige Bezeichner (Sortierung,
Logs), angezeigt wird ausschließlich `labelRes`. `ObdRepository.readFreezeFrame()` hielt sich
nicht daran — die Ergebnis-Map war nach `pid.name` geschlüsselt, und `FreezeFrameScreen` hat
diesen Schlüssel direkt als Text gerendert. Auf einem deutschen Gerät stand dort „Coolant Temp"
statt „Kühlmitteltemperatur", während der Rest der App übersetzt war.

Die Map ist jetzt nach `pid.id` geschlüsselt (z. B. „0105" statt „Coolant Temp"); die Auflösung
zum lokalisierten Label passiert über `PidRegistry` erst in der Composable — genau das Muster,
das `SensorCard` im Dashboard bereits für Live-Werte verwendet.

### Tests

Ein neuer `FreezeFrameScreenTest` deckt den Screen erstmals über einen Compose-UI-Test ab (gab
es vorher nicht). 346 Unit- und 38 Instrumentation-Tests grün, Lint unverändert bei 29 Warnungen.

---

## Version 1.14.0 (versionCode 41)

`targetSdk` von 35 auf 36. Die App erklärt sich damit für Android 16 zuständig.

---

### Was dabei zu prüfen war

Ein `targetSdk`-Sprung ist keine Zahl, sondern eine Zusage: Das System schaltet für die App alle
Verhaltensänderungen der neuen Version scharf. Vier davon betreffen diese App überhaupt.

**Edge-to-edge ohne Ausweg.** Android 16 entfernt das Opt-out `windowOptOutEdgeToEdgeEnforcement`.
Für diese App folgenlos: Die Durchsetzung gilt seit `targetSdk` 35, das Opt-out wurde nie
verwendet, und die Bildschirme kompensieren bereits über `statusBarsPadding()` im Dashboard und
`navigationBarsPadding()` in der unteren Navigation.

**Orientierung und Größenanpassung auf großen Bildschirmen.** Ab 600 dp ignoriert Android 16
`screenOrientation` und `resizableActivity` im Manifest. Die `MainActivity` deklariert beides
nicht und läuft ohnehin in beiden Orientierungen — keine Änderung.

**Predictive Back.** Für Apps mit `targetSdk` 36 sind die Systemanimationen des vorhergesagten
Zurück-Gestus standardmäßig aktiv. Die App führt keine eigene Zurück-Behandlung: Kein
`BackHandler`, kein `onBackPressed`, alle Rückwege laufen über `navController.popBackStack()`.
Damit greift das, was Compose Navigation mitbringt.

**Job-Kontingente und Broadcast-Reihenfolge.** Beides ohne Berührungspunkt — die App nutzt einen
Foreground Service, keinen `JobScheduler`, und versendet keine geordneten Broadcasts.

Lint meldet damit eine Warnung weniger: `OldTargetApi` ist erledigt.

### Was bewusst nicht Teil dieses Release ist

`MainActivity` ruft weiterhin kein `enableEdgeToEdge()`. Das wäre die ausdrückliche Fassung dessen,
was seit 1.8.0 ohnehin gilt, würde aber zugleich die Farbgebung der Systemleisten-Symbole ändern.
Eine sichtbare Änderung gehört nicht in einen Release, dessen Zweck die Prüfung von
Verhaltensänderungen ist.

---

## Version 1.13.0 (versionCode 40)

Die letzte ungetestete Stelle des GPS-Pfads bekommt eine Naht. An der App ändert sich nichts
Sichtbares.

---

### Warum das nötig war

`GpsSpeedSource` hing direkt am `LocationManager` des Frameworks, und der existiert im JVM-Test
nicht. Damit war ausgerechnet die Klasse ungeprüft, die den Wert überhaupt erst beschafft — in
einem Feature, das schon einmal zwei Releases lang tot war, ohne dass es jemand bemerkt hat.

### Die Naht

`LocationSpeedProvider` ist eine Schnittstelle mit zwei Methoden: „darf ich den Standort lesen"
und „melde mir Geschwindigkeiten in m/s, hier ist die Abmeldefunktion". `AndroidLocationSpeedProvider`
ist die einzige Klasse der App, die den `LocationManager` noch kennt — sie rechnet nicht, filtert
nicht und hält keinen Zustand. Was sich nicht prüfen lässt, enthält damit auch nichts zu Prüfendes.

Dieselbe Trennung leistet `ObdConnection` seit jeher für Bluetooth; die GPS-Seite zieht jetzt nach.

Bewusst in Metern pro Sekunde: Das ist die Einheit des Frameworks. Die Umrechnung in km/h ist
Logik und gehört damit in die getestete Klasse, nicht in die untestbare.

### Sechs neue Tests

Berechtigung fehlt, Registrierung scheitert, Umrechnung von 10 m/s auf 36 km/h, ein Fix ohne
Geschwindigkeit, unplausible Werte, und — der wichtigste — das Abmelden beim Ende der Sammlung.
Bliebe der Empfänger registriert, liefe der GPS-Empfänger weiter, nachdem das Dashboard längst
geschlossen ist.

Nebenbei enger geworden: Negative, unendliche und NaN-Werte werden jetzt an der Quelle zu `null`,
statt weiter oben aussortiert zu werden.

### Sonstiges

- 346 statt 340 Unit-Tests.

---

## Version 1.12.0 (versionCode 39)

Die Vorschau sagt jetzt, dass sie eine ist.

---

### Kacheln ohne Verbindung logen

Ohne OBD-Verbindung zeigte das Dashboard die Slot-Belegung mit dem Wert 0 — optisch nicht von
echten Messwerten zu unterscheiden. Genau diese Verwechslung stand am Anfang der Fehlersuche nach
der GPS-Geschwindigkeit: Der Eindruck, die App zeige ohne Verbindung eine Geschwindigkeit und
verliere sie beim Verbinden, kam von der Vorschau, nicht vom Fahrzeug.

Die Vorschau bleibt — sie zeigt die Belegung und macht das Layout begreifbar, bevor überhaupt
etwas verbunden ist. Aber sie gibt sich jetzt zu erkennen:

- Statt einer Zahl steht in jeder Kachel `--`, wie es die Drehzahlanzeige seit 1.9.1 schon tut.
- Die Akzentleiste ist gedämpft statt status-farbig. Ein grüner oder roter Balken über einem Wert,
  den kein Fahrzeug geliefert hat, wäre eine Aussage ohne Grundlage.
- Verlaufslinien bleiben aus, denn es gibt keinen Verlauf.
- Über dem Kachelraster steht ein schmales Band: „Vorschau · nicht verbunden".

Der Drehzahlbalken animiert weiterhin einmal beim Öffnen durch — das Band erklärt jetzt, was man
dabei sieht.

### Sonstiges

- Zwei neue Instrumentation-Tests (37 statt 35) für das Band und die `--`-Kacheln.

---

## Version 1.11.0 (versionCode 38)

Aufräumen unter der Haube. An der App ändert sich nichts Sichtbares.

---

### `DashboardViewModel` trug sieben Zuständigkeiten

427 Zeilen: Sitzungsschleife, Wiederverbindung mit wachsenden Wartezeiten, Auto-Connect beim
Start, GPS-Zusammenführung, Sparkline-Puffer, Steuerung des Foreground Service,
Sitzungsaufzeichnung. Die zugehörige Testdatei war mit über 1150 Zeilen fast ein Viertel des
gesamten Testcodes.

Wie teuer das ist, hat sich messbar gezeigt: Eine einzige geänderte Zeile im Messwert-Pfad — die
Fahrterkennung läuft seit 1.10.0 bei jedem Zyklus statt nur bei vorhandener Geschwindigkeit —
liess 18 Tests fallen, von denen keiner die Verbindung betraf. Der Produktivcode war korrekt; die
Tests hingen schlicht alle am selben Objekt.

### Zwei herausgelöste Kollaborateure

`ConnectionCoordinator` hält die Verbindung: Auto-Connect, Wiederverbindung mit den fünf
Wartestufen, Start und Stopp des Foreground Service, Protokollierung. Er meldet dem ViewModel
Ereignisse — `Attempting`, `Connected`, `Failed` — statt selbst in einen Zustand zu schreiben. Der
Rückweg ist bewusst ein Callback und kein Flow: Ein SharedFlow ohne Replay verwirft Ereignisse,
die vor dem ersten Sammler entstehen, und der Auto-Connect feuert sofort.

`ReadingsPipeline` hält den Messwert-Pfad: Auswahl der abzufragenden PIDs, Aufzeichnung der
Sitzung, Zusammenführung der Geschwindigkeitsquellen, Fahrterkennung. Auch sie meldet Ereignisse —
`Values`, `Idle`, `ConnectionLost`, `Failed`.

Geblieben ist im ViewModel, was Darstellung ist: Kachelbelegung, Sparkline-Puffer, Schwellwerte
und die Übersetzung beider Ereignisströme in einen Zustand. Aus 427 Zeilen wurden 213.

Keiner der beiden Teile besitzt einen eigenen Coroutine-Scope. Beide bekommen den des ViewModels
übergeben und sterben mit ihm — ein eigener Scope wäre eine zweite Lebensdauer, die jemand
aufräumen müsste.

### Was das für Tests bedeutet

Vierzehn neue Tests, und zwar solche, die vorher nicht möglich waren: `ConnectionCoordinatorTest`
braucht weder SessionRepository noch CrashReporter noch GPS, `ReadingsPipelineTest` weder
BluetoothAdapter noch Context noch Foreground Service. Eine Änderung am einen Pfad kann die Tests
des anderen nicht mehr umwerfen.

Die bestehenden ViewModel-Tests bleiben unverändert bestehen und prüfen weiterhin das
Zusammenspiel — sie bauen die Kollaborateure aus denselben Mocks zusammen, die sie schon vorher
übergeben haben.

### Ein Fund, den erst die Trennung sichtbar machte

Der Auslöser für die Wiederverbindung war ein `MutableSharedFlow` ohne Replay. Ein solcher Flow
verwirft, was emittiert wird, bevor der erste Sammler bereitsteht — und Auto-Connect und
Wiederverbindungs-Schleife werden in denselben Scope gestartet, ohne garantierte Reihenfolge.
Scheiterte der Auto-Connect, bevor die Schleife zu sammeln begann, ging die Aufforderung verloren
und die App blieb stumm getrennt, ohne einen einzigen Versuch.

Die Konstruktion stammt aus der Zeit vor dem Umbau; kein Test hatte sie je angefasst, weil sie im
ViewModel nicht isoliert erreichbar war. `replay = 1` schließt die Lücke. Es gibt genau einen
Sammler pro Instanz, also entsteht auch keine verspätete Doppelzustellung.

### Eine kleine Verhaltensänderung

Bei erfolgreichem Auto-Connect endete die Wiederverbindungs-Anzeige bisher erst mit dem ersten
Messwert, bei erfolgreicher Wiederverbindung dagegen sofort. Jetzt endet sie in beiden Fällen
sofort — die Verbindung steht ja.

### Sonstiges

- 340 statt 326 Unit-Tests.

---

## Version 1.10.2 (versionCode 37)

Die GPS-Geschwindigkeit aus 1.10.0 kam nie im Dashboard an. Dieses Release repariert das.

---

### Der Fehler

`gpsSpeedKmh` war ein `StateFlow`, den niemand gesammelt hat: Der Wert wurde ausschliesslich
ueber `.value` gelesen, und ein mit `SharingStarted.WhileSubscribed` geteilter Flow startet
seinen Upstream erst, wenn sich ein Sammler anmeldet. Ohne Sammler blieb `.value` fuer immer auf
dem Initialwert `null` stehen — `mergeGpsSpeed` bekam also nie eine Geschwindigkeit zu sehen und
gab die Messwerte unveraendert zurueck. Das Feature war damit von Anfang an tot, ohne dass ein
Test es bemerkt hat: Die vorhandenen Tests pruefen `mergeGpsSpeed` als reine Funktion, nicht den
Weg vom Empfaenger bis in die Oberflaeche.

Der Flow wird jetzt mit `SharingStarted.Eagerly` geteilt und ist damit tatsaechlich heiss. Damit
der GPS-Empfaenger trotzdem nur laeuft, solange der Schalter an ist, haengt ein `flatMapLatest`
auf der Praeferenz davor: Ist das Feature aus, wird `GpsSpeedSource.speedKmh` gar nicht erst
gesammelt und registriert keine Standort-Updates.

Zwei neue Tests decken jetzt den ganzen Weg ab — vom GPS-Wert bis in `uiState.readings`, und die
Gegenprobe mit ausgeschaltetem Schalter.

### Geschwindigkeit bleibt waehlbar

Sobald die PID-Discovery lief, filterte der Sensor-Picker auf die gemeldeten PIDs — die
Geschwindigkeit verschwand damit ausgerechnet bei den Fahrzeugen aus der Auswahl, fuer die das
GPS-Feature gebaut wurde. Bei eingeschaltetem GPS bleibt sie jetzt in der Liste.

### Ehrlicherer Platzhalter

Eine leere Geschwindigkeits-Kachel meldete „Vom Fahrzeug nicht unterstuetzt", auch wenn das GPS
eingeschaltet war und lediglich noch kein Fix vorlag. Dort steht jetzt „Warte auf GPS-Signal" —
eine Aussage ueber das Fahrzeug waere in diesem Zustand schlicht falsch.

### Hinweis zur Anzeige ohne Verbindung

Ohne OBD-Verbindung zeigt das Dashboard weiterhin Demo-Kacheln mit dem Wert 0, darunter eine fuer
die Geschwindigkeit. Das ist kein GPS-Wert: Die Zusammenfuehrung haengt am Messwert-Strom der
Verbindung und laeuft erst, wenn diese steht. Eine GPS-Anzeige auch ohne Fahrzeugverbindung waere
ein eigenes Feature.

### Sonstiges

- Vier neue Unit-Tests (326 statt 322).

---

## Version 1.10.1 (versionCode 36)

Ein Nachzügler aus dem Lint-Lauf gegen 1.10.0.

---

### Themed Icons

Den Adaptive Icons fehlte die `<monochrome>`-Ebene. Auf Android 13 und neuer färbt das System
App-Icons nach der Wallpaper-Palette ein, wenn der Nutzer themed icons aktiviert hat — Apps
ohne diese Ebene bleiben dann als bunte Fremdkörper zwischen lauter getönten Icons stehen.
`ic_launcher` und `ic_launcher_round` führen die Ebene jetzt, und zwar mit derselben Zeichnung
wie der Vordergrund: Das Symbol ist bereits einfarbig weiß, das System legt seine Tönung
darüber. Die Silhouette bleibt damit exakt die gewohnte.

Eine Einschränkung, die in der Natur der Sache liegt: Themed Icons verwerfen die
Hintergrundebene. Die farbliche Unterscheidung von Debug (amber) und Release (blaugrün) aus
1.8.1 greift dort also nicht — bei aktivierten themed icons sehen beide Installationen gleich
aus und sind nur am Namenszusatz „Debug" zu unterscheiden.

### Sonstiges

- Lint meldet damit 28 statt 30 Warnungen, weiterhin 0 Fehler.

---

## Version 1.10.0 (versionCode 35)

Geschwindigkeit per GPS, und ehrlichere Kacheln.

---

### Geschwindigkeit aus dem GPS

Viele Fahrzeuge liefern PID 010D nicht — bei Motorrädern ist das eher die Regel als die
Ausnahme, weil die Geschwindigkeit dort vom ABS-Steuergerät oder dem Kombiinstrument kommt und
gar nicht auf dem OBD2-Bus liegt. Ohne sie bleibt nicht nur die Kachel leer: Auch die
Fahrterkennung und damit das Ausblenden der Navigation während der Fahrt hängen daran.

- Neue `GpsSpeedSource` liest die Geschwindigkeit aus dem GPS-Fix (Framework-`LocationManager`,
  keine Play-Services-Abhängigkeit) und meldet sie sekündlich.
- Der Wert vom Fahrzeug hat immer Vorrang; GPS springt nur ein, wenn keiner ankommt oder er
  unbrauchbar ist. Die Kachel zeigt dann „GESCHW. (GPS)", die Quelle bleibt also sichtbar.
- Einzuschalten unter Einstellungen → Anzeige. Die Standortberechtigung wird **erst beim
  Einschalten** angefragt, nicht beim Start der App — wer die Funktion nicht braucht, wird nie
  danach gefragt.
- Die Fahrterkennung nutzt beide Quellen gleichermaßen. Fehlt die Geschwindigkeit ganz, gilt
  „steht", damit die Navigation nie dauerhaft ausgeblendet bleibt.

Grenze: Das GPS läuft nur, solange das Dashboard aktiv ist. Für die Aufzeichnung im Hintergrund
über den Foreground Service müsste der Service den Typ `location` führen und eine weitere
Berechtigung anfragen — das ist bewusst nicht Teil dieses Release.

### Kacheln sagen, warum sie leer sind

Eine Kachel ohne Messwert zeigte bisher immer den Hinweis auf die Belegung per Long-Press — auch
wenn der Slot belegt war und schlicht das Fahrzeug den Wert nicht liefert. Jetzt steht dort
„Vom Fahrzeug nicht unterstützt", sobald die PID-Discovery abgeschlossen ist und der zugewiesene
PID nicht in der gemeldeten Menge steht. Ohne Verbindung oder vor der Discovery bleibt es beim
neutralen Hinweis — eine Aussage über Unterstützung wäre dort nicht belegbar.

### Sonstiges

- Dreizehn neue Unit-Tests (322 statt 309) für die Zusammenführung der Geschwindigkeitsquellen,
  die Platzhalter-Logik und den GPS-Schalter in den Anzeigeeinstellungen.
- Die README-Zeile „Polling-Intervall" bei den benutzerseitigen Einstellungen ist entfallen: Eine
  solche Einstellung gab es nie, das Intervall liegt fest bei 500 ms.

---

## Version 1.9.1 (versionCode 34)

Zwei Nachbesserungen aus dem ersten Praxiseinsatz von 1.9.0.

---

### Sparkline hatte zu wenig Platz

In 1.9.0 teilten sich Sparkline und Wert eine Zeile. Bei vierstelligen Werten wie „3885" blieben
davon nur wenige dp für den Graphen übrig, und er lief optisch in die Ziffern hinein. Die
Sparkline liegt jetzt als eigenes Band über dem Wert und nutzt die volle Kachelbreite. Die
Kachel-Anatomie in `CLAUDE.md` ist entsprechend nachgezogen.

### Bordspannung war fälschlich rot

`pidTileStatus` stufte alles unter 11 V als kritisch ein — auch 0 V. Genau das liefert die
Anzeige aber, wenn der PID gar nicht beantwortet wird: Der Simulator kannte 0142 nicht, die
Kachel zeigte „0 V" und färbte sich alarmrot. Ein antwortendes Steuergerät hat immer Spannung,
0 V bedeutet also „keine Messung" und nicht „Batterie leer".

- `pidTileStatus` behandelt Werte ≤ 0 V wie fehlende Daten und lässt die Kachel neutral.
- Der ECU-Simulator meldet 0142 jetzt als unterstützt und liefert konstant 14.2 V, damit die
  Kachel im Simulatorbetrieb einen plausiblen Wert zeigt. PID 0x42 gehört dabei in den
  0140-Bereich (0x41–0x60), nicht in den 0120-Bereich — ohne das bleibt die Bordspannung in der
  Sensor-Auswahl unsichtbar, weil `availablePids` gegen die vom Steuergerät gemeldete Menge
  filtert. `buildBitmap` wirft jetzt, wenn ein PID nicht in seinen Bereich passt, statt ihn
  stillschweigend zu verschlucken.

### Verlaufslinien sichtbarer

Die Sparklines waren mit 2 dp zu dünn, um sie bei Tageslicht im Vorbeischauen zu erfassen. Sie
sind jetzt 4 dp stark mit runden Enden, unterlegt mit einem nach unten auslaufenden Verlauf
(32 % Deckkraft an der Linie, transparent am Boden), und ein Punkt markiert den jüngsten Wert —
ohne ihn liest sich die Kurve in beide Richtungen gleich. Das Band ist von 28 auf 48 dp
gewachsen.

### Drehzahlbalken in Segmenten

Der durchgehende Balken ist einer Segmentanzeige gewichen: 50 Stufen à 200 rpm über die volle
Breite. Die unbeleuchteten Segmente bleiben sichtbar, sodass die Skala auch bei 0 rpm lesbar ist
und die Position der Drehzahl im Band ohne Lesen der Zahl erfassbar wird. Segmente oberhalb des
Blink-Schwellwerts leuchten rot — wie die Schaltblitz-Skala eines Cockpit-Drehzahlmessers.

Vier neue Unit-Tests decken die Statusfarbe und den Simulator ab (309 statt 305).

---

## Version 1.9.0 (versionCode 33)

Dashboard-Layout: Die Kacheln sind wieder lesbar, und die Beschriftungen sprechen Deutsch.

---

### Kachel-Geometrie

Die Sensor-Kacheln dehnten sich über die gesamte Resthöhe des Bildschirms — gemessen rund
267 dp statt der 120 bis 140 dp, für die die Kachel-Anatomie in `CLAUDE.md` gedacht ist. Label
oben links und Wert unten rechts lagen dadurch so weit auseinander, dass die Zuordnung bei einem
halben Sekundenblick nicht mehr gelang.

- Feste Höhen: 170 dp im Hoch-, 160 dp im Querformat. Der verbleibende Platz bleibt frei, statt
  die Kacheln aufzublähen.
- Hochformat: zwei Spalten, zwei Reihen — der im Design-Profil vorgesehene Standard.
- Querformat: vier gleich breite Spalten nebeneinander statt drei mit einer gestapelten Spalte,
  in der eine halbe Kachel leer blieb.
- Sparkline und Wert teilen sich jetzt eine Zeile. Vorher lagen beide unten im selben Bereich,
  die Trendlinie lief hinter den Ziffern durch und schnitt quer durch die Einheit.
- Ein unbelegter Slot zeigt statt einer toten Fläche den Hinweis, dass ein langer Druck ihn
  belegt.

### Beschriftungen

- Kachel-Labels erscheinen in ALL-CAPS mit 0.12 em Letterspacing, wie im Profil vorgesehen.
- Die 19 PID-Namen kommen aus den String-Ressourcen und sind übersetzt: auf einem deutschen
  Gerät steht „KÜHLMITTEL" statt „Coolant Temp" über einer Navigation, die „Verlauf" und
  „Einstellungen" heißt. `PidDefinition.name` bleibt als stabiler, sprachunabhängiger
  Bezeichner für Sortierung, Logs und Freeze-Frame-Schlüssel erhalten.

### Kein Alarm beim Start

Die Demo-Animation lief beim Öffnen ohne Verbindung bis knapp 10000 rpm gegen den
Blink-Schwellwert: Der Kopfbalken wurde alarmrot und zeigte „9977 rpm", während die RPM-Kachel
darunter 0 anzeigte. Ohne Verbindung bleibt der Balken jetzt in der Primärfarbe, blinkt nicht
und zeigt „-- rpm" — die Bewegung bleibt als Lebenszeichen, gibt sich aber nicht als Messwert aus.

### Bekannte Lücke

Die Freeze-Frame-Ansicht zeigt weiterhin englische PID-Namen: `ObdRepository` nutzt
`PidDefinition.name` dort als Schlüssel der Ergebnis-Map. Das sauber zu lösen heißt, die Map auf
PID-IDs umzustellen und die Auflösung in die UI zu ziehen — ein eigener Schnitt.

---

## Version 1.8.1 (versionCode 32)

Debug- und Release-Build lassen sich jetzt parallel installieren.

---

Der ECU-Simulator erscheint nur in Debug-Builds als virtuelles Gerät „OBD Sim" in der
Geräteliste — im Release-Build fehlt der Eintrag. Weil beide Varianten bisher dieselbe
`applicationId` trugen, war zum Testen ohne Fahrzeug jedes Mal ein Deinstallieren nötig, und
damit gingen aufgezeichnete Fahrten und Logs verloren.

- Der Debug-Build trägt `applicationIdSuffix = ".debug"` und `versionNameSuffix = "-debug"`,
  läuft also als eigene App mit eigener Datenbank neben der Release-Version.
- Im Launcher heißt er **BOM Debug**: Das Label kommt jetzt aus `@string/app_label`, das die
  Debug-Quellen überschreiben.

Am ausgelieferten Release-Build ändert sich nichts — FileProvider und `SessionRepository`
leiteten ihre Authority ohnehin aus `applicationId` beziehungsweise `context.packageName` ab.

---

## Version 1.8.0 (versionCode 31)

Wartungs-Release: Build-Stack auf aktuellen Stand, Lint wieder scharf, Bluetooth-Berechtigungen
gehärtet und die Instrumentation-Tests nach über einem Jahr wieder grün.

---

### Toolchain

Der Compose-Stack lief seit 1.7.0 auf einem Build-Stack von Anfang 2025. Das war die Ursache
gleich mehrerer Altlasten und ist jetzt aufgelöst:

| Komponente | vorher | nachher |
|---|---|---|
| Android Gradle Plugin | 8.7.3 | 9.3.0 (built-in Kotlin) |
| Gradle | 9.2.1 | 9.5.0 |
| Kotlin | 2.0.21 | 2.4.10 |
| KSP | 2.0.21-1.0.27 | 2.3.11 |
| Hilt | 2.52 | 2.60.1 |
| Room | 2.6.1 | 2.8.5 |
| compileSdk | 35 | 36 |

Ab AGP 9 bringt das Android-Plugin Kotlin selbst mit — das separate `kotlin-android`-Plugin ist
entfallen, die Kotlin-Version wird im Root-Build per `buildscript`-Classpath gesetzt, und
`kotlinOptions` ist einem Top-Level-`kotlin { compilerOptions { } }` gewichen.

Der Compose-Stack bleibt bewusst auf BOM 2026.05.00: Compose 1.12 verlangt compileSdk 37 und
damit AGP 9.4 plus Gradle 9.6, während Kotlin 2.4 offiziell nur bis Gradle 9.5 freigegeben ist.
Dieser Sprung gehört in ein eigenes Release.

### Lint wieder aktiv

Der Workaround aus 1.7.0 (`checkReleaseBuilds = false`, `abortOnError = false`) ist ersatzlos
entfallen — die Lint-Engine von AGP 9.3 verträgt die Compose-Sourcen, an denen AGP 8.7.3 mit
`IncompatibleClassChangeError` zerbrochen ist. Alle 24 Befunde des ersten Laufs sind behoben,
`lintVitalRelease` läuft im Release-Build wieder mit.

### Bluetooth-Berechtigungen gehärtet

Ab Android 12 kann der Nutzer BLUETOOTH_CONNECT und BLUETOOTH_SCAN jederzeit entziehen — auch
mitten in der Fahrt. Statt die 19 Lint-Befunde zu unterdrücken, ist die Bluetooth-Schicht jetzt
dagegen abgesichert:

- Neuer Helper `BluetoothPermissions`; unterhalb API 31 liefert er ohne Context-Zugriff `true`,
  weil BLUETOOTH und BLUETOOTH_ADMIN dort Install-Time-Berechtigungen sind.
- Neue `BluetoothException.PermissionDenied`, im `ObdErrorMapper` auf eine eigene Meldung
  abgebildet (deutsch und englisch).
- `BleConnection` prüft vor dem Verbindungsaufbau und fängt `SecurityException` in jedem
  GATT-Callback ab; ein Entzug mitten im Schreibpfad wird als `IOException` gemeldet, damit
  `ObdRepository` ihn wie einen Verbindungsabbruch behandelt.
- `BluetoothDeviceScanner` prüft vor `bondedDevices()` und `scanBle()` und liest Gerätenamen nur
  noch über einen abgesicherten Zugriff.
- `SettingsViewModel.loadDevices()` zeigt eine Fehlermeldung statt die App zu beenden.

Nebenbefund aus den Gerätetests: Ein Foreground-Service vom Typ `connectedDevice` startet nur,
wenn zur Laufzeit mindestens eine Bluetooth-Berechtigung erteilt ist — sonst lehnt das System
den Start mit einer SecurityException ab.

### Weitere Korrekturen

- `HistoryScreen` löst seine Texte auf Composable-Ebene über `stringResource` auf, statt über
  `context.getString()` im `LaunchedEffect` — letzteres überging die Recomposition bei
  Sprachwechsel.
- `ACCESS_FINE_LOCATION` ist wie `ACCESS_COARSE_LOCATION` auf API ≤ 30 begrenzt; ab Android 12
  trägt `BLUETOOTH_SCAN` bereits `neverForLocation`.
- Neue Backup-Regeln (`data_extraction_rules.xml`, `backup_rules.xml`): Fahrt-Sessions,
  Sensormesswerte und Logs sind gerätegebunden und gehören weder in ein Cloud-Backup noch auf
  ein anderes Gerät.
- Überflüssiger SDK-Guard in `Obd2Application` entfernt, fünf verwaiste Strings in beiden
  Locales gelöscht, Listen-Icon der Navigation auf die AutoMirrored-Variante umgestellt.

### Tests

**305 JVM-Unit-Tests** (vorher 298) und **28 Instrumentation-Tests** — erstmals seit 1.7.0 wieder
vollständig grün auf einem Gerät (Pixel 8 Pro, Android 17). Die sieben neuen Unit-Tests decken
den Berechtigungs-Pfad ab.

Die als „strukturell" vermutete Altlast aus 1.7.0 bestand aus vier unabhängigen Ursachen:

1. Compose `ui-test` zog transitiv ein Espresso mit, das per Reflection auf die ab Android 17
   entfernte Methode `InputManager.getInstance()` zugreift — jetzt explizit auf 3.7.0 gehoben.
2. `ObdForegroundServiceTest` band über `ServiceTestRule` an einen Service, dessen `onBind()`
   `null` liefert. Neu gefasst, mit echten Zusicherungen statt `assertTrue(true)`, und mit
   `GrantPermissionRule` für den Foreground-Service-Start.
3. Die Compose-Tests hatten englische UI-Strings fest verdrahtet, das Testgerät läuft auf
   Deutsch. Erwartungen kommen jetzt aus den Ressourcen.
4. Die Display-Zeitsperre kippte die Suite mitten im Lauf; `HiltTestActivity` hält den Bildschirm
   jetzt an und zeigt sich über dem Sperrbildschirm.

Vollständiges Build-Protokoll: `<intern>/plans/2026-09-21-toolchain-upgrade.md` (nicht im öffentlichen Repository).

---

## Version 1.7.0 (versionCode 30)

UI-Design-Refresh: „racing-monitor + premium + utility" (Referenz DMD²), plus Modernisierung des Compose-Stacks.

---

### Typografie

- **IBM Plex Mono** für alle Live-Werte (RPM, Speed, Temperaturen, Spannung, VIN, Sensor-Snapshots). Drei Gewichte (Regular/Medium/Bold) als App-Ressource gebündelt, OFL-Lizenz mitversendet (`docs/licenses/`).
- OpenType-Feature `tnum` aktiv → Ziffern-Spalten bleiben beim Update stabil, kein horizontales Wackeln.
- `LiveValueText`-Composable (`ui/components/`) als kanonisches API; `TextStyle.asLiveValue()`-Extension für ad-hoc-Inline-Verwendung.
- Animierte Übergänge via `AnimatedContent` (slideInVertically + fadeIn, 180 ms EaseOutCubic) — opt-in `animated = true`, aktiviert für Freeze Frame und VIN. Dashboard-Tiles bleiben statisch (vermeiden Motion-Thrash bei 5–10 Hz Updates).

### Dashboard-Tiles & Status-System

- Neues `LiveValueTile`-Composable: domain-agnostische Sensor-Kachel mit 4-dp-Status-Side-Bar, Label oben links, Wert + Einheit unten rechts, optionaler Sparkline.
- `TileStatus`-Enum (`Ok | Warning | Critical`) treibt die Akzentfarbe der Side-Bar und des Wertes.
- `StatusColors`-Single-Source-of-Truth (`ui/theme/StatusColors.kt`) ersetzt hardcoded Hex-Werte: `Warning = #F59E0B`, `Critical = #EF4444`. Cross-theme — Alarm-Farben sind unabhängig vom aktiven Theme (Blau/Amber/Grün).
- **Per-PID-Thresholds:** Coolant > 110/120 °C, Oil > 120/135 °C, Voltage < 11.8/11.0 V (+ Überladen > 15 V), RPM > 6500/7500, Load > 90 %, Fuel < 20/10 %, Cat-Temp > 750/850 °C → automatischer Status-Wechsel der jeweiligen Kachel.
- `Sparkline`-Composable aus DashboardComponents extrahiert nach `ui/components/Sparkline.kt`, jetzt wiederverwendbar.
- `StatusDot`-Composable (8 dp, 4 States inkl. pulsierendes „Connecting") als wiederverwendbarer Connection-/Health-Indikator. Ein Ok-Dot erscheint jetzt auf dem Dashboard vor dem BT-Icon, wenn der Adapter verbunden ist.

### Spec-Sheet-Look für statische Werte

- `FreezeFrameScreen`: Key-Value-Zeilen jetzt im Spec-Sheet-Layout (linksbündiges Label, rechtsbündiger Mono-Wert), spacing 4 → 8 dp.
- `VehicleInfoScreen`: VIN in Plex Mono — 17 Zeichen alphanumerisch, drastisch besser lesbar (`0` vs `O`, `1` vs `l` vs `I`).

### Komponent-Vokabular vervollständigt

- `SectionLabel(text)`: ALL-CAPS labelMedium mit 0.12.em letter-spacing für Sektions-Header.
- `ActionButton(label, onClick)`: min 56 dp Höhe + 160 dp Breite, rectangular Shape, Glove-Friendly.
- `HairlineDivider()`: 1-dp Outline-Divider mit 8 dp vertikalem Atemraum.

### Compose-Stack

- **Compose BOM 2024.12.01 → 2026.05.00** (Compose 1.7.6 → 1.11.x, Material3 1.4.0).
- Material Icons als explizite Dependencies (1.7.8) — Google hat sie ab Compose 1.8 aus dem BOM entfernt.

### Design-Profil (CLAUDE.md)

Neue Datei `CLAUDE.md` im Repo-Root mit komplettem Design-System-Profil: Aesthetic Direction (DMD²-Referenz), Color-Tokens, Typografie-Hierarchie, LiveValueTile-Anatomie, Animation-Disziplin, Iconography, Verbotene Patterns, Material-3-Anker, Code-Konventionen. Wird in jeder Claude-Code-Session automatisch geladen.

### Tests

- **27 neue Unit-Tests** für `pidTileStatus()`-Mapping (Threshold-Edges, NaN/Inf, unbekannte PIDs).
- Gesamt: **298 JVM-Unit-Tests**, alle grün.

### ECU-Simulator & Test-Ausbau

Vor dem Design-Refresh entstanden (versionCode 29 → 30), bisher nicht dokumentiert:

- **ECU-Simulator:** `BtType.SIMULATOR` mit `SimulatedEcuDispatcher` und `SimulatorObdConnection` — synthetische Steuergerät-Antworten mit animiertem RPM-Profil (900–8500 über 20 s Periode). In Debug-Builds als Gerät „OBD Sim" in der Geräteliste, wird nie als `lastDevice` persistiert und löst kein `isMoving` aus.
- **CSV-Export** streamt jetzt über einen Cursor, statt alle Readings in den Speicher zu laden.
- **Refactorings:** `DashboardScreen` und `SettingsScreen` in `DashboardComponents.kt` bzw. `SettingsComponents.kt` aufgeteilt, `DashboardViewModel`-Init-Blöcke in private Funktionen zerlegt, Magic Number 60 durch `SPARKLINE_WINDOW` ersetzt.
- **Test-Offensive:** androidTest-Infrastruktur (Hilt, Compose UI, MockK), PidRegistry-Formelgrenzen für alle 19 PIDs, `ObdErrorMapper`-Mapping, Basistests für `ClassicBtConnection` und `BleConnection`, Room-DAO-Instrumentationstests (AppLog, SensorReading, Session), `ObdForegroundService`-Test sowie Compose-UI-Tests für Dashboard, DTC und Settings.

### Bekannte Issues

- ~~`connectedDebugAndroidTest` schlägt auf Android 16 (API 36) weiter fehl~~ — **behoben in 1.8.0.** Die Ursache war nicht strukturell, sondern vierfach: veraltetes Espresso, ein Test an einem Service ohne Binder, fest verdrahtete englische UI-Strings und die Display-Zeitsperre.

---

## Versionen 1.1 bis 1.6

> Diese Abschnitte wurden am 21.09.2026 aus der Git-Historie rekonstruiert und bündeln die Patch-Releases je Minor-Version. Die versionCodes 24 bis 27 wurden seinerzeit ohne eigene Bump-Commits in den jeweiligen Fix-Commits mitgeführt.

---

## Version 1.6.0 (versionCode 29)

Hintergrund-Betrieb: die Verbindung überlebt den App-Wechsel.

### Foreground Service

- `ObdForegroundService` mit eigenem Notification-Channel, Manifest-Eintrag und persistenter Benachrichtigung.
- Start und Stopp aus `SettingsViewModel` (Connect/Disconnect) und `DashboardViewModel`.
- Disconnect ist gegen Scope-Cancellation abgesichert, damit der Adapter beim Service-Stopp sauber getrennt wird.
- `POST_NOTIFICATIONS` wird ab Android 13 zur Laufzeit angefragt.

### OBD-Schicht

- Live-Polling filtert die konfigurierten PIDs gegen die vom Steuergerät tatsächlich unterstützte Menge.
- `PRAGMA foreign_keys = ON` per `RoomDatabase.Callback` — verhindert verwaiste `sensor_readings` beim Bulk-Delete.

---

## Versionen 1.5.0 bis 1.5.11 (versionCode 17 bis 28)

Zwölf Releases: App-Logs, Farbthemen und eine breite Stabilitätswelle.

### App-Logs

- `AppLogEntity`, `AppLogDao`, `AppLogRepository` und Room-Migration 1 → 2; `LogLevel` ins `data`-Package verschoben.
- `AppLogsScreen` in der Settings-Navigation, Bluetooth-Verbindungsereignisse werden protokolliert.
- Automatisches Pruning nach 30 Tagen plus `LIMIT 1000` auf der Query; thread-sicherer `DateTimeFormatter`.

### UI-Redesign

- Drei dunkle Farbthemen (Blau, Amber, Grün) mit zweistufigem Farb- und Helligkeits-Picker.
- Flaches Edge-to-Edge-Dashboard: 0 dp Elevation, 1-dp-Divider, Primary-Akzent.
- Diverse Layout-Korrekturen an Theme-Picker und BottomNav; der RPM-Alarm blinkt themeunabhängig rot; RPM-Label bricht bei 10000 nicht mehr um.
- Status- und DTC-Banner aus dem Dashboard entfernt — aktive Fehlercodes landen stattdessen im App-Log.

### Funktionen

- Dynamischer RPM-Blink-Threshold, skaliert über die Motortemperatur.
- Slot-Picker und „Aufgezeichnete PIDs"-Liste zeigen den jeweils aktuellen Live-Wert.
- Toggle „Alle gekoppelten Geräte anzeigen" plus erweiterte OBD2-Keyword-Liste im Scanner.

### Stabilität

- Spurious `slotPids`-Emissionen unterdrückt — verhinderte unnötige Neustarts der OBD-Session.
- `ConnectionLost` wird aus `readFreezeFrame` propagiert statt verschluckt.
- Explizites `deleteBySession` im `SensorReadingDao` vor dem Session-Delete.
- `FLAG_KEEP_SCREEN_ON` auf das Dashboard und den verbundenen Zustand eingeschränkt.
- BLE-GATT-Writes serialisiert (Semaphore + 5-s-Timeout) — behebt verlorene Kommandos auf Clone-Adaptern.
- Gepufferte Reads im `ElmController`, `convertUnit` nach `obd/UnitConverter.kt` verschoben, Fuel-Trim-Formelgrenze dokumentiert.

---

## Versionen 1.4.0 bis 1.4.9 (versionCode 7 bis 16)

Cockpit-Layout, frei belegbare Kacheln und Auto-Connect.

- **Tile-Slots:** `slotPids`/`setSlotPid` ersetzen `selectedPidIds`/`togglePid`. Long-Press auf eine Kachel öffnet den Sensor-Picker, die Slot-Reihenfolge bestimmt die Anzeige. `availablePids` filtert gegen die ECU-Unterstützung, `DEFAULT_SLOT_PIDS` ist immer auf vier Einträge aufgefüllt.
- **Layout:** TopAppBar-Titel entfernt, Bluetooth-Icon in die RPM-Bar-Zeile geholt; SensorCard mit Label oben links und Wert unten rechts; BottomNav auf 56 dp, RpmBar auf 72 dp.
- **Auto-Connect:** Beim App-Start wird das zuletzt verwendete Bluetooth-Gerät automatisch verbunden (testgetrieben entwickelt).
- **Display:** `FLAG_KEEP_SCREEN_ON` eingeführt (in 1.5.x auf das Dashboard eingegrenzt).
- **Fixes:** RPM-Blink nutzt `rememberUpdatedState`, damit die Coroutine nicht neu startet; ruhigere Demo- und Blink-Timings.

---

## Versionen 1.3.0 und 1.3.1 (versionCode 5 und 6)

Motorrad-Dashboard und Typografie für die Lesbarkeit in Fahrt.

- **Fixes-4-Slot-Layout** für Portrait und Landscape, Platzhalter-Kacheln im getrennten Zustand.
- **Space Grotesk** als App-weite Schrift, globale Typo-Skalierung 1.18× und größere SensorCard-Styles.
- **RPM-Bar** mit konfigurierbarem Blink-Threshold (Maximum auf 10000 angehoben), RPM wird immer gepollt, Schwellwert-Slider im DashboardConfig, Demo-Animation beim Öffnen ohne Motorlauf.
- **Ruhigeres UI:** Icon-Jumping behoben (BottomNav nach `AppNavHost` gehoben, `pinnedScrollBehavior`, `contentWindowInsets = 0` auf inneren Scaffolds), BottomNav-Labels immer sichtbar.
- Ganzzahlige Dashboard-Werte, Spannung mit einer Nachkommastelle, neuer App-Info-Screen.
- **1.3.1:** Das Bluetooth-Icon führt im getrennten Zustand direkt in die Einstellungen, mit korrekten Navigations-Flags gegen einen kaputten Back-Stack.

---

## Version 1.2.0 (versionCode 4)

Anzeige-Einstellungen und Layout-Politur.

- **Display-Sektion:** imperiale Einheiten über den `convertUnit`-Helper, Theme-Auswahl, in `MainActivity` auf das `MaterialTheme` angewandt.
- **Fahrmodus:** BottomNav blendet während der Fahrt aus — `isMovingFlow` im `ObdRepository`, Präferenz `hideNavOnDrive`, gebündelt im neuen `DriveStateViewModel`.
- **Dashboard:** Bluetooth-Status und DTC-Warnung direkt im Dashboard, SensorCard mit Value/Unit-Split und Akzentstreifen, Grid bleibt im getrennten Zustand sichtbar.
- **Screens:** Scroll-Behavior, PullToRefresh und Icon-Empty-States für DTC- und History-Screen, einheitliches `contentPadding`.
- **Build:** Gradle 8.11.1 → 9.2.1 plus foojay-Toolchain-Resolver.
- App-Name auf „Bike OBD2 Monitor" geändert.

---

## Version 1.1.0 (versionCode 3)

Aufzeichnungs-Einstellungen.

- Recording-Präferenzen (Modus und gefilterte PIDs) in `AppPreferences`.
- Neuer LoggingConfig-Screen für die Auswahl der aufgezeichneten Sensoren.
- `DashboardViewModel` wendet die Recording-Filter an und prüft die DTC-Session.

---

## Version 1.0.1 (versionCode 2)

Produktionsreife-Fixes nach dem Post-Release-Audit.

---

### Änderungen

#### App-Icon
- Adaptives Tachometer-Icon (Material Design „speed") auf Teal-Hintergrund (`#006874`) ersetzt das generische Android-Icon. Unterstützt runde und eckige Launcher (minSdk 26 → Adaptive Icons vollständig).

#### Fahrthistorie
- **Session-Löschung:** Jede Session kann über einen Löschen-Button mit Bestätigungs-Dialog entfernt werden. Readings werden via `ForeignKey ON DELETE CASCADE` automatisch mitgelöscht.
- **90-Tage-Cleanup:** Sessions älter als 90 Tage werden beim App-Start automatisch bereinigt.

#### Bluetooth-Verbindung
- Der Reconnect-Loop bricht sofort ab, wenn Bluetooth deaktiviert ist, statt alle fünf Versuche zu durchlaufen (bisher bis zu 93 Sekunden Wartezeit).

#### Crash-Reporting
- Sentry SDK (`sentry-android:8.29.0`) ersetzt das reine Logcat-Logging. Exceptions werden via `Sentry.captureException`, Breadcrumbs via `Sentry.addBreadcrumb` erfasst.
- Sentry ist inaktiv, solange `SENTRY_DSN` nicht gesetzt ist — kein Pflicht-Setup für Dev-Builds.
- **Konfiguration:** `SENTRY_DSN=https://...@sentry.io/...` in `local.properties` oder als Umgebungsvariable.

---

### Technische Hinweise

- **versionCode** muss vor dem nächsten Release-Build in `app/build.gradle.kts` auf `2` erhöht werden.
- Kein Datenbankschema-Bump — nur neue DAO-Queries, keine Schema-Änderung.

---

## Version 1.0 (versionCode 1)

Erste Veröffentlichung.

---

### Features

#### Dashboard
- Echtzeit-Sensormesswerte in einem 2-spaltigen Karten-Grid
- Live-Sparkline-Diagramm pro Karte (Ringpuffer mit 60 Werten, Canvas-basiert)
- Konfigurierbare PID-Auswahl: Nur die gewählten Sensoren werden abgefragt
- Verbindungsstatus-Anzeige mit Fehlermeldungen

#### Bluetooth-Verbindung
- Unterstützt ELM327-Adapter über Bluetooth Classic und BLE
- Automatische Wiederverbindung bei Verbindungsverlust: 5 Versuche mit exponentiellem Backoff (3 s → 6 → 12 → 24 → 48 s)
- Letztes verbundenes Gerät wird persistiert (DataStore) — Cold-Launch-Reconnect ohne manuelle Auswahl
- Mutex-serialisierter Befehl/Antwort-Austausch mit dem Adapter

#### OBD2-Protokoll
- ELM327 AT-Initialisierungssequenz
- Automatische PID-Discovery (Modes 0100 / 0120 / 0140)
- 25 vordefinierte PIDs: RPM, Geschwindigkeit, Kühlmitteltemperatur, Motorlast, Drosselklappe, Kurzzeit-/Langzeit-Kraftstofftrim, Zündzeitpunkt, Einlasstemperatur, MAF, O₂-Sensoren u. a.
- VIN-Abfrage (Mode 09)
- Fehlercodes (Mode 03 / 07) mit P/C/B/U-Klassifikation und Beschreibung
- Freeze Frame (Mode 02)

#### Fehlercodes (DTC)
- Liste bestätigter und ausstehender Fehlercodes
- Pending-Badge pro Eintrag
- Direktlink zum Freeze Frame des jeweiligen Codes

#### Freeze Frame
- Sensor-Snapshot zum Zeitpunkt des DTC-Auftretens als Key-Value-Tabelle

#### Fahrthistorie
- Automatische Aufzeichnung jeder Verbindungssession in Room (SQLite)
- Paginierte Ansicht mit Paging 3 (20 Einträge pro Seite)
- Export einer Session als CSV (`timestamp,pid,value`) via Android Share Intent

#### Fahrzeuginfo
- Anzeige der VIN

#### Einstellungen
- Liste gekoppelter Bluetooth-Geräte mit Verbinden/Trennen-Aktionen
- Navigation zur Dashboard-Konfiguration und Fahrzeuginfo

#### Dashboard-Konfiguration
- Checkboxen zur PID-Auswahl
- Mindestens ein PID muss aktiv bleiben

---

### Lokalisierung

Englisch (Standard) und Deutsch (`values-de`).

---

### Technische Hinweise für den Release

- **Signing:** `signingConfig` greift nur wenn `keystore.jks` im Projektroot vorhanden ist. Ohne Keystore wird eine unsignierte APK erzeugt (CI/Dev). Schlüsseldaten werden über `local.properties` oder Umgebungsvariablen (`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) eingelesen.
- **Datenbankschema:** Version 1 — vor jedem Schema-Bump muss eine explizite `Migration(from, to)` registriert werden.
- **Backup:** `android:allowBackup="false"` — die gespeicherte Bluetooth-MAC-Adresse ist auf einem anderen Gerät wertlos und würde sofort Verbindungsfehler produzieren.
- **Minimalanforderung:** Android 8.0 (API 26)

---

### Bekannte Einschränkungen

- Sehr lange Sessions (viele Stunden, hohe PID-Frequenz) laden alle Readings beim CSV-Export in den Arbeitsspeicher. Für solche Szenarien wird in einer späteren Version ein cursor-basierter Export ergänzt.
- Der TOCTOU-Zeitraum zwischen dem zweiten Verbindungsguard und der Mutex-Akquisition im Reconnect-Loop ist konstruktionsbedingt minimal, aber theoretisch vorhanden (dokumentiert in `DashboardViewModel`).
