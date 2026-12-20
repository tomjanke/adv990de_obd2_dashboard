package de.adv990de.obd2.ui.pairing

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Der Weg in die Bluetooth-Einstellungen der Koppelhilfe: die Entscheidung "welcher Handler, was bei keinem" ist [startFirstResolvable] (rein, mit einer Attrappe fuer das Starten);
 * dass [bluetoothSettingsIntent] wirklich `Settings.ACTION_BLUETOOTH_SETTINGS` traegt, liest der Geraete-Test am echten `Intent` (die JVM-Attrappe von `Intent` liefert `null`)
 * und dieser Test am Quelltext.
 */
class PairingHelpIntentTest {

    private val screenSource: String by lazy {
        File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/pairing/PairingHelpScreen.kt").readText()
    }

    @Test
    fun `the Bluetooth settings action is the one Android documents`() {
        assertEquals("android.settings.BLUETOOTH_SETTINGS", Settings.ACTION_BLUETOOTH_SETTINGS)
    }

    @Test
    fun `bluetoothSettingsIntent is built from that action and nothing else`() {
        val body = screenSource.substringAfter("fun bluetoothSettingsIntent()").substringBefore("\n}\n").substringBefore("\n\n")
        assertTrue("bluetoothSettingsIntent muss Settings.ACTION_BLUETOOTH_SETTINGS nutzen: $body", body.contains("Intent(Settings.ACTION_BLUETOOTH_SETTINGS)"))
    }

    @Test
    fun `the first handler that exists is started and the others are not`() {
        val started = mutableListOf<Intent>()
        val first = Intent()
        val second = Intent()

        val ok = startFirstResolvable(listOf(first, second)) { started += it }

        assertTrue(ok)
        assertEquals(listOf(first), started)
    }

    @Test
    fun `without a handler for the first intent the next one is tried`() {
        val tried = mutableListOf<Intent>()
        val first = Intent()
        val second = Intent()

        val ok = startFirstResolvable(listOf(first, second)) {
            tried += it
            if (it === first) throw ActivityNotFoundException()
        }

        assertTrue(ok)
        assertEquals(listOf(first, second), tried)
    }

    @Test
    fun `when nothing can be started the result is false and nothing is thrown`() {
        val ok = startFirstResolvable(listOf(Intent(), Intent())) { throw ActivityNotFoundException() }

        assertFalse(ok)
    }

    @Test
    fun `an empty list starts nothing`() {
        assertFalse(startFirstResolvable(emptyList()) { throw AssertionError("must not start") })
    }

    @Test
    fun `the fallback chain ends in the general settings`() {
        // Ohne Handler fuer die Bluetooth-Einstellungen oeffnet sich wenigstens die Einstellungs-App; erst danach gilt "nicht moeglich".
        assertTrue(screenSource.contains("Settings.ACTION_SETTINGS"))
        assertTrue(screenSource.contains("startFirstResolvable("))
    }
}
