package de.adv990de.obd2.logbook

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

/**
 * Der Lauf der Wartungserinnerung ([MaintenanceReminderRunner]) gegen die ECHTE [AppPreferences] (Temp-DataStore) und eine Attrappe der Benachrichtigung: Schalter, gesperrte Benachrichtigungen,
 * Marken, gescheiterte Meldungen, derselbe Kilometerstand wie die Oberflaeche und eine einspritzbare Uhr. Rein JVM, ohne WorkManager.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceReminderRunnerTest {

    @get:Rule val tempFolder = TemporaryFolder()

    private val chain = LogType.CHAIN_SMALL
    private val tire = LogType.TIRE_CHANGE
    private val day = LocalDate.of(2026, 12, 13)

    private fun makeDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = TestScope(UnconfinedTestDispatcher()), produceFile = { tempFolder.newFile("reminder.preferences_pb") })

    private fun makePreferences() = AppPreferences(makeDataStore(), mockk(relaxed = true))

    /** Eine Attrappe: merkt sich, was gepostet und abgeraeumt wurde; [canPost], [failing] (wirft) und [refusing] (meldet "nicht gepostet") steuern die Faelle. */
    private class FakeNotifier : MaintenanceNotifier {
        var canPost = true
        val failing = mutableSetOf<LogType>()
        val refusing = mutableSetOf<LogType>()
        val posted = mutableListOf<Pair<LogType, DueState?>>()
        val cleared = mutableListOf<LogType>()

        override fun canPost() = canPost

        override fun show(row: MaintenanceRow): Boolean {
            val type = row.item.type
            if (type in failing) throw IllegalStateException("post failed")
            if (type in refusing) return false
            posted += type to overallState(row)
            return true
        }

        override fun clear(type: LogType) {
            cleared += type
        }
    }

    private class Fixture(
        val prefs: AppPreferences,
        val notifier: FakeNotifier,
        var entries: List<LogEntry>,
        var gps: GpsOdometer? = null,
        var today: LocalDate,
    ) {
        var odometerCalls = 0
        val logged = mutableListOf<Pair<LogLevel, String>>()
        fun runner() = MaintenanceReminderRunner(
            preferences = prefs,
            loadEntries = { entries },
            loadOdometer = { odometerCalls++; gps },
            notifier = notifier,
            today = { today },
            log = { level, message -> logged += level to message },
        )
    }

    /** Kettenpflege bei 1000 km, Tanken bei 1950 km: mit einem Intervall von 1000 km noch 50 km, also "bald". */
    private fun soonEntries() = listOf(logEntry(chain, date = LocalDate.of(2026, 11, 1), km = 1_000), logEntry(LogType.FUEL, date = day, km = 1_950))

    private suspend fun fixture(
        enabled: Boolean = true,
        entries: List<LogEntry> = soonEntries(),
        km: Map<LogType, Int> = mapOf(chain to 1_000),
        months: Map<LogType, Int> = emptyMap(),
    ): Fixture {
        val prefs = makePreferences()
        prefs.setMaintenanceRemindersEnabled(enabled)
        km.forEach { (t, v) -> prefs.setMaintenanceInterval(t, v) }
        months.forEach { (t, v) -> prefs.setMaintenanceTimeInterval(t, v) }
        return Fixture(prefs, FakeNotifier(), entries, today = day)
    }

    @Test
    fun `with the switch off nothing is posted and no marks are written`() = runTest {
        val f = fixture(enabled = false)
        val result = f.runner().run()
        assertEquals(ReminderSkip.SWITCH_OFF, result.skipped)
        assertTrue(f.notifier.posted.isEmpty())
        assertTrue(f.prefs.maintenanceReminderMarks.first().isEmpty())
        assertEquals(0, f.odometerCalls)
    }

    @Test
    fun `one due kind posts exactly one notification and sets its mark`() = runTest {
        val f = fixture()
        val result = f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)
        assertEquals(listOf(chain), result.sent)
        assertEquals(mapOf(chain to DueState.Soon), f.prefs.maintenanceReminderMarks.first())
    }

    @Test
    fun `a second run with the same state posts nothing`() = runTest {
        val f = fixture()
        f.runner().run()
        f.notifier.posted.clear()
        val result = f.runner().run()
        assertTrue(f.notifier.posted.isEmpty())
        assertTrue(result.sent.isEmpty())
    }

    @Test
    fun `from soon to overdue is one new notification`() = runTest {
        val f = fixture()
        f.runner().run()
        f.notifier.posted.clear()
        f.entries = listOf(logEntry(chain, date = LocalDate.of(2026, 11, 1), km = 1_000), logEntry(LogType.FUEL, date = day, km = 2_050))
        f.runner().run()
        assertEquals(listOf(chain to DueState.Overdue), f.notifier.posted)
        assertEquals(mapOf(chain to DueState.Overdue), f.prefs.maintenanceReminderMarks.first())
    }

    @Test
    fun `blocked notifications change nothing and the next run after allowing posts`() = runTest {
        val f = fixture()
        f.notifier.canPost = false
        val blocked = f.runner().run()
        assertEquals(ReminderSkip.NOTIFICATIONS_BLOCKED, blocked.skipped)
        assertTrue(f.notifier.posted.isEmpty())
        assertTrue("no marks may be written while blocked", f.prefs.maintenanceReminderMarks.first().isEmpty())

        f.notifier.canPost = true
        f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)
    }

    @Test
    fun `a kind whose post throws keeps its old mark while the others advance`() = runTest {
        val entries = soonEntries() + logEntry(tire, date = LocalDate.of(2026, 11, 1), km = 1_000)
        val f = fixture(entries = entries, km = mapOf(chain to 1_000, tire to 1_000))
        f.notifier.failing += chain
        val result = f.runner().run()
        assertEquals(listOf(tire), result.sent)
        assertEquals(setOf(chain), result.failed)
        assertEquals(mapOf(tire to DueState.Soon), f.prefs.maintenanceReminderMarks.first())

        f.notifier.failing.clear()
        f.notifier.posted.clear()
        f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)
    }

    @Test
    fun `a post that reports not posted keeps the old mark`() = runTest {
        val f = fixture()
        f.prefs.setMaintenanceReminderMarks(emptyMap())
        f.notifier.refusing += chain
        val result = f.runner().run()
        assertEquals(setOf(chain), result.failed)
        assertTrue(f.prefs.maintenanceReminderMarks.first().isEmpty())
    }

    @Test
    fun `a failed higher stage keeps the lower mark`() = runTest {
        val f = fixture()
        f.runner().run()
        f.entries = listOf(logEntry(chain, date = LocalDate.of(2026, 11, 1), km = 1_000), logEntry(LogType.FUEL, date = day, km = 2_050))
        f.notifier.failing += chain
        f.runner().run()
        assertEquals(mapOf(chain to DueState.Soon), f.prefs.maintenanceReminderMarks.first())
    }

    @Test
    fun `when the stage drops the mark is reset, the old notification is cleared and a later due reminds again`() = runTest {
        val f = fixture()
        f.runner().run()
        // ein neuer Kettenpflege-Eintrag bringt die Art wieder auf in Ordnung
        f.entries = soonEntries() + logEntry(chain, date = day, km = 1_950)
        f.notifier.posted.clear()
        f.runner().run()
        assertTrue(f.prefs.maintenanceReminderMarks.first().isEmpty())
        assertEquals(listOf(chain), f.notifier.cleared)
        assertTrue(f.notifier.posted.isEmpty())

        // und wieder faellig: erneut gemeldet
        f.entries = f.entries + logEntry(LogType.FUEL, date = day, km = 2_880)
        f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)
    }

    @Test
    fun `nothing is cleared when there was no mark`() = runTest {
        val f = fixture(km = emptyMap())
        f.runner().run()
        assertTrue(f.notifier.cleared.isEmpty())
    }

    @Test
    fun `the run uses the same estimated kilometres as the screen`() = runTest {
        // Logbuch 1950 km + 60 km per GPS = 2010 km: die Kettenpflege (1000 + 1000) ist ueberfaellig. Ohne den GPS-Anteil waere sie nur "bald".
        val f = fixture()
        f.gps = GpsOdometer(anchorKm = 1_950, gpsKm = 60f)
        f.runner().run()
        assertEquals(listOf(chain to DueState.Overdue), f.notifier.posted)
    }

    @Test
    fun `a counter of another anchor does not count, as on the screen`() = runTest {
        val f = fixture()
        f.gps = GpsOdometer(anchorKm = 1_000, gpsKm = 500f)
        f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)
    }

    @Test
    fun `the odometer is only asked for when the log has entries`() = runTest {
        val f = fixture(entries = emptyList())
        f.runner().run()
        assertEquals(0, f.odometerCalls)
        assertTrue(f.notifier.posted.isEmpty())
    }

    @Test
    fun `the time interval uses the injected day`() = runTest {
        // Kettenpflege am 2026-11-01, Intervall 2 Monate: faellig am 2027-01-01. Am 2026-12-30 sind es 2 Tage: bald.
        val f = fixture(km = emptyMap(), months = mapOf(chain to 2))
        f.today = LocalDate.of(2026, 12, 30)
        f.runner().run()
        assertEquals(listOf(chain to DueState.Soon), f.notifier.posted)

        f.notifier.posted.clear()
        f.today = LocalDate.of(2027, 1, 2)
        f.runner().run()
        assertEquals(listOf(chain to DueState.Overdue), f.notifier.posted)
    }

    @Test
    fun `a sent reminder is written to the app log`() = runTest {
        val f = fixture()
        f.runner().run()
        assertTrue(f.logged.any { it.first == LogLevel.INFO && "CHAIN_SMALL" in it.second })
    }

    @Test
    fun `a cancellation is not swallowed`() = runTest {
        val f = fixture()
        val runner = MaintenanceReminderRunner(
            preferences = f.prefs,
            loadEntries = { throw CancellationException("stop") },
            loadOdometer = { null },
            notifier = f.notifier,
            today = { day },
            log = { _, _ -> },
        )
        try {
            runner.run()
            fail("the cancellation must reach the caller")
        } catch (_: CancellationException) {
            // erwartet
        }
        assertTrue(f.notifier.posted.isEmpty())
        assertTrue(f.notifier.cleared.isEmpty())
    }
}
