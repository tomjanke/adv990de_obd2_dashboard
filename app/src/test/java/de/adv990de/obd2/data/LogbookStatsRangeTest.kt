package de.adv990de.obd2.data

import de.adv990de.obd2.logbook.StatsRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Der gewaehlte Zeitraum der Auswertung: nur im Speicher, bis die App endet (Entscheidung des Nutzers 2026-11-30); gilt fuer das Logbuch und die Detailseiten gemeinsam. */
class LogbookStatsRangeTest {

    @Test
    fun `it starts with all values`() {
        assertEquals(StatsRange.ALL, LogbookStatsRange().range.value)
    }

    @Test
    fun `a tap chooses a range, the same tap again goes back to all values`() {
        val state = LogbookStatsRange()
        state.tap(StatsRange.YEAR_1)
        assertEquals(StatsRange.YEAR_1, state.range.value)
        state.tap(StatsRange.YEARS_2)
        assertEquals(StatsRange.YEARS_2, state.range.value)
        state.tap(StatsRange.YEARS_2)
        assertEquals(StatsRange.ALL, state.range.value)
    }

    @Test
    fun `two readers of the same instance see the same choice`() {
        val state = LogbookStatsRange()
        val a = state.range
        state.tap(StatsRange.MONTHS_6)
        assertSame(a, state.range)
        assertEquals(StatsRange.MONTHS_6, a.value)
    }

    @Test
    fun `a new instance, as after a restart, starts with all values again`() {
        LogbookStatsRange().tap(StatsRange.MONTHS_6)
        assertEquals(StatsRange.ALL, LogbookStatsRange().range.value)
    }
}
