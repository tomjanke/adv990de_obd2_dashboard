package de.adv990de.obd2.ui.pairing

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.navigation.Screen
import de.adv990de.obd2.ui.permission.BluetoothPermissionState
import de.adv990de.obd2.ui.settings.PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG
import de.adv990de.obd2.ui.settings.SETTINGS_LIST_TEST_TAG
import de.adv990de.obd2.ui.settings.SettingsCategory
import de.adv990de.obd2.ui.settings.SettingsLayout
import de.adv990de.obd2.ui.settings.SettingsScreen
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die zwei Einstiege in die Koppelhilfe in Einstellungen → Verbindung (die Zeile „keine gekoppelten Geraete“ und die eigene Link-Zeile) und der Rueckweg, in einem echten `NavHost`.
 * Der Scanner ist in den Geraete-Tests ein relaxed Mock mit leerer Liste, die Berechtigung wird als Zustand eingespielt (`bluetoothState`).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PairingHelpEntryDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    private lateinit var navController: NavHostController

    @Before fun setup() { hiltRule.inject() }

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun launch() {
        composeRule.setContent {
            navController = rememberNavController()
            NavHost(navController, startDestination = Screen.Settings.route) {
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        navController = navController,
                        initialCategory = SettingsCategory.Connection,
                        layoutOverride = SettingsLayout.Wide,
                        bluetoothState = BluetoothPermissionState { true },
                    )
                }
                composable(Screen.PairingHelp.route) { PairingHelpScreen(navController) }
            }
        }
        composeRule.waitForIdle()
    }

    private fun currentRoute() = composeRule.runOnIdle { navController.currentBackStackEntry?.destination?.route }

    @Test
    fun theEmptyDeviceList_leadsToThePairingHelp() {
        launch()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasTestTag(PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG))

        composeRule.onNodeWithTag(PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(PAIRING_HELP_TEST_TAG).assertIsDisplayed()
        assertEquals(Screen.PairingHelp.route, currentRoute())
    }

    @Test
    fun theLinkRowOfTheConnectionCategory_leadsToThePairingHelp() {
        launch()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasText(string(R.string.pairing_row_summary)))

        composeRule.onNode(hasText(string(R.string.pairing_row_summary))).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(PAIRING_HELP_TEST_TAG).assertIsDisplayed()
        assertEquals(Screen.PairingHelp.route, currentRoute())
    }

    @Test
    fun theBackArrow_returnsToTheSettings() {
        launch()
        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasTestTag(PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG))
        composeRule.onNodeWithTag(PAIRING_HELP_NO_DEVICES_LINK_TEST_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(string(R.string.nav_back_desc)).performClick()
        composeRule.waitForIdle()

        assertEquals(Screen.Settings.route, currentRoute())
    }
}
