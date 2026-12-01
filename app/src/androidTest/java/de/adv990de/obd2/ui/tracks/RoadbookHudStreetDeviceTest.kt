package de.adv990de.obd2.ui.tracks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import de.adv990de.obd2.HiltTestActivity
import de.adv990de.obd2.data.ObdRepository
import de.adv990de.obd2.idleObdRepository
import de.adv990de.obd2.map.ByteArraySource
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.MapProfile
import de.adv990de.obd2.map.MapTiles
import de.adv990de.obd2.map.PmTilesArchive
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.track.Maneuver
import de.adv990de.obd2.track.ManeuverKind
import de.adv990de.obd2.track.RoadbookHud
import de.adv990de.obd2.track.TrackPoint
import de.adv990de.obd2.ui.theme.AppTheme
import de.adv990de.obd2.ui.theme.AppTypography
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Die Strassenzeile im Roadbook-HUD: sie steht links unter Pfeil und Zahlen (nur in der vollen Fassung und nur, wenn der Track eine Karte hat), macht das HUD nicht hoeher (sie nutzt die
 * Hoehe, die die Mini-Karte vorgibt) und steht nicht in der Beschreibung fuer TalkBack (sie wuerde bei jedem Strassenwechsel neu angesagt). Nur erfundene Koordinaten.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RoadbookHudStreetDeviceTest {

    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @BindValue @JvmField val obdRepository: ObdRepository = idleObdRepository()

    @Before fun setup() { hiltRule.inject() }

    private fun at(lat: Double, lon: Double) = TrackPoint(null, lat, lon, null, null, null)
    private val path = listOf(at(50.0000, 10.0000), at(50.0010, 10.0000), at(50.0020, 10.0000), at(50.0023, 10.0005), at(50.0023, 10.0020))
    private val hud = RoadbookHud(Maneuver(220.0, 240.0, 260.0, 95.0, ManeuverKind.NORMAL), 240.0, 400.0, null, null, path, path[3], path[0], 0.0)
    private val street = StreetName("Hanauer Landstraße", "B 8")

    private fun tiles(): MapTiles {
        val bytes = InstrumentationRegistry.getInstrumentation().context.assets.open("map/sample.pmtiles").use { it.readBytes() }
        val archive = runBlocking { PmTilesArchive.open(ByteArraySource(bytes)) }
        assertNotNull(archive)
        return MapTiles(archive!!, MapInfo("Testkarte", null, 9.0, 49.0, 11.0, 51.0, 12, 12, 1))
    }

    private class Config(val street: StreetName?, val compact: Boolean, val withMap: Boolean, val tall: Boolean, val widthDp: Int)

    private var config by mutableStateOf<Config?>(null)
    private var contentSet = false
    private val tilesOnce by lazy { tiles() }

    /** Das erste Aufrufen setzt den Inhalt (nur einmal je Test erlaubt), jedes weitere aendert nur den Zustand. */
    private fun show(street: StreetName?, compact: Boolean = false, withMap: Boolean = true, tall: Boolean = false, widthDp: Int = 448) {
        config = Config(street, compact, withMap, tall, widthDp)
        if (!contentSet) {
            contentSet = true
            val tiles = tilesOnce
            composeRule.setContent {
                val c = config!!
                AppTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
                    val layer = rememberMapTileLayer(if (c.withMap) tiles else null, MapProfile.HUD, HUD_TILE_CACHE_SIZE)
                    Box(Modifier.requiredWidth(c.widthDp.dp)) { RoadbookHudView(hud, compact = c.compact, tall = c.tall, mapLayer = layer, street = c.street) }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun count(tag: String) = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
    private fun hudHeight() = composeRule.onNodeWithTag(ROADBOOK_HUD_TEST_TAG).getBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun withAMapTheStreetStandsBelowTheArrowInTheFullHud() {
        show(street)
        assertEquals(1, count(STREET_LINE_TEST_TAG))
        val arrow = composeRule.onNodeWithTag(ROADBOOK_ARROW_TEST_TAG, useUnmergedTree = true).getBoundsInRoot()
        val line = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("street below the arrow", line.top >= arrow.bottom)
    }

    @Test
    fun theStreetDoesNotMakeTheHudHigherInPortraitOrLandscape() {
        for (tall in listOf(false, true)) {
            val width = if (tall) 624 else 448
            show(null, tall = tall, widthDp = width)
            val without = hudHeight()
            show(street, tall = tall, widthDp = width)
            assertEquals("tall=$tall", without.value, hudHeight().value, 0.5f)
        }
    }

    @Test
    fun theStreetLineStaysInsideTheHudAndLeftOfTheMiniMap() {
        show(street)
        val hudBox = composeRule.onNodeWithTag(ROADBOOK_HUD_TEST_TAG).getBoundsInRoot()
        val line = composeRule.onNodeWithTag(STREET_LINE_TEST_TAG, useUnmergedTree = true).getBoundsInRoot()
        val map = composeRule.onNodeWithTag(ROADBOOK_MAP_TEST_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("inside the HUD", line.bottom <= hudBox.bottom && line.left >= hudBox.left)
        assertTrue("left of the map", line.right <= map.left + 0.5.dp)
    }

    @Test
    fun withoutAMapOfTheTrackThereIsNoStreetLine() {
        show(street, withMap = false)
        assertEquals(0, count(STREET_LINE_TEST_TAG))
    }

    @Test
    fun theCompactHudHasNoStreetLine() {
        show(street, compact = true)
        assertEquals(0, count(STREET_LINE_TEST_TAG))
    }

    @Test
    fun theStreetIsNotPartOfTheHudDescription() {
        show(street)
        val description = composeRule.onNodeWithTag(ROADBOOK_HUD_TEST_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertFalse("the HUD description names no street", description.contains("Hanauer"))
    }
}
