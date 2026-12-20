package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.ui.theme.MIN_TOUCH_TARGET
import de.adv990de.obd2.ui.theme.PreviewTheme
import de.adv990de.obd2.ui.theme.StatusColors

/** Test-only selectors: das ganze Band und seine Aktion. */
internal const val DEMO_BANNER_TEST_TAG = "demo_banner"
internal const val DEMO_BANNER_END_TEST_TAG = "demo_banner_end"

/**
 * Das Band der Demo ("Demo · simulierte Werte", Aktion "Demo beenden"): es steht, solange die Verbindung die Demo ist, und **ersetzt jedes andere Band** (Vorschau, Warten, "Werte
 * eingefroren") — eine Demo ohne sichtbares Band darf es nicht geben, damit simulierte Zahlen nie wie die eines Fahrzeugs aussehen. **Nicht ausblendbar**: es gibt nur die Aktion, die
 * die Demo beendet. Die Statusflaeche ist die gelbe der anderen Baender ([StatusColors.container] ueber `surface`), der Text `onSurface`; die Aktion ist mindestens 56 dp hoch
 * ([MIN_TOUCH_TARGET]), das Band selbst ebenfalls. Kein Blinken. Eine Zeile, auch im Querformat (dort ist die Hoehe knapp).
 */
@Composable
internal fun DemoBanner(onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH_TARGET)
            .background(StatusColors.container(StatusColors.Warning, surface), RectangleShape)
            .padding(start = 16.dp, end = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(DEMO_BANNER_TEST_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Dekorativ: der Zustand steht im Text.
        Icon(Icons.Default.Info, contentDescription = null, tint = StatusColors.warningOn(surface), modifier = Modifier.size(32.dp))
        Text(
            text = stringResource(R.string.demo_banner),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onEnd, modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET).testTag(DEMO_BANNER_END_TEST_TAG)) {
            Text(stringResource(R.string.demo_banner_end), style = MaterialTheme.typography.titleMedium)
        }
    }
}

// region Previews

@Preview(name = "DemoBanner (light)", showBackground = true)
@Composable
private fun PreviewDemoBannerLight() {
    PreviewTheme(dark = false) { DemoBanner(onEnd = {}) }
}

@Preview(name = "DemoBanner (dark)", showBackground = true)
@Composable
private fun PreviewDemoBannerDark() {
    PreviewTheme(dark = true) { DemoBanner(onEnd = {}) }
}

// endregion
