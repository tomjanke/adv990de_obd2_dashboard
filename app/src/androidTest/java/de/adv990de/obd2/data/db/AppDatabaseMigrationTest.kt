package de.adv990de.obd2.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_DB = "migration-test"

/**
 * Covers [MIGRATION_1_2], [MIGRATION_2_3], [MIGRATION_3_4], [MIGRATION_4_5], [MIGRATION_5_6], [MIGRATION_6_7] and [MIGRATION_7_8], which hand-write their SQL statements
 * instead of relying on Room's generated migrations — a hand-written migration has no compile-time
 * guarantee of matching the exported schema, so this asserts the resulting table shape (Room validates
 * it against the exported JSON), that rows written before the migration survive it, and that the DAO
 * can actually read/write through the new table. No destructive fallback is configured, so a wrong
 * migration would crash every updating user at the first database open.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate1To2_createsAppLogTableWithExpectedColumns() {
        // Create the DB at v1 (no app_log table yet) using the exported v1 schema.
        helper.createDatabase(TEST_DB, 1).close()

        // Run MIGRATION_1_2 and let Room validate the result against the exported v2 schema.
        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)

        val columns = mutableSetOf<String>()
        migratedDb.query("PRAGMA table_info(app_log)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(nameIndex))
            }
        }
        assertEquals(setOf("id", "timestamp", "level", "message"), columns)
        migratedDb.close()
    }

    @Test
    fun migrate1To2_insertAndReadRowAfterMigration() {
        helper.createDatabase(TEST_DB, 1).close()
        helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2).close()

        // Re-open through Room itself (not the raw SupportSQLiteDatabase) so the DAO can be used.
        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()

        helper.closeWhenFinished(db)

        runBlocking {
            db.appLogDao().insert(
                de.adv990de.obd2.data.db.entity.AppLogEntity(
                    timestamp = 1234L,
                    level = "INFO",
                    message = "hello after migration"
                )
            )
            val entries = db.appLogDao().getAllNewestFirst().first()
            assertEquals(1, entries.size)
            assertEquals("hello after migration", entries[0].message)
        }
    }

    // ── 2 -> 3: the local fault history ───────────────────────────────────────

    @Test
    fun migrate2To3_createsDtcHistoryTableWithExpectedColumns() {
        helper.createDatabase(TEST_DB, 2).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)

        val columns = mutableSetOf<String>()
        migratedDb.query("PRAGMA table_info(dtc_history)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) columns.add(cursor.getString(nameIndex))
        }
        assertEquals(setOf("code", "firstSeen", "lastSeen", "lastWasPending"), columns)
        migratedDb.close()
    }

    @Test
    fun migrate2To3_keepsTripsReadingsAndLogsWrittenBeforeTheUpdate() {
        helper.createDatabase(TEST_DB, 2).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin) VALUES (1, 1000, 2000, 'VIN123')")
            execSQL("INSERT INTO sensor_readings (id, sessionId, timestamp, pidId, value) VALUES (1, 1, 1500, '010C', 1200.0)")
            execSQL("INSERT INTO app_log (id, timestamp, level, message) VALUES (1, 1234, 'INFO', 'before the update')")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)

        migratedDb.query("SELECT vehicleVin FROM sessions WHERE id = 1").use {
            assertEquals(1, it.count); it.moveToFirst(); assertEquals("VIN123", it.getString(0))
        }
        migratedDb.query("SELECT value FROM sensor_readings WHERE sessionId = 1").use {
            assertEquals(1, it.count); it.moveToFirst(); assertEquals(1200.0f, it.getFloat(0), 0.001f)
        }
        migratedDb.query("SELECT message FROM app_log").use {
            assertEquals(1, it.count); it.moveToFirst(); assertEquals("before the update", it.getString(0))
        }
        migratedDb.close()
    }

    @Test
    fun migrate1To3_theWholeChainWorks() {
        helper.createDatabase(TEST_DB, 1).close()

        helper.runMigrationsAndValidate(TEST_DB, APP_DATABASE_VERSION, true, *ALL_MIGRATIONS).close()
    }

    @Test
    fun migrate2To3_dtcHistoryIsUsableThroughTheDao() {
        helper.createDatabase(TEST_DB, 2).close()
        helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            db.dtcHistoryDao().recordSeen(code = "P0301", now = 5_000L, pending = false)
            val rows = db.dtcHistoryDao().observeAll().first()
            assertEquals(1, rows.size)
            assertEquals("P0301", rows[0].code)
            assertEquals(5_000L, rows[0].firstSeen)
        }
    }

    // ── 3 -> 4: where a reading came from ─────────────────────────────────────

    @Test
    fun migrate3To4_addsANullableSourceColumnWithoutADefault() {
        helper.createDatabase(TEST_DB, 3).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4)

        migratedDb.query("PRAGMA table_info(sensor_readings)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            val notNull = cursor.getColumnIndexOrThrow("notnull")
            val default = cursor.getColumnIndexOrThrow("dflt_value")
            val source = generateSequence { if (cursor.moveToNext()) cursor else null }
                .firstOrNull { it.getString(name) == "source" }
            assertEquals("the column exists", true, source != null)
            assertEquals("nullable: an old row has no known source", 0, source!!.getInt(notNull))
            assertEquals("no default: nothing is guessed", true, source.isNull(default))
        }
        migratedDb.close()
    }

    @Test
    fun migrate3To4_keepsReadingsWrittenBeforeTheUpdate_andTheirSourceStaysUnknown() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin) VALUES (1, 1000, 2000, 'VIN123')")
            execSQL("INSERT INTO sensor_readings (id, sessionId, timestamp, pidId, value) VALUES (1, 1, 1500, '010D', 80.0)")
            execSQL("INSERT INTO dtc_history (code, firstSeen, lastSeen, lastWasPending) VALUES ('P0301', 10, 20, 0)")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4)

        migratedDb.query("SELECT pidId, value, source FROM sensor_readings WHERE sessionId = 1").use {
            assertEquals(1, it.count); it.moveToFirst()
            assertEquals("010D", it.getString(0))
            assertEquals(80.0f, it.getFloat(1), 0.001f)
            assertEquals("a row recorded before the update has no known source", true, it.isNull(2))
        }
        migratedDb.query("SELECT code FROM dtc_history").use { assertEquals(1, it.count) }
        migratedDb.close()
    }

    @Test
    fun migrate3To4_newReadingsCarryTheirSourceThroughTheDao() {
        helper.createDatabase(TEST_DB, 3).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin) VALUES (1, 1000, 2000, NULL)")
            close()
        }
        helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            db.sensorReadingDao().insertAll(
                listOf(
                    de.adv990de.obd2.data.db.entity.SensorReadingEntity(sessionId = 1, timestamp = 1, pidId = "010D", value = 50f, source = "ECU"),
                    de.adv990de.obd2.data.db.entity.SensorReadingEntity(sessionId = 1, timestamp = 2, pidId = "010D", value = 49f, source = "GPS"),
                    de.adv990de.obd2.data.db.entity.SensorReadingEntity(sessionId = 1, timestamp = 3, pidId = "010D", value = 48f),
                )
            )
            val sources = mutableListOf<String?>()
            db.openHelper.readableDatabase.query("SELECT source FROM sensor_readings ORDER BY id").use { c ->
                while (c.moveToNext()) sources.add(if (c.isNull(0)) null else c.getString(0))
            }
            assertEquals(listOf("ECU", "GPS", null), sources)
        }
    }

    // ── 4 -> 5: the fault codes a trip had at its start ───────────────────────

    @Test
    fun migrate4To5_addsANullableDtcCodesColumnWithoutADefault() {
        helper.createDatabase(TEST_DB, 4).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        migratedDb.query("PRAGMA table_info(sessions)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            val notNull = cursor.getColumnIndexOrThrow("notnull")
            val default = cursor.getColumnIndexOrThrow("dflt_value")
            val column = generateSequence { if (cursor.moveToNext()) cursor else null }
                .firstOrNull { it.getString(name) == "dtcCodes" }
            assertEquals("the column exists", true, column != null)
            assertEquals("nullable: an old trip has no known fault codes", 0, column!!.getInt(notNull))
            assertEquals("no default: nothing is guessed", true, column.isNull(default))
        }
        migratedDb.close()
    }

    @Test
    fun migrate4To5_keepsTripsAndReadingsWrittenBeforeTheUpdate_andTheirFaultCodesStayNotRecorded() {
        helper.createDatabase(TEST_DB, 4).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin) VALUES (1, 1000, 2000, 'VIN123')")
            execSQL("INSERT INTO sensor_readings (id, sessionId, timestamp, pidId, value, source) VALUES (1, 1, 1500, '010D', 80.0, 'ECU')")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        migratedDb.query("SELECT startTime, endTime, vehicleVin, dtcCodes FROM sessions WHERE id = 1").use {
            assertEquals(1, it.count); it.moveToFirst()
            assertEquals(1000L, it.getLong(0))
            assertEquals(2000L, it.getLong(1))
            assertEquals("VIN123", it.getString(2))
            assertEquals("a trip recorded before the update has no known fault codes — not 'none'", true, it.isNull(3))
        }
        migratedDb.query("SELECT value, source FROM sensor_readings WHERE sessionId = 1").use {
            assertEquals(1, it.count); it.moveToFirst()
            assertEquals(80.0f, it.getFloat(0), 0.001f)
            assertEquals("ECU", it.getString(1))
        }
        migratedDb.close()
    }

    @Test
    fun migrate4To5_newTripsCarryTheirFaultCodesThroughTheDao_inAllThreeStates() {
        helper.createDatabase(TEST_DB, 4).close()
        helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            val withCodes = db.sessionDao().insert(de.adv990de.obd2.data.db.entity.SessionEntity(startTime = 1, dtcCodes = "P0301,P0420?"))
            val noneFound = db.sessionDao().insert(de.adv990de.obd2.data.db.entity.SessionEntity(startTime = 2, dtcCodes = ""))
            val notRecorded = db.sessionDao().insert(de.adv990de.obd2.data.db.entity.SessionEntity(startTime = 3))

            assertEquals("P0301,P0420?", db.sessionDao().getById(withCodes)!!.dtcCodes)
            assertEquals("the read found nothing: an empty text, not null", "", db.sessionDao().getById(noneFound)!!.dtcCodes)
            assertEquals("not recorded: null", null, db.sessionDao().getById(notRecorded)!!.dtcCodes)
        }
    }

    // ── 5 -> 6: the logbook ───────────────────────────────────────────────────

    @Test
    fun migrate5To6_createsTheLogbookTableWithTheExpectedColumns() {
        helper.createDatabase(TEST_DB, 5).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 6, true, MIGRATION_5_6)

        migratedDb.query("PRAGMA table_info(vehicle_log)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            val notNull = cursor.getColumnIndexOrThrow("notnull")
            val columns = generateSequence { if (cursor.moveToNext()) cursor.getString(name) to cursor.getInt(notNull) else null }.toMap()
            assertEquals(
                setOf("id", "type", "epochDay", "odometerKm", "amountMl", "fullTank", "costCents", "note", "brand"),
                columns.keys,
            )
            assertEquals("Art, Tag und Stand sind Pflicht", listOf(1, 1, 1), listOf("type", "epochDay", "odometerKm").map { columns.getValue(it) })
            assertEquals("Menge, voll, Kosten, Notiz und Fabrikat sind nur bei manchen Arten belegt", listOf(0, 0, 0, 0, 0), listOf("amountMl", "fullTank", "costCents", "note", "brand").map { columns.getValue(it) })
        }
        migratedDb.close()
    }

    @Test
    fun migrate5To6_keepsEverythingWrittenBeforeTheUpdate() {
        helper.createDatabase(TEST_DB, 5).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin, dtcCodes) VALUES (1, 1000, 2000, 'VIN123', 'P0301')")
            execSQL("INSERT INTO sensor_readings (id, sessionId, timestamp, pidId, value, source) VALUES (1, 1, 1500, '010D', 80.0, 'ECU')")
            execSQL("INSERT INTO app_log (id, timestamp, level, message) VALUES (1, 1600, 'INFO', 'hello')")
            execSQL("INSERT INTO dtc_history (code, firstSeen, lastSeen, lastWasPending) VALUES ('P0301', 1000, 1800, 0)")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 6, true, MIGRATION_5_6)

        migratedDb.query("SELECT vehicleVin, dtcCodes FROM sessions WHERE id = 1").use {
            assertEquals(1, it.count); it.moveToFirst(); assertEquals("VIN123", it.getString(0)); assertEquals("P0301", it.getString(1))
        }
        migratedDb.query("SELECT value FROM sensor_readings WHERE sessionId = 1").use { assertEquals(1, it.count) }
        migratedDb.query("SELECT message FROM app_log").use { it.moveToFirst(); assertEquals("hello", it.getString(0)) }
        migratedDb.query("SELECT code FROM dtc_history").use { it.moveToFirst(); assertEquals("P0301", it.getString(0)) }
        migratedDb.query("SELECT COUNT(*) FROM vehicle_log").use { it.moveToFirst(); assertEquals("das Logbuch beginnt leer", 0, it.getInt(0)) }
        migratedDb.close()
    }

    @Test
    fun migrate1To6_theWholeChainWorks() {
        helper.createDatabase(TEST_DB, 1).close()

        helper.runMigrationsAndValidate(TEST_DB, 6, true, *ALL_MIGRATIONS).close()
    }

    @Test
    fun migrate5To6_theLogbookIsUsableThroughTheDao() {
        helper.createDatabase(TEST_DB, 5).close()
        helper.runMigrationsAndValidate(TEST_DB, 6, true, MIGRATION_5_6).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            val id = db.vehicleLogDao().upsert(
                de.adv990de.obd2.data.db.entity.VehicleLogEntity(
                    type = "FUEL", epochDay = 20_000, odometerKm = 40_362, amountMl = 14_370,
                    fullTank = true, costCents = 2_743, note = null, brand = null,
                ),
            )

            assertEquals(14_370, db.vehicleLogDao().getById(id)!!.amountMl)
            assertEquals(listOf(id), db.vehicleLogDao().observeAll().first().map { it.id })
        }
    }

    // ── 6 -> 7: the tracks ────────────────────────────────────────────────────

    @Test
    fun migrate6To7_createsTheTrackTablesWithTheExpectedColumns() {
        helper.createDatabase(TEST_DB, 6).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7)

        fun columns(table: String): Map<String, Int> = migratedDb.query("PRAGMA table_info($table)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            val notNull = cursor.getColumnIndexOrThrow("notnull")
            generateSequence { if (cursor.moveToNext()) cursor.getString(name) to cursor.getInt(notNull) else null }.toMap()
        }
        val tracks = columns("tracks")
        assertEquals(
            setOf("id", "name", "source", "startMs", "endMs", "sessionId", "distanceM", "ascentM", "descentM", "pointCount", "createdMs"),
            tracks.keys,
        )
        assertEquals("Name, Herkunft, Strecke, Punktzahl und Anlage sind Pflicht", listOf(1, 1, 1, 1, 1), listOf("name", "source", "distanceM", "pointCount", "createdMs").map { tracks.getValue(it) })
        assertEquals("Zeiten, Fahrt und Hoehenmeter fehlen bei manchen Tracks", listOf(0, 0, 0, 0, 0), listOf("startMs", "endMs", "sessionId", "ascentM", "descentM").map { tracks.getValue(it) })
        val points = columns("track_points")
        assertEquals(setOf("trackId", "seq", "timeMs", "lat", "lon", "ele", "accuracyM", "speedKmh"), points.keys)
        assertEquals("Lage ist Pflicht, Zeit, Hoehe, Genauigkeit und Tempo nicht", listOf(1, 1, 1, 1, 0, 0, 0, 0), listOf("trackId", "seq", "lat", "lon", "timeMs", "ele", "accuracyM", "speedKmh").map { points.getValue(it) })
        migratedDb.close()
    }

    @Test
    fun migrate6To7_keepsEverythingWrittenBeforeTheUpdate() {
        helper.createDatabase(TEST_DB, 6).apply {
            execSQL("INSERT INTO sessions (id, startTime, endTime, vehicleVin, dtcCodes) VALUES (1, 1000, 2000, 'VIN123', 'P0301')")
            execSQL("INSERT INTO sensor_readings (id, sessionId, timestamp, pidId, value, source) VALUES (1, 1, 1500, '010D', 80.0, 'ECU')")
            execSQL("INSERT INTO app_log (id, timestamp, level, message) VALUES (1, 1600, 'INFO', 'hello')")
            execSQL("INSERT INTO dtc_history (code, firstSeen, lastSeen, lastWasPending) VALUES ('P0301', 1000, 1800, 0)")
            execSQL("INSERT INTO vehicle_log (id, type, epochDay, odometerKm) VALUES (1, 'FUEL', 20000, 41000)")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7)

        migratedDb.query("SELECT vehicleVin, dtcCodes FROM sessions WHERE id = 1").use {
            assertEquals(1, it.count); it.moveToFirst(); assertEquals("VIN123", it.getString(0)); assertEquals("P0301", it.getString(1))
        }
        migratedDb.query("SELECT value FROM sensor_readings WHERE sessionId = 1").use { assertEquals(1, it.count) }
        migratedDb.query("SELECT message FROM app_log").use { it.moveToFirst(); assertEquals("hello", it.getString(0)) }
        migratedDb.query("SELECT code FROM dtc_history").use { it.moveToFirst(); assertEquals("P0301", it.getString(0)) }
        migratedDb.query("SELECT odometerKm FROM vehicle_log").use { it.moveToFirst(); assertEquals(41_000, it.getInt(0)) }
        migratedDb.query("SELECT COUNT(*) FROM tracks").use { it.moveToFirst(); assertEquals("die Tracks beginnen leer", 0, it.getInt(0)) }
        migratedDb.query("SELECT COUNT(*) FROM track_points").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        migratedDb.close()
    }

    @Test
    fun migrate1To8_theWholeChainWorks() {
        helper.createDatabase(TEST_DB, 1).close()

        helper.runMigrationsAndValidate(TEST_DB, 8, true, *ALL_MIGRATIONS).close()
    }

    @Test
    fun migrate6To7_theTracksAreUsableThroughTheDao_andTheirPointsFollowThem() {
        helper.createDatabase(TEST_DB, 6).close()
        helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            val id = db.trackDao().insert(
                de.adv990de.obd2.data.db.entity.TrackEntity(
                    name = "Tour", source = "RECORDED", startMs = 1, endMs = null, sessionId = null,
                    distanceM = 0, ascentM = null, descentM = null, pointCount = 0, createdMs = 2,
                ),
            )
            db.trackDao().insertPoints(listOf(de.adv990de.obd2.data.db.entity.TrackPointEntity(id, 0, 5, 50.0, 8.0, null, null, null)))

            assertEquals("Tour", db.trackDao().getById(id)!!.name)
            assertEquals(1, db.trackDao().pointsAfter(id, -1, 10).size)
        }
    }

    // ── 7 -> 8: the waypoints of the tracks ───────────────────────────────────

    @Test
    fun migrate7To8_createsTheWaypointTableWithTheExpectedColumns() {
        helper.createDatabase(TEST_DB, 7).close()

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 8, true, MIGRATION_7_8)

        val columns = migratedDb.query("PRAGMA table_info(track_waypoints)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            val notNull = cursor.getColumnIndexOrThrow("notnull")
            generateSequence { if (cursor.moveToNext()) cursor.getString(name) to cursor.getInt(notNull) else null }.toMap()
        }
        assertEquals(setOf("trackId", "seq", "name", "lat", "lon", "ele"), columns.keys)
        assertEquals("Track, Nummer und Lage sind Pflicht, Name und Hoehe nicht", listOf(1, 1, 1, 1, 0, 0), listOf("trackId", "seq", "lat", "lon", "name", "ele").map { columns.getValue(it) })
        migratedDb.close()
    }

    @Test
    fun migrate7To8_keepsTheTracksAndTheirPoints() {
        helper.createDatabase(TEST_DB, 7).apply {
            execSQL("INSERT INTO tracks (id, name, source, distanceM, pointCount, createdMs) VALUES (1, 'Tour', 'IMPORTED', 1200, 2, 5000)")
            execSQL("INSERT INTO track_points (trackId, seq, lat, lon) VALUES (1, 0, 50.0, 8.0)")
            execSQL("INSERT INTO track_points (trackId, seq, lat, lon) VALUES (1, 1, 50.1, 8.1)")
            execSQL("INSERT INTO vehicle_log (id, type, epochDay, odometerKm) VALUES (1, 'FUEL', 20000, 41000)")
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(TEST_DB, 8, true, MIGRATION_7_8)

        migratedDb.query("SELECT name, pointCount FROM tracks WHERE id = 1").use { it.moveToFirst(); assertEquals("Tour", it.getString(0)); assertEquals(2, it.getInt(1)) }
        migratedDb.query("SELECT COUNT(*) FROM track_points WHERE trackId = 1").use { it.moveToFirst(); assertEquals(2, it.getInt(0)) }
        migratedDb.query("SELECT odometerKm FROM vehicle_log").use { it.moveToFirst(); assertEquals(41_000, it.getInt(0)) }
        migratedDb.query("SELECT COUNT(*) FROM track_waypoints").use { it.moveToFirst(); assertEquals("die Wegpunkte beginnen leer", 0, it.getInt(0)) }
        migratedDb.close()
    }

    @Test
    fun migrate7To8_theWaypointsAreUsableThroughTheDao_andFollowTheirTrack() {
        helper.createDatabase(TEST_DB, 7).close()
        helper.runMigrationsAndValidate(TEST_DB, 8, true, MIGRATION_7_8).close()

        val db = appDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TEST_DB).build()
        helper.closeWhenFinished(db)

        runBlocking {
            val id = db.trackDao().insert(
                de.adv990de.obd2.data.db.entity.TrackEntity(
                    name = "Tour", source = "IMPORTED", startMs = null, endMs = null, sessionId = null,
                    distanceM = 0, ascentM = null, descentM = null, pointCount = 0, createdMs = 2,
                ),
            )
            db.trackDao().insertWaypoints(
                listOf(
                    de.adv990de.obd2.data.db.entity.TrackWaypointEntity(id, 1, null, 50.2, 8.2, null),
                    de.adv990de.obd2.data.db.entity.TrackWaypointEntity(id, 0, "Huette", 50.1, 8.1, 1200f),
                ),
            )

            val read = db.trackDao().waypoints(id)
            assertEquals("in der Reihenfolge der Nummern", listOf(0, 1), read.map { it.seq })
            assertEquals("Huette", read[0].name)
            assertEquals(1200f, read[0].ele)

            db.trackDao().deleteByIds(listOf(id))
            assertEquals("mit dem Track gehen seine Wegpunkte", 0, db.trackDao().waypoints(id).size)
        }
    }
}
