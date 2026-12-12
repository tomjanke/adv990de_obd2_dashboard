package de.adv990de.obd2.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** Phase 2: the hairlines of the settings page (between category list and detail, between category rows) are `outline`, not the quieter `outlineVariant`. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SettingsHairlineDeviceTest {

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
        composeRule.setContent {
            SettingsScreen(navController = rememberNavController(), initialCategory = null, layoutOverride = SettingsLayout.Wide)
        }
        composeRule.waitForIdle()
    }

    private val scheme = lightColorScheme()

    private fun same(a: Color, b: Color) = abs(a.red - b.red) < 0.03f && abs(a.green - b.green) < 0.03f && abs(a.blue - b.blue) < 0.03f

    @Test
    fun theVerticalLineBetweenListAndDetailIsOutline() {
        val host = composeRule.onNodeWithTag(SETTINGS_HOST_TEST_TAG)
        val hostBounds = host.fetchSemanticsNode().boundsInRoot
        val list = composeRule.onNodeWithTag(SETTINGS_CATEGORY_LIST_TEST_TAG).fetchSemanticsNode().boundsInRoot
        val image = host.captureToImage().toPixelMap()
        val x = (list.right - hostBounds.left).toInt() + 1
        val y = image.height / 2
        val pixel = image[x, y]
        assertTrue("pixel $pixel at the list edge should be outline ${scheme.outline}, not outlineVariant ${scheme.outlineVariant}", same(pixel, scheme.outline))
    }

    @Test
    fun theLineUnderACategoryRowIsOutline() {
        val host = composeRule.onNodeWithTag(SETTINGS_HOST_TEST_TAG)
        val hostBounds = host.fetchSemanticsNode().boundsInRoot
        val row = composeRule.onNodeWithTag(SettingsCategory.Connection.testTag).fetchSemanticsNode().boundsInRoot
        val image = host.captureToImage().toPixelMap()
        val pixel = image[(row.center.x - hostBounds.left).toInt(), (row.bottom - hostBounds.top).toInt() + 1]
        assertTrue("pixel $pixel under the row should be outline ${scheme.outline}", same(pixel, scheme.outline))
    }
}
