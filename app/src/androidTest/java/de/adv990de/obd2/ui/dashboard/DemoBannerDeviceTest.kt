package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.MIN_TOUCH_TARGET
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Das Band der Demo ([DemoBanner]) auf dem Geraet: Text, Aktion "Demo beenden" (Touch-Ziel mindestens 56 dp, ruft genau einmal zurueck) und die Hoehe des Bandes. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DemoBannerDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    // Pflichtbaustein jeder @HiltAndroidTest-Klasse hier (der Hilt-Graph wird je Klasse validiert).
    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private var ended = 0
    private var density = 1f

    private fun show() {
        composeRule.setContent {
            density = LocalDensity.current.density
            AppTheme(colorScheme = lightColorScheme()) {
                Box(Modifier.fillMaxWidth().testTag("demo_wrapper")) { DemoBanner(onEnd = { ended++ }) }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun theBannerNamesTheDemoAndOffersToEndIt() {
        show()

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.demo_banner)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.demo_banner_end)).assertIsDisplayed()
    }

    @Test
    fun theEndActionHasATouchTargetOfAtLeast56dpAndCallsBackOnce() {
        show()
        val action = composeRule.onNodeWithTag(DEMO_BANNER_END_TEST_TAG)

        action.assertHasClickAction().assertTouchTargetAtLeast56(androidx.compose.ui.unit.Density(density))
        action.performClick()
        composeRule.waitForIdle()

        assertEquals(1, ended)
    }

    @Test
    fun theBannerIsAtLeast56dpHigh() {
        show()

        val height = composeRule.onNodeWithTag("demo_wrapper").getUnclippedBoundsInRoot().height
        assertTrue("Band ${height.value} dp hoch, erwartet mindestens $MIN_TOUCH_TARGET", height.value >= MIN_TOUCH_TARGET.value - 0.5f)
    }
}
