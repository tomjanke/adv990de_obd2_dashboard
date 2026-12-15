package de.adv990de.obd2.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Das Modell und das Textformat des Verbindungsberichts: rein, ohne Android. */
class ConnectionReportFormatTest {

    private val header = ReportHeader(
        appVersion = "1.58.0",
        androidApi = 37,
        phone = "Google Pixel 8 Pro",
        createdAtUtc = Instant.parse("2026-12-13T10:15:42Z"),
    )

    private fun facts(
        supported: Set<String>? = setOf("010C", "0105"),
        vin: ReportOutcome = ReportOutcome.NO_DATA,
        vin17: Boolean? = null,
    ) = LinkFacts(
        adapterName = "MWT_OBD2",
        resetAnswer = "ELM327 v1.0",
        resetMillis = 940,
        adapterLines = listOf(
            ReportLine("ATI", "ELM327 v1.0", ReportOutcome.OK),
            ReportLine("ATDPN", "OK", ReportOutcome.OK),
            ReportLine("ATRV", "OK", ReportOutcome.OK),
        ),
        rangeLines = listOf(
            ReportLine("0100", "41 00 BE 3E B0 00", ReportOutcome.OK),
            ReportLine("0120", "NO DATA", ReportOutcome.NO_DATA),
            ReportLine("0140", null, ReportOutcome.TIMEOUT),
        ),
        supportedPids = supported,
        probeLines = listOf(
            ReportLine("010C", "41 0C 1A F8", ReportOutcome.OK),
            ReportLine("0105", "41 05 36", ReportOutcome.OK),
        ),
        mode03 = ReportLine("03", null, ReportOutcome.OK),
        mode03CodeCount = 2,
        vin = vin,
        vinHas17Chars = vin17,
    )

    @Test
    fun `a positive answer carries its echo`() {
        assertEquals(ReportOutcome.OK, classifyAnswer("41 0C 1A F8", "41 0C"))
    }

    @Test
    fun `a banner before the answer does not hide it`() {
        assertEquals(ReportOutcome.OK, classifyAnswer("SEARCHING... 41 00 BE 3E B0 00", "41 00"))
        assertEquals(ReportOutcome.OK, classifyAnswer("BUS INIT: OK 41 00 BE 3E B0 00", "41 00"))
    }

    @Test
    fun `an empty answer is empty and NO DATA is no data`() {
        assertEquals(ReportOutcome.EMPTY, classifyAnswer("", "41 0C"))
        assertEquals(ReportOutcome.EMPTY, classifyAnswer("   ", null))
        assertEquals(ReportOutcome.NO_DATA, classifyAnswer("NO DATA", "41 0C"))
        assertEquals(ReportOutcome.NO_DATA, classifyAnswer("SEARCHING... NO DATA", "41 0C"))
    }

    @Test
    fun `an adapter that only says OK to a vehicle request is unreadable - the MWT case`() {
        assertEquals(ReportOutcome.UNREADABLE, classifyAnswer("OK", "41 0C"))
    }

    @Test
    fun `an answer to another request or an error text is unreadable`() {
        assertEquals(ReportOutcome.UNREADABLE, classifyAnswer("41 05 36", "41 0C"))
        assertEquals(ReportOutcome.UNREADABLE, classifyAnswer("UNABLE TO CONNECT", "41 00"))
        assertEquals(ReportOutcome.UNREADABLE, classifyAnswer("?", "41 00"))
        // Das Echo muss ein ganzes Wort sein, kein Anfang davon.
        assertEquals(ReportOutcome.UNREADABLE, classifyAnswer("41 0CX 12", "41 0C"))
    }

    @Test
    fun `an adapter command is ok with any non-empty answer`() {
        assertEquals(ReportOutcome.OK, classifyAnswer("OK", null))
        assertEquals(ReportOutcome.OK, classifyAnswer("ELM327 v1.0", null))
    }

    @Test
    fun `the report has the fixed layout, PIDs sorted, a missing answer as a dash`() {
        val text = formatConnectionReport(header, facts(supported = setOf("010C", "0105")))

        val expected = """
            OBD Dashboard connection report

            App
              version: 1.58.0
              Android API: 37
              phone: Google Pixel 8 Pro
              created: 2026-12-13 10:15 UTC

            Adapter
              name: MWT_OBD2
              ATZ (at connect): ELM327 v1.0 (940 ms)
              ATI: ELM327 v1.0 [ok]
              ATDPN: OK [ok]
              ATRV: OK [ok]

            ECU mode 01
              0100: 41 00 BE 3E B0 00 [ok]
              0120: NO DATA [no data]
              0140: - [timeout]
              supported PIDs: 0105, 010C
              010C: 41 0C 1A F8 [ok]
              0105: 41 05 36 [ok]

            ECU mode 03
              03: - [ok]
              stored codes: 2 (not listed)

            ECU mode 09
              vin: not available [no data]
        """.trimIndent() + "\n"
        assertEquals(expected, text)
    }

    @Test
    fun `no supported PIDs found is said so`() {
        val text = formatConnectionReport(header, facts(supported = null))
        assertTrue(text, "  supported PIDs: none found\n" in text)
    }

    @Test
    fun `an unknown adapter name and no ATZ answer are dashes`() {
        val text = formatConnectionReport(
            header,
            facts().copy(adapterName = null, resetAnswer = null, resetMillis = null),
        )
        assertTrue(text, "  name: -\n" in text)
        assertTrue(text, "  ATZ (at connect): -\n" in text)
    }

    @Test
    fun `a readable VIN is reported as readable and never as a value`() {
        val text = formatConnectionReport(header, facts(vin = ReportOutcome.OK, vin17 = true))
        assertTrue(text, "  vin: readable, 17 chars\n" in text)
        assertFalse(text, "vin: W" in text)
    }

    @Test
    fun `the time is UTC to the minute`() {
        val text = formatConnectionReport(
            header.copy(createdAtUtc = Instant.parse("2027-01-02T03:04:59Z")),
            facts(),
        )
        assertTrue(text, "  created: 2027-01-02 03:04 UTC\n" in text)
    }
}
