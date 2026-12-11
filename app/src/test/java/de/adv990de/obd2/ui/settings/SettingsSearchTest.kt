package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pure search over the settings index: normalisation, word matching and ranking. */
class SettingsSearchTest {

    private var nextRow = 0

    private fun entry(
        title: String,
        summary: String = "",
        categoryTitle: String = "Category",
        category: SettingsCategory = SettingsCategory.Display,
    ): ResolvedSettingsEntry = ResolvedSettingsEntry(
        entry = SettingsIndexEntry(category, "test.row${nextRow++}", R.string.settings_gps_speed),
        title = title,
        summary = summary,
        categoryTitle = categoryTitle,
    )

    private fun titles(result: List<ResolvedSettingsEntry>) = result.map { it.title }

    @Test
    fun emptyAndBlankQueriesFindNothing() {
        val all = listOf(entry("Speed from GPS"))
        assertTrue(searchSettings("", all).isEmpty())
        assertTrue(searchSettings("   \t ", all).isEmpty())
    }

    @Test
    fun matchingIgnoresCaseAndAccents() {
        val vehicle = entry("Reserve", categoryTitle = "Vehículo y depósito")
        val de = entry("Reserve", categoryTitle = "Fahrzeug & Tank")
        assertEquals(listOf(vehicle), searchSettings("vehiculo", listOf(vehicle, de)))
        assertEquals(listOf(vehicle), searchSettings("VEHÍCULO", listOf(vehicle, de)))
        assertEquals(listOf(de), searchSettings("fahrzeug", listOf(vehicle, de)))
    }

    @Test
    fun eszettMatchesSs() {
        val e = entry("Straße der Einstellungen")
        assertEquals(listOf(e), searchSettings("strasse", listOf(e)))
        assertEquals(listOf(e), searchSettings("straße", listOf(e)))
        val ss = entry("Strasse")
        assertEquals(listOf(ss), searchSettings("straße", listOf(ss)))
    }

    @Test
    fun allWordsMustMatch() {
        val both = entry("Alarm", summary = "Voltage below the limit")
        val one = entry("Alarm", summary = "Coolant above the limit")
        assertEquals(listOf(both), searchSettings("alarm voltage", listOf(both, one)))
        assertTrue(searchSettings("alarm nonexistent", listOf(both, one)).isEmpty())
    }

    @Test
    fun wordsMayBeSpreadOverTitleSummaryAndCategory() {
        val e = entry("Reserve", summary = "Mark on the bar", categoryTitle = "Vehicle")
        assertEquals(listOf(e), searchSettings("vehicle reserve bar", listOf(e)))
    }

    @Test
    fun titlePrefixRanksBeforeSummaryHits() {
        val summaryHit = entry("Alarm", summary = "uses gps")
        val titleContains = entry("Speed from GPS")
        val titlePrefix = entry("GPS speed")
        val result = searchSettings("gps", listOf(summaryHit, titleContains, titlePrefix))
        assertEquals(listOf("GPS speed", "Speed from GPS", "Alarm"), titles(result))
    }

    @Test
    fun orderIsStableForEqualRank() {
        val a = entry("GPS one")
        val b = entry("GPS two")
        val c = entry("GPS three")
        assertEquals(listOf(a, b, c), searchSettings("gps", listOf(a, b, c)))
        assertEquals(listOf(c, a, b), searchSettings("gps", listOf(c, a, b)))
    }

    @Test
    fun regexCharactersAreLiteral() {
        val all = listOf(entry("Speed from GPS", summary = "plain text"))
        for (q in listOf(".*", "(", "[", "\\", "a|b", "+", "?")) {
            assertTrue("query '$q'", searchSettings(q, all).isEmpty())
        }
        val dotted = entry("Reserve (km)")
        assertEquals(listOf(dotted), searchSettings("(km)", listOf(dotted)))
    }

    @Test
    fun veryLongQueryIsCut_andDoesNotThrow() {
        val e = entry("Speed from GPS")
        val long = "gps " + "x".repeat(10_000)
        // cut to 64 characters: the first word survives, the rest is cut and the entry no longer needs to contain it
        val result = searchSettings(long, listOf(e))
        assertTrue(result.isEmpty())
    }

    @Test
    fun aQueryLongerThanTheLimitOnlyUsesItsFirst64Characters() {
        val e = entry("alpha beta")
        // 'alpha ' is 6 chars, then 58 spaces keep the query at the limit; the word after the cut is ignored
        val query = "alpha " + " ".repeat(58) + "doesnotmatch"
        assertEquals(listOf(e), searchSettings(query, listOf(e)))
    }

    @Test
    fun normalizeForSearchLowercasesFoldsAccentsAndCollapsesWhitespace() {
        assertEquals("vehiculo y deposito", normalizeForSearch("  Vehículo   y\tDepósito "))
        assertEquals("strasse", normalizeForSearch("Straße"))
        assertEquals("grosse", normalizeForSearch("GROẞE"))
        assertEquals("", normalizeForSearch("   "))
    }
}
