package de.adv990de.obd2.map

import de.adv990de.obd2.track.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.cos

class TrackTilePlanTest {

    private fun pt(lat: Double, lon: Double) = TrackPoint(null, lat, lon, null, null, null)

    /** Ein Weg von rund [km] Kilometern nach Nordosten bei Frankfurt, mit einem Punkt etwa alle 10 m. */
    private fun commute(km: Double = 13.0, startLat: Double = 50.12, startLon: Double = 8.65): List<TrackPoint> {
        val n = (km * 100).toInt()
        return (0..n).map { i ->
            val t = i / n.toDouble()
            pt(startLat + 0.07 * t, startLon + 0.09 * t + 0.01 * kotlin.math.sin(t * 20))
        }
    }

    private fun plan(points: List<TrackPoint>, limits: TileLimits = TileLimits()) = planTrackTiles(points, limits)

    private fun TilePlanResult.asPlan() = this as TilePlanResult.Plan

    @Test
    fun `no usable point is no plan`() {
        assertEquals(TilePlanResult.NoPoints, plan(emptyList()))
        assertEquals(TilePlanResult.NoPoints, plan(listOf(pt(Double.NaN, 8.0), pt(95.0, 8.0), pt(50.0, 200.0))))
    }

    @Test
    fun `the tiles are unique and ascending by id`() {
        val p = plan(commute()).asPlan()
        assertEquals(p.tiles.size, p.ids.size)
        assertEquals(p.tiles.size, p.tiles.toSet().size)
        for (i in 1 until p.ids.size) assertTrue("ids must ascend at $i", p.ids[i] > p.ids[i - 1])
        for (i in p.tiles.indices) assertEquals(tileId(p.tiles[i]), p.ids[i])
    }

    @Test
    fun `the area is the rectangle plus 30 percent for zoom 0 to 12`() {
        val points = commute()
        val p = plan(points).asPlan()
        assertEquals(12, p.areaMaxZoom)
        val south = points.minOf { it.lat }
        val north = points.maxOf { it.lat }
        val west = points.minOf { it.lon }
        val east = points.maxOf { it.lon }
        // Der Rand ist 30 % der Ausdehnung, mindestens 3 km (hier greift das Minimum).
        val mLat = maxOf((north - south) * 0.30, 3_000.0 / 111_320.0)
        val mLon = maxOf((east - west) * 0.30, 3_000.0 / (111_320.0 * cos(Math.toRadians((north + south) / 2))))
        for (z in 0..12) {
            val nw = tileContaining(north + mLat, west - mLon, z)
            val se = tileContaining(south - mLat, east + mLon, z)
            val expected = (se.x - nw.x + 1) * (se.y - nw.y + 1)
            assertEquals("tiles at zoom $z", expected, p.tiles.count { it.z == z })
        }
    }

    @Test
    fun `the corridor has every tile of the track at zoom 13 to 15 and nothing above zoom 12 outside it`() {
        val points = commute()
        val p = plan(points).asPlan()
        val set = p.tiles.toSet()
        for (pt in points) for (z in 13..15) assertTrue("track point at zoom $z", tileContaining(pt.lat, pt.lon, z) in set)
        assertTrue(p.tiles.none { it.z > 15 })
        // Eine Kachel weit ab vom Weg (rund 30 km) ist nicht dabei.
        for (z in 13..15) assertFalse(tileContaining(points[0].lat + 0.3, points[0].lon - 0.3, z) in set)
    }

    @Test
    fun `the corridor covers every place within 1_4 km of the track`() {
        val points = commute()
        val p = plan(points).asPlan()
        val set = p.tiles.toSet()
        val random = Random(7)
        repeat(400) {
            val base = points[random.nextInt(points.size)]
            val angle = random.nextDouble() * 2 * Math.PI
            val r = random.nextDouble() * 1400.0
            val lat = base.lat + r * kotlin.math.sin(angle) / 111_320.0
            val lon = base.lon + r * cos(angle) / (111_320.0 * cos(Math.toRadians(base.lat)))
            for (z in 13..15) assertTrue("place $r m away at zoom $z", tileContaining(lat, lon, z) in set)
        }
    }

    @Test
    fun `the corridor is a strip and not a rectangle`() {
        // Ein langer Weg quer ueber die Diagonale: der Streifen ist ein kleiner Bruchteil des Rechtecks.
        val points = (0..1000).map { i -> pt(50.0 + 0.5 * i / 1000, 8.0 + 1.0 * i / 1000) }
        val p = plan(points).asPlan()
        val nw = tileContaining(points.maxOf { it.lat }, points.minOf { it.lon }, 15)
        val se = tileContaining(points.minOf { it.lat }, points.maxOf { it.lon }, 15)
        val rect = (se.x - nw.x + 1) * (se.y - nw.y + 1)
        val z15 = p.tiles.count { it.z == 15 }
        assertTrue("strip of $z15 tiles must be far smaller than the rectangle of $rect tiles", z15 < rect / 4)
        assertTrue(z15 > 500)
    }

    @Test
    fun `the file bounds contain the area and the corridor`() {
        val points = commute()
        val p = plan(points).asPlan()
        assertTrue(p.minLat < points.minOf { it.lat })
        assertTrue(p.maxLat > points.maxOf { it.lat })
        assertTrue(p.minLon < points.minOf { it.lon })
        assertTrue(p.maxLon > points.maxOf { it.lon })
        // Die Flaeche reicht mindestens 30 % ueber das Rechteck hinaus.
        val extentLat = points.maxOf { it.lat } - points.minOf { it.lat }
        assertTrue(p.maxLat - points.maxOf { it.lat } >= extentLat * 0.29)
    }

    @Test
    fun `a single point still gets an area of at least 3 km each side`() {
        val p = plan(listOf(pt(50.0, 8.5))).asPlan()
        assertEquals(12, p.areaMaxZoom)
        assertTrue(p.maxLat - 50.0 >= 3_000.0 / 111_320.0 - 1e-9)
        assertTrue(50.0 - p.minLat >= 3_000.0 / 111_320.0 - 1e-9)
        assertTrue(tileContaining(50.0, 8.5, 15) in p.tiles.toSet())
    }

    @Test
    fun `an area too large for the limit lowers the top zoom of the area and is refused below zoom 8`() {
        // Ein Weg quer durch Europa: mit der Standardgrenze reicht die Flaeche nicht bis 12.
        val long = listOf(pt(38.7, -9.1), pt(52.5, 13.4), pt(55.7, 37.6))
        val limits = TileLimits(maxAreaTiles = 16_000, minAreaZoom = 0, maxCorridorTiles = 10_000_000)
        val p = plan(long, limits).asPlan()
        assertTrue("area top zoom ${p.areaMaxZoom}", p.areaMaxZoom in 0..11)
        // Der Korridor beginnt direkt ueber der Flaeche.
        assertTrue(p.tiles.any { it.z == p.areaMaxZoom + 1 })
        // Mit der Standardgrenze (mindestens Stufe 8) und diesem Weg gibt es keine Karte.
        assertEquals(TilePlanResult.TooLarge(area = true), plan(long, TileLimits(maxAreaTiles = 100, minAreaZoom = 8)))
    }

    @Test
    fun `a corridor above the limit is refused`() {
        val limits = TileLimits(maxAreaTiles = 1_000_000, minAreaZoom = 0, maxCorridorTiles = 50)
        assertEquals(TilePlanResult.TooLarge(area = false), plan(commute(), limits))
    }

    @Test
    fun `the area limit counts every zoom together`() {
        val points = commute()
        val full = plan(points).asPlan()
        val areaTiles = full.tiles.count { it.z <= 12 }
        // Genau so viele Kacheln erlaubt: Stufe 12 bleibt, eine weniger: Stufe 11.
        assertEquals(12, plan(points, TileLimits(maxAreaTiles = areaTiles, minAreaZoom = 0)).asPlan().areaMaxZoom)
        assertEquals(11, plan(points, TileLimits(maxAreaTiles = areaTiles - 1, minAreaZoom = 0)).asPlan().areaMaxZoom)
    }

    @Test
    fun `a leg without points in between is sampled so that the corridor has no gap`() {
        // Zwei Punkte 20 km auseinander: der Streifen dazwischen muss geschlossen sein.
        val a = pt(50.0, 8.0)
        val b = pt(50.0, 8.28)
        val p = plan(listOf(a, b)).asPlan()
        val set = p.tiles.toSet()
        for (i in 0..200) {
            val lon = 8.0 + 0.28 * i / 200
            for (z in 13..15) assertTrue("gap at lon $lon zoom $z", tileContaining(50.0, lon, z) in set)
        }
    }

    @Test
    fun `distance to a tile is zero inside and grows outside`() {
        val key = tileContaining(50.0, 8.5, 15)
        assertEquals(0.0, distanceToTileM(50.0, 8.5, key), 1e-9)
        val east = TileKey(15, key.x + 3, key.y)
        val d = distanceToTileM(50.0, 8.5, east)
        assertTrue("distance $d", d > 800 && d < 3_000)
    }

    @Test
    fun `for a long track the margin is 30 percent of its extent`() {
        val points = (0..1000).map { i -> pt(50.0 + 0.5 * i / 1000, 8.0 + 1.0 * i / 1000) }
        val p = plan(points).asPlan()
        val mLat = 0.5 * 0.30
        val mLon = 1.0 * 0.30
        for (z in listOf(8, 10, 12)) {
            val nw = tileContaining(50.5 + mLat, 8.0 - mLon, z)
            val se = tileContaining(50.0 - mLat, 9.0 + mLon, z)
            assertEquals("tiles at zoom $z", (se.x - nw.x + 1) * (se.y - nw.y + 1), p.tiles.count { it.z == z })
        }
    }

    @Test
    fun `no tile of the corridor is farther than the half width from the track`() {
        val points = commute()
        val p = plan(points).asPlan()
        val sparse = points.filterIndexed { i, _ -> i % 5 == 0 } + points.last()
        for (k in p.tiles.filter { it.z in 13..15 }) {
            val nearest = sparse.minOf { distanceToTileM(it.lat, it.lon, k) }
            // Der Streifen wird an Stuetzstellen alle 250 m gebildet: bis zu 125 m Spielraum.
            assertTrue("tile $k is $nearest m away", nearest <= 1_500.0 + 130.0)
        }
    }

    @Test
    fun `the limits are exact`() {
        val points = commute()
        val full = plan(points).asPlan()
        val corridor = full.tiles.count { it.z > 12 }
        assertTrue(plan(points, TileLimits(minAreaZoom = 12)) is TilePlanResult.Plan) // genau die erlaubte Mindeststufe
        assertTrue(plan(points, TileLimits(maxAreaTiles = 16_000, minAreaZoom = 0, maxCorridorTiles = corridor)) is TilePlanResult.Plan)
        assertEquals(TilePlanResult.TooLarge(area = false), plan(points, TileLimits(maxAreaTiles = 16_000, minAreaZoom = 0, maxCorridorTiles = corridor - 1)))
    }
}
