package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die Fahrzeug-Seiten lesen in der Demo nichts und zeigen "In der Demo nicht verfuegbar". Die Oberflaechen sind Composables, die die JVM-Tests nicht aufbauen: der Quelltext sagt, ob
 * die Verdrahtung noch da ist (der Geraete-Test `VehicleDemoDeviceTest` prueft das Bild); die Entscheidung "nichts lesen" pruefen die `…ViewModelDemoTest`.
 */
class DemoUnavailableWiringSourceTest {

    private fun src(path: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/$path").readText()

    @Test
    fun `the fault page shows the note before the not-connected state`() {
        val s = src("dtc/DtcScreen.kt")
        val demo = s.indexOf("isDemo -> DemoUnavailableNote()")
        val notConnected = s.indexOf("!isConnected -> EmptyState(")
        assertTrue("DemoUnavailableNote fehlt in der Seite Aktuell", demo >= 0)
        assertTrue("die Demo muss vor 'Nicht verbunden' geprueft werden", demo in 0 until notConnected)
    }

    @Test
    fun `the freeze frame page shows the note before the not-connected state`() {
        val s = src("freezeframe/FreezeFrameScreen.kt")
        val demo = s.indexOf("demo -> DemoUnavailableNote(")
        val notConnected = s.indexOf("!isConnected ->")
        assertTrue("DemoUnavailableNote fehlt im Freeze-Frame", demo >= 0)
        assertTrue(demo in 0 until notConnected)
    }

    @Test
    fun `the vehicle info page shows the note for the VIN and switches the report off`() {
        val s = src("vehicleinfo/VehicleInfoScreen.kt")
        val demo = s.indexOf("demo -> DemoUnavailableNote(")
        val notConnected = s.indexOf("!isConnected ->")
        assertTrue("DemoUnavailableNote fehlt in der Fahrzeug-Info", demo >= 0)
        assertTrue(demo in 0 until notConnected)
        assertTrue("der Verbindungsbericht erfaehrt die Demo nicht", s.contains("isDemo = demo"))
        val section = src("vehicleinfo/ConnectionReportSection.kt")
        assertTrue("der Knopf des Berichts ist in der Demo nicht aus", section.contains("enabled = isConnected && !isDemo && !running"))
    }
}
