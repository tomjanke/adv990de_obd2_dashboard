package de.adv990de.obd2.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Der Hinweis einer "--"-Kachel ("Mit Adapter verbinden") beruehrt weder die Beschriftung oben noch den Wert unten — auf der Mindesthoehe von 120 dp, bei grosser Systemschrift und in
 * den ueblichen Hoehen. Wo kein Platz ist, fehlt der Hinweis ganz (gemessen, `hintLinesThatFit`); wo er steht, ueberlappt er nichts.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class LiveValueTileHintDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val label = "COOLANT"
    private val hint = "Connect an adapter"

    private fun show(widthDp: Int, heightDp: Int, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
                    Box(Modifier.size(widthDp.dp, heightDp.dp)) {
                        LiveValueTile(
                            label = label, value = "--", unit = "°C", isPreview = true, hint = hint,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun boundsOfText(text: String): Rect {
        val b = composeRule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        return Rect(b.left.value, b.top.value, b.right.value, b.bottom.value)
    }

    private fun hintBounds(): Rect? {
        val nodes = composeRule.onAllNodes(hasTestTag(LIVE_TILE_HINT_TEST_TAG), useUnmergedTree = true).fetchSemanticsNodes()
        if (nodes.isEmpty()) return null
        val b = composeRule.onNode(hasTestTag(LIVE_TILE_HINT_TEST_TAG), useUnmergedTree = true).getBoundsInRoot()
        return Rect(b.left.value, b.top.value, b.right.value, b.bottom.value)
    }

    /** Hat der Hinweis ueberhaupt Platz, beruehrt er Beschriftung und Wert nicht; ein zusammengedrueckter Text (Hoehe 0) zaehlt als Verstoss. */
    private fun assertHintNeverOverlaps(what: String) {
        val label = boundsOfText(label.uppercase())
        val value = boundsOfText("--")
        val hint = hintBounds() ?: return
        assertTrue("$what: der Hinweis ist zusammengedrueckt: $hint", hint.height >= 12f)
        assertFalse("$what: Hinweis $hint ueberlappt die Beschriftung $label", hint.overlaps(label.deflate(0.5f)))
        assertFalse("$what: Hinweis $hint ueberlappt den Wert $value", hint.overlaps(value.deflate(0.5f)))
    }

    @Test
    fun onTheMinimumHeightOf120dp_theHintNeverOverlapsLabelOrValue() {
        show(widthDp = 200, heightDp = 120)
        assertHintNeverOverlaps("120 dp")
        // Nach der Rechnung der Durchsicht ist hier gar kein Platz: der Hinweis fehlt (gemessen, nicht angenommen).
        assertTrue("in 120 dp ist kein Platz fuer den Hinweis", hintBounds() == null)
    }

    @Test
    fun onAnUsualHeight_theHintIsShownAndOverlapsNothing() {
        show(widthDp = 200, heightDp = 170)
        assertTrue("in 170 dp ist Platz fuer den Hinweis", hintBounds() != null)
        assertHintNeverOverlaps("170 dp")
    }

    @Test
    fun withLargeSystemFontOn170dp_theHintNeverOverlapsLabelOrValue() {
        show(widthDp = 200, heightDp = 170, fontScale = 1.3f)
        assertHintNeverOverlaps("170 dp, Schriftskala 1,3")
    }

    @Test
    fun withLargeSystemFontOnTheMinimumHeight_theHintIsLeftOut() {
        show(widthDp = 200, heightDp = 120, fontScale = 1.3f)
        assertHintNeverOverlaps("120 dp, Schriftskala 1,3")
    }

    @Test
    fun onTheTallestTile_theHintKeepsItsLines() {
        show(widthDp = 200, heightDp = 243)
        assertTrue(hintBounds() != null)
        assertHintNeverOverlaps("243 dp")
    }
}
