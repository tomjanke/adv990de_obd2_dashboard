package de.adv990de.obd2.track

import de.adv990de.obd2.map.StreetName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreetNameStabilityTest {
    private val a = StreetName("Hauptstraße", "B 8")
    private val b = StreetName("Nebenweg", null)
    private fun s(n: StreetName) = StreetLookup.Street(n)
    private val sut = StreetNameStability()

    @Test fun aNewNameShowsAfterTwoFixes() {
        assertNull(sut.update(s(a), 5.0, 1_000))
        assertEquals(a, sut.update(s(a), 5.0, 2_000))
    }

    @Test fun aSingleDeviatingFixDoesNotChangeTheShownName() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertEquals(a, sut.update(s(b), 5.0, 3_000))
        assertEquals(a, sut.update(s(a), 5.0, 4_000))
        assertEquals(a, sut.update(s(b), 5.0, 5_000))
    }

    @Test fun twoDifferentNewNamesInARowDoNotAddUp() {
        val c = StreetName("Dritte", null)
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertEquals(a, sut.update(s(b), 5.0, 3_000))
        assertEquals(a, sut.update(s(c), 5.0, 4_000))
        assertEquals(c, sut.update(s(c), 5.0, 5_000))
    }

    @Test fun twoFixesInARowWithAnotherNameSwitch() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        sut.update(s(b), 5.0, 3_000)
        assertEquals(b, sut.update(s(b), 5.0, 4_000))
    }

    @Test fun withoutAHitTheLastNameStaysForTenSecondsThenGoes() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertEquals(a, sut.update(StreetLookup.None, 5.0, 11_000))
        assertNull(sut.update(StreetLookup.None, 5.0, 12_001))
    }

    @Test fun unknownIsHeldLikeNone() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertEquals(a, sut.update(StreetLookup.Unknown, 5.0, 5_000))
    }

    @Test fun anOldNameDoesNotSurviveWhileAnUnconfirmedNewOneWaits() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertNull(sut.update(s(b), 5.0, 20_000))
        assertEquals(b, sut.update(s(b), 5.0, 21_000))
    }

    @Test fun offTheTrackTheNameGoesAtOnceAndComesBackOnlyAfterTwoFixes() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertNull(sut.update(s(a), 31.0, 3_000))
        assertNull(sut.update(s(a), 5.0, 4_000))
        assertEquals(a, sut.update(s(a), 5.0, 5_000))
    }

    @Test fun exactlyThirtyMetresIsStillOnTheTrack() {
        sut.update(s(a), 30.0, 1_000)
        assertEquals(a, sut.update(s(a), 30.0, 2_000))
    }

    @Test fun nonFiniteDistanceCountsAsOffTrack() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        assertNull(sut.update(s(a), Double.NaN, 3_000))
    }

    @Test fun resetForgetsEverything() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        sut.reset()
        assertNull(sut.update(StreetLookup.None, 5.0, 3_000))
        assertNull(sut.update(s(a), 5.0, 4_000))
    }

    @Test fun theSameNameAgainDoesNotCountAsAChange() {
        sut.update(s(a), 5.0, 1_000); sut.update(s(a), 5.0, 2_000)
        sut.update(s(b), 5.0, 3_000)          // wartet auf Bestaetigung
        sut.update(s(a), 5.0, 4_000)          // die alte kehrt zurueck: Wartende vergessen
        assertEquals(a, sut.update(s(b), 5.0, 5_000))
    }
}
