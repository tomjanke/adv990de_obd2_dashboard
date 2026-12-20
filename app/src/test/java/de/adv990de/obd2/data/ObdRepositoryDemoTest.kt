package de.adv990de.obd2.data

import de.adv990de.obd2.bluetooth.BtType
import de.adv990de.obd2.bluetooth.ConnectionFactory
import de.adv990de.obd2.bluetooth.ObdConnection
import de.adv990de.obd2.bluetooth.ScannedDevice
import de.adv990de.obd2.obd.DtcParser
import de.adv990de.obd2.obd.ElmController
import de.adv990de.obd2.obd.InitResult
import de.adv990de.obd2.obd.PidParser
import de.adv990de.obd2.obd.model.ObdException
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.verify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `isDemo` ist die EINE Quelle der Wahrheit dafuer, ob die laufende Verbindung die Demo ist (s. Spec Demo-Modus). */
class ObdRepositoryDemoTest {

    private val demo = ScannedDevice.demo("Demo")

    private fun conn(): ObdConnection = mockk {
        every { isConnected } returns true
        every { close() } just Runs
        val elm = mockk<ElmController>()
        coEvery { connect() } returns elm
        coEvery { elm.initialize() } returns InitResult("OK", 0)
        coEvery { elm.sendCommand(any()) } throws ObdException.NoData("x")
    }

    private fun makeRepo(factory: ConnectionFactory): ObdRepository =
        ObdRepository(factory, mockk<PidParser>(), mockk<DtcParser>())

    private fun factoryFor(device: ScannedDevice, vararg conns: ObdConnection): ConnectionFactory =
        mockk { every { create(device) } returnsMany conns.toList() }

    @Test
    fun `isDemo is already true when a collector of isConnectedFlow sees the first true`() = runTest(UnconfinedTestDispatcher()) {
        val repo = makeRepo(factoryFor(demo, conn()))
        // Die Demo-Entscheidung haengt an der Reihenfolge der Zuweisungen in connectLocked: wer auf "verbunden" reagiert,
        // darf nie eine Demo fuer eine echte Verbindung halten (Fahrt aufzeichnen, Dienst starten, ...).
        val seenAtFirstTrue = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repo.isConnectedFlow.collect { connected -> if (connected) seenAtFirstTrue += repo.isDemo }
        }

        repo.connect(demo)

        assertEquals(listOf(true), seenAtFirstTrue)
        job.cancel()
    }

    @Test
    fun `isDemoFlow follows isDemo without duplicates`() = runTest(UnconfinedTestDispatcher()) {
        val repo = makeRepo(factoryFor(demo, conn()))
        val seen = mutableListOf<Boolean>()
        val job = repo.isDemoFlow.onEach { seen += it }.launchIn(this)

        repo.connect(demo)
        repo.disconnectByUser()

        assertEquals(listOf(false, true, false), seen)
        job.cancel()
    }

    @Test
    fun `a real adapter is not a demo`() = runTest {
        val real = ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM")
        val repo = makeRepo(factoryFor(real, conn()))
        repo.connect(real)

        assertTrue(repo.isConnectedFlow.value)
        assertFalse(repo.isDemo)
    }

    @Test
    fun `after disconnectByUser the demo is over and the last device is forgotten`() = runTest {
        val repo = makeRepo(factoryFor(demo, conn()))
        repo.connect(demo)
        assertTrue(repo.isDemo)

        repo.disconnectByUser()

        assertFalse(repo.isDemo)
        assertNull(repo.lastConnectedDevice.value)
    }

    @Test
    fun `a plain disconnect ends the demo state but keeps the last device like for any adapter`() = runTest {
        val repo = makeRepo(factoryFor(demo, conn()))
        repo.connect(demo)

        repo.disconnect()

        assertFalse(repo.isDemo)
        assertEquals(demo, repo.lastConnectedDevice.value)
    }

    @Test
    fun `disconnectByUser keeps the last device of a real adapter - the reconnect path relies on it`() = runTest {
        val real = ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM")
        val repo = makeRepo(factoryFor(real, conn()))
        repo.connect(real)

        repo.disconnectByUser()

        assertEquals(real, repo.lastConnectedDevice.value)
    }

    @Test
    fun `setMoving changes nothing during the demo`() = runTest {
        val repo = makeRepo(factoryFor(demo, conn()))
        repo.connect(demo)

        repo.setMoving(true)

        assertFalse(repo.isMovingFlow.value)
    }

    @Test
    fun `setMoving works for a real adapter`() = runTest {
        val real = ScannedDevice(device = null, type = BtType.CLASSIC, name = "ELM")
        val repo = makeRepo(factoryFor(real, conn()))
        repo.connect(real)

        repo.setMoving(true)

        assertTrue(repo.isMovingFlow.value)
    }

    @Test
    fun `reconnect with the demo as last connection builds no connection and does not throw`() = runTest {
        val factory = factoryFor(demo, conn())
        val repo = makeRepo(factory)
        repo.connect(demo)
        repo.disconnect()        // Verlust: _lastConnectedDevice bleibt die Demo

        repo.reconnect()

        assertFalse(repo.isConnectedFlow.value)
        verifyCreatedOnce(factory)
    }

    private fun verifyCreatedOnce(factory: ConnectionFactory) {
        verify(exactly = 1) { factory.create(any()) }
    }

    @Test
    fun `reconnecting starts false and follows setReconnecting`() = runTest {
        val repo = makeRepo(mockk())
        assertFalse(repo.reconnecting.value)

        repo.setReconnecting(true)
        assertTrue(repo.reconnecting.value)

        repo.setReconnecting(false)
        assertFalse(repo.reconnecting.value)
    }
}
