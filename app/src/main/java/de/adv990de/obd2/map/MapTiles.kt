package de.adv990de.obd2.map

/**
 * Die Karte eines Tracks, wie der Zeichner sie braucht: der Leser [archive] und was wir ueber die Datei wissen ([info]). Die Datei deckt die Flaeche der Trackansicht (Stufe 0 bis 12) und den
 * Korridor um die Linie (Stufe 13 bis 15) ab (`TrackTilePlan.kt`).
 */
class MapTiles(val archive: PmTilesArchive, val info: MapInfo)
