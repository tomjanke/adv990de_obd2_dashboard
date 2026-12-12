package de.adv990de.obd2.ui.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.track.RecordingState
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.StatusColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** Das Track-Symbol des Dashboards (56-dp-Zelle, Doppelkurve) in seinen Zustaenden, als Bildpunkte gelesen: grau ohne Marke, rot mit roter Marke, gruen mit gruener Marke und Play-Dreieck beim Nachfahren. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RecordingButtonDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val recording = RecordingState.Recording(1, 10, 100.0, 0, signal = true, writeFailed = false)

    private var starts = 0
    private var stops = 0
    private var menus = 0

    private fun show(state: RecordingState = RecordingState.Idle, following: Boolean = false) {
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                // Ein weisser Grund: der Knopf selbst hat keinen Hintergrund, und die Aufnahme liest „nichts gezeichnet“ sonst als undurchsichtigen Punkt.
                Box(Modifier.background(Color.White)) {
                    RecordingButton(state, onStart = { starts++ }, onStopRequest = { stops++ }, following = following, onFollowMenu = { menus++ })
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun button() = composeRule.onNodeWithTag(RECORDING_BUTTON_TEST_TAG)

    private fun near(a: Color, b: Color, tolerance: Float = 0.03f) = abs(a.red - b.red) < tolerance && abs(a.green - b.green) < tolerance && abs(a.blue - b.blue) < tolerance

    /** Die Pixel der Zelle (56 × 56 dp). */
    private fun pixels() = button().captureToImage().toPixelMap()

    /** Wie viele Bildpunkte der Zelle die Farbe [c] haben (die Striche des Symbols sind geglaettet, ein paar Bildpunkte am Rand weichen ab). */
    private fun countNear(p: androidx.compose.ui.graphics.PixelMap, c: Color): Int {
        var n = 0
        for (y in 0 until p.height) for (x in 0 until p.width) if (near(p[x, y], c)) n++
        return n
    }

    /** Der Mittelpunkt der Marke: 12,8 dp rechts und oberhalb der Mitte der Zelle (Mockup `badge()`, 0,40 × 32 dp). */
    private fun badgeCentre(p: androidx.compose.ui.graphics.PixelMap): Color {
        val unit = p.width / 56f
        return p[(p.width / 2 + 12.8f * unit).toInt(), (p.height / 2 - 12.8f * unit).toInt()]
    }

    @Test
    fun theCellIs56dpWide_andItsTouchTargetToo() {
        show(RecordingState.Idle)
        button().assertWidthIsEqualTo(56.dp).assertHeightIsEqualTo(56.dp)
        button().assertTouchTargetAtLeast56(Density(composeRule.activity))
    }

    @Test
    fun idleIsAGreyGlyphWithoutAMark() {
        show(RecordingState.Idle)
        val p = pixels()
        val grey = lightColorScheme().onSurfaceVariant
        assertTrue("the glyph is drawn in onSurfaceVariant", countNear(p, grey) > 60)
        assertEquals("nothing red", 0, countNear(p, StatusColors.Critical))
        assertEquals("nothing green", 0, countNear(p, StatusColors.TrafficLightGreen))
        assertTrue("no mark at the top end: ${badgeCentre(p)}", near(badgeCentre(p), lightColorScheme().background) || near(badgeCentre(p), Color.White))
    }

    @Test
    fun recordingIsARedGlyphWithARedMark() {
        show(recording)
        val p = pixels()
        assertTrue("the glyph is red", countNear(p, StatusColors.Critical) > 100)
        assertTrue("a red mark at the top end: ${badgeCentre(p)}", near(badgeCentre(p), StatusColors.Critical))
    }

    @Test
    fun followingIsAGreenGlyphWithAGreenMarkAndADarkPlayTriangle() {
        show(following = true)
        val p = pixels()
        val unit = p.width / 56f
        assertTrue("the glyph is green", countNear(p, StatusColors.TrafficLightGreen) > 100)
        val bx = p.width / 2 + 12.8f * unit
        val by = p.height / 2 - 12.8f * unit
        assertTrue("the triangle is dark in the middle of the mark: ${p[bx.toInt(), by.toInt()]}", near(p[bx.toInt(), by.toInt()], StatusColors.OnTrafficLightGreen))
        val beside = p[(bx - 4.2f * unit).toInt(), by.toInt()]
        assertTrue("the mark is green beside the triangle: $beside", near(beside, StatusColors.TrafficLightGreen))
    }

    @Test
    fun recordingWinsWhenBothAreTrue() {
        show(recording, following = true)
        val p = pixels()
        assertTrue("a recording is shown as such: ${badgeCentre(p)}", near(badgeCentre(p), StatusColors.Critical))
        assertEquals("no green", 0, countNear(p, StatusColors.TrafficLightGreen))
        button().performClick()
        assertEquals(1, stops)
        assertEquals(0, menus)
    }

    // ── Antippen und Beschreibung ─────────────────────────────────────────────

    @Test
    fun aTapWhileFollowingOpensTheMenuAndStartsNoRecording() {
        show(following = true)
        button().performClick()
        assertEquals(1, menus)
        assertEquals(0, starts)
        assertEquals(0, stops)
    }

    @Test
    fun aTapWhileIdleStartsAndWhileRecordingAsksToStop() {
        show(RecordingState.Idle)
        button().performClick()
        assertEquals(1, starts)
        assertEquals(0, menus)
    }

    @Test
    fun aTapWhileRecordingAsksToStop() {
        show(recording)
        button().performClick()
        assertEquals(1, stops)
        assertEquals(0, starts)
    }

    @Test
    fun theDescriptionNamesTheState() {
        show(following = true)
        button().assertContentDescriptionEquals(composeRule.activity.getString(R.string.dashboard_track_follow_cd))
    }

    @Test
    fun theButtonKeepsItsTouchTargetAndIsLockedWhileStarting() {
        show(following = true)
        button().assertTouchTargetAtLeast56(Density(composeRule.activity))
        button().assertIsEnabled()
    }

    @Test
    fun whileStartingTheButtonIsLockedEvenWhenFollowing() {
        show(RecordingState.Starting, following = true)
        button().assertIsNotEnabled()
    }
}
