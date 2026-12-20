package de.adv990de.obd2.ui.dashboard

import de.adv990de.obd2.crash.CrashReporter
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.DtcHistoryRepository
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.data.SessionRepository
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.location.GpsSpeedSource
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.obd.model.DtcEntry
import de.adv990de.obd2.obd.model.SensorValue
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Eine Demo-Sitzung schreibt nichts und liest nichts vom (nicht vorhandenen) Fahrzeug: keine Fahrt, keine Messwerte, keine abgeleiteten Zeilen, keine Fehlerhistorie,
 * weder FIN noch Fehlercodes, keine Fehlerwache. Je Zeile ein Gegentest mit einem echten Adapter (dort schreibt und liest die Pipeline weiter).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReadingsPipelineDemoTest {

    private val rpm = SensorValue(pid = PidRegistry.RPM, value = 1500f, timestamp = 1000L)

    private fun makeRepo(demo: Boolean): ObdRepository = mockk {
        every { isDemo } returns demo
        every { isDemoFlow } returns flowOf(demo)
        every { isConnectedFlow } returns MutableStateFlow(true)
        every { userDisconnectCount } returns MutableStateFlow(0)
        every { supportedPidIds } returns MutableStateFlow(null)
        // Die Sitzung bleibt offen: nur dann lebt die Fehlerwache ueber die ersten 60 s hinaus.
        every { livePids(any()) } returns flow { emit(listOf(rpm)); awaitCancellation() }
        every { setMoving(any()) } just Runs
        coEvery { readVin() } returns "VIN"
        coEvery { readDtcs() } returns listOf(DtcEntry("P0301", false))
        coEvery { readDtcsOrSkip() } returns listOf(DtcEntry("P0301", false))
    }

    private fun makeSessionRepo(): SessionRepository = mockk {
        coEvery { startSession(any(), any()) } returns 7L
        coEvery { writeReadings(any(), any()) } just Runs
        coEvery { endSession(any()) } just Runs
        coEvery { discardSession(any()) } just Runs
    }

    private val gps: GpsSpeedSource = mockk { every { speedKmh } returns flowOf(null) }

    private class Rig(val pipeline: ReadingsPipeline, val repo: ObdRepository, val sessions: SessionRepository, val history: DtcHistoryRepository)

    private fun rig(demo: Boolean): Rig {
        val repo = makeRepo(demo)
        val sessions = makeSessionRepo()
        val history = mockk<DtcHistoryRepository>(relaxed = true)
        val pipeline = ReadingsPipeline(
            repo, sessions, fakeAppPreferences(), mockk<AppLogRepository>(relaxed = true), mockk<CrashReporter>(relaxed = true), gps, history,
        )
        return Rig(pipeline, repo, sessions, history)
    }

    private fun TestScope.collectAll(pipeline: ReadingsPipeline): MutableList<SessionEvent> {
        val events = mutableListOf<SessionEvent>()
        backgroundScope.launch { pipeline.events(backgroundScope).collect { events += it } }
        return events
    }

    private val derivedRows = listOf(SensorValue(pid = PidRegistry.RPM, value = 1f, timestamp = 1000L))

    // --- Fahrt und Messwerte ---

    @Test
    fun `a demo session creates no trip and writes no readings`() = runTest {
        val r = rig(demo = true)
        val events = collectAll(r.pipeline)

        advanceTimeBy(1_000); runCurrent()

        assertTrue("die Anzeige laeuft trotzdem: $events", events.any { it is SessionEvent.Values })
        coVerify(exactly = 0) { r.sessions.startSession(any(), any()) }
        coVerify(exactly = 0) { r.sessions.writeReadings(any(), any()) }
    }

    @Test
    fun `a real adapter session still creates the trip and writes the readings`() = runTest {
        val r = rig(demo = false)
        collectAll(r.pipeline)

        advanceTimeBy(1_000); runCurrent()

        coVerify(exactly = 1) { r.sessions.startSession("VIN", any()) }
        coVerify { r.sessions.writeReadings(7L, listOf(rpm)) }
    }

    @Test
    fun `the derived rows (gear, oil bar) of a demo session go nowhere`() = runTest {
        val r = rig(demo = true)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()

        r.pipeline.recordDerived(derivedRows)

        coVerify(exactly = 0) { r.sessions.writeReadings(any(), any()) }
    }

    @Test
    fun `the derived rows of a real session are written`() = runTest {
        val r = rig(demo = false)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()

        r.pipeline.recordDerived(derivedRows)

        coVerify { r.sessions.writeReadings(7L, derivedRows) }
    }

    // --- FIN, Fehlercodes, Fehlerhistorie, Fehlerwache ---

    @Test
    fun `a demo session reads neither the VIN nor the fault codes and reports no fault baseline`() = runTest {
        val r = rig(demo = true)
        val events = collectAll(r.pipeline)

        advanceTimeBy(1_000); runCurrent()

        coVerify(exactly = 0) { r.repo.readVin() }
        coVerify(exactly = 0) { r.repo.readDtcs() }
        assertEquals(emptyList<SessionEvent.FaultCodes>(), events.filterIsInstance<SessionEvent.FaultCodes>())
    }

    @Test
    fun `a real session reads the VIN and the fault codes and reports the baseline`() = runTest {
        val r = rig(demo = false)
        val events = collectAll(r.pipeline)

        advanceTimeBy(1_000); runCurrent()

        coVerify(exactly = 1) { r.repo.readVin() }
        coVerify(exactly = 1) { r.repo.readDtcs() }
        assertEquals(
            listOf(SessionEvent.FaultCodes(listOf(DtcEntry("P0301", false)), isBaseline = true)),
            events.filterIsInstance<SessionEvent.FaultCodes>(),
        )
    }

    @Test
    fun `a demo session writes nothing into the fault history`() = runTest {
        val r = rig(demo = true)
        collectAll(r.pipeline)

        advanceTimeBy(3 * FaultWatch.INTERVAL_MS); runCurrent()

        coVerify(exactly = 0) { r.history.record(any(), any()) }
    }

    @Test
    fun `a real session writes the fault history`() = runTest {
        val r = rig(demo = false)
        collectAll(r.pipeline)

        advanceTimeBy(1_000); runCurrent()

        coVerify(atLeast = 1) { r.history.record(any(), any()) }
    }

    @Test
    fun `a demo session has no fault watch - it never polls`() = runTest {
        val r = rig(demo = true)
        val events = collectAll(r.pipeline)

        advanceTimeBy(3 * FaultWatch.INTERVAL_MS + 1); runCurrent()

        coVerify(exactly = 0) { r.repo.readDtcsOrSkip() }
        assertEquals(emptyList<SessionEvent.FaultCodes>(), events.filterIsInstance<SessionEvent.FaultCodes>())
    }

    @Test
    fun `a real session polls the fault watch every minute`() = runTest {
        val r = rig(demo = false)
        collectAll(r.pipeline)

        advanceTimeBy(FaultWatch.INTERVAL_MS + 1); runCurrent()

        coVerify(exactly = 1) { r.repo.readDtcsOrSkip() }
    }

    // --- Wechsel echter Adapter <-> Demo ohne Leerlauf dazwischen ---

    /** Ein Repository, dessen Demo-Zustand der Test umlegt (der Link bleibt dabei "verbunden", wie wenn ein StateFlow das kurze "getrennt" verschluckt). */
    private class SwitchRig(
        val connected: MutableStateFlow<Boolean>,
        /** Was das Repository ueber `isDemo` sagt. */
        val demoState: MutableStateFlow<Boolean>,
        /** Der Ausloeser `isDemoFlow`: er kann dem Repository hinterherhinken. */
        val demoTrigger: MutableStateFlow<Boolean>,
        val repo: ObdRepository,
        val sessions: SessionRepository,
        val pipeline: ReadingsPipeline,
    ) {
        /** Der Demo-Zustand wechselt, und der Ausloeser folgt sofort. */
        fun setDemo(demo: Boolean) { demoState.value = demo; demoTrigger.value = demo }
    }

    private fun switchRig(connected: Boolean = true, demo: Boolean = false): SwitchRig {
        val connectedFlow = MutableStateFlow(connected)
        val demoState = MutableStateFlow(demo)
        val demoTrigger = MutableStateFlow(demo)
        val repo = mockk<ObdRepository> {
            every { isDemo } answers { connectedFlow.value && demoState.value }
            every { isDemoFlow } returns demoTrigger
            every { isConnectedFlow } returns connectedFlow
            every { userDisconnectCount } returns MutableStateFlow(0)
            every { supportedPidIds } returns MutableStateFlow(null)
            every { livePids(any()) } returns flow { emit(listOf(rpm)); awaitCancellation() }
            every { setMoving(any()) } just Runs
            coEvery { readVin() } returns "VIN"
            coEvery { readDtcs() } returns emptyList()
            coEvery { readDtcsOrSkip() } returns null
        }
        val sessions = makeSessionRepo()
        val pipeline = ReadingsPipeline(
            repo, sessions, fakeAppPreferences(), mockk<AppLogRepository>(relaxed = true), mockk<CrashReporter>(relaxed = true), gps, mockk<DtcHistoryRepository>(relaxed = true),
        )
        return SwitchRig(connectedFlow, demoState, demoTrigger, repo, sessions, pipeline)
    }

    @Test
    fun `a switch from a real adapter to the demo without an idle starts a new session that records nothing`() = runTest {
        val r = switchRig(demo = false)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()
        coVerify(exactly = 1) { r.sessions.startSession("VIN", any()) }
        coVerify(exactly = 1) { r.sessions.writeReadings(7L, listOf(rpm)) }

        r.setDemo(true) // der Link bleibt verbunden: kein Leerlauf dazwischen
        advanceTimeBy(1_000); runCurrent()

        verify(exactly = 2) { r.repo.livePids(any()) }              // eine neue Sitzung hat begonnen
        coVerify(exactly = 1) { r.sessions.endSession(7L) }          // die echte Fahrt ist sauber beendet
        coVerify(exactly = 1) { r.sessions.startSession(any(), any()) } // die Demo legt keine an
        coVerify(exactly = 1) { r.sessions.writeReadings(any(), any()) } // und schreibt keine Werte
    }

    @Test
    fun `a switch from the demo to a real adapter without an idle starts a new session that records`() = runTest {
        val r = switchRig(demo = true)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()
        coVerify(exactly = 0) { r.sessions.startSession(any(), any()) }

        r.setDemo(false)
        advanceTimeBy(1_000); runCurrent()

        verify(exactly = 2) { r.repo.livePids(any()) }
        coVerify(exactly = 1) { r.sessions.startSession("VIN", any()) }
        coVerify(exactly = 1) { r.sessions.writeReadings(7L, listOf(rpm)) }
    }

    @Test
    fun `connecting does not start a second session when the demo flow trails the connection`() = runTest {
        val r = switchRig(connected = false, demo = false)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()

        // Der Aufbau einer Demo: das Repository sagt "Demo" schon beim ersten "verbunden"; der Fluss isDemoFlow kommt erst danach nach.
        r.demoState.value = true
        r.connected.value = true
        advanceTimeBy(1_000); runCurrent()
        verify(exactly = 1) { r.repo.livePids(any()) }
        r.demoTrigger.value = true // der Ausloeser holt auf: derselbe Schluessel, keine neue Sitzung
        advanceTimeBy(1_000); runCurrent()

        verify(exactly = 1) { r.repo.livePids(any()) }
        coVerify(exactly = 0) { r.sessions.startSession(any(), any()) }
    }

    @Test
    fun `a connection of a real adapter starts exactly one session`() = runTest {
        val r = switchRig(connected = false, demo = false)
        collectAll(r.pipeline)
        advanceTimeBy(1_000); runCurrent()

        r.connected.value = true
        advanceTimeBy(1_000); runCurrent()

        verify(exactly = 1) { r.repo.livePids(any()) }
        coVerify(exactly = 1) { r.sessions.startSession("VIN", any()) }
    }
}
