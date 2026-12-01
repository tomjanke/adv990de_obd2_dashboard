package de.adv990de.obd2.map

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/*
 * Welche Strasse liegt an einem Punkt, in einer Richtung? Ein Punkt (Breite, Laenge) wird in die Koordinaten einer Kachel gelegt, dann zaehlt die naechste benannte Linie, die hoechstens
 * [STREET_MAX_DISTANCE_M] entfernt liegt und deren Richtung hoechstens [STREET_MAX_ANGLE_DEG] von der gefragten abweicht — die Richtung gilt ohne Vorzeichen (eine Strasse laeuft in beide
 * Richtungen), damit eine parallele Nebenstrasse oder eine kreuzende nicht gewinnt. **Die Grenzen sind meine Schaetzung, nicht an Fahrten abgestimmt.**
 */

/** Hoechstens so weit (Meter) darf die Strasse vom Punkt entfernt liegen: ein GPS-Fix schwankt um 5 bis 15 m, eine Strasse in OSM liegt auf wenige Meter genau. */
const val STREET_MAX_DISTANCE_M = 30.0

/** Hoechstens so viel (Grad, ohne Vorzeichen) darf die Richtung der Strasse von der gefragten abweichen. */
const val STREET_MAX_ANGLE_DEG = 35.0

/** Beim Wettstreit zaehlt eine Abweichung der Richtung um die ganze Grenze so viel wie diese Meter Abstand. */
private const val ANGLE_PENALTY_M = 15.0

/** Radius der Kugel der Web-Mercator-Kacheln (Meter). */
private const val WEB_MERCATOR_RADIUS_M = 6_378_137.0

/** Der Name einer Strasse: [name] (lokale Sprache der Karte) und/oder [ref] („B 8“); mindestens eines ist gesetzt. */
data class StreetName(val name: String?, val ref: String?) {
    val isEmpty: Boolean get() = name.isNullOrBlank() && ref.isNullOrBlank()

    /** „B 8 · Hanauer Landstraße“: so steht es in der Beschreibung fuer TalkBack. */
    val text: String get() = listOfNotNull(ref?.takeIf { it.isNotBlank() }, name?.takeIf { it.isNotBlank() }).joinToString(" · ")
}

/** Die Lage von (Breite, Laenge) in den Koordinaten der Kachel [key] mit der Kantenlaenge [extent]; ausserhalb der Kachel sind die Werte kleiner 0 oder groesser [extent]. */
internal fun pointInTile(key: TileKey, lat: Double, lon: Double, extent: Int): Pair<Double, Double> {
    val n = 2.0.pow(key.z)
    val latRad = Math.toRadians(lat)
    val fx = (lon + 180.0) / 360.0 * n - key.x
    val fy = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n - key.y
    return fx * extent to fy * extent
}

/** Meter je Einheit der Kachelkoordinaten auf der Breite [lat] (beide Achsen gleich: Mercator ist winkeltreu). */
internal fun metersPerTileUnit(key: TileKey, lat: Double, extent: Int): Double =
    2.0 * PI * WEB_MERCATOR_RADIUS_M * cos(Math.toRadians(lat)) / (2.0.pow(key.z) * extent)

/**
 * Die Strasse an (Breite, Laenge) in der Fahrtrichtung [bearingDeg] (Grad im Uhrzeigersinn von Norden), gesucht im [index] der Kachel [key]; `null`, wenn keine passt.
 */
fun nearestStreet(index: RoadIndex, key: TileKey, lat: Double, lon: Double, bearingDeg: Double): StreetName? {
    if (index.isEmpty || !lat.isFinite() || !lon.isFinite() || !bearingDeg.isFinite()) return null
    val (px, py) = pointInTile(key, lat, lon, index.extent)
    val mpu = metersPerTileUnit(key, lat, index.extent)
    val reach = STREET_MAX_DISTANCE_M / mpu
    var best: RoadSegment? = null
    var bestScore = Double.MAX_VALUE
    for (road in index.roads) {
        if (px < road.minX - reach || px > road.maxX + reach || py < road.minY - reach || py > road.maxY + reach) continue
        for (part in road.parts) {
            var i = 0
            while (i + 3 < part.size) {
                val ax = part[i].toDouble(); val ay = part[i + 1].toDouble()
                val bx = part[i + 2].toDouble(); val by = part[i + 3].toDouble()
                i += 2
                val dx = bx - ax; val dy = by - ay
                val len2 = dx * dx + dy * dy
                if (len2 == 0.0) continue
                val t = (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0.0, 1.0)
                val distM = hypot(px - (ax + t * dx), py - (ay + t * dy)) * mpu
                if (distM > STREET_MAX_DISTANCE_M) continue
                // Tile-y waechst nach unten (Sueden): die Richtung nach Norden ist -dy.
                val segBearing = Math.toDegrees(atan2(dx, -dy))
                val angle = axisDifferenceDeg(segBearing, bearingDeg)
                if (angle > STREET_MAX_ANGLE_DEG) continue
                val score = distM + angle / STREET_MAX_ANGLE_DEG * ANGLE_PENALTY_M
                if (score < bestScore) { bestScore = score; best = road }
            }
        }
    }
    return best?.let { StreetName(it.name, it.ref) }
}

/** Der Unterschied zweier Richtungen ohne Vorzeichen der Fahrtrichtung: 0 bis 90 Grad (eine Strasse laeuft in beide Richtungen). */
internal fun axisDifferenceDeg(a: Double, b: Double): Double {
    val d = abs(((a - b) % 180.0 + 180.0) % 180.0)
    return if (d > 90.0) 180.0 - d else d
}
