package de.adv990de.obd2.ui.tracks

import androidx.lifecycle.SavedStateHandle
import de.adv990de.obd2.R
import de.adv990de.obd2.data.TrackMapDownloader
import de.adv990de.obd2.map.ByteArraySource
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.MapTiles
import de.adv990de.obd2.map.PmTilesArchive
import de.adv990de.obd2.map.PmTilesTestWriter
import de.adv990de.obd2.map.TileKey
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class MapLayerViewModelTest {

    private val info = MapInfo("Karte", "© OSM", 8.0, 49.0, 9.0, 50.0, 0, 15, 1234)
    private val archive: PmTilesArchive = runBlocking {
        PmTilesArchive.open(ByteArraySource(PmTilesTestWriter.archive(listOf(PmTilesTestWriter.Tile(TileKey(1, 0, 0), byteArrayOf(1))), minZoom = 0, maxZoom = 1)))!!
    }
    private val states = MutableStateFlow<Map<Long, TrackMapState>>(emptyMap())
    private val downloader = mockk<TrackMapDownloader> {
        every { this@mockk.states } returns this@MapLayerViewModelTest.states
        coEvery { archive(any()) } returns null
        coEvery { archive(7) } returns archive
    }

    private fun vm(id: Long? = null) = MapLayerViewModel(downloader, SavedStateHandle(if (id == null) emptyMap() else mapOf("id" to id)))

    @Test
    fun `the id of the track comes from the route`() {
        assertEquals(42L, vm(42).routeTrackId)
        assertNull(vm().routeTrackId)
    }

    @Test
    fun `the state of a track is none until the downloader knows it and then follows`() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<TrackMapState>()
        val job = launch { vm().state(7).toList(seen) }
        states.value = mapOf(7L to TrackMapState.Waiting)
        states.value = mapOf(7L to TrackMapState.Waiting, 8L to TrackMapState.Waiting) // ein anderer Track aendert sich: keine neue Meldung fuer 7
        states.value = mapOf(7L to TrackMapState.Downloading(2, 5), 8L to TrackMapState.Waiting)
        states.value = mapOf(7L to TrackMapState.Ready(info))
        job.cancel()
        assertEquals(listOf(TrackMapState.None, TrackMapState.Waiting, TrackMapState.Downloading(2, 5), TrackMapState.Ready(info)), seen)
    }

    @Test
    fun `tiles exist only for a ready map and carry the archive of that track`() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<Boolean>()
        val job = launch { vm().tiles(7).collect { seen += it != null } }
        states.value = mapOf(7L to TrackMapState.Waiting)
        states.value = mapOf(7L to TrackMapState.Downloading(1, 2))
        states.value = mapOf(7L to TrackMapState.Ready(info))
        states.value = mapOf(7L to TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE))
        job.cancel()
        // Ohne Karte (kein Eintrag, wartet, laedt: ein einziger Wert, die Zustaende davor aendern an den Kacheln nichts), fertig, gescheitert: nur der fertige hat Kacheln.
        assertEquals(listOf(false, true, false), seen)
    }

    @Test
    fun `an update keeps the same tiles while it runs and gives new ones when the map is replaced`() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<MapTiles?>()
        val job = launch { vm().tiles(7).collect { seen += it } }
        states.value = mapOf(7L to TrackMapState.Ready(info))
        states.value = mapOf(7L to TrackMapState.Ready(info, MapRefresh.Waiting))
        states.value = mapOf(7L to TrackMapState.Ready(info, MapRefresh.Running(1, 4)))
        states.value = mapOf(7L to TrackMapState.Ready(info, MapRefresh.Failed(TrackMapFailure.SOURCE_UNREACHABLE)))
        assertEquals("the refresh changes nothing about the tiles", 2, seen.size) // null am Anfang, dann die Karte
        // Dieselben Angaben, aber eine neue Datei (Ersetzung): der Zeichner braucht einen neuen Leser.
        states.value = mapOf(7L to TrackMapState.Ready(info, MapRefresh.None, revision = 1))
        job.cancel()
        assertEquals(3, seen.size)
        assertNotNull(seen[2])
    }

    @Test
    fun `a ready map gives tiles with the archive and the info`() = runTest(UnconfinedTestDispatcher()) {
        states.value = mapOf(7L to TrackMapState.Ready(info))
        val tiles = vm().tiles(7).first { it != null }!!
        assertSame(archive, tiles.archive)
        assertEquals(info, tiles.info)
        coVerify { downloader.archive(7) }
    }

    @Test
    fun `a ready map whose file cannot be opened gives no tiles`() = runTest(UnconfinedTestDispatcher()) {
        states.value = mapOf(9L to TrackMapState.Ready(info))
        assertNull(vm().tiles(9).first())
    }

    @Test
    fun `another track has no tiles`() = runTest(UnconfinedTestDispatcher()) {
        states.value = mapOf(7L to TrackMapState.Ready(info))
        assertNull(vm().tiles(8).first())
    }

    @Test
    fun `the notice for a state names the right text`() {
        assertNull(mapNoticeRes(null))
        assertNull(mapNoticeRes(TrackMapState.None))
        assertNull(mapNoticeRes(TrackMapState.Ready(info)))
        assertNull("the map itself stays quiet when loading is off; the section says it", mapNoticeRes(TrackMapState.Disabled))
        assertEquals(R.string.map_state_waiting, mapNoticeRes(TrackMapState.Waiting))
        assertEquals(R.string.map_state_preparing, mapNoticeRes(TrackMapState.Downloading(0, 0)))
        assertEquals(R.string.map_state_downloading, mapNoticeRes(TrackMapState.Downloading(1, 10)))
        assertNull(mapNoticeRes(TrackMapState.Failed(TrackMapFailure.NO_POINTS)))
        assertEquals(R.string.map_state_failed_too_large, mapNoticeRes(TrackMapState.Failed(TrackMapFailure.TOO_LARGE)))
        assertEquals(R.string.map_state_failed_no_space, mapNoticeRes(TrackMapState.Failed(TrackMapFailure.NO_SPACE)))
        assertEquals(R.string.map_state_failed_incompatible, mapNoticeRes(TrackMapState.Failed(TrackMapFailure.SOURCE_INCOMPATIBLE)))
        assertEquals(R.string.map_state_failed_unreachable, mapNoticeRes(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE)))
        assertEquals(R.string.map_state_failed_write, mapNoticeRes(TrackMapState.Failed(TrackMapFailure.WRITE_FAILED)))
    }

    @Test
    fun `the percent is rounded down and clamped`() {
        assertEquals(0, mapPercent(0, 0))
        assertEquals(0, mapPercent(0, 10))
        assertEquals(33, mapPercent(1, 3))
        assertEquals(99, mapPercent(99, 100))
        assertEquals(100, mapPercent(10, 10))
        assertEquals(100, mapPercent(12, 10))
        assertEquals(0, mapPercent(-4, 10))
    }
}
