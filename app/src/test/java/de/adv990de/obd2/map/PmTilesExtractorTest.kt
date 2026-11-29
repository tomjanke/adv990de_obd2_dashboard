package de.adv990de.obd2.map

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class PmTilesExtractorTest {

    private lateinit var dir: File

    @Before fun setUp() {
        dir = Files.createTempDirectory("extract").toFile()
    }

    @After fun tearDown() {
        dir.deleteRecursively()
    }

    /** Eine Quelle, die jeden Lesevorgang aufzeichnet, ihn verzoegern oder scheitern lassen kann. */
    private class Spy(private val inner: ByteArraySource, var tileDataStart: Long = Long.MAX_VALUE) : RandomAccessSource {
        val reads = CopyOnWriteArrayList<Pair<Long, Int>>()
        var failData = false
        var delayMs = 0L
        var onDataRead: (() -> Unit)? = null
        private val running = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val dataReads get() = reads.filter { it.first >= tileDataStart }

        override suspend fun read(offset: Long, length: Int): ByteArray? {
            reads += offset to length
            val isData = offset >= tileDataStart
            if (isData) {
                onDataRead?.invoke()
                val now = running.incrementAndGet()
                maxConcurrent.updateAndGet { maxOf(it, now) }
                try {
                    if (delayMs > 0) delay(delayMs)
                    if (failData) return null
                } finally {
                    running.decrementAndGet()
                }
            }
            return inner.read(offset, length)
        }
    }

    private fun content(k: TileKey) = "tile ${k.z}/${k.x}/${k.y} ${"x".repeat(20 + (k.x * 7 + k.y * 3) % 40)}"

    private fun z3Keys() = (0 until 8).flatMap { x -> (0 until 8).map { y -> TileKey(3, x, y) } }.sortedBy { tileId(it)!! }

    private fun planOf(keys: List<TileKey>): TilePlanResult.Plan {
        val sorted = keys.sortedBy { tileId(it)!! }
        return TilePlanResult.Plan(sorted, LongArray(sorted.size) { tileId(sorted[it])!! }, areaMaxZoom = 12, minLon = 8.0, minLat = 49.0, maxLon = 9.0, maxLat = 50.0)
    }

    private fun open(bytes: ByteArray, leafSize: Int = 0): Pair<PmTilesArchive, Spy> {
        val spy = Spy(ByteArraySource(bytes))
        val archive = runBlocking { PmTilesArchive.open(spy)!! }
        spy.tileDataStart = archive.header.tileDataOffset
        return archive to spy
    }

    private fun source(leafSize: Int = 0, metadata: String = """{"attribution":"src"}""") =
        PmTilesTestWriter.archive(z3Keys().map { PmTilesTestWriter.Tile(it, content(it).toByteArray()) }, leafSize = leafSize, minZoom = 0, maxZoom = 3, metadata = metadata)

    private fun readBack(f: File): PmTilesArchive = runBlocking { PmTilesArchive.open(FileSource(f))!! }

    @Test
    fun `the output holds exactly the planned tiles byte for byte`() {
        val (src, _) = open(source(leafSize = 5))
        val keys = z3Keys().filterIndexed { i, _ -> i % 3 == 0 }
        val target = File(dir, "out.pmtiles")
        val result = runBlocking { extractTrackMap(src, planOf(keys), target) }
        assertEquals(ExtractResult.Done(tiles = keys.size, missing = 0, bytes = target.length()), result)
        val out = readBack(target)
        assertTrue(out.supported)
        for (k in z3Keys()) {
            val expected = if (k in keys) content(k).toByteArray() else null
            val actual = runBlocking { out.tile(k) }
            if (expected == null) assertNull("tile $k", actual) else assertArrayEquals("tile $k", expected, actual)
        }
        assertEquals(3, out.header.minZoom)
        assertEquals(3, out.header.maxZoom)
        assertEquals(8.0, out.header.minLon, 1e-7)
        assertEquals(50.0, out.header.maxLat, 1e-7)
        assertEquals("""{"attribution":"src"}""", runBlocking { out.metadataJson() })
    }

    @Test
    fun `a few tiles missing in the source are skipped and counted`() {
        val (src, _) = open(source())
        val keys = z3Keys().take(9) + TileKey(5, 3, 3) // Stufe 5 ist nicht in der Quelle (Zoom 0 bis 3)
        val target = File(dir, "out.pmtiles")
        val result = runBlocking { extractTrackMap(src, planOf(keys), target) } as ExtractResult.Done
        assertEquals(9, result.tiles)
        assertEquals(1, result.missing)
        assertNull(runBlocking { readBack(target).tile(TileKey(5, 3, 3)) })
    }

    @Test
    fun `when most tiles are missing the source counts as unreadable and no file stays`() {
        val (src, _) = open(source())
        val keys = z3Keys().take(4) + (0 until 6).map { TileKey(5, it, 0) }
        val target = File(dir, "out.pmtiles")
        assertEquals(ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE), runBlocking { extractTrackMap(src, planOf(keys), target) })
        assertFalse(target.exists())
    }

    @Test
    fun `no planned tile in the source is its own failure`() {
        val (src, _) = open(source())
        val target = File(dir, "out.pmtiles")
        assertEquals(ExtractResult.Failed(ExtractFailure.NO_TILES), runBlocking { extractTrackMap(src, planOf(listOf(TileKey(6, 1, 1))), target) })
        assertFalse(target.exists())
    }

    @Test
    fun `neighbouring tiles are one request and a gap or the chunk size splits them`() {
        val bytes = source()
        val all = z3Keys()
        // Alle 64 Kacheln: ein Abruf.
        run {
            val (src, spy) = open(bytes)
            runBlocking { extractTrackMap(src, planOf(all), File(dir, "a.pmtiles")) }
            assertEquals("one request: ${spy.dataReads}", 1, spy.dataReads.size)
        }
        // Zwei Gruppen mit grosser Luecke: zwei Abrufe, wenn die Luecke ueber der Grenze liegt.
        val groups = all.take(4) + all.takeLast(4)
        run {
            val (src, spy) = open(bytes)
            runBlocking { extractTrackMap(src, planOf(groups), File(dir, "b.pmtiles"), ExtractLimits(maxGapBytes = 100)) }
            assertEquals(2, spy.dataReads.size)
        }
        // Mit grosser Lueckengrenze werden sie zu einem Abruf.
        run {
            val (src, spy) = open(bytes)
            runBlocking { extractTrackMap(src, planOf(groups), File(dir, "c.pmtiles"), ExtractLimits(maxGapBytes = 1_000_000)) }
            assertEquals(1, spy.dataReads.size)
        }
        // Die Abrufgroesse teilt: 64 Kacheln zu je rund 30-70 Byte, hoechstens 200 Byte je Abruf.
        run {
            val (src, spy) = open(bytes)
            runBlocking { extractTrackMap(src, planOf(all), File(dir, "d.pmtiles"), ExtractLimits(maxChunkBytes = 200)) }
            assertTrue("requests: ${spy.dataReads.size}", spy.dataReads.size >= 10)
            assertTrue(spy.dataReads.all { it.second <= 200 + 100 }) // ein Eintrag kann einen Abruf ueber die Grenze hinaus fuellen, nie um mehr als seine Laenge
        }
    }

    @Test
    fun `equal data in the source are stored once and every tile still reads back`() {
        // Quelle: 16 Kacheln der Stufe 2 (Kennungen 5 bis 20); die ersten acht teilen sich dieselben Daten (Meer).
        val ocean = PmTilesTestWriter.gzip("ocean".toByteArray())
        val data = java.io.ByteArrayOutputStream()
        data.write(ocean)
        val entries = ArrayList<PmEntry>()
        val unique = (13L..20L).map { id -> id to PmTilesTestWriter.gzip("land $id".toByteArray()) }
        for (id in 5L..12L) entries += PmEntry(id, 0, ocean.size.toLong(), 1)
        for ((id, b) in unique) {
            entries += PmEntry(id, data.size().toLong(), b.size.toLong(), 1)
            data.write(b)
        }
        val prefix = buildPmTilesPrefix(entries, data.size().toLong(), "{}", 2, 2, 8.0, 49.0, 9.0, 50.0)
        val (src, _) = open(prefix + data.toByteArray())
        val keys = (0 until 4).flatMap { x -> (0 until 4).map { y -> TileKey(2, x, y) } }
        val target = File(dir, "out.pmtiles")
        val result = runBlocking { extractTrackMap(src, planOf(keys), target) } as ExtractResult.Done
        assertEquals(16, result.tiles)
        val out = readBack(target)
        assertEquals((ocean.size + unique.sumOf { it.second.size }).toLong(), out.header.tileDataLength)
        for (k in keys) assertArrayEquals("tile $k", runBlocking { src.tile(k) }, runBlocking { out.tile(k) })
    }

    @Test
    fun `a file above the limit is refused before anything is loaded`() {
        val (src, spy) = open(source())
        val target = File(dir, "out.pmtiles")
        val result = runBlocking { extractTrackMap(src, planOf(z3Keys()), target, ExtractLimits(maxBytes = 10)) }
        assertTrue(result is ExtractResult.TooLarge)
        assertTrue((result as ExtractResult.TooLarge).bytes > 10)
        assertTrue("no tile data read", spy.dataReads.isEmpty())
        assertFalse(target.exists())
    }

    @Test
    fun `a limit of exactly the size is allowed`() {
        val (src, _) = open(source())
        val first = runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "a.pmtiles")) } as ExtractResult.Done
        val tileData = readBack(File(dir, "a.pmtiles")).header.tileDataLength
        assertTrue(first.bytes > tileData)
        assertTrue(runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "b.pmtiles"), ExtractLimits(maxBytes = tileData)) } is ExtractResult.Done)
        assertTrue(runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "c.pmtiles"), ExtractLimits(maxBytes = tileData - 1)) } is ExtractResult.TooLarge)
    }

    @Test
    fun `a source that stops reading is a failure and leaves no file`() {
        val (src, spy) = open(source())
        spy.failData = true
        val target = File(dir, "out.pmtiles")
        assertEquals(ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE), runBlocking { extractTrackMap(src, planOf(z3Keys()), target) })
        assertFalse(target.exists())
    }

    @Test
    fun `a cancellation in the middle removes the half file and is passed on`() {
        val (src, spy) = open(source())
        val target = File(dir, "out.pmtiles")
        val limits = ExtractLimits(maxChunkBytes = 100, parallel = 1)
        runBlocking {
            lateinit var job: Job
            spy.delayMs = 20
            spy.onDataRead = { if (spy.dataReads.size >= 2) job.cancel() }
            job = launch(Dispatchers.Default, start = CoroutineStart.LAZY) { extractTrackMap(src, planOf(z3Keys()), target, limits) }
            job.start()
            job.join()
            assertTrue(job.isCancelled)
        }
        assertFalse("half file removed", target.exists())
    }

    @Test
    fun `at most the allowed number of requests run at once`() {
        for (parallel in listOf(1, 2)) {
            val (src, spy) = open(source())
            spy.delayMs = 30
            runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "p$parallel.pmtiles"), ExtractLimits(maxChunkBytes = 100, parallel = parallel)) }
            assertTrue("requests ${spy.dataReads.size}", spy.dataReads.size >= 4)
            assertEquals("parallel=$parallel", parallel, spy.maxConcurrent.get())
        }
    }

    @Test
    fun `progress runs from zero to the number of requests`() {
        val (src, _) = open(source())
        val seen = CopyOnWriteArrayList<Pair<Int, Int>>()
        runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "out.pmtiles"), ExtractLimits(maxChunkBytes = 150, parallel = 1)) { d, t -> seen += d to t } }
        val total = seen.first().second
        assertTrue(total >= 3)
        assertEquals(0 to total, seen.first())
        assertEquals(total to total, seen.last())
        assertEquals(seen.map { it.first }.sorted(), seen.map { it.first })
        assertEquals(total + 1, seen.size)
    }

    @Test
    fun `a source that is no vector archive is refused`() {
        val raster = PmTilesTestWriter.archive(z3Keys().map { PmTilesTestWriter.Tile(it, byteArrayOf(1, 2, 3)) }, tileType = 2)
        val (src, _) = open(raster)
        assertEquals(ExtractResult.Failed(ExtractFailure.UNSUPPORTED_SOURCE), runBlocking { extractTrackMap(src, planOf(z3Keys()), File(dir, "out.pmtiles")) })
    }

    @Test
    fun `a target that cannot be written is a write failure`() {
        val (src, _) = open(source())
        val asDirectory = File(dir, "taken").also { it.mkdirs() }
        assertEquals(ExtractResult.Failed(ExtractFailure.WRITE_FAILED), runBlocking { extractTrackMap(src, planOf(z3Keys()), asDirectory) })
        assertTrue("the existing directory is not touched", asDirectory.isDirectory || !asDirectory.exists())
    }

    @Test
    fun `an existing target is replaced`() {
        val (src, _) = open(source())
        val target = File(dir, "out.pmtiles")
        target.writeBytes(ByteArray(100_000) { 7 })
        runBlocking { extractTrackMap(src, planOf(z3Keys().take(3)), target) }
        val out = readBack(target)
        assertEquals(3, runBlocking { z3Keys().take(3).count { out.tile(it) != null } })
        assertTrue(target.length() < 100_000)
    }
}
