package de.adv990de.obd2.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sinh

class StreetLocatorTest {
    private val key = TileKey(15, 17160, 11112)
    private val n = 2.0.pow(15)
    // Mitte der Kachel, unabhaengig von der Umrechnung der App gerechnet.
    private val lon = (key.x + 0.5) / n * 360.0 - 180.0
    private val lat = Math.toDegrees(atan(sinh(PI * (1 - 2 * (key.y + 0.5) / n))))
    private val unitsPerMeter = 4096 * n / (2 * PI * 6378137.0 * cos(Math.toRadians(lat)))
    private fun m(meters: Double) = (meters * unitsPerMeter).toInt()
    private val c = 2048

    private fun road(name: String?, ref: String? = null, vararg pts: Pair<Int, Int>) =
        RoadSegment(name, ref, listOf(IntArray(pts.size * 2) { if (it % 2 == 0) pts[it / 2].first else pts[it / 2].second }), pts.minOf { it.first }, pts.minOf { it.second }, pts.maxOf { it.first }, pts.maxOf { it.second })

    private fun idx(vararg r: RoadSegment) = RoadIndex(4096, r.toList())
    private fun eastWest(name: String, dyMeters: Double = 0.0, ref: String? = null) = road(name, ref, 0 to c + m(dyMeters), 4096 to c + m(dyMeters))
    private fun northSouth(name: String, dxMeters: Double = 0.0) = road(name, null, c + m(dxMeters) to 0, c + m(dxMeters) to 4096)

    @Test fun aRoadUnderThePointInTheRightDirectionIsFound() {
        assertEquals(StreetName("Hanauer Landstraße", null), nearestStreet(idx(eastWest("Hanauer Landstraße")), key, lat, lon, 90.0))
    }

    @Test fun theOppositeDirectionAndSlightDeviationStillMatch() {
        val i = idx(eastWest("A"))
        assertEquals("A", nearestStreet(i, key, lat, lon, 270.0)?.name)
        assertEquals("A", nearestStreet(i, key, lat, lon, 90.0 + 30.0)?.name)
        assertEquals("A", nearestStreet(i, key, lat, lon, 90.0 - 30.0)?.name)
    }

    @Test fun aRoadBeyondThirtyMetresIsNotFoundButTwentyEightIs() {
        assertEquals("A", nearestStreet(idx(eastWest("A", dyMeters = 28.0)), key, lat, lon, 90.0)?.name)
        assertNull(nearestStreet(idx(eastWest("A", dyMeters = 33.0)), key, lat, lon, 90.0))
    }

    @Test fun aCrossingRoadIsNotTakenAndTheOneInTheRightDirectionWins() {
        assertNull(nearestStreet(idx(northSouth("Quer")), key, lat, lon, 90.0))
        assertEquals("Längs", nearestStreet(idx(northSouth("Quer"), eastWest("Längs", dyMeters = 12.0)), key, lat, lon, 90.0)?.name)
    }

    @Test fun ofTwoParallelRoadsTheNearerWins() {
        assertEquals("Nah", nearestStreet(idx(eastWest("Fern", dyMeters = 20.0), eastWest("Nah", dyMeters = 5.0)), key, lat, lon, 90.0)?.name)
    }

    @Test fun anAlignedRoadBeatsASlightlyNearerButAngledOne() {
        // 4 m weg, aber 33 Grad schief, gegen 8 m weg und genau parallel: die gerade gewinnt (Wertung = Abstand + Winkelstrafe).
        val angled = road("Schief", null, c - m(100.0) to c + m(4.0) - m(65.0), c + m(100.0) to c + m(4.0) + m(65.0))
        val straight = eastWest("Gerade", dyMeters = 8.0)
        assertEquals("Gerade", nearestStreet(idx(angled, straight), key, lat, lon, 90.0)?.name)
    }

    @Test fun aRefOnlyRoadIsReturnedWithoutAName() {
        assertEquals(StreetName(null, "B 8"), nearestStreet(idx(road(null, "B 8", 0 to c, 4096 to c)), key, lat, lon, 90.0))
    }

    @Test fun theSegmentEndsAreRespected() {
        // Die Linie endet 50 m vor dem Punkt.
        val short = road("Kurz", null, 0 to c, c - m(50.0) to c)
        assertNull(nearestStreet(idx(short), key, lat, lon, 90.0))
    }

    @Test fun aRoadMoreThanThirtyFiveDegreesOffIsNotTakenButThirtyIs() {
        // Linie 40 Grad gegen Ost gedreht (Suedost): Fahrtrichtung Ost passt nicht, 30 Grad passen.
        val dx = m(100.0)
        val dy = (dx * Math.tan(Math.toRadians(40.0))).toInt()
        val steep = road("Steil", null, c - dx to c - dy, c + dx to c + dy)
        assertNull(nearestStreet(idx(steep), key, lat, lon, 90.0))
        assertEquals("Steil", nearestStreet(idx(steep), key, lat, lon, 90.0 + 40.0)?.name)
    }

    @Test fun theDirectionOfADiagonalRoadIsNotMirrored() {
        // Linie von Suedwest nach Nordost (Tile-y waechst nach Sueden): Peilung 45 Grad passt, 135 Grad (Suedost) nicht.
        val d = m(100.0)
        val ne = road("Nordost", null, c - d to c + d, c + d to c - d)
        assertEquals("Nordost", nearestStreet(idx(ne), key, lat, lon, 45.0)?.name)
        assertNull(nearestStreet(idx(ne), key, lat, lon, 135.0))
    }

    @Test fun theEndOfALineCountsAsItsEndNotAsAnInfiniteLine() {
        // Die Linie endet 25 m vor dem Punkt und liegt 20 m seitlich: die Luftlinie zum Ende sind rund 32 m, die Senkrechte zur verlaengerten Linie nur 20 m.
        val end = road("Kurz", null, 0 to c + m(20.0), c - m(25.0) to c + m(20.0))
        assertNull(nearestStreet(idx(end), key, lat, lon, 90.0))
    }

    @Test fun anEmptyIndexAndNonFiniteInputsGiveNull() {
        assertNull(nearestStreet(RoadIndex.EMPTY, key, lat, lon, 90.0))
        assertNull(nearestStreet(idx(eastWest("A")), key, Double.NaN, lon, 90.0))
        assertNull(nearestStreet(idx(eastWest("A")), key, lat, lon, Double.NaN))
    }

    @Test fun theAxisDifferenceWrapsAround() {
        assertEquals(10.0, axisDifferenceDeg(355.0, 5.0), 1e-9)
        assertEquals(10.0, axisDifferenceDeg(175.0, 5.0), 1e-9)
        assertEquals(90.0, axisDifferenceDeg(0.0, 90.0), 1e-9)
        assertEquals(0.0, axisDifferenceDeg(180.0, 0.0), 1e-9)
    }
}
