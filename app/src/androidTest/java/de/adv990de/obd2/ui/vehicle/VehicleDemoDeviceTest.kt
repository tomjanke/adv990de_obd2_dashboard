package de.adv990de.obd2.ui.vehicle

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.ui.freezeframe.FreezeFrameScreen
import de.adv990de.obd2.ui.vehicleinfo.CONNECTION_REPORT_CREATE_TEST_TAG
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * In der Demo (simulierter Adapter) lesen die Fahrzeug-Seiten nichts und sagen "In der Demo nicht verfuegbar": Fahrzeug → Aktuell, Info (FIN und
 * Verbindungsbericht) und Freeze-Frame. Die lokalen Teile (Historie) bleiben unveraendert. Der Gegentest mit einem echten Adapter zeigt die bisherige Oberflaeche.
 * Verbunden ist in allen Faellen: die Demo ist eine Verbindung, und die Seite prueft sie vor "Nicht verbunden".
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class VehicleDemoDeviceTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    private val demo = MutableStateFlow(true)

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository {
        every { isConnectedFlow } returns MutableStateFlow(true)
        every { isDemo } answers { demo.value }
        every { isDemoFlow } returns demo
        coEvery { readDtcs() } returns emptyList()
        coEvery { readVin() } returns "1HGBH41JXMN109186"
        coEvery { readFreezeFrame() } returns emptyMap()
    }

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun launchVehicle(section: VehicleSection) {
        composeRule.setContent {
            val navController = rememberNavController()
            VehicleScreen(navController = navController, initialSection = section)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun current_inTheDemo_saysItIsNotAvailable_notAllClear() {
        launchVehicle(VehicleSection.Current)

        composeRule.onNodeWithText(string(R.string.demo_unavailable)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.dtc_empty)).assertCountEquals(0)
        composeRule.onAllNodesWithText(string(R.string.not_connected)).assertCountEquals(0)
        coVerify(exactly = 0) { obdRepository.readDtcs() }
    }

    @Test
    fun history_inTheDemo_isLocalDataAndStaysUnchanged() {
        launchVehicle(VehicleSection.History)

        composeRule.onNodeWithText(string(R.string.dtc_history_empty)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.demo_unavailable)).assertCountEquals(0)
        coVerify(exactly = 0) { obdRepository.readDtcs() }
    }

    @Test
    fun info_inTheDemo_readsNoVin_andTheReportButtonIsOff() {
        launchVehicle(VehicleSection.Info)

        // Die FIN-Zeile nennt die Demo; der Bericht-Knopf ist aus und nennt sie ebenfalls (zwei Stellen).
        composeRule.onAllNodesWithText(string(R.string.demo_unavailable)).assertCountEquals(2)
        composeRule.onAllNodesWithText("1HGBH41JXMN109186").assertCountEquals(0)
        composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG).assertIsNotEnabled()
        coVerify(exactly = 0) { obdRepository.readVin() }
        coVerify(exactly = 0) { obdRepository.connectionFacts() }
    }

    @Test
    fun freezeFrame_inTheDemo_readsNothing() {
        composeRule.setContent {
            val navController = rememberNavController()
            FreezeFrameScreen(navController = navController)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.demo_unavailable)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.freeze_frame_empty)).assertCountEquals(0)
        coVerify(exactly = 0) { obdRepository.readFreezeFrame() }
    }

    @Test
    fun counterTest_withARealAdapter_theCurrentPageReadsAsBefore() {
        demo.value = false
        launchVehicle(VehicleSection.Current)

        composeRule.onNodeWithText(string(R.string.dtc_empty)).assertIsDisplayed()
        composeRule.onAllNodesWithText(string(R.string.demo_unavailable)).assertCountEquals(0)
        coVerify(atLeast = 1) { obdRepository.readDtcs() }
    }

    @Test
    fun counterTest_withARealAdapter_theInfoPageReadsTheVin_andTheReportButtonIsOn() {
        demo.value = false
        launchVehicle(VehicleSection.Info)

        composeRule.onNodeWithText("1HGBH41JXMN109186").assertIsDisplayed()
        composeRule.onNodeWithTag(CONNECTION_REPORT_CREATE_TEST_TAG).assertIsEnabled()
        composeRule.onAllNodesWithText(string(R.string.demo_unavailable)).assertCountEquals(0)
    }

    @Test
    fun counterTest_withARealAdapter_freezeFrameReads() {
        demo.value = false
        composeRule.setContent {
            val navController = rememberNavController()
            FreezeFrameScreen(navController = navController)
        }
        composeRule.waitForIdle()

        coVerify(atLeast = 1) { obdRepository.readFreezeFrame() }
        composeRule.onAllNodesWithText(string(R.string.demo_unavailable)).assertCountEquals(0)
    }
}
