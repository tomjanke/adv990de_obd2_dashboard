#!/usr/bin/env python3
"""Kompakter Release-Smoke-Test per uiautomator am angeschlossenen Geraet.

    python3 -u scripts/smoke.py <versionName> <versionCode> [--package de.adv990de.obd2]
    python3 -u scripts/smoke.py <versionName> <versionCode> --simulator [--package de.adv990de.obd2.debug]

Prueft: die App startet und zeigt das Dashboard, die Reiter Fahrten/Fahrzeug/Mehr oeffnen (in Fahrten die Bereiche Tracks/Fahrten, in Fahrzeug die Bereiche Aktuell/Historie/Logbuch/Info), der Beenden-Dialog erscheint
(und wird abgebrochen), die Einstellungen oeffnen ihre Kategorien (die Kategorie vor der Zeile: Hochformat Liste → Detail, Querformat Liste links), App-Info nennt Version und Build, und Logcat enthaelt keinen Absturz. Endet mit "ALL PASS" bzw. "FAILURES"
(Exit-Code 0 bzw. 1).

Mit --simulator zusaetzlich der Datenfluss (nur im DEBUG-Build, der Simulator "OBD Sim" steht nur dort in der Geraeteliste; das ist dann
auch das Standard-Paket): verbinden, auf Werte warten (Verbindungspunkt "verbunden", Drehzahl als Zahl, kein Band "Vorschau"/"warte auf
Werte"/"Keine aktuellen Werte"), per "Trennen" wieder trennen und pruefen, dass die Verbindung danach NICHT von selbst zurueckkommt.
Voraussetzung: die Debug-App hat BLUETOOTH_CONNECT und POST_NOTIFICATIONS (sonst fragt Android beim Verbinden).

Grenzen (aus den Fallen im Projekt-Memory):
 - Das Geraet muss ENTSPERRT sein. Das Skript weckt es nur (KEYCODE_WAKEUP) und bricht bei gesperrtem Bildschirm ab.
 - Ein Dump dauert ~3 s, ein Lauf rund eine Minute. Mit `python3 -u` starten, wenn die Ausgabe umgeleitet wird.
 - Es tippt per TEXT, nie per Koordinate (die Ausrichtung wechselt, Auto-Drehen ist an). Reiter (Leiste unten) und Bereiche (Umschalter oben) heissen teils gleich
   ("Fahrten"): Reiter nimmt `tap_bar_text` (der unterste Treffer), Bereiche `tap_section_text` (der unterste Treffer ueber der Leiste). Nur das Wischen in der Liste von "Mehr" rechnet in
   Koordinaten, und zwar aus der Groesse des AKTUELLEN Bildschirms (aus dem uiautomator-Baum, nicht aus `wm size`: das meldet immer die
   Hochformat-Groesse) — der Lauf geht im Hoch- wie im Querformat.
 - BACK nur dort, wo nachweislich ein Dialog/eine Unterseite offen ist: auf einem Hauptreiter beendet es die App.
 - Es prueft NICHT: einen echten Adapter, Wetter, Gaenge — dafuer gibt es die Instrumentation-Tests und die Fahrt. Messwerte und
   Verbindung prueft es nur mit --simulator, und auch dort nur gegen den Simulator, nie gegen ein Fahrzeug.
"""
import argparse
import os
import re
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True).stdout


DEVICE_DUMP = "/sdcard/obd2_smoke_ui.xml"


def nodes_from_file(path):
    """Die Knoten aus einer uiautomator-Datei. Eine fehlende oder unlesbare Datei ist ein LEERER Baum, kein Fehler: der Aufrufer wiederholt (siehe `tap_until`)."""
    try:
        root = ET.parse(path).getroot()
    except (OSError, ET.ParseError):
        return []
    nodes = []
    for n in root.iter("node"):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        nodes.append(dict(t=n.get("text") or "", d=n.get("content-desc") or "",
                          x1=x1, y1=y1, x2=x2, y2=y2, cx=(x1 + x2) // 2, cy=(y1 + y2) // 2))
    return nodes


def dump_nodes():
    local = os.path.join(tempfile.gettempdir(), "obd2_smoke_ui.xml")
    # `uiautomator dump` meldet einen Fehler nicht und laesst die Datei des VORIGEN Dumps liegen: ohne das Loeschen vorab wuerde ein fehlgeschlagener Dump den Stand von davor
    # als den aktuellen ausgeben (ein Tipp landete dann auf einer Position von vorher). Jetzt gibt es ohne neuen Dump gar keine Datei, und der Baum ist leer.
    adb("shell", "rm", "-f", DEVICE_DUMP)
    if os.path.exists(local):
        os.remove(local)
    adb("shell", "uiautomator", "dump", DEVICE_DUMP)
    adb("pull", DEVICE_DUMP, local)
    return nodes_from_file(local)


def texts():
    return [n["t"] or n["d"] for n in dump_nodes()]


def tap(x, y):
    adb("shell", "input", "tap", str(x), str(y))


def swipe(x1, y1, x2, y2, ms):
    adb("shell", "input", "swipe", str(x1), str(y1), str(x2), str(y2), str(ms))


def tap_text(text):
    spot = find_text(dump_nodes(), text)
    if spot:
        tap(*spot)
    return spot is not None


def tap_bar_text(text):
    """Reiter in der Leiste unten antippen (bei gleichem Text in einem Bereich oben gewinnt der untere)."""
    spot = find_bar_text(dump_nodes(), text)
    if spot:
        tap(*spot)
    return spot is not None


def tap_section_text(text):
    """Bereich im Umschalter oben auf dem Reiter antippen, nie den gleichnamigen Reiter in der Leiste."""
    spot = find_section_text(dump_nodes(), text)
    if spot:
        tap(*spot)
    return spot is not None


# --- Reine Entscheidungslogik (ohne Geraet, getestet in scripts/test_smoke.py) ---------------------------------------------------------

def find_text(nodes, text):
    """Mitte (x, y) des ersten sichtbaren Knotens mit genau diesem Text, sonst None.

    Eine unter die App-Leiste gescrollte Zeile bleibt als 1-px-Streifen im Baum: nur Knoten mit Hoehe >= 20 px zaehlen.
    """
    for n in nodes:
        if n["t"] == text and n["y2"] - n["y1"] >= 20:
            return n["cx"], n["cy"]
    return None


# Reiter der Release-App (Leiste unten) mit ihren Bereichen (Umschalter oben auf dem Reiter), so wie die deutschen Texte der App sie nennen
# (nav_trips, nav_vehicle, nav_more; trips_section_*, dtc_tab_*, vehicle_section_info). "Mehr" hat keine Bereiche. "Fahrten" ist Reiter UND Bereich.
SMOKE_TABS = (
    ("Fahrten", ("Tracks", "Fahrten")),
    ("Fahrzeug", ("Aktuell", "Historie", "Logbuch", "Info")),
    ("Mehr", ()),
)
# Alle Beschriftungen der Leiste (nav_live, nav_trips, nav_vehicle, nav_more, Beenden): ihre unterste Zeile ist die Leiste.
BAR_LABELS = ("Live", "Fahrten", "Fahrzeug", "Mehr", "Beenden")


def _visible_matches(nodes, text):
    return [n for n in nodes if n["t"] == text and n["y2"] - n["y1"] >= 20]


def bar_top(nodes):
    """Oberkante der Leiste unten: der kleinste y1 der untersten Zeile von Leistenbeschriftungen; None, wenn keine zu sehen ist."""
    labels = [n for n in nodes if n["t"] in BAR_LABELS and n["y2"] - n["y1"] >= 20]
    if not labels:
        return None
    lowest = max(n["cy"] for n in labels)
    return min(n["y1"] for n in labels if n["cy"] >= lowest - 30)


def find_bar_text(nodes, text):
    """Mitte (x, y) des UNTERSTEN sichtbaren Knotens mit diesem Text (der Reiter in der Leiste), sonst None.

    "Fahrten" steht zweimal im Baum: als Reiter unten und als Bereich oben auf dem Reiter Fahrten. `find_text` nahm den ersten Treffer der Baumreihenfolge.
    """
    matches = _visible_matches(nodes, text)
    if not matches:
        return None
    n = max(matches, key=lambda m: m["cy"])
    return n["cx"], n["cy"]


def find_section_text(nodes, text):
    """Mitte (x, y) des Bereichs `text` im Umschalter oben: der unterste Treffer ueber der Leiste, sonst None.

    Treffer in der Leiste zaehlen nicht (der Reiter "Fahrten" ist kein Bereich), ebenso nicht ein gleichnamiger Titel der App-Leiste oben: der Umschalter liegt darunter.
    """
    top = bar_top(nodes)
    matches = [n for n in _visible_matches(nodes, text) if top is None or n["cy"] < top]
    if not matches:
        return None
    n = max(matches, key=lambda m: m["cy"])
    return n["cx"], n["cy"]


# Die Einstellungen sind in sechs Kategorien geteilt (Reiter "Mehr"): im schmalen Layout erst die Kategorieliste, dann das Detail einer Kategorie
# (Kopfleiste = Kategorietitel mit Zurueckpfeil), im breiten Layout steht die Liste links neben den Zeilen der gewaehlten Kategorie. Zeilen suchen heisst deshalb:
# erst die Kategorie oeffnen. Die Titel sind die deutschen der App (settings_connection_section, settings_group_info), der Pfeil traegt nav_back_desc.
CATEGORY_CONNECTION = "Verbindung"
CATEGORY_INFO = "Info & Wartung"
BACK_DESCRIPTION = "Zur\u00fcck"


def find_description(nodes, description):
    """Mitte (x, y) des ersten sichtbaren Knotens mit genau dieser Beschreibung (z. B. der Zurueckpfeil), sonst None."""
    for n in nodes:
        if n["d"] == description and n["y2"] - n["y1"] >= 20:
            return n["cx"], n["cy"]
    return None


def find_category_row(nodes, title):
    """Mitte (x, y) der Kategoriezeile `title` in der Einstellungsliste, sonst None.

    Die Zeile ist ein zusammengefasster Knoten aus Titel und Zustandszeile: je nach Baum steht der Titel allein (Textknoten) oder vor der Zustandszeile
    ("Verbindung,Nicht verbunden", getrennt durch Komma oder Zeilenumbruch). Beides zaehlt; ein laengerer Text, der nur mit dem Titel BEGINNT, nicht.
    """
    for n in nodes:
        if n["y2"] - n["y1"] < 20:
            continue
        for text in (n["t"], n["d"]):
            if text == title or any(text.startswith(title + sep) for sep in (",", "\n")):
                return n["cx"], n["cy"]
    return None


def settings_category_action(nodes, title):
    """Der naechste Schritt, um die Kategorie `title` auf dem Reiter "Mehr" zu oeffnen: ("done", None) | ("back", Punkt) | ("tap", Punkt) | ("missing", None).

    Ein Zurueckpfeil heisst: im schmalen Layout ist ein Detail offen (der Reiter merkt es sich beim Wechsel). Traegt die Kopfleiste schon den Titel `title`, ist es das
    richtige ("done"); sonst zurueck zur Liste. Ohne Pfeil steht die Kategorieliste (schmal) bzw. die Spalte links (breit): die Zeile antippen.
    """
    back = find_description(nodes, BACK_DESCRIPTION)
    if back is not None:
        return ("done", None) if find_text(nodes, title) else ("back", back)
    row = find_category_row(nodes, title)
    return ("tap", row) if row else ("missing", None)


# Alle sechs Kategorien (settings_connection_section, settings_display_section, settings_alarms_section, settings_recording_section, settings_group_vehicle,
# settings_group_info): im breiten Layout ist die Spalte links kurz und scrollt — im Querformat sind ohne Wischen nur vier Zeilen zu sehen
# ("Fahrzeug & Tank" und "Info & Wartung" liegen unter dem Rand). Aus den sichtbaren Zeilen ergibt sich, wo die Spalte steht.
CATEGORY_TITLES = ("Verbindung", "Dashboard & Anzeige", "Alarme", "Aufzeichnung", "Fahrzeug & Tank", "Info & Wartung")
# Wischen in der Spalte: Anteile der Bildschirmhoehe, mitten in der Liste (die Kategoriezeilen liegen im Querformat zwischen 0,25 und 0,80).
CATEGORY_SWIPE_FROM, CATEGORY_SWIPE_TO = 0.62, 0.40


def _is_category_text(text):
    """Ist `text` der Titel einer Kategorie (allein oder mit der Zustandszeile dahinter, wie `find_category_row` sie liest)?"""
    return any(text == title or any(text.startswith(title + sep) for sep in (",", "\n")) for title in CATEGORY_TITLES)


def category_scroll_points(nodes, size, direction="down"):
    """(x1, y1, x2, y2, ms) fuer ein Wischen INNERHALB der Kategorieliste, None, wenn keine Kategoriezeile zu sehen ist (dann wuesste man nicht, wo sie steht).

    x ist die Mitte der breitesten sichtbaren Kategoriezeile: im breiten Layout also in der linken Spalte (nicht in der Mitte des Bildschirms, dort liegt das Detail),
    im schmalen mitten in der Liste. `direction` "down" = die Liste laeuft nach unten (nach oben wischen), "up" = zurueck.
    """
    rows = [n for n in nodes if n["y2"] - n["y1"] >= 20 and any(_is_category_text(t) for t in (n["t"], n["d"]))]
    if not rows or not size:
        return None
    widest = max(rows, key=lambda n: n["x2"] - n["x1"])
    x = widest["cx"]
    _, height = size
    start, end = int(height * CATEGORY_SWIPE_FROM), int(height * CATEGORY_SWIPE_TO)
    return (x, start, x, end, 600) if direction == "down" else (x, end, x, start, 600)


def open_settings_category(title, attempts=8):
    """Auf dem Reiter "Mehr" die Kategorie `title` oeffnen (nach dem Antippen des Reiters). False, wenn sie nach `attempts` Versuchen nicht zu sehen war.

    Steht die Zeile nicht im Baum (breites Layout: unter dem Rand der Spalte), wird die Kategorieliste gewischt — erst nach unten, kommt nichts mehr
    nach, zurueck nach oben, kommt auch dann nichts mehr nach, ist Schluss. Das schmale Layout ohne sichtbare Kategoriezeile wartet wie bisher.
    """
    direction, previous = "down", None
    for _ in range(attempts):
        nodes = dump_nodes()
        action, spot = settings_category_action(nodes, title)
        if action == "done":
            return True
        if action == "missing":
            points = category_scroll_points(nodes, screen_size_from_nodes(nodes), direction)
            if points is None:
                time.sleep(1)
                continue
            if previous is not None and scroll_stalled(previous, nodes):
                if direction == "up":
                    return False   # an beiden Enden der Liste gewesen, die Zeile gibt es nicht
                direction = "up"
                points = category_scroll_points(nodes, screen_size_from_nodes(nodes), direction)
            swipe(*points)
            previous = nodes
            time.sleep(0.8)
            continue
        tap(*spot)
        time.sleep(1.5)
        if action == "tap":
            return True
    return False


def screen_size_from_nodes(nodes):
    """(Breite, Hoehe) des AKTUELLEN Bildschirms aus dem uiautomator-Baum (der Wurzelknoten deckt ihn ab), None bei leerem Baum.

    Nicht `wm size`: das meldet immer die Hochformat-Groesse (1008x2244), auch wenn das Geraet quer steht — dort lagen die Wischpunkte
    ausserhalb des Bildschirms, die Liste scrollte nie, und die Suche nach "App-Info" lief ins Leere.
    """
    if not nodes:
        return None
    return max(n["x2"] for n in nodes), max(n["y2"] for n in nodes)


# Zwei Wischbahnen in Bruchteilen der Bildschirmhoehe: erst schnell und weit nach oben (die Liste laeuft nach unten), dann in kleinen Schritten —
# ein Fling ueberspringt jedes Suchband. Alle Punkte liegen zwischen 0,30 und 0,70 der Hoehe, also auf der Liste: die App-Leiste endet bei rund
# 0,21 (Querformat gemessen), das Hauptmenue beginnt bei rund 0,80.
FAST_SWIPES = 8


def scroll_points(width, height):
    """[(x1, y1, x2, y2, ms)] fuer den schnellen und den feinen Wisch auf einem Bildschirm dieser Groesse.

    x ist die Bildschirmmitte: schmal die Liste, breit (Querformat, Detail ab rund 0,34 der Breite) die Spalte mit den Zeilen der geoeffneten Kategorie —
    nicht die Kategorieliste links (dafuer `category_scroll_points`).
    """
    x = width // 2
    return [
        (x, int(height * 0.70), x, int(height * 0.30), 150),
        (x, int(height * 0.62), x, int(height * 0.40), 600),
    ]


def scroll_stalled(before, after):
    """Hat sich nach dem Wischen nichts bewegt (Ende der Liste oder ein Wischen, das die Liste nicht traf)?

    Verglichen werden Text, Beschreibung und senkrechte Lage der sichtbaren Knoten (Streifen unter 20 px zaehlen nicht).
    """
    def shape(nodes):
        return [(n["t"], n["d"], n["y1"], n["y2"]) for n in nodes if n["y2"] - n["y1"] >= 20]
    return shape(before) == shape(after)


SIMULATOR_ROW = "OBD Sim"
# Baender des Dashboards, die sagen: noch keine (frischen) Werte — Vorschau (offline/verbinde), warte auf Werte, veraltet, eingefroren. Grossgeschrieben,
# weil uiautomator den DARGESTELLTEN Text liefert ("VORSCHAU \u00b7 NICHT VERBUNDEN"); verglichen wird ohne Beachtung der Schreibweise (die lauten Baender
# "Keine aktuellen Werte" und "Werte eingefroren" stehen seit 1.41.1 in Normalschrift im Dashboard).
NO_DATA_BANDS = ("VORSCHAU", "VERBUNDEN \u00b7 WARTE", "KEINE AKTUELLEN", "WERTE EINGEFROREN")


def bluetooth_state(texts):
    """'connected' / 'disconnected' aus der Beschreibung des Verbindungspunkts im Dashboard, None wenn er nicht zu sehen ist."""
    if "Bluetooth verbunden" in texts:
        return "connected"
    if "Bluetooth getrennt" in texts:
        return "disconnected"
    return None


def live_rpm(texts):
    """Die Zahl aus der Beschreibung des Drehzahlbalkens ("Drehzahl 2800 rpm"); None bei "Drehzahl nicht verfuegbar"."""
    for text in texts:
        match = re.fullmatch(r"Drehzahl (\d+) rpm", text.strip())
        if match:
            return int(match.group(1))
    return None


def logbook_add_button(texts):
    """Der Knopf zum Anlegen im Logbuch: uiautomator zeigt ihn mit der Beschreibung des Symbols ("Eintrag hinzufuegen"), nicht mit seinem Text "Eintrag" (Release 1.42.0)."""
    return "Eintrag hinzuf\u00fcgen" in texts or "Eintrag" in texts


def no_data_bands(texts):
    """Die Baender unter den Texten, die "noch keine (frischen) Werte" sagen."""
    return [text for text in texts if text.upper().startswith(NO_DATA_BANDS)]


def reconnecting(texts):
    """Das Dashboard zeigt einen Verbindungsversuch ("VORSCHAU \u00b7 VERBINDUNGSVERSUCH 2/5" bzw. "\u2026 VERBINDE \u2026", nach eingefrorenen Werten "WERTE EINGEFROREN \u00b7 VERBINDE NEU")."""
    return any(
        "VERBINDUNGSVERSUCH" in text.upper()
        or text.upper().startswith("VORSCHAU \u00b7 VERBINDE")
        or text.upper().startswith("WERTE EINGEFROREN \u00b7 VERBINDE")
        for text in texts
    )


def data_flows(texts):
    """Werte fliessen: Verbindung steht, der Balken zeigt eine Zahl und kein Band sagt "noch keine Werte"."""
    return bluetooth_state(texts) == "connected" and live_rpm(texts) is not None and not no_data_bands(texts)


def row_button(nodes, row_text, button_text):
    """Mitte (x, y) der Schaltflaeche `button_text` in der Zeile `row_text`, sonst None.

    Eine Zeile ist rund 220 px hoch: Die Schaltflaeche gehoert zur Zeile, wenn ihre Mitte hoechstens zwei Texthoehen von der Mitte
    des Zeilentitels entfernt liegt. Hat die Zeile die Schaltflaeche nicht (verbunden zeigt "Trennen", nicht "Verbinden"), darf es NICHT
    die der Nachbarzeile werden — deshalb gibt es kein "naechste Schaltflaeche", sondern eine feste Grenze. Streifen unter 20 px Hoehe
    (unter die App-Leiste gescrollt) zaehlen nicht.
    """
    visible = [n for n in nodes if n["y2"] - n["y1"] >= 20]
    for row in (n for n in visible if n["t"] == row_text):
        limit = 2 * (row["y2"] - row["y1"])
        for button in (n for n in visible if n["t"] == button_text):
            if abs(button["cy"] - row["cy"]) <= limit:
                return button["cx"], button["cy"]
    return None


def resolve_package(package, simulator):
    """Der Simulator gibt es nur im Debug-Build: mit --simulator ist dessen Paket der Standard."""
    return package or ("de.adv990de.obd2.debug" if simulator else "de.adv990de.obd2")


def simulator_package_error(package, simulator):
    """Meldung, wenn --simulator mit einem Paket ohne Simulator kombiniert wird, sonst None."""
    if simulator and not package.endswith(".debug"):
        return f"--simulator braucht den Debug-Build (Paket auf .debug endend), nicht {package}: der Simulator steht nur dort in der Geraeteliste."
    return None


def poll(fn, timeout, interval, sleep=time.sleep, now=time.monotonic):
    """Ruft fn bis zur ersten wahren Antwort (die zurueckkommt) oder bis zur Frist (dann die letzte Antwort)."""
    deadline = now() + timeout
    while True:
        value = fn()
        if value or now() >= deadline:
            return value
        sleep(interval)


def tap_until(tap, seen, attempts=3, wait=4.0, interval=0.5, sleep=time.sleep, now=time.monotonic):
    """Tippt (`tap()` liefert, ob es etwas zum Antippen gab) und wartet, bis `seen()` wahr ist; kommt es nicht, wird erneut getippt, hoechstens `attempts` Mal.

    Ein einzelner Dump kann in einen Uebergang fallen (Segmente verschieben sich beim Umschalten) oder fehlschlagen: dann stand der Text nicht im Baum oder der Tipp traf ein sich
    bewegendes Ziel. Ohne Tipp wird nur kurz gewartet und neu versucht — nicht auf ein Ziel gewartet, das nie angetippt wurde. Gibt (gelungen, Zahl der Versuche) zurueck.
    """
    for attempt in range(1, attempts + 1):
        tapped = tap()
        if tapped and poll(seen, wait, interval, sleep, now):
            return True, attempt
        if not tapped:
            sleep(interval)
    return False, attempts


def simulator_button(label):
    """Schaltflaeche `label` ("Verbinden"/"Trennen") in der Zeile des Simulators antippen; False, wenn die Zeile sie nicht hat."""
    spot = row_button(dump_nodes(), SIMULATOR_ROW, label)
    if spot:
        tap(*spot)
    return spot is not None


def run_simulator_checks(check, alive):
    """Verbinden, Werte, Trennen, kein Reconnect — gegen den Simulator des Debug-Builds (Geraet entsperrt, Dashboard offen)."""
    tap_bar_text("Mehr")
    time.sleep(2)
    check("Kategorie " + CATEGORY_CONNECTION + " oeffnet", open_settings_category(CATEGORY_CONNECTION))
    check("Simulator-Zeile \"" + SIMULATOR_ROW + "\" bietet Verbinden an", simulator_button("Verbinden"))

    connected = poll(lambda: row_button(dump_nodes(), SIMULATOR_ROW, "Trennen"), timeout=20, interval=1)
    check("Simulator verbunden (Zeile zeigt Trennen)", connected)

    tap_bar_text("Live")
    live = poll(lambda: data_flows(texts()), timeout=25, interval=1)
    t = texts()
    check("Dashboard zeigt Werte vom Simulator", live,
          f"Verbindung {bluetooth_state(t)}, Drehzahl {live_rpm(t)}, Baender {no_data_bands(t)}")

    tap_bar_text("Mehr")
    time.sleep(2)
    open_settings_category(CATEGORY_CONNECTION)
    check("Simulator-Zeile bietet Trennen an", simulator_button("Trennen"))
    disconnected = poll(lambda: row_button(dump_nodes(), SIMULATOR_ROW, "Verbinden"), timeout=15, interval=1)
    check("Simulator getrennt (Zeile zeigt wieder Verbinden)", disconnected)

    tap_bar_text("Live")
    time.sleep(10)   # laenger als die Basisverzoegerung des Reconnects (3 s): nach "Trennen" darf KEIN Versuch folgen
    t = texts()
    check("Nach Trennen kein Reconnect", bluetooth_state(t) == "disconnected" and not reconnecting(t),
          f"Verbindung {bluetooth_state(t)}, Baender {no_data_bands(t)}")
    check("App laeuft nach dem Simulator-Lauf", alive())


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("version")
    parser.add_argument("code")
    parser.add_argument("--package", default=None, help="Standard: de.adv990de.obd2, mit --simulator de.adv990de.obd2.debug")
    parser.add_argument("--simulator", action="store_true", help="zusaetzlich den Datenfluss gegen den ECU-Simulator pruefen (Debug-Build)")
    args = parser.parse_args()
    package = resolve_package(args.package, args.simulator)
    error = simulator_package_error(package, args.simulator)
    if error:
        print(error, file=sys.stderr)
        return 2

    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    if "isKeyguardShowing=true" in adb("shell", "dumpsys", "window").replace(" ", ""):
        print("Geraet gesperrt (isKeyguardShowing=true): bitte entsperren, die Sperre wird nicht umgangen.", file=sys.stderr)
        return 2

    results = []

    def check(name, ok, info=""):
        results.append(bool(ok))
        print(("PASS " if ok else "FAIL ") + name + (" - " + info if info else ""), flush=True)

    def alive():
        return adb("shell", "pidof", package).strip() != ""

    adb("logcat", "-c")
    adb("shell", "am", "force-stop", package)
    time.sleep(1)
    adb("shell", "am", "start", "-n", package + "/de.adv990de.obd2.MainActivity")
    time.sleep(5)
    t = texts()
    check("App startet, Dashboard sichtbar", alive() and "Live" in t and any("DREHZAHL" in x.upper() for x in t), f"{len(t)} Texte")

    for tab, sections in SMOKE_TABS:
        ok, tries = tap_until(lambda: tap_bar_text(tab), lambda: True)
        time.sleep(2.5)
        check(f"Reiter {tab} oeffnet", ok and alive(), f"{tries} Versuche" if tries > 1 else "")
        # Fahrten = Tracks | Fahrten, Fahrzeug = Aktuell | Historie | Logbuch | Info (Umschalter oben auf dem Reiter), Mehr hat keine Bereiche.
        # Ohne Fahrzeug liest "Aktuell" nichts ("Nicht verbunden"); es zaehlt, dass jeder Bereich oeffnet und die App weiterlaeuft.
        for section in sections:
            # Im Logbuch wird auf den Knopf zum Anlegen gewartet (er gehoert dazu, auch ohne Eintraege); ein Tipp, der ein sich bewegendes Segment traf, wird wiederholt.
            expected = (lambda: logbook_add_button(texts())) if section == "Logbuch" else (lambda: True)
            ok, tries = tap_until(lambda: tap_section_text(section), expected)
            time.sleep(1.5)
            check(f"Bereich {section} oeffnet", ok and alive(), f"{tries} Versuche" if tries > 1 else "")
            if section == "Logbuch":
                seen = texts()
                # Schlaegt es fehl, steht die Ursache in der Ausgabe: was auf dem Bildschirm war.
                check("Logbuch zeigt den Knopf Eintrag", logbook_add_button(seen), "" if logbook_add_button(seen) else "gesehen: " + ", ".join(t for t in seen if t)[:300])
    tap_bar_text("Live")
    time.sleep(2)
    check("Reiter Live zurueck", any("DREHZAHL" in x.upper() for x in texts()))

    tap_bar_text("Beenden")
    time.sleep(1.5)
    dialog = [x for x in texts() if "beenden" in x.lower()]
    check("Beenden-Dialog erscheint", len(dialog) >= 2, str(dialog[:3]))
    if not tap_text("Abbrechen"):
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(1)
    check("Dialog geschlossen, App laeuft", alive() and any("DREHZAHL" in x.upper() for x in texts()))

    if args.simulator:
        run_simulator_checks(check, alive)

    tap_bar_text("Mehr")
    time.sleep(2)
    check("Kategorie " + CATEGORY_INFO + " oeffnet", open_settings_category(CATEGORY_INFO))
    nodes = dump_nodes()
    size = screen_size_from_nodes(nodes)
    found = False
    stalled = False
    if size:
        fast, fine = scroll_points(*size)
        for step in range(40):
            spot = find_text(nodes, "App-Info")
            if spot:
                tap(*spot)
                found = True
                break
            for _ in range(FAST_SWIPES if step == 0 else 1):
                swipe(*(fast if step == 0 else fine))
            time.sleep(0.8)
            before, nodes = nodes, dump_nodes()
            if scroll_stalled(before, nodes):   # Ende der Liste oder Wischen ohne Wirkung: nicht weitere 40 Schritte suchen
                stalled = True
                break
    check("Zeile App-Info gefunden", found,
          "" if found else (f"Bildschirm {size}, " + ("die Liste bewegte sich nicht mehr" if stalled else "nicht gefunden")))
    time.sleep(2)
    t = texts()
    check(f"App-Info nennt Version {args.version}", any(args.version in x for x in t), str([x for x in t if args.version in x][:2]))
    check(f"App-Info nennt Build {args.code}", any(args.code == x.strip() for x in t) or any(args.code in x for x in t),
          str([x for x in t if args.code in x][:2]))
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(1)

    log = adb("logcat", "-d", "-b", "crash") + adb("logcat", "-d", "-s", "AndroidRuntime:E")
    bad = [line for line in log.splitlines() if "FATAL EXCEPTION" in line or ("Process " + package) in line]
    check("Logcat ohne Absturz", not bad, str(bad[:2]))
    check("Prozess lebt am Ende", alive())

    ok = all(results)
    print("ALL PASS" if ok else "FAILURES", flush=True)
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
