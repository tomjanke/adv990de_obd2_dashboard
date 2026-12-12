package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Phase 2: every page's header is an [AppTopBar] (hairline in `outline`); a raw Material `TopAppBar(` elsewhere would lack it. */
class TopBarSourceTest {

    @Test
    fun `no raw TopAppBar call outside AppTopBar`() {
        val offenders = File(projectRoot, "app/src/main/java").walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "AppTopBar.kt" }
            .filter { Regex("""(?<![A-Za-z])TopAppBar\(""").containsMatchIn(it.readText()) }
            .map { it.name }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
