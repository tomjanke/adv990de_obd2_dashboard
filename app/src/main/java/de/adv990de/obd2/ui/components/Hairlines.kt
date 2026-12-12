package de.adv990de.obd2.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.PreviewTheme

/** Dicke aller Haarlinien (Cockpit-Pro, Phase 2). */
private val HAIRLINE_THICKNESS = 1.dp

/**
 * Die eine waagerechte Haarlinie der App: 1 dp in `outline` (Phase 2, Entscheidung des Nutzers: "ueberall
 * kraeftig"). Die ruhigere `outlineVariant` bleibt allein die Kachelfuge des Dashboards. Nie
 * `HorizontalDivider` direkt aufrufen (`DividerSourceTest`).
 */
@Composable
fun AppHorizontalDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = HAIRLINE_THICKNESS, color = MaterialTheme.colorScheme.outline)
}

/** Die senkrechte Entsprechung von [AppHorizontalDivider]. */
@Composable
fun AppVerticalDivider(modifier: Modifier = Modifier) {
    VerticalDivider(modifier = modifier, thickness = HAIRLINE_THICKNESS, color = MaterialTheme.colorScheme.outline)
}

/**
 * Rand eines Auswahl-Chips (`FilterChip(border = …)`): ungewaehlt 1 dp `outline` (Material nimmt die leisere
 * `outlineVariant`), gewaehlt kein sichtbarer Rand — den gewaehlten Chip zeigt allein seine Fuellung.
 */
@Composable
fun appFilterChipBorder(selected: Boolean, enabled: Boolean = true): BorderStroke =
    FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = MaterialTheme.colorScheme.outline,
    )

// region — Previews

@Composable
private fun HairlinesPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp)) {
            Text("Zeile oben", color = MaterialTheme.colorScheme.onSurface)
            AppHorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(Modifier.height(32.dp)) {
                Text("Links", color = MaterialTheme.colorScheme.onSurface)
                AppVerticalDivider(Modifier.padding(horizontal = 8.dp).width(1.dp))
                Text("Rechts", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Preview(name = "Hairlines · light", showBackground = true, widthDp = 240)
@Composable
private fun PreviewHairlinesLight() = PreviewTheme(dark = false) { HairlinesPreviewContent() }

@Preview(name = "Hairlines · dark (blue)", showBackground = true, widthDp = 240)
@Composable
private fun PreviewHairlinesDark() = PreviewTheme(dark = true) { HairlinesPreviewContent() }

// endregion
