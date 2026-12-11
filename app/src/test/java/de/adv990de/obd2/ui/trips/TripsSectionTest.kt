package de.adv990de.obd2.ui.trips

import de.adv990de.obd2.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** Die zwei Bereiche des Reiters "Fahrten": die Fahrtenliste und die Tracks. */
class TripsSectionTest {

    @Test
    fun `the order is trips, tracks`() {
        assertEquals(listOf(TripsSection.Trips, TripsSection.Tracks), TripsSection.entries.toList())
    }

    @Test
    fun `the labels are the trips and tracks texts`() {
        assertEquals(R.string.trips_section_trips, TripsSection.Trips.labelRes)
        assertEquals(R.string.trips_section_tracks, TripsSection.Tracks.labelRes)
    }

    @Test
    fun `the test tag of a segment carries the name of the section`() {
        assertEquals("trips_section_Trips", tripsSectionTestTag(TripsSection.Trips))
        assertEquals("trips_section_Tracks", tripsSectionTestTag(TripsSection.Tracks))
    }
}
