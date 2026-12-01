package de.adv990de.obd2.track

import de.adv990de.obd2.map.StreetName

/*
 * Aus den Abschnitts-Ergebnissen ([StreetLookup]) wird der angezeigte Name: ruhig, nicht zappelnd. Ein neuer Name gilt erst, wenn er [STREET_CONFIRM_FIXES] Fixe hintereinander gelten wuerde
 * (eine Kreuzung oder eine Nebenstrasse am Rand soll die Anzeige nicht umschalten); findet ein Fix keine Strasse, bleibt der letzte Name [STREET_HOLD_MS] stehen (Luecke in der Karte,
 * Unterfuehrung); **liegt die Position mehr als [STREET_OFF_TRACK_M] vom Track, verschwindet der Name sofort** (Entscheidung des Nutzers 2026-12-01: die Zeile meint die Strasse des
 * Tracks). Die Zahlen sind meine Schaetzung. Rein, Zeiten als Parameter.
 */

/** So viele Fixe hintereinander muss ein neuer Name sich zeigen, bevor er gilt. */
const val STREET_CONFIRM_FIXES = 2

/** So lange (Millisekunden) bleibt der letzte Name ohne Treffer stehen. */
const val STREET_HOLD_MS = 10_000L

/** Mehr als so weit (Meter) vom Track weg gibt es keinen Namen. */
const val STREET_OFF_TRACK_M = 30.0

class StreetNameStability {
    private var shown: StreetName? = null
    private var lastSeenMs = 0L
    private var pending: StreetName? = null
    private var pendingCount = 0

    /** Der Name, der jetzt angezeigt wird (`null` = keiner). */
    fun update(lookup: StreetLookup, distanceToTrackM: Double, nowMs: Long): StreetName? {
        if (!distanceToTrackM.isFinite() || distanceToTrackM > STREET_OFF_TRACK_M) {
            reset()
            return null
        }
        val candidate = (lookup as? StreetLookup.Street)?.name
        when {
            candidate == null -> {
                pending = null
                pendingCount = 0
            }
            candidate == shown -> {
                lastSeenMs = nowMs
                pending = null
                pendingCount = 0
            }
            else -> {
                if (pending == candidate) pendingCount++ else { pending = candidate; pendingCount = 1 }
                if (pendingCount >= STREET_CONFIRM_FIXES) {
                    shown = candidate
                    lastSeenMs = nowMs
                    pending = null
                    pendingCount = 0
                }
            }
        }
        if (shown != null && nowMs - lastSeenMs > STREET_HOLD_MS) shown = null
        return shown
    }

    fun reset() {
        shown = null
        pending = null
        pendingCount = 0
        lastSeenMs = 0L
    }
}
