package de.adv990de.obd2.ui.tracks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.TrackMapDownloader
import de.adv990de.obd2.map.MapTiles
import de.adv990de.obd2.map.TrackMapState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import javax.inject.Inject

/** Der Name des Pfad-Arguments mit der Id des Tracks (Ansicht und Nachfahren-Seite); das HUD im Dashboard kennt die Id aus der Sitzung. */
private const val ROUTE_TRACK_ID = "id"

/**
 * Gibt den Ansichten eines Tracks die Karte **dieses** Tracks: [tiles] ist `null`, solange es keine gibt (sie wird geladen oder konnte nicht geladen werden), und sonst der Leser samt Angaben;
 * [state] sagt, was mit ihr los ist (wartet auf WLAN, laedt, gescheitert). Beides folgt dem [TrackMapDownloader]. Eine Ansicht ohne Karte zeichnet wie vorher.
 */
@HiltViewModel
class MapLayerViewModel @Inject constructor(private val downloader: TrackMapDownloader, savedStateHandle: SavedStateHandle) : ViewModel() {

    /** Die Id des Tracks der Seite (aus dem Pfad), `null` ausserhalb einer Track-Seite. */
    val routeTrackId: Long? = savedStateHandle.get<Long>(ROUTE_TRACK_ID)

    fun state(trackId: Long): Flow<TrackMapState> = downloader.states.map { it[trackId] ?: TrackMapState.None }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun tiles(trackId: Long): Flow<MapTiles?> = downloader.states
        .map { it[trackId] }
        .distinctUntilChanged()
        .mapLatest { state -> if (state is TrackMapState.Ready) downloader.archive(trackId)?.let { MapTiles(it, state.info) } else null }
}
