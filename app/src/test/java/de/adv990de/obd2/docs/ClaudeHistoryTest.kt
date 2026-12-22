package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CLAUDE.md wird in jeder Sitzung ganz geladen; Belege und Chronik stehen deshalb in
 * `docs/claude-history/feature-chronik.md` unter denselben Ueberschriften. Wer in CLAUDE.md eine
 * Ueberschrift umbenennt oder entfernt, zieht sie in der Chronik nach, sonst findet man den Abschnitt nicht.
 */
class ClaudeHistoryTest {

    private val chronicle = "docs/claude-history/feature-chronik.md"

    private fun headings(path: String): List<String> =
        File(projectRoot, path).readLines().filter { it.startsWith("## ") || it.startsWith("### ") }

    @Test
    fun `every section of the chronicle has a section of the same name in CLAUDE md, in the same order`() {
        val inClaude = headings("CLAUDE.md")
        val inChronicle = headings(chronicle)
        assertTrue("$chronicle hat keine Abschnitte", inChronicle.isNotEmpty())
        val orphans = inChronicle.filterNot { it in inClaude }
        assertEquals("Ueberschriften der Chronik ohne Gegenstueck in CLAUDE.md", emptyList<String>(), orphans)
        assertEquals("Reihenfolge wie in CLAUDE.md", inClaude.filter { it in inChronicle }, inChronicle)
    }

    @Test
    fun `CLAUDE md names the chronicle and the file exists`() {
        assertTrue("$chronicle fehlt", File(projectRoot, chronicle).isFile)
        assertTrue("CLAUDE.md nennt $chronicle nicht", File(projectRoot, "CLAUDE.md").readText().contains(chronicle))
    }
}
