package de.adv990de.obd2.ui.freezeframe

import de.adv990de.obd2.data.ObdRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** In the demo the freeze-frame page reads nothing from the "vehicle" (the page then says "not available in the demo"). */
@OptIn(ExperimentalCoroutinesApi::class)
class FreezeFrameViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private fun repo(demo: MutableStateFlow<Boolean>, connected: Boolean = true): ObdRepository = mockk {
        every { isConnectedFlow } returns MutableStateFlow(connected)
        every { isDemo } answers { demo.value }
        every { isDemoFlow } returns demo
        coEvery { readFreezeFrame() } returns mapOf("RPM" to "1500")
    }

    @Test
    fun `in the demo load reads nothing and shows no data, no error, no spinner`() = runTest {
        val repo = repo(MutableStateFlow(true))
        val vm = FreezeFrameViewModel(repo)

        vm.load()
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.readFreezeFrame() }
        assertTrue(vm.data.value.isEmpty())
        assertNull(vm.error.value)
        assertFalse(vm.isLoading.value)
    }

    @Test
    fun `the demo state follows the repository`() = runTest {
        val demo = MutableStateFlow(true)
        val vm = FreezeFrameViewModel(repo(demo))
        assertTrue(vm.demo.value)

        demo.value = false
        advanceUntilIdle()

        assertFalse(vm.demo.value)
    }

    @Test
    fun `counter-test - a real adapter reads`() = runTest {
        val repo = repo(MutableStateFlow(false))
        val vm = FreezeFrameViewModel(repo)

        vm.load()
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.readFreezeFrame() }
        assertEquals(mapOf("RPM" to "1500"), vm.data.value)
    }
}
