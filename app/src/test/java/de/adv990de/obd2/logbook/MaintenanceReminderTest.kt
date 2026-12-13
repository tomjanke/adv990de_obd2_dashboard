package de.adv990de.obd2.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Die Regeln der Wartungserinnerung (Logbuch Phase B, Entwurf `2026-12-13-maintenance-by-time-design.md`): welche Art wird gemeldet und welche Marken (zuletzt gemeldete Stufe je Art)
 * bleiben danach stehen. Rein, ohne Android; die Zeilen sind mit festen Stufen gebaut, die Rechnung der Faelligkeit selbst steht in den Tests von [maintenanceDue] und [timeDue].
 */
class MaintenanceReminderTest {

    private fun item(type: LogType) = MaintenanceItem(
        type = type,
        last = logEntry(type),
        kmSince = null,
        averageSpacingKm = null,
        currentKm = null,
        count = 1,
        lastDate = LocalDate.of(2026, 1, 1),
    )

    /** Eine Zeile mit festen Stufen: `null` = die Regel ist nicht festgelegt (zaehlt nicht). */
    private fun row(type: LogType, km: DueState? = null, time: DueState? = null) = MaintenanceRow(
        item = item(type),
        intervalKm = km?.let { 6000 },
        due = km?.let { MaintenanceDue.Planned(remainingKm = 100, state = it) } ?: MaintenanceDue.NotSet,
        kmSince = null,
        intervalMonths = time?.let { 12 },
        timeDue = time?.let { TimeDue.Planned(dueDate = LocalDate.of(2027, 1, 1), remainingDays = 10, state = it) } ?: TimeDue.NotSet,
    )

    private val chain = LogType.CHAIN_SMALL
    private val tire = LogType.TIRE_CHANGE

    private fun sentTypes(rows: List<MaintenanceRow>, marks: Map<LogType, DueState> = emptyMap()) =
        remindersToSend(rows, marks).map { it.item.type }

    // --- remindersToSend ---

    @Test
    fun `a kind that newly becomes soon is reminded once`() {
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Soon))))
    }

    @Test
    fun `a kind that is overdue without any mark is reminded`() {
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Overdue))))
    }

    @Test
    fun `the same stage on the next day is not reminded again`() {
        val rows = listOf(row(chain, km = DueState.Soon))
        val marks = nextMarks(rows, emptyMap())
        assertTrue(sentTypes(rows, marks).isEmpty())
    }

    @Test
    fun `from soon to overdue is one new reminder`() {
        val marks = mapOf(chain to DueState.Soon)
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Overdue)), marks))
    }

    @Test
    fun `an overdue kind that is overdue again is not reminded`() {
        val marks = mapOf(chain to DueState.Overdue)
        assertTrue(sentTypes(listOf(row(chain, km = DueState.Overdue)), marks).isEmpty())
    }

    @Test
    fun `a lower stage than the remembered one is not reminded`() {
        val marks = mapOf(chain to DueState.Overdue)
        assertTrue(sentTypes(listOf(row(chain, km = DueState.Soon)), marks).isEmpty())
    }

    @Test
    fun `nothing is reminded without a mark when everything is in order`() {
        assertTrue(sentTypes(listOf(row(chain, km = DueState.Ok, time = DueState.Ok))).isEmpty())
    }

    @Test
    fun `a kind with nothing set is never reminded`() {
        assertTrue(sentTypes(listOf(row(chain))).isEmpty())
    }

    @Test
    fun `a kind that is overdue by time is reminded although there is no kilometre estimate`() {
        // Das Motorrad steht: die Kilometer sind nicht festgelegt oder ohne Bezug, die Zeit zaehlt trotzdem.
        val standing = row(chain, time = DueState.Overdue).copy(due = MaintenanceDue.NoBaseline, intervalKm = 6000)
        assertEquals(listOf(chain), sentTypes(listOf(standing)))
    }

    @Test
    fun `soon by kilometres and soon by time give one reminder for the kind`() {
        val both = listOf(row(chain, km = DueState.Soon, time = DueState.Soon))
        assertEquals(listOf(chain), sentTypes(both))
    }

    @Test
    fun `the worse of kilometres and time decides`() {
        val marks = mapOf(chain to DueState.Soon)
        // km Ok, Zeit ueberfaellig: Stufe Overdue, hoeher als die Marke
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Ok, time = DueState.Overdue)), marks))
        // km Soon, Zeit Ok: Stufe Soon, nicht hoeher
        assertTrue(sentTypes(listOf(row(chain, km = DueState.Soon, time = DueState.Ok)), marks).isEmpty())
    }

    @Test
    fun `each kind is judged on its own`() {
        val rows = listOf(row(chain, km = DueState.Soon), row(tire, time = DueState.Overdue))
        val marks = mapOf(chain to DueState.Soon)
        assertEquals(listOf(tire), sentTypes(rows, marks))
    }

    @Test
    fun `several kinds due at once are all reminded, in the order of the rows`() {
        val rows = listOf(row(chain, km = DueState.Soon), row(tire, time = DueState.Soon))
        assertEquals(listOf(chain, tire), sentTypes(rows))
    }

    // --- nextMarks ---

    @Test
    fun `a reminded stage is remembered`() {
        val rows = listOf(row(chain, km = DueState.Soon), row(tire, time = DueState.Overdue))
        assertEquals(mapOf(chain to DueState.Soon, tire to DueState.Overdue), nextMarks(rows, emptyMap()))
    }

    @Test
    fun `a mark goes up with the stage`() {
        val marks = nextMarks(listOf(row(chain, km = DueState.Overdue)), mapOf(chain to DueState.Soon))
        assertEquals(mapOf(chain to DueState.Overdue), marks)
    }

    @Test
    fun `a new entry that brings the stage back to ok resets the mark, so a later soon reminds again`() {
        val afterEntry = nextMarks(listOf(row(chain, km = DueState.Ok)), mapOf(chain to DueState.Overdue))
        assertTrue("the mark is gone: $afterEntry", afterEntry.isEmpty())
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Soon)), afterEntry))
    }

    @Test
    fun `a stage that drops but stays due lowers the mark`() {
        // Intervall verlaengert: aus Overdue wird Soon. Die Marke folgt, ein spaeteres Overdue meldet wieder.
        val lowered = nextMarks(listOf(row(chain, km = DueState.Soon)), mapOf(chain to DueState.Overdue))
        assertEquals(mapOf(chain to DueState.Soon), lowered)
        assertEquals(listOf(chain), sentTypes(listOf(row(chain, km = DueState.Overdue)), lowered))
    }

    @Test
    fun `a mark of a kind with nothing set any more is dropped`() {
        // Das Intervall wurde geloescht: ohne Regel gibt es keine Stufe, die Marke bleibt nicht stehen.
        assertTrue(nextMarks(listOf(row(chain)), mapOf(chain to DueState.Overdue)).isEmpty())
    }

    @Test
    fun `a mark of a kind without a row is kept`() {
        val marks = mapOf(tire to DueState.Soon)
        assertEquals(marks, nextMarks(listOf(row(chain, km = DueState.Ok)), marks))
    }

    @Test
    fun `nothing is remembered for a kind that is in order`() {
        assertTrue(nextMarks(listOf(row(chain, km = DueState.Ok)), emptyMap()).isEmpty())
    }

    @Test
    fun `the marks of a run keep the next run quiet`() {
        val rows = listOf(row(chain, km = DueState.Soon), row(tire, time = DueState.Overdue))
        val first = sentTypes(rows)
        val marks = nextMarks(rows, emptyMap())
        assertEquals(listOf(chain, tire), first)
        assertTrue(sentTypes(rows, marks).isEmpty())
        assertEquals(marks, nextMarks(rows, marks))
    }

    // --- nextMarks mit skip (die Meldung konnte nicht gepostet werden) ---

    @Test
    fun `a skipped kind keeps its old mark so it is reminded again`() {
        val rows = listOf(row(chain, km = DueState.Overdue))
        val marks = mapOf(chain to DueState.Soon)
        assertEquals(marks, nextMarks(rows, marks, skip = setOf(chain)))
    }

    @Test
    fun `a skipped kind without a mark stays without a mark`() {
        val rows = listOf(row(chain, km = DueState.Soon), row(tire, km = DueState.Soon))
        assertEquals(mapOf(tire to DueState.Soon), nextMarks(rows, emptyMap(), skip = setOf(chain)))
    }

    // --- Marken als Text ---

    @Test
    fun `marks survive the round trip through the text`() {
        val marks = mapOf(chain to DueState.Soon, tire to DueState.Overdue)
        assertEquals(marks, decodeReminderMarks(encodeReminderMarks(marks)))
    }

    @Test
    fun `marks are written as KIND colon STAGE separated by commas`() {
        assertEquals("CHAIN_SMALL:SOON,TIRE_CHANGE:OVERDUE", encodeReminderMarks(mapOf(chain to DueState.Soon, tire to DueState.Overdue)))
    }

    @Test
    fun `an empty text and empty marks are the same`() {
        assertEquals("", encodeReminderMarks(emptyMap()))
        assertTrue(decodeReminderMarks("").isEmpty())
        assertTrue(decodeReminderMarks(null).isEmpty())
    }

    @Test
    fun `malformed unknown or non due entries are ignored and the rest kept`() {
        val text = "CHAIN_SMALL:SOON,GARBAGE,NOPE:OVERDUE,TIRE_CHANGE:LATER,FUEL:SOON,SERVICE_SMALL:OK, TIRE_CHANGE:OVERDUE ,::,CHAIN_LARGE:"
        assertEquals(mapOf(chain to DueState.Soon, tire to DueState.Overdue), decodeReminderMarks(text))
    }

    @Test
    fun `only maintenance kinds and due stages are written`() {
        assertEquals("CHAIN_SMALL:SOON", encodeReminderMarks(mapOf(chain to DueState.Soon, LogType.FUEL to DueState.Overdue, tire to DueState.Ok)))
    }
}
