package de.adv990de.obd2.map

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class TrackMapStoreTest {

    private lateinit var root: File
    private lateinit var dir: File
    private lateinit var store: TrackMapStore

    @Before fun setUp() {
        root = Files.createTempDirectory("trackmaps").toFile()
        dir = File(root, "maps")
        store = TrackMapStore(dir, usableSpace = { 123_456L })
    }

    @After fun tearDown() {
        root.deleteRecursively()
    }

    private val key = TileKey(2, 1, 1)

    private fun mapBytes(content: String = "tile", attribution: String = "© OSM") = PmTilesTestWriter.archive(
        listOf(PmTilesTestWriter.Tile(key, content.toByteArray())), minZoom = 2, maxZoom = 2, metadata = """{"name":"n","attribution":"$attribution"}""",
    )

    private fun putTemp(id: Long, bytes: ByteArray) {
        store.prepare()
        store.tempFile(id).writeBytes(bytes)
    }

    @Test
    fun `commit makes the finished temp file the map of the track`() {
        putTemp(7, mapBytes())
        val info = runBlocking { store.commit(7) }!!
        assertEquals("n", info.name)
        assertEquals("© OSM", info.attribution)
        assertEquals(2, info.minZoom)
        assertEquals(store.file(7).length(), info.bytes)
        assertTrue(store.file(7).isFile)
        assertFalse(store.tempFile(7).exists())
        assertArrayEquals("tile".toByteArray(), runBlocking { store.archive(7)!!.tile(key) })
    }

    @Test
    fun `a temp file that is no map is deleted and gives null`() {
        putTemp(7, ByteArray(500) { 3 })
        assertNull(runBlocking { store.commit(7) })
        assertFalse(store.tempFile(7).exists())
        assertFalse(store.file(7).exists())
    }

    @Test
    fun `a raster archive is no map for us`() {
        putTemp(7, PmTilesTestWriter.archive(listOf(PmTilesTestWriter.Tile(key, byteArrayOf(1))), tileType = 2))
        assertNull(runBlocking { store.commit(7) })
        assertFalse(store.file(7).exists())
    }

    @Test
    fun `without a temp file there is nothing to commit`() {
        store.prepare()
        assertNull(runBlocking { store.commit(7) })
    }

    @Test
    fun `a failed commit keeps the old map`() {
        putTemp(7, mapBytes("old"))
        runBlocking { store.commit(7) }
        putTemp(7, ByteArray(100))
        assertNull(runBlocking { store.commit(7) })
        assertArrayEquals("old".toByteArray(), runBlocking { store.archive(7)!!.tile(key) })
    }

    @Test
    fun `a new map replaces the old one and an open reader sees the new content`() {
        putTemp(7, mapBytes("old"))
        runBlocking { store.commit(7) }
        val before = runBlocking { store.archive(7)!! }
        assertArrayEquals("old".toByteArray(), runBlocking { before.tile(key) })
        putTemp(7, mapBytes("new"))
        runBlocking { store.commit(7) }
        val after = runBlocking { store.archive(7)!! }
        assertNotSame(before, after)
        assertArrayEquals("new".toByteArray(), runBlocking { after.tile(key) })
    }

    @Test
    fun `inspect gives the info of a good map, null without one and deletes a broken one`() {
        assertNull(runBlocking { store.inspect(1) })
        putTemp(1, mapBytes())
        runBlocking { store.commit(1) }
        assertNotNull(runBlocking { store.inspect(1) })
        store.file(2).also { store.prepare() }.writeBytes(ByteArray(300) { 9 })
        assertNull(runBlocking { store.inspect(2) })
        assertFalse("broken file removed", store.file(2).exists())
    }

    @Test
    fun `delete removes the map the temp file and closes the reader`() {
        putTemp(7, mapBytes())
        runBlocking { store.commit(7) }
        val reader = runBlocking { store.archive(7)!! }
        putTemp(7, mapBytes("again")) // eine Zwischendatei daneben
        runBlocking { store.delete(7) }
        assertFalse(store.file(7).exists())
        assertFalse(store.tempFile(7).exists())
        assertNull(runBlocking { store.archive(7) })
        assertNull("the old reader is closed", runBlocking { reader.tile(key) })
    }

    @Test
    fun `the reader of a track is kept and only the newest few stay open`() {
        for (id in 1L..5L) { putTemp(id, mapBytes("t$id")); runBlocking { store.commit(id) } }
        val first = runBlocking { store.archive(1)!! }
        assertSame(first, runBlocking { store.archive(1)!! })
        for (id in 2L..5L) runBlocking { store.archive(id) } // vier weitere: die erste faellt heraus
        assertNull("evicted reader is closed", runBlocking { first.tile(key) })
        assertArrayEquals("t1".toByteArray(), runBlocking { store.archive(1)!!.tile(key) }) // wird neu geoeffnet
    }

    @Test
    fun `mapIds lists finished maps only`() {
        for (id in listOf(3L, 10L)) { putTemp(id, mapBytes()); runBlocking { store.commit(id) } }
        putTemp(4, mapBytes()) // nur eine Zwischendatei
        File(dir, "notes.txt").writeText("x")
        File(dir, "track_x.pmtiles").writeText("x")
        assertEquals(setOf(3L, 10L), runBlocking { store.mapIds() })
    }

    @Test
    fun `mapIds of a missing folder is empty`() {
        assertEquals(emptySet<Long>(), runBlocking { store.mapIds() })
    }

    @Test
    fun `cleanUp removes maps of tracks that are gone and old temp files and leaves foreign files`() {
        for (id in listOf(1L, 2L, 3L)) { putTemp(id, mapBytes()); runBlocking { store.commit(id) } }
        putTemp(1, mapBytes("tmp")) // Zwischendatei eines vorhandenen Tracks
        putTemp(2, mapBytes("tmp")) // ... eines Tracks, der gerade laedt
        putTemp(9, mapBytes("tmp")) // ... eines Tracks, den es nicht mehr gibt
        File(dir, "keep.txt").writeText("x")
        runBlocking { store.cleanUp(trackIds = setOf(1L, 2L), keepTemp = setOf(2L)) }
        assertTrue(store.file(1).exists())
        assertTrue(store.file(2).exists())
        assertFalse("map of a deleted track", store.file(3).exists())
        assertFalse("old temp file", store.tempFile(1).exists())
        assertTrue("temp file of a running download", store.tempFile(2).exists())
        assertFalse(store.tempFile(9).exists())
        assertTrue(File(dir, "keep.txt").exists())
    }

    @Test
    fun `cleanUp closes the reader of a removed map`() {
        putTemp(3, mapBytes()); runBlocking { store.commit(3) }
        val reader = runBlocking { store.archive(3)!! }
        runBlocking { store.cleanUp(emptySet()) }
        assertNull(runBlocking { reader.tile(key) })
    }

    @Test
    fun `cleanUp on a missing folder does nothing`() {
        runBlocking { store.cleanUp(setOf(1L)) }
        assertFalse(dir.exists())
    }

    @Test
    fun `free space is read after the folder exists and prepare creates it`() {
        assertFalse(dir.exists())
        assertEquals(123_456L, store.freeBytes())
        assertTrue(dir.isDirectory)
        root.deleteRecursively()
        root.mkdirs()
        assertTrue(store.prepare())
        assertTrue(dir.isDirectory)
    }

    @Test
    fun `the file name of a track is fixed`() {
        assertEquals("track_42.pmtiles", trackMapFileName(42))
        assertEquals("track_42.pmtiles", store.file(42).name)
        assertEquals("track_42.pmtiles.tmp", store.tempFile(42).name)
    }

    @Test
    fun `the legacy map of the old setting is removed with its empty folder`() {
        val legacy = File(root, "map").also { it.mkdirs() }
        File(legacy, "map.pmtiles").writeText("x")
        File(legacy, "map.pmtiles.tmp").writeText("x")
        removeLegacyMap(legacy)
        assertFalse(legacy.exists())

        val withOther = File(root, "map2").also { it.mkdirs() }
        File(withOther, "map.pmtiles").writeText("x")
        File(withOther, "other.txt").writeText("x")
        removeLegacyMap(withOther)
        assertFalse(File(withOther, "map.pmtiles").exists())
        assertTrue(File(withOther, "other.txt").exists())

        removeLegacyMap(File(root, "does-not-exist")) // kein Fehler
    }
}
