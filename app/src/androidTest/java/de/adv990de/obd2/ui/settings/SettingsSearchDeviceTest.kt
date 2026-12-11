package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.ProvideMinTouchTarget
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

/**
 * Die Suche über alle Einstellungen im Host: Lupe in der Kopfleiste, Textfeld, Ergebnisliste statt Inhalt, Sprung zur Zeile mit Markierung.
 * Jeder Ablauf läuft in beiden Layouts (`layoutOverride`), damit er in jeder Ausrichtung des Geräts gleich ist.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SettingsSearchDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

    @Inject
    lateinit var appPreferences: AppPreferences

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun str(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun launch(layout: SettingsLayout, initialCategory: SettingsCategory? = null) {
        composeRule.setContent {
            SettingsScreen(navController = rememberNavController(), initialCategory = initialCategory, layoutOverride = layout)
        }
        composeRule.waitForIdle()
    }

    private fun category(category: SettingsCategory) = composeRule.onNodeWithTag(category.testTag)

    private fun openSearch() {
        composeRule.onNodeWithTag(SETTINGS_SEARCH_BUTTON_TEST_TAG).performClick()
        composeRule.waitForIdle()
    }

    private fun field() = composeRule.onNodeWithTag(SETTINGS_SEARCH_FIELD_TEST_TAG)

    private fun type(query: String) {
        field().performTextReplacement(query)
        composeRule.waitForIdle()
    }

    private fun hit(title: String) = composeRule.onNode(hasTestTag(SETTINGS_SEARCH_HIT_TEST_TAG) and hasText(title))

    /** The hit once scrolled into view: with the keyboard up in landscape the list shows only a few rows. */
    private fun scrolledHit(title: String) = hit(title).also {
        composeRule.onNodeWithTag(SETTINGS_SEARCH_RESULTS_TEST_TAG).performScrollToNode(hasTestTag(SETTINGS_SEARCH_HIT_TEST_TAG) and hasText(title))
    }

    private fun assertSearchClosed() {
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_FIELD_TEST_TAG).assertCountEquals(0)
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_RESULTS_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(SETTINGS_SEARCH_BUTTON_TEST_TAG).assertIsDisplayed()
    }

    private fun highlighted(rowTag: String) =
        composeRule.onNode(hasTestTag(SETTINGS_HIGHLIGHT_TEST_TAG) and hasAnyDescendant(hasTestTag(rowTag)))

    // ── Suchen und Finden ────────────────────────────────────────────────────────────────────

    private fun searchFindsASettingByTitleSummaryAndCategory(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        // Beim Oeffnen ersetzt die Ergebnisliste den Inhalt: weder Kategorien noch Zeilen stehen daneben.
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)

        type(str(R.string.settings_dim_in_dark))
        hit(str(R.string.settings_dim_in_dark)).assertIsDisplayed()
        // Die zweite Zeile ist "Kategorie · Beschreibung".
        hit(str(R.string.settings_dim_in_dark)).assertTextContains(
            str(R.string.settings_search_result_line, str(SettingsCategory.Display.titleRes), str(R.string.settings_dim_in_dark_desc)),
        )

        type(str(R.string.settings_data_transfer_summary)) // nur im Beschreibungstext
        hit(str(R.string.settings_data_transfer)).assertIsDisplayed()

        type(str(SettingsCategory.Vehicle.titleRes)) // nur im Kategorietitel: alle vier Fahrzeug-Einstellungen
        scrolledHit(str(R.string.settings_fuel_range_title)).assertIsDisplayed()
        scrolledHit(str(R.string.settings_maintenance_title)).assertIsDisplayed()
    }

    @Test
    fun searchFindsASettingByTitleSummaryAndCategory_wide() = searchFindsASettingByTitleSummaryAndCategory(SettingsLayout.Wide)

    @Test
    fun searchFindsASettingByTitleSummaryAndCategory_compact() = searchFindsASettingByTitleSummaryAndCategory(SettingsLayout.Compact)

    private fun anEntryWithoutADescriptionShowsOnlyItsCategory(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type(str(R.string.settings_color_scheme))
        hit(str(R.string.settings_color_scheme)).assertTextContains(str(SettingsCategory.Display.titleRes))
    }

    @Test
    fun anEntryWithoutADescriptionShowsOnlyItsCategory_wide() = anEntryWithoutADescriptionShowsOnlyItsCategory(SettingsLayout.Wide)

    @Test
    fun anEntryWithoutADescriptionShowsOnlyItsCategory_compact() = anEntryWithoutADescriptionShowsOnlyItsCategory(SettingsLayout.Compact)

    private fun noResultsShowsTheHint(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        // Ohne Text gibt es noch nichts zu melden.
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_NO_RESULTS_TEST_TAG).assertCountEquals(0)

        type("qqqzzzxx")

        composeRule.onNodeWithTag(SETTINGS_SEARCH_NO_RESULTS_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(str(R.string.settings_search_no_results)).assertIsDisplayed()
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_HIT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun noResultsShowsTheHint_wide() = noResultsShowsTheHint(SettingsLayout.Wide)

    @Test
    fun noResultsShowsTheHint_compact() = noResultsShowsTheHint(SettingsLayout.Compact)

    // ── Treffer antippen ─────────────────────────────────────────────────────────────────────

    private fun tapOnAHitOpensItsCategoryAndShowsTheRow(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type("GPS")
        hit(str(R.string.settings_gps_speed)).performClick()
        composeRule.waitForIdle()

        // Die Suche ist beendet, die Kategorie gewaehlt (breit: rechts; schmal: das Detail), die Zeile steht im Bild und ist markiert.
        assertSearchClosed()
        if (layout == SettingsLayout.Wide) category(SettingsCategory.Display).assertIsSelected()
        else composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(GPS_SPEED_SWITCH_TEST_TAG).assertIsDisplayed()
        highlighted(GPS_SPEED_SWITCH_TEST_TAG).assertExists()
    }

    @Test
    fun tapOnAHitOpensItsCategoryAndShowsTheRow_wide() = tapOnAHitOpensItsCategoryAndShowsTheRow(SettingsLayout.Wide)

    @Test
    fun tapOnAHitOpensItsCategoryAndShowsTheRow_compact() = tapOnAHitOpensItsCategoryAndShowsTheRow(SettingsLayout.Compact)

    private fun aHitFarDownTheListScrollsToItsRow(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type(str(R.string.settings_gear_ratios)) // die letzte Zeile der laengsten Kategorie
        hit(str(R.string.settings_gear_ratios)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.settings_gear_ratios)).assertIsDisplayed()
    }

    @Test
    fun aHitFarDownTheListScrollsToItsRow_wide() = aHitFarDownTheListScrollsToItsRow(SettingsLayout.Wide)

    @Test
    fun aHitFarDownTheListScrollsToItsRow_compact() = aHitFarDownTheListScrollsToItsRow(SettingsLayout.Compact)

    private fun theHighlightGoesAwayAfterTwoSeconds(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type("GPS")
        composeRule.mainClock.autoAdvance = false
        hit(str(R.string.settings_gps_speed)).performClick()
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        highlighted(GPS_SPEED_SWITCH_TEST_TAG).assertExists()

        composeRule.mainClock.advanceTimeBy(1900)
        highlighted(GPS_SPEED_SWITCH_TEST_TAG).assertExists() // 2 s sind noch nicht um

        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onAllNodesWithTag(SETTINGS_HIGHLIGHT_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(GPS_SPEED_SWITCH_TEST_TAG).assertIsDisplayed() // die Zeile selbst bleibt
    }

    @Test
    fun theHighlightGoesAwayAfterTwoSeconds_wide() = theHighlightGoesAwayAfterTwoSeconds(SettingsLayout.Wide)

    @Test
    fun theHighlightGoesAwayAfterTwoSeconds_compact() = theHighlightGoesAwayAfterTwoSeconds(SettingsLayout.Compact)

    /** Die Farbe der Markierung (`primary`) ueber den Pixeln der markierten Zeile: sie liegt UEBER dem Inhalt, auch ueber dem deckenden Hintergrund eines `ListItem`. */
    private fun theHighlightIsDrawnOverTheRowContent(layout: SettingsLayout) {
        var primary = androidx.compose.ui.graphics.Color.Unspecified
        composeRule.setContent {
            androidx.compose.material3.MaterialTheme {
                primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                SettingsScreen(navController = rememberNavController(), layoutOverride = layout)
            }
        }
        composeRule.waitForIdle()
        openSearch()
        type("GPS") // die GPS-Zeile ist ein SettingsSwitchRow, also ein ListItem mit eigenem Hintergrund
        composeRule.mainClock.autoAdvance = false
        hit(str(R.string.settings_gps_speed)).performClick()
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }

        val density = Density(composeRule.activity).density
        fun markPixel(): androidx.compose.ui.graphics.Color {
            val image = highlighted(GPS_SPEED_SWITCH_TEST_TAG).captureToImage()
            return image.toPixelMap()[(HIGHLIGHT_BAR_WIDTH.value * density / 2).toInt(), image.height / 2]
        }
        fun isPrimary(c: androidx.compose.ui.graphics.Color) =
            kotlin.math.abs(c.red - primary.red) < 0.02f && kotlin.math.abs(c.green - primary.green) < 0.02f && kotlin.math.abs(c.blue - primary.blue) < 0.02f
        assertTrue("the start bar of the highlighted row must be drawn in primary, was ${markPixel()}", isPrimary(markPixel()))

        composeRule.mainClock.advanceTimeBy(2200)
        composeRule.onAllNodesWithTag(SETTINGS_HIGHLIGHT_TEST_TAG).assertCountEquals(0)
        val plain = composeRule.onNodeWithTag(GPS_SPEED_SWITCH_TEST_TAG).captureToImage()
        assertFalse("the mark is gone after two seconds", isPrimary(plain.toPixelMap()[(HIGHLIGHT_BAR_WIDTH.value * density / 2).toInt(), plain.height / 2]))
    }

    @Test
    fun theHighlightIsDrawnOverTheRowContent_wide() = theHighlightIsDrawnOverTheRowContent(SettingsLayout.Wide)

    @Test
    fun theHighlightIsDrawnOverTheRowContent_compact() = theHighlightIsDrawnOverTheRowContent(SettingsLayout.Compact)

    private fun aSecondHitOnTheSameRowRestartsTheTwoSeconds(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type("GPS")
        composeRule.mainClock.autoAdvance = false
        fun frames() = repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        hit(str(R.string.settings_gps_speed)).performClick()
        frames()
        composeRule.mainClock.advanceTimeBy(1500)
        highlighted(GPS_SPEED_SWITCH_TEST_TAG).assertExists()

        // Zweiter Treffer auf dieselbe Zeile, bevor die ersten zwei Sekunden um sind.
        composeRule.onNodeWithTag(SETTINGS_SEARCH_BUTTON_TEST_TAG).performClick()
        frames()
        field().performTextReplacement("GPS")
        frames()
        hit(str(R.string.settings_gps_speed)).performClick()
        frames()

        composeRule.mainClock.advanceTimeBy(1000) // 2,5 s nach dem ersten Treffer: ohne Neustart laengst weg
        highlighted(GPS_SPEED_SWITCH_TEST_TAG).assertExists()
        composeRule.mainClock.advanceTimeBy(1200)
        composeRule.onAllNodesWithTag(SETTINGS_HIGHLIGHT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun aSecondHitOnTheSameRowRestartsTheTwoSeconds_wide() = aSecondHitOnTheSameRowRestartsTheTwoSeconds(SettingsLayout.Wide)

    @Test
    fun aSecondHitOnTheSameRowRestartsTheTwoSeconds_compact() = aSecondHitOnTheSameRowRestartsTheTwoSeconds(SettingsLayout.Compact)

    // ── Zustand, Zurueck, Schliessen ─────────────────────────────────────────────────────────

    private fun searchTermAndResultsSurviveARecreation(layout: SettingsLayout) {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            SettingsScreen(navController = rememberNavController(), layoutOverride = layout)
        }
        openSearch()
        type("gps")

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        field().assertTextContains("gps")
        hit(str(R.string.settings_gps_speed)).assertIsDisplayed()
    }

    @Test
    fun searchTermAndResultsSurviveARecreation_wide() = searchTermAndResultsSurviveARecreation(SettingsLayout.Wide)

    @Test
    fun searchTermAndResultsSurviveARecreation_compact() = searchTermAndResultsSurviveARecreation(SettingsLayout.Compact)

    @Test
    fun compact_systemBackClosesTheSearchBeforeTheDetail() {
        launch(SettingsLayout.Compact)
        val dispatcher = composeRule.activity.onBackPressedDispatcher
        category(SettingsCategory.Display).performClick()
        composeRule.waitForIdle()
        openSearch()
        type("gps")
        composeRule.runOnUiThread { assertTrue("an open search must intercept Back", dispatcher.hasEnabledCallbacks()) }

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        // Erst die Suche zu: das Detail der Kategorie steht wieder da.
        assertSearchClosed()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).assertIsDisplayed()
        composeRule.runOnUiThread { assertTrue("the detail is still open and must intercept Back", dispatcher.hasEnabledCallbacks()) }

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertIsDisplayed()
        assertFalse("the page itself is not left by two Backs", composeRule.activity.isFinishing)
        composeRule.runOnUiThread { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun wide_systemBackClosesTheSearch() {
        launch(SettingsLayout.Wide)
        val dispatcher = composeRule.activity.onBackPressedDispatcher
        composeRule.runOnUiThread { assertFalse("without a search no handler may swallow Back", dispatcher.hasEnabledCallbacks()) }
        openSearch()
        composeRule.runOnUiThread { assertTrue("an open search must intercept Back", dispatcher.hasEnabledCallbacks()) }

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertSearchClosed()
        category(SettingsCategory.Connection).assertIsSelected()
        assertFalse(composeRule.activity.isFinishing)
        composeRule.runOnUiThread { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    private fun theBackArrowEndsTheSearchAndForgetsTheQuery(layout: SettingsLayout) {
        launch(layout)
        openSearch()
        type("gps")

        composeRule.onNodeWithContentDescription(str(R.string.settings_search_close_cd)).performClick()
        composeRule.waitForIdle()

        assertSearchClosed()
        composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertIsDisplayed()
        openSearch()
        field().assertTextContains("") // eine neue Suche beginnt leer
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_HIT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun theBackArrowEndsTheSearchAndForgetsTheQuery_wide() = theBackArrowEndsTheSearchAndForgetsTheQuery(SettingsLayout.Wide)

    @Test
    fun theBackArrowEndsTheSearchAndForgetsTheQuery_compact() = theBackArrowEndsTheSearchAndForgetsTheQuery(SettingsLayout.Compact)

    @Test
    fun theClearButtonExistsOnlyWithText_andEmptiesTheField() {
        launch(SettingsLayout.Compact)
        openSearch()
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_CLEAR_TEST_TAG).assertCountEquals(0)

        type("gps")
        composeRule.onNodeWithTag(SETTINGS_SEARCH_CLEAR_TEST_TAG).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_CLEAR_TEST_TAG).assertCountEquals(0)
        composeRule.onAllNodesWithTag(SETTINGS_SEARCH_HIT_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(SETTINGS_SEARCH_FIELD_TEST_TAG).assertIsDisplayed() // die Suche selbst bleibt offen
    }

    // ── Bedingte Zeilen ──────────────────────────────────────────────────────────────────────

    private fun launchWithCrashReporting(layout: SettingsLayout, available: Boolean) {
        composeRule.setContent {
            val crashVm = remember { CrashReportingSettingsViewModel(appPreferences, mockk { every { isAvailable } returns available }) }
            SettingsScreen(navController = rememberNavController(), crashVm = crashVm, layoutOverride = layout)
        }
        composeRule.waitForIdle()
    }

    private fun crashReportsHitExistsOnlyInABuildWithCrashReporting(layout: SettingsLayout) {
        launchWithCrashReporting(layout, available = false)
        openSearch()
        type(str(R.string.settings_crash_reports_title))
        composeRule.onAllNodes(hasTestTag(SETTINGS_SEARCH_HIT_TEST_TAG) and hasText(str(R.string.settings_crash_reports_title))).assertCountEquals(0)
    }

    @Test
    fun crashReportsHitExistsOnlyInABuildWithCrashReporting_wide() = crashReportsHitExistsOnlyInABuildWithCrashReporting(SettingsLayout.Wide)

    @Test
    fun crashReportsHitExistsOnlyInABuildWithCrashReporting_compact() = crashReportsHitExistsOnlyInABuildWithCrashReporting(SettingsLayout.Compact)

    @Test
    fun withCrashReporting_theHitExists_andOpensItsRow() {
        launchWithCrashReporting(SettingsLayout.Compact, available = true)
        openSearch()
        type(str(R.string.settings_crash_reports_title))
        hit(str(R.string.settings_crash_reports_title)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CRASH_REPORTS_SWITCH_TEST_TAG).assertIsDisplayed()
        highlighted(CRASH_REPORTS_SWITCH_TEST_TAG).assertExists()
    }

    private fun aHitOnAConditionalRowPointsToItsParent(layout: SettingsLayout) {
        // Roadbook aus: die Empfindlichkeit ist dann keine Zeile der Liste mehr.
        runBlocking { appPreferences.setRoadbookEnabled(false) }
        launch(layout, SettingsCategory.Display)
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasTestTag(ROADBOOK_SWITCH_TEST_TAG))
        composeRule.onAllNodesWithTag(ROADBOOK_SENSITIVITY_CHOICE_TEST_TAG).assertCountEquals(0)

        openSearch()
        type(str(R.string.settings_roadbook_sensitivity))
        hit(str(R.string.settings_roadbook_sensitivity)).performClick()
        composeRule.waitForIdle()

        // Kein Absturz: die Roadbook-Zeile steht da und ist markiert.
        composeRule.onNodeWithTag(ROADBOOK_SWITCH_TEST_TAG).assertIsDisplayed()
        highlighted(ROADBOOK_SWITCH_TEST_TAG).assertExists()
    }

    @Test
    fun aHitOnAConditionalRowPointsToItsParent_wide() = aHitOnAConditionalRowPointsToItsParent(SettingsLayout.Wide)

    @Test
    fun aHitOnAConditionalRowPointsToItsParent_compact() = aHitOnAConditionalRowPointsToItsParent(SettingsLayout.Compact)

    private fun aHitOnAMissingRowOnlySelectsTheCategory(layout: SettingsLayout) {
        // Eine Seite, deren Zeilenlisten die Zeile des Treffers nicht enthalten.
        val rows = SettingsCategory.entries.associateWith { c -> listOf(SettingsRow("${c.name}.row") { Text("ROW:${c.name}") }) }
        composeRule.setContent {
            SettingsHost(
                rows = rows,
                summaries = SettingsCategory.entries.associateWith { "summary" },
                connectionError = null,
                initialCategory = null,
                layoutOverride = layout,
                crashReportingAvailable = false,
            )
        }
        composeRule.waitForIdle()
        openSearch()
        type("GPS")
        hit(str(R.string.settings_gps_speed)).performClick()
        composeRule.waitForIdle()

        assertSearchClosed()
        composeRule.onNodeWithText("ROW:Display").assertIsDisplayed()
        composeRule.onAllNodesWithTag(SETTINGS_HIGHLIGHT_TEST_TAG).assertCountEquals(0)
        if (layout == SettingsLayout.Wide) category(SettingsCategory.Display).assertIsSelected()
    }

    @Test
    fun aHitOnAMissingRowOnlySelectsTheCategory_wide() = aHitOnAMissingRowOnlySelectsTheCategory(SettingsLayout.Wide)

    @Test
    fun aHitOnAMissingRowOnlySelectsTheCategory_compact() = aHitOnAMissingRowOnlySelectsTheCategory(SettingsLayout.Compact)

    // ── Masse ────────────────────────────────────────────────────────────────────────────────

    private fun searchTargetsAreAtLeast56dp(layout: SettingsLayout) {
        // Die Regel "mindestens 56 dp" steht im Theme der App (AppTheme); ohne das waeren es die 48 dp der Systemvorgabe.
        composeRule.setContent { ProvideMinTouchTarget { SettingsScreen(navController = rememberNavController(), layoutOverride = layout) } }
        composeRule.waitForIdle()
        val density = Density(composeRule.activity)
        composeRule.onNodeWithTag(SETTINGS_SEARCH_BUTTON_TEST_TAG).assertTouchTargetAtLeast56(density)
        openSearch()
        field().assertTouchTargetAtLeast56(density)
        composeRule.onNodeWithContentDescription(str(R.string.settings_search_close_cd)).assertTouchTargetAtLeast56(density)
        type("GPS")
        composeRule.onNodeWithTag(SETTINGS_SEARCH_CLEAR_TEST_TAG).assertTouchTargetAtLeast56(density)
        val hits = composeRule.onAllNodesWithTag(SETTINGS_SEARCH_HIT_TEST_TAG)
        val count = hits.fetchSemanticsNodes().size
        assertTrue("\"GPS\" finds at least one setting", count > 0)
        for (i in 0 until count) hits[i].assertHeightIsAtLeast(64.dp).assertTouchTargetAtLeast56(density)
    }

    @Test
    fun searchTargetsAreAtLeast56dp_wide() = searchTargetsAreAtLeast56dp(SettingsLayout.Wide)

    @Test
    fun searchTargetsAreAtLeast56dp_compact() = searchTargetsAreAtLeast56dp(SettingsLayout.Compact)

    private fun theSearchWorksAtFontScale1_3(layout: SettingsLayout) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 1.3f)) {
                Box { SettingsScreen(navController = rememberNavController(), layoutOverride = layout) }
            }
        }
        composeRule.waitForIdle()
        openSearch()
        type("GPS")
        // Titel und zweite Zeile stehen vollstaendig im Bild, die Zeile bleibt mindestens 64 dp hoch.
        hit(str(R.string.settings_gps_speed)).assertIsDisplayed().assertHeightIsAtLeast(64.dp)
        field().assertIsDisplayed()

        hit(str(R.string.settings_gps_speed)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(GPS_SPEED_SWITCH_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun theSearchWorksAtFontScale1_3_wide() = theSearchWorksAtFontScale1_3(SettingsLayout.Wide)

    @Test
    fun theSearchWorksAtFontScale1_3_compact() = theSearchWorksAtFontScale1_3(SettingsLayout.Compact)
}
