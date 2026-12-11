package de.adv990de.obd2.ui.vehicle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Text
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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.obd.model.DtcEntry
import de.adv990de.obd2.ui.components.SectionSwitch
import de.adv990de.obd2.ui.navigation.Screen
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
 * Der Reiter "Fahrzeug" ([VehicleScreen]): ein vierteiliger Umschalter "Aktuell | Historie | Logbuch | Info" ueber den beiden Ansichten der Fehlercodes, dem Logbuch
 * und der Fahrzeug-Info. Die Inhalte der Seiten selbst pruefen `DtcScreenTest`, `VehicleInfoScreenTest` und die Logbuch-Tests; hier die Verdrahtung: welcher Bereich
 * steht wo, bleibt er nach einer Drehung und nach der Rueckkehr aus dem Freeze-Frame, und liest ein Wechsel nicht erneut vom Fahrzeug.
 *
 * Der Hilt-Graph kommt aus `TestAppModule`; nur das [ObdRepository] ist ersetzt, damit sich `readDtcs()` und `readVin()` zaehlen lassen.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class VehicleScreenTest {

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
        coEvery { readVin() } returns null
    }

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun segment(section: VehicleSection) = composeRule.onNodeWithTag(vehicleSectionTestTag(section))

    /**
     * Without [initial] the screen is composed exactly as `AppNavHost` does it (production default section), so a
     * test that does not name a section really exercises that default (mutation probe: default `Current` must fail).
     */
    private fun launch(initial: VehicleSection? = null) {
        composeRule.setContent {
            val navController = rememberNavController()
            if (initial == null) VehicleScreen(navController = navController)
            else VehicleScreen(navController = navController, initialSection = initial)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun itStartsOnTheLogbook_withFourSegmentsOfAtLeast56dp() {
        launch()

        // "Logbuch" steht zweimal da: als Segment und als Titel der Seite.
        composeRule.onAllNodesWithText(string(R.string.logbook_title)).assertCountEquals(2)
        assertEquals(4, VehicleSection.entries.size)
        for (section in VehicleSection.entries) {
            segment(section).assertIsDisplayed().assertHeightIsAtLeast(56.dp)
            // Die Beschriftung kann zweimal da sein (Segment und Seitentitel, z. B. "Logbuch").
            composeRule.onAllNodesWithText(string(section.labelRes)).onFirst().assertIsDisplayed()
        }
        segment(VehicleSection.Logbook).assertIsSelected()
    }

    @Test
    fun firstVisitReadsNothingFromTheVehicle() {
        launch()

        coVerify(exactly = 0) { obdRepository.readDtcs() }
        coVerify(exactly = 0) { obdRepository.readVin() }
    }

    @Test
    fun theSegmentsSwitchBetweenCurrentHistoryLogbookAndInfo() {
        launch()

        segment(VehicleSection.Current).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(R.string.dtc_title)).assertIsDisplayed()
        segment(VehicleSection.Current).assertIsSelected()

        segment(VehicleSection.History).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(R.string.dtc_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.dtc_history_empty)).assertIsDisplayed()
        segment(VehicleSection.History).assertIsSelected()

        segment(VehicleSection.Info).performClick()
        composeRule.waitForIdle()
        // "Info" steht nur als Segment da; der Titel der Seite ist die Fahrzeug-Info.
        composeRule.onNodeWithText(string(R.string.vehicle_info_title)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.dtc_title)).assertCountEquals(0)
        segment(VehicleSection.Info).assertIsSelected()

        segment(VehicleSection.Logbook).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(string(R.string.logbook_title)).assertCountEquals(2)
        composeRule.onNodeWithText(string(R.string.logbook_empty)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.vehicle_info_title)).assertCountEquals(0)
        segment(VehicleSection.Logbook).assertIsSelected()
    }

    @Test
    fun currentAndInfoReadWhenOpened() {
        launch()
        coVerify(exactly = 0) { obdRepository.readDtcs() }
        coVerify(exactly = 0) { obdRepository.readVin() }

        // Aktuell liest genau einmal beim Oeffnen, auch ueber einen Wechsel zwischen Aktuell und Historie hinweg.
        segment(VehicleSection.Current).performClick()
        composeRule.waitForIdle()
        coVerify(exactly = 1) { obdRepository.readDtcs() }
        segment(VehicleSection.History).performClick()
        composeRule.waitForIdle()
        segment(VehicleSection.Current).performClick()
        composeRule.waitForIdle()
        segment(VehicleSection.History).performClick()
        composeRule.waitForIdle()
        coVerify(exactly = 1) { obdRepository.readDtcs() }
        coVerify(exactly = 0) { obdRepository.readVin() }

        // Info liest die FIN genau einmal beim Oeffnen.
        segment(VehicleSection.Info).performClick()
        composeRule.waitForIdle()
        coVerify(exactly = 1) { obdRepository.readVin() }
        coVerify(exactly = 1) { obdRepository.readDtcs() }
    }

    @Test
    fun openingTheHistoryFromTheLogbookReadsOnce_andOnlyWhileConnected() {
        // Entscheidung 2026-12-11: auch die Historie liest beim Oeffnen (das Lesen speist das Badge "Aktiv"); nur das Logbuch liest nichts.
        launch()
        coVerify(exactly = 0) { obdRepository.readDtcs() }

        segment(VehicleSection.History).performClick()
        composeRule.waitForIdle()
        coVerify(exactly = 1) { obdRepository.readDtcs() }
        coVerify(exactly = 0) { obdRepository.readVin() }

        // Ein Wechsel zu Aktuell baut die Seite nicht neu auf: kein zweites Lesen.
        segment(VehicleSection.Current).performClick()
        composeRule.waitForIdle()
        coVerify(exactly = 1) { obdRepository.readDtcs() }
    }

    @Test
    fun theInfoSectionHasNoBackArrow() {
        launch(initial = VehicleSection.Info)

        composeRule.onNodeWithText(string(R.string.vehicle_info_title)).assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(string(R.string.nav_back_desc)).assertCountEquals(0)
    }

    @Test
    fun theLastSectionComesBackAfterRecreation() {
        // Eine Drehung baut die Oberflaeche neu auf; der Bereich gehoert zur Seite (rememberSaveable).
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { VehicleScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()
        segment(VehicleSection.History).performClick()
        composeRule.waitForIdle()
        segment(VehicleSection.History).assertIsSelected()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        segment(VehicleSection.History).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.dtc_title)).assertIsDisplayed()
    }

    @Test
    fun backFromTheFreezeFrame_showsTheSameSectionAgain() {
        coEvery { obdRepository.readDtcs() } returns listOf(DtcEntry("P0300", false))
        val freezeFrameMarker = "FREEZE_FRAME_DESTINATION_MARKER"
        lateinit var navController: NavHostController
        composeRule.setContent {
            navController = rememberNavController()
            NavHost(navController = navController, startDestination = Screen.Vehicle.route) {
                composable(Screen.Vehicle.route) { VehicleScreen(navController = navController) }
                composable(Screen.FreezeFrame.route) { Text(freezeFrameMarker) }
            }
        }
        composeRule.waitForIdle()
        segment(VehicleSection.Current).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.dtc_freeze_frame_link)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(freezeFrameMarker).assertIsDisplayed()

        composeRule.runOnUiThread { navController.popBackStack() }
        composeRule.waitForIdle()

        segment(VehicleSection.Current).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.dtc_freeze_frame_link)).assertIsDisplayed()
    }

    /** Zeigt den Umschalter in einem Fenster der Breite [widthDp] mit der Systemschrift [fontScale] und liefert je Bereich das Textlayout seiner Beschriftung. */
    private fun labelLayouts(widthDp: Int, fontScale: Float): Map<VehicleSection, TextLayoutResult> {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = fontScale)) {
                Box(Modifier.requiredWidth(widthDp.dp)) {
                    SectionSwitch(
                        options = VehicleSection.entries,
                        selected = VehicleSection.Logbook,
                        label = { stringResource(it.labelRes) },
                        testTag = ::vehicleSectionTestTag,
                        onSelect = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        return VehicleSection.entries.associateWith { section ->
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(string(section.labelRes)).fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.first()
        }
    }

    // Das Wagnis der vier Segmente ("Historie" und "Logbuch" sind die laengsten Woerter). Gemessen am Pixel 8 Pro am 2026-10-25 fuer den alten Umschalter mit denselben
    // Beschriftungen: auf einer Zeile bei 448 dp mit Schrift bis 130 % und bei 360 dp mit normaler Schrift; bei 360 dp und 130 % brechen sie um. `hasVisualOverflow`
    // taugt dafuer nicht (es meldet auch passende Texte), gezaehlt werden die Zeilen.

    private fun assertOneLineAt(widthDp: Int, fontScale: Float) {
        for ((section, layout) in labelLayouts(widthDp, fontScale)) {
            assertEquals("${string(section.labelRes)} bei $widthDp dp, Schrift $fontScale", 1, layout.lineCount)
        }
    }

    // `setContent` darf je Test nur einmal laufen: ein Test je Schriftgroesse.
    @Test
    fun theFourLabelsFitOnOneLine_at448dp_withTheNormalFont() = assertOneLineAt(448, 1.0f)

    @Test
    fun theFourLabelsFitOnOneLine_at448dp_withTheFontAt115Percent() = assertOneLineAt(448, 1.15f)

    @Test
    fun theFourLabelsFitOnOneLine_at448dp_withTheFontAt130Percent() = assertOneLineAt(448, 1.3f)

    @Test
    fun theFourLabelsFitOnOneLine_inTheNarrowest360dpWindow_withTheNormalFont() = assertOneLineAt(360, 1.0f)

    @Test
    fun inTheWorstCase_360dpWithTheFontAt130Percent_theLabelsWrapToTwoLines_butNothingIsCutOff() {
        for ((section, layout) in labelLayouts(widthDp = 360, fontScale = 1.3f)) {
            assertTrue("${string(section.labelRes)}: ${layout.lineCount} Zeilen", layout.lineCount <= 2)
            assertTrue("${string(section.labelRes)} wird in der Hoehe abgeschnitten", !layout.didOverflowHeight)
        }
    }
}
