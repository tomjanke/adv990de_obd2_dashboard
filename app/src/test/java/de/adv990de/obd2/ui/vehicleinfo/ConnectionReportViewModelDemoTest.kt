package de.adv990de.obd2.ui.vehicleinfo

import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.report.LinkFacts
import de.adv990de.obd2.report.ReportContextProvider
import de.adv990de.obd2.report.ReportHeader
import de.adv990de.obd2.report.ReportLine
import de.adv990de.obd2.report.ReportOutcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

/** In the demo there is no adapter to ask: no connection report is started (the page disables the button and says why). */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionReportViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private val context = ReportContextProvider { ReportHeader("1.60.0", 37, "Test Phone", Instant.parse("2026-12-20T10:15:42Z")) }

    private val facts = LinkFacts(
        adapterName = "TEST_ADAPTER", resetAnswer = "ELM327 v1.5", resetMillis = 800,
        adapterLines = listOf(ReportLine("ATI", "ELM327 v1.5", ReportOutcome.OK)),
        rangeLines = listOf(ReportLine("0100", "41 00 80 00 00 00", ReportOutcome.OK)),
        supportedPids = setOf("010C"),
        probeLines = listOf(ReportLine("010C", "41 0C 1A F8", ReportOutcome.OK)),
        mode03 = ReportLine("03", null, ReportOutcome.OK), mode03CodeCount = 0,
        vin = ReportOutcome.NO_DATA, vinHas17Chars = null,
    )

    private fun repo(demo: MutableStateFlow<Boolean>): ObdRepository = mockk {
        every { isConnectedFlow } returns MutableStateFlow(true)
        every { isDemo } answers { demo.value }
        every { isDemoFlow } returns demo
        coEvery { connectionFacts() } returns facts
    }

    @Test
    fun `in the demo create starts no report and asks the adapter nothing`() = runTest {
        val repo = repo(MutableStateFlow(true))
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        assertEquals(ReportState.Idle, vm.state.value)
        coVerify(exactly = 0) { repo.connectionFacts() }
    }

    @Test
    fun `the demo state follows the repository`() = runTest {
        val demo = MutableStateFlow(true)
        val vm = ConnectionReportViewModel(repo(demo), context)
        assertTrue(vm.demo.value)

        demo.value = false
        advanceUntilIdle()

        assertFalse(vm.demo.value)
    }

    @Test
    fun `counter-test - a real adapter creates the report`() = runTest {
        val repo = repo(MutableStateFlow(false))
        val vm = ConnectionReportViewModel(repo, context)
        advanceUntilIdle()

        vm.create()
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.connectionFacts() }
        assertTrue(vm.state.value is ReportState.Ready)
    }
}
