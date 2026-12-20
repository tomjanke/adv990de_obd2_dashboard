package de.adv990de.obd2.ui.pairing

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die Verdrahtung der Koppelhilfe, die nur der Quelltext zeigt (das Verhalten pruefen `PairingHelpEntryDeviceTest` und `AppNavHostDeviceTest` am Geraet): die Seite hat ihr Ziel im
 * Navigationsgraphen, beide Einstiege der Verbindungs-Kategorie fuehren in sie, und sie wird ueber den geschuetzten Helfer (`openSubPage`, `launchSingleTop`) geoeffnet.
 */
class PairingHelpWiringSourceTest {

    private fun source(path: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/$path").readText()

    private val compact = Regex("\\s+")

    @Test
    fun `the nav host has a destination for the pairing help`() {
        assertTrue(source("ui/navigation/AppNavHost.kt").contains("composable(Screen.PairingHelp.route) { PairingHelpScreen(navController) }"))
    }

    @Test
    fun `the empty device list offers the way to the pairing help`() {
        val sections = source("ui/settings/SettingsSections.kt")
        val start = sections.indexOf("SettingsRow(\"connection.no_devices\")")
        val region = sections.substring(start, sections.indexOf("SettingsRow(\"connection.pairing_help\")"))
        assertTrue("die Zeile 'keine gekoppelten Geraete' fuehrt in die Koppelhilfe", region.contains("onClick = onOpenPairingHelp"))
        assertTrue(region.contains("PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG"))
        assertTrue("der Knopf ist mindestens 56 dp hoch", region.contains("heightIn(min = 56.dp)"))
    }

    @Test
    fun `the link row of the category opens the pairing help`() {
        val sections = source("ui/settings/SettingsSections.kt")
        val region = sections.substring(sections.indexOf("SettingsRow(\"connection.pairing_help\")")).substringBefore("SettingsRow(\"connection.show_all_devices\")")
        assertTrue(region.contains("onClick = onOpenPairingHelp"))
    }

    @Test
    fun `the settings screen opens the page through the guarded helper`() {
        val screen = compact.replace(source("ui/settings/SettingsScreen.kt"), " ")
        assertTrue(screen.contains("onOpenPairingHelp = { navController.openSubPage(Screen.PairingHelp.route) }"))
    }
}
