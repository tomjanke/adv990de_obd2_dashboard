package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Ein Name der Navigationsleiste darf nicht zugleich der Name einer Gruppe der Einstellungen sein (Redesign Phase 1, Entscheidung 3):
 * der Reiter „Fahrzeug“ und eine Gruppe „Fahrzeug“ auf der Seite „Mehr“ waeren in jeder Sprache zwei verschiedene Orte mit demselben Namen.
 * Deshalb heisst die Gruppe „Fahrzeug & Tank“ (`settings_group_vehicle`). Der Test liest die drei `strings.xml` und prueft je Sprache,
 * dass kein `nav_*`-Wert einem `settings_group_*`-Wert gleicht.
 */
class NavLabelCollisionTest {

    private val resDir = File(projectRoot, "app/src/main/res")
    private val folders = listOf("values", "values-de", "values-es")

    private fun strings(folder: String): Map<String, String> {
        val file = File(resDir, "$folder/strings.xml")
        assertTrue("${file.relativeTo(projectRoot)} fehlt", file.isFile)
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val result = linkedMapOf<String, String>()
        for (i in 0 until root.childNodes.length) {
            val node = root.childNodes.item(i) as? Element ?: continue
            if (node.tagName == "string") result[node.getAttribute("name")] = node.textContent
        }
        return result
    }

    @Test
    fun theVehicleTab_isNotCalledLikeTheVehicleSettingsGroup_inAnyLanguage() {
        for (folder in folders) {
            val s = strings(folder)
            val tab = s.getValue("nav_vehicle")
            val group = s.getValue("settings_group_vehicle")
            assertFalse("$folder: Reiter und Einstellungsgruppe heissen beide „$tab“", tab == group)
        }
    }

    @Test
    fun noNavLabel_equalsTheNameOfASettingsGroup_inAnyLanguage() {
        for (folder in folders) {
            val s = strings(folder)
            val navLabels = s.filterKeys { it.startsWith("nav_") && it != "nav_back_desc" }
            val groups = s.filterKeys { it.startsWith("settings_group_") }
            assertTrue("$folder: keine nav_*-Texte gefunden", navLabels.isNotEmpty())
            assertTrue("$folder: keine settings_group_*-Texte gefunden", groups.isNotEmpty())
            for ((navKey, navValue) in navLabels) {
                for ((groupKey, groupValue) in groups) {
                    assertFalse(
                        "$folder: $navKey und $groupKey heissen beide „$navValue“",
                        navValue.trim().equals(groupValue.trim(), ignoreCase = true),
                    )
                }
            }
        }
    }

    @Test
    fun theVehicleSettingsGroup_isCalledVehicleAndFuel_inEachLanguage() {
        assertEquals("Vehicle & Fuel", strings("values").getValue("settings_group_vehicle").replace("&amp;", "&"))
        assertEquals("Fahrzeug & Tank", strings("values-de").getValue("settings_group_vehicle").replace("&amp;", "&"))
        assertEquals("Vehículo y depósito", strings("values-es").getValue("settings_group_vehicle"))
    }
}
