package de.adv990de.obd2.ui.trips

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.components.SectionSwitch
import de.adv990de.obd2.ui.history.HISTORY_EXPORT_TEST_TAG
import de.adv990de.obd2.ui.tracks.TRACKS_START_TEST_TAG
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Der Reiter "Fahrten" ([TripsAndFaultsScreen]): ein zweiteiliger Umschalter "Fahrten | Tracks" ueber der Fahrtenliste und den Tracks (die Fehlercodes, das Logbuch und
 * die Fahrzeug-Info stehen im Reiter "Fahrzeug", s. `VehicleScreenTest`). Der Inhalt der Seiten selbst ist Sache von `HistoryScreenTest` und den Tests unter `ui/tracks`;
 * hier die Verdrahtung: welcher Bereich steht wo, bleibt er nach einer Drehung, und hat der Tracks-Bereich keinen Zurueckpfeil (er ist ein Bereich des Reiters, keine Unterseite).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TripsAndFaultsScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    private val connected = MutableStateFlow(true)

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository {
        every { isConnectedFlow } returns connected
        coEvery { readDtcs() } returns emptyList()
    }

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun segment(section: TripsSection) = composeRule.onNodeWithTag(tripsSectionTestTag(section))

    private fun launch() {
        composeRule.setContent { TripsAndFaultsScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()
    }

    @Test
    fun itStartsOnTheTrips_withTwoSegmentsOfAtLeast56dp() {
        launch()

        assertEquals(2, TripsSection.entries.size)
        for (section in TripsSection.entries) {
            segment(section).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
            // Die Beschriftung kann zweimal da sein (Segment und Seitentitel).
            composeRule.onAllNodesWithText(string(section.labelRes)).onFirst().assertIsDisplayed()
        }
        segment(TripsSection.Trips).assertIsSelected()
        // Die Fahrtenliste erkennt man am Export-Knopf ihrer Kopfleiste (der Titel "Fahrten" gleicht im Spanischen dem Segment und dem Reiter: dreimal "Viajes").
        composeRule.onNodeWithTag(HISTORY_EXPORT_TEST_TAG).assertIsDisplayed()
    }

    @Test
    fun theTripsListDoesNotReadTheVehicle() {
        launch()

        coVerify(exactly = 0) { obdRepository.readDtcs() }
    }

    @Test
    fun theTracksSegmentShowsTheTracksList() {
        launch()

        segment(TripsSection.Tracks).performClick()
        composeRule.waitForIdle()

        segment(TripsSection.Tracks).assertIsSelected()
        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
        // "Tracks" steht zweimal da: als Segment und als Titel der Seite.
        composeRule.onAllNodesWithText(string(R.string.tracks_title)).assertCountEquals(2)
        composeRule.onAllNodesWithTag(HISTORY_EXPORT_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun theTracksSegmentHasNoBackArrow() {
        launch()

        segment(TripsSection.Tracks).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(string(R.string.nav_back_desc)).assertCountEquals(0)
    }

    @Test
    fun theSelectedSegmentSurvivesRecreation() {
        // Eine Drehung baut die Oberflaeche neu auf; der Bereich gehoert zur Seite (rememberSaveable).
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { TripsAndFaultsScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()
        segment(TripsSection.Tracks).performClick()
        composeRule.waitForIdle()
        segment(TripsSection.Tracks).assertIsSelected()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        segment(TripsSection.Tracks).assertIsSelected()
        composeRule.onNodeWithTag(TRACKS_START_TEST_TAG).assertIsDisplayed()
    }

    /** Zeigt den Umschalter in einem Fenster der Breite [widthDp] mit der Systemschrift [fontScale] und liefert je Bereich das Textlayout seiner Beschriftung. */
    private fun labelLayouts(widthDp: Int, fontScale: Float): Map<TripsSection, TextLayoutResult> {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                Box(Modifier.requiredWidth(widthDp.dp)) {
                    SectionSwitch(
                        options = TripsSection.entries,
                        selected = TripsSection.Trips,
                        label = { stringResource(it.labelRes) },
                        testTag = ::tripsSectionTestTag,
                        onSelect = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        return TripsSection.entries.associateWith { section ->
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(string(section.labelRes)).fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.first()
        }
    }

    private fun assertOneLineAt(widthDp: Int, fontScale: Float) {
        for ((section, layout) in labelLayouts(widthDp, fontScale)) {
            assertEquals("${string(section.labelRes)} bei $widthDp dp, Schrift $fontScale", 1, layout.lineCount)
            assertTrue("${string(section.labelRes)} wird in der Hoehe abgeschnitten", !layout.didOverflowHeight)
        }
    }

    // `setContent` darf je Test nur einmal laufen: ein Test je Fenster.
    @Test
    fun theTwoLabelsFitOnOneLine_at448dp_withTheFontAt130Percent() = assertOneLineAt(448, 1.3f)

    @Test
    fun theTwoLabelsFitOnOneLine_inTheNarrowest360dpWindow_withTheFontAt130Percent() = assertOneLineAt(360, 1.3f)
}
