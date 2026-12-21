package de.adv990de.obd2.ui.welcome

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die Verdrahtung des Willkommensbildschirms, die nur der Quelltext zeigt (das Verhalten pruefen `WelcomeScreenDeviceTest` und `AppNavHostDeviceTest` am Geraet):
 * jeder Weg geht durch den Erledigt-Merker, die Leiste fehlt auf dem Bildschirm, `MainActivity` entscheidet vor der ersten Komposition, und die Zeile "Einfuehrung" aendert nichts.
 */
class WelcomeWiringSourceTest {

    private fun source(path: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/$path").readText()
    private val compact = Regex("\\s+")

    @Test
    fun `every choice leaves the screen through finish - the done flag cannot be skipped`() {
        val screen = source("ui/welcome/WelcomeScreen.kt")
        val region = screen.substringAfter("fun WelcomeScreen(").substringBefore("fun WelcomeRoute(")
        val calls = Regex("""onTarget\(""").findAll(region).count()
        val viaFinish = Regex("""onTarget\(vm\.finish\(choice\)\)""").findAll(region).count()
        assertEquals("every onTarget call passes through vm.finish", calls, viaFinish)
        assertTrue("the demo path and the other paths both call it", calls >= 2)
    }

    @Test
    fun `the demo path starts the demo through the settings view model and waits for it`() {
        val region = source("ui/welcome/WelcomeScreen.kt").substringAfter("fun WelcomeScreen(")
        assertTrue(region.contains("settingsVm.startDemo()"))
        assertTrue(region.contains("awaitDemoStarted("))
    }

    @Test
    fun `the bottom bar is hidden on the welcome screen`() {
        val nav = compact.replace(source("ui/components/BottomNav.kt"), " ")
        assertTrue(nav.contains("if (!bottomNavVisible(currentRoute)) return"))
        assertTrue(source("ui/navigation/BottomNavAction.kt").contains("route != Screen.Welcome.route"))
    }

    @Test
    fun `the nav host shows the gate before the graph and hides the bar while it stands`() {
        val host = compact.replace(source("ui/navigation/AppNavHost.kt"), " ")
        assertTrue(host.contains("bottomBar = { if (!welcomeGate) BottomNav(navController) }"))
        assertTrue(host.contains("if (welcomeGate) { WelcomeScreen("))
        assertTrue("the welcome page is also a destination of the graph", host.contains("composable(Screen.Welcome.route) { WelcomeRoute(navController) }"))
        assertTrue("the gate does not set the start destination of the graph", host.contains("startDestination = Screen.Dashboard.route"))
    }

    @Test
    fun `the main activity decides before the first composition`() {
        val main = source("MainActivity.kt")
        val decide = main.indexOf("welcomeAtStart(appPreferences.onboardingDone, installInfo)")
        assertTrue(decide > 0)
        assertTrue("decided before setContent", decide < main.indexOf("setContent {"))
        assertTrue(compact.replace(main, " ").contains("AppNavHost(rememberNavController(), showWelcomeAtStart = showWelcome)"))
    }

    @Test
    fun `the settings row opens the page and never touches the done flag`() {
        val sections = source("ui/settings/SettingsSections.kt")
        val region = sections.substring(sections.indexOf("SettingsRow(\"info.onboarding\")")).substringBefore("})\n")
        assertTrue(region.contains("navController.openSubPage(Screen.Welcome.route)"))
        assertFalse("the settings sources never set the flag", source("ui/settings/SettingsSections.kt").contains("setOnboardingDone"))
        assertFalse(region.contains("onboardingDone"))
    }

    @Test
    fun `the screen back press is not trapped`() {
        for (file in listOf("ui/welcome/WelcomeScreen.kt", "ui/welcome/WelcomeContent.kt")) {
            assertFalse("$file must not intercept the system back", source(file).contains("BackHandler"))
        }
    }

    @Test
    fun `the install seam is bound in its own module`() {
        assertTrue(source("di/OnboardingModule.kt").contains("bindInstallInfo(impl: AndroidInstallInfo): InstallInfo"))
    }

    @Test
    fun `the page variant keeps the system navigation bar inset - the bottom bar that normally pads it is hidden on this route`() {
        // Quelltext-Test statt Messung: ein Geraete-Test mit Drei-Tasten-Navigation laesst sich nicht erzwingen (die Test-Activity zeichnet nicht randlos wie MainActivity).
        val content = compact.replace(source("ui/welcome/WelcomeContent.kt"), " ")
        assertTrue(content.contains("contentWindowInsets = if (onBack != null) WindowInsets.navigationBars else ScaffoldDefaults.contentWindowInsets"))
        assertFalse("no zero insets for the page variant", content.contains("WindowInsets(0, 0, 0, 0)"))
    }

    @Test
    fun `the demo path does not start a demo that already runs`() {
        val region = compact.replace(source("ui/welcome/WelcomeScreen.kt"), " ").substringAfter("fun WelcomeScreen(")
        assertTrue(region.contains("if (!settings.demoActive) settingsVm.startDemo()"))
    }
}
