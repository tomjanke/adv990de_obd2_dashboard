package de.adv990de.obd2.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.core.content.FileProvider
import de.adv990de.obd2.data.db.AppDatabase
import de.adv990de.obd2.data.db.AppLogDao
import de.adv990de.obd2.data.db.SensorReadingDao
import de.adv990de.obd2.data.db.SessionDao
import de.adv990de.obd2.data.db.SessionMetaRow
import de.adv990de.obd2.data.db.entity.AppLogEntity
import de.adv990de.obd2.data.db.entity.SessionEntity
import de.adv990de.obd2.fuel.FuelRepository
import de.adv990de.obd2.logbook.GpsOdometer
import de.adv990de.obd2.logbook.LogEntry
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.transfer.DataPart
import de.adv990de.obd2.transfer.ExportFormat
import de.adv990de.obd2.transfer.PackageFormat
import de.adv990de.obd2.transfer.parseCountersJson
import de.adv990de.obd2.transfer.parseManifest
import de.adv990de.obd2.transfer.parseSettingsJson
import de.adv990de.obd2.transfer.sampleSettings
import de.adv990de.obd2.track.GpxFile
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.track.TrackSource
import de.adv990de.obd2.track.TrackSummary
import de.adv990de.obd2.track.readGpx
import org.kxml2.io.KXmlParser
import io.mockk.CapturingSlot
import io.mockk.Runs
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.zip.ZipFile

/**
 * [TransferExporter]: die CSV-Wege muessen **dieselben Bytes** liefern wie die bisherigen Exporter, das Paket das Manifest zuerst und nur nicht leere Teile. Die drei Exporter und das
 * Fahrten-Repository sind echt (mit gestellten DAOs), nur der FileProvider und der `ContentResolver` sind gestellt.
 */
class TransferExporterTest {

    @get:Rule val tempFolder = TemporaryFolder()

    private val context = mockk<Context>()
    private val sessionDao = mockk<SessionDao>()
    private val sensorReadingDao = mockk<SensorReadingDao>()
    private val db = mockk<AppDatabase> {
        every { sessionDao() } returns sessionDao
        every { sensorReadingDao() } returns sensorReadingDao
    }
    private val sessions = SessionRepository(context, db)
    private val logbook = mockk<VehicleLogRepository>()
    private val appLogDao = mockk<AppLogDao>()
    private val appLogs = mockk<AppLogRepository>()
    private val dtcRepo = mockk<DtcHistoryRepository>()
    private val settings = mockk<SettingsTransfer>()
    private val fuel = mockk<FuelRepository>()
    private val odometer = mockk<LogbookOdometer>()
    private val tracks = mockk<TrackRepository>()
    private val exporter = TransferExporter(context, sessions, logbook, LogbookExporter(context, logbook), appLogs, AppLogExporter(context, appLogDao), dtcRepo, settings, fuel, odometer, tracks).apply {
        appVersion = "9.9.9"
        clockMs = { 1_700_000_000_000L }
    }

    private val entries = listOf(
        LogEntry(type = LogType.FUEL, date = LocalDate.of(2026, 10, 1), odometerKm = 40_000, amountMl = 14_370, fullTank = true, costCents = 2_743, note = null, brand = null),
        LogEntry(type = LogType.TIRE_CHANGE, date = LocalDate.of(2026, 9, 20), odometerKm = 39_800, amountMl = null, fullTank = null, costCents = null, note = null, brand = "Test Brand"),
    )
    private val historyRows = listOf(DtcHistoryEntry("P0301", 1_000L, 3_000L, false), DtcHistoryEntry("P0420", 2_000L, 2_000L, true))
    private val logRows = listOf(Triple(1_000L, "INFO", "Connecting to Test Adapter"), Triple(2_000L, "ERROR", "boom, \"quoted\""))
    private val readings = listOf(Triple(10L, "010C", 1500f), Triple(11L, "0105", 80f))

    @After
    fun tearDown() {
        clearAllMocks()
        unmockkStatic(FileProvider::class)
    }

    private fun stubEnvironment(shared: Uri = mockk(), captured: CapturingSlot<File>? = null) {
        every { context.cacheDir } returns tempFolder.root
        every { context.packageName } returns "de.adv990de.obd2"
        mockkStatic(FileProvider::class)
        if (captured != null) every { FileProvider.getUriForFile(any(), any(), capture(captured)) } returns shared
        else every { FileProvider.getUriForFile(any(), any(), any()) } returns shared
    }

    private fun tripCursor(): Cursor {
        var index = -1
        return mockk {
            every { getColumnIndexOrThrow("timestamp") } returns 0
            every { getColumnIndexOrThrow("pidId") } returns 1
            every { getColumnIndexOrThrow("value") } returns 2
            every { getColumnIndexOrThrow("source") } returns 3
            every { moveToNext() } answers { index++; index < readings.size }
            every { getLong(0) } answers { readings[index].first }
            every { getString(1) } answers { readings[index].second }
            every { getFloat(2) } answers { readings[index].third }
            every { getString(3) } returns "ECU"
            every { close() } just Runs
        }
    }

    private fun logCursor(): Cursor {
        var index = -1
        return mockk {
            every { getColumnIndexOrThrow("timestamp") } returns 0
            every { getColumnIndexOrThrow("level") } returns 1
            every { getColumnIndexOrThrow("message") } returns 2
            every { moveToNext() } answers { index++; index < logRows.size }
            every { getLong(0) } answers { logRows[index].first }
            every { getString(1) } answers { logRows[index].second }
            every { getString(2) } answers { logRows[index].third }
            every { close() } just Runs
        }
    }

    private fun stubSettingsAndCounters(fuelKm: Float? = 12.5f, odo: GpsOdometer? = GpsOdometer(40_000, 4.25f)) {
        coEvery { settings.snapshot() } returns sampleSettings()
        every { fuel.currentKm() } returns fuelKm
        every { odometer.current() } returns odo
    }

    private fun stubData(tripIds: List<Long> = listOf(1L, 2L), tripRows: Long = 2L, logEntries: List<LogEntry> = entries, logCount: Int = logRows.size, meta: List<SessionMetaRow> = emptyList(), history: List<DtcHistoryEntry> = emptyList()) {
        coEvery { dtcRepo.all() } returns history
        every { tracks.tracks } returns flowOf(emptyList())
        coEvery { sessionDao.metaByIds(any()) } answers { meta.filter { it.id in firstArg<List<Long>>() } }
        every { sessionDao.observeIds() } returns flowOf(tripIds)
        coEvery { sessionDao.idsWithReadings() } returns tripIds
        coEvery { sensorReadingDao.countExcept(any()) } returns tripRows
        every { sensorReadingDao.getBySessionCursor(any()) } answers { tripCursor() }
        coEvery { logbook.all() } returns logEntries
        every { appLogDao.getExportCursor(any()) } answers { logCursor() }
        coEvery { appLogDao.countAfter(0L) } returns logRows.size
        every { appLogs.logs } returns flowOf(List(logCount) { AppLogEntity(id = it + 1L, timestamp = 1L, level = "INFO", message = "m") })
    }

    private fun summary(id: Long, name: String, pointCount: Int = 2, running: Boolean = false) = TrackSummary(
        id = id, name = name, source = TrackSource.RECORDED, startMs = 1_000L, endMs = 61_000L, sessionId = null,
        distanceM = 100, ascentM = null, descentM = null, pointCount = pointCount, createdMs = 1_000L, running = running,
    )

    /** Erfundene Punkte (um 50 N, 10 E): [count] Stueck ab [lat0]. */
    private fun trackPoints(count: Int, lat0: Double = 50.0) = List(count) { TrackPoint(1_700_000_000_000L + it * 1_000L, lat0 + it * 0.0001, 10.0, 100f, 5f, 30f) }

    /** Die Tracks der Datenbank, **neueste zuerst** (so liefert sie das Repository); [pointsOf] liefert die Punkte je Id. */
    private fun stubTracks(list: List<TrackSummary>, pointsOf: (Long) -> List<TrackPoint> = { trackPoints(2) }) {
        every { tracks.tracks } returns flowOf(list)
        coEvery { tracks.points(any()) } answers { pointsOf(firstArg()) }
        coEvery { tracks.waypoints(any()) } returns emptyList()
    }

    private fun gpxOf(file: File): GpxFile = readGpx(zipBytes(file, "tracks.gpx").inputStream(), newParser = { KXmlParser() })

    private fun exportedFiles(): List<File> = File(tempFolder.root, "exports").listFiles().orEmpty().filter { it.isFile }.sortedBy { it.name }

    private fun request(vararg parts: DataPart, format: ExportFormat = ExportFormat.PACKAGE) = ExportRequest(parts.toSet(), format)

    private fun zipNames(file: File): List<String> = ZipFile(file).use { z -> z.entries().toList().map { it.name } }

    private fun zipBytes(file: File, name: String): ByteArray = ZipFile(file).use { z -> z.getInputStream(z.getEntry(name)).readBytes() }

    // --- CSV: dieselben Bytes wie der bisherige Weg ---

    @Test
    fun `csv of the trips is the same file as the trip export of today`() = runTest {
        stubData()
        stubEnvironment()
        exporter.share(request(DataPart.TRIPS, format = ExportFormat.CSV))
        val viaTransfer = exportedFiles().single()
        val direct = ByteArrayOutputStream().also { out -> out.writer().use { sessions.writeTripsCsv(it, listOf(1L, 2L)) } }.toByteArray()
        assertTrue(viaTransfer.name.startsWith("session_all_"))
        assertArrayEquals(direct, viaTransfer.readBytes())
        assertTrue(viaTransfer.readText().startsWith("timestamp,pid,value,name,source,session\n"))
    }

    @Test
    fun `csv of the logbook is the same file as the logbook export of today`() = runTest {
        stubData()
        stubEnvironment()
        exporter.share(request(DataPart.LOGBOOK, format = ExportFormat.CSV))
        val viaTransfer = exportedFiles().single()
        val direct = ByteArrayOutputStream().also { out -> out.writer().use { LogbookExporter(context, logbook).writeCsv(it) } }.toByteArray()
        assertTrue(viaTransfer.name.startsWith("logbook_"))
        assertArrayEquals(direct, viaTransfer.readBytes())
    }

    @Test
    fun `csv of the app log is the same file as the app log export of today`() = runTest {
        stubData()
        stubEnvironment()
        exporter.share(request(DataPart.APP_LOG, format = ExportFormat.CSV))
        val viaTransfer = exportedFiles().single()
        val direct = ByteArrayOutputStream().also { out -> out.writer().use { AppLogExporter(context, appLogDao).writeCsv(it) } }.toByteArray()
        assertTrue(viaTransfer.name.startsWith("applog_"))
        assertArrayEquals(direct, viaTransfer.readBytes())
        assertTrue(viaTransfer.readText().contains("\"boom, \"\"quoted\"\"\""))
    }

    @Test
    fun `csv with two parts is refused`() = runTest {
        stubData()
        stubEnvironment()
        try {
            exporter.share(request(DataPart.TRIPS, DataPart.LOGBOOK, format = ExportFormat.CSV))
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `csv of a part that has no csv is refused`() = runTest {
        stubData()
        stubEnvironment()
        try {
            exporter.share(request(DataPart.SETTINGS, format = ExportFormat.CSV))
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    // --- Paket ---

    @Test
    fun `the package has the manifest first, then trips, logbook and app log - and trips equal the csv bytes`() = runTest {
        stubData()
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.APP_LOG, DataPart.LOGBOOK, DataPart.TRIPS))

        val pkg = file.captured
        assertTrue(pkg.name.startsWith("obd-dashboard_") && pkg.name.endsWith(".zip"))
        assertEquals(listOf("manifest.json", "trips.csv", "logbook.csv", "applog.csv"), zipNames(pkg))
        val direct = ByteArrayOutputStream().also { out -> out.writer().use { sessions.writeTripsCsv(it, listOf(1L, 2L)) } }.toByteArray()
        assertArrayEquals(direct, zipBytes(pkg, "trips.csv"))
        val manifest = parseManifest(String(zipBytes(pkg, "manifest.json"), Charsets.UTF_8))
        assertNotNull(manifest)
        assertEquals(PackageFormat.VERSION, manifest!!.format)
        assertEquals("9.9.9", manifest.appVersion)
        assertEquals(1_700_000_000_000L, manifest.createdMs)
        assertEquals(mapOf(DataPart.TRIPS to 2, DataPart.LOGBOOK to 2, DataPart.APP_LOG to 2), manifest.parts)
    }

    @Test
    fun `trips_meta csv follows trips csv and carries the VIN and codes of the trips with a detail`() = runTest {
        stubData(meta = listOf(SessionMetaRow(2L, "TESTVIN0000000001", "P0301,P0420?"), SessionMetaRow(1L, null, null)))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRIPS, DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "trips.csv", "trips_meta.csv", "logbook.csv"), zipNames(file.captured))
        assertEquals(
            "session,vin,dtcs_recorded,dtc_codes\n2,TESTVIN0000000001,1,\"P0301,P0420?\"\n",
            String(zipBytes(file.captured, "trips_meta.csv"), Charsets.UTF_8),
        )
    }

    @Test
    fun `trips_meta csv is not written when no trip has a detail`() = runTest {
        stubData(meta = listOf(SessionMetaRow(1L, null, null), SessionMetaRow(2L, null, null)))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRIPS))

        assertEquals(listOf("manifest.json", "trips.csv"), zipNames(file.captured))
    }

    @Test
    fun `trips_meta csv is not written when the trips are not chosen`() = runTest {
        stubData(meta = listOf(SessionMetaRow(2L, "TESTVIN0000000001", "P0301")))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(file.captured))
    }

    @Test
    fun `the csv of the trips does not carry the meta file`() = runTest {
        stubData(meta = listOf(SessionMetaRow(2L, "TESTVIN0000000001", "P0301")))
        stubEnvironment()
        exporter.share(request(DataPart.TRIPS, format = ExportFormat.CSV))

        val file = exportedFiles().single()
        assertTrue(file.name.startsWith("session_all_"))
        assertFalse(file.readText().contains("TESTVIN"))
    }

    @Test
    fun `empty parts are not written and not named in the manifest`() = runTest {
        stubData(tripIds = emptyList())
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRIPS, DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(file.captured))
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        assertEquals(mapOf(DataPart.LOGBOOK to 2), manifest.parts)
    }

    @Test
    fun `the manifest counts what this export wrote, not a later count`() = runTest {
        // Jede spaetere Abfrage des Logbuchs liefert nur noch einen Eintrag: Manifest und Datei beruhen auf derselben, ersten Abfrage.
        stubData()
        var call = 0
        coEvery { logbook.all() } answers { if (call++ < 1) entries else entries.take(1) }
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.LOGBOOK))
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        val written = zipBytes(file.captured, "logbook.csv").toString(Charsets.UTF_8).lines().count { it.isNotBlank() } - 1
        assertEquals(2, written)
        assertEquals(written, manifest.parts[DataPart.LOGBOOK])
    }

    @Test
    fun `a package with every chosen part empty is an error and leaves no file`() = runTest {
        stubData(tripIds = emptyList(), logEntries = emptyList())
        stubEnvironment()
        try {
            exporter.share(request(DataPart.TRIPS, DataPart.LOGBOOK))
            fail("expected IllegalStateException")
        } catch (e: IllegalStateException) {
            assertEquals("Nothing to export", e.message)
        }
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `the fault history follows the logbook and precedes the app log and the manifest counts its codes`() = runTest {
        stubData(history = historyRows)
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.APP_LOG, DataPart.DTC_HISTORY, DataPart.LOGBOOK, DataPart.TRIPS))

        assertEquals(listOf("manifest.json", "trips.csv", "logbook.csv", "dtc_history.csv", "applog.csv"), zipNames(file.captured))
        assertEquals(
            "code,first_seen,last_seen,last_was_pending\nP0301,1000,3000,0\nP0420,2000,2000,1\n",
            String(zipBytes(file.captured, "dtc_history.csv"), Charsets.UTF_8),
        )
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        assertEquals(2, manifest.parts[DataPart.DTC_HISTORY])
    }

    @Test
    fun `an empty fault history is not written and not named in the manifest`() = runTest {
        stubData(history = emptyList())
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.DTC_HISTORY, DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(file.captured))
        assertEquals(null, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.DTC_HISTORY])
    }

    @Test
    fun `a fault history that is not chosen is not written`() = runTest {
        stubData(history = historyRows)
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(file.captured))
    }

    @Test
    fun `the fault history alone is a package, never a csv`() = runTest {
        stubData(history = historyRows)
        stubEnvironment()
        try {
            exporter.share(request(DataPart.DTC_HISTORY, format = ExportFormat.CSV))
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    // --- counts ---

    @Test
    fun `counts leave out the trip that is being recorded and count the visible app log`() = runTest {
        stubData(tripIds = listOf(1L, 2L, 3L), logCount = 5)
        coEvery { sessionDao.insert(any<SessionEntity>()) } returns 3L
        sessions.startSession()
        coEvery { dtcRepo.all() } returns historyRows
        val counts = exporter.counts()
        assertEquals(2, counts.trips)
        assertEquals(2, counts.logbook)
        assertEquals(5, counts.appLog)
        assertEquals(2, counts.dtcHistory)
        assertEquals(2, counts.of(DataPart.DTC_HISTORY))
        assertEquals(2, counts.of(DataPart.TRIPS))
        assertEquals(5, counts.of(DataPart.APP_LOG))
        assertEquals(null, counts.of(DataPart.SETTINGS))
        assertEquals(null, counts.of(DataPart.COUNTERS))
        assertFalse(counts.isEmpty(DataPart.TRIPS))
    }

    @Test
    fun `counts carry the readings of the trips the export writes, without the trip being recorded`() = runTest {
        stubData(tripIds = listOf(1L, 2L, 3L))
        coEvery { sensorReadingDao.countExcept(null) } returns 1_300_000L
        coEvery { sensorReadingDao.countExcept(3L) } returns 1_250_000L
        assertEquals("ohne laufende Aufzeichnung zaehlt jeder Messwert", 1_300_000L, exporter.counts().tripRows)
        coEvery { sessionDao.insert(any<SessionEntity>()) } returns 3L
        sessions.startSession()
        assertEquals("die Messwerte der laufenden Fahrt stehen nicht in der Datei", 1_250_000L, exporter.counts().tripRows)
        coVerify(exactly = 1) { sensorReadingDao.countExcept(3L) }
    }

    @Test
    fun `a running trip is not part of a package`() = runTest {
        stubData(tripIds = listOf(1L, 2L, 3L))
        coEvery { sessionDao.insert(any<SessionEntity>()) } returns 3L
        sessions.startSession()
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRIPS))
        assertEquals(2, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.TRIPS])
        assertEquals(listOf(1L, 2L), sessions.exportableSessionIds())
    }

    @Test
    fun `isEmpty is true only for a zero count`() {
        val counts = ExportCounts(trips = 0, logbook = 3, appLog = 0)
        assertTrue(counts.isEmpty(DataPart.TRIPS))
        assertFalse(counts.isEmpty(DataPart.LOGBOOK))
        assertFalse(counts.isEmpty(DataPart.SETTINGS))
    }

    // --- Dateinamen ---

    @Test
    fun `suggested names follow the old names for csv and the package name for a package`() {
        assertTrue(exporter.suggestedFileName(request(DataPart.TRIPS, format = ExportFormat.CSV)).startsWith("session_all_"))
        assertTrue(exporter.suggestedFileName(request(DataPart.LOGBOOK, format = ExportFormat.CSV)).startsWith("logbook_"))
        assertTrue(exporter.suggestedFileName(request(DataPart.APP_LOG, format = ExportFormat.CSV)).startsWith("applog_"))
        assertEquals(PackageFormat.fileName(1_700_000_000_000L), exporter.suggestedFileName(request(DataPart.TRIPS, DataPart.LOGBOOK)))
        assertEquals(PackageFormat.fileName(1_700_000_000_000L), exporter.suggestedFileName(request(DataPart.TRIPS)))
    }

    // --- save ---

    @Test
    fun `save writes the package into the target and removes the cache file`() = runTest {
        stubData()
        stubEnvironment()
        val target = mockk<Uri>()
        val out = ByteArrayOutputStream()
        val resolver = mockk<ContentResolver>()
        every { context.contentResolver } returns resolver
        every { resolver.openOutputStream(target, "w") } returns out

        exporter.save(target, request(DataPart.LOGBOOK))

        val tmp = tempFolder.newFile("saved.zip").also { it.writeBytes(out.toByteArray()) }
        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(tmp))
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `save with csv writes the old csv into the target`() = runTest {
        stubData()
        stubEnvironment()
        val target = mockk<Uri>()
        val out = ByteArrayOutputStream()
        val resolver = mockk<ContentResolver>()
        every { context.contentResolver } returns resolver
        every { resolver.openOutputStream(target, "w") } returns out

        exporter.save(target, request(DataPart.LOGBOOK, format = ExportFormat.CSV))

        val direct = ByteArrayOutputStream().also { o -> o.writer().use { LogbookExporter(context, logbook).writeCsv(it) } }.toByteArray()
        assertArrayEquals(direct, out.toByteArray())
    }

    @Test
    fun `a failure while writing leaves the target untouched`() = runTest {
        stubData()
        stubEnvironment()
        coEvery { logbook.all() } throws IOException("db gone")
        val target = mockk<Uri>()
        val resolver = mockk<ContentResolver>()
        every { context.contentResolver } returns resolver
        every { resolver.openOutputStream(target, "w") } returns ByteArrayOutputStream()

        try {
            exporter.save(target, request(DataPart.LOGBOOK, DataPart.TRIPS))
            fail("expected IOException")
        } catch (_: IOException) {
        }
        io.mockk.verify(exactly = 0) { resolver.openOutputStream(any(), any()) }
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `a cancellation is never turned into another error`() = runTest {
        stubData()
        stubEnvironment()
        coEvery { logbook.all() } throws CancellationException("cancelled")
        try {
            exporter.share(request(DataPart.LOGBOOK))
            fail("expected CancellationException")
        } catch (_: CancellationException) {
        }
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `an empty request is refused`() {
        try {
            ExportRequest(emptySet(), ExportFormat.PACKAGE)
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun `the manifest counts the app log rows the file really has, not the 1000 the screen shows`() = runTest {
        stubData(logCount = 1000)
        val total = 1500
        coEvery { appLogDao.countAfter(0L) } returns total
        every { appLogDao.getExportCursor(any()) } answers {
            var index = -1
            mockk {
                every { getColumnIndexOrThrow("timestamp") } returns 0
                every { getColumnIndexOrThrow("level") } returns 1
                every { getColumnIndexOrThrow("message") } returns 2
                every { moveToNext() } answers { index++; index < total }
                every { getLong(0) } answers { index.toLong() }
                every { getString(1) } returns "INFO"
                every { getString(2) } returns "m"
                every { close() } just Runs
            }
        }
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.APP_LOG))
        val written = zipBytes(file.captured, "applog.csv").toString(Charsets.UTF_8).lines().count { it.isNotBlank() } - 1
        assertEquals(total, written)
        assertEquals(written, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.APP_LOG])
    }

    @Test
    fun `the manifest counts only trips that have rows in the file`() = runTest {
        // trip 2 has no readings: it is not part of the export, the file has two trips
        stubData(tripIds = listOf(1L, 2L, 3L))
        coEvery { sessionDao.idsWithReadings() } returns listOf(1L, 3L)
        every { sensorReadingDao.getBySessionCursor(any()) } answers { tripCursor() }
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRIPS))
        val lines = zipBytes(file.captured, "trips.csv").toString(Charsets.UTF_8).lines().filter { it.isNotBlank() }.drop(1)
        val tripsInFile = lines.map { it.substringAfterLast(',') }.toSet()
        assertEquals(setOf("1", "3"), tripsInFile)
        assertEquals(tripsInFile.size, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.TRIPS])
    }

    @Test
    fun `csv of an empty logbook or app log is refused like the package`() = runTest {
        stubData(logEntries = emptyList())
        coEvery { appLogDao.countAfter(0L) } returns 0
        stubEnvironment()
        for (part in listOf(DataPart.LOGBOOK, DataPart.APP_LOG)) {
            try {
                exporter.share(request(part, format = ExportFormat.CSV))
                fail("expected IllegalStateException for $part")
            } catch (e: IllegalStateException) {
                assertEquals("Nothing to export", e.message)
            }
            try {
                exporter.save(mockk<Uri>(), request(part, format = ExportFormat.CSV))
                fail("expected IllegalStateException for $part")
            } catch (e: IllegalStateException) {
                assertEquals("Nothing to export", e.message)
            }
        }
        assertTrue(exportedFiles().isEmpty())
    }

    // --- Phase 3: Einstellungen und Zaehler ---

    @Test
    fun `the package holds settings and counters between the logbook and the fault history, in the fixed order`() = runTest {
        stubData(history = historyRows, meta = listOf(SessionMetaRow(2L, "TESTVIN0000000001", "P0301")))
        stubSettingsAndCounters()
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.APP_LOG, DataPart.COUNTERS, DataPart.DTC_HISTORY, DataPart.SETTINGS, DataPart.LOGBOOK, DataPart.TRIPS))

        assertEquals(
            listOf("manifest.json", "trips.csv", "trips_meta.csv", "logbook.csv", "settings.json", "counters.json", "dtc_history.csv", "applog.csv"),
            zipNames(file.captured),
        )
    }

    @Test
    fun `settings json is the catalog file of the effective settings and the manifest counts them`() = runTest {
        stubData()
        stubSettingsAndCounters()
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.SETTINGS))

        assertEquals(listOf("manifest.json", "settings.json"), zipNames(file.captured))
        val parsed = parseSettingsJson(String(zipBytes(file.captured, "settings.json"), Charsets.UTF_8))
        assertEquals(sampleSettings(), parsed.valid)
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        assertEquals(mapOf(DataPart.SETTINGS to sampleSettings().size), manifest.parts)
    }

    @Test
    fun `counters json reads the memory state of both counters`() = runTest {
        stubData()
        stubSettingsAndCounters()
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.COUNTERS))

        val values = parseCountersJson(String(zipBytes(file.captured, "counters.json"), Charsets.UTF_8)).values
        assertEquals(12.5f, values.fuelKmSinceFill)
        assertEquals(40_000, values.gpsAnchorKm)
        assertEquals(4.25f, values.gpsKm)
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        assertEquals(mapOf(DataPart.COUNTERS to 3), manifest.parts)
    }

    @Test
    fun `counters json has no odometer keys when there is no estimate and no fuel key when the counter is not loaded`() = runTest {
        stubData()
        stubSettingsAndCounters(fuelKm = null, odo = null)
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.COUNTERS, DataPart.LOGBOOK))

        assertEquals("{\"format\":1}", String(zipBytes(file.captured, "counters.json"), Charsets.UTF_8))
        assertEquals(0, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.COUNTERS])
    }

    @Test
    fun `settings and counters are always exportable, they have no count`() = runTest {
        stubData(tripIds = emptyList(), logEntries = emptyList(), logCount = 0)
        val counts = exporter.counts()
        assertEquals(null, counts.of(DataPart.SETTINGS))
        assertEquals(null, counts.of(DataPart.COUNTERS))
        assertFalse(counts.isEmpty(DataPart.SETTINGS) || counts.isEmpty(DataPart.COUNTERS))
    }

    // --- Tracks im Paket ---

    @Test
    fun `the tracks follow the trips and precede the logbook in the package, one trk for every finished track, the oldest first`() = runTest {
        stubData()
        stubTracks(listOf(summary(3, "Newest"), summary(2, "Middle"), summary(1, "Oldest")))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.LOGBOOK, DataPart.TRACKS, DataPart.TRIPS))

        assertEquals(listOf("manifest.json", "trips.csv", "tracks.gpx", "logbook.csv"), zipNames(file.captured))
        val gpx = gpxOf(file.captured)
        assertEquals(listOf("Oldest", "Middle", "Newest"), gpx.tracks.map { it.name })
        assertEquals(listOf(2, 2, 2), gpx.tracks.map { it.points.size })
        val manifest = parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!
        assertEquals(3, manifest.parts[DataPart.TRACKS])
    }

    @Test
    fun `the points of a track reach the file unchanged`() = runTest {
        stubData()
        val original = trackPoints(5, lat0 = 50.25)
        stubTracks(listOf(summary(1, "One", pointCount = 5))) { original }
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        val back = gpxOf(file.captured).tracks.single().points
        assertEquals(original.map { it.timeMs }, back.map { it.timeMs })
        assertEquals(original.map { Math.round(it.lat * 1e7) }, back.map { Math.round(it.lat * 1e7) })
        assertEquals(original.map { it.ele }, back.map { it.ele })
    }

    @Test
    fun `the recording in progress and tracks without points are not part of the package`() = runTest {
        stubData()
        stubTracks(listOf(summary(4, "Running", running = true), summary(3, "Empty", pointCount = 0), summary(2, "Done"), summary(1, "Also done")))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        assertEquals(listOf("Also done", "Done"), gpxOf(file.captured).tracks.map { it.name })
        assertEquals(2, parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts[DataPart.TRACKS])
        coVerify(exactly = 0) { tracks.points(4L) }
        coVerify(exactly = 0) { tracks.points(3L) }
    }

    @Test
    fun `a track that is gone when it is written is left out of the file`() = runTest {
        stubData()
        stubTracks(listOf(summary(2, "Gone"), summary(1, "Kept"))) { id -> if (id == 2L) emptyList() else trackPoints(2) }
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        assertEquals(listOf("Kept"), gpxOf(file.captured).tracks.map { it.name })
        // der Leser wirft eine Spur ohne Punkt ohnehin weg: in der Datei selbst darf sie gar nicht erst stehen
        assertEquals(1, Regex("<trk>").findAll(String(zipBytes(file.captured, "tracks.gpx"), Charsets.UTF_8)).count())
    }

    @Test
    fun `without a finished track the tracks alone are nothing to export and no file is left`() = runTest {
        stubData()
        stubTracks(listOf(summary(1, "Running", running = true), summary(2, "Empty", pointCount = 0)))
        stubEnvironment()
        try {
            exporter.share(request(DataPart.TRACKS))
            fail("expected nothing to export")
        } catch (e: IllegalStateException) {
            assertEquals("Nothing to export", e.message)
        }
        assertTrue(exportedFiles().isEmpty())
    }

    @Test
    fun `tracks without a finished track are skipped when other parts are chosen too`() = runTest {
        stubData()
        stubTracks(emptyList())
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS, DataPart.LOGBOOK))

        assertEquals(listOf("manifest.json", "logbook.csv"), zipNames(file.captured))
        assertFalse(DataPart.TRACKS in parseManifest(String(zipBytes(file.captured, "manifest.json"), Charsets.UTF_8))!!.parts)
    }

    @Test
    fun `a package of the default parts holds no tracks and does not even ask for them`() = runTest {
        stubData()
        stubSettingsAndCounters()
        stubTracks(listOf(summary(1, "Secret route")))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(*DataPart.DEFAULT_EXPORT.toTypedArray()))

        assertFalse("tracks.gpx" in zipNames(file.captured))
        coVerify(exactly = 0) { tracks.points(any()) }
    }

    @Test
    fun `the tracks are no csv`() = runTest {
        stubData()
        stubEnvironment()
        try {
            exporter.share(request(DataPart.TRACKS, format = ExportFormat.CSV))
            fail("expected an IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // erwartet: eine CSV-Datei gibt es nur fuer Fahrten, Logbuch und App-Log
        }
    }

    @Test
    fun `counts name the finished tracks only`() = runTest {
        stubData()
        stubTracks(listOf(summary(4, "Running", running = true), summary(3, "Empty", pointCount = 0), summary(2, "Done"), summary(1, "Also done")))
        assertEquals(2, exporter.counts().tracks)
        assertEquals(2, exporter.counts().of(DataPart.TRACKS))
        assertFalse(exporter.counts().isEmpty(DataPart.TRACKS))
    }

    @Test
    fun `counts report no tracks as empty`() = runTest {
        stubData()
        assertEquals(0, exporter.counts().tracks)
        assertTrue(exporter.counts().isEmpty(DataPart.TRACKS))
    }

    @Test
    fun `tracks are written one after the other and a failure while writing leaves no file`() = runTest {
        stubData()
        stubTracks(listOf(summary(2, "Second"), summary(1, "First"))) { id -> if (id == 2L) throw IOException("disk") else trackPoints(2) }
        stubEnvironment()
        try {
            exporter.share(request(DataPart.TRACKS))
            fail("expected the IOException")
        } catch (e: IOException) {
            assertEquals("disk", e.message)
        }
        assertTrue(exportedFiles().isEmpty())
    }

    // --- Wegpunkte im Paket ---

    private fun wp(name: String?, lat: Double, lon: Double = 10.0) = de.adv990de.obd2.track.Waypoint(name, lat, lon, null)

    @Test
    fun `the waypoints of all tracks stand once before all tracks in the package file`() = runTest {
        stubData()
        stubTracks(listOf(summary(2, "Second"), summary(1, "First")))
        val shared = wp("Shared", 50.0005)
        coEvery { tracks.waypoints(1) } returns listOf(wp("Only first", 50.0001), shared)
        coEvery { tracks.waypoints(2) } returns listOf(shared, wp("Only second", 50.0009))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        val text = String(zipBytes(file.captured, "tracks.gpx"), Charsets.UTF_8)
        assertEquals("a waypoint that belongs to two tracks is written once", 3, Regex("<wpt ").findAll(text).count())
        assertTrue("every wpt stands before the first trk", text.lastIndexOf("<wpt") < text.indexOf("<trk>"))
        val back = gpxOf(file.captured)
        assertEquals(setOf("Only first", "Shared", "Only second"), back.waypoints.map { it.name }.toSet())
        assertEquals(listOf("First", "Second"), back.tracks.map { it.name })
    }

    @Test
    fun `waypoints of a track that is not written are not written either`() = runTest {
        stubData()
        stubTracks(listOf(summary(3, "Running", running = true), summary(2, "Empty", pointCount = 0), summary(1, "Done")))
        coEvery { tracks.waypoints(1) } returns listOf(wp("Mine", 50.0001))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        assertEquals(listOf("Mine"), gpxOf(file.captured).waypoints.map { it.name })
        coVerify(exactly = 0) { tracks.waypoints(3L) }
        coVerify(exactly = 0) { tracks.waypoints(2L) }
    }

    @Test
    fun `tracks without waypoints give a package file without wpt`() = runTest {
        stubData()
        stubTracks(listOf(summary(1, "Done")))
        val file = slot<File>()
        stubEnvironment(captured = file)
        exporter.share(request(DataPart.TRACKS))

        assertFalse(String(zipBytes(file.captured, "tracks.gpx"), Charsets.UTF_8).contains("<wpt"))
    }
}
