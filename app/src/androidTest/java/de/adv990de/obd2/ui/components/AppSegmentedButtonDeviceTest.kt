package de.adv990de.obd2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Phase 2 des Redesigns, am echten Gerät: die Segmente sind eckig, tragen kein Häkchen (nur die Füllung zeigt die
 * Auswahl), bleiben >= 56 dp hoch und (Umbruch spanischer Beschriftungen: `VehicleScreenTest` und `TripsAndFaultsScreenTest` messen ihn mit der echten Typografie). Geprüft über [SectionSwitch], den
 * gemeinsamen Umschalter der Reiter, der [AppSegmentedButton] nutzt.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppSegmentedButtonDeviceTest {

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

    private val english = listOf("Current", "History", "Logbook", "Info")

    private fun tag(label: String) = "seg_$label"

    @Composable
    private fun Switch(labels: List<String>, selected: String) {
        SectionSwitch(
            options = labels,
            selected = selected,
            label = { it },
            testTag = ::tag,
            onSelect = {},
        )
    }

    private fun show(labels: List<String>, selected: String, widthDp: Int = 448, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                MaterialTheme(colorScheme = blueColorScheme) {
                    Box(Modifier.width(widthDp.dp).background(blueColorScheme.surface).testTag("host")) {
                        Switch(labels, selected)
                    }
                }
            }
        }
    }

    private fun close(a: Float, b: Float, tolerance: Float) = abs(a - b) <= tolerance

    @Test
    fun theSelectedSegmentShowsNoCheckMark_itsLabelStaysCentred() {
        show(english, selected = "History")
        composeRule.onNodeWithTag(tag("History")).assertIsSelected()
        val segment = composeRule.onNodeWithTag(tag("History")).getUnclippedBoundsInRoot()
        val label = composeRule.onNodeWithText("History", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val segmentCentre = (segment.left.value + segment.right.value) / 2f
        val labelCentre = (label.left.value + label.right.value) / 2f
        assertTrue(
            "label centre $labelCentre dp vs segment centre $segmentCentre dp: a check mark would push the label to the right",
            close(segmentCentre, labelCentre, 3f),
        )
    }

    @Test
    fun theOuterCornersOfTheRowAreSquare() {
        show(english, selected = "History")
        val host = composeRule.onNodeWithTag("host")
        val image = host.captureToImage().toPixelMap()
        val hostBounds = host.fetchSemanticsNode().boundsInRoot
        val first = composeRule.onNodeWithTag(tag("Current")).fetchSemanticsNode().boundsInRoot
        val last = composeRule.onNodeWithTag(tag("Info")).fetchSemanticsNode().boundsInRoot
        val outline = blueColorScheme.outline
        val corners = listOf(
            "top left" to (first.left - hostBounds.left to first.top - hostBounds.top),
            "bottom left" to (first.left - hostBounds.left to first.bottom - hostBounds.top - 1f),
            "top right" to (last.right - hostBounds.left - 1f to last.top - hostBounds.top),
            "bottom right" to (last.right - hostBounds.left - 1f to last.bottom - hostBounds.top - 1f),
        )
        corners.forEach { (where, point) ->
            val pixel = image[point.first.toInt(), point.second.toInt()]
            assertTrue("$where corner pixel $pixel should be the outline $outline; a rounded end shows the surface", sameColour(pixel, outline))
        }
    }

    private fun sameColour(a: Color, b: Color) =
        abs(a.red - b.red) < 0.04f && abs(a.green - b.green) < 0.04f && abs(a.blue - b.blue) < 0.04f

    @Test
    fun everySegmentIsAtLeast56dpHigh_andOnlyTheSelectedOneIsSelected() {
        show(english, selected = "Logbook")
        for (label in english) composeRule.onNodeWithTag(tag(label)).assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithTag(tag("Logbook")).assertIsSelected()
        composeRule.onNodeWithTag(tag("Current")).assertIsNotSelected()
    }
}
