package de.adv990de.obd2.ui.dashboard

import android.Manifest
import android.os.SystemClock
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.di.LocationModule
import de.adv990de.obd2.di.TerrainModule
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.location.CurrentLocationProvider
import de.adv990de.obd2.location.LocationSpeedProvider
import de.adv990de.obd2.obd.DerivedPids
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.terrain.GpsFix
import de.adv990de.obd2.terrain.TerrainInput
import de.adv990de.obd2.terrain.TerrainInputs
import de.adv990de.obd2.ui.components.LIVE_TILE_HINT_TEST_TAG
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject

/**
 * Das Dashboard ohne Adapter (Phase Offline) im echten Bildschirm: mit GPS-Schalter und Berechtigung zeigt die Geschwindigkeits-Kachel die GPS-Geschwindigkeit des Telefons
 * ("Geschw. (GPS)") und die Gelaende-Kachel ihre Werte; ohne Schalter sagen die Kacheln, was fehlt; die OBD-Kacheln nennen den Adapter. Der GPS-Empfaenger ist eine Attrappe, der Test
 * spielt Fixe von Hand ein (ein echter Fix laesst sich im Test-Raum nicht erzeugen). Die Standortberechtigung erteilt eine `GrantPermissionRule`; **ein Entzug laesst sich im Test
 * nicht nachstellen** (der Entzug beendet den Testprozess) — die Hinweise "Standortberechtigung fehlt" decken die reinen Tests (`OfflineGpsTest`, `SlotPlaceholderTest`) ab.
 */
@HiltAndroidTest
@UninstallModules(LocationModule::class, TerrainModule::class)
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class OfflineGpsDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION)
    @get:Rule(order = 2) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    /** Der GPS-Empfaenger des Test-Raums: sammelt alle Anmeldungen (Sitzung und Anzeige ohne Adapter melden sich je einmal an) und gibt Fixe an alle weiter. */
    class FakeLocationSpeedProvider : LocationSpeedProvider {
        val listeners = CopyOnWriteArrayList<(Float?) -> Unit>()
        override fun hasPermission() = true
        override fun startUpdates(onSpeed: (Float?) -> Unit): (() -> Unit)? {
            listeners += onSpeed
            return { listeners -= onSpeed }
        }
        fun emit(metersPerSecond: Float) = listeners.forEach { it(metersPerSecond) }
    }

    class FakeTerrainInputs : TerrainInputs {
        val source = MutableSharedFlow<TerrainInput>(extraBufferCapacity = 16)
        @Volatile var started = 0
        override val inputs: Flow<TerrainInput> = source.onStart { started++ }
    }

    @BindValue @JvmField val locationProvider: LocationSpeedProvider = FakeLocationSpeedProvider()
    @BindValue @JvmField val currentLocationProvider: CurrentLocationProvider = mockk(relaxed = true)
    @BindValue @JvmField val terrainInputs: TerrainInputs = FakeTerrainInputs()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository {
        every { isConnectedFlow } returns MutableStateFlow(false)
        every { supportedPidIds } returns MutableStateFlow(null)
        every { lastConnectedDevice } returns MutableStateFlow(null)
    }

    @Inject lateinit var appPreferences: AppPreferences

    private val gps get() = locationProvider as FakeLocationSpeedProvider
    private val terrain get() = terrainInputs as FakeTerrainInputs

    @Before
    fun setup() {
        hiltRule.inject()
        runBlocking {
            appPreferences.setSlotPid(0, PidRegistry.RPM.id)
            appPreferences.setSlotPid(1, PidRegistry.SPEED.id)
            appPreferences.setSlotPid(2, PidRegistry.COOLANT_TEMP.id)
            appPreferences.setSlotPid(3, DerivedPids.TERRAIN_ID)
        }
    }

    private fun launch() {
        composeRule.setContent { DashboardScreen(navController = rememberNavController()) }
        composeRule.waitForIdle()
    }

    private fun hintNodes(text: String) = composeRule.onAllNodes(hasTestTag(LIVE_TILE_HINT_TEST_TAG) and hasText(text), useUnmergedTree = true)

    private fun speedDescription(shown: String) = composeRule.activity.getString(R.string.pid_speed_gps) + ": $shown km/h"

    @Test
    fun withTheGpsSwitchAndNoAdapter_theSpeedTileShowsTheGpsSpeed() {
        runBlocking { appPreferences.setUseGpsSpeed(true) }
        launch()

        composeRule.waitUntil(timeoutMillis = 5_000) { gps.listeners.size >= 1 }
        // 15 m/s sind 54 km/h. Die Quelle setzt ihren Wert nach 2 s ohne Fix zurueck: einspielen, bis die Zahl steht.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            gps.emit(15f)
            composeRule.onAllNodesWithContentDescription(speedDescription("54")).fetchSemanticsNodes().isNotEmpty()
        }
        // Es ist die GPS-Zahl und keine Vorschau: keine Hinweiszeile in der Kachel.
        assertEquals(0, hintNodes(composeRule.activity.getString(R.string.dashboard_slot_waiting_gps)).fetchSemanticsNodes().size)
    }

    @Test
    fun withTheGpsSwitchButNoFixYet_theSpeedTileWaitsForGps_andTheObdTilesAskForAnAdapter() {
        runBlocking { appPreferences.setUseGpsSpeed(true) }
        launch()

        val waiting = composeRule.activity.getString(R.string.dashboard_slot_waiting_gps)
        val needsAdapter = composeRule.activity.getString(R.string.dashboard_tile_needs_adapter)
        composeRule.waitUntil(timeoutMillis = 5_000) { hintNodes(waiting).fetchSemanticsNodes().isNotEmpty() }
        // Drehzahl und Kuehlmittel: beide brauchen den Adapter (die Geschwindigkeit wartet auf das GPS, die Gelaende-Kachel hat ihren eigenen Hinweis).
        assertEquals(2, hintNodes(needsAdapter).fetchSemanticsNodes().size)
    }

    @Test
    fun withoutTheGpsSwitch_everyObdTileAsksForAnAdapter_andNothingListens() {
        runBlocking { appPreferences.setUseGpsSpeed(false) }
        launch()

        val needsAdapter = composeRule.activity.getString(R.string.dashboard_tile_needs_adapter)
        // Drehzahl, Geschwindigkeit (ohne GPS ist sie eine OBD-Kachel) und Kuehlmittel; die Gelaende-Kachel sagt "GPS-Geschwindigkeit in den Einstellungen einschalten".
        composeRule.waitUntil(timeoutMillis = 5_000) { hintNodes(needsAdapter).fetchSemanticsNodes().size == 3 }
        val terrainHint = composeRule.activity.getString(R.string.dashboard_slot_terrain_gps_off)
        assertTrue(composeRule.onAllNodesWithText(terrainHint).fetchSemanticsNodes().isNotEmpty())
        assertEquals("ohne GPS-Schalter hoert niemand dem GPS zu", 0, gps.listeners.size)
    }

    @Test
    fun withTheGpsSwitchAndNoAdapter_theTerrainTileShowsItsValues() {
        runBlocking { appPreferences.setUseGpsSpeed(true) }
        launch()

        composeRule.waitUntil(timeoutMillis = 5_000) { terrain.started > 0 }
        val fix = GpsFix(
            elapsedMs = SystemClock.elapsedRealtime(), speedKmh = 50f, altitudeM = 1234f, verticalAccuracyM = 5f,
            bearingDeg = 45f, bearingAccuracyDeg = 10f,
        )
        terrain.source.tryEmit(TerrainInput(fix, 1013.25f))

        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodes(hasTestTag(TERRAIN_TILE_TEST_TAG)).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag(TERRAIN_ALTITUDE_TEST_TAG, useUnmergedTree = true).assertTextEquals(formatAltitude(1234f, false).first)
        composeRule.onNodeWithTag(TERRAIN_TILE_TEST_TAG).assertIsDisplayed()
    }
}
