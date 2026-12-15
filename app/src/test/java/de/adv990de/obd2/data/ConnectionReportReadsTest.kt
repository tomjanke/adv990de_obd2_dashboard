package de.adv990de.obd2.data

import de.adv990de.obd2.obd.DtcParser
import de.adv990de.obd2.obd.ElmController
import de.adv990de.obd2.obd.InitResult
import de.adv990de.obd2.obd.model.ObdException
import de.adv990de.obd2.report.ReportHeader
import de.adv990de.obd2.report.ReportOutcome
import de.adv990de.obd2.report.formatConnectionReport
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Instant

/**
 * Das Lesen der Fakten fuer den Verbindungsbericht ([ConnectionReportReads]): eine feste, rein lesende Befehlsreihe; ein Zeitlimit ist eine Zeile
 * (`timeout`) und trennt nie, nur ein verlorener Link trennt — die fuenfte Form der Zeitlimit-Richtlinie (s. KDoc an `ObdRepository`).
 */
class ConnectionReportReadsTest {

    private val brokenLinks = mutableListOf<ElmController>()
    private val reads = ConnectionReportReads(DtcParser(), onLinkBroken = { brokenLinks += it })

    /** Die Fahrgestellnummer des Beispiels aus `VinDecoderTest` (CAN, drei Frames). */
    private val vin = "WP0ZZZ99ZTS392124"
    private val vinAnswer = "014 0: 49 02 01 57 50 30 1: 5A 5A 5A 39 39 5A 54 2: 53 33 39 32 31 32 34"

    /** Ein gesundes Steuergeraet; [overrides] ersetzt einzelne Antworten, ein [Throwable] wird geworfen. */
    private fun adapter(overrides: Map<String, Any> = emptyMap()): ElmController {
        val answers = mapOf<String, Any>(
            "ATI" to "ELM327 v1.5",
            "ATDPN" to "A6",
            "ATRV" to "12.4V",
            "0100" to "41 00 BE 3E B0 00",
            "0120" to "41 20 80 00 00 01",
            "0140" to "NO DATA",
            "010C" to "41 0C 1A F8",
            "0105" to "41 05 36",
            "03" to "43 00",
            "0902" to vinAnswer,
        ) + overrides
        return mockk {
            coEvery { sendCommand(any()) } answers {
                when (val a = answers.getValue(firstArg())) {
                    is Throwable -> throw a
                    else -> a as String
                }
            }
        }
    }

    private suspend fun collect(elm: ElmController, supported: Set<String>? = setOf("010C", "0105")) =
        reads.collect(elm, adapterName = "TEST_ADAPTER", init = InitResult("ELM327 v1.5", 800), supported = supported)

    private val header = ReportHeader("1.58.0", 37, "Test Phone", Instant.parse("2026-12-13T10:15:42Z"))

    @Test
    fun `collects exactly the fixed read-only command set in order`() = runTest {
        val elm = adapter()

        collect(elm)

        coVerifyOrder {
            elm.sendCommand("ATI"); elm.sendCommand("ATDPN"); elm.sendCommand("ATRV")
            elm.sendCommand("0100"); elm.sendCommand("0120"); elm.sendCommand("0140")
            elm.sendCommand("010C"); elm.sendCommand("0105")
            elm.sendCommand("03"); elm.sendCommand("0902")
        }
        coVerify(exactly = 10) { elm.sendCommand(any()) }
        // Nie Modus 04, nie ATZ oder eine Einstellung: der Bericht liest nur.
        coVerify(exactly = 0) { elm.sendCommand(match { it == "04" || it.startsWith("ATZ") || it.startsWith("ATSP") || it.startsWith("ATE") }) }
        assertTrue(brokenLinks.isEmpty())
    }

    @Test
    fun `a healthy answer set is classified and keeps the facts of the connection`() = runTest {
        val facts = collect(adapter())

        assertEquals("TEST_ADAPTER", facts.adapterName)
        assertEquals("ELM327 v1.5", facts.resetAnswer)
        assertEquals(800L, facts.resetMillis)
        assertEquals(setOf("010C", "0105"), facts.supportedPids)
        assertEquals(listOf("ATI", "ATDPN", "ATRV"), facts.adapterLines.map { it.command })
        assertEquals(listOf("0100", "0120", "0140"), facts.rangeLines.map { it.command })
        assertEquals(
            listOf(ReportOutcome.OK, ReportOutcome.OK, ReportOutcome.NO_DATA),
            facts.rangeLines.map { it.outcome },
        )
        assertEquals(listOf(ReportOutcome.OK, ReportOutcome.OK), facts.probeLines.map { it.outcome })
        assertEquals("41 0C 1A F8", facts.probeLines.first().raw)
        assertEquals(ReportOutcome.OK, facts.vin)
    }

    @Test
    fun `an adapter that answers OK to everything is reported without interpretation`() = runTest {
        val allOk = listOf("ATI", "ATDPN", "ATRV", "0100", "0120", "0140", "010C", "0105", "03", "0902").associateWith { "OK" }

        val facts = collect(adapter(allOk))

        // Die AT-Befehle sind "ok" (der Adapter hat geantwortet), die Fahrzeuganfragen nicht lesbar — die Rohantwort steht wörtlich da.
        assertTrue(facts.adapterLines.all { it.outcome == ReportOutcome.OK && it.raw == "OK" })
        assertTrue(facts.rangeLines.all { it.outcome == ReportOutcome.UNREADABLE && it.raw == "OK" })
        assertTrue(facts.probeLines.all { it.outcome == ReportOutcome.UNREADABLE && it.raw == "OK" })
        assertEquals(ReportOutcome.UNREADABLE, facts.mode03.outcome)
        assertEquals("OK", facts.mode03.raw)
        assertNull(facts.mode03CodeCount)
        assertEquals(ReportOutcome.UNREADABLE, facts.vin)
        assertNull(facts.vinHas17Chars)
        // Und "OK" auf ATRV wird nicht als Spannung gedeutet: es steht im Text als Rohtext.
        assertTrue("ATRV: OK [ok]" in formatConnectionReport(header, facts))
    }

    @Test
    fun `a timeout is a line of the report, not an abort, and never disconnects`() = runTest {
        val elm = adapter(mapOf("0120" to ObdException.Timeout("0120")))

        val facts = collect(elm)

        val line = facts.rangeLines.single { it.command == "0120" }
        assertEquals(ReportOutcome.TIMEOUT, line.outcome)
        assertNull(line.raw)
        // Alle übrigen Befehle liefen trotzdem.
        coVerify(exactly = 10) { elm.sendCommand(any()) }
        assertEquals(ReportOutcome.OK, facts.vin)
        assertTrue("ein Zeitlimit trennt im Bericht nie", brokenLinks.isEmpty())
    }

    @Test
    fun `a lost connection aborts the report and breaks the link exactly once`() = runTest {
        val elm = adapter(mapOf("0140" to ObdException.ConnectionLost()))

        try {
            collect(elm)
            fail("ConnectionLost must reach the caller: there is no partial report")
        } catch (_: ObdException.ConnectionLost) {
            // erwartet
        }

        assertEquals(listOf(elm), brokenLinks)
        coVerify(exactly = 0) { elm.sendCommand("010C") }
    }

    @Test
    fun `the link is broken even when the caller is cancelled at the moment the link is lost`() = runTest {
        var activeWhileBreaking: Boolean? = null
        val cancelledReads = ConnectionReportReads(DtcParser(), onLinkBroken = {
            brokenLinks += it
            activeWhileBreaking = currentCoroutineContext().isActive
        })
        val elm = mockk<ElmController> {
            coEvery { sendCommand(any()) } coAnswers {
                currentCoroutineContext().job.cancel()
                throw ObdException.ConnectionLost()
            }
        }

        // Ein eigener Kind-Job, damit der Abbruch nur ihn trifft und nicht den Job des Tests.
        var thrown: Throwable? = null
        val job = launch {
            try {
                cancelledReads.collect(elm, null, null, null)
            } catch (e: Throwable) {
                thrown = e
            }
        }
        job.join()

        assertTrue("the lost connection must reach the caller: $thrown", thrown is ObdException.ConnectionLost)
        assertEquals("the broken link is reported exactly once", listOf(elm), brokenLinks)
        assertEquals("and from a context that a cancelled caller cannot interrupt (NonCancellable)", true, activeWhileBreaking)
    }

    @Test
    fun `the VIN value never leaves the collector`() = runTest {
        val facts = collect(adapter())

        assertEquals(ReportOutcome.OK, facts.vin)
        assertEquals(true, facts.vinHas17Chars)
        assertFalse(facts.toString(), vin in facts.toString())
        val text = formatConnectionReport(header, facts)
        assertFalse(text, vin in text)
        assertTrue(text, "vin: readable, 17 chars" in text)
    }

    @Test
    fun `an unreadable or missing VIN is a result, never a value`() = runTest {
        val noData = collect(adapter(mapOf("0902" to "NO DATA")))
        assertEquals(ReportOutcome.NO_DATA, noData.vin)
        assertNull(noData.vinHas17Chars)

        val garbage = collect(adapter(mapOf("0902" to "49 02 01 57 50")))
        assertEquals(ReportOutcome.UNREADABLE, garbage.vin)

        val timeout = collect(adapter(mapOf("0902" to ObdException.Timeout("0902"))))
        assertEquals(ReportOutcome.TIMEOUT, timeout.vin)
    }

    @Test
    fun `mode 03 counts the codes but never reports them`() = runTest {
        val facts = collect(adapter(mapOf("03" to "43 01 33 00 00")))

        assertEquals(ReportOutcome.OK, facts.mode03.outcome)
        assertEquals(1, facts.mode03CodeCount)
        assertNull("the raw answer carries the codes and stays out", facts.mode03.raw)
        val text = formatConnectionReport(header, facts)
        assertFalse(text, "P0133" in text || "01 33" in text)
        assertTrue(text, "stored codes: 1 (not listed)" in text)
    }

    @Test
    fun `mode 03 without codes is ok with zero, and a silent mode 03 keeps its answer text`() = runTest {
        val allClear = collect(adapter(mapOf("03" to "43 00")))
        assertEquals(ReportOutcome.OK, allClear.mode03.outcome)
        assertEquals(0, allClear.mode03CodeCount)

        val silent = collect(adapter(mapOf("03" to "")))
        assertEquals(ReportOutcome.EMPTY, silent.mode03.outcome)
        assertNull(silent.mode03CodeCount)
        assertEquals("", silent.mode03.raw)

        val noData = collect(adapter(mapOf("03" to "NO DATA")))
        assertEquals(ReportOutcome.NO_DATA, noData.mode03.outcome)
        assertEquals("NO DATA", noData.mode03.raw)
    }

    @Test
    fun `a very long answer is cut to a line of at most 120 characters`() = runTest {
        val long = "41 0C " + "AA ".repeat(100)

        val facts = collect(adapter(mapOf("010C" to long)))

        assertEquals(120, facts.probeLines.first { it.command == "010C" }.raw!!.length)
    }

    @Test
    fun `no supported PIDs and no init are carried as unknown`() = runTest {
        val facts = reads.collect(adapter(), adapterName = null, init = null, supported = null)

        assertNull(facts.adapterName)
        assertNull(facts.resetAnswer)
        assertNull(facts.resetMillis)
        assertNull(facts.supportedPids)
    }
}
