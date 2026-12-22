package de.adv990de.obd2.docs

import de.adv990de.obd2.projectRoot
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bereichsregeln in `.claude/rules/` laden nur, wenn eine Datei zu ihren `paths` passt. Ein umbenanntes
 * Paket oder eine verschobene Datei wuerde eine Regel also still abschalten — das faengt dieser Test.
 */
class ClaudeRulesTest {

    private val rules: List<File> by lazy {
        File(projectRoot, ".claude/rules").listFiles().orEmpty().filter { it.extension == "md" }.sorted()
    }

    private val claude: String by lazy { File(projectRoot, "CLAUDE.md").readText() }

    private val projectFiles: List<String> by lazy {
        val skipped = setOf(".git", ".gradle", "build", ".superpowers", ".idea", "local")
        projectRoot.walkTopDown()
            .onEnter { it.name !in skipped }
            .filter { it.isFile }
            .map { it.relativeTo(projectRoot).invariantSeparatorsPath }
            .toList()
    }

    private fun patterns(rule: File): List<String> {
        val text = rule.readText()
        assertTrue("${rule.name} beginnt nicht mit einem Frontmatter", text.startsWith("---\n"))
        val frontmatter = text.removePrefix("---\n").substringBefore("\n---\n")
        assertTrue("${rule.name} hat kein 'paths:' und wuerde immer geladen", frontmatter.startsWith("paths:"))
        return Regex("""- "(.+)"""").findAll(frontmatter).map { it.groupValues[1] }.toList()
    }

    // Die hier benutzten Muster: `**/` beliebig viele Verzeichnisse, `**` alles, `*` innerhalb eines Namens.
    private fun regex(glob: String): Regex {
        val body = Regex("""\*\*/|\*\*|\*|[^*]+""").findAll(glob).joinToString("") {
            when (it.value) {
                "**/" -> "(?:.*/)?"
                "**" -> ".*"
                "*" -> "[^/]*"
                else -> Regex.escape(it.value)
            }
        }
        return Regex(body)
    }

    @Test
    fun `every path pattern of every rule matches at least one file`() {
        assertTrue("keine Regeldateien gefunden", rules.isNotEmpty())
        val dead = rules.flatMap { rule ->
            val patterns = patterns(rule)
            assertTrue("${rule.name} nennt keine Muster", patterns.isNotEmpty())
            patterns.filterNot { pattern -> regex(pattern).let { r -> projectFiles.any(r::matches) } }.map { "${rule.name}: $it" }
        }
        assertEquals("Muster ohne passende Datei", emptyList<String>(), dead)
    }

    @Test
    fun `CLAUDE md names every rule file and names none that is missing`() {
        val named = Regex("""\.claude/rules/([a-z0-9-]+\.md)""").findAll(claude).map { it.groupValues[1] }.toSortedSet()
        assertEquals(rules.map { it.name }.toSortedSet(), named)
    }

    @Test
    fun `every section in a rule file keeps its heading in CLAUDE md`() {
        val headings = claude.lines().filter { it.startsWith("### ") }.toSet()
        val orphans = rules.flatMap { rule -> rule.readLines().filter { it.startsWith("### ") && it !in headings }.map { "${rule.name}: $it" } }
        assertEquals(emptyList<String>(), orphans)
    }

    @Test
    fun `no rule file is larger than the limit for on-demand files of the smallest context window`() {
        // Claude Code liefert von einer groesseren Datei nur den Anfang (code.claude.com/docs/en/memory: 40 000 Zeichen bei 200K).
        val tooLarge = rules.filter { it.readText().length > 40_000 }.map { "${it.name}: ${it.readText().length}" }
        assertEquals(emptyList<String>(), tooLarge)
    }
}
