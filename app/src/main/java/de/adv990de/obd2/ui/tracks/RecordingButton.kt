package de.adv990de.obd2.ui.tracks

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.track.RecordingState
import de.adv990de.obd2.ui.components.RouteIcon
import de.adv990de.obd2.ui.components.STATUS_CELL_SIZE
import de.adv990de.obd2.ui.components.StatusBadge
import de.adv990de.obd2.ui.components.StatusBadgeDot
import de.adv990de.obd2.ui.components.StatusBadgePlay
import de.adv990de.obd2.ui.components.StatusGlyphBox
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.StatusColors

internal const val RECORDING_BUTTON_TEST_TAG = "recording_button"

/**
 * Das Track-Symbol im Kopf des Dashboards (neben dem Bluetooth-Symbol, Phase 5): die **Doppelkurve** ([RouteIcon]) in einer 56-dp-Zelle ([STATUS_CELL_SIZE]), 32 dp gross, der Zustand als Farbe
 * **und** Marke oben rechts: grau ohne Marke = keine Aufzeichnung, **rot mit rotem Punkt = Aufnahme laeuft**, **gruen mit Play-Dreieck = Nachfahren**. Ein Tipp startet die Aufzeichnung, fragt vor dem Beenden
 * zurueck ([onStopRequest]) und oeffnet beim Nachfahren den Dialog ([onFollowMenu]: zur Karte, beenden) — Aufzeichnen und Nachfahren laufen nicht zugleich, laeuft die Aufnahme, gewinnt sie. Waehrend des
 * Anlegens ist der Knopf gesperrt. Nicht animiert (kein Blinken).
 */
@Composable
internal fun RecordingButton(
    recording: RecordingState,
    onStart: () -> Unit,
    onStopRequest: () -> Unit,
    modifier: Modifier = Modifier,
    following: Boolean = false,
    onFollowMenu: () -> Unit = {},
) {
    val running = recording is RecordingState.Recording
    val showFollowing = following && !running
    val description = stringResource(
        when {
            showFollowing -> R.string.dashboard_track_follow_cd
            running -> R.string.dashboard_track_stop_cd
            else -> R.string.dashboard_track_start_cd
        },
    )
    val glyphColor = when {
        showFollowing -> StatusColors.TrafficLightGreen
        running -> StatusColors.Critical
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    IconButton(
        onClick = when {
            showFollowing -> onFollowMenu
            running -> onStopRequest
            else -> onStart
        },
        enabled = recording !is RecordingState.Starting,
        modifier = modifier.size(STATUS_CELL_SIZE).testTag(RECORDING_BUTTON_TEST_TAG).semantics { contentDescription = description },
    ) {
        StatusGlyphBox {
            Icon(imageVector = RouteIcon, contentDescription = null, modifier = Modifier.fillMaxSize(), tint = glyphColor)
            when {
                showFollowing -> StatusBadge { StatusBadgePlay() }
                running -> StatusBadge { StatusBadgeDot(StatusColors.Critical) }
            }
        }
    }
}

// region — Previews

@Preview(name = "RecordingButton · idle · light", showBackground = true)
@Composable
private fun PreviewRecordingButtonIdleLight() = PreviewTheme(dark = false) { RecordingButton(RecordingState.Idle, {}, {}) }

@Preview(name = "RecordingButton · recording · dark", showBackground = true)
@Composable
private fun PreviewRecordingButtonRecordingDark() = PreviewTheme(dark = true) {
    RecordingButton(RecordingState.Recording(1, 10, 100.0, 0, signal = true, writeFailed = false), {}, {})
}

@Preview(name = "RecordingButton · following · dark", showBackground = true)
@Composable
private fun PreviewRecordingButtonFollowingDark() = PreviewTheme(dark = true) { RecordingButton(RecordingState.Idle, {}, {}, following = true) }

@Preview(name = "RecordingButton · following · light", showBackground = true)
@Composable
private fun PreviewRecordingButtonFollowingLight() = PreviewTheme(dark = false) { RecordingButton(RecordingState.Idle, {}, {}, following = true) }

// endregion
