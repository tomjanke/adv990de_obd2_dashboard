package de.adv990de.obd2.data

import de.adv990de.obd2.map.RoadIndex
import de.adv990de.obd2.map.TileKey
import de.adv990de.obd2.map.decodeVectorTile
import de.adv990de.obd2.map.roadIndexOf
import de.adv990de.obd2.track.StreetSource
import de.adv990de.obd2.map.TrackMapState
import javax.inject.Inject

/** Die Strassen eines Tracks aus der Datei seiner Karte ([TrackMapDownloader.archive]); die Kachel wird gelesen und zum Index verkleinert, nichts davon wird geloggt. */
class TrackMapStreetSource @Inject constructor(private val downloader: TrackMapDownloader) : StreetSource {
    override suspend fun roadIndex(trackId: Long, key: TileKey): RoadIndex? {
        val archive = downloader.archive(trackId) ?: return null
        val bytes = archive.tile(key) ?: return null
        return decodeVectorTile(bytes)?.let(::roadIndexOf)
    }

    override fun mapRevision(trackId: Long): Int = (downloader.states.value[trackId] as? TrackMapState.Ready)?.revision ?: -1
}
