package de.adv990de.obd2.ui.dashboard

import android.bluetooth.BluetoothAdapter
import android.content.Context
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.R
import de.adv990de.obd2.bluetooth.BluetoothPermissionChecker
import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.data.AppLogRepository
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.LogLevel
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.ui.UiText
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Der Koordinator und die Demo: eine verlorene Demo wird nie neu verbunden (kein `reconnect()`, kein Dienst, kein `Connected`, kein `Failed`), ein Verbindungsaufbau
 * einer Demo startet keinen Vordergrunddienst, ein `reconnect()`, das ohne Verbindung zurueckkehrt, ist kein Erfolg — und das Neuverbinden meldet sich im Repository an
 * ([ObdRepository.setReconnecting]), auch bei Abbruch und Ausnahme. Je Zeile ein Gegentest mit einem echten Adapter.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionCoordinatorDemoTest {

    private val testDispatcher = StandardTestDispatcher()
    private val coordinatorScope = CoroutineScope(testDispatcher)

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }

    @After fun teardown() {
        coordinatorScope.cancel()
        Dispatchers.resetMain()
    }

    private val demoDevice = ScannedDevice.demo("Demo")
    private val realDevice = ScannedDevice(device = null, type = BtType.CLASSIC, name = "TestAdapter")

    /** Die Zustaende, die ein Test von aussen steuert; `reconnectingCalls` merkt sich jeden Aufruf von `setReconnecting`. */
    private class Repo(
        val connected: MutableStateFlow<Boolean>,
        val lastConnected: MutableStateFlow<ScannedDevice?>,
        val reconnectingCalls: MutableList<Boolean>,
        val mock: ObdRepository,
    )

    private fun makeRepo(lastConnected: ScannedDevice? = null, isDemo: Boolean = false): Repo {
        val connected = MutableStateFlow(false)
        val last = MutableStateFlow(lastConnected)
        val calls = mutableListOf<Boolean>()
        val mock = mockk<ObdRepository> {
            every { isConnectedFlow } returns connected
            every { lastConnectedDevice } returns last
            every { userDisconnectCount } returns MutableStateFlow(0)
            every { adapterInit } returns null
            every { this@mockk.isDemo } returns isDemo
            every { setReconnecting(any()) } answers { calls += firstArg<Boolean>() }
        }
        return Repo(connected, last, calls, mock)
    }

    private fun makeAdapter(): BluetoothAdapter = mockk { every { isEnabled } returns true }

    private class Rig(val coordinator: ConnectionCoordinator, val context: Context, val log: AppLogRepository, val events: MutableList<ConnectionEvent>)

    private fun rig(repo: Repo, prefs: AppPreferences = fakeAppPreferences(lastDevice = null)): Rig {
        val context = mockk<Context>(relaxed = true)
        val log = mockk<AppLogRepository>(relaxed = true)
        val coordinator = ConnectionCoordinator(
            repo.mock, prefs, log, makeAdapter(),
            ObdServiceController(repo.mock, prefs, context, log, coordinatorScope),
            BluetoothPermissionChecker { true },
        )
        val events = mutableListOf<ConnectionEvent>()
        coordinator.start(coordinatorScope, events::add)
        return Rig(coordinator, context, log, events)
    }

    // --- eine verlorene Demo wird nicht neu verbunden ---

    @Test
    fun `a lost demo is not reconnected - no reconnect, no service, no connected, no failed`() = runTest {
        val repo = makeRepo(lastConnected = demoDevice)
        coEvery { repo.mock.reconnect() } coAnswers { repo.connected.value = true }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.mock.reconnect() }
        coVerify(exactly = 0) { repo.mock.connectIfDisconnected(any()) }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        // Nur das Ende ("sauber getrennt"): weder Versuch noch Connected noch Failed. Ohne dieses Ende bliebe die Oberflaeche nach dem Verlust bei "verbindet neu" stehen.
        assertEquals(listOf<ConnectionEvent>(ConnectionEvent.Aborted), r.events)
        coVerify { r.log.log(LogLevel.INFO, "Demo ended, not reconnecting") }
    }

    @Test
    fun `a demo lost during the wait of an attempt ends the round at the next attempt`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        coEvery { repo.mock.reconnect() } coAnswers { repo.connected.value = true }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceTimeBy(1_000); runCurrent()
        // Waehrend der Wartezeit des ersten Versuchs wird die Demo das letzte Geraet (der Nutzer startet sie) — der Versuch darf sie nicht anfassen.
        repo.lastConnected.value = demoDevice
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.mock.reconnect() }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
        assertTrue("kein Connected, kein Failed: ${r.events}", r.events.none { it is ConnectionEvent.Connected || it is ConnectionEvent.Failed })
        assertEquals("die Runde endet sauber: der Spinner verschwindet", ConnectionEvent.Aborted, r.events.last())
    }

    @Test
    fun `a lost real adapter is still reconnected and starts the service`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        coEvery { repo.mock.reconnect() } coAnswers { repo.connected.value = true }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.mock.reconnect() }
        verify { r.context.startForegroundService(any()) }
        assertEquals(ConnectionEvent.Connected, r.events.last())
    }

    // --- ein reconnect() ohne Verbindung ist kein Erfolg ---

    @Test
    fun `a reconnect that returns without a connection is not reported as success`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        coEvery { repo.mock.reconnect() } just Runs     // kehrt zurueck, die Verbindung steht nicht
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        verify(exactly = 0) { r.context.startForegroundService(any()) }
        assertTrue("kein Connected: ${r.events}", r.events.none { it is ConnectionEvent.Connected })
        coVerify(exactly = RECONNECT_ATTEMPT_COUNT) { repo.mock.reconnect() }
        assertEquals(ConnectionEvent.Failed(UiText.StringResource(R.string.err_reconnect_fail)), r.events.last())
    }

    @Test
    fun `a reconnect that is a no-op because someone else connected meanwhile is still the success it was`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        val gate = CompletableDeferred<Unit>()
        // reconnect() steht im Lock hinter einer manuellen Verbindung an und baut selbst nichts: es kehrt zurueck, nachdem die andere fertig ist.
        coEvery { repo.mock.reconnect() } coAnswers { gate.await() }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceTimeBy(3_001); runCurrent()                  // der Versuch haengt in reconnect()
        repo.connected.value = true                         // die manuelle Verbindung (andere Quelle) wird fertig
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(ConnectionEvent.Connected, r.events.last())
        coVerify(exactly = 1) { repo.mock.reconnect() }
    }

    @Test
    fun `a trigger that arrives while a demo is connected and running ends nothing`() = runTest {
        // Zwei Stellen melden denselben Verlust; der zweite Ausloeser kommt, nachdem der Nutzer die Demo gestartet hat.
        val repo = makeRepo(lastConnected = demoDevice)
        repo.connected.value = true
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        assertEquals("kein Ereignis (kein Aborted: die Demo laeuft)", emptyList<ConnectionEvent>(), r.events)
        coVerify(exactly = 0) { r.log.log(LogLevel.INFO, "Demo ended, not reconnecting") }
        coVerify(exactly = 0) { repo.mock.reconnect() }
    }

    // --- Dienst bei einer Demo ---

    @Test
    fun `guard - auto-connect of a persisted classic device that the repository reports as demo does not start the service`() = runTest {
        val repo = makeRepo(isDemo = true)
        coEvery { repo.mock.connectIfDisconnected(realDevice) } just Runs
        val r = rig(repo, fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        verify(exactly = 0) { r.context.startForegroundService(any()) }
        assertEquals(ConnectionEvent.Connected, r.events.last())
    }

    @Test
    fun `auto-connect to a real adapter starts the service`() = runTest {
        val repo = makeRepo(isDemo = false)
        coEvery { repo.mock.connectIfDisconnected(realDevice) } just Runs
        val r = rig(repo, fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        verify { r.context.startForegroundService(any()) }
    }

    @Test
    fun `guard - a cold-launch reconnect of a persisted classic device that the repository reports as demo does not start the service`() = runTest {
        val repo = makeRepo(isDemo = true)
        var calls = 0
        // Der Auto-Connect scheitert; die Schleife liest das Geraet beim Kaltstart aus dem DataStore und verbindet beim zweiten Aufruf.
        coEvery { repo.mock.connectIfDisconnected(realDevice) } coAnswers {
            if (calls++ == 0) throw IllegalStateException("adapter busy") else repo.connected.value = true
        }
        val r = rig(repo, fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        assertEquals("die Schleife hat verbunden", ConnectionEvent.Connected, r.events.last())
        verify(exactly = 0) { r.context.startForegroundService(any()) }
    }

    // --- setReconnecting ---

    @Test
    fun `a reconnect round announces itself to the repository and ends the announcement`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        coEvery { repo.mock.reconnect() } coAnswers { repo.connected.value = true }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        assertEquals(listOf(true, false), repo.reconnectingCalls)
    }

    @Test
    fun `a failing round still ends the announcement`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        coEvery { repo.mock.reconnect() } throws IllegalStateException("still gone")
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        assertEquals(listOf(true, false), repo.reconnectingCalls)
    }

    @Test
    fun `a cancelled round still ends the announcement`() = runTest {
        val repo = makeRepo(lastConnected = realDevice)
        val gate = CompletableDeferred<Unit>()
        coEvery { repo.mock.reconnect() } coAnswers { gate.await() }
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceTimeBy(3_001); runCurrent()                  // der Versuch haengt in reconnect()
        assertEquals("die Runde laeuft: angemeldet", listOf(true), repo.reconnectingCalls)
        coordinatorScope.cancel()
        advanceUntilIdle()

        assertEquals(listOf(true, false), repo.reconnectingCalls)
    }

    @Test
    fun `a demo round that is skipped never announces a reconnect`() = runTest {
        val repo = makeRepo(lastConnected = demoDevice)
        val r = rig(repo)

        r.coordinator.requestReconnect()
        advanceUntilIdle()

        assertEquals(emptyList<Boolean>(), repo.reconnectingCalls)
    }

    @Test
    fun `an auto-connect announces itself too and ends the announcement`() = runTest {
        val repo = makeRepo()
        coEvery { repo.mock.connectIfDisconnected(realDevice) } just Runs
        rig(repo, fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        assertEquals(listOf(true, false), repo.reconnectingCalls)
    }

    @Test
    fun `a failed auto-connect ends its announcement before the loop starts its own`() = runTest {
        val repo = makeRepo()
        coEvery { repo.mock.connectIfDisconnected(realDevice) } throws IllegalStateException("adapter busy")
        // Das Geraet der letzten Verbindung steht nicht im Speicher: die Schleife liest es aus dem DataStore (connectIfDisconnected scheitert dort ebenso, dann der Abbruch)
        rig(repo, fakeAppPreferences(lastDevice = realDevice))

        advanceUntilIdle()

        // Auto-Connect: an, aus; danach je Runde der Schleife an, aus (die Schleife scheitert fuenfmal und endet) — immer paarweise, nie ein "an" ohne "aus".
        assertTrue("paarweise: ${repo.reconnectingCalls}", repo.reconnectingCalls.chunked(2).all { it == listOf(true, false) })
        assertEquals(false, repo.reconnectingCalls.last())
    }

    // --- "Demo beenden" (Band) ---

    @Test
    fun `ending the demo by the user disconnects as a user wish and takes the service demand off`() = runTest {
        val repo = makeRepo(lastConnected = demoDevice, isDemo = true)
        coEvery { repo.mock.disconnectByUser() } coAnswers { repo.connected.value = false }
        val r = rig(repo)

        r.coordinator.endDemoByUser()
        advanceUntilIdle()

        coVerify(exactly = 1) { repo.mock.disconnectByUser() }
        coVerify { r.log.log(LogLevel.INFO, "Demo ended") }
        verify(exactly = 0) { r.context.startForegroundService(any()) }
    }

    @Test
    fun `ending the demo never throws - a failing disconnect is logged`() = runTest {
        val repo = makeRepo(lastConnected = demoDevice, isDemo = true)
        coEvery { repo.mock.disconnectByUser() } throws IllegalStateException("boom")
        val r = rig(repo)

        r.coordinator.endDemoByUser() // wirft nicht
        advanceUntilIdle()

        coVerify { r.log.log(LogLevel.WARN, match { it.startsWith("Ending the session failed") }) }
    }
}
