package de.adv990de.obd2.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Test-only selectors der Zeile "Demo" in Einstellungen → Verbindung. */
internal const val DEMO_ENTRY_ROW_TEST_TAG = "settings_demo_row"
internal const val DEMO_ENTRY_START_TEST_TAG = "settings_demo_start"
internal const val DEMO_ENTRY_END_TEST_TAG = "settings_demo_end"
internal const val DEMO_ENTRY_REASON_TEST_TAG = "settings_demo_reason"

/**
 * Der Einstieg "Demo (simulierte Werte)" in den Einstellungen → Verbindung: ein Knopf, der die Demo startet — oder, solange sie laeuft, beendet. Die Zeile steht ueber der Liste der
 * gekoppelten Geraete und braucht keine Bluetooth-Berechtigung (die Demo beruehrt keine Bluetooth-Schnittstelle).
 *
 * Ist die Demo nicht startbar ([block] != null: es steht eine Verbindung, ein Versuch oder eine Wiederverbindung), ist der Knopf aus und der Grund steht in der Zeile ("erst trennen").
 * Zustandslos: den Zustand liefert [SettingsUiState] ([SettingsUiState.demoBlock], [SettingsUiState.demoActive]), die Aktionen `SettingsViewModel.startDemo`/`disconnect`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DemoEntryRow(
    demoActive: Boolean,
    block: DemoBlock?,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier.testTag(DEMO_ENTRY_ROW_TEST_TAG),
        headlineContent = { Text(stringResource(R.string.demo_device_name)) },
        supportingContent = {
            when {
                demoActive -> Text(stringResource(R.string.demo_row_summary_active))
                block != null -> Text(
                    stringResource(block.messageRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(DEMO_ENTRY_REASON_TEST_TAG),
                )
                else -> Text(stringResource(R.string.demo_row_summary))
            }
        },
        trailingContent = {
            if (demoActive) {
                Button(onClick = onEnd, modifier = Modifier.testTag(DEMO_ENTRY_END_TEST_TAG)) { Text(stringResource(R.string.demo_banner_end)) }
            } else {
                Button(onClick = onStart, enabled = block == null, modifier = Modifier.testTag(DEMO_ENTRY_START_TEST_TAG)) { Text(stringResource(R.string.demo_start)) }
            }
        },
    )
}

// region Previews

@Composable
private fun DemoEntryRowPreviewContent() {
    Column {
        DemoEntryRow(demoActive = false, block = null, onStart = {}, onEnd = {})
        DemoEntryRow(demoActive = false, block = DemoBlock.Connected, onStart = {}, onEnd = {})
        DemoEntryRow(demoActive = true, block = null, onStart = {}, onEnd = {})
    }
}

@Preview(name = "DemoEntryRow · free, blocked, running (light)", showBackground = true)
@Composable
private fun PreviewDemoEntryRowLight() {
    PreviewTheme(dark = false) { DemoEntryRowPreviewContent() }
}

@Preview(name = "DemoEntryRow · free, blocked, running (dark)", showBackground = true)
@Composable
private fun PreviewDemoEntryRowDark() {
    PreviewTheme(dark = true) { DemoEntryRowPreviewContent() }
}

// endregion
