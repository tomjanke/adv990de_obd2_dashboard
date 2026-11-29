package de.adv990de.obd2.map

import de.adv990de.obd2.track.TrackPoint
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sinh

/*
 * Welche Kacheln die Karte eines Tracks enthaelt (Entwurf `<intern>/superpowers/specs/2026-11-29-track-maps-design.md`, Memory `map-integration-2026-11-22`):
 *  - die **Flaeche**: das Rechteck des Tracks plus 30 % je Seite (mindestens 3 km), Stufe 0 bis 12 vollstaendig — damit ist die Uebersicht der Trackansicht auch bei anderem Seitenverhaeltnis
 *    und beim Verschieben gefuellt;
 *  - der **Korridor**: alle Kacheln, die einen Streifen von +-1,5 km um die Linie beruehren, Stufe 13 bis 15.
 * Reine Rechnung ohne Android. Die Grenzen schuetzen vor Tracks, die einen Kontinent durchqueren (Millionen Kacheln); sie sind meine Wahl und stehen in [TileLimits].
 */

/** Der Rand der Flaeche je Seite, als Anteil der Ausdehnung des Tracks (Nutzerentscheidung vom 2026-11-29: 30 %). */
const val AREA_MARGIN_SHARE = 0.30

/** Der Rand der Flaeche ist mindestens so breit (Meter), damit auch ein sehr kurzer Track eine brauchbare Flaeche hat. */
const val AREA_MIN_MARGIN_M = 3_000.0

/** Die halbe Breite des Korridors (Meter; Nutzerentscheidung vom 2026-11-29: 1,5 km). */
const val CORRIDOR_HALF_WIDTH_M = 1_500.0

/** Der Korridor wird an Stuetzpunkten gebildet, die mindestens so weit (Meter) auseinander liegen; Wege zwischen zwei Punkten werden in diesen Schritten abgetastet. */
private const val CORRIDOR_STEP_M = 250.0

/** Hoechste Stufe der Flaeche (Nutzerentscheidung 2026-11-29: Variante B, Stufe 12) und die hoechste Stufe des Korridors. */
const val AREA_MAX_ZOOM = 12
const val CORRIDOR_MAX_ZOOM = 15

private const val METERS_PER_DEGREE = 111_320.0
private const val MAX_MERCATOR_LAT = 85.0511

/** Die Grenzen des Planes (meine Wahl): Flaeche hoechstens [maxAreaTiles] Kacheln ueber alle Stufen, nie unter Stufe [minAreaZoom]; Korridor hoechstens [maxCorridorTiles]. */
data class TileLimits(val maxAreaTiles: Int = 16_000, val minAreaZoom: Int = 8, val maxCorridorTiles: Int = 60_000)

/** Das Ergebnis der Planung. */
sealed interface TilePlanResult {
    /** Der Track hat keinen brauchbaren Punkt. */
    data object NoPoints : TilePlanResult

    /** Die Flaeche oder der Korridor waeren groesser als die Grenzen. */
    data class TooLarge(val area: Boolean) : TilePlanResult

    /**
     * [tiles] sind alle Kacheln der Karte, **aufsteigend nach PMTiles-Kennung** ([ids] parallel dazu), ohne Doppelte. Die Flaeche reicht bis [areaMaxZoom], der Korridor beginnt bei [corridorMinZoom]
     * (= [areaMaxZoom] + 1) und endet bei [CORRIDOR_MAX_ZOOM]. Die Grenzen der Datei in Grad: [minLon], [minLat], [maxLon], [maxLat].
     */
    class Plan(
        val tiles: List<TileKey>,
        val ids: LongArray,
        val areaMaxZoom: Int,
        val minLon: Double,
        val minLat: Double,
        val maxLon: Double,
        val maxLat: Double,
    ) : TilePlanResult {
        val corridorMinZoom: Int get() = areaMaxZoom + 1
        val minZoom: Int get() = 0
        val maxZoom: Int get() = CORRIDOR_MAX_ZOOM
    }
}

fun planTrackTiles(points: List<TrackPoint>, limits: TileLimits = TileLimits()): TilePlanResult {
    val valid = points.filter { it.lat.isFinite() && it.lon.isFinite() && it.lat in -90.0..90.0 && it.lon in -180.0..180.0 }
    if (valid.isEmpty()) return TilePlanResult.NoPoints

    // ── Flaeche ──────────────────────────────────────────────────────────────────────────────────────────────
    val trackSouth = valid.minOf { it.lat }
    val trackNorth = valid.maxOf { it.lat }
    val trackWest = valid.minOf { it.lon }
    val trackEast = valid.maxOf { it.lon }
    val midLat = (trackSouth + trackNorth) / 2
    val minMarginLat = AREA_MIN_MARGIN_M / METERS_PER_DEGREE
    val minMarginLon = AREA_MIN_MARGIN_M / (METERS_PER_DEGREE * max(0.05, cos(Math.toRadians(midLat))))
    val marginLat = max((trackNorth - trackSouth) * AREA_MARGIN_SHARE, minMarginLat)
    val marginLon = max((trackEast - trackWest) * AREA_MARGIN_SHARE, minMarginLon)
    val south = (trackSouth - marginLat).coerceAtLeast(-MAX_MERCATOR_LAT)
    val north = (trackNorth + marginLat).coerceAtMost(MAX_MERCATOR_LAT)
    val west = (trackWest - marginLon).coerceAtLeast(-180.0)
    val east = (trackEast + marginLon).coerceAtMost(180.0)

    var areaMax = -1
    var cumulative = 0L
    val counts = IntArray(AREA_MAX_ZOOM + 1)
    for (z in 0..AREA_MAX_ZOOM) {
        val nw = tileContaining(north, west, z)
        val se = tileContaining(south, east, z)
        val count = (se.x - nw.x + 1).toLong() * (se.y - nw.y + 1)
        cumulative += count
        if (cumulative > limits.maxAreaTiles) break
        counts[z] = count.toInt()
        areaMax = z
    }
    if (areaMax < limits.minAreaZoom) return TilePlanResult.TooLarge(area = true)

    val tiles = HashSet<TileKey>()
    for (z in 0..areaMax) {
        val nw = tileContaining(north, west, z)
        val se = tileContaining(south, east, z)
        for (x in nw.x..se.x) for (y in nw.y..se.y) tiles.add(TileKey(z, x, y))
    }

    // ── Korridor ─────────────────────────────────────────────────────────────────────────────────────────────
    val corridorMin = areaMax + 1
    var corridorTiles = 0
    var corridorSouth = south
    var corridorNorth = north
    var corridorWest = west
    var corridorEast = east
    fun addAround(lat: Double, lon: Double): Boolean {
        val dLat = CORRIDOR_HALF_WIDTH_M / METERS_PER_DEGREE
        val dLon = CORRIDOR_HALF_WIDTH_M / (METERS_PER_DEGREE * max(0.05, cos(Math.toRadians(lat))))
        corridorSouth = min(corridorSouth, lat - dLat)
        corridorNorth = max(corridorNorth, lat + dLat)
        corridorWest = min(corridorWest, lon - dLon)
        corridorEast = max(corridorEast, lon + dLon)
        for (z in corridorMin..CORRIDOR_MAX_ZOOM) {
            val nw = tileContaining((lat + dLat).coerceAtMost(MAX_MERCATOR_LAT), (lon - dLon).coerceAtLeast(-180.0), z)
            val se = tileContaining((lat - dLat).coerceAtLeast(-MAX_MERCATOR_LAT), (lon + dLon).coerceAtMost(180.0), z)
            for (x in nw.x..se.x) for (y in nw.y..se.y) {
                val key = TileKey(z, x, y)
                if (key in tiles) continue
                if (distanceToTileM(lat, lon, key) <= CORRIDOR_HALF_WIDTH_M) {
                    tiles.add(key)
                    corridorTiles++
                    if (corridorTiles > limits.maxCorridorTiles) return false
                }
            }
        }
        return true
    }
    if (corridorMin <= CORRIDOR_MAX_ZOOM) {
        var lastLat = valid[0].lat
        var lastLon = valid[0].lon
        if (!addAround(lastLat, lastLon)) return TilePlanResult.TooLarge(area = false)
        for (i in 1 until valid.size) {
            val p = valid[i]
            val distance = distanceM(lastLat, lastLon, p.lat, p.lon)
            if (distance < CORRIDOR_STEP_M && i != valid.size - 1) continue
            // Der Weg von der letzten Stuetzstelle zu p in Schritten von hoechstens CORRIDOR_STEP_M abtasten.
            val steps = max(1, ceil(distance / CORRIDOR_STEP_M).toInt())
            for (s in 1..steps) {
                val t = s.toDouble() / steps
                if (!addAround(lastLat + (p.lat - lastLat) * t, lastLon + (p.lon - lastLon) * t)) return TilePlanResult.TooLarge(area = false)
            }
            lastLat = p.lat
            lastLon = p.lon
        }
    }

    val keyed = tiles.map { it to tileId(it)!! }.sortedBy { it.second }
    return TilePlanResult.Plan(
        tiles = keyed.map { it.first },
        ids = LongArray(keyed.size) { keyed[it].second },
        areaMaxZoom = areaMax,
        minLon = corridorWest.coerceIn(-180.0, 180.0),
        minLat = corridorSouth.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT),
        maxLon = corridorEast.coerceIn(-180.0, 180.0),
        maxLat = corridorNorth.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT),
    )
}

/** Der Abstand (Meter) von einem Ort zum Rechteck der Kachel [key]; 0 im Inneren. Naeherung ueber Meter je Grad am Ort (reicht auf 1,5 km). */
internal fun distanceToTileM(lat: Double, lon: Double, key: TileKey): Double {
    val west = tileWestDeg(key.x, key.z)
    val east = tileWestDeg(key.x + 1, key.z)
    val north = Math.toDegrees(atan(sinh(tileNorthY(key.y, key.z))))
    val south = Math.toDegrees(atan(sinh(tileNorthY(key.y + 1, key.z))))
    val dLatDeg = max(max(south - lat, lat - north), 0.0)
    val dLonDeg = max(max(west - lon, lon - east), 0.0)
    val dy = dLatDeg * METERS_PER_DEGREE
    val dx = dLonDeg * METERS_PER_DEGREE * max(0.05, cos(Math.toRadians(lat)))
    return hypot(dx, dy)
}

/** Der Abstand (Meter) zweier Orte (ebene Naeherung, genau genug fuer Stuetzstellen von hoechstens einigen Kilometern; ueber groessere Weiten gewollt eher zu kurz als zu lang). */
private fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dy = (lat2 - lat1) * METERS_PER_DEGREE
    val dx = (lon2 - lon1) * METERS_PER_DEGREE * cos(Math.toRadians((lat1 + lat2) / 2))
    return hypot(dx, dy)
}
