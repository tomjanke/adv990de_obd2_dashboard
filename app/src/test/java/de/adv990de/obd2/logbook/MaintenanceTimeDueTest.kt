package de.adv990de.obd2.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * Faelligkeit der Wartung nach Zeit (Entwurf `2026-12-13-maintenance-by-time-design.md`): Datum des letzten Eintrags plus Monate, Rest in Tagen, dazu die Eingabe des Intervalls und die
 * Gesamtstufe einer Zeile. Alle Zahlen sind von Hand gerechnet.
 */
class MaintenanceTimeDueTest {

    private fun item(lastDate: LocalDate? = LocalDate.of(2026, 1, 1), type: LogType = LogType.CHAIN_SMALL) = MaintenanceItem(
        type = type,
        last = lastDate?.let { logEntry(type, date = it) },
        kmSince = null,
        averageSpacingKm = null,
        currentKm = null,
        count = if (lastDate == null) 0 else 1,
        lastDate = lastDate,
    )

    private fun planned(result: TimeDue) = result as TimeDue.Planned

    // --- Rechnung ---

    @Test
    fun `the end of a month is shortened to the last day of the due month`() {
        val due = planned(timeDue(item(LocalDate.of(2026, 1, 31)), 1, LocalDate.of(2026, 2, 27)))

        assertEquals(LocalDate.of(2026, 2, 28), due.dueDate)
        assertEquals(1, due.remainingDays)
    }

    @Test
    fun `a leap year keeps the 29th of february`() {
        assertEquals(LocalDate.of(2024, 2, 29), planned(timeDue(item(LocalDate.of(2024, 1, 31)), 1, LocalDate.of(2024, 2, 1))).dueDate)
        assertEquals(LocalDate.of(2025, 2, 28), planned(timeDue(item(LocalDate.of(2024, 2, 29)), 12, LocalDate.of(2024, 3, 1))).dueDate)
    }

    @Test
    fun `on the due date the rest is zero and it is overdue`() {
        val due = planned(timeDue(item(LocalDate.of(2026, 1, 1)), 6, LocalDate.of(2026, 7, 1)))

        assertEquals(0, due.remainingDays)
        assertEquals(DueState.Overdue, due.state)
    }

    @Test
    fun `after the due date the rest is negative and it is overdue`() {
        val due = planned(timeDue(item(LocalDate.of(2026, 1, 1)), 6, LocalDate.of(2026, 7, 11)))

        assertEquals(-10, due.remainingDays)
        assertEquals(DueState.Overdue, due.state)
    }

    @Test
    fun `soon is the last tenth of the interval in days, with 36 days for twelve months`() {
        // 2026-01-01 + 12 Monate = 2027-01-01 = 365 Tage, Zehntel = 36
        val last = LocalDate.of(2026, 1, 1)
        val soon = planned(timeDue(item(last), 12, LocalDate.of(2027, 1, 1).minusDays(36)))
        val ok = planned(timeDue(item(last), 12, LocalDate.of(2027, 1, 1).minusDays(37)))

        assertEquals(36, soon.remainingDays)
        assertEquals(DueState.Soon, soon.state)
        assertEquals(37, ok.remainingDays)
        assertEquals(DueState.Ok, ok.state)
    }

    @Test
    fun `soon lasts at least seven days even for a one month interval`() {
        // 2026-03-01 + 1 Monat = 2026-04-01 = 31 Tage, Zehntel = 3, Untergrenze 7
        val last = LocalDate.of(2026, 3, 1)
        val soon = planned(timeDue(item(last), 1, LocalDate.of(2026, 4, 1).minusDays(7)))
        val ok = planned(timeDue(item(last), 1, LocalDate.of(2026, 4, 1).minusDays(8)))

        assertEquals(DueState.Soon, soon.state)
        assertEquals(DueState.Ok, ok.state)
    }

    // --- Zustaende ohne Zahl ---

    @Test
    fun `without an interval nothing is planned`() {
        assertEquals(TimeDue.NotSet, timeDue(item(), null, LocalDate.of(2026, 2, 1)))
        assertEquals(TimeDue.NotSet, timeDue(item(), 0, LocalDate.of(2026, 2, 1)))
    }

    @Test
    fun `an interval without an entry has no baseline`() {
        assertEquals(TimeDue.NoBaseline, timeDue(item(lastDate = null), 6, LocalDate.of(2026, 2, 1)))
    }

    @Test
    fun `a clock before the last entry gives a rest larger than the interval and no crash`() {
        val due = planned(timeDue(item(LocalDate.of(2026, 6, 1)), 6, LocalDate.of(2026, 1, 1)))

        // 2026-01-01 bis 2026-12-01 = 334 Tage, mehr als die 183 Tage des Intervalls
        assertEquals(334, due.remainingDays)
        assertEquals(DueState.Ok, due.state)
    }

    // --- Eingabe ---

    @Test
    fun `an empty input clears the months interval`() {
        assertEquals(MaintenanceIntervalInput.Cleared, parseMaintenanceMonths(""))
        assertEquals(MaintenanceIntervalInput.Cleared, parseMaintenanceMonths("   "))
    }

    @Test
    fun `the months input accepts 1 to 120 and rejects everything else`() {
        assertEquals(MaintenanceIntervalInput.Valid(1), parseMaintenanceMonths("1"))
        assertEquals(MaintenanceIntervalInput.Valid(120), parseMaintenanceMonths("120"))
        assertEquals(MaintenanceIntervalInput.Valid(24), parseMaintenanceMonths(" 24 "))
        listOf("0", "121", "abc", "1000", "-3", "٣", "1,5", "12 m").forEach {
            assertEquals("'$it'", MaintenanceIntervalInput.Invalid, parseMaintenanceMonths(it))
        }
    }

    @Test
    fun `the limits are one and 120 months`() {
        assertEquals(1, MaintenanceIntervalLimits.MIN_MONTHS)
        assertEquals(120, MaintenanceIntervalLimits.MAX_MONTHS)
    }

    // --- Gesamtstufe ---

    private fun row(due: MaintenanceDue, timeDue: TimeDue) = MaintenanceRow(item(), intervalKm = null, due = due, kmSince = null, timeDue = timeDue)

    private fun plannedKm(state: DueState) = MaintenanceDue.Planned(100, state)

    private fun plannedTime(state: DueState) = TimeDue.Planned(LocalDate.of(2026, 1, 1), 10, state)

    @Test
    fun `the overall state is the worse of the two`() {
        assertEquals(DueState.Overdue, overallState(row(plannedKm(DueState.Ok), plannedTime(DueState.Overdue))))
        assertEquals(DueState.Overdue, overallState(row(plannedKm(DueState.Overdue), plannedTime(DueState.Ok))))
        assertEquals(DueState.Soon, overallState(row(plannedKm(DueState.Soon), plannedTime(DueState.Ok))))
        assertEquals(DueState.Ok, overallState(row(plannedKm(DueState.Ok), plannedTime(DueState.Ok))))
    }

    @Test
    fun `a rule that is not planned does not count for the overall state`() {
        assertEquals(DueState.Soon, overallState(row(MaintenanceDue.NotSet, plannedTime(DueState.Soon))))
        assertEquals(DueState.Overdue, overallState(row(plannedKm(DueState.Overdue), TimeDue.NoBaseline)))
        assertNull(overallState(row(MaintenanceDue.NotSet, TimeDue.NotSet)))
        assertNull(overallState(row(MaintenanceDue.NoBaseline, TimeDue.NoBaseline)))
    }

    // --- Zeilen ---

    @Test
    fun `the rows carry the months interval and the time due, only with a date for today`() {
        val items = maintenanceStatus(listOf(logEntry(LogType.CHAIN_SMALL, km = 1_000, date = LocalDate.of(2026, 1, 1))))
        val months = mapOf(LogType.CHAIN_SMALL to 6)

        val withToday = maintenanceRows(items, emptyMap(), estimatedKm = null, monthsIntervals = months, today = LocalDate.of(2026, 7, 2)).first { it.item.type == LogType.CHAIN_SMALL }
        val withoutToday = maintenanceRows(items, emptyMap(), estimatedKm = null, monthsIntervals = months).first { it.item.type == LogType.CHAIN_SMALL }

        assertEquals(6, withToday.intervalMonths)
        assertEquals(TimeDue.Planned(LocalDate.of(2026, 7, 1), -1, DueState.Overdue), withToday.timeDue)
        assertEquals(6, withoutToday.intervalMonths)
        assertEquals(TimeDue.NotSet, withoutToday.timeDue)
    }

    @Test
    fun `the rows without a months interval have none and the kilometre rule is untouched`() {
        val items = maintenanceStatus(listOf(logEntry(LogType.CHAIN_SMALL, km = 1_000)))
        val row = maintenanceRows(items, mapOf(LogType.CHAIN_SMALL to 500), estimatedKm = null, today = TEST_TODAY).first { it.item.type == LogType.CHAIN_SMALL }

        assertNull(row.intervalMonths)
        assertEquals(TimeDue.NotSet, row.timeDue)
        assertEquals(MaintenanceDue.Planned(500, DueState.Ok), row.due)
    }
}
