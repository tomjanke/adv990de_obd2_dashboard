package de.adv990de.obd2.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.theme.PreviewTheme

/**
 * Was eine Seite zeigt, die in der Demo (simulierter Adapter) etwas vom Fahrzeug lesen wuerde: Fehlercodes, FIN, Freeze-Frame,
 * Verbindungsbericht. Sie liest in der Demo nichts — ein simuliertes "Keine Fehlercodes" darf nie wie eine echte Entwarnung aussehen.
 * Der [EmptyState] fuellt den Platz, den er bekommt; in einer scrollenden Spalte bekommt er vom Aufrufer eine feste Hoehe.
 */
@Composable
fun DemoUnavailableNote(modifier: Modifier = Modifier) {
    EmptyState(
        icon = Icons.Default.Info,
        text = stringResource(R.string.demo_unavailable),
        modifier = modifier,
    )
}

// region — Previews

@Preview(name = "DemoUnavailableNote (light)", showBackground = true, heightDp = 240)
@Composable
private fun PreviewDemoUnavailableNoteLight() {
    PreviewTheme(dark = false) {
        Surface(color = MaterialTheme.colorScheme.background) { DemoUnavailableNote() }
    }
}

@Preview(name = "DemoUnavailableNote (dark)", showBackground = true, heightDp = 240)
@Composable
private fun PreviewDemoUnavailableNoteDark() {
    PreviewTheme(dark = true) {
        Surface(color = MaterialTheme.colorScheme.background) { DemoUnavailableNote() }
    }
}

// endregion
