package de.adv990de.obd2.ui.tracks

import android.content.pm.ActivityInfo
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.R
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import de.adv990de.obd2.track.TrackBounds
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.track.TrackSource
import de.adv990de.obd2.track.TrackSummary
import de.adv990de.obd2.ui.assertTouchTargetAtLeast56
import de.adv990de.obd2.ui.theme.AppTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** Der Block „Kartendaten“ der Ansicht eines Tracks auf dem Geraet: Groesse, Zustand des Aktualisierens, Rueckfrage und Knoepfe (alle Koordinaten und Groessen erfunden). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TrackMapSectionDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    @After
    fun unlockOrientation() {
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    private val info = MapInfo("Karte", "© OpenStreetMap", 8.0, 50.0, 9.0, 51.0, 0, 15, 4_704_000)
    private val locale: Locale get() = composeRule.activity.resources.configuration.locales[0]
    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun show(state: TrackMapState?, onUpdate: () -> Unit = {}) {
        composeRule.setContent { AppTheme(colorScheme = lightColorScheme()) { TrackMapSection(state, onUpdate) } }
    }

    @Test
    fun aReadyMapShowsItsSizeAndAnUpdateButtonOf56dp() {
        show(TrackMapState.Ready(info))
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertIsDisplayed().assertTextEquals(formatMapSize(4_704_000, locale))
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density)
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_LOAD_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun theUpdateAsksFirstAndOnlyTheConfirmationStartsIt() {
        var updates = 0
        show(TrackMapState.Ready(info)) { updates++ }
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CANCEL_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density)
        assertEquals("the tap alone starts nothing", 0, updates)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CANCEL_TEST_TAG).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertDoesNotExist()
        assertEquals("cancelling starts nothing", 0, updates)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).performClick()
        assertEquals(1, updates)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun theDialogNamesTheSizeAndWifiOnly() {
        show(TrackMapState.Ready(info))
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.map_update_dialog_text, formatMapSize(4_704_000, locale))).assertIsDisplayed()
    }

    @Test
    fun aWaitingUpdateSaysSoAndOffersNoSecondButton() {
        show(TrackMapState.Ready(info, MapRefresh.Waiting))
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertIsDisplayed().assertTextEquals(string(R.string.map_update_waiting))
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertTextEquals(formatMapSize(4_704_000, locale))
    }

    @Test
    fun aRunningUpdateShowsTheProgressAndTheOldSize() {
        show(TrackMapState.Ready(info, MapRefresh.Running(3, 10)))
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertTextEquals(string(R.string.map_update_running, 30))
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertTextEquals(formatMapSize(4_704_000, locale))
    }

    @Test
    fun anUpdateThatIsBeingPlannedSaysSoWithoutAPercentage() {
        show(TrackMapState.Ready(info, MapRefresh.Running(0, 0)))
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertTextEquals(string(R.string.map_update_preparing))
    }

    @Test
    fun aFailedUpdateSaysThatTheOldMapStaysAndCanBeTriedAgain() {
        var updates = 0
        show(TrackMapState.Ready(info, MapRefresh.Failed(TrackMapFailure.NO_SPACE))) { updates++ }
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertTextEquals(string(R.string.map_update_failed_no_space))
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).performClick()
        assertEquals(1, updates)
    }

    @Test
    fun aMapThatFailedToLoadOffersLoadingItAgainWithoutAsking() {
        var loads = 0
        show(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE)) { loads++ }
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_LOAD_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density).performClick()
        assertEquals(1, loads)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun withLoadingOffATrackSaysSoAndOffersToLoadItAfterAskingWhatGoesToProtomaps() {
        var loads = 0
        show(TrackMapState.Disabled) { loads++ }
        composeRule.onNodeWithTag(TRACK_MAP_STATUS_TEST_TAG).assertIsDisplayed().assertTextEquals(string(R.string.map_off_status))
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_MAP_LOAD_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density).performClick()
        assertEquals("the tap alone loads nothing", 0, loads)
        composeRule.onNodeWithText(string(R.string.map_load_dialog_text)).assertIsDisplayed()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertTouchTargetAtLeast56(composeRule.density)
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CANCEL_TEST_TAG).assertTouchTargetAtLeast56(composeRule.density).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).assertDoesNotExist()
        assertEquals("cancelling loads nothing", 0, loads)
        composeRule.onNodeWithTag(TRACK_MAP_LOAD_TEST_TAG).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).performClick()
        assertEquals(1, loads)
    }

    @Test
    fun thereIsNoBlockWhereNothingCanBeOffered() {
        show(TrackMapState.Downloading(1, 2))
        composeRule.onNodeWithTag(TRACK_MAP_SECTION_TEST_TAG).assertDoesNotExist()
    }

    // ── In der Ansicht eines Tracks, in beiden Ausrichtungen ──────────────────────────────────────────────

    private val points = List(30) { i -> TrackPoint(null, 50.0 + 0.002 * Math.sin(i / 5.0), 10.0 + 0.0005 * i, null, null, null) }
    private val bounds = TrackBounds(points.minOf { it.lat }, points.maxOf { it.lat }, points.minOf { it.lon }, points.maxOf { it.lon })
    private val summary = TrackSummary(
        id = 1, name = "Runde", source = TrackSource.RECORDED, startMs = 1_800_000_000_000, endMs = 1_800_003_725_000, sessionId = null, distanceM = 12_345,
        ascentM = null, descentM = null, pointCount = 30, createdMs = 1_800_000_000_000, running = false,
    )

    /** [scrolls]: im Querformat steht der Block in der scrollbaren Seitenleiste (240 dp), im Hochformat unter der Karte in einer Zeile ohne Scrollen. */
    private fun inDetailView(orientation: Int, scrolls: Boolean) {
        composeRule.activityRule.scenario.onActivity { it.requestedOrientation = orientation }
        composeRule.waitForIdle()
        var updates = 0
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme()) {
                TrackDetailContent(
                    TrackDetailState.Ready(summary, points, bounds),
                    onBack = {},
                    mapState = TrackMapState.Ready(info),
                    onUpdateMap = { updates++ },
                )
            }
        }
        if (scrolls) composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).performScrollTo()
        composeRule.onNodeWithTag(TRACK_MAP_SIZE_TEST_TAG).assertIsDisplayed().assertTextEquals(formatMapSize(4_704_000, locale))
        if (scrolls) composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).performScrollTo()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_TEST_TAG).assertIsDisplayed().assertTouchTargetAtLeast56(composeRule.density).performClick()
        composeRule.onNodeWithTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG).performClick()
        assertEquals(1, updates)
    }

    @Test fun theDetailViewShowsTheBlockInPortrait() = inDetailView(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, scrolls = false)

    @Test fun theDetailViewShowsTheBlockInLandscape() = inDetailView(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, scrolls = true)
}
