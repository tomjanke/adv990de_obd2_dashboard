package de.adv990de.obd2.track

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Welche Wegpunkte zu welchem Track gehoeren. Alle Koordinaten sind erfunden. */
class WaypointAssignmentTest {

    private fun w(lat: Double, lon: Double, name: String? = null) = Waypoint(name, lat, lon, null)

    /** Rund 1,1 km hoch und breit am Aequator: der Rand ist damit der Mindestrand von 500 m. */
    private val small = TrackBounds(0.0, 0.01, 0.0, 0.01)

    private val metersPerDegree = 111_195.0

    @Test
    fun `the area of a small track has the minimum margin of 500 metres on every side`() {
        val area = trackMapArea(small)
        assertEquals(0.01 + 500 / metersPerDegree, area.maxLat, 1e-5)
        assertEquals(-500 / metersPerDegree, area.minLat, 1e-5)
        assertEquals(0.01 + 500 / metersPerDegree, area.maxLon, 1e-5)
        assertEquals(-500 / metersPerDegree, area.minLon, 1e-5)
    }

    @Test
    fun `the margin of a large track is a tenth of its larger side`() {
        // 1 Grad Hoehe = 111 km: ein Zehntel sind 11 km, mehr als der Mindestrand.
        val area = trackMapArea(TrackBounds(0.0, 1.0, 0.0, 0.5))
        assertEquals(1.0 + 0.1, area.maxLat, 1e-4)
        assertEquals(-0.1, area.minLat, 1e-4)
        assertEquals(0.5 + 0.1, area.maxLon, 1e-3)
    }

    @Test
    fun `a degree of longitude is shorter in the north so the margin is wider there`() {
        val equator = trackMapArea(small)
        val north = trackMapArea(TrackBounds(60.0, 60.01, 0.0, 0.01))
        val equatorMargin = abs(equator.maxLon - 0.01)
        val northMargin = abs(north.maxLon - 0.01)
        assertTrue("$northMargin must be about twice $equatorMargin", northMargin > 1.9 * equatorMargin && northMargin < 2.2 * equatorMargin)
    }

    @Test
    fun `the area never leaves the globe`() {
        val area = trackMapArea(TrackBounds(-89.999, 89.999, -179.999, 179.999))
        assertEquals(-90.0, area.minLat, 0.0)
        assertEquals(90.0, area.maxLat, 0.0)
        assertEquals(-180.0, area.minLon, 0.0)
        assertEquals(180.0, area.maxLon, 0.0)
    }

    @Test
    fun `a waypoint inside the rectangle belongs to the track`() {
        val inside = w(0.005, 0.005, "Mitte")
        assertEquals(listOf(inside), assignWaypoints(listOf(inside), small))
    }

    @Test
    fun `a waypoint in the margin belongs to the track and one beyond it does not`() {
        val near = w(0.01 + 400 / metersPerDegree, 0.005, "400 m")
        val far = w(0.01 + 600 / metersPerDegree, 0.005, "600 m")
        assertEquals(listOf(near), assignWaypoints(listOf(near, far), small))
    }

    @Test
    fun `the edge of the area counts`() {
        val area = trackMapArea(small)
        val onEdge = w(area.maxLat, area.maxLon)
        assertEquals(listOf(onEdge), assignWaypoints(listOf(onEdge), small))
    }

    @Test
    fun `the order of the file stays`() {
        val a = w(0.001, 0.001, "a")
        val b = w(0.009, 0.009, "b")
        val c = w(0.005, 0.005, "c")
        assertEquals(listOf(a, b, c), assignWaypoints(listOf(a, b, c), small))
    }

    @Test
    fun `no waypoints give none`() {
        assertEquals(emptyList<Waypoint>(), assignWaypoints(emptyList(), small))
    }

    @Test
    fun `a waypoint far away in latitude or longitude is left out`() {
        val north = w(5.0, 0.005)
        val east = w(0.005, 5.0)
        val antipode = w(-45.0, -170.0)
        assertEquals(emptyList<Waypoint>(), assignWaypoints(listOf(north, east, antipode), small))
    }

    @Test
    fun `a name is trimmed and cut and an empty one is none`() {
        assertEquals("Hut", normalizeWaypointName("  Hut "))
        assertEquals("x".repeat(WAYPOINT_NAME_MAX), normalizeWaypointName("x".repeat(WAYPOINT_NAME_MAX + 30)))
        assertNull(normalizeWaypointName("   "))
        assertNull(normalizeWaypointName(null))
    }
}
