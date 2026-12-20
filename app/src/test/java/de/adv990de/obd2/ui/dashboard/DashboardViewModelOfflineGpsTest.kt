package de.adv990de.obd2.ui.dashboard

import androidx.lifecycle.SavedStateHandle
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.fakeAppPreferences
import de.adv990de.obd2.fakeObdRepository
import de.adv990de.obd2.fuel.FuelDistanceSink
import de.adv990de.obd2.location.GpsSpeedSource
import de.adv990de.obd2.location.LocationSpeedProvider
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Das Dashboard ohne Adapter zeigt die GPS-Geschwindigkeit (`DashboardViewModel.offlineGpsSpeedKmh`). Der Fluss laeuft nur, wenn jemand ihn sieht (Dashboard sichtbar), der
 * GPS-Schalter an ist und **keine Verbindung steht** — auch keine Demo. Er speist nur die Anzeige: nie Tank- oder Kilometerzaehler, nie Aufzeichnung, nie Alarme.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelOfflineGpsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(testDispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    /** Ein GPS-Empfaenger, den der Test von Hand fuettert; zaehlt Anmeldungen und Abmeldungen. */
    private class FakeProvider : LocationSpeedProvider {
        var permitted = true
        var started = 0
        var stopped = 0
        var onSpeed: ((Float?) -> Unit)? = null
        override fun hasPermission() = permitted
        override fun startUpdates(onSpeed: (Float?) -> Unit): (() -> Unit)? {
            started++
            this.onSpeed = onSpeed
            return { stopped++ }
        }
        val running get() = started - stopped
    }

    private class RecordingSink : FuelDistanceSink {
        var km = 0f
        var calls = 0
        override fun addDistance(km: Float) { this.km += km; calls++ }
        override fun flush() { calls++ }
    }

    private class Setup(
        val vm: DashboardViewModel,
        val provider: FakeProvider,
        val connected: MutableStateFlow<Boolean>,
        val gps: MutableStateFlow<Boolean>,
        val sink: RecordingSink,
        val recorded: MutableList<Any>,
        /** Die monotone Uhr des ViewModels (in JVM-Tests liefert `SystemClock` immer 0): der Tankzaehler integriert ueber die Zeit, ohne sie waere ein "kein Kilometer" blind. */
        val clock: LongArray,
    )

    private fun setUp(gps: Boolean = true, connected: Boolean = false): Setup {
        val provider = FakeProvider()
        val connectedFlow = MutableStateFlow(connected)
        val gpsFlow = MutableStateFlow(gps)
        val sink = RecordingSink()
        val recorded = mutableListOf<Any>()
        val pipeline = mockk<ReadingsPipeline> {
            every { events(any()) } returns MutableSharedFlow<SessionEvent>()
            coEvery { recordDerived(any()) } answers { recorded += firstArg<Any>() }
        }
        val obdRepo = fakeObdRepository { every { isConnectedFlow } returns connectedFlow }
        val prefs: AppPreferences = fakeAppPreferences().also { every { it.useGpsSpeed } returns gpsFlow }
        val clock = longArrayOf(1_000L)
        val vm = DashboardViewModel(
            obdRepo, prefs, mockk(relaxed = true), pipeline, SavedStateHandle(),
            fuelDistanceSink = sink,
            gpsSpeedSource = GpsSpeedSource(provider),
        ).also { it.nowMillis = { clock[0] } }
        return Setup(vm, provider, connectedFlow, gpsFlow, sink, recorded, clock)
    }

    private fun TestScope.watch(s: Setup): Job = backgroundScope.launch { s.vm.offlineGpsSpeedKmh.collect { } }.also { runCurrent() }

    /** m/s, wie das Framework sie liefert: 10 m/s sind 36 km/h. */
    private fun Setup.fix(metersPerSecond: Float) = provider.onSpeed!!.invoke(metersPerSecond)

    @Test
    fun `without a collector the receiver never starts`() = runTest {
        val s = setUp()
        runCurrent(); advanceTimeBy(10_000)

        assertEquals(0, s.provider.started)
        assertNull(s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `with the GPS switch on and no connection the speed is shown`() = runTest {
        val s = setUp()
        watch(s)
        assertNull("kein Fix, keine Zahl", s.vm.offlineGpsSpeedKmh.value)

        s.fix(10f); runCurrent()

        assertEquals(36f, s.vm.offlineGpsSpeedKmh.value!!, 0.01f)
        assertEquals(1, s.provider.running)
    }

    @Test
    fun `with the GPS switch off the receiver stays off`() = runTest {
        val s = setUp(gps = false)
        watch(s)

        assertEquals(0, s.provider.started)
        assertNull(s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `switching the GPS off stops the receiver and clears the value`() = runTest {
        val s = setUp()
        watch(s)
        s.fix(10f); runCurrent()

        s.gps.value = false; runCurrent()

        assertEquals(0, s.provider.running)
        assertNull(s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `a standing connection - a real adapter or the demo - keeps the receiver off`() = runTest {
        val s = setUp(connected = true)
        watch(s)

        assertEquals("die Demo ist verbunden: sie hat kein GPS, und ein echter Adapter liefert seine eigenen Werte", 0, s.provider.started)
        assertNull(s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `a connection that comes up ends the receiver and clears the value, losing it brings the receiver back`() = runTest {
        val s = setUp()
        watch(s)
        s.fix(10f); runCurrent()
        assertEquals(36f, s.vm.offlineGpsSpeedKmh.value!!, 0.01f)

        s.connected.value = true; runCurrent()
        assertEquals(0, s.provider.running)
        assertNull(s.vm.offlineGpsSpeedKmh.value)

        s.connected.value = false; runCurrent()
        assertEquals(1, s.provider.running)
        assertEquals("ein neuer Empfaenger, kein alter Wert", null, s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `leaving the dashboard stops the receiver after the grace period and forgets the value`() = runTest {
        val s = setUp()
        val job = watch(s)
        s.fix(10f); runCurrent()
        assertEquals(1, s.provider.running)

        job.cancel(); runCurrent()
        advanceTimeBy(4_000); runCurrent()
        assertEquals("innerhalb der 5 s (Tabwechsel) bleibt er an", 1, s.provider.running)
        // Ein frischer Fix kurz vor dem Anhalten: die Quelle haelt ihren Wert sonst von selbst nach 2 s zurueck auf null, das Vergessen waere nicht zu unterscheiden.
        s.fix(10f); runCurrent()
        assertEquals(36f, s.vm.offlineGpsSpeedKmh.value!!, 0.01f)
        advanceTimeBy(1_500); runCurrent()

        assertEquals("danach haelt das Dashboard den GPS-Empfaenger nicht mehr", 0, s.provider.running)
        assertNull("wer zurueckkommt, sieht keinen alten Wert", s.vm.offlineGpsSpeedKmh.value)
    }

    @Test
    fun `no permission or no fix shows no number and does not crash`() = runTest {
        val s = setUp()
        s.provider.permitted = false
        watch(s)
        advanceTimeBy(5_000); runCurrent()

        assertNull(s.vm.offlineGpsSpeedKmh.value)
        assertEquals("ohne Berechtigung wird nichts angemeldet", 0, s.provider.started)

        s.provider.permitted = true
        advanceTimeBy(GpsSpeedSource.PERMISSION_RECHECK_MS + 1); runCurrent()
        s.fix(0f); runCurrent()

        assertEquals("nachtraeglich erteilt wirkt ohne Neustart", 0f, s.vm.offlineGpsSpeedKmh.value!!, 0f)
    }

    @Test
    fun `the offline speed feeds neither the fuel gauge nor the odometer nor a recording`() = runTest {
        val s = setUp()
        watch(s)
        // Fixe im Sekundentakt (die Quelle setzt ihren Wert nach 2 s ohne Fix auf null zurueck, das beendete ein Intervall): bei 36 km/h gaebe das 10 m je Sekunde an Strecke,
        // die ein verdrahteter Tankzaehler zaehlen wuerde.
        repeat(8) {
            s.clock[0] += 1_000; advanceTimeBy(1_000)
            s.fix(10f); runCurrent()
        }
        s.clock[0] += 1_000; advanceTimeBy(1_000)
        s.fix(30f); runCurrent()
        assertEquals(30f * 3.6f, s.vm.offlineGpsSpeedKmh.value!!, 0.01f)

        assertEquals("kein Kilometer fuer Tankanzeige und Logbuch (beide haengen an diesem Sink)", 0, s.sink.calls)
        assertEquals(0f, s.sink.km, 0f)
        assertTrue("keine abgeleiteten Zeilen fuer die Aufzeichnung", s.recorded.isEmpty())
        assertNull("die Anzeige-Geschwindigkeit des Zustands ist die der Sitzung, nicht die ohne Adapter", s.vm.uiState.value.gpsSpeedKmh)
    }
}
