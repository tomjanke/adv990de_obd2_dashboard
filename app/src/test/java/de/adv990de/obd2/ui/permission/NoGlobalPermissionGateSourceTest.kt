package de.adv990de.obd2.ui.permission

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Es gibt kein globales Berechtigungstor mehr: die App-Huelle ruft `AppNavHost` direkt, und nichts fragt beim Start nach Berechtigungen (die Bluetooth-Berechtigung wird in
 * Einstellungen → Verbindung gefragt, die Benachrichtigungen beim ersten echten Verbinden und beim Einschalten der Wartungserinnerung). Ein Test auf Quelltext-Ebene, weil die
 * Activity im Geraete-Test nicht gestartet werden kann, ohne die echte Debug-App zu veraendern.
 */
class NoGlobalPermissionGateSourceTest {

    private val main = File(projectRoot, "app/src/main/java/de/adv990de/obd2")

    private fun mainActivityCode(): String =
        File(main, "MainActivity.kt").readLines().filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }.joinToString("\n")

    @Test
    fun `MainActivity wraps AppNavHost in no permission gate and asks for nothing at start`() {
        val code = mainActivityCode()

        assertTrue("AppNavHost wird direkt aufgerufen", Regex("""AppNavHost\(rememberNavController\(\)(, showWelcomeAtStart = showWelcome)?\)""").containsMatchIn(code))
        assertFalse("kein PermissionGate", code.contains("PermissionGate"))
        assertFalse("keine Anfrage beim Start", code.contains("RequestMultiplePermissions") || code.contains("requestedPermissions") || code.contains("requestPermissions"))
    }

    @Test
    fun `no composable of the app is called PermissionGate or PermissionRequiredScreen any more`() {
        val offenders = main.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { Regex("""\b(PermissionGate|PermissionRequiredScreen)\b""").containsMatchIn(it.readLines().filterNot { l -> l.trimStart().startsWith("//") || l.trimStart().startsWith("*") }.joinToString("\n")) }
            .map { it.name }.toList()

        assertTrue("globales Tor in $offenders", offenders.isEmpty())
    }

    @Test
    fun `the notifications are no longer asked by the app shell - only the prompt, the first connect and the reminder switch ask for them`() {
        val askers = main.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { Regex("""\brequestedPermissions\(|\boptionalPermissions\(""").containsMatchIn(it.readText()) }
            .map { it.name }.toSet()

        assertTrue("unerwartete Stellen, die Berechtigungen anfragen: $askers", askers.all { it in setOf("Permissions.kt", "BluetoothPermissionState.kt", "SettingsScreen.kt") })
    }

    @Test
    fun `the settings screen reads the paired devices only with the permission - no failed-connection summary for a user without it`() {
        val code = File(main, "ui/settings/SettingsScreen.kt").readText()

        assertTrue(
            "loadDevices muss den Stand der Berechtigung bekommen",
            Regex("""LaunchedEffect\(showAllBtDevices, bluetoothPermission\.granted\)\s*\{\s*vm\.loadDevices\(bluetoothPermission\.granted\)\s*\}""").containsMatchIn(code),
        )
    }
}
