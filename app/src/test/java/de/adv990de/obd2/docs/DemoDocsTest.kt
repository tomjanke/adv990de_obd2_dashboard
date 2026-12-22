package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Demo-Modus und Einfuehrung (Entwurf `<intern>/superpowers/specs/2026-12-20-demo-mode-and-onboarding-design.md`): die READMEs nennen die Demo und die Koppelhilfe
 * (die Namen stehen so in der Oberflaeche), sagen, dass die Bluetooth-Berechtigung erst beim Verbinden gefragt wird, und CLAUDE.md hat den Abschnitt dazu und nennt
 * keinen "PermissionGate" mehr als aktiv. Quelltext-Tests, die nur lesen.
 */
class DemoDocsTest {

    private fun text(path: String): String {
        val f = File(projectRoot, path)
        assertTrue("$path fehlt", f.isFile)
        return f.readText()
    }

    private fun claude() = text("CLAUDE.md")

    /** CLAUDE.md samt den Bereichsregeln, die daraus ausgelagert sind (`.claude/rules/`). */
    private fun instructions() = claude() + File(projectRoot, ".claude/rules").listFiles().orEmpty().filter { it.extension == "md" }.sorted().joinToString("") { "\n" + it.readText() }

    @Test
    fun `the short README names the demo and the pairing help in all three languages`() {
        val short = text("README.md")
        val german = short.indexOf("\n## Deutsch\n")
        val spanish = short.indexOf("\n## Español\n")
        assertTrue("README.md: die Teile fehlen", german > 0 && spanish > german)
        val en = short.substring(0, german)
        val de = short.substring(german, spanish)
        val es = short.substring(spanish)
        for (needle in listOf("Look at the demo", "Pairing help", "simulated")) assertTrue("README.md (en) nennt '$needle' nicht", en.contains(needle))
        for (needle in listOf("Demo ansehen", "Koppelhilfe", "simuliert")) assertTrue("README.md (de) nennt '$needle' nicht", de.contains(needle))
        for (needle in listOf("Ver la demo", "Ayuda de emparejamiento", "simulad")) assertTrue("README.md (es) nennt '$needle' nicht", es.contains(needle))
    }

    @Test
    fun `the detailed READMEs name the demo, the welcome screen and the pairing help with the names of the app`() {
        val en = text("docs/README.en.md")
        val de = text("docs/README.de.md")
        for (needle in listOf("Look at the demo", "Pairing help", "Introduction", "simulated values")) assertTrue("README.en.md nennt '$needle' nicht", en.contains(needle))
        for (needle in listOf("Demo ansehen", "Koppelhilfe", "Einführung", "simulierte Werte")) assertTrue("README.de.md nennt '$needle' nicht", de.contains(needle))
    }

    @Test
    fun `the detailed READMEs say that nothing is recorded in the demo and that Bluetooth is asked for when connecting`() {
        val en = text("docs/README.en.md")
        val de = text("docs/README.de.md")
        assertTrue("README.en.md: 'nothing is saved' in the demo fehlt", en.contains("saves nothing") || en.contains("nothing is saved"))
        assertTrue("README.de.md: 'nichts gespeichert' in der Demo fehlt", de.contains("speichert nichts") || de.contains("nichts gespeichert"))
        assertTrue("README.en.md: Bluetooth wird beim Verbinden gefragt", en.contains("when you connect"))
        assertTrue("README.de.md: Bluetooth wird beim Verbinden gefragt", de.contains("beim Verbinden"))
    }

    @Test
    fun `no README calls the permission gate active - Bluetooth is no longer asked for at the start`() {
        for (path in ReadmeFiles.all) {
            val readme = ReadmeFiles.read(path)
            assertFalse("$path nennt noch PermissionGate", readme.contains("PermissionGate"))
            assertFalse("$path sagt noch, die App frage Bluetooth beim Start", readme.contains("only asks for Bluetooth and notifications at start") || readme.contains("fragt die App beim Start nur Bluetooth"))
        }
    }

    @Test
    fun `CLAUDE_md has the section on the demo and the introduction and pins the names that must not change`() {
        val claude = text(".claude/rules/demo-einfuehrung.md")
        assertTrue("CLAUDE.md: Abschnitt 'Demo-Modus und Einführung' fehlt", Regex("(?m)^### Demo-Modus und Einführung").containsMatchIn(claude))
        val section = claude.substringAfter("### Demo-Modus und Einführung").substringBefore("\n### ")
        for (needle in listOf("onboarding_done", "BtType.DEMO", "connection.demo", "connection.pairing_help", "info.onboarding", "welcome", "pairing_help", "OfflineGpsFlow", "BluetoothPermissionChecker")) {
            assertTrue("CLAUDE.md, Abschnitt Demo: '$needle' fehlt", section.contains(needle))
        }
        assertTrue("CLAUDE.md, Abschnitt Demo: der Gerätelauf fehlt", section.contains("**Gerätelauf (Pixel 8 Pro, Debug):**"))
        assertFalse("CLAUDE.md, Abschnitt Demo: der Platzhalter zum Gerätelauf steht noch da", section.contains("siehe Abschlussprüfung"))
    }

    @Test
    fun `CLAUDE_md names PermissionGate only as something that was removed`() {
        val offending = instructions().lines().withIndex().filter { (_, line) -> line.contains("PermissionGate") }
            .filterNot { (_, line) -> Regex("entfernt|entfällt|früher|vorher|bis 1\\.60|ersetzt|gab es|war |hieß|nicht mehr").containsMatchIn(line) }
            .map { it.index + 1 }
        assertTrue("CLAUDE.md nennt PermissionGate als aktiv in den Zeilen $offending", offending.isEmpty())
    }

    @Test
    fun `the counts in CLAUDE_md equal the real ones - texts, plurals and settings index entries`() {
        val claude = instructions()
        val strings = text("app/src/main/res/values/strings.xml")
        val texts = Regex("<string ").findAll(strings).count()
        val plurals = Regex("<plurals ").findAll(strings).count()
        assertTrue("CLAUDE.md nennt nicht '$texts Texte und $plurals Mengenformen' (Abschnitt Sprachen)", claude.contains("**$texts Texte und $plurals Mengenformen**"))
        val index = Regex("""SettingsIndexEntry\(SettingsCategory\.""").findAll(text("app/src/main/java/de/adv990de/obd2/ui/settings/SettingsSearch.kt")).count()
        assertEquals("der Index der Einstellungen", 36, index)
        assertTrue("CLAUDE.md nennt nicht '$index Einträge' für SETTINGS_INDEX", claude.contains("`SETTINGS_INDEX` ist die eine von Hand gepflegte Liste der durchsuchbaren Einstellungen, $index Einträge"))
    }
}
