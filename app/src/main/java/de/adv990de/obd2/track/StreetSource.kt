package de.adv990de.obd2.track

import de.adv990de.obd2.map.RoadIndex
import de.adv990de.obd2.map.TileKey

/**
 * Woher die Strassen eines Tracks kommen: aus den Kacheln der Karte, die zu diesem Track gehoert. [FollowSession] kennt nur diese Naht (Tests liefern erfundene Kacheln,
 * `data/TrackMapStreetSource` liest die Datei des Tracks). **Nie Positionen oder Namen loggen.**
 */
interface StreetSource {
    /** Der Strassenindex der Kachel [key] aus der Karte des Tracks [trackId]; `null`, wenn es die Karte oder die Kachel nicht gibt oder sie nicht lesbar ist. */
    suspend fun roadIndex(trackId: Long, key: TileKey): RoadIndex?

    /**
     * Aendert sich, wenn die Karte des Tracks erscheint oder ersetzt wird (`-1` = keine Karte). Die Sitzung baut ihre gemerkten Strassen dann neu: eine Karte, die erst waehrend des
     * Nachfahrens fertig wird, soll Namen liefern, und eine ersetzte soll nicht mit den Kacheln der alten antworten.
     */
    fun mapRevision(trackId: Long): Int

    /** Keine Karten: kein Strassenname (Standard fuer Tests und Vorschauen). */
    data object None : StreetSource {
        override suspend fun roadIndex(trackId: Long, key: TileKey): RoadIndex? = null
        override fun mapRevision(trackId: Long): Int = -1
    }
}
