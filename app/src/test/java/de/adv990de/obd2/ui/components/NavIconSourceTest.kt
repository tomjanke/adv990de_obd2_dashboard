package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Das Symbol „Fahrten“ in der Leiste ist die Doppelkurve ([RouteIcon], Phase 5), nicht mehr die Liste. */
class NavIconSourceTest {

    private val nav = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/components/BottomNav.kt").readText()

    @Test
    fun `the trips tab uses the route icon`() {
        assertTrue("BottomNav muss RouteIcon nutzen", nav.contains("RouteIcon"))
    }

    @Test
    fun `the trips tab no longer uses the list icon`() {
        assertFalse("BottomNav darf die Liste nicht mehr nutzen", nav.contains("AutoMirrored.Filled.List"))
    }
}
