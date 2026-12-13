package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.fakeAppPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceReminderSettingsViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the switch is off by default`() = runTest {
        assertEquals(false, MaintenanceReminderSettingsViewModel(fakeAppPreferences()).enabled.value)
    }

    @Test
    fun `the stored switch is shown from the first moment`() = runTest {
        assertEquals(true, MaintenanceReminderSettingsViewModel(fakeAppPreferences(maintenanceRemindersEnabled = true)).enabled.value)
    }

    @Test
    fun `switching writes exactly the one key`() = runTest {
        val prefs = fakeAppPreferences()
        coEvery { prefs.setMaintenanceRemindersEnabled(any()) } returns Unit
        val vm = MaintenanceReminderSettingsViewModel(prefs)
        vm.setEnabled(true)
        advanceUntilIdle()
        coVerify(exactly = 1) { prefs.setMaintenanceRemindersEnabled(true) }
    }
}
