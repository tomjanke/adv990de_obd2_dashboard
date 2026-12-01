package de.adv990de.obd2.track

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Positionen und Strassennamen stehen in keinem Log (Datenschutzerklaerung). Dieser Test liest den Quelltext aller Teile des Strassennamens und verlangt, dass keiner das App-Log, `Log` oder
 * eine Konsolenausgabe aufruft; und dass die Sitzung den Namen an ihrer einen Stelle zusammensetzt.
 */
class StreetNameSourceTest {
    private fun source(path: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/$path").readText()

    private val parts = listOf(
        "map/RoadIndex.kt", "map/StreetLocator.kt", "map/StreetIndexCache.kt",
        "track/StreetTrack.kt", "track/StreetNameStability.kt", "track/StreetSource.kt", "data/TrackMapStreetSource.kt",
    )

    @Test
    fun `no part of the street name logs`() {
        for (p in parts) {
            val s = source(p)
            assertFalse("$p ruft ein Log auf", Regex("""\bLog\.|AppLog|println\(|Timber|\.log\(""").containsMatchIn(s))
        }
    }

    @Test
    fun `the session builds the name in one place and never logs`() {
        val s = source("track/FollowSession.kt")
        assertTrue(s.contains("streetNameFor(p, trackId, result, fix.elapsedMs)"))
        assertFalse(Regex("""\bLog\.|AppLog|println\(|Timber|\.log\(""").containsMatchIn(s))
    }

    @Test
    fun `the street source is bound for the session`() {
        assertTrue(source("di/StreetModule.kt").contains("bindStreetSource(impl: TrackMapStreetSource): StreetSource"))
    }
}
