---
paths:
  - "app/src/**/Street*"
  - "app/src/**/Road*"
  - "app/src/**/FollowSession*"
  - "app/src/**/ui/tracks/StreetNameLine*"
---

# Regeln: Straßenname beim Nachfahren

### Straßenname beim Nachfahren (2026-12-01, gebaut und committet, nicht released)

Auf Wunsch des Nutzers zeigen Trackansicht, Roadbook-HUD und (nur wenn der Name dort einzeilig bleibt) die Statuszeile den Straßennamen der Karte. Entwurf und Plan: `<intern>/superpowers/specs|plans/2026-12-01-street-name*.md`; ausführliche Fassung mit Spike, Messungen und Mutationsproben: `docs/claude-history/lange-absaetze.md` (Nr. 13).

- **Entscheidungen des Nutzers:** Ansatz 2 (Fußpunkt auf dem Track plus Track-Richtung, je Abschnitt gemerkt und vorausgerechnet); **abseits des Tracks (> 30 m) verschwindet der Name**; Statuszeile nur bei einzeiligem Platz, sonst der Trackstatus.
- **Aufbau:** `map/RoadIndex.kt` (benannte Linien einer Kachel; schließt `rail`, Servicewege, Fuß-/Radwege und Pfade aus — Bahnlinien tragen sonst Namen), `map/StreetLocator.kt` (`nearestStreet`: nächste Linie ≤ 30 m, Richtung ≤ 35° ohne Vorzeichen), `map/StreetIndexCache.kt` (LRU 6, fehlende Kachel als „leer“ gemerkt), `track/StreetTrack.kt` (Abschnitte von 25 m, Vorausrechnung 2000 m, Stufe 15 dann 14), `track/StreetNameStability.kt` (2 Fixe bis ein neuer Name gilt, 10 s Halten), `track/StreetSource.kt` mit `data/TrackMapStreetSource.kt` und `di/StreetModule.kt`, `FollowReading.Following.streetName`. `FollowSession` baut den Namen an **einer** Stelle (`streetNameFor`) und baut ihre Straßen neu, wenn sich die Karte des Tracks ändert (`StreetSource.mapRevision`).
- **Oberfläche:** `ui/tracks/StreetNameLine.kt` (Schild mit `ref`, Name einzeilig, schrumpft bis 12 sp, „–“ ohne Straße); in der Trackansicht erste Zeile des Bedienblocks (fester Platz, sobald der Track eine Karte hat); im HUD links unter Pfeil und Zahlen (nur volle Fassung, macht das HUD nicht höher, **nicht** in der TalkBack-Beschreibung); in der Statuszeile „Name · Rest“ nach gemessener Breite (TextMeasurer).
- **Positionen und Namen stehen in keinem Log** (`StreetNameSourceTest` liest den Quelltext).
