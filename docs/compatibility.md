# Compatibility / Kompatibilität

**English first, Deutsch darunter.**

## English

OBD Dashboard was written for one motorcycle (a KTM 990 Adventure) and tested with one adapter (an MWT_OBD2). It may work with other vehicles and adapters — nobody has tested that yet. This page collects **observations** from people who tried it. They are observations, not guarantees: an entry says what an adapter and a vehicle answered on one day, nothing more.

### How to create a report

1. Connect the app to your adapter (Settings → Connection).
2. Open **Vehicle → Info** and tap **Create connection report**. The app sends a fixed set of **read-only** commands (three adapter queries, the supported-PID ranges, two sample values, fault-code mode 03 and the VIN request) and shows you the result as text. Nothing is written to the vehicle; fault codes and the VIN value are **not** part of the report, only whether they could be read.
3. **Read the text.** It contains the adapter name, your phone model and the raw answers of adapter and vehicle. It leaves your phone only if you share or copy it.
4. Open the [compatibility report form](https://github.com/tomjanke/adv990de_obd2_dashboard/issues/new?template=compatibility.yml) and paste the text. Remove anything you do not want to publish — issues are public.

### What is known so far

| Vehicle | Adapter | Result | Reported |
|---|---|---|---|
| KTM 990 Adventure (model year not stated) | MWT_OBD2 (classic Bluetooth) | Mode 01 answers: the control unit reports PIDs 01, 03–07, 0B–0F, 11, 13 and 14, and RPM and coolant temperature read plausibly. Modes 03 (fault codes), 07, 09 and 0A give no usable answer (mode 03 empty, the others NO DATA). The adapter identifies as `ELM327 v1.0` and answers `OK` to commands it does not know (`ATDPN`, `ATRV` and others), so protocol and adapter voltage cannot be queried. | 2026-10-26, by the project owner, ignition on, engine off. Gained with one-time diagnostic builds, not with the connection report. |

### Limits

- A report shows what was seen. It does not say "compatible" or "not compatible".
- The meaning of single commands depends on the adapter; many clones answer `OK` to everything.
- Entries are added by hand after an issue has been opened. The project is run by one person: answers may take a while.

## Deutsch

OBD Dashboard wurde für ein einziges Motorrad geschrieben (eine KTM 990 Adventure) und mit einem einzigen Adapter erprobt (einem MWT_OBD2). Mit anderen Fahrzeugen und Adaptern läuft es vielleicht — getestet hat das bisher niemand. Diese Seite sammelt **Beobachtungen** von Leuten, die es ausprobiert haben. Es sind Beobachtungen, keine Zusagen: Ein Eintrag sagt, was ein Adapter und ein Fahrzeug an einem Tag geantwortet haben, nicht mehr.

### So erstellst du einen Bericht

1. Verbinde die App mit deinem Adapter (Einstellungen → Verbindung).
2. Öffne **Fahrzeug → Info** und tippe auf **Verbindungsbericht erstellen**. Die App sendet eine feste Reihe von Befehlen, die **nur lesen** (drei Adapter-Abfragen, die Bereiche der unterstützten PIDs, zwei Probewerte, Fehlercodes im Modus 03 und die Abfrage der FIN) und zeigt dir das Ergebnis als Text. Ins Fahrzeug wird nichts geschrieben; Fehlercodes und der Wert der FIN stehen **nicht** im Bericht, nur ob sie lesbar waren.
3. **Lies den Text.** Er enthält den Adapternamen, dein Telefonmodell und die rohen Antworten von Adapter und Fahrzeug. Er verlässt dein Telefon nur, wenn du ihn teilst oder kopierst.
4. Öffne das [Formular für Kompatibilitätsberichte](https://github.com/tomjanke/adv990de_obd2_dashboard/issues/new?template=compatibility.yml) und füge den Text ein. Entferne, was du nicht veröffentlichen möchtest — Issues sind öffentlich.

### Was bisher bekannt ist

| Fahrzeug | Adapter | Ergebnis | Gemeldet |
|---|---|---|---|
| KTM 990 Adventure (Baujahr nicht genannt) | MWT_OBD2 (klassisches Bluetooth) | Modus 01 antwortet: Das Steuergerät meldet die PIDs 01, 03–07, 0B–0F, 11, 13 und 14, Drehzahl und Kühlmitteltemperatur lesen sich plausibel. Die Modi 03 (Fehlercodes), 07, 09 und 0A liefern keine verwertbare Antwort (Modus 03 leer, die übrigen NO DATA). Der Adapter meldet sich als `ELM327 v1.0` und antwortet auf Befehle, die er nicht kennt, mit `OK` (`ATDPN`, `ATRV` u. a.); Protokoll und Adapterspannung lassen sich daher nicht abfragen. | 2026-10-26, vom Projektinhaber, Zündung an, Motor aus. Mit einmaligen Diagnose-Builds gewonnen, nicht mit dem Verbindungsbericht. |

### Grenzen

- Ein Bericht zeigt, was gesehen wurde. Er sagt nicht „kompatibel“ oder „nicht kompatibel“.
- Was einzelne Befehle bedeuten, hängt vom Adapter ab; viele Nachbauten antworten auf alles mit `OK`.
- Einträge werden von Hand ergänzt, nachdem ein Issue eröffnet wurde. Das Projekt betreibt eine einzelne Person: Antworten können dauern.
