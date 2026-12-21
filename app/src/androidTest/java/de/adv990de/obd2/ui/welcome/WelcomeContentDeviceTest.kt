package de.adv990de.obd2.ui.welcome

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.settings.DemoBlock
import de.adv990de.obd2.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Der zustandslose Willkommensbildschirm ([WelcomeContent]): Einleitung, drei Wege, "Ueberspringen", Sperren und Touch-Ziele. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class WelcomeContentDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    // Pflichtbaustein jeder @HiltAndroidTest-Klasse hier (der Hilt-Graph wird je Klasse validiert).
    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val chosen = mutableListOf<WelcomeChoice>()
    private var density = Density(1f)
    private var backs = 0

    private fun show(demoBlock: DemoBlock? = null, busy: Boolean = false, withBack: Boolean = false) {
        composeRule.setContent {
            density = LocalDensity.current
            AppTheme(colorScheme = lightColorScheme()) {
                WelcomeContent(demoBlock = demoBlock, busy = busy, onChoose = { chosen += it }, onBack = if (withBack) ({ backs++ }) else null)
            }
        }
        composeRule.waitForIdle()
    }

    private fun text(res: Int) = composeRule.activity.getString(res)

    @Test
    fun theIntroductionSaysWhatTheAppIsAndThatItIsOnlyTriedOnOneBike() {
        show()
        // Der markierte Knoten ist eine Spalte mit zwei Text-Kindern (kein zusammengefuehrter Text): jede Zeile wird einzeln gesucht, im Baum unterhalb der Marke.
        val line1 = text(R.string.welcome_intro_1)
        val line2 = text(R.string.welcome_intro_2)
        assertTrue("the first line names the bike it was written for", line1.contains("KTM 990 Adventure"))
        assertTrue("the second line says it was only tried on that bike", line2.isNotBlank() && line2 != line1)
        composeRule.onNodeWithTag(WELCOME_INTRO_TEST_TAG).assertIsDisplayed()
        for (line in listOf(line1, line2)) {
            composeRule.onNode(hasText(line) and hasAnyAncestor(hasTestTag(WELCOME_INTRO_TEST_TAG)), useUnmergedTree = true).assertIsDisplayed()
        }
    }

    @Test
    fun threeWaysAndSkip_eachAtLeast56dp_eachReportsItsChoice() {
        show()
        for (choice in listOf(WelcomeChoice.Adapter, WelcomeChoice.Demo, WelcomeChoice.LogbookOnly)) {
            composeRule.onNodeWithTag(welcomeChoiceTestTag(choice)).performScrollTo().assertIsDisplayed().assertTouchTargetAtLeast56(density).performClick()
        }
        composeRule.onNodeWithTag(WELCOME_SKIP_TEST_TAG).performScrollTo().assertIsDisplayed().assertTouchTargetAtLeast56(density).performClick()
        assertEquals(listOf(WelcomeChoice.Adapter, WelcomeChoice.Demo, WelcomeChoice.LogbookOnly, WelcomeChoice.Skip), chosen)
    }

    @Test
    fun aBlockedDemoIsDisabledAndSaysWhy_theOtherWaysStay() {
        show(demoBlock = DemoBlock.Connected)
        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.Demo)).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag(WELCOME_DEMO_BLOCKED_TEST_TAG, useUnmergedTree = true).assertTextContains(text(DemoBlock.Connected.messageRes))
        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.Adapter)).assertIsEnabled()
        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.LogbookOnly)).assertIsEnabled()
        composeRule.onNodeWithTag(WELCOME_SKIP_TEST_TAG).assertIsEnabled()
        composeRule.onNodeWithTag(welcomeChoiceTestTag(WelcomeChoice.Demo)).performClick()
        assertEquals("a blocked way does nothing", emptyList<WelcomeChoice>(), chosen)
    }

    @Test
    fun whileTheDemoStartsNothingElseCanBeTapped() {
        show(busy = true)
        for (choice in WelcomeChoice.entries.filter { it != WelcomeChoice.Skip }) {
            composeRule.onNodeWithTag(welcomeChoiceTestTag(choice)).performScrollTo().assertIsNotEnabled()
        }
        composeRule.onNodeWithTag(WELCOME_SKIP_TEST_TAG).assertIsNotEnabled()
    }

    @Test
    fun withoutAnOnBackThereIsNoBackArrow() {
        show()
        composeRule.onAllNodesWithContentDescription(text(R.string.nav_back_desc)).assertCountEquals(0)
    }

    @Test
    fun theBackArrowOfThePageVariantCallsOnBack() {
        show(withBack = true)
        composeRule.onNodeWithContentDescription(text(R.string.nav_back_desc)).performClick()
        assertEquals(1, backs)
        assertEquals("the arrow is no way: it sets nothing", emptyList<WelcomeChoice>(), chosen)
    }
}
