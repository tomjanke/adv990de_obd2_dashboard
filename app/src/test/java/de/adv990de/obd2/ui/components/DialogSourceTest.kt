package de.adv990de.obd2.ui.components

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Phase 2: every dialog is an [AppAlertDialog] (square, 1 dp outline, 56 dp rule applied once); a raw Material `AlertDialog(` elsewhere would be round and borderless. */
class DialogSourceTest {

    @Test
    fun `no raw AlertDialog call outside AppAlertDialog`() {
        val offenders = File(projectRoot, "app/src/main/java").walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "AppAlertDialog.kt" }
            .filter { Regex("""(?<![A-Za-z])AlertDialog\(""").containsMatchIn(it.readText()) }
            .map { it.name }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun `AppAlertDialog applies the touch target rule itself`() {
        val text = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/components/AppAlertDialog.kt").readText()
        assertEquals(true, text.contains("ProvideMinTouchTarget"))
    }
}
