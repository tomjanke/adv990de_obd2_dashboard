package de.adv990de.obd2.ui.tracks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLocale
import de.adv990de.obd2.ui.components.AppAlertDialog
import de.adv990de.obd2.R
import de.adv990de.obd2.map.MapInfo
import de.adv990de.obd2.map.MapRefresh
import de.adv990de.obd2.map.TrackMapFailure
import de.adv990de.obd2.map.TrackMapState
import de.adv990de.obd2.ui.components.LiveValueText
import de.adv990de.obd2.ui.components.SectionLabel
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.ProvideMinTouchTarget
import de.adv990de.obd2.ui.theme.asLiveValue

internal const val TRACK_MAP_SECTION_TEST_TAG = "track_map_section"
internal const val TRACK_MAP_SIZE_TEST_TAG = "track_map_size"
internal const val TRACK_MAP_STATUS_TEST_TAG = "track_map_status"
internal const val TRACK_MAP_UPDATE_TEST_TAG = "track_map_update"
internal const val TRACK_MAP_LOAD_TEST_TAG = "track_map_load"
internal const val TRACK_MAP_UPDATE_CONFIRM_TEST_TAG = "track_map_update_confirm"
internal const val TRACK_MAP_UPDATE_CANCEL_TEST_TAG = "track_map_update_cancel"

/*
 * Der Block „Kartendaten“ der Ansicht eines Tracks (Auftrag des Nutzers 2026-11-30): die Groesse der Karte auf dem Geraet und ein Knopf, sie neu zu laden. Das Neuladen geht nur im WLAN, auf Tipp, mit
 * Rueckfrage; die alte Karte bleibt in Gebrauch, bis die neue fertig und geprueft ist (`TrackMapDownloader.update`).
 */

/** Was der Block zeigt: die fertige Karte mit Groesse und Aktualisierung, oder den Knopf „Karte laden“ nach einem Fehler, der verschwinden kann. */
internal sealed interface MapSection {
    data class Ready(val bytes: Long, val refresh: MapRefresh) : MapSection
    data class Retry(val reason: TrackMapFailure) : MapSection

    /** „Karten laden“ ist aus und der Track hat keine Karte: Hinweis und Knopf mit Rückfrage. */
    data object Off : MapSection
}

/**
 * Der Block zum Zustand der Karte; `null`, wenn es nichts anzubieten gibt (keine Karte, sie wartet oder laedt gerade — das sagt schon der Hinweis auf der Karte —, oder ein Fehler, den ein neuer Versuch
 * nicht behebt: zu gross, andere Quelle, Track ohne Punkte).
 */
internal fun mapSectionFor(state: TrackMapState?): MapSection? = when (state) {
    is TrackMapState.Ready -> MapSection.Ready(state.info.bytes, state.refresh)
    is TrackMapState.Failed -> when (state.reason) {
        TrackMapFailure.SOURCE_UNREACHABLE, TrackMapFailure.WRITE_FAILED, TrackMapFailure.NO_SPACE -> MapSection.Retry(state.reason)
        TrackMapFailure.NO_POINTS, TrackMapFailure.TOO_LARGE, TrackMapFailure.SOURCE_INCOMPATIBLE -> null
    }
    TrackMapState.Disabled -> MapSection.Off
    else -> null
}

/** Ein Aktualisieren kann man anstossen, solange keines wartet oder laeuft (nach einem gescheiterten noch einmal). */
internal fun canUpdateMap(refresh: MapRefresh): Boolean = refresh is MapRefresh.None || refresh is MapRefresh.Failed

/** Der Text zu einem gescheiterten Aktualisieren; er sagt immer, dass die alte Karte unveraendert ist. */
internal fun mapUpdateFailedRes(reason: TrackMapFailure): Int = when (reason) {
    TrackMapFailure.NO_SPACE -> R.string.map_update_failed_no_space
    TrackMapFailure.TOO_LARGE -> R.string.map_update_failed_too_large
    TrackMapFailure.SOURCE_INCOMPATIBLE -> R.string.map_update_failed_incompatible
    TrackMapFailure.SOURCE_UNREACHABLE, TrackMapFailure.WRITE_FAILED, TrackMapFailure.NO_POINTS -> R.string.map_update_failed
}

/** Der Fortschritt eines laufenden Aktualisierens in ganzen Prozent; `null`, solange der Plan noch gemacht wird oder nichts laeuft. */
internal fun mapUpdatePercent(refresh: MapRefresh): Int? = (refresh as? MapRefresh.Running)?.takeIf { it.total > 0 }?.let { mapPercent(it.done, it.total) }

/**
 * Der Block „Kartendaten“: Groesse, Zustand des Aktualisierens und der Knopf. [onUpdate] wird erst nach der Rueckfrage gerufen (nur beim Aktualisieren; „Karte laden“ nach einem Fehler fragt nicht:
 * es holt dieselbe Datei, die vorher geplant war). Nichts, wenn es nichts anzubieten gibt ([mapSectionFor]).
 */
@Composable
internal fun TrackMapSection(state: TrackMapState?, onUpdate: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    val section = mapSectionFor(state) ?: return
    var asking by rememberSaveable { mutableStateOf(false) }
    val locale = LocalLocale.current.platformLocale
    Column(modifier.fillMaxWidth().testTag(TRACK_MAP_SECTION_TEST_TAG), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (section) {
            is MapSection.Ready -> {
                val size = formatMapSize(section.bytes, locale)
                val sizeBlock: @Composable () -> Unit = {
                    Column {
                        SectionLabel(stringResource(R.string.map_section_title))
                        LiveValueText(
                            size,
                            style = MaterialTheme.typography.titleMedium.asLiveValue(),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag(TRACK_MAP_SIZE_TEST_TAG),
                        )
                    }
                }
                val updateButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                    if (canUpdateMap(section.refresh)) {
                        OutlinedButton(onClick = { asking = true }, modifier = buttonModifier.heightIn(min = 56.dp).testTag(TRACK_MAP_UPDATE_TEST_TAG)) {
                            Text(stringResource(R.string.map_update_action), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (compact) {
                    // Hochformat: Groesse links, Knopf rechts in einer Zeile — die Karte darueber soll nicht noch mehr Hoehe verlieren.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        sizeBlock()
                        updateButton(Modifier)
                    }
                    RefreshStatus(section.refresh)
                } else {
                    sizeBlock()
                    RefreshStatus(section.refresh)
                    updateButton(Modifier.fillMaxWidth())
                }
                if (asking) {
                    UpdateMapDialog(size = size, onConfirm = { asking = false; onUpdate() }, onDismiss = { asking = false })
                }
            }
            MapSection.Off -> {
                SectionLabel(stringResource(R.string.map_section_title))
                Text(
                    stringResource(R.string.map_off_status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(TRACK_MAP_STATUS_TEST_TAG),
                )
                OutlinedButton(onClick = { asking = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(TRACK_MAP_LOAD_TEST_TAG)) {
                    Text(stringResource(R.string.map_load_action), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (asking) LoadMapDialog(onConfirm = { asking = false; onUpdate() }, onDismiss = { asking = false })
            }
            is MapSection.Retry -> {
                SectionLabel(stringResource(R.string.map_section_title))
                OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(TRACK_MAP_LOAD_TEST_TAG)) {
                    Text(stringResource(R.string.map_load_action), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Was mit dem Aktualisieren los ist: nichts, es wartet auf WLAN, laeuft mit Fortschritt oder ist gescheitert. */
@Composable
private fun RefreshStatus(refresh: MapRefresh) {
    val percent = mapUpdatePercent(refresh)
    val text = when (refresh) {
        MapRefresh.None -> null
        MapRefresh.Waiting -> stringResource(R.string.map_update_waiting)
        is MapRefresh.Running -> if (percent == null) stringResource(R.string.map_update_preparing) else stringResource(R.string.map_update_running, percent)
        is MapRefresh.Failed -> stringResource(mapUpdateFailedRes(refresh.reason))
    } ?: return
    val color = if (refresh is MapRefresh.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.testTag(TRACK_MAP_STATUS_TEST_TAG).semantics { contentDescription = text })
    if (refresh is MapRefresh.Running) {
        if (percent == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 2.dp))
        else LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
    }
}

/** Die Rueckfrage: Daten aus dem Netz, nur im WLAN; die jetzige Karte bleibt, bis die neue fertig ist. Beide Knoepfe mindestens 56 dp (eigenes Fenster). */
@Composable
internal fun UpdateMapDialog(size: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.map_update_dialog_title)) },
        text = { Text(stringResource(R.string.map_update_dialog_text, size)) },
        confirmButton = {
            ProvideMinTouchTarget {
                TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 56.dp).testTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG)) { Text(stringResource(R.string.map_update_dialog_confirm)) }
            }
        },
        dismissButton = {
            ProvideMinTouchTarget {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 56.dp).testTag(TRACK_MAP_UPDATE_CANCEL_TEST_TAG)) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Die Rückfrage zum Laden einer Karte bei ausgeschaltetem „Karten laden“: was an Protomaps geht, nur WLAN. Beide Knöpfe mindestens 56 dp (eigenes Fenster). */
@Composable
internal fun LoadMapDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.map_load_dialog_title)) },
        text = { Text(stringResource(R.string.map_load_dialog_text)) },
        confirmButton = {
            ProvideMinTouchTarget {
                TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 56.dp).testTag(TRACK_MAP_UPDATE_CONFIRM_TEST_TAG)) { Text(stringResource(R.string.map_load_dialog_confirm)) }
            }
        },
        dismissButton = {
            ProvideMinTouchTarget {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 56.dp).testTag(TRACK_MAP_UPDATE_CANCEL_TEST_TAG)) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

// region — Previews

private val previewInfo = MapInfo("Karte", "© OpenStreetMap", 8.0, 50.0, 9.0, 51.0, 0, 15, 4_704_000)

@Composable
private fun MapSectionPreviewContent() {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        TrackMapSection(TrackMapState.Ready(previewInfo), onUpdate = {})
        TrackMapSection(TrackMapState.Ready(previewInfo, MapRefresh.Running(4, 10)), onUpdate = {})
        TrackMapSection(TrackMapState.Ready(previewInfo, MapRefresh.Failed(TrackMapFailure.SOURCE_UNREACHABLE)), onUpdate = {})
        TrackMapSection(TrackMapState.Failed(TrackMapFailure.SOURCE_UNREACHABLE), onUpdate = {})
        TrackMapSection(TrackMapState.Disabled, onUpdate = {})
    }
}

@Preview(name = "TrackMapSection · light", showBackground = true, widthDp = 260, heightDp = 480)
@Composable
private fun PreviewTrackMapSectionLight() = PreviewTheme(dark = false) { MapSectionPreviewContent() }

@Preview(name = "TrackMapSection · dark", showBackground = true, widthDp = 260, heightDp = 480)
@Composable
private fun PreviewTrackMapSectionDark() = PreviewTheme(dark = true) { MapSectionPreviewContent() }

@Preview(name = "LoadMapDialog · light", showBackground = true)
@Composable
private fun PreviewLoadMapDialogLight() = PreviewTheme(dark = false) { LoadMapDialog(onConfirm = {}, onDismiss = {}) }

@Preview(name = "UpdateMapDialog · light", showBackground = true)
@Composable
private fun PreviewUpdateMapDialogLight() = PreviewTheme(dark = false) { UpdateMapDialog("4,7 MB", onConfirm = {}, onDismiss = {}) }

// endregion
