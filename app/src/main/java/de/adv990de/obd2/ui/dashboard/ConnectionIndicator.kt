package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.components.STATUS_BADGE_DOT
import de.adv990de.obd2.ui.components.STATUS_CELL_SIZE
import de.adv990de.obd2.ui.components.StatusBadge
import de.adv990de.obd2.ui.components.StatusDot
import de.adv990de.obd2.ui.components.StatusGlyphBox
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Test-Tag der 56-dp-Zelle des Bluetooth-Symbols. */
internal const val CONNECTION_INDICATOR_TEST_TAG = "connection_indicator"

/**
 * Das Bluetooth-Symbol im Kopf des Dashboards (`RpmBar(trailingContent)`, Phase 5): eine **56-dp-Zelle** ([STATUS_CELL_SIZE], der Platz ist immer reserviert) mit 32-dp-Symbol, der **Verbindungs-Punkt oben
 * rechts am Symbol** ([StatusBadge]). Der Punkt und seine Farbe kommen aus [dashboardStatusDotState] und [connectionDotColor]: verbunden gruen, verbindend gelb (pulsiert), Fehler rot, **sonst kein Punkt**.
 *
 * **Nur ohne Verbindung antippbar:** dann ist das Symbol ein Knopf zu den Einstellungen ([onOpenSettings]; die Navigation bleibt beim Aufrufer). Bei stehender Verbindung ist es ein reines Symbol ohne Wirkung —
 * ein Fehltipp waehrend der Fahrt soll die Anzeige nicht verlassen. Symbol `primary` bei Verbindung, sonst `onSurfaceVariant`. TalkBack bekommt die Beschreibung der Zelle.
 */
@Composable
internal fun ConnectionIndicator(
    isConnected: Boolean,
    isReconnecting: Boolean,
    hasError: Boolean,
    onOpenSettings: () -> Unit,
) {
    val dotState = dashboardStatusDotState(
        isConnected = isConnected,
        isReconnecting = isReconnecting,
        hasError = hasError,
    )
    val description = stringResource(
        when {
            isConnected -> R.string.dashboard_bt_connected_desc
            isReconnecting -> R.string.dashboard_bt_connecting_desc
            else -> R.string.dashboard_bt_disconnected_desc
        },
    )
    val tint = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val cell = Modifier.size(STATUS_CELL_SIZE).testTag(CONNECTION_INDICATOR_TEST_TAG).semantics { contentDescription = description }
    val glyph: @Composable () -> Unit = {
        StatusGlyphBox {
            Icon(painterResource(R.drawable.ic_bluetooth), contentDescription = null, modifier = Modifier.fillMaxSize(), tint = tint)
            if (dotState != null) {
                StatusBadge { StatusDot(state = dotState, size = STATUS_BADGE_DOT, color = connectionDotColor(dotState)) }
            }
        }
    }
    if (isConnected) {
        Box(cell, contentAlignment = Alignment.Center) { glyph() }
    } else {
        IconButton(onClick = onOpenSettings, modifier = cell) { glyph() }
    }
}

// region — Previews

@Composable
private fun ConnectionIndicatorStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
        ConnectionIndicator(isConnected = true, isReconnecting = false, hasError = false, onOpenSettings = {})
        ConnectionIndicator(isConnected = false, isReconnecting = true, hasError = false, onOpenSettings = {})
        ConnectionIndicator(isConnected = false, isReconnecting = false, hasError = true, onOpenSettings = {})
        ConnectionIndicator(isConnected = false, isReconnecting = false, hasError = false, onOpenSettings = {})
    }
}

@Preview(name = "ConnectionIndicator (light)", showBackground = true)
@Composable
private fun PreviewConnectionIndicatorLight() {
    PreviewTheme(dark = false) { ConnectionIndicatorStates() }
}

@Preview(name = "ConnectionIndicator (dark)", showBackground = true)
@Composable
private fun PreviewConnectionIndicatorDark() {
    PreviewTheme(dark = true) { ConnectionIndicatorStates() }
}

// endregion
