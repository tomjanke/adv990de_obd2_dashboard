package de.adv990de.obd2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die virtuelle Tankanzeige steht **nur im Kopf des Dashboards** (Nutzerwunsch 2026-10-15; seit Phase 5 als rechte Haelfte der Linie unter dem Drehzahlband, nicht mehr als Zeile ganz unten), nicht in der app-weiten Navigation und auf keiner anderen Seite.
 * Das haelt der Quelltext fest: `FuelGauge(` wird genau von `DashboardComponents.kt` (dem Kopf, `RpmBar`) aufgerufen, `DashboardScreen` reicht nur den Zustand durch, `BottomNav` kennt sie nicht. Wer sie woanders
 * zeigen will, aendert diese Entscheidung bewusst (und diesen Test).
 */
class FuelGaugePlacementSourceTest {

    private val main = File(projectRoot, "app/src/main/java")

    private fun sources(): List<File> = main.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `only the dashboard header shows the fuel gauge`() {
        val callers = sources()
            .filter { it.name != "FuelGauge.kt" }
            .filter { Regex("""\bFuelGauge\(""").containsMatchIn(it.readText()) }
            .map { it.name }

        assertEquals("FuelGauge( darf nur der Kopf (DashboardComponents.kt) aufrufen: $callers", listOf("DashboardComponents.kt"), callers)
    }

    @Test
    fun `the old bottom row does not exist any more`() {
        val remaining = sources().filter { Regex("""\bFuelGaugeRow\b""").containsMatchIn(it.readText().replace(Regex("""//.*|/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")) }.map { it.name }

        assertTrue("FuelGaugeRow darf es nicht mehr geben: $remaining", remaining.isEmpty())
    }

    @Test
    fun `the bottom navigation does not know the fuel gauge`() {
        val nav = File(main, "de/adv990de/obd2/ui/components/BottomNav.kt").readText()

        assertFalse("BottomNav darf die Tankanzeige nicht kennen", nav.contains("Fuel"))
    }

    /**
     * Die Tank-Segmente haben **denselben** Abstand wie die Drehzahl-Segmente (Nutzerwunsch 2026-10-15). Das haelt eine gemeinsame Konstante
     * fest, kein zweites Literal: wer den Abstand des einen aendert, aendert den des anderen mit.
     */
    @Test
    fun `the fuel gauge and the rpm bar draw their segments with the same shared gap`() {
        val fuel = File(main, "de/adv990de/obd2/ui/components/FuelGauge.kt").readText()
        val rpm = File(main, "de/adv990de/obd2/ui/dashboard/DashboardComponents.kt").readText()
        val literal = Regex("""\b1\.5\.dp\b""")

        assertTrue("FuelGauge muss SEGMENT_GAP nutzen", fuel.contains("SEGMENT_GAP"))
        assertTrue("RpmBar muss SEGMENT_GAP nutzen", rpm.contains("SEGMENT_GAP"))
        assertFalse("FuelGauge darf den Abstand nicht als eigenes Literal fuehren", literal.containsMatchIn(fuel))
        assertFalse("RpmBar darf den Abstand nicht als eigenes Literal fuehren", literal.containsMatchIn(rpm))
    }
}
