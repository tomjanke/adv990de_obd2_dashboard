package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.fuel.FuelGaugeState
import de.adv990de.obd2.track.RecordingState
import de.adv990de.obd2.ui.tracks.RECORDING_BUTTON_TEST_TAG
import de.adv990de.obd2.ui.tracks.RecordingButton
import de.adv990de.obd2.ui.components.FUEL_GAUGE_ROW_TEST_TAG
import de.adv990de.obd2.ui.components.FUEL_GAUGE_TRACK_TEST_TAG
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die Geometrie des Kopfes ([RpmBar], Phase 5, Entwurf „Eine Linie“): Band, Gangkasten, Statuszellen und die Linie stehen **rechts verankert** da, wo die Spec es sagt — fuer die 997 dp
 * des Pixel 8 Pro quer und die 448 dp hochkant (Fenster per `requiredWidth` nachgestellt, alle Lagen relativ zur linken Kante des Kopfes in dp).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DashboardHeaderGeometryDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private var resets = 0
    private val gauge = FuelGaugeState(rangeFullKm = 320, kmSinceFill = 70f)

    private val density get() = composeRule.activity.resources.displayMetrics.density

    private fun show(landscape: Boolean, width: Dp, fontScale: Float = 1f, fuel: FuelGaugeState? = null, realCells: Boolean = false) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                    Box(Modifier.requiredWidth(width)) {
                        RpmBar(
                            rpm = 4500f, threshold = 7000, gear = 3, oilBarColor = OilBarColor.Green,
                            isLandscape = landscape,
                            fuel = fuel,
                            onFuelResetRequested = { resets++ },
                            modifier = Modifier.testTag(ROOT),
                            trailingContent = {
                                if (realCells) {
                                    // Die echten Zellen (IconButton, Marken), nicht ihre Platzhalter.
                                    RecordingButton(recording = RecordingState.Idle, onStart = {}, onStopRequest = {})
                                    ConnectionIndicator(isConnected = false, isReconnecting = false, hasError = true, onOpenSettings = {})
                                } else {
                                    Box(Modifier.size(56.dp).testTag(TRACK))
                                    Box(Modifier.size(56.dp).testTag(BLUETOOTH))
                                }
                            },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun bounds(tag: String): Rect = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun root() = bounds(ROOT)

    /** Eine Kante in dp, von der linken Kante des Kopfes aus gezaehlt. */
    private fun x(px: Float) = (px - root().left) / density

    private fun y(px: Float) = (px - root().top) / density

    private fun segments() = composeRule.onNodeWithContentDescription(composeRule.activity.getString(R.string.dashboard_rpm_bar_desc, rpmForSpeech(4500f))).fetchSemanticsNode().boundsInRoot

    private fun near(expected: Float, actual: Float, what: String) = assertEquals(what, expected, actual, 1.2f)

    private fun assertRect(what: String, r: Rect, left: Float, top: Float, right: Float, bottom: Float) {
        near(left, x(r.left), "$what links")
        near(right, x(r.right), "$what rechts")
        near(top, y(r.top), "$what oben")
        near(bottom, y(r.bottom), "$what unten")
    }

    // ── Querformat, 997 dp ────────────────────────────────────────────────────

    @Test
    fun landscape_bandGearAndCellsStandWhereTheSpecSays() {
        show(landscape = true, width = 997.dp)
        assertRect("Band", segments(), 0f, 8f, 816f, 48f)
        assertRect("Gangkasten", bounds(GEAR_BOX_TEST_TAG), 824f, 8f, 864f, 76f)
        assertRect("Track-Zelle", bounds(TRACK), 864f, 12f, 920f, 68f)
        assertRect("Bluetooth-Zelle", bounds(BLUETOOTH), 920f, 12f, 976f, 68f)
    }

    @Test
    fun landscape_theLastCellStays21dpFromTheEdge_outsideTheDisplayCorner() {
        show(landscape = true, width = 997.dp)
        near(21f, (root().right - bounds(BLUETOOTH).right) / density, "Abstand rechts")
    }

    @Test
    fun landscape_theGaugeLineIs16dpHighAtY60_andStartsAt11dp() {
        show(landscape = true, width = 997.dp)
        assertRect("Linie", bounds(GAUGE_LINE_TEST_TAG), 11f, 60f, 816f, 76f)
    }

    // ── Hochformat, 448 dp ────────────────────────────────────────────────────

    @Test
    fun portrait_orderIsBandTrackBluetoothGear() {
        show(landscape = false, width = 448.dp)
        assertRect("Band", segments(), 0f, 8f, 272f, 48f)
        assertRect("Track-Zelle", bounds(TRACK), 288f, 0f, 344f, 56f)
        assertRect("Bluetooth-Zelle", bounds(BLUETOOTH), 344f, 0f, 400f, 56f)
        assertRect("Gangkasten", bounds(GEAR_BOX_TEST_TAG), 400f, 8f, 440f, 76f)
    }

    @Test
    fun portrait_theGaugeLineRunsFrom11To392_atY60() {
        show(landscape = false, width = 448.dp)
        assertRect("Linie", bounds(GAUGE_LINE_TEST_TAG), 11f, 60f, 392f, 76f)
    }

    // ── beide Ausrichtungen ──────────────────────────────────────────────────

    @Test
    fun theHeaderIs88dpTall_withAHairlineInOutlineAtTheBottom() {
        show(landscape = true, width = 997.dp)
        near(88f, root().height / density, "Hoehe des Kopfes")
        val image = composeRule.onNodeWithTag(ROOT).captureToImage().toPixelMap()
        val outline = lightColorScheme().outline
        val last = image[image.width / 2, image.height - 1]
        assertTrue("letzte Bildpunktzeile in outline: $last", kotlin.math.abs(last.red - outline.red) < 0.03f && kotlin.math.abs(last.green - outline.green) < 0.03f)
    }

    @Test
    fun theOilCanSitsWithItsBoxAt11dp_soItsVisibleEdgeIs12dp() {
        show(landscape = true, width = 997.dp)
        near(11f, x(bounds(OIL_BAR_ICON_TEST_TAG).left), "Kante der Kanne")
    }

    @Test
    fun noElementOverlapsAnotherOne_inEitherLayout() {
        for ((landscape, width) in listOf(true to 997.dp, false to 448.dp)) {
            show(landscape, width)
            val all = mapOf(
                "Band" to segments(), "Gang" to bounds(GEAR_BOX_TEST_TAG), "Track" to bounds(TRACK),
                "Bluetooth" to bounds(BLUETOOTH), "Linie" to bounds(GAUGE_LINE_TEST_TAG),
            ).entries.toList()
            for (i in all.indices) for (j in i + 1 until all.size) {
                assertFalse("${all[i].key} und ${all[j].key} ueberlappen (landscape=$landscape)", all[i].value.overlaps(all[j].value))
            }
            composeRule.activityRule.scenario.recreate()
        }
    }

    @Test
    fun atAWindowOf360dpInPortrait_nothingOverlaps_andTheBandKeepsAPositiveWidth() {
        show(landscape = false, width = 360.dp)
        val band = segments()
        assertTrue("Band ist breit genug: ${band.width / density} dp", band.width / density > 100f)
        val all = listOf(band, bounds(GEAR_BOX_TEST_TAG), bounds(TRACK), bounds(BLUETOOTH), bounds(GAUGE_LINE_TEST_TAG))
        for (i in all.indices) for (j in i + 1 until all.size) assertFalse("Elemente $i und $j ueberlappen", all[i].overlaps(all[j]))
    }

    @Test
    fun theGearDigitKeepsItsFixedFontScale_atASystemFontScaleOf1_3() {
        show(landscape = true, width = 997.dp, fontScale = 1.3f)
        // assertExists, nicht assertIsDisplayed: der 997 dp breite Kopf ragt im 448-dp-Fenster des Hochformats ueber den Rand, der Gangkasten liegt dort ausserhalb des Sichtbaren (nur die Masse zaehlen).
        composeRule.onNodeWithText("3").assertExists()
        val digit = bounds(GEAR_BOX_TEST_TAG)
        near(68f, digit.height / density, "Gangkasten bleibt 68 dp hoch")
        near(40f, digit.width / density, "Gangkasten bleibt 40 dp breit")
    }

    // ── die Tankanzeige als rechte Haelfte der Linie ─────────────────────────

    private fun oilStrip() = bounds(OIL_BAR_STRIP_TEST_TAG)
    private fun oilCan() = bounds(OIL_BAR_ICON_TEST_TAG)
    private fun fuel() = bounds(FUEL_GAUGE_ROW_TEST_TAG)

    @Test
    fun landscape_theTwoHalvesAreEquallyWide_with28DpBetween() {
        show(landscape = true, width = 997.dp, fuel = gauge)
        val oilWidth = (oilStrip().right - oilCan().left) / density
        near(388.5f, oilWidth, "Breite der Oel-Haelfte")
        near(388.5f, fuel().width / density, "Breite der Tank-Haelfte")
        near(28f, (fuel().left - oilStrip().right) / density, "Luecke zwischen den Haelften")
        near(816f, x(fuel().right), "die Tank-Haelfte endet am Ende der Linie")
    }

    @Test
    fun portrait_theTwoHalvesAreEquallyWide_with28DpBetween() {
        show(landscape = false, width = 448.dp, fuel = gauge)
        near(176.5f, (oilStrip().right - oilCan().left) / density, "Breite der Oel-Haelfte")
        near(176.5f, fuel().width / density, "Breite der Tank-Haelfte")
        near(28f, (fuel().left - oilStrip().right) / density, "Luecke")
        near(392f, x(fuel().right), "Ende der Linie")
    }

    @Test
    fun withoutAGaugeTheOilStripTakesTheWholeLine_andThereIsNoFuelNode() {
        show(landscape = true, width = 997.dp, fuel = null)
        composeRule.onNodeWithTag(FUEL_GAUGE_ROW_TEST_TAG).assertDoesNotExist()
        near(816f, x(oilStrip().right), "Streifen reicht bis zum Ende der Linie")
    }

    @Test
    fun landscape_theResetAreaIsTheWholeRightHalf_from_y50_toTheHairline() {
        show(landscape = true, width = 997.dp, fuel = gauge)
        assertRect("Reset-Flaeche", fuel(), 427.5f, 50f, 816f, 87f)
    }

    @Test
    fun portrait_theResetAreaIsTheWholeRightHalf_from_y56_toTheHairline() {
        show(landscape = false, width = 448.dp, fuel = gauge)
        assertRect("Reset-Flaeche", fuel(), 215.5f, 56f, 392f, 87f)
    }

    @Test
    fun theResetAreaOverlapsNeitherAStatusCellNorTheBand_inEitherLayout() {
        for ((landscape, width) in listOf(true to 997.dp, false to 448.dp)) {
            show(landscape, width, fuel = gauge)
            for (other in listOf(segments(), bounds(TRACK), bounds(BLUETOOTH), bounds(GEAR_BOX_TEST_TAG))) {
                assertFalse("die Reset-Flaeche ueberlappt ein Nachbar-Element (landscape=$landscape)", fuel().overlaps(other))
            }
            composeRule.activityRule.scenario.recreate()
        }
    }

    @Test
    fun aLongPressOnTheResetAreaAsksToReset_aTapDoesNot() {
        show(landscape = true, width = 997.dp, fuel = gauge)
        composeRule.onNodeWithTag(FUEL_GAUGE_ROW_TEST_TAG).performClick()
        assertEquals(0, resets)
        composeRule.onNodeWithTag(FUEL_GAUGE_ROW_TEST_TAG).performTouchInput { longClick() }
        assertEquals(1, resets)
    }

    @Test
    fun atAWindowOf360dpInPortrait_theRealCellsAndTheFuelResetAreaOverlapNothing() {
        // Review Phase 5: der 360-dp-Test mit Platzhalter-Boxen und ohne Tankanzeige haette einen Fehler an den echten Zellen oder der Reset-Flaeche nicht gesehen.
        show(landscape = false, width = 360.dp, fuel = gauge, realCells = true)
        val parts = mapOf(
            "Band" to segments(),
            "Gangkasten" to bounds(GEAR_BOX_TEST_TAG),
            "Track-Zelle" to bounds(RECORDING_BUTTON_TEST_TAG),
            "Bluetooth-Zelle" to bounds(CONNECTION_INDICATOR_TEST_TAG),
            "Oel-Haelfte" to bounds(OIL_BAR_STRIP_TEST_TAG),
            "Tank-Reset-Flaeche" to fuel(),
        )
        assertEquals("Track-Zelle ist 56 dp breit", 56f, parts.getValue("Track-Zelle").width / density, 1f)
        assertEquals("Bluetooth-Zelle ist 56 dp breit", 56f, parts.getValue("Bluetooth-Zelle").width / density, 1f)
        val names = parts.keys.toList()
        for (i in names.indices) for (j in i + 1 until names.size) {
            assertFalse("${names[i]} und ${names[j]} ueberlappen", parts.getValue(names[i]).overlaps(parts.getValue(names[j])))
        }
    }

    @Test
    fun atAWindowOf360dpInPortrait_theFuelSegmentsKeepAPositiveWidth() {
        show(landscape = false, width = 360.dp, fuel = gauge)
        val track = composeRule.onNodeWithTag(FUEL_GAUGE_TRACK_TEST_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        // Grenze, nicht Ziel: bei 360 dp bleiben dem Balken nur rund 24 dp (Segmente rund 1 dp) — die Spec legt nur 448 dp (rund 68 dp, Segmente rund 6 dp) fest. Der Test haelt fest, dass er nie verschwindet oder negativ wird.
        assertTrue("der Balken ist ${track.width / density} dp breit", track.width / density > 10f)
    }

    @Test
    fun withALargeSystemFont_theRangeNumberShrinksInsteadOfBeingCut_andTheCellsKeep56Dp() {
        show(landscape = false, width = 448.dp, fontScale = 1.3f, fuel = FuelGaugeState(rangeFullKm = 1000, kmSinceFill = 0f))
        near(56f, bounds(TRACK).width / density, "Track-Zelle bleibt 56 dp")
        near(56f, bounds(BLUETOOTH).height / density, "Bluetooth-Zelle bleibt 56 dp")
        val number = composeRule.onNodeWithTag(de.adv990de.obd2.ui.components.FUEL_GAUGE_RANGE_TEST_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("die Zahl ist in ihre 64-dp-Box eingepasst: ${number.width / density} dp", number.width / density <= 64f)
    }

    private companion object {
        const val ROOT = "header_root"
        const val TRACK = "cell_track"
        const val BLUETOOTH = "cell_bluetooth"
    }
}
