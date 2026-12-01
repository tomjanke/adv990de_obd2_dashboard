package de.adv990de.obd2.ui.tracks

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.map.TrackMapState
import de.adv990de.obd2.track.FollowDirection
import de.adv990de.obd2.track.FollowReading
import de.adv990de.obd2.track.FollowResult
import de.adv990de.obd2.track.FollowTrackState
import de.adv990de.obd2.track.TrackBounds
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Die Strassenzeile auf der Nachfahren-Seite: sie steht, wenn der Track eine Karte hat (auch ohne Namen: der Platz ist fest), und fehlt ohne Karte. Alle Koordinaten sind erfunden. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TrackFollowStreetDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private val points = List(30) { i -> TrackPoint(null, 50.0 + 0.002 * Math.sin(i / 5.0), 10.0 + 0.0005 * i, null, null, null) }
    private val bounds = TrackBounds(points.minOf { it.lat }, points.maxOf { it.lat }, points.minOf { it.lon }, points.maxOf { it.lon })
    private val ready = FollowTrackState.Ready("Sonntagsrunde", points, points, bounds)
    private val mapReady = TrackMapState.Ready(MapInfo("Test", null, 9.0, 49.0, 11.0, 51.0, 0, 15, 1))

    private fun following(street: StreetName?) = FollowReading.Following(
        points[10],
        FollowResult(distanceToTrackM = 12.0, alongM = 2_300.0, remainingM = 3_850.0, totalM = 6_150.0, segmentIndex = 10, bearingDeg = 80.0),
        streetName = street,
    )

    private fun show(reading: FollowReading, mapState: TrackMapState?) {
        composeRule.setContent {
            AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                TrackFollowContent(ready, FollowDirection.FORWARD, reading, false, {}, {}, mapState = mapState)
            }
        }
        composeRule.waitForIdle()
    }

    private fun lines() = composeRule.onAllNodesWithTag(STREET_LINE_TEST_TAG, useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun withAMapTheNameOfTheStreetIsShown() {
        show(following(StreetName("Hanauer Landstraße", "B 8")), mapReady)
        composeRule.onNodeWithTag(STREET_NAME_TEST_TAG, useUnmergedTree = true).assertTextEquals("Hanauer Landstraße")
        composeRule.onNodeWithTag(STREET_REF_TEST_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun withAMapButNoNameTheLineStaysAndShowsADash() {
        show(following(null), mapReady)
        assertEquals(1, lines())
        composeRule.onNodeWithTag(STREET_NAME_TEST_TAG, useUnmergedTree = true).assertTextEquals("–")
    }

    @Test
    fun withoutAMapThereIsNoLineEvenIfANameIsGiven() {
        show(following(StreetName("Hanauer Landstraße", null)), mapState = null)
        assertEquals(0, lines())
    }

    @Test
    fun whileSearchingWithAMapTheLineKeepsItsPlace() {
        show(FollowReading.Searching, mapReady)
        assertEquals(1, lines())
    }

    @Test
    fun theLineStandsAboveTheDirectionChoiceAndTheNumbers() {
        show(following(StreetName("Hanauer Landstraße", "B 8")), mapReady)
        val line = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG).getBoundsInRoot()
        val direction = composeRule.onNodeWithTag(FOLLOW_DIRECTION_FORWARD_TEST_TAG).getBoundsInRoot()
        assertTrue("street above the direction choice", line.bottom <= direction.top)
    }
}
