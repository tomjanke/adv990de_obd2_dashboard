package de.adv990de.obd2.ui.logbook

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Der Zeitraum der Auswertung muss vom ViewModel bis zu den Chips und zurueck durchgereicht werden — die Screens mit Hilt sind im Geraete-Test nicht ohne Weiteres zu bauen (s. `MapLayerWiringSourceTest`),
 * dieser Test liest den Quelltext.
 */
class StatsRangeWiringSourceTest {
    private fun source(name: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/logbook/$name").readText()

    @Test
    fun `the logbook screen reads the range from its view model and hands it and the tap to the cards`() {
        val s = source("LogbookScreen.kt")
        assertTrue(s.contains("val range by vm.range.collectAsStateWithLifecycle()"))
        assertTrue(s.contains("range = range, onRangeTap = vm::onRangeTap"))
    }

    @Test
    fun `the detail screen reads the range from its view model and hands it and the tap to the body`() {
        val s = source("LogbookStatsScreen.kt")
        assertTrue(s.contains("val range by vm.range.collectAsStateWithLifecycle()"))
        assertTrue(s.contains("LogbookStatsBody(state, Modifier.padding(padding), range, vm::onRangeTap)"))
        // Beide Listen (Tanken, Oel/Kuehlfluessigkeit) haben die Chips als erstes Element.
        assertEquals(2, Regex("""item\(key = "range"\) \{ StatsRangeChips\(range, onRangeTap""").findAll(s).count())
    }

    @Test
    fun `both view models read the same shared state and not their own`() {
        assertTrue(source("LogbookViewModel.kt").contains("private val statsRange: LogbookStatsRange"))
        assertTrue(source("LogbookStatsViewModel.kt").contains("private val statsRange: LogbookStatsRange"))
        val data = File(projectRoot, "app/src/main/java/de/adv990de/obd2/data/LogbookStatsRange.kt").readText()
        assertTrue("der Zustand muss ein Singleton sein, sonst sehen Logbuch und Detailseite verschiedene Wahlen", data.contains("@Singleton\nclass LogbookStatsRange"))
        assertTrue("nur im Speicher: kein DataStore", !data.contains("DataStore") && !data.contains("AppPreferences"))
    }

    @Test
    fun `the maintenance overview and the list are not narrowed by the range`() {
        val s = source("LogbookViewModel.kt")
        assertTrue(s.contains("logbookInsights(entries, range.since(today()))"))
        // Die Liste und die Uebersicht lesen `visible`, nicht den Zeitraum.
        assertTrue(s.contains("combine(visible, _filter) { all, filter -> all.filter { filter.matches(it.type) } }"))
    }
}
