package de.adv990de.obd2.ui.dashboard

import android.bluetooth.BluetoothAdapter
import android.content.Context
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.bluetooth.BluetoothPermissionChecker
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.fakeAppPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.Runs
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Der Koordinator ohne Bluetooth-Berechtigung (kein globales Tor mehr): ein Nutzer, der sie frueher abgelehnt hat und aktualisiert, mit einem gespeicherten Geraet, landet im Dashboard
 * ohne Versuch, ohne Fehlerband, ohne Absturz — und die Wiederverbindung tut ebenfalls nichts. Je Zeile ein Gegentest mit erteilter Berechtigung; Simulator und Demo brauchen sie nicht.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionCoordinatorPermissionTest {

    private val testDispatcher = StandardTestDispatcher()
    private val coordinatorScope = CoroutineScope(testDispatcher)

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }

    @After fun teardown() {
        coordinatorScope.cancel()
        Dispatchers.resetMain()
    }

    private val realDevice = ScannedDevice(device = null, type = BtType.CLASSIC, name = "TestAdapter")
    private val simulatorDevice = ScannedDevice(device = null, type = BtType.SIMULATOR, name = "OBD Sim")

    private class Rig(val repo: ObdRepository, val context: Context, val log: AppLogRepository, val events: MutableList<ConnectionEvent>, val coordinator: ConnectionCoordinator)

    private fun rig(permission: Boolean, saved: AppPreferences, lastConnected: ScannedDevice? = null): Rig {
        val connected = MutableStateFlow(false)
        val repo = mockk<ObdRepository> {
            every { isConnectedFlow } returns connected
            every { isDemo } returns false
            every { setReconnecting(any()) } just Runs
            every { lastConnectedDevice } returns MutableStateFlow(lastConnected)
            every { userDisconnectCount } returns MutableStateFlow(0)
            every { adapterInit } returns null
            coEvery { connectIfDisconnected(any()) } coAnswers { connected.value = true }
            coEvery { reconnect() } coAnswers { connected.value = true }
        }
        val context = mockk<Context>(relaxed = true)
        val log = mockk<AppLogRepository>(relaxed = true)
        val adapter = mockk<BluetoothAdapter> { every { isEnabled } returns true }
        val coordinator = ConnectionCoordinator(
            repo, saved, log, adapter,
            ObdServiceController(repo, saved, context, log, coordinatorScope),
            BluetoothPermissionChecker { permission },
        )
        val events = mutableListOf<ConnectionEvent>()
        coordinator.start(coordinatorScope, events::add)
        return Rig(repo, context, log, events, coordinator)
    }

    // --- Auto-Connect ---

    @Test
    fun `auto-connect without the Bluetooth permission does nothing - no attempt, no failure, no service, one info line`() = runTest {
        val r = rig(permission = false, saved = fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        coVerify(exactly = 0) { r.repo.connectIfDisconnected(any()) }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        assertEquals("kein Ereignis: kein Versuch, kein Failed, kein Fehlerband", emptyList<ConnectionEvent>(), r.events)
        coVerify { r.log.log(LogLevel.INFO, "Not auto-connecting to TestAdapter: Bluetooth permission missing") }
        coVerify(exactly = 0) { r.log.log(LogLevel.ERROR, any()) }
    }

    @Test
    fun `auto-connect with the Bluetooth permission still connects the saved device`() = runTest {
        val r = rig(permission = true, saved = fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        coVerify { r.repo.connectIfDisconnected(realDevice) }
        assertEquals(listOf(ConnectionEvent.Attempting(0, RECONNECT_ATTEMPT_COUNT), ConnectionEvent.Connected), r.events)
    }

    @Test
    fun `auto-connect without a saved device stays silent with and without the permission`() = runTest {
        val r = rig(permission = false, saved = fakeAppPreferences(lastDevice = null))

        advanceUntilIdle()

        assertEquals(emptyList<ConnectionEvent>(), r.events)
        coVerify(exactly = 0) { r.log.log(any(), any()) }
    }

    // --- Wiederverbindung ---

    @Test
    fun `a reconnect without the Bluetooth permission makes no attempt and ends cleanly - no failed, no service`() = runTest {
        val r = rig(permission = false, saved = fakeAppPreferences(lastDevice = null), lastConnected = realDevice)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify(exactly = 0) { r.repo.reconnect() }
        coVerify(exactly = 0) { r.repo.connectIfDisconnected(any()) }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        assertEquals("nur das Ende (sauber getrennt): kein Versuch, kein Failed", listOf<ConnectionEvent>(ConnectionEvent.Aborted), r.events)
        coVerify { r.log.log(LogLevel.INFO, "Not reconnecting: Bluetooth permission missing") }
        coVerify(exactly = 0) { r.log.log(LogLevel.ERROR, any()) }
    }

    @Test
    fun `a reconnect from a cold start without the permission also does nothing`() = runTest {
        val r = rig(permission = false, saved = fakeAppPreferences(lastDevice = realDevice), lastConnected = null)
        advanceUntilIdle()
        r.events.clear()

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify(exactly = 0) { r.repo.connectIfDisconnected(any()) }
        assertTrue("kein Failed: ${r.events}", r.events.none { it is ConnectionEvent.Failed || it is ConnectionEvent.Attempting })
    }

    @Test
    fun `a reconnect with the permission still reconnects`() = runTest {
        val r = rig(permission = true, saved = fakeAppPreferences(lastDevice = null), lastConnected = realDevice)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify { r.repo.reconnect() }
        assertEquals(ConnectionEvent.Connected, r.events.last())
    }

    @Test
    fun `the simulator needs no Bluetooth permission to reconnect`() = runTest {
        val r = rig(permission = false, saved = fakeAppPreferences(lastDevice = null), lastConnected = simulatorDevice)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify { r.repo.reconnect() }
        assertEquals(ConnectionEvent.Connected, r.events.last())
    }
}
