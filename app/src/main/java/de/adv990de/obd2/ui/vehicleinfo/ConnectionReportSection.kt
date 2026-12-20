package de.adv990de.obd2.ui.vehicleinfo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.UiText
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.asLiveValue

internal const val CONNECTION_REPORT_CREATE_TEST_TAG = "connection_report_create"
internal const val CONNECTION_REPORT_TEXT_TEST_TAG = "connection_report_text"
internal const val CONNECTION_REPORT_SHARE_TEST_TAG = "connection_report_share"
internal const val CONNECTION_REPORT_COPY_TEST_TAG = "connection_report_copy"
internal const val CONNECTION_REPORT_CLEAR_TEST_TAG = "connection_report_clear"
internal const val CONNECTION_REPORT_RUNNING_TEST_TAG = "connection_report_running"

/**
 * Der Block "Verbindungsbericht" im Bereich "Info" des Reiters "Fahrzeug", unter der FIN. Zustandslos: der Zustand ([state]) kommt aus dem
 * [ConnectionReportViewModel], Teilen und Kopieren erledigt der Aufrufer ([onShare], [onCopy]).
 *
 * Der Bericht steht **vollstaendig** da, damit der Nutzer ihn liest, bevor er ihn weitergibt; der Hinweis darunter sagt, was er enthaelt, was nicht und dass er das
 * Geraet nur durch Teilen oder Kopieren verlaesst. Ohne Verbindung ist der Knopf aus und ein Satz sagt warum — es gibt keinen Bericht aus alten Daten.
 */
@Composable
internal fun ConnectionReportSection(
    state: ReportState,
    isConnected: Boolean,
    onCreate: () -> Unit,
    onClear: () -> Unit,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
    isDemo: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Die Ueberschrift nur beim fertigen Bericht: sonst sagt der Knopf dasselbe, und im Querformat (knappe Hoehe) liegt er ohne sie ganz im sichtbaren Bereich.
        if (state is ReportState.Ready) {
            Text(stringResource(R.string.connection_report_title), style = MaterialTheme.typography.labelLarge)
        }
        when (state) {
            is ReportState.Ready -> ReadyBody(state.text, onShare, onCopy, onClear)
            else -> {
                val running = state is ReportState.Running
                Button(
                    onClick = onCreate,
                    enabled = isConnected && !isDemo && !running,
                    modifier = Modifier.fillMaxWidth().testTag(CONNECTION_REPORT_CREATE_TEST_TAG),
                ) { Text(stringResource(R.string.connection_report_create)) }
                when {
                    running -> Row(
                        Modifier.testTag(CONNECTION_REPORT_RUNNING_TEST_TAG),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.connection_report_running), style = MaterialTheme.typography.bodyMedium)
                    }
                    // The demo has no adapter to ask: no report, and the button above is off.
                    isDemo -> Text(
                        stringResource(R.string.demo_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    !isConnected -> Text(
                        stringResource(R.string.connection_report_not_connected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state is ReportState.Failed -> Text(
                        stringResource(R.string.connection_report_error_prefix, state.message.asString()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                // Unter dem Knopf, nicht davor: im Querformat ist die Hoehe knapp, der Knopf soll ohne Scrollen sichtbar sein.
                Text(
                    stringResource(R.string.connection_report_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReadyBody(text: String, onShare: (String) -> Unit, onCopy: (String) -> Unit, onClear: () -> Unit) {
    // Auswaehlbar: wer nur eine Zeile braucht, markiert sie. Der Text bricht um (kein waagerechtes Scrollen); die Seite scrollt.
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RectangleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.asLiveValue(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp).testTag(CONNECTION_REPORT_TEXT_TEST_TAG),
            )
        }
    }
    Text(
        stringResource(R.string.connection_report_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { onShare(text) },
            modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag(CONNECTION_REPORT_SHARE_TEST_TAG),
        ) { Text(stringResource(R.string.connection_report_share)) }
        OutlinedButton(
            onClick = { onCopy(text) },
            modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag(CONNECTION_REPORT_COPY_TEST_TAG),
        ) { Text(stringResource(R.string.connection_report_copy)) }
    }
    TextButton(onClick = onClear, modifier = Modifier.testTag(CONNECTION_REPORT_CLEAR_TEST_TAG)) {
        Text(stringResource(R.string.connection_report_clear))
    }
}

// region Previews

private const val PREVIEW_REPORT = """OBD Dashboard connection report

App
  version: 1.58.0
  Android API: 37
  phone: Google Pixel 8 Pro
  created: 2026-12-13 10:15 UTC

Adapter
  name: MWT_OBD2
  ATZ (at connect): ELM327 v1.0 (940 ms)
  ATI: ELM327 v1.0 [ok]
  ATDPN: OK [ok]
  ATRV: OK [ok]

ECU mode 01
  0100: 41 00 BE 3E B0 00 [ok]
  0120: NO DATA [no data]
  0140: - [timeout]
  supported PIDs: 0105, 010C
  010C: 41 0C 1A F8 [ok]
  0105: 41 05 36 [ok]

ECU mode 03
  03: - [ok]
  stored codes: 0 (not listed)

ECU mode 09
  vin: not available [no data]
"""

@Composable
private fun ReportPreviewContent(state: ReportState, isConnected: Boolean = true) {
    ConnectionReportSection(
        state = state,
        isConnected = isConnected,
        onCreate = {},
        onClear = {},
        onShare = {},
        onCopy = {},
        modifier = Modifier.padding(16.dp),
    )
}

@Preview(name = "Connection report idle (light)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportIdleLight() {
    PreviewTheme(dark = false) { ReportPreviewContent(ReportState.Idle) }
}

@Preview(name = "Connection report idle (dark)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportIdleDark() {
    PreviewTheme(dark = true) { ReportPreviewContent(ReportState.Idle) }
}

@Preview(name = "Connection report ready (light)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportReadyLight() {
    PreviewTheme(dark = false) { ReportPreviewContent(ReportState.Ready(PREVIEW_REPORT)) }
}

@Preview(name = "Connection report ready (dark)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportReadyDark() {
    PreviewTheme(dark = true) { ReportPreviewContent(ReportState.Ready(PREVIEW_REPORT)) }
}

@Preview(name = "Connection report failed (light)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportFailedLight() {
    PreviewTheme(dark = false) { ReportPreviewContent(ReportState.Failed(UiText.DynamicString("Connection to adapter lost"))) }
}

@Preview(name = "Connection report failed (dark)", showBackground = true, widthDp = 420)
@Composable
private fun PreviewConnectionReportFailedDark() {
    PreviewTheme(dark = true) { ReportPreviewContent(ReportState.Failed(UiText.DynamicString("Connection to adapter lost"))) }
}

// endregion
