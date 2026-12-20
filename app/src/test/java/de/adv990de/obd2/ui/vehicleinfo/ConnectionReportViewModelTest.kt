package de.adv990de.obd2.ui.vehicleinfo

import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.model.ObdException
import de.adv990de.obd2.report.LinkFacts
import de.adv990de.obd2.report.ReportContextProvider
import de.adv990de.obd2.report.ReportHeader
import de.adv990de.obd2.report.ReportLine
import de.adv990de.obd2.report.ReportOutcome
import de.adv990de.obd2.report.formatConnectionReport
import de.adv990de.obd2.ui.UiText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionReportViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private val header = ReportHeader("1.58.0", 37, "Test Phone", Instant.parse("2026-12-13T10:15:42Z"))
    private val context = ReportContextProvider { header }

    private val facts = LinkFacts(
        adapterName = "TEST_ADAPTER", resetAnswer = "ELM327 v1.5", resetMillis = 800,
        adapterLines = listOf(ReportLine("ATI", "ELM327 v1.5", ReportOutcome.OK)),
        rangeLines = listOf(ReportLine("0100", "41 00 80 00 00 00", ReportOutcome.OK)),
        supportedPids = setOf("010C"),
        probeLines = listOf(ReportLine("010C", "41 0C 1A F8", ReportOutcome.OK)),
        mode03 = ReportLine("03", null, ReportOutcome.OK), mode03CodeCount = 0,
        vin = ReportOutcome.NO_DATA, vinHas17Chars = null,
    )

    private fun repo(connected: MutableStateFlow<Boolean>, block: ObdRepository.() -> Unit = {}): ObdRepository = mockk {
        every { isConnectedFlow } returns connected
        // No demo by default; the demo tests override both.
        every { isDemo } returns false
        every { isDemoFlow } returns flowOf(false)
        block()
    }

    @Test
    fun `without a connection create does nothing and reads nothing`() = runTest {
        val repo = repo(MutableStateFlow(false)) { coEvery { connectionFacts() } returns facts }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        assertEquals(ReportState.Idle, vm.state.value)
        coVerify(exactly = 0) { repo.connectionFacts() }
    }

    @Test
    fun `a report goes Idle - Running - Ready with the text from the formatter`() = runTest {
        val gate = CompletableDeferred<LinkFacts?>()
        val repo = repo(MutableStateFlow(true)) { coEvery { connectionFacts() } coAnswers { gate.await() } }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()
        assertEquals(ReportState.Idle, vm.state.value)

        vm.create()
        assertEquals("Running steht sofort, ohne auf den Lauf zu warten", ReportState.Running, vm.state.value)
        advanceUntilIdle()
        assertEquals("noch immer Running, solange gelesen wird", ReportState.Running, vm.state.value)

        gate.complete(facts)
        advanceUntilIdle()

        assertEquals(ReportState.Ready(formatConnectionReport(header, facts)), vm.state.value)
    }

    @Test
    fun `a second create while running does not start a second read`() = runTest {
        val gate = CompletableDeferred<LinkFacts?>()
        val repo = repo(MutableStateFlow(true)) { coEvery { connectionFacts() } coAnswers { gate.await() } }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        vm.create()
        advanceUntilIdle()
        gate.complete(facts)
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.connectionFacts() }
    }

    @Test
    fun `a lost connection is a failure with the error text, not a partial report`() = runTest {
        val connected = MutableStateFlow(true)
        val repo = repo(connected) {
            coEvery { connectionFacts() } coAnswers {
                connected.value = false // der Verlust wechselt den Verbindungszustand selbst
                throw ObdException.ConnectionLost()
            }
        }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        assertEquals(ReportState.Failed(UiText.StringResource(R.string.obd_err_connection_lost)), vm.state.value)

        // Der Fehler gilt bis zum naechsten Verbinden; dann beginnt alles leer.
        connected.value = true
        advanceUntilIdle()
        assertEquals(ReportState.Idle, vm.state.value)
    }

    @Test
    fun `a lost connection is a failure also when the change of the connection state is seen first`() = runTest {
        val connected = MutableStateFlow(true)
        val repo = repo(connected) {
            coEvery { connectionFacts() } coAnswers {
                connected.value = false
                yield() // der Sammler im ViewModel sieht den Wechsel, bevor der Fehler ankommt
                throw ObdException.ConnectionLost()
            }
        }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        assertEquals(ReportState.Failed(UiText.StringResource(R.string.obd_err_connection_lost)), vm.state.value)
    }

    @Test
    fun `a late result of an old connection writes nothing`() = runTest {
        val connected = MutableStateFlow(true)
        val gate = CompletableDeferred<LinkFacts?>()
        val repo = repo(connected) { coEvery { connectionFacts() } coAnswers { gate.await() } }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()
        // Die Verbindung reisst ab und eine neue steht, bevor der alte Lauf fertig ist.
        connected.value = false
        advanceUntilIdle()
        connected.value = true
        advanceUntilIdle()
        gate.complete(facts)
        advanceUntilIdle()

        assertEquals("kein Bericht aus der Verbindung davor", ReportState.Idle, vm.state.value)
    }

    @Test
    fun `losing the connection drops a finished report - no report from old data`() = runTest {
        val connected = MutableStateFlow(true)
        val repo = repo(connected) { coEvery { connectionFacts() } returns facts }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()
        vm.create()
        advanceUntilIdle()
        assertTrue(vm.state.value is ReportState.Ready)

        connected.value = false
        advanceUntilIdle()

        assertEquals(ReportState.Idle, vm.state.value)
    }

    @Test
    fun `clear drops the text and a running read cannot bring it back`() = runTest {
        val gate = CompletableDeferred<LinkFacts?>()
        val repo = repo(MutableStateFlow(true)) { coEvery { connectionFacts() } coAnswers { gate.await() } }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()
        vm.create()
        advanceUntilIdle()

        vm.clear()
        gate.complete(facts)
        advanceUntilIdle()

        assertEquals(ReportState.Idle, vm.state.value)
    }

    @Test
    fun `an unexpected error is shown with its text and a new report can be created afterwards`() = runTest {
        val repo = repo(MutableStateFlow(true)) {
            coEvery { connectionFacts() } throws IllegalStateException("boom") andThen facts
        }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()
        assertEquals(ReportState.Failed(UiText.DynamicString("boom")), vm.state.value)

        vm.create()
        advanceUntilIdle()
        assertTrue(vm.state.value is ReportState.Ready)
    }

    @Test
    fun `no connection between start and result means no report`() = runTest {
        val repo = repo(MutableStateFlow(true)) { coEvery { connectionFacts() } returns null }
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        assertEquals(ReportState.Idle, vm.state.value)
    }
}
