package de.adv990de.obd2.ui.settings

import android.content.Context
import de.adv990de.obd2.ObdForegroundService
import de.adv990de.obd2.R
import de.adv990de.obd2.bluetooth.BluetoothDeviceScanner
import de.adv990de.obd2.bluetooth.BluetoothException
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.obd.InitResult
import de.adv990de.obd2.ui.UiText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After  fun teardown() { Dispatchers.resetMain() }

    private fun makeVm(
        obdRepo: ObdRepository = mockk {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        },
        prefs: AppPreferences = mockk {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        },
        appLogRepository: AppLogRepository = mockk(relaxed = true),
        scanner: BluetoothDeviceScanner = mockk {
            every { bondedDevices(any()) } returns emptyList()
        },
        appContext: Context = mockk(relaxed = true)
    ) = SettingsViewModel(
        scanner, obdRepo, prefs, appLogRepository,
        de.adv990de.obd2.ObdServiceController(
            obdRepo, prefs, appContext, appLogRepository,
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined),
        ),
    )

    @Test
    fun `connect logs the adapter's answer to the reset in the connected line`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns InitResult("ELM327 v1.0", 940)
        }
        val appLog = mockk<AppLogRepository>(relaxed = true)
        val vm = makeVm(obdRepo, appLogRepository = appLog)

        vm.connect(device)
        advanceUntilIdle()

        coVerify { appLog.log(LogLevel.INFO, "Connected to ELM327 (ATZ: 'ELM327 v1.0', 940 ms)") }
    }

    @Test
    fun `connect persists device on success`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        }
        val vm = makeVm(prefs = prefs)

        vm.connect(device)
        advanceUntilIdle()

        coVerify { prefs.persistDevice(device) }
    }

    @Test
    fun `isConnecting is true during connect and false after success`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        // Use a real delay so the coroutine suspends at connect() and the intermediate
        // isConnecting=true state is observable via runCurrent().
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } coAnswers { kotlinx.coroutines.delay(10) }
            every { adapterInit } returns null
        }
        val vm = makeVm(obdRepo = obdRepo)

        vm.connect(device)
        runCurrent()  // runs up to delay(10) — connect() is suspended, isConnecting still true
        assertTrue(vm.uiState.value.isConnecting)

        advanceUntilIdle()
        assertFalse(vm.uiState.value.isConnecting)
        assertEquals("ELM327", vm.uiState.value.connectedDevice)
    }

    @Test
    fun `error state set and isConnecting cleared when connect throws`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws Exception("connection refused")
        }
        val vm = makeVm(obdRepo = obdRepo)

        vm.connect(device)
        advanceUntilIdle()

        assertNull(vm.uiState.value.connectedDevice)
        assertTrue(!vm.uiState.value.isConnecting)
        assertNotNull(vm.uiState.value.error)
        assertEquals(UiText.DynamicString("connection refused"), vm.uiState.value.error)
    }

    @Test
    fun `a failed connect shows the localized reason, not the raw English exception text`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws BluetoothException.ConnectionFailed("read failed, socket might closed")
        }
        val vm = makeVm(obdRepo = obdRepo)

        vm.connect(device)
        advanceUntilIdle()

        assertEquals(UiText.StringResource(R.string.obd_err_connection_failed), vm.uiState.value.error)
    }

    @Test
    fun `a failed connect whose exception has no message still shows an error`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws RuntimeException()
        }
        val vm = makeVm(obdRepo = obdRepo)

        vm.connect(device)
        advanceUntilIdle()

        assertNotNull("ohne Meldung blieb der Fehlschlag bisher unsichtbar", vm.uiState.value.error)
        assertFalse(vm.uiState.value.isConnecting)
    }

    @Test
    fun `connectedDevice cleared when isConnectedFlow emits false`() = runTest {
        val isConnectedFlow = MutableStateFlow(false)
        val btDevice = mockk<android.bluetooth.BluetoothDevice> { every { address } returns "AA:BB:CC:DD:EE:FF" }
        val device = mockk<ScannedDevice> {
            every { type } returns BtType.CLASSIC
            every { name } returns "ELM327"
            every { device } returns btDevice
            every { address } returns "AA:BB:CC:DD:EE:FF"
        }
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        }
        // Prefs must return the device so the isConnectedFlow(true) handler can read its name
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(device)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val vm = makeVm(obdRepo = obdRepo, prefs = prefs)

        isConnectedFlow.value = true
        advanceUntilIdle()
        assertEquals("ELM327", vm.uiState.value.connectedDevice)

        isConnectedFlow.value = false
        advanceUntilIdle()
        assertNull(vm.uiState.value.connectedDevice)
    }

    @Test
    fun `connectedDevice set directly by connect(), DataStore read skipped while isConnecting`() = runTest {
        // Verifies the !isConnecting guard: when connect() is in progress (isConnecting=true),
        // the isConnectedFlow collector must NOT overwrite connectedDevice with the DataStore value.
        val isConnectedFlow = MutableStateFlow(false)
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } coAnswers {
                // Emit true while isConnecting is still true (connect hasn't returned yet).
                isConnectedFlow.value = true
                // yield() lets the collector coroutine run before connect() returns, so it sees
                // isConnecting=true and skips the DataStore read. Without this, connect() would
                // complete and set isConnecting=false before the collector fires.
                kotlinx.coroutines.yield()
            }
            every { adapterInit } returns null
        }
        // DataStore returns null — without the guard this would clear connectedDevice
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        }
        val vm = makeVm(obdRepo = obdRepo, prefs = prefs)

        vm.connect(device)
        advanceUntilIdle()

        // connectedDevice must be "ELM327" (set directly in connect()), not null (from DataStore)
        assertEquals("ELM327", vm.uiState.value.connectedDevice)
    }

    @Test
    fun `connectedDevice set and isConnecting cleared even when persistDevice fails`() = runTest {
        // Verifies best-effort semantics: a DataStore write failure must not block the
        // connected state — connectedDevice and isConnecting should reflect the successful connect.
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } throws Exception("disk full")
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
        }
        val vm = makeVm(prefs = prefs)

        vm.connect(device)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isConnecting)
        assertEquals("ELM327", vm.uiState.value.connectedDevice)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `connectedDevice backfilled when lastDevice loads after auto-reconnect`() = runTest {
        // Verifies the backfill path: auto-reconnect establishes connection (isConnectedFlow=true)
        // before lastDevice.collect has populated lastDeviceName. When lastDevice emits later,
        // connectedDevice must be set retroactively.
        val isConnectedFlow = MutableStateFlow(false)
        val btDevice = mockk<android.bluetooth.BluetoothDevice> { every { address } returns "AA:BB:CC:DD:EE:FF" }
        val device = mockk<ScannedDevice> {
            every { type } returns BtType.CLASSIC
            every { name } returns "ELM327"
            every { this@mockk.device } returns btDevice
            every { address } returns "AA:BB:CC:DD:EE:FF"
        }
        val lastDeviceFlow = MutableStateFlow<ScannedDevice?>(null)
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns lastDeviceFlow
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val vm = makeVm(obdRepo = obdRepo, prefs = prefs)

        // Auto-reconnect fires: connected=true but lastDevice still null
        isConnectedFlow.value = true
        advanceUntilIdle()
        assertNull(vm.uiState.value.connectedDevice)

        // DataStore finishes loading the last device
        lastDeviceFlow.value = device
        advanceUntilIdle()

        assertEquals("ELM327", vm.uiState.value.connectedDevice)
    }

    @Test
    fun `connectedDevice stays null on auto-reconnect when DataStore is empty after persistDevice failure`() = runTest {
        // Verifies the backfill path when persistDevice previously failed: DataStore has nothing,
        // so lastDevice emits null. The backfill must set connectedDevice to null (not crash),
        // documenting that the UI will show no device name in this edge case.
        val isConnectedFlow = MutableStateFlow(false)
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            // Empty DataStore — simulates state when persistDevice previously threw
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val vm = makeVm(obdRepo = obdRepo, prefs = prefs)

        // Auto-reconnect fires: isConnecting=false, no manual connect was initiated
        isConnectedFlow.value = true
        advanceUntilIdle()

        // Backfill runs: device is null → connectedDevice stays null
        assertNull(vm.uiState.value.connectedDevice)
    }

    @Test
    fun `disconnect is the USER disconnect - it tells the repository so a running reconnect stops`() = runTest {
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
            coEvery { disconnectByUser() } just Runs
        }
        val vm = makeVm(obdRepo = obdRepo)

        vm.disconnect()
        advanceUntilIdle()

        coVerify { obdRepo.disconnectByUser() }
    }

    @Test
    fun `lastDeviceAddress populated from AppPreferences`() = runTest {
        val btDevice = mockk<android.bluetooth.BluetoothDevice> {
            every { address } returns "AA:BB:CC:DD:EE:FF"
        }
        val scanned = mockk<de.adv990de.obd2.bluetooth.ScannedDevice> {
            every { device } returns btDevice
            every { name } returns "ELM"
            every { type } returns de.adv990de.obd2.bluetooth.BtType.CLASSIC
            every { address } returns "AA:BB:CC:DD:EE:FF"
        }
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(scanned)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val vm = makeVm(prefs = prefs)
        advanceUntilIdle()

        assertEquals("AA:BB:CC:DD:EE:FF", vm.uiState.value.lastDeviceAddress)
    }

    @Test
    fun `connect starts foreground service on success`() = runTest {
        val ctx = mockk<Context>(relaxed = true)
        val vm = makeVm(appContext = ctx)
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        vm.connect(device)
        advanceUntilIdle()
        // In Android unit test stubs the Intent constructor is a no-op, so we cannot inspect
        // intent properties — verify that the call happened at all (not on failure path).
        verify { ctx.startForegroundService(any()) }
    }

    @Test
    fun `connect does not start foreground service on failure`() = runTest {
        val ctx = mockk<Context>(relaxed = true)
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws Exception("connection refused")
        }
        val vm = makeVm(obdRepo = obdRepo, appContext = ctx)
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        vm.connect(device)
        advanceUntilIdle()
        verify(exactly = 0) { ctx.startForegroundService(any()) }
    }

    @Test
    fun `a manual connect stays connected and shows no error when Android refuses the foreground service (B4)`() = runTest {
        val ctx = mockk<Context>(relaxed = true) {
            every { startForegroundService(any()) } throws IllegalStateException("startForegroundService() not allowed")
        }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
        }
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327"; every { address } returns "AA:BB:CC:DD:EE:FF" }
        val vm = makeVm(obdRepo = obdRepo, appContext = ctx)

        vm.connect(device)
        advanceUntilIdle()

        assertEquals("ELM327", vm.uiState.value.connectedDevice)
        assertNull("die Verbindung steht — der abgelehnte Dienst ist kein Verbindungsfehler", vm.uiState.value.error)
        assertFalse(vm.uiState.value.isConnecting)
    }

    @Test
    fun `disconnect stops foreground service`() = runTest {
        val ctx = mockk<Context>(relaxed = true)
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } just Runs
            every { adapterInit } returns null
            coEvery { disconnectByUser() } just Runs
        }
        val vm = makeVm(obdRepo = obdRepo, appContext = ctx)
        vm.disconnect()
        advanceUntilIdle()
        // In Android unit test stubs the Intent constructor is a no-op, so we cannot inspect
        // intent properties — verify that the call happened at all.
        verify { ctx.stopService(any()) }
    }

    @Test
    fun `loadDevices yields an empty list and an error when the Bluetooth permission is denied`() = runTest {
        val scanner = mockk<BluetoothDeviceScanner> {
            every { bondedDevices(any()) } throws BluetoothException.PermissionDenied("BLUETOOTH_CONNECT")
        }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()

        vm.loadDevices()

        assertTrue(vm.uiState.value.bondedDevices.isEmpty())
        assertEquals(
            "Der Nutzer soll erfahren, warum keine Geraete erscheinen",
            UiText.StringResource(R.string.obd_err_bluetooth_permission),
            vm.uiState.value.error,
        )
    }

    @Test
    fun `loadDevices survives a SecurityException from the scanner`() = runTest {
        val scanner = mockk<BluetoothDeviceScanner> {
            every { bondedDevices(any()) } throws SecurityException("permission revoked")
        }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()

        vm.loadDevices()

        assertTrue(vm.uiState.value.bondedDevices.isEmpty())
        assertEquals(UiText.StringResource(R.string.obd_err_bluetooth), vm.uiState.value.error)
    }

    @Test
    fun `loadDevices assigns scanner's bondedDevices result to state on success`() = runTest {
        val devices = listOf(
            ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327 v1.5"),
            ScannedDevice(device = null, type = BtType.SIMULATOR, name = "OBD Sim")
        )
        val scanner = mockk<BluetoothDeviceScanner> {
            every { bondedDevices(any()) } returns devices
        }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()

        vm.loadDevices()

        assertEquals(devices, vm.uiState.value.bondedDevices)
        assertNull(vm.uiState.value.error)
    }

    // --- veralteter Fehlertext (QS SCR, 2026-10-12): ein Fehler gilt nur, solange seine Ursache besteht ------------------

    @Test
    fun `a device list error goes away when the list loads again - the permission was granted meanwhile`() = runTest {
        val devices = listOf(ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327"))
        var permissionGranted = false
        val scanner = mockk<BluetoothDeviceScanner> {
            every { bondedDevices(any()) } answers {
                if (permissionGranted) devices else throw BluetoothException.PermissionDenied("BLUETOOTH_CONNECT")
            }
        }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()
        vm.loadDevices()
        assertNotNull("precondition: the denied permission is reported", vm.uiState.value.error)

        permissionGranted = true
        vm.loadDevices()

        assertNull("the cause is gone, so is the message", vm.uiState.value.error)
        assertEquals(devices, vm.uiState.value.bondedDevices)
    }

    @Test
    fun `a failed connect stays visible when the device list is reloaded - only its own cause clears it`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws Exception("connection refused")
        }
        val vm = makeVm(obdRepo = obdRepo)
        vm.connect(device)
        advanceUntilIdle()
        assertNotNull("precondition", vm.uiState.value.error)

        vm.loadDevices() // default scanner: an empty list, no failure

        assertEquals(UiText.DynamicString("connection refused"), vm.uiState.value.error)
    }

    @Test
    fun `a failed connect is cleared when the connection comes up on another path - the dashboard reconnects`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val isConnectedFlow = MutableStateFlow(false)
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
            coEvery { connect(any()) } throws Exception("connection refused")
        }
        val vm = makeVm(obdRepo = obdRepo)
        vm.connect(device)
        advanceUntilIdle()
        assertNotNull("precondition", vm.uiState.value.error)

        isConnectedFlow.value = true // the ConnectionCoordinator's reconnect, not this screen's connect()
        advanceUntilIdle()

        assertNull("the connection stands, an old 'connect failed' must not stay on screen", vm.uiState.value.error)
    }

    @Test
    fun `a device list error is not cleared by a connection coming up - the permission is still missing`() = runTest {
        val isConnectedFlow = MutableStateFlow(false)
        val obdRepo = mockk<ObdRepository> {
            every { this@mockk.isConnectedFlow } returns isConnectedFlow
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            every { lastConnectedDevice } returns MutableStateFlow(null)
        }
        val scanner = mockk<BluetoothDeviceScanner> {
            every { bondedDevices(any()) } throws BluetoothException.PermissionDenied("BLUETOOTH_CONNECT")
        }
        val vm = makeVm(obdRepo = obdRepo, scanner = scanner)
        advanceUntilIdle()
        vm.loadDevices()
        assertNotNull("precondition", vm.uiState.value.error)

        isConnectedFlow.value = true
        advanceUntilIdle()

        assertEquals(UiText.StringResource(R.string.obd_err_bluetooth_permission), vm.uiState.value.error)
    }

    @Test
    fun `toggleShowAllBtDevices flips false to true and persists`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
            coEvery { setShowAllBtDevices(any()) } just Runs
        }
        val vm = makeVm(prefs = prefs)
        advanceUntilIdle()
        assertFalse(vm.showAllBtDevices.value)

        vm.toggleShowAllBtDevices()
        advanceUntilIdle()

        coVerify { prefs.setShowAllBtDevices(true) }
    }

    @Test
    fun `toggleShowAllBtDevices flips true to false and persists`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(true)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            every { useGpsSpeed } returns flowOf(false)
            coEvery { setShowAllBtDevices(any()) } just Runs
        }
        val vm = makeVm(prefs = prefs)
        advanceUntilIdle()
        assertTrue(vm.showAllBtDevices.value)

        vm.toggleShowAllBtDevices()
        advanceUntilIdle()

        coVerify { prefs.setShowAllBtDevices(false) }
    }

    @Test
    fun `obdWatchdogTimeoutSeconds reflects the value from AppPreferences`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { useGpsSpeed } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(60)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
        }
        val vm = makeVm(prefs = prefs)

        // obdWatchdogTimeoutSeconds is stateIn'd with WhileSubscribed(5_000) (matches
        // GearSettingsViewModel's convention, unlike this file's own Eagerly-based
        // showAllBtDevices) — the upstream flow is only collected while a subscriber is
        // attached, so .value stays at the seeded default until something collects it. Same
        // pattern as GearSettingsViewModelTest's WhileSubscribed-backed fields.
        val job = launch { vm.obdWatchdogTimeoutSeconds.collect {} }
        advanceUntilIdle()
        job.cancel()

        assertEquals(60, vm.obdWatchdogTimeoutSeconds.value)
    }

    @Test
    fun `setObdWatchdogTimeoutSeconds persists the new value`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { useGpsSpeed } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            coEvery { setObdWatchdogTimeoutSeconds(any()) } just Runs
        }
        val vm = makeVm(prefs = prefs)
        advanceUntilIdle()

        vm.setObdWatchdogTimeoutSeconds(60)
        advanceUntilIdle()

        coVerify { prefs.setObdWatchdogTimeoutSeconds(60) }
    }

    @Test
    fun `reconnectBaseDelaySeconds reflects the value from AppPreferences`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { useGpsSpeed } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(10)
        }
        val vm = makeVm(prefs = prefs)

        // Same WhileSubscribed(5_000) convention as obdWatchdogTimeoutSeconds above.
        val job = launch { vm.reconnectBaseDelaySeconds.collect {} }
        advanceUntilIdle()
        job.cancel()

        assertEquals(10, vm.reconnectBaseDelaySeconds.value)
    }

    @Test
    fun `setReconnectBaseDelaySeconds persists the new value`() = runTest {
        val prefs = mockk<AppPreferences> {
            coEvery { persistDevice(any()) } just Runs
            every { lastDevice } returns flowOf(null)
            every { showAllBtDevices } returns flowOf(false)
            every { useGpsSpeed } returns flowOf(false)
            every { obdWatchdogTimeoutSeconds } returns flowOf(AppPreferences.DEFAULT_OBD_WATCHDOG_TIMEOUT_SECONDS)
            every { reconnectBaseDelaySeconds } returns flowOf(AppPreferences.DEFAULT_RECONNECT_BASE_DELAY_SECONDS)
            coEvery { setReconnectBaseDelaySeconds(any()) } just Runs
        }
        val vm = makeVm(prefs = prefs)
        advanceUntilIdle()

        vm.setReconnectBaseDelaySeconds(10)
        advanceUntilIdle()

        coVerify { prefs.setReconnectBaseDelaySeconds(10) }
    }

    // --- ohne Bluetooth-Berechtigung: keine Fehlermeldung, die Zeile "Berechtigung erteilen" traegt die Botschaft ------------

    private fun failingScanner() = mockk<BluetoothDeviceScanner> {
        every { bondedDevices(any()) } throws BluetoothException.PermissionDenied("BLUETOOTH_CONNECT")
    }

    @Test
    fun `without the Bluetooth permission the scanner is not asked - empty list, no error, the category does not say failed`() = runTest {
        val scanner = failingScanner()
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()

        vm.loadDevices(bluetoothGranted = false)

        verify(exactly = 0) { scanner.bondedDevices(any()) }
        assertTrue(vm.uiState.value.bondedDevices.isEmpty())
        assertNull("kein Fehlertext: der Hinweis mit dem Knopf sagt es", vm.uiState.value.error)
        val facts = SettingsFacts(
            connectedDeviceName = null, isConnecting = false, hasConnectionError = vm.uiState.value.error != null,
            theme = AppPreferences.THEME_SYSTEM, useImperial = false, enabledAlarmCount = 0, logOnlyDtc = false, rangeFullKm = 0, versionName = "1",
        )
        assertEquals(R.string.settings_summary_not_connected, categorySummary(SettingsCategory.Connection, facts).res)
    }

    @Test
    fun `a device list error from an earlier read goes away when the permission is missing - the prompt takes over`() = runTest {
        val vm = makeVm(scanner = failingScanner())
        advanceUntilIdle()
        vm.loadDevices()
        assertNotNull("precondition: the race after the check is still reported", vm.uiState.value.error)

        vm.loadDevices(bluetoothGranted = false)

        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `a failed connect is not cleared by loading without the permission`() = runTest {
        val device = mockk<ScannedDevice> { every { type } returns BtType.CLASSIC; every { name } returns "ELM327" }
        val obdRepo = mockk<ObdRepository> {
            every { isConnectedFlow } returns MutableStateFlow(false)
            every { reconnecting } returns MutableStateFlow(false)
            every { isDemo } returns false
            coEvery { connect(any()) } throws Exception("connection refused")
        }
        val vm = makeVm(obdRepo = obdRepo)
        vm.connect(device)
        advanceUntilIdle()
        assertNotNull("precondition", vm.uiState.value.error)

        vm.loadDevices(bluetoothGranted = false)

        assertEquals(UiText.DynamicString("connection refused"), vm.uiState.value.error)
    }

    @Test
    fun `a list read earlier is cleared when the permission is missing - no stale devices to tap`() = runTest {
        val devices = listOf(ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327"))
        val scanner = mockk<BluetoothDeviceScanner> { every { bondedDevices(any()) } returns devices }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()
        vm.loadDevices()
        assertEquals("precondition", devices, vm.uiState.value.bondedDevices)

        vm.loadDevices(bluetoothGranted = false)

        assertTrue(vm.uiState.value.bondedDevices.isEmpty())
    }

    @Test
    fun `after the grant the list loads`() = runTest {
        val devices = listOf(ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM327"))
        val scanner = mockk<BluetoothDeviceScanner> { every { bondedDevices(any()) } returns devices }
        val vm = makeVm(scanner = scanner)
        advanceUntilIdle()
        vm.loadDevices(bluetoothGranted = false)
        assertTrue(vm.uiState.value.bondedDevices.isEmpty())

        vm.loadDevices(bluetoothGranted = true)

        assertEquals(devices, vm.uiState.value.bondedDevices)
        assertNull(vm.uiState.value.error)
    }
}
