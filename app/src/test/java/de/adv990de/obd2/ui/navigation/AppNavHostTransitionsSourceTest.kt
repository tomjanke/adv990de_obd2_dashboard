package de.adv990de.obd2.ui.navigation

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * `AppNavHost` muss die vier Uebergaenge aus `NavTransitions.kt` an den `NavHost` geben (Entscheidung des Nutzers 2026-12-06: Unterseiten schieben 220 ms, Reiter ueberblenden 150 ms).
 * `NavTransitionsDeviceTest` baut einen eigenen `NavHost` mit denselben Funktionen und sieht nicht, wenn die Argumente in `AppNavHost` fehlen — die App fiele dann stumm auf die 700 ms
 * des Standards zurueck. Dieser Quelltext-Test haelt die vier Zeilen fest.
 */
class AppNavHostTransitionsSourceTest {

    private val appNavHost = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/navigation/AppNavHost.kt")

    /** Quelltext ohne Kommentare, Leerraum zusammengefasst. */
    private fun code(): String = appNavHost.readText()
        .replace(Regex("""/\*[\s\S]*?\*/"""), "")
        .lines().joinToString("\n") { it.substringBefore("//") }
        .replace(Regex("\\s+"), " ")

    @Test
    fun `the only NavHost passes all four transitions`() {
        val text = code()
        assertEquals("AppNavHost hat genau einen NavHost", 1, Regex("""\bNavHost\(""").findAll(text).count())
        val start = Regex("""\bNavHost\(""").find(text)!!.range.last + 1
        val call = text.substring(start).substringBefore(") {")
        for (argument in listOf(
            "enterTransition = appEnterTransition",
            "exitTransition = appExitTransition",
            "popEnterTransition = appPopEnterTransition",
            "popExitTransition = appPopExitTransition",
        )) {
            assertTrue("NavHost( bekommt `$argument` (sonst gilt der 700-ms-Standard)", call.contains(argument))
        }
    }

    @Test
    fun `the transition functions exist in NavTransitions`() {
        val text = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/navigation/NavTransitions.kt").readText()
        for (name in listOf("appEnterTransition", "appExitTransition", "appPopEnterTransition", "appPopExitTransition")) {
            assertTrue("$name ist in NavTransitions.kt definiert", Regex("""val $name\b""").containsMatchIn(text))
        }
    }
}
