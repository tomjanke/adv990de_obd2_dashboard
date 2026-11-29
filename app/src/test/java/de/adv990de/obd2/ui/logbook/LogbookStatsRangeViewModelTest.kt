package de.adv990de.obd2.ui.logbook

import androidx.lifecycle.SavedStateHandle
import de.adv990de.obd2.data.LogbookOdometer
import de.adv990de.obd2.data.LogbookStatsRange
import de.adv990de.obd2.data.VehicleLogRepository
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.logbook.EntryConsumption
import de.adv990de.obd2.logbook.GpsOdometer
import de.adv990de.obd2.logbook.LogEntry
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.logbook.StatsRange
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Der Zeitraum der Auswertung ueber die ViewModels (Auftrag des Nutzers 2026-11-30): ein gemeinsamer Zustand fuer das Logbuch und die Detailseiten; die Karten und die Detailseite folgen ihm, die
 * Liste, die Wartung und der Verbrauch je Zeile nicht. „Heute“ ist der 30.11.2026.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LogbookStatsRangeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    private val today = LocalDate.of(2026, 11, 30)

    private fun fill(id: Long, km: Int, liters: Int, date: String) = LogEntry(
        id = id, type = LogType.FUEL, date = LocalDate.parse(date), odometerKm = km, amountMl = liters * 1000, fullTank = true, costCents = null, note = null, brand = null,
    )

    private fun oil(id: Long, km: Int, ml: Int, date: String) = LogEntry(
        id = id, type = LogType.OIL, date = LocalDate.parse(date), odometerKm = km, amountMl = ml, fullTank = null, costCents = null, note = null, brand = null,
    )

    // 6,0 (Maerz 2025), 8,0 (Februar 2026), 7,0 (September 2026) l/100 km.
    private val entries = listOf(
        fill(1, 1_000, 10, "2024-01-10"),
        fill(2, 1_200, 12, "2025-03-01"),
        fill(3, 1_500, 24, "2026-02-01"),
        fill(4, 1_800, 21, "2026-09-01"),
        oil(5, 10_000, 100, "2025-01-01"),
        oil(6, 10_500, 50, "2026-10-01"),
    )

    private class Pair2(val logbook: LogbookViewModel, val stats: (String) -> LogbookStatsViewModel, val range: LogbookStatsRange, val flow: MutableStateFlow<List<LogEntry>>)

    private fun build(initial: List<LogEntry> = entries): Pair2 {
        val flow = MutableStateFlow(initial)
        val repo = mockk<VehicleLogRepository> { every { this@mockk.entries } returns flow }
        val prefs = fakeAppPreferences()
        every { prefs.maintenanceIntervals } returns MutableStateFlow(emptyMap())
        val odometer = mockk<LogbookOdometer> { every { counter } returns MutableStateFlow<GpsOdometer?>(null) }
        val range = LogbookStatsRange()
        val logbook = LogbookViewModel(repo, prefs, odometer, CoroutineScope(dispatcher + Job()), range).also { it.today = { today } }
        val stats = { type: String -> LogbookStatsViewModel(SavedStateHandle(mapOf(LOG_STATS_TYPE_ARG to type)), repo, range).also { it.today = { today } } }
        return Pair2(logbook, stats, range, flow)
    }

    private fun TestScope.collect(vm: LogbookViewModel) {
        backgroundScope.launch { vm.insights.collect {} }
        backgroundScope.launch { vm.entries.collect {} }
        backgroundScope.launch { vm.maintenance.collect {} }
    }

    private fun TestScope.collect(vm: LogbookStatsViewModel) {
        backgroundScope.launch { vm.state.collect {} }
    }

    @Test
    fun `without a choice the cards show all values`() = runTest {
        val b = build()
        collect(b.logbook); runCurrent()
        assertEquals(StatsRange.ALL, b.logbook.range.value)
        assertEquals(3, b.logbook.insights.value.fuel.intervals.size)
        assertEquals(1, b.logbook.insights.value.oil.intervals.size)
    }

    @Test
    fun `choosing six months narrows the cards and the average and a second tap shows all values again`() = runTest {
        val b = build()
        collect(b.logbook); runCurrent()
        b.logbook.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        assertEquals(StatsRange.MONTHS_6, b.logbook.range.value)
        assertEquals(1, b.logbook.insights.value.fuel.intervals.size)
        assertEquals(7.0, b.logbook.insights.value.fuel.summary!!.averageLitersPer100Km, 1e-9)
        b.logbook.onRangeTap(StatsRange.YEAR_1); runCurrent()
        assertEquals(2, b.logbook.insights.value.fuel.intervals.size)
        assertEquals(7.5, b.logbook.insights.value.fuel.summary!!.averageLitersPer100Km, 1e-9)
        b.logbook.onRangeTap(StatsRange.YEAR_1); runCurrent()
        assertEquals(StatsRange.ALL, b.logbook.range.value)
        assertEquals(3, b.logbook.insights.value.fuel.intervals.size)
    }

    @Test
    fun `the list the maintenance and the consumption of each row do not follow the range`() = runTest {
        val b = build()
        collect(b.logbook); runCurrent()
        val before = b.logbook.insights.value.consumption
        val listBefore = b.logbook.entries.value
        b.logbook.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        assertEquals(before, b.logbook.insights.value.consumption)
        assertEquals(3, b.logbook.insights.value.consumption.values.count { it is EntryConsumption.Fuel })
        assertEquals(listBefore, b.logbook.entries.value)
        assertEquals(entries.size, b.logbook.entries.value.size)
    }

    @Test
    fun `an empty range gives reports without intervals`() = runTest {
        val b = build(listOf(fill(1, 1_000, 10, "2024-01-10"), fill(2, 1_200, 12, "2024-03-01")))
        collect(b.logbook); runCurrent()
        b.logbook.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        assertTrue(b.logbook.insights.value.fuel.intervals.isEmpty())
        assertNull(b.logbook.insights.value.fuel.summary)
    }

    @Test
    fun `the detail page and the logbook share the same choice`() = runTest {
        val b = build()
        val stats = b.stats("FUEL")
        collect(b.logbook); collect(stats); runCurrent()
        assertEquals(3, (stats.state.value as LogbookStatsState.Fuel).report.intervals.size)
        b.logbook.onRangeTap(StatsRange.YEAR_1); runCurrent()
        assertEquals(StatsRange.YEAR_1, stats.range.value)
        assertEquals(2, (stats.state.value as LogbookStatsState.Fuel).report.intervals.size)
        stats.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        assertEquals(StatsRange.MONTHS_6, b.logbook.range.value)
        assertEquals(1, b.logbook.insights.value.fuel.intervals.size)
        assertEquals(1, (stats.state.value as LogbookStatsState.Fuel).report.intervals.size)
    }

    @Test
    fun `the detail page of oil follows the range too`() = runTest {
        // Oel bei 9000 (2024), 10000 (Januar 2025), 10500 (Oktober 2026): zwei Intervalle, das erste schliesst im Januar 2025.
        val b = build(entries + oil(8, 9_000, 80, "2024-06-01"))
        val stats = b.stats("OIL")
        collect(stats); runCurrent()
        assertEquals(2, (stats.state.value as LogbookStatsState.Fluid).report.intervals.size)
        stats.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        assertEquals(1, (stats.state.value as LogbookStatsState.Fluid).report.intervals.size)
        stats.onRangeTap(StatsRange.YEAR_1); runCurrent()
        assertEquals(1, (stats.state.value as LogbookStatsState.Fluid).report.intervals.size)
        stats.onRangeTap(StatsRange.YEARS_2); runCurrent()
        assertEquals(2, (stats.state.value as LogbookStatsState.Fluid).report.intervals.size)
    }

    @Test
    fun `a change in the logbook is evaluated inside the chosen range`() = runTest {
        val b = build()
        collect(b.logbook); runCurrent()
        b.logbook.onRangeTap(StatsRange.MONTHS_6); runCurrent()
        b.flow.value = entries + fill(7, 2_100, 24, "2026-11-10")
        runCurrent()
        assertEquals(2, b.logbook.insights.value.fuel.intervals.size)
    }
}
