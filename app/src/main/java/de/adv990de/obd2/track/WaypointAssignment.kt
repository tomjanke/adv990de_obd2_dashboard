package de.adv990de.obd2.track

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/** So viele Zeichen des Namens eines Wegpunkts werden gespeichert; GPX-Dateien nennen mitunter ganze Absaetze. */
const val WAYPOINT_NAME_MAX = 100

/** Der Rand um das Rechteck eines Tracks, mindestens so viele Meter (meine Wahl, ungemessen). */
internal const val WAYPOINT_AREA_MIN_MARGIN_M = 500.0

/** Der Rand um das Rechteck eines Tracks als Anteil seiner groesseren Seite (meine Wahl, ungemessen). */
internal const val WAYPOINT_AREA_MARGIN_SHARE = 0.10

/** Hoechstens so weit nach Norden oder Sueden rechnet der Rand in Laengengraden (die Kosinus-Naeherung bricht an den Polen). */
private const val MAX_LAT_FOR_MARGIN = 89.0

private val METERS_PER_DEGREE = EARTH_RADIUS_M * PI / 180.0

/** Ein Name ohne Randleerraum, hoechstens [WAYPOINT_NAME_MAX] Zeichen; `null`, wenn nichts uebrig bleibt. */
fun normalizeWaypointName(raw: String?): String? = raw?.trim()?.take(WAYPOINT_NAME_MAX)?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Der Kartenbereich eines Tracks: sein Rechteck [bounds] plus ein Rand von mindestens [WAYPOINT_AREA_MIN_MARGIN_M] Metern, bei grossen Tracks [WAYPOINT_AREA_MARGIN_SHARE] ihrer
 * groesseren Seite. Das ist der Ausschnitt, den die Ansicht des Tracks ungefaehr zeigt. **Der Datumsgrenzen-Umbruch ist nicht beruecksichtigt** (ein Track ueber den 180. Laengengrad
 * hat ohnehin ein Rechteck ueber die ganze Welt): die Grenzen werden auf −180 bis 180 geklemmt.
 */
fun trackMapArea(bounds: TrackBounds): TrackBounds {
    val midLat = (bounds.minLat + bounds.maxLat) / 2
    val heightM = (bounds.maxLat - bounds.minLat) * METERS_PER_DEGREE
    val widthM = (bounds.maxLon - bounds.minLon) * METERS_PER_DEGREE * cos(Math.toRadians(midLat))
    val marginM = max(WAYPOINT_AREA_MIN_MARGIN_M, WAYPOINT_AREA_MARGIN_SHARE * max(abs(heightM), abs(widthM)))
    val dLat = marginM / METERS_PER_DEGREE
    // Die Laenge ist nach Norden und Sueden schmaler: gerechnet wird mit der Breite, an der ein Meter die meisten Grad ausmacht.
    val widestLat = min(MAX_LAT_FOR_MARGIN, max(abs(bounds.minLat), abs(bounds.maxLat)) + dLat)
    val dLon = marginM / (METERS_PER_DEGREE * cos(Math.toRadians(widestLat)))
    return TrackBounds(
        minLat = max(-90.0, bounds.minLat - dLat),
        maxLat = min(90.0, bounds.maxLat + dLat),
        minLon = max(-180.0, bounds.minLon - dLon),
        maxLon = min(180.0, bounds.maxLon + dLon),
    )
}

/**
 * Die Wegpunkte, die zu einem Track gehoeren: die im Kartenbereich seines Rechtecks ([trackMapArea]; die Grenze zaehlt mit). Dieselbe Regel gilt fuer jeden Track einer Datei, ein Wegpunkt
 * kann also zu mehreren Tracks gehoeren; einer ausserhalb jedes Kartenbereichs gehoert zu keinem. Die Reihenfolge der Datei bleibt.
 */
fun assignWaypoints(waypoints: List<Waypoint>, bounds: TrackBounds): List<Waypoint> {
    if (waypoints.isEmpty()) return emptyList()
    val area = trackMapArea(bounds)
    return waypoints.filter { it.lat in area.minLat..area.maxLat && it.lon in area.minLon..area.maxLon }
}
