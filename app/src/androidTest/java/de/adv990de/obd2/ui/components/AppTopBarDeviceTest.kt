package de.adv990de.obd2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.CockpitShapes
import de.adv990de.obd2.ui.theme.ProvideMinTouchTarget
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** Phase 2: the header of every page ends in a 1 dp hairline in `outline`, costs no extra height, and keeps its action >= 56 dp. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppTopBarDeviceTest {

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

    private fun show() {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, shapes = CockpitShapes) {
                ProvideMinTouchTarget {
                    Box(Modifier.background(blueColorScheme.background)) {
                        AppTopBar(
                            title = { Text("Titel") },
                            actions = { IconButton(onClick = {}, modifier = Modifier.testTag("action")) { Icon(Icons.Default.Add, contentDescription = "add") } },
                            modifier = Modifier.testTag("bar"),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun theBottomRowOfTheBarIsTheOutlineHairline_andTheRowAboveIsNot() {
        show()
        val image = composeRule.onNodeWithTag("bar").captureToImage().toPixelMap()
        val x = image.width / 2
        val last = image.height - 1
        assertTrue("last row is ${image[x, last]}, expected outline ${blueColorScheme.outline}", same(image[x, last], blueColorScheme.outline))
        assertTrue("the row two pixels above is bar surface, not the line", !same(image[x, last - 3], blueColorScheme.outline))
    }

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    @Test
    fun theBarIsExactlyAsHighAsMaterial_theHairlineCostsNoHeight() {
        composeRule.setContent {
            MaterialTheme(colorScheme = blueColorScheme, shapes = CockpitShapes) {
                androidx.compose.foundation.layout.Column {
                    AppTopBar(title = { Text("A") }, modifier = Modifier.testTag("ours"))
                    androidx.compose.material3.TopAppBar(title = { Text("A") }, modifier = Modifier.testTag("material"))
                }
            }
        }
        val ours = composeRule.onNodeWithTag("ours").fetchSemanticsNode().size.height
        val material = composeRule.onNodeWithTag("material").fetchSemanticsNode().size.height
        assertTrue("AppTopBar is $ours px high, Material's TopAppBar $material px", ours == material)
    }

    @Test
    fun theActionKeepsA56dpTouchTarget() {
        show()
        composeRule.onNodeWithTag("action").assertTouchTargetAtLeast56(androidx.compose.ui.unit.Density(composeRule.activity))
    }
}
