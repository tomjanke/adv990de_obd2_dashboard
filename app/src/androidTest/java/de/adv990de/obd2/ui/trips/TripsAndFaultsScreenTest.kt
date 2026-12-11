package de.adv990de.obd2.ui.trips

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Der Reiter "Fahrten" ([TripsAndFaultsScreen]): vorlaeufig nur die Fahrtenliste (die Fehlercodes, das Logbuch und die Fahrzeug-Info stehen im Reiter "Fahrzeug",
 * s. `VehicleScreenTest`). Der Inhalt der Liste selbst ist Sache von `HistoryScreenTest`; hier die Verdrahtung.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TripsAndFaultsScreenTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    private val connected = MutableStateFlow(true)

    @BindValue
    @JvmField
    val obdRepository: ObdRepository = idleObdRepository {
        every { isConnectedFlow } returns connected
        coEvery { readDtcs() } returns emptyList()
    }

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun string(id: Int) = composeRule.activity.getString(id)

    @Test
    fun itShowsTheTripsList() {
        composeRule.setContent { TripsAndFaultsScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(string(R.string.history_title)).assertIsDisplayed()
    }

    @Test
    fun theTripsListDoesNotReadTheVehicle() {
        composeRule.setContent { TripsAndFaultsScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()

        coVerify(exactly = 0) { obdRepository.readDtcs() }
    }
}
