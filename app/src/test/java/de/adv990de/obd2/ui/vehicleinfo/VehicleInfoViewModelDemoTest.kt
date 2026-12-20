package de.adv990de.obd2.ui.vehicleinfo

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

/** In the demo the vehicle-info page reads no VIN (the page then says "not available in the demo"). */
@OptIn(ExperimentalCoroutinesApi::class)
class VehicleInfoViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private fun repo(demo: MutableStateFlow<Boolean>): ObdRepository = mockk {
        every { isConnectedFlow } returns MutableStateFlow(true)
        every { isDemo } answers { demo.value }
        every { isDemoFlow } returns demo
        coEvery { readVin() } returns "1HGBH41JXMN109186"
    }

    @Test
    fun `in the demo load reads no VIN and shows no value, no error, no spinner`() = runTest {
        val repo = repo(MutableStateFlow(true))
        val vm = VehicleInfoViewModel(repo)

        vm.load()
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.readVin() }
        assertEquals("", vm.vin.value)
        assertNull(vm.error.value)
        assertFalse(vm.isLoading.value)
    }

    @Test
    fun `the demo state follows the repository`() = runTest {
        val demo = MutableStateFlow(true)
        val vm = VehicleInfoViewModel(repo(demo))
        assertTrue(vm.demo.value)

        demo.value = false
        advanceUntilIdle()

        assertFalse(vm.demo.value)
    }

    @Test
    fun `counter-test - a real adapter reads the VIN`() = runTest {
        val repo = repo(MutableStateFlow(false))
        val vm = VehicleInfoViewModel(repo)

        vm.load()
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.readVin() }
        assertEquals("1HGBH41JXMN109186", vm.vin.value)
    }
}
