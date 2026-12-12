package de.adv990de.obd2.ui.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.BuildConfig
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Der Host der Einstellungsseite: zwei Spalten im breiten, Kategorieliste und Detail im schmalen Layout. Das Layout wird über `layoutOverride`
 * erzwungen (so läuft jeder Test in jeder Ausrichtung des Geräts gleich); die Entscheidung nach der Breite steht im JVM-Test `SettingsLayoutTest`.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class SettingsHostDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository()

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

    private fun detailList() = composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG)

    private fun assertRowReachable(tag: String) {
        detailList().performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun assertTextRowReachable(text: String) {
        detailList().performScrollToNode(hasText(text))
        composeRule.onNodeWithText(text).assertIsDisplayed()
    }

    // ── Wide ─────────────────────────────────────────────────────────────────────────────────

    @Test
    fun wide_showsAllCategoriesAndTheSelectedOnesRows() {
        launch(SettingsLayout.Wide)

        for (category in SettingsCategory.entries) category(category).assertIsDisplayed()
        // Ohne initialCategory ist die erste gewaehlt; ihre Zeilen stehen rechts, die der anderen nicht.
        category(SettingsCategory.Connection).assertIsSelected()
        for (other in SettingsCategory.entries - SettingsCategory.Connection) category(other).assertIsNotSelected()
        composeRule.onNodeWithText(str(R.string.settings_paired_devices)).assertIsDisplayed()
        composeRule.onAllNodesWithTag(DIM_IN_DARK_SWITCH_TEST_TAG).assertCountEquals(0)
        // Die Kategorieueberschrift ist die erste Zeile der rechten Spalte.
        composeRule.onNodeWithText(str(R.string.settings_connection_section).uppercase()).assertIsDisplayed()
    }

    @Test
    fun wide_tappingACategorySwitchesTheRightPane_andKeepsTheLeftList() {
        launch(SettingsLayout.Wide)

        category(SettingsCategory.Alarms).performClick()
        composeRule.waitForIdle()

        assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG)
        composeRule.onAllNodesWithText(str(R.string.settings_paired_devices)).assertCountEquals(0)
        category(SettingsCategory.Alarms).assertIsSelected()
        category(SettingsCategory.Connection).assertIsNotSelected()
        for (category in SettingsCategory.entries) category(category).assertIsDisplayed()
    }

    @Test
    fun wide_withAnInitialCategory_selectsIt() {
        launch(SettingsLayout.Wide, SettingsCategory.Info)

        category(SettingsCategory.Info).assertIsSelected()
        assertTextRowReachable(str(R.string.settings_app_info))
    }

    @Test
    fun wide_theCategoryRowsAreOneNodeWithTitleAndStateLine() {
        launch(SettingsLayout.Wide)

        category(SettingsCategory.Alarms).assertTextContains(str(SettingsCategory.Alarms.titleRes))
        category(SettingsCategory.Alarms).assertTextContains(str(R.string.settings_summary_alarms, 3))
    }

    // ── Compact ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun compact_startsWithTheCategoryList_withAStateLinePerRow() {
        launch(SettingsLayout.Compact)

        composeRule.onAllNodesWithTag(SETTINGS_LIST_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithText(str(R.string.settings_title)).assertIsDisplayed()
        val expected = mapOf(
            SettingsCategory.Connection to str(R.string.settings_summary_not_connected),
            SettingsCategory.Alarms to str(R.string.settings_summary_alarms, 3),
            SettingsCategory.Recording to str(R.string.settings_summary_recording_all),
            SettingsCategory.Vehicle to str(R.string.settings_summary_range_not_set),
            SettingsCategory.Info to str(R.string.settings_summary_version, BuildConfig.VERSION_NAME),
            SettingsCategory.Display to " · ",
        )
        for (category in SettingsCategory.entries) {
            category(category).assertTextContains(str(category.titleRes))
            category(category).assertTextContains(expected.getValue(category), substring = true)
        }
    }

    @Test
    fun compact_tappingACategoryOpensItsDetail_andTheArrowGoesBack() {
        launch(SettingsLayout.Compact)

        category(SettingsCategory.Alarms).performClick()
        composeRule.waitForIdle()

        assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG)
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)
        // Die Kopfleiste traegt jetzt den Kategorietitel.
        composeRule.onNodeWithText(str(SettingsCategory.Alarms.titleRes)).assertIsDisplayed()

        composeRule.onNodeWithContentDescription(str(R.string.nav_back_desc)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertIsDisplayed()
        composeRule.onAllNodesWithTag(SETTINGS_LIST_TEST_TAG).assertCountEquals(0)
        composeRule.onNodeWithText(str(R.string.settings_title)).assertIsDisplayed()
    }

    @Test
    fun compact_systemBackClosesTheDetailFirst() {
        launch(SettingsLayout.Compact)
        val dispatcher = composeRule.activity.onBackPressedDispatcher
        composeRule.runOnUiThread { assertFalse("in the list no handler may swallow Back", dispatcher.hasEnabledCallbacks()) }

        category(SettingsCategory.Display).performClick()
        composeRule.waitForIdle()
        composeRule.runOnUiThread { assertTrue("an open detail must intercept Back", dispatcher.hasEnabledCallbacks()) }

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertIsDisplayed()
        composeRule.onAllNodesWithTag(SETTINGS_LIST_TEST_TAG).assertCountEquals(0)
        assertFalse("the first Back only closes the detail", composeRule.activity.isFinishing)
        composeRule.runOnUiThread { assertFalse(dispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun compact_withAnInitialCategory_opensItsDetail() {
        launch(SettingsLayout.Compact, SettingsCategory.Vehicle)

        assertRowReachable(FUEL_RANGE_ROW_TEST_TAG)
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun compact_theDetailHasNoRepeatedCategoryHeader() {
        launch(SettingsLayout.Compact, SettingsCategory.Alarms)

        // Der Titel steht in der Kopfleiste; die Ueberschrift in Grossbuchstaben (Wide) gibt es hier nicht.
        composeRule.onAllNodesWithText(str(SettingsCategory.Alarms.titleRes).uppercase()).assertCountEquals(0)
    }

    // ── Zustand ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun selectionAndDetailSurviveARecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            SettingsScreen(navController = rememberNavController(), layoutOverride = SettingsLayout.Compact)
        }
        category(SettingsCategory.Display).performClick()
        composeRule.waitForIdle()
        assertRowReachable(DIM_IN_DARK_SWITCH_TEST_TAG)

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        // Nach dem Neuaufbau steht wieder das Detail derselben Kategorie, nicht die Liste.
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)
        assertRowReachable(DIM_IN_DARK_SWITCH_TEST_TAG)
    }

    @Test
    fun theWideSelectionSurvivesARecreation() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            SettingsScreen(navController = rememberNavController(), layoutOverride = SettingsLayout.Wide)
        }
        category(SettingsCategory.Recording).performClick()
        composeRule.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        category(SettingsCategory.Recording).assertIsSelected()
        assertTextRowReachable(str(R.string.settings_log_only_dtc))
    }

    @Test
    fun aRotationKeepsTheCategory_inBothDirections() {
        var layout by mutableStateOf(SettingsLayout.Compact)
        composeRule.setContent {
            SettingsScreen(navController = rememberNavController(), layoutOverride = layout)
        }
        category(SettingsCategory.Alarms).performClick()
        composeRule.waitForIdle()
        assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG)

        // Hochformat -> Querformat: zwei Spalten mit derselben Kategorie.
        layout = SettingsLayout.Wide
        composeRule.waitForIdle()
        category(SettingsCategory.Alarms).assertIsSelected()
        assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG)
        for (category in SettingsCategory.entries) category(category).assertIsDisplayed()

        // Zurueck ins Hochformat: wieder das Detail.
        layout = SettingsLayout.Compact
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)
        assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG)
    }

    // ── Masse und Erreichbarkeit ─────────────────────────────────────────────────────────────

    private fun assertEveryCategoryRowIsAtLeast64dpHigh(layout: SettingsLayout) {
        launch(layout)
        for (category in SettingsCategory.entries) category(category).assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun everyCategoryRowIsAtLeast64dpHigh_wide() = assertEveryCategoryRowIsAtLeast64dpHigh(SettingsLayout.Wide)

    @Test
    fun everyCategoryRowIsAtLeast64dpHigh_compact() = assertEveryCategoryRowIsAtLeast64dpHigh(SettingsLayout.Compact)

    @Test
    fun aRowOfEveryCategoryIsReachableWithOneTap_wide() {
        launch(SettingsLayout.Wide)
        for ((category, assertRow) in representativeRows()) {
            category(category).performClick() // ein Tipp
            composeRule.waitForIdle()
            assertRow()
        }
    }

    @Test
    fun aRowOfEveryCategoryIsReachableWithOneTap_compact() {
        launch(SettingsLayout.Compact)
        for ((category, assertRow) in representativeRows()) {
            category(category).performClick() // ein Tipp aus der Liste
            composeRule.waitForIdle()
            assertRow()
            composeRule.onNodeWithContentDescription(str(R.string.nav_back_desc)).performClick() // zurueck zur Liste (kein Weg zur Zeile)
            composeRule.waitForIdle()
        }
    }

    private fun representativeRows(): List<Pair<SettingsCategory, () -> Unit>> = listOf(
        SettingsCategory.Connection to { assertRowReachable(OBD_WATCHDOG_CHOICE_TEST_TAG) },
        SettingsCategory.Display to { assertRowReachable(DIM_IN_DARK_SWITCH_TEST_TAG) },
        SettingsCategory.Alarms to { assertRowReachable(ALARM_VOLTAGE_SWITCH_TEST_TAG) },
        SettingsCategory.Recording to { assertTextRowReachable(str(R.string.settings_log_only_dtc)) },
        SettingsCategory.Vehicle to { assertRowReachable(FUEL_RANGE_ROW_TEST_TAG) },
        SettingsCategory.Info to { assertTextRowReachable(str(R.string.settings_app_info)) },
    )

    // ── Verbindungsfehler: nur ueber den Zeilen der Kategorie Verbindung ─────────────────────

    private var contentLayout by mutableStateOf(SettingsLayout.Wide)
    private var contentSelected by mutableStateOf(SettingsCategory.Connection)
    private var contentDetailOpen by mutableStateOf(true)

    private fun launchContent(layout: SettingsLayout, selected: SettingsCategory, detailOpen: Boolean) {
        contentLayout = layout
        contentSelected = selected
        contentDetailOpen = detailOpen
        val rows = SettingsCategory.entries.associateWith { c -> listOf(SettingsRow("${c.name}.row") { Text("ROW:${c.name}") }) }
        composeRule.setContent {
            SettingsHostContent(
                layout = contentLayout,
                selected = contentSelected,
                detailOpen = contentDetailOpen,
                rows = rows,
                summaries = SettingsCategory.entries.associateWith { "summary" },
                connectionError = UiText.DynamicString(ERROR_TEXT),
                onCategoryClick = {},
                onCloseDetail = {},
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun theConnectionErrorShowsOnlyInTheConnectionCategory() {
        launchContent(SettingsLayout.Wide, SettingsCategory.Connection, detailOpen = true)
        for (layout in SettingsLayout.entries) {
            for (category in SettingsCategory.entries) {
                contentLayout = layout
                contentSelected = category
                composeRule.waitForIdle()
                composeRule.onNodeWithText("ROW:${category.name}").assertIsDisplayed()
                val shown = composeRule.onAllNodesWithText(ERROR_TEXT).fetchSemanticsNodes().size
                assertEquals("$layout/$category", if (category == SettingsCategory.Connection) 1 else 0, shown)
            }
        }
    }

    @Test
    fun theConnectionErrorIsNotInTheCompactCategoryList() {
        launchContent(SettingsLayout.Compact, SettingsCategory.Connection, detailOpen = false)
        composeRule.onAllNodesWithText(ERROR_TEXT).assertCountEquals(0)
    }

    // ── Uebergaenge: Uhr steht still, die Dauer wird gemessen, nicht die Zeit des Testlaufs ─────────

    /** Wie [launchContent], aber mit angehaltener Uhr: der Test dreht sie von Hand weiter. */
    private fun launchFrozen(layout: SettingsLayout, selected: SettingsCategory, detailOpen: Boolean) {
        contentLayout = layout
        contentSelected = selected
        contentDetailOpen = detailOpen
        val rows = SettingsCategory.entries.associateWith { c -> listOf(SettingsRow("${c.name}.row") { Text("ROW:${c.name}") }) }
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SettingsHostContent(
                layout = contentLayout,
                selected = contentSelected,
                detailOpen = contentDetailOpen,
                rows = rows,
                summaries = SettingsCategory.entries.associateWith { "summary" },
                connectionError = null,
                onCategoryClick = { contentSelected = it; contentDetailOpen = true },
                onCloseDetail = { contentDetailOpen = false },
            )
        }
        composeRule.mainClock.advanceTimeBy(1000)
    }

    /** Linker Rand des Knotens relativ zum Rand des Hosts. */
    private fun leftOf(tag: String): Dp =
        composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().left - composeRule.onNodeWithTag(SETTINGS_HOST_TEST_TAG).getUnclippedBoundsInRoot().left

    @Test
    fun compact_openingADetailSlidesIn_for220ms() {
        launchFrozen(SettingsLayout.Compact, SettingsCategory.Alarms, detailOpen = false)
        composeRule.runOnUiThread { contentDetailOpen = true }
        composeRule.mainClock.advanceTimeByFrame() // the transition starts with the first frame after the change
        composeRule.mainClock.advanceTimeBy(100)
        val detail100 = leftOf(SETTINGS_LIST_TEST_TAG)
        assertTrue("detail still right of the edge at 100 ms (left=$detail100)", detail100 > 0.dp)
        val list100 = leftOf(SETTINGS_CATEGORY_LIST_TEST_TAG)
        assertTrue("category list moving out towards the start at 100 ms (left=$list100)", list100 < 0.dp)
        composeRule.mainClock.advanceTimeBy(80)
        val detail180 = leftOf(SETTINGS_LIST_TEST_TAG)
        assertTrue("detail not yet settled at 180 ms, the slide takes the full 220 ms (left=$detail180)", detail180 > 0.dp)
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0.dp, leftOf(SETTINGS_LIST_TEST_TAG))
        composeRule.onAllNodesWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun compact_theContainerKeepsItsSizeWhileSliding_soTheSlideIsTheOnlyAnimation() {
        launchFrozen(SettingsLayout.Compact, SettingsCategory.Alarms, detailOpen = false)
        composeRule.runOnUiThread { contentDetailOpen = true }
        composeRule.mainClock.advanceTimeByFrame()
        val sizes = mutableListOf<Pair<Dp, Dp>>()
        repeat(5) {
            composeRule.mainClock.advanceTimeBy(40)
            val b = composeRule.onNodeWithTag(SETTINGS_BODY_TEST_TAG).getUnclippedBoundsInRoot()
            sizes += b.width to b.height
        }
        composeRule.mainClock.advanceTimeBy(300)
        val b = composeRule.onNodeWithTag(SETTINGS_BODY_TEST_TAG).getUnclippedBoundsInRoot()
        val settled = b.width to b.height
        assertEquals("container size during the slide (40 ms steps) vs settled", List(5) { settled }, sizes)
    }

    @Test
    fun compact_closingTheDetailSlidesBack() {
        launchFrozen(SettingsLayout.Compact, SettingsCategory.Alarms, detailOpen = true)
        composeRule.runOnUiThread { contentDetailOpen = false }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(100)
        val detail100 = leftOf(SETTINGS_LIST_TEST_TAG)
        assertTrue("detail moving out towards the end at 100 ms (left=$detail100)", detail100 > 0.dp)
        val list100 = leftOf(SETTINGS_CATEGORY_LIST_TEST_TAG)
        assertTrue("category list coming in from the start at 100 ms (left=$list100)", list100 < 0.dp)
        composeRule.mainClock.advanceTimeBy(130)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onAllNodesWithTag(SETTINGS_LIST_TEST_TAG).assertCountEquals(0)
        assertEquals(0.dp, leftOf(SETTINGS_CATEGORY_LIST_TEST_TAG))
    }

    @Test
    fun wide_switchingACategoryDoesNotAnimateTheLeftList() {
        launchFrozen(SettingsLayout.Wide, SettingsCategory.Connection, detailOpen = false)
        composeRule.onNodeWithText("ROW:Connection").assertIsDisplayed()
        val before = composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).getUnclippedBoundsInRoot()
        composeRule.runOnUiThread { contentSelected = SettingsCategory.Alarms }
        composeRule.mainClock.advanceTimeByFrame()
        // One frame later the right pane already shows the new category (no cross-fade, no slide) and the left list has not moved.
        composeRule.onAllNodesWithText("ROW:Connection").assertCountEquals(0)
        composeRule.onNodeWithText("ROW:Alarms").assertIsDisplayed()
        assertEquals(before, composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).getUnclippedBoundsInRoot())
        assertEquals(0.dp, leftOf(SETTINGS_CATEGORY_LIST_TEST_TAG))
        composeRule.mainClock.advanceTimeBy(50)
        assertEquals(before, composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).getUnclippedBoundsInRoot())
    }

    private companion object {
        const val ERROR_TEXT = "Verbindung kaputt"
    }
}
