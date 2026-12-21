package de.adv990de.obd2.ui.settings

import android.content.Context
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.bluetooth.BluetoothDeviceScanner
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ConnectionFactory
import de.adv990de.obd2.bluetooth.ObdConnection
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.DtcParser
import de.adv990de.obd2.obd.ElmController
import de.adv990de.obd2.obd.InitResult
import de.adv990de.obd2.obd.PidParser
import de.adv990de.obd2.obd.model.ObdException
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
 * Die Demo ueber den Weg der Einstellungen: nur bei freiem Zustand startbar, kein Vordergrunddienst, nichts wird als letztes Geraet gemerkt; ein echter Adapter tut beides weiter und
 * beendet eine laufende Demo zuerst. Mit einem ECHTEN [ObdRepository] (Attrappe nur an der Verbindungsfabrik): ob die Demo "steht", entscheidet das Repository, nicht eine Attrappe.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private val real = ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327")

    private class Rig(
        val vm: SettingsViewModel,
        val prefs: AppPreferences,
        val context: Context,
        val repo: ObdRepository,
        val log: AppLogRepository,
        val controller: ObdServiceController,
        val factory: ConnectionFactory,
        /** Hält das Verbinden des echten Adapters an, bis der Test es freigibt (ein Verbindungsversuch "im Flug"). */
        val realConnectGate: CompletableDeferred<Unit>?,
    )

    private fun conn(gate: CompletableDeferred<Unit>? = null): ObdConnection = mockk {
        every { isConnected } returns true
        every { close() } just Runs
        val elm = mockk<ElmController>()
        coEvery { connect() } coAnswers { gate?.await(); elm }
        coEvery { elm.initialize() } returns InitResult("OK", 0)
        coEvery { elm.sendCommand(any()) } throws ObdException.NoData("x")
    }

    private fun rig(holdRealConnect: Boolean = false, lastDevice: ScannedDevice? = null, demoRunningBeforeTheViewModel: Boolean = false): Rig {
        val gate = if (holdRealConnect) CompletableDeferred<Unit>() else null
        val factory = mockk<ConnectionFactory> {
            every { create(match { it.type == BtType.DEMO }) } answers { conn() }
            every { create(match { it.type == BtType.CLASSIC }) } answers { conn(gate) }
        }
        val repo = ObdRepository(factory, mockk<PidParser>(), mockk<DtcParser>())
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { this@mockk.lastDevice } returns flowOf(lastDevice)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        }
        if (demoRunningBeforeTheViewModel) kotlinx.coroutines.runBlocking { repo.connect(ScannedDevice.demo("Demo")) }
        val log = mockk<AppLogRepository>(relaxed = true)
        val context = mockk<Context>(relaxed = true)
        val scanner = mockk<BluetoothDeviceScanner> { every { bondedDevices(any()) } returns emptyList() }
        val controller = ObdServiceController(repo, prefs, context, log, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))
        val vm = SettingsViewModel(scanner, repo, prefs, log, controller)
        return Rig(vm, prefs, context, repo, log, controller, factory, gate)
    }

    // --- Starten: nur bei freiem Zustand ---

    @Test
    fun `starting the demo with nothing connected connects it - no service, nothing remembered`() = runTest {
        val r = rig()

        r.vm.startDemo()
        advanceUntilIdle()

        assertTrue(r.repo.isDemo)
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        coVerify(exactly = 0) { r.prefs.persistDevice(any()) }
        assertEquals(false, r.controller.currentDemand.obd)
        assertTrue(r.vm.uiState.value.demoActive)
        assertNull(r.vm.uiState.value.demoBlock)
        assertEquals("Demo", r.vm.uiState.value.connectedDevice)
        assertEquals("DEMO", r.vm.uiState.value.connectedDeviceAddress)
        coVerify { r.log.log(LogLevel.INFO, "Demo started") }
    }

    @Test
    fun `connecting a demo device by connect takes the same road as startDemo`() = runTest {
        val r = rig()

        r.vm.connect(ScannedDevice.demo("Demo"))
        advanceUntilIdle()

        assertTrue(r.repo.isDemo)
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        coVerify(exactly = 0) { r.prefs.persistDevice(any()) }
    }

    @Test
    fun `starting the demo while a real adapter is connected does nothing - the vehicle stays connected`() = runTest {
        val r = rig()
        r.vm.connect(real)
        advanceUntilIdle()
        assertEquals(DemoBlock.Connected, r.vm.uiState.value.demoBlock)

        r.vm.startDemo()
        advanceUntilIdle()

        assertFalse(r.repo.isDemo)
        assertEquals(BtType.CLASSIC, r.repo.lastConnectedDevice.value?.type)
        assertTrue(r.repo.isConnectedFlow.value)
        verify(exactly = 0) { r.factory.create(match { it.type == BtType.DEMO }) }
        assertEquals(0, r.repo.userDisconnectCount.value) // nichts wurde getrennt
        assertFalse(r.vm.uiState.value.demoActive)
        assertEquals(true, r.controller.currentDemand.obd) // der echte Dienst-Bedarf bleibt
    }

    @Test
    fun `starting the demo while a connection is being established does nothing`() = runTest {
        val r = rig(holdRealConnect = true)
        r.vm.connect(real)
        runCurrent()
        assertEquals(DemoBlock.Connecting, r.vm.uiState.value.demoBlock)

        r.vm.startDemo()
        runCurrent()

        verify(exactly = 0) { r.factory.create(match { it.type == BtType.DEMO }) }
        r.realConnectGate!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(r.repo.isDemo) // der echte Adapter ist der, der steht
        assertEquals(BtType.CLASSIC, r.repo.lastConnectedDevice.value?.type)
    }

    @Test
    fun `starting the demo while a reconnect runs does nothing`() = runTest {
        val r = rig()
        r.repo.setReconnecting(true)
        runCurrent()
        assertEquals(DemoBlock.Reconnecting, r.vm.uiState.value.demoBlock)

        r.vm.startDemo()
        advanceUntilIdle()

        verify(exactly = 0) { r.factory.create(any()) }
        assertFalse(r.repo.isConnectedFlow.value)
    }

    @Test
    fun `a connection that appears between the check and the demo wins - the demo does not replace it`() = runTest {
        // Das Repository entscheidet unter dem Lock (connectIfDisconnected): hier schiebt sich ein echter Adapter zwischen die Pruefung des ViewModels und den Aufbau.
        val connected = MutableStateFlow(false)
        val repo = mockk<ObdRepository> {
            every { isConnectedFlow } returns connected
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connectIfDisconnected(any()) } coAnswers { connected.value = true } // "wer zuerst kommt": die Demo wird nicht aufgebaut
        }
        val prefs = mockk<AppPreferences> {
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val log = mockk<AppLogRepository>(relaxed = true)
        val vm = SettingsViewModel(
            mockk(), repo, prefs, log,
            ObdServiceController(repo, prefs, mockk(relaxed = true), log, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)),
        )

        vm.startDemo()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.demoActive)
        assertFalse(vm.uiState.value.isConnecting)
        coVerify { log.log(LogLevel.INFO, "Demo not started: another connection stands") }
    }

    @Test
    fun `the view model itself refuses the demo while connected - it does not even ask the repository`() = runTest {
        val repo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(true)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
        }
        val prefs = mockk<AppPreferences> {
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val log = mockk<AppLogRepository>(relaxed = true)
        val vm = SettingsViewModel(
            mockk(), repo, prefs, log,
            ObdServiceController(repo, prefs, mockk(relaxed = true), log, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)),
        )
        advanceUntilIdle()

        vm.startDemo()
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.connectIfDisconnected(any()) }
        coVerify(exactly = 0) { repo.connect(any()) }
        coVerify { log.log(LogLevel.INFO, "Demo not started: Connected") }
    }

    @Test
    fun `starting the demo twice runs it once`() = runTest {
        val r = rig()

        r.vm.startDemo()
        r.vm.startDemo()
        advanceUntilIdle()
        r.vm.startDemo()
        advanceUntilIdle()

        verify(exactly = 1) { r.factory.create(match { it.type == BtType.DEMO }) }
        assertTrue(r.repo.isDemo)
    }

    // --- Ein echter Adapter beendet die Demo ---

    @Test
    fun `choosing a real adapter while the demo runs ends the demo first and starts a real session with the service`() = runTest {
        val r = rig()
        r.vm.startDemo()
        advanceUntilIdle()
        assertTrue(r.repo.isDemo)
        val disconnectsBefore = r.repo.userDisconnectCount.value

        r.vm.connect(real)
        advanceUntilIdle()

        assertEquals(disconnectsBefore + 1, r.repo.userDisconnectCount.value) // die Demo wurde als Nutzer-Trennung beendet (keine Wiederverbindung)
        assertFalse(r.repo.isDemo)
        assertEquals(BtType.CLASSIC, r.repo.lastConnectedDevice.value?.type)
        assertTrue(r.repo.isConnectedFlow.value)
        verify(atLeast = 1) { r.context.startForegroundService(any()) }
        coVerify(exactly = 1) { r.prefs.persistDevice(real) }
        assertEquals(true, r.controller.currentDemand.obd)
        assertFalse(r.vm.uiState.value.demoActive)
        assertTrue(r.vm.uiState.value.isConnected)
        coVerify { r.log.log(LogLevel.INFO, "Demo ended: connecting to ELM327") }
    }

    @Test
    fun `connecting a real adapter without a demo does not end anything extra`() = runTest {
        val r = rig()

        r.vm.connect(real)
        advanceUntilIdle()

        assertEquals(0, r.repo.userDisconnectCount.value)
        verify(atLeast = 1) { r.context.startForegroundService(any()) }
        coVerify(exactly = 1) { r.prefs.persistDevice(real) }
    }

    // --- Beenden und der Dienst-Bedarf ---

    @Test
    fun `endDemo ends a running demo like a user disconnect`() = runTest {
        val r = rig()
        r.vm.startDemo()
        advanceUntilIdle()
        val disconnectsBefore = r.repo.userDisconnectCount.value

        r.vm.endDemo()
        advanceUntilIdle()

        assertFalse(r.repo.isDemo)
        assertFalse(r.repo.isConnectedFlow.value)
        assertEquals(disconnectsBefore + 1, r.repo.userDisconnectCount.value)
        assertFalse(r.vm.uiState.value.demoActive)
    }

    @Test
    fun `endDemo never disconnects a real adapter`() = runTest {
        // Die Zeile "Demo beenden" ist nur bei laufender Demo sichtbar; faellt der Zustand zwischen Anzeige und Tipp auf einen echten Adapter, darf der Tipp ihn nicht trennen.
        val r = rig()
        r.vm.connect(real)
        advanceUntilIdle()
        assertTrue(r.repo.isConnectedFlow.value)
        val disconnectsBefore = r.repo.userDisconnectCount.value

        r.vm.endDemo()
        advanceUntilIdle()

        assertTrue("the real adapter stays connected", r.repo.isConnectedFlow.value)
        assertEquals(disconnectsBefore, r.repo.userDisconnectCount.value)
        assertEquals(BtType.CLASSIC, r.repo.lastConnectedDevice.value?.type)
        assertEquals(true, r.controller.currentDemand.obd)
        coVerify(exactly = 0) { r.log.log(LogLevel.INFO, "Demo ended") }
    }

    @Test
    fun `disconnect ends a running demo - the repository forgets it and the demand stays off`() = runTest {
        val r = rig()
        r.vm.startDemo()
        advanceUntilIdle()

        r.vm.disconnect()
        advanceUntilIdle()

        assertFalse(r.repo.isDemo)
        assertFalse(r.repo.isConnectedFlow.value)
        assertNull(r.repo.lastConnectedDevice.value)
        assertEquals(false, r.controller.currentDemand.obd)
        assertFalse(r.vm.uiState.value.demoActive)
        assertNull(r.vm.uiState.value.connectedDevice)
        coVerify { r.log.log(LogLevel.INFO, "Demo ended") }
    }

    @Test
    fun `a demo after a real session leaves no service demand behind`() = runTest {
        val r = rig()
        r.vm.connect(real)
        advanceUntilIdle()
        assertEquals(true, r.controller.currentDemand.obd)
        r.vm.disconnect()
        advanceUntilIdle()
        assertEquals(false, r.controller.currentDemand.obd)

        r.vm.startDemo()
        advanceUntilIdle()

        assertTrue(r.repo.isDemo)
        assertEquals(false, r.controller.currentDemand.obd)
    }

    @Test
    fun `the state is derived - a demo that runs has no block, a connection blocks`() {
        assertNull(SettingsUiState().demoBlock)
        assertEquals(DemoBlock.Connected, SettingsUiState(isConnected = true).demoBlock)
        assertEquals(DemoBlock.Connecting, SettingsUiState(isConnecting = true).demoBlock)
        assertEquals(DemoBlock.Reconnecting, SettingsUiState(isReconnecting = true).demoBlock)
        assertNull(SettingsUiState(isConnected = true, demoActive = true).demoBlock)
    }

    // --- Die Demo ist nie das letzte echte Geraet ---

    private val lastReal = ScannedDevice(
        device = mockk<android.bluetooth.BluetoothDevice> { every { address } returns "AA:BB:CC:DD:EE:FF" },
        type = BtType.CLASSIC,
        name = "My ELM",
    )

    private fun assertDemoNamedNotTheLastAdapter(state: SettingsUiState) {
        assertEquals("DEMO", state.connectedDeviceAddress)
        assertEquals("Demo", state.connectedDevice)
        assertTrue("die Zeile des letzten echten Adapters gilt nicht als verbunden", lastReal.address != state.connectedDeviceAddress)
        assertEquals(lastReal.address, state.lastDeviceAddress) // das letzte Geraet bleibt gemerkt, nur nicht als "verbunden" markiert
    }

    @Test
    fun `a demo started from outside the view model does not mark the last real adapter as connected`() = runTest {
        val r = rig(lastDevice = lastReal)
        advanceUntilIdle()

        r.repo.connect(ScannedDevice.demo("Demo")) // z. B. der Willkommensbildschirm: nicht ueber dieses ViewModel
        advanceUntilIdle()

        assertTrue(r.vm.uiState.value.demoActive)
        assertDemoNamedNotTheLastAdapter(r.vm.uiState.value)
    }

    @Test
    fun `a view model created while the demo already runs does not mark the last real adapter as connected`() = runTest {
        val r = rig(lastDevice = lastReal, demoRunningBeforeTheViewModel = true)

        advanceUntilIdle()

        assertTrue(r.vm.uiState.value.demoActive)
        assertDemoNamedNotTheLastAdapter(r.vm.uiState.value)
    }

    @Test
    fun `an auto-connected real adapter is still named by the last device`() = runTest {
        val r = rig(lastDevice = lastReal)
        advanceUntilIdle()

        r.repo.connect(lastReal) // Auto-Reconnect: nicht ueber dieses ViewModel
        advanceUntilIdle()

        assertFalse(r.vm.uiState.value.demoActive)
        assertEquals("AA:BB:CC:DD:EE:FF", r.vm.uiState.value.connectedDeviceAddress)
        assertEquals("My ELM", r.vm.uiState.value.connectedDevice)
    }
}
