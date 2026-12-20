package de.adv990de.obd2.ui.settings

import android.content.Context
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.bluetooth.BluetoothDeviceScanner
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.ObdRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Die Demo ueber den Weg der Einstellungen: kein Vordergrunddienst, nichts wird als letztes Geraet gemerkt; ein echter Adapter tut beides weiter. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private class Rig(val vm: SettingsViewModel, val prefs: AppPreferences, val context: Context, val repo: ObdRepository)

    private fun rig(): Rig {
        val repo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        }
        val log = mockk<AppLogRepository>(relaxed = true)
        val context = mockk<Context>(relaxed = true)
        val scanner = mockk<BluetoothDeviceScanner> { every { bondedDevices(any()) } returns emptyList() }
        val vm = SettingsViewModel(
            scanner, repo, prefs, log,
            ObdServiceController(repo, prefs, context, log, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)),
        )
        return Rig(vm, prefs, context, repo)
    }

    @Test
    fun `connecting the demo neither starts the service nor remembers the device`() = runTest {
        val r = rig()

        r.vm.connect(ScannedDevice.demo("Demo"))
        advanceUntilIdle()

        coVerify(exactly = 1) { r.repo.connect(match { it.type == BtType.DEMO }) }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        coVerify(exactly = 0) { r.prefs.persistDevice(any()) }
        assertEquals("Demo", r.vm.uiState.value.connectedDevice)
    }

    @Test
    fun `connecting a real adapter starts the service and remembers the device`() = runTest {
        val r = rig()
        val real = ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327")

        r.vm.connect(real)
        advanceUntilIdle()

        verify { r.context.startForegroundService(any()) }
        coVerify(exactly = 1) { r.prefs.persistDevice(real) }
    }
}
