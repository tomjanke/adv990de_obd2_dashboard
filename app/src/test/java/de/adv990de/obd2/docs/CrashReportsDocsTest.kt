package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die lokalen Absturzberichte (Entwurf `<intern>/superpowers/specs/2026-12-19-local-crash-reports-design.md`): das Formular, in das der Nutzer den Bericht einfuegt, der
 * Debug-Ausloeser (nur Debug-Build) und die Aussagen in den READMEs. Quelltext-Tests, die nur lesen.
 */
class CrashReportsDocsTest {

    private fun text(path: String): String {
        val f = File(projectRoot, path)
        assertTrue("$path fehlt", f.isFile)
        return f.readText()
    }

    private val formPath = ".github/ISSUE_TEMPLATE/crash_report.yml"
    private val emailAddress = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+""")

    @Test
    fun `the button of the crash report page opens the form that exists and puts nothing of the report in the address`() {
        val source = text("app/src/main/java/de/adv990de/obd2/ui/settings/CrashLogsScreen.kt")
        val url = Regex("""CRASH_ISSUE_FORM_URL\s*=\s*"([^"]+)"""").find(source)?.groupValues?.get(1)
        assertTrue("CRASH_ISSUE_FORM_URL fehlt", url != null)
        assertEquals("https://github.com/tomjanke/adv990de_obd2_dashboard/issues/new?template=crash_report.yml", url)
        assertTrue("Das Formular $formPath gibt es nicht unter dem Namen aus der Adresse", File(projectRoot, formPath).isFile)
        assertFalse("kein Berichtstext in der Adresse (Laenge und Datenschutz)", url!!.contains("body="))
    }

    @Test
    fun `the crash report form is bilingual, asks for the pasted report and warns that issues are public`() {
        val form = text(formPath)
        assertFalse("das Formular nennt eine E-Mail-Adresse", emailAddress.containsMatchIn(form))
        assertTrue("der Titel ist nicht zweisprachig", Regex("""(?m)^name:\s*".* / .*"\s*$""").containsMatchIn(form))
        assertTrue("es fehlt das Eingabefeld fuer den Bericht", Regex("""(?m)^ {4}id:\s*report\s*$""").containsMatchIn(form))
        assertTrue("der Bericht ist keine Pflicht", form.substringAfter("id: report").substringBefore("- type:").contains("required: true"))
        assertTrue("fehlender Hinweis (Englisch), dass Issues oeffentlich sind", form.contains("Issues are public"))
        assertTrue("fehlender Hinweis (Deutsch), dass Issues oeffentlich sind", form.contains("Issues sind öffentlich"))
        assertTrue("der Hinweis auf die private Meldung von Sicherheitsproblemen fehlt", form.contains("security/advisories/new"))
        val labels = Regex("""(?m)^\s+label:\s*"(.*)"\s*$""").findAll(form).map { it.groupValues[1] }.toList()
        assertTrue("ein Feld hat keine zweisprachige Beschriftung ($labels)", labels.isNotEmpty() && labels.all { " / " in it })
    }

    @Test
    fun `the crash trigger exists only in the debug source set`() {
        val receiver = File(projectRoot, "app/src/debug/java/de/adv990de/obd2/debug/DebugCrashReceiver.kt")
        assertTrue("DebugCrashReceiver fehlt in src/debug", receiver.isFile)
        val debugManifest = text("app/src/debug/AndroidManifest.xml")
        assertTrue("der Receiver ist im Debug-Manifest nicht eingetragen", debugManifest.contains("DebugCrashReceiver"))
        assertTrue("der Receiver ist nicht exportiert (adb am broadcast kaeme nicht heran)", Regex("""DebugCrashReceiver"[\s\S]*?android:exported="true"""").containsMatchIn(debugManifest))
        assertFalse("DebugCrashReceiver im Haupt-Manifest", text("app/src/main/AndroidManifest.xml").contains("DebugCrashReceiver"))
        assertFalse("DebugCrashReceiver im Haupt-Quelltext", File(projectRoot, "app/src/main").walkTopDown().filter { it.isFile }.any { it.readText().contains("DebugCrashReceiver") })
    }

    @Test
    fun `the READMEs say that crash reports stay on the device and nothing is sent automatically`() {
        val en = text("docs/README.en.md")
        val de = text("docs/README.de.md")
        val short = text("README.md")
        assertTrue("README.en.md: Aussage zu lokalen Absturzberichten fehlt", en.contains("no automatic crash reports"))
        assertTrue("README.de.md: Aussage zu lokalen Absturzberichten fehlt", de.contains("keine automatischen Absturzberichte"))
        assertTrue("README.md (en) fehlt", short.contains("no automatic crash reports"))
        assertTrue("README.md (de) fehlt", short.contains("keine automatischen Absturzberichte"))
        assertTrue("README.md (es) fehlt", short.contains("ningún informe de fallos automático"))
    }
}
