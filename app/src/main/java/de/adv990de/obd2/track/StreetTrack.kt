package de.adv990de.obd2.track

import de.adv990de.obd2.map.RoadIndex
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.map.TileKey
import de.adv990de.obd2.map.metersPerTileUnit
import de.adv990de.obd2.map.nearestStreet
import de.adv990de.obd2.map.pointInTile
import de.adv990de.obd2.map.STREET_MAX_DISTANCE_M
import de.adv990de.obd2.map.tileContaining
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.concurrent.atomic.AtomicReferenceArray

/*
 * Die Strassen entlang eines Tracks. Die Linie wird in Abschnitte von [STREET_SECTION_M] geteilt; je Abschnitt wird **einmal** gefragt, welche Strasse dort liegt (Mitte des Abschnitts,
 * Richtung ueber +-[DIRECTION_WINDOW_M] gemittelt, damit ein einzelner Fix die Richtung nicht kippt) und das Ergebnis gemerkt. So kostet die Frage waehrend der Fahrt nur einen Zugriff, und
 * [StreetTrack.precompute] rechnet die naechsten [STREET_AHEAD_M] im Hintergrund voraus. **Positionen und Namen stehen in keinem Log.** Ohne Android (die Kacheln kommen ueber [indexOf]).
 */

/** Laenge eines Abschnitts (Meter) — meine Wahl: kuerzer als jede Strasse, die man bemerkt, laenger als das Rauschen einer Position. */
const val STREET_SECTION_M = 25.0

/** So weit voraus (Meter) rechnet [StreetTrack.precompute]. */
const val STREET_AHEAD_M = 2_000.0

/** Die Richtung des Abschnitts ist die zwischen den Punkten so weit vor und hinter seiner Mitte (Meter). */
private const val DIRECTION_WINDOW_M = 20.0

/** Die Stufen, in denen nach der Strasse gesucht wird: die hoechste der Karte eines Tracks zuerst (Korridor), dann die darunter. */
private val STREET_ZOOMS = intArrayOf(15, 14)

/** Was fuer einen Abschnitt bekannt ist. */
sealed interface StreetLookup {
    /** Noch nicht berechnet. */
    data object Unknown : StreetLookup

    /** Berechnet: an dieser Stelle liegt keine benannte Strasse (oder die Karte hat dort keine Kachel). */
    data object None : StreetLookup

    data class Street(val name: StreetName) : StreetLookup
}

class StreetTrack(
    private val line: FollowLine,
    private val indexOf: suspend (TileKey) -> RoadIndex?,
) {
    private val sections = (kotlin.math.ceil(line.totalM / STREET_SECTION_M).toInt() + 1).coerceAtLeast(1)
    private val memo = AtomicReferenceArray<StreetLookup>(sections)

    private fun sectionOf(alongM: Double): Int = (alongM / STREET_SECTION_M).toInt().coerceIn(0, sections - 1)

    /** Was fuer die Stelle [alongM] bekannt ist; rechnet nichts. */
    fun streetAt(alongM: Double): StreetLookup = memo.get(sectionOf(alongM)) ?: StreetLookup.Unknown

    /** Berechnet die Abschnitte von etwas vor [fromAlongM] bis [aheadM] Meter dahinter, soweit noch nicht bekannt. */
    suspend fun precompute(fromAlongM: Double, aheadM: Double = STREET_AHEAD_M) {
        if (!line.canFollow) return
        val first = (sectionOf(fromAlongM) - 1).coerceAtLeast(0)
        val last = sectionOf(fromAlongM + aheadM)
        for (s in first..last) {
            currentCoroutineContext().ensureActive()
            if (memo.get(s) != null) continue
            memo.set(s, compute(s))
        }
    }

    private suspend fun compute(section: Int): StreetLookup {
        val mid = ((section + 0.5) * STREET_SECTION_M).coerceAtMost(line.totalM)
        val a = line.pointAt(mid - DIRECTION_WINDOW_M)
        val b = line.pointAt(mid + DIRECTION_WINDOW_M)
        val bearing = if (a.lat == b.lat && a.lon == b.lon) line.bearingAt(line.segmentAt(mid)) else bearingDeg(a, b)
        val p = line.pointAt(mid)
        for (zoom in STREET_ZOOMS) {
            val key = tileContaining(p.lat, p.lon, zoom)
            val found = streetIn(key, p, bearing)
            if (found != null) return StreetLookup.Street(found)
        }
        return StreetLookup.None
    }

    /** Die Strasse in [key] und, liegt der Punkt nahe an einer Kante, in den Nachbarkacheln (eine Strasse am Rand steht dort oft nur in der Nachbarkachel). */
    private suspend fun streetIn(key: TileKey, p: TrackPoint, bearing: Double): StreetName? {
        val own = indexOf(key)
        if (own != null) nearestStreet(own, key, p.lat, p.lon, bearing)?.let { return it }
        val extent = own?.extent ?: 4096
        val (px, py) = pointInTile(key, p.lat, p.lon, extent)
        val reach = STREET_MAX_DISTANCE_M / metersPerTileUnit(key, p.lat, extent)
        val last = (1 shl key.z) - 1
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0) continue
            val near = (dx == 0 || (dx < 0 && px < reach) || (dx > 0 && px > extent - reach)) && (dy == 0 || (dy < 0 && py < reach) || (dy > 0 && py > extent - reach))
            val nx = key.x + dx; val ny = key.y + dy
            if (!near || nx < 0 || ny < 0 || nx > last || ny > last) continue
            val nKey = TileKey(key.z, nx, ny)
            val idx = indexOf(nKey) ?: continue
            nearestStreet(idx, nKey, p.lat, p.lon, bearing)?.let { return it }
        }
        return null
    }
}
