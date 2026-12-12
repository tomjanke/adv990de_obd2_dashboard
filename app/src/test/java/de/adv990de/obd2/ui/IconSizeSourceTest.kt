package de.adv990de.obd2.ui

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * "Iconography" (CLAUDE.md): Symbole stehen in 20 dp (inline), 24 dp (Toolbar), 32 dp (Kacheln) oder 48 dp (Leerzustand). Dieser Test haelt fest, dass jeder
 * `Icon(`-Aufruf mit einer **festen** Groesse (`size(<n>.dp)`) auf diesem Raster liegt. Ein Symbol ohne eigene Groesse hat Materials 24 dp. Eine Groesse
 * ueber eine benannte Konstante sieht der Test nicht (Grenze). Ausnahmen stehen mit Grund in [exceptions]; ein Eintrag, der keiner mehr ist, faellt auf.
 * Die Oelkanne (`ic_oil_can`, 40,5 x 16 dp) ist ein `Image`, kein `Icon`, und per Entscheidung des Nutzers ausgenommen; Dashboard-Masse sind Phase 5.
 */
class IconSizeSourceTest {

    private val grid = setOf(20.0, 24.0, 32.0, 48.0)

    /** "Datei:Groesse" -> Grund. Heute leer: alle festen Symbolgroessen liegen auf dem Raster. */
    private val exceptions = emptyMap<String, String>()

    private data class Found(val file: String, val size: Double, val line: Int)

    private fun found(): List<Found> {
        val result = mutableListOf<Found>()
        File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui").walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            for (m in Regex("""(?<![A-Za-z])Icon\(""").findAll(text)) {
                var depth = 1
                var i = m.range.last + 1
                while (depth > 0 && i < text.length) {
                    when (text[i]) { '(', '[', '{' -> depth++; ')', ']', '}' -> depth-- }
                    i++
                }
                val body = text.substring(m.range.last + 1, i - 1)
                for (s in Regex("""(?:size|requiredSize)\(\s*([0-9.]+)\.dp\s*\)""").findAll(body)) {
                    result += Found(file.name, s.groupValues[1].toDouble(), text.substring(0, m.range.first).count { it == '\n' } + 1)
                }
            }
        }
        return result
    }

    @Test
    fun `every fixed icon size is on the grid or listed with a reason`() {
        val offenders = found().filter { it.size !in grid && "${it.file}:${it.size}" !in exceptions }.map { "${it.file}:${it.line} ${it.size} dp" }
        assertEquals("Symbolgroessen ausserhalb von 20/24/32/48 dp: $offenders", emptyList<String>(), offenders)
    }

    @Test
    fun `the audit sees the known icon sizes`() {
        val files = found().map { it.file to it.size }
        assertTrue("EmptyState 48 dp gefunden: $files", "EmptyState.kt" to 48.0 in files)
        assertTrue("AlarmBanner 32 dp gefunden: $files", "AlarmBanner.kt" to 32.0 in files)
    }

    @Test
    fun `every exception is still needed`() {
        val keys = found().map { "${it.file}:${it.size}" }.toSet()
        assertTrue("Veraltete Ausnahmen: ${exceptions.keys - keys}", (exceptions.keys - keys).isEmpty())
    }
}
