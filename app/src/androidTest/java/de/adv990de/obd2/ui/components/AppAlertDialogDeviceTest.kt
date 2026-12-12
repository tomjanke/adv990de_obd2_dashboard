package de.adv990de.obd2.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.CockpitShapes
import de.adv990de.obd2.ui.theme.blueColorScheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** Phase 2 am Gerät: [AppAlertDialog] ist eckig mit 1-dp-Rand in `outline`, seine Knöpfe sind >= 56 dp, und ein sehr langer Text verdrängt die Knöpfe nicht. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppAlertDialogDeviceTest {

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

    private fun show(longText: Boolean = false, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                MaterialTheme(colorScheme = blueColorScheme, shapes = CockpitShapes) {
                    AppAlertDialog(
                        onDismissRequest = {},
                        title = { Text("Titel") },
                        text = { Text(if (longText) (1..120).joinToString("\n") { "Zeile $it des sehr langen Textes" } else "Kurzer Text") },
                        confirmButton = { TextButton(onClick = {}, modifier = Modifier.testTag("confirm")) { Text("OK") } },
                        dismissButton = { TextButton(onClick = {}, modifier = Modifier.testTag("dismiss")) { Text("Abbrechen") } },
                    )
                }
            }
        }
    }

    @Test
    fun theDialogIsSquareWithA1dpOutlineBorder() {
        show()
        val node = composeRule.onNode(isDialog())
        val image = node.captureToImage().toPixelMap()
        val outline = blueColorScheme.outline
        val last = image.height - 1
        listOf("top left" to image[0, 0], "top right" to image[image.width - 1, 0], "bottom left" to image[0, last], "bottom right" to image[image.width - 1, last])
            .forEach { (where, pixel) -> assertTrue("$where pixel $pixel should be the outline $outline", same(pixel, outline)) }
        val inside = image[image.width / 2, 12]
        assertTrue("12 px inside the border the surface starts: $inside", !same(inside, outline))
    }

    @Test
    fun bothButtonsAreAtLeast56dp() {
        show()
        val density = Density(composeRule.activity)
        composeRule.onNodeWithTag("confirm").assertTouchTargetAtLeast56(density)
        composeRule.onNodeWithTag("dismiss").assertTouchTargetAtLeast56(density)
    }

    @Test
    fun aVeryLongTextScrollsAndNeverPushesTheButtonsOutOfTheWindow_atFontScale1_3() {
        show(longText = true, fontScale = 1.3f)
        composeRule.onNode(hasScrollAction()).assertExists()
        val screenHeight = composeRule.activity.resources.displayMetrics.heightPixels
        for (tag in listOf("confirm", "dismiss")) {
            val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
            assertTrue("$tag bottom ${bounds.bottom} must lie inside the window ($screenHeight px)", bounds.bottom <= screenHeight && bounds.top >= 0)
        }
        composeRule.onNodeWithTag("confirm").assertTouchTargetAtLeast56(Density(composeRule.activity))
    }
}
