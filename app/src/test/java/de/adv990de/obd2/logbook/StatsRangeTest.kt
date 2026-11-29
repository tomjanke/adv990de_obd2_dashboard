package de.adv990de.obd2.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Der Zeitraum der Auswertung (6 Monate, 1 Jahr, 2 Jahre; nichts gewaehlt = alle Werte): ab wann ein Intervall zaehlt und was ein Tipp auf einen Chip tut. */
class StatsRangeTest {

    private val today = LocalDate.of(2026, 11, 30)

    @Test
    fun `all values have no cutoff`() {
        assertNull(StatsRange.ALL.since(today))
    }

    @Test
    fun `the cutoff is six months, one year and two years before today`() {
        assertEquals(LocalDate.of(2026, 5, 30), StatsRange.MONTHS_6.since(today))
        assertEquals(LocalDate.of(2025, 11, 30), StatsRange.YEAR_1.since(today))
        assertEquals(LocalDate.of(2024, 11, 30), StatsRange.YEARS_2.since(today))
    }

    @Test
    fun `the cutoff stays valid at the end of a month and in a leap year`() {
        assertEquals(LocalDate.of(2026, 2, 28), StatsRange.MONTHS_6.since(LocalDate.of(2026, 8, 31)))
        assertEquals(LocalDate.of(2027, 2, 28), StatsRange.YEAR_1.since(LocalDate.of(2028, 2, 29)))
        assertEquals(LocalDate.of(2026, 2, 28), StatsRange.YEARS_2.since(LocalDate.of(2028, 2, 29)))
    }

    @Test
    fun `a tap on the chosen range goes back to all values and a tap on another one chooses it`() {
        assertEquals(StatsRange.MONTHS_6, toggleStatsRange(StatsRange.ALL, StatsRange.MONTHS_6))
        assertEquals(StatsRange.ALL, toggleStatsRange(StatsRange.MONTHS_6, StatsRange.MONTHS_6))
        assertEquals(StatsRange.YEAR_1, toggleStatsRange(StatsRange.MONTHS_6, StatsRange.YEAR_1))
        assertEquals(StatsRange.ALL, toggleStatsRange(StatsRange.YEARS_2, StatsRange.YEARS_2))
        assertEquals(StatsRange.ALL, toggleStatsRange(StatsRange.YEAR_1, StatsRange.ALL))
    }

    @Test
    fun `the chips offer three ranges and no all chip`() {
        assertEquals(listOf(StatsRange.MONTHS_6, StatsRange.YEAR_1, StatsRange.YEARS_2), StatsRange.CHOICES)
    }
}
