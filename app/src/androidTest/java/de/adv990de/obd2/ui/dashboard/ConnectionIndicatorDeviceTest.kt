package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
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
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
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

/**
 * Das Bluetooth-Symbol des Dashboards (Phase 5): eine 56-dp-Zelle mit 32-dp-Symbol, der Statuspunkt oben rechts am Symbol. **Nur ohne Verbindung antippbar** (Einstellungen): bei stehender
 * Verbindung ein reines Symbol, damit ein Fehltipp waehrend der Fahrt nichts tut.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ConnectionIndicatorDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private var opened = 0

    private fun show(connected: Boolean = false, reconnecting: Boolean = false, error: Boolean = false, direction: androidx.compose.ui.unit.LayoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr) {
        composeRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) {
                AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                    Box(Modifier.background(Color.White)) {
                        ConnectionIndicator(isConnected = connected, isReconnecting = reconnecting, hasError = error, onOpenSettings = { opened++ })
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun cell() = composeRule.onNodeWithTag(CONNECTION_INDICATOR_TEST_TAG)

    private fun near(a: Color, b: Color, tolerance: Float = 0.03f) = abs(a.red - b.red) < tolerance && abs(a.green - b.green) < tolerance && abs(a.blue - b.blue) < tolerance

    private fun pixels() = cell().captureToImage().toPixelMap()

    private fun countNear(p: PixelMap, c: Color): Int {
        var n = 0
        for (y in 0 until p.height) for (x in 0 until p.width) if (near(p[x, y], c)) n++
        return n
    }

    /** Der Mittelpunkt des Statuspunkts: 12,8 dp rechts und oberhalb der Mitte der Zelle (Mockup `badge()`). */
    private fun dot(p: PixelMap): Color {
        val unit = p.width / 56f
        return p[(p.width / 2 + 12.8f * unit).toInt(), (p.height / 2 - 12.8f * unit).toInt()]
    }

    // ── Groesse ───────────────────────────────────────────────────────────────

    @Test fun theCellIs56dp_whenConnected() { show(connected = true); cell().assertWidthIsEqualTo(56.dp).assertHeightIsEqualTo(56.dp) }

    @Test fun theCellIs56dp_whenDisconnected() { show(); cell().assertWidthIsEqualTo(56.dp).assertHeightIsEqualTo(56.dp) }

    @Test fun theCellIs56dp_whenConnecting() { show(reconnecting = true); cell().assertWidthIsEqualTo(56.dp).assertHeightIsEqualTo(56.dp) }

    @Test fun theTouchTargetIsAtLeast56dp_whenDisconnected() { show(error = true); cell().assertTouchTargetAtLeast56(Density(composeRule.activity)) }

    // ── Antippen ──────────────────────────────────────────────────────────────

    @Test
    fun aTapWhenConnectedDoesNothing() {
        show(connected = true)
        cell().assertHasNoClickAction()
        cell().performClick()
        assertEquals(0, opened)
    }

    @Test
    fun aTapWhenDisconnectedOpensTheSettings() {
        show(error = true)
        cell().assertHasClickAction()
        cell().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun aTapWhileConnectingOpensTheSettings() {
        show(reconnecting = true)
        cell().performClick()
        assertEquals(1, opened)
    }

    // ── Aussehen ──────────────────────────────────────────────────────────────

    @Test
    fun theDotStaysAtTheTopRightOfTheGlyph_inARightToLeftLayout() {
        // Die Glyphen (Bluetooth, Doppelkurve) werden nicht gespiegelt, die Marke darf es auch nicht: `offset` spiegelt unter RTL, `absoluteOffset` nicht.
        show(connected = true, direction = androidx.compose.ui.unit.LayoutDirection.Rtl)
        assertTrue("green dot at the top right also in RTL: ${dot(pixels())}", near(dot(pixels()), StatusColors.TrafficLightGreen))
    }

    @Test
    fun theDotIsGreenAtTheTopEndOfTheGlyph_whenConnected() {
        show(connected = true)
        assertTrue("green dot at the top end: ${dot(pixels())}", near(dot(pixels()), StatusColors.TrafficLightGreen))
    }

    @Test
    fun theDotIsRed_whenTheConnectionFailed() {
        show(error = true)
        assertTrue("red dot at the top end: ${dot(pixels())}", near(dot(pixels()), StatusColors.Critical))
    }

    @Test
    fun thereIsNoDot_whenNothingWasTried() {
        show()
        val d = dot(pixels())
        assertTrue("no dot: $d", near(d, lightColorScheme().background) || near(d, Color.White))
    }

    @Test
    fun theGlyphIsPrimaryWhenConnected_otherwiseOnSurfaceVariant() {
        show(connected = true)
        assertTrue("primary glyph", countNear(pixels(), lightColorScheme().primary) > 60)
    }

    @Test
    fun theGlyphIsOnSurfaceVariantWhenDisconnected() {
        show(error = true)
        assertTrue("grey glyph", countNear(pixels(), lightColorScheme().onSurfaceVariant) > 60)
    }
}
