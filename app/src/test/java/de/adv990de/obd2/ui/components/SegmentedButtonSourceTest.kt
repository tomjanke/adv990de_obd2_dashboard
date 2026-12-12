package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Phase 2: every segmented button goes through [AppSegmentedButton] (square, no check mark, one place for the
 * rule). A raw Material `SegmentedButton(` or `SegmentedButtonDefaults.itemShape` anywhere else would bring back
 * the rounded ends or the check mark on exactly that row.
 */
class SegmentedButtonSourceTest {

    private val main = File(projectRoot, "app/src/main/java")

    private fun offenders(pattern: Regex): List<String> = main.walkTopDown()
        .filter { it.isFile && it.extension == "kt" && it.name != "AppSegmentedButton.kt" }
        .filter { pattern.containsMatchIn(it.readText()) }
        .map { it.name }
        .toList()

    @Test
    fun `no raw SegmentedButton call outside AppSegmentedButton`() {
        assertEquals(emptyList<String>(), offenders(Regex("""(?<![A-Za-z])SegmentedButton\(""")))
    }

    @Test
    fun `no raw itemShape outside AppSegmentedButton`() {
        assertEquals(emptyList<String>(), offenders(Regex("""SegmentedButtonDefaults\.itemShape""")))
    }
}
