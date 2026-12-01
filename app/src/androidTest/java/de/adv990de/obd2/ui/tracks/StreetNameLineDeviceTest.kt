package de.adv990de.obd2.ui.tracks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.text.TextLayoutResult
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
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Die Strassenzeile (Schild und Name) auf dem Geraet: was steht da, bleibt sie einzeilig, behaelt sie ihre Hoehe. Alle Namen sind erfunden. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class StreetNameLineDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private class Config(val street: StreetName?, val widthDp: Int, val fontScale: Float)

    private var config by mutableStateOf<Config?>(null)
    private var contentSet = false

    /** Das erste Aufrufen setzt den Inhalt (nur einmal je Test erlaubt), jedes weitere aendert nur den Zustand. */
    private fun show(street: StreetName?, widthDp: Int = 320, fontScale: Float = 1f) {
        config = Config(street, widthDp, fontScale)
        if (!contentSet) {
            contentSet = true
            composeRule.setContent {
                val c = config!!
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, c.fontScale)) {
                    AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                        Box(Modifier.requiredWidth(c.widthDp.dp)) { StreetNameLine(c.street) }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun tag(tag: String) = composeRule.onNodeWithTag(tag, useUnmergedTree = true)
    private fun count(tag: String) = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    @Test
    fun theNumberStandsInASignAndTheNameNextToIt() {
        show(StreetName("Hanauer Landstraße", "B 8"))
        tag(STREET_REF_TEST_TAG).assertExists()
        tag(STREET_NAME_TEST_TAG).assertTextEquals("Hanauer Landstraße")
        val ref = tag(STREET_REF_TEST_TAG).getBoundsInRoot()
        val name = tag(STREET_NAME_TEST_TAG).getBoundsInRoot()
        assertTrue("the name is right of the sign", name.left >= ref.right)
    }

    @Test
    fun withoutANumberThereIsNoSign() {
        show(StreetName("Lindenallee", null))
        assertEquals(0, count(STREET_REF_TEST_TAG))
        tag(STREET_NAME_TEST_TAG).assertTextEquals("Lindenallee")
    }

    @Test
    fun aRoadWithOnlyANumberShowsTheSignAndNoName() {
        show(StreetName(null, "L 3001"))
        tag(STREET_REF_TEST_TAG).assertExists()
        assertEquals(0, count(STREET_NAME_TEST_TAG))
    }

    @Test
    fun withoutAStreetThereIsADashAndTheLineKeepsItsHeight() {
        show(null)
        tag(STREET_NAME_TEST_TAG).assertTextEquals("–")
        composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).assertHeightIsAtLeast(STREET_LINE_MIN_HEIGHT)
    }

    @Test
    fun theLineIsAsHighWithAndWithoutAName() {
        show(StreetName("Hanauer Landstraße", "B 8"))
        val withName = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).getBoundsInRoot().let { it.bottom - it.top }
        show(null)
        val without = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).getBoundsInRoot().let { it.bottom - it.top }
        assertEquals(withName.value, without.value, 0.5f)
    }

    @Test
    fun aLongNameStaysOnOneLineInANarrowWindowWithLargeText() {
        show(StreetName("Bürgermeister-Ludwig-Hartmann-Allee", "L 3001"), widthDp = 200, fontScale = 1.3f)
        val results = ArrayList<TextLayoutResult>()
        composeRule.runOnIdle {
            val node = composeRule.onNodeWithTag(STREET_NAME_TEST_TAG, useUnmergedTree = true).fetchSemanticsNode()
            node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        }
        val layout = results.single()
        assertEquals("one line", 1, layout.lineCount)
        val line = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).getBoundsInRoot()
        val name = tag(STREET_NAME_TEST_TAG).getBoundsInRoot()
        assertTrue("the name does not leave the line", name.right <= line.right + 0.5.dp)
    }

    @Test
    fun theDescriptionNamesTheStreetOrSaysItIsUnknown() {
        show(StreetName("Hanauer Landstraße", "B 8"))
        composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).assertContentDescriptionEquals(string(R.string.street_line_desc, "B 8 · Hanauer Landstraße"))
        show(null)
        composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).assertContentDescriptionEquals(string(R.string.street_line_unknown))
    }
}
