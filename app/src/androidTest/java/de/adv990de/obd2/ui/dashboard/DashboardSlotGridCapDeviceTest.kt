package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.obd.model.SensorValue
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die Kappen der Kachelhoehe (Phase 5: 243 dp quer, 240 dp hoch) — **unabhaengig vom Fenster**: das Raster steht in einem Kasten, der hoeher ist als zwei Kachelreihen, die Kachel hat also genau die
 * Kappe. (Der Test des ganzen Dashboards haengt vom Platz im Test-Host ab und prueft nur die Obergrenze.)
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class DashboardSlotGridCapDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val pids = listOf(PidRegistry.COOLANT_TEMP, PidRegistry.SPEED, PidRegistry.RPM, PidRegistry.CONTROL_MODULE_VOLTAGE)

    private fun showGrid(landscape: Boolean) {
        val values = listOf(87f, 64f, 2840f, 13.6f)
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                Box(Modifier.requiredSize(width = if (landscape) 997.dp else 448.dp, height = 1200.dp)) {
                    DashboardSlotGrid(
                        slotPids = pids.map { it.id },
                        slots = pids.mapIndexed { i, pid -> SensorValue(pid, values[i]) },
                        state = DashboardUiState(isConnected = true),
                        terrain = null,
                        useImperial = false,
                        supportedPidIds = null,
                        useGpsSpeed = false,
                        gpsPermissionMissing = false,
                        isLive = true,
                        isLandscape = landscape,
                        tileHeight = tileHeightFor(landscape),
                        onLongPress = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun rpmTileHeightDp(): Float {
        val density = composeRule.activity.resources.displayMetrics.density
        val node = composeRule.onNode(hasContentDescription(composeRule.activity.getString(R.string.pid_rpm) + ": ", substring = true)).fetchSemanticsNode()
        return node.boundsInRoot.height / density
    }

    @Test
    fun inLandscape_aTileIsExactly243dpHigh_whenThereIsRoom() {
        showGrid(landscape = true)
        assertEquals(243f, rpmTileHeightDp(), 1f)
    }

    @Test
    fun inPortrait_aTileIsExactly240dpHigh_whenThereIsRoom() {
        showGrid(landscape = false)
        assertEquals(240f, rpmTileHeightDp(), 1f)
    }
}
