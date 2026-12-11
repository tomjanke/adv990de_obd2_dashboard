package de.adv990de.obd2.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pure parts of the search UI: which index entries exist in a build, and where a row sits in the detail list. */
class SettingsSearchUiTest {

    private fun text(id: Int) = "res$id"

    @Test
    fun theCrashReportingEntryExistsOnlyWhenCrashReportingIsBuiltIn() {
        val without = resolveSettingsIndex(crashReportingAvailable = false, text = ::text)
        val with = resolveSettingsIndex(crashReportingAvailable = true, text = ::text)

        assertFalse(without.any { it.entry.requiresCrashReporting })
        assertEquals(SETTINGS_INDEX.size - 1, without.size)
        assertEquals(SETTINGS_INDEX.size, with.size)
        assertEquals(1, with.count { it.entry.requiresCrashReporting })
    }

    @Test
    fun anEntryIsResolvedWithTitleSummaryAndCategoryTitle() {
        val resolved = resolveSettingsIndex(true, ::text)
        val gps = resolved.first { it.entry.rowId == "display.gps_speed" }
        assertEquals(text(gps.entry.titleRes), gps.title)
        assertEquals(text(gps.entry.summaryRes!!), gps.summary)
        assertEquals(text(SettingsCategory.Display.titleRes), gps.categoryTitle)
    }

    @Test
    fun anEntryWithoutADescriptionHasAnEmptySummary() {
        val theme = resolveSettingsIndex(true, ::text).first { it.entry.rowId == "display.theme" }
        assertEquals("", theme.summary)
    }

    private fun rows(vararg ids: String) = ids.map { SettingsRow(it) {} }

    @Test
    fun theIndexOfARowIsItsPositionPlusTheItemsInFrontOfIt() {
        val list = rows("display.a", "display.b", "display.c")
        assertEquals(2, settingsDetailItemIndex(SettingsCategory.Display, list, "display.c", hasConnectionError = false, showHeader = false))
        assertEquals(3, settingsDetailItemIndex(SettingsCategory.Display, list, "display.c", hasConnectionError = false, showHeader = true))
    }

    @Test
    fun theConnectionErrorCountsOnlyInTheConnectionCategory() {
        val list = rows("connection.a", "connection.b")
        assertEquals(2, settingsDetailItemIndex(SettingsCategory.Connection, list, "connection.b", hasConnectionError = true, showHeader = false))
        assertEquals(3, settingsDetailItemIndex(SettingsCategory.Connection, list, "connection.b", hasConnectionError = true, showHeader = true))
        assertEquals(1, settingsDetailItemIndex(SettingsCategory.Connection, list, "connection.b", hasConnectionError = false, showHeader = false))
        val other = rows("display.a", "display.b")
        assertEquals(1, settingsDetailItemIndex(SettingsCategory.Display, other, "display.b", hasConnectionError = true, showHeader = false))
    }

    @Test
    fun aMissingRowHasNoIndex() {
        assertNull(settingsDetailItemIndex(SettingsCategory.Display, rows("display.a"), "display.zzz", hasConnectionError = false, showHeader = true))
        assertNull(settingsDetailItemIndex(SettingsCategory.Display, emptyList(), "display.a", hasConnectionError = false, showHeader = false))
    }

    @Test
    fun theHighlightIsTwoSeconds() {
        assertTrue(SEARCH_HIGHLIGHT_MS == 2000L)
    }
}
