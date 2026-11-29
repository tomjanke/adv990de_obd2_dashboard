package de.adv990de.obd2.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Die Berichte im Zeitraum (Entscheidung des Nutzers 2026-11-30): ein Intervall zaehlt nach dem **Datum des Eintrags, der es schliesst**; der Bezugseintrag davor darf aelter sein. Ohne Zeitraum
 * ist alles wie vorher. Alle Zahlen von Hand gerechnet; „heute“ ist der 30.11.2026.
 */
class StatsRangeReportsTest {

    private val today = LocalDate.of(2026, 11, 30)

    private fun fill(km: Int, liters: Int, date: String, cost: Int? = null, full: Boolean? = true) =
        logEntry(LogType.FUEL, date = LocalDate.parse(date), km = km, amountMl = liters * 1000, fullTank = full, costCents = cost, id = km.toLong())

    private fun fluid(type: LogType, km: Int, ml: Int, date: String) = logEntry(type, date = LocalDate.parse(date), km = km, amountMl = ml, id = km.toLong())

    // A (Bezug) → B 6,0 → C 8,0 → D 7,0 l/100 km; B im Maerz 2025, C im Februar 2026, D im September 2026.
    private val fuel = listOf(
        fill(1_000, 10, "2024-01-10", cost = 1_000),
        fill(1_200, 12, "2025-03-01", cost = 1_800),
        fill(1_500, 24, "2026-02-01", cost = 4_800),
        fill(1_800, 21, "2026-09-01", cost = 4_200),
    )

    @Test
    fun `without a range the report is the whole logbook`() {
        assertEquals(fuelReport(fuel), fuelReport(fuel, since = null))
        assertEquals(3, fuelReport(fuel).intervals.size)
    }

    @Test
    fun `six months keeps only the interval that closed after the cutoff and still measures it from the older fill-up`() {
        val report = fuelReport(fuel, since = StatsRange.MONTHS_6.since(today))
        assertEquals(1, report.intervals.size)
        with(report.intervals.single()) {
            assertEquals(1_500, startKm) // der Bezug liegt vor dem Zeitraum und zaehlt trotzdem
            assertEquals(1_800, endKm)
            assertEquals(7.0, litersPer100Km, 1e-9)
        }
        assertEquals(7.0, report.summary!!.averageLitersPer100Km, 1e-9)
    }

    @Test
    fun `one year and two years include the intervals that closed in them and the average is sum over sum`() {
        val oneYear = fuelReport(fuel, since = StatsRange.YEAR_1.since(today)).summary!!
        assertEquals(2, oneYear.intervalCount)
        assertEquals((24.0 + 21.0) / 600 * 100, oneYear.averageLitersPer100Km, 1e-9) // 7,5
        val twoYears = fuelReport(fuel, since = StatsRange.YEARS_2.since(today)).summary!!
        assertEquals(3, twoYears.intervalCount)
        assertEquals((12.0 + 24.0 + 21.0) / 800 * 100, twoYears.averageLitersPer100Km, 1e-9) // 7,125
    }

    @Test
    fun `an interval that closed exactly on the cutoff day counts, one the day before does not`() {
        val onDay = fuelReport(fuel, since = LocalDate.of(2026, 2, 1))
        assertEquals(listOf(1_500, 1_800), onDay.intervals.map { it.endKm })
        val dayAfter = fuelReport(fuel, since = LocalDate.of(2026, 2, 2))
        assertEquals(listOf(1_800), dayAfter.intervals.map { it.endKm })
    }

    @Test
    fun `the totals of the summary count only the fill-ups in the range`() {
        val summary = fuelReport(fuel, since = StatsRange.YEAR_1.since(today)).summary!!
        assertEquals(45_000L, summary.totalMl) // C + D, nicht A und B
        assertEquals(45_000L, summary.intervalMl)
        // Preis je Liter ueber die Tankungen im Zeitraum: (4800 + 4200) cent fuer 45 l = 200 cent/l.
        assertEquals(200.0, summary.averagePriceCentsPerLiter!!, 1e-9)
        assertEquals(600, summary.intervalKm)
    }

    @Test
    fun `a range without a closing fill-up has no summary and no intervals`() {
        val report = fuelReport(fuel, since = LocalDate.of(2026, 12, 1))
        assertTrue(report.intervals.isEmpty())
        assertNull(report.summary)
    }

    @Test
    fun `intervals skipped for equal mileage are counted only inside the range`() {
        val entries = listOf(fill(1_000, 10, "2024-01-01"), fill(1_000, 10, "2024-06-01"), fill(1_200, 12, "2024-07-01"), fill(1_200, 12, "2026-09-01"), fill(1_400, 14, "2026-10-01"))
        assertEquals(2, fuelReport(entries).skipped)
        assertEquals(1, fuelReport(entries, since = LocalDate.of(2026, 5, 30)).skipped)
    }

    @Test
    fun `partial fill-ups before the cutoff still add their litres to an interval that closed inside the range`() {
        val entries = listOf(
            fill(1_000, 10, "2026-01-01"),
            fill(1_100, 5, "2026-02-01", full = false),
            fill(1_200, 10, "2026-09-01"),
        )
        val report = fuelReport(entries, since = LocalDate.of(2026, 6, 1))
        assertEquals(15_000L, report.intervals.single().amountMl)
    }

    // ── Oel und Kuehlfluessigkeit ──

    private val oil = listOf(
        fluid(LogType.OIL, 10_000, 100, "2024-02-01"),
        fluid(LogType.OIL, 10_500, 50, "2025-06-01"),
        fluid(LogType.OIL, 11_500, 150, "2026-10-01"),
    )

    @Test
    fun `oil without a range is unchanged and with a range only the closing date counts`() {
        assertEquals(2, fluidReport(oil, LogType.OIL).intervals.size)
        assertEquals(fluidReport(oil, LogType.OIL), fluidReport(oil, LogType.OIL, since = null))
        val sixMonths = fluidReport(oil, LogType.OIL, since = StatsRange.MONTHS_6.since(today))
        assertEquals(1, sixMonths.intervals.size)
        assertEquals(10_500, sixMonths.intervals.single().startKm)
        assertEquals(150 * 1000.0 / 1_000, sixMonths.summary!!.averageMlPer1000Km, 1e-9)
        val twoYears = fluidReport(oil, LogType.OIL, since = StatsRange.YEARS_2.since(today)).summary!!
        assertEquals(2, twoYears.intervalCount)
        assertEquals(200 * 1000.0 / 1_500, twoYears.averageMlPer1000Km, 1e-9)
    }

    @Test
    fun `the coolant range is independent of the oil`() {
        val entries = oil + listOf(fluid(LogType.COOLANT, 2_000, 200, "2025-01-01"), fluid(LogType.COOLANT, 9_000, 60, "2026-11-01"))
        assertEquals(1, fluidReport(entries, LogType.COOLANT, since = StatsRange.MONTHS_6.since(today)).intervals.size)
        assertEquals(0, fluidReport(entries, LogType.COOLANT, since = LocalDate.of(2026, 11, 2)).intervals.size)
    }

    @Test
    fun `a fluid interval that closed exactly on the cutoff day counts, one the day before does not`() {
        val onDay = fluidReport(oil, LogType.OIL, since = LocalDate.of(2026, 10, 1))
        assertEquals(listOf(11_500), onDay.intervals.map { it.endKm })
        assertTrue(fluidReport(oil, LogType.OIL, since = LocalDate.of(2026, 10, 2)).intervals.isEmpty())
        val dayBefore = fluidReport(oil, LogType.OIL, since = LocalDate.of(2025, 6, 1))
        assertEquals(listOf(10_500, 11_500), dayBefore.intervals.map { it.endKm })
    }

    @Test
    fun `fluid entries at equal mileage are skipped and counted only inside the range`() {
        val entries = listOf(
            fluid(LogType.OIL, 10_000, 100, "2024-01-01"),
            logEntry(LogType.OIL, date = LocalDate.parse("2024-02-01"), km = 10_000, amountMl = 50, id = 2),
            fluid(LogType.OIL, 10_500, 60, "2024-03-01"),
            logEntry(LogType.OIL, date = LocalDate.parse("2026-09-01"), km = 10_500, amountMl = 40, id = 3),
            fluid(LogType.OIL, 11_000, 70, "2026-10-01"),
        )
        assertEquals(2, fluidReport(entries, LogType.OIL).skipped)
        assertEquals(1, fluidReport(entries, LogType.OIL, since = LocalDate.of(2026, 5, 30)).skipped)
    }

    // ── Alles zusammen ──

    @Test
    fun `the insights filter the three reports but not the per row consumption and not the maintenance`() {
        val entries = fuel + oil + listOf(logEntry(LogType.CHAIN_SMALL, date = LocalDate.of(2024, 3, 1), km = 1_300, id = 9_001))
        val all = logbookInsights(entries)
        val range = logbookInsights(entries, since = StatsRange.MONTHS_6.since(today))
        assertEquals(1, range.fuel.intervals.size)
        assertEquals(1, range.oil.intervals.size)
        assertEquals("every row keeps its consumption", all.consumption, range.consumption)
        assertEquals(3, range.consumption.keys.count { it in fuel.map { f -> f.id } })
        assertEquals("the maintenance overview is not a statistic", all.maintenance, range.maintenance)
        // Auch die Kuehlfluessigkeit folgt dem Zeitraum: zwei Intervalle, nur das juengere schliesst nach der Grenze.
        val withCoolant = entries + listOf(fluid(LogType.COOLANT, 2_000, 200, "2024-01-01"), fluid(LogType.COOLANT, 9_000, 60, "2025-01-01"), fluid(LogType.COOLANT, 12_000, 30, "2026-10-15"))
        assertEquals(2, logbookInsights(withCoolant).coolant.intervals.size)
        assertEquals(1, logbookInsights(withCoolant, since = StatsRange.MONTHS_6.since(today)).coolant.intervals.size)
    }
}
