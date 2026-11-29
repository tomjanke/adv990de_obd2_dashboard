package de.adv990de.obd2.ui.logbook

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.logbook.LogEntry
import de.adv990de.obd2.logbook.LogFilter
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.logbook.StatsRange
import de.adv990de.obd2.logbook.fuelReport
import de.adv990de.obd2.logbook.logbookInsights
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Die Wahl des Zeitraums (6 Monate, 1 Jahr, 2 Jahre) in den Karten der Auswertung und auf der Detailseite: Chips, Auswahl, Hinweise (Auftrag des Nutzers 2026-11-30). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StatsRangeDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun fill(id: Long, km: Int, liters: Int, date: String) = LogEntry(
        id = id, type = LogType.FUEL, date = LocalDate.parse(date), odometerKm = km, amountMl = liters * 1000, fullTank = true, costCents = null, note = null, brand = null,
    )

    private val entries = listOf(fill(1, 1_000, 10, "2024-01-10"), fill(2, 1_200, 12, "2026-09-01"), fill(3, 1_500, 24, "2026-10-01"))

    private fun showCards(range: StatsRange, taps: MutableList<StatsRange> = mutableListOf(), insightsOf: List<LogEntry> = entries) {
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme()) {
                LogbookStatsCards(
                    insightSectionsFor(LogFilter.Fuel).cards,
                    logbookInsights(insightsOf, StatsRange.MONTHS_6.since(LocalDate.of(2026, 11, 30)).takeIf { range == StatsRange.MONTHS_6 }),
                    onOpen = {},
                    range = range,
                    onRangeTap = { taps += it },
                )
            }
        }
    }

    @Test
    fun theCardsOfferThreeChipsOf56dpAndNoneIsChosenByDefault() {
        showCards(StatsRange.ALL)
        for (range in StatsRange.CHOICES) composeRule.onNodeWithTag(statsRangeTestTag(range)).assertIsDisplayed().assertIsNotSelected().assertTouchTargetAtLeast56(composeRule.density)
        composeRule.onNodeWithText(string(R.string.logbook_range_6m)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.logbook_range_1y)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.logbook_range_2y)).assertIsDisplayed()
    }

    @Test
    fun theChosenChipIsSelectedAndATapReportsTheTappedRange() {
        val taps = mutableListOf<StatsRange>()
        showCards(StatsRange.YEAR_1, taps)
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.YEAR_1)).assertIsSelected()
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.MONTHS_6)).assertIsNotSelected()
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.MONTHS_6)).performClick()
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.YEAR_1)).performClick()
        assertEquals(listOf(StatsRange.MONTHS_6, StatsRange.YEAR_1), taps)
    }

    @Test
    fun aRangeWithoutAnyIntervalSaysSoOnTheCardAndNotThatMoreFillUpsAreNeeded() {
        showCards(StatsRange.MONTHS_6, insightsOf = listOf(fill(1, 1_000, 10, "2024-01-10"), fill(2, 1_200, 12, "2024-03-01")))
        composeRule.onNodeWithText(string(R.string.logbook_stats_empty_range)).assertIsDisplayed()
    }

    @Test
    fun withoutARangeAnEmptyCardKeepsItsOwnText() {
        showCards(StatsRange.ALL, insightsOf = listOf(fill(1, 1_000, 10, "2024-01-10")))
        composeRule.onNodeWithText(string(R.string.logbook_stats_empty_fuel)).assertIsDisplayed()
    }

    // ── Detailseite ──

    private fun showDetail(range: StatsRange, taps: MutableList<StatsRange> = mutableListOf(), report: de.adv990de.obd2.logbook.FuelReport = fuelReport(entries)) {
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme()) { LogbookStatsBody(LogbookStatsState.Fuel(report), range = range, onRangeTap = { taps += it }) }
        }
    }

    @Test
    fun theDetailPageHasTheChipsAndTheNoteOnlyWhileARangeIsChosen() {
        val taps = mutableListOf<StatsRange>()
        showDetail(StatsRange.ALL, taps)
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.MONTHS_6)).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density).performClick()
        assertEquals(listOf(StatsRange.MONTHS_6), taps)
        composeRule.onNodeWithTag(LOGBOOK_STATS_LIST_TEST_TAG).performScrollToNode(hasTestTag(LOGBOOK_STATS_HINTS_TEST_TAG))
        composeRule.onNodeWithTag(LOGBOOK_STATS_RANGE_NOTE_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun theDetailPageExplainsHowTheRangeCounts() {
        showDetail(StatsRange.YEAR_1)
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.YEAR_1)).assertIsSelected()
        composeRule.onNodeWithTag(LOGBOOK_STATS_LIST_TEST_TAG).performScrollToNode(hasTestTag(LOGBOOK_STATS_RANGE_NOTE_TEST_TAG))
        composeRule.onNodeWithText(string(R.string.logbook_stats_range_note)).assertIsDisplayed()
    }

    @Test
    fun theDetailPageOfAnEmptyRangeShowsTheRangeHintAndStillTheChipsToGoBack() {
        showDetail(StatsRange.MONTHS_6, report = fuelReport(entries, since = LocalDate.of(2026, 12, 1)))
        composeRule.onNodeWithText(string(R.string.logbook_stats_empty_range)).assertIsDisplayed()
        composeRule.onNodeWithTag(statsRangeTestTag(StatsRange.MONTHS_6)).assertIsDisplayed().assertIsSelected()
    }
}

