package de.adv990de.obd2.data

import de.adv990de.obd2.map.ByteArraySource
import de.adv990de.obd2.map.ExtractFailure
import de.adv990de.obd2.map.ExtractLimits
import de.adv990de.obd2.map.ExtractResult
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.PmTilesArchive
import de.adv990de.obd2.map.PmTilesTestWriter
import de.adv990de.obd2.map.ProtomapsBuild
import de.adv990de.obd2.map.TilePlanResult
import de.adv990de.obd2.map.TileKey
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import de.adv990de.obd2.map.TrackMapStore
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.track.TrackSource
import de.adv990de.obd2.track.TrackSummary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class TrackMapDownloaderTest {

    private lateinit var root: File
    private lateinit var scope: CoroutineScope

    @Before fun setUp() {
        root = Files.createTempDirectory("downloader").toFile()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private val key = TileKey(2, 1, 1)
    private val validMap = PmTilesTestWriter.archive(listOf(PmTilesTestWriter.Tile(key, "t".toByteArray())), minZoom = 2, maxZoom = 2)

    private fun summary(id: Long, running: Boolean = false, points: Int = 10) = TrackSummary(
        id = id, name = "Track $id", source = TrackSource.IMPORTED, startMs = null, endMs = null, sessionId = null, distanceM = 1000,
        ascentM = null, descentM = null, pointCount = points, createdMs = 0, running = running,
    )

    private val nearFrankfurt = listOf(
        TrackPoint(null, 50.10, 8.60, null, null, null), TrackPoint(null, 50.12, 8.65, null, null, null), TrackPoint(null, 50.15, 8.70, null, null, null),
    )

    private val envCounter = AtomicInteger(0)

    private inner class Env(
        free: Long = 10L * 1024 * 1024 * 1024,
        initialTracks: List<TrackSummary> = emptyList(),
        online: Boolean = true,
        legacy: Boolean = false,
        mapsEnabled: Boolean = true,
    ) {
        private val home = File(root, "env${envCounter.incrementAndGet()}")
        val tracks = MutableStateFlow(initialTracks)
        val network = MutableStateFlow(online)
        val enabled = MutableStateFlow(mapsEnabled)
        val store = TrackMapStore(File(home, "maps"), usableSpace = { free })
        val logs = CopyOnWriteArrayList<Pair<LogLevel, String>>()
        val extractCalls = CopyOnWriteArrayList<Long>() // Zahl der Kacheln des Planes
        val limitsSeen = CopyOnWriteArrayList<ExtractLimits>()
        val concurrent = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val order = CopyOnWriteArrayList<Long>()
        var points: (Long) -> List<TrackPoint> = { nearFrankfurt }
        var build: ProtomapsBuild = ProtomapsBuild.Found("20261129.pmtiles", "https://example.test/20261129.pmtiles", "4.15.2")
        var remote: (String) -> PmTilesArchive? = { runBlocking { PmTilesArchive.open(ByteArraySource(validMap)) } }
        var extract: suspend (PmTilesArchive, TilePlanResult.Plan, File, ExtractLimits, (Int, Int) -> Unit) -> ExtractResult =
            { _, plan, target, _, _ -> target.writeBytes(validMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        val legacyDir = File(home, "map").also { if (legacy) { it.mkdirs(); File(it, "map.pmtiles").writeText("old") } }
        var currentTrack = 0L
        val loads = java.util.concurrent.ConcurrentHashMap<Long, AtomicInteger>()

        val downloader by lazy {
            TrackMapDownloader(
                scope = scope,
                tracks = tracks,
                store = store,
                loadPoints = { id -> currentTrack = id; loads.getOrPut(id) { AtomicInteger(0) }.incrementAndGet(); points(id) },
                latestBuild = { build },
                openRemote = { url -> remote(url) },
                unmetered = network,
                enabled = enabled,
                log = { l, m -> logs += l to m },
                legacyDir = legacyDir,
                extract = { s, p, t, l, progress ->
                    val now = concurrent.incrementAndGet()
                    maxConcurrent.updateAndGet { maxOf(it, now) }
                    extractCalls += p.tiles.size.toLong()
                    limitsSeen += l
                    order += currentTrack
                    try { extract(s, p, t, l, progress) } finally { concurrent.decrementAndGet() }
                },
            )
        }

        fun state(id: Long) = downloader.states.value[id]
    }

    private fun waitFor(what: String, timeoutMs: Long = 8_000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (cond()) return
            Thread.sleep(10)
        }
        throw AssertionError("timeout waiting for: $what")
    }

    private fun settle() = Thread.sleep(250)

    @Test
    fun `a finished track gets its map`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        assertTrue(env.store.file(1).isFile)
        assertFalse(env.store.tempFile(1).exists())
        assertNotNull(runBlocking { env.downloader.archive(1) })
        assertEquals(1, env.extractCalls.size)
    }

    @Test
    fun `a running recording and a track without points get no map until they are finished`() {
        val env = Env(initialTracks = listOf(summary(1, running = true), summary(2, points = 0)))
        env.downloader.start()
        settle()
        assertNull(env.state(1))
        assertNull(env.state(2))
        assertTrue(env.extractCalls.isEmpty())
        env.tracks.value = listOf(summary(1, running = false, points = 500), summary(2, points = 0))
        waitFor("ready after finish") { env.state(1) is TrackMapState.Ready }
        assertNull(env.state(2))
    }

    @Test
    fun `a newly imported track is picked up`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        waitFor("first") { env.state(1) is TrackMapState.Ready }
        env.tracks.value = listOf(summary(2), summary(1))
        waitFor("second") { env.state(2) is TrackMapState.Ready }
        assertEquals(2, env.extractCalls.size)
    }

    @Test
    fun `without an unmetered network the track waits and loads when the network comes`() {
        val env = Env(initialTracks = listOf(summary(1)), online = false)
        env.downloader.start()
        waitFor("waiting") { env.state(1) == TrackMapState.Waiting }
        settle()
        assertEquals(TrackMapState.Waiting, env.state(1))
        assertTrue(env.extractCalls.isEmpty())
        env.network.value = true
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
    }

    @Test
    fun `the network going away in the middle of a download makes the track wait and it starts again`() {
        val env = Env(initialTracks = listOf(summary(1)))
        val started = CompletableDeferred<Unit>()
        var first = true
        env.extract = { _, plan, target, _, _ ->
            if (first) {
                first = false
                started.complete(Unit)
                awaitCancellation()
            } else {
                target.writeBytes(validMap)
                ExtractResult.Done(plan.tiles.size, 0, target.length())
            }
        }
        env.downloader.start()
        runBlocking { started.await() }
        env.network.value = false
        waitFor("waiting again") { env.state(1) == TrackMapState.Waiting }
        assertFalse(env.store.file(1).exists())
        env.network.value = true
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        assertEquals(2, env.extractCalls.size)
    }

    @Test
    fun `one download at a time in the order of arrival`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2), summary(3)))
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, _ ->
            gate.await()
            target.writeBytes(validMap)
            ExtractResult.Done(plan.tiles.size, 0, target.length())
        }
        env.downloader.start()
        env.downloader.start() // doppelt gerufen darf nicht zwei Arbeiter ergeben
        waitFor("first running") { env.concurrent.get() == 1 }
        settle()
        assertEquals(1, env.concurrent.get())
        assertEquals(1, env.order.size)
        gate.complete(Unit)
        waitFor("all ready") { listOf(1L, 2L, 3L).all { env.state(it) is TrackMapState.Ready } }
        assertEquals(1, env.maxConcurrent.get())
        assertEquals(3, env.order.size)
        assertEquals(env.order.toSet().size, 3)
    }

    @Test
    fun `deleting a track while it loads cancels the download and leaves nothing`() {
        val env = Env(initialTracks = listOf(summary(1)))
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        env.extract = { _, _, target, _, _ ->
            target.writeBytes(ByteArray(10))
            started.complete(Unit)
            try { awaitCancellation() } finally { cancelled.complete(Unit) }
        }
        env.downloader.start()
        runBlocking { started.await() }
        env.tracks.value = emptyList()
        waitFor("state gone") { env.state(1) == null }
        waitFor("the download was cancelled") { cancelled.isCompleted }
        waitFor("temp file gone") { !env.store.tempFile(1).exists() }
        assertFalse(env.store.file(1).exists())
    }

    @Test
    fun `deleting a track removes its map and a waiting track leaves the queue`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)))
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, _ ->
            gate.await()
            target.writeBytes(validMap)
            ExtractResult.Done(plan.tiles.size, 0, target.length())
        }
        env.downloader.start()
        waitFor("one running") { env.concurrent.get() == 1 }
        env.tracks.value = listOf(summary(1)) // 2 faellt aus der Schlange (oder laedt gerade; dann wird es abgebrochen)
        waitFor("2 gone") { env.state(2) == null }
        gate.complete(Unit)
        waitFor("1 ready") { env.state(1) is TrackMapState.Ready }
        env.tracks.value = emptyList()
        waitFor("1 gone") { env.state(1) == null }
        assertFalse(env.store.file(1).exists())
        assertFalse(env.store.file(2).exists())
    }

    @Test
    fun `failures are mapped to a reason and logged without coordinates`() {
        fun failureOf(label: String, setup: Env.() -> Unit): TrackMapState? {
            val env = Env(initialTracks = listOf(summary(1)))
            env.setup()
            env.downloader.start()
            try {
                waitFor("failed: $label") { env.state(1) is TrackMapState.Failed }
            } catch (e: AssertionError) {
                throw AssertionError("${e.message}; state=${env.state(1)}; logs=${env.logs}")
            }
            return env.state(1)
        }
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE), failureOf("unreachable build") { build = ProtomapsBuild.Unreachable })
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_INCOMPATIBLE), failureOf("incompatible build") { build = ProtomapsBuild.Incompatible })
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE), failureOf("no remote") { remote = { null } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.NO_POINTS), failureOf("no points") { points = { emptyList() } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.TOO_LARGE), failureOf("track around the world") {
            points = { listOf(TrackPoint(null, -50.0, -170.0, null, null, null), TrackPoint(null, 60.0, 170.0, null, null, null)) } // einmal um die halbe Welt
        })
        assertEquals(TrackMapState.Failed(TrackMapFailure.TOO_LARGE), failureOf("extract too large") { extract = { _, _, _, _, _ -> ExtractResult.TooLarge(2L shl 30) } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.NO_SPACE), failureOf("extract no space") { extract = { _, _, _, _, _ -> ExtractResult.TooLarge(500_000_000L) } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_INCOMPATIBLE), failureOf("unsupported source") { extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.UNSUPPORTED_SOURCE) } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE), failureOf("source unreadable") { extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE) } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE), failureOf("no tiles") { extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.NO_TILES) } })
        assertEquals(TrackMapState.Failed(TrackMapFailure.WRITE_FAILED), failureOf("write failed") { extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.WRITE_FAILED) } })
        // Fertig gemeldet, aber die Datei taugt nicht: Schreibfehler.
        assertEquals(TrackMapState.Failed(TrackMapFailure.WRITE_FAILED), failureOf("done but broken file") { extract = { _, _, target, _, _ -> target.writeBytes(ByteArray(40)); ExtractResult.Done(1, 0, 40) } })
    }

    @Test
    fun `the log names kinds and counts but never coordinates ids or names`() {
        val env = Env(initialTracks = listOf(summary(4711)))
        env.build = ProtomapsBuild.Unreachable
        env.downloader.start()
        waitFor("failed") { env.state(4711) is TrackMapState.Failed }
        val env2 = Env(initialTracks = listOf(summary(4712)))
        env2.downloader.start()
        waitFor("ready") { env2.state(4712) is TrackMapState.Ready }
        for (line in (env.logs + env2.logs).map { it.second }) {
            assertFalse("no track id in '$line'", line.contains("4711") || line.contains("4712"))
            assertFalse("no name in '$line'", line.contains("Track 47"))
            assertFalse("no coordinate in '$line'", Regex("""\d+\.\d{3,}""").containsMatchIn(line))
        }
        assertTrue(env.logs.any { it.first == LogLevel.WARN && it.second.contains("SOURCE_UNREACHABLE") })
        assertTrue(env2.logs.any { it.first == LogLevel.INFO && it.second.startsWith("Track map ready") })
    }

    @Test
    fun `a failure that lay with the network is tried again when the network comes back but a final one is not`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)))
        env.points = { id -> if (id == 2L) emptyList() else nearFrankfurt }
        env.build = ProtomapsBuild.Unreachable
        env.downloader.start()
        waitFor("both failed") { env.state(1) is TrackMapState.Failed && env.state(2) is TrackMapState.Failed }
        assertEquals(TrackMapState.Failed(TrackMapFailure.NO_POINTS), env.state(2))
        env.build = ProtomapsBuild.Found("20261129.pmtiles", "https://example.test/x", "4.15.2")
        env.network.value = false
        settle()
        env.network.value = true
        waitFor("1 ready after the network came back") { env.state(1) is TrackMapState.Ready }
        settle()
        assertEquals(TrackMapState.Failed(TrackMapFailure.NO_POINTS), env.state(2))
        assertEquals("a final failure is not tried again", 1, env.loads[2L]!!.get())
        assertEquals("the failure at the network was tried again", 2, env.loads[1L]!!.get())
    }

    @Test
    fun `retry plans a new attempt for a failed track`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.build = ProtomapsBuild.Incompatible
        env.downloader.start()
        waitFor("failed") { env.state(1) is TrackMapState.Failed }
        env.build = ProtomapsBuild.Found("20261129.pmtiles", "https://example.test/x", "4.15.2")
        env.downloader.retry(1)
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
    }

    @Test
    fun `retry on a track that has its map does nothing`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        env.downloader.retry(1)
        settle()
        assertEquals(1, env.extractCalls.size)
        assertTrue(env.state(1) is TrackMapState.Ready)
    }

    @Test
    fun `at start existing maps are ready, orphans and the legacy map are removed and nothing is loaded twice`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)), legacy = true)
        env.store.prepare()
        env.store.tempFile(1).writeBytes(validMap)
        runBlocking { env.store.commit(1) }
        env.store.tempFile(9).writeBytes(validMap)
        runBlocking { env.store.commit(9) } // Karte eines Tracks, den es nicht mehr gibt
        env.store.tempFile(2).writeText("half") // liegengebliebene Zwischendatei
        env.downloader.start()
        env.downloader.start() // doppelt rufen tut nichts
        waitFor("2 ready") { env.state(2) is TrackMapState.Ready }
        assertTrue(env.state(1) is TrackMapState.Ready)
        assertFalse("orphan removed", env.store.file(9).exists())
        assertFalse("legacy map removed", env.legacyDir.exists())
        assertEquals("only track 2 loads", 1, env.extractCalls.size)
    }

    @Test
    fun `the size limit is the free space minus a margin and at most one GiB`() {
        val low = Env(free = 300L * 1024 * 1024, initialTracks = listOf(summary(1)))
        low.downloader.start()
        waitFor("low ready") { low.state(1) is TrackMapState.Ready }
        assertEquals(300L * 1024 * 1024 - 64L * 1024 * 1024, low.limitsSeen.single().maxBytes)

        val high = Env(free = 50L * 1024 * 1024 * 1024, initialTracks = listOf(summary(1)))
        high.downloader.start()
        waitFor("high ready") { high.state(1) is TrackMapState.Ready }
        assertEquals(1L shl 30, high.limitsSeen.single().maxBytes)

        val none = Env(free = 10L * 1024 * 1024, initialTracks = listOf(summary(1)))
        none.downloader.start()
        waitFor("none ready") { none.state(1) is TrackMapState.Ready }
        assertEquals(0L, none.limitsSeen.single().maxBytes)
    }

    @Test
    fun `progress is passed on while loading`() {
        val env = Env(initialTracks = listOf(summary(1)))
        val seen = CopyOnWriteArrayList<TrackMapState>()
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, progress ->
            progress(3, 10)
            gate.await()
            target.writeBytes(validMap)
            ExtractResult.Done(plan.tiles.size, 0, target.length())
        }
        env.downloader.start()
        waitFor("downloading 3/10") { env.state(1) == TrackMapState.Downloading(3, 10) }
        seen += env.state(1)!!
        gate.complete(Unit)
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        assertEquals(listOf<TrackMapState>(TrackMapState.Downloading(3, 10)), seen.toList())
        val job: Job = scope.coroutineContext[Job]!!
        assertTrue(job.isActive)
    }

    // ── Aktualisieren ──────────────────────────────────────────────────────────────────────────────────────────

    private val biggerMap = PmTilesTestWriter.archive(
        listOf(PmTilesTestWriter.Tile(key, "t".toByteArray()), PmTilesTestWriter.Tile(TileKey(2, 2, 2), "more data".toByteArray())),
        minZoom = 2,
        maxZoom = 2,
    )

    private fun ready(env: Env, id: Long = 1): TrackMapState.Ready {
        waitFor("ready $id") { env.state(id) is TrackMapState.Ready && (env.state(id) as TrackMapState.Ready).refresh == MapRefresh.None }
        return env.state(id) as TrackMapState.Ready
    }

    @Test
    fun `an update keeps the old map in use while it loads and replaces it when the new one is done`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        val first = ready(env)
        val oldBytes = env.store.file(1).length()
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, progress ->
            progress(3, 10)
            gate.await()
            target.writeBytes(biggerMap)
            ExtractResult.Done(plan.tiles.size, 0, target.length())
        }
        env.downloader.update(1)
        waitFor("running 3/10") { (env.state(1) as? TrackMapState.Ready)?.refresh == MapRefresh.Running(3, 10) }
        val during = env.state(1) as TrackMapState.Ready
        assertEquals("the old map stays", first.info, during.info)
        assertEquals("the old file stays", oldBytes, env.store.file(1).length())
        gate.complete(Unit)
        val after = ready(env)
        assertEquals(MapRefresh.None, after.refresh)
        assertEquals("the new file replaced the old", biggerMap.size.toLong(), env.store.file(1).length())
        assertEquals(biggerMap.size.toLong(), after.info.bytes)
        assertEquals(first.revision + 1, after.revision)
        assertEquals(2, env.extractCalls.size)
        assertFalse("no temp file left", env.store.tempFile(1).exists())
    }

    @Test
    fun `a failed update leaves the old map as it was and says why`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        val first = ready(env)
        val oldBytes = env.store.file(1).readBytes()
        env.extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE) }
        env.downloader.update(1)
        waitFor("update failed") { (env.state(1) as? TrackMapState.Ready)?.refresh is MapRefresh.Failed }
        val state = env.state(1) as TrackMapState.Ready
        assertEquals(MapRefresh.Failed(TrackMapFailure.SOURCE_UNREACHABLE), state.refresh)
        assertEquals(first.info, state.info)
        assertEquals(first.revision, state.revision)
        assertTrue("old file byte for byte", oldBytes.contentEquals(env.store.file(1).readBytes()))
        assertTrue(env.logs.any { it.first == LogLevel.WARN && it.second == "Track map update failed: SOURCE_UNREACHABLE" })
        // Noch einmal: das geht wieder.
        env.extract = { _, plan, target, _, _ -> target.writeBytes(biggerMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.downloader.update(1)
        val again = ready(env)
        assertEquals(biggerMap.size.toLong(), again.info.bytes)
    }

    @Test
    fun `every kind of failure of an update keeps the old map`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        val first = ready(env)
        fun failsWith(label: String, expected: TrackMapFailure, prepare: () -> Unit) {
            prepare()
            env.downloader.update(1)
            waitFor("failed: $label") { (env.state(1) as? TrackMapState.Ready)?.refresh == MapRefresh.Failed(expected) }
            assertEquals(label, first.info, (env.state(1) as TrackMapState.Ready).info)
            // Der Zustand steht, kurz bevor der Lauf selbst fertig aufgeraeumt hat; ein sofortiges neues `update` wuerde dann (wie ein Tipp im selben Augenblick) uebergangen.
            Thread.sleep(100)
        }
        failsWith("incompatible build", TrackMapFailure.SOURCE_INCOMPATIBLE) { env.build = ProtomapsBuild.Incompatible }
        failsWith("unreachable build", TrackMapFailure.SOURCE_UNREACHABLE) { env.build = ProtomapsBuild.Unreachable }
        env.build = ProtomapsBuild.Found("x", "https://example.test/x", "4.15.2")
        failsWith("no remote", TrackMapFailure.SOURCE_UNREACHABLE) { env.remote = { null } }
        env.remote = { runBlocking { PmTilesArchive.open(ByteArraySource(validMap)) } }
        failsWith("no points", TrackMapFailure.NO_POINTS) { env.points = { emptyList() } }
        env.points = { nearFrankfurt }
        failsWith("too large", TrackMapFailure.TOO_LARGE) { env.extract = { _, _, _, _, _ -> ExtractResult.TooLarge(2L shl 30) } }
        failsWith("no space", TrackMapFailure.NO_SPACE) { env.extract = { _, _, _, _, _ -> ExtractResult.TooLarge(1L shl 20) } }
        failsWith("write failed", TrackMapFailure.WRITE_FAILED) { env.extract = { _, _, t, _, _ -> t.writeText("garbage"); ExtractResult.Done(1, 0, 7) } }
        assertTrue("old map file still there and valid", runBlocking { env.store.inspect(1) } != null)
    }

    @Test
    fun `an update waits for a Wi-Fi, then runs, and the old map stays meanwhile`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        ready(env)
        env.network.value = false
        env.extract = { _, plan, target, _, _ -> target.writeBytes(biggerMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.downloader.update(1)
        waitFor("waiting") { (env.state(1) as? TrackMapState.Ready)?.refresh == MapRefresh.Waiting }
        settle()
        assertEquals("nothing loaded without Wi-Fi", 1, env.extractCalls.size)
        assertTrue(env.state(1) is TrackMapState.Ready)
        env.network.value = true
        val after = ready(env)
        assertEquals(2, env.extractCalls.size)
        assertEquals(biggerMap.size.toLong(), after.info.bytes)
    }

    @Test
    fun `when the network goes away during an update it waits again and keeps the old map`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        ready(env)
        val started = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, _ ->
            started.complete(Unit)
            awaitCancellation()
        }
        env.downloader.update(1)
        waitFor("running") { (env.state(1) as? TrackMapState.Ready)?.refresh is MapRefresh.Running }
        env.network.value = false
        waitFor("waiting again") { (env.state(1) as? TrackMapState.Ready)?.refresh == MapRefresh.Waiting }
        assertTrue("old map file stays", env.store.file(1).isFile)
        env.extract = { _, plan, target, _, _ -> target.writeBytes(biggerMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.network.value = true
        assertEquals(biggerMap.size.toLong(), ready(env).info.bytes)
    }

    @Test
    fun `an update that is already planned or running is not planned twice`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        ready(env)
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, _ -> gate.await(); target.writeBytes(biggerMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.downloader.update(1)
        env.downloader.update(1)
        waitFor("running") { (env.state(1) as? TrackMapState.Ready)?.refresh is MapRefresh.Running }
        env.downloader.update(1)
        settle() // `update` laeuft in einer eigenen Coroutine: alle drei Aufrufe sind angekommen, bevor die Karte fertig wird
        gate.complete(Unit)
        ready(env)
        settle()
        assertEquals("one extra load only", 2, env.extractCalls.size)
        assertEquals(1, env.maxConcurrent.get())
    }

    @Test
    fun `update on a failed track is a new attempt`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.build = ProtomapsBuild.Incompatible
        env.downloader.start()
        waitFor("failed") { env.state(1) is TrackMapState.Failed }
        env.build = ProtomapsBuild.Found("x", "https://example.test/x", "4.15.2")
        env.downloader.update(1)
        val state = ready(env)
        assertEquals(MapRefresh.None, state.refresh)
        assertEquals(0, state.revision - 1)
    }

    @Test
    fun `update on a track without map state or an unknown track does nothing`() {
        val env = Env(initialTracks = listOf(summary(1, running = true), summary(2, points = 0)))
        env.downloader.start()
        settle()
        env.downloader.update(1)
        env.downloader.update(2)
        env.downloader.update(99)
        settle()
        assertTrue(env.extractCalls.isEmpty())
        assertNull(env.state(99))
    }

    @Test
    fun `deleting a track during its update removes the map and the temp file`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)))
        env.downloader.start()
        ready(env, 1)
        ready(env, 2)
        env.extract = { _, _, target, _, _ -> target.writeText("half"); awaitCancellation() }
        env.downloader.update(1)
        waitFor("running") { (env.state(1) as? TrackMapState.Ready)?.refresh is MapRefresh.Running }
        env.tracks.value = listOf(summary(2))
        waitFor("state gone") { env.state(1) == null }
        assertFalse(env.store.file(1).exists())
        assertFalse(env.store.tempFile(1).exists())
        assertTrue("the other map is untouched", env.store.file(2).isFile)
    }

    @Test
    fun `the first load of a track counts as revision 1 and each update adds one`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        assertEquals(1, ready(env).revision)
        env.downloader.update(1)
        waitFor("revision 2") { (env.state(1) as? TrackMapState.Ready)?.let { it.revision == 2 && it.refresh == MapRefresh.None } == true }
    }

    // ── Schalter „Karten laden“ ─────────────────────────────────────────────────────────────────────────────────

    private fun hanging(env: Env, started: CompletableDeferred<Unit>) {
        env.extract = { _, _, target, _, _ -> target.writeText("half"); started.complete(Unit); awaitCancellation() }
    }

    @Test
    fun `with the switch off no track is planned and a track without a map is reported as disabled`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2, running = true), summary(3, points = 0)), mapsEnabled = false)
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        settle()
        assertTrue(env.extractCalls.isEmpty())
        assertEquals(0, env.loads.size)
        assertNull("a running recording has no state", env.state(2))
        assertNull("a track without points has no state", env.state(3))
        assertFalse(env.store.file(1).exists())
    }

    @Test
    fun `a track imported while the switch is off is not loaded`() {
        val env = Env(mapsEnabled = false)
        env.downloader.start()
        settle()
        env.tracks.value = listOf(summary(5))
        waitFor("disabled") { env.state(5) == TrackMapState.Disabled }
        settle()
        assertTrue(env.extractCalls.isEmpty())
    }

    @Test
    fun `turning the switch off takes waiting tracks out of the queue and shows them as disabled`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)), online = false)
        env.downloader.start()
        waitFor("both waiting") { env.state(1) == TrackMapState.Waiting && env.state(2) == TrackMapState.Waiting }
        env.enabled.value = false
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled && env.state(2) == TrackMapState.Disabled }
        env.network.value = true
        settle()
        assertTrue("nothing loads when the network comes", env.extractCalls.isEmpty())
        assertEquals(TrackMapState.Disabled, env.state(1))
    }

    @Test
    fun `turning the switch off cancels a running automatic download and leaves no file`() {
        val env = Env(initialTracks = listOf(summary(1)))
        val started = CompletableDeferred<Unit>()
        hanging(env, started)
        env.downloader.start()
        runBlocking { started.await() }
        env.enabled.value = false
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        waitFor("temp file gone") { !env.store.tempFile(1).exists() }
        assertFalse(env.store.file(1).exists())
        settle()
        assertEquals("the dying download does not overwrite the state", TrackMapState.Disabled, env.state(1))
        env.network.value = false
        settle()
        env.network.value = true
        settle()
        assertEquals("it did not start again", 1, env.extractCalls.size)
    }

    @Test
    fun `turning the switch off keeps the maps that are already there`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        val first = ready(env)
        env.enabled.value = false
        settle()
        assertEquals(first, env.state(1))
        assertTrue(env.store.file(1).isFile)
        assertNotNull(runBlocking { env.downloader.archive(1) })
    }

    @Test
    fun `turning the switch on loads every track that has no map`() {
        val env = Env(initialTracks = listOf(summary(1), summary(2)), mapsEnabled = false)
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled && env.state(2) == TrackMapState.Disabled }
        env.enabled.value = true
        waitFor("both ready") { env.state(1) is TrackMapState.Ready && env.state(2) is TrackMapState.Ready }
        assertEquals(2, env.extractCalls.size)
    }

    @Test
    fun `turning the switch off and on again does not load a track twice`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        ready(env)
        env.enabled.value = false
        settle()
        env.enabled.value = true
        settle()
        assertEquals(1, env.extractCalls.size)
    }

    @Test
    fun `the user can load the map of a disabled track and it keeps loading when the switch stays off`() {
        val env = Env(initialTracks = listOf(summary(1)), mapsEnabled = false)
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.downloader.update(1)
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        assertTrue(env.store.file(1).isFile)
        assertEquals(1, env.extractCalls.size)
    }

    @Test
    fun `a download the user started survives turning the switch off`() {
        val env = Env(initialTracks = listOf(summary(1)), mapsEnabled = false)
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, plan, target, _, _ -> gate.await(); target.writeBytes(validMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.downloader.update(1)
        waitFor("downloading") { env.state(1) is TrackMapState.Downloading }
        env.enabled.value = true
        env.enabled.value = false
        settle()
        assertTrue("still running", env.state(1) is TrackMapState.Downloading)
        gate.complete(Unit)
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
    }

    @Test
    fun `a waiting update of the user stays in the queue when the switch goes off`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.downloader.start()
        ready(env)
        env.network.value = false
        env.downloader.update(1)
        waitFor("waiting") { (env.state(1) as? TrackMapState.Ready)?.refresh == MapRefresh.Waiting }
        env.enabled.value = false
        settle()
        assertEquals(MapRefresh.Waiting, (env.state(1) as TrackMapState.Ready).refresh)
        env.network.value = true
        waitFor("updated") { (env.state(1) as? TrackMapState.Ready)?.let { it.revision == 2 && it.refresh == MapRefresh.None } == true }
    }

    @Test
    fun `a failure of the network kind is not retried automatically when the switch is off`() {
        val env = Env(initialTracks = listOf(summary(1)))
        env.extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE) }
        env.downloader.start()
        waitFor("failed") { env.state(1) is TrackMapState.Failed }
        env.enabled.value = false
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.extract = { _, plan, target, _, _ -> target.writeBytes(validMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.network.value = false
        settle()
        env.network.value = true
        settle()
        assertEquals(TrackMapState.Disabled, env.state(1))
    }

    @Test
    fun `deleting a disabled track clears its state`() {
        val env = Env(initialTracks = listOf(summary(1)), mapsEnabled = false)
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.tracks.value = emptyList()
        waitFor("gone") { env.state(1) == null }
    }

    @Test
    fun `the downloader never plans a track before it has read the switch`() {
        val delayed = MutableStateFlow(false)
        val env = Env(initialTracks = listOf(summary(1)))
        val gate = kotlinx.coroutines.flow.MutableSharedFlow<Boolean>(replay = 0)
        // Der Schalter liefert zunaechst keinen Wert: nichts darf geplant werden.
        val slow = TrackMapDownloader(
            scope = scope, tracks = env.tracks, store = env.store, loadPoints = { nearFrankfurt }, latestBuild = { env.build },
            openRemote = { env.remote(it) }, unmetered = env.network, enabled = gate, log = { _, _ -> }, legacyDir = null,
            extract = { _, plan, target, _, _ -> env.extractCalls += 1; target.writeBytes(validMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) },
        )
        slow.start()
        settle()
        assertTrue(env.extractCalls.isEmpty())
        assertTrue(slow.states.value.isEmpty())
        runBlocking { gate.emit(false) }
        waitFor("disabled") { slow.states.value[1] == TrackMapState.Disabled }
        assertTrue(env.extractCalls.isEmpty())
        assertFalse(delayed.value)
    }

    @Test
    fun `a download the user started that fails on the network is not retried by itself while the switch is off`() {
        val env = Env(initialTracks = listOf(summary(1)), mapsEnabled = false)
        env.extract = { _, _, _, _, _ -> ExtractResult.Failed(ExtractFailure.SOURCE_UNREADABLE) }
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.downloader.update(1)
        waitFor("failed") { env.state(1) is TrackMapState.Failed }
        env.extract = { _, plan, target, _, _ -> target.writeBytes(validMap); ExtractResult.Done(plan.tiles.size, 0, target.length()) }
        env.network.value = false
        settle() // ein StateFlow fasst schnelle Wechsel zusammen: der Downloader muss das „aus“ sehen
        env.network.value = true
        settle()
        assertTrue("still failed, not loaded behind the user's back", env.state(1) is TrackMapState.Failed)
        assertEquals(1, env.extractCalls.size)
    }

    @Test
    fun `retry by the user loads a disabled track too`() {
        val env = Env(initialTracks = listOf(summary(1)), mapsEnabled = false)
        env.downloader.start()
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        env.downloader.retry(1)
        waitFor("ready") { env.state(1) is TrackMapState.Ready }
        env.enabled.value = true
        env.enabled.value = false
        settle()
        assertTrue(env.state(1) is TrackMapState.Ready)
    }

    @Test
    fun `a download that is cancelled by the switch and still reports progress ends up disabled`() {
        val env = Env(initialTracks = listOf(summary(1)))
        val started = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        env.extract = { _, _, target, _, progress ->
            target.writeText("half")
            started.complete(Unit)
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { gate.await() }
            progress(5, 10) // der sterbende Download meldet noch einen Fortschritt, nachdem der Schalter „aus“ gesagt hat
            awaitCancellation()
        }
        env.downloader.start()
        runBlocking { started.await() }
        env.enabled.value = false
        waitFor("disabled") { env.state(1) == TrackMapState.Disabled }
        gate.complete(Unit)
        waitFor("temp file gone") { !env.store.tempFile(1).exists() }
        settle()
        assertEquals(TrackMapState.Disabled, env.state(1))
    }
}
