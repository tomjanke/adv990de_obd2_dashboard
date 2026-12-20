package de.adv990de.obd2.ui.pairing

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regeln der Koppelhilfe, die nur der Quelltext und die Ressourcen zeigen: der Berechtigungsknopf kommt allein aus dem gemeinsamen Baustein (der sich bei erteilter Berechtigung
 * selbst ausblendet), die Schritte sind fuenf und stehen in allen Sprachen, und die ehrlichen Grenzen stehen im Text.
 */
class PairingHelpContentSourceTest {

    private val content: String by lazy { File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/pairing/PairingHelpContent.kt").readText() }

    private fun strings(dir: String): Map<String, String> {
        val xml = File(projectRoot, "app/src/main/res/$dir/strings.xml").readText()
        return Regex("""<string name="([^"]+)"[^>]*>([\s\S]*?)</string>""").findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun `the permission button comes only from the shared prompt - no button of its own that could stay when granted`() {
        assertTrue("der Berechtigungsknopf ist BluetoothPermissionPrompt", content.contains("BluetoothPermissionPrompt("))
        assertFalse("kein eigener Erteilen-Knopf neben dem Baustein", content.contains("R.string.permission_grant"))
        assertFalse("kein eigener Knopf in die App-Einstellungen neben dem Baustein", content.contains("R.string.permission_open_settings"))
    }

    @Test
    fun `there are exactly five numbered steps`() {
        assertEquals(5, PAIRING_STEPS.size)
        assertEquals(PAIRING_STEPS.size, PAIRING_STEPS.map { it.titleRes }.toSet().size)
    }

    @Test
    fun `every step has a title and a body in every language`() {
        for (dir in listOf("values", "values-de", "values-es")) {
            val s = strings(dir)
            for (n in 1..5) {
                assertTrue("$dir: pairing_step_${n}_title", !s["pairing_step_${n}_title"].isNullOrBlank())
                assertTrue("$dir: pairing_step_${n}_body", !s["pairing_step_${n}_body"].isNullOrBlank())
            }
        }
    }

    @Test
    fun `the PIN is called usually and not a fact - it is not tested with the adapter`() {
        assertTrue(strings("values-de").getValue("pairing_step_2_body").contains("meist"))
        assertTrue(strings("values")["pairing_step_2_body"]!!.contains("usually"))
        assertTrue(strings("values-es")["pairing_step_2_body"]!!.contains("suele"))
    }

    @Test
    fun `the limits are said plainly`() {
        val de = strings("values-de")
        assertTrue(de.getValue("pairing_limit_classic").contains("nur klassisches Bluetooth"))
        assertTrue(de.getValue("pairing_limit_standard").contains("Nicht jedes Motorrad hat Standard-OBD2"))
        assertTrue(de.getValue("pairing_limit_report").contains("Verbindungsbericht"))
        val en = strings("values")
        assertTrue(en.getValue("pairing_limit_classic").contains("only classic Bluetooth"))
        assertTrue(en.getValue("pairing_limit_standard").contains("Not every motorcycle has standard OBD2"))
        assertTrue(en.getValue("pairing_limit_report").contains("connection report"))
    }

    @Test
    fun `the German text speaks to the reader in the du form`() {
        val body = strings("values-de").filterKeys { it.startsWith("pairing_") }.values.joinToString(" ")
        assertFalse("Sie-Form in der Koppelhilfe", Regex("""\b(Sie|Ihr|Ihre|Ihren|Ihnen)\b""").containsMatchIn(body))
    }
}
