package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Phase 2, Entscheidung des Nutzers: Haarlinien und Rahmen ueberall in `outline`; die ruhigere `outlineVariant` bleibt die Kachelfuge des
 * Dashboards. Ausnahmen mit Grund; ein Eintrag, der keiner mehr ist, faellt auf. (Ein Fund der Abschlusspruefung: Logbuch-Uebersicht, Auswertungskarte
 * und Trackrahmen trugen noch `outlineVariant`.)
 */
class OutlineVariantSourceTest {

    private val use = Regex("""colorScheme\.outlineVariant""")

    private val allowed = mapOf(
        "DashboardSlotGrid.kt" to "the 1 dp gap between the dashboard tiles",
        "RoadbookHud.kt" to "0.5 dp frame of the roadbook HUD on the dashboard: arrangement is Phase 5",
    )

    private fun uiSources() = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `outlineVariant is used only where it is listed`() {
        val offenders = uiSources().filter { it.name !in allowed && use.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun `every exception is still needed`() {
        val byName = uiSources().associateBy { it.name }
        for ((name, why) in allowed) assertTrue("$name ($why) no longer uses outlineVariant: remove it from the list", use.containsMatchIn(byName.getValue(name).readText()))
    }
}
