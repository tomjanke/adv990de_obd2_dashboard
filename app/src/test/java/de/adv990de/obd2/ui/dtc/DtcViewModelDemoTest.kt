package de.adv990de.obd2.ui.dtc

import de.adv990de.obd2.data.DtcHistoryEntry
import de.adv990de.obd2.data.DtcHistoryRepository
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.model.DtcEntry
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * In the demo (simulated adapter) the fault-code page reads nothing from the "vehicle" and records nothing in the local fault history:
 * a simulated "no faults" must never look like a real all-clear, a simulated code must never end up in the record.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DtcViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private class Fixture(
        val demo: MutableStateFlow<Boolean>,
        val connected: MutableStateFlow<Boolean>,
        val obd: ObdRepository,
        val historyRepo: DtcHistoryRepository,
        val vm: DtcViewModel,
    )

    private fun fixture(demo: Boolean, live: List<DtcEntry> = listOf(DtcEntry("P0301", false))): Fixture {
        val demoFlow = MutableStateFlow(demo)
        val connectedFlow = MutableStateFlow(true)
        val obd = mockk<ObdRepository> {
            every { isConnectedFlow } returns connectedFlow
            every { isDemo } answers { demoFlow.value }
            every { isDemoFlow } returns demoFlow
            coEvery { readDtcs() } returns live
            coEvery { readDtcsOrSkip() } returns live
        }
        val historyRepo = mockk<DtcHistoryRepository> {
            every { history } returns MutableStateFlow(emptyList<DtcHistoryEntry>())
            coEvery { record(any(), any()) } just Runs
        }
        val vm = DtcViewModel(obd, historyRepo, CoroutineScope(testDispatcher + Job()))
        return Fixture(demoFlow, connectedFlow, obd, historyRepo, vm)
    }

    @Test
    fun `in the demo refresh reads nothing from the vehicle`() = runTest {
        val f = fixture(demo = true)

        f.vm.refresh()
        advanceUntilIdle()

        coVerify(exactly = 0) { f.obd.readDtcs() }
        coVerify(exactly = 0) { f.obd.readDtcsOrSkip() }
        assertTrue(f.vm.uiState.value.dtcs.isEmpty())
        assertNull(f.vm.uiState.value.error)
        assertFalse(f.vm.uiState.value.isLoading)
    }

    @Test
    fun `in the demo refresh records nothing in the fault history`() = runTest {
        val f = fixture(demo = true)

        f.vm.refresh()
        advanceUntilIdle()

        coVerify(exactly = 0) { f.historyRepo.record(any(), any()) }
    }

    @Test
    fun `the demo is checked before the connection - connected and demo is still no read`() = runTest {
        val f = fixture(demo = true)
        assertTrue(f.connected.value)

        f.vm.refresh()
        advanceUntilIdle()

        coVerify(exactly = 0) { f.obd.readDtcs() }
    }

    @Test
    fun `starting the demo clears a list read before from a real adapter`() = runTest {
        val f = fixture(demo = false)
        f.vm.refresh()
        advanceUntilIdle()
        assertEquals(listOf(DtcEntry("P0301", false)), f.vm.uiState.value.dtcs)

        f.demo.value = true
        f.vm.refresh()
        advanceUntilIdle()

        assertTrue("the real list must not stay on the page during the demo", f.vm.uiState.value.dtcs.isEmpty())
    }

    @Test
    fun `the demo state follows the repository and starts with its current value`() = runTest {
        val f = fixture(demo = true)
        assertTrue("a page opened during the demo must not show the read UI for a frame", f.vm.demo.value)

        f.demo.value = false
        advanceUntilIdle()

        assertFalse(f.vm.demo.value)
    }

    @Test
    fun `counter-test - a real adapter reads and records as before`() = runTest {
        val f = fixture(demo = false)

        f.vm.refresh()
        advanceUntilIdle()

        coVerify(exactly = 1) { f.obd.readDtcs() }
        coVerify(exactly = 1) { f.historyRepo.record(listOf(DtcEntry("P0301", false)), any()) }
        assertFalse(f.vm.demo.value)
    }
}
