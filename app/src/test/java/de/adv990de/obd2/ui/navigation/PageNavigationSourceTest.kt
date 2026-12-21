package de.adv990de.obd2.ui.navigation

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Der Doppeltipp beim Navigieren (QS 2026-11-14): eine Seite bleibt waehrend des Uebergangs (Schieben 220 ms innerhalb eines Reiters, sonst Ueberblenden 150 ms) beruehrbar. Jede Unterseite wird deshalb ueber [openSubPage] bzw.
 * `openDataTransfer` geoeffnet (`launchSingleTop`) und jede Seite ueber `closePage` / `rememberClosePage` geschlossen (nur solange sie oben liegt). Das Verhalten selbst pruefen
 * die Geraete-Tests (`SettingsScreenDeviceTest`, `LicensesScreenTest`); dieser Quelltext-Test haelt fest, dass keine Seite an den Helfern vorbei navigiert — eine neue Seite mit
 * einem nackten `navigate(…)` oder `popBackStack()` fiele sonst erst am Geraet auf.
 */
class PageNavigationSourceTest {

    private val uiRoot = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui")

    private fun sources(): List<File> = uiRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun relative(file: File) = file.relativeTo(uiRoot).path

    /** Quelltext ohne Kommentare: ein `popBackStack()` in einer Erklaerung ist kein Aufruf. */
    private fun code(file: File): String = file.readText()
        .replace(Regex("""/\*[\s\S]*?\*/"""), "")
        .lines().joinToString("\n") { it.substringBefore("//") }

    @Test
    fun `no page pops the back stack on its own`() {
        val bare = sources().filter { Regex("""\bpopBackStack\(\s*\)""").containsMatchIn(code(it)) }.map(::relative)
        assertEquals("ein nacktes popBackStack() geht bei einem zweiten Tipp zwei Ebenen zurueck: rememberClosePage nehmen", listOf("navigation/PageNavigation.kt"), bare)
    }

    /** Jede Datei, die selbst navigiert (`navigate(` mit oder ohne Empfaenger), mit dem Grund. Alles andere oeffnet Seiten ueber die Helfer. */
    private val navigateAllowed: Map<String, String> = mapOf(
        "navigation/PageNavigation.kt" to "openSubPage: launchSingleTop gegen den Doppeltipp",
        "navigation/DataTransferNavigation.kt" to "openDataTransfer: dieselbe Regel fuer die Sicherungsseite",
        "navigation/TabNavigation.kt" to "switchTab: der Reiterwechsel (Zustand sichern/wiederherstellen), von der Leiste und vom Willkommensbildschirm gerufen",
        "dashboard/DashboardScreen.kt" to "das Zahnrad des Dashboards wechselt in den Reiter Einstellungen",
        "welcome/WelcomeScreen.kt" to "leaveWelcomePage: die Koppelhilfe ersetzt die Seite (popUpTo Welcome inklusive, launchSingleTop)",
    )

    @Test
    fun `only the helpers and the tab switches call navigate`() {
        // Auch Aufrufe auf dem impliziten Empfaenger (`navigate(route) {` in einer NavController-Erweiterung): `\bnavigate\(` ohne Punkt; Definitionen (`fun navigate(`) zaehlen nicht.
        val callers = sources().filter { Regex("""(?<!fun )\bnavigate\(""").containsMatchIn(code(it)) }.map(::relative).sorted()
        assertEquals(
            "eine Unterseite wird ueber openSubPage (oder openDataTransfer) geoeffnet; nur diese Dateien navigieren selbst: $navigateAllowed",
            navigateAllowed.keys.sorted(),
            callers,
        )
        assertTrue(navigateAllowed.values.all { it.isNotBlank() })
    }

    @Test
    fun `the welcome page leaves through the page itself before it switches tab`() {
        // Auf der Seite "Einfuehrung" liegt der Stapel [Dashboard, Einstellungen, Willkommen]: ein Reiterwechsel ohne vorheriges Schliessen sicherte die Seite im Zustand des Reiters
        // Einstellungen, und "Mehr" brachte sie zurueck. Deshalb wird sie vorher samt sich selbst abgeraeumt.
        val text = code(File(uiRoot, "welcome/WelcomeScreen.kt")).replace(Regex("\\s+"), " ")
        val region = text.substring(text.indexOf("fun NavController.leaveWelcomePage"))
        assertTrue(
            "der Weg zum Dashboard raeumt die Seite ab und geht dann zurueck zum Dashboard (kein Reiterwechsel, der Zustand sichert)",
            Regex("""WelcomeTarget\.Dashboard -> \{ popBackStack\(Screen\.Welcome\.route, inclusive = true\) if \(!popBackStack\(Screen\.Dashboard\.route, inclusive = false\)\) switchTab\(Screen\.Dashboard\) \}""").containsMatchIn(region),
        )
        assertTrue(
            "der Weg zum Logbuch raeumt die Seite vor dem Reiterwechsel ab",
            Regex("""WelcomeTarget\.Logbook -> \{ popBackStack\(Screen\.Welcome\.route, inclusive = true\); switchTab\(Screen\.Vehicle\) \}""").containsMatchIn(region),
        )
    }

    @Test
    fun `opening a sub page launches single top and closing checks the page on top`() {
        val helper = code(File(uiRoot, "navigation/PageNavigation.kt")).replace(Regex("\\s+"), " ")
        assertTrue("ein zweiter Tipp legt keinen zweiten Eintrag an", helper.contains("navigate(route) { launchSingleTop = true }"))
        assertTrue("geschlossen wird nur die Seite, die oben liegt", helper.contains("if (currentBackStackEntry?.id != entry.id) return false"))
    }

    @Test
    fun `the pages that leave on their own use the guarded close too`() {
        for (path in listOf("logbook/LogEntryScreen.kt", "logbook/LogbookStatsScreen.kt")) {
            val text = code(File(uiRoot, path))
            assertTrue("$path merkt sich das Schliessen der eigenen Seite", text.contains("val closePage = rememberClosePage(navController)"))
            assertTrue("$path verlaesst die Seite ueber closePage()", Regex("""LaunchedEffect\(\w+\) \{ if \([^)]*\) closePage\(\) \}""").containsMatchIn(text))
        }
    }
}
