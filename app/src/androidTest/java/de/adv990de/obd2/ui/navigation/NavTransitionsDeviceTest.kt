package de.adv990de.obd2.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die Uebergaenge des NavHost ([appEnterTransition] und Geschwister) in einem Test-Host mit denselben Lambdas wie [AppNavHost]. Die Uhr steht still und wird von Hand
 * weitergedreht, damit die Dauer (150 ms Ueberblendung zwischen Reitern, 220 ms Schieben einer Unterseite) gemessen wird und nicht die Zeit des Testlaufs.
 */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class NavTransitionsDeviceTest {

    @get:Rule val rule = createComposeRule()

    private lateinit var nav: NavHostController

    private fun showHost() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val controller = rememberNavController()
            nav = controller
            NavHost(
                navController = controller,
                startDestination = Screen.Vehicle.route,
                enterTransition = appEnterTransition,
                exitTransition = appExitTransition,
                popEnterTransition = appPopEnterTransition,
                popExitTransition = appPopExitTransition,
            ) {
                composable(Screen.Vehicle.route) { Page("vehicle") }
                composable(Screen.FreezeFrame.route) { Page("freeze") }
                composable(Screen.Settings.route) { Page("settings") }
            }
        }
        rule.mainClock.advanceTimeBy(1000)
        rule.onNodeWithTag("vehicle").assertIsDisplayed()
    }

    @Composable
    private fun Page(tag: String) {
        Box(Modifier.fillMaxSize().testTag(tag)) { Text(tag) }
    }

    @Test
    fun tabSwitchIsFinishedAfter150ms() {
        showHost()
        rule.runOnUiThread { nav.navigate(Screen.Settings.route) }
        rule.mainClock.advanceTimeByFrame()  // the transition starts with the first frame after the navigation
        rule.mainClock.advanceTimeBy(140)  // 140 ms into it: both still present
        rule.onNodeWithTag("settings").assertExists()
        rule.onNodeWithTag("vehicle").assertExists()
        rule.mainClock.advanceTimeBy(20)  // 160 ms into it: only the target
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("settings").assertIsDisplayed()
        rule.onNodeWithTag("vehicle").assertDoesNotExist()
    }

    @Test
    fun subPageSlidesInFromTheEnd_andIsHereAfter220ms() {
        showHost()
        rule.runOnUiThread { nav.navigate(Screen.FreezeFrame.route) }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(100)
        val left100 = rule.onNodeWithTag("freeze").getUnclippedBoundsInRoot().left
        assertTrue("sub-page still right of the screen edge at 100 ms (left=$left100)", left100 > 0.dp)
        rule.mainClock.advanceTimeBy(130)
        rule.mainClock.advanceTimeByFrame()
        assertEquals(0.dp, rule.onNodeWithTag("freeze").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun backSlidesOutToTheEnd() {
        showHost()
        rule.runOnUiThread { nav.navigate(Screen.FreezeFrame.route) }
        rule.mainClock.advanceTimeBy(400)
        rule.runOnUiThread { nav.popBackStack() }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(100)
        val left100 = rule.onNodeWithTag("freeze").getUnclippedBoundsInRoot().left
        assertTrue("page moving out towards the end at 100 ms (left=$left100)", left100 > 0.dp)
        rule.mainClock.advanceTimeBy(150)
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("freeze").assertDoesNotExist()
        rule.onNodeWithTag("vehicle").assertIsDisplayed()
    }

    @Test
    fun aSecondTapDuringTheTransitionStillOpensOnlyOnePage() {
        showHost()
        rule.runOnUiThread {
            nav.openSubPage(Screen.FreezeFrame.route)
            nav.openSubPage(Screen.FreezeFrame.route)
        }
        rule.mainClock.advanceTimeBy(60)
        rule.runOnUiThread { nav.openSubPage(Screen.FreezeFrame.route) }
        rule.mainClock.advanceTimeBy(400)
        val entries = nav.currentBackStack.value.filter { it.destination.route == Screen.FreezeFrame.route }
        assertEquals(1, entries.size)
        assertEquals(Screen.FreezeFrame.route, nav.currentDestination?.route)
    }

    @Test
    fun theArrowTwiceStillClosesOnlyOnePage() {
        showHost()
        rule.runOnUiThread { nav.openSubPage(Screen.FreezeFrame.route) }
        rule.mainClock.advanceTimeBy(400)
        val page = nav.currentBackStackEntry
        rule.runOnUiThread {
            nav.closePage(page)
            nav.closePage(page)
        }
        rule.mainClock.advanceTimeBy(60)
        rule.runOnUiThread { nav.closePage(page) }
        rule.mainClock.advanceTimeBy(400)
        assertEquals(Screen.Vehicle.route, nav.currentDestination?.route)
        assertEquals(1, nav.currentBackStack.value.count { it.destination.route == Screen.Vehicle.route })
    }
}
