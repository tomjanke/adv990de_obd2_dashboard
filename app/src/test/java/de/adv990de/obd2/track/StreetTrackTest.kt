package de.adv990de.obd2.track

import de.adv990de.obd2.map.RoadIndex
import de.adv990de.obd2.map.RoadSegment
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.map.TileKey
import de.adv990de.obd2.map.pointInTile
import de.adv990de.obd2.map.tileContaining
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.pow
import kotlin.math.sinh

class StreetTrackTest {
    private val z = 15
    private val south = TileKey(z, 17160, 11112)
    private val north = TileKey(z, 17160, 11111)
    private val n = 2.0.pow(z)
    private val lon = (south.x + 0.5) / n * 360.0 - 180.0
    private val lat0 = Math.toDegrees(atan(sinh(PI * (1 - 2 * (south.y + 0.5) / n)))) // Mitte der Suedkachel
    private val mPerDegLat = 111_195.0

    /** Ein Track nordwaerts ab der Mitte der Suedkachel, alle 10 m ein Punkt, [meters] lang. */
    private fun points(meters: Int) = (0..meters / 10).map { TrackPoint(null, lat0 + it * 10.0 / mPerDegLat, lon, null, null, null) }
    private fun line(meters: Int, dir: FollowDirection = FollowDirection.FORWARD) = FollowLine.of(points(meters), dir)

    private fun northSouthRoad(name: String, x: Int = 2048) = RoadSegment(name, null, listOf(intArrayOf(x, 0, x, 4096)), x, 0, x, 4096)
    private fun index(vararg r: RoadSegment) = RoadIndex(4096, r.toList())

    private val loads = ArrayList<TileKey>()
    private val tiles = HashMap<TileKey, RoadIndex>()
    private val indexOf: suspend (TileKey) -> RoadIndex? = { loads += it; tiles[it] }

    @Test fun beforeThePrecomputationNothingIsKnown() {
        tiles[south] = index(northSouthRoad("Süd"))
        assertEquals(StreetLookup.Unknown, StreetTrack(line(300), indexOf).streetAt(100.0))
    }

    @Test fun theStreetChangesAtTheTileBoundary() = runTest {
        tiles[south] = index(northSouthRoad("Südstraße"))
        tiles[north] = index(northSouthRoad("Nordstraße"))
        val st = StreetTrack(line(1200), indexOf)
        st.precompute(0.0, 1200.0)
        assertEquals(StreetLookup.Street(StreetName("Südstraße", null)), st.streetAt(100.0))
        assertEquals(StreetLookup.Street(StreetName("Nordstraße", null)), st.streetAt(700.0))
    }

    @Test fun theChangeAtTheTileBoundaryIsResolvedToTheSection() = runTest {
        tiles[south] = index(northSouthRoad("Südstraße"))
        tiles[north] = index(northSouthRoad("Nordstraße"))
        val st = StreetTrack(line(1200), indexOf)
        st.precompute(0.0, 1200.0)
        // Die Kante liegt rund 393 m nach dem Start: 25-m-Abschnitte trennen 370 m und 420 m, 250-m-Abschnitte nicht.
        assertEquals(StreetLookup.Street(StreetName("Südstraße", null)), st.streetAt(370.0))
        assertEquals(StreetLookup.Street(StreetName("Nordstraße", null)), st.streetAt(420.0))
    }

    @Test fun precomputeLooksAheadButNotBeyond() = runTest {
        tiles[south] = index(northSouthRoad("Süd"))
        tiles[north] = index(northSouthRoad("Nord"))
        val st = StreetTrack(line(3000), indexOf)
        st.precompute(0.0, 500.0)
        assertTrue(st.streetAt(400.0) is StreetLookup.Street)
        assertEquals(StreetLookup.Unknown, st.streetAt(800.0))
    }

    @Test fun anAlreadyKnownSectionIsNotComputedAgain() = runTest {
        tiles[south] = index(northSouthRoad("Süd"))
        val st = StreetTrack(line(300), indexOf)
        st.precompute(0.0, 300.0)
        val first = loads.size
        st.precompute(0.0, 300.0)
        assertEquals(first, loads.size)
    }

    @Test fun noRoadNearTheTrackMeansNone() = runTest {
        tiles[south] = index(northSouthRoad("Weit weg", x = 3500))
        val st = StreetTrack(line(300), indexOf)
        st.precompute(0.0, 300.0)
        assertEquals(StreetLookup.None, st.streetAt(100.0))
    }

    @Test fun aMissingTileMeansNone() = runTest {
        val st = StreetTrack(line(300), indexOf)
        st.precompute(0.0, 300.0)
        assertEquals(StreetLookup.None, st.streetAt(100.0))
    }

    @Test fun theReverseLineAsksTheOtherEndForTheSameAlongPosition() = runTest {
        tiles[south] = index(northSouthRoad("Süd"))
        tiles[north] = index(northSouthRoad("Nord"))
        val st = StreetTrack(line(1200, FollowDirection.REVERSE), indexOf)
        st.precompute(0.0, 1200.0)
        // Rueckwaerts beginnt am noerdlichen Ende: 100 m vom Start ist 1100 m vom alten Anfang, also in der Nordkachel; die Strasse laeuft in beide Richtungen.
        assertEquals(StreetLookup.Street(StreetName("Nord", null)), st.streetAt(100.0))
        assertEquals(StreetLookup.Street(StreetName("Süd", null)), st.streetAt(1100.0))
    }

    @Test fun aRoadThatOnlyExistsInTheNeighbourTileIsFoundNearTheEdge() = runTest {
        // Die Linie endet ~ 20 m suedlich der Kante zur Nordkachel; die Strasse steht nur im Index der Nordkachel (Rand), ragt aber in die Suedkachel.
        val atEdge = (393.0 - 15.0)
        val pts = (0..60).map { TrackPoint(null, lat0 + (atEdge + it * 0.5) / mPerDegLat, lon, null, null, null) }
        tiles[north] = index(northSouthRoad("Randstraße"))
        val st = StreetTrack(FollowLine.of(pts, FollowDirection.FORWARD), indexOf)
        st.precompute(0.0, 30.0)
        val found = st.streetAt(5.0)
        assertEquals(StreetLookup.Street(StreetName("Randstraße", null)), found)
    }

    @Test fun whenTheHighestZoomHasNoTileTheNextLowerOneIsUsed() = runTest {
        val p = points(300)[10]
        val k14 = tileContaining(p.lat, p.lon, 14)
        val (px, _) = pointInTile(k14, p.lat, p.lon, 4096)
        tiles[k14] = index(northSouthRoad("Zoom14", x = px.toInt()))
        val st = StreetTrack(line(300), indexOf)
        st.precompute(0.0, 300.0)
        assertEquals(StreetLookup.Street(StreetName("Zoom14", null)), st.streetAt(100.0))
    }

    @Test fun aLineWithoutLengthComputesNothing() = runTest {
        val st = StreetTrack(FollowLine.of(listOf(TrackPoint(null, lat0, lon, null, null, null)), FollowDirection.FORWARD), indexOf)
        st.precompute(0.0, 100.0)
        assertTrue(loads.isEmpty())
    }
}
