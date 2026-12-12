package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Phase 2: all hairlines go through [AppHorizontalDivider] / [AppVerticalDivider] (1 dp, `outline`). The only raw Material divider
 * left is the one above the fuel gauge row on the dashboard — its arrangement is Phase 5 (spec: dashboard layout untouched in Phase 2).
 */
class DividerSourceTest {

    private val raw = Regex("""(?<![A-Za-z])(HorizontalDivider|VerticalDivider)\(""")

    private val allowed = mapOf(
        "Hairlines.kt" to "the one place that wraps Material's dividers",
        "FuelGaugeRow.kt" to "dashboard fuel row: arrangement is Phase 5",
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
