package de.adv990de.obd2.ui.tracks

import de.adv990de.obd2.R
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackMapSectionTest {

    private val info = MapInfo("Karte", "© OSM", 8.0, 50.0, 9.0, 51.0, 0, 15, 4_704_000)

    @Test
    fun `a ready map shows its size and the state of a refresh`() {
        assertEquals(MapSection.Ready(4_704_000, MapRefresh.None), mapSectionFor(TrackMapState.Ready(info)))
        val running = MapRefresh.Running(2, 9)
        assertEquals(MapSection.Ready(4_704_000, running), mapSectionFor(TrackMapState.Ready(info, running)))
    }

    @Test
    fun `a failed map can be loaded again when the cause may go away and not when it cannot`() {
        assertEquals(MapSection.Retry(TrackMapFailure.SOURCE_UNREACHABLE), mapSectionFor(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE)))
        assertEquals(MapSection.Retry(TrackMapFailure.WRITE_FAILED), mapSectionFor(TrackMapState.Failed(TrackMapFailure.WRITE_FAILED)))
        assertEquals(MapSection.Retry(TrackMapFailure.NO_SPACE), mapSectionFor(TrackMapState.Failed(TrackMapFailure.NO_SPACE)))
        assertNull("too large stays too large", mapSectionFor(TrackMapState.Failed(TrackMapFailure.TOO_LARGE)))
        assertNull("needs an app update", mapSectionFor(TrackMapState.Failed(TrackMapFailure.SOURCE_INCOMPATIBLE)))
        assertNull("no points", mapSectionFor(TrackMapState.Failed(TrackMapFailure.NO_POINTS)))
    }

    @Test
    fun `no section while there is no map and it is planned or loading, or when nothing is known`() {
        assertNull(mapSectionFor(null))
        assertNull(mapSectionFor(TrackMapState.None))
        assertNull(mapSectionFor(TrackMapState.Waiting))
        assertNull(mapSectionFor(TrackMapState.Downloading(1, 2)))
    }

    @Test
    fun `a track without a map because loading is off offers to load it by hand`() {
        assertEquals(MapSection.Off, mapSectionFor(TrackMapState.Disabled))
    }

    @Test
    fun `an update can be started unless one is planned or running`() {
        assertTrue(canUpdateMap(MapRefresh.None))
        assertTrue("a failed update can be tried again", canUpdateMap(MapRefresh.Failed(TrackMapFailure.SOURCE_UNREACHABLE)))
        assertFalse(canUpdateMap(MapRefresh.Waiting))
        assertFalse(canUpdateMap(MapRefresh.Running(0, 0)))
        assertFalse(canUpdateMap(MapRefresh.Running(3, 10)))
    }

    @Test
    fun `the text of a failed update says that the old map stays and names the cause`() {
        assertEquals(R.string.map_update_failed_no_space, mapUpdateFailedRes(TrackMapFailure.NO_SPACE))
        assertEquals(R.string.map_update_failed_too_large, mapUpdateFailedRes(TrackMapFailure.TOO_LARGE))
        assertEquals(R.string.map_update_failed_incompatible, mapUpdateFailedRes(TrackMapFailure.SOURCE_INCOMPATIBLE))
        assertEquals(R.string.map_update_failed, mapUpdateFailedRes(TrackMapFailure.SOURCE_UNREACHABLE))
        assertEquals(R.string.map_update_failed, mapUpdateFailedRes(TrackMapFailure.WRITE_FAILED))
        assertEquals(R.string.map_update_failed, mapUpdateFailedRes(TrackMapFailure.NO_POINTS))
    }

    @Test
    fun `the progress of an update is a whole percent and a plan that is not made yet has none`() {
        assertEquals(null, mapUpdatePercent(MapRefresh.Running(0, 0)))
        assertEquals(0, mapUpdatePercent(MapRefresh.Running(0, 10)))
        assertEquals(30, mapUpdatePercent(MapRefresh.Running(3, 10)))
        assertEquals(100, mapUpdatePercent(MapRefresh.Running(12, 10)))
        assertEquals(null, mapUpdatePercent(MapRefresh.Waiting))
    }
}
