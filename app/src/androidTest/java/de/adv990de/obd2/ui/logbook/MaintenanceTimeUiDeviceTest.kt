package de.adv990de.obd2.ui.logbook

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.logbook.LogEntry
import de.adv990de.obd2.logbook.LogType
import de.adv990de.obd2.logbook.MAINTENANCE_TYPES
import de.adv990de.obd2.logbook.maintenanceRows
import de.adv990de.obd2.logbook.maintenanceStatus
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.settings.MAINTENANCE_LIST_TEST_TAG
import de.adv990de.obd2.ui.settings.MaintenanceIntervalsList
import de.adv990de.obd2.ui.settings.maintenanceIntervalRowTestTag
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.StatusColors
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.Locale

/**
 * Die Oberflaeche der **Wartung nach Zeit**: der Dialog mit zwei Feldern (Kilometer und Monate, beide optional), die Zeitzeilen der Uebersicht und die Einstellungsliste. Die Rechnung selbst
 * ist rein und JVM-getestet (`MaintenanceDueTest`); hier geht es um Text, Farbe der Stufe (als Text-Stil gelesen), Trefferflaeche, Drehung und grosse Schrift.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class MaintenanceTimeUiDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @After
    fun unlockOrientation() {
        // Die Activity endet mit dem Test; der Wunsch nach einer Ausrichtung soll das Geraet nicht festhalten, falls ein Test vorher scheitert.
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)
    private fun plural(id: Int, n: Int, vararg args: Any) = composeRule.activity.resources.getQuantityString(id, n, *args)
    private val locale: Locale get() = composeRule.activity.resources.configuration.locales[0]

    // --- Dialog ---

    private val saved = mutableListOf<Pair<Int, Int>>()

    private fun showDialog(km: Int? = null, months: Int? = null, fontScale: Float = 1f) {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    MaintenanceIntervalDialog(LogType.CHAIN_SMALL, km, months, onSave = { k, m -> saved += k to m }, onDismiss = {})
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun kmField() = composeRule.onNodeWithTag(INTERVAL_FIELD_TEST_TAG)
    private fun monthsField() = composeRule.onNodeWithTag(INTERVAL_MONTHS_FIELD_TEST_TAG)
    private fun saveButton() = composeRule.onNodeWithTag(INTERVAL_SAVE_TEST_TAG)

    @Test
    fun theDialogShowsBothFields_withTheirStoredValues() {
        showDialog(km = 5_000, months = 24)

        kmField().assertTextContains("5000")
        monthsField().assertTextContains("24")
        composeRule.onNodeWithText(string(R.string.logbook_interval_label)).assertExists()
        composeRule.onNodeWithText(string(R.string.logbook_interval_months_label)).assertExists()
    }

    @Test
    fun kilometresOnly_savesTheKilometresAndZeroMonths() {
        showDialog()

        kmField().performTextInput("1000")
        saveButton().assertIsEnabled().performClick()

        assertEquals(listOf(1_000 to 0), saved)
    }

    @Test
    fun monthsOnly_savesZeroKilometresAndTheMonths() {
        showDialog()

        monthsField().performTextInput("24")
        saveButton().assertIsEnabled().performClick()

        assertEquals(listOf(0 to 24), saved)
    }

    @Test
    fun bothFields_saveBothValues() {
        showDialog()

        kmField().performTextInput("5000")
        monthsField().performTextInput("12")
        saveButton().performClick()

        assertEquals(listOf(5_000 to 12), saved)
    }

    @Test
    fun bothFieldsEmpty_saveZeroAndZero_whichClearsBothIntervals() {
        showDialog(km = 1_000, months = 6)

        kmField().performTextReplacement("")
        monthsField().performTextReplacement("")
        saveButton().assertIsEnabled().performClick()

        assertEquals(listOf(0 to 0), saved)
    }

    @Test
    fun aNumberOfMonthsAboveTheLimit_showsTheError_andDisablesSaving() {
        showDialog()

        monthsField().performTextInput("121")

        saveButton().assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.logbook_interval_months_error)).assertExists()
    }

    @Test
    fun aMonthFieldOfZero_isInvalid() {
        showDialog()

        monthsField().performTextInput("0")

        saveButton().assertIsNotEnabled()
    }

    @Test
    fun anInvalidKilometreField_alsoDisablesSaving_evenWithValidMonths() {
        showDialog()

        kmField().performTextInput("49")
        monthsField().performTextInput("12")

        saveButton().assertIsNotEnabled()
    }

    @Test
    fun theMonthsFieldTakesOnlyDigits_atMostThree() {
        showDialog()

        monthsField().performTextInput("1a2,34")

        monthsField().assertTextContains("123")
    }

    @Test
    fun theDoneKeyOfTheSecondFieldSaves() {
        showDialog()

        kmField().performTextInput("2000")
        monthsField().performTextInput("6")
        monthsField().performImeAction()

        assertEquals(listOf(2_000 to 6), saved)
    }

    @Test
    fun theDoneKeyDoesNotSaveWhileAFieldIsInvalid() {
        showDialog()

        monthsField().performTextInput("999")
        monthsField().performImeAction()

        assertTrue(saved.isEmpty())
    }

    @Test
    fun bothButtonsHaveATouchTargetOfAtLeast56dp() {
        showDialog()

        saveButton().assertTouchTargetAtLeast56(Density(composeRule.activity))
        composeRule.onNodeWithText(string(R.string.cancel)).assertTouchTargetAtLeast56(Density(composeRule.activity))
    }

    @Test
    fun aRecreation_keepsBothInputs() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
                MaintenanceIntervalDialog(LogType.CHAIN_SMALL, initialKm = null, initialMonths = null, onSave = { _, _ -> }, onDismiss = {})
            }
        }
        kmField().performTextInput("3000")
        monthsField().performTextInput("18")

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        kmField().assertTextContains("3000")
        monthsField().assertTextContains("18")
    }

    @Test
    fun inLandscape_bothFieldsAndTheSaveButtonAreVisibleWithoutScrolling() {
        // Das Querformat erzwingen (der Nutzer faehrt ueberwiegend quer); ohne Tastatur muss der ganze Dialog sichtbar sein.
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        composeRule.waitUntil(5_000) { composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE }
        composeRule.waitForIdle()
        showDialog(km = 5_000, months = 24)

        assertEverythingVisibleWithoutScrolling()
        // Die Fehlerzeile erscheint am Feld selbst: auch mit ungueltiger Eingabe bleibt alles sichtbar.
        monthsField().performTextReplacement("999")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(R.string.logbook_interval_months_error)).assertIsDisplayed()
        assertEverythingVisibleWithoutScrolling()
    }

    @Test
    fun inPortrait_theFieldsStandOnTopOfEachOther_andNothingScrolls() {
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        composeRule.waitUntil(5_000) { composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT }
        composeRule.waitForIdle()
        showDialog(km = 5_000, months = 24)

        val km = kmField().getBoundsInRoot()
        val months = monthsField().getBoundsInRoot()
        assertTrue("im schmalen Fenster steht das Monatsfeld ($months) unter dem Kilometerfeld ($km)", km.bottom <= months.top)
        assertEverythingVisibleWithoutScrolling()
    }

    /**
     * Beide Felder samt Hilfe-/Fehlertext und "Speichern" liegen ganz im sichtbaren Teil des Dialogs. `assertIsDisplayed` allein genuegt nicht: es meldet auch ein Feld als sichtbar,
     * dessen untere Haelfte der scrollende Text abschneidet. Deshalb wird gegen den Sichtbereich des scrollenden Textes (der groesste Knoten mit Scroll-Aktion) gemessen.
     */
    private fun assertEverythingVisibleWithoutScrolling() {
        kmField().assertIsDisplayed()
        monthsField().assertIsDisplayed()
        saveButton().assertIsDisplayed()
        val viewport = composeRule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().map { it.boundsInRoot }.maxByOrNull { it.height }
            ?: error("kein scrollender Text im Dialog")
        for ((name, node) in listOf("Kilometerfeld" to kmField(), "Monatsfeld" to monthsField())) {
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("$name ($bounds) liegt ganz im Sichtbereich $viewport", bounds.top >= viewport.top - 1f && bounds.bottom <= viewport.bottom + 1f)
        }
        // Die Fehler- bzw. Hilfezeile jedes Feldes darf auch nicht abgeschnitten sein: der Inhalt des Scrollers ist nicht hoeher als sein Sichtbereich.
        val scroller = composeRule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().maxByOrNull { it.boundsInRoot.height }!!
        val range = scroller.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
        assertTrue("der Text im Dialog scrollt (maxValue=${range?.maxValue?.invoke()})", range == null || range.maxValue() <= 0.5f)
    }

    @Test
    fun atFontScale1_3_theFieldsDoNotOverlap() {
        showDialog(km = 5_000, months = 24, fontScale = 1.3f)

        val km = kmField().getBoundsInRoot()
        val months = monthsField().getBoundsInRoot()
        // Untereinander (schmales Fenster) oder nebeneinander (breites Fenster): die Felder ueberlappen sich in keinem Fall.
        val separated = km.bottom <= months.top || months.bottom <= km.top || km.right <= months.left || months.right <= km.left
        assertTrue("Kilometerfeld ($km) und Monatsfeld ($months) ueberlappen sich nicht", separated)
    }

    // --- Uebersicht ---

    private val today: LocalDate = LocalDate.of(2026, 12, 13)

    private fun entry(id: Long, type: LogType, date: LocalDate, km: Int) = LogEntry(
        id = id, type = type, date = date, odometerKm = km, amountMl = null, fullTank = null, costCents = null, note = null, brand = null,
    )

    private fun state(
        entries: List<LogEntry>,
        intervals: Map<LogType, Int> = emptyMap(),
        months: Map<LogType, Int> = emptyMap(),
        estimatedKm: Int? = null,
    ): MaintenanceState {
        val items = maintenanceStatus(entries)
        val logged = items.firstOrNull()?.currentKm
        return MaintenanceState(maintenanceRows(items, intervals, estimatedKm, months, today), logged, estimatedKm ?: logged, 0)
    }

    private fun showOverview(state: MaintenanceState, fontScale: Float = 1f) {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    LogbookOverview(state, onEditInterval = {})
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun colorOf(node: SemanticsNodeInteraction) = run {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        results.single().layoutInput.style.color
    }

    private fun lineContaining(text: String) = composeRule.onNode(hasText(text, substring = true), useUnmergedTree = true)

    private val surface get() = blueColorScheme.surface

    @Test
    fun aTimeOnlyInterval_thatIsOverdue_showsTheDaysInTheCriticalColour() {
        // 29.11.2024 + 24 Monate = 29.11.2026, heute der 13.12.2026: 14 Tage ueberfaellig
        showOverview(state(listOf(entry(1, LogType.CHAIN_SMALL, LocalDate.of(2024, 11, 29), 40_000)), months = mapOf(LogType.CHAIN_SMALL to 24)))

        val line = lineContaining(plural(R.plurals.logbook_due_days_overdue, 14, 14))
        line.assertExists()
        assertEquals(StatusColors.criticalOn(surface), colorOf(line))
        // der Kilometer-Teil entfaellt: kein Kilometer-Intervall
        composeRule.onAllNodesWithText(string(R.string.logbook_interval_set), useUnmergedTree = true).assertCountEquals(5)
    }

    @Test
    fun theTimeLineNamesTheIntervalAndTheDueDate_whenItIsNotYetDue() {
        // 1.6.2026 + 12 Monate = 1.6.2027: weit weg, Stufe Ok
        showOverview(state(listOf(entry(1, LogType.CHAIN_SMALL, LocalDate.of(2026, 6, 1), 40_000)), months = mapOf(LogType.CHAIN_SMALL to 12)))

        val expected = string(
            R.string.logbook_row_join,
            plural(R.plurals.logbook_interval_every_months, 12, 12),
            string(R.string.logbook_due_date, formatLogDate(LocalDate.of(2027, 6, 1), locale)),
        )
        val line = composeRule.onNodeWithText(expected, useUnmergedTree = true)
        line.assertExists()
        assertEquals(muted, colorOf(line))
    }

    @Test
    fun bothRulesSet_kilometresOkAndTimeSoon_showsBothLines_theWorseOneFirst_inTheirOwnColours() {
        // 40 000 + 1 000 - 40 300 = 700 km Rest (Ok); Zeit: Eintrag vor 355 Tagen, 12 Monate: Rest 10 Tage (bald)
        val last = today.minusMonths(12).plusDays(10)
        showOverview(
            state(
                listOf(entry(1, LogType.CHAIN_SMALL, last, 40_000), entry(2, LogType.FUEL, today, 40_300)),
                intervals = mapOf(LogType.CHAIN_SMALL to 1_000),
                months = mapOf(LogType.CHAIN_SMALL to 12),
            ),
        )

        val kmLine = composeRule.onNodeWithText(
            string(R.string.logbook_row_join, string(R.string.logbook_interval_every, formatOdometer(1_000, locale)), string(R.string.logbook_due_in, formatOdometer(700, locale))),
            useUnmergedTree = true,
        )
        val timeLine = lineContaining(string(R.string.logbook_due_date, formatLogDate(last.plusMonths(12), locale)))
        kmLine.assertExists()
        timeLine.assertExists()
        assertEquals(StatusColors.warningOn(surface), colorOf(timeLine))
        assertEquals(muted, colorOf(kmLine))
        assertTrue("die schlechtere Stufe (Zeit, bald) steht zuerst", timeLine.getBoundsInRoot().top < kmLine.getBoundsInRoot().top)
    }

    @Test
    fun aTimeOnlyInterval_showsItsLine_evenWithoutAnyGpsEstimate() {
        // Eintrag vor 29 Tagen, 1 Monat: Rest 2 Tage ... (bald); keine Schaetzung (estimatedKm = null), kein Kilometer-Intervall
        val last = today.minusMonths(1).plusDays(2)
        showOverview(state(listOf(entry(1, LogType.SERVICE_SMALL, last, 12_000)), months = mapOf(LogType.SERVICE_SMALL to 1), estimatedKm = null))

        lineContaining(string(R.string.logbook_due_date, formatLogDate(last.plusMonths(1), locale))).assertExists()
    }

    @Test
    fun aTimeIntervalOnAKindWithoutAnEntry_showsJustTheInterval() {
        showOverview(state(listOf(entry(1, LogType.FUEL, today, 40_300)), months = mapOf(LogType.TIRE_CHANGE to 24)))

        composeRule.onNodeWithText(plural(R.plurals.logbook_interval_every_months, 24, 24), useUnmergedTree = true).assertExists()
    }

    @Test
    fun aTimeIntervalReachedToday_saysDueNow() {
        val last = today.minusMonths(6)
        showOverview(state(listOf(entry(1, LogType.CHAIN_SMALL, last, 40_000)), months = mapOf(LogType.CHAIN_SMALL to 6)))

        val line = lineContaining(string(R.string.logbook_due_now))
        line.assertExists()
        assertEquals(StatusColors.criticalOn(surface), colorOf(line))
    }

    @Test
    fun withoutAnyInterval_everyCellStillOffersToSetOne() {
        showOverview(state(listOf(entry(1, LogType.CHAIN_SMALL, today, 40_000))))

        composeRule.onAllNodesWithText(string(R.string.logbook_interval_set), useUnmergedTree = true).assertCountEquals(6)
    }

    @Test
    fun atFontScale1_3_theLinesOfACellWithBothRulesDoNotOverlapAndStayInsideTheCell() {
        val last = today.minusMonths(12).plusDays(10)
        showOverview(
            state(
                listOf(entry(1, LogType.CHAIN_SMALL, last, 40_000), entry(2, LogType.FUEL, today, 40_300)),
                intervals = mapOf(LogType.CHAIN_SMALL to 1_000),
                months = mapOf(LogType.CHAIN_SMALL to 12),
            ),
            fontScale = 1.3f,
        )

        val cell = composeRule.onNodeWithTag(logbookOverviewItemTestTag(LogType.CHAIN_SMALL), useUnmergedTree = true)
        val cellBounds = cell.fetchSemanticsNode().boundsInRoot
        val lines = cell.onChildren().fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.top }
        assertTrue("die Zelle hat mehrere Zeilen", lines.size >= 5)
        lines.zipWithNext().forEach { (a, b) -> assertTrue("Zeilen ueberlappen: $a / $b", a.bottom <= b.top + 1f) }
        assertTrue("die letzte Zeile ragt nicht aus der Zelle", lines.last().bottom <= cellBounds.bottom + 1f)
    }

    // --- Einstellungsliste ---

    private val savedFromList = mutableListOf<Triple<LogType, Int, Int>>()

    private fun showList(km: Map<LogType, Int> = emptyMap(), months: Map<LogType, Int> = emptyMap()) {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
                var kmState by remember { mutableStateOf(km) }
                var monthsState by remember { mutableStateOf(months) }
                MaintenanceIntervalsList(
                    kmState,
                    monthsState,
                    onChange = { type, k, m ->
                        savedFromList += Triple(type, k, m)
                        kmState = if (k == 0) kmState - type else kmState + (type to k)
                        monthsState = if (m == 0) monthsState - type else monthsState + (type to m)
                    },
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun rowText(type: LogType, text: String): SemanticsNodeInteraction {
        composeRule.onNodeWithTag(MAINTENANCE_LIST_TEST_TAG).performScrollToNode(hasTestTag(maintenanceIntervalRowTestTag(type)))
        composeRule.waitForIdle()
        return composeRule.onNode(hasText(text) and hasAnyAncestor(hasTestTag(maintenanceIntervalRowTestTag(type))), useUnmergedTree = true)
    }

    @Test
    fun aRowWithBothIntervals_showsKilometresAndMonthsJoined() {
        showList(km = mapOf(LogType.CHAIN_SMALL to 5_000), months = mapOf(LogType.CHAIN_SMALL to 24))

        val expected = string(
            R.string.logbook_row_join,
            string(R.string.logbook_interval_every, formatOdometer(5_000, locale)),
            plural(R.plurals.logbook_interval_every_months, 24, 24),
        )
        rowText(LogType.CHAIN_SMALL, expected).assertExists()
    }

    @Test
    fun aRowWithMonthsOnly_showsJustTheMonths() {
        showList(months = mapOf(LogType.SERVICE_LARGE to 24))

        rowText(LogType.SERVICE_LARGE, plural(R.plurals.logbook_interval_every_months, 24, 24)).assertExists()
    }

    @Test
    fun aRowWithNothing_saysNotSet() {
        showList()

        for (type in MAINTENANCE_TYPES) rowText(type, string(R.string.settings_maintenance_not_set)).assertExists()
    }

    @Test
    fun theDialogOfARow_showsBothStoredValues_andSavingReportsBoth() {
        showList(km = mapOf(LogType.TIRE_CHANGE to 15_000), months = mapOf(LogType.TIRE_CHANGE to 36))

        composeRule.onNodeWithTag(MAINTENANCE_LIST_TEST_TAG).performScrollToNode(hasTestTag(maintenanceIntervalRowTestTag(LogType.TIRE_CHANGE)))
        composeRule.onNodeWithTag(maintenanceIntervalRowTestTag(LogType.TIRE_CHANGE)).performClick()
        composeRule.waitForIdle()
        kmField().assertTextContains("15000")
        monthsField().assertTextContains("36")
        monthsField().performTextReplacement("360") // ueber der Grenze: ungueltig
        saveButton().assertIsNotEnabled()
    }

    @Test
    fun savingFromTheList_reportsKilometresAndMonthsTogether_andTheRowFollows() {
        showList()

        composeRule.onNodeWithTag(MAINTENANCE_LIST_TEST_TAG).performScrollToNode(hasTestTag(maintenanceIntervalRowTestTag(LogType.CHAIN_LARGE)))
        composeRule.onNodeWithTag(maintenanceIntervalRowTestTag(LogType.CHAIN_LARGE)).performClick()
        composeRule.waitForIdle()
        kmField().performTextInput("6000")
        monthsField().performTextInput("12")
        saveButton().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Triple(LogType.CHAIN_LARGE, 6_000, 12)), savedFromList)
        rowText(
            LogType.CHAIN_LARGE,
            string(R.string.logbook_row_join, string(R.string.logbook_interval_every, formatOdometer(6_000, locale)), plural(R.plurals.logbook_interval_every_months, 12, 12)),
        ).assertExists()
    }

    // --- Hilfen ---

    private val muted get() = blueColorScheme.onSurfaceVariant
}
