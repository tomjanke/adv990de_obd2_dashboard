package de.adv990de.obd2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.logbook.StatsRange
import de.adv990de.obd2.ui.logbook.StatsRangeChips
import de.adv990de.obd2.ui.logbook.statsRangeTestTag
import de.adv990de.obd2.ui.theme.CockpitShapes
import de.adv990de.obd2.ui.theme.amberColorScheme
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Phase 2, am Gerät als Bildpunkte gelesen: Auswahl-Chips sind eckig; der gewählte unterscheidet sich durch die
 * Füllung (`secondaryContainer`), der ungewählte trägt einen Rand in `outline`; der Knopf "Eintrag" ist eckig und
 * hat seine Füllung behalten. Das Theme ist [CockpitShapes] wie in `AppTheme`.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ChipShapeDeviceTest {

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

    private fun same(a: Color, b: Color) = abs(a.red - b.red) < 0.04f && abs(a.green - b.green) < 0.04f && abs(a.blue - b.blue) < 0.04f

    /** Farben der vier Ecken des Chips [range]: Bildpunkte, 1 px nach innen. */
    private fun corners(range: StatsRange): List<Color> {
        val node = composeRule.onNodeWithTag(statsRangeTestTag(range))
        val bounds = node.fetchSemanticsNode().boundsInRoot
        val image = composeRule.onNodeWithTag("root").captureToImage().toPixelMap()
        val l = bounds.left.toInt()
        val t = bounds.top.toInt()
        val r = bounds.right.toInt() - 1
        val b = bounds.bottom.toInt() - 1
        return listOf(image[l, t], image[r, t], image[l, b], image[r, b])
    }

    @Test
    fun anUnselectedChipIsSquareAndFramedInOutline() {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, shapes = CockpitShapes) {
                Box(Modifier.testTag("root").background(blueColorScheme.surface)) { StatsRangeChips(selected = StatsRange.YEAR_1, onTap = {}) }
            }
        }
        corners(StatsRange.MONTHS_6).forEach {
            assertTrue("corner $it should be the outline ${blueColorScheme.outline}", same(it, blueColorScheme.outline))
        }
    }

    @Test
    fun theSelectedChipIsSquareAndFilledWithSecondaryContainer() {
        composeRule.setContent {
            MaterialTheme(colorScheme = amberColorScheme, shapes = CockpitShapes) {
                Box(Modifier.testTag("root").background(amberColorScheme.surface)) { StatsRangeChips(selected = StatsRange.YEAR_1, onTap = {}) }
            }
        }
        corners(StatsRange.YEAR_1).forEach {
            assertTrue("corner $it should be the secondary container ${amberColorScheme.secondaryContainer}", same(it, amberColorScheme.secondaryContainer))
        }
    }

    @Test
    fun theAddEntryButtonIsSquareAndKeepsItsFill() {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, shapes = CockpitShapes) {
                Box(Modifier.testTag("root").background(blueColorScheme.surface).padding(8.dp)) {
                    ExtendedFloatingActionButton(onClick = {}, modifier = Modifier.testTag("fab")) { Text("Eintrag") }
                }
            }
        }
        val bounds = composeRule.onNodeWithTag("fab").fetchSemanticsNode().boundsInRoot
        val image = composeRule.onNodeWithTag("root").captureToImage().toPixelMap()
        val fill = blueColorScheme.primaryContainer
        listOf(
            image[bounds.left.toInt(), bounds.top.toInt()],
            image[bounds.right.toInt() - 1, bounds.bottom.toInt() - 1],
        ).forEach { assertTrue("corner $it should be the FAB fill $fill", same(it, fill)) }
    }
}
