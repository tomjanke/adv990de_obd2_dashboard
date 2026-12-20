package de.adv990de.obd2.ui.dashboard

import androidx.lifecycle.SavedStateHandle
import de.adv990de.obd2.alarm.AlarmController
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.fakeObdRepository
import de.adv990de.obd2.fuel.FuelDistanceSink
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.obd.model.DtcEntry
import de.adv990de.obd2.obd.model.SensorValue
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.verify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Eine Demo-Sitzung im ViewModel: keine Alarme (weder Zyklen noch Fehlercodes), kein Kilometer fuer die Tankanzeige und das Logbuch, kein Schreiben in den Zustand des
 * Oel-Balkens (`SavedStateHandle`), keine abgeleiteten Zeilen fuer die Fahrt — und `uiState.isDemo` sagt es der Oberflaeche. Je Zeile ein Gegentest mit einem echten Adapter.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelDemoTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private class RecordingSink : FuelDistanceSink {
        val km = mutableListOf<Float>()
        var flushes = 0
        override fun addDistance(km: Float) { this.km += km }
        override fun flush() { flushes++ }
    }

    private class Rig(
        val vm: DashboardViewModel,
        val events: MutableSharedFlow<SessionEvent>,
        val connected: MutableStateFlow<Boolean>,
        val demo: BooleanArray,
        val clock: LongArray,
        val saved: SavedStateHandle,
        val alarms: AlarmController,
        val sink: RecordingSink,
        val pipeline: ReadingsPipeline,
        val scheduler: TestCoroutineScheduler,
        val coordinator: ConnectionCoordinator,
        /** Der Rueckruf, mit dem der Koordinator Verbindungsereignisse meldet (hier vom Test aufgerufen). */
        val connectionEvents: (ConnectionEvent) -> Unit,
    )

    private fun rig(scheduler: TestCoroutineScheduler): Rig {
        val events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 64)
        val connected = MutableStateFlow(false)
        val demo = booleanArrayOf(false)
        val pipeline = mockk<ReadingsPipeline> {
            every { events(any()) } returns events
            coEvery { recordDerived(any()) } just Runs
        }
        val repo = fakeObdRepository {
            every { isConnectedFlow } returns connected
            every { isDemo } answers { demo[0] }
        }
        val alarms = mockk<AlarmController>(relaxed = true) {
            every { this@mockk.alarms } returns MutableStateFlow(emptyList())
        }
        val saved = SavedStateHandle()
        val sink = RecordingSink()
        val clock = longArrayOf(0L)
        var onConnectionEvent: (ConnectionEvent) -> Unit = {}
        val coordinator = mockk<ConnectionCoordinator>(relaxed = true) {
            every { start(any(), any()) } answers { onConnectionEvent = secondArg() }
        }
        val vm = DashboardViewModel(
            repo, fakeAppPreferences(), coordinator, pipeline, saved,
            fuelDistanceSink = sink,
            alarmController = alarms,
        ).also { it.nowMillis = { clock[0] } }
        return Rig(vm, events, connected, demo, clock, saved, alarms, sink, pipeline, scheduler, coordinator) { onConnectionEvent(it) }
    }

    /** Der Link steht (und das Repository sagt, ob es eine Demo ist). */
    private fun Rig.linkUp(isDemo: Boolean) {
        demo[0] = isDemo
        connected.value = true
        scheduler.runCurrent()
    }

    /** Ein OBD-Zyklus zum Zeitpunkt [s] mit Drehzahl und Kuehlmittel; die GPS-Geschwindigkeit laesst die Tankanzeige zaehlen. */
    private suspend fun Rig.cycle(s: Long, coolant: Float = 85f, gps: Float? = 60f, obd: Boolean = true) {
        val t = s * 1000
        clock[0] = t
        val values = listOf(
            SensorValue(PidRegistry.RPM, 2_000f, timestamp = t),
            SensorValue(PidRegistry.COOLANT_TEMP, coolant, timestamp = t),
        )
        events.emit(SessionEvent.Values(values, gpsSpeedKmh = gps, isObdCycle = obd))
        scheduler.runCurrent()
    }

    private val oilKeys = listOf(
        KEY_OIL_BAR_ABOVE_GREEN_SINCE_MILLIS, KEY_OIL_BAR_LAST_SAMPLE_AT_MILLIS, KEY_OIL_BAR_LAST_SAMPLE_TIMESTAMP, KEY_OIL_BAR_BELOW_RESET_SINCE_MILLIS,
    )

    private fun SavedStateHandle.oilState(): List<Long?> = oilKeys.map { get<Long>(it) }

    // --- uiState.isDemo ---

    @Test
    fun `isDemo is true once the link of a demo stands and false after idle`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        assertFalse(r.vm.uiState.value.isDemo)

        r.linkUp(isDemo = true)
        assertTrue(r.vm.uiState.value.isDemo)

        r.connected.value = false
        r.events.emit(SessionEvent.Idle)
        runCurrent()
        assertFalse(r.vm.uiState.value.isDemo)
    }

    @Test
    fun `isDemo is false for a real adapter`() = runTest {
        val r = rig(testScheduler)
        runCurrent()

        r.linkUp(isDemo = false)

        assertFalse(r.vm.uiState.value.isDemo)
        assertTrue(r.vm.uiState.value.isConnected)
    }

    @Test
    fun `isDemo ends with a lost connection and with a failed session`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        r.events.emit(SessionEvent.ConnectionLost(ConnectionLostCause.LINK))
        runCurrent()
        assertFalse("Verlust beendet die Demo", r.vm.uiState.value.isDemo)

        r.connected.value = false; runCurrent()
        r.linkUp(isDemo = true)
        r.events.emit(SessionEvent.Failed(de.adv990de.obd2.ui.UiText.DynamicString("x")))
        runCurrent()
        assertFalse("Fehler beendet die Demo", r.vm.uiState.value.isDemo)
    }

    @Test
    fun `a demo is not mistaken for a real session when the real adapter replaces it without an idle in between`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        r.cycle(0)
        // Ein echter Adapter ersetzt die Demo; das kurze "getrennt" dazwischen kann ein StateFlow verschlucken — kein Idle-Ereignis.
        r.demo[0] = false
        r.cycle(1)

        assertFalse(r.vm.uiState.value.isDemo)
        coVerify(exactly = 1) { r.alarms.onCycle(any(), any()) }
    }

    @Test
    fun `switching from a real adapter straight to the demo closes the real session's distance interval`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)
        r.cycle(0)                       // das echte Intervall beginnt
        r.sink.flushes = 0

        r.demo[0] = true                 // die Demo ersetzt den Adapter, ohne dass ein Idle dazwischen ankommt
        r.cycle(1)

        assertEquals("endInterval() -> flush", 1, r.sink.flushes)
    }

    // --- Alarme ---

    @Test
    fun `no cycle of a demo session reaches the alarms`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.cycle(0); r.cycle(6)

        coVerify(exactly = 0) { r.alarms.onCycle(any(), any()) }
        assertTrue("die Anzeige laeuft trotzdem", r.vm.uiState.value.rpmValue > 0f)
    }

    @Test
    fun `the cycles of a real session reach the alarms`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.cycle(0); r.cycle(6)

        coVerify(exactly = 2) { r.alarms.onCycle(any(), any()) }
    }

    @Test
    fun `fault codes of a demo session never reach the alarms`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.events.emit(SessionEvent.FaultCodes(listOf(DtcEntry("P0301", false)), isBaseline = false))
        runCurrent()

        coVerify(exactly = 0) { r.alarms.onFaultCodes(any(), any()) }
    }

    @Test
    fun `fault codes of a real session reach the alarms`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.events.emit(SessionEvent.FaultCodes(listOf(DtcEntry("P0301", false)), isBaseline = false))
        runCurrent()

        coVerify(exactly = 1) { r.alarms.onFaultCodes(any(), any()) }
    }

    // --- Tankzaehler und Logbuch-Kilometer ---

    @Test
    fun `a demo session adds no kilometers to the fuel counter`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.cycle(0); r.cycle(5); r.cycle(10, obd = false)
        r.events.emit(SessionEvent.GpsSpeed(60f)); runCurrent()

        assertEquals("keine Strecke: ${r.sink.km}", emptyList<Float>(), r.sink.km)
    }

    @Test
    fun `a real session adds its kilometers to the fuel counter`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.cycle(0); r.cycle(5)

        assertTrue("Strecke gezaehlt: ${r.sink.km}", r.sink.km.sum() > 0f)
    }

    @Test
    fun `GPS speed events of a demo session while the values are stale add no kilometers`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        r.clock[0] = 0; r.events.emit(SessionEvent.GpsSpeed(60f)); runCurrent()
        r.clock[0] = 5_000; r.events.emit(SessionEvent.GpsSpeed(60f)); runCurrent()

        assertEquals(emptyList<Float>(), r.sink.km)
    }

    @Test
    fun `GPS speed events of a real session while the values are stale count`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)
        r.clock[0] = 0; r.events.emit(SessionEvent.GpsSpeed(60f)); runCurrent()
        r.clock[0] = 5_000; r.events.emit(SessionEvent.GpsSpeed(60f)); runCurrent()

        assertTrue(r.sink.km.sum() > 0f)
    }

    // --- Oel-Balken ---

    @Test
    fun `a demo session leaves every saved state key of the oil bar untouched`() = runTest {
        val r = rig(testScheduler)
        r.saved[KEY_OIL_BAR_ABOVE_GREEN_SINCE_MILLIS] = 111L
        r.saved[KEY_OIL_BAR_LAST_SAMPLE_AT_MILLIS] = 222L
        r.saved[KEY_OIL_BAR_LAST_SAMPLE_TIMESTAMP] = 333L
        r.saved[KEY_OIL_BAR_BELOW_RESET_SINCE_MILLIS] = 444L
        runCurrent()
        r.linkUp(isDemo = true)

        r.cycle(1); r.cycle(2); r.cycle(3, coolant = 70f)

        assertEquals(listOf<Long?>(111L, 222L, 333L, 444L), r.saved.oilState())
        assertNotNull("die Demo zeigt trotzdem eine Farbe des Balkens", r.vm.uiState.value.oilBarColor)
    }

    @Test
    fun `a real session writes the oil bar state`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.cycle(1)

        assertEquals(1_000L, r.saved.get<Long>(KEY_OIL_BAR_LAST_SAMPLE_TIMESTAMP))
    }

    @Test
    fun `after the demo the next real session uses the real oil bar tracker again`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        r.cycle(1)
        assertEquals(listOf<Long?>(null, null, null, null), r.saved.oilState())

        r.connected.value = false
        r.demo[0] = false
        r.events.emit(SessionEvent.Idle); runCurrent()
        r.linkUp(isDemo = false)
        r.cycle(2)

        assertEquals(2_000L, r.saved.get<Long>(KEY_OIL_BAR_LAST_SAMPLE_TIMESTAMP))
    }

    /**
     * Eine Demo waermt den Oel-Balken auf (rund 11 Minuten ueber 80 Grad: Gruen), endet mit [end], und die naechste Demo beginnt 9 Sekunden nach der letzten Probe
     * (innerhalb des Luecken-Limits von 60 s, das einen Timer sonst von selbst verfallen liesse). Frisch heisst: wieder Gelb, und nichts im gespeicherten Zustand.
     */
    private fun freshDemoAfter(end: suspend (Rig) -> Unit) = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        // 85 Grad ueber die Haltezeit: der Balken wird gruen
        for (s in 1L..(1 + 11 * 60) step 30) r.cycle(s)
        assertEquals(OilBarColor.Green, r.vm.uiState.value.oilBarColor)

        end(r)
        r.connected.value = false
        runCurrent()
        r.linkUp(isDemo = true)
        r.cycle(1 + 11 * 60 + 9)

        assertEquals("neue Demo, neuer Timer: gelb statt gruen", OilBarColor.Yellow, r.vm.uiState.value.oilBarColor)
        assertEquals("auch die zweite Demo schreibt den Zustand nicht", listOf<Long?>(null, null, null, null), r.saved.oilState())
    }

    @Test
    fun `each demo session starts with a fresh oil bar - after idle`() = freshDemoAfter { r -> r.events.emit(SessionEvent.Idle); r.scheduler.runCurrent() }

    @Test
    fun `each demo session starts with a fresh oil bar - after a lost connection`() =
        freshDemoAfter { r -> r.events.emit(SessionEvent.ConnectionLost(ConnectionLostCause.LINK)); r.scheduler.runCurrent() }

    @Test
    fun `each demo session starts with a fresh oil bar - after a failed session`() =
        freshDemoAfter { r -> r.events.emit(SessionEvent.Failed(de.adv990de.obd2.ui.UiText.DynamicString("x"))); r.scheduler.runCurrent() }

    // --- abgeleitete Zeilen ---

    @Test
    fun `a demo session records no derived rows (gear, oil bar)`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.cycle(0); r.cycle(1)

        coVerify(exactly = 0) { r.pipeline.recordDerived(any()) }
    }

    @Test
    fun `a real session records its derived rows per OBD cycle`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.cycle(0); r.cycle(1)

        coVerify(exactly = 2) { r.pipeline.recordDerived(any()) }
    }

    // --- "Demo beenden" und das Ende der Demo in der Oberflaeche ---

    @Test
    fun `ending the demo from the banner disconnects as a user wish`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.vm.endDemoByUser()
        runCurrent()

        coVerify(exactly = 1) { r.coordinator.endDemoByUser() }
    }

    @Test
    fun `ending the demo does nothing when the connection is a real adapter`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = false)

        r.vm.endDemoByUser()
        runCurrent()

        coVerify(exactly = 0) { r.coordinator.endDemoByUser() }
    }

    @Test
    fun `a demo that is lost and skipped by the coordinator leaves a clean offline state - no banner, no error, no reconnect band`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)
        assertTrue(r.vm.uiState.value.isDemo)

        // Verlust der Demo (Watchdog): das ViewModel setzt "verbindet neu", der Koordinator ueberspringt die Demo und meldet Aborted.
        r.connected.value = false
        r.events.emit(SessionEvent.ConnectionLost(ConnectionLostCause.LINK))
        runCurrent()
        r.connectionEvents(ConnectionEvent.Aborted)
        runCurrent()

        val state = r.vm.uiState.value
        assertFalse("kein Demo-Band mehr", state.isDemo)
        assertFalse("nichts bleibt auf dem Band 'verbinde neu' haengen", state.isReconnecting)
        assertEquals(null, state.reconnectCause)
        assertEquals(null, state.error)
        assertFalse(state.isConnected)
        assertEquals(DashboardPhase.Offline, dashboardPhase(state.isConnected, state.awaitingFirstValues, state.isStale))
        assertEquals(null, valuesBanner(DashboardPhase.Offline, state.valuesLost, state.reconnectCause, state.isReconnecting, state.reconnectAttempt, state.reconnectTotal))
    }

    @Test
    fun `a user end of the demo shows the plain offline state at once`() = runTest {
        val r = rig(testScheduler)
        runCurrent()
        r.linkUp(isDemo = true)

        r.connected.value = false
        r.events.emit(SessionEvent.Idle)
        runCurrent()

        val state = r.vm.uiState.value
        assertFalse(state.isDemo)
        assertFalse(state.isConnected)
        assertFalse(state.isReconnecting)
        assertEquals(null, state.error)
    }
}
