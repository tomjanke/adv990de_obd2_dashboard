package de.adv990de.obd2.ui.settings

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Binds [SETTINGS_INDEX] to the real rows: the index is a hand-kept list, the rows are composables, so only the source text can say whether
 * the two still belong together.
 */
class SettingsIndexSourceTest {

    private val settingsDir = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/settings")

    private val sources: Map<String, String> by lazy {
        settingsDir.listFiles { f -> f.extension == "kt" }!!.associate { it.name to it.readText() }
    }

    private val rowLiteral = Regex("""SettingsRow\(\s*"([a-z][^"\s…]*)"""")

    /** Every `SettingsRow("…")` id literal in the settings sources (the device rows have a computed id and show up with their `connection.device.` prefix). */
    private val rowIds: Set<String> by lazy {
        sources.values.flatMap { rowLiteral.findAll(it).map { m -> m.groupValues[1] }.toList() }.toSet()
    }

    /** Rows that are not settings of their own, each with the reason. Everything else must be in the index. */
    private val exempt: Map<String, String> = mapOf(
        "connection.no_devices" to "empty-state text, not a setting",
        "connection.devices_divider" to "a divider",
        "display.weather_permission_hint" to "permission hint under the hide-nav switch, not a setting",
        "display.gps_permission_hint" to "permission hint under the GPS switch, not a setting",
        "alarms.notifications_hint" to "notification hint under the alarms, not a setting",
        "connection.bluetooth_permission_hint" to "permission prompt of the connection category (only without the Bluetooth permission), not a setting",
        "vehicle.maintenance_reminders_hint" to "notification hint under the maintenance reminder switch, not a setting",
    )

    /** Conditional child rows: they exist only while their parent switch is on, so their index entries point at the parent row. */
    private val conditionalChildren: Map<String, String> = mapOf(
        "alarms.voltage_notice" to "alarms.voltage_enabled",
        "alarms.voltage_warning" to "alarms.voltage_enabled",
        "alarms.coolant_notice" to "alarms.coolant_enabled",
        "alarms.coolant_warning" to "alarms.coolant_enabled",
        "display.roadbook_sensitivity" to "display.roadbook",
    )

    /** Computed row ids that are covered by a prefix rather than a literal. */
    private val computedPrefixes = listOf("connection.device.")

    /** Row ids that several index entries may share, each with the reason (the entries are children of a row that only exists conditionally). */
    private val intentionallyShared: Set<String> = setOf(
        "alarms.voltage_enabled", // the two voltage thresholds exist only while the voltage alarm is on
        "alarms.coolant_enabled", // the two coolant thresholds exist only while the coolant alarm is on
        "display.roadbook", // the sensitivity exists only while the roadbook is on
        "display.rpm_threshold", // blink threshold and dynamic scaling are two settings in one row
    )

    @Test
    fun everyIndexRowIdExistsAsASettingsRow() {
        val missing = SETTINGS_INDEX.map { it.rowId }.filter { it !in rowIds }
        assertTrue("index entries without a SettingsRow(\"…\") literal: $missing", missing.isEmpty())
    }

    @Test
    fun everySettingsRowIsIndexedOrExemptWithAReason() {
        val indexed = SETTINGS_INDEX.map { it.rowId }.toSet()
        for ((id, reason) in exempt) {
            assertTrue("exemption for $id needs a reason", reason.isNotBlank())
            assertTrue("exemption for $id names no existing row", id in rowIds)
            assertTrue("exempt row $id is also indexed: drop the exemption", id !in indexed)
        }
        for ((child, parent) in conditionalChildren) {
            assertTrue("child row $child names no existing row", child in rowIds)
            assertTrue("parent $parent of $child is not indexed", parent in indexed)
            assertTrue("conditional child $child is also indexed itself", child !in indexed)
        }
        val unaccounted = rowIds.filter { id ->
            id !in indexed && id !in exempt && id !in conditionalChildren &&
                computedPrefixes.none { id.startsWith(it) }
        }
        assertTrue("rows that are neither indexed nor exempt: $unaccounted", unaccounted.isEmpty())
    }

    /** The source files that can hold rows or their content; the index file itself is left out, it names every title and would make the check trivially true. */
    private val rowSources: Map<String, String> by lazy { sources.filterKeys { it != "SettingsSearch.kt" } }

    /**
     * The text of the row with [rowId]: from its `SettingsRow("…")` literal to the next row literal (or the end of the file).
     * Row-window check, not file-level: a title must stand in its own row (or in a component that row calls, see below).
     */
    private fun rowRegion(rowId: String): String {
        for (text in rowSources.values) {
            val start = Regex("""SettingsRow\(\s*"${Regex.escape(rowId)}"""").find(text)?.range?.first ?: continue
            val next = rowLiteral.find(text, start + 1)?.range?.first ?: text.length
            return text.substring(start, next)
        }
        error("no SettingsRow literal for $rowId")
    }

    @Test
    fun everyIndexTitleResourceIsUsedByItsRow() {
        for (e in SETTINGS_INDEX) {
            val name = titleName(e)
            val usage = Regex("""R\.string\.${Regex.escape(name)}\b""")
            // A shared parent row also covers its conditional children (the thresholds, the sensitivity).
            val regions = listOf(rowRegion(e.rowId)) + conditionalChildren.filterValues { it == e.rowId }.keys.map(::rowRegion)
            val inRow = regions.any { usage.containsMatchIn(it) }
            // Some rows only call a component (`ThemePickerItem`, `RpmThresholdSection`, `FuelRangeSettingRow`) that holds the title:
            // then the title must stand in a file whose function the row calls.
            val viaComponent = !inRow && rowSources.values.any { file ->
                usage.containsMatchIn(file) &&
                    Regex("""\bfun\s+(\w+)\(""").findAll(file).any { fn ->
                        regions.any { Regex("""\b${Regex.escape(fn.groupValues[1])}\(""").containsMatchIn(it) }
                    }
            }
            assertTrue("title R.string.$name of ${e.rowId} is used neither in its row nor in a component the row calls", inRow || viaComponent)
        }
    }

    @Test
    fun indexIsUniquePerRowId_orIntentionallyShared() {
        val byRow = SETTINGS_INDEX.groupBy { it.rowId }
        for ((rowId, entries) in byRow) {
            if (entries.size == 1) continue
            assertTrue("rowId $rowId is shared by ${entries.size} entries but not documented as intentional", rowId in intentionallyShared)
        }
        for (rowId in intentionallyShared) {
            assertTrue("documented shared row $rowId has fewer than two entries: drop it from the list", (byRow[rowId]?.size ?: 0) >= 2)
        }
        val titles = SETTINGS_INDEX.map { it.titleRes }
        assertEquals("a title resource appears twice", titles.size, titles.toSet().size)
    }

    @Test
    fun everyCategoryAppearsInTheIndex() {
        assertEquals(SettingsCategory.entries.toSet(), SETTINGS_INDEX.map { it.category }.toSet())
    }

    @Test
    fun theRowIdPrefixMatchesTheCategory() {
        for (e in SETTINGS_INDEX) {
            assertTrue(
                "${e.rowId} is indexed under ${e.category}",
                e.rowId.startsWith(e.category.name.lowercase() + "."),
            )
        }
    }

    @Test
    fun onlyTheCrashReportingEntryRequiresCrashReporting() {
        assertEquals(listOf("info.crash_reports"), SETTINGS_INDEX.filter { it.requiresCrashReporting }.map { it.rowId })
    }

    /** The resource name of an entry's title, via the R class (the resource ids are plain ints). */
    private fun titleName(e: SettingsIndexEntry): String {
        val fields = de.adv990de.obd2.R.string::class.java.fields
        return fields.first { it.getInt(null) == e.titleRes }.name
    }

    @Test
    fun theIntroductionRowIsIndexed_andTheIndexIsInPageOrderForTheConnectionRows() {
        assertEquals("the index has 36 entries since the introduction row", 36, SETTINGS_INDEX.size)
        val onboarding = SETTINGS_INDEX.single { it.rowId == "info.onboarding" }
        assertEquals(SettingsCategory.Info, onboarding.category)
        val ids = SETTINGS_INDEX.map { it.rowId }
        assertTrue("pairing help comes after the show-all-devices row, like on the page", ids.indexOf("connection.show_all_devices") < ids.indexOf("connection.pairing_help"))
        assertTrue(ids.indexOf("connection.pairing_help") < ids.indexOf("connection.watchdog_timeout"))
    }

    @Test
    fun pairingHelpIsNotFollowedByTwoHairlines() {
        // Die Zeile der Koppelhilfe traegt keine eigene Trennlinie: "connection.devices_divider" folgt direkt (sonst doppelte Haarlinie).
        val sections = sources.getValue("SettingsSections.kt")
        val region = sections.substring(sections.indexOf("SettingsRow(\"connection.pairing_help\")")).substringBefore("SettingsRow(\"connection.devices_divider\")")
        assertTrue(!region.contains("AppHorizontalDivider()"))
    }
}
