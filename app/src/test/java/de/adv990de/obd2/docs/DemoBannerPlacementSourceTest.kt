package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Das Demo-Band haengt im Dashboard an `state.isDemo` und steht **vor** allen anderen Baendern (Werte-Band, Vorschau-Band): eine Demo ohne sichtbares Band darf es nicht geben, und
 * die Oberflaeche ist ein Composable, das die JVM-Tests nicht aufbauen. Der Quelltext sagt, ob die Verdrahtung noch da ist (der Geraete-Test `DashboardScreenTest` prueft das Bild).
 */
class DemoBannerPlacementSourceTest {

    private val screen = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/dashboard/DashboardScreen.kt").readText()

    @Test
    fun `the dashboard shows the demo banner when the state is a demo`() {
        assertTrue("DemoBanner( fehlt im Dashboard", screen.contains("DemoBanner("))
        assertTrue("das Band haengt nicht an state.isDemo", Regex("""if \(state\.isDemo\)\s*\{[^}]*DemoBanner\(""").containsMatchIn(screen))
    }

    @Test
    fun `the demo banner comes before every other band`() {
        val demo = screen.indexOf("DemoBanner(")
        val lost = screen.indexOf("ValuesLostBanner(")
        val preview = screen.indexOf("PreviewBanner(")
        assertTrue(demo in 0 until lost)
        assertTrue(demo in 0 until preview)
    }

    @Test
    fun `the banner can be used only once in the dashboard - it is not a second, hideable copy`() {
        assertEquals(1, Regex("""\bDemoBanner\(""").findAll(screen).count())
    }

    @Test
    fun `the demo banner is not hideable - it has no dismiss state`() {
        val banner = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/dashboard/DemoBanner.kt").readText()
        assertTrue("DemoBanner nimmt nur onEnd (keine eigene Ausblend-Logik)", banner.contains("fun DemoBanner(onEnd: () -> Unit, modifier: Modifier = Modifier)"))
        assertTrue(!banner.contains("rememberSaveable") && !banner.contains("mutableStateOf"))
    }
}
