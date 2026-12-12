package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Phase 2: all hairlines go through [AppHorizontalDivider] / [AppVerticalDivider] (1 dp, `outline`). The one raw Material divider that stayed above the dashboard's fuel gauge row
 * is gone since Phase 5 (the row moved into the header line), so nothing but `Hairlines.kt` calls Material's dividers.
 */
class DividerSourceTest {

    private val raw = Regex("""(?<![A-Za-z])(HorizontalDivider|VerticalDivider)\(""")

    private val allowed = mapOf(
        "Hairlines.kt" to "the one place that wraps Material's dividers",
    )

    private fun uiSources() = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `no raw divider outside the allowed files`() {
        val offenders = uiSources().filter { it.name !in allowed && raw.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun `every allowed exception still has a raw divider`() {
        val byName = uiSources().associateBy { it.name }
        for ((name, why) in allowed) {
            assertTrue("$name ($why) no longer calls a raw divider: remove it from the list", raw.containsMatchIn(byName.getValue(name).readText()))
        }
    }
}
